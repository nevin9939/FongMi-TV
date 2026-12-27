package com.github.catvod.net;

import androidx.annotation.NonNull;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.List;

import okhttp3.Dns;

public class SocksDns implements Dns {

    // SOCKS routing is handled by SocksSocketFactory, which sends the hostname to the
    // proxy for remote resolution (socks5h style). OkHttp still demands a resolved
    // InetAddress for route planning, so we hand back a placeholder address from the
    // 198.18.0.0/15 benchmark range while keeping the original hostname attached.
    @NonNull
    @Override
    public List<InetAddress> lookup(@NonNull String hostname) throws UnknownHostException {
        try {
            return Collections.singletonList(InetAddress.getByAddress(hostname, new byte[]{(byte) 198, 18, 0, 1}));
        } catch (Exception e) {
            throw new UnknownHostException(hostname);
        }
    }
}
