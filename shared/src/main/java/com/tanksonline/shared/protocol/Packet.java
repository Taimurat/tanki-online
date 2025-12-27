package com.tanksonline.shared.protocol;

public record Packet(MessageType type, byte[] payload) {}
