package org.example;

import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;
import org.example.pipeline.Server;

public class Main {

    public static void main(String[] args) throws InterruptedException {

        Server server = new Server(2, 2, 4, 3, 5);
        server.start();

        server.submit(new Packet((byte) 1, 1L,
                new Message(CommandType.ADD_GROUP.code(), 7, "cereal;;")));
        server.submit(new Packet((byte) 1, 2L,
                new Message(CommandType.ADD_PRODUCT.code(), 7, "cereal;buckwheat;")));
        for (int i = 0; i < 5; i++) {
            server.submit(new Packet((byte) 1, 10L + i,
                    new Message(CommandType.DEPOSIT.code(), 7, "cereal;buckwheat;100")));
        }

        Thread.sleep(500);
        server.stop();

        System.out.println("Buckwheat in stock: " + server.warehouse().getQuantity("buckwheat"));
    }
}
