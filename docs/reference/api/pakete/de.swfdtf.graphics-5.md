# `de.swfdtf.graphics`: FootprintTrail bis GlUiDrawBackend

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `FootprintTrail`

```text
final class FootprintTrail
```

Fußspuren in Schnee oder Schlamm: Eindruck in die Bodenhöhe plus daraus abgeleitete Normal-Decals, gespeist von Fuß-Kontaktpunkten, in einem Ringpuffer fester Größe (`#1733`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootprintTrail(int capacity, double length, double width, double depth, double lifetime)` | Erzeugt den Ringpuffer. | `capacity`: maximale Zahl gleichzeitiger Spuren<br>`length`: Abdrucklänge<br>`width`: Abdruckbreite<br>`depth`: Eindrucktiefe<br>`lifetime`: Lebensdauer in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onFootContact(Vec3 contact, double heading)` | Setzt eine Spur an einem Fuß-Kontaktpunkt; bei vollem Puffer ersetzt sie die älteste. | `contact`: Kontaktpunkt<br>`heading`: Laufrichtung in Radiant (0 = +X) | – | – |
| `void update(double dt, double snowfallPerSecond)` | Schreibt Zeit und Schneefall fort. | `dt`: Zeitschritt<br>`snowfallPerSecond`: neu gefallene Schneehöhe je Sekunde (0 bei Schlamm) | – | – |
| `int size()` | `{@return Zahl belegter Pufferplätze, nie größer als capacity()}` | – | – | – |
| `int capacity()` | `{@return Puffergröße}` | – | – | – |
| `double alphaOf(int age)` | Deckkraft einer Spur. | `age`: 0 = neueste | 0..1 | – |
| `double heightOffset(double x, double z)` | Höhenversatz des Bodens (0 oder negativ). | `x`: Weltposition x<br>`z`: Weltposition z | Versatz | – |
| `float[] bakeNormals(double originX, double originZ, double size, int resolution)` | Backt das Normal-Decal eines Bodenausschnitts (RGB je Texel, Y oben, Bereich -1..1). | `originX`: linke Kante<br>`originZ`: vordere Kante<br>`size`: Kantenlänge<br>`resolution`: Texel je Kante | `resolution*resolution*3` Werte | – |

## `FootRollPlanter`

```text
final class FootRollPlanter
```

Fersen-, Ballen- und Zehen-Bodenanpassung für Schrägen und Treppenkanten (`#4930`). Tastet die Bodenfunktion unter Ferse, Mittelfuß und Zehen ab. Auf stetigen Schrägen wird die Fußneigung direkt an die Geländeneigung angepasst; an steilen Treppenkanten wird der Fuß ohne Durchdringung und ohne Schweben über dem tragenden Stufenabschnitt ausgerichtet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootRollPlanter()` | Erzeugt einen Planter mit Standard-Fußmaßen (Ferse `-0.08 m`, Zehe `+0.16 m`, max. 35°). | – | – |
| `FootRollPlanter(float heelOffset, float toeOffset, float maxPitchRad)` | Erzeugt einen Planter mit konfigurierbaren Sohlenmaßen. | `heelOffset`: Abstand vom Anker zur Ferse (&gt; 0)<br>`toeOffset`: Abstand vom Anker zur Zehe (&gt; 0)<br>`maxPitchRad`: maximaler Neigungswinkel in Radiant (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FootRollPlanter.Placement solve(float anchorX, float anchorZ, float forwardX, float forwardZ, FootRollPlanter.HeightQuery ground)` | Berechnet die durchdringungsfreie Fußlage auf Schrägen oder Treppenkanten. | `anchorX`: Fußanker X<br>`anchorZ`: Fußanker Z<br>`forwardX`: normierte Blick-/Fußrichtung X<br>`forwardZ`: normierte Blick-/Fußrichtung Z<br>`ground`: Höhenabfrage | berechnete Fußlage mit Kontaktkennzahlen | – |

## `FootRollPlanter.HeightQuery`

```text
static interface FootRollPlanter.HeightQuery
```

Höhenabfrage für den Boden bzw. Treppenstufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float heightAt(float x, float z)` | Liefert die Bodenhöhe am Punkt `(x, z)` in Metern. | `x`: Welt-X<br>`z`: Welt-Z | Bodenhöhe Y | – |

## `FootRollPlanter.Placement`

```text
static final record FootRollPlanter.Placement
```

Ergebnis der Fußausrichtung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `soleCenterY` | `float` | Höhe des Fußankers über der Basis |
| `pitchRad` | `float` | Nickwinkel in Radiant (positiv = Zehe höher als Ferse) |
| `heelHeightY` | `float` | berechnete Fersenhöhe Y |
| `toeHeightY` | `float` | berechnete Zehenhöhe Y |
| `maxPenetration` | `float` | maximale Durchdringung über alle Sohlen-Abtastpunkte (&ge; 0) |
| `minContactGap` | `float` | kleinster vertikaler Abstand zum Boden (&ge; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(float soleCenterY, float pitchRad, float heelHeightY, float toeHeightY, float maxPenetration, float minContactGap)` | – | `soleCenterY`<br>`pitchRad`<br>`heelHeightY`<br>`toeHeightY`<br>`maxPenetration`<br>`minContactGap` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float soleCenterY()` | – | – | – | – |
| `float pitchRad()` | – | – | – | – |
| `float heelHeightY()` | – | – | – | – |
| `float toeHeightY()` | – | – | – | – |
| `float maxPenetration()` | – | – | – | – |
| `float minContactGap()` | – | – | – | – |

## `FootstepEventDetector`

```text
final class FootstepEventDetector
```

Erkennt Fußtritt-Ereignisse genau dann, wenn ein Fußknochen die Bodenschwelle von oben nach unten unterschreitet (`#1184`). Pro Fuß wird der Zeitpunkt des Unterschreitens zwischen zwei Abtastwerten linear interpoliert; auch die Weltkoordinate des Fußes wird an diesem Zeitpunkt interpoliert. Jeder Gehzyklus mit genau einem Abwärtsdurchgang eines Fußes erzeugt damit genau ein Ereignis je Fuß.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootstepEventDetector(double threshold)` | Erzeugt einen Detektor mit fester Bodenschwelle. | `threshold`: Bodenschwelle der Fußhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sample(double time, double leftHeight, double leftX, double rightHeight, double rightX, List<FootstepEventDetector.FootstepEvent> out)` | Verarbeitet einen Abtastwert beider Füße und hängt entstandene Ereignisse an `out` an. | `time`: Zeitpunkt des Abtastwerts, streng monoton steigend<br>`leftHeight`: Höhe des linken Fußknochens<br>`leftX`: Weltkoordinate X des linken Fußes<br>`rightHeight`: Höhe des rechten Fußknochens<br>`rightX`: Weltkoordinate X des rechten Fußes<br>`out`: Ziel für entstandene Ereignisse | – | – |

## `FootstepEventDetector.Foot`

```text
static final enum FootstepEventDetector.Foot
```

Fuß, der das Ereignis erzeugt hat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Linker Fuß. |
| `RIGHT` | Rechter Fuß. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FootstepEventDetector.Foot[] values()` | – | – | – | – |
| `static FootstepEventDetector.Foot valueOf(String name)` | – | `name` | – | – |

## `FootstepEventDetector.FootstepEvent`

```text
static final record FootstepEventDetector.FootstepEvent
```

Ein Fußtritt-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `foot` | `FootstepEventDetector.Foot` | Fuß |
| `time` | `double` | interpolierte Zeit des Bodenkontakts |
| `worldX` | `double` | interpolierte Weltkoordinate X des Fußes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FootstepEvent(FootstepEventDetector.Foot foot, double time, double worldX)` | – | `foot`<br>`time`<br>`worldX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FootstepEventDetector.Foot foot()` | – | – | – | – |
| `double time()` | – | – | – | – |
| `double worldX()` | – | – | – | – |

## `ForceField2D`

```text
final record ForceField2D
```

Räumlich begrenzte Kraftfelder: Förderbänder, Windtunnel, Drag- und Wirbelzonen (`#1094`). Ein Feld wirkt, solange der Bezugspunkt eines Körpers in seinem Rechteck liegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ForceField2D.Kind` | Art des Feldes |
| `minX` | `double` | linke Kante |
| `minY` | `double` | obere Kante |
| `maxX` | `double` | rechte Kante |
| `maxY` | `double` | untere Kante |
| `x` | `double` | Bandgeschwindigkeit bzw. Beschleunigung X; bei Drag der Beiwert je Sekunde; bei Wirbel die Stärke |
| `y` | `double` | Bandgeschwindigkeit bzw. Beschleunigung Y; sonst ungenutzt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ForceField2D(ForceField2D.Kind kind, double minX, double minY, double maxX, double maxY, double x, double y)` | – | `kind`<br>`minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(double px, double py)` | Enthält das Feld den Punkt? | `px`: Punkt X<br>`py`: Punkt Y | `true` innerhalb (Ränder inklusive) | – |
| `static ForceField2D.Effect sample(List<ForceField2D> fields, double px, double py, double vx, double vy)` | Summiert die Wirkung der Felder. | `fields`: Felder<br>`px`: Bezugspunkt X<br>`py`: Bezugspunkt Y<br>`vx`: Eigengeschwindigkeit X<br>`vy`: Eigengeschwindigkeit Y | Gesamtwirkung | – |
| `static void step(PlatformerMotor2D motor, List<ForceField2D> fields, double dt, double moveX, boolean jumpPressed)` | Schritt eines `PlatformerMotor2D` durch die Felder. Bezugspunkt ist die Fußmitte; Bandbewegung wird mit Kollision ausgeführt, ohne die Eigengeschwindigkeit zu verändern. | `motor`: Motor<br>`fields`: Felder<br>`dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe<br>`jumpPressed`: Sprungtaste in diesem Tick | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ForceField2D.Kind kind()` | – | – | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `ForceField2D.Effect`

```text
static final record ForceField2D.Effect
```

Wirkung aller Felder an einem Punkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `carryX` | `double` | mitführende Geschwindigkeit X |
| `carryY` | `double` | mitführende Geschwindigkeit Y |
| `ax` | `double` | Beschleunigung X |
| `ay` | `double` | Beschleunigung Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Effect(double carryX, double carryY, double ax, double ay)` | – | `carryX`<br>`carryY`<br>`ax`<br>`ay` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double carryX()` | – | – | – | – |
| `double carryY()` | – | – | – | – |
| `double ax()` | – | – | – | – |
| `double ay()` | – | – | – | – |

## `ForceField2D.Kind`

```text
static final enum ForceField2D.Kind
```

Art eines Feldes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONVEYOR` | Trägt den Körper mit fester Geschwindigkeit mit. |
| `ACCELERATION` | Konstante Beschleunigung (Wind). |
| `DRAG` | Bremst proportional zur Geschwindigkeit. |
| `VORTEX` | Tangentiale Beschleunigung um die Feldmitte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ForceField2D.Kind[] values()` | – | – | – | – |
| `static ForceField2D.Kind valueOf(String name)` | – | `name` | – | – |

## `FormationMovement2D`

```text
final class FormationMovement2D
```

Formationsbewegung mehrerer Begleiter um einen Anführer (`#1097`). Slots liegen im Bezugssystem des Anführers (`back`: hinter ihm, `side`: rechts von ihm bei Bildschirmkoordinaten). Die Formation dreht sich starr mit dem Bewegungsvektor; Abstände zwischen den Slots bleiben damit erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormationMovement2D(List<FormationMovement2D.Slot> slots, double initialHeading)` | Erzeugt eine Formation. | `slots`: Slots<br>`initialHeading`: Ausrichtung in rad, solange der Anführer steht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<FormationMovement2D.Slot> wedge(int count, double spacing)` | Keil hinter dem Anführer, abwechselnd links und rechts. | `count`: Begleiter<br>`spacing`: Reihen- und Seitenabstand | Slots | – |
| `static List<FormationMovement2D.Slot> circle(int count, double radius)` | Gleichmäßiger Kreis um den Anführer. | `count`: Begleiter<br>`radius`: Radius | Slots | – |
| `static List<FormationMovement2D.Slot> escort(int count, double spacing)` | Eskorte in Zweierreihen neben und hinter dem Anführer. | `count`: Begleiter<br>`spacing`: Abstand | Slots | – |
| `List<FormationMovement2D.Pose> update(double leaderX, double leaderY, double leaderVx, double leaderVy)` | Berechnet die Posen der Begleiter. | `leaderX`: Anführer X<br>`leaderY`: Anführer Y<br>`leaderVx`: Geschwindigkeit X<br>`leaderVy`: Geschwindigkeit Y | Posen in Slot-Reihenfolge | – |

## `FormationMovement2D.Pose`

```text
static final record FormationMovement2D.Pose
```

Zustand eines Begleiters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position X |
| `y` | `double` | Position Y |
| `heading` | `double` | Ausrichtung in rad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double x, double y, double heading)` | – | `x`<br>`y`<br>`heading` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double heading()` | – | – | – | – |

## `FormationMovement2D.Slot`

```text
static final record FormationMovement2D.Slot
```

Anker-Slot relativ zum Anführer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `back` | `double` | Abstand nach hinten |
| `side` | `double` | seitlicher Versatz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slot(double back, double side)` | – | `back`<br>`side` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double back()` | – | – | – | – |
| `double side()` | – | – | – | – |

## `FractureMeshSplitter`

```text
final class FractureMeshSplitter
```

Zerlegt ein Sprite entlang eines Voronoi-Musters in einzelne Scherben-Meshes mit exakten UVs und Masseneigenschaften für die Physik (`#1550`). Jede Zelle entsteht, indem das Sprite-Rechteck nacheinander an den Mittelsenkrechten zu allen anderen Keimen beschnitten wird (Halbebenen-Clipping in `double`). Die Zellen sind konvex, überdecken das Sprite lückenlos und werden als Fächer trianguliert. Lokale Koordinaten sind das Sprite-Rechteck `[0, w] × [0, h]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] randomSites(double width, double height, int count, long seed)` | Erzeugt gleichverteilte, reproduzierbare Keime. | `width`: Sprite-Breite<br>`height`: Sprite-Höhe<br>`count`: Anzahl<br>`seed`: Startwert | Keime `x,y,…` | – |
| `static List<FractureMeshSplitter.Shard> split(double width, double height, double[] sites, double[] uvRect)` | Zerlegt das Sprite; doppelte Keime zählen nur einmal. | `width`: Sprite-Breite (`> 0`)<br>`height`: Sprite-Höhe (`> 0`)<br>`sites`: Keime `x,y,…` (mindestens einer, innerhalb oder auf dem Rand des Sprites)<br>`uvRect`: UV-Ausschnitt `u0,v0,u1,v1` des Sprites im Atlas | Scherben | `IllegalArgumentException`: bei ungültigen Maßen oder Keimen außerhalb des Sprites |

## `FractureMeshSplitter.Shard`

```text
static final record FractureMeshSplitter.Shard
```

Eine Scherbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `double[]` | Eckpunkte `x,y` relativ zum Schwerpunkt |
| `uvs` | `double[]` | Texturkoordinaten `u,v` je Eckpunkt |
| `triangles` | `int[]` | Indizes, je drei pro Dreieck |
| `centroidX` | `double` | Schwerpunkt X im Sprite |
| `centroidY` | `double` | Schwerpunkt Y im Sprite |
| `area` | `double` | Fläche (bei Dichte 1 zugleich die Masse) |
| `inertia` | `double` | polares Flächenträgheitsmoment um den Schwerpunkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shard(double[] positions, double[] uvs, int[] triangles, double centroidX, double centroidY, double area, double inertia)` | – | `positions`<br>`uvs`<br>`triangles`<br>`centroidX`<br>`centroidY`<br>`area`<br>`inertia` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] positions()` | – | – | – | – |
| `double[] uvs()` | – | – | – | – |
| `int[] triangles()` | – | – | – | – |
| `double centroidX()` | – | – | – | – |
| `double centroidY()` | – | – | – | – |
| `double area()` | – | – | – | – |
| `double inertia()` | – | – | – | – |

## `Framebuffer`

```text
final class Framebuffer
```

Offscreen OpenGL framebuffer object (FBO) backed by an `RGBA8` color texture attachment configured with `GL_LINEAR` filtering for aspect-preserving logical canvas rendering.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Framebuffer()` | Creates an uninitialized `Framebuffer` configured for `1920x1080`. | – | – |
| `Framebuffer(int width, int height)` | Creates an uninitialized `Framebuffer` with the specified dimensions. Call `init()` on an active OpenGL context before binding or reading pixels. | `width`: framebuffer width in pixels (`> 0`)<br>`height`: framebuffer height in pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init()` | Allocates the OpenGL `RGBA8` color texture and FBO attachment, verifying completeness. If already initialized, disposes the previous FBO before re-allocating. | – | – | `IllegalStateException`: if the FBO fails OpenGL completeness checks |
| `void resize(int width, int height)` | Resizes the color attachment texture to `width x height`, allocating GPU objects if `init()` has not yet been called. | `width`: new width in pixels (`> 0`)<br>`height`: new height in pixels (`> 0`) | – | – |
| `void bind()` | Binds this framebuffer as the active render target and updates `glViewport` to its dimensions. | – | – | `IllegalStateException`: if the framebuffer has not been initialized |
| `void unbind()` | Binds the default window framebuffer (`0`). | – | – | – |
| `byte[] readPixelsRgba()` | Reads back the FBO color contents as tightly packed RGBA8 bytes in top-to-bottom row order (`row 0` is the top edge of the logical scene, `4 * width * height` bytes total). | – | top-to-bottom RGBA8 pixel byte array | `IllegalStateException`: if the framebuffer has not been initialized |
| `int getTextureId()` | Returns the OpenGL color texture ID. | – | OpenGL texture ID attached to color attachment 0, or `0` if uninitialized | – |
| `int getFboId()` | Returns the native OpenGL framebuffer object ID. | – | native OpenGL framebuffer object ID, or `0` if uninitialized | – |
| `int getWidth()` | Returns the framebuffer width in pixels. | – | framebuffer width in pixels | – |
| `int getHeight()` | Returns the framebuffer height in pixels. | – | framebuffer height in pixels | – |
| `boolean isInitialized()` | Returns whether the FBO and texture attachment are initialized. | – | `true` if the FBO and texture attachment are currently allocated | – |
| `void dispose()` | Releases the OpenGL framebuffer object and color texture attachment. Safe to invoke multiple times. | – | – | – |
| `void restoreAfterContextLoss()` | Stellt das FBO nach einem Kontextverlust im aktuellen Kontext neu her (`#5560`). Die alten Namen werden verworfen, nicht gelöscht (sie gehörten dem zerstörten Kontext). | – | – | – |
| `void forgetContextResources()` | Verwirft die GL-Namen ohne GL-Aufrufe (`#5560`). | – | – | – |

