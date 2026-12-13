package com.mavenbot;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class PrimaryController {
    @FXML private HBox titleBar;
    @FXML private Button btnSidebar, btnMinimize, btnMaximize, btnClose;
    @FXML private ToggleButton tabChat, tabTermux;
    @FXML private ToggleGroup modeGroup;
    @FXML private  StackPane contentArea;
    private static StackPane staticContentArea;

    private double xOffset = 0;
    private double yOffset = 0;
    

    @FXML
    public void initialize() {
        staticContentArea = contentArea;

        titleBar.setOnMousePressed(event -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });

        titleBar.setOnMouseDragged(event -> {
            Stage stage = (Stage) titleBar.getScene().getWindow();
            stage.setX(event.getScreenX() - xOffset);
            stage.setY(event.getScreenY() - yOffset);
        });

        btnMinimize.setOnAction(e -> {
            Stage stage = (Stage) btnMinimize.getScene().getWindow();
            stage.setIconified(true);
        });

        btnMaximize.setOnAction(e -> {
            Stage stage = (Stage) btnMaximize.getScene().getWindow();
            stage.setMaximized(!stage.isMaximized());
        });

        btnClose.setOnAction(e -> {
            Stage stage = (Stage) btnClose.getScene().getWindow();
            stage.close();
        });

        modeGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            try {
                if (newToggle == tabChat) {
                    setView("secondary");
                } else if (newToggle == tabTermux) {
                    setView("secondary");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        try {
            setView("secondary");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void setView(String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent view = loader.load();
        staticContentArea.getChildren().setAll(view);
    }
    @FXML
    private void switchToSecondary() throws IOException {
        App.setRoot("secondary");
    }
}
