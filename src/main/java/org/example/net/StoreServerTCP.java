package org.example.net;

import org.example.domain.StoreService;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class StoreServerTCP implements AutoCloseable {

    private final int port;
    private final RequestHandler handler;
    private final ExecutorService connections;
    private final Set<Socket> activeConnections = ConcurrentHashMap.newKeySet();

    private ServerSocket serverSocket;
    private Thread acceptThread;
    private volatile boolean running;

    public StoreServerTCP(int port, StoreService service) {
        this(port, service, 16);
    }

    public StoreServerTCP(int port, StoreService service, int maxConnections) {
        this.port = port;
        this.handler = new RequestHandler(service);
        this.connections = Executors.newFixedThreadPool(maxConnections);
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(port));
        running = true;
        acceptThread = new Thread(this::acceptLoop, "tcp-accept");
        acceptThread.start();
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                connections.submit(() -> handleConnection(socket));
            } catch (IOException e) {
                if (running) {
                    System.err.println("TCP accept: " + e.getMessage());
                }
                return;
            }
        }
    }

    private void handleConnection(Socket socket) {
        activeConnections.add(socket);
        try (socket;
             DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
             OutputStream out = new BufferedOutputStream(socket.getOutputStream())) {
            while (running) {
                byte[] request = Framing.read(in);
                Framing.write(out, handler.handle(request));
            }
        } catch (IOException e) {
        } finally {
            activeConnections.remove(socket);
        }
    }

    @Override
    public void close() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        for (Socket socket : activeConnections) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
        connections.shutdownNow();
    }
}
