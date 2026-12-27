package com.fongmi.android.tv.utils;

import com.fongmi.android.tv.Setting;
import com.github.catvod.net.OkHttp;
import com.github.catvod.net.ProxySpec;

public class ProxyUtil {

    // Patch: user-configured manual proxy. Address formats:
    //   http://[user:pass@]host:port
    //   socks://[user:pass@]host:port   (socks5:// accepted too)
    //   ss://[method:]password@host:port  (Shadowsocks AEAD, method defaults to aes-256-gcm)
    // http is the default scheme when omitted. HTTP uses OkHttp's native 407
    // authenticator; SOCKS/SS tunnel through the custom SocketFactories in the
    // catvod module (Android 6's JDK SOCKS support is broken, and plaintext proxy
    // handshakes are fingerprinted by some middleboxes, hence SS support).
    public static void apply() {
        ProxySpec spec = create(Setting.getProxyAddr());
        OkHttp.setProxy(false, Setting.isProxyVod() ? spec : null);
        OkHttp.setProxy(true, Setting.isProxyPlay() ? spec : null);
    }

    public static ProxySpec create(String addr) {
        if (addr == null || addr.trim().isEmpty()) return null;
        addr = addr.trim();
        int type = ProxySpec.HTTP;
        int scheme = addr.indexOf("://");
        if (scheme > 0) {
            String s = addr.substring(0, scheme).toLowerCase();
            if (s.equals("socks") || s.equals("socks5")) {
                type = ProxySpec.SOCKS;
            } else if (s.equals("ss")) {
                type = ProxySpec.SS;
            } else if (!s.equals("http")) {
                return null;
            }
            addr = addr.substring(scheme + 3);
        }
        String user = null;
        String pass = null;
        int at = addr.lastIndexOf('@');
        if (at >= 0) {
            String info = addr.substring(0, at).trim();
            int colon = info.indexOf(':');
            if (type == ProxySpec.SS) {
                if (colon > 0) {
                    user = info.substring(0, colon).trim();
                    pass = info.substring(colon + 1);
                } else {
                    user = "aes-256-gcm";
                    pass = info;
                }
            } else if (colon > 0) {
                user = info.substring(0, colon).trim();
                pass = info.substring(colon + 1);
            }
            addr = addr.substring(at + 1);
        }
        int colon = addr.lastIndexOf(':');
        if (colon <= 0 || colon == addr.length() - 1) return null;
        try {
            String host = addr.substring(0, colon).trim();
            int port = Integer.parseInt(addr.substring(colon + 1).trim());
            if (host.isEmpty() || port <= 0 || port > 65535) return null;
            if (type == ProxySpec.SS) {
                if (user == null || pass == null || pass.isEmpty()) return null;
                return new ProxySpec(ProxySpec.SS, host, port, user, pass);
            }
            return new ProxySpec(type, host, port, user, pass);
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isValid(String addr) {
        return create(addr) != null;
    }
}
