# `de.swfdtf.graphics.stage3d`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Gl3`

```text
interface Gl3
```

Teilmenge von OpenGL 3.3, OpenGL ES 3.0 und WebGL 2. Objekte sind positive Ganzzahlen, 0 bedeutet "keines". Matrizen sind spaltenweise. Alle Daten werden als Java-Felder uebergeben, damit jede Plattform sie bedienen kann. Die Zahlenwerte der Konstanten sind in allen drei Schnittstellen gleich. Braucht der Renderer einen weiteren Aufruf, wird er hier ergaenzt, sofern es ihn in allen drei gibt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TRIANGLES` | `int` | `4` | Dreiecksliste. |
| `LINES` | `int` | `1` | Linienliste (Debug-Ansicht). |
| `DEPTH_TEST` | `int` | `2929` | Tiefentest. |
| `CULL_FACE` | `int` | `2884` | Rueckseiten verwerfen. |
| `BLEND` | `int` | `3042` | Mischen. |
| `SCISSOR_TEST` | `int` | `3089` | Beschnitt. |
| `SRC_ALPHA` | `int` | `770` | Blendfaktor Quell-Alpha. |
| `ONE_MINUS_SRC_ALPHA` | `int` | `771` | Blendfaktor eins minus Quell-Alpha. |
| `ONE` | `int` | `1` | Blendfaktor eins. |
| `COLOR_BUFFER_BIT` | `int` | `16384` | Farbpuffer. |
| `DEPTH_BUFFER_BIT` | `int` | `256` | Tiefenpuffer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String shaderHeader()` | Kopfzeilen, die vor jeden Shader-Rumpf gehoeren. | – | `#version`-Zeile und Genauigkeitsangaben | – |
| `boolean supportsFloatTargets()` | Ob Gleitkomma-Farbziele nutzbar sind (Bloom mit hohem Dynamikumfang). | – | `true`, wenn RGBA16F renderbar ist | – |
| `int createProgram(String vertexBody, String fragmentBody)` | Uebersetzt und bindet ein Programm. Die Kopfzeilen setzt die Implementierung davor. | `vertexBody`: Vertex-Shader ohne `#version`<br>`fragmentBody`: Fragment-Shader ohne `#version` | Programm | `IllegalStateException`: bei Uebersetzungs- oder Bindefehlern, mit Protokoll |
| `void deleteProgram(int program)` | Gibt ein Programm frei. | `program`: Programm | – | – |
| `void useProgram(int program)` | Aktiviert ein Programm. | `program`: Programm oder 0 | – | – |
| `int uniformLocation(int program, String name)` | Ort einer Uniform. | `program`: Programm<br>`name`: Name, bei Feldern `name[0]` | Ort, negativ wenn unbekannt | – |
| `void uniform1i(int location, int value)` | Setzt eine Ganzzahl- oder Sampler-Uniform. | `location`: Ort<br>`value`: Wert | – | – |
| `void uniform1f(int location, float value)` | Setzt eine Gleitkomma-Uniform. | `location`: Ort<br>`value`: Wert | – | – |
| `void uniform3fv(int location, float[] values)` | Setzt `vec3`-Werte. | `location`: Ort<br>`values`: drei Werte je Element | – | – |
| `void uniform4fv(int location, float[] values)` | Setzt `vec4`-Werte. | `location`: Ort<br>`values`: vier Werte je Element | – | – |
| `void uniformMatrix4fv(int location, float[] values)` | Setzt 4x4-Matrizen. | `location`: Ort<br>`values`: 16 Werte je Matrix | – | – |
| `int createMesh(float[] vertices, int[] attributeSizes, int[] indices)` | Legt ein Netz an: ein Vertexpuffer mit verschraenkten Gleitkommawerten und ein Indexpuffer. | `vertices`: Vertexdaten<br>`attributeSizes`: Komponenten je Attribut in der Reihenfolge der Attributorte 0, 1, 2, ...<br>`indices`: Indizes | Netz | – |
| `void drawMesh(int mesh, int mode, int indexCount)` | Zeichnet ein Netz. | `mesh`: Netz<br>`mode`: `TRIANGLES` oder `LINES`<br>`indexCount`: Anzahl Indizes | – | – |
| `void deleteMesh(int mesh)` | Gibt ein Netz samt Puffern frei. | `mesh`: Netz | – | – |
| `int createTexture(int width, int height, Gl3.TextureFormat format, byte[] pixels, boolean repeat, boolean smooth)` | Legt eine Textur an. | `width`: Breite in Pixeln<br>`height`: Hoehe in Pixeln<br>`format`: Format<br>`pixels`: RGBA-Bytes, erste Zeile oben, oder `null` fuer ein leeres Ziel<br>`repeat`: Wiederholen statt Randklemmen<br>`smooth`: lineare Filterung, bei Bilddaten mit Mipmaps | Textur | – |
| `void bindTexture(int unit, int texture)` | Bindet eine Textur an eine Textureinheit. | `unit`: Einheit ab 0<br>`texture`: Textur oder 0 | – | – |
| `void deleteTexture(int texture)` | Gibt eine Textur frei. | `texture`: Textur | – | – |
| `int createFramebuffer(int colorTexture, int depthTexture)` | Legt ein Zeichenziel aus vorhandenen Texturen an. | `colorTexture`: Farbtextur oder 0 (nur Tiefe)<br>`depthTexture`: Tiefentextur oder 0 | Ziel | – |
| `void bindFramebuffer(int framebuffer)` | Bindet ein Zeichenziel. | `framebuffer`: Ziel; 0 ist das Fenster | – | – |
| `int currentFramebuffer()` | Aktuell gebundenes Zeichenziel, damit der Renderer es danach wiederherstellen kann. | – | Ziel | – |
| `void deleteFramebuffer(int framebuffer)` | Gibt ein Zeichenziel frei, nicht seine Texturen. | `framebuffer`: Ziel | – | – |
| `void viewport(int x, int y, int width, int height)` | Setzt den Ausschnitt. | `x`: links<br>`y`: unten<br>`width`: Breite<br>`height`: Hoehe | – | – |
| `int[] currentViewport()` | Aktueller Ausschnitt. | – | x, y, Breite, Hoehe | – |
| `void clear(int mask, float red, float green, float blue, float alpha)` | Loescht Puffer. | `mask`: `COLOR_BUFFER_BIT` und `DEPTH_BUFFER_BIT`<br>`red`: Loeschfarbe Rot<br>`green`: Loeschfarbe Gruen<br>`blue`: Loeschfarbe Blau<br>`alpha`: Loeschfarbe Alpha | – | – |
| `void setEnabled(int capability, boolean enabled)` | Schaltet eine Faehigkeit. | `capability`: `DEPTH_TEST`, `CULL_FACE`, `BLEND` oder `SCISSOR_TEST`<br>`enabled`: an oder aus | – | – |
| `void blendFunc(int source, int destination)` | Blendfunktion. | `source`: Quellfaktor<br>`destination`: Zielfaktor | – | – |
| `void depthMask(boolean write)` | Schreiben in den Tiefenpuffer. | `write`: an oder aus | – | – |
| `Runnable saveState()` | Merkt sich den von dieser Schnittstelle veraenderbaren Zustand: Zeichenziel, Ausschnitt, Faehigkeiten, Blendfunktion, Tiefenschreiben, Loeschfarbe, Programm, Netzbindung und die Textureinheiten 0 und 1. | – | stellt genau diesen Zustand wieder her | – |

