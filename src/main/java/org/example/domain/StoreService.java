package org.example.domain;

public class StoreService {

    private final Inventory inventory;

    public StoreService(Inventory inventory) {
        this.inventory = inventory;
    }

    public Packet handle(Packet packet) {
        Message request = packet.bMsq;
        String[] parts = request.message.split(";", -1);
        String result;
        try {
            result = switch (CommandType.fromCode(request.cType)) {
                case GET_QUANTITY -> "OK " + inventory.getQuantity(parts[1]);
                case WITHDRAW -> inventory.withdraw(parts[1], Integer.parseInt(parts[2])) ? "OK" : "FAIL";
                case DEPOSIT -> {
                    inventory.deposit(parts[1], Integer.parseInt(parts[2]));
                    yield "OK";
                }
                case ADD_GROUP -> {
                    inventory.addGroup(parts[0]);
                    yield "OK";
                }
                case ADD_PRODUCT -> {
                    inventory.addProduct(parts[0], parts[1]);
                    yield "OK";
                }
                case SET_PRICE -> {
                    inventory.setPrice(parts[1], Long.parseLong(parts[2]));
                    yield "OK";
                }
            };
        } catch (RuntimeException e) {
            result = "FAIL";
        }
        return new Packet(packet.bSrc, packet.bPktId,
                new Message(request.cType, request.bUserId, result));
    }

    public Inventory inventory() {
        return inventory;
    }
}
