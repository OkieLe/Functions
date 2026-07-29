package io.github.ole.agentsdk.android;

import android.content.Context;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;

import io.github.ole.agentsdk.api.AppFunctionClient;
import io.github.ole.agentsdk.api.DiscoveryResult;
import io.github.ole.agentsdk.api.FunctionDescriptor;
import io.github.ole.agentsdk.api.FunctionScope;
import io.github.ole.agentsdk.api.PackageSnapshot;
import io.github.ole.agentsdk.api.SelectedFunction;
import io.github.ole.agentsdk.api.SelectionResult;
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
        private final IdentityHashMap<PackageSnapshot, IdentityHashMap<FunctionDescriptor, Boolean>> discoveries = new IdentityHashMap<>();
        private final ArrayDeque<PackageSnapshot> discoveryOrder = new ArrayDeque<>();

        private AndroidDiscoveryClient(Context context, ConstructionCapability capability) {
            this.context = context;
            this.capability = capability;
        }

        @Override public SelectionResult select(DiscoveryResult.Success snapshot, FunctionDescriptor descriptor) {
            IdentityHashMap<FunctionDescriptor, Boolean> descriptors = discoveries.get(snapshot.getSnapshot());
            if (descriptors == null || !descriptors.containsKey(descriptor)) return SelectionResult.ProvenanceUnavailable.INSTANCE;
            if (!descriptor.getEnabledAtDiscovery()) return SelectionResult.Disabled.INSTANCE;
            if (descriptor.getScope() != FunctionScope.GLOBAL) return new SelectionResult.UnsupportedScope(descriptor.getScope());
            return new SelectionResult.Selected(new SelectedFunction(descriptor.getPackageName(), descriptor.getFunctionId(), descriptor.getScope(), descriptor.getFingerprint()));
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
            if (discoveryOrder.size() >= MAX_WITNESSES) discoveries.remove(discoveryOrder.removeFirst());
            IdentityHashMap<FunctionDescriptor, Boolean> descriptors = new IdentityHashMap<>();
            for (FunctionDescriptor descriptor : snapshot.getFunctions()) descriptors.put(descriptor, Boolean.TRUE);
            discoveries.put(snapshot, descriptors);
            discoveryOrder.addLast(snapshot);
        }
    }
}
