package org.example.pipeline;

import org.example.domain.CommandType;
import org.example.domain.Message;
import org.example.domain.Packet;
import org.example.domain.Warehouse;

import java.util.concurrent.BlockingQueue;

public class Processor implements Runnable {

    private final BlockingQueue<Packet> in;
    private final BlockingQueue<Packet> out;
    private final Warehouse warehouse;
    private final Packet poison;

    public Processor(BlockingQueue<Packet> in, BlockingQueue<Packet> out,
                     Warehouse warehouse, Packet poison) {
        this.in = in;
        this.out = out;
        this.warehouse = warehouse;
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
        Message request = packet.bMsq;
        String[] parts = request.message.split(";", -1);
        String result;
        try {
            result = switch (CommandType.fromCode(request.cType)) {
                case GET_QUANTITY -> "OK " + warehouse.getQuantity(parts[1]);
                case WITHDRAW -> warehouse.withdraw(parts[1], Integer.parseInt(parts[2])) ? "OK" : "FAIL";
                case DEPOSIT -> {
                    warehouse.deposit(parts[1], Integer.parseInt(parts[2]));
                    yield "OK";
                }
                case ADD_GROUP -> {
                    warehouse.addGroup(parts[0]);
                    yield "OK";
                }
                case ADD_PRODUCT -> {
                    warehouse.addProduct(parts[0], parts[1]);
                    yield "OK";
                }
                case SET_PRICE -> {
                    warehouse.setPrice(parts[1], Long.parseLong(parts[2]));
                    yield "OK";
                }
            };
        } catch (RuntimeException e) {
            result = "FAIL";
        }
        return new Packet(packet.bSrc, packet.bPktId,
                new Message(request.cType, request.bUserId, result));
    }
}
