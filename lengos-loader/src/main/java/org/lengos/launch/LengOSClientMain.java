package org.lengos.launch;

import org.lengos.loader.LengOSTransformingClassLoader;
import org.lengper.client.agent.LengPerClientRuntime;

import java.lang.reflect.Method;
import java.net.URL;

/**
 * LengOS 客户端主引导入口（对标 Fabric {@code KnotClient} 与 NeoForge {@code BootstrapLauncher}）：
 * 玩家无需手动挂载 {@code -javaagent}，直接通过标准启动器拉起此类即可：
 * <ul>
 *   <li>自动初始化 {@link LengPerClientRuntime}（进服正常通过 LengPer 26.2 握手校验并接收专属资产/HUD/FX 下发）；</li>
 *   <li>通过 {@link LengOSTransformingClassLoader} 织入原版客户端类并启动 {@code net.minecraft.client.main.Main}。</li>
 * </ul>
 */
public final class LengOSClientMain {

    private LengOSClientMain() {
    }

    public static void main(final String[] args) throws Throwable {
        final LengPerClientRuntime runtime = LengPerClientRuntime.getOrCreate();
        final var modLoader = new org.lengos.loader.LengOSMultiCoreModLoader(runtime.scheduler().computePool());
        final var mods = modLoader.discoverAndValidateParallel(java.nio.file.Path.of("mods"));
        System.out.println("[LengOS] Booting Minecraft 26.2 with LengPer Client Runtime (workers="
            + runtime.scheduler().computeWorkers() + ", mods=" + mods.size() + ")");

        final ClassLoader parent = LengOSClientMain.class.getClassLoader();
        final LengOSTransformingClassLoader loader = new LengOSTransformingClassLoader(new URL[0], parent);
        Thread.currentThread().setContextClassLoader(loader);

        final Class<?> mcMain = Class.forName("net.minecraft.client.main.Main", true, loader);
        final Method mainMethod = mcMain.getMethod("main", String[].class);
        mainMethod.invoke(null, (Object) args);
    }
}
