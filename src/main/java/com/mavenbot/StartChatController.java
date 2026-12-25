package com.mavenbot;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.task.list.items.TaskListItemsExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import io.github.cdimascio.dotenv.Dotenv;
import java.util.List;

public class StartChatController {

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

    private final List<Extension> extensions = List.of(
            TablesExtension.create(),
            StrikethroughExtension.create(),
            TaskListItemsExtension.create()
    );
    private final Parser mdParser = Parser.builder().extensions(extensions).build();
    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder().extensions(extensions).build();

    private boolean isFirstMessage = true;

    @FXML
    public void initialize() {
        btnSend.setOnAction(e -> envoyerMessage());

        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                envoyerMessage();
            }
        });
    }

    private void envoyerMessage() {
        String prompt = messageInput.getText();
        if (prompt == null || prompt.isBlank()) return;

        if (isFirstMessage) {
            welcomeBox.setVisible(false);
            welcomeBox.setManaged(false);
            chatScroll.setVisible(true);
            chatScroll.setManaged(true);
            isFirstMessage = false;
        }

        messageInput.clear();
        btnSend.setDisable(true);

        ajouterBulleUtilisateur(prompt.trim());

        WebView botWebView = ajouterBulleBot();
        afficherHtmlDansBulle(botWebView, "*Maven réfléchit...*");

        Task<String> geminiTask = new Task<>() {
            @Override
            protected String call() {
                GenerateContentResponse response = client.models.generateContent(
                        "gemini-3.5-flash-lite",
                        prompt,
                        null
                );
                return response.text();
            }
        };

        geminiTask.setOnSucceeded(e -> {
            afficherHtmlDansBulle(botWebView, geminiTask.getValue());
            btnSend.setDisable(false);
        });

        geminiTask.setOnFailed(e -> {
            Throwable err = geminiTask.getException();
            String msg = (err != null) ? err.getMessage() : "Erreur inconnue";
            afficherHtmlDansBulle(botWebView, "**Erreur :** " + msg);
            btnSend.setDisable(false);
        });

        Thread thread = new Thread(geminiTask);
        thread.setDaemon(true);
        thread.start();
    }

    private void ajouterBulleUtilisateur(String texte) {
        Label bulle = new Label(texte);
        bulle.setWrapText(true);
        bulle.setMaxWidth(460.0);
        bulle.getStyleClass().add("user-bubble");

        HBox ligne = new HBox(bulle);
        ligne.setAlignment(Pos.CENTER_RIGHT);

        messagesContainer.getChildren().add(ligne);
        scrollToBottom();
    }

    private WebView ajouterBulleBot() {
        WebView webView = new WebView();
        webView.setPageFill(Color.TRANSPARENT);
        webView.setPrefWidth(540.0);
        webView.setMaxWidth(540.0);
        webView.setPrefHeight(45.0);
        webView.setContextMenuEnabled(false);

        webView.getEngine().getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                PauseTransition pause = new PauseTransition(Duration.millis(60));
                pause.setOnFinished(event -> {
                    Object heightObj = webView.getEngine().executeScript(
                            "document.getElementById('content-wrapper').offsetHeight"
                    );
                    if (heightObj instanceof Number) {
                        double height = ((Number) heightObj).doubleValue();
                        webView.setPrefHeight(height + 16);
                        webView.setMinHeight(height + 16);
                        scrollToBottom();
                    }
                });
                pause.play();
            }
        });

        VBox bulleConteneur = new VBox(webView);
        bulleConteneur.getStyleClass().add("bot-bubble");
        bulleConteneur.setMaxWidth(560.0);

        HBox ligne = new HBox(bulleConteneur);
        ligne.setAlignment(Pos.CENTER_LEFT);

        messagesContainer.getChildren().add(ligne);
        scrollToBottom();
        return webView;
    }

    private void afficherHtmlDansBulle(WebView webView, String markdown) {
        Node document = mdParser.parse(markdown != null ? markdown : "");
        String bodyHtml = htmlRenderer.render(document);

        String fullHtml = """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
            <meta charset="UTF-8">
            <style>
                body {
                    font-family: 'Segoe UI', 'Segoe UI Emoji', 'Apple Color Emoji', sans-serif;
                    font-size: 14px;
                    color: #1E293B;
                    margin: 0;
                    padding: 2px;
                    line-height: 1.5;
                    background-color: transparent;
                    overflow: hidden;
                    word-wrap: break-word;
                }
                p { margin: 0 0 8px 0; }
                p:last-child { margin-bottom: 0; }
                h1, h2, h3 { color: #0F172A; margin: 12px 0 6px 0; }
                h1 { font-size: 18px; }
                h2 { font-size: 16px; }
                h3 { font-size: 15px; }
                ul, ol { margin: 4px 0 8px 0; padding-left: 20px; }
                li { margin-bottom: 4px; }
                code {
                    background-color: #F1F5F9;
                    color: #0F172A;
                    border: 1px solid #E2E8F0;
                    padding: 1px 5px;
                    border-radius: 4px;
                    font-family: 'Consolas', monospace;
                    font-size: 13px;
                }
                pre {
                    background-color: #F8FAFC;
                    color: #1E293B;
                    border: 1px solid #E2E8F0;
                    padding: 10px 12px;
                    border-radius: 8px;
                    overflow-x: auto;
                    margin: 8px 0;
                }
                pre code {
                    background-color: transparent;
                    border: none;
                    color: inherit;
                    padding: 0;
                }
                table {
                    border-collapse: collapse;
                    width: 100%;
                    margin: 8px 0;
                    font-size: 13px;
                }
                th, td {
                    border: 1px solid #CBD5E1;
                    padding: 6px 10px;
                    text-align: left;
                }
                th {
                    background-color: #F1F5F9;
                    font-weight: 600;
                }
                blockquote {
                    border-left: 3px solid #3B82F6;
                    margin: 6px 0;
                    padding-left: 10px;
                    color: #475569;
                }
                hr {
                    border: none;
                    border-top: 1px solid #E2E8F0;
                    margin: 10px 0;
                }
            </style>
            </head>
            <body>
                <div id="content-wrapper">""" + bodyHtml + """
                </div>
            </body>
            </html>
            """;

        webView.getEngine().loadContent(fullHtml, "text/html");
    }

    private void scrollToBottom() {
        Platform.runLater(() -> chatScroll.setVvalue(1.0));
    }
}
