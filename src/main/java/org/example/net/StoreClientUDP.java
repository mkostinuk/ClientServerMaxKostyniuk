package org.example.net;

import org.example.codec.Decoder;
import org.example.codec.Encoder;
import org.example.domain.Packet;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Arrays;

public class StoreClientUDP implements AutoCloseable {

    private static final int MAX_DATAGRAM = 4096;

    private final InetAddress address;
    private final int port;
    private final int timeoutMs;
    private final int maxRetries;
    private final Encoder encoder = new Encoder();
    private final Decoder decoder = new Decoder();
    private final DatagramSocket socket;

    public StoreClientUDP(String host, int port) throws SocketException, UnknownHostException {
        this(host, port, 300, 5);
    }

    public StoreClientUDP(String host, int port, int timeoutMs, int maxRetries)
            throws SocketException, UnknownHostException {
        this.address = InetAddress.getByName(host);
        this.port = port;
        this.timeoutMs = timeoutMs;
        this.maxRetries = maxRetries;
        this.socket = new DatagramSocket();
        this.socket.setSoTimeout(timeoutMs);
    }

    public Packet send(Packet request) throws IOException {
        byte[] requestBytes = encoder.encode(request);
        long packetId = request.bPktId;
        DatagramPacket outgoing =
                new DatagramPacket(requestBytes, requestBytes.length, address, port);

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            socket.send(outgoing);
            try {
                Packet response = awaitResponse(packetId);
                if (response != null) {
                    return response;
                }
            } catch (SocketTimeoutException timeout) {
                continue;
            }
        }
        throw new IOException("no response after " + maxRetries + " retries");
    }

    private Packet awaitResponse(long packetId) throws IOException {
        long deadline = System.nanoTime() + (long) timeoutMs * 1_000_000;
        while (System.nanoTime() < deadline) {
            byte[] buffer = new byte[MAX_DATAGRAM];
            DatagramPacket incoming = new DatagramPacket(buffer, buffer.length);
            socket.receive(incoming);
            byte[] data = Arrays.copyOf(incoming.getData(), incoming.getLength());
            try {
                Packet response = decoder.decode(data);
                if (response.bPktId == packetId) {
                    return response;
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        throw new SocketTimeoutException();
    }

    @Override
    public void close() {
        socket.close();
    }
}
