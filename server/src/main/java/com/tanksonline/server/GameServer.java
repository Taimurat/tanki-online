package com.tanksonline.server;

import com.tanksonline.server.session.ClientSession;
import com.tanksonline.server.world.World;
import com.tanksonline.server.world.WorldConfig;
import com.tanksonline.server.world.WorldFactory;
import com.tanksonline.shared.model.GameSnapshot;
import com.tanksonline.shared.net.TcpConnection;
import com.tanksonline.shared.protocol.MessageType;
import com.tanksonline.shared.protocol.Packet;
import com.tanksonline.shared.protocol.Protocol;
import com.tanksonline.shared.protocol.messages.*;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class GameServer {
    private final int port;
    private final WorldConfig config = new WorldConfig();
    private final World world = WorldFactory.createDefault(config);

    private final AtomicInteger nextPlayerId = new AtomicInteger(1);
    private final ConcurrentHashMap<Integer, ClientSession> sessions = new ConcurrentHashMap<>();

    private final ScheduledExecutorService loop = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "server-loop");
        t.setDaemon(true);
        return t;
    });

    private final ExecutorService acceptor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "server-acceptor");
        t.setDaemon(true);
        return t;
    });

    public GameServer(int port) {
        this.port = port;
    }

    public void start() {
        startAccept();
        startLoop();
    }

    private void startAccept() {
        acceptor.submit(() -> {
            try (ServerSocket ss = new ServerSocket(port)) {
                while (true) {
                    Socket s = ss.accept();
                    onNewSocket(s);
                }
            }
        });
    }

    private void onNewSocket(Socket s) throws IOException {
        TcpConnection conn = new TcpConnection(s);

        conn.startReader((packet, c) -> {
            try {
                handlePacket(packet, c);
            } catch (Exception e) {
                safeClose(c);
            }
        }, e -> safeClose(conn));
    }

    private void handlePacket(Packet packet, TcpConnection conn) throws IOException {
        switch (packet.type()) {
            case JOIN -> {
                JoinRequest req = Protocol.decode(packet, JoinRequest.class);
                if (sessions.size() >= config.maxPlayers()) {
                    conn.sendEncoded(MessageType.DISCONNECT, new ChatMessage("SERVER", "Server is full"));
                    safeClose(conn);
                    return;
                }
                int playerId = nextPlayerId.getAndIncrement();
                ClientSession session = new ClientSession(playerId, req.name(), conn);
                sessions.put(playerId, session);

                world.onPlayerConnected(playerId, req.name());

                conn.sendEncoded(MessageType.WELCOME, new WelcomeMessage(playerId, "TanksOnline", config.maxPlayers()));
                conn.sendEncoded(MessageType.MAP_INIT, new MapInit(config.worldWidth(), config.worldHeight(), world.walls()));

                broadcast(MessageType.CHAT, new ChatMessage("SERVER", req.name() + " joined as P" + playerId));
            }
            case INPUT -> {
                InputMessage in = Protocol.decode(packet, InputMessage.class);
                ClientSession s = sessionByConn(conn);
                if (s != null) s.setLastInput(in);
            }
            case FIRE -> {
                ClientSession s = sessionByConn(conn);
                if (s != null) world.onFire(s.playerId());
            }
            case CHAT -> {
                ChatMessage chat = Protocol.decode(packet, ChatMessage.class);
                broadcast(MessageType.CHAT, chat);
            }
            case PING -> {
                PingMessage ping = Protocol.decode(packet, PingMessage.class);
                conn.sendEncoded(MessageType.PONG, new PongMessage(ping.clientTimeMs(), System.currentTimeMillis()));
            }
            default -> { }
        }
    }

    private ClientSession sessionByConn(TcpConnection conn) {
        for (ClientSession s : sessions.values()) {
            if (s.connection() == conn) return s;
        }
        return null;
    }

    private void startLoop() {
        long tickNanos = (long) (1_000_000_000L / config.tickRate());
        loop.scheduleAtFixedRate(() -> {
            try {
                step(1.0 / config.tickRate());
            } catch (Exception ignored) { }
        }, 0, tickNanos, TimeUnit.NANOSECONDS);
    }

    private void step(double dt) throws IOException {
        Map<Integer, InputMessage> inputs = new HashMap<>();
        for (ClientSession s : sessions.values()) {
            inputs.put(s.playerId(), s.lastInput());
        }

        world.update(dt, inputs);

        if (world.shouldBroadcastSnapshot()) {
            GameSnapshot snap = world.snapshot();
            broadcast(MessageType.STATE, snap);
        }

        cleanupDisconnected();
    }

    private void cleanupDisconnected() {
        for (ClientSession s : sessions.values()) {
            if (s.connection().socket().isClosed()) {
                sessions.remove(s.playerId());
                world.onPlayerDisconnected(s.playerId());
                broadcastQuiet(MessageType.CHAT, new ChatMessage("SERVER", s.name() + " disconnected"));
            }
        }
    }

    private void broadcast(MessageType type, Object msg) throws IOException {
        Packet p = Protocol.encode(type, msg);
        for (ClientSession s : sessions.values()) {
            try { s.connection().send(p); } catch (Exception e) { safeClose(s.connection()); }
        }
    }

    private void broadcastQuiet(MessageType type, Object msg) {
        try { broadcast(type, msg); } catch (Exception ignored) {}
    }

    private void safeClose(TcpConnection c) {
        try { c.close(); } catch (Exception ignored) {}
    }
}