## `FramebufferProbe`

```text
final class FramebufferProbe
```

Analysen auf top-down RGBA8-Puffern eines Framebuffers: Luminanz-Histogramm, RGB-Parade und Pipetten-Abtastung (`#1381`, `#1399`). Die Luminanz nutzt ganzzahlige Gewichte `54 / 183 / 19`, die sich exakt zu `256` summieren. Ein vollweißer Pixel ergibt daher exakt den Wert `255`, also Luminanz `1.0` im rechten Randbereich des Histogramms.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BINS` | `int` | `256` | Anzahl der Histogramm-Bins pro Kanal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] lumaHistogram(byte[] rgba)` | Berechnet das Luminanz-Histogramm über alle Pixel. | `rgba`: top-down RGBA8-Bytes, Länge `width * height * 4` | 256 Bins, Index ist die Luminanz `0..255` | – |
| `static int[][] rgbParade(byte[] rgba)` | Berechnet die RGB-Parade: je ein Histogramm für Rot, Grün und Blau. | `rgba`: top-down RGBA8-Bytes | Array `[rot, grün, blau]` mit je 256 Bins | – |
| `static int luma(int r, int g, int b)` | Liefert die Luminanz eines Pixels mit ganzzahligen Gewichten. | `r`: Rotkanal `0..255`<br>`g`: Grünkanal `0..255`<br>`b`: Blaukanal `0..255` | Luminanz `0..255` | – |
| `static int[] sampleRgb(byte[] topDownRgba, int width, int height, float logicalX, float logicalY, float scale)` | Tastet die Farbe an einer logischen Fensterposition ab, z. B. nach einem Mausklick. Die Position liegt im Ursprung oben links, wie GLFW sie liefert. Sie wird mit dem Skalierungsfaktor (Retina) in Framebuffer-Pixel umgerechnet. Der Framebuffer-Puffer ist bereits top-down, eine weitere Spiegelung entfällt. | `topDownRgba`: top-down RGBA8-Bytes des Framebuffers<br>`width`: Framebuffer-Breite in Pixeln<br>`height`: Framebuffer-Höhe in Pixeln<br>`logicalX`: logische X-Koordinate im Fenster<br>`logicalY`: logische Y-Koordinate im Fenster, Ursprung oben<br>`scale`: Framebuffer-Pixel je logischer Einheit, z. B. `2.0` auf Retina | Farbe als `{r, g, b}` | `IllegalArgumentException`: wenn die Position außerhalb des Puffers liegt |
| `static String toHex(int[] rgb)` | Formatiert eine RGB-Farbe als Hex-Wert in Kleinbuchstaben. | `rgb`: Farbe als `{r, g, b}` | z. B. `"#1a2b3c"` | – |

## `FrameGraph2D`

```text
final class FrameGraph2D
```

Deklarativer Render-Graph für 2D-Render-Pässe (`#1422`). Pässe deklarieren, welche Texturen sie lesen und schreiben; die Ausführungsreihenfolge ergibt sich daraus als DAG (Kahn-Sortierung, bei Gleichstand Deklarationsreihenfolge). `compile(Set)` erkennt Zyklen (`FrameGraphCycleException` mit Zykluspfad), entfernt Pässe ohne Beitrag zu einem importierten Ziel oder Seiteneffekt, handelt je transienter Textur das Format aus (Präferenz des Schreibers ∩ Akzeptanz aller Leser ∩ Gerätefähigkeit, bevorzugt ein Format, für das bereits eine freie physische Textur existiert), berechnet Lebensdauern und legt transiente Texturen mit disjunkter Lebensdauer und gleichem Deskriptor auf dieselbe physische FBO-Textur (Aliasing). Zwischen Schreib- und Lesezugriffen werden Barrieren eingeplant. Die Planung ist rein CPU-seitig und headless; `Compiled#execute()` ruft die Pass-Callbacks in Reihenfolge auf, die dann die physischen Texturindizes auf GL-FBOs abbilden. Regeln: Jede transiente Textur hat genau einen schreibenden Pass (SSA-Form); importierte Texturen (z. B. der Backbuffer) haben höchstens einen Schreiber und werden nie aliasiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameGraph2D()` | Erzeugt einen leeren Render-Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameGraph2D aliasAwareFormatNegotiation(boolean enabled)` | Schaltet die aliasing-bewusste Formataushandlung um (Standard: an). Aus = stets das erste passende Format. | `enabled`: `true` für aliasing-bewusste Wahl | dieser Graph | – |
| `FrameGraph2D.ResourceHandle createTexture(String name, int width, int height, GpuTextureFormat... preferred)` | Deklariert eine transiente Textur, deren Speicher der Graph verwaltet. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`preferred`: Formatpräferenzen des Schreibers, absteigend (mindestens eine) | Handle | `IllegalArgumentException`: bei ungültigen Abmessungen oder ohne Format |
| `FrameGraph2D.ResourceHandle importTexture(String name, int width, int height, GpuTextureFormat format)` | Importiert eine extern verwaltete Textur (z. B. Backbuffer); sie wird nie aliasiert. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`format`: festes Format | Handle | – |
| `FrameGraph2D.Pass addPass(String name, FrameGraph2D.PassExecutor executor)` | Deklariert einen Pass. | `name`: eindeutiger Name<br>`executor`: Callback | Pass zur Deklaration der Zugriffe | `IllegalArgumentException`: bei doppeltem Namen |
| `FrameGraph2D.Compiled compile(Set<GpuTextureFormat> supportedFormats)` | Kompiliert den Graphen: Validierung, Zyklenerkennung, Culling, Sortierung, Formataushandlung, Aliasing und Barrierenplanung. | `supportedFormats`: vom Gerät unterstützte Render-Target-Formate | kompilierter Ausführungsplan | `FrameGraphCycleException`: bei zirkulären Abhängigkeiten<br>`IllegalStateException`: bei mehrfach/nie geschriebenen Texturen oder unlösbarer Formataushandlung |

## `FrameGraph2D.Access`

```text
static final enum FrameGraph2D.Access
```

Zugriffszustand einer Textur für die Barrierenplanung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | Inhalt undefiniert (frisch allokiert oder durch Aliasing verworfen). |
| `RENDER_TARGET_WRITE` | Als Render-Target-/Color-Attachment beschrieben. |
| `SHADER_READ` | Als Textur im Shader gelesen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameGraph2D.Access[] values()` | – | – | – | – |
| `static FrameGraph2D.Access valueOf(String name)` | – | `name` | – | – |

## `FrameGraph2D.Barrier`

```text
static final record FrameGraph2D.Barrier
```

Eingeplante Zustandsbarriere vor einem Pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resource` | `String` | virtuelle Textur |
| `physical` | `String` | physischer Schlüssel (`"T<n>"` für transiente, `"import:<name>"` für importierte) |
| `before` | `FrameGraph2D.Access` | Zustand vor der Barriere |
| `after` | `FrameGraph2D.Access` | Zustand nach der Barriere |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Barrier(String resource, String physical, FrameGraph2D.Access before, FrameGraph2D.Access after)` | – | `resource`<br>`physical`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String resource()` | – | – | – | – |
| `String physical()` | – | – | – | – |
| `FrameGraph2D.Access before()` | – | – | – | – |
| `FrameGraph2D.Access after()` | – | – | – | – |

## `FrameGraph2D.Compiled`

```text
final class FrameGraph2D.Compiled
```

Kompilierter, ausführbarer Plan.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> passOrder()` | Liefert die Ausführungsreihenfolge der verbliebenen Pässe. | – | Pass-Namen in Reihenfolge | – |
| `List<String> culledPasses()` | Liefert die entfernten Pässe (ohne Beitrag zu einem Ziel oder Seiteneffekt). | – | Pass-Namen | – |
| `int transientResourceCount()` | Liefert die Anzahl der genutzten transienten (virtuellen) Texturen = FBO-Allokationen ohne Aliasing. | – | Anzahl | – |
| `int physicalTextureCount()` | Liefert die Anzahl der physischen Texturen nach Aliasing = tatsächliche FBO-Allokationen. | – | Anzahl | – |
| `List<FrameGraph2D.PhysicalTexture> physicalTextures()` | Liefert die physischen Texturen. | – | unveränderliche Liste | – |
| `double allocationReduction()` | Liefert die relative Einsparung an FBO-Allokationen gegenüber einer Allokation je transienter Textur. | – | Anteil `0..1` | – |
| `int physicalIndex(FrameGraph2D.ResourceHandle handle)` | Liefert den physischen Index einer Textur. | `handle`: virtuelle Textur | Index, `-1` für importierte oder entfernte | – |
| `GpuTextureFormat format(FrameGraph2D.ResourceHandle handle)` | Liefert das ausgehandelte Format. | `handle`: virtuelle Textur | Format oder `null`, wenn ungenutzt | – |
| `int[] lifetime(FrameGraph2D.ResourceHandle handle)` | Liefert die Lebensdauer als Pass-Indizes der Ausführungsreihenfolge. | `handle`: virtuelle Textur | `{erster, letzter}`, `{-1, -1}` wenn ungenutzt | – |
| `List<FrameGraph2D.Barrier> barriersBefore(String passName)` | Liefert die vor einem Pass einzuplanenden Barrieren. | `passName`: Pass-Name | Barrieren (leer bei unbekanntem/entferntem Pass) | – |
| `void execute()` | Führt alle Pässe in Reihenfolge aus. | – | – | – |

## `FrameGraph2D.FrameGraphCycleException`

```text
static final class FrameGraph2D.FrameGraphCycleException extends IllegalStateException
```

Ausnahme für zirkuläre Pass-Abhängigkeiten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> cycle()` | Liefert den gefundenen Zyklus als Pass-Namen. | – | Zykluspfad, erster und letzter Eintrag identisch | – |

## `FrameGraph2D.Pass`

```text
final class FrameGraph2D.Pass
```

Deklarierter Pass; Zugriffe werden fluent ergänzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Pass-Namen. | – | Name | – |
| `FrameGraph2D.Pass reads(FrameGraph2D.ResourceHandle handle, GpuTextureFormat... accepted)` | Deklariert einen Lesezugriff. | `handle`: gelesene Textur<br>`accepted`: akzeptierte Formate (leer = beliebig) | dieser Pass | – |
| `FrameGraph2D.Pass writes(FrameGraph2D.ResourceHandle handle)` | Deklariert einen Schreibzugriff (Color-Attachment; mehrere Schreibziele = MRT). | `handle`: geschriebene Textur | dieser Pass | – |
| `FrameGraph2D.Pass sideEffect()` | Markiert den Pass als Seiteneffekt (wird nie entfernt, z. B. Readback oder Screenshot). | – | dieser Pass | – |

## `FrameGraph2D.PassContext`

```text
static interface FrameGraph2D.PassContext
```

Ausführungskontext eines Passes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String passName()` | Liefert den Namen des laufenden Passes. | – | Pass-Name | – |
| `int physicalTexture(FrameGraph2D.ResourceHandle handle)` | Liefert den physischen Texturindex einer transienten Textur (`-1` für importierte). | `handle`: virtuelle Textur | physischer Index | – |
| `GpuTextureFormat format(FrameGraph2D.ResourceHandle handle)` | Liefert das ausgehandelte Format einer Textur. | `handle`: virtuelle Textur | Format | – |

## `FrameGraph2D.PassExecutor`

```text
static interface FrameGraph2D.PassExecutor
```

Callback eines Passes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void execute(FrameGraph2D.PassContext context)` | Führt den Pass aus. | `context`: Ausführungskontext | – | – |

## `FrameGraph2D.PhysicalTexture`

```text
static final record FrameGraph2D.PhysicalTexture
```

Physische Textur (ein FBO-Color-Attachment) nach dem Aliasing.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | physischer Index |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `format` | `GpuTextureFormat` | ausgehandeltes Format |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicalTexture(int index, int width, int height, GpuTextureFormat format)` | – | `index`<br>`width`<br>`height`<br>`format` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long bytes()` | Liefert den Speicherbedarf der Textur. | – | Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `GpuTextureFormat format()` | – | – | – | – |

## `FrameGraph2D.ResourceHandle`

```text
static final record FrameGraph2D.ResourceHandle
```

Handle einer virtuellen Textur im Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | fortlaufende ID |
| `name` | `String` | Anzeigename |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceHandle(int id, String name)` | – | `id`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `FrameGraph3D`

```text
final class FrameGraph3D
```

Deklarativer Render-Graph für 3D-Render-Pässe (`#1622`). Baut auf `FrameGraph2D` auf (Sortierung, Zyklenerkennung, Culling, Formataushandlung, Lebensdauer-Analyse und transientes Aliasing werden wiederverwendet) und ergänzt, was 3D-Pässe zusätzlich brauchen: • Pass-Kategorien (`PassKind`: Depth-Prepass, Shadow, Light-Culling, Forward+/G-Buffer, Lighting, Volumetrics, Post-FX, Present), • getrennte Color- und Depth-Targets (`GpuTextureFormat#isDepth()`) mit der Regel „höchstens ein Depth-Attachment je Pass“, • VRAM-Bilanz: Speicherbedarf mit und ohne Aliasing (`Compiled#vramSavings()`). Transiente Targets mit disjunkter Lebensdauer und gleichem Deskriptor (Größe, Format) erhalten dasselbe physische Textur-Handle (`Compiled#physicalHandle(FrameGraph2D.ResourceHandle)`). Die Ausführungsreihenfolge folgt den Datenabhängigkeiten, bei Gleichstand der Deklarationsreihenfolge — wer z. B. Shadow-Kaskaden und deren Auflösung in eine Screen-Space-Schattenmaske verschränkt deklariert, lässt alle Kaskaden auf eine physische Shadow-Map fallen. Die Planung ist headless; das Abbilden der physischen Handles auf GL-FBOs übernehmen die Pass-Callbacks.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameGraph3D()` | Erzeugt einen leeren 3D-Render-Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameGraph2D.ResourceHandle createColorTarget(String name, int width, int height, GpuTextureFormat... preferred)` | Deklariert ein transientes Color-Target. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`preferred`: Formatpräferenzen (keine Tiefenformate) | Handle | `IllegalArgumentException`: bei Tiefenformaten, fehlendem Format oder ungültiger Größe |
| `FrameGraph2D.ResourceHandle createDepthTarget(String name, int width, int height, GpuTextureFormat... preferred)` | Deklariert ein transientes Depth-Target (Tiefenpuffer oder Shadow-Map). | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`preferred`: Formatpräferenzen (nur Tiefenformate) | Handle | `IllegalArgumentException`: bei Farbformaten, fehlendem Format oder ungültiger Größe |
| `FrameGraph2D.ResourceHandle importTarget(String name, int width, int height, GpuTextureFormat format)` | Importiert ein extern verwaltetes Target (Backbuffer, History-Puffer); es wird nie aliasiert. | `name`: Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`format`: festes Format | Handle | – |
| `FrameGraph3D.Pass addPass(String name, FrameGraph3D.PassKind kind, FrameGraph2D.PassExecutor executor)` | Deklariert einen Pass. | `name`: eindeutiger Name<br>`kind`: Kategorie<br>`executor`: Callback | Pass zur Deklaration der Zugriffe | `IllegalArgumentException`: bei doppeltem Namen |
| `FrameGraph3D.Compiled compile(Set<GpuTextureFormat> supportedFormats)` | Kompiliert den Graphen (siehe `FrameGraph2D#compile(Set)`). | `supportedFormats`: vom Gerät unterstützte Formate (Color und Depth) | kompilierter Plan | `FrameGraph2D.FrameGraphCycleException`: bei zirkulären Abhängigkeiten<br>`IllegalStateException`: bei SSA-Verletzungen oder unlösbarer Formataushandlung |

## `FrameGraph3D.Compiled`

```text
final class FrameGraph3D.Compiled
```

