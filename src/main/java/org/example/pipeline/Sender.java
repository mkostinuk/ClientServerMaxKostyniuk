package org.example.pipeline;


public interface Sender extends Runnable {

    void sendMessage(byte[] message);
}
