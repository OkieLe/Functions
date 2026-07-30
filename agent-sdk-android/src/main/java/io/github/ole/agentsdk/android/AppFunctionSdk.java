package io.github.ole.agentsdk.android;

import android.content.Context;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;

import androidx.appfunctions.metadata.AppFunctionMetadata;
import io.github.ole.agentsdk.api.AppFunctionClient;
import io.github.ole.agentsdk.api.ArgumentPreflightResult;
import io.github.ole.agentsdk.api.ConversionDiagnostic;
import io.github.ole.agentsdk.api.DiscoveryResult;
import io.github.ole.agentsdk.api.FunctionDescriptor;
import io.github.ole.agentsdk.api.FunctionScope;
import io.github.ole.agentsdk.api.InvocationCode;
import io.github.ole.agentsdk.api.InvocationOutcome;
import io.github.ole.agentsdk.api.PackageSnapshot;
import io.github.ole.agentsdk.api.SelectedFunction;
import io.github.ole.agentsdk.api.SelectionResult;
import io.github.ole.agentsdk.api.PortableValue;
import io.github.ole.agentsdk.api.ValueSchemaValidator;
import io.github.ole.agentsdk.android.internal.AndroidArgumentEncoder;
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge;
import kotlin.ResultKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.intrinsics.IntrinsicsKt;

/** Android-only factory. Its private nestmates are the sole production authority issuers. */
public final class AppFunctionSdk {
    private AppFunctionSdk() {}

    public static AppFunctionClient create(Context context) {
        return new AndroidDiscoveryClient(context.getApplicationContext(), new ConstructionCapability());
    }

    private static final class ConstructionCapability {
        private ConstructionCapability() {}
    }

    private static final class AndroidDiscoveryClient implements AppFunctionClient {
        private static final int MAX_WITNESSES = 64;
        private final Context context;
        @SuppressWarnings("unused") private final ConstructionCapability capability;
        private final IdentityHashMap<PackageSnapshot, SnapshotWitness> discoveries = new IdentityHashMap<>();
        private final IdentityHashMap<SelectedFunction, FunctionDescriptor> selectedDescriptors = new IdentityHashMap<>();
        private final ArrayDeque<PackageSnapshot> discoveryOrder = new ArrayDeque<>();

        private AndroidDiscoveryClient(Context context, ConstructionCapability capability) {
            this.context = context;
            this.capability = capability;
        }

        @Override public SelectionResult select(DiscoveryResult.Success snapshot, FunctionDescriptor descriptor) {
            SnapshotWitness witness = discoveries.get(snapshot.getSnapshot());
            if (witness == null || !witness.metadata.containsKey(descriptor)) return SelectionResult.ProvenanceUnavailable.INSTANCE;
            if (!descriptor.getEnabledAtDiscovery()) return SelectionResult.Disabled.INSTANCE;
            if (descriptor.getScope() != FunctionScope.GLOBAL) return new SelectionResult.UnsupportedScope(descriptor.getScope());
            SelectedFunction selection = new SelectedFunction(descriptor.getPackageName(), descriptor.getFunctionId(), descriptor.getScope(), descriptor.getFingerprint());
            witness.selections.add(selection);
            selectedDescriptors.put(selection, descriptor);
            return new SelectionResult.Selected(selection);
        }

        @Override public ArgumentPreflightResult validateArguments(SelectedFunction selection, PortableValue.Object arguments) {
            FunctionDescriptor descriptor = selectedDescriptors.get(selection);
            if (descriptor == null) return ArgumentPreflightResult.Unavailable.INSTANCE;
            SnapshotWitness witness = null;
            for (SnapshotWitness candidate : discoveries.values()) {
                if (candidate.metadata.containsKey(descriptor)) { witness = candidate; break; }
            }
            if (witness == null) return ArgumentPreflightResult.Unavailable.INSTANCE;
            ArgumentPreflightResult portable = ValueSchemaValidator.INSTANCE.validate(descriptor.getMetadata(), arguments, io.github.ole.agentsdk.api.ConversionLimits.Companion.getV1());
            if (!(portable instanceof ArgumentPreflightResult.Accepted)) return portable;
            AppFunctionMetadata raw = witness.metadata.get(descriptor);
            if (raw == null) return ArgumentPreflightResult.Unavailable.INSTANCE;
            ConversionDiagnostic diagnostic = AndroidArgumentEncoder.preflight(raw, arguments);
            return diagnostic == null ? ArgumentPreflightResult.Accepted.INSTANCE : new ArgumentPreflightResult.Rejected(diagnostic);
        }

