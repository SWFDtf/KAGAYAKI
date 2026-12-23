# KAGAYAKI als Bibliothek verwenden

Du brauchst Java 21, aber nicht das KAGAYAKI-Repository. Die eine JAR `io.github.swfdtf:kagayaki`
enthält Engine und Studio; die LWJGL-Natives für Windows, macOS und Linux (x64, arm64) kommen automatisch mit.

Solange nur Snapshots erscheinen, muss das Snapshot-Repository
`https://central.sonatype.com/repository/maven-snapshots/` eingetragen sein. Für feste Versionen entfällt es.

## Gradle (empfohlen)

`settings.gradle` (Gradle sucht Plugins sonst nur im Plugin-Portal):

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
    id 'io.github.swfdtf' version '1.3.0-SNAPSHOT'
}

repositories {
    mavenCentral()
    maven { url = 'https://central.sonatype.com/repository/maven-snapshots/' }
}
```

`./gradlew` stammt aus deinem eigenen Projekt: Lege es in der IDE als Gradle-Projekt an oder führe bei installiertem
Gradle einmal `gradle wrapper` aus.

```bash
./gradlew createProject
./gradlew run
./gradlew runStudio
```

| Befehl | Wirkung |
| :--- | :--- |
| `createProject` | legt ein vJava-Projekt in `project/` an (Vorlage `STARTER`) |
| `createProject -Ptemplate=<Name>` | wählt eine andere Vorlage |
| `createProject -Pdir=<Ordner>` | wählt einen anderen Zielordner |
| `createProject -PwithMain=true` | schreibt zusätzlich eine kleine Java-Main |
| `run` | startet das Spiel (Standalone) |
| `runStudio` | startet das Studio zum Debuggen |

Ein nicht leerer Zielordner wird nicht überschrieben.

Vorlagen für `-Ptemplate`: `FULL_DEMO`, `STARTER`, `MINIMAL`, `ACTION_ADVENTURE_2D`, `HYBRID_3D_EXPLORATION`,
`HYBRID_3D_MYSTERY`, `NVL_LITERARY`, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB`, `TOP_DOWN_RPG`.

## Maven

Maven bekommt die Bibliothek als Dependency; Projektanlage und Studio laufen über `exec`-Aufrufe.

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
    <version>1.3.0-SNAPSHOT</version>
  </dependency>
</dependencies>
```

Projekt anlegen:

```bash
mvn compile exec:java -Dexec.mainClass=de.swfdtf.tools.CreateProjectCli
```

Optionen über `-Dexec.args="…"`: `--dir <Ordner>`, `--template <Name>`, `--with-main`, `--java-dir <Ordner>`.

Spiel und Studio starten in einem eigenen Java-Prozess (`exec:exec`), weil macOS für das Fenster
`-XstartOnFirstThread` verlangt. Unter Windows und Linux entfällt diese Option.

```bash
# Spiel (Standalone)
mvn compile exec:exec -Dexec.executable=java \
  -Dexec.args="-XstartOnFirstThread -cp %classpath de.swfdtf.Main --project project"

# Studio zum Debuggen
mvn compile exec:exec -Dexec.executable=java \
  -Dexec.args="-XstartOnFirstThread -cp %classpath de.swfdtf.Main --studio --project project"
```

## Eigener Java-Code

LWJGL, JOML und Gson sind nur Laufzeit-Abhängigkeiten. Wer deren Typen im eigenen Code benutzt, trägt sie
zusätzlich selbst ein.

## Werkzeuge und Export

Die Kommandozeilenwerkzeuge (Formatter, Lint, Export, Language Server, Debug-Adapter) sind in derselben JAR
enthalten. Wie du sie aus Gradle oder Maven aufrufst und was das Studio kann, steht in
[WERKZEUGE.md](WERKZEUGE.md).

Beim Export entsteht noch keine lauffähige Runtime-JAR: Der Ausgabeordner enthält `game.vpak`, Startskripte und
eine Hinweisdatei. Die dort genannte `kagayaki-standalone.jar` baust du im Engine-Repository, siehe
[PACKAGING_AND_MODDING.md](PACKAGING_AND_MODDING.md).

## Aus GitHub Packages

Dieselben Artefakte liegen auch unter `https://maven.pkg.github.com/SWFDtf/KAGAYAKI`. GitHub verlangt dort auch für
öffentliche Pakete eine Anmeldung: Benutzername und ein eigenes Token mit dem Recht `read:packages`, das du außerhalb
des Projekts ablegst (nie einchecken). In Gradle gehört das Repository in `pluginManagement.repositories` und in
`repositories`:

```groovy
maven {
    url = 'https://maven.pkg.github.com/SWFDtf/KAGAYAKI'
    credentials {
        username = System.getenv('GITHUB_ACTOR')
        password = System.getenv('GITHUB_TOKEN')
    }
}
```

## Ohne Build-Werkzeug: JAR vom GitHub-Release

Jedes Release auf GitHub enthält `kagayaki-<Version>-all.jar` (Spiel, Studio und die Natives aller Desktop-Plattformen;
Java 21 genügt). `kagayaki-<Version>.jar` ist nur die Bibliothek ohne Abhängigkeiten.

```bash
java -cp kagayaki-1.2.0-all.jar de.swfdtf.tools.CreateProjectCli
```

```bash
java -jar kagayaki-1.2.0-all.jar --project project
```

```bash
java -jar kagayaki-1.2.0-all.jar --studio --project project
```
