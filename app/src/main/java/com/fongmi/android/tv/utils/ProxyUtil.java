package com.fongmi.android.tv.utils;

import com.fongmi.android.tv.Setting;
import com.github.catvod.net.OkHttp;

import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;

public class ProxyUtil {

    // Patch: user-configured manual proxy. Address format "[http://|socks://][user:pass@]host:port".
    // http:// is the default scheme when omitted; socks:// (or socks5://) selects SOCKS5.
    // Note: OkHttp's proxyAuthenticator only answers HTTP 407 challenges. SOCKS5 user/pass
    // authentication happens inside the JDK socket implementation, which consults the
    // process-wide java.net.Authenticator. We register one that responds only for the
    // configured SOCKS endpoint so credentials never leak to other connections.
    private static volatile String socksHost;
    private static volatile int socksPort;
    private static volatile String socksUser;
    private static volatile String socksPass;

    public static void apply() {
        String addr = Setting.getProxyAddr();
        Proxy proxy = create(addr);
        String auth = userInfo(addr);
        applySocksAuth(proxy, auth);
        OkHttp.setProxy(false, Setting.isProxyVod() ? proxy : null, Setting.isProxyVod() ? auth : null);
        OkHttp.setProxy(true, Setting.isProxyPlay() ? proxy : null, Setting.isProxyPlay() ? auth : null);
    }

    private static void applySocksAuth(Proxy proxy, String auth) {
        socksHost = null;
        socksUser = null;
        socksPass = null;
        socksPort = 0;
        if (proxy == null || proxy.type() != Proxy.Type.SOCKS || auth == null) {
            Authenticator.setDefault(null);
            return;
        }
        InetSocketAddress socket = (InetSocketAddress) proxy.address();
        socksHost = socket.getHostName();
        socksPort = socket.getPort();
        int colon = auth.indexOf(':');
        socksUser = auth.substring(0, colon);
        socksPass = auth.substring(colon + 1);
        Authenticator.setDefault(new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                if (getRequestorType() != RequestorType.PROXY) return null;
                if (socksHost == null || !socksHost.equalsIgnoreCase(getRequestingHost())) return null;
                if (socksPort != getRequestingPort()) return null;
                return new PasswordAuthentication(socksUser, socksPass.toCharArray());
            }
        });
    }

    public static Proxy create(String addr) {
        if (addr == null || addr.trim().isEmpty()) return null;
        addr = addr.trim();
        Proxy.Type type = Proxy.Type.HTTP;
        int scheme = addr.indexOf("://");
        if (scheme > 0) {
            String s = addr.substring(0, scheme).toLowerCase();
            if (s.equals("socks") || s.equals("socks5")) {
                type = Proxy.Type.SOCKS;
            } else if (!s.equals("http")) {
                return null;
            }
            addr = addr.substring(scheme + 3);
        }
        int at = addr.lastIndexOf('@');
        if (at >= 0) addr = addr.substring(at + 1);
        int colon = addr.lastIndexOf(':');
        if (colon <= 0 || colon == addr.length() - 1) return null;
        try {
            String host = addr.substring(0, colon).trim();
            int port = Integer.parseInt(addr.substring(colon + 1).trim());
            if (host.isEmpty() || port <= 0 || port > 65535) return null;
            InetSocketAddress socket = type == Proxy.Type.SOCKS ? InetSocketAddress.createUnresolved(host, port) : new InetSocketAddress(host, port);
            return new Proxy(type, socket);
        } catch (Exception e) {
            return null;
        }
    }

    public static String userInfo(String addr) {
        if (addr == null) return null;
        addr = addr.trim();
        int scheme = addr.indexOf("://");
        if (scheme > 0) addr = addr.substring(scheme + 3);
        int at = addr.lastIndexOf('@');
        if (at <= 0) return null;
        String info = addr.substring(0, at).trim();
        return info.contains(":") ? info : null;
    }

    public static boolean isValid(String addr) {
        return create(addr) != null;
    }
}