## `Gl3.TextureFormat`

```text
static final enum Gl3.TextureFormat
```

Pixelformat eines Texturbildes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit je Kanal. |
| `RGBA16F` | Halbe Gleitkommazahl je Kanal, nur wenn `supportsFloatTargets()`. |
| `DEPTH24` | Tiefe mit 24 Bit, fuer Schattenkarten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Gl3.TextureFormat[] values()` | – | – | – | – |
| `static Gl3.TextureFormat valueOf(String name)` | – | `name` | – | – |

## `LwjglGl3`

```text
final class LwjglGl3 implements Gl3
```

`Gl3` ueber LWJGL (Desktop, OpenGL 3.3 Core). Benutzt nur Aufrufe, die auch der Android-Ersatz unter `experiments/android-native` anbietet. Ein Netz ist sein Vertex-Array-Objekt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LwjglGl3()` | Erzeugt die Anbindung; der GL-Kontext wird erst beim ersten Aufruf gebraucht. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String shaderHeader()` | – | – | – | – |
| `boolean supportsFloatTargets()` | – | – | – | – |
| `int createProgram(String vertexBody, String fragmentBody)` | – | `vertexBody`<br>`fragmentBody` | – | – |
| `void deleteProgram(int program)` | – | `program` | – | – |
| `void useProgram(int program)` | – | `program` | – | – |
| `int uniformLocation(int program, String name)` | – | `program`<br>`name` | – | – |
| `void uniform1i(int location, int value)` | – | `location`<br>`value` | – | – |
| `void uniform1f(int location, float value)` | – | `location`<br>`value` | – | – |
| `void uniform3fv(int location, float[] values)` | – | `location`<br>`values` | – | – |
| `void uniform4fv(int location, float[] values)` | – | `location`<br>`values` | – | – |
| `void uniformMatrix4fv(int location, float[] values)` | – | `location`<br>`values` | – | – |
| `int createMesh(float[] vertices, int[] attributeSizes, int[] indices)` | – | `vertices`<br>`attributeSizes`<br>`indices` | – | – |
| `void drawMesh(int mesh, int mode, int indexCount)` | – | `mesh`<br>`mode`<br>`indexCount` | – | – |
| `void deleteMesh(int mesh)` | – | `mesh` | – | – |
| `int createTexture(int width, int height, Gl3.TextureFormat format, byte[] pixels, boolean repeat, boolean smooth)` | – | `width`<br>`height`<br>`format`<br>`pixels`<br>`repeat`<br>`smooth` | – | – |
| `void bindTexture(int unit, int texture)` | – | `unit`<br>`texture` | – | – |
| `void deleteTexture(int texture)` | – | `texture` | – | – |
| `int createFramebuffer(int colorTexture, int depthTexture)` | – | `colorTexture`<br>`depthTexture` | – | – |
| `void bindFramebuffer(int framebuffer)` | – | `framebuffer` | – | – |
| `int currentFramebuffer()` | – | – | – | – |
| `void deleteFramebuffer(int framebuffer)` | – | `framebuffer` | – | – |
| `void viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – | – |
| `int[] currentViewport()` | – | – | – | – |
| `void clear(int mask, float red, float green, float blue, float alpha)` | – | `mask`<br>`red`<br>`green`<br>`blue`<br>`alpha` | – | – |
| `void setEnabled(int capability, boolean enabled)` | – | `capability`<br>`enabled` | – | – |
| `void blendFunc(int source, int destination)` | – | `source`<br>`destination` | – | – |
| `void depthMask(boolean write)` | – | `write` | – | – |
| `Runnable saveState()` | – | – | – | – |

## `Object3D`

```text
final record Object3D
```

Vorlage aus `object3d <name>:`; beliebig oft platzierbar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `shape` | `Object3D.Shape` | Grundform |
| `meshPath` | `String` | Asset-Pfad zu `.gltf`/`.glb`, leer ausser bei `Shape#MESH` |
| `sizeX` | `float` | Breite (Grundformen); Durchmesser bei Kugel und Zylinder |
| `sizeY` | `float` | Hoehe |
| `sizeZ` | `float` | Tiefe |
| `texture` | `String` | Asset-Pfad oder leer |
| `colorHex` | `String` | Grundfarbe `#rrggbb` |
| `textureRepeat` | `float` | Wiederholungen der Textur je Welteinheit |
| `scale` | `float` | Skalierung |
| `solid` | `boolean` | blockiert beim Begehen |
| `dynamic` | `boolean` | von der Physik bewegt |
| `mass` | `float` | Masse fuer die Physik |
| `onClickLabel` | `String` | Sprungziel beim Anklicken oder leer |
| `animation` | `String` | beim Platzieren laufende Animation oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Object3D(String name, Object3D.Shape shape, String meshPath, float sizeX, float sizeY, float sizeZ, String texture, String colorHex, float textureRepeat, float scale, boolean solid, boolean dynamic, float mass, String onClickLabel, String animation)` | – | `name`<br>`shape`<br>`meshPath`<br>`sizeX`<br>`sizeY`<br>`sizeZ`<br>`texture`<br>`colorHex`<br>`textureRepeat`<br>`scale`<br>`solid`<br>`dynamic`<br>`mass`<br>`onClickLabel`<br>`animation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Object3D box(String name)` | Quader mit Standardwerten. | `name`: Name | Vorlage, 1 x 1 x 1, weiss, fest | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Object3D.Shape shape()` | – | – | – | – |
| `String meshPath()` | – | – | – | – |
| `float sizeX()` | – | – | – | – |
| `float sizeY()` | – | – | – | – |
| `float sizeZ()` | – | – | – | – |
| `String texture()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `float textureRepeat()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `boolean solid()` | – | – | – | – |
| `boolean dynamic()` | – | – | – | – |
| `float mass()` | – | – | – | – |
| `String onClickLabel()` | – | – | – | – |
| `String animation()` | – | – | – | – |

## `Object3D.Shape`

```text
static final enum Object3D.Shape
```

Grundform einer Vorlage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MESH` | glTF-Modell. |
| `BOX` | Quader. |
| `SPHERE` | Kugel. |
| `CYLINDER` | Zylinder. |
| `PLANE` | Waagerechte Flaeche. |
| `BILLBOARD` | Aufrechtes Bild, das sich um die Hochachse zur Kamera dreht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Object3D.Shape[] values()` | – | – | – | – |
| `static Object3D.Shape valueOf(String name)` | – | `name` | – | – |

## `Stage3D`

```text
final class Stage3D
```

Veraenderlicher Zustand der 3D-Buehne. Skript, Steuerung und Physik schreiben ihn, der Renderer liest ihn. Einheiten sind Meter, +Y ist oben, Gierwinkel 0 blickt nach -Z, Winkel in Grad. Kennt keine Grafikschnittstelle.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_POINT_LIGHTS` | `int` | `8` | Hoechstzahl wirksamer Punktlichter. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3D()` | Leere, ausgeblendete Buehne mit Sonne und Himmelsfarbe als Anfangswerten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void define(Object3D object)` | Registriert oder ersetzt eine Vorlage. | `object`: Vorlage | – | – |
| `Stage3D.Instance spawn(String id, String object, float x, float y, float z)` | Platziert ein Objekt; eine vorhandene id wird ersetzt. Die Buehne wird dadurch sichtbar. | `id`: Name<br>`object`: Vorlagenname<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z | das neue Objekt | – |
| `void remove(String id)` | Entfernt ein Objekt. | `id`: Name | – | – |
| `void clear()` | Leert Objekte und Lichter und blendet die Buehne aus; Vorlagen bleiben. | – | – | – |
| `Object3D object(String name)` | Vorlage. | `name`: Name | Vorlage oder `null` | – |
| `Stage3D.Instance instance(String id)` | Platziertes Objekt. | `id`: Name | Objekt oder `null` | – |
| `List<Stage3D.Instance> instances()` | Platzierte Objekte in Einfuegereihenfolge. | – | Kopie der Liste | – |
| `void setLight(Stage3D.PointLight light)` | Setzt oder ersetzt ein Punktlicht. | `light`: Licht | – | – |
| `boolean removeLight(String id)` | Entfernt ein Punktlicht. | `id`: Name | `true`, wenn es eines gab | – |
| `List<Stage3D.PointLight> lights()` | Punktlichter. | – | Kopie der Liste | – |
| `Vector3f cameraPosition()` | Augenposition der Kamera, veraenderlich. | – | Position | – |
| `float cameraYaw()` | Gierwinkel. | – | Grad | – |
| `float cameraPitch()` | Nickwinkel, positiv blickt nach oben. | – | Grad | – |
| `void setCameraAngles(float yaw, float pitch)` | Dreht die Kamera. | `yaw`: Gierwinkel<br>`pitch`: Nickwinkel | – | – |
| `float fovDegrees()` | Senkrechter Oeffnungswinkel. | – | Grad | – |
| `void setFovDegrees(float degrees)` | Setzt den Oeffnungswinkel. | `degrees`: Grad | – | – |
| `Stage3D.Sun sun()` | Sonne. | – | Sonne | – |
| `void setSun(Stage3D.Sun value)` | Setzt die Sonne. | `value`: Sonne | – | – |
| `String ambientHex()` | Umgebungslicht. | – | `#rrggbb` | – |
| `void setAmbientHex(String hex)` | Setzt das Umgebungslicht. | `hex`: `#rrggbb` | – | – |
| `String skyHex()` | Himmelsfarbe. | – | `#rrggbb` | – |
| `String skyTexture()` | Himmelsbild. | – | Asset-Pfad oder leer | – |
| `void setSky(String hex, String texture)` | Setzt den Himmel. | `hex`: Farbe<br>`texture`: Panoramabild oder leer | – | – |
| `String fogHex()` | Nebelfarbe. | – | `#rrggbb` | – |
| `float fogDensity()` | Nebeldichte; 0 ist aus. | – | Dichte | – |
| `void setFog(String hex, float density)` | Setzt den Nebel. | `hex`: Farbe<br>`density`: Dichte | – | – |
| `boolean bloom()` | Ueberstrahlen heller Flaechen. | – | an oder aus | – |
| `void setBloom(boolean value)` | Schaltet Bloom. | `value`: an oder aus | – | – |
| `float[] screenTop(String id, float width, float height)` | Wo die Oberkante eines Objekts auf dem Bild liegt, z. B. fuer eine Sprechblase. | `id`: Objekt<br>`width`: Breite der Flaeche<br>`height`: Hoehe der Flaeche | x, y (0 oben links, auch ausserhalb der Flaeche) oder leer, wenn es fehlt, unsichtbar ist oder hinter der Kamera liegt | – |
| `boolean active()` | Ob die Buehne gezeichnet wird. | – | `true`, wenn sichtbar | – |
| `void setActive(boolean value)` | Blendet die Buehne ein oder aus. | `value`: sichtbar | – | – |
| `long revision()` | Zaehler fuer Aenderungen an Vorlagen und Objektbestand, fuer Zwischenspeicher. | – | Stand | – |
| `List<Stage3D.DebugBox> debugBoxes()` | Kollisionskaesten, die der Renderer als Linien zeigt; leer ohne Debug-Ansicht. Nicht Teil des Spielstands. | – | Kaesten | – |
| `void setDebugBoxes(List<Stage3D.DebugBox> boxes)` | Setzt die angezeigten Kollisionskaesten. | `boxes`: Kaesten | – | – |

## `Stage3D.DebugBox`

```text
static final record Stage3D.DebugBox
```

Achsenparalleler Kasten fuer die Debug-Ansicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `float` | kleinstes X |
| `minY` | `float` | kleinstes Y |
| `minZ` | `float` | kleinstes Z |
| `maxX` | `float` | groesstes X |
| `maxY` | `float` | groesstes Y |
| `maxZ` | `float` | groesstes Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebugBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minX()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float minZ()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxY()` | – | – | – | – |
| `float maxZ()` | – | – | – | – |

## `Stage3D.Instance`

```text
static final class Stage3D.Instance
```

Ein platziertes Objekt (`spawn3d`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Eindeutiger Name. | – | id | – |
| `String object()` | Name der Vorlage. | – | Vorlagenname | – |
| `Vector3f position()` | Fusspunkt (Mitte der Grundflaeche), veraenderlich. | – | Position | – |
| `Vector3f rotation()` | Drehung um X, Y, Z in Grad, veraenderlich. | – | Drehung | – |
| `float scale()` | Zusaetzliche Skalierung zur Vorlage. | – | Faktor | – |
| `void setScale(float value)` | Setzt die Skalierung. | `value`: Faktor | – | – |
| `boolean visible()` | Sichtbarkeit; unsichtbare Objekte blockieren auch nicht. | – | `true`, wenn sichtbar | – |
| `void setVisible(boolean value)` | Blendet ein oder aus. | `value`: sichtbar | – | – |
| `String colorHex()` | Farbton, der die Vorlage ueberschreibt; leer ohne. | – | `#rrggbb` oder leer | – |
| `void setColorHex(String value)` | Setzt den Farbton. | `value`: `#rrggbb` oder leer | – | – |
| `String animation()` | Laufende Animation oder leer. | – | Name | – |
| `float animationSeconds()` | Zeit in der laufenden Animation. | – | Sekunden | – |
| `void setAnimation(String name, float seconds)` | Wechselt oder stellt die Animation. | `name`: Name oder leer<br>`seconds`: Zeit darin | – | – |

## `Stage3D.PointLight`

```text
static final record Stage3D.PointLight
```

Punktlicht; hoechstens `MAX_POINT_LIGHTS` wirken.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Name |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `z` | `float` | Position Z |
| `colorHex` | `String` | Farbe |
| `strength` | `float` | Helligkeit |
| `range` | `float` | Reichweite in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointLight(String id, float x, float y, float z, String colorHex, float strength, float range)` | – | `id`<br>`x`<br>`y`<br>`z`<br>`colorHex`<br>`strength`<br>`range` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `float strength()` | – | – | – | – |
| `float range()` | – | – | – | – |

## `Stage3D.Sun`

```text
static final record Stage3D.Sun
```

Sonne mit Schattenwurf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dirX` | `float` | Richtung, in die das Licht faellt, X |
| `dirY` | `float` | Y |
| `dirZ` | `float` | Z |
| `colorHex` | `String` | Farbe |
| `strength` | `float` | Helligkeit; 0 schaltet sie aus |
| `shadows` | `boolean` | Schatten werfen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sun(float dirX, float dirY, float dirZ, String colorHex, float strength, boolean shadows)` | – | `dirX`<br>`dirY`<br>`dirZ`<br>`colorHex`<br>`strength`<br>`shadows` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float dirX()` | – | – | – | – |
| `float dirY()` | – | – | – | – |
| `float dirZ()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `float strength()` | – | – | – | – |
| `boolean shadows()` | – | – | – | – |

## `Stage3DAnimator`

```text
final class Stage3DAnimator
```

Weiche Uebergaenge auf der `Stage3D` sowie deren Speichern und Wiederherstellen. Blickrichtung: `(-sin(yaw)*cos(pitch), sin(pitch), -cos(yaw)*cos(pitch))`, also die Drehung um +Y wie bei Objekten; positiver Gierwinkel dreht nach links (-X).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CAMERA` | `String` | `""` | `animate`-Ziel der Kamera. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DAnimator(Stage3D stage)` | Animator fuer eine Buehne. | `stage`: Buehne | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void animate(String target, String property, List<Float> values, float seconds)` | Aendert eine Eigenschaft, sofort oder ueber eine Dauer; ersetzt einen laufenden Uebergang derselben. Objekte: `position`, `rotation`, `scale`, `color` (RGB 0..255). Kamera: `position` und `look` (Zielpunkt). | `target`: Objekt-id oder `CAMERA`<br>`property`: Eigenschaft<br>`values`: Zielwerte<br>`seconds`: Dauer; 0 wirkt sofort | – | – |
| `void cancel(String target, String property)` | Bricht einen Uebergang ab. | `target`: Objekt-id oder `CAMERA`<br>`property`: Eigenschaft | – | – |
| `void cancel(String target)` | Bricht alle Uebergaenge eines Objekts ab. | `target`: Objekt-id | – | – |
| `void update(float seconds)` | Schreitet Uebergaenge und Animationszeiten fort. | `seconds`: vergangene Zeit | – | – |
| `void reset()` | Leert die Buehne und stellt Kamera und Umgebung auf die Anfangswerte; Vorlagen bleiben. | – | – | – |
| `Stage3DSnapshot capture()` | Haelt den Stand fest. | – | unveraenderlicher Stand | – |
| `void restore(Stage3DSnapshot snapshot)` | Stellt einen Stand wieder her. Modelle ohne `object3d` erhalten ihre Vorlage neu. | `snapshot`: Stand | – | – |
| `static List<Float> rgb(String hex)` | Zerlegt `#rrggbb`. | `hex`: Farbe | Rot, Gruen, Blau (0..255) | `IllegalArgumentException`: bei anderem Format |

## `Stage3DAssets`

```text
interface Stage3DAssets
```

