package com.mavenbot;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

public class PrimaryController {

    // Vue affichée pour chaque onglet. Remplace par "termux" quand la vue existera.
    private static final String VIEW_CHAT = "startChat";
    private static final String VIEW_TERMUX = "secondary";

    private static final double SIDEBAR_WIDTH = 248.0;
    // Amplitude du swipe en pixels. Mets 600 pour un vrai swipe pleine largeur.
    private static final double SWIPE_DISTANCE = 72.0;

    // Démarre vite, finit très doucement
    private static final Interpolator EASE_OUT = Interpolator.SPLINE(0.16, 1.0, 0.3, 1.0);
    private static final Interpolator EASE_IN_OUT = Interpolator.SPLINE(0.65, 0.0, 0.35, 1.0);

    @FXML private VBox rootBox;
    @FXML private StackPane titleBar;
    @FXML private Button btnSidebar, btnMinimize, btnMaximize, btnClose;

    @FXML private StackPane pill;
    @FXML private Region pillThumb;
    @FXML private HBox pillTabs;
    @FXML private ToggleButton tabChat, tabTermux;
    @FXML private ToggleGroup modeGroup;

    @FXML private StackPane sidebarHost;
    @FXML private VBox sidebar;
    @FXML private StackPane contentArea;

    private static PrimaryController instance;

    private double xOffset = 0;
    private double yOffset = 0;

    private boolean sidebarOpen = false;
    private Timeline sidebarAnim;
    private Timeline pillAnim;
    private Timeline swipeAnim;

    private Parent currentView;
    private final Map<ToggleButton, Parent> views = new HashMap<>();

