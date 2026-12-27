package com.github.catvod.net;

import java.net.InetSocketAddress;

/**
 * Patch: normalized description of a user-configured proxy endpoint, shared by the
 * app's ProxyUtil parser and catvod's OkHttp builders. Java's java.net.Proxy only
 * knows HTTP/SOCKS, so Shadowsocks endpoints need their own carrier type.
 */
public class ProxySpec {

    public static final int HTTP = 0;
    public static final int SOCKS = 1;
    public static final int SS = 2;

    public final int type;
    public final String host;
    public final int port;
    public final String user;
    public final String pass;

    public ProxySpec(int type, String host, int port, String user, String pass) {
        this.type = type;
        this.host = host;
        this.port = port;
        this.user = user;
        this.pass = pass;
    }

    public InetSocketAddress address() {
        return InetSocketAddress.createUnresolved(host, port);
    }
}
