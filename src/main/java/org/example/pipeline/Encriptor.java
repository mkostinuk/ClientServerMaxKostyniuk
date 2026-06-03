package org.example.pipeline;

import org.example.codec.Encoder;
import org.example.domain.Packet;

import java.util.concurrent.BlockingQueue;

public class Encriptor implements Runnable {

    private final BlockingQueue<Packet> in;
    private final BlockingQueue<byte[]> out;
    private final Encoder encoder;
    private final Packet poison;

    public Encriptor(BlockingQueue<Packet> in, BlockingQueue<byte[]> out,
                     Encoder encoder, Packet poison) {
        this.in = in;
        this.out = out;
        this.encoder = encoder;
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
                out.put(encoder.encode(packet));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
