package com.tanksonline.shared.model;

import java.util.List;

public record GameSnapshot(
        long tick,
        long serverTimeMs,
        List<TankSnapshot> tanks,
        List<BulletSnapshot> bullets,
        List<GameEvent> events
) {}
