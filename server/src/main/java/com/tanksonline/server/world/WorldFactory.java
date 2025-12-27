package com.tanksonline.server.world;

import com.tanksonline.shared.model.Wall;

import java.util.List;

public final class WorldFactory {

    public static World createDefault(WorldConfig cfg) {
        List<Wall> walls = List.of(
                new Wall(200, 160, 120, 30),
                new Wall(500, 260, 220, 30),
                new Wall(820, 140, 30, 260),
                new Wall(260, 520, 360, 30),
                new Wall(760, 560, 260, 30)
        );
        return new World(cfg, walls);
    }

    private WorldFactory() {}
}
