package com.mavenbot;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.concurrent.Worker;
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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Une réponse du bot, mise à jour au fil du flux. À manipuler sur le thread JavaFX uniquement. */
class BulleBot {

    // Groupe 1 : code (laissé tel quel). Groupe 2 : formules (mises à l'abri du Markdown).
    private static final Pattern CODE_OU_MATH = Pattern.compile(
            "(```.*?```|~~~.*?~~~|`[^`\\n]*`)"
            + "|(\\$\\$.+?\\$\\$"
            + "|\\\\\\[.+?\\\\\\]"
            + "|\\\\\\(.+?\\\\\\)"
            + "|(?<![\\\\$])\\$(?![\\s$])[^$\\n]+?(?<![\\s\\\\])\\$(?!\\d))",
            Pattern.DOTALL
    );

    private static final String HTML_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
            <meta charset="UTF-8">
            <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.19.1/dist/katex.min.css">
            <script src="https://cdn.jsdelivr.net/npm/katex@0.19.1/dist/katex.min.js"></script>
            <script src="https://cdn.jsdelivr.net/npm/katex@0.19.1/dist/contrib/auto-render.min.js"></script>
            <script src="https://cdn.jsdelivr.net/npm/@twemoji/api@17.0.3/dist/twemoji.min.js" crossorigin="anonymous"></script>
            <style>
                body {
                    font-family: 'Segoe UI', 'Ubuntu', 'Noto Color Emoji', 'Segoe UI Emoji', sans-serif;
                    font-size: 14px;
                    color: #1E293B;
                    margin: 0;
                    padding: 2px;
                    line-height: 1.55;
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
                img.emoji {
                    height: 1.15em;
                    width: 1.15em;
                    margin: 0 0.05em 0 0.1em;
                    vertical-align: -0.2em;
                }
                code {
                    background-color: #F1F5F9;
                    color: #0F172A;
                    border: 1px solid #E2E8F0;
                    padding: 1px 5px;
                    border-radius: 4px;
                    font-family: 'Consolas', 'Ubuntu Mono', monospace;
                    font-size: 13px;
                }
                pre {
                    background-color: #F8FAFC;
                    border: 1px solid #E2E8F0;
                    padding: 10px 12px;
                    border-radius: 8px;
                    white-space: pre-wrap;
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
                th { background-color: #F1F5F9; font-weight: 600; }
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
                details { color: #64748B; border-left: 2px solid #CBD5E1; padding-left: 10px; margin-bottom: 10px; font-size: 13px; }
                summary { cursor: pointer; margin-bottom: 4px; }
            </style>
            </head>
            <body>
                <div id="content-wrapper">
                    <details id="pensee" open style="display:none">
                        <summary>Réflexion</summary>
                        <div id="pensee-corps"></div>
                    </details>
                    <div id="reponse"><p><em>Maven réfléchit...</em></p></div>
                </div>
                <script>
                    function decorer(el) {
                        if (typeof twemoji !== 'undefined') {
                            twemoji.parse(el, { folder: 'svg', ext: '.svg' });
                        }
                        if (typeof renderMathInElement !== 'undefined') {
                            renderMathInElement(el, {
                                delimiters: [
                                    { left: '$$', right: '$$', display: true },
                                    { left: '$', right: '$', display: false },
                                    { left: '\\\\(', right: '\\\\)', display: false },
                                    { left: '\\\\[', right: '\\\\]', display: true }
                                ],
                                throwOnError: false
                            });
                        }
                    }
                    var repliee = false;
                    function maj(pensee, reponse) {
                        var bloc = document.getElementById('pensee');
                        if (pensee) {
                            bloc.style.display = 'block';
                            var corps = document.getElementById('pensee-corps');
                            corps.innerHTML = pensee;
                            decorer(corps);
                        }
                        if (reponse) {
                            // La réflexion se replie une seule fois, quand la réponse commence.
                            if (!repliee) { bloc.open = false; repliee = true; }
                            var zone = document.getElementById('reponse');
                            zone.innerHTML = reponse;
                            decorer(zone);
                        } else if (pensee) {
                            document.getElementById('reponse').innerHTML = '';
                        }
                    }
                </script>
            </body>
            </html>
            """;

    private static final List<Extension> extensions = List.of(
            TablesExtension.create(),
            StrikethroughExtension.create(),
            TaskListItemsExtension.create()
    );

    private static final Parser mdParser = Parser.builder()
            .extensions(extensions)
            .build();

    // La réponse du modèle n'est pas fiable : pas de HTML brut ni de liens "javascript:".
    private static final HtmlRenderer htmlRenderer = HtmlRenderer.builder()
            .extensions(extensions)
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    private final WebView webView = new WebView();
    private final StringBuilder pensee = new StringBuilder();
    private final StringBuilder reponse = new StringBuilder();
    private final Runnable apresRendu;
    // Au plus un rendu toutes les 100 ms : redessiner à chaque fragment ferait ramer l'interface.
    private final Timeline rafraichissement;
    private boolean aRendre = false;
    private boolean termine = false;

    BulleBot(Runnable apresRendu) {
        this.apresRendu = apresRendu;

        webView.setPageFill(Color.TRANSPARENT);
        webView.setPrefWidth(560.0);
        webView.setMaxWidth(560.0);
        webView.setPrefHeight(45.0);
        webView.setContextMenuEnabled(false);
        webView.getEngine().getLoadWorker().stateProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == Worker.State.SUCCEEDED) ajusterPlusTard();
        });
        // Clic sur "Réflexion" : la hauteur change, il faut la recalculer.
        webView.setOnMouseReleased(e -> ajusterPlusTard());
        webView.getEngine().loadContent(HTML_TEMPLATE, "text/html");

        rafraichissement = new Timeline(new KeyFrame(Duration.millis(100), e -> rendre()));
        rafraichissement.setCycleCount(Timeline.INDEFINITE);
        rafraichissement.play();
    }

    WebView vue() {
        return webView;
    }

    void ajouter(String texte, boolean estUnePensee) {
        (estUnePensee ? pensee : reponse).append(texte);
        aRendre = true;
    }

    void terminer(String erreur) {
        if (erreur != null) {
            reponse.append("\n\n**Erreur :** ").append(erreur);
        } else if (reponse.isEmpty()) {
            reponse.append("*Réponse vide.*");
        }
        aRendre = true;
        termine = true;
    }

    private void rendre() {
        if (webView.getEngine().getLoadWorker().getState() != Worker.State.SUCCEEDED) return;

        if (aRendre) {
            aRendre = false;
            webView.getEngine().executeScript("maj("
                    + enChaineJs(enHtml(pensee.toString())) + ","
                    + enChaineJs(enHtml(reponse.toString())) + ")");
            ajusterHauteur();
        }
        if (termine) {
            rafraichissement.stop();
            ajusterPlusTard(); // images et polices peuvent arriver après le texte
        }
    }

    private void ajusterPlusTard() {
        PauseTransition pause = new PauseTransition(Duration.millis(250));
        pause.setOnFinished(e -> ajusterHauteur());
        pause.play();
    }

    private void ajusterHauteur() {
        Object hauteur = webView.getEngine().executeScript(
                "var el = document.getElementById('content-wrapper'); el ? el.offsetHeight : null"
        );
        if (hauteur instanceof Number n) {
            double h = n.doubleValue() + 20;
            webView.setMinHeight(h);
            webView.setPrefHeight(h);
            webView.setMaxHeight(h);
            apresRendu.run();
        }
    }

    private static String enChaineJs(String s) {
        return "\"" + s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n") + "\"";
    }

    private static String enHtml(String markdown) {
        List<String> formules = new ArrayList<>();
        String texte = protegerFormules(markdown, formules);

        Node document = mdParser.parse(texte);
        String corps = htmlRenderer.render(document);

        for (int i = 0; i < formules.size(); i++) {
            corps = corps.replace("MATHPH" + i + "X", echapperHtml(formules.get(i)));
        }
        return encoderEmojis(corps);
    }

    // Sans ça, Markdown mange les "\" et interprète les "_" à l'intérieur des formules.
    private static String protegerFormules(String markdown, List<String> formules) {
        Matcher m = CODE_OU_MATH.matcher(markdown);
        StringBuilder resultat = new StringBuilder();
        while (m.find()) {
            String remplacement = m.group();
            if (m.group(2) != null) {
                formules.add(m.group(2));
                remplacement = "MATHPH" + (formules.size() - 1) + "X";
            }
            m.appendReplacement(resultat, Matcher.quoteReplacement(remplacement));
        }
        m.appendTail(resultat);
        return resultat.toString();
    }

    private static String echapperHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // WebView peut casser les caractères hors BMP (emojis) : on les passe en entités HTML.
    private static String encoderEmojis(String html) {
        StringBuilder sb = new StringBuilder(html.length());
        html.codePoints().forEach(cp -> {
            if (cp > 0xFFFF) {
                sb.append("&#x").append(Integer.toHexString(cp)).append(';');
            } else {
                sb.appendCodePoint(cp);
            }
        });
        return sb.toString();
    }
}