        @Override public Object invoke(SelectedFunction selection, PortableValue.Object arguments, Continuation<? super InvocationOutcome> completion) {
            FunctionDescriptor descriptor = selectedDescriptors.get(selection);
            if (descriptor == null) {
                return new InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE, null);
            }
            AppFunctionMetadata raw = rawMetadataFor(descriptor);
            if (raw == null) {
                return new InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE, null);
            }
            ArgumentPreflightResult portable = ValueSchemaValidator.INSTANCE.validate(
                descriptor.getMetadata(), arguments, io.github.ole.agentsdk.api.ConversionLimits.Companion.getV1());
            if (portable instanceof ArgumentPreflightResult.Rejected) {
                return new InvocationOutcome.LocalRejection(
                    InvocationCode.ARGUMENT_REJECTED,
                    ((ArgumentPreflightResult.Rejected) portable).getDiagnostic());
            }
            if (!(portable instanceof ArgumentPreflightResult.Accepted)) {
                return new InvocationOutcome.SystemFailure(InvocationCode.PRE_DISPATCH_SYSTEM_ERROR, "Invocation is unavailable");
            }
            return AndroidInvocationCoordinator.INSTANCE.invoke(context, selection, descriptor, arguments, completion);
        }

        private AppFunctionMetadata rawMetadataFor(FunctionDescriptor descriptor) {
            for (SnapshotWitness candidate : discoveries.values()) {
                AppFunctionMetadata raw = candidate.metadata.get(descriptor);
                if (raw != null) return raw;
            }
            return null;
        }

        @Override public Object discover(String packageName, Continuation<? super DiscoveryResult> completion) {
            Continuation<DiscoveryResult> recording = new Continuation<>() {
                @Override public CoroutineContext getContext() { return completion.getContext(); }
                @Override public void resumeWith(Object result) {
                    try {
                        ResultKt.throwOnFailure(result);
                        record((DiscoveryResult) result);
                    } catch (Throwable ignored) {
                        // The original completion receives the exact success/failure result.
                    }
                    completion.resumeWith(result);
                }
            };
            Object result = AndroidDiscoverySupport.INSTANCE.discover(context, packageName, recording);
            if (result != IntrinsicsKt.getCOROUTINE_SUSPENDED()) record((DiscoveryResult) result);
            return result;
        }

        private void record(DiscoveryResult result) {
            if (!(result instanceof DiscoveryResult.Success)) return;
            PackageSnapshot snapshot = ((DiscoveryResult.Success) result).getSnapshot();
            if (discoveryOrder.size() >= MAX_WITNESSES) {
                SnapshotWitness evicted = discoveries.remove(discoveryOrder.removeFirst());
                if (evicted != null) for (SelectedFunction selection : evicted.selections) selectedDescriptors.remove(selection);
            }
            Map<FunctionDescriptor, AppFunctionMetadata> rawMetadata = AndroidDiscoverySupport.INSTANCE.takeRawMetadata(snapshot);
            IdentityHashMap<FunctionDescriptor, AppFunctionMetadata> descriptors = new IdentityHashMap<>();
            for (FunctionDescriptor descriptor : snapshot.getFunctions()) {
                AppFunctionMetadata raw = rawMetadata.get(descriptor);
                if (raw != null) descriptors.put(descriptor, raw);
            }
            discoveries.put(snapshot, new SnapshotWitness(descriptors));
            discoveryOrder.addLast(snapshot);
        }

        private static final class SnapshotWitness {
            private final IdentityHashMap<FunctionDescriptor, AppFunctionMetadata> metadata;
            private final ArrayDeque<SelectedFunction> selections = new ArrayDeque<>();
            private SnapshotWitness(IdentityHashMap<FunctionDescriptor, AppFunctionMetadata> metadata) { this.metadata = metadata; }
        }
    }
}
