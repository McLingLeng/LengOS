package org.lengos.loader;

import java.util.List;
import java.util.Map;

/**
 * LengOS 模组依赖与冲突校验器：校验 {@code depends} 必需依赖与 {@code conflicts} 互斥模组。
 */
public final class LengOSDependencyValidator {

    public void validate(
        final Map<String, LengOSMultiCoreModLoader.DiscoveredMod> mods,
        final Map<String, List<String>> requiredDeps,
        final Map<String, List<String>> conflicts
    ) {
        if (requiredDeps != null) {
            for (final var entry : requiredDeps.entrySet()) {
                for (final String dep : entry.getValue()) {
                    if (!mods.containsKey(dep.toLowerCase())) {
                        throw new IllegalStateException("Mod '" + entry.getKey() + "' requires missing dependency '" + dep + "'");
                    }
                }
            }
        }
        if (conflicts != null) {
            for (final var entry : conflicts.entrySet()) {
                for (final String conflict : entry.getValue()) {
                    if (mods.containsKey(conflict.toLowerCase())) {
                        throw new IllegalStateException("Mod '" + entry.getKey() + "' conflicts with '" + conflict + "'");
                    }
                }
            }
        }
    }
}
