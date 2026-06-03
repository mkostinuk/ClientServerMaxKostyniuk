package org.example.pipeline;

import java.util.HexFormat;
import java.util.concurrent.BlockingQueue;

public class FakeSender implements Sender {

    private final BlockingQueue<byte[]> in;
    private final byte[] poison;

    public FakeSender(BlockingQueue<byte[]> in, byte[] poison) {
        this.in = in;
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
                sendMessage(data);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void sendMessage(byte[] message) {
        System.out.println("[Sender] -> " + HexFormat.of().formatHex(message));
    }
}
