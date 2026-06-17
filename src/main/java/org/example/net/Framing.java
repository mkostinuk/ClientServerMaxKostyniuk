package org.example.net;

import org.example.codec.Encoder;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;


public final class Framing {

    private static final int WLEN_OFFSET = 10;

    private Framing() {
    }

    public static void write(OutputStream out, byte[] frame) throws IOException {
        out.write(frame);
        out.flush();
    }

    public static byte[] read(DataInputStream in) throws IOException {
        byte[] header = new byte[Encoder.HEADER_LEN];
        in.readFully(header);
        int wLen = ByteBuffer.wrap(header, WLEN_OFFSET, 4).getInt();
        byte[] full = Arrays.copyOf(header, Encoder.HEADER_LEN + wLen + 2);
        in.readFully(full, Encoder.HEADER_LEN, wLen + 2);
        return full;
    }
}
