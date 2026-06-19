package org.example.net;

import org.example.codec.Decoder;
import org.example.codec.Encoder;
import org.example.domain.Packet;
import org.example.domain.StoreService;


public class RequestHandler {

    private final Decoder decoder = new Decoder();
    private final Encoder encoder = new Encoder();
    private final StoreService service;

    public RequestHandler(StoreService service) {
        this.service = service;
    }

    public byte[] handle(byte[] request) {
        Packet response = service.handle(decoder.decode(request));
        return encoder.encode(response);
    }
}
