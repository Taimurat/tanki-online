package com.tanksonline.shared.protocol.messages;

public record WelcomeMessage(int playerId, String serverName, int maxPlayers) {}
