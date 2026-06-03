package org.example.pipeline;


public interface Receiver extends Runnable {

    void receiveMessage();

    void stop();
}