Kompilierter 3D-Ausführungsplan.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameGraph2D.Compiled plan()` | Liefert den zugrunde liegenden Plan (Lebensdauern, Barrieren, Formate). | – | 2D-Plan | – |
| `List<String> passOrder()` | Liefert die Ausführungsreihenfolge. | – | Pass-Namen | – |
| `FrameGraph3D.PassKind passKind(String passName)` | Liefert die Kategorie eines Passes. | `passName`: Pass-Name | Kategorie | `IllegalArgumentException`: bei unbekanntem Pass |
| `List<FrameGraph2D.ResourceHandle> colorAttachments(String passName)` | Liefert die Color-Attachments eines Passes in Deklarationsreihenfolge. | `passName`: Pass-Name | Targets (leer für reine Depth-Pässe) | – |
| `FrameGraph2D.ResourceHandle depthAttachment(String passName)` | Liefert das Depth-Attachment eines Passes. | `passName`: Pass-Name | Target oder `null` | – |
| `int physicalHandle(FrameGraph2D.ResourceHandle handle)` | Liefert das physische Textur-Handle eines transienten Targets. | `handle`: virtuelles Target | physischer Index, `-1` für importierte oder entfernte Targets | – |
| `long vramBytesWithoutAliasing()` | Liefert den VRAM-Bedarf, wenn jedes genutzte transiente Target eine eigene Textur bekäme. | – | Bytes | – |
| `long vramBytesWithAliasing()` | Liefert den VRAM-Bedarf der physischen Texturen nach Aliasing. | – | Bytes | – |
| `double vramSavings()` | Liefert die relative VRAM-Einsparung durch Aliasing. | – | Anteil `0..1` | – |
| `void execute()` | Führt alle Pässe in Reihenfolge aus. | – | – | – |

## `FrameGraph3D.Pass`

```text
final class FrameGraph3D.Pass
```

Deklarierter 3D-Pass; Zugriffe werden fluent ergänzt und an `FrameGraph2D.Pass` weitergereicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Pass-Namen. | – | Name | – |
| `FrameGraph3D.PassKind kind()` | Liefert die Kategorie. | – | Pass-Kategorie | – |
| `FrameGraph3D.Pass reads(FrameGraph2D.ResourceHandle handle, GpuTextureFormat... accepted)` | Deklariert einen Lesezugriff (Textur-Sampling oder Depth-Test gegen ein fremdes Depth-Target). | `handle`: gelesenes Target<br>`accepted`: akzeptierte Formate (leer = beliebig) | dieser Pass | – |
| `FrameGraph3D.Pass writes(FrameGraph2D.ResourceHandle handle)` | Deklariert einen Schreibzugriff; Depth-Targets werden zum Depth-Attachment, alle anderen zu Color-Attachments (mehrere = MRT). | `handle`: geschriebenes Target | dieser Pass | `IllegalStateException`: wenn der Pass bereits ein Depth-Target schreibt |
| `FrameGraph3D.Pass sideEffect()` | Markiert den Pass als Seiteneffekt (wird nie entfernt). | – | dieser Pass | – |

## `FrameGraph3D.PassKind`

```text
static final enum FrameGraph3D.PassKind
```

Kategorie eines 3D-Passes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEPTH_PREPASS` | Tiefen-Vorpass (Early-Z, ggf. Bewegungsvektoren). |
| `SHADOW` | Shadow-Map-Pass (eine Kaskade bzw. ein Licht). |
| `LIGHT_CULLING` | Clustered-Light-Culling (Froxel-Zuweisung). |
| `FORWARD_PLUS` | Clustered-Forward+-Hauptpass. |
| `GBUFFER` | Deferred-G-Buffer-Pass. |
| `LIGHTING` | Beleuchtungs-/Auflösungs-Pass (z. B. Deferred-Lighting, Schattenmaske, SSAO). |
| `VOLUMETRIC` | Volumetrische Effekte (Nebel, Lichtschächte). |
| `POST_FX` | Nachbearbeitung (Bloom, Tonemapping, AA). |
| `PRESENT` | Ausgabe in den Backbuffer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameGraph3D.PassKind[] values()` | – | – | – | – |
| `static FrameGraph3D.PassKind valueOf(String name)` | – | `name` | – | – |

## `FramingTransposer`

```text
final class FramingTransposer
```

Cinemachine-artiger Framing-Transposer mit Dead-Zone und Soft-Zone (`#1639`). Der Transposer verschiebt eine `VirtualCamera` (nur die Position, die Orientierung bleibt) so, dass das Ziel relativ zu zwei Bildschirmzonen liegt. Alle Zonen sind Halbausdehnungen in normierten Bildschirmkoordinaten (`−1..1`, Bildmitte `0`): • Dead-Zone: Bewegt sich das Ziel innerhalb, bleibt die Kamera bitgenau unverändert (es wird dasselbe `VirtualCamera.State`-Objekt zurückgegeben). • Soft-Zone: Zwischen Dead- und Soft-Zonen-Rand wird die Kamera mit der Dämpfungskonstante (`1 − e^(−dt/damping)`, bildratenunabhängig) nachgeführt, bis das Ziel wieder am Dead-Zone-Rand liegt. • Außerhalb der Soft-Zone wird hart abgeklemmt: Der Anteil jenseits des Soft-Zonen-Rands wird in demselben Tick ungedämpft nachgeholt, das Ziel liegt danach höchstens auf dem Soft-Zonen-Rand. Die Look-Ahead-Prädiktion verschiebt den Zielpunkt um `geglättete Geschwindigkeit · lookAheadTime` (Betrag auf `Settings#maxLookAhead()` geklemmt); die Geschwindigkeit wird aus aufeinanderfolgenden Zielpositionen gewonnen und mit `Settings#lookAheadSmoothing()` (Sekunden) geglättet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FramingTransposer(FramingTransposer.Settings settings, VirtualCamera.State initial)` | Erzeugt einen Transposer. | `settings`: Parameter<br>`initial`: Anfangszustand der Kamera (Orientierung, Sichtfeld und DoF bleiben erhalten) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualCamera.State state()` | Liefert den aktuellen Kamerazustand. | – | Zustand | – |
| `double[] screenPosition(Vec3 point)` | Liefert die normierte Bildschirmposition eines Weltpunkts für den aktuellen Zustand. | `point`: Weltpunkt | `{x, y}` in `−1..1` oder `null`, wenn der Punkt hinter der Kamera liegt | – |
| `VirtualCamera.State update(Vec3 target, double dt)` | Führt die Kamera um einen Zeitschritt nach. | `target`: Zielposition (Welt)<br>`dt`: Zeitschritt in Sekunden | neuer Kamerazustand; dasselbe Objekt wie zuvor, wenn die Kamera nicht bewegt wurde | – |

## `FramingTransposer.Settings`

```text
static final record FramingTransposer.Settings
```

Parameter des Transposers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `deadHalfWidth` | `double` | Dead-Zone-Halbbreite `0..1` |
| `deadHalfHeight` | `double` | Dead-Zone-Halbhöhe `0..1` |
| `softHalfWidth` | `double` | Soft-Zone-Halbbreite (`≥ deadHalfWidth`, `≤ 1`) |
| `softHalfHeight` | `double` | Soft-Zone-Halbhöhe (`≥ deadHalfHeight`, `≤ 1`) |
| `dampingX` | `double` | Dämpfungskonstante horizontal in Sekunden (`0` = sofort) |
| `dampingY` | `double` | Dämpfungskonstante vertikal in Sekunden (`0` = sofort) |
| `aspect` | `double` | Seitenverhältnis des Bildes |
| `lookAheadTime` | `double` | Vorausschauzeit in Sekunden (`0` = aus) |
| `lookAheadSmoothing` | `double` | Glättungszeit der Geschwindigkeit in Sekunden (`0` = ungeglättet) |
| `maxLookAhead` | `double` | größte Look-Ahead-Strecke in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(double deadHalfWidth, double deadHalfHeight, double softHalfWidth, double softHalfHeight, double dampingX, double dampingY, double aspect, double lookAheadTime, double lookAheadSmoothing, double maxLookAhead)` | Prüft die Parameter. | `deadHalfWidth`<br>`deadHalfHeight`<br>`softHalfWidth`<br>`softHalfHeight`<br>`dampingX`<br>`dampingY`<br>`aspect`<br>`lookAheadTime`<br>`lookAheadSmoothing`<br>`maxLookAhead` | `IllegalArgumentException`: bei Zonen außerhalb `[0, 1]`, Soft-Zone kleiner als Dead-Zone, negativen Zeiten oder nicht positivem Seitenverhältnis |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double deadHalfWidth()` | – | – | – | – |
| `double deadHalfHeight()` | – | – | – | – |
| `double softHalfWidth()` | – | – | – | – |
| `double softHalfHeight()` | – | – | – | – |
| `double dampingX()` | – | – | – | – |
| `double dampingY()` | – | – | – | – |
| `double aspect()` | – | – | – | – |
| `double lookAheadTime()` | – | – | – | – |
| `double lookAheadSmoothing()` | – | – | – | – |
| `double maxLookAhead()` | – | – | – | – |

## `FreeLookRig`

```text
final class FreeLookRig
```

FreeLook-Orbitkamera mit drei Ringen (`#1660`): Radius, Höhe und Sichtfeld laufen als kubischer Hermite-Spline (C1-stetig) exakt durch den unteren, mittleren und oberen Ring.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FreeLookRig(FreeLookRig.Ring bottom, FreeLookRig.Ring middle, FreeLookRig.Ring top, double minPitch, double maxPitch)` | Erzeugt das Rig. | `bottom`: unterer Ring<br>`middle`: mittlerer Ring<br>`top`: oberer Ring<br>`minPitch`: Eingabe-Pitch des unteren Rings in Grad<br>`maxPitch`: Eingabe-Pitch des oberen Rings in Grad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FreeLookRig.Ring ringAt(double pitchDegrees)` | Interpoliert den Ring zu einem Pitch. | `pitchDegrees`: Eingabe-Pitch (wird geklemmt) | interpolierter Ring | – |
| `VirtualCamera.State state(Vec3 target, double yawDegrees, double pitchDegrees)` | Berechnet den Kamerazustand: Blick auf das Ziel. | `target`: Zielpunkt<br>`yawDegrees`: Umlaufwinkel<br>`pitchDegrees`: Eingabe-Pitch | Zustand | – |

## `FreeLookRig.Ring`

```text
static final record FreeLookRig.Ring
```

Ein Orbitalring.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `double` | waagrechter Abstand zum Ziel |
| `height` | `double` | Höhe über dem Ziel |
| `fovDegrees` | `double` | vertikales Sichtfeld |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ring(double radius, double height, double fovDegrees)` | Validiert den Ring. | `radius`: Radius<br>`height`: Höhe<br>`fovDegrees`: Sichtfeld | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double radius()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `double fovDegrees()` | – | – | – | – |

## `FrontToBackSorter`

```text
final class FrontToBackSorter
```

Sortierung für den Depth-Prepass (`#1507`): opake Meshes von vorn nach hinten (Early-Z verwirft die verdeckten Fragmente), danach transparente von hinten nach vorn. Größere Tiefe liegt weiter hinten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> List<T> sort(List<T> items, ToDoubleFunction<? super T> depth, Predicate<? super T> opaque)` | Sortiert stabil in Zeichenreihenfolge. | `items`: Meshes<br>`depth`: Tiefe je Mesh<br>`opaque`: ob das Mesh vollständig deckt | neue Liste | – |

## `FrostedGlassPass`

```text
final class FrostedGlassPass implements AutoCloseable
```

