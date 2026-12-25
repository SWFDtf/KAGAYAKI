# Tutorial 1: Erste Schritte

In diesem Tutorial richtest du KAGAYAKI mit Gradle ein, legst ein Projekt an und schreibst deine erste Szene. Das KAGAYAKI-Repository brauchst du dafür nicht.

## Zielbild

Am Ende startet `./gradlew run` ein Fenster mit deiner eigenen Szene: ein Hintergrundbild, Musik, eine Figur, eine Auswahl und ein Wert, der sich merkt, was du gewählt hast.

## Voraussetzungen

- **JDK 21 oder neuer.** Ein JDK enthält neben Java auch den Compiler `javac`. Beides prüfst du so:

  ```bash
  java -version
  javac -version
  ```

- **Gradle**, einmalig, um den Wrapper zu erzeugen. Der Wrapper ist das Startskript `gradlew`, das danach die passende Gradle-Version selbst lädt.
- Ein Rechner mit Bildschirm und OpenGL-Treiber (Windows, macOS oder Linux).
- Eine Internetverbindung für den ersten Lauf.
- Ein Texteditor, der UTF-8 speichert.

> [!NOTE]
> Unter Windows schreibst du in allen Befehlen `gradlew.bat` statt `./gradlew`.

## Schritt 1: Ordner und Gradle-Dateien anlegen

Lege einen leeren Ordner `mein-spiel` an und darin zwei Dateien.

`settings.gradle`:

```groovy
pluginManagement {
    repositories {
        mavenCentral()
        maven { url = 'https://central.sonatype.com/repository/maven-snapshots/' }
        gradlePluginPortal()
    }
}
rootProject.name = 'mein-spiel'
```

`build.gradle`:

```groovy
plugins {
    id 'io.github.swfdtf' version '1.5.0-SNAPSHOT'
}
```

Das Plugin `io.github.swfdtf` bringt die Engine und alle Startbefehle mit. Das Snapshot-Repository ist nötig, weil die Version auf `-SNAPSHOT` endet, also eine Vorabversion ist.

## Schritt 2: Wrapper erzeugen

Öffne ein Terminal im Ordner `mein-spiel`:

```bash
gradle wrapper
```

Jetzt liegen dort `gradlew` und `gradlew.bat`.

## Schritt 3: Spielprojekt anlegen

<!-- tabs -->

**macOS und Linux**

```bash
./gradlew createProject -Ptemplate=MINIMAL
```

**Windows**

```bat
gradlew.bat createProject -Ptemplate=MINIMAL
```

<!-- /tabs -->

Der Befehl schreibt ein kleines Spiel in den Ordner `project/`:

```text
mein-spiel/
├── build.gradle
├── settings.gradle
└── project/
    ├── project.vjava.json
    ├── main.vjava
    ├── ui/screens.vjava
    └── assets/
        ├── audio/nachtwind.wav
        └── images/bg/bg_akademie_nacht.png
```

- `project.vjava.json` beschreibt das Spiel, zum Beispiel Titel und Auflösung.
- `main.vjava` enthält die Geschichte.
- `assets/` enthält Bilder und Töne.

Der Zielordner muss leer sein oder fehlen. Ein vorhandenes Projekt überschreibt der Befehl nicht.

## Schritt 4: Spiel starten

```bash
./gradlew run
```

Es öffnet sich das Spielfenster. Klicke im Hauptmenü auf **Starten** und blättere mit Mausklick, Leertaste oder Enter weiter. Schließe danach das Fenster.

## Schritt 5: Eigene erste Zeilen schreiben

Öffne `project/main.vjava`, lösche den Inhalt und schreibe:

```vjava
define mira = Character("Mira", color="#7aa2ff")

label start:
    "Es ist spät. Im Hof der Akademie brennt noch Licht."
    mira "Du bist also doch gekommen."
    return
```

- `define` legt die Figur `mira` mit Namen und Namensfarbe an.
- `label start:` ist eine benannte Stelle im Skript. Mit `start` beginnt das Spiel.
- Text ohne Namen davor spricht der Erzähler.
- `return` beendet das Skript.

Alles, was zu einem Label gehört, rückst du mit vier Leerzeichen ein. Starte mit `./gradlew run` und lies deine zwei Zeilen im Fenster.

