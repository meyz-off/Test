# Habitudes

Application Android hors ligne de suivi quotidien, avec séries, récapitulatif hebdomadaire et rappel activable à 20 h.

## Générer l’APK

Ouvre ce dossier dans Android Studio, laisse Gradle synchroniser le projet, puis choisis **Build > Build APK(s)**. L’APK de débogage sera créé dans `app/build/outputs/apk/debug/app-debug.apk`.

Le rappel utilise les notifications Android. Autorise-les dans la demande affichée par l’application.

Le workflow GitHub Actions `Build Android APK` génère aussi un APK à chaque push. L’APK est disponible dans les artefacts du workflow. Pour publier une release GitHub avec l’APK, pousse un tag versionné, par exemple `v1.0.0`.
