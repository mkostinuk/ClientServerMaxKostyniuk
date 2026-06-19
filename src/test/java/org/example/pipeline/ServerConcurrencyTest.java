package org.example.pipeline;

import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class ServerConcurrencyTest {

    @Test
    void shouldProcessConcurrentDepositsThroughPipeline() throws InterruptedException {
        Server server = new Server(0, 2, 4, 3, 5);
        server.start();

        int threads = 50;
        int perThread = 20;
        ExecutorService clients = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        for (int t = 0; t < threads; t++) {
            clients.submit(() -> {
                try {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        server.submit(new Packet((byte) 1, i,
                                new Message(CommandType.DEPOSIT.code(), 1, "cereal;buckwheat;1")));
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
        clients.shutdownNow();

        server.stop();

        assertThat(server.inventory().getQuantity("buckwheat")).isEqualTo(threads * perThread);
    }

    @Test
    void shouldShutDownCleanlyWithFakeReceivers() {
        Server server = new Server(2, 2, 4, 3, 5);
        server.start();

        assertThatCode(() -> {
            Thread.sleep(200);
            server.stop();
        }).doesNotThrowAnyException();
    }
}
