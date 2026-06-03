package org.example.codec;

import org.example.domain.Message;
import org.example.domain.Packet;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class Decoder {

    public Packet decode(byte[] data) {
        if (data.length < Encoder.HEADER_LEN + 2) {
            throw new IllegalArgumentException();
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        byte magic = buffer.get();
        if (magic != Encoder.MAGIC) {
            throw new IllegalArgumentException();
        }
        byte bSrc = buffer.get();
        long bPktId = buffer.getLong();
        int wLen = buffer.getInt();

        if (data.length != Encoder.HEADER_LEN + wLen + 2) {
            throw new IllegalArgumentException();
        }

        short expectedHeaderCrc = Crc16.calculateCrc(Arrays.copyOfRange(data, 0, 14));
        short actualHeaderCrc = buffer.getShort();
        if (expectedHeaderCrc != actualHeaderCrc) {
            throw new IllegalArgumentException();
        }

        int cType = buffer.getInt();
        int bUserId = buffer.getInt();
        byte[] encryptedMessage = new byte[wLen - 8];
        buffer.get(encryptedMessage);

        short expectedMessageCrc = Crc16.calculateCrc(
                Arrays.copyOfRange(data, Encoder.HEADER_LEN, Encoder.HEADER_LEN + wLen));
        short actualMessageCrc = buffer.getShort();
        if (expectedMessageCrc != actualMessageCrc) {
            throw new IllegalArgumentException();
        }

        String message = new String(
                MessageCipher.decrypt(encryptedMessage), StandardCharsets.UTF_8);
        return new Packet(bSrc, bPktId, new Message(cType, bUserId, message));
    }
}
