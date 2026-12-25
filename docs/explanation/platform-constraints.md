# Plattformgrenzen

Ein vJava-Spiel läuft auf dem Desktop, im Browser, auf Android und auf iOS, aber nicht überall mit denselben Funktionen. Diese Seite zeigt, was wo geht, und erklärt, woher die Unterschiede kommen. Die Baubefehle stehen unter [Bauen und verteilen](../how-to/build-and-distribute.md).

## Warum es Unterschiede gibt

Der Desktop ist die Vollversion. Er nutzt LWJGL für Grafik, Fenster und Ton und kann Java-Code zur Laufzeit übersetzen. Beides fehlt auf den anderen Plattformen. Dort gibt es zwei Wege:

```mermaid
flowchart TB
    P["Dein Projekt"] --> D["Desktop: JVM, LWJGL, OpenGL 3.3"]
    P --> T["Übersetzung mit TeaVM"]
    T --> W["Browser: WebAssembly GC"]
    T --> AW["Android-WebView: JavaScript"]
    T --> IW["iOS-WebView: JavaScript"]
    P --> AN["Android nativ: ART, OpenGL ES 3.0"]
    P --> IN["iOS nativ: GraalVM Native Image, OpenGL ES 3.0"]
```

- **WebView-Weg:** Die App ist eine Hülle um die Browser-Fassung. Sie teilt deren Grenzen.
- **Nativer Weg:** Die Skript-Laufzeit läuft direkt auf dem Gerät. Zeichnen und Ton sind dafür neu umgesetzt, aber nicht vollständig.

Für neue Projekte ist der WebView-Weg der gleichmäßigere: Was im Browser läuft, läuft dort auch.

## Überblick

„Ja“ heißt vorhanden, „nein“ heißt nicht vorhanden, „teils“ wird darunter erklärt.

| Merkmal | Desktop | Web | Android WebView | iOS WebView | Android nativ | iOS nativ |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Reifegrad | voll | experimentell | experimentell | experimentell | experimentell | inoffiziell |
| Mindestsystem | Windows, macOS, Linux (x64, arm64) | Browser mit WebAssembly GC und WebGL 2 | Android 10 | iOS 18.0 | Android 10 | Simulator auf Apple Silicon |
| Skripte und Dialoge | ja | ja | ja | ja | ja | ja |
| 3D-Bühne | ja | ja | ja | ja | ja | ja |
| Java-Blöcke | zur Laufzeit übersetzt | vorab übersetzt | vorab übersetzt | vorab übersetzt | vorab übersetzt | vorab übersetzt |
| Hot-Reload | ja | nein | nein | nein | nein | nein |
| Studio | ja | nein | nein | nein | nein | nein |
| Eigene Screens | alle Bausteine | teils | teils | teils | ja | ja |
| `LayeredImage` | ja | ja | ja | ja | ja | nein |
| Übergänge | alle | einfache | einfache | einfache | ja | nein |
| Rich-Text | ja | nein, reiner Text | nein, reiner Text | nein, reiner Text | ja | nein, reiner Text |
| WebP-Bilder | sehr eingeschränkt | nein | nein | nein | Decoder des Systems, ungeprüft | Decoder des Systems, ungeprüft |
| Video | nur über Java, mit `ffmpeg` | nein | nein | nein | nein | nein |
| Plugins aus `plugins/` | ja | nein | nein | nein | nein | nein |
| Hochformat | ja | ja | ja | ja | nein | nein |
| Controller | ja | ja | ja | ja | ja | nein |
| Zurückrollen | ja | ja, bis 200 Schritte | ja | ja | ja | ja |
| Speicherort | Ordner `saves/` | IndexedDB (Datenbank im Browser) | IndexedDB und `files/saves` | IndexedDB | App-Speicher | App-Speicher |

## Desktop

- **Java:** Das ausgelieferte Spiel braucht Java 21. Zum Entwickeln mit Java-Blöcken oder eigenen Klassen brauchst du ein JDK, keine reine Laufzeit.
- **Grafik:** OpenGL 3.3 Core ist Pflicht.
- **macOS:** Der Fenstercode muss auf dem ersten Thread laufen. Die Engine startet sich dafür bei Bedarf mit `-XstartOnFirstThread` neu.
- **Linux:** Wayland und X11 werden erkannt.
- **Video:** Braucht die Programme `ffmpeg` und `ffprobe` und hat keinen Ton. Ein vJava-Befehl für Video existiert nicht.
- **Installer:** `jpackage` baut nur für das System, auf dem es läuft. Geprüft ist nur das App-Verzeichnis unter macOS. Installer für Windows und Linux sind ungeprüft.
- **Protokolldateien:** macOS `~/Library/Logs/KAGAYAKI`, Windows `%LOCALAPPDATA%\KAGAYAKI\Logs`, Linux `~/.local/state/KAGAYAKI/logs`.

