package org.lengos.loader;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;

/**
 * LengOS 模组生命周期管理器（{@code CONSTRUCT -> INIT -> POST_INIT}）：
 * 支持多核并行构造与初始化，并严格区分 {@link EnvType#CLIENT} 与 {@link EnvType#SERVER} 环境。
 */
public final class LengOSLifecycleManager {

    public enum Stage {
        CONSTRUCT,
        INIT,
        POST_INIT
    }

    private final EnvType envType;
    private final ForkJoinPool pool;

    public LengOSLifecycleManager(final EnvType envType, final ForkJoinPool pool) {
        this.envType = envType;
        this.pool = pool;
    }

    public EnvType envType() {
        return this.envType;
    }

    public void runStageParallel(final Stage stage, final Map<String, LengOSMultiCoreModLoader.DiscoveredMod> mods, final List<Runnable> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        final List<CompletableFuture<Void>> futures = tasks.stream()
            .map(task -> CompletableFuture.runAsync(task, this.pool))
            .toList();
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        System.out.println("[LengOS-Lifecycle] Stage " + stage + " completed for " + mods.size() + " mods on " + this.envType);
    }
}