## Schritt 6: Bild und Musik einbauen

Ersetze den Inhalt durch:

<!-- verify: skip braucht die Bild- und Tondateien des Projekts -->
```vjava
define mira = Character("Mira", color="#7aa2ff")

image bg_akademie_nacht = "assets/images/bg/bg_akademie_nacht.png"

label start:
    scene bg_akademie_nacht with fade(0.4)
    play music "assets/audio/nachtwind.wav" fadein 1.0
    "Es ist spät. Im Hof der Akademie brennt noch Licht."
    mira "Du bist also doch gekommen."
    stop music fadeout 1.0
    return
```

`image` gibt einer Bilddatei einen Namen. `scene` zeigt sie als Hintergrund, `with fade(0.4)` blendet sie ein. `play music` spielt die Datei in Schleife. Starte das Spiel erneut: Du siehst den Hof und hörst den Wind.

Der Hof füllt nur die linke obere Ecke. Das ist richtig so: Die Engine zeigt Hintergründe in ihrer Originalgröße, und das Beispielbild ist nur 640 mal 360 Punkte groß. Für ein bildfüllendes Bild legst du später ein eigenes PNG mit 1920 mal 1080 Punkten in `assets/images/bg/`.

## Schritt 7: Eine Auswahl mit Folgen

So sieht die fertige Datei aus:

<!-- verify: skip braucht die Bild- und Tondateien des Projekts -->
```vjava
define mira = Character("Mira", color="#7aa2ff")

default mut = 0

image bg_akademie_nacht = "assets/images/bg/bg_akademie_nacht.png"

label start:
    scene bg_akademie_nacht with fade(0.4)
    play music "assets/audio/nachtwind.wav" fadein 1.0
    "Es ist spät. Im Hof der Akademie brennt noch Licht."
    mira "Du bist also doch gekommen."
    menu:
        "Ich helfe dir.":
            $ mut += 1
            jump turm
        "Ich wollte nur kurz schauen.":
            jump turm

label turm:
    if mut > 0:
        mira "Gut. Dann gehen wir zusammen in den Turm."
    else:
        mira "Schade. Dann gehe ich allein."
    "Dein Mut: [mut]"
    stop music fadeout 1.0
    return
```

- `default mut = 0` legt eine Variable mit Startwert an. Sie wird mit dem Spielstand gespeichert.
- `menu:` zeigt Antworten zur Auswahl.
- `$ mut += 1` ändert die Variable.
- `jump turm` springt zum Label `turm`.
- `[mut]` setzt den Wert in den Text ein.

Starte das Spiel zweimal und wähle jedes Mal anders. Bei der ersten Antwort steht am Ende „Dein Mut: 1“, bei der zweiten „Dein Mut: 0“.

## Schritt 8: Im Studio weiterarbeiten

Bisher hast du das Spiel für jede Änderung neu gestartet. Mit dem Studio geht es schneller:

```bash
./gradlew runStudio
```

Es öffnen sich ein Werkzeugfenster und eine Vorschau mit dem Spiel. Klicke in der Vorschau auf **Starten**. Ändere in deinem Texteditor eine Dialogzeile, speichere und drücke im Vorschaufenster `Shift+R`. Die neue Zeile gilt sofort, und deine Variablen bleiben erhalten.

Klicke im Werkzeugfenster auf **Workspace öffnen** und danach auf **Run Lint**. Der Linter prüft das Skript auf Fehler, ohne es zu spielen. Für die Datei aus Schritt 7 meldet er 0 Fehler und 0 Warnungen.

## Geschafft

Du hast ein eigenes Projekt, das startet, Bild und Ton zeigt und auf Entscheidungen reagiert.

- Weiter mit [Tutorial 2: Erste Hybrid-Szene](02-first-hybrid-scene.md)
- Alle Anweisungen auf einen Blick: [vJava-Cheatsheet](../reference/vjava-cheatsheet.md)
- Mehr zu Dialog und Auswahl: [Dialog und Text](../reference/statements/dialog-und-text.md) und [Kontrollfluss](../reference/statements/kontrollfluss.md)
- Andere Vorlagen: [Vorlagen](../reference/templates.md)
- Maven oder eigene Java-Main: [KAGAYAKI als Bibliothek nutzen](../how-to/use-as-library.md)
