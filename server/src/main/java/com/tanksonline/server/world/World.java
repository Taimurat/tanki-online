package com.tanksonline.server.world;

import com.tanksonline.shared.model.*;
import com.tanksonline.shared.protocol.messages.InputMessage;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class World {
    private record TankRuntime(int id, String name, Vec2 pos, double angle, int hp, boolean alive, double fireCd, double respawnT) {}
    private record BulletRuntime(long id, int ownerId, Vec2 pos, Vec2 vel) {}

    private final WorldConfig cfg;
    private final List<Wall> walls;
    private final Map<Integer, TankRuntime> tanks = new HashMap<>();
    private final List<BulletRuntime> bullets = new ArrayList<>();
    private final Queue<GameEvent> events = new ConcurrentLinkedQueue<>();

    private long tick = 0;
    private long lastSnapshotTick = 0;
    private long nextBulletId = 1;

    public World(WorldConfig cfg, List<Wall> walls) {
        this.cfg = cfg;
        this.walls = List.copyOf(walls);
    }

    public List<Wall> walls() { return walls; }

    public void onPlayerConnected(int id, String name) {
        Vec2 spawn = spawnFor(id);
        tanks.put(id, new TankRuntime(id, name, spawn, id == 1 ? 0.0 : Math.PI, 100, true, 0.0, 0.0));
    }

    public void onPlayerDisconnected(int id) {
        tanks.remove(id);
        bullets.removeIf(b -> b.ownerId == id);
    }

    public void onFire(int playerId) {
        TankRuntime t = tanks.get(playerId);
        if (t == null || !t.alive) return;
        if (t.fireCd > 0) return;

        Vec2 dir = new Vec2(Math.cos(t.angle), Math.sin(t.angle));
        Vec2 spawn = t.pos.add(dir.mul(cfg.tankRadius() + cfg.bulletRadius() + 2));
        Vec2 vel = dir.mul(cfg.bulletSpeed());

        bullets.add(new BulletRuntime(nextBulletId++, playerId, spawn, vel));
        tanks.put(playerId, new TankRuntime(t.id, t.name, t.pos, t.angle, t.hp, t.alive, cfg.fireCooldownSec(), t.respawnT));
    }

    public void update(double dt, Map<Integer, InputMessage> inputs) {
        tick++;

        for (var e : new ArrayList<>(tanks.entrySet())) {
            int id = e.getKey();
            TankRuntime t = e.getValue();

            double fireCd = Math.max(0, t.fireCd - dt);

            if (!t.alive) {
                double rt = t.respawnT - dt;
                if (rt <= 0) {
                    Vec2 spawn = spawnFor(id);
                    tanks.put(id, new TankRuntime(t.id, t.name, spawn, t.angle, 100, true, fireCd, 0));
                    events.add(new GameEvent("RESPAWN", id, 0, t.name));
                } else {
                    tanks.put(id, new TankRuntime(t.id, t.name, t.pos, t.angle, t.hp, false, fireCd, rt));
                }
                continue;
            }

            InputMessage in = inputs.getOrDefault(id, new InputMessage(false, false, false, false));
            double angle = t.angle;
            if (in.turnLeft()) angle -= cfg.tankTurnRadPerSec() * dt;
            if (in.turnRight()) angle += cfg.tankTurnRadPerSec() * dt;

            double dirSign = 0;
            if (in.forward()) dirSign += 1;
            if (in.backward()) dirSign -= 1;

            Vec2 dir = new Vec2(Math.cos(angle), Math.sin(angle));
            Vec2 candidate = t.pos.add(dir.mul(dirSign * cfg.tankSpeed() * dt));

            Vec2 clamped = clampToBounds(candidate, cfg.tankRadius());
            Vec2 finalPos = collidesTankCircle(clamped, cfg.tankRadius()) ? t.pos : clamped;

            tanks.put(id, new TankRuntime(t.id, t.name, finalPos, angle, t.hp, true, fireCd, 0.0));
        }

        stepBullets(dt);
    }

    private void stepBullets(double dt) {
        List<BulletRuntime> next = new ArrayList<>(bullets.size());
        for (BulletRuntime b : bullets) {
            Vec2 np = b.pos.add(b.vel.mul(dt));

            if (np.x() < 0 || np.y() < 0 || np.x() > cfg.worldWidth() || np.y() > cfg.worldHeight()) {
                continue;
            }
            if (collidesWallCircle(np, cfg.bulletRadius())) {
                continue;
            }

            int hitTank = hitTank(np, cfg.bulletRadius(), b.ownerId);
            if (hitTank != 0) {
                applyHit(hitTank, b.ownerId);
                continue;
            }

            next.add(new BulletRuntime(b.id, b.ownerId, np, b.vel));
        }
        bullets.clear();
        bullets.addAll(next);
    }

    private int hitTank(Vec2 p, double r, int ownerId) {
        for (TankRuntime t : tanks.values()) {
            if (!t.alive) continue;
            if (t.id == ownerId) continue;
            double dist = t.pos.sub(p).len();
            if (dist <= cfg.tankRadius() + r) return t.id;
        }
        return 0;
    }

    private void applyHit(int victimId, int attackerId) {
        TankRuntime v = tanks.get(victimId);
        if (v == null || !v.alive) return;

        int nhp = v.hp - 25;
        if (nhp <= 0) {
            tanks.put(victimId, new TankRuntime(v.id, v.name, v.pos, v.angle, 0, false, v.fireCd, 2.0));
            events.add(new GameEvent("KILL", attackerId, victimId, v.name));
        } else {
            tanks.put(victimId, new TankRuntime(v.id, v.name, v.pos, v.angle, nhp, true, v.fireCd, 0.0));
            events.add(new GameEvent("HIT", attackerId, victimId, String.valueOf(nhp)));
        }
    }

    public boolean shouldBroadcastSnapshot() {
        long every = Math.max(1, cfg.tickRate() / cfg.snapshotRate());
        if (tick - lastSnapshotTick >= every) {
            lastSnapshotTick = tick;
            return true;
        }
        return false;
    }

    public GameSnapshot snapshot() {
        List<TankSnapshot> ts = new ArrayList<>(tanks.size());
        for (TankRuntime t : tanks.values()) {
            ts.add(new TankSnapshot(t.id, t.name, t.pos.x(), t.pos.y(), t.angle, t.hp, t.alive));
        }
        ts.sort(Comparator.comparingInt(TankSnapshot::id));

        List<BulletSnapshot> bs = new ArrayList<>(bullets.size());
        for (BulletRuntime b : bullets) {
            bs.add(new BulletSnapshot(b.id, b.ownerId, b.pos.x(), b.pos.y()));
        }

        List<GameEvent> ev = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            GameEvent e = events.poll();
            if (e == null) break;
            ev.add(e);
        }

        return new GameSnapshot(tick, System.currentTimeMillis(), ts, bs, ev);
    }

    private Vec2 spawnFor(int id) {
        return (id == 1)
                ? new Vec2(120, 120)
                : new Vec2(cfg.worldWidth() - 120, cfg.worldHeight() - 120);
    }

    private Vec2 clampToBounds(Vec2 p, double r) {
        double x = Math.max(r, Math.min(cfg.worldWidth() - r, p.x()));
        double y = Math.max(r, Math.min(cfg.worldHeight() - r, p.y()));
        return new Vec2(x, y);
    }

    private boolean collidesTankCircle(Vec2 center, double radius) {
        return collidesWallCircle(center, radius);
    }

    private boolean collidesWallCircle(Vec2 c, double r) {
        for (Wall w : walls) {
            double cx = clamp(c.x(), w.x(), w.x() + w.w());
            double cy = clamp(c.y(), w.y(), w.y() + w.h());
            double dx = c.x() - cx;
            double dy = c.y() - cy;
            if (dx * dx + dy * dy <= r * r) return true;
        }
        return false;
    }

    private double clamp(double v, double a, double b) {
        return Math.max(a, Math.min(b, v));
    }
}
