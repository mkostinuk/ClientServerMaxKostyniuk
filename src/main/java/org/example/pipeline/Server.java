package org.example.pipeline;

import org.example.codec.Decoder;
import org.example.codec.Encoder;
import org.example.domain.Inventory;
import org.example.domain.Packet;
import org.example.domain.Warehouse;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;


public class Server {

    private static final byte[] POISON_BYTES = new byte[0];
    private static final Packet POISON_PACKET = new Packet((byte) 0, 0L, null);

    private final int receiverCount;
    private final int decriptorCount;
    private final int processorCount;
    private final int encriptorCount;
    private final int senderCount;

    private final Inventory inventory;
    private final Encoder encoder = new Encoder();
    private final Decoder decoder = new Decoder();

    private BlockingQueue<byte[]> rawIn;
    private BlockingQueue<Packet> decoded;
    private BlockingQueue<Packet> responses;
    private BlockingQueue<byte[]> rawOut;

    private ExecutorService receiverPool;
    private ExecutorService decriptorPool;
    private ExecutorService processorPool;
    private ExecutorService encriptorPool;
    private ExecutorService senderPool;

    private final List<Receiver> receivers = new ArrayList<>();

    public Server(int receiverCount, int decriptorCount, int processorCount,
                  int encriptorCount, int senderCount) {
        this(receiverCount, decriptorCount, processorCount, encriptorCount, senderCount,
                new Warehouse());
    }

    public Server(int receiverCount, int decriptorCount, int processorCount,
                  int encriptorCount, int senderCount, Inventory inventory) {
        this.receiverCount = receiverCount;
        this.decriptorCount = decriptorCount;
        this.processorCount = processorCount;
        this.encriptorCount = encriptorCount;
        this.senderCount = senderCount;
        this.inventory = inventory;
    }

    public void start() {
        rawIn = new LinkedBlockingQueue<>();
        decoded = new LinkedBlockingQueue<>();
        responses = new LinkedBlockingQueue<>();
        rawOut = new LinkedBlockingQueue<>();

        receiverPool = Executors.newFixedThreadPool(Math.max(1, receiverCount));
        decriptorPool = Executors.newFixedThreadPool(decriptorCount);
        processorPool = Executors.newFixedThreadPool(processorCount);
        encriptorPool = Executors.newFixedThreadPool(encriptorCount);
        senderPool = Executors.newFixedThreadPool(senderCount);

        for (int i = 0; i < receiverCount; i++) {
            Receiver receiver = new FakeReceiver((byte) i, rawIn, encoder);
            receivers.add(receiver);
            receiverPool.submit(receiver);
        }
        for (int i = 0; i < decriptorCount; i++) {
            decriptorPool.submit(new Decriptor(rawIn, decoded, decoder, POISON_BYTES));
        }
        for (int i = 0; i < processorCount; i++) {
            processorPool.submit(new Processor(decoded, responses, inventory, POISON_PACKET));
        }
        for (int i = 0; i < encriptorCount; i++) {
            encriptorPool.submit(new Encriptor(responses, rawOut, encoder, POISON_PACKET));
        }
        for (int i = 0; i < senderCount; i++) {
            senderPool.submit(new FakeSender(rawOut, POISON_BYTES));
        }
    }

    public void submit(Packet packet) {
        try {
            rawIn.put(encoder.encode(packet));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    public void stop() throws InterruptedException {
        receivers.forEach(Receiver::stop);
        shutdownAndWait(receiverPool);

        poison(rawIn, POISON_BYTES, decriptorCount);
        shutdownAndWait(decriptorPool);

        poison(decoded, POISON_PACKET, processorCount);
        shutdownAndWait(processorPool);

        poison(responses, POISON_PACKET, encriptorCount);
        shutdownAndWait(encriptorPool);

        poison(rawOut, POISON_BYTES, senderCount);
        shutdownAndWait(senderPool);
    }

    public Inventory inventory() {
        return inventory;
    }

    private static <T> void poison(BlockingQueue<T> queue, T pill, int count)
            throws InterruptedException {
        for (int i = 0; i < count; i++) {
            queue.put(pill);
        }
    }

    private static void shutdownAndWait(ExecutorService pool) throws InterruptedException {
        pool.shutdown();
        if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }
}
