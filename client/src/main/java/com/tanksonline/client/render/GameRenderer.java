package com.tanksonline.client.render;

import com.tanksonline.shared.model.*;
import com.tanksonline.shared.protocol.messages.MapInit;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.Font;

import java.util.List;

public final class GameRenderer {

    private static final double TANK_R = 18.0;
    private static final double BULLET_R = 4.0;

    private double camX;
    private double camY;
    private boolean camInit;

    public void render(GraphicsContext g, double canvasW, double canvasH, MapInit map, GameSnapshot snap, int myId, long pingMs) {
        g.clearRect(0, 0, canvasW, canvasH);

        if (map == null) {
            g.setFont(Font.font(18));
            g.fillText("Waiting for MAP...", 24, 40);
            return;
        }
        if (snap == null) {
            g.setFont(Font.font(18));
            g.fillText("Waiting for STATE...", 24, 40);
            return;
        }

        TankSnapshot me = findTank(snap.tanks(), myId);

        double zoom = 1.0;

        double targetCamX = 0.0;
        double targetCamY = 0.0;

        if (me != null) {
            targetCamX = me.x() - (canvasW / (2.0 * zoom));
            targetCamY = me.y() - (canvasH / (2.0 * zoom));
        }

        double maxCamX = Math.max(0.0, map.width() - (canvasW / zoom));
        double maxCamY = Math.max(0.0, map.height() - (canvasH / zoom));

        targetCamX = clamp(targetCamX, 0.0, maxCamX);
        targetCamY = clamp(targetCamY, 0.0, maxCamY);

        if (!camInit) {
            camX = targetCamX;
            camY = targetCamY;
            camInit = true;
        } else {
            double a = 0.18;
            camX = camX + (targetCamX - camX) * a;
            camY = camY + (targetCamY - camY) * a;
            camX = clamp(camX, 0.0, maxCamX);
            camY = clamp(camY, 0.0, maxCamY);
        }

        g.save();
        g.scale(zoom, zoom);
        g.translate(-camX, -camY);

        drawWorldBounds(g, map);
        drawWalls(g, map.walls());
        drawBullets(g, snap.bullets());
        drawTanks(g, snap.tanks(), myId);

        g.restore();

        drawHud(g, canvasW, canvasH, snap, myId, pingMs);
    }

    private void drawWorldBounds(GraphicsContext g, MapInit map) {
        g.strokeRect(0, 0, map.width(), map.height());
    }

    private void drawWalls(GraphicsContext g, List<Wall> walls) {
        for (Wall w : walls) {
            g.fillRect(w.x(), w.y(), w.w(), w.h());
        }
    }

    private void drawBullets(GraphicsContext g, List<BulletSnapshot> bullets) {
        for (BulletSnapshot b : bullets) {
            g.fillOval(b.x() - BULLET_R, b.y() - BULLET_R, 2 * BULLET_R, 2 * BULLET_R);
        }
    }

    private void drawTanks(GraphicsContext g, List<TankSnapshot> tanks, int myId) {
        for (TankSnapshot t : tanks) {
            if (!t.alive()) continue;

            double x = t.x();
            double y = t.y();

            g.strokeOval(x - TANK_R, y - TANK_R, 2 * TANK_R, 2 * TANK_R);

            double tx = x + Math.cos(t.angleRad()) * TANK_R * 1.25;
            double ty = y + Math.sin(t.angleRad()) * TANK_R * 1.25;
            g.strokeLine(x, y, tx, ty);

            String label = (t.id() == myId ? "YOU " : "") + t.name() + " HP:" + t.hp();
            g.fillText(label, x + TANK_R + 6, y - TANK_R - 6);
        }
    }

    private void drawHud(GraphicsContext g, double w, double h, GameSnapshot snap, int myId, long pingMs) {
        int hp = snap.tanks().stream()
                .filter(t -> t.id() == myId)
                .findFirst()
                .map(TankSnapshot::hp)
                .orElse(0);

        g.setFont(Font.font(16));
        g.fillText("Ping: " + pingMs + " ms", 16, h - 16);
        g.fillText("HP: " + hp, 160, h - 16);
    }

    private TankSnapshot findTank(List<TankSnapshot> tanks, int id) {
        for (TankSnapshot t : tanks) {
            if (t.id() == id) return t;
        }
        return null;
    }

    private double clamp(double v, double a, double b) {
        return Math.max(a, Math.min(b, v));
    }
}
