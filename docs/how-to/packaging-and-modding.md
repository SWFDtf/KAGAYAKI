# Verpacken und Modding

Du willst dein Spiel als Archiv ausliefern, prüfen und verschlüsseln oder anderen erlauben, es zu verändern. Diese Anleitung zeigt, was die Engine dafür heute wirklich ausführt, und nennt die Bausteine, die es bisher nur als Java-Klassen gibt.

## Was funktioniert, was ist nur Baustein?

| Funktion | Im laufenden Spiel aktiv? |
| :-- | :-- |
| `game.vpak` laden und prüfen | ja |
| `.vpak` verschlüsseln | ja |
| Skripte per zusätzlicher `.vjava`-Datei überschreiben | ja, im offenen Projektordner |
| Plugins aus `plugins/*.jar` | ja |
| Abgebrochene Updates (`.vpatch`) zurückrollen | ja, beim Start von `StandaloneMain` |
| Mod-SDK erzeugen | ja, aber die Engine lädt diese Mods nicht |
| `mods.json`, Mod-Reihenfolge, Quarantäne, DLC-Archive | nein, nur Java-Klassen |
| Abhängigkeiten zwischen Mods auflösen, `mods.lock.json` | nein, nur Java-Klassen |
| Digitale Signatur von `.vpak` | nein |

## Ein `.vpak` bauen

```bash
./gradlew exportGame
```

Ohne Gradle-Aufgabe geht es direkt:

```bash
java -cp kagayaki-<Version>-all.jar de.swfdtf.tools.StandaloneBuilder --project project --out dist
```

Ein `.vpak` ist ein Archiv mit allen Spieldateien. Hinein kommen nur:

- `project.vjava.json`
- alle `.vjava`-Dateien
- `assets/`
- `tl/`
- eigene Java-Klassen und Java-Blöcke, übersetzt als `bytecode/kagayaki-java.bin`

Nicht hinein kommen `.java`-Quelltexte, `plugins/`, `lib/`, `saves/`, `build/`, `dist/`, `.git` und alle anderen Dateien. Plugins legst du von Hand neben das fertige Archiv.

### Wann wird das Archiv geladen?

Die Engine öffnet `game.vpak` nur, wenn im selben Ordner keine lose `project.vjava.json` liegt. Eine lose Projektdatei hat Vorrang. Du kannst auch direkt den Pfad eines `.vpak` angeben.

### Aufbau

| Teil | Inhalt |
| :-- | :-- |
| Kopf, 20 Byte | Kennung `VPAK`, Formatversion, Zahl der Einträge, Position des Verzeichnisses |
| Einträge | Dateien, immer gepackt (Deflate), nach Pfad sortiert |
| Verzeichnis | Pfad, Größe, Position und Prüfsumme (CRC32) je Datei |

Version 1 ist offen, Version 2 verschlüsselt. Andere Versionen lädt die Engine nicht. Bei gleichem Inhalt entsteht immer dieselbe Datei. Die Byte-Beschreibung steht unter [Konfiguration und Dateiformate](../reference/config-and-file-formats.md).

## Archive prüfen

Beim Start prüft die Engine jeden Eintrag gegen seine CRC32-Prüfsumme. Ist das Archiv beschädigt, startet das Spiel nicht. Das erkennt Übertragungsfehler, aber keine Absicht: Wer das Archiv ändert, kann die Prüfsummen neu berechnen.

Der Export schreibt zusätzlich `checksums.sha256`. Damit prüfst du den ganzen Ordner:

```bash
cd build/export
sha256sum -c checksums.sha256
```

Unter macOS heißt der Befehl `shasum -a 256 -c checksums.sha256`. Veröffentliche die Datei an einem anderen Ort als das Spiel, zum Beispiel auf deiner Webseite. Nur dann schützt sie vor ausgetauschten Dateien.

