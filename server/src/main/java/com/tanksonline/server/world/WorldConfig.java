package com.tanksonline.server.world;

public final class WorldConfig {
    public int maxPlayers() { return 2; }

    public int worldWidth() { return 1200; }
    public int worldHeight() { return 800; }

    public int tickRate() { return 60; }
    public int snapshotRate() { return 20; }

    public double tankRadius() { return 18.0; }
    public double tankSpeed() { return 160.0; }
    public double tankTurnRadPerSec() { return 2.8; }

    public double bulletSpeed() { return 420.0; }
    public double bulletRadius() { return 4.0; }
    public double fireCooldownSec() { return 0.35; }
}
