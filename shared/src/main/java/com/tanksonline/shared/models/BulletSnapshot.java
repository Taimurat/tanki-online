package com.tanksonline.shared.model;

public record BulletSnapshot(
        long id,
        int ownerId,
        double x,
        double y
) {}
