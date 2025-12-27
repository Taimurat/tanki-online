package com.tanksonline.shared.model;

public record Vec2(double x, double y) {
    public Vec2 add(Vec2 o) { return new Vec2(x + o.x, y + o.y); }
    public Vec2 sub(Vec2 o) { return new Vec2(x - o.x, y - o.y); }
    public Vec2 mul(double k) { return new Vec2(x * k, y * k); }
    public double len() { return Math.sqrt(x * x + y * y); }
    public Vec2 norm() {
        double l = len();
        return l < 1e-9 ? new Vec2(0, 0) : new Vec2(x / l, y / l);
    }
}
