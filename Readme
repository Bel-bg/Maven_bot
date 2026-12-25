# Maven Bot

Un assistant de bureau en JavaFX, branché sur l'API Gemini. À terme, il devra aussi surveiller l'état de ta machine (CPU, mémoire, disque, réseau).

![Écran de démarrage](screenshots/splash.png)

## Aperçu

![Début d'une conversation](screenshots/start.png)

![Rendu de formules mathématiques](screenshots/maths.png)

![Suite du rendu : tableau et code](screenshots/maths_suite.png)

## Ce qui marche aujourd'hui

- Discussion avec Gemini, réponse affichée au fur et à mesure
- Résumés de la réflexion du modèle, repliables
- Rendu Markdown : tableaux, listes de tâches, blocs de code
- Formules mathématiques (KaTeX) et emojis (Twemoji)

## Ce qui est prévu

- Lecture des informations système : CPU, mémoire, disque, réseau
- Exécution de commandes dans le terminal, uniquement après accord explicite de l'utilisateur
- Mémoire de la conversation (pour l'instant, chaque message est traité seul)

## Lancer le projet

Prérequis : JDK 21, Maven, une connexion internet et une [clé API Gemini](https://aistudio.google.com/apikey).

1. Crée un fichier `.env` à la racine du projet :

   ```
   GEMINI_API_KEY=ta_cle_ici
   ```

2. Lance l'application :

   ```bash
   mvn clean javafx:run
   ```

## Technologies

Java 21, JavaFX 21, SDK Google Gen AI, commonmark-java, Ikonli, dotenv-java, KaTeX, Twemoji.

## Interface

Objectif : une interface légère, simple et élégante. Couleur de fond de l'écran de démarrage : `#F4F6FA`.