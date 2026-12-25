# Assets und Konventionen

Diese Seite listet, welche Dateiformate KAGAYAKI liest, wo Dateien liegen und wie Koordinaten, Winkel, Zeit, Lautstärke und Farben gemeint sind. Maßgeblich ist das Verhalten von Version 1.5.0.

**So liest du die Tabellen:** „Im Spiel“ heißt, dass ein Skript das Format direkt nutzen kann. „Nur Java-Bibliothek“ heißt, dass es eine Klasse zum Lesen gibt, aber kein Skriptbefehl und kein Teil der Engine sie aufruft.

## Kurzempfehlung

| Art | Nimm | Läuft auf |
| :--- | :--- | :--- |
| Bild | PNG, für Fotos JPG | allen Plattformen |
| Ton | Ogg Vorbis; für iOS nativ WAV | siehe [Audio](#audio) |
| Schrift | TTF oder OTF | Desktop, mit losen Dateien |
| 3D-Modell | GLB | allen Plattformen |

## Bilder

### Im Spiel

Am Desktop liest `TextureManager` alle Bilder. Das Format erkennt er am Inhalt, nicht an der Endung.

| Format | Endung | Lesende Klasse | Plattform | Einschränkung |
| :--- | :--- | :--- | :--- | :--- |
| PNG | `.png` | `TextureManager` mit `STBImage` | alle | keine bekannte |
| JPEG | `.jpg`, `.jpeg` | `TextureManager` mit `STBImage` | alle | keine Transparenz; `.jpeg` ohne Ordner im Namen gilt nicht als Pfad |
| BMP | `.bmp` | `TextureManager` mit `STBImage` | Desktop | im Web nicht vorgesehen |
| TGA | `.tga` | `TextureManager` mit `STBImage` | Desktop | im Web nicht vorgesehen |
| WebP | `.webp` | `WebpVp8lDecoder` | Desktop | nur verlustfreies VP8L ohne Transformationen und ohne mehrere Huffman-Gruppen. Die meisten WebP-Dateien aus Bildprogrammen scheitern. |

- Ein fehlendes oder defektes Bild wird durch ein Muster in Magenta mit 128 × 128 Pixeln ersetzt. Das Protokoll enthält eine Warnung.
- Bilder werden nicht über `tl/` übersetzt. Nutze für sprachabhängige Bilder eine Bedingung.

### Nur Java-Bibliothek

| Format | Klasse | Einschränkung |
| :--- | :--- | :--- |
| Aseprite `.ase`, `.aseprite`, JSON-Export | `AsepriteAssetLoader` | liefert Einzelbilder, Dauer und Marken |
| Photoshop `.psd` | `LayeredPsdLoader` | 8 Bit RGB(A), unkomprimiert oder RLE |
| KTX2 mit BC7 | `CompressedTextureLoader`, `TextureImporter` | Teilumsetzung |
| Netpbm PPM, PGM | `PpmTextureImporter` | Referenz für den Import |
| Höhenkarten mit 16 Bit oder 32 Bit | `HeightmapLoader` | für Gelände |
| Farbtabelle `.cube` | `CubeLut3DPass` | Farbkorrektur |
| SVG-Pfade | `SvgPathImporter` | nur die Pfadbefehle M, L, Q, C, A, Z; keine ganzen SVG-Dateien |

## Audio

### Im Spiel

| Format | Endung | Lesende Klasse | Plattform | Einschränkung |
| :--- | :--- | :--- | :--- | :--- |
| Ogg Vorbis | `.ogg`, `.oga` | `OggVorbisStream` (lose Datei), `AudioDecoder` (im `.vpak`) | Desktop, Android nativ über den Player des Systems, Web soweit der Browser es liest | nicht auf iOS nativ |
| WAV | `.wav` | `AudioDecoder` | alle | Desktop: PCM mit 8, 16 oder 24 Bit und Float mit 32 Bit |

MP3, FLAC und Opus-Dateien spielt das Desktop-Spiel nicht ab. Der Linter meldet nicht unterstützte Endungen.

### Suchreihenfolge

Im losen Projektordner sucht `AudioEngine` so:

1. `tl/<Sprache>/<Pfad>` für die aktive Sprache
2. der angegebene Pfad ab Projektordner
3. `assets/<Pfad>`
4. ein bloßer Name in `assets/audio/` unter `bgm`, `music`, `sfx`, `sound`, `ambient`, `voice`, mit `.ogg` oder `.wav`

In einem `.vpak` funktionieren **nur** Schritt 1 und 2. Schreib deshalb immer den vollen Pfad:

```text
play music "assets/audio/bgm/thema.ogg"
```

### Nur Java-Bibliothek

| Format | Klasse | Einschränkung |
| :--- | :--- | :--- |
| FLAC | `FlacDecoder` | 8 bis 32 Bit |
| WAV, FLAC, MP3, Ogg mit Lautheitsangleich | `AudioImporter` | Umwandlung vor dem Spiel |
| Opus-Sprachpakete | `OpusVoicePacketDecoder` | Pakete, keine `.opus`-Dateien |
| MIDI `.mid` | `SmfParser` | Typ 0 und 1; liest Noten, erzeugt keinen Klang |
| Taktmarken aus MIDI, WAV und Reaper `.rpp` | `BeatGridImporter` | nur Zeitmarken |
| SOFA | `SofaHrirProfile` | Profile für Raumklang |

## Schriften

| Format | Endung | Lesende Klasse | Plattform |
| :--- | :--- | :--- | :--- |
| TrueType | `.ttf` | `FontManager`, `FontAtlas` mit `STBTruetype` | Desktop |
| OpenType | `.otf` | `FontManager`, `FontAtlas` mit `STBTruetype` | Desktop |

- Lege Schriften in `assets/fonts/` ab und nenne nur den Dateinamen: `{font=Titel.ttf}`. Der Pfad `assets/fonts/Titel.ttf` wird nur gefunden, wenn das Spiel aus dem Projektordner gestartet wurde.
- **Einschränkung:** `FontManager` liest nur von der Festplatte und aus dem Klassenpfad. Eine Schrift, die nur im `.vpak` liegt, findet er nicht. Lege `assets/fonts/` zusätzlich neben das Spielpaket.
- Ohne Angabe nimmt die Engine eine Schrift des Betriebssystems. Fehlt auch die, gibt es eine eingebaute Pixelschrift.
- Im Browser bestimmt die Webseite die Schrift. `{font=...}` wird dort entfernt.

## Video

| Format | Klasse | Plattform | Einschränkung |
| :--- | :--- | :--- | :--- |
| alles, was das installierte `ffmpeg` liest | `VideoPlayer`, `MovieSprite` | nur Desktop | nur über Java; kein Ton; braucht `ffmpeg`, `ffprobe` und eine lose Datei |

vJava hat keinen Befehl für Video. `VideoImporter` wandelt Videos mit `ffmpeg` nach WebM um und ist nur als Java-Bibliothek vorhanden.

## 3D-Modelle

### Im Spiel

| Format | Endung | Lesende Klasse | Plattform | Einschränkung |
| :--- | :--- | :--- | :--- | :--- |
| glTF binär | `.glb` | `GltfImporter` | alle | glTF 2; unbekannte Pflicht-Erweiterungen werden abgelehnt |
| glTF Text | `.gltf` mit `.bin` | `GltfImporter` | alle | Puffer als relative Datei oder eingebettet |
| Wavefront | `.obj` mit `.mtl` | `Mesh3D` | alle | keine Animation; aus `.mtl` zählen nur `Kd` und `map_Kd` |

- Gesucht wird im Projektordner, dann in `assets/`, `assets/images/` und `assets/models/`.
- Ein fehlendes Modell erscheint als Kasten in Magenta.
- Halbtransparente Materialien (`BLEND`) werden wie ausgestanzt gezeichnet, mit der Grenze 0,5.
- Im Web müssen Bildpfade wörtlich im Skript oder Modell stehen.

### Nur Java-Bibliothek

| Format | Klasse | Einschränkung |
| :--- | :--- | :--- |
| FBX 7.x binär | `FbxSkeletonReader` | nur Skelett und Animation |
| glTF-Skelett | `GltfSkeletonReader` | nur Skelett und Animation |

## Animation

| Art | Quelle | Im Spiel? |
| :--- | :--- | :---: |
| ATL-Transformationen | `transform` im Skript | ja |
| Skelett- und Knotenanimation | `.glb`, `.gltf` | ja, mit `LINEAR`, `STEP`, `CUBICSPLINE`; Überblendung 0,25 s; höchstens 64 Gelenke je Teilnetz |
| Morph-Targets | `.glb`, `.gltf` | nein, werden ignoriert |
| Ebenenbilder | `layeredimage` im Skript | ja, Überblendung 0,20 s |
| Spine-Atlas und JSON | `SpineJsonImporter` | nur Java-Bibliothek |
| Live2D `.moc3`, `model3.json` | `Moc3Importer`, `Live2dModelBridge` | nur Java-Bibliothek |

## Shader

| Format | Klasse | Stand |
| :--- | :--- | :--- |
| GLSL-Fragment-Shader in `assets/shaders/` | `CustomShaderRegistry` | nur über Java; vJava hat keinen Shader-Befehl |
| `.kshader` | `KshaderCompiler` | nur Java-Bibliothek |

Die eingebauten Shader sind für OpenGL 3.3 Core geschrieben. Übersetzte Fassungen legt die Engine unter `.kagcache/shaders` ab. Diesen Ordner darfst du löschen.

## Daten

### Im Spiel

| Datei | Zweck | Lesende Klasse |
| :--- | :--- | :--- |
| `*.vjava` | Skripte | `ProjectScanner`, `VJavaParser` |
| `*.java` | eigene Klassen | `GameCodeCompiler` |
| `project.vjava.json` | Projektbeschreibung | `ProjectDescriptor` |
| `kagayaki.toml` | Einstellungen für Android- und iOS-Builds | Generatoren in `tools` |
| `game.vpak` | Spielpaket | `VpakArchiver` |
| `game.jar` | Spiel als JAR-Export | `CompiledGameJar` |
| `*.ksav`, `persistent.dat`, `preferences.json` | Spielstände und Einstellungen | `SaveManager`, `PersistentState`, `PreferencesState` |

Felder und Aufbau: [Konfiguration und Dateiformate](config-and-file-formats.md).

### Nur Java-Bibliothek

| Format | Klasse |
| :--- | :--- |
| Tiled-Karten `.tmx`, `.tmj` | `TiledMapReader`, `TiledMapImporter` |
| Untertitel ASS und SSA | `AssSubtitleParser` |
| Untertitel TTML und DFXP | `TtmlSubtitleParser` |
| Asset-Beschreibung `.vmeta` | Paket `de.swfdtf.assets` |

## Ordner

```text
mein-spiel/
  project.vjava.json      Projektbeschreibung
  main.vjava              Skripte, auch in Unterordnern
  Held.java               eigene Klassen, auch in Unterordnern
  kagayaki.toml           Mobil-Builds, wenn gebraucht
  assets/
    images/               Bilder
      bg/  char/  sprites/
    audio/
      bgm/  music/  sfx/  sound/  ambient/  voice/
    fonts/                Schriften
    models/               3D-Modelle
    shaders/              Shader für Java-Code
  tl/<Sprache>/           Übersetzungen und übersetzter Ton
  lib/                    fremde JARs, nur mit fullAccess
  plugins/                Engine-Plugins, volle Rechte
  test/, tests/           werden nicht als Spielklassen übersetzt
  saves/                  Spielstände, entsteht beim Spielen
  build/, dist/, out/     Ergebnisse, werden nicht gelesen
```

- Beim Suchen nach Skripten überspringt `ProjectScanner` die Ordner `.git`, `build`, `.gradle`, `saves`, `out` und `dist`.
- Skripte werden in alphabetischer Pfadreihenfolge gelesen. Bei doppelten Namen gewinnt die letzte Datei, mit Warnung.
- In das `.vpak` kommen Skripte, `project.vjava.json`, `assets/`, `tl/` und fertige Java-Klassen, aber keine `.java`-Dateien. Alles wird komprimiert.

### Wie `show` und `scene` ein Bild finden

1. Eine passende `image`- oder `layeredimage`-Definition gewinnt.
2. Enthält der Name einen Schrägstrich oder endet er auf `.png`, `.jpg` oder `.webp`, ist er ein Pfad.
3. Sonst wird `<tag>_<attribute>.png` gesucht: in `assets/images/`, dann `bg/`, `char/` und `sprites/` darunter.

Schritt 3 prüft nur lose Dateien. In einem `.vpak` wird immer `assets/images/<name>.png` angenommen. Definiere Bilder aus Unterordnern deshalb ausdrücklich mit `image`.

### Namen

- Schreibe Dateinamen klein, ohne Leerzeichen und Umlaute. Windows und macOS unterscheiden Groß- und Kleinschreibung meist nicht, Linux, Android und das `.vpak` schon.
- Nutze `/` in Pfaden, auch unter Windows.
- Beginne keinen Dateinamen mit `_`, wenn du Android nativ bauen willst.

## Koordinaten in 2D

```mermaid
flowchart LR
    A["(0, 0) oben links"] -- "x wächst" --> B["(1920, 0) oben rechts"]
    A -- "y wächst" --> C["(0, 1080) unten links"]
```

| Größe | Einheit | Bedeutung |
| :--- | :--- | :--- |
| `xpos`, `ypos` | logische Pixel | Lage des Ankerpunkts |
| `xanchor`, `yanchor` | Anteil der Bildgröße, 0 bis 1 | welcher Punkt des Bildes auf der Lage sitzt |
| `xalign`, `yalign` | Anteil, 0 bis 1 | Lage im freien Raum: 0 links oder oben, 0,5 mittig, 1 rechts oder unten; hat Vorrang vor `xpos` und `ypos` |
| `zoom`, `xzoom`, `yzoom` | Faktor | 1 ist Originalgröße; negative Werte spiegeln bei `xzoom` und `yzoom` |
| `rotate` | Grad | positiv im Uhrzeigersinn |
| `crop` | Pixel im Bild | Ausschnitt; bestimmt die sichtbare Größe |
| `blur` | Radius, ab 0 | Unschärfe |
| `alpha` | 0 bis 1 | 0 unsichtbar, 1 deckend |

`xpos 0.5` ist also ein halber Pixel, nicht die Mitte. Für die Mitte nimmst du `xalign 0.5`.

| Eingebaute Position | Wert |
| :--- | :--- |
| `left` | `xalign` 0,15, `yalign` 1 |
| `center` | `xalign` 0,5, `yalign` 1 |
| `truecenter` | `xalign` 0,5, `yalign` 0,5 |
| `right` | `xalign` 0,85, `yalign` 1 |
| `offscreenleft` | `xpos` -600, `yalign` 1 |
| `offscreenright` | `xpos` 2520, `yalign` 1 |
| `reset` | alle Werte auf Anfang |

`offscreenright` ist für 1920 Pixel Breite gedacht. Bei einer breiteren Bühne ist die Figur dort noch sichtbar.

## Koordinaten in 3D

```mermaid
flowchart TB
    Y["+Y zeigt nach oben"] --- O["Ursprung"]
    X["+X zeigt nach rechts"] --- O
    Z["+Z zeigt zum Betrachter, -Z in die Tiefe"] --- O
```

| Größe | Festlegung |
| :--- | :--- |
| Einheit | Meter |
| Blick bei Drehung 0 | in Richtung -Z |
| positive Drehung (Yaw) | nach links, gegen den Uhrzeigersinn von oben gesehen |
| Vorderseite eines Modells | +Z, wie in glTF |
| Reihenfolge der Drehungen | erst Y, dann X, dann Z |
| Winkel | Grad |

| Vorgabe der Spielfigur | Wert |
| :--- | ---: |
| Höhe | 1,8 m |
| Radius | 0,3 m |
| Augenhöhe | 1,65 m |
| Stufenhöhe | 0,35 m |
| Reichweite | 2 m |
| Faktor beim Rennen | 1,7 |
| Masse | 70 kg |
| Neigung der Kamera | höchstens 80 Grad |
| Schwerkraft | 9,81 m/s² |

Unter einer Höhe von -30 gilt die Spielfigur als abgestürzt, bei Objekten sind es -50. Befehle: [3D-Bühne](statements/buehne-3d.md).

## Zeit

- Alle Dauern sind Sekunden mit Dezimalpunkt: `pause 0.5`, `fadein 1.0`.
- Die Simulation läuft in Schritten von 1/60 Sekunde.
- Die Textgeschwindigkeit zählt Zeichen pro Sekunde. Vorgabe ist 40; 0 zeigt den Text sofort.

## Lautstärke

Alle Werte gehen von 0 (stumm) bis 1 (voll). Hörbar ist Gesamtlautstärke mal Kanallautstärke mal Lautstärke im Befehl.

| Regler | Vorgabe |
| :--- | ---: |
| Gesamt | 1,0 |
| Musik | 0,8 |
| Geräusche | 0,9 |
| Stimme | 1,0 |
| Umgebung | 0,7 |

## Farbe, Alpha und Farbraum

### Schreibweisen

| Form | Beispiel | Bedeutung |
| :--- | :--- | :--- |
| `#rgb` | `#f80` | wie `#ff8800` |
| `#rgba` | `#f808` | mit Deckkraft; nicht in `GameCanvas` |
| `#rrggbb` | `#ff8800` | deckend |
| `#rrggbbaa` | `#ff880080` | die letzten zwei Stellen sind die Deckkraft |

Die Tabelle gilt für Farben auf der 2D-Bühne. Farbnamen wie `red` nimmt der Farbleser nicht an. Setze Farben in Anführungszeichen, denn `#` beginnt im Skript sonst einen Kommentar: `fade(1.0, "#ff0000")`.

### Alpha

Speichere Bilder mit normaler Deckkraft, so wie Bildprogramme es tun. Die Engine multipliziert die Farbe beim Laden selbst mit der Deckkraft (Premultiplied Alpha). Das verhindert dunkle Ränder.

### Farbraum

- **2D:** Farben werden unverändert als sRGB (die übliche Bildschirmfarbe) gemischt.
- **3D:** Licht wird linear gerechnet. Texturen werden dafür mit dem Exponenten 2,2 umgerechnet, das Ergebnis am Ende zurück.
- Eingebettete Farbprofile in Bildern werden nicht ausgewertet. Speichere Bilder als sRGB.

## Auflösung

- Die logische Auflösung ist die Größe, in der du denkst. Vorgabe ist 1920 × 1080, einstellbar in `project.vjava.json`.
- Das Bild wird mit gleichem Seitenverhältnis in das Fenster eingepasst. Übrig bleibende Ränder haben die Farbe `#0d0e15`.
- Mausposition und Klicks rechnet die Engine in logische Pixel um.
- Hochformat gibt es am Desktop, im Web und in den WebView-Apps. Die nativen Apps laufen immer im Querformat.

## Siehe auch

- [Bühne 2D](statements/buehne-2d.md)
- [Audio](statements/audio.md)
- [Plattformgrenzen](../explanation/platform-constraints.md)
- [Leistung](../explanation/performance-guide.md)
- [Verpacken und Mods](../how-to/packaging-and-modding.md)
