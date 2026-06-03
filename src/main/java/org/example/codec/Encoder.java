package org.example.codec;

import org.example.domain.Packet;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class Encoder {
    public static final byte MAGIC = 0x13;
    public static final int HEADER_LEN = 16;

    public byte[] encode(Packet packet) {
        byte[] encryptedMessage = MessageCipher.encrypt(
                packet.bMsq.message.getBytes(StandardCharsets.UTF_8));
        int wLen = encryptedMessage.length + 8;

        ByteBuffer header = ByteBuffer.allocate(14);
        header.put(MAGIC);
        header.put(packet.bSrc);
        header.putLong(packet.bPktId);
        header.putInt(wLen);
        short headerCrc = Crc16.calculateCrc(header.array());

        ByteBuffer messageBuffer = ByteBuffer.allocate(wLen);
        messageBuffer.putInt(packet.bMsq.cType);
        messageBuffer.putInt(packet.bMsq.bUserId);
        messageBuffer.put(encryptedMessage);
        short messageCrc = Crc16.calculateCrc(messageBuffer.array());

        ByteBuffer full = ByteBuffer.allocate(HEADER_LEN + wLen + 2);
        full.put(header.array());
        full.putShort(headerCrc);
        full.put(messageBuffer.array());
        full.putShort(messageCrc);
        return full.array();
    }
}
