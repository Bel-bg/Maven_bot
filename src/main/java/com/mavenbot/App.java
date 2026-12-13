package com.mavenbot;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;

    
    @Override
    public void start(Stage splashStage) throws IOException {
        Scene splashScene = new Scene(loadFXML("splash"));
        splashStage.initStyle(StageStyle.UNDECORATED);
        splashStage.setScene(splashScene);
        splashStage.centerOnScreen();
        splashStage.show();
    }


    public static void  showMainStage() throws IOException {
        Stage mainStage = new Stage();
        mainStage.initStyle(StageStyle.UNDECORATED);
        scene = new Scene(loadFXML("primary"), 640, 480);
        mainStage.setTitle("Maven Bot");
        mainStage.setScene(scene);
        mainStage.centerOnScreen();
        mainStage.show();
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        launch();
    }

}