Milchglas hinter Modals und HUD-Karten (`#1912`): vier Dual-Kawase-Pässe (zweimal hinab, zweimal hinauf), der letzte zeichnet nur das abgerundete, getönte Rechteck in das Ziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrostedGlassPass(int width, int height)` | Legt die halbe und viertel Stufe an. | `width`: Breite von Bühnentextur und Ziel<br>`height`: Höhe von Bühnentextur und Ziel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int stageTexture, int targetFbo, float x, float y, float w, float h, float radius, float[] tint)` | Zeichnet eine Glasfläche über die Bühne. Blending ist danach aus. | `stageTexture`: Bühne mit `LINEAR`-Filter<br>`targetFbo`: Ziel in voller Größe (nicht die Bühnentextur selbst)<br>`x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln (von oben gezählt)<br>`w`: Breite der Fläche<br>`h`: Höhe der Fläche<br>`radius`: Eckenradius<br>`tint`: Tönung `r,g,b,a`; `a` ist ihr Anteil | – | – |
| `void close()` | – | – | – | – |

## `FroxelVolumetricFog`

```text
final class FroxelVolumetricFog
```

Froxel-basiertes Volumetric-Fog-Raymarching mit temporaler Reprojektion (`#1634`). Das Sichtvolumen wird in ein `{@value #GRID_X}`×`{@value #GRID_Y}`×`{@value #GRID_Z}`-Froxel-Gitter zerlegt (Bildschirm-x/y, exponentiell verteilte Tiefenscheiben zwischen `near` und `far`). Je Frame laufen drei Schritte: • Inject: je Froxel wird die gestreute Strahldichte `σs·Σ Lᵢ·HG(cosθ, g)` aus Direkt-, Punkt- und Spotlichtern berechnet (Henyey-Greenstein-Phasenfunktion, `henyeyGreenstein`). Die Abtastposition wird pro Frame per Halton-Jitter verschoben; das Ergebnis wird mit dem per Kamerabewegung reprojizierten Vorframe exponentiell gemittelt (Temporal-EMA). • Integrate: je Bildschirmspalte wird von vorn nach hinten integriert (`S·(1−e^{−σt·dl})/σt`, Transmission `T`); Ergebnis je Scheibe = Streuung und Transmission bis zur Scheibenmitte. • Composite: trilineares Auslesen bei der Szenentiefe: `Farbe·T + Streuung`. Die statischen Methoden sind die CPU-Referenz; `GlPass` führt dieselben Schritte in OpenGL 4.1 aus (geschichtetes Rendern in 3D-Texturen per Geometry-Shader, `RGBA16F`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GRID_X` | `int` | `160` | Froxel in Bildschirm-x-Richtung. |
| `GRID_Y` | `int` | `90` | Froxel in Bildschirm-y-Richtung. |
| `GRID_Z` | `int` | `64` | Tiefenscheiben. |
| `MAX_POINT_LIGHTS` | `int` | `4` | Maximale Anzahl Punktlichter. |
| `MAX_SPOT_LIGHTS` | `int` | `4` | Maximale Anzahl Spotlichter. |
| `SLICES_PER_PASS` | `int` | `7` | Scheiben, die ein Integrations-Durchlauf berechnet (Ausgabepuffer 0..6, Puffer 7 trägt den Carry). |
| `INJECT_FRAGMENT_GLSL` | `String` | `"#version 330 core const vec3 GRID = vec3(160.0, 90.0, 64.0); const float PI = 3.14159265358979; uniform sampler3D uHistory; uniform vec3 uCamPos; uniform vec3 uCamFwd; uniform vec3 uCamRight; uniform vec3 uCamUp; uniform vec2 uTanHalf; uniform vec3 uPrevPos; uniform vec3 uPrevFwd; uniform vec3 uPrevRight; uniform vec3 uPrevUp; uniform vec2 uPrevTanHalf; uniform float uNear; uniform float uFar; uniform float uAlpha; uniform vec3 uJitter; uniform int uNoise; uniform float uSigmaT; uniform float uAlbedo; uniform float uG; uniform vec4 uDirToLight; uniform vec4 uDirColor; uniform int uPointCount; uniform vec4 uPointPos[4]; uniform vec4 uPointColor[4]; uniform int uSpotCount; uniform vec4 uSpotPos[4]; uniform vec4 uSpotDir[4]; uniform vec4 uSpotColor[4]; uniform int uShadowSpot; uniform sampler2DShadow uSpotShadow; uniform mat4 uSpotShadowMatrix; uniform int uFogCount; uniform mat4 uFogWorldToLocal[4]; uniform vec4 uFogHalf[4]; uniform float uFogDensity[4]; flat in int gSlice; out vec4 fragColor; float hg(float c, float g) { float d = 1.0 + g * g - 2.0 * g * c; return (1.0 - g * g) / (4.0 * PI * d * sqrt(d) ); } float window(float d, float r) { float q = clamp(1.0 - pow(d / r, 4.0), 0.0, 1.0); return q * q / (1.0 + d * d); } float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); } void main() { vec3 base = vec3(floor(gl_FragCoord.xy), float(gSlice)); vec3 f = base + 0.5 + uJitter; if (uNoise != 0) { f.z += hash(gl_FragCoord.xy + vec2(float(gSlice) * 0.37, uJitter.z * 91.0)) - 0.5; } vec2 ndc = f.xy / GRID.xy * 2.0 - 1.0; float z = uNear * pow(uFar / uNear, f.z / GRID.z); vec3 dirRaw = uCamFwd + uCamRight * (ndc.x * uTanHalf.x) + uCamUp * (ndc.y * uTanHalf.y); vec3 p = uCamPos + dirRaw * z; vec3 v = normalize(dirRaw); vec3 radiance = vec3(0.0); radiance += uDirColor.rgb * hg(dot(uDirToLight.xyz, v), uG); for (int i = 0; i < uPointCount; ++i) { vec3 l = uPointPos[i].xyz - p; float d = length(l); radiance += uPointColor[i].rgb * window(d, uPointPos[i].w) * hg(dot(l / d, v), uG); } for (int i = 0; i < uSpotCount; ++i) { vec3 l = uSpotPos[i].xyz - p; float d = length(l); vec3 ln = l / d; float cone = smoothstep(uSpotDir[i].w, uSpotColor[i].w, dot(-ln, uSpotDir[i].xyz)); if (uShadowSpot == i + 1) { vec4 sc = uSpotShadowMatrix * vec4(p, 1.0); if (sc.w > 0.0) { cone *= textureLod(uSpotShadow, sc.xyz / sc.w * 0.5 + 0.5, 0.0); } } radiance += uSpotColor[i].rgb * window(d, uSpotPos[i].w) * cone * hg(dot(ln, v), uG); } float sigma = uSigmaT; for (int i = 0; i < uFogCount; ++i) { vec3 q = uFogHalf[i].xyz - abs((uFogWorldToLocal[i] * vec4(p, 1.0)).xyz); float inside = min(q.x, min(q.y, q.z)); if (inside > 0.0) { sigma += uFogDensity[i] * smoothstep(0.0, uFogHalf[i].w, inside); } } vec4 cur = vec4(radiance * sigma * uAlbedo, sigma); float valid = 0.0; vec3 uvw = vec3(0.0); if (uAlpha > 0.0) { vec3 c = base + 0.5; vec2 cn = c.xy / GRID.xy * 2.0 - 1.0; float cz = uNear * pow(uFar / uNear, c.z / GRID.z); vec3 center = uCamPos + (uCamFwd + uCamRight * (cn.x * uTanHalf.x) + uCamUp * (cn.y * uTanHalf.y)) * cz; vec3 rel = center - uPrevPos; float pz = dot(rel, uPrevFwd); if (pz > uNear * 0.5) { vec2 pn = vec2(dot(rel, uPrevRight) / (pz * uPrevTanHalf.x), dot(rel, uPrevUp) / (pz * uPrevTanHalf.y)); uvw = vec3(pn * 0.5 + 0.5, log(pz / uNear) / log(uFar / uNear)); if (all(greaterThanEqual(uvw, vec3(0.0))) && all(lessThanEqual(uvw, vec3(1.0)))) { valid = 1.0; } } } vec4 hist = valid > 0.0 ? textureLod(uHistory, uvw, 0.0) : cur; fragColor = mix(cur, hist, uAlpha * valid); } "` | GLSL-330-Fragment-Shader des Inject-Schritts (Licht, HG-Phase, Jitter, Temporal-EMA). |
| `INTEGRATE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler3D uInject; uniform sampler2D uCarry; uniform vec2 uTanHalf; uniform float uNear; uniform float uFar; uniform int uStart; layout(location = 0) out vec4 outSlice[7]; layout(location = 7) out vec4 outCarry; void main() { ivec2 xy = ivec2(gl_FragCoord.xy); vec2 ndc = (vec2(xy) + 0.5) / vec2(160.0, 90.0) * 2.0 - 1.0; float rs = length(vec3(ndc * uTanHalf, 1.0)); float stepLog = log(uFar / uNear) / 64.0; vec4 state = uStart == 0 ? vec4(0.0, 0.0, 0.0, 1.0) : texelFetch(uCarry, xy, 0); for (int i = 0; i < 7; ++i) { int k = uStart + i; if (k >= 64) { outSlice[i] = vec4(0.0); continue; } float z0 = uNear * exp(stepLog * float(k)); float zc = uNear * exp(stepLog * (float(k) + 0.5)); float z1 = uNear * exp(stepLog * float(k + 1)); vec4 s = texelFetch(uInject, ivec3(xy, k), 0); float trHalf = exp(-s.a * (zc - z0) * rs); float trFull = exp(-s.a * (z1 - z0) * rs); float inv = s.a > 1e-6 ? 1.0 / s.a : 0.0; vec3 half3 = s.a > 1e-6 ? s.rgb * (1.0 - trHalf) * inv : s.rgb * (zc - z0) * rs; vec3 full3 = s.a > 1e-6 ? s.rgb * (1.0 - trFull) * inv : s.rgb * (z1 - z0) * rs; outSlice[i] = vec4(state.rgb + state.a * half3, state.a * trHalf); state = vec4(state.rgb + state.a * full3, state.a * trFull); } outCarry = state; } "` | GLSL-330-Fragment-Shader des Integrations-Schritts (Front-to-back je Bildschirmspalte). Ein Durchlauf bearbeitet `{@value #SLICES_PER_PASS}` Scheiben (ein Ausgabepuffer je Scheibe) und reicht Streuung und Transmission am Ende der letzten Scheibe als „Carry“ an den nächsten Durchlauf weiter. |
| `COMPOSITE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler3D uAccum; uniform vec2 uViewport; uniform float uNear; uniform float uFar; uniform float uSceneDepth; uniform vec3 uSceneColor; uniform float uDither; out vec4 fragColor; float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); } void main() { vec2 uv = gl_FragCoord.xy / uViewport; float w = clamp(log(uSceneDepth / uNear) / log(uFar / uNear), 0.0, 1.0); w += (hash(gl_FragCoord.xy) - 0.5) / 64.0 * uDither; vec4 a = texture(uAccum, vec3(uv, clamp(w, 0.0, 1.0))); fragColor = vec4(uSceneColor * a.a + a.rgb, 1.0); } "` | GLSL-330-Fragment-Shader des Composite-Schritts (trilineares Auslesen bei der Szenentiefe). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double henyeyGreenstein(double cosTheta, double g)` | Henyey-Greenstein-Phasenfunktion (über die Kugel auf 1 normiert). | `cosTheta`: Kosinus des Streuwinkels zwischen Lichtrichtung zum Licht und Blickrichtung<br>`g`: Anisotropie | Phasenwert je Steradiant | – |
| `static double sliceDepth(FroxelVolumetricFog.Camera cam, double slice)` | Berechnet die View-Tiefe einer (gebrochenen) Scheibenkante: `near·(far/near)^(k/Z)`. | `cam`: Kamera<br>`slice`: gebrochener Scheibenindex (Zentrum der Scheibe `i` ist `i + 0.5`) | View-Tiefe | – |
| `static double sliceOf(FroxelVolumetricFog.Camera cam, double depth)` | Rechnet eine View-Tiefe in den gebrochenen Scheibenindex um. | `cam`: Kamera<br>`depth`: View-Tiefe | gebrochener Scheibenindex | – |
| `static Vec3 froxelWorld(FroxelVolumetricFog.Camera cam, double fx, double fy, double fz)` | Berechnet die Weltposition eines (gebrochenen) Froxel-Koordinatentripels. | `cam`: Kamera<br>`fx`: Froxel-x (Zentrum von Froxel `i` ist `i + 0.5`)<br>`fy`: Froxel-y<br>`fz`: Froxel-z | Weltposition | – |
| `static double[] project(FroxelVolumetricFog.Camera cam, Vec3 p)` | Projiziert eine Weltposition auf gebrochene Froxel-Koordinaten. | `cam`: Kamera<br>`p`: Weltposition | `{fx, fy, fz}` oder `null`, wenn der Punkt hinter der halben Near-Ebene liegt | – |
| `static double[] jitter(int frame)` | Berechnet die Jitter-Verschiebung eines Frames in Froxel-Einheiten (Halton 2, 3, 5). | `frame`: Bildzähler | `{jx, jy, jz}` jeweils in `(-0.5, 0.5)` | – |
| `static double[] inscatter(FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, Vec3 p, Vec3 view)` | Berechnet die gestreute Strahldichte `σs·Σ Lᵢ·Phase` an einem Punkt. | `medium`: Medium<br>`lights`: Lichter<br>`p`: Weltposition<br>`view`: normierte Blickrichtung (von der Kamera zum Punkt) | RGB-Strahldichte je Meter | – |
| `static float[] inject(FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, double[] jitter)` | Inject-Schritt auf der CPU (ohne Temporal-EMA). | `cam`: Kamera<br>`medium`: Medium<br>`lights`: Lichter<br>`jitter`: Jitter in Froxel-Einheiten (`{jx, jy, jz}`) | `GRID_Z·GRID_Y·GRID_X·4` Floats (`σs·L` als RGB, `σt` als Alpha), Scheibe-major | – |
| `static float[] temporal(float[] current, float[] history, FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Camera prevCam, double alpha)` | Temporal-EMA auf der CPU: mischt `current` mit dem auf die aktuelle Kamera reprojizierten Vorframe. Punkte, die im Vorframe außerhalb des Gitters lagen, behalten den aktuellen Wert. | `current`: Inject-Ergebnis dieses Frames<br>`history`: EMA-Ergebnis des Vorframes<br>`cam`: aktuelle Kamera<br>`prevCam`: Kamera des Vorframes<br>`alpha`: Historiengewicht `0..1` | gemischtes Volumen | – |
| `static double[] trilinear(float[] volume, double fx, double fy, double fz)` | Trilineare Abtastung wie `GL_LINEAR` mit Klemmung am Rand. | `volume`: Volumen (RGBA, Scheibe-major)<br>`fx`: Froxel-x (gebrochen, Zentrum = `i + 0.5`)<br>`fy`: Froxel-y<br>`fz`: Froxel-z | RGBA | – |
| `static float[] integrate(float[] injected, FroxelVolumetricFog.Camera cam)` | Integrations-Schritt auf der CPU (gleiche Formel wie der Shader). | `injected`: Inject-Volumen<br>`cam`: Kamera | `RGBA`-Volumen: Streuung bis zur Scheibenmitte (RGB) und Transmission (A) | – |
| `static double[] referenceRay(FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, double ndcX, double ndcY, double depth, int steps)` | Referenz-Raymarching ohne Gitter: integriert Streuung und Transmission entlang eines Bildschirmstrahls bis zu einer Szenentiefe mit sehr feiner Schrittweite. | `cam`: Kamera<br>`medium`: Medium<br>`lights`: Lichter<br>`ndcX`: Bildschirm-x in `[-1, 1]`<br>`ndcY`: Bildschirm-y in `[-1, 1]`<br>`depth`: Szenentiefe (View-Z)<br>`steps`: Anzahl der Schritte | `{r, g, b, Transmission}` | – |

## `FroxelVolumetricFog.Camera`

```text
static final record FroxelVolumetricFog.Camera
```

Kamera des Froxel-Gitters (perspektivisch).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Kameraposition |
| `forward` | `Vec3` | Blickrichtung (normiert) |
| `right` | `Vec3` | Rechtsachse (normiert) |
| `up` | `Vec3` | Hochachse (normiert) |
| `tanHalfX` | `double` | Tangens des halben horizontalen Sichtfelds |
| `tanHalfY` | `double` | Tangens des halben vertikalen Sichtfelds |
| `near` | `double` | Near-Tiefe (erste Scheibenkante) |
| `far` | `double` | Far-Tiefe (letzte Scheibenkante) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera(Vec3 position, Vec3 forward, Vec3 right, Vec3 up, double tanHalfX, double tanHalfY, double near, double far)` | – | `position`<br>`forward`<br>`right`<br>`up`<br>`tanHalfX`<br>`tanHalfY`<br>`near`<br>`far` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FroxelVolumetricFog.Camera lookAt(Vec3 eye, Vec3 target, double fovYDeg, double aspect, double near, double far)` | Erzeugt eine Kamera mit Blick von `eye` auf `target`. | `eye`: Position<br>`target`: Blickziel<br>`fovYDeg`: vertikales Sichtfeld in Grad<br>`aspect`: Seitenverhältnis<br>`near`: Near-Tiefe<br>`far`: Far-Tiefe | Kamera | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 forward()` | – | – | – | – |
| `Vec3 right()` | – | – | – | – |
| `Vec3 up()` | – | – | – | – |
| `double tanHalfX()` | – | – | – | – |
| `double tanHalfY()` | – | – | – | – |
| `double near()` | – | – | – | – |
| `double far()` | – | – | – | – |

## `FroxelVolumetricFog.DirectionalLight`

```text
static final record FroxelVolumetricFog.DirectionalLight
```

Richtungslicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `toLight` | `Vec3` | Richtung zum Licht (normiert) |
| `color` | `Vec3` | Strahldichte (RGB) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DirectionalLight(Vec3 toLight, Vec3 color)` | – | `toLight`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 toLight()` | – | – | – | – |
| `Vec3 color()` | – | – | – | – |

## `FroxelVolumetricFog.GlPass`

```text
static final class FroxelVolumetricFog.GlPass implements AutoCloseable
```

GPU-Ausführung (verlangt einen aktuellen OpenGL-4.1-Kontext): drei Pässe in `RGBA16F`-3D-Texturen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader, 3D-Texturen und geschichtete Framebuffer an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSpotShadow(int spotIndex, int depthTexture, float[] worldToShadow)` | Verbindet ein Spotlicht mit seiner Shadow-Map (`#1674`). | `spotIndex`: Index in `Lights#spots()` oder `-1` zum Abschalten<br>`depthTexture`: Tiefentextur aus Sicht des Spots<br>`worldToShadow`: spaltenweise View-Projection-Matrix des Spots | – | – |
| `void setLocalVolumes(List<LocalFogVolume> localVolumes)` | Setzt lokale Bodennebel-Volumen (`#1675`, höchstens 4). | `localVolumes`: Volumen | – | – |
| `void inject(FroxelVolumetricFog.Camera cam, FroxelVolumetricFog.Medium medium, FroxelVolumetricFog.Lights lights, double[] jitter, boolean noise, double alpha)` | Inject-Pass mit Temporal-EMA. Das Historiengewicht wird nur genutzt, wenn bereits ein Vorframe existiert. | `cam`: aktuelle Kamera<br>`medium`: Medium<br>`lights`: Lichter<br>`jitter`: Jitter in Froxel-Einheiten<br>`noise`: `true` für zusätzliches Rauschen je Froxel (verteilt Bandenbildung, per EMA geglättet)<br>`alpha`: Historiengewicht `0..1` (0 = keine temporale Glättung) | – | – |
| `void integrate(FroxelVolumetricFog.Camera cam)` | Integrations-Pass über das zuletzt injizierte Volumen. | `cam`: Kamera | – | – |
| `void composite(FroxelVolumetricFog.Camera cam, int targetFbo, int width, int height, double sceneDepth, float[] sceneColor, double dither)` | Composite-Pass: liest das integrierte Volumen bei einer konstanten Szenentiefe aus. | `cam`: Kamera<br>`targetFbo`: Ziel-FBO (Gleitkomma-Farbe)<br>`width`: Breite des Ziels<br>`height`: Höhe des Ziels<br>`sceneDepth`: Szenentiefe (View-Z), z. B. Abstand einer Rückwand<br>`sceneColor`: RGB-Farbe der Szene hinter dem Nebel<br>`dither`: Stärke des Tiefen-Ditherings (`0` = aus, `1` = ±½ Scheibe) | – | – |
| `float[] readInject()` | Liest das injizierte Volumen (nach dem letzten `inject`) in den Host-Speicher. | – | RGBA-Floats, Scheibe-major | – |
| `float[] readAccum()` | Liest das integrierte Volumen in den Host-Speicher. | – | RGBA-Floats, Scheibe-major | – |
| `void resetHistory()` | Verwirft die Historie (z. B. nach Kameraschnitt). | – | – | – |
| `void close()` | – | – | – | – |

## `FroxelVolumetricFog.Lights`

```text
static final record FroxelVolumetricFog.Lights
```

