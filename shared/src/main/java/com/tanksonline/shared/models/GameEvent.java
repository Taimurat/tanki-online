package com.tanksonline.shared.model;

public record GameEvent(
        String type,
        int a,
        int b,
        String text
) {}
