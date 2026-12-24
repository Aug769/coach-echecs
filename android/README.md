# Appli Android

Enveloppe légère (Trusted Web Activity) : elle ouvre le site du coach dans Chrome, donc mêmes données et même connexion Google. Le widget « Position du jour » est natif.

- Compilation et test sur émulateur : `.github/workflows/android.yml` (branche `android-apk`), qui produit un APK non signé.
- `positions.txt` (positions tirées des parties) et la clé de signature ne sont pas dans le dépôt : ils sont ajoutés après la compilation.
- Plein écran sans barre d'adresse : `https://aug769.github.io/.well-known/assetlinks.json` doit contenir l'empreinte de la clé.
