# Coach d'échecs

Analyse tes parties chess.com avec Stockfish, directement dans le navigateur.

- Colle une partie (PGN) ou ouvre des fichiers `.pgn` exportés de chess.com, plusieurs parties à la fois.
- Parties rangées par cadence (bullet, blitz, rapide, daily, bots).
- Chaque coup est évalué par Stockfish 18 lite, calculé sur ton ordinateur : imprécisions, erreurs, gaffes, meilleur coup et cause (pièce en prise, fourchette, mat raté…).
- Rubrique « Progrès » : priorités, tendances (parties récentes contre anciennes, les plus récentes comptent davantage), stats par phase, couleur, ouverture et cadence.
- Analyse interactive : déplace les pièces, Stockfish en direct (3 meilleures suites), « Réessayer ce coup ».
- « S'entraîner », Exercices par thème : 10 positions par jour au plus, prises dans un paquet de 100 (tes erreurs les plus coûteuses, fréquentes et récentes, sans doublons). Réussie du premier coup, une position sort du paquet ; ratée, elle revient un autre jour. Jusqu'à 3 positions par jour sont nouvelles et visent le même type d'erreur.
- L'objectif suivi : le nombre de gaffes par partie, par type, sur les 30 dernières parties. L'entraînement insiste sur le type le plus fréquent et passe au suivant quand il est réglé.
- Causes précises des erreurs (pièce posée sur une case attaquée, menace ignorée, défenseur retiré, prise d'une pièce défendue, fourchette, clouage, enfilade…), avec conseils adaptés à la cadence et temps passé sur le coup.
- Rubrique « S'entraîner » (ouverte au démarrage) : séance du jour, en mode « Approfondir » (type de gaffe en cours) ou « Varier » (un type différent chaque jour), objectif chiffré de la semaine et défi à faire dans tes parties.
- Objectif de pendule en 10 min : finir avec moins de 3 min, suivi sur les 10 dernières parties et affiché dans chaque partie.
- Trois rubriques seulement (S'entraîner, Parties, Progrès) et les réglages derrière une icône. Les explications longues sont dans des blocs repliables.
- Les conseils viennent de règles fixes appliquées aux évaluations de Stockfish.

## IA locale (optionnelle)

Une IA qui tourne sur ton PC avec [Ollama](https://ollama.com) rédige des explications de coups, des bilans de partie, le mot du coach et le débrief des séances. Elle ne juge jamais la position : elle reçoit une fiche de faits calculés par Stockfish, et tout texte qui cite un coup absent de cette fiche est écarté. Tes parties ne quittent pas ton ordinateur.

1. Installe Ollama, puis télécharge un modèle selon la mémoire de ta carte graphique : `ollama pull qwen3.5:9b` (8 à 12 Go), `ollama pull gpt-oss:20b` (16 Go ou plus), `ollama pull qwen3.5:4b` (moins, ou sans carte graphique).
2. Autorise le site : `setx OLLAMA_ORIGINS "https://aug769.github.io"` (Windows), puis quitte et relance Ollama.
3. Dans Réglages, « IA locale » : coche « Activer l'IA locale », puis « Tester la connexion ».

## Sur téléphone

Ouvre le site dans Chrome (Android) puis menu ⋮ → « Installer l'application », ou dans Safari (iPhone) Partager → « Sur l'écran d'accueil ». L'appli s'ouvre en plein écran et fonctionne sans réseau (`sw.js`, `manifest.webmanifest`).

## Synchronisation Google Drive (optionnelle)

Réglages → Google Drive → « Connecter Google Drive » affiche les étapes. Il faut créer une fois un client OAuth « Application Web » dans ton propre projet Google, avec l'adresse du site comme URI de redirection.

- L'ID et le code secret du client restent dans le navigateur. Ne les ajoute jamais à ce dépôt.
- Accès demandé : `drive.file`, c'est-à-dire seulement les fichiers créés par l'appli (dossier « Coach échecs »).
- Les parties sont réparties en 16 fichiers `parties-XX.json.gz`, plus `progression.json.gz` (réglages, ouvertures, séance du jour). Seuls les morceaux modifiés sont renvoyés.
- Deux appareils utilisés en même temps sont fusionnés partie par partie et exercice par exercice. Les suppressions suivent aussi.
- Restent propres à chaque appareil : thème, taille d'affichage, IA locale.

## Où sont tes données

- Dans ton navigateur (IndexedDB), sur ton appareil. Rien n'est envoyé ailleurs, sauf vers ton propre Google Drive si tu le connectes.
- Dans Chrome ou Edge : sauvegarde automatique dans un fichier `.json` que tu choisis une fois.
- Ailleurs : un fichier de sauvegarde est téléchargé à chaque import, ou à la demande.
- Pour tout restaurer : Parties → « Ajouter des parties » → « Ouvrir un fichier » → choisis la sauvegarde `.json`.

## Crédits

- [Stockfish.js](https://github.com/nmrugg/stockfish.js) 18 lite, GPLv3 : voir `stockfish-license.txt`.
- [chess.js](https://github.com/jhlywa/chess.js), licence BSD : voir `chessjs-license.txt`.
- [qrcode-generator](https://github.com/kazuhikoarase/qrcode-generator) de Kazuhiko Arase, licence MIT.
- Noms d'ouvertures : [lichess chess-openings](https://github.com/lichess-org/chess-openings), CC0.
- Positions nouvelles (`pz` dans `openings.json`) : 1 521 exercices de la [base Lichess](https://database.lichess.org/#puzzles), CC0, solutions revérifiées par Stockfish. Extrait pris dans [lichess-combined-puzzle-game-db](https://github.com/mcognetta/lichess-combined-puzzle-game-db), CC0.
