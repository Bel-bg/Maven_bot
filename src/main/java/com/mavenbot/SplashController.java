package com.mavenbot;

import java.io.IOException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.KeyValue;
import javafx.fxml.FXML;
import javafx.scene.control.ProgressBar;
import javafx.stage.Stage;
import javafx.util.Duration;

public class SplashController {
    

    @FXML
    private ProgressBar progressBar;

    @FXML
    public void initialize() {
        Timeline timeline = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(progressBar.progressProperty(), 0)),
            new KeyFrame(Duration.seconds(3), new KeyValue(progressBar.progressProperty(), 1))
        );

        timeline.setOnFinished(event -> {
            try {
                Stage splashStage = (Stage) progressBar.getScene().getWindow();
                splashStage.close();

                App.showMainStage();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        timeline.play();
    }
}