Alle Lichter einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `directional` | `FroxelVolumetricFog.DirectionalLight` | Richtungslicht oder `null` |
| `points` | `List<FroxelVolumetricFog.PointLight>` | Punktlichter (höchstens `{@value #MAX_POINT_LIGHTS}`) |
| `spots` | `List<FroxelVolumetricFog.SpotLight>` | Spotlichter (höchstens `{@value #MAX_SPOT_LIGHTS}`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lights(FroxelVolumetricFog.DirectionalLight directional, List<FroxelVolumetricFog.PointLight> points, List<FroxelVolumetricFog.SpotLight> spots)` | – | `directional`<br>`points`<br>`spots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FroxelVolumetricFog.DirectionalLight directional()` | – | – | – | – |
| `List<FroxelVolumetricFog.PointLight> points()` | – | – | – | – |
| `List<FroxelVolumetricFog.SpotLight> spots()` | – | – | – | – |

## `FroxelVolumetricFog.Medium`

```text
static final record FroxelVolumetricFog.Medium
```

Streuendes Medium.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sigmaT` | `double` | Extinktionskoeffizient je Meter |
| `albedo` | `double` | Anteil der Extinktion, der gestreut wird (`0..1`) |
| `g` | `double` | Henyey-Greenstein-Anisotropie (`-1..1`, positiv = vorwärts) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Medium(double sigmaT, double albedo, double g)` | – | `sigmaT`<br>`albedo`<br>`g` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double sigmaT()` | – | – | – | – |
| `double albedo()` | – | – | – | – |
| `double g()` | – | – | – | – |

## `FroxelVolumetricFog.PointLight`

```text
static final record FroxelVolumetricFog.PointLight
```

Punktlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Position |
| `color` | `Vec3` | Intensität (RGB) |
| `range` | `double` | Reichweite (Fensterfunktion) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointLight(Vec3 position, Vec3 color, double range)` | – | `position`<br>`color`<br>`range` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 color()` | – | – | – | – |
| `double range()` | – | – | – | – |

## `FroxelVolumetricFog.SpotLight`

```text
static final record FroxelVolumetricFog.SpotLight
```

Spotlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Position |
| `direction` | `Vec3` | Zielrichtung des Kegels (normiert) |
| `color` | `Vec3` | Intensität (RGB) |
| `range` | `double` | Reichweite |
| `cosInner` | `double` | Kosinus des inneren Kegelwinkels (volle Helligkeit) |
| `cosOuter` | `double` | Kosinus des äußeren Kegelwinkels (Helligkeit 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpotLight(Vec3 position, Vec3 direction, Vec3 color, double range, double cosInner, double cosOuter)` | – | `position`<br>`direction`<br>`color`<br>`range`<br>`cosInner`<br>`cosOuter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |
| `Vec3 color()` | – | – | – | – |
| `double range()` | – | – | – | – |
| `double cosInner()` | – | – | – | – |
| `double cosOuter()` | – | – | – | – |

## `FullBodyIkSolver`

```text
final class FullBodyIkSolver
```

Iterativer Ganzkörper-IK-Solver (`#4834`) mit Effektoren für Hände, Füße, Kopf und Becken. Je Iteration: (1) Jacobian-Transpose über Arm-, Wirbelsäulen- und Beckenrotationen für Hand- und Kopfziele, (2) Verschieben des Beckens, sodass die horizontale Schwerpunktlage erhalten bleibt (oder zum Beckenziel), (3) analytische Zwei-Gelenk-IK der Beine, damit die Füße stehen bleiben. Geändert werden nur Rotationen und die Beckentranslation, Bone-Längen bleiben dadurch erhalten. Liegt ein Handziel in Armreichweite, bleibt der Rumpf in Ruhe; erst darüber hinaus beugt er sich mit, begrenzt je Gelenk (Standard: Wirbelsäule 35°, Becken 45°).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FullBodyIkSolver(SkeletonAsset skeleton, Map<FullBodyIkSolver.Effector, String> effectorBones)` | Erstellt den Solver. | `skeleton`: Skelett; unter Händen und Füßen werden je zwei Vorfahren als Gliedmaße verwendet<br>`effectorBones`: Bone-Name je Effektor (alle sechs) | `IllegalArgumentException`: bei fehlenden oder unbekannten Bones |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTarget(FullBodyIkSolver.Effector effector, Vector3f target)` | Setzt ein Ziel im Modellraum. Füße ohne Ziel bleiben an ihrer Ausgangsposition. | `effector`: Effektor<br>`target`: Zielposition | – | – |
| `void clearTarget(FullBodyIkSolver.Effector effector)` | Entfernt ein Ziel. | `effector`: Effektor | – | – |
| `void setJointLimit(String bone, float maxAngle)` | Setzt die Grenze eines Gelenks gegenüber der Eingangspose. | `bone`: Bone-Name<br>`maxAngle`: Winkel in Radiant | – | – |
| `void setMass(String bone, float mass)` | Setzt die Masse eines Bones für die Schwerpunktberechnung (Standard 1). | `bone`: Bone-Name<br>`mass`: Masse | – | – |
| `void setCenterOfMassWeight(float weight)` | Setzt die Stärke der Schwerpunkt-Erhaltung. | `weight`: 0 = aus, 1 = voll | – | – |
| `Vector3f centerOfMass(PoseBuffer pose, int poseIndex)` | Berechnet den Massenschwerpunkt einer Pose. | `pose`: Pose<br>`poseIndex`: Posenindex | Schwerpunkt im Modellraum | – |
| `float solve(PoseBuffer pose, int poseIndex)` | Löst die IK ausgehend von der übergebenen Pose. | `pose`: Pose (Rotationen und Beckentranslation werden geändert)<br>`poseIndex`: Posenindex | größter Restabstand der Hand-, Kopf- und Fußziele | – |

## `FullBodyIkSolver.Effector`

```text
static final enum FullBodyIkSolver.Effector
```

Effektoren des Solvers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_HAND` | Linke Hand. |
| `RIGHT_HAND` | Rechte Hand. |
| `LEFT_FOOT` | Linker Fuß. |
| `RIGHT_FOOT` | Rechter Fuß. |
| `HEAD` | Kopf. |
| `PELVIS` | Becken. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FullBodyIkSolver.Effector[] values()` | – | – | – | – |
| `static FullBodyIkSolver.Effector valueOf(String name)` | – | `name` | – | – |

## `FxBundleArchive`

```text
final class FxBundleArchive
```

Portables Post-FX-Paket im Format `.kfx` (#1566): ZIP-Container mit GLSL-Shadern, LUTs, Noise-Texturen und RenderGraph-Metadaten. Jedes Paket enthält eine Manifest-Datei `{@value #MANIFEST}` mit SHA-256-Prüfsummen aller übrigen Einträge. Beim Laden wird jeder Eintrag gegen das Manifest geprüft. Fehlt ein Eintrag, ist er verändert oder kommt ein unbekannter Eintrag hinzu, wird das Paket mit dem Diagnosecode `{@value #DIAGNOSTIC_CODE}` abgelehnt. Die Prüfsummen erkennen Manipulation, sind aber keine kryptografische Signatur mit Schlüssel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIAGNOSTIC_CODE` | `String` | `"KGY-FX-403"` | Diagnosecode für ein manipuliertes oder unvollständiges Paket. |
| `MANIFEST` | `String` | `"MANIFEST.SHA256"` | Name der Manifest-Datei innerhalb des Pakets. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void write(Path target, Map<String, byte[]> entries)` | Schreibt ein Paket mit den übergebenen Einträgen und einem Manifest mit deren SHA-256-Prüfsummen. | `target`: Zieldatei, wird überschrieben<br>`entries`: Einträge als Pfad im Paket und Inhalt; Pfade ohne `..` und ohne führenden Schrägstrich | – | `IOException`: bei Schreibfehlern<br>`IllegalArgumentException`: bei ungültigen Eintragsnamen oder zu vielen Einträgen |
| `static Map<String, byte[]> read(Path source)` | Liest ein Paket und prüft jeden Eintrag gegen das Manifest. | `source`: Paketdatei | Einträge ohne Manifest | `IOException`: bei Lesefehlern<br>`IllegalStateException`: mit Diagnosecode `{@value #DIAGNOSTIC_CODE}`, wenn die Prüfung fehlschlägt |

## `GaussianSplat2D`

```text
final class GaussianSplat2D
```

Anisotroper 2D-Gauß-Splat-Datensatz (`#1609`). Jeder Splat ist eine gedrehte Gauß-Ellipse mit Mittelpunkt, Halbachsen, Drehwinkel, Tiefe und Deckkraft. Die Klasse bietet Gewichtsauswertung, Tiefensortierung nach hinten vorne und eine Rückwärts-Komposition an einem Pixel. Ein GPU-Renderer ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GaussianSplat2D(int count)` | Erstellt einen leeren Datensatz mit fester Splat-Anzahl. | `count`: Anzahl Splats (&gt; 0) | `IllegalArgumentException`: bei einer Anzahl &lt;= 0 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(int index, double cx, double cy, double sMajor, double sMinor, double rotation, double z, double alpha)` | Setzt die Eigenschaften eines Splats. | `index`: Index des Splats<br>`cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`sMajor`: Standardabweichung entlang der Hauptachse (&gt; 0)<br>`sMinor`: Standardabweichung entlang der Nebenachse (&gt; 0)<br>`rotation`: Drehwinkel der Hauptachse in Radiant<br>`z`: Tiefe, größere Werte liegen weiter hinten<br>`alpha`: Deckkraft in \[0, 1\] | – | `IllegalArgumentException`: bei ungültigen Achsen oder Deckkraft<br>`IndexOutOfBoundsException`: bei ungültigem Index |
| `int count()` | Anzahl Splats. | – | Anzahl | – |
| `double weightAt(int index, double px, double py)` | Gauß-Gewicht eines Splats an einem Punkt, im Bereich (0, 1\], 1 im Mittelpunkt. | `index`: Index des Splats<br>`px`: Punkt x<br>`py`: Punkt y | Gewicht des Splats am Punkt | – |
| `int[] sortedBackToFront()` | Indizes aller Splats, sortiert von hinten nach vorne (größte Tiefe zuerst). | – | sortierte Indizes, neues Array | – |
| `double compositeAt(double px, double py)` | Komponiert alle Splats an einem Pixel nach dem Over-Operator, von hinten nach vorne. | `px`: Pixel x<br>`py`: Pixel y | akkumulierte Deckkraft in \[0, 1\] | – |

## `GBufferPacking`

```text
final class GBufferPacking
```

G-Buffer-Layout des Deferred-Hybrid-Pfads (`#1631`): Albedo, Oktaeder-Normale, Roughness/Metallic/AO und Emissive in drei Renderzielen. Renderziele Ziel Format Inhalt `RT0` `RGB10_A2` `albedo.rgb` (10 Bit), Alpha = Shading-Modell `RT1` `RGBA16F` Oktaeder-Normale `xy`, Roughness, Metallic `RT2` `RGBA16F` `emissive.rgb` (HDR), AO Die Position wird nicht gespeichert, sondern aus der Tiefe rekonstruiert. `pack`/`unpack` bilden die Quantisierung der Ziele nach (10-Bit-UNORM bzw. Halbfloat) und sind die CPU-Referenz des Shader-Layouts (`GLSL`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_FORMATS` | `GpuTextureFormat[]` | – | Formate der drei Renderziele. |
| `SHADING_MODEL_LIT` | `int` | `3` | Shading-Modell im 2-Bit-Alpha von `RT0`: Standard-PBR. |
| `PACKED_FLOATS` | `int` | `12` | Anzahl der Floats von `pack`: 3 Ziele × 4 Kanäle. |
| `GLSL` | `String` | `"vec2 octSignNotZero(vec2 v) { return vec2(v.x >= 0.0 ? 1.0 : -1.0, v.y >= 0.0 ? 1.0 : -1.0); } vec2 octEncode(vec3 n) { vec2 p = n.xy / (abs(n.x) + abs(n.y) + abs(n.z)); return n.z <= 0.0 ? (1.0 - abs(p.yx)) * octSignNotZero(p) : p; } vec3 octDecode(vec2 e) { vec3 n = vec3(e.xy, 1.0 - abs(e.x) - abs(e.y)); if (n.z < 0.0) { n.xy = (1.0 - abs(n.yx)) * octSignNotZero(n.xy); } return normalize(n); } "` | GLSL-Baustein: `vec2 octEncode(vec3)` und `vec3 octDecode(vec2)` (Oktaeder-Abbildung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int bytesPerPixel()` | Liefert die Bytes je Pixel der drei Ziele (ohne Tiefe). | – | Bytes je Pixel | – |
| `static float[] encodeOctahedral(float[] n)` | Kodiert eine Einheitsnormale als Oktaeder-Koordinate in `[-1, 1]²`. | `n`: Einheitsnormale `(x, y, z)` | Oktaeder-Koordinate `(u, v)` | – |
| `static float[] decodeOctahedral(float[] e)` | Dekodiert eine Oktaeder-Koordinate zur Einheitsnormale. | `e`: Oktaeder-Koordinate `(u, v)` | Einheitsnormale `(x, y, z)` | – |
| `static float[] pack(PbrLighting.Surface surface)` | Packt eine Oberfläche in die drei Ziele und liefert die quantisierten Kanalwerte (`RT0`: 10-Bit/2-Bit-UNORM, `RT1`/`RT2`: Halbfloat) in der Reihenfolge `RT0.rgba, RT1.rgba, RT2.rgba`. | `surface`: Oberfläche | `{@value #PACKED_FLOATS}` Werte | – |
| `static PbrLighting.Surface unpack(float[] packed)` | Entpackt die Kanalwerte der drei Ziele zur Oberfläche. | `packed`: `{@value #PACKED_FLOATS}` Werte wie von `pack` | Oberfläche | – |

## `GeometryClipmap`

```text
final class GeometryClipmap
```

Geometry-Clipmap-Ring-Buffer für Großwelt-Terrain (`#3836`). Verschachtelte quadratische Clipmap-Ebenen um die Kameraposition: Ebene `l` hat den Rasterabstand `baseSpacing · 2^l` und hält ein Fenster von `size × size` Samples (Höhe und Normale). Das Fenster einer Ebene ist auf Vielfache des doppelten Rasterabstands gerastet; dadurch liegt es konzentrisch in der nächstgröberen Ebene, und die Ringe (`ringInnerMin`/`ringInnerMax`) schließen lückenlos aneinander. Toroidales Update: Die Textur jeder Ebene ist ein Ring-Puffer: Sample `(ix, iz)` liegt im Texel `(ix mod size, iz mod size)`. Bewegt sich die Kamera, werden ausschließlich die neu eintretenden Streifen (L-Form, an den Texturkanten in bis zu vier Rechtecke zerlegt) berechnet und über `UploadSink` hochgeladen; alle übrigen Texel bleiben unangetastet an Ort und Stelle. Nur beim ersten Aufruf oder bei einem Sprung um mehr als ein Fenster wird eine Ebene vollständig neu gefüllt. Die Normale wird aus zentralen Differenzen der Quelle bestimmt (gespeichert als `(nx, nz)`, `ny = sqrt(1 − nx² − nz²)`). Der Shader greift mit `TOROIDAL_FETCH_GLSL` auf die Textur zu.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOROIDAL_FETCH_GLSL` | `String` | `"float clipmapHeight(sampler2D heights, ivec2 gridIndex, int size) { ivec2 t = ivec2(((gridIndex.x % size) + size) % size, ((gridIndex.y % size) + size) % size); return texelFetch(heights, t, 0).r; } "` | GLSL-Funktion für den toroidalen Zugriff auf eine Ebene: `gridIndex` ist der globale Sample-Index. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GeometryClipmap(int levels, int size, double baseSpacing, GeometryClipmap.HeightSource source)` | Erzeugt einen Clipmap-Satz (noch ohne Inhalt; der erste `update` füllt alle Ebenen). | `levels`: Anzahl der Ebenen (`1..24`)<br>`size`: Fenstergröße in Samples je Seite (ungerade, `>= 7`)<br>`baseSpacing`: Rasterabstand der feinsten Ebene in Metern (`> 0`)<br>`source`: Höhenquelle | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int levels()` | Anzahl der Ebenen. | – | Ebenen | – |
| `int size()` | Fenstergröße (Texturkante) je Ebene. | – | Samples je Seite | – |
| `double spacing(int level)` | Rasterabstand einer Ebene. | `level`: Ebene | Meter je Sample | – |
| `long windowMinX(int level)` | Kleinster globaler Sample-Index X des Fensters einer Ebene. | `level`: Ebene | Index | – |
| `long windowMinZ(int level)` | Kleinster globaler Sample-Index Z des Fensters einer Ebene. | `level`: Ebene | Index | – |
| `double[] ringInnerMin(int level)` | Linke Weltkante des Rings einer Ebene (Innenrand: das Fenster der nächstfeineren Ebene). | `level`: Ebene (`>= 1`) | `{x, z}` der inneren Ecke min in Metern | – |
| `double[] ringInnerMax(int level)` | Rechte Weltkante des Innenrands (Ecke max, Sample-Mitte des letzten Samples der feineren Ebene). | `level`: Ebene (`>= 1`) | `{x, z}` in Metern | – |
| `int texel(long index)` | Texel-Koordinate eines globalen Sample-Index (toroidale Adressierung). | `index`: globaler Index | `index mod size` | – |
| `int lastUploadedTexels()` | Anzahl der Texel, die der letzte `update`-Aufruf hochgeladen hat. | – | Texel (je Ebene einmal gezählt) | – |
| `int lastUploadedRects()` | Anzahl der Rechtecke des letzten `update`-Aufrufs. | – | Rechtecke | – |
| `int update(double camX, double camZ, GeometryClipmap.UploadSink sink)` | Zieht alle Fenster auf die Kameraposition nach und lädt nur die neu eintretenden Streifen hoch. | `camX`: Kamera X in Metern<br>`camZ`: Kamera Z in Metern<br>`sink`: Ziel der Streifen | Zahl der hochgeladenen Texel (alle Ebenen) | – |

## `GeometryClipmap.HeightSource`

```text
static interface GeometryClipmap.HeightSource
```

Quelle der Höhenwerte (z. B. Streaming-Heightmap oder prozedural).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float height(int level, long ix, long iz)` | Höhe eines Samples. | `level`: Ebene (`0` = feinste)<br>`ix`: globaler Sample-Index X auf dieser Ebene (Weltposition `ix · spacing(level)`)<br>`iz`: globaler Sample-Index Z | Höhe in Metern | – |

## `GeometryClipmap.UploadSink`

```text
static interface GeometryClipmap.UploadSink
```

Ziel der neu eintretenden Streifen (z. B. `GlGeometryClipmap`); wird synchron aufgerufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals)` | Nimmt ein Rechteck von Texeln einer Ebene entgegen. Das Rechteck umschließt nie die Texturkante. | `level`: Ebene<br>`texX`: Texel-X der linken Kante<br>`texZ`: Texel-Z der oberen Kante<br>`width`: Breite in Texeln<br>`height`: Höhe in Texeln<br>`heights`: Höhen, zeilenweise, mindestens `width · height` Werte (Array wird wiederverwendet)<br>`normals`: `(nx, nz)`-Paare, zeilenweise, mindestens `2 · width · height` Werte | – | – |

## `GerstnerOcean`

```text
final class GerstnerOcean
```

Überlagerte Gerstner-Wellen mit identischer Formel auf CPU und im Vertex-Shader sowie Schaummaske über die Jacobi-Determinante der Horizontalverschiebung (`#1727`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_WAVES` | `int` | `8` | Höchstzahl Wellen. |
| `VERTEX_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aGrid; uniform vec4 uWaveA[8]; uniform vec2 uWaveB[8]; uniform int uCount; uniform mat4 uViewProjection; out vec3 vWorld; out float vFoam; void main() { vec3 p = vec3(aGrid.x, 0.0, aGrid.y); float jxx = 1.0, jzz = 1.0, jxz = 0.0; for (int i = 0; i < uCount; ++i) { vec2 d = uWaveA[i].xy; float a = uWaveA[i].z; float k = uWaveA[i].w; float q = uWaveB[i].x; float theta = k * dot(d, aGrid) + uWaveB[i].y; float s = sin(theta), c = cos(theta); p += vec3(q * a * d.x * c, a * s, q * a * d.y * c); float w = q * a * k * s; jxx -= w * d.x * d.x; jzz -= w * d.y * d.y; jxz -= w * d.x * d.y; } vWorld = p; vFoam = clamp(-(jxx * jzz - jxz * jxz) * 4.0, 0.0, 1.0); gl_Position = uViewProjection * vec4(p, 1.0); } "` | Vertex-Shader: Eingang Gitterpunkt (x, z), Ausgänge `vWorld` und `vFoam`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GerstnerOcean(List<GerstnerOcean.Wave> waves)` | Erzeugt das Wellenfeld. | `waves`: 1 bis 8 Wellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double sampleWaveHeight(double x, double z, double time)` | Wasserhöhe an einem Weltpunkt: kehrt die Horizontalverschiebung per Newton-Verfahren um. Eindeutig, solange die Wellen nicht überschlagen (Summe aus `Q·A·k` kleiner 1). | `x`: Weltposition x<br>`z`: Weltposition z<br>`time`: Zeit | Höhe | – |
| `double jacobian(double x0, double z0, double time)` | Jacobi-Determinante am Gitterpunkt; negativ = Wellenkamm überschlägt (Schaum). | `x0`: Gitterpunkt x<br>`z0`: Gitterpunkt z<br>`time`: Zeit | Determinante | – |
| `void apply(int program, double time)` | Setzt die Wellen-Uniforms des gebundenen Programms aus `VERTEX_GLSL`. | `program`: Programm<br>`time`: Zeit | – | – |

## `GerstnerOcean.Wave`

```text
static final record GerstnerOcean.Wave
```

Eine gerichtete Welle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dirX` | `double` | Richtung x |
| `dirZ` | `double` | Richtung z |
| `amplitude` | `double` | Amplitude |
| `wavelength` | `double` | Wellenlänge |
| `steepness` | `double` | Anteil Q der Horizontalverschiebung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Wave(double dirX, double dirZ, double amplitude, double wavelength, double steepness)` | – | `dirX`<br>`dirZ`<br>`amplitude`<br>`wavelength`<br>`steepness` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double dirX()` | – | – | – | – |
| `double dirZ()` | – | – | – | – |
| `double amplitude()` | – | – | – | – |
| `double wavelength()` | – | – | – | – |
| `double steepness()` | – | – | – | – |

## `GetUpPoseMatcher`

```text
final class GetUpPoseMatcher
```

Auswahl der passenden Aufsteh-Animation nach einer Ragdoll-Phase (`#4859`). Bestimmt aus der Weltorientierung eines Referenz-Bones (z. B. Becken oder Brust), ob der Charakter auf dem Rücken (`LyingOrientation#FACE_UP`) oder auf dem Bauch (`LyingOrientation#FACE_DOWN`) liegt, wählt den zugehörigen Aufsteh-Clip samt horizontaler Ausrichtungsdrehung (`alignYaw`) und blendet die Aufsteh-Animation sprungsicher aus der Ragdoll-Pose ein.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GetUpPoseMatcher(SkeletonAsset skeleton, String referenceBone, PoseSource faceUpClip, PoseSource faceDownClip)` | Erzeugt einen Matcher mit lokaler Vorwärtsachse `+Z` und lokaler Oben-Achse `+Y`. | `skeleton`: Skelett<br>`referenceBone`: Name des Becken- oder Brust-Bones<br>`faceUpClip`: Aufsteh-Clip aus Rückenlage<br>`faceDownClip`: Aufsteh-Clip aus Bauchlage | `IllegalArgumentException`: bei unbekanntem Bone oder unpassender Bone-Anzahl |
| `GetUpPoseMatcher(SkeletonAsset skeleton, String referenceBone, float localForwardX, float localForwardY, float localForwardZ, float localUpX, float localUpY, float localUpZ, PoseSource faceUpClip, PoseSource faceDownClip)` | Erzeugt einen Matcher mit frei wählbaren lokalen Bezugsachsen des Referenz-Bones. | `skeleton`: Skelett<br>`referenceBone`: Name des Becken- oder Brust-Bones<br>`localForwardX`: lokale Vorderseiten-Achse X (Brust/Blick)<br>`localForwardY`: lokale Vorderseiten-Achse Y<br>`localForwardZ`: lokale Vorderseiten-Achse Z<br>`localUpX`: lokale Rumpf-Längsachse X (Richtung Kopf)<br>`localUpY`: lokale Rumpf-Längsachse Y<br>`localUpZ`: lokale Rumpf-Längsachse Z<br>`faceUpClip`: Aufsteh-Clip aus Rückenlage<br>`faceDownClip`: Aufsteh-Clip aus Bauchlage | `IllegalArgumentException`: bei unbekanntem Bone, Nullachse oder unpassender Bone-Anzahl |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GetUpPoseMatcher.LyingOrientation detectOrientation(PoseBuffer ragdollPose, int poseIndex)` | Ermittelt die Liegelage (Bauch oder Rücken) aus der gegebenen Ragdoll-Pose. | `ragdollPose`: Ragdoll-Pose<br>`poseIndex`: Pose-Index | `LyingOrientation#FACE_UP` oder `LyingOrientation#FACE_DOWN` | – |
| `GetUpPoseMatcher.MatchResult selectGetUp(PoseBuffer ragdollPose, int poseIndex, float blendDuration)` | Wählt die passende Aufsteh-Animation samt horizontalem Ausrichtungswinkel. | `ragdollPose`: Ragdoll-Pose<br>`poseIndex`: Pose-Index<br>`blendDuration`: Einblenddauer in Sekunden (&ge; 0) | Auswahl-Ergebnis | `IllegalArgumentException`: bei negativer Einblenddauer |
| `void sampleBlended(PoseBuffer ragdollPose, int ragdollIndex, GetUpPoseMatcher.MatchResult match, float time, PoseBuffer out, int outIndex)` | Tastet die gewählte Aufsteh-Animation ab und blendet sie per Smoothstep aus der Ragdoll-Pose ein. | `ragdollPose`: eingefrorene Ragdoll-Pose am Übergangsbeginn<br>`ragdollIndex`: Pose-Index in `ragdollPose`<br>`match`: Auswahl aus `selectGetUp`<br>`time`: Zeit seit Beginn des Aufstehens in Sekunden (&ge; 0)<br>`out`: Zielpuffer<br>`outIndex`: Pose-Index in `out` | – | – |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |

## `GetUpPoseMatcher.LyingOrientation`

```text
static final enum GetUpPoseMatcher.LyingOrientation
```

Erkannte Liegelage nach einem Sturz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FACE_UP` | Vorderseite zeigt nach oben (Rückenlage). |
| `FACE_DOWN` | Vorderseite zeigt nach unten (Bauchlage). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GetUpPoseMatcher.LyingOrientation[] values()` | – | – | – | – |
| `static GetUpPoseMatcher.LyingOrientation valueOf(String name)` | – | `name` | – | – |

## `GetUpPoseMatcher.MatchResult`

```text
static final record GetUpPoseMatcher.MatchResult
```

Ergebnis der Aufsteh-Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `orientation` | `GetUpPoseMatcher.LyingOrientation` | erkannte Liegelage |
| `clip` | `PoseSource` | ausgewählter Aufsteh-Clip |
| `alignYaw` | `float` | empfohlene horizontale Ausrichtung (Yaw) in Radiant |
| `blendDuration` | `float` | Einblenddauer in Sekunden (&ge; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MatchResult(GetUpPoseMatcher.LyingOrientation orientation, PoseSource clip, float alignYaw, float blendDuration)` | – | `orientation`<br>`clip`<br>`alignYaw`<br>`blendDuration` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GetUpPoseMatcher.LyingOrientation orientation()` | – | – | – | – |
| `PoseSource clip()` | – | – | – | – |
| `float alignYaw()` | – | – | – | – |
| `float blendDuration()` | – | – | – | – |

## `GlfwCursorAnimator`

```text
final class GlfwCursorAnimator
```

Taktgeber für einen animierten Hardware-Mauszeiger (`#1594`). Die Frame-Auswahl hängt nur von der Zeit ab und nicht von der Spiel-Framerate. Der Mauszeiger wird im Takt des Monitors aktualisiert, auch wenn die Spiel-Schleife im Idle-Modus gedrosselt ist. Das eigentliche GLFW-Hochladen des Cursor-Bildes (glfwCreateCursor und glfwSetCursor auf dem Hauptthread) ist noch nicht gebaut.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwCursorAnimator(int frameCount, double framesPerSecond)` | Erzeugt einen Taktgeber für ein Sprite-Sheet. | `frameCount`: Anzahl der Frames, positiv<br>`framesPerSecond`: Abspielrate in Frames pro Sekunde, positiv | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int frameAt(long nanos)` | Frame-Index zu einem Zeitpunkt. | `nanos`: Zeitpunkt in Nanosekunden, nicht negativ | Frame-Index im Bereich `[0, frameCount)` | – |
| `static boolean shouldUpdate(long nowNanos, long lastUpdateNanos, long monitorPeriodNanos)` | Gibt an, ob der Mauszeiger im Monitortakt neu gesetzt werden soll. | `nowNanos`: aktueller Zeitpunkt in Nanosekunden<br>`lastUpdateNanos`: Zeitpunkt des letzten Setzens in Nanosekunden<br>`monitorPeriodNanos`: Dauer eines Monitor-Refresh in Nanosekunden, positiv | `true`, wenn seit dem letzten Setzen mindestens ein Monitor-Refresh vergangen ist | – |

## `GlfwWindow`

```text
final class GlfwWindow
```

Object-oriented wrapper around a native GLFW window handle and its OpenGL 3.3 Core context. Tracks both logical window coordinates and physical framebuffer pixel dimensions (important on Retina/HiDPI displays) and preserves per-window `GLCapabilities` across dual-window context switches.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwWindow(long handle, String title, int windowWidth, int windowHeight)` | Wraps an already created native GLFW window handle. | `handle`: native GLFW window pointer (must not be `0L`)<br>`title`: initial window title (non-null)<br>`windowWidth`: requested initial window width in screen coordinates<br>`windowHeight`: requested initial window height in screen coordinates | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void makeCurrent()` | Makes this window's OpenGL context current on the calling thread and binds or initializes its `GLCapabilities`. | – | – | – |
| `void swapBuffers()` | Swaps the front and back buffers for this window. | – | – | – |
| `boolean shouldClose()` | Returns whether the user or OS has requested closing this window. | – | `true` if the window close flag is set | – |
| `void setShouldClose(boolean close)` | Sets or clears the GLFW window close flag. | `close`: `true` to request close | – | – |
| `void setTitle(String title)` | Updates the native window title bar text. | `title`: new title string (must not be `null`) | – | – |
| `void setTitleFilter(UnaryOperator<String> filter)` | Setzt einen Filter, der den Titel vor der Übergabe an die Titelleiste umschreibt (`#1385`). Der gespeicherte Titel bleibt unverändert. | `filter`: Filter, nicht `null`; `UnaryOperator#identity()` schaltet ihn aus | – | – |
| `void setVsync(boolean vsync)` | Enables or disables vertical synchronization (swap interval `1` or `0`) on this window's OpenGL context, making the context current first if necessary. | `vsync`: `true` to synchronize buffer swaps with display refresh | – | – |
| `void pollFramebufferSize()` | Queries GLFW directly for the current window size (screen coordinates) and framebuffer size (physical drawable pixels). | – | – | – |
| `void show()` | Shows the window if currently hidden. | – | – | – |
| `void hide()` | Hides the window without destroying its OpenGL context. | – | – | – |
| `void focus()` | Requests OS input focus for this window. | – | – | – |
| `void setContentScaleListener(BiConsumer<Float, Float> listener)` | Registriert einen Empfänger für GLFW-Content-Scale-Änderungen (`#5430`). | `listener`: Callback mit `(scaleX, scaleY)` oder `null` zum Entfernen | – | – |
| `void destroy()` | Releases GLFW size callbacks and destroys the native window handle. Safe to invoke multiple times. | – | – | – |
| `long getHandle()` | Returns the native GLFW window handle. | – | native GLFW window handle, or `0L` after `destroy()` | – |
| `String getTitle()` | Returns the current window title. | – | current window title | – |
| `int getWindowWidth()` | Returns the window width in screen coordinates. | – | window width in screen coordinates | – |
| `int getWindowHeight()` | Returns the window height in screen coordinates. | – | window height in screen coordinates | – |
| `int getFramebufferWidth()` | Returns the physical drawable framebuffer width in pixels. | – | physical drawable framebuffer width in pixels | – |
| `int getFramebufferHeight()` | Returns the physical drawable framebuffer height in pixels. | – | physical drawable framebuffer height in pixels | – |
| `GLCapabilities getGlCapabilities()` | Returns the cached LWJGL `GLCapabilities` for this window. | – | cached LWJGL `GLCapabilities` for this window's context, or `null` | – |
| `boolean isVsync()` | Returns whether VSync is enabled. | – | `true` if VSync was enabled via `setVsync(boolean)` | – |
| `void setWindowMode(GlfwWindow.WindowMode mode, int monitorIndex, int windowedW, int windowedH)` | Switches this window between `WindowMode#WINDOWED`, `WindowMode#BORDERLESS_FULLSCREEN`, and `WindowMode#EXCLUSIVE_FULLSCREEN` on the selected monitor index. | `mode`: target `WindowMode` (must not be `null`)<br>`monitorIndex`: zero-based monitor index (clamped safely to connected monitors)<br>`windowedW`: fallback width when restoring `WindowMode#WINDOWED`<br>`windowedH`: fallback height when restoring `WindowMode#WINDOWED` | – | – |
| `GlfwWindow.WindowMode getWindowMode()` | Returns the current `WindowMode`. | – | current `WindowMode` | – |
| `int getMonitorIndex()` | Returns the target monitor index configured for fullscreen modes. | – | zero-based monitor index | – |
| `boolean isDestroyed()` | Returns whether this window has already been destroyed. | – | `true` if this window has already been destroyed | – |

## `GlfwWindow.WindowMode`

```text
static final enum GlfwWindow.WindowMode
```

Display presentation mode for a native GLFW window.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWED` | Standard decorated resizable desktop window. |
| `BORDERLESS_FULLSCREEN` | Borderless full-screen window matching the monitor's video mode resolution for fast task switching. |
| `EXCLUSIVE_FULLSCREEN` | Exclusive full-screen mode bound to a specific GLFW monitor handle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlfwWindow.WindowMode[] values()` | – | – | – | – |
| `static GlfwWindow.WindowMode valueOf(String name)` | – | `name` | – | – |

## `GlGeometryClipmap`

```text
final class GlGeometryClipmap implements GeometryClipmap.UploadSink, AutoCloseable
```

OpenGL-Texturen einer `GeometryClipmap` (`#3836`): je Ebene eine `R32F`-Höhentextur und eine `RG32F`-Normalentextur (nx, nz) der Kantenlänge `GeometryClipmap#size()`, die als toroidale Ring-Puffer per `glTexSubImage2D` nur an den neu eintretenden Streifen beschrieben werden. Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlGeometryClipmap(int levels, int size)` | Legt die Texturen für alle Ebenen an. | `levels`: Anzahl der Ebenen<br>`size`: Texturkante je Ebene | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int heightTexture(int level)` | Höhentextur einer Ebene. | `level`: Ebene | GL-Textur-ID (`R32F`) | – |
| `int normalTexture(int level)` | Normalentextur einer Ebene. | `level`: Ebene | GL-Textur-ID (`RG32F`, nx und nz) | – |
| `void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals)` | – | `level`<br>`texX`<br>`texZ`<br>`width`<br>`height`<br>`heights`<br>`normals` | – | – |
| `void close()` | – | – | – | – |

## `GlHeightmapNormalBaker`

```text
final class GlHeightmapNormalBaker implements AutoCloseable
```

GPU-Normal- und Tangent-Map-Generator für Terrain-Kacheln (`#3834`). Die R16-Höhenkarte wird als `GL_R16`-Textur (vom GL auf `[0, 1]` normalisiert) hochgeladen; ein Vollbild-Fragment-Pass mit Sobel-Filter (`HeightmapNormals`) schreibt Normalen `(nx, nz)` und Tangenten `(tx, ty)` in zwei `RG16F`-Ziele. Weil die 16-Bit-Höhen ohne Zwischenquantisierung (kein 8-Bit-Schritt) in 32-Bit-Gleitkomma gefiltert werden, zeigen die Normalen keine Treppen. Auf OpenGL 4.1 (macOS) gibt es keine Compute-Shader; der Fragment-Pass ist deshalb die äquivalente GPGPU-Umsetzung, ein echter Compute-Pfad (GL ≥ 4.3) ist nicht implementiert. Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlHeightmapNormalBaker()` | Kompiliert den Bake-Shader. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int uploadR16(ByteBuffer raw, int width, int height)` | Lädt rohe R16-Daten als `GL_R16`-Textur hoch (das GL normalisiert auf `[0, 1]`). | `raw`: `width · height · 2` Bytes ab `position()`, Byte-Reihenfolge der Plattform (little-endian)<br>`width`: Breite<br>`height`: Höhe | Textur-ID | – |
| `int uploadFloat(FloatBuffer heights, int width, int height)` | Lädt Gleitkomma-Höhen (z. B. aus EXR) als `R32F`-Textur hoch. | `heights`: `width · height` Werte<br>`width`: Breite<br>`height`: Höhe | Textur-ID | – |
| `GlHeightmapNormalBaker.Result bake(int heightTexture, int width, int height, double spacing, double heightScale)` | Backt Normal- und Tangent-Map einer Höhentextur. Der Aufruf ändert Framebuffer-Bindung und Viewport; die Bindungen werden nicht wiederhergestellt. | `heightTexture`: `GL_R16`- oder `R32F`-Textur aus `uploadR16`/`uploadFloat`<br>`width`: Breite<br>`height`: Höhe<br>`spacing`: Sample-Abstand in Metern<br>`heightScale`: Höhe in Metern, die dem Texturwert `1.0` entspricht | die beiden neu angelegten Zieltexturen (Besitz beim Aufrufer) | – |
| `void close()` | – | – | – | – |

## `GlHeightmapNormalBaker.Result`

```text
static final record GlHeightmapNormalBaker.Result
```

Ergebnis eines Bake-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `normalTexture` | `int` | `RG16F`-Textur mit `(nx, nz)` |
| `tangentTexture` | `int` | `RG16F`-Textur mit `(tx, ty)` |
| `width` | `int` | Breite in Texeln |
| `height` | `int` | Höhe in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int normalTexture, int tangentTexture, int width, int height)` | – | `normalTexture`<br>`tangentTexture`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int normalTexture()` | – | – | – | – |
| `int tangentTexture()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `GlInstancedBucketBackend`

```text
final class GlInstancedBucketBackend implements IndirectCountSubmitter.Backend, AutoCloseable
```

OpenGL-4.1-Ersatz für `IndirectCountSubmitter.Backend` (`#4651`). OpenGL 4.1 kennt weder Compute-Shader noch Indirect-Count. Deshalb zeichnet jeder Bucket mit einem `glDrawElementsInstanced` alle seine Objekte; das Frustum-Culling läuft im Vertex-Shader auf der GPU (verworfene Instanzen degenerieren). Command- und Zähler-Puffer werden nicht benutzt, es gibt kein Readback. Die Objekte liegen in Slot-Reihenfolge des Submitters im Instanzpuffer. Jede Instanz ist ein Quad mit halber Kantenlänge `radius`. Alle Methoden verlangen einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlInstancedBucketBackend(float[][] colors)` | Erzeugt Shader, Quad-Geometrie und Instanzpuffer. | `colors`: RGBA je Material-Bucket | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(float[] spheres)` | Lädt die Objekt-Kugeln in Slot-Reihenfolge (`IndirectCountSubmitter#firstSlot`). | `spheres`: `x, y, z, radius` je Slot | – | – |
| `void setCamera(float[] viewProjection, float[] planes)` | Setzt Kamera und Frustum. | `viewProjection`: Matrix, spaltenweise<br>`planes`: sechs Ebenen `nx, ny, nz, d` | – | – |
| `void bindMaterial(int bucket)` | – | `bucket` | – | – |
| `void drawIndexedIndirectCount(long commandByteOffset, long countByteOffset, int maxDrawCount, int stride)` | – | `commandByteOffset`<br>`countByteOffset`<br>`maxDrawCount`<br>`stride` | – | – |
| `int drawCalls()` | Anzahl ausgeführter GL-Draw-Aufrufe seit Erzeugung. | – | Draw-Aufrufe | – |
| `void close()` | – | – | – | – |

## `GlParticleDevice`

```text
final class GlParticleDevice implements ParticleDevice
```

OpenGL-4.1-Gerät für die GPU-Partikel aus `vfx` (`#1441`, `#4842`): Transform-Feedback mit zwei getauschten Puffersätzen (`posAge`, `velInvLife`) und `glDrawArraysIndirect`; tote Plätze verwirft der Vertex-Shader durch Clipping. `dispatch` und `draw` sind allokationsfrei. Alle Methoden brauchen einen aktuellen GL-Kontext; Blending und Ziel-Framebuffer wählt der Aufrufer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlParticleDevice()` | Erstellt das Gerät (GL-Objekte entstehen in `create`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void create(String updateShader, int slots)` | – | `updateShader`<br>`slots` | – | – |
| `void dispatch(float dt, int spawnStart, int spawnCount, int seed)` | – | `dt`<br>`spawnStart`<br>`spawnCount`<br>`seed` | – | – |
| `void draw()` | – | – | – | – |
| `void readPositionAge(float[] out)` | – | `out` | – | – |
| `void close()` | – | – | – | – |

## `GlResourceAuditor`

```text
final class GlResourceAuditor
```

Debug OpenGL resource lifecycle tracker and GPU pass timer auditor. Records allocated VAO, VBO, FBO, Texture, and Shader handles to guarantee zero leaks after shutdown, and stores per-pass timing measurements with safe `0.0 ms` headless fallback.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlResourceAuditor()` | Creates a new `GlResourceAuditor`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordCreate(GlResourceAuditor.ResourceKind kind)` | Records creation of a GPU resource. | `kind`: resource category | – | – |
| `void recordDispose(GlResourceAuditor.ResourceKind kind)` | Records disposal of a GPU resource. | `kind`: resource category | – | – |
| `int getTotalActiveResources()` | Returns total un-disposed GPU handles across all categories. | – | total live resource count | – |
| `int getActiveCount(GlResourceAuditor.ResourceKind kind)` | Returns active resource count for a specific category. | `kind`: resource category | active resource count | – |
| `void recordPassTimingMs(String passName, double millis)` | Records GPU/CPU timing duration in milliseconds for a named render pass (defaults safely to 0.0 ms). | `passName`: render pass identifier<br>`millis`: duration in milliseconds | – | – |
| `double getPassTimingMs(String passName)` | Returns recorded render pass duration in milliseconds (`0.0` fallback if unavailable). | `passName`: pass name | duration in milliseconds | – |
| `Map<String, Double> getAllPassTimingsMs()` | Returns unmodifiable snapshot of all pass timings. | – | pass timing map in milliseconds | – |
| `void reset()` | Resets all resource counters and pass timings. | – | – | – |
| `boolean isEnabled()` | Returns whether auditing is enabled. | – | `true` if enabled | – |
| `void setEnabled(boolean enabled)` | Enables or disables tracking. | `enabled`: `true` to enable tracking | – | – |

## `GlResourceAuditor.ResourceKind`

```text
static final enum GlResourceAuditor.ResourceKind
```

OpenGL resource categories tracked by `GlResourceAuditor`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VAO` | Vertex array object. |
| `VBO` | Vertex buffer object. |
| `FBO` | Offscreen framebuffer object. |
| `TEXTURE` | 2D texture handle. |
| `SHADER` | Linked shader program. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlResourceAuditor.ResourceKind[] values()` | – | – | – | – |
| `static GlResourceAuditor.ResourceKind valueOf(String name)` | – | `name` | – | – |

## `GlSpriteIndirectBackend`

```text
final class GlSpriteIndirectBackend implements MultiDrawIndirectBatcher.IndirectDrawBackend, AutoCloseable
```

Echtes OpenGL-4.1-Backend des `MultiDrawIndirectBatcher` (`#1425`) für Treiber ohne GL 4.3+ (macOS: OpenGL 4.1 Core). Abbildung der GL-4.6-Bausteine auf GL 4.1: • Persistent gemappter Triple-Buffer: die Batcher-Ringpuffer liegen im CPU-Speicher; pro Bucket wird der geschriebene Instanzbereich per `glMapBufferRange(GL_MAP_UNSYNCHRONIZED_BIT | GL_MAP_INVALIDATE_RANGE_BIT)` in denselben Offset des GL-Ringpuffers kopiert. Die Synchronisation übernehmen wie bei persistenter Abbildung die Fences (`glFenceSync`/`glClientWaitSync`) je Ringsegment. • SSBO + `gl_BaseInstance`: Instanzattribute mit `glVertexAttribDivisor(…, 1)`, deren Zeiger je Bucket auf `baseInstance` gesetzt wird. • `glMultiDrawArraysIndirect`: genau ein `glDrawArraysIndirect` (GL 4.0) je Bucket aus dem `GL_DRAW_INDIRECT_BUFFER` (Command mit `baseInstance = 0`, wie GL 4.1 verlangt). • `GL_TEXTURE_2D_ARRAY`-Indirektion: unverändert, die Ebene steht in den Instanzdaten. Alle Methoden verlangen einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 410 core layout(location = 0) in vec4 aRect; layout(location = 1) in vec4 aParams; uniform mat4 uProjection; out vec2 vUv; flat out float vLayer; out vec4 vColor; void main() { vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)); vec2 local = (corner - 0.5) * aRect.zw; float c = cos(aParams.x); float sn = sin(aParams.x); vec2 rotated = vec2(c * local.x - sn * local.y, sn * local.x + c * local.y); vec2 world = aRect.xy + aRect.zw * 0.5 + rotated; vUv = corner; vLayer = aParams.y; vColor = unpackUnorm4x8(floatBitsToUint(aParams.z)); gl_Position = uProjection * vec4(world, aParams.w, 1.0); } "` | GLSL-4.10-Vertex-Shader: Instanzdaten als Attribute mit Divisor 1, Ecke aus `gl_VertexID`. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 410 core uniform sampler2DArray uTextures; in vec2 vUv; flat in float vLayer; in vec4 vColor; out vec4 fragColor; void main() { fragColor = texture(uTextures, vec3(vUv, vLayer)) * vColor; } "` | GLSL-4.10-Fragment-Shader mit `sampler2DArray`-Indirektion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlSpriteIndirectBackend(int maxMaterials)` | Erzeugt das Backend mit Shader und VAO. | `maxMaterials`: maximale Material-Buckets (wie beim Batcher) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMaterialTextureArray(int material, int textureArray)` | Ordnet einem Material-Bucket sein `GL_TEXTURE_2D_ARRAY` zu. | `material`: Bucket-ID des Batchers<br>`textureArray`: GL-Name des Textur-Arrays | – | – |
| `void setProjection(float[] columnMajor)` | Setzt die Projektionsmatrix (spaltenweise). | `columnMajor`: 16 Werte | – | – |
| `ByteBuffer mapPersistentBuffer(int bytes, String kind)` | – | `bytes`<br>`kind` | – | – |
| `void waitForSlot(int slot)` | – | `slot` | – | – |
| `void bindMaterial(int material)` | – | `material` | – | – |
| `void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount)` | – | `material`<br>`commandByteOffset`<br>`drawCount` | – | – |
| `void fenceSlot(int slot)` | – | `slot` | – | – |
| `int drawCalls()` | Liefert die GL-Draw-Calls des laufenden/letzten Frames. | – | Anzahl | – |
| `int totalDrawCalls()` | Liefert alle bisher abgesetzten GL-Draw-Calls. | – | Anzahl | – |
| `int fenceWaits()` | Liefert, wie oft auf die Fence eines Ringsegments gewartet wurde. | – | Anzahl | – |
| `void close()` | – | – | – | – |

## `GlStateTracker`

```text
final class GlStateTracker
```

State-Cache (`#1505`): gibt `glUseProgram`-, `glBindFramebuffer`- und Blend-Aufrufe nur bei tatsächlicher Änderung weiter. Wer am Tracker vorbei GL aufruft, muss `invalidate()` aufrufen; beim Löschen von Objekten `programDeleted`/`framebufferDeleted` melden (IDs werden wiederverwendet).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlStateTracker(GlStateTracker.Calls calls)` | Erzeugt einen Tracker. | `calls`: Ziel der Aufrufe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlStateTracker.Calls openGl()` | Liefert die echten GL-Aufrufe. | – | GL-Backend | – |
| `void useProgram(int id)` | Wählt ein Programm. | `id`: Programm | – | – |
| `void bindFramebuffer(int fbo)` | Bindet ein Framebuffer-Objekt. | `fbo`: FBO | – | – |
| `void blend(boolean enabled)` | Schaltet Blending. | `enabled`: an/aus | – | – |
| `void blendFunc(int src, int dst)` | Setzt die Blend-Faktoren. | `src`: Quellfaktor<br>`dst`: Zielfaktor | – | – |
| `void invalidate()` | Vergisst den gesamten Zustand. | – | – | – |
| `void programDeleted(int id)` | Meldet ein gelöschtes Programm. | `id`: Programm | – | – |
| `void framebufferDeleted(int fbo)` | Meldet ein gelöschtes FBO. | `fbo`: FBO | – | – |
| `long requestedCalls()` | Angeforderte Aufrufe. | – | Anzahl | – |
| `long issuedCalls()` | Ausgeführte Aufrufe. | – | Anzahl | – |

## `GlStateTracker.Calls`

```text
static interface GlStateTracker.Calls
```

Die tatsächlich ausgeführten GL-Aufrufe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void useProgram(int program)` | `glUseProgram`. | `program`: Programm | – | – |
| `void bindFramebuffer(int fbo)` | `glBindFramebuffer(GL_FRAMEBUFFER, …)`. | `fbo`: FBO | – | – |
| `void blend(boolean enabled)` | `glEnable/glDisable(GL_BLEND)`. | `enabled`: an/aus | – | – |
| `void blendFunc(int source, int destination)` | `glBlendFunc`. | `source`: Quellfaktor<br>`destination`: Zielfaktor | – | – |

## `GlTerrainSplatMaterial`

```text
final class GlTerrainSplatMaterial implements AutoCloseable
```

OpenGL-Material für das 8-Layer-Splatmap-Height-Blending (`#3835`): kompiliert `TerrainSplatBlender#VERTEX_SHADER_GLSL`/`TerrainSplatBlender#FRAGMENT_SHADER_GLSL` und bindet die Texturen (`GL_TEXTURE_2D_ARRAY` für Albedo+Höhe und Normal/Roughness/AO, zwei Splat-Texturen) samt Uniforms. Die Geometrie liefert der Aufrufer mit `vec3`-Position (Attribut 0) und `vec3`-Normale (Attribut 1). Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlTerrainSplatMaterial()` | Kompiliert und linkt das Material. | – | `IllegalStateException`: bei Shader-Fehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(int albedoHeightArray, int normalArray, int splat0, int splat1, float[] layerScales, float depth, float terrainWidth, float terrainDepth, float[] viewProj, float[] camPos, float[] light, int outputMode)` | Aktiviert das Programm, bindet die Texturen auf die Einheiten 0–3 und setzt alle Uniforms. | `albedoHeightArray`: `GL_TEXTURE_2D_ARRAY` (RGBA8: Albedo + Höhe)<br>`normalArray`: `GL_TEXTURE_2D_ARRAY` (RGBA8: Normal xy, Roughness, AO)<br>`splat0`: `RGBA8`-Textur der Schichten 0–3<br>`splat1`: `RGBA8`-Textur der Schichten 4–7<br>`layerScales`: acht Kachelfaktoren (Wiederholungen je Meter)<br>`depth`: Übergangstiefe des Height-Blendings<br>`terrainWidth`: Terrain-Ausdehnung X in Metern (Splat-UV)<br>`terrainDepth`: Terrain-Ausdehnung Z in Metern<br>`viewProj`: View-Projection-Matrix (16 Floats, spaltenweise)<br>`camPos`: Kameraposition (3 Floats)<br>`light`: Richtung zum Licht (3 Floats)<br>`outputMode`: `0` PBR-beleuchtet, `1` Albedo, `2`/`3` Mischgewichte | – | – |
| `void close()` | – | – | – | – |

## `GltfAccessor`

```text
final class GltfAccessor
```

Typisierte Sicht auf einen glTF-Accessor (`#5633`, `#5634`). Die Daten bleiben in einem direkten (bei Dateien gemappten) `ByteBuffer`; Elemente werden erst beim Zugriff gelesen. Nur Sparse-Accessoren und Accessoren ohne BufferView besitzen einen eigenen, dicht gepackten Off-Heap-Puffer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BYTE` | `int` | `5120` | glTF-componentType `BYTE`. |
| `UNSIGNED_BYTE` | `int` | `5121` | glTF-componentType `UNSIGNED_BYTE`. |
| `SHORT` | `int` | `5122` | glTF-componentType `SHORT`. |
| `UNSIGNED_SHORT` | `int` | `5123` | glTF-componentType `UNSIGNED_SHORT`. |
| `UNSIGNED_INT` | `int` | `5125` | glTF-componentType `UNSIGNED_INT`. |
| `FLOAT` | `int` | `5126` | glTF-componentType `FLOAT`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer view()` | Liefert den Puffer des BufferViews (Little Endian). Accessoren desselben Views teilen sich dieses Objekt. | – | direkter Puffer | – |
| `ByteBuffer slice()` | Liefert nur den von diesem Accessor belegten Ausschnitt (ohne Kopie). | – | direkter Ausschnitt | – |
| `int offset()` | Liefert den Byte-Offset des ersten Elements in `view()`. | – | Offset | – |
| `int stride()` | Liefert den Byte-Abstand zweier Elemente. | – | Stride | – |
| `int componentType()` | Liefert den componentType (identisch zur GL-Typkonstante). | – | componentType | – |
| `int components()` | Liefert die Komponenten je Element. | – | Komponenten | – |
| `int count()` | Liefert die Elementanzahl. | – | Anzahl | – |
| `boolean normalized()` | Gibt an, ob Ganzzahlen normalisiert zu lesen sind. | – | `normalized` | – |
| `float getFloat(int element, int component)` | Liest eine Komponente als Float (inklusive Normalisierung). | `element`: Elementindex<br>`component`: Komponentenindex | Wert | – |
| `int getInt(int element, int component)` | Liest eine Ganzzahl-Komponente (Indizes, Gelenke). | `element`: Elementindex<br>`component`: Komponentenindex | Wert | – |
| `float[] toFloats()` | Kopiert alle Werte in ein Float-Array (Heap-Kopie). | – | `count * components` Werte | – |

## `GltfGpuMesh`

```text
final class GltfGpuMesh implements AutoCloseable
```

GPU-Puffer eines glTF-Meshes (`#5634`): Jeder BufferView wird ohne Zwischenkopie direkt aus dem gemappten Speicher per `glBufferData` hochgeladen; die Accessoren werden zu Attributzeigern (inklusive Stride). Braucht einen aktuellen OpenGL-3.3-Kontext. Attribut-Locations: 0 `POSITION`, 1 `NORMAL`, 2 `TEXCOORD_0`, 3 `COLOR_0`, 4 `JOINTS_0` (ganzzahlig), 5 `WEIGHTS_0`, 6 `TANGENT`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GltfGpuMesh(GltfModel model, int mesh)` | Lädt ein Mesh hoch. | `model`: Modell<br>`mesh`: Mesh-Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int primitiveCount()` | Liefert die Anzahl der Primitive. | – | Primitive | – |
| `int material(int primitive)` | Liefert den Materialindex eines Primitivs. | `primitive`: Primitiv | Materialindex oder -1 | – |
| `void draw(int primitive)` | Zeichnet ein Primitiv mit dem aktuell gebundenen Programm. | `primitive`: Primitiv | – | – |
| `long uploadedBytes()` | Liefert die hochgeladene Datenmenge. | – | Bytes | – |
| `List<Integer> bufferIds()` | Liefert die GL-Puffer in Erzeugungsreihenfolge (für Readback-Prüfungen). | – | Puffernamen | – |
| `void close()` | – | – | – | – |

## `GltfImporter`

```text
final class GltfImporter
```

glTF-2.0-Importer (`#5633`) für `.gltf` (externe oder `data:`-Puffer) und `.glb`. Dateien werden gemappt; BIN-Chunk und externe Puffer bleiben Off-Heap, Accessoren sind Sichten darauf (`#5634`). Auf den Heap gelangen nur JSON, Struktur und Animationsschlüssel. Das Mapping wird vom Garbage Collector freigegeben (Java 21 bietet ohne Preview kein deterministisches Unmapping).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GltfModel load(Path file)` | Importiert eine Datei. | `file`: `.gltf` oder `.glb` | Modell | `IOException`: wenn die Datei nicht lesbar ist<br>`IllegalArgumentException`: bei ungültigem Inhalt oder nicht unterstützten Pflicht-Erweiterungen |
| `static GltfModel load(byte[] content, GltfImporter.Resolver external)` | Importiert ein Modell aus dem Speicher, etwa aus einem Archiv oder auf Plattformen ohne Dateisystem. | `content`: Inhalt einer `.gltf`- oder `.glb`-Datei<br>`external`: Zugriff auf externe Puffer und Bilder | Modell | `IOException`: wenn eine verwiesene Datei nicht lesbar ist<br>`IllegalArgumentException`: bei ungültigem Inhalt oder nicht unterstützten Pflicht-Erweiterungen |

## `GltfImporter.Resolver`

```text
static interface GltfImporter.Resolver
```

Liefert Dateien, auf die ein Modell verweist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(String relativePath)` | Liest eine Datei neben dem Modell. | `relativePath`: geprüfter Pfad relativ zum Modellordner, ohne `..` | Inhalt | `IOException`: wenn die Datei nicht lesbar ist |

## `GltfMaterialExtensions`

```text
final record GltfMaterialExtensions
```

Daten der glTF-Erweiterungen `KHR_materials_clearcoat`, `KHR_materials_sheen` und `KHR_materials_iridescence` (`#1654`). Fehlende Werte tragen die Standardwerte der Spezifikation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clearcoat` | `GltfMaterialExtensions.Clearcoat` | Lackschicht oder `null` |
| `sheen` | `GltfMaterialExtensions.Sheen` | Samtglanz oder `null` |
| `iridescence` | `GltfMaterialExtensions.Iridescence` | Dünnschicht oder `null` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUPPORTED` | `Set<String>` | – | Unterstützte Erweiterungsnamen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GltfMaterialExtensions(GltfMaterialExtensions.Clearcoat clearcoat, GltfMaterialExtensions.Sheen sheen, GltfMaterialExtensions.Iridescence iridescence)` | – | `clearcoat`<br>`sheen`<br>`iridescence` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GltfMaterialExtensions.Clearcoat clearcoat()` | – | – | – | – |
| `GltfMaterialExtensions.Sheen sheen()` | – | – | – | – |
| `GltfMaterialExtensions.Iridescence iridescence()` | – | – | – | – |

## `GltfMaterialExtensions.Clearcoat`

```text
static final record GltfMaterialExtensions.Clearcoat
```

Lackschicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `float` | Intensität |
| `texture` | `GltfMaterialExtensions.TextureRef` | Intensitätstextur (R) oder `null` |
| `roughness` | `float` | Rauheit |
| `roughnessTexture` | `GltfMaterialExtensions.TextureRef` | Rauheitstextur (G) oder `null` |
| `normalTexture` | `GltfMaterialExtensions.TextureRef` | Normal-Map oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clearcoat(float factor, GltfMaterialExtensions.TextureRef texture, float roughness, GltfMaterialExtensions.TextureRef roughnessTexture, GltfMaterialExtensions.TextureRef normalTexture)` | – | `factor`<br>`texture`<br>`roughness`<br>`roughnessTexture`<br>`normalTexture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float factor()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef texture()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef roughnessTexture()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef normalTexture()` | – | – | – | – |

## `GltfMaterialExtensions.Iridescence`

```text
static final record GltfMaterialExtensions.Iridescence
```

Dünnschicht-Interferenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `float` | Intensität |
| `texture` | `GltfMaterialExtensions.TextureRef` | Intensitätstextur (R) oder `null` |
| `ior` | `float` | Brechungsindex des Films |
| `thicknessMinimum` | `float` | Mindestdicke in Nanometern |
| `thicknessMaximum` | `float` | Höchstdicke in Nanometern |
| `thicknessTexture` | `GltfMaterialExtensions.TextureRef` | Dickentextur (G) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Iridescence(float factor, GltfMaterialExtensions.TextureRef texture, float ior, float thicknessMinimum, float thicknessMaximum, GltfMaterialExtensions.TextureRef thicknessTexture)` | – | `factor`<br>`texture`<br>`ior`<br>`thicknessMinimum`<br>`thicknessMaximum`<br>`thicknessTexture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float factor()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef texture()` | – | – | – | – |
| `float ior()` | – | – | – | – |
| `float thicknessMinimum()` | – | – | – | – |
| `float thicknessMaximum()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef thicknessTexture()` | – | – | – | – |

## `GltfMaterialExtensions.Sheen`

```text
static final record GltfMaterialExtensions.Sheen
```

Samtglanz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `colorR` | `float` | Farbe rot |
| `colorG` | `float` | Farbe grün |
| `colorB` | `float` | Farbe blau |
| `colorTexture` | `GltfMaterialExtensions.TextureRef` | Farbtextur oder `null` |
| `roughness` | `float` | Rauheit |
| `roughnessTexture` | `GltfMaterialExtensions.TextureRef` | Rauheitstextur (A) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sheen(float colorR, float colorG, float colorB, GltfMaterialExtensions.TextureRef colorTexture, float roughness, GltfMaterialExtensions.TextureRef roughnessTexture)` | – | `colorR`<br>`colorG`<br>`colorB`<br>`colorTexture`<br>`roughness`<br>`roughnessTexture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float colorR()` | – | – | – | – |
| `float colorG()` | – | – | – | – |
| `float colorB()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef colorTexture()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `GltfMaterialExtensions.TextureRef roughnessTexture()` | – | – | – | – |

## `GltfMaterialExtensions.TextureRef`

```text
static final record GltfMaterialExtensions.TextureRef
```

Texturverweis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `texture` | `int` | glTF-Texturindex |
| `image` | `int` | Bildindex (`-1`, wenn ohne Quelle) |
| `texCoord` | `int` | UV-Satz |
| `scale` | `float` | Normalenskalierung (`1`, wenn nicht gesetzt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureRef(int texture, int image, int texCoord, float scale)` | – | `texture`<br>`image`<br>`texCoord`<br>`scale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int texture()` | – | – | – | – |
| `int image()` | – | – | – | – |
| `int texCoord()` | – | – | – | – |
| `float scale()` | – | – | – | – |

## `GltfModel`

```text
final class GltfModel
```

Importiertes glTF-2.0-Modell (`#5633`). Geometrie liegt als `GltfAccessor`-Sicht vor; die Methoden `to…` wandeln auf Wunsch in die Engine-Formate `Mesh3D`, `Material3D`, `Camera3D`, `SkeletonAsset` und `ClipAsset` um (dabei wird auf den Heap kopiert).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GltfMaterialExtensions materialExtensions(int index)` | Liefert Clearcoat-, Sheen- und Iridescence-Daten eines Materials (`#1654`). | `index`: Materialindex | Erweiterungsdaten (Spec-Standardwerte, wenn die Erweiterung fehlt) | – |
| `List<GltfModel.Mesh> meshes()` | Liefert die Meshes. | – | Meshes | – |
| `List<GltfModel.Material> materials()` | Liefert die Materialien. | – | Materialien | – |
| `List<GltfModel.Image> images()` | Liefert die Bilder. | – | Bilder | – |
| `List<GltfModel.Node> nodes()` | Liefert die Knoten. | – | Knoten | – |
| `List<GltfModel.Camera> cameras()` | Liefert die Kameras. | – | Kameras | – |
| `List<GltfModel.Skin> skins()` | Liefert die Skins. | – | Skins | – |
| `List<GltfModel.Animation> animations()` | Liefert die Animationen. | – | Animationen | – |
| `Material3D toMaterial3D(int index)` | Wandelt ein Material in das Engine-Format um. | `index`: Materialindex | `Material3D`; Texturpfade nur für externe Bilder | – |
| `Mesh3D toMesh3D(int index, float[] morphWeights)` | Wandelt ein Mesh in das Engine-Format um; jedes Dreiecks-Primitiv wird zum SubMesh. Punkt- und Linien-Primitive kennt `Mesh3D` nicht, sie werden ausgelassen. | `index`: Mesh-Index<br>`morphWeights`: Gewichte der Morph-Targets oder `null` für die Standardgewichte | `Mesh3D` mit Materialtabelle | `IllegalArgumentException`: wenn das Mesh keine Dreiecke enthält |
| `Matrix4f[] worldMatrices(int animation, float time)` | Berechnet die Weltmatrizen aller Knoten. | `animation`: Animationsindex oder -1 für die Ruhelage<br>`time`: Zeit in Sekunden | Matrix je Knoten | – |
| `int[] rootNodes()` | Liefert die Wurzelknoten der Standardszene. | – | Knotenindizes | – |
| `Camera3D toCamera3D(int node)` | Baut aus der Kamera eines Knotens eine Engine-Kamera. `Camera3D` hat feste Clip-Ebenen und begrenzt den Öffnungswinkel auf 50–110 Grad sowie die orthografische Halbhöhe auf mindestens 0,5; die Originalwerte bleiben in `Camera` verfügbar. | `node`: Knoten mit Kamera | `Camera3D` | – |
| `GltfModel.Rig toRig(int skin)` | Baut aus einem Skin ein `SkeletonAsset`; nötige Nicht-Gelenk-Vorfahren werden mit aufgenommen. | `skin`: Skin-Index | Rig | – |
| `ClipAsset toClip(int animation, GltfModel.Rig rig, float frameRate)` | Tastet eine Animation für ein Rig in festem Raster zu einem `ClipAsset` ab. | `animation`: Animationsindex<br>`rig`: Ziel-Rig<br>`frameRate`: Abtastrate in Hz | Clip | – |

## `GltfModel.Animation`

```text
static final record GltfModel.Animation
```

Animation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `channels` | `List<GltfModel.Channel>` | Kanäle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Animation(String name, List<GltfModel.Channel> channels)` | – | `name`<br>`channels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Liefert die Dauer. | – | letzte Schlüsselzeit in Sekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<GltfModel.Channel> channels()` | – | – | – | – |

## `GltfModel.Camera`

```text
static final record GltfModel.Camera
```

Kamera.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `perspective` | `boolean` | perspektivisch oder orthografisch |
| `yfov` | `float` | vertikaler Öffnungswinkel in Radiant |
| `aspectRatio` | `float` | Seitenverhältnis (0 = nicht angegeben) |
| `xmag` | `float` | halbe Breite (orthografisch) |
| `ymag` | `float` | halbe Höhe (orthografisch) |
| `znear` | `float` | nahe Ebene |
| `zfar` | `float` | ferne Ebene (0 = unendlich) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera(String name, boolean perspective, float yfov, float aspectRatio, float xmag, float ymag, float znear, float zfar)` | – | `name`<br>`perspective`<br>`yfov`<br>`aspectRatio`<br>`xmag`<br>`ymag`<br>`znear`<br>`zfar` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean perspective()` | – | – | – | – |
| `float yfov()` | – | – | – | – |
| `float aspectRatio()` | – | – | – | – |
| `float xmag()` | – | – | – | – |
| `float ymag()` | – | – | – | – |
| `float znear()` | – | – | – | – |
| `float zfar()` | – | – | – | – |

## `GltfModel.Channel`

```text
static final record GltfModel.Channel
```

Animationskanal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `node` | `int` | Zielknoten |
| `path` | `String` | `translation`, `rotation`, `scale` oder `weights` |
| `interpolation` | `String` | `LINEAR`, `STEP` oder `CUBICSPLINE` |
| `times` | `float[]` | Schlüsselzeiten in Sekunden |
| `values` | `float[]` | Schlüsselwerte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Channel(int node, String path, String interpolation, float[] times, float[] values)` | – | `node`<br>`path`<br>`interpolation`<br>`times`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] sample(float time)` | Wertet den Kanal aus. | `time`: Zeit in Sekunden (wird auf den Schlüsselbereich begrenzt) | Werte (3, 4 oder Anzahl der Morph-Targets) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int node()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String interpolation()` | – | – | – | – |
| `float[] times()` | – | – | – | – |
| `float[] values()` | – | – | – | – |

## `GltfModel.Image`

```text
static final record GltfModel.Image
```

Bild in kodierter Form (PNG/JPEG).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uri` | `String` | relative Quelle oder `null` bei eingebetteten Bildern |
| `data` | `ByteBuffer` | kodierte Bytes (Off-Heap, für STB direkt nutzbar) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Image(String uri, ByteBuffer data)` | – | `uri`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String uri()` | – | – | – | – |
| `ByteBuffer data()` | – | – | – | – |

## `GltfModel.Material`

```text
static final record GltfModel.Material
```

PBR-Metallic-Roughness-Material; Bildindizes sind -1, wenn keine Textur gesetzt ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `baseColor` | `float[]` | RGBA-Faktor |
| `metallic` | `float` | Metallizität |
| `roughness` | `float` | Rauheit |
| `emissive` | `float[]` | RGB-Emission |
| `baseColorImage` | `int` | Bild der Grundfarbe |
| `metallicRoughnessImage` | `int` | Bild für Metallizität/Rauheit |
| `normalImage` | `int` | Normal-Map |
| `occlusionImage` | `int` | Occlusion-Map |
| `emissiveImage` | `int` | Emissions-Map |
| `alphaMode` | `String` | `OPAQUE`, `MASK` oder `BLEND` |
| `alphaCutoff` | `float` | Schwellwert bei `MASK` |
| `doubleSided` | `boolean` | beidseitig |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material(String name, float[] baseColor, float metallic, float roughness, float[] emissive, int baseColorImage, int metallicRoughnessImage, int normalImage, int occlusionImage, int emissiveImage, String alphaMode, float alphaCutoff, boolean doubleSided)` | – | `name`<br>`baseColor`<br>`metallic`<br>`roughness`<br>`emissive`<br>`baseColorImage`<br>`metallicRoughnessImage`<br>`normalImage`<br>`occlusionImage`<br>`emissiveImage`<br>`alphaMode`<br>`alphaCutoff`<br>`doubleSided` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float[] baseColor()` | – | – | – | – |
| `float metallic()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `float[] emissive()` | – | – | – | – |
| `int baseColorImage()` | – | – | – | – |
| `int metallicRoughnessImage()` | – | – | – | – |
| `int normalImage()` | – | – | – | – |
| `int occlusionImage()` | – | – | – | – |
| `int emissiveImage()` | – | – | – | – |
| `String alphaMode()` | – | – | – | – |
| `float alphaCutoff()` | – | – | – | – |
| `boolean doubleSided()` | – | – | – | – |

## `GltfModel.Mesh`

```text
static final record GltfModel.Mesh
```

Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `primitives` | `List<GltfModel.Primitive>` | Teilnetze |
| `weights` | `float[]` | Standardgewichte der Morph-Targets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(String name, List<GltfModel.Primitive> primitives, float[] weights)` | – | `name`<br>`primitives`<br>`weights` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<GltfModel.Primitive> primitives()` | – | – | – | – |
| `float[] weights()` | – | – | – | – |

## `GltfModel.Node`

```text
static final record GltfModel.Node
```

Szenenknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name (eindeutig nicht garantiert) |
| `parent` | `int` | Elternknoten oder -1 |
| `children` | `int[]` | Kinder |
| `trs` | `float[]` | Translation, Rotation (xyzw), Skalierung (10 Werte) |
| `mesh` | `int` | Mesh-Index oder -1 |
| `skin` | `int` | Skin-Index oder -1 |
| `camera` | `int` | Kamera-Index oder -1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String name, int parent, int[] children, float[] trs, int mesh, int skin, int camera)` | – | `name`<br>`parent`<br>`children`<br>`trs`<br>`mesh`<br>`skin`<br>`camera` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int parent()` | – | – | – | – |
| `int[] children()` | – | – | – | – |
| `float[] trs()` | – | – | – | – |
| `int mesh()` | – | – | – | – |
| `int skin()` | – | – | – | – |
| `int camera()` | – | – | – | – |

## `GltfModel.Primitive`

```text
static final record GltfModel.Primitive
```

Teilnetz eines Meshes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attributes` | `Map<String, GltfAccessor>` | Attribute nach glTF-Name (`POSITION`, `NORMAL`, …) |
| `indices` | `GltfAccessor` | Indizes oder `null` |
| `material` | `int` | Materialindex oder -1 |
| `mode` | `int` | glTF-Primitivmodus (identisch zur GL-Konstante) |
| `targets` | `List<Map<String, GltfAccessor>>` | Morph-Targets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Primitive(Map<String, GltfAccessor> attributes, GltfAccessor indices, int material, int mode, List<Map<String, GltfAccessor>> targets)` | – | `attributes`<br>`indices`<br>`material`<br>`mode`<br>`targets` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, GltfAccessor> attributes()` | – | – | – | – |
| `GltfAccessor indices()` | – | – | – | – |
| `int material()` | – | – | – | – |
| `int mode()` | – | – | – | – |
| `List<Map<String, GltfAccessor>> targets()` | – | – | – | – |

## `GltfModel.Rig`

```text
static final record GltfModel.Rig
```

Aus einem Skin gebautes Engine-Skelett.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `skeleton` | `SkeletonAsset` | Skelett (Gelenke samt Vorfahren, Eltern vor Kindern) |
| `jointToBone` | `int[]` | Knochenindex je Skin-Gelenk (Werte aus `JOINTS_0`) |
| `boneToNode` | `int[]` | Knoten je Knochen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rig(SkeletonAsset skeleton, int[] jointToBone, int[] boneToNode)` | – | `skeleton`<br>`jointToBone`<br>`boneToNode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SkeletonAsset skeleton()` | – | – | – | – |
| `int[] jointToBone()` | – | – | – | – |
| `int[] boneToNode()` | – | – | – | – |

## `GltfModel.Skin`

```text
static final record GltfModel.Skin
```

Skin.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `joints` | `int[]` | Gelenk-Knoten |
| `inverseBindMatrices` | `GltfAccessor` | MAT4-Accessor oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Skin(String name, int[] joints, GltfAccessor inverseBindMatrices)` | – | `name`<br>`joints`<br>`inverseBindMatrices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int[] joints()` | – | – | – | – |
| `GltfAccessor inverseBindMatrices()` | – | – | – | – |

## `GlUiDrawBackend`

```text
final class GlUiDrawBackend implements UiDrawListCompiler.DrawBackend, AutoCloseable
```

GL-3.3-Seite des `UiDrawListCompiler` (`#1831`): je Gruppe genau ein `glMultiDrawElementsBaseVertex` (`glMultiDrawElementsIndirect` gibt es erst ab GL 4.3). Vertexpositionen sind Framebuffer-Pixel mit Ursprung unten links.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlUiDrawBackend(IntUnaryOperator textureOfAtlas)` | Legt Shader und Puffer an (GL-Kontext erforderlich). | `textureOfAtlas`: liefert zur Atlas-ID das GL-Texturhandle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(UiDrawListCompiler.DrawList list, int viewportWidth, int viewportHeight)` | Lädt die Geometrie hoch und bindet Shader und Puffer; danach `UiDrawListCompiler#submit` aufrufen. | `list`: DrawList<br>`viewportWidth`: Zielbreite in Pixeln<br>`viewportHeight`: Zielhöhe in Pixeln | – | – |
| `void setScissor(UiDrawListCompiler.Scissor scissor)` | – | `scissor` | – | – |
| `void bindAtlas(int atlasId)` | – | `atlasId` | – | – |
| `void multiDrawElementsIndirect(int firstCommand, int commandCount)` | – | `firstCommand`<br>`commandCount` | – | – |
| `void close()` | – | – | – | – |
