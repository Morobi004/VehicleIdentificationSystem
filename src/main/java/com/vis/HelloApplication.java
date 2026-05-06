package com.vis;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/vis/view/LoginView.fxml"));
        Scene scene = new Scene(loader.load(), 480, 560);
        scene.getStylesheets().add(
                getClass().getResource("/com/vis/view/styles.css").toExternalForm());

        stage.setTitle("Vehicle Identification System — Login");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
