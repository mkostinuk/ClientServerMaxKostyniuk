package org.example.codec;

import org.example.domain.Message;
import org.example.domain.Packet;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EncoderTest {

    private final Encoder encoder = new Encoder();
    private final Decoder decoder = new Decoder();

    @Test
    void shouldEncodeAndThenDecodePacket() {
        Packet packet = new Packet(
                (byte) 5,
                123456789L,
                new Message(42, 99, "Hello world"));

        byte[] encoded = encoder.encode(packet);
        Packet decoded = decoder.decode(encoded);

        assertThat(decoded.bSrc).isEqualTo(packet.bSrc);
        assertThat(decoded.bPktId).isEqualTo(packet.bPktId);
        assertThat(decoded.bMsq.cType).isEqualTo(packet.bMsq.cType);
        assertThat(decoded.bMsq.bUserId).isEqualTo(packet.bMsq.bUserId);
        assertThat(decoded.bMsq.message).isEqualTo(packet.bMsq.message);
    }

    @Test
    void shouldEncodePacketWithMagicByte() {
        Packet packet = new Packet((byte) 1, 1L,
                new Message(1, 1, "test"));

        byte[] encoded = encoder.encode(packet);

        assertThat(encoded[0]).isEqualTo((byte) 0x13);
    }

    @Test
    void shouldNotStoreMessageAsPlainText() {
        String message = "secret message";
        Packet packet = new Packet((byte) 1, 1L,
                new Message(1, 1, message));

        byte[] encoded = encoder.encode(packet);

        assertThat(new String(encoded)).doesNotContain(message);
    }

}
