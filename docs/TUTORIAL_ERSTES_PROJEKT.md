# Tutorial: Erstes eigenes `.vjava`-Projekt bis `.vpak`

Zwei Wege führen zum ersten Projekt:

- **Eigenes Projekt mit dem Gradle-Plugin** (ohne Repository, Einrichtung siehe [BIBLIOTHEK.md](BIBLIOTHEK.md)): `./gradlew createProject -Ptemplate=TUTORIAL_5_MIN` legt das Projekt in `project/` an, `./gradlew run` startet das Spiel, `./gradlew runStudio` das Studio. Weiter bei Schritt 3.
- **Im geklonten KAGAYAKI-Repository**: Schritt 1 und 2.

1. **Studio starten**: `./gradlew runStudio` öffnet **Studio (Fenster A)** und **Game Preview (Fenster B)**.
2. **Neues Projekt anlegen**: Im Studio-Hub auf **Neues Projekt** klicken, Vorlage `FULL_DEMO` (oder `TUTORIAL_5_MIN`) wählen.
3. **Erste Szene schreiben** in `main.vjava`:
<!-- verify: skip Fragment (#3240) -->
   ```vjava
   define lena = Character("Lena", color="#58a6ff")
   label start:
       scene bg_akademie_nacht with fade(0.5)
       show lena neutral at center
       lena "Hallo aus meinem ersten KAGAYAKI-Projekt!"
       return
   ```
4. **Live testen**: In Fenster A auf **Lint** prüfen (`0 Fehler, 0 Warnungen`) und mit `Shift+R` im Spielfenster sofort testen.
5. **Standalone-Export**: Im Studio **Build Standalone (.vpak)** ausführen — erzeugt `dist/` mit `game.vpak`, `run_game.sh` und `run_game.bat`. Zum Starten muss dort außerdem `kagayaki-standalone.jar` liegen: im geklonten Repository mit `./gradlew packageStandalone` bauen, aus `build/dist/` kopieren und so umbenennen.
