package com.tanksonline.server;

public final class Main {
    public static void main(String[] args) throws Exception {
        int port = 5050;
        if (args.length >= 1) port = Integer.parseInt(args[0]);

        GameServer server = new GameServer(port);
        server.start();

        System.out.println("Server started on 0.0.0.0:" + port);
        Thread.currentThread().join();
    }
}
