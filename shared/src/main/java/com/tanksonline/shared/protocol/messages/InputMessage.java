package com.tanksonline.shared.protocol.messages;

public record InputMessage(boolean forward, boolean backward, boolean turnLeft, boolean turnRight) {}
