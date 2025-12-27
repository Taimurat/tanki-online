package com.tanksonline.shared.model;

public record TankSnapshot(
        int id,
        String name,
        double x,
        double y,
        double angleRad,
        int hp,
        boolean alive
) {}
