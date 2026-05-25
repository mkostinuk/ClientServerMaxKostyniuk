package org.example;

import java.util.HexFormat;

public class Main {
    public static void main(String[] args) {
        Packet original = new Packet((byte) 1, 42L,
                new Message(100, 7, "NaukmaBest"));

        byte[] encoded = new Encoder().encode(original);
        System.out.println("encoded packet: " + HexFormat.of().formatHex(encoded));

        Packet decoded = new Decoder().decode(encoded);
        System.out.println("decoded message: " + decoded.bMsq.message);
    }
}
