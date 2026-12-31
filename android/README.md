# Appli Android

Appli autonome : le coach, Stockfish et les ouvertures sont dans l'APK et s'affichent dans la fenêtre de l'appli, sans Chrome et sans réseau. Le widget « Position du jour » est natif.

- `MainActivity` sert les fichiers embarqués sous l'adresse du site (`WebViewAssetLoader`), pour garder la même adresse de retour Google. Les autres liens s'ouvrent dans le navigateur.
- Connexion à Drive : Google interdit sa page de connexion dans une appli embarquée. Elle s'ouvre donc dans le navigateur, puis le site renvoie vers l'appli (`coachechecs://auth`).
- Le pont `CoachApp` (page vers Android) : ouvrir un lien, copier, enregistrer un fichier, mettre à jour le widget.
- Mise à jour (`Maj`) : l'appli reprend `index.html`, `chess.js`, `qrcode.js` et `openings.json` du site quand ils changent : aussitôt si l'écran n'a pas été touché, sinon à l'ouverture suivante. Mettre `main` en ligne suffit donc. Un nouvel APK n'est nécessaire que pour Stockfish, le widget ou le code Android (augmenter `versionCode`, garder la même clé).
- Compiler : `cd android && gradle assembleRelease` (les fichiers du site sont copiés depuis la racine du dépôt). L'APK obtenu n'est pas signé.
- Jamais dans le dépôt : la clé de signature, `positions.txt` et `sauvegarde.json` (parties personnelles, à poser dans `app/src/main/assets/` avant de compiler). Sans eux, l'appli démarre vide et le widget utilise `sample.txt`.
- Test sur émulateur, en mode avion : `android/test.sh`, lancé par `.github/workflows/android.yml`.