Woher der Renderer Dateien und Bilder bekommt; jede Plattform liefert eine eigene Fassung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] bytes(String path)` | Liest ein Asset. | `path`: Asset-Pfad relativ zum Projekt | Inhalt | `IOException`: wenn es fehlt oder nicht lesbar ist |
| `boolean changed()` | Ob sich eine seit dem letzten `true` angefragte Datei geaendert hat, neu entstanden oder verschwunden ist. Danach wird neu mitgezaehlt. Quellen ohne veraenderliche Dateien melden nie etwas. | – | `true`, wenn neu geladen werden soll | – |
| `Stage3DAssets.Image decode(byte[] encoded, String name)` | Dekodiert ein PNG- oder JPEG-Bild. | `encoded`: kodierte Bytes<br>`name`: Name fuer Fehlermeldungen | Bild | `IllegalStateException`: wenn es nicht dekodierbar ist |
| `Stage3DAssets.Image image(String path)` | Liest und dekodiert ein Bild. | `path`: Asset-Pfad | Bild | `IOException`: wenn es fehlt oder nicht lesbar ist |

## `Stage3DAssets.Image`

```text
static final record Stage3DAssets.Image
```

Dekodiertes Bild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Hoehe |
| `rgba` | `byte[]` | RGBA ohne Vormultiplikation, erste Zeile oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Image(int width, int height, byte[] rgba)` | – | `width`<br>`height`<br>`rgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba()` | – | – | – | – |

## `Stage3DBuiltins`

```text
final class Stage3DBuiltins
```

Eingebaute Grundkoerper und Raeume (`scene3d courtyard`); Laufzeit und Linter teilen die Namen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SHAPES` | `List<String>` | – | Grundkoerper, die ohne `object3d` platziert werden koennen. |
| `ROOMS` | `Set<String>` | – | Eingebaute Raeume. |
| `FIGURE` | `String` | `"@figure"` | Vorlage der eingebauten Figur; der Renderer erzeugt sie mit den Animationen `idle` und `walk`. |
| `ASSET_FOLDERS` | `List<String>` | – | Ordner, unter denen 3D-Modelle und -Texturen relativ zum Projekt gesucht werden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isMeshPath(String name)` | Ob ein Name ein Modellpfad ist. | `name`: Name aus `spawn3d`/`scene3d` | `true` bei Pfad oder Modell-Endung | – |
| `static Object3D shape(String name)` | Vorlage eines Grundkoerpers. | `name`: einer aus `SHAPES` | Vorlage | – |
| `static Object3D mesh(String path)` | Vorlage fuer ein Modell ohne `object3d`. | `path`: Asset-Pfad | Vorlage | – |
| `static Object3D figure()` | Vorlage der eingebauten Figur: 0,6 x 1,8 x 0,4 m, Fuesse im Ursprung, Blick nach -Z, laeuft `idle`. | – | Vorlage `FIGURE` | – |
| `static void define(Stage3D stage)` | Registriert die Vorlagen der Grundkoerper und eingebauten Raeume. | `stage`: Buehne | – | – |
| `static void build(Stage3D stage, String room)` | Baut einen eingebauten Raum in die geleerte Buehne. Der Boden traegt den Raumnamen als id. | `stage`: Buehne<br>`room`: einer aus `ROOMS` | – | – |

## `Stage3DInput`

```text
final record Stage3DInput
```

Eingaben eines Bildes, geraeteunabhaengig. Tastatur, Gamepad, Maus und Finger werden von der Plattform hierauf abgebildet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `forward` | `float` | Laufachse -1..1, positiv vorwaerts |
| `right` | `float` | Laufachse -1..1, positiv rechts |
| `up` | `float` | Flughoehe -1..1, nur Debug-Flugkamera |
| `lookYaw` | `float` | Blickdrehung dieses Bildes in Grad, positiv nach links |
| `lookPitch` | `float` | Blickneigung dieses Bildes in Grad, positiv nach oben |
| `interact` | `boolean` | Interagieren gedrueckt (Flanke) |
| `pointers` | `List<Stage3DInput.Pointer>` | Zeigerereignisse dieses Bildes (Maus zaehlt als Zeiger 0) |
| `viewWidth` | `float` | Breite der Flaeche, auf die sich die Zeiger beziehen |
| `viewHeight` | `float` | Hoehe dieser Flaeche |
| `sprint` | `boolean` | Sprinten gehalten |
| `jump` | `boolean` | Springen gedrueckt (Flanke) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `Stage3DInput` | – | Keine Eingabe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DInput(float forward, float right, float up, float lookYaw, float lookPitch, boolean interact, List<Stage3DInput.Pointer> pointers, float viewWidth, float viewHeight)` | Eingabe ohne Sprinten und Springen. | `forward`: vorwaerts<br>`right`: rechts<br>`up`: Flughoehe<br>`lookYaw`: Blickdrehung<br>`lookPitch`: Blickneigung<br>`interact`: Interagieren<br>`pointers`: Zeiger<br>`viewWidth`: Breite<br>`viewHeight`: Hoehe | – |
| `Stage3DInput(float forward, float right, float up, float lookYaw, float lookPitch, boolean interact, List<Stage3DInput.Pointer> pointers, float viewWidth, float viewHeight, boolean sprint, boolean jump)` | Kopiert die Zeiger. | `forward`<br>`right`<br>`up`<br>`lookYaw`<br>`lookPitch`<br>`interact`<br>`pointers`<br>`viewWidth`<br>`viewHeight`<br>`sprint`<br>`jump` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Stage3DInput move(float forward, float right)` | Nur Laufachsen, z. B. fuer Tests. | `forward`: vorwaerts<br>`right`: rechts | Eingabe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float forward()` | – | – | – | – |
| `float right()` | – | – | – | – |
| `float up()` | – | – | – | – |
| `float lookYaw()` | – | – | – | – |
| `float lookPitch()` | – | – | – | – |
| `boolean interact()` | – | – | – | – |
| `List<Stage3DInput.Pointer> pointers()` | – | – | – | – |
| `float viewWidth()` | – | – | – | – |
| `float viewHeight()` | – | – | – | – |
| `boolean sprint()` | – | – | – | – |
| `boolean jump()` | – | – | – | – |

## `Stage3DInput.Phase`

```text
static final enum Stage3DInput.Phase
```

Art eines Zeigerereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOWN` | Aufgesetzt. |
| `MOVE` | Bewegt oder gehalten. |
| `UP` | Abgehoben. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Stage3DInput.Phase[] values()` | – | – | – | – |
| `static Stage3DInput.Phase valueOf(String name)` | – | `name` | – | – |

## `Stage3DInput.Pointer`

```text
static final record Stage3DInput.Pointer
```

Ein Zeigerereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | Finger oder Maus |
| `phase` | `Stage3DInput.Phase` | Art |
| `x` | `float` | Position X, 0 links |
| `y` | `float` | Position Y, 0 oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pointer(long id, Stage3DInput.Phase phase, float x, float y)` | – | `id`<br>`phase`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `Stage3DInput.Phase phase()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |

## `Stage3DMeshes`

```text
interface Stage3DMeshes
```

Dreiecke eines Modells fuer Kollision und Anklicken; die Plattform liest die Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] triangles(String path)` | Dreiecke im Modellraum, Knotenlagen eingerechnet. | `path`: Asset-Pfad | je Dreieck neun Werte; leer, wenn das Modell nicht lesbar ist | – |

