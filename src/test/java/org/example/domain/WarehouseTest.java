package org.example.domain;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class WarehouseTest {

    @Test
    void shouldNotLoseConcurrentDeposits() throws InterruptedException {
        Warehouse warehouse = new Warehouse();
        int threads = 100;
        int perThread = 50;

        runConcurrently(threads, () -> {
            for (int i = 0; i < perThread; i++) {
                warehouse.deposit("buckwheat", 1);
            }
        });

        assertThat(warehouse.getQuantity("buckwheat")).isEqualTo(threads * perThread);
    }

    @Test
    void shouldNotOverdrawOnConcurrentWithdraw() throws InterruptedException {
        Warehouse warehouse = new Warehouse();
        warehouse.deposit("rice", 100);
        AtomicInteger succeeded = new AtomicInteger();

        runConcurrently(200, () -> {
            if (warehouse.withdraw("rice", 1)) {
                succeeded.incrementAndGet();
            }
        });

        assertThat(succeeded.get()).isEqualTo(100);
        assertThat(warehouse.getQuantity("rice")).isZero();
    }

    private static void runConcurrently(int threads, Runnable task) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    task.run();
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
    }
}
