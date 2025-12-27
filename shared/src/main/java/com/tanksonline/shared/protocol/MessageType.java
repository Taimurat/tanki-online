package com.tanksonline.shared.protocol;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum MessageType {
    JOIN(1),
    WELCOME(2),
    MAP_INIT(3),
    INPUT(4),
    FIRE(5),
    STATE(6),
    CHAT(7),
    PING(8),
    PONG(9),
    DISCONNECT(10);

    private final int code;

    MessageType(int code) { this.code = code; }

    public int code() { return code; }

    private static final Map<Integer, MessageType> BY_CODE =
            Stream.of(values()).collect(Collectors.toMap(MessageType::code, Function.identity()));

    public static MessageType fromCode(int code) {
        MessageType t = BY_CODE.get(code);
        if (t == null) throw new IllegalArgumentException("Unknown MessageType code: " + code);
        return t;
    }
}
