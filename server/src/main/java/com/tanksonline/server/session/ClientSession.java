package com.tanksonline.server.session;

import com.tanksonline.shared.net.TcpConnection;
import com.tanksonline.shared.protocol.messages.InputMessage;

import java.util.concurrent.atomic.AtomicReference;

public final class ClientSession {
    private final int playerId;
    private final String name;
    private final TcpConnection connection;
    private final AtomicReference<InputMessage> lastInput = new AtomicReference<>(new InputMessage(false, false, false, false));

    public ClientSession(int playerId, String name, TcpConnection connection) {
        this.playerId = playerId;
        this.name = name;
        this.connection = connection;
    }

    public int playerId() { return playerId; }
    public String name() { return name; }
    public TcpConnection connection() { return connection; }

    public InputMessage lastInput() { return lastInput.get(); }
    public void setLastInput(InputMessage input) { lastInput.set(input); }
}
