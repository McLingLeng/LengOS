package org.lengos.loader;

/**
 * 物理运行环境（严格区分客户端与专用服务端，防止服务端加载 {@code net.minecraft.client.*}）。
 */
public enum EnvType {
    CLIENT,
    SERVER
}
