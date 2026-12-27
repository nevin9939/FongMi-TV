package com.github.catvod.net;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.SocketAddress;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.SocketFactory;

/**
 * Patch: Shadowsocks AEAD TCP client (e.g. aes-256-gcm) implemented over a plain
 * socket. On connect it opens TCP to the SS server, sends a random salt, derives
 * the session subkey (EVP_BytesToKey master key + HKDF-SHA1 "ss-subkey"), then
 * tunnels the target address as the first AEAD chunk. All payload bytes flow in
 * AEAD chunks: [len(2) + tag(16)] [payload + tag(16)], nonces starting at the
 * first 12 bytes of the salt and incrementing little-endian per direction.
 * The hostname is forwarded un-resolved so DNS happens on the SS server, keeping
 * encrypted traffic away from plaintext proxy fingerprinting.
 */
public class SsSocketFactory extends SocketFactory {

    private static final int KEY_LEN = 32;    // aes-256-gcm
    private static final int SALT_LEN = 32;
    private static final int NONCE_LEN = 12;
    private static final int TAG_LEN = 16;
    private static final int MAX_CHUNK = 0x3FFF;
    private static final byte[] SUBKEY_INFO = "ss-subkey".getBytes();
    private static final Pattern IPV4 = Pattern.compile("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}");

    private final String serverHost;
    private final int serverPort;
    private final String password;

    public SsSocketFactory(ProxySpec spec) {
        this.serverHost = spec.host;
        this.serverPort = spec.port;
        this.password = spec.pass;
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
        private byte[] subkey;
        private byte[] nonceEnc;
        private byte[] nonceDec;
        private SsIn in;
        private SsOut out;

        @Override
        public void connect(SocketAddress endpoint, int timeout) throws IOException {
            if (!(endpoint instanceof InetSocketAddress)) throw new IOException("Unsupported endpoint " + endpoint);
            this.target = (InetSocketAddress) endpoint;
            // Resolve the SS server here: Socket.connect does not resolve unresolved
            // addresses on all platforms (desktop JDKs throw UnknownHostException).
            super.connect(new InetSocketAddress(InetAddress.getByName(serverHost), serverPort), timeout);
            setSoTimeout(timeout);
            handshake();
        }

        private void handshake() throws IOException {
            byte[] master = evpBytesToKey(password);
            byte[] salt = new byte[SALT_LEN];
            new SecureRandom().nextBytes(salt);
            subkey = hkdfSha1(master, salt, SUBKEY_INFO, KEY_LEN);
            nonceEnc = new byte[NONCE_LEN];
            nonceDec = new byte[NONCE_LEN];
            System.arraycopy(salt, 0, nonceEnc, 0, NONCE_LEN);
            System.arraycopy(salt, 0, nonceDec, 0, NONCE_LEN);
            OutputStream rawOut = super.getOutputStream();
            rawOut.write(salt);
            rawOut.flush();
            writeChunk(targetAddress(target));
            in = new SsIn(super.getInputStream());
            out = new SsOut(rawOut);
        }

        private byte[] targetAddress(InetSocketAddress t) throws IOException {
            ByteArrayOutputStream req = new ByteArrayOutputStream();
            String host = t.getHostName();
            int port = t.getPort();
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
            req.write((port >> 8) & 0xFF);
            req.write(port & 0xFF);
            return req.toByteArray();
        }

        private void writeChunk(byte[] payload) throws IOException {
            OutputStream rawOut = super.getOutputStream();
            int off = 0;
            while (off < payload.length) {
                int n = Math.min(MAX_CHUNK, payload.length - off);
                rawOut.write(crypt(new byte[]{(byte) ((n >> 8) & 0xFF), (byte) (n & 0xFF)}, nonceEnc));
                byte[] part = Arrays.copyOfRange(payload, off, off + n);
                rawOut.write(crypt(part, nonceEnc));
                off += n;
            }
            rawOut.flush();
        }

        private byte[] crypt(byte[] data, byte[] nonce) throws IOException {
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(subkey, "AES"), new GCMParameterSpec(TAG_LEN * 8, nonce));
                byte[] result = cipher.doFinal(data);
                increment(nonce);
                return result;
            } catch (Exception e) {
                throw new IOException("SS: cipher error " + e.getMessage(), e);
            }
        }

        private byte[] decrypt(byte[] data, byte[] nonce) throws IOException {
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(subkey, "AES"), new GCMParameterSpec(TAG_LEN * 8, nonce));
                byte[] result = cipher.doFinal(data);
                increment(nonce);
                return result;
            } catch (Exception e) {
                throw new IOException("SS: cipher error " + e.getMessage(), e);
            }
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return in == null ? super.getInputStream() : in;
        }

        @Override
        public OutputStream getOutputStream() throws IOException {
            return out == null ? super.getOutputStream() : out;
        }

        private byte[] readExact(InputStream input, int len) throws IOException {
            byte[] data = new byte[len];
            int off = 0;
            while (off < len) {
                int n = input.read(data, off, len - off);
                if (n < 0) throw new EOFException("SS: connection closed");
                off += n;
            }
            return data;
        }

        private class SsIn extends InputStream {

            private final InputStream raw;
            private byte[] buf;
            private int pos;
            private int limit;

            private SsIn(InputStream raw) {
                this.raw = raw;
            }

            private boolean load() throws IOException {
                byte[] header = readExact(raw, 2 + TAG_LEN);
                byte[] lenPlain = decrypt(header, nonceDec);
                int len = ((lenPlain[0] & 0xFF) << 8) | (lenPlain[1] & 0xFF);
                if (len == 0) return false;
                byte[] data = readExact(raw, len + TAG_LEN);
                buf = decrypt(data, nonceDec);
                pos = 0;
                limit = buf.length;
                return true;
            }

            @Override
            public int read() throws IOException {
                if (pos >= limit && !load()) return -1;
                return buf[pos++] & 0xFF;
            }

            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                if (len == 0) return 0;
                while (pos >= limit) if (!load()) return -1;
                int n = Math.min(len, limit - pos);
                System.arraycopy(buf, pos, b, off, n);
                pos += n;
                return n;
            }
        }

        private class SsOut extends OutputStream {

            private final OutputStream raw;

            private SsOut(OutputStream raw) {
                this.raw = raw;
            }

            private void chunk(byte[] payload, int off, int len) throws IOException {
                raw.write(crypt(new byte[]{(byte) ((len >> 8) & 0xFF), (byte) (len & 0xFF)}, nonceEnc));
                raw.write(crypt(Arrays.copyOfRange(payload, off, off + len), nonceEnc));
            }

            @Override
            public void write(int b) throws IOException {
                chunk(new byte[]{(byte) b}, 0, 1);
                raw.flush();
            }

            @Override
            public void write(byte[] b, int off, int len) throws IOException {
                int sent = 0;
                while (sent < len) {
                    int n = Math.min(MAX_CHUNK, len - sent);
                    chunk(b, off + sent, n);
                    sent += n;
                }
                raw.flush();
            }
        }
    }

    private static void increment(byte[] nonce) {
        for (int i = 0; i < nonce.length; i++) {
            if (++nonce[i] != 0) break;
        }
    }

    private static byte[] evpBytesToKey(String password) throws IOException {
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            byte[] pw = password.getBytes();
            byte[] prev = new byte[0];
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            while (out.size() < KEY_LEN) {
                md5.reset();
                md5.update(prev);
                md5.update(pw);
                prev = md5.digest();
                out.write(prev);
            }
            return Arrays.copyOf(out.toByteArray(), KEY_LEN);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("SS: key derivation failed", e);
        }
    }

    private static byte[] hkdfSha1(byte[] ikm, byte[] salt, byte[] info, int len) throws IOException {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(salt, "HmacSHA1"));
            byte[] prk = mac.doFinal(ikm);
            ByteArrayOutputStream okm = new ByteArrayOutputStream();
            byte[] t = new byte[0];
            for (int i = 1; okm.size() < len; i++) {
                mac.init(new SecretKeySpec(prk, "HmacSHA1"));
                mac.update(t);
                mac.update(info);
                mac.update((byte) i);
                t = mac.doFinal();
                okm.write(t);
            }
            return Arrays.copyOf(okm.toByteArray(), len);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("SS: subkey derivation failed", e);
        }
    }
}
