package org.example.net;

import org.example.domain.StoreService;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class StoreServerUDP implements AutoCloseable {

    private static final int MAX_DATAGRAM = 4096;
    private static final int PKT_ID_OFFSET = 2;
    private static final int MAX_CACHE_ENTRIES = 100_000;

    private final int port;
    private final RequestHandler handler;
    private final ExecutorService workers;
    private final Map<String, byte[]> processed = new ConcurrentHashMap<>();
    private final AtomicInteger simulatedLosses;

    private DatagramSocket socket;
    private Thread receiveThread;
    private volatile boolean running;

    public StoreServerUDP(int port, StoreService service) {
        this(port, service, 0);
    }

    public StoreServerUDP(int port, StoreService service, int simulatedInitialLosses) {
        this.port = port;
        this.handler = new RequestHandler(service);
        this.workers = Executors.newFixedThreadPool(16);
        this.simulatedLosses = new AtomicInteger(simulatedInitialLosses);
    }

    public void start() throws SocketException {
        socket = new DatagramSocket(port);
        running = true;
        receiveThread = new Thread(this::receiveLoop, "udp-receive");
        receiveThread.start();
    }

    public int port() {
        return socket.getLocalPort();
    }

    private void receiveLoop() {
        while (running) {
            try {
                byte[] buffer = new byte[MAX_DATAGRAM];
                DatagramPacket datagram = new DatagramPacket(buffer, buffer.length);
                socket.receive(datagram);
                if (simulatedLosses.get() > 0) {
                    simulatedLosses.decrementAndGet();
                    continue;
                }
                byte[] data = Arrays.copyOf(datagram.getData(), datagram.getLength());
                InetAddress address = datagram.getAddress();
                int senderPort = datagram.getPort();
                workers.submit(() -> process(data, address, senderPort));
            } catch (IOException e) {
                if (running) {
                    System.err.println("UDP receive: " + e.getMessage());
                }
                return;
            }
        }
    }

    private void process(byte[] data, InetAddress address, int senderPort) {
        try {
            String key = address.getHostAddress() + ":" + senderPort + ":" + readPacketId(data);
            if (processed.size() > MAX_CACHE_ENTRIES) {
                processed.clear();
            }
            byte[] response = processed.computeIfAbsent(key, k -> handler.handle(data));
            socket.send(new DatagramPacket(response, response.length, address, senderPort));
        } catch (RuntimeException | IOException e) {
            System.err.println("UDP process: " + e.getMessage());
        }
    }

    private static long readPacketId(byte[] data) {
        return ByteBuffer.wrap(data, PKT_ID_OFFSET, 8).getLong();
    }

    @Override
    public void close() {
        running = false;
        if (socket != null) {
            socket.close();
        }
        workers.shutdownNow();
    }
}
