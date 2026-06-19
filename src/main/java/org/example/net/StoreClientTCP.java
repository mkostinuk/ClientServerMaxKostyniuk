package org.example.net;

import org.example.codec.Decoder;
import org.example.codec.Encoder;
import org.example.domain.Packet;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;


public class StoreClientTCP implements AutoCloseable {

    private final String host;
    private final int port;
    private final Encoder encoder = new Encoder();
    private final Decoder decoder = new Decoder();

    private final int connectTimeoutMs;
    private final long initialBackoffMs;
    private final long maxBackoffMs;

    private Socket socket;
    private DataInputStream in;
    private OutputStream out;
    private volatile boolean closed;

    public StoreClientTCP(String host, int port) {
        this(host, port, 1000, 100, 2000);
    }

    public StoreClientTCP(String host, int port, int connectTimeoutMs,
                          long initialBackoffMs, long maxBackoffMs) {
        this.host = host;
        this.port = port;
        this.connectTimeoutMs = connectTimeoutMs;
        this.initialBackoffMs = initialBackoffMs;
        this.maxBackoffMs = maxBackoffMs;
    }

    public synchronized Packet send(Packet request) throws InterruptedException {
        byte[] frame = encoder.encode(request);
        ensureConnected();
        while (!closed) {
            try {
                Framing.write(out, frame);
                return decoder.decode(Framing.read(in));
            } catch (IOException e) {
                disconnect();
                ensureConnected();
            }
        }
        throw new IllegalStateException("client closed");
    }

    private void ensureConnected() throws InterruptedException {
        if (socket != null && socket.isConnected() && !socket.isClosed()) {
            return;
        }
        long backoff = initialBackoffMs;
        while (!closed) {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), connectTimeoutMs);
                socket = s;
                in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                out = new BufferedOutputStream(s.getOutputStream());
                return;
            } catch (IOException e) {
                Thread.sleep(backoff);
                backoff = Math.min(backoff * 2, maxBackoffMs);
            }
        }
    }

    private void disconnect() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        socket = null;
        in = null;
        out = null;
    }

    @Override
    public void close() {
        closed = true;
        disconnect();
    }
}
