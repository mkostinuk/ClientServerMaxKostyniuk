package org.example;

public class Packet {
    byte bSrc;
    long bPktId;
    Message bMsq;

    public Packet(byte bSrc, long bPktId, Message bMsq) {
        this.bSrc = bSrc;
        this.bPktId = bPktId;
        this.bMsq = bMsq;
    }
}
