package com.tanksonline.shared.protocol;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class PacketCodec {

    public static void write(DataOutputStream out, Packet p) throws IOException {
        out.writeByte(p.type().code());
        out.writeInt(p.payload().length);
        out.write(p.payload());
        out.flush();
    }

    public static Packet read(DataInputStream in) throws IOException {
        int typeCode = in.readUnsignedByte();
        int len = in.readInt();
        if (len < 0 || len > 10_000_000) throw new IOException("Invalid payload length: " + len);
        byte[] payload = in.readNBytes(len);
        if (payload.length != len) throw new IOException("Unexpected EOF while reading payload");
        return new Packet(MessageType.fromCode(typeCode), payload);
    }

    private PacketCodec() {}
}
