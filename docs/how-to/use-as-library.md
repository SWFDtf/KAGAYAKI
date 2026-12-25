# KAGAYAKI als Bibliothek nutzen

Du willst ein eigenes Spiel bauen, ohne das KAGAYAKI-Repository zu klonen. Diese Anleitung zeigt die Einbindung mit Gradle, mit Maven und mit der fertigen JAR-Datei.

Die JAR `io.github.swfdtf:kagayaki` enthält Engine, Studio und Kommandozeilenwerkzeuge. Du brauchst ein JDK ab Version 21.

## Welcher Weg passt?

| Weg | Gut für | Projekt anlegen und starten | Export als Aufgabe |
| :-- | :-- | :-- | :-- |
| [Gradle-Plugin](#mit-gradle) | die meisten Spiele | fertige Aufgaben | ja, `exportGame` |
| [Maven](#mit-maven) | bestehende Maven-Projekte | über `exec`-Aufrufe | nein, über Java-Klasse |
| [Release-JAR](#ohne-build-werkzeug) | Ausprobieren | über `java`-Aufrufe | nein, über Java-Klasse |

## Mit Gradle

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

Das Snapshot-Repository brauchst du nur für Versionen mit der Endung `-SNAPSHOT`. In `settings.gradle` muss es stehen, damit Gradle das Plugin findet.

Das Plugin erledigt den Rest:

- Es wendet das Gradle-Plugin `application` an.
- Es trägt Maven Central ein und bei Snapshot-Versionen auch das Snapshot-Repository.
- Es fügt `io.github.swfdtf:kagayaki` in der Version des Plugins hinzu.
- Es fügt die LWJGL-Natives für Windows, macOS und Linux hinzu, jeweils für x64 und arm64. Natives sind die systemabhängigen Teile für Fenster, Grafik und Ton.

Erzeuge einmal den Wrapper und lege das Spiel an:

```bash
gradle wrapper
./gradlew createProject
./gradlew run
./gradlew runStudio
```

### Aufgaben des Plugins

| Aufgabe | Wirkung | Optionen |
| :-- | :-- | :-- |
| `createProject` | Legt ein vJava-Projekt an, standardmäßig in `project/` mit der Vorlage `STARTER` | `-Pdir=<Ordner>`, `-Ptemplate=<Name>`, `-PwithMain=true` |
| `run` | Startet das Spiel | `-Pdir=<Ordner>`, `--args="..."` |
| `runStudio` | Startet das Studio | `-Pdir=<Ordner>`, `--args="..."` |
| `setupIde` | Schreibt `build.gradle` und `settings.gradle` in den Spielordner, damit die IDE deine `.java`-Dateien versteht. Vorhandene Dateien bleiben | `-Pdir=<Ordner>` |
| `transformJava` | Übersetzt die Skripte zum Ansehen in Java-Quelltext unter `build/generated/vjava` | `-Pdir=<Ordner>` |
| `exportGame` | Exportiert das Spiel nach `build/export` | siehe [Bauen und verteilen](build-and-distribute.md#spiel-exportieren) |

Die Vorlagen heißen `FULL_DEMO`, `STARTER`, `MINIMAL`, `ACTION_ADVENTURE_2D`, `HYBRID_3D_EXPLORATION`, `HYBRID_3D_MYSTERY`, `NVL_LITERARY`, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB` und `TOP_DOWN_RPG`. Was sie enthalten, steht unter [Vorlagen](../reference/templates.md).

Hast du mit `-Pdir` einen anderen Ordner gewählt, gib ihn auch bei allen späteren Aufgaben an. `--args` hängt weitere Argumente an, zum Beispiel ein Startlabel:

```bash
./gradlew run -Pdir=bibliothek --args="--start-label raetsel"
```

### Eigene Java-Main

```bash
./gradlew createProject -PwithMain=true
```

Das schreibt zusätzlich `src/main/java/game/Main.java`. Gibt es diese Datei, startet `run` sie statt `de.swfdtf.Main`. Für Spiellogik brauchst du das nicht. Eigene Klassen legst du einfacher als `.java`-Datei in den Spielordner, siehe [Java einbetten](embed-java.md).

## Mit Maven

Trage in `pom.xml` ein:

```xml
<properties>
  <maven.compiler.release>21</maven.compiler.release>
</properties>

<repositories>
  <repository>
    <id>central-portal-snapshots</id>
    <url>https://central.sonatype.com/repository/maven-snapshots/</url>
    <releases><enabled>false</enabled></releases>
    <snapshots><enabled>true</enabled></snapshots>
  </repository>
</repositories>

<dependencies>
  <dependency>
    <groupId>io.github.swfdtf</groupId>
    <artifactId>kagayaki</artifactId>
    <version>1.5.0-SNAPSHOT</version>
  </dependency>
</dependencies>
```

Lege das Spiel an:

```bash
mvn compile exec:java -Dexec.mainClass=de.swfdtf.tools.CreateProjectCli
```

Mit `-Dexec.args` gibst du Optionen mit, zum Beispiel `-Dexec.args="--dir project --template MINIMAL"`. Es gibt `--dir <Ordner>`, `--template <Name>`, `--with-main` und `--java-dir <Ordner>`.

Starte Spiel und Studio in einem eigenen Java-Prozess:

<!-- tabs -->

**macOS**

```bash
# Spiel
mvn compile exec:exec -Dexec.executable=java \
  -Dexec.args="-XstartOnFirstThread -cp %classpath de.swfdtf.Main --project project"

# Studio
mvn compile exec:exec -Dexec.executable=java \
  -Dexec.args="-XstartOnFirstThread -cp %classpath de.swfdtf.Main --studio --project project"
```

**Windows und Linux**

```bash
# Spiel
mvn compile exec:exec -Dexec.executable=java \
  -Dexec.args="-cp %classpath de.swfdtf.Main --project project"

# Studio
mvn compile exec:exec -Dexec.executable=java \
  -Dexec.args="-cp %classpath de.swfdtf.Main --studio --project project"
```

<!-- /tabs -->

`-XstartOnFirstThread` gehört nur auf macOS dazu, weil das Fenster dort im ersten Thread laufen muss.

## Ohne Build-Werkzeug

Jedes Release auf GitHub enthält `kagayaki-<Version>-all.jar` mit Spiel, Studio und den Natives aller Desktop-Systeme. Die Datei `kagayaki-<Version>.jar` ist nur die Bibliothek ohne Abhängigkeiten und startet allein nicht.

```bash
java -cp kagayaki-<Version>-all.jar de.swfdtf.tools.CreateProjectCli --template MINIMAL
java -jar kagayaki-<Version>-all.jar --project project
java -jar kagayaki-<Version>-all.jar --studio --project project
```

## Aus GitHub Packages

Dieselben Artefakte liegen unter `https://maven.pkg.github.com/SWFDtf/KAGAYAKI`. GitHub verlangt dort eine Anmeldung, auch bei öffentlichen Paketen. Du brauchst deinen Benutzernamen und ein Token mit dem Recht `read:packages`.

Trage das Repository in `pluginManagement.repositories` und in `build.gradle` unter `repositories` ein:

```groovy
maven {
    url = 'https://maven.pkg.github.com/SWFDtf/KAGAYAKI'
    credentials {
        username = System.getenv('GITHUB_ACTOR')
        password = System.getenv('GITHUB_TOKEN')
    }
}
```

Lege das Token in einer Umgebungsvariablen ab und checke es nie ein.

## Kommandozeilenwerkzeuge aufrufen

Linter, Formatter und Export sind Klassen in derselben JAR. Für den Linter genügt in Gradle eine eigene Aufgabe:

```groovy
tasks.register('lintGame', JavaExec) {
    classpath = sourceSets.main.runtimeClasspath
    mainClass = 'de.swfdtf.tools.StudioCliRunner'
    args 'lint', 'project'
}
```

`./gradlew lintGame` endet bei Fehlern mit einem Fehlercode und eignet sich deshalb für automatische Prüfungen. Mit einer allgemeinen Aufgabe rufst du jedes Werkzeug auf:

```groovy
tasks.register('vjtool', JavaExec) {
    classpath = sourceSets.main.runtimeClasspath
    mainClass = providers.gradleProperty('tool')
}
```

```bash
./gradlew vjtool -Ptool=de.swfdtf.tools.FormatterCli --args="--check project"
```

In Maven:

```bash
mvn compile exec:java -Dexec.mainClass=de.swfdtf.tools.StudioCliRunner -Dexec.args="lint project"
```

Alle Werkzeuge und Optionen: [Kommandozeile und Build-Aufgaben](../reference/cli-and-build-tasks.md).

## Eigenen Java-Code gegen die Engine schreiben

LWJGL, JOML und Gson sind nur Laufzeit-Abhängigkeiten der Bibliothek. Nutzt dein Java-Code ihre Typen direkt, trägst du sie zusätzlich selbst ein:

```groovy
dependencies {
    implementation 'org.joml:joml:1.10.8'
}
```

Die öffentliche Schnittstelle beschreibt die [Engine-API](../reference/api/engine-api.md).

## Troubleshooting

| Meldung oder Problem | Ursache | Lösung |
| :-- | :-- | :-- |
| `Plugin [id: 'io.github.swfdtf'] was not found` | Das Snapshot-Repository fehlt in `pluginManagement` | Ergänze es in `settings.gradle` wie oben |
| `Unsupported class file major version` | Gradle oder das Spiel läuft mit einem Java unter 21 | Installiere ein JDK ab 21 und setze `JAVA_HOME` darauf |
| `createProject` bricht ab, weil der Ordner nicht leer ist | Vorhandene Dateien werden nie überschrieben | Wähle mit `-Pdir` einen anderen Ordner, oder leere ihn selbst |
| `run` startet das falsche Projekt | `-Pdir` fehlt. Ohne Angabe sucht die Engine in `.`, `./project` und `./demo/project` | Gib `-Pdir=<Ordner>` an |
| Java-Blöcke scheitern beim Start | Es läuft nur eine Java-Laufzeit ohne Compiler | Starte mit einem JDK |
| macOS: Absturz beim Öffnen des Fensters | Das Fenster muss im ersten Thread laufen | Starte über Gradle, oder setze `-XstartOnFirstThread` vor den Klassennamen |
| Eine neue Snapshot-Version kommt nicht an | Gradle hält Snapshots 24 Stunden im Zwischenspeicher | Rufe die Aufgabe einmal mit `--refresh-dependencies` auf |
| 3D-Vorlage zeigt ein schwarzes Bild | `HYBRID_3D_EXPLORATION` und `HYBRID_3D_MYSTERY` stehen auf `"renderMode": "3D"` | Setze in `project.vjava.json` `"renderMode": "2D"` |
