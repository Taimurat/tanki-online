package com.tanksonline.client;

import com.tanksonline.client.app.AppController;
import javafx.application.Application;
import javafx.stage.Stage;

public final class Main extends Application {
    @Override
    public void start(Stage stage) {
        new AppController(stage).start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
