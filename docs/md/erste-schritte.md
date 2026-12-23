# Erste Schritte

In wenigen Minuten läuft KAGAYAKI auf deinem Rechner. Du brauchst keine tiefen Programmierkenntnisse, um zu beginnen.

## 1. Was du brauchst

- **Java 21 (JDK):** Die Laufzeitumgebung, auf der KAGAYAKI aufbaut.
- **Gradle:** einmalig, um in deinem Projekt den Wrapper (`gradlew`) zu erzeugen. Eine IDE mit Gradle-Unterstützung geht auch.
- **Ein Texteditor:** Zum Beispiel VS Code, IntelliJ IDEA oder jeder andere Editor, der UTF-8-Textdateien speichert.

Das KAGAYAKI-Repository musst du nicht herunterladen.

## 2. Projekt anlegen und starten

Lege einen leeren Ordner mit zwei Dateien an. Solange nur Vorabversionen (Snapshots) erscheinen, muss das Snapshot-Repository eingetragen sein.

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
    id 'io.github.swfdtf.kagayaki' version '1.1.0-SNAPSHOT'
}

repositories {
    mavenCentral()
    maven { url = 'https://central.sonatype.com/repository/maven-snapshots/' }
}
```

Erzeuge den Wrapper mit `gradle wrapper`. Danach:

```bash
./gradlew createProject   # legt das vJava-Projekt im Ordner project/ an
./gradlew run             # startet dein Spiel
./gradlew runStudio       # startet das Studio zum Debuggen
```

Unter Windows nutzt du `gradlew.bat` statt `./gradlew`.

`run` öffnet nur das Spielfenster. `runStudio` zeigt ein Werkzeugfenster und daneben das laufende Spiel. Mit `-Ptemplate=<Name>` wählst du eine andere Vorlage, mit `-Pdir=<Ordner>` einen anderen Zielordner (dann auch bei `run` und `runStudio` angeben). Maven und weitere Optionen: [KAGAYAKI als Bibliothek](../BIBLIOTHEK.md).

> **Am Engine-Code arbeiten?** Dann klone das Repository und starte dort mit `./gradlew runStudio` oder `./gradlew runStandalone`.

## 3. Deine erste Szene schreiben

Geschichten in KAGAYAKI stehen in Dateien mit der Endung `.vjava`. Hier ist ein vollständiges, kleines Beispiel für eine Datei `main.vjava` (nach `createProject` liegt sie unter `project/main.vjava`):

```vjava
define a = Character("Aoi", color="#7aa2ff")

label start:
    "Willkommen in deiner ersten Geschichte mit KAGAYAKI."
    a "Schön, dass du hier bist! Alles funktioniert."
    return
```

Jede eingerückte Zeile unter `label start:` gehört zu dieser Szene. Die Anführungszeichen ohne Namen davor sind Erzählertext. Mit `a "..."` spricht die Figur *Aoi*.

## 4. Prüfen, ob alles gesund ist

Im geklonten Repository prüfst du die Engine selbst mit den eingebauten Tests:

```bash
./gradlew test
```

## Wie geht es weiter?

Lies als Nächstes die [Konzepte](konzepte.md), um zu verstehen, wie Ordner, Szenen und Grafik zusammenspielen. Oder springe direkt zu den [Anleitungen & FAQ](anleitungen.md).
