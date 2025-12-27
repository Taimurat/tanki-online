package com.tanksonline.client.input;

import com.tanksonline.shared.protocol.messages.InputMessage;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.EnumSet;

public final class InputController {
    private final EnumSet<KeyCode> pressed = EnumSet.noneOf(KeyCode.class);

    public void attach(Scene scene, Runnable onFire) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            pressed.add(e.getCode());
            if (e.getCode() == KeyCode.SPACE) onFire.run();
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> pressed.remove(e.getCode()));
    }

    public InputMessage snapshot() {
        boolean w = pressed.contains(KeyCode.W) || pressed.contains(KeyCode.UP);
        boolean s = pressed.contains(KeyCode.S) || pressed.contains(KeyCode.DOWN);
        boolean a = pressed.contains(KeyCode.A) || pressed.contains(KeyCode.LEFT);
        boolean d = pressed.contains(KeyCode.D) || pressed.contains(KeyCode.RIGHT);
        return new InputMessage(w, s, a, d);
    }
}
