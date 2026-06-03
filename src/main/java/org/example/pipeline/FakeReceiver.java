package org.example.pipeline;

import org.example.codec.Encoder;
import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;

import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;


public class FakeReceiver implements Receiver {

    private static final String[] GROUPS = {"cereal", "spice"};
    private static final String[] PRODUCTS = {"buckwheat", "rice", "sugar", "salt"};

    private final byte source;
    private final BlockingQueue<byte[]> out;
    private final Encoder encoder;
    private final Random random = new Random();
    private final AtomicLong packetId = new AtomicLong();

    private volatile boolean running = true;

    public FakeReceiver(byte source, BlockingQueue<byte[]> out, Encoder encoder) {
        this.source = source;
        this.out = out;
        this.encoder = encoder;
    }

    @Override
    public void run() {
        while (running) {
            receiveMessage();
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Override
    public void receiveMessage() {
        CommandType type = CommandType.values()[random.nextInt(CommandType.values().length)];
        String group = GROUPS[random.nextInt(GROUPS.length)];
        String product = PRODUCTS[random.nextInt(PRODUCTS.length)];
        int value = 1 + random.nextInt(100);

        String body = switch (type) {
            case GET_QUANTITY -> ";" + product + ";";
            case WITHDRAW, DEPOSIT, SET_PRICE -> group + ";" + product + ";" + value;
            case ADD_GROUP -> group + ";;";
            case ADD_PRODUCT -> group + ";" + product + ";";
        };

        Packet packet = new Packet(source, packetId.incrementAndGet(),
                new Message(type.code(), random.nextInt(1000), body));
        try {
            out.put(encoder.encode(packet));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            running = false;
        }
    }

    @Override
    public void stop() {
        running = false;
    }
}
