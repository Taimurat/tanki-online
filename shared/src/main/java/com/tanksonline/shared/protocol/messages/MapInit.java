package com.tanksonline.shared.protocol.messages;

import com.tanksonline.shared.model.Wall;

import java.util.List;

public record MapInit(int width, int height, List<Wall> walls) {}
