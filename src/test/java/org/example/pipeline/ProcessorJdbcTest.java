package org.example.pipeline;

import org.example.db.Database;
import org.example.db.ProductFilter;
import org.example.db.ProductService;
import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;
import org.example.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessorJdbcTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private ProductService service;
    private Processor processor;

    @BeforeEach
    void setUp() {
        Database database = Database.inMemory("processor_jdbc_" + SEQUENCE.incrementAndGet());
        database.initSchema();
        service = new ProductService(database);
        processor = new Processor(null, null, service, null);
    }

    private static Packet command(CommandType type, String body) {
        return new Packet((byte) 1, 1L, new Message(type.code(), 1, body));
    }

    @Test
    void shouldPersistDepositThroughProcessor() {
        Packet response = processor.process(command(CommandType.DEPOSIT, "cereal;buckwheat;30"));

        assertThat(response.bMsq.message).isEqualTo("OK");
        assertThat(service.getQuantity("buckwheat")).isEqualTo(30);
    }

    @Test
    void shouldAddProductSetPriceAndSearchThroughProcessor() {
        assertThat(processor.process(command(CommandType.ADD_PRODUCT, "spice;salt"))
                .bMsq.message).isEqualTo("OK");
        assertThat(processor.process(command(CommandType.DEPOSIT, "spice;salt;200"))
                .bMsq.message).isEqualTo("OK");
        assertThat(processor.process(command(CommandType.SET_PRICE, "spice;salt;7"))
                .bMsq.message).isEqualTo("OK");

        List<Product> found = service.search(
                ProductFilter.create().category("spice").minPrice(5L));
        assertThat(found).extracting(p -> p.name).containsExactly("salt");
        assertThat(found.get(0).quantity).isEqualTo(200);
        assertThat(found.get(0).price).isEqualTo(7);
    }

    @Test
    void shouldReportQuantityThroughProcessor() {
        processor.process(command(CommandType.DEPOSIT, "cereal;rice;15"));

        Packet response = processor.process(command(CommandType.GET_QUANTITY, ";rice;"));

        assertThat(response.bMsq.message).isEqualTo("OK 15");
    }
}
