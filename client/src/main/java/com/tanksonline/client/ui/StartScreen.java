package com.tanksonline.client.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public final class StartScreen extends VBox {

    @FunctionalInterface
    public interface OnConnect {
        void connect(String host, int port, String name);
    }

    public StartScreen(OnConnect onConnect) {
        setPadding(new Insets(18));
        setSpacing(12);

        Label title = new Label("Tanks Online — Connect");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        TextField host = new TextField("127.0.0.1");
        TextField port = new TextField("5050");
        TextField name = new TextField("Player");

        Button connect = new Button("Connect");
        connect.setDefaultButton(true);

        Label hint = new Label("Run :server first, then connect 2 clients.");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.addRow(0, new Label("Host:"), host);
        grid.addRow(1, new Label("Port:"), port);
        grid.addRow(2, new Label("Name:"), name);

        connect.setOnAction(e -> {
            int p = Integer.parseInt(port.getText().trim());
            onConnect.connect(host.getText().trim(), p, name.getText().trim());
        });

        getChildren().addAll(title, grid, connect, hint);
    }
}
