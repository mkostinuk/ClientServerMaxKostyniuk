package org.example.domain;

public class StoreService {

    private final Warehouse warehouse;

    public StoreService(Warehouse warehouse) {
        this.warehouse = warehouse;
    }

    public Packet handle(Packet packet) {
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

    public Warehouse warehouse() {
        return warehouse;
    }
}
