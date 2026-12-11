package org.lengos.loader;

/**
 * 当同一个 {@code modId} 在 Fabric / Forge / NeoForge 多个加载器中重复出现时抛出，直接阻断启动。
 */
public final class DuplicateModException extends RuntimeException {

    public DuplicateModException(final String modId, final String details) {
        super("Duplicate modId '" + modId + "' detected across loaders: " + details);
    }
}
