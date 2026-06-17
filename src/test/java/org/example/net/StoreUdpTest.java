package org.example.net;

import org.example.codec.Encoder;
import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;
import org.example.domain.StoreService;
import org.example.domain.Warehouse;
import org.junit.jupiter.api.Test;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class StoreUdpTest {

    private static Packet deposit(long packetId, int amount) {
        return new Packet((byte) 1, packetId,
                new Message(CommandType.DEPOSIT.code(), 1, "cereal;buckwheat;" + amount));
    }

    @Test
    void shouldServeManyClientsConcurrently() throws Exception {
        Warehouse warehouse = new Warehouse();
        StoreServerUDP server = new StoreServerUDP(0, new StoreService(warehouse));
        server.start();
        int port = server.port();

        int clients = 5;
        int perClient = 30;
        ExecutorService pool = Executors.newFixedThreadPool(clients);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(clients);

        for (int c = 0; c < clients; c++) {
            pool.submit(() -> {
                try (StoreClientUDP client = new StoreClientUDP("localhost", port)) {
                    start.await();
                    for (int i = 0; i < perClient; i++) {
                        assertThat(client.send(deposit(i, 1)).bMsq.message).isEqualTo("OK");
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        pool.shutdownNow();
        server.close();

        assertThat(warehouse.getQuantity("buckwheat")).isEqualTo(clients * perClient);
    }

    @Test
    void shouldRetransmitWhenDatagramsAreLost() throws Exception {
        Warehouse warehouse = new Warehouse();
        StoreServerUDP server = new StoreServerUDP(0, new StoreService(warehouse), 2);
        server.start();

        try (StoreClientUDP client = new StoreClientUDP("localhost", server.port(), 200, 5)) {
            assertThat(client.send(deposit(1, 1)).bMsq.message).isEqualTo("OK");
        }

        assertThat(warehouse.getQuantity("buckwheat")).isEqualTo(1);
        server.close();
    }

    @Test
    void shouldDeduplicateRetransmittedRequest() throws Exception {
        Warehouse warehouse = new Warehouse();
        StoreServerUDP server = new StoreServerUDP(0, new StoreService(warehouse));
        server.start();

        byte[] frame = new Encoder().encode(deposit(7, 5));
        InetAddress target = InetAddress.getByName("localhost");

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(1000);
            socket.send(new DatagramPacket(frame, frame.length, target, server.port()));
            socket.send(new DatagramPacket(frame, frame.length, target, server.port()));
            receive(socket);
            receive(socket);
        }

        assertThat(warehouse.getQuantity("buckwheat")).isEqualTo(5);
        server.close();
    }

    private static void receive(DatagramSocket socket) throws Exception {
        byte[] buffer = new byte[4096];
        socket.receive(new DatagramPacket(buffer, buffer.length));
    }
}
