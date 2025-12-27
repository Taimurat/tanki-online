package com.tanksonline.shared.net;

import com.tanksonline.shared.protocol.Packet;
import com.tanksonline.shared.protocol.PacketCodec;
import com.tanksonline.shared.protocol.Protocol;

import java.io.*;
import java.net.Socket;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class TcpConnection implements Closeable {
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public TcpConnection(Socket socket) throws IOException {
        this.socket = Objects.requireNonNull(socket);
        this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    public Socket socket() { return socket; }

    public void startReader(BiConsumer<Packet, TcpConnection> onPacket, Consumer<Exception> onError) {
        Thread t = new Thread(() -> {
            try {
                while (!closed.get()) {
                    Packet p = PacketCodec.read(in);
                    onPacket.accept(p, this);
                }
            } catch (Exception e) {
                if (!closed.get()) onError.accept(e);
            } finally {
                try { close(); } catch (IOException ignored) {}
            }
        }, "tcp-reader-" + socket.getPort());
        t.setDaemon(true);
        t.start();
    }

    public void send(Packet packet) throws IOException {
        synchronized (out) {
            PacketCodec.write(out, packet);
        }
    }

    public void sendEncoded(com.tanksonline.shared.protocol.MessageType type, Object msg) throws IOException {
        send(Protocol.encode(type, msg));
    }

    @Override
    public void close() throws IOException {
        if (closed.compareAndSet(false, true)) {
            try { socket.close(); } finally {}
        }
    }
}