## Web

- Die Seite braucht HTTP oder HTTPS. Als lokale Datei geöffnet startet sie nicht.
- Installieren als App geht nur über HTTPS oder `localhost`.
- Getestet wird mit Chromium, Firefox und WebKit. Google Chrome und Safari selbst sind nicht getestet.
- Kein Java-Compiler, keine Reflection, keine Threads und kein Dateisystem im Spielcode.
- Projekt-Screens können nur diese Bausteine: `frame`, `vbox`, `hbox`, `grid`, `fixed`, `text`, `textbutton`, `bar`, `slider`, `checkbox`. Kein `timer` und keine Bild-Bausteine. Eigenes Zeichnen mit `draw "name"` funktioniert.
- Textauszeichnungen wie `{b}` oder `{color=#f00}` werden entfernt. Der Text erscheint schlicht.
- Bilder nur als PNG oder JPEG. Ton nur, was der Browser entschlüsseln kann. Prüfe Ogg Vorbis im Zielbrowser.
- Spielstände: ein Schnellspeicherplatz und sechs Plätze. Gespeichert werden nur einfache Variablentypen.
- Fremde Bibliotheken aus `lib/` funktionieren nur, soweit TeaVM sie übersetzen kann.
- 3D: WebGL 2, Pixelverhältnis höchstens 2. Alles wird vor dem Start geladen. Ein Bildpfad, den das Skript erst zur Laufzeit zusammensetzt, fehlt.
- Die Maus wird erst nach einem Klick gefangen. Das schreibt der Browser vor.
- Die 3D-Prüfansicht (`F4`) fehlt.

## Android

### WebView-App

- Ab Android 10 (API 29), gebaut gegen API 36.
- Vorgabe ist JavaScript. Mit `-PandroidWasm` entsteht WebAssembly, das eine neue System-WebView braucht. Version 133 reicht nicht, 159 reicht.
- Es entstehen ein Debug-APK und ein unsigniertes App-Bundle (`.aab`). Den Signierschlüssel legst du selbst an.
- Dazu kommen die Grenzen der Web-Fassung.

### Native App

- OpenGL ES 3.0, Android-Laufzeit ART, kein NDK nötig.
- Immer Querformat, auch wenn das Projekt hochkant ist.
- Dateien im Projekt dürfen nicht mit `_` beginnen.
- Es fehlen: Vorschaubilder der Spielstände, Ton beim Wiederholen von Sprache im Verlauf, Video.
- Reguläre Ausdrücke verhalten sich anders: `\w`, `\d` und `\s` treffen auch Zeichen außerhalb von ASCII.
- Die meisten Screens haben Desktop-Maße. Ihre Knöpfe sind auf dem Telefon klein.
- Die 3D-Leistung wurde nicht auf einem echten Gerät gemessen.
- Sie hat dieselbe App-Kennung wie die WebView-App. Auf einem Gerät ersetzt eine die andere.

Beim Wechsel in den Hintergrund sichert die native App das Spiel im Platz `resume`.

## iOS

### WebView-App

- Ab iOS 18.0. Zum Bauen brauchst du macOS und Xcode.
- Immer JavaScript, weil WebKit das nötige WebAssembly-Merkmal erst ab iOS 18.4 liest.
- Ergebnis ist eine unsignierte Simulator-App und ein Xcode-Projekt. Auf einem echten iPhone sind Stummschalter und 120 Hz nicht geprüft.
- Für den App Store fehlt der Hülle ein App-Icon als Asset-Katalog.

### Native App

Dieser Weg ist inoffiziell: GraalVM unterstützt iOS nicht. Er eignet sich zum Ausprobieren, nicht zum Veröffentlichen.