## `Stage3DSettings`

```text
final record Stage3DSettings
```

Projektschalter der begehbaren 3D-Welt aus dem `config:`-Block (`world3d.*`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `camera` | `String` | `first` (Ich-Perspektive) oder `third` |
| `mesh` | `boolean` | Kollision genau am Dreiecksnetz statt an Kaesten |
| `physics` | `boolean` | Physik fuer `dynamic`-Objekte |
| `together` | `boolean` | Story und Laufen gleichzeitig statt exklusiv |
| `touch` | `String` | `stick`, `tap` oder `both` |
| `speed` | `float` | Laufgeschwindigkeit in m/s |
| `distance` | `float` | Abstand der Third-Person-Kamera in m |
| `mouseLock` | `boolean` | Maus beim Laufen fangen und Fadenkreuz zeigen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PREFIX` | `String` | `"world3d."` | Praefix der Schluessel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DSettings(String camera, boolean mesh, boolean physics, boolean together, String touch, float speed, float distance, boolean mouseLock)` | – | `camera`<br>`mesh`<br>`physics`<br>`together`<br>`touch`<br>`speed`<br>`distance`<br>`mouseLock` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Stage3DSettings defaults()` | Werte ohne Angaben im Projekt. | – | Ich-Perspektive, Kaesten, keine Physik, exklusiv, Stick und Antippen, 3 m/s, 3,5 m, Maus gefangen | – |
| `static Stage3DSettings from(Map<String, String> config)` | Liest die Schalter; andere Schluessel werden uebergangen. | `config`: `config:`-Eintraege des Projekts | Schalter | `IllegalArgumentException`: bei unbekanntem `world3d.`-Schluessel oder ungueltigem Wert |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String camera()` | – | – | – | – |
| `boolean mesh()` | – | – | – | – |
| `boolean physics()` | – | – | – | – |
| `boolean together()` | – | – | – | – |
| `String touch()` | – | – | – | – |
| `float speed()` | – | – | – | – |
| `float distance()` | – | – | – | – |
| `boolean mouseLock()` | – | – | – | – |

## `Stage3DSimulation`

```text
final class Stage3DSimulation
```

Macht die `Stage3D` begehbar: Figur, beide Kameras, Kollision, Physik, Ausloesezonen, Anklicken, Hinlaufen, Touch und Debug-Flugkamera. Rechnet in festen Zeitschritten und ist damit deterministisch.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STEP` | `float` | `0.016666668` | Fester Zeitschritt in Sekunden. |
| `PLAYER` | `String` | `"player"` | id der Spielfigur. |
| `FIGURE` | `String` | `"@figure"` | Vorlage der eingebauten Figur, die der Renderer erzeugt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DSimulation(Stage3D stage)` | Simulation fuer eine Buehne. | `stage`: Buehne | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configure(Stage3DSettings value)` | Projektschalter. | `value`: Schalter | – | – |
| `Stage3DSettings settings()` | Projektschalter. | – | Schalter | – |
| `void setMeshes(Stage3DMeshes source)` | Quelle der Modelldreiecke; ohne sie zaehlt die Kastengroesse der Vorlage. | `source`: Quelle | – | – |
| `void setSpeed(float value)` | Laufgeschwindigkeit aus `wasd3d_init speed`; 0 nimmt die Projekteinstellung. | `value`: m/s | – | – |
| `boolean exploring()` | Ob die Steuerung an die Buehne uebergeben ist. | – | `true` waehrend des Erkundens | – |
| `String cameraMode()` | Wirksamer Kameramodus. | – | `first` oder `third` | – |
| `void explore(String mode)` | Beginnt das Erkunden; die Blickrichtung kommt von der aktuellen Kamera. | `mode`: `first`, `third` oder leer: die zuletzt gewaehlte, sonst die Projekteinstellung | – | – |
| `void toggleCamera()` | Wechselt beim Erkunden zwischen Ich- und Third-Person. | – | – | – |
| `void stop()` | Beendet das Erkunden; Figur und Kamera bleiben stehen. | – | – | – |
| `void zone(Stage3DSnapshot.Zone zone)` | Setzt oder ersetzt eine Ausloesezone. | `zone`: Zone | – | – |
| `boolean removeZone(String id)` | Entfernt eine Zone. | `id`: Name | `true`, wenn es sie gab | – |
| `List<Stage3DSnapshot.Zone> zones()` | Zonen in Anlegereihenfolge. | – | Kopie | – |
| `void roomChanged(String modelId)` | Neuer Raum: Zonen, Koerper und Wege verfallen; das Erkunden laeuft weiter. | `modelId`: id des Modells, das den ganzen Raum bildet, oder leer | – | – |
| `void releasePointers()` | Vergisst aufliegende Zeiger, etwa solange ein Menue offen ist. | – | – | – |
| `void reset()` | Alles auf Anfang (neues Spiel). | – | – | – |
| `String update(float seconds, boolean walking, Stage3DInput input)` | Ein Bild: Eingaben sofort, Bewegung und Physik in festen Schritten. | `seconds`: vergangene Zeit<br>`walking`: ob die Figur gerade gesteuert werden darf<br>`input`: Eingaben | Sprungziel aus Klick oder Zone, sonst `null` | – |
| `void setExtraClickable(Set<String> ids)` | Ids, die auch ohne `onclick`-Label anklickbar sind. | `ids`: Instanz-Ids | – | – |
| `List<String> takeClicked()` | Seit dem letzten Aufruf angeklickte oder benutzte Instanzen. | – | Ids | – |
| `List<String> takeEnteredZones()` | Seit dem letzten Aufruf betretene Zonen. | – | Zonen-Ids | – |
| `void walkTo(float x, float z)` | Laeuft um Hindernisse zum Punkt (auch durch Antippen ausgeloest). | `x`: Ziel X<br>`z`: Ziel Z | – | – |
| `String target()` | Anklickbares Objekt, das `E` jetzt ausloesen wuerde. | – | id oder leer (auch ausserhalb des Erkundens) | – |
| `float[] stick()` | Virtueller Stick zum Zeichnen. | – | Start x, y und Knauf x, y oder leer | – |
| `boolean debug()` | Ob die Debug-Ansicht mit Flugkamera laeuft. | – | `true` im Debug | – |
| `void setDebug(boolean value)` | Schaltet Debug-Ansicht: Kollisionskaesten und freie Flugkamera. Die Flugkamera wird nie gespeichert. | `value`: an oder aus | – | – |
| `String debugText()` | Koordinaten fuer die Debug-Anzeige. | – | Kamera und Figur | – |
| `String vjavaLine()` | Aktuelle Lage als kopierbare vJava-Zeilen: in der Flugkamera die Kamera, sonst die Figur. | – | vJava | – |
| `Stage3DSnapshot capture(Stage3DSnapshot base)` | Ergaenzt den Buehnenstand um das Begehen; die Debug-Flugkamera wird durch die Spielkamera ersetzt. | `base`: Stand der Buehne | vollstaendiger Stand | – |
| `void restore(Stage3DSnapshot.World world)` | Stellt den Begeh-Stand wieder her. | `world`: Stand oder `null` (alter Spielstand) | – | – |

## `Stage3DSnapshot`

```text
final record Stage3DSnapshot
```

Speicherbarer Stand der Buehne fuer Spielstand und Rollback; Vorlagen gehoeren zum Projekt und fehlen hier.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodes` | `List<Stage3DSnapshot.Node>` | platzierte Objekte |
| `lights` | `List<Stage3D.PointLight>` | Punktlichter |
| `camera` | `Stage3DSnapshot.Camera` | Kamera |
| `sun` | `Stage3D.Sun` | Sonne |
| `ambientHex` | `String` | Umgebungslicht |
| `skyHex` | `String` | Himmelsfarbe |
| `skyTexture` | `String` | Himmelsbild oder leer |
| `fogHex` | `String` | Nebelfarbe |
| `fogDensity` | `float` | Nebeldichte |
| `bloom` | `boolean` | Bloom |
| `active` | `boolean` | Buehne sichtbar |
| `transitions` | `List<Stage3DSnapshot.Transition>` | laufende Uebergaenge |
| `world` | `Stage3DSnapshot.World` | Stand des Begehens, `null` in Staenden ohne |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DSnapshot(List<Stage3DSnapshot.Node> nodes, List<Stage3D.PointLight> lights, Stage3DSnapshot.Camera camera, Stage3D.Sun sun, String ambientHex, String skyHex, String skyTexture, String fogHex, float fogDensity, boolean bloom, boolean active, List<Stage3DSnapshot.Transition> transitions, Stage3DSnapshot.World world)` | Kopiert die Listen; fehlende (beschaedigter Stand) werden leer. | `nodes`<br>`lights`<br>`camera`<br>`sun`<br>`ambientHex`<br>`skyHex`<br>`skyTexture`<br>`fogHex`<br>`fogDensity`<br>`bloom`<br>`active`<br>`transitions`<br>`world` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Stage3DSnapshot with(Stage3DSnapshot.Camera view, Stage3DSnapshot.World state)` | Kopie mit anderem Kamerastand und Begeh-Stand. | `view`: Kamera<br>`state`: Stand des Begehens | neuer Stand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Stage3DSnapshot.Node> nodes()` | – | – | – | – |
| `List<Stage3D.PointLight> lights()` | – | – | – | – |
| `Stage3DSnapshot.Camera camera()` | – | – | – | – |
| `Stage3D.Sun sun()` | – | – | – | – |
| `String ambientHex()` | – | – | – | – |
| `String skyHex()` | – | – | – | – |
| `String skyTexture()` | – | – | – | – |
| `String fogHex()` | – | – | – | – |
| `float fogDensity()` | – | – | – | – |
| `boolean bloom()` | – | – | – | – |
| `boolean active()` | – | – | – | – |
| `List<Stage3DSnapshot.Transition> transitions()` | – | – | – | – |
| `Stage3DSnapshot.World world()` | – | – | – | – |

## `Stage3DSnapshot.Body`

```text
static final record Stage3DSnapshot.Body
```

Ein Physikkoerper in Bewegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Objekt-id |
| `vx` | `float` | Geschwindigkeit X |
| `vy` | `float` | Y |
| `vz` | `float` | Z |
| `x` | `float` | Lage nach dem letzten Schritt, X |
| `y` | `float` | Y |
| `z` | `float` | Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Body(String id, float vx, float vy, float vz, float x, float y, float z)` | – | `id`<br>`vx`<br>`vy`<br>`vz`<br>`x`<br>`y`<br>`z` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float vx()` | – | – | – | – |
| `float vy()` | – | – | – | – |
| `float vz()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |

## `Stage3DSnapshot.Camera`

```text
static final record Stage3DSnapshot.Camera
```

Kamerastand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `z` | `float` | Position Z |
| `yaw` | `float` | Gierwinkel |
| `pitch` | `float` | Nickwinkel |
| `fov` | `float` | Oeffnungswinkel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera(float x, float y, float z, float yaw, float pitch, float fov)` | – | `x`<br>`y`<br>`z`<br>`yaw`<br>`pitch`<br>`fov` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float yaw()` | – | – | – | – |
| `float pitch()` | – | – | – | – |
| `float fov()` | – | – | – | – |

## `Stage3DSnapshot.Node`

```text
static final record Stage3DSnapshot.Node
```

Ein platziertes Objekt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Name |
| `object` | `String` | Vorlagenname |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `z` | `float` | Position Z |
| `rx` | `float` | Drehung X |
| `ry` | `float` | Drehung Y |
| `rz` | `float` | Drehung Z |
| `scale` | `float` | Skalierung |
| `visible` | `boolean` | sichtbar |
| `colorHex` | `String` | Farbton oder leer |
| `animation` | `String` | Animation oder leer |
| `animationSeconds` | `float` | Zeit darin |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String id, String object, float x, float y, float z, float rx, float ry, float rz, float scale, boolean visible, String colorHex, String animation, float animationSeconds)` | – | `id`<br>`object`<br>`x`<br>`y`<br>`z`<br>`rx`<br>`ry`<br>`rz`<br>`scale`<br>`visible`<br>`colorHex`<br>`animation`<br>`animationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String object()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float rx()` | – | – | – | – |
| `float ry()` | – | – | – | – |
| `float rz()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `String animation()` | – | – | – | – |
| `float animationSeconds()` | – | – | – | – |

