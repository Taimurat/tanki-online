package com.tanksonline.client.net;

import com.tanksonline.shared.model.GameSnapshot;
import com.tanksonline.shared.net.TcpConnection;
import com.tanksonline.shared.protocol.MessageType;
import com.tanksonline.shared.protocol.Packet;
import com.tanksonline.shared.protocol.Protocol;
import com.tanksonline.shared.protocol.messages.*;

import java.io.Closeable;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public final class NetworkClient implements Closeable {
    private TcpConnection conn;
    private final AtomicInteger playerId = new AtomicInteger(0);

    private volatile MapInit mapInit;
    private volatile GameSnapshot lastSnapshot;

    private final CopyOnWriteArrayList<Consumer<ChatMessage>> chatListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Consumer<GameSnapshot>> snapshotListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Consumer<MapInit>> mapListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Consumer<PongMessage>> pongListeners = new CopyOnWriteArrayList<>();

    public void connect(String host, int port, String name, Consumer<Exception> onError) throws Exception {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), 3000);
        this.conn = new TcpConnection(s);

        conn.startReader(this::onPacket, onError);

        conn.sendEncoded(MessageType.JOIN, new JoinRequest(name));
        scheduleInitialPing();
    }

    public int playerId() { return playerId.get(); }
    public MapInit mapInit() { return mapInit; }
    public GameSnapshot lastSnapshot() { return lastSnapshot; }

    public void addChatListener(Consumer<ChatMessage> l) { chatListeners.add(Objects.requireNonNull(l)); }
    public void addSnapshotListener(Consumer<GameSnapshot> l) { snapshotListeners.add(Objects.requireNonNull(l)); }
    public void addMapListener(Consumer<MapInit> l) { mapListeners.add(Objects.requireNonNull(l)); }
    public void addPongListener(Consumer<PongMessage> l) { pongListeners.add(Objects.requireNonNull(l)); }

    private void onPacket(Packet p, TcpConnection c) {
        try {
            switch (p.type()) {
                case WELCOME -> {
                    WelcomeMessage w = Protocol.decode(p, WelcomeMessage.class);
                    playerId.set(w.playerId());
                }
                case MAP_INIT -> {
                    MapInit m = Protocol.decode(p, MapInit.class);
                    mapInit = m;
                    for (var l : mapListeners) l.accept(m);
                }
                case STATE -> {
                    GameSnapshot s = Protocol.decode(p, GameSnapshot.class);
                    lastSnapshot = s;
                    for (var l : snapshotListeners) l.accept(s);
                }
                case CHAT -> {
                    ChatMessage chat = Protocol.decode(p, ChatMessage.class);
                    for (var l : chatListeners) l.accept(chat);
                }
                case PONG -> {
                    PongMessage pong = Protocol.decode(p, PongMessage.class);
                    for (var l : pongListeners) l.accept(pong);
                }
                case DISCONNECT -> {
                    ChatMessage msg = Protocol.decode(p, ChatMessage.class);
                    for (var l : chatListeners) l.accept(msg);
                    close();
                }
                default -> { }
            }
        } catch (Exception ignored) { }
    }

    public void sendInput(InputMessage input) {
        try { conn.sendEncoded(MessageType.INPUT, input); } catch (Exception ignored) {}
    }

    public void fire() {
        try { conn.sendEncoded(MessageType.FIRE, new FireMessage()); } catch (Exception ignored) {}
    }

    public void sendChat(String from, String text) {
        try { conn.sendEncoded(MessageType.CHAT, new ChatMessage(from, text)); } catch (Exception ignored) {}
    }

    public void ping() {
        try { conn.sendEncoded(MessageType.PING, new PingMessage(System.currentTimeMillis())); } catch (Exception ignored) {}
    }

    private void scheduleInitialPing() {
        Thread t = new Thread(() -> {
            try {
                while (conn != null && !conn.socket().isClosed()) {
                    ping();
                    Thread.sleep(2000);
                }
            } catch (InterruptedException ignored) { }
        }, "client-pinger");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void close() throws IOException {
        if (conn != null) conn.close();
    }
}
