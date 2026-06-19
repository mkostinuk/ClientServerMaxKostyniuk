package org.example.pipeline;

import org.example.domain.Packet;
import org.example.domain.StoreService;
import org.example.domain.Warehouse;

import java.util.concurrent.BlockingQueue;

public class Processor implements Runnable {

    private final BlockingQueue<Packet> in;
    private final BlockingQueue<Packet> out;
    private final StoreService service;
    private final Packet poison;

    public Processor(BlockingQueue<Packet> in, BlockingQueue<Packet> out,
                     Warehouse warehouse, Packet poison) {
        this.in = in;
        this.out = out;
        this.service = new StoreService(warehouse);
        this.poison = poison;
    }

    @Override
    public void run() {
        try {
            while (true) {
                Packet packet = in.take();
                if (packet == poison) {
                    return;
                }
                out.put(process(packet));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    Packet process(Packet packet) {
        return service.handle(packet);
    }
}