## `Stage3DSnapshot.Transition`

```text
static final record Stage3DSnapshot.Transition
```

Ein laufender Uebergang.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Objekt-id, leer fuer die Kamera |
| `property` | `String` | Eigenschaft |
| `from` | `List<Float>` | Ausgangswerte |
| `to` | `List<Float>` | Zielwerte |
| `duration` | `float` | Dauer in Sekunden |
| `elapsed` | `float` | vergangene Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(String target, String property, List<Float> from, List<Float> to, float duration, float elapsed)` | Kopiert die Werte. | `target`<br>`property`<br>`from`<br>`to`<br>`duration`<br>`elapsed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `String property()` | – | – | – | – |
| `List<Float> from()` | – | – | – | – |
| `List<Float> to()` | – | – | – | – |
| `float duration()` | – | – | – | – |
| `float elapsed()` | – | – | – | – |

## `Stage3DSnapshot.World`

```text
static final record Stage3DSnapshot.World
```

Stand des Begehens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exploring` | `boolean` | Steuerung aktiv |
| `camera` | `String` | `first`, `third` oder leer (Projekteinstellung) |
| `yaw` | `float` | Blick: Gierwinkel |
| `pitch` | `float` | Blick: Nickwinkel |
| `verticalSpeed` | `float` | Fallgeschwindigkeit der Figur |
| `accumulator` | `double` | noch nicht gerechnete Zeit |
| `zones` | `List<Stage3DSnapshot.Zone>` | Ausloesezonen |
| `inside` | `List<String>` | Zonen, in denen die Figur steht (loesen nicht erneut aus) |
| `path` | `List<Float>` | Wegpunkte beim Hinlaufen, abwechselnd x und z |
| `stuck` | `int` | Schritte ohne Fortschritt beim Hinlaufen |
| `home` | `List<Float>` | Startpunkt der Figur (x, y, z) oder leer |
| `bodies` | `List<Stage3DSnapshot.Body>` | Physikkoerper |
| `room` | `String` | id des Raummodells oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `World(boolean exploring, String camera, float yaw, float pitch, float verticalSpeed, double accumulator, List<Stage3DSnapshot.Zone> zones, List<String> inside, List<Float> path, int stuck, List<Float> home, List<Stage3DSnapshot.Body> bodies, String room)` | Kopiert die Listen; fehlende werden leer. | `exploring`<br>`camera`<br>`yaw`<br>`pitch`<br>`verticalSpeed`<br>`accumulator`<br>`zones`<br>`inside`<br>`path`<br>`stuck`<br>`home`<br>`bodies`<br>`room` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean exploring()` | – | – | – | – |
| `String camera()` | – | – | – | – |
| `float yaw()` | – | – | – | – |
| `float pitch()` | – | – | – | – |
| `float verticalSpeed()` | – | – | – | – |
| `double accumulator()` | – | – | – | – |
| `List<Stage3DSnapshot.Zone> zones()` | – | – | – | – |
| `List<String> inside()` | – | – | – | – |
| `List<Float> path()` | – | – | – | – |
| `int stuck()` | – | – | – | – |
| `List<Float> home()` | – | – | – | – |
| `List<Stage3DSnapshot.Body> bodies()` | – | – | – | – |
| `String room()` | – | – | – | – |