- Immer Querformat. Eine hochkante Bühne wird zu 1920 × 1080.
- Es fehlen: Rich-Text, Drehung und Zuschnitt von Bildern, `LayeredImage`, Übergänge, Controller, Vorlesen, Schrift für Legasthenie, Farbsehhilfen, Sprachwiederholung und Wiedergabe im Musikraum.
- Ton nur in Formaten, die `AVAudioPlayer` liest. Geprüft ist WAV. Ogg spielt nicht.
- Die Funktion `pressed(...)` löst nicht aus.
- Java-Blöcke mit eigener Reflection können erst zur Laufzeit scheitern.
- Geprüft im Simulator. Die Geräte-Fassung ist unsigniert.

## Konsolen

Es gibt keinen Build für Konsolen. Der Task `buildTarget` zeigt nur einen Plan an und erzeugt kein Programm.

## Threads

Ein Thread ist ein Ablauf, der neben anderen läuft. In KAGAYAKI gilt: **Spiel, Skript und Zeichnen laufen auf einem Thread.** Auf dem Desktop ist das der Hauptthread, bei Android nativ der Grafik-Thread. Im Browser und auf iOS ruft das System die Engine einmal je Bild auf.

| Arbeit | Thread |
| :--- | :--- |
| Skript, Java-Blöcke, eigene Klassen, `@EveryFrame`, `@Draw` | Hauptthread |
| Zeichnen und Hochladen von Texturen | Hauptthread |
| Bilder im Voraus entschlüsseln (nur über die Java-Methode `TextureManager.preloadAsync`) | 2 bis 4 Hintergrundthreads |
| Vorlesen und Video (Desktop) | virtuelle Threads |

Was das für dich bedeutet:

- **Blockiere nie.** `Thread.sleep` oder eine Warteschleife hält das Bild an. Nutze `pause` im Skript oder `Await` in einer Klasse.
- **Eigene Klassen dürfen ohne vollen Zugriff keine Threads starten.** Im Browser gibt es sie gar nicht.
- **Java-Blöcke hält niemand davon ab.** Greif aus einem eigenen Thread trotzdem nie auf Bühne, Ton oder Grafik zu.
- Dauert ein Aufruf einer eigenen Klasse 100 Millisekunden oder länger, warnt die Engine im Protokoll.

## Die Sperre für `java.awt`

`java.awt` ist die alte Fenster- und Grafikbibliothek von Java. Die Engine verwendet sie nicht:

- Auf macOS streiten sich AWT und GLFW um den ersten Thread. Das Programm kann hängen.
- Android, iOS und Web kennen `java.awt` nicht.

Was die Sperre wirklich ist:

| Prüfung | Gilt für | Wirkung |
| :--- | :--- | :--- |
| `ArchitectureGuardTest` | Quellcode von Engine und Demo | Test schlägt fehl bei `java.awt` und `javax.imageio` |
| `PortabilityLinter` | `.java`-Dateien deines Projekts | meldet `java.awt` und `javax.imageio` für alle Ziele; für Web und iOS auch `java.io.File`, `Class.forName`, `loadClass`, `URLClassLoader`; dazu Windows-Pfade |
| `ForbiddenApiGate` | Projekt und `plugins/*.jar` beim Web-Build | bricht den Build ab |
| Prüfung eigener Klassen ohne vollen Zugriff | Bytecode | lehnt alles ab, was nicht erlaubt ist, also auch `java.awt` |

**Lücke:** Java-Blöcke in `.vjava`-Dateien prüft der `PortabilityLinter` nicht. Auf dem Desktop läuft ein Block mit `java.awt` also an und kann dort hängen. Nimm stattdessen `GameCanvas` zum Zeichnen und `engine` für Dienste.

## So bleibt dein Spiel übertragbar

1. Schreib Logik in eigene Klassen gegen `de.swfdtf.game`, nicht in Blöcke mit Engine-Interna.
2. Nutze PNG oder JPG für Bilder. Für iOS nativ halte den Ton zusätzlich als WAV bereit.
3. Setz Bildpfade nicht erst zur Laufzeit zusammen.
4. Verwende in Screens nur die Bausteine aus der Web-Liste, wenn du ins Web willst.
5. Halte Variablen einfach: Zahlen, Text, Wahrheitswerte, Listen.
6. Teste früh auf der Zielplattform.

## Siehe auch

- [Assets und Konventionen](../reference/assets-and-conventions.md)
- [Leistung](performance-guide.md)
- [Speichern und Sicherheit](persistence-and-security.md)
- [WebAssembly-Studie](../WEBASSEMBLY_FEASIBILITY.md)
