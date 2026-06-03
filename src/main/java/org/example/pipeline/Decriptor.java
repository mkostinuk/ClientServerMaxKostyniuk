package org.example.pipeline;

import org.example.codec.Decoder;
import org.example.domain.Packet;

import java.util.concurrent.BlockingQueue;

public class Decriptor implements Runnable {

    private final BlockingQueue<byte[]> in;
    private final BlockingQueue<Packet> out;
    private final Decoder decoder;
    private final byte[] poison;

    public Decriptor(BlockingQueue<byte[]> in, BlockingQueue<Packet> out,
                     Decoder decoder, byte[] poison) {
        this.in = in;
        this.out = out;
        this.decoder = decoder;
        this.poison = poison;
    }

    @Override
    public void run() {
        try {
            while (true) {
                byte[] data = in.take();
                if (data == poison) {
                    return;
                }
                try {
                    out.put(decoder.decode(data));
                } catch (IllegalArgumentException e) {
                    System.err.println(e.getLocalizedMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
