package com.github.catvod.net;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.SocketAddress;
import java.util.regex.Pattern;

import javax.net.SocketFactory;

/**
 * Patch: SOCKS5 client implemented on top of a plain socket. Android's libcore
 * SocksSocketImpl (used by java.net.Socket(Proxy)) proved unreliable on Android 6,
 * so OkHttp's Direct route is paired with this SocketFactory instead: the socket
 * connects to the SOCKS server, performs the version/method negotiation and the
 * optional RFC 1929 username/password authentication, then issues CONNECT for the
 * real destination. Hostnames are forwarded to the proxy un-resolved (socks5h),
 * which keeps DNS on the proxy side and away from local pollution.
 */
public class SocksSocketFactory extends SocketFactory {

    private static final Pattern IPV4 = Pattern.compile("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}");

    private final InetSocketAddress proxy;
    private final String user;
    private final String pass;

    public SocksSocketFactory(Proxy proxy, String auth) {
        InetSocketAddress addr = (InetSocketAddress) proxy.address();
        this.proxy = addr.isUnresolved() ? new InetSocketAddress(addr.getHostString(), addr.getPort()) : addr;
        if (auth != null && auth.contains(":")) {
            String[] up = auth.split(":", 2);
            this.user = up[0];
            this.pass = up[1];
        } else {
            this.user = null;
            this.pass = null;
        }
    }

    @Override
    public Socket createSocket() {
        return new TunnelSocket();
    }

    @Override
    public Socket createSocket(String host, int port) throws IOException {
        Socket socket = new TunnelSocket();
        socket.connect(new InetSocketAddress(host, port));
        return socket;
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
        return createSocket(host, port);
    }

    @Override
    public Socket createSocket(InetAddress host, int port) throws IOException {
        Socket socket = new TunnelSocket();
        socket.connect(new InetSocketAddress(host, port));
        return socket;
    }

    @Override
    public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
        return createSocket(address.getHostAddress(), port);
    }

    private class TunnelSocket extends Socket {

        private InetSocketAddress target;

        @Override
        public void connect(SocketAddress endpoint, int timeout) throws IOException {
            if (!(endpoint instanceof InetSocketAddress)) throw new IOException("Unsupported endpoint " + endpoint);
            this.target = (InetSocketAddress) endpoint;
            super.connect(proxy, timeout);
            handshake(timeout);
        }

        private void handshake(int timeout) throws IOException {
            setTcpNoDelay(true);
            setSoTimeout(timeout);
            InputStream in = getInputStream();
            OutputStream out = getOutputStream();
            boolean useAuth = user != null && pass != null;
            out.write(new byte[]{0x05, 0x01, (byte) (useAuth ? 0x02 : 0x00)});
            out.flush();
            byte[] greet = read(in, 2);
            if (greet[0] != 0x05) throw new IOException("SOCKS: unsupported version 0x" + Integer.toHexString(greet[0] & 0xFF));
            if (greet[1] == 0x02 && useAuth) {
                byte[] u = user.getBytes();
                byte[] p = pass.getBytes();
                ByteArrayOutputStream req = new ByteArrayOutputStream();
                req.write(0x01);
                req.write(u.length);
                req.write(u);
                req.write(p.length);
                req.write(p);
                out.write(req.toByteArray());
                out.flush();
                byte[] reply = read(in, 2);
                if (reply[1] != 0x00) throw new IOException("SOCKS: authentication failed");
            } else if (greet[1] != 0x00) {
                throw new IOException("SOCKS: no acceptable auth method 0x" + Integer.toHexString(greet[1] & 0xFF));
            }
            out.write(connectRequest());
            out.flush();
            byte[] head = read(in, 4);
            if (head[1] != 0x00) throw new IOException("SOCKS: connect failed 0x" + Integer.toHexString(head[1] & 0xFF));
            int skip;
            if (head[3] == 0x01) skip = 4;
            else if (head[3] == 0x04) skip = 16;
            else skip = in.read();
            if (skip > 0) read(in, skip + 2);
        }

        private byte[] connectRequest() throws IOException {
            ByteArrayOutputStream req = new ByteArrayOutputStream();
            String host = target.getHostName();
            req.write(0x05);
            req.write(0x01);
            req.write(0x00);
            if (IPV4.matcher(host).matches()) {
                req.write(0x01);
                req.write(InetAddress.getByName(host).getAddress());
            } else if (host.contains(":")) {
                req.write(0x04);
                req.write(InetAddress.getByName(host).getAddress());
            } else {
                byte[] d = host.getBytes();
                req.write(0x03);
                req.write(d.length);
                req.write(d);
            }
            int port = target.getPort();
            req.write((port >> 8) & 0xFF);
            req.write(port & 0xFF);
            return req.toByteArray();
        }

        private byte[] read(InputStream in, int len) throws IOException {
            byte[] data = new byte[len];
            int off = 0;
            while (off < len) {
                int n = in.read(data, off, len - off);
                if (n < 0) throw new IOException("SOCKS: connection closed during handshake");
                off += n;
            }
            return data;
        }
    }
}
