# Coach d'échecs

Analyse tes parties chess.com avec Stockfish, directement dans le navigateur.

- Colle une partie (PGN) ou ouvre des fichiers `.pgn` exportés de chess.com, plusieurs parties à la fois.
- Parties rangées par cadence (bullet, blitz, rapide, daily, bots).
- Chaque coup est évalué par Stockfish 18 lite, calculé sur ton ordinateur : imprécisions, erreurs, gaffes, meilleur coup et cause (pièce en prise, fourchette, mat raté…).
- Page « Mes habitudes » : priorités, tendances (parties récentes contre anciennes, les plus récentes comptent davantage), stats par phase, couleur, ouverture et cadence.
- Analyse interactive : déplace les pièces, Stockfish en direct (3 meilleures suites), « Réessayer ce coup ».
- Page « Entraînement » : exercices tirés de tes propres erreurs (indices, vérification par Stockfish, explication), répétition espacée des positions ratées, positions d'ouverture où tu te trompes souvent.
- Causes précises des erreurs (pièce posée sur une case attaquée, menace ignorée, défenseur retiré, prise d'une pièce défendue, fourchette, clouage, enfilade…), avec conseils adaptés à la cadence et temps passé sur le coup.
- Les conseils viennent de règles fixes appliquées aux évaluations de Stockfish, pas d'une IA générative.

## Où sont tes données

- Dans ton navigateur (IndexedDB), sur ton ordinateur. Rien n'est envoyé ailleurs.
- Dans Chrome ou Edge : sauvegarde automatique dans un fichier `.json` que tu choisis une fois.
- Ailleurs : un fichier de sauvegarde est téléchargé à chaque import, ou à la demande.
- Pour tout restaurer : « Importer & sauvegarde » → « Ouvrir un fichier » → choisis la sauvegarde `.json`.

## Crédits

- [Stockfish.js](https://github.com/nmrugg/stockfish.js) 18 lite, GPLv3 : voir `stockfish-license.txt`.
- [chess.js](https://github.com/jhlywa/chess.js), licence BSD : voir `chessjs-license.txt`.
- Noms d'ouvertures : [lichess chess-openings](https://github.com/lichess-org/chess-openings), CC0.
