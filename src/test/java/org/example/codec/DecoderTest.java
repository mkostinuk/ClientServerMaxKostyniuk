package org.example.codec;

import org.example.domain.Message;
import org.example.domain.Packet;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DecoderTest {

    private final Encoder encoder = new Encoder();
    private final Decoder decoder = new Decoder();

    @Test
    void shouldDecodeCorrectPacket() {
        Packet packet = new Packet( (byte) 2, 22L,
                new Message(10, 20, "simple text"));

        byte[] encoded = encoder.encode(packet);
        Packet decoded = decoder.decode(encoded);

        assertThat(decoded.bSrc).isEqualTo(packet.bSrc);
        assertThat(decoded.bPktId).isEqualTo(packet.bPktId);
        assertThat(decoded.bMsq.cType).isEqualTo(packet.bMsq.cType);
        assertThat(decoded.bMsq.bUserId).isEqualTo(packet.bMsq.bUserId);
        assertThat(decoded.bMsq.message).isEqualTo(packet.bMsq.message);
    }

    @Test
    void shouldThrowErrorWhenMagicByteIsWrong() {
        byte[] encoded = encoder.encode(new Packet((byte) 1, 1L,
                new Message(1, 1, "hi")));
        encoded[0] = 0x42;

        assertThatThrownBy(() -> decoder.decode(encoded))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowErrorWhenHeaderIsChanged() {
        byte[] encoded = encoder.encode(new Packet((byte) 1,
                1L, new Message(1, 1, "hi")));
        encoded[2] ^= 0xFF;

        assertThatThrownBy(() -> decoder.decode(encoded))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowErrorWhenMessageIsChanged() {
        byte[] encoded = encoder.encode(new Packet((byte) 1,
                1L, new Message(1, 1, "hi")));
        encoded[encoded.length - 5] ^= 0xFF;

        assertThatThrownBy(() -> decoder.decode(encoded))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowErrorWhenPacketIsTooShort() {
        assertThatThrownBy(() -> decoder.decode(new byte[]{0x13, 0x01}))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

