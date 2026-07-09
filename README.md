# SwipeClean – Galerie aufräumen per Swipe

Eine Android-App, mit der du deine Galerie (z. B. Samsung Galerie) blitzschnell
aufräumst: Jedes Foto und Video wird gross angezeigt – **grüner Knopf oder
Wisch nach rechts = behalten**, **roter Knopf oder Wisch nach links = löschen**.

Gelöscht wird erst ganz am Ende: Alle rot markierten Dateien landen in einer
Löschliste, die du noch einmal prüfen kannst. Mit einer einzigen Bestätigung
wandern sie dann in den System-Papierkorb (30 Tage wiederherstellbar).

## Funktionen

- Zugriff auf die komplette Galerie über den Android MediaStore (Fotos + Videos)
- Album-Auswahl: alles auf einmal oder Ordner für Ordner sortieren
- Videos werden direkt in der Karte abgespielt (stumm, Ton zuschaltbar)
- Anzeige von Datum, Dateigrösse und Videolänge
- Rückgängig-Knopf für den letzten Schritt
- Löschliste mit Vorschau und Anzeige des frei werdenden Speicherplatzes
- Fortschritt wird gespeichert – beim nächsten Start machst du dort weiter,
  wo du aufgehört hast
- Alles bleibt auf dem Gerät, nichts wird hochgeladen

## APK bekommen

Bei jedem Push baut GitHub Actions automatisch eine Debug-APK:

1. Auf GitHub den Tab **Actions** öffnen
2. Den neuesten Lauf von **„Android APK bauen"** anklicken
3. Unten unter **Artifacts** die Datei **SwipeClean-debug** herunterladen
4. Die ZIP entpacken und die `app-debug.apk` auf dem Handy installieren
   (dazu „Installieren aus unbekannten Quellen" für den Browser/Dateimanager erlauben)

## Selbst bauen

Projekt in Android Studio öffnen und auf **Run** drücken – oder im Terminal:

```bash
./gradlew assembleDebug
# APK liegt danach in app/build/outputs/apk/debug/app-debug.apk
```

- Min. Android 8.0 (API 26), Ziel: Android 15 (API 35)
- Kotlin + Jetpack Compose, Coil, Media3/ExoPlayer

## Hinweis zum Löschen

Ab Android 11 verlangt das System eine Bestätigung, bevor eine App fremde
Medien löschen darf. SwipeClean nutzt dafür `MediaStore.createTrashRequest`,
darum erscheint genau **ein** Dialog für alle markierten Dateien, und die
Dateien landen im Papierkorb der Galerie statt sofort unwiderruflich gelöscht
zu werden.
