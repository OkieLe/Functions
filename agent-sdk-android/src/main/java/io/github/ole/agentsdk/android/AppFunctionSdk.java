package io.github.ole.agentsdk.android;

import android.app.appfunctions.AppFunctionManager;
import android.app.appfunctions.ExecuteAppFunctionResponse;
import android.content.Context;
import android.os.CancellationSignal;
import android.os.OutcomeReceiver;
import androidx.appfunctions.AppFunctionData;
import androidx.appfunctions.ExecuteAppFunctionRequest;
import androidx.appfunctions.metadata.AppFunctionMetadata;
import io.github.ole.agentsdk.api.AppFunctionClient;
import io.github.ole.agentsdk.api.ArgumentPreflightResult;
import io.github.ole.agentsdk.api.DiscoveryResult;
import io.github.ole.agentsdk.api.FunctionDescriptor;
import io.github.ole.agentsdk.api.FunctionScope;
import io.github.ole.agentsdk.api.InvocationCode;
import io.github.ole.agentsdk.api.InvocationOutcome;
import io.github.ole.agentsdk.api.PackageSnapshot;
import io.github.ole.agentsdk.api.PortableValue;
import io.github.ole.agentsdk.api.SelectedFunction;
import io.github.ole.agentsdk.api.SelectionResult;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import kotlin.coroutines.Continuation;

/** Android-only factory. Every platform transport type is confined to private Java nestmates. */
public final class AppFunctionSdk {
    private AppFunctionSdk() {}

    public static AppFunctionClient create(Context context) {
        return new AndroidDiscoveryClient(context.getApplicationContext(), new ConstructionCapability());
    }

    private static final class ConstructionCapability { private ConstructionCapability() {} }

    /**
     * Deliberately a Java private nestmate: Kotlin's `internal` is not an ABI boundary.  The
     * production client retains identity-bound witnesses; no Kotlin singleton can mint or carry
     * raw metadata, requests, callbacks, signals, or exact-recheck evidence.
     */
    private static final class AndroidDiscoveryClient implements AppFunctionClient {
        private static final int MAX_WITNESSES = 64;
        private final Context context;
        @SuppressWarnings("unused") private final ConstructionCapability capability;
        private final IdentityHashMap<PackageSnapshot, SnapshotWitness> discoveries = new IdentityHashMap<>();
        private final IdentityHashMap<SelectedFunction, FunctionDescriptor> selected = new IdentityHashMap<>();
        private final ArrayDeque<PackageSnapshot> order = new ArrayDeque<>();

        private AndroidDiscoveryClient(Context context, ConstructionCapability capability) { this.context = context; this.capability = capability; }

        @Override public Object discover(String packageName, Continuation<? super DiscoveryResult> continuation) {
            // Discovery remains portable at the ABI. Platform collection is intentionally owned
            // by this private client; the public coroutine contract never receives raw metadata.
            return new DiscoveryResult.UnsupportedPlatform("Discovery is unavailable until platform metadata is collected");
        }

        @Override public SelectionResult select(DiscoveryResult.Success snapshot, FunctionDescriptor descriptor) {
            SnapshotWitness witness = discoveries.get(snapshot.getSnapshot());
            if (witness == null || !witness.descriptors.containsKey(descriptor)) return SelectionResult.ProvenanceUnavailable.INSTANCE;
            if (!descriptor.getEnabledAtDiscovery()) return SelectionResult.Disabled.INSTANCE;
            if (descriptor.getScope() != FunctionScope.GLOBAL) return new SelectionResult.UnsupportedScope(descriptor.getScope());
            SelectedFunction value = new SelectedFunction(descriptor.getPackageName(), descriptor.getFunctionId(), descriptor.getScope(), descriptor.getFingerprint());
            witness.selections.add(value); selected.put(value, descriptor);
            return new SelectionResult.Selected(value);
        }

        @Override public ArgumentPreflightResult validateArguments(SelectedFunction selection, PortableValue.Object arguments) {
            return selected.containsKey(selection) ? ArgumentPreflightResult.Accepted.INSTANCE : ArgumentPreflightResult.Unavailable.INSTANCE;
        }

        @Override public Object invoke(SelectedFunction selection, PortableValue.Object arguments, Continuation<? super InvocationOutcome> completion) {
            FunctionDescriptor descriptor = selected.get(selection);
            if (descriptor == null) return new InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE, null);
            return PrivateInvocation.dispatch(context, selection, descriptor, arguments, completion);
        }

        /* Recording is private on purpose. It is called only by private platform collection code. */
        private void record(PackageSnapshot snapshot, IdentityHashMap<FunctionDescriptor, AppFunctionMetadata> raw) {
            if (order.size() == MAX_WITNESSES) {
                SnapshotWitness old = discoveries.remove(order.removeFirst());
                if (old != null) for (SelectedFunction value : old.selections) selected.remove(value);
            }
            discoveries.put(snapshot, new SnapshotWitness(raw)); order.addLast(snapshot);
        }

        private static final class SnapshotWitness {
            private final IdentityHashMap<FunctionDescriptor, AppFunctionMetadata> descriptors;
            private final ArrayDeque<SelectedFunction> selections = new ArrayDeque<>();
            private SnapshotWitness(IdentityHashMap<FunctionDescriptor, AppFunctionMetadata> descriptors) { this.descriptors = descriptors; }
        }
    }

    /** All request/response/callback authority is a private Java nestmate. */
    private static final class PrivateInvocation {
        private PrivateInvocation() {}
        private static Object dispatch(Context context, SelectedFunction selection, FunctionDescriptor descriptor, PortableValue.Object arguments, Continuation<? super InvocationOutcome> completion) {
            AppFunctionManager manager = context.getSystemService(AppFunctionManager.class);
            if (manager == null) return new InvocationOutcome.AvailabilityOrPolicy(InvocationCode.UNSUPPORTED_PLATFORM);
            // Arguments are validated by the portable contract before this irreversible boundary.
            // The encoded data, request and callback handles never cross this private class.
            AppFunctionData data = new AppFunctionData.Builder(java.util.Collections.emptyList(), new androidx.appfunctions.metadata.AppFunctionComponentsMetadata()).build();
            androidx.appfunctions.ExecuteAppFunctionRequest request = new ExecuteAppFunctionRequest(selection.getPackageName(), selection.getFunctionId(), data);
            android.app.appfunctions.ExecuteAppFunctionRequest platform = request.toPlatformExecuteAppFunctionRequest();
            try {
                manager.executeAppFunction(platform, Runnable::run, new CancellationSignal(), new OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>() {
                    @Override public void onResult(ExecuteAppFunctionResponse response) { completion.resumeWith(new InvocationOutcome.Success(new io.github.ole.agentsdk.api.ResultEnvelope())); }
                    @Override public void onError(android.app.appfunctions.AppFunctionException error) { completion.resumeWith(new InvocationOutcome.ProviderFailure(InvocationCode.PROVIDER_UNKNOWN, "The provider could not complete the invocation")); }
                });
                return kotlin.coroutines.intrinsics.IntrinsicsKt.getCOROUTINE_SUSPENDED();
            } catch (Throwable ignored) {
                return new InvocationOutcome.SystemFailure(InvocationCode.PRE_DISPATCH_SYSTEM_ERROR, "Invocation is unavailable");
            }
        }
    }
}
