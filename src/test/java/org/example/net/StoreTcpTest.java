package org.example.net;

import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;
import org.example.domain.StoreService;
import org.example.domain.Warehouse;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class StoreTcpTest {

    private static Packet deposit(int amount) {
        return new Packet((byte) 1, 1L,
                new Message(CommandType.DEPOSIT.code(), 1, "cereal;buckwheat;" + amount));
    }

    @Test
    void shouldServeManyClientsConcurrently() throws Exception {
        Warehouse warehouse = new Warehouse();
        StoreServerTCP server = new StoreServerTCP(0, new StoreService(warehouse));
        server.start();
        int port = server.port();

        int clients = 5;
        int perClient = 40;
        ExecutorService pool = Executors.newFixedThreadPool(clients);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(clients);

        for (int c = 0; c < clients; c++) {
            pool.submit(() -> {
                try (StoreClientTCP client = new StoreClientTCP("localhost", port)) {
                    start.await();
                    for (int i = 0; i < perClient; i++) {
                        Packet response = client.send(deposit(1));
                        assertThat(response.bMsq.message).isEqualTo("OK");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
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
    void shouldReconnectAfterServerDropsAndResendRequest() throws Exception {
        int port = freePort();
        StoreService service = new StoreService(new Warehouse());

        StoreServerTCP server1 = new StoreServerTCP(port, service);
        server1.start();

        StoreClientTCP client = new StoreClientTCP("localhost", port, 500, 50, 200);
        assertThat(client.send(deposit(1)).bMsq.message).isEqualTo("OK");

        server1.close();

        ExecutorService pool = Executors.newSingleThreadExecutor();
        Future<Packet> pending = pool.submit(() -> client.send(deposit(1)));
        Thread.sleep(300);
        assertThat(pending.isDone()).isFalse();

        StoreServerTCP server2 = new StoreServerTCP(port, service);
        server2.start();

        assertThat(pending.get(10, TimeUnit.SECONDS).bMsq.message).isEqualTo("OK");

        client.close();
        server2.close();
        pool.shutdownNow();
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
