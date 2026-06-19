package org.example.db;

import org.example.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ProductServiceTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private ProductService service;

    @BeforeEach
    void setUp() {
        Database database = Database.inMemory("product_test_" + SEQUENCE.incrementAndGet());
        database.initSchema();
        service = new ProductService(database);
    }

    private void seed() {
        service.create(new Product("buckwheat", "cereal", 100, 5));
        service.create(new Product("rice", "cereal", 50, 10));
        service.create(new Product("salt", "spice", 200, 1));
        service.create(new Product("sugar", "spice", 0, 20));
    }

    @Test
    void shouldCreateAndReadProduct() {
        Product created = service.create(new Product("buckwheat", "cereal", 100, 5));
        assertThat(created.id).isPositive();

        Optional<Product> read = service.read(created.id);
        assertThat(read).isPresent();
        assertThat(read.get().name).isEqualTo("buckwheat");
        assertThat(read.get().category).isEqualTo("cereal");
        assertThat(read.get().quantity).isEqualTo(100);
        assertThat(read.get().price).isEqualTo(5);
    }

    @Test
    void shouldUpdateProduct() {
        Product created = service.create(new Product("rice", "cereal", 50, 10));
        created.quantity = 80;
        created.price = 12;

        assertThat(service.update(created)).isTrue();
        assertThat(service.read(created.id)).get()
                .extracting(p -> p.quantity, p -> p.price)
                .containsExactly(80, 12L);
    }

    @Test
    void shouldDeleteProduct() {
        Product created = service.create(new Product("salt", "spice", 200, 1));

        assertThat(service.delete(created.id)).isTrue();
        assertThat(service.read(created.id)).isEmpty();
        assertThat(service.delete(created.id)).isFalse();
    }

    @Test
    void shouldSearchByName() {
        seed();
        List<Product> result = service.search(ProductFilter.create().name("rice"));
        assertThat(result).extracting(p -> p.name).containsExactly("rice");
    }

    @Test
    void shouldSearchByCategory() {
        seed();
        List<Product> result = service.search(ProductFilter.create().category("spice"));
        assertThat(result).extracting(p -> p.name).containsExactly("salt", "sugar");
    }

    @Test
    void shouldSearchByPriceGreaterThanThree() {
        seed();
        List<Product> result = service.search(ProductFilter.create().minPrice(4L));
        assertThat(result).extracting(p -> p.name).containsExactly("buckwheat", "rice", "sugar");
    }

    @Test
    void shouldSearchByQuantityRange() {
        seed();
        List<Product> result = service.search(
                ProductFilter.create().minQuantity(50).maxQuantity(150));
        assertThat(result).extracting(p -> p.name).containsExactly("buckwheat", "rice");
    }

    @Test
    void shouldSearchByDynamicCombinationOfFilters() {
        seed();
        List<Product> result = service.search(
                ProductFilter.create().category("cereal").minPrice(8L));
        assertThat(result).extracting(p -> p.name).containsExactly("rice");
    }

    @Test
    void shouldPaginateResults() {
        seed();
        List<Product> page0 = service.search(ProductFilter.create().size(2).page(0));
        List<Product> page1 = service.search(ProductFilter.create().size(2).page(1));

        assertThat(page0).extracting(p -> p.name).containsExactly("buckwheat", "rice");
        assertThat(page1).extracting(p -> p.name).containsExactly("salt", "sugar");
    }

    @Test
    void shouldCountWithFilter() {
        seed();
        assertThat(service.count(ProductFilter.create().category("spice"))).isEqualTo(2);
        assertThat(service.count(ProductFilter.create())).isEqualTo(4);
    }

    @Test
    void shouldDepositConcurrentlyWithoutRace() throws InterruptedException {
        int threads = 50;
        int perThread = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                try {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        service.deposit("buckwheat", 1);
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

        assertThat(service.getQuantity("buckwheat")).isEqualTo(threads * perThread);
    }
}
