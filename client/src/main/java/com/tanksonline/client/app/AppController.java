package com.tanksonline.client.app;

import com.tanksonline.client.net.NetworkClient;
import com.tanksonline.client.ui.GameScreen;
import com.tanksonline.client.ui.StartScreen;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class AppController {
    private final Stage stage;

    public AppController(Stage stage) {
        this.stage = stage;
    }

    public void start() {
        stage.setTitle("Tanks Online (JavaFX)");
        showStart();
        stage.show();
    }

    private void showStart() {
        StartScreen root = new StartScreen((host, port, name) -> {
            NetworkClient net = new NetworkClient();
            try {
                net.connect(host, port, name, err -> Platform.runLater(() -> {
                    err.printStackTrace();
                    showStart();
                }));
                showGame(net);
            } catch (Exception e) {
                e.printStackTrace();
                showStart();
            }
        });

        stage.setScene(new Scene(root, 1100, 760));
    }

    private void showGame(NetworkClient net) {
        GameScreen game = new GameScreen(net, () -> {
            try { net.close(); } catch (Exception ignored) {}
            Platform.runLater(this::showStart);
        });

        stage.setScene(new Scene(game, 1100, 760));
        game.requestFocusForInput();
    }
}
