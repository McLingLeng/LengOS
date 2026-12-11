package org.lengos.loader;

import org.lengper.client.agent.LengPerClientBytecodeTransformer;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Set;

/**
 * LengOS 独立类加载器：
 * 打破双亲委派，对 {@code net.minecraft.*} 与 Mod 类在加载前自动经过 {@link LengPerClientBytecodeTransformer}
 * 织入 LengPer 握手、资产热流、HUD 与多核钩子；对 JDK / LWJGL 等基础库委派给父加载器。
 */
public final class LengOSTransformingClassLoader extends URLClassLoader {

    private static final Set<String> PARENT_DELEGATED_PREFIXES = Set.of(
        "java.", "javax.", "jdk.", "sun.", "com.sun.",
        "org.lwjgl.", "org.slf4j.", "org.lengper.client.", "org.lengos."
    );

    private final LengPerClientBytecodeTransformer transformer = new LengPerClientBytecodeTransformer();

    public LengOSTransformingClassLoader(final URL[] urls, final ClassLoader parent) {
        super(urls, parent);
    }

    @Override
    protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
        for (final String prefix : PARENT_DELEGATED_PREFIXES) {
            if (name.startsWith(prefix)) {
                return super.loadClass(name, resolve);
            }
        }
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            if (c == null) {
                final String internalName = name.replace('.', '/');
                try (InputStream in = getResourceAsStream(internalName + ".class")) {
                    if (in != null) {
                        final byte[] raw = in.readAllBytes();
                        final byte[] transformed = this.transformer.transform(this, internalName, null, null, raw);
                        final byte[] finalBytes = transformed != null ? transformed : raw;
                        c = defineClass(name, finalBytes, 0, finalBytes.length);
                    }
                } catch (final IOException ignored) {
                    // Fallback to parent
                }
                if (c == null) {
                    return super.loadClass(name, resolve);
                }
            }
            if (resolve) {
                resolveClass(c);
            }
            return c;
        }
    }
}