## `Stage3DSnapshot.Zone`

```text
static final record Stage3DSnapshot.Zone
```

Eine Ausloesezone (`zone3d`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Name |
| `x` | `float` | Mitte der Grundflaeche X |
| `y` | `float` | Unterkante |
| `z` | `float` | Mitte Z |
| `width` | `float` | Breite (X) |
| `height` | `float` | Hoehe |
| `depth` | `float` | Tiefe (Z) |
| `label` | `String` | Sprungziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zone(String id, float x, float y, float z, float width, float height, float depth, String label)` | – | `id`<br>`x`<br>`y`<br>`z`<br>`width`<br>`height`<br>`depth`<br>`label` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float depth()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `Stage3DViews`

```text
final class Stage3DViews
```

Lesende Sicht auf ein platziertes Objekt fuer Skriptausdruecke (`s1.y`, `s1.position.y`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Stage3DViews.Node of(Stage3D.Instance instance)` | Sicht auf ein Objekt. | `instance`: Objekt | unveraenderliche Sicht | – |

## `Stage3DViews.Node`

```text
static final record Stage3DViews.Node
```

Stand eines Objekts zum Lesezeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position X |
| `y` | `double` | Position Y |
| `z` | `double` | Position Z |
| `position` | `Stage3DViews.Vec` | Position |
| `rotation` | `Stage3DViews.Vec` | Drehung in Grad |
| `scale` | `double` | Skalierung |
| `visible` | `boolean` | Sichtbarkeit |
| `color` | `String` | Farbton oder leer |
| `animation` | `String` | laufende Animation oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(double x, double y, double z, Stage3DViews.Vec position, Stage3DViews.Vec rotation, double scale, boolean visible, String color, String animation)` | – | `x`<br>`y`<br>`z`<br>`position`<br>`rotation`<br>`scale`<br>`visible`<br>`color`<br>`animation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `Stage3DViews.Vec position()` | – | – | – | – |
| `Stage3DViews.Vec rotation()` | – | – | – | – |
| `double scale()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `String color()` | – | – | – | – |
| `String animation()` | – | – | – | – |

## `Stage3DViews.Vec`

```text
static final record Stage3DViews.Vec
```

Drei Komponenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X |
| `y` | `double` | Y |
| `z` | `double` | Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vec(double x, double y, double z)` | – | `x`<br>`y`<br>`z` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
