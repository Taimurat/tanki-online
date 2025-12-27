package com.tanksonline.shared.protocol.messages;

public record PongMessage(long clientTimeMs, long serverTimeMs) {}