    @FXML
    public void initialize() {
        instance = this;

        loadBrandFont();
        setupWindowControls();
        setupContentClip();
        setupSidebar();
        setupPill();

        try {
            showView(viewFor(tabChat), 0);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------
    // Police du logotype
    // ------------------------------------------------------------
    private void loadBrandFont() {
        // fichier attendu : src/main/resources/com/mavenbot/fonts/DMSerifDisplay-Regular.ttf
        try (InputStream in = getClass().getResourceAsStream("fonts/DMSerifDisplay-Regular.ttf")) {
            if (in == null || Font.loadFont(in, 20) == null) {
                rootBox.getStyleClass().add("no-brand-font");
            }
        } catch (IOException e) {
            rootBox.getStyleClass().add("no-brand-font");
        }
    }

    // ------------------------------------------------------------
    // Fenêtre
    // ------------------------------------------------------------
    private void setupWindowControls() {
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
    }

    // Le contenu ne déborde jamais sur la sidebar pendant le swipe
    private void setupContentClip() {
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(contentArea.widthProperty());
        clip.heightProperty().bind(contentArea.heightProperty());
        contentArea.setClip(clip);
    }

    // ------------------------------------------------------------
    // Sidebar : la largeur s'ouvre, puis les entrées apparaissent une par une
    // ------------------------------------------------------------
    private void setupSidebar() {
        sidebarHost.setMinWidth(Region.USE_PREF_SIZE);
        sidebarHost.setMaxWidth(Region.USE_PREF_SIZE);
        sidebarHost.setPrefWidth(0.0);
        sidebarHost.setVisible(false);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(sidebarHost.widthProperty());
        clip.heightProperty().bind(sidebarHost.heightProperty());
        sidebarHost.setClip(clip);

        for (Node n : sidebar.getChildren()) {
            n.setOpacity(0.0);
            n.setTranslateX(-14.0);
        }

        btnSidebar.setOnAction(e -> setSidebarOpen(!sidebarOpen));
    }

    private void setSidebarOpen(boolean open) {
        sidebarOpen = open;

        if (open) {
            if (!btnSidebar.getStyleClass().contains("sidebar-btn-active")) {
                btnSidebar.getStyleClass().add("sidebar-btn-active");
            }
        } else {
            btnSidebar.getStyleClass().remove("sidebar-btn-active");
        }

        if (sidebarAnim != null) {
            sidebarAnim.stop();
        }

        Timeline tl = new Timeline();
        List<Node> items = sidebar.getChildren();

        if (open) {
            sidebarHost.setVisible(true);
            tl.getKeyFrames().add(new KeyFrame(Duration.millis(520),
                    new KeyValue(sidebarHost.prefWidthProperty(), SIDEBAR_WIDTH, EASE_OUT)));

            // "Menu" d'abord, puis chaque entrée avec un léger décalage
            for (int i = 0; i < items.size(); i++) {
                addNodeMotion(tl, items.get(i), 1.0, 0.0, 120.0 + i * 55.0, 420.0, EASE_OUT);
            }
        } else {
            tl.getKeyFrames().add(new KeyFrame(Duration.millis(380),
                    new KeyValue(sidebarHost.prefWidthProperty(), 0.0, EASE_IN_OUT)));

            for (Node n : items) {
                addNodeMotion(tl, n, 0.0, -14.0, 0.0, 160.0, EASE_IN_OUT);
            }
            tl.setOnFinished(e -> {
                if (!sidebarOpen) {
                    sidebarHost.setVisible(false);
                }
            });
        }

        sidebarAnim = tl;
        tl.play();
    }

    // Anime opacité et translation d'un nœud, avec un délai de départ
    private void addNodeMotion(Timeline tl, Node n, double toOpacity, double toX,
                               double delayMs, double durationMs, Interpolator ip) {
        tl.getKeyFrames().addAll(
                new KeyFrame(Duration.millis(delayMs),
                        new KeyValue(n.opacityProperty(), n.getOpacity()),
                        new KeyValue(n.translateXProperty(), n.getTranslateX())),
                new KeyFrame(Duration.millis(delayMs + durationMs),
                        new KeyValue(n.opacityProperty(), toOpacity, ip),
                        new KeyValue(n.translateXProperty(), toX, ip)));
    }

    // ------------------------------------------------------------
    // Pilule : un curseur unique glisse sous les onglets
    // ------------------------------------------------------------
    private void setupPill() {
        pillThumb.setMouseTransparent(true);

        // Si la mise en page change (police, DPI), le curseur se recale
        for (ToggleButton tab : new ToggleButton[] { tabChat, tabTermux }) {
            tab.layoutXProperty().addListener((o, a, b) -> syncThumb());
            tab.widthProperty().addListener((o, a, b) -> syncThumb());
        }

        modeGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            ToggleButton tab = (ToggleButton) newToggle;
            moveThumb(tab, true);

            // Termux arrive de la droite, Chat de la gauche
            int direction = (tab == tabTermux) ? 1 : -1;
            try {
                showView(viewFor(tab), direction);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private ToggleButton selectedTab() {
        return modeGroup.getSelectedToggle() == tabTermux ? tabTermux : tabChat;
    }

    private void syncThumb() {
        if (pillAnim != null && pillAnim.getStatus() == Animation.Status.RUNNING) {
            return;
        }
        moveThumb(selectedTab(), false);
    }

    private void moveThumb(ToggleButton target, boolean animate) {
        double x = target.getLayoutX();
        double w = target.getWidth();
        if (w <= 0) {
            return; // pas encore mis en page
        }
        if (pillAnim != null) {
            pillAnim.stop();
        }
        if (!animate) {
            pillThumb.setTranslateX(x);
            pillThumb.setPrefWidth(w);
            return;
        }
        pillAnim = new Timeline(new KeyFrame(Duration.millis(480),
                new KeyValue(pillThumb.translateXProperty(), x, EASE_OUT),
                new KeyValue(pillThumb.prefWidthProperty(), w, EASE_OUT)));
        pillAnim.play();
    }

    // ------------------------------------------------------------
    // Contenu : swipe horizontal avec fondu croisé
    // ------------------------------------------------------------
    private Parent viewFor(ToggleButton tab) throws IOException {
        Parent view = views.get(tab);
        if (view == null) {
            view = load(tab == tabTermux ? VIEW_TERMUX : VIEW_CHAT);
            views.put(tab, view);
        }
        return view;
    }

    private static Parent load(String fxml) throws IOException {
        return new FXMLLoader(App.class.getResource(fxml + ".fxml")).load();
    }

    /**
     * direction : 1 la nouvelle vue arrive de la droite, -1 de la gauche, 0 sans animation.
     */
    private void showView(Parent next, int direction) {
        if (next == currentView) {
            return;
        }

        // Si un swipe était en cours, on le coupe proprement
        if (swipeAnim != null) {
            swipeAnim.stop();
        }
        contentArea.getChildren().removeIf(n -> n != currentView);
        if (currentView != null) {
            currentView.setTranslateX(0.0);
            currentView.setOpacity(1.0);
        }

        final Parent old = currentView;
        currentView = next;

        if (old == null || direction == 0) {
            next.setTranslateX(0.0);
            next.setOpacity(1.0);
            contentArea.getChildren().setAll(next);
            return;
        }

        next.setOpacity(0.0);
        next.setTranslateX(direction * SWIPE_DISTANCE);
        contentArea.getChildren().add(next);

        swipeAnim = new Timeline(
                // l'ancienne vue part en premier
                new KeyFrame(Duration.millis(240),
                        new KeyValue(old.opacityProperty(), 0.0, Interpolator.EASE_IN),
                        new KeyValue(old.translateXProperty(), -direction * SWIPE_DISTANCE * 0.6, EASE_OUT)),
                // la nouvelle vue attend un instant avant d'apparaître
                new KeyFrame(Duration.millis(90),
                        new KeyValue(next.opacityProperty(), 0.0),
                        new KeyValue(next.translateXProperty(), direction * SWIPE_DISTANCE)),
                new KeyFrame(Duration.millis(560),
                        new KeyValue(next.opacityProperty(), 1.0, EASE_OUT),
                        new KeyValue(next.translateXProperty(), 0.0, EASE_OUT)));
        swipeAnim.setOnFinished(e -> {
            contentArea.getChildren().remove(old);
            old.setTranslateX(0.0);
            old.setOpacity(1.0);
        });
        swipeAnim.play();
    }
    public static void setView(String fxml) throws IOException {
        if (instance == null) {
            return;
        }
        instance.showView(load(fxml), 0);
    }
}

