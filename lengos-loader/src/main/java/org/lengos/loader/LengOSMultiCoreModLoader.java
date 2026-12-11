package org.lengos.loader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * LengOS 多核并行模组加载器（参考 Fabric {@code ModDiscoverer} 与 NeoForge {@code BackgroundScanHandler}）：
 * <ul>
 *   <li>使用 {@link ForkJoinPool} 在多核上并行扫描 {@code mods/*.jar}；</li>
 *   <li>同时识别 Fabric ({@code fabric.mod.json})、NeoForge ({@code META-INF/neoforge.mods.toml}) 与 Forge ({@code META-INF/mods.toml})；</li>
 *   <li>若同一个 {@code modId} 在多个加载器或 JAR 中重复出现，立即抛出 {@link DuplicateModException} 阻断启动。</li>
 * </ul>
 */
public final class LengOSMultiCoreModLoader {

    public enum LoaderKind {
        FABRIC,
        NEOFORGE,
        FORGE
    }

    public record DiscoveredMod(String modId, String version, LoaderKind loaderKind, Path jarPath) {
    }

    private final ForkJoinPool pool;

    public LengOSMultiCoreModLoader(final ForkJoinPool pool) {
        this.pool = pool;
    }

    public Map<String, DiscoveredMod> discoverAndValidateParallel(final Path modsDir) throws IOException {
        if (modsDir == null || !Files.isDirectory(modsDir)) {
            return Map.of();
        }
        final List<Path> jars;
        try (Stream<Path> stream = Files.list(modsDir)) {
            jars = stream.filter(p -> p.toString().endsWith(".jar")).toList();
        }

        final List<CompletableFuture<List<DiscoveredMod>>> futures = jars.stream()
            .map(jar -> CompletableFuture.supplyAsync(() -> scanJar(jar), this.pool))
            .toList();

        final Map<String, DiscoveredMod> resolved = new LinkedHashMap<>();
        for (final CompletableFuture<List<DiscoveredMod>> future : futures) {
            for (final DiscoveredMod mod : future.join()) {
                final String key = mod.modId().toLowerCase();
                final DiscoveredMod existing = resolved.putIfAbsent(key, mod);
                if (existing != null) {
                    throw new DuplicateModException(
                        mod.modId(),
                        existing.loaderKind() + " (" + existing.jarPath().getFileName() + ") vs "
                            + mod.loaderKind() + " (" + mod.jarPath().getFileName() + ")"
                    );
                }
            }
        }
        return resolved;
    }

    private static List<DiscoveredMod> scanJar(final Path jarPath) {
        final List<DiscoveredMod> found = new ArrayList<>();
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            final JarEntry fabricEntry = jar.getJarEntry("fabric.mod.json");
            if (fabricEntry != null) {
                try (InputStreamReader reader = new InputStreamReader(jar.getInputStream(fabricEntry), StandardCharsets.UTF_8)) {
                    final JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
                    final String id = obj.has("id") ? obj.get("id").getAsString() : jarPath.getFileName().toString();
                    final String ver = obj.has("version") ? obj.get("version").getAsString() : "1.0.0";
                    found.add(new DiscoveredMod(id, ver, LoaderKind.FABRIC, jarPath));
                }
            }
            if (jar.getJarEntry("META-INF/neoforge.mods.toml") != null) {
                final String id = jarPath.getFileName().toString().replace(".jar", "");
                found.add(new DiscoveredMod(id, "1.0.0", LoaderKind.NEOFORGE, jarPath));
            } else if (jar.getJarEntry("META-INF/mods.toml") != null) {
                final String id = jarPath.getFileName().toString().replace(".jar", "");
                found.add(new DiscoveredMod(id, "1.0.0", LoaderKind.FORGE, jarPath));
            }
        } catch (final IOException ignored) {
            // Skip unreadable jar
        }
        return found;
    }
}
