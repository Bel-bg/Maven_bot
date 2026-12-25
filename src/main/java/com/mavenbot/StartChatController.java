package com.mavenbot;

import com.google.genai.Client;
import com.google.genai.ResponseStream;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.google.genai.types.ThinkingConfig;
import io.github.cdimascio.dotenv.Dotenv;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

public class StartChatController {

    private static final String MODEL = "gemini-3.5-flash-lite";

    // Sans niveau de réflexion explicite, flash-lite reste en "minimal" et ne renvoie presque rien.
    private static final GenerateContentConfig CONFIG = GenerateContentConfig.builder()
            .thinkingConfig(ThinkingConfig.builder()
                    .includeThoughts(true)
                    .thinkingLevel("medium")
                    .build())
            .build();

    @FXML private VBox welcomeBox;
    @FXML private ScrollPane chatScroll;
    @FXML private VBox messagesContainer;
    @FXML private TextArea messageInput;
    @FXML private Button btnSend;

    private final Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing()
            .load();

    private final Client client = Client.builder()
            .apiKey(dotenv.get("GEMINI_API_KEY"))
            .build();

    private boolean isFirstMessage = true;
    // Faux dès que l'utilisateur remonte : on ne le ramène pas de force en bas.
    private boolean suivreLeBas = true;

    @FXML
    public void initialize() {
        btnSend.setOnAction(e -> envoyerMessage());

        chatScroll.addEventFilter(ScrollEvent.SCROLL, e -> {
            if (e.getDeltaY() > 0) suivreLeBas = false;
            else if (chatScroll.getVvalue() >= 0.95) suivreLeBas = true;
        });
        // Pour ceux qui utilisent quand même la barre de défilement.
        chatScroll.addEventFilter(MouseEvent.MOUSE_RELEASED,
                e -> suivreLeBas = chatScroll.getVvalue() >= 0.99);

        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                envoyerMessage();
            }
        });
    }

    private void envoyerMessage() {
        // Le bouton désactivé signifie qu'une réponse est en cours (Entrée contournait ce blocage).
        if (btnSend.isDisabled()) return;

        String saisie = messageInput.getText();
        if (saisie == null || saisie.isBlank()) return;
        String prompt = saisie.strip();

        if (isFirstMessage) {
            afficherZoneDeChat();
        }

        messageInput.clear();
        btnSend.setDisable(true);
        suivreLeBas = true;
        ajouterBulleUtilisateur(prompt);

        BulleBot bulle = ajouterBulleBot();

        Task<Void> geminiTask = new Task<>() {
            @Override
            protected Void call() {
                try (ResponseStream<GenerateContentResponse> flux =
                             client.models.generateContentStream(MODEL, prompt, CONFIG)) {
                    for (GenerateContentResponse fragment : flux) {
                        List<Part> parts = fragment.parts();
                        if (parts == null) continue;
                        for (Part part : parts) {
                            String texte = part.text().orElse("");
                            boolean estUnePensee = part.thought().orElse(false);
                            if (!texte.isEmpty()) {
                                Platform.runLater(() -> bulle.ajouter(texte, estUnePensee));
                            }
                        }
                    }
                }
                return null;
            }
        };

        geminiTask.setOnSucceeded(e -> {
            bulle.terminer(null);
            btnSend.setDisable(false);
        });

        geminiTask.setOnFailed(e -> {
            Throwable err = geminiTask.getException();
            bulle.terminer(err != null ? err.getMessage() : "Erreur inconnue");
            btnSend.setDisable(false);
        });

        Thread thread = new Thread(geminiTask);
        thread.setDaemon(true);
        thread.start();
    }

    private void afficherZoneDeChat() {
        welcomeBox.setVisible(false);
        welcomeBox.setManaged(false);
        chatScroll.setVisible(true);
        chatScroll.setManaged(true);
        isFirstMessage = false;
    }

    private void ajouterBulleUtilisateur(String texte) {
        Label bulle = new Label(texte);
        bulle.setWrapText(true);
        bulle.setMaxWidth(460.0);
        bulle.getStyleClass().add("user-bubble");

        ajouterLigne(bulle, Pos.CENTER_RIGHT);
    }

    private BulleBot ajouterBulleBot() {
        BulleBot bulle = new BulleBot(this::scrollToBottom);

        // La WebView avale la molette : on la redirige vers la conversation.
        bulle.vue().addEventFilter(ScrollEvent.SCROLL, e -> {
            defiler(e.getDeltaY());
            e.consume();
        });

        VBox conteneur = new VBox(bulle.vue());
        conteneur.getStyleClass().add("bot-bubble");
        conteneur.setMaxWidth(580.0);

        ajouterLigne(conteneur, Pos.CENTER_LEFT);
        return bulle;
    }

    private void defiler(double deltaY) {
        double cache = chatScroll.getContent().getBoundsInLocal().getHeight()
                - chatScroll.getViewportBounds().getHeight();
        if (cache > 0) {
            double v = chatScroll.getVvalue() - deltaY / cache;
            chatScroll.setVvalue(Math.max(0, Math.min(1, v)));
        }
    }

    private void ajouterLigne(javafx.scene.Node contenu, Pos alignement) {
        HBox ligne = new HBox(contenu);
        ligne.setAlignment(alignement);
        messagesContainer.getChildren().add(ligne);
        scrollToBottom();
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            if (!suivreLeBas) return;
            chatScroll.layout();
            chatScroll.setVvalue(1.0);
        });
    }
}
