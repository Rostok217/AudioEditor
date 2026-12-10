package com.plusqk.audioeditor.client;

import com.plusqk.audioeditor.client.core.LoginController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle("Audio Editor — Desktop");
        LoginController controller = new LoginController(stage);

        var iconStream = getClass().getResourceAsStream("/icons/icon.ico");
        if (iconStream != null) {
            stage.getIcons().add(new Image(iconStream));
        }
        stage.setScene(new Scene(controller.getUiRoot(), 960, 640));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}