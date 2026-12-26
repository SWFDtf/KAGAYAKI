# `de.swfdtf.graphics.stage3d.render`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ProjectStage3DAssets`

```text
final class ProjectStage3DAssets implements Stage3DAssets
```

Assets eines Projekts: erst Dateien im Projektordner, dann der `ResourceProvider` (Archiv). Ein Pfad wird der Reihe nach in `Stage3DBuiltins#ASSET_FOLDERS` gesucht; Pfade aus dem Projekt hinaus werden abgelehnt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectStage3DAssets(Path projectDir, ResourceProvider provider)` | Erzeugt die Quelle. | `projectDir`: Projektordner<br>`provider`: Archivzugriff oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] bytes(String path)` | – | `path` | – | `IOException` |
| `boolean changed()` | – | – | – | – |
| `Stage3DAssets.Image decode(byte[] encoded, String name)` | – | `encoded`<br>`name` | – | – |

## `Stage3DBackdrop`

```text
final class Stage3DBackdrop implements RenderPipeline2D.Backdrop
```

Haengt die Buehne hinter die 2D-Ebenen. Der Renderer entsteht erst beim ersten Bild mit aktiver Buehne.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DBackdrop(Supplier<Stage3D> stage, Supplier<Gl3> gl, Stage3DAssets assets, Consumer<String> warnings)` | Erzeugt die Kulisse. | `stage`: aktuelle Buehne, je Bild abgefragt (sie wechselt beim Neuladen)<br>`gl`: Grafikschnittstelle, erst bei Bedarf erzeugt<br>`assets`: Dateiquelle<br>`warnings`: Empfaenger fuer Meldungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setHotReload(boolean value)` | Entwicklungsmodus: geaenderte Modelle und Texturen beim Zeichnen bemerken und neu laden. | `value`: an oder aus | – | – |
| `void setQuality(Stage3DQuality value)` | Regelt Aufloesung und Schatten nach der Bildzeit (Handys); ohne Regler bleibt alles in voller Aufloesung. | `value`: Regler oder `null` | – | – |
| `boolean active()` | – | – | – | – |
| `void draw()` | – | – | – | – |
| `boolean started()` | Ob schon ein Renderer (und damit GL-Objekte) entstanden ist. | – | `true` nach dem ersten gezeichneten Bild | – |
| `void dispose()` | Gibt die GL-Objekte frei. | – | – | – |

## `Stage3DQuality`

```text
final class Stage3DQuality
```

Regelt Renderaufloesung und Schattenkarte der Buehne auf 60 Bilder je Sekunde. Gemessen wird der Abstand der Bilder; weil VSync die Reserve verdeckt, wird nur selten wieder hochgestuft und nach einem Fehlversuch doppelt so lange gewartet. Die Oberflaeche ist nicht betroffen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DQuality()` | Beginnt in voller Aufloesung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean frame(float seconds)` | Meldet ein gezeichnetes Bild. | `seconds`: Abstand zum vorigen Bild | `true`, wenn sich die Stufe geaendert hat | – |
| `float scale()` | Anteil der Kantenlaenge, in dem die Buehne gerechnet wird. | – | 0,5 bis 1 | – |
| `int shadowSize()` | Kantenlaenge der Schattenkarte. | – | 512 bis 2048 | – |

## `Stage3DRenderer`

```text
final class Stage3DRenderer
```

Zeichnet eine `Stage3D` in das gebundene Zeichenziel und den gesetzten Ausschnitt. Gerechnet wird in eigenen Zielen mit Tiefenpuffer; danach ist der GL-Zustand wie vorher. Gierwinkel und Drehungen sind rechtsdrehend um die jeweilige Achse (positiver Gierwinkel blickt nach links), Objektdrehung in der Reihenfolge Y, X, Z. Alle Aufrufe gehoeren in den Thread mit dem GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DRenderer(Gl3 gl, Stage3DAssets assets, Consumer<String> warnings)` | Erzeugt den Renderer; GL-Objekte entstehen erst beim ersten Zeichnen. | `gl`: Grafikschnittstelle<br>`assets`: Dateiquelle<br>`warnings`: Empfaenger fuer Meldungen zu fehlenden oder kaputten Assets | – |
| `Stage3DRenderer(Gl3 gl, Stage3DAssets assets)` | Erzeugt den Renderer ohne Meldungen. | `gl`: Grafikschnittstelle<br>`assets`: Dateiquelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setQuality(float renderScale, int shadows)` | Aufloesung der Buehne als Anteil des Ausschnitts und Kantenlaenge der Schattenkarte, wirksam ab dem naechsten Bild. | `renderScale`: 0,25 bis 1<br>`shadows`: 256 bis 4096 | – | – |
| `void render(Stage3D stage)` | Zeichnet ein Bild. Die Aktivierung (`Stage3D#active()`) prueft der Aufrufer. | `stage`: Buehne | – | – |
| `void dispose()` | Gibt alle GL-Objekte frei; danach kann wieder gezeichnet werden. | – | – | – |
| `void reloadAssets()` | Verwirft alle geladenen Netze, Texturen und Modelle; das naechste Bild laedt sie neu. | – | – | – |
