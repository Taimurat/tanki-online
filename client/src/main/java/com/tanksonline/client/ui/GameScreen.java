package com.tanksonline.client.ui;

import com.tanksonline.client.input.InputController;
import com.tanksonline.client.net.NetworkClient;
import com.tanksonline.client.render.GameRenderer;
import com.tanksonline.shared.model.GameSnapshot;
import com.tanksonline.shared.protocol.messages.ChatMessage;
import com.tanksonline.shared.protocol.messages.InputMessage;
import com.tanksonline.shared.protocol.messages.MapInit;
import com.tanksonline.shared.protocol.messages.PongMessage;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public final class GameScreen extends BorderPane {
    private final NetworkClient net;
    private final Runnable onExit;

    private final Canvas canvas = new Canvas(800, 600);
    private final GameRenderer renderer = new GameRenderer();
    private final InputController input = new InputController();

    private final ScheduledExecutorService inputLoop = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "client-input-loop");
        t.setDaemon(true);
        return t;
    });

    private volatile MapInit map;
    private volatile GameSnapshot snap;

    private final ListView<String> chatList = new ListView<>();
    private final TextField chatInput = new TextField();
    private final Button sendBtn = new Button("Send");
    private final Button exitBtn = new Button("Exit");

    private final AtomicLong pingMs = new AtomicLong(0);

    public GameScreen(NetworkClient net, Runnable onExit) {
        this.net = net;
        this.onExit = onExit;

        setPadding(new Insets(10));
        setCenter(wrapCanvas());
        setRight(chatPanel());
        setTop(topBar());

        net.addMapListener(m -> Platform.runLater(() -> this.map = m));
        net.addSnapshotListener(s -> this.snap = s);
        net.addChatListener(this::onChat);
        net.addPongListener(this::onPong);

        startInputLoop();
        startRenderLoop();
    }

    public void requestFocusForInput() {
        Platform.runLater(() -> {
            Scene scene = getScene();
            if (scene != null) {
                input.attach(scene, () -> net.fire());
                canvas.requestFocus();
            }
        });
    }

    private Pane wrapCanvas() {
        StackPane p = new StackPane(canvas);

        double pad = 6.0;
        p.setPadding(new Insets(pad));

        double max = 8192.0; // можно 4096.0 если всё еще будут проблемы на GPU

        var w = Bindings.min(max, Bindings.max(1.0, p.widthProperty().subtract(pad * 2)));
        var h = Bindings.min(max, Bindings.max(1.0, p.heightProperty().subtract(pad * 2)));

        canvas.widthProperty().bind(w);
        canvas.heightProperty().bind(h);

        return p;
    }

    private VBox chatPanel() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(6));
        box.setPrefWidth(320);

        Label title = new Label("Chat");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        HBox inputRow = new HBox(8, chatInput, sendBtn);
        HBox.setHgrow(chatInput, Priority.ALWAYS);

        sendBtn.setOnAction(e -> sendChat());
        chatInput.setOnAction(e -> sendChat());

        box.getChildren().addAll(title, chatList, inputRow);
        VBox.setVgrow(chatList, Priority.ALWAYS);
        return box;
    }

    private HBox topBar() {
        HBox bar = new HBox(10);
        bar.setPadding(new Insets(6));

        Label info = new Label("WASD/Arrows — move, SPACE — fire");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        exitBtn.setOnAction(e -> {
            shutdown();
            onExit.run();
        });

        bar.getChildren().addAll(info, spacer, exitBtn);
        return bar;
    }

    private void sendChat() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) return;

        String from = "P" + net.playerId();
        net.sendChat(from, text);
        chatInput.clear();
    }

    private void onChat(ChatMessage msg) {
        Platform.runLater(() -> {
            chatList.getItems().add(msg.from() + ": " + msg.text());
            chatList.scrollTo(chatList.getItems().size() - 1);
        });
    }

    private void onPong(PongMessage pong) {
        long now = System.currentTimeMillis();
        long rtt = Math.max(0, now - pong.clientTimeMs());
        pingMs.set(rtt);
    }

    private void startInputLoop() {
        inputLoop.scheduleAtFixedRate(() -> {
            InputMessage im = input.snapshot();
            net.sendInput(im);
        }, 0, 50, TimeUnit.MILLISECONDS);
    }

    private void startRenderLoop() {
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                var g = canvas.getGraphicsContext2D();
                renderer.render(
                        g,
                        canvas.getWidth(),
                        canvas.getHeight(),
                        map,
                        snap,
                        net.playerId(),
                        pingMs.get()
                );
            }
        };
        timer.start();
    }

    private void shutdown() {
        inputLoop.shutdownNow();
        try { net.close(); } catch (Exception ignored) {}
    }
}