Eine Signatur für `.vpak` gibt es nicht. Vertrauen gegenüber dem Betriebssystem schaffst du, indem du die App signierst, siehe [Bauen und verteilen](build-and-distribute.md#signieren).

## Verschlüsseln

Setze in `project.vjava.json` einen Schlüssel:

```json
{
  "title": "Mein Spiel",
  "vpakEncryptionKey": "ein-langer-geheimer-schluessel"
}
```

Der Export schreibt dann ein verschlüsseltes Archiv (AES im Modus CTR). Zum Starten braucht die Engine denselben Schlüssel:

```bash
./run_game.sh --vpak-key ein-langer-geheimer-schluessel
```

Die Startskripte enthalten den Schlüssel nicht. Der Spieler oder dein eigener Starter muss ihn übergeben. Wer den Schlüssel kennt, kann alles lesen. Für den JAR-Export gilt der Schlüssel nicht.

## Skripte überschreiben

Die Engine liest alle `.vjava`-Dateien im Projektordner und seinen Unterordnern, sortiert nach Pfad. Definiert eine spätere Datei denselben Namen noch einmal, gewinnt die spätere. Das nutzt du für Mods.

Lege im Projekt eine Datei `mods/leise/override.vjava` an:

```vjava
define mira = Character("Mira die Leise", color="#ff7a7a")

label start:
    mira "Dieser Text kommt aus dem Mod."
    return
```

`mods/leise/override.vjava` steht in der Sortierung hinter `main.vjava`. Deshalb gelten ab dem nächsten Start die Figur und das Label aus dem Mod.

| Überschreibbar | Regel |
| :-- | :-- |
| `define`, `image`, `layeredimage`, `transform`, `screen`, `label`, `object3d`, `room3d` | die letzte Definition gilt ganz, es wird nichts gemischt |
| Werte in `config:` | der letzte Wert gilt, je Eintrag |

Darauf musst du achten:

- Der Linter meldet jede Überschreibung als Warnung `DUPLICATE_DEFINITION`. Das Spiel läuft trotzdem.
- Die Reihenfolge hängt nur am Pfad. Willst du Mods ordnen, benutze Namen wie `mods/10-basis/` und `mods/20-extra/`.
- Dateien wie `ui/screens.vjava` oder `welt/karte.vjava` stehen hinter `mods/` und überschreiben den Mod. Willst du sie ändern, nenne den Mod-Ordner `zz-mods/`.
- Bilder und Töne ersetzt du nicht über einen gleichen Dateinamen im Mod-Ordner. Überschreibe stattdessen die `image`-Zeile mit einem neuen Pfad.
- Nicht gelesen werden die Ordner `.git`, `.gradle`, `build`, `dist`, `out` und `saves`.
- Der Weg braucht einen offenen Projektordner. Neben einem fertigen `game.vpak` liest die Engine keine losen `.vjava`-Dateien. Baue das Archiv mit dem Mod neu, dann ist er enthalten.

## Plugins

> [!CAUTION]
> Ein Plugin ist eine JAR-Datei mit Java-Code, die beim Start geladen wird. Es darf alles, was Java darf. Installiere deshalb nur Plugins, denen du vertraust.

### Plugin schreiben

```java
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EnginePlugin;

public class HalloPlugin implements EnginePlugin {
    @Override public String id() {
        return "hallo";
    }

    @Override public String displayName() {
        return "Hallo-Plugin";
    }

    @Override public String version() {
        return "1.0.0";
    }

    @Override public void onEnable(EngineAPI api) {
        api.logInfo("Hallo-Plugin ist aktiv.");
    }

    @Override public void onDisable(EngineAPI api) {
        api.logInfo("Hallo-Plugin ist beendet.");
    }
}
```

Java findet das Plugin über eine Textdatei in der JAR: `META-INF/services/de.swfdtf.core.EnginePlugin`. Darin steht eine Zeile mit dem Klassennamen:

```text
HalloPlugin
```

### Bauen und einbauen

```bash
mkdir -p out/META-INF/services
javac -cp kagayaki-<Version>-all.jar -d out HalloPlugin.java
echo HalloPlugin > out/META-INF/services/de.swfdtf.core.EnginePlugin
mkdir -p project/plugins
jar --create --file project/plugins/hallo.jar -C out .
```

Beim Start erscheint im Protokoll `Loaded plugin 'hallo' v1.0.0 from hallo.jar`. Plugins werden nach Dateinamen sortiert geladen. Ein fehlerhaftes Plugin wird gemeldet und übersprungen, das Spiel startet trotzdem. Neben einem exportierten `game.vpak` funktioniert der Ordner `plugins/` genauso.

Was ein Plugin mit der Engine tun kann, steht in der [Engine-API](../reference/api/engine-api.md) und unter [Ereignisse und Hooks](../reference/api/events-and-hooks.md).

Nicht aktiv sind: eine Datei `plugin.json`, Rechte je Plugin, die Prüfung einer API-Version und die Trennung von Plugins in eigene Modulschichten. Dafür gibt es nur Klassen, die niemand aufruft.

## Mod-SDK für dein Spiel

Das Mod-SDK ist ein Ordner, den du an Modder weitergibst. Er enthält Schnittstellen und ein Beispiel, aber keinen Quellcode deines Spiels:

```bash
java -cp kagayaki-<Version>-all.jar de.swfdtf.tools.StudioCliRunner mod-sdk project mod-sdk
```

| Datei | Zweck |
| :-- | :-- |
| `sdk.json` | Angaben zu Spiel und Schnittstellenversion |
| `README.md` | Anleitung zum Bauen |
| `api/de/swfdtf/modsdk/ModEntry.java` | Schnittstelle, die ein Mod umsetzt: `onLoad(ModContext)` |
| `api/de/swfdtf/modsdk/ModContext.java` | Zugang des Mods: Spieltitel, Spielversion, API-Version, Protokoll |
| `schema/mod.schema.json` | Regeln für `mod.json` |
| `examples/hello-mod/` | Beispielmod mit Manifest und Quelltext |

Pflichtfelder in `mod.json` sind `id`, `version`, `entryClass` und `apiVersion`. `gameVersion` ist freiwillig, andere Felder sind verboten. Die `id` besteht aus Kleinbuchstaben, Ziffern und Bindestrichen und hat 2 bis 64 Zeichen.

> [!IMPORTANT]
> Die Engine hat keinen Lader für diese Mods. Willst du sie im Spiel nutzen, schreibst du ein Plugin, das die Mod-JARs lädt und `onLoad` aufruft.

## Bausteine für eigene Mod-Verwaltung

Diese Klassen kannst du aus einem Plugin oder eigenem Java-Code nutzen. Die Engine selbst ruft sie nicht auf.

| Klasse | Kann |
| :-- | :-- |
| `GameVfsAndModServices.GameVfs` | Dateien der Reihe nach suchen: aktive Mods, DLC-Archive, Spielordner, eingebaute Dateien. Pfade mit `..` lehnt sie ab |
| `GameVfsAndModServices.ModManager` | Mods ordnen, Dateikonflikte finden, fehlerhafte Mods sperren, eine Mod-Vorlage schreiben |
| `ModDependencyResolver` | Passende Versionen mit Abhängigkeiten, Konflikten und Ersatzangaben suchen oder erklären, warum es keine gibt |
| `ModLockFile` | Gewählte Versionen mit SHA-256 in `mods.lock.json` festhalten |
| `ModMenuScreen`, `ModBrowserScreen`, `SaveModMismatchPanel` | Fertige Oberflächen für Mod-Listen und Warnungen |
| `VpakDeltaPatcher` | Unterschied zweier `.vpak` als `.vpatch` bauen und anwenden |
| `VpakV3Writer`, `VpakV3Archive` | Archivformat 3 für das Nachladen in Stücken. `game.vpak` in diesem Format startet die Engine nicht |
| `AuthenticodeSigner` | `.exe` und `.dll` aus Java heraus signieren |

Für `VpakDeltaPatcher` gibt es keinen Kommandozeilenbefehl. Wurde das Anwenden eines Patches unterbrochen, stellt `StandaloneMain` beim nächsten Start den alten Stand wieder her.

## Troubleshooting

| Meldung oder Problem | Ursache | Lösung |
| :-- | :-- | :-- |
| `Encrypted VPAK archive requires a decryption key (--vpak-key).` | Der Schlüssel fehlt | Starte mit `--vpak-key` |
| `Failed to open/verify VPAK archive` | Das Archiv ist beschädigt, unvollständig oder der Schlüssel ist falsch | Kopiere die Datei neu und vergleiche mit `checksums.sha256` |
| Änderungen am Archiv wirken nicht | Im Ordner liegt eine lose `project.vjava.json` | Entferne sie aus dem Auslieferungsordner |
| Ein Mod wirkt nicht | Eine spätere Datei definiert denselben Namen noch einmal | Prüfe die Warnungen `DUPLICATE_DEFINITION`. Sie nennen beide Stellen |
| Ein Mod wirkt neben `game.vpak` nicht | Lose Skripte zählen nur im offenen Projektordner | Baue das Archiv mit dem Mod neu |
| Plugin erscheint nicht im Protokoll | Die Datei unter `META-INF/services` fehlt oder nennt die falsche Klasse | Prüfe mit `jar --list --file hallo.jar` |
| `mod.json`-Mod startet nicht | Die Engine lädt diese Mods nicht | Nutze ein Plugin oder überschreibende `.vjava`-Dateien |
| Eigene Dateien fehlen im Archiv | Nur Skripte, `assets/` und `tl/` werden gepackt | Lege die Dateien unter `assets/` ab |

Mehr zu Rechten und Schutz: [Speicherung und Sicherheit](../explanation/persistence-and-security.md).
