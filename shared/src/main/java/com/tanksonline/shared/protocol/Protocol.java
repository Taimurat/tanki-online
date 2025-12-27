package com.tanksonline.shared.protocol;

import java.io.IOException;

public final class Protocol {

    public static Packet encode(MessageType type, Object message) {
        try {
            return new Packet(type, Json.MAPPER.writeValueAsBytes(message));
        } catch (IOException e) {
            throw new RuntimeException("JSON encode failed for " + type, e);
        }
    }

    public static <T> T decode(Packet packet, Class<T> cls) {
        try {
            return Json.MAPPER.readValue(packet.payload(), cls);
        } catch (IOException e) {
            throw new RuntimeException("JSON decode failed for " + packet.type() + " into " + cls.getSimpleName(), e);
        }
    }

    private Protocol() {}
}
