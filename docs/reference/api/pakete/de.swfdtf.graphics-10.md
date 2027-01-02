# `de.swfdtf.graphics`: PeriodicPath2D bis RadianceCascadesGI.Scene

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PeriodicPath2D`

```text
final class PeriodicPath2D
```

Periodische Bahnkurven für Boss-Muster: Orbit, Lissajous und Epizyklus (`#1181`). Alle Auswertungen sind leichtgewichtige Formeln ohne Speicherzuweisung, wenn ein Ausgabefeld übergeben wird. Die Grundperiode einer Lissajous-Kurve mit ganzzahligen Frequenzen `fx, fy` ist `2π / ggT(fx, fy)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PeriodicPath2D orbit(double radius, double omega, double phase)` | Kreisbahn `(r cos(ωt + φ), r sin(ωt + φ))`. | `radius`: Radius, nicht negativ<br>`omega`: Winkelgeschwindigkeit, positiv<br>`phase`: Startphase | Pfad | `IllegalArgumentException`: bei ungültigem Radius oder ungültiger Winkelgeschwindigkeit |
| `static PeriodicPath2D lissajous(double ax, double ay, int fx, int fy, double phaseX, double phaseY)` | Lissajous-Kurve `(ax sin(fx t + φx), ay sin(fy t + φy))` mit ganzzahligen Frequenzen. | `ax`: Amplitude X<br>`ay`: Amplitude Y<br>`fx`: ganzzahlige Frequenz X, positiv<br>`fy`: ganzzahlige Frequenz Y, positiv<br>`phaseX`: Phase X<br>`phaseY`: Phase Y | Pfad mit Grundperiode `2π / ggT(fx, fy)` | `IllegalArgumentException`: bei nicht positiven Frequenzen |
| `static PeriodicPath2D epicycle(double bigRadius, double smallRadius, int k)` | Epizyklus `(R cos t + r cos(k t), R sin t + r sin(k t))` mit ganzzahligem Verhältnis `k`. | `bigRadius`: Radius des Grundkreises `R`<br>`smallRadius`: Radius des Epizykels `r`<br>`k`: ganzzahliges Frequenzverhältnis, positiv | Pfad mit Periode `2π` | `IllegalArgumentException`: bei ungültigem Verhältnis |
| `double[] point(double t, double[] out)` | Berechnet den Punkt zum Zeitpunkt `t`. | `t`: Zeit oder Parameter<br>`out`: Ziel für `x, y`; wird neu angelegt, wenn null | Feld mit `x, y` | – |
| `double period()` | Liefert die Grundperiode der Kurve. | – | Grundperiode | – |

## `PersonalSpaceAvoider2D`

```text
final class PersonalSpaceAvoider2D
```

Passanten-Ausweichsteuerung mit weichen tangentialen Umgehungskräften im persönlichen Raum (`#1148`). Jeder Akteur strebt mit konstanter Maximalgeschwindigkeit zu seinem Ziel. Befindet sich ein Nachbar innerhalb des persönlichen Raums, wirkt eine radiale Abstoßung und eine tangentiale Umgehungskraft. Die Umgehungsrichtung hängt nur vom Indexvergleich beider Partner ab und ist für beide Seiten identisch: Frontal begegnende Gruppen gleiten so gemeinsam aneinander vorbei, statt sich gegenseitig zu blockieren. Der Korridor ist ein horizontales Band `[minY, maxY]` mit reflektierenden Wänden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersonalSpaceAvoider2D(double[] x, double[] y, double[] goalX, double[] goalY, double radius, double personalSpace, double maxSpeed, double minY, double maxY)` | Erzeugt eine Ausweichsimulation für beliebig viele Akteure; alle Eingabefelder werden kopiert. | `x`: Startpositionen X<br>`y`: Startpositionen Y<br>`goalX`: Zielpositionen X<br>`goalY`: Zielpositionen Y<br>`radius`: Körperradius, nicht negativ<br>`personalSpace`: Radius des persönlichen Raums, größer als `2 * radius`<br>`maxSpeed`: Maximalgeschwindigkeit, positiv<br>`minY`: untere Korridorwand<br>`maxY`: obere Korridorwand, mindestens `2 * radius` über `minY` | `IllegalArgumentException`: bei ungleichen Feldlängen oder ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Berechnet einen Simulationsschritt synchron aus den Positionen zu Beginn des Schritts. | `dt`: Schrittweite in Sekunden, positiv | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `double x(int index)` | Liefert die X-Position eines Akteurs. | `index`: Akteurindex | X-Koordinate | – |
| `double y(int index)` | Liefert die Y-Position eines Akteurs. | `index`: Akteurindex | Y-Koordinate | – |
| `boolean isAtGoal(int index, double tolerance)` | Prüft, ob ein Akteur innerhalb der Toleranz an seinem Ziel steht. | `index`: Akteurindex<br>`tolerance`: maximale Abweichung | `true`, wenn der Abstand zum Ziel höchstens `tolerance` beträgt | – |
| `int agentCount()` | Liefert die Anzahl der simulierten Akteure. | – | Akteuranzahl | – |

## `PerspectiveQuad2D`

```text
final class PerspectiveQuad2D
```

2.5D-Karte mit perspektivisch korrekten UVs über eine homogene `q`-Koordinate (`#1489`). Ecken stehen als `x, y` in der Reihenfolge unten links, unten rechts, oben rechts, oben links (UV `00, 10, 11, 01`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] tilt(double cx, double cy, double width, double height, double yaw, double pitch, double focal)` | Projiziert eine um die Hochachse (`yaw`) und Querachse (`pitch`) gekippte Karte. | `cx`: Mitte X<br>`cy`: Mitte Y<br>`width`: Breite<br>`height`: Höhe<br>`yaw`: Drehung um die Hochachse in Radiant<br>`pitch`: Drehung um die Querachse in Radiant<br>`focal`: Brennweite in denselben Einheiten | vier Ecken | – |
| `static float[] vertices(double[] c)` | Erzeugt je Ecke `x, y, u*q, v*q, q`. | `c`: konvexes Viereck | 20 Werte | `IllegalArgumentException`: wenn das Viereck nicht konvex ist |

## `PerspectiveQuad2D.GlRenderer`

```text
static final class PerspectiveQuad2D.GlRenderer implements AutoCloseable
```

GL-Renderer: teilt im Fragment-Shader `uq/q`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlRenderer()` | Legt Programm und Vertex-Puffer an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int texture, float[] vertices, int viewportW, int viewportH)` | Zeichnet die Karte in den gebundenen Framebuffer. | `texture`: Textur<br>`vertices`: Ergebnis von `PerspectiveQuad2D#vertices(double[])` in Viewport-Pixeln<br>`viewportW`: Viewport-Breite<br>`viewportH`: Viewport-Höhe | – | – |
| `void close()` | – | – | – | – |

## `PhotometricUnits`

```text
final class PhotometricUnits
```

Photometrische Lichtwerte (Lux, Lumen) als lineare HDR-RGB-Intensitäten (`#1739`). Die Farbe kommt aus dem Planck-Strahler `PlanckBlackbodyColor` für Temperaturen von 1.800 K bis 12.000 K. Die Helligkeit wird über die Lichtausbeute `{@value #LUMENS_PER_WATT}` lm/W in einen relativen Leuchtdichtewert umgerechnet und per Skalierung exakt auf die gewünschte Luminanz gesetzt. Die Luminanz wird mit den Gewichten von linearem sRGB (D65) gemessen. Die Ergebnisse sind nicht auf 1 normiert, damit Werte wie die Sonne mit 100.000 lx oder eine Kerze mit 12 lm im HDR-Puffer erhalten bleiben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LUMENS_PER_WATT` | `double` | `683.0` | Lichtausbeute für monochromatisches Licht bei 555 nm, in lm/W. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] rgbFromLux(double kelvin, double lux)` | Lineare RGB-Intensität einer Beleuchtungsstärke auf einer Fläche. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000`<br>`lux`: Beleuchtungsstärke in lx, größer oder gleich 0 | lineares RGB mit Luminanz `lux / 683` | – |
| `static double[] rgbFromLumen(double kelvin, double lumen)` | Lineare RGB-Intensität eines Lichtstroms. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000`<br>`lumen`: Lichtstrom in lm, größer oder gleich 0 | lineares RGB mit Luminanz `lumen / 683` | – |
| `static double luminance(double[] rgb)` | Luminanz einer linearen RGB-Farbe mit den sRGB-Gewichten. | `rgb`: lineares RGB, Länge 3 | Luminanz | – |

## `PhotoModeController`

```text
final class PhotoModeController
```

Spieler-Fotomodus: Pause, eingeschränkter Free-Orbit, Blende, Drittel-Raster und Vollauflösungs-Export (Kapitel 4, `#1781`). Die Aktivierung friert die echte Simulationsuhr (`GameClock`) ein, nicht eine Attrappe. Beim Verlassen wird der vorherige Pausenzustand wiederhergestellt. Die Orbit-Kamera umkreist den Spieler mit begrenztem Neigungswinkel und Abstand. Der Export nutzt immer die volle Renderauflösung und niemals die Viewportgröße, und das HUD ist im Export ausgeschaltet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_PITCH` | `double` | – | Minimaler Neigungswinkel in Radiant, etwa -80 Grad. |
| `MAX_PITCH` | `double` | – | Maximaler Neigungswinkel in Radiant, etwa 80 Grad. |
| `MIN_RADIUS` | `double` | `1.0` | Minimaler Orbit-Abstand in Metern. |
| `MAX_RADIUS` | `double` | `12.0` | Maximaler Orbit-Abstand in Metern. |
| `MIN_F_STOP` | `double` | `1.4` | Kleinste Blendenzahl (größte Öffnung). |
| `MAX_F_STOP` | `double` | `22.0` | Größte Blendenzahl (kleinste Öffnung). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhotoModeController(GameClock clock)` | Erzeugt einen Controller für die Simulationsuhr. | `clock`: echte Simulationsuhr des Spiels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enter()` | Aktiviert den Fotomodus und friert die Simulationszeit ein. Mehrfache Aufrufe sind folgenlos. | – | – | – |
| `void exit()` | Verlässt den Fotomodus und stellt den vorherigen Pausenzustand der Simulationsuhr wieder her. | – | – | – |
| `boolean isActive()` | Ob der Fotomodus aktiv ist. | – | `true`, wenn aktiv | – |
| `void orbit(double yawDelta, double pitchDelta)` | Dreht die Orbit-Kamera. Der Neigungswinkel wird begrenzt, der Gierwinkel umläuft frei. | `yawDelta`: Änderung des Gierwinkels in Radiant<br>`pitchDelta`: Änderung des Neigungswinkels in Radiant | – | – |
| `void zoom(double delta)` | Ändert den Orbit-Abstand, begrenzt auf `MIN_RADIUS` bis `MAX_RADIUS`. | `delta`: Änderung in Metern | – | – |
| `void setFStop(double value)` | Setzt die Blendenzahl, begrenzt auf `MIN_F_STOP` bis `MAX_F_STOP`. | `value`: Blendenzahl | – | – |
| `double fStop()` | Aktuelle Blendenzahl. | – | Blendenzahl | – |
| `double[] orbitOffset()` | Position der Kamera relativ zum Spieler (Ursprung am Spieler, Blick zum Spieler). | – | `{x, y, z}` in Metern | – |
| `static double[] thirdsGrid(int width, int height)` | Positionen der beiden vertikalen und beiden horizontalen Drittel-Linien in Pixeln. | `width`: Bildbreite in Pixeln<br>`height`: Bildhöhe in Pixeln | `{x1, x2, y1, y2}` | – |
| `static PhotoModeController.CaptureRequest captureRequest(int renderWidth, int renderHeight)` | Auftrag für den Export. Maßgeblich ist die volle Renderauflösung, die Viewportgröße ist ohne Einfluss. | `renderWidth`: volle Renderbreite in Pixeln, positiv<br>`renderHeight`: volle Renderhöhe in Pixeln, positiv | Exportauftrag ohne HUD | `IllegalArgumentException`: wenn eine Größe nicht positiv ist |

## `PhotoModeController.CaptureRequest`

```text
static final record PhotoModeController.CaptureRequest
```

Auftrag für den Foto-Export.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln, volle Renderauflösung |
| `height` | `int` | Höhe in Pixeln, volle Renderauflösung |
| `hud` | `boolean` | `true` nur, wenn das HUD im Bild liegen soll; im Fotomodus ist das immer `false` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptureRequest(int width, int height, boolean hud)` | – | `width`<br>`height`<br>`hud` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean hud()` | – | – | – | – |

## `PhysicalCameraExposure`

```text
final class PhysicalCameraExposure
```

Physikalische Kamera-Belichtung nach ISO 2720 / photometrischen Einheiten (`#4702`). Berechnet den Belichtungswert `EV100` aus Blendenzahl (`f/N`), Verschlusszeit (`s`) und Empfindlichkeit (`ISO`), rechnet Lichtstärken und Beleuchtungsstärken zwischen Lumen, Candela, Lux und Leuchtdichte (`cd/m^2`) um und skaliert lineare Szenen-Leuchtdichten in belichtete Kamerawerte. Im Standard-Kalibrierungsmodus `CalibrationMode#STANDARD_INCIDENT` entspricht die Belichtung `1 / 2^EV100` (Einfallslicht-Konstante `C = 100 * pi ≈ 314,16 lx·s` nach ISO 2720). Damit ergibt direktes Sonnenlicht mit `100 000 Lux` auf einer diffusen 18-%-Referenz-Graukarte bei `EV100 = 15` (Sunny-16-Regel) eine korrekt belichtete Graukarte nahe `0,18` linear.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIDDLE_GREY_ALBEDO` | `double` | `0.18` | Standard-Reflexionsgrad einer fotografischen 18-%-Referenz-Graukarte. |
| `SUNLIGHT_LUX` | `double` | `100000.0` | Typische Beleuchtungsstärke direkten Sonnenlichts in Lux. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicalCameraExposure()` | Erzeugt eine Belichtungsinstanz mit `CalibrationMode#STANDARD_INCIDENT`. | – | – |
| `PhysicalCameraExposure(PhysicalCameraExposure.CalibrationMode mode)` | Erzeugt eine Belichtungsinstanz mit dem angegebenen Kalibrierungsmodus. | `mode`: Kalibrierungsmodus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PhysicalCameraExposure.CalibrationMode mode()` | Liefert den aktiven Kalibrierungsmodus. | – | Kalibrierungsmodus | – |
| `static double computeEv100(double apertureFNumber, double shutterSeconds, double iso)` | Berechnet `EV100` aus Blende, Verschlusszeit und ISO: `log2((N^2 / t) * (100 / ISO))`. | `apertureFNumber`: Blendenzahl `N > 0`<br>`shutterSeconds`: Belichtungszeit in Sekunden `> 0`<br>`iso`: ISO-Empfindlichkeit `> 0` | Belichtungswert `EV100` | – |
| `static double computeEv100(PhysicalCameraExposure.CameraSettings settings)` | Berechnet `EV100` aus den übergebenen Kameraeinstellungen. | `settings`: Kameraparameter | Belichtungswert `EV100` | – |
| `double computeEv100FromLuminance(double averageLuminanceNits, double targetMiddleGrey)` | Berechnet die benötigte `EV100`-Stufe für eine gegebene mittlere Szenen-Leuchtdichte (Auto-Exposure), sodass diese Leuchtdichte auf `targetMiddleGrey` abgebildet wird. | `averageLuminanceNits`: mittlere Leuchtdichte in `cd/m^2` (`> 0`)<br>`targetMiddleGrey`: Ziel-Grauwert linear (z. B. `0.18`, `> 0`) | passender `EV100`-Wert | – |
| `double maxLuminanceNits(double ev100)` | Berechnet die maximale Leuchtdichte `L_max` in `cd/m^2`, die bei `ev100` auf `1.0` linear abgebildet wird. | `ev100`: Belichtungswert | `L_max` in `cd/m^2` | – |
| `double exposureFactor(double ev100)` | Berechnet den linearen Belichtungsfaktor `1 / L_max(ev100)`. | `ev100`: Belichtungswert | Multiplikator für lineare Szenen-Leuchtdichte (`cd/m^2`) | – |
| `double exposureFactor(PhysicalCameraExposure.CameraSettings settings)` | Berechnet den linearen Belichtungsfaktor aus den Kameraeinstellungen. | `settings`: Kameraparameter | Multiplikator für lineare Szenen-Leuchtdichte | – |
| `double exposeLuminance(double luminanceNits, double ev100)` | Belichtet eine lineare Leuchtdichte (in `cd/m^2`) mit dem angegebenen `EV100`-Wert. | `luminanceNits`: Leuchtdichte in `cd/m^2` (`>= 0`)<br>`ev100`: Belichtungswert | belichteter linearer Pixelwert | – |
| `float[] exposeRgb(float r, float g, float b, double ev100)` | Belichtet eine lineare RGB-Strahldichte mit dem angegebenen `EV100`-Wert. | `r`: Rotkanal in `cd/m^2`<br>`g`: Grünkanal in `cd/m^2`<br>`b`: Blaukanal in `cd/m^2`<br>`ev100`: Belichtungswert | belichtetes lineares RGB-Tripel | – |
| `static double directionalIlluminanceToLuminance(double illuminanceLux, double diffuseAlbedo, double cosTheta)` | Berechnet die reflektierte Leuchtdichte (`cd/m^2`) einer ideal diffusen Lambert-Oberfläche unter gerichtetem Licht mit Beleuchtungsstärke `lux`: `L = lux * diffuseAlbedo * cosTheta / pi`. | `illuminanceLux`: Beleuchtungsstärke in Lux (`>= 0`)<br>`diffuseAlbedo`: diffuser Reflexionsgrad in `[0, 1]`<br>`cosTheta`: Kosinus des Einfallswinkels `max(0, N·L)` in `[0, 1]` | reflektierte Leuchtdichte in `cd/m^2` (Nits) | – |
| `static double lumensToCandela(double lumens)` | Rechnet den Lichtstrom eines isotropen Punktlichts (Lumen) in Lichtstärke (Candela) um: `I = Phi / (4 * pi)`. | `lumens`: Lichtstrom in Lumen (`>= 0`) | Lichtstärke in Candela | – |
| `static double spotLumensToCandela(double lumens, double outerHalfAngleRad)` | Rechnet den Lichtstrom eines Spotlights (Lumen) mit halbem Öffnungswinkel in Lichtstärke (Candela) um: `I = Phi / (2 * pi * (1 - cos(theta)))`. | `lumens`: Lichtstrom in Lumen (`>= 0`)<br>`outerHalfAngleRad`: halber äußerer Kegelwinkel im Bogenmaß in `(0, pi]` | Lichtstärke in Candela | – |
| `static double candelaToIlluminance(double candela, double distanceMeters)` | Berechnet die Beleuchtungsstärke (Lux) aus einer Lichtstärke (Candela) nach dem quadratischen Abstandsgesetz: `E = I / d^2`. | `candela`: Lichtstärke in Candela (`>= 0`)<br>`distanceMeters`: Abstand in Metern (`> 0`) | Beleuchtungsstärke in Lux | – |
| `static double linearToSrgb(double linear)` | Wandelt einen linearen Intensitätswert in sRGB um (IEC 61966-2-1). | `linear`: linearer Wert (auf `[0, 1]` begrenzt) | sRGB-Wert in `[0, 1]` | – |

## `PhysicalCameraExposure.CalibrationMode`

```text
static final enum PhysicalCameraExposure.CalibrationMode
```

Kalibrierungsmodus der Kamera-Belichtungsformel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDARD_INCIDENT` | Einfallslicht-Kalibrierung nach ISO 2720 (`C = 100 * pi`, `L_max = 1.0 * 2^EV100`): 100 000 Lux Sonnenlicht auf 18-%-Graukarte bei EV 15 belichten auf ~18 % linear. |
| `SBS_FROSTBITE` | Saturation-Based-Speed-Kalibrierung (SBS / Frostbite, `q = 0.65`, `L_max = 1.2 * 2^EV100`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PhysicalCameraExposure.CalibrationMode[] values()` | – | – | – | – |
| `static PhysicalCameraExposure.CalibrationMode valueOf(String name)` | – | `name` | – | – |
| `double luminanceScale()` | Liefert den Kalibrierungsfaktor für die maximale Sensor-Leuchtdichte. | – | Faktor vor `2^EV100` | – |

## `PhysicalCameraExposure.CameraSettings`

```text
static final record PhysicalCameraExposure.CameraSettings
```

Physikalische Kameraparameter zur Berechnung der Belichtung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `apertureFNumber` | `double` | Blendenzahl `N` (z. B. `16.0` für `f/16`, `> 0`) |
| `shutterSeconds` | `double` | Belichtungszeit in Sekunden (z. B. `1.0 / 125.0`, `> 0`) |
| `iso` | `double` | ISO-Empfindlichkeit (z. B. `100.0`, `> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraSettings(double apertureFNumber, double shutterSeconds, double iso)` | Validiert positive, endliche Kameraparameter. | `apertureFNumber`<br>`shutterSeconds`<br>`iso` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PhysicalCameraExposure.CameraSettings sunny16()` | Liefert die klassische Sunny-16-Einstellung (`f/16`, `1/125 s`, `ISO 100`). | – | Sunny-16-Kameraeinstellungen | – |
| `static PhysicalCameraExposure.CameraSettings ev15()` | Liefert eine exakte EV15-Einstellung (`f/16`, `1/128 s`, `ISO 100`). | – | EV15-Kameraeinstellungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double apertureFNumber()` | – | – | – | – |
| `double shutterSeconds()` | – | – | – | – |
| `double iso()` | – | – | – | – |

## `PhysicsDebugRenderer`

```text
final class PhysicsDebugRenderer implements AutoCloseable
```

Batched-Line-Renderer für das Physik-Debug-Overlay (`#3650`): zeichnet den Inhalt eines `DebugLineBuffer` (Collider-Formen, Kontaktpunkte und -normalen, AABB-Baum-Knoten, Sleep-Farbcodierung) mit einem instanzierten Draw-Call. Der GPU-Vertexpuffer wird genau einmal in der Kapazität des CPU-Puffers angelegt und danach nur noch mit `glBufferSubData` beschrieben, es gibt also keine Per-Frame-Reallokation (`bufferAllocations()` bleibt 1). Benötigt einen aktuellen OpenGL-Kontext (3.3 Core genügt).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aPos; layout(location = 1) in vec4 aColor; uniform vec4 uView; out vec4 vColor; void main() { gl_Position = vec4(aPos * uView.xy + uView.zw, 0.0, 1.0); vColor = aColor; } "` | Vertex-Shader: Position und Farbe je Linienvertex (kein Instancing). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec4 vColor; out vec4 fragColor; void main() { fragColor = vec4(vColor.rgb * vColor.a, vColor.a); } "` | Fragment-Shader: vormultiplizierte Ausgabe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsDebugRenderer(DebugLineBuffer lines)` | Erzeugt den Renderer samt GL-Puffer in der Kapazität des CPU-Puffers. | `lines`: Linienpuffer, den dieser Renderer zeichnet (Besitz bleibt beim Aufrufer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int draw(float scaleX, float scaleY, float offX, float offY)` | Lädt die Linien hoch (ohne Reallokation) und zeichnet sie mit einem Draw-Call. | `scaleX`: Weltkoordinate → NDC: Faktor für x (z. B. `2 / sichtbareBreite`)<br>`scaleY`: Faktor für y<br>`offX`: Verschiebung in NDC für x<br>`offY`: Verschiebung in NDC für y | Zahl gezeichneter Linien | – |
| `void upload()` | Überträgt die belegten Bytes des CPU-Puffers in den vorhandenen GPU-Puffer (`glBufferSubData`). | – | – | – |
| `int drawUploaded(float scaleX, float scaleY, float offX, float offY)` | Zeichnet den zuletzt hochgeladenen Inhalt. | `scaleX`: Faktor für x (Welt → NDC)<br>`scaleY`: Faktor für y<br>`offX`: NDC-Verschiebung x<br>`offY`: NDC-Verschiebung y | Zahl gezeichneter Linien | – |
| `int bufferAllocations()` | Liefert die Zahl der GPU-Puffer-Allokationen seit Erzeugung (stets 1). | – | Allokationen | – |
| `int bufferName()` | Liefert den Namen des GPU-Vertexpuffers (bleibt über die gesamte Lebensdauer gleich). | – | GL-Puffername | – |
| `int bufferCapacityBytes()` | Liefert die Größe des GPU-Puffers in Bytes. | – | Bytes | – |
| `void close()` | – | – | – | – |

## `PidResolutionController`

```text
final class PidResolutionController
```

PID-Regler für die 3D-Render-Skalierung (65 % bis 100 %) anhand gemessener GPU-Zeiten (`#1731`). Geregelt wird der Flächenanteil (`Skala²`), dem die Füllkosten proportional sind. Die Geschwindigkeitsform mit Klemmung verhindert Integral-Windup. Die UI bleibt immer bei 100 %.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SCALE` | `double` | `0.65` | Kleinste Skalierung je Achse. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PidResolutionController(long targetNanos)` | Erzeugt den Regler. | `targetNanos`: GPU-Budget je Frame | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double update(long gpuNanos)` | Verarbeitet eine Messung (darf einige Frames alt sein). | `gpuNanos`: gemessene GPU-Zeit | neue Skalierung je Achse | – |
| `double scale()` | `{@return Skalierung je Achse}` | – | – | – |
| `int scaled(int nativeSize)` | Breite bzw. Höhe des 3D-Ziels. | `nativeSize`: native Kantenlänge | skalierte Kantenlänge | – |

## `PipelineBackend`

```text
interface PipelineBackend
```

Service-Provider-Schnittstelle für die Pipeline-Erzeugung eines Vulkan-Geräts (`#4628`). Ein natives Backend bildet `createPipeline` auf `vkCreateGraphicsPipelines` mit einem `VkPipelineCache` ab, `loadCache` auf `initialData` von `vkCreatePipelineCache` und `cacheData` auf `vkGetPipelineCacheData`. Der Build enthält keine `lwjgl-vulkan`-Abhängigkeit; mitgeliefert wird die headless Referenz `SimulatedPipelineCompiler`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String gpuUuid()` | Eindeutige Gerätekennung (`VkPhysicalDeviceIDProperties.deviceUUID` bzw. `pipelineCacheUUID`), 16 Byte als 32 Hex-Zeichen. | – | UUID-Text | – |
| `String driverVersion()` | Treiberversion (`VkPhysicalDeviceProperties.driverVersion`) als Text. | – | Version | – |
| `void loadCache(byte[] data)` | Initialisiert den Pipeline-Cache mit zuvor gespeicherten Daten. Unbrauchbare Daten ignoriert der Treiber. | `data`: Rohdaten aus `cacheData()` eines früheren Laufs | – | – |
| `byte[] cacheData()` | Liefert den aktuellen Cache-Inhalt (`vkGetPipelineCacheData`). | – | Rohdaten | – |
| `long createPipeline(String key)` | Erzeugt eine Grafik-Pipeline vollständig (monolithisch). | `key`: Schlüssel der Pipeline-Konfiguration (Shader, Vertex-Layout, Blend-/Depth-Zustand) | Pipeline-Handle | – |
| `void destroyPipeline(long handle)` | Zerstört eine Pipeline. | `handle`: Handle aus `createPipeline` | – | – |

## `PipelineCacheStore`

```text
final class PipelineCacheStore
```

Persistenter Pipeline-Cache auf Disk (`#4628`): serialisiert den `VkPipelineCache` eines `PipelineBackend` pro GPU-UUID und Treiberversion nach `.kagcache/pipelines.bin` und verwirft ihn bei Header-Mismatch (andere GPU, anderer Treiber, anderes Format, abgeschnittene oder beschädigte Datei). Dateiformat (Big-Endian): Magic `KAGP`, Format-Version (`int`), GPU-UUID (16 Byte), Länge und UTF-8-Text der Treiberversion, Länge der Nutzdaten (`int`), CRC-32 der Nutzdaten, Nutzdaten. Geschrieben wird atomar über eine temporäre Datei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIRECTORY` | `String` | `".kagcache"` | Verzeichnisname unterhalb des Projekt-Wurzelverzeichnisses. |
| `FILE` | `String` | `"pipelines.bin"` | Dateiname des Pipeline-Caches. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PipelineCacheStore(Path root)` | Erzeugt den Store. | `root`: Wurzelverzeichnis (die Datei liegt unter `root/.kagcache/pipelines.bin`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path file()` | Pfad der Cache-Datei. | – | Pfad | – |
| `PipelineCacheStore.LoadResult load(String gpuUuid, String driverVersion)` | Lädt den Cache, sofern Header zu GPU und Treiber passen; andernfalls wird die Datei gelöscht. | `gpuUuid`: UUID der aktuellen GPU (32 Hex-Zeichen)<br>`driverVersion`: aktuelle Treiberversion | Status und ggf. Nutzdaten | – |
| `void save(String gpuUuid, String driverVersion, byte[] data)` | Schreibt den Cache atomar. | `gpuUuid`: UUID der GPU (32 Hex-Zeichen)<br>`driverVersion`: Treiberversion<br>`data`: Cache-Nutzdaten | – | `IOException`: bei Schreibfehlern |
| `PipelineCacheStore.LoadResult restore(PipelineBackend backend)` | Initialisiert ein Backend mit dem passenden gespeicherten Cache (Kaltstart). | `backend`: Backend | Ladeergebnis | – |
| `void persist(PipelineBackend backend)` | Speichert den Cache eines Backends. | `backend`: Backend | – | `IOException`: bei Schreibfehlern |

## `PipelineCacheStore.LoadResult`

```text
static final record PipelineCacheStore.LoadResult
```

Ergebnis von `load`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `PipelineCacheStore.Status` | Ausgang |
| `data` | `byte[]` | Nutzdaten bei `Status#LOADED`, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoadResult(PipelineCacheStore.Status status, byte[] data)` | – | `status`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PipelineCacheStore.Status status()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `PipelineCacheStore.Status`

```text
static final enum PipelineCacheStore.Status
```

Ergebnis eines Ladeversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADED` | Cache passt zu GPU und Treiber und wurde geladen. |
| `MISSING` | Es gibt noch keine Cache-Datei. |
| `DISCARDED_GPU_MISMATCH` | Datei gehört zu einer anderen GPU und wurde gelöscht. |
| `DISCARDED_DRIVER_MISMATCH` | Datei gehört zu einer anderen Treiberversion und wurde gelöscht. |
| `DISCARDED_CORRUPT` | Magic, Format-Version, Länge oder Prüfsumme stimmen nicht; Datei wurde gelöscht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PipelineCacheStore.Status[] values()` | – | – | – | – |
| `static PipelineCacheStore.Status valueOf(String name)` | – | `name` | – | – |

## `PipelineLibraryBackend`

```text
interface PipelineLibraryBackend extends PipelineBackend
```

Erweiterung von `PipelineBackend` um `VK_EXT_graphics_pipeline_library` (`#4629`): Teile der Grafik-Pipeline werden getrennt kompiliert (`VK_PIPELINE_CREATE_LIBRARY_BIT_KHR`) und zur Laufzeit gelinkt (`VkPipelineLibraryCreateInfoKHR`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsGraphicsPipelineLibrary()` | Gibt an, ob die Geräte-Extension `VK_EXT_graphics_pipeline_library` aktiviert ist. | – | `true`, wenn Teile kompiliert und gelinkt werden können | – |
| `long compilePart(PipelineLibraryBackend.Part part, String key)` | Kompiliert einen Pipeline-Teil als Library. | `part`: Teil<br>`key`: Schlüssel der Teil-Konfiguration | Handle der Library | `IllegalStateException`: wenn die Extension nicht unterstützt wird |
| `long link(long[] parts)` | Linkt vier Teile (in `Part`-Reihenfolge) zu einer ausführbaren Pipeline. | `parts`: Handles aus `compilePart`, je Teil genau eines | Pipeline-Handle | `IllegalStateException`: wenn die Extension nicht unterstützt wird |

## `PipelineLibraryBackend.Part`

```text
static final enum PipelineLibraryBackend.Part
```

Getrennt kompilierbare Pipeline-Teile (`VkGraphicsPipelineLibraryFlagBitsEXT`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX_INPUT_INTERFACE` | Vertex-Input-Interface (Attribute, Topologie). |
| `PRE_RASTERIZATION_SHADERS` | Pre-Raster-Shader (Vertex-/Geometry-Shader, Viewport, Rasterisierung). |
| `FRAGMENT_SHADER` | Fragment-Shader (inkl. Depth/Stencil). |
| `FRAGMENT_OUTPUT_INTERFACE` | Fragment-Output-Interface (Attachment-Formate, Blend). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PipelineLibraryBackend.Part[] values()` | – | – | – | – |
| `static PipelineLibraryBackend.Part valueOf(String name)` | – | `name` | – | – |

## `PipelineLibraryLinker`

```text
final class PipelineLibraryLinker implements AutoCloseable
```

Vorlinkung von Grafik-Pipelines über `VK_EXT_graphics_pipeline_library` (`#4629`). Vertex-Input, Pre-Raster, Fragment-Shader und Fragment-Output werden je nach eigenem Schlüssel einmal kompiliert und geteilt (`precompile`); eine neue Material-Permutation aus bereits vorkompilierten Teilen kostet danach nur noch den Link (`link`). Fehlt ein Teil, wird er nachkompiliert; ohne Extension (`PipelineLibraryBackend#supportsGraphicsPipelineLibrary()`) fällt der Linker auf die monolithische Erzeugung zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PipelineLibraryLinker(PipelineLibraryBackend backend)` | Erzeugt den Linker. | `backend`: Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int precompile(PipelineLibraryLinker.Material material)` | Kompiliert alle Teile eines Materials vorab (z. B. in einem Hintergrund-Thread beim Laden); bereits vorhandene Teile werden wiederverwendet. | `material`: Material | Anzahl neu kompilierter Teile | – |
| `PipelineLibraryLinker.Linked link(PipelineLibraryLinker.Material material)` | Liefert die Pipeline einer Material-Permutation; ein neues Material aus vorkompilierten Teilen kostet nur einen Link. | `material`: Material | Pipeline samt Messwerten | – |
| `int permutationCount()` | Anzahl gelinkter Permutationen. | – | Anzahl | – |
| `int partCount(PipelineLibraryBackend.Part part)` | Anzahl geteilter, kompilierter Teile eines Typs. | `part`: Teil | Anzahl | – |
| `void close()` | Zerstört alle gelinkten Pipelines und Libraries. | – | – | – |

## `PipelineLibraryLinker.Linked`

```text
static final record PipelineLibraryLinker.Linked
```

Ergebnis von `link`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pipeline` | `long` | Pipeline-Handle |
| `linkNanos` | `long` | reine Linkzeit bzw. bei Fallback die Kompilierzeit in ns |
| `partsCompiled` | `int` | dabei nachkompilierte Teile (0 = reiner Link) |
| `usedFallback` | `boolean` | `true`, wenn monolithisch erzeugt wurde |
| `cachedByLinker` | `boolean` | `true`, wenn die Permutation bereits gelinkt war |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Linked(long pipeline, long linkNanos, int partsCompiled, boolean usedFallback, boolean cachedByLinker)` | – | `pipeline`<br>`linkNanos`<br>`partsCompiled`<br>`usedFallback`<br>`cachedByLinker` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pipeline()` | – | – | – | – |
| `long linkNanos()` | – | – | – | – |
| `int partsCompiled()` | – | – | – | – |
| `boolean usedFallback()` | – | – | – | – |
| `boolean cachedByLinker()` | – | – | – | – |

## `PipelineLibraryLinker.Material`

```text
static final record PipelineLibraryLinker.Material
```

Material-Permutation und die Schlüssel ihrer vier Teile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertexInput` | `String` | Schlüssel des Vertex-Input-Interfaces (Vertex-Layout) |
| `vertexShader` | `String` | Schlüssel der Pre-Raster-Shader |
| `fragmentShader` | `String` | Schlüssel des Fragment-Shaders |
| `outputFormat` | `String` | Schlüssel des Fragment-Output-Interfaces (Attachment-Formate, Blend) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material(String vertexInput, String vertexShader, String fragmentShader, String outputFormat)` | Prüft, dass kein Schlüssel `null` ist. | `vertexInput`: Vertex-Layout<br>`vertexShader`: Pre-Raster-Shader<br>`fragmentShader`: Fragment-Shader<br>`outputFormat`: Output-Interface | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vertexInput()` | – | – | – | – |
| `String vertexShader()` | – | – | – | – |
| `String fragmentShader()` | – | – | – | – |
| `String outputFormat()` | – | – | – | – |

## `PixelOutlinePass`

```text
final class PixelOutlinePass
```

Pixel-Art-Outline-Auto-Generator (#1572), CPU-Referenz. Transparente Pixel, die mindestens einen sichtbaren Nachbarn haben, werden mit der Umrissfarbe gefüllt. Dazu zählen auch transparente Löcher im Sprite. Der Umriss ist genau 1 Pixel breit; sichtbare Pixel bleiben unverändert. Nachbarschaft 4 erzeugt Kanten-, Nachbarschaft 8 auch Eckumrisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] outline(int[] argb, int width, int height, int outlineArgb, boolean eightNeighbour)` | Erzeugt einen Umriss um sichtbare Pixel. | `argb`: Eingabepixel als ARGB, Länge `width * height`<br>`width`: Bildbreite<br>`height`: Bildhöhe<br>`outlineArgb`: Umrissfarbe als ARGB<br>`eightNeighbour`: `true` für 8-Nachbarschaft, sonst 4-Nachbarschaft | neues Bild mit Umriss | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `PixelPerfectCamera`

```text
final class PixelPerfectCamera
```

Pixel-Raster-Kamera (`#1492`): Positionen bleiben subpixelgenau, gerendert wird auf ganzen Viewport-Pixeln mit ganzzahligem Zoom, sodass keine Pixelbreiten pulsieren. Ein nicht ganzzahliger Zoomwunsch wird auf die nächstkleinere ganze Zahl (mindestens `1`) gesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelPerfectCamera(double requestedZoom)` | Erzeugt die Kamera. | `requestedZoom`: gewünschte Viewport-Pixel je Welteinheit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPosition(double worldX, double worldY)` | Setzt die subpixelgenaue Weltposition der linken unteren Ecke. | `worldX`: X<br>`worldY`: Y | – | – |
| `int zoom()` | Ganzzahliger Zoom. | – | Viewport-Pixel je Welteinheit | – |
| `double x()` | Exakte Weltposition X. | – | X | – |
| `double y()` | Exakte Weltposition Y. | – | Y | – |
| `long pixelOffsetX()` | Auf Viewport-Pixel gerasterter Kameraversatz X. | – | Pixel | – |
| `long pixelOffsetY()` | Auf Viewport-Pixel gerasterter Kameraversatz Y. | – | Pixel | – |
| `long screenX(double worldX)` | Bildschirmposition einer Welt-X-Koordinate. | `worldX`: Welt-X | ganzzahliges Viewport-Pixel | – |
| `long screenY(double worldY)` | Bildschirmposition einer Welt-Y-Koordinate. | `worldY`: Welt-Y | ganzzahliges Viewport-Pixel | – |

## `PixelScalerPipeline`

```text
final class PixelScalerPipeline
```

Pixel-Art-Upscaling-Suite (`#1438`): vier umschaltbare Subpixel-Pässe (`Pass`) für Retro-Assets auf hochauflösenden Monitoren, jeweils als GLSL-Fragment-Shader (`FRAGMENT_SHADER_GLSL`) und als CPU-Referenz (`scaleRgb`) mit demselben Algorithmus. Algorithmen sind Eigenentwürfe im Stil der Vorbilder, keine Portierungen (xBRZ ist GPLv3 und kann in dieses MIT-Projekt nicht übernommen werden; ScaleFX und OmniScale liegen nur als Shader unter eigenen Lizenzen vor). Gemeinsam ist den drei kantengerichteten Pässen das Prinzip einer Zelle aus vier Quellpixeln `A B / C D` um den Ausgabepunkt: • Alle vier Ecken ähnlich: bilineare Interpolation (weiche Verläufe bleiben weich). • Genau eine Ecke weicht von den drei anderen ab und setzt sich nach außen fort (kein einzelner Punkt): 45°-Diagonalkante, die Ecke wird als Dreieck mit Kathetenlänge `0,5` abgeschnitten. Die Kante liegt exakt auf der idealen Diagonale durch die Mitten der Treppenstufen. • Zwei benachbarte Ecken gegen zwei andere: waagerechte bzw. senkrechte Kante an der Pixelgrenze. • Sonst (Punkte, Schachbrett, mehrere Farben): scharf gestellte Bilinear-Interpolation. Die Pässe unterscheiden sich in der Rampenbreite des Kantenübergangs und der Farbtoleranz: `Pass#XBRZ` (`1` Ausgabepixel Kantenglättung), `Pass#SCALEFX` (harte, scharfe Kanten ohne Mischfarben), `Pass#OMNISCALE` (`2` Pixel, großzügigere Toleranz für Verläufe). `Pass#SHARP_BILINEAR` ist die bekannte scharfe Bilinear-Skalierung ohne Kantenerkennung (Übergang genau ein Ausgabepixel breit). Quellpixel werden per `texelFetch` gelesen (`NEAREST`); die Skalierung muss nicht ganzzahlig sein, die Kantenglättung rechnet in Ausgabepixeln.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform ivec2 uSrcSize; uniform float uScale; uniform int uMode; uniform float uTolerance; uniform float uAa; out vec4 fragColor; vec3 px(ivec2 p) { return texelFetch(uSource, clamp(p, ivec2(0), uSrcSize - 1), 0).rgb; } bool sim(vec3 a, vec3 b) { vec3 d = a - b; return dot(d * d, vec3(0.299, 0.587, 0.114)) <= uTolerance; } float cover(float d) { return uAa <= 0.0 ? (d >= 0.0 ? 1.0 : 0.0) : clamp(0.5 + d / uAa, 0.0, 1.0); } vec2 ramp(vec2 t) { return uAa <= 0.0 ? step(vec2(0.5), t) : clamp((t - 0.5) * (uScale / uAa) + 0.5, 0.0, 1.0); } vec3 bil(vec3 a, vec3 b, vec3 c, vec3 d, vec2 w) { return mix(mix(a, b, w.x), mix(c, d, w.x), w.y); } vec3 cut(vec3 x, vec3 m, vec2 corner, vec2 t) { float d = (0.5 - (abs(t.x - corner.x) + abs(t.y - corner.y))) * 0.70710678 * uScale; return mix(m, x, cover(d)); } vec3 edgeDirected(ivec2 i, vec2 t, vec3 a, vec3 b, vec3 c, vec3 d) { bool ab = sim(a, b); bool ac = sim(a, c); bool ad = sim(a, d); bool bc = sim(b, c); bool bd = sim(b, d); bool cd = sim(c, d); if (ab && ac && ad && bc && bd && cd) { return bil(a, b, c, d, t); } if (bc && bd && cd && !ab && !ac && !ad) { if (sim(a, px(i + ivec2(-1, 0))) \|\| sim(a, px(i + ivec2(0, -1)))) { return cut(a, d, vec2(0.0, 0.0), t); } } else if (ac && ad && cd && !ab && !bc && !bd) { if (sim(b, px(i + ivec2(2, 0))) \|\| sim(b, px(i + ivec2(1, -1)))) { return cut(b, c, vec2(1.0, 0.0), t); } } else if (ab && ad && bd && !ac && !bc && !cd) { if (sim(c, px(i + ivec2(-1, 1))) \|\| sim(c, px(i + ivec2(0, 2)))) { return cut(c, b, vec2(0.0, 1.0), t); } } else if (ab && ac && bc && !ad && !bd && !cd) { if (sim(d, px(i + ivec2(2, 1))) \|\| sim(d, px(i + ivec2(1, 2)))) { return cut(d, a, vec2(1.0, 1.0), t); } } if (ab && cd && !ac && !bd) { return mix(mix(c, d, t.x), mix(a, b, t.x), cover((0.5 - t.y) * uScale)); } if (ac && bd && !ab && !cd) { return mix(mix(b, d, t.y), mix(a, c, t.y), cover((0.5 - t.x) * uScale)); } return bil(a, b, c, d, ramp(t)); } void main() { vec2 ps = gl_FragCoord.xy / uScale - 0.5; ivec2 i = ivec2(floor(ps)); vec2 t = ps - vec2(i); vec3 a = px(i); vec3 b = px(i + ivec2(1, 0)); vec3 c = px(i + ivec2(0, 1)); vec3 d = px(i + ivec2(1, 1)); vec3 result = uMode == 3 ? bil(a, b, c, d, ramp(t)) : edgeDirected(i, t, a, b, c, d); fragColor = vec4(result, 1.0); } "` | Fragment-Shader aller vier Pässe (Umschaltung über `uMode`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] scaleRgb(float[] rgb, int width, int height, int factor, PixelScalerPipeline.Pass pass)` | Skaliert ein RGB-Bild (CPU-Referenz). | `rgb`: Quelle, `3 · width · height` Float-Werte `0..1`, Zeile für Zeile<br>`width`: Quellbreite<br>`height`: Quellhöhe<br>`factor`: Skalierungsfaktor (`>= 1`); Ausgabe ist `width·factor × height·factor`<br>`pass`: Upscaling-Pass | Ausgabe, `3 · outW · outH` Float-Werte | – |

## `PixelScalerPipeline.GlPass`

```text
static final class PixelScalerPipeline.GlPass implements AutoCloseable
```

GPU-Ausführung des Pixel-Scalers (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Übersetzt das Programm und legt das leere VAO an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int srcWidth, int srcHeight, float scale, PixelScalerPipeline.Pass pass, int targetFbo, int outWidth, int outHeight)` | Skaliert die Quelltextur in das Ziel-FBO. | `sourceTexture`: RGBA-Quelltextur (Filter `NEAREST`)<br>`srcWidth`: Quellbreite<br>`srcHeight`: Quellhöhe<br>`scale`: Ausgabepixel je Quellpixel<br>`pass`: Pass<br>`targetFbo`: Ziel-Framebuffer<br>`outWidth`: Zielbreite<br>`outHeight`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `PixelScalerPipeline.Pass`

```text
static final enum PixelScalerPipeline.Pass
```

Umschaltbare Upscaling-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `XBRZ` | Kantengerichtet, `1` Ausgabepixel Kantenglättung, Toleranz `0,0144`. |
| `SCALEFX` | Kantengerichtet, harte Kanten ohne Mischfarben, strenge Toleranz `0,0036`. |
| `OMNISCALE` | Kantengerichtet, `2` Ausgabepixel weiche Kanten, großzügige Toleranz `0,04`. |
| `SHARP_BILINEAR` | Scharfe Bilinear-Skalierung ohne Kantenerkennung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PixelScalerPipeline.Pass[] values()` | – | – | – | – |
| `static PixelScalerPipeline.Pass valueOf(String name)` | – | `name` | – | – |
| `float tolerance()` | Liefert die Farbtoleranz (quadrierte, luma-gewichtete Distanz). | – | Toleranz | – |
| `float edgeWidth()` | Liefert die Rampenbreite des Kantenübergangs. | – | Ausgabepixel (`0` = hart) | – |

## `PixelSnapCamera3D`

```text
final class PixelSnapCamera3D
```

Orthografische Pixel-Art-3D-Kamera, deren Position im View-Space auf das virtuelle Pixel-Gitter einrastet (`#1722`). Die Position entlang Rechts- und Hoch-Achse wird auf Vielfache von `worldPerPixel()` gerundet, die Tiefe bleibt unverändert. Dadurch verschiebt sich das Bild nur um ganze Pixel; die Rasterisierung aller Kanten bleibt gleich. Die Garantie gilt für orthografische Projektion (bei Perspektive verschieben sich Tiefen verschieden stark). `Snap#residualX()` erlaubt beim Hochskalieren weiche Bewegung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelSnapCamera3D(int virtualWidth, int virtualHeight, float worldHeight)` | Erzeugt die Kamera. | `virtualWidth`: virtuelle Breite in Pixeln<br>`virtualHeight`: virtuelle Höhe in Pixeln<br>`worldHeight`: sichtbare Welthöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float worldPerPixel()` | Weltlänge eines virtuellen Pixels. | – | Weltlänge | – |
| `PixelSnapCamera3D.Snap snap(Vector3f position, Vector3f forward, Vector3f up)` | Rastet die Kameraposition ein. | `position`: gewünschte Position<br>`forward`: Blickrichtung<br>`up`: ungefähre Hoch-Richtung | Einrast-Ergebnis | – |
| `Matrix4f viewProjection(Vector3f position, Vector3f forward, Vector3f up)` | Baut View-Projektion für eine Position (mit `snap` gerastert zu übergeben). | `position`: Kameraposition<br>`forward`: Blickrichtung<br>`up`: ungefähre Hoch-Richtung | View-Projektions-Matrix | – |

## `PixelSnapCamera3D.Snap`

```text
static final record PixelSnapCamera3D.Snap
```

Ergebnis des Einrastens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | eingerastete Kameraposition |
| `pixelX` | `long` | Gitterindex entlang der Rechts-Achse |
| `pixelY` | `long` | Gitterindex entlang der Hoch-Achse |
| `residualX` | `float` | abgeschnittener Rest in virtuellen Pixeln (X) |
| `residualY` | `float` | abgeschnittener Rest in virtuellen Pixeln (Y) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snap(Vector3f position, long pixelX, long pixelY, float residualX, float residualY)` | – | `position`<br>`pixelX`<br>`pixelY`<br>`residualX`<br>`residualY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `long pixelX()` | – | – | – | – |
| `long pixelY()` | – | – | – | – |
| `float residualX()` | – | – | – | – |
| `float residualY()` | – | – | – | – |

## `PixelSnapMotion`

```text
final class PixelSnapMotion
```

Subpixel-Akkumulator mit gerasterter Renderposition (`#1144`). Die Physikposition wird ganzzahlig in `1 / (tickRate · 1000)` Pixel geführt, dadurch entsteht ohne Gleitkommadrift ein fester Bresenham-Rhythmus. Gerundet wird symmetrisch zum Startpunkt, beide Achsen schalten bei gleicher Geschwindigkeit im selben Tick.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PixelSnapMotion(int tickRate)` | Erzeugt den Akkumulator am Ursprung. | `tickRate`: Ticks je Sekunde | `IllegalArgumentException`: wenn `tickRate <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(int px, int py)` | Setzt die Position auf ganze Pixel. | `px`: Pixel X<br>`py`: Pixel Y | – | – |
| `void tick(double vx, double vy)` | Integriert einen Tick. | `vx`: Geschwindigkeit X in Pixel/s (auf 0,001 gerastert)<br>`vy`: Geschwindigkeit Y in Pixel/s (auf 0,001 gerastert) | – | – |
| `long pixelX()` | Gerasterte Renderposition X. | – | Pixel | – |
| `long pixelY()` | Gerasterte Renderposition Y. | – | Pixel | – |
| `double exactX()` | Exakte Physikposition X. | – | Pixel mit Nachkommaanteil | – |
| `double exactY()` | Exakte Physikposition Y. | – | Pixel mit Nachkommaanteil | – |

## `PlanarShadowProjector`

```text
final class PlanarShadowProjector
```

Flacht den Polygon-Schatten einer 2.5D-Figur per Scher-Projektion auf die Terrain-Ebene unter ihr ab (`#1721`). Die Ebene wird aus der Höhenfunktion unter dem Fußpunkt (zentrale Differenzen) abgeleitet. Jeder Eckpunkt wird entlang der Lichtrichtung auf diese Ebene gebracht und um `bias` entlang der Normale angehoben, liegt also nie unter der Schräge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlanarShadowProjector(float bias)` | Erzeugt den Projektor. | `bias`: Abstand über der Ebene gegen Z-Fighting, `>= 0` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlanarShadowProjector.Plane planeUnder(PlanarShadowProjector.HeightFunction terrain, float x, float z, float step)` | Bestimmt die lokale Terrain-Ebene unter einem Fußpunkt. | `terrain`: Höhenfunktion<br>`x`: Fußpunkt X<br>`z`: Fußpunkt Z<br>`step`: Abtastweite der Ableitung | Ebene | – |
| `float[] project(float[] vertices, Vector3f lightTravel, PlanarShadowProjector.Plane plane)` | Projiziert Polygon-Eckpunkte auf die Ebene. | `vertices`: Eckpunkte `x,y,z` fortlaufend<br>`lightTravel`: Ausbreitungsrichtung des Lichts (von der Lampe zum Boden)<br>`plane`: Zielebene | projizierte Eckpunkte; leeres Feld, wenn das Licht parallel zur Ebene oder von unten kommt | – |

## `PlanarShadowProjector.HeightFunction`

```text
static interface PlanarShadowProjector.HeightFunction
```

Höhenfunktion des Terrains.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float height(float x, float z)` | Liefert die Terrainhöhe. | `x`: Welt X<br>`z`: Welt Z | Höhe Y | – |

## `PlanarShadowProjector.Plane`

```text
static final record PlanarShadowProjector.Plane
```

Terrain-Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `point` | `Vector3f` | Punkt auf der Ebene |
| `normal` | `Vector3f` | normierte Normale nach oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plane(Vector3f point, Vector3f normal)` | – | `point`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float distance(Vector3f p)` | Vorzeichenbehafteter Abstand eines Punkts. | `p`: Punkt | Abstand, positiv über der Ebene | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f point()` | – | – | – | – |
| `Vector3f normal()` | – | – | – | – |

## `PlanarWaterPass`

```text
final class PlanarWaterPass implements AutoCloseable
```

Planare Wasserfläche: Brechung, Beer-Lambert-Absorption nach Wassertiefe, Uferschaum und animierte Grund-Kaustiken (`#1694`). Eingaben sind die Szene ohne Wasser und je Pixel die Wassertiefe in Metern über dem Grund (`0` = trocken). Der Weg durch das Wasser ist diese Tiefe (senkrechter Blick).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlanarWaterPass()` | Übersetzt den Shader; benötigt einen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] absorb(PlanarWaterPass.Water water, float[] bed, float depthM)` | Beer-Lambert-Farbe ohne Brechung, Kaustik und Schaum. | `water`: Wasser<br>`bed`: Grundfarbe<br>`depthM`: Wassertiefe in Metern | Farbe an der Oberfläche | – |
| `void render(int sceneTexture, int depthTexture, int targetFbo, int width, int height, PlanarWaterPass.Water water, float time)` | Rendert das Wasser über die Szene. | `sceneTexture`: Szene ohne Wasser<br>`depthTexture`: Wassertiefe in Metern (R, Float)<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe<br>`water`: Wassereigenschaften<br>`time`: Zeit in Sekunden | – | – |
| `void close()` | – | – | – | – |

## `PlanarWaterPass.Water`

```text
static final record PlanarWaterPass.Water
```

Wassereigenschaften.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `absorption` | `float[]` | Absorptionskoeffizient je Meter (RGB) |
| `deepColor` | `float[]` | Farbe unendlich tiefen Wassers |
| `refraction` | `float` | Stärke der Brechung in UV-Einheiten |
| `caustics` | `float` | Helligkeit der Kaustiken |
| `foamDepth` | `float` | Wassertiefe in Metern, bis zu der Schaum liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Water(float[] absorption, float[] deepColor, float refraction, float caustics, float foamDepth)` | – | `absorption`<br>`deepColor`<br>`refraction`<br>`caustics`<br>`foamDepth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] absorption()` | – | – | – | – |
| `float[] deepColor()` | – | – | – | – |
| `float refraction()` | – | – | – | – |
| `float caustics()` | – | – | – | – |
| `float foamDepth()` | – | – | – | – |

## `PlanckBlackbodyColor`

```text
final class PlanckBlackbodyColor
```

Planck-Schwarzkörper als lineare RGB-Farbe für Farbtemperaturen von 1.800 K bis 12.000 K (`#1595`). Das Spektrum wird über den Planck-Strahler integriert, mit der mehrlappigen Gauß-Näherung der CIE-1931- Farbabgleichfunktionen (Wyman, Sloan und Shirley 2013). Die XYZ-Werte werden nach linearem sRGB (D65) umgerechnet und so skaliert, dass die größte Komponente 1 ist. Der Planck-Strahler ist kein D65-Weißpunkt: bei 6.500 K liegt er rund `5e-3` in der Chromazität y neben D65. Das Ziel "1e-4 zu D65" ist daher mit diesem Modell nicht erreichbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] linearRgb(double kelvin)` | Lineare RGB-Farbe eines Schwarzkörpers. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000` | lineares RGB, größte Komponente gleich 1 | – |
| `static double[] chromaticity(double kelvin)` | CIE-1931-Chromazität eines Schwarzkörpers. | `kelvin`: Farbtemperatur in Kelvin, `1800..12000` | `{x, y}` | – |

## `PlatformerMotor2D`

```text
final class PlatformerMotor2D
```

Platformer-Motor (`#1046`) mit gedämpftem Wandgleiten, gerichtetem Wand-Absprung samt Input-Lock und automatischer Corner-Correction an Deckenkanten. Der Körper ist ein AABB (`x, y` = linke obere Ecke, Y nach unten) in Pixeln. Bewegung erfolgt achsenweise in Teilschritten von höchstens einem Pixel mit Bisektion der letzten Strecke, ist also unabhängig von der Schrittweite tunnelsicher. • Wandgleiten: in der Luft, fallend und mit Eingabe gegen eine Wand wird die Schwerkraft gedämpft und die Fallgeschwindigkeit auf `wallSlideSpeed` begrenzt. • Wand-Absprung: Sprung an der Wand setzt eine Geschwindigkeit von der Wand weg; für `wallJumpLockTime` Sekunden wird die horizontale Eingabe ignoriert. • Corner-Correction: stößt der Kopf beim Aufsteigen an eine Deckenkante und genügt eine horizontale Verschiebung von höchstens `cornerCorrection` Pixeln, um frei zu kommen, wird X verschoben und die Aufwärtsbewegung ohne Geschwindigkeitsverlust fortgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformerMotor2D(SolidWorld2D world, PlatformerMotor2D.Config config, double width, double height)` | Erzeugt einen Motor. | `world`: Kollisionswelt<br>`config`: Parameter<br>`width`: Körperbreite in px<br>`height`: Körperhöhe in px | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPosition(double px, double py)` | Setzt die Position und löscht die Geschwindigkeit. | `px`: linke Kante<br>`py`: obere Kante | – | – |
| `void setVelocity(double nvx, double nvy)` | Setzt die Geschwindigkeit. | `nvx`: X-Geschwindigkeit in px/s<br>`nvy`: Y-Geschwindigkeit in px/s | – | – |
| `double x()` | Linke Kante. | – | X | – |
| `double y()` | Obere Kante. | – | Y | – |
| `double vx()` | X-Geschwindigkeit. | – | px/s | – |
| `double vy()` | Y-Geschwindigkeit. | – | px/s (positiv = abwärts) | – |
| `double width()` | Körperbreite. | – | Breite in px | – |
| `double height()` | Körperhöhe. | – | Höhe in px | – |
| `int facing()` | Blickrichtung (Richtung der zuletzt gedrückten horizontalen Eingabe). | – | `-1` oder `1` | – |
| `boolean isGrounded()` | Steht der Körper auf festem Grund? | – | `true` am Boden | – |
| `boolean isWallSliding()` | Gleitet der Körper gerade an einer Wand? | – | `true` beim Wandgleiten | – |
| `int wallDirection()` | Wandkontakt. | – | `-1` links, `1` rechts, `0` keiner | – |
| `double inputLockRemaining()` | Verbleibende Input-Lock-Zeit nach einem Wand-Absprung. | – | Sekunden | – |
| `void setJumpGravity(JumpGravity2D curve)` | Aktiviert die phasenabhängige Sprung-Schwerkraft (`#1087`). | `curve`: Kurve oder `null` für die konstante Schwerkraft aus `Config` | – | – |
| `void step(double dt, double moveX, boolean jumpPressed)` | Simuliert einen Zeitschritt mit gehaltener Sprungtaste. | `dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe in `[-1, 1]`<br>`jumpPressed`: `true` im Frame des Tastendrucks | – | – |
| `void step(double dt, double moveX, boolean jumpPressed, boolean jumpHeld)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe in `[-1, 1]`<br>`jumpPressed`: `true` im Frame des Tastendrucks<br>`jumpHeld`: `true`, solange die Sprungtaste gehalten wird (wirkt nur mit `setJumpGravity`) | – | – |
| `void carry(double dx, double dy)` | Verschiebt den Körper mit Kollision, ohne Eingabe (Förderbänder, `#1094`). | `dx`: Versatz X<br>`dy`: Versatz Y | – | – |

## `PlatformerMotor2D.Config`

```text
static final record PlatformerMotor2D.Config
```

Bewegungsparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gravity` | `double` | Schwerkraft in px/s² |
| `maxFallSpeed` | `double` | maximale Fallgeschwindigkeit in px/s |
| `runSpeed` | `double` | Lauftempo in px/s |
| `groundAccel` | `double` | Bodenbeschleunigung in px/s² |
| `airAccel` | `double` | Luftbeschleunigung in px/s² |
| `jumpSpeed` | `double` | Absprunggeschwindigkeit nach oben in px/s |
| `wallSlideSpeed` | `double` | maximale Fallgeschwindigkeit beim Wandgleiten in px/s |
| `wallSlideGravityScale` | `double` | Schwerkraftfaktor beim Wandgleiten (Dämpfung) |
| `wallJumpSpeedX` | `double` | horizontale Absprunggeschwindigkeit von der Wand weg in px/s |
| `wallJumpSpeedY` | `double` | vertikale Absprunggeschwindigkeit in px/s |
| `wallJumpLockTime` | `double` | Dauer des Input-Locks nach dem Wand-Absprung in s |
| `cornerCorrection` | `double` | maximale automatische X-Verschiebung an Deckenkanten in px |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double gravity, double maxFallSpeed, double runSpeed, double groundAccel, double airAccel, double jumpSpeed, double wallSlideSpeed, double wallSlideGravityScale, double wallJumpSpeedX, double wallJumpSpeedY, double wallJumpLockTime, double cornerCorrection)` | – | `gravity`<br>`maxFallSpeed`<br>`runSpeed`<br>`groundAccel`<br>`airAccel`<br>`jumpSpeed`<br>`wallSlideSpeed`<br>`wallSlideGravityScale`<br>`wallJumpSpeedX`<br>`wallJumpSpeedY`<br>`wallJumpLockTime`<br>`cornerCorrection` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformerMotor2D.Config defaults()` | Standardwerte. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double gravity()` | – | – | – | – |
| `double maxFallSpeed()` | – | – | – | – |
| `double runSpeed()` | – | – | – | – |
| `double groundAccel()` | – | – | – | – |
| `double airAccel()` | – | – | – | – |
| `double jumpSpeed()` | – | – | – | – |
| `double wallSlideSpeed()` | – | – | – | – |
| `double wallSlideGravityScale()` | – | – | – | – |
| `double wallJumpSpeedX()` | – | – | – | – |
| `double wallJumpSpeedY()` | – | – | – | – |
| `double wallJumpLockTime()` | – | – | – | – |
| `double cornerCorrection()` | – | – | – | – |

## `PlayRateWarp`

```text
final class PlayRateWarp
```

Kombiniert Playrate-Skalierung innerhalb fester Grenzen mit `StrideWarper` (`#4912`). Bestimmt zunächst den geklemmten Wiedergabefaktor `playRate = clamp(actualSpeed / clipSpeed, min, max)`. Den verbleibenden Geschwindigkeitsanteil `actualSpeed / playRate` gibt die Klasse an den `StrideWarper` weiter, sodass das Produkt aus Playrate und Schrittweite exakt dem Verhältnis `actualSpeed / clipSpeed` entspricht und Fußrutschen minimiert wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayRateWarp(StrideWarper strideWarper, float minPlayRate, float maxPlayRate)` | Erzeugt einen kombinierten Playrate-/Stride-Controller. | `strideWarper`: zugehöriger `StrideWarper`<br>`minPlayRate`: minimale Abspielgeschwindigkeit (&gt; 0)<br>`maxPlayRate`: maximale Abspielgeschwindigkeit (&ge; `minPlayRate`) | `IllegalArgumentException`: bei ungültigen Grenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float computePlayRate(float clipSpeed, float actualSpeed)` | Berechnet den geklemmten Wiedergabefaktor für das Verhältnis `actualSpeed / clipSpeed`. | `clipSpeed`: Geschwindigkeit des Clips in m/s<br>`actualSpeed`: tatsächliche Charaktergeschwindigkeit in m/s | geklemmter Playrate-Faktor | – |
| `PlayRateWarp.Result apply(PoseBuffer pose, int poseIndex, float clipSpeed, float actualSpeed, float clipDirX, float clipDirZ, float moveDirX, float moveDirZ, float groundY)` | Berechnet Playrate und wendet den Restanteil per `StrideWarper` auf die Pose an. | `pose`: Pose-Puffer (wird in-place verändert)<br>`poseIndex`: Index der Pose<br>`clipSpeed`: Geschwindigkeit des Clips in m/s<br>`actualSpeed`: tatsächliche Geschwindigkeit in m/s<br>`clipDirX`: Vorwärtsrichtung X des Clips<br>`clipDirZ`: Vorwärtsrichtung Z des Clips<br>`moveDirX`: Bewegungsrichtung X im Modellraum<br>`moveDirZ`: Bewegungsrichtung Z im Modellraum<br>`groundY`: Bodenhöhe im Modellraum | Ergebnis mit Playrate, Stride-Faktor und Gesamtfaktor | – |
| `float minPlayRate()` | Liefert die minimale Playrate. | – | minimale Playrate | – |
| `float maxPlayRate()` | Liefert die maximale Playrate. | – | maximale Playrate | – |

## `PlayRateWarp.Result`

```text
static final record PlayRateWarp.Result
```

Ergebnis der kombinierten Playrate- und Stride-Anpassung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playRate` | `float` | geklemmter Abspielgeschwindigkeitsfaktor |
| `strideScale` | `float` | vom `StrideWarper` angewendeter Schrittweitenfaktor |
| `residualClipSpeed` | `float` | effektive Zielgeschwindigkeit für den `StrideWarper` |
| `combinedRatio` | `float` | Produkt `playRate * strideScale` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float playRate, float strideScale, float residualClipSpeed, float combinedRatio)` | – | `playRate`<br>`strideScale`<br>`residualClipSpeed`<br>`combinedRatio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float playRate()` | – | – | – | – |
| `float strideScale()` | – | – | – | – |
| `float residualClipSpeed()` | – | – | – | – |
| `float combinedRatio()` | – | – | – | – |

## `PointLightShadowAtlas`

```text
final class PointLightShadowAtlas
```

Omnidirektionale Point-Light-Shadow-Cubemap-Atlas-Verwaltung (`#1645`). Jedes schattenwerfende Punktlicht belegt 6 quadratische Kacheln (die Würfelflächen `+X, −X, +Y, −Y, +Z, −Z`) in einem festen `{@value #ATLAS_SIZE}`×`{@value #ATLAS_SIZE}`-Atlas. Die Kachelgröße hängt von der Entfernung zur Kamera ab: `512` px nah, `256` px mittel, `128` px fern (`Settings`). Passt die Wunschbelegung nicht in den Atlas, werden zuerst die am weitesten entfernten Lichter eine Stufe herabgestuft (512 → 256 → 128); erst wenn selbst alle Lichter mit 128 px nicht passen, verlieren die entferntesten Lichter ihren Schatten (`Result#unshadowed()`). Die Platzierung arbeitet auf einem Raster aus 128-px-Zellen (`{@value #GRID}`×`{@value #GRID}`). Alle Kantenlängen sind Zweierpotenzen; werden die Kacheln absteigend nach Größe an ausgerichteten Positionen abgelegt, gelingt die Packung immer, sobald die Gesamtfläche in den Atlas passt – es gibt keinen Überlauf und keine Fragmentierung. Mit `16` Lichtern sind selbst im ungünstigsten Fall (alle nah) nach Herabstufung höchstens `16·6·128² = 1,5 Mpx` von `16,8 Mpx` belegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ATLAS_SIZE` | `int` | `4096` | Kantenlänge des Atlas in Pixeln. |
| `MIN_TILE` | `int` | `128` | Kleinste Kachelkante in Pixeln (Rasterzelle). |
| `GRID` | `int` | `32` | Zellen je Atlaskante. |
| `FACES` | `int` | `6` | Würfelflächen je Licht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointLightShadowAtlas.Result allocate(List<PointLightShadowAtlas.Light> lights, Vec3 camera, PointLightShadowAtlas.Settings settings)` | Teilt den Atlas den Lichtern zu. | `lights`: Lichter<br>`camera`: Kameraposition<br>`settings`: Entfernungsstufen | Belegung ohne Überlauf | – |
| `static double[] atlasTexel(PointLightShadowAtlas.Entry entry, double dx, double dy, double dz)` | Bildet eine Richtung vom Licht auf Atlas-Texelkoordinaten ab (Fläche per größter Achse, Texelmitten-Klemmung, damit der Zugriff die Kachel nie verlässt). | `entry`: Belegung des Lichts<br>`dx`: Richtung X (Weltraum, relativ zum Licht)<br>`dy`: Richtung Y<br>`dz`: Richtung Z | `{x, y}` in Atlas-Pixeln, innerhalb der Kachel der getroffenen Fläche | – |

## `PointLightShadowAtlas.Entry`

```text
static final record PointLightShadowAtlas.Entry
```

Belegung eines Lichts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lightId` | `int` | Kennung des Lichts |
| `tileSize` | `int` | Kachelkante der sechs Flächen |
| `faces` | `List<PointLightShadowAtlas.Tile>` | sechs Kacheln in der Reihenfolge `+X, −X, +Y, −Y, +Z, −Z` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(int lightId, int tileSize, List<PointLightShadowAtlas.Tile> faces)` | Kopiert die Kachelliste unveränderlich. | `lightId`<br>`tileSize`<br>`faces` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lightId()` | – | – | – | – |
| `int tileSize()` | – | – | – | – |
| `List<PointLightShadowAtlas.Tile> faces()` | – | – | – | – |

## `PointLightShadowAtlas.Light`

```text
static final record PointLightShadowAtlas.Light
```

Schattenwerfendes Punktlicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | eindeutige Kennung |
| `position` | `Vec3` | Weltposition |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(int id, Vec3 position)` | – | `id`<br>`position` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |

## `PointLightShadowAtlas.Result`

```text
static final record PointLightShadowAtlas.Result
```

Ergebnis einer Belegung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<PointLightShadowAtlas.Entry>` | Belegungen der schattenwerfenden Lichter |
| `unshadowed` | `List<Integer>` | Kennungen der Lichter ohne Schatten (nur bei mehr als rund 170 Lichtern) |
| `usedPixels` | `long` | belegte Pixel im Atlas |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<PointLightShadowAtlas.Entry> entries, List<Integer> unshadowed, long usedPixels)` | Kopiert die Listen unveränderlich. | `entries`<br>`unshadowed`<br>`usedPixels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PointLightShadowAtlas.Entry> entries()` | – | – | – | – |
| `List<Integer> unshadowed()` | – | – | – | – |
| `long usedPixels()` | – | – | – | – |

## `PointLightShadowAtlas.Settings`

```text
static final record PointLightShadowAtlas.Settings
```

Entfernungsstufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nearDistance` | `double` | Entfernung bis zu der 512 px gelten |
| `midDistance` | `double` | Entfernung bis zu der 256 px gelten (darüber 128 px) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(double nearDistance, double midDistance)` | Prüft die Parameter. | `nearDistance`<br>`midDistance` | `IllegalArgumentException`: bei `nearDistance < 0` oder `midDistance < nearDistance` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double nearDistance()` | – | – | – | – |
| `double midDistance()` | – | – | – | – |

## `PointLightShadowAtlas.Tile`

```text
static final record PointLightShadowAtlas.Tile
```

Kachel im Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante in Pixeln |
| `y` | `int` | obere Kante in Pixeln |
| `size` | `int` | Kantenlänge in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tile(int x, int y, int size)` | – | `x`<br>`y`<br>`size` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] uvRect()` | Liefert die normierten Atlas-Koordinaten der Kachel. | – | `{u0, v0, u1, v1}` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int size()` | – | – | – | – |

## `PolicyInferenceBridge`

```text
final class PolicyInferenceBridge
```

Deterministische Policy-Inferenz für 2D-Bewegungsagenten mit einem flachen Mehrschicht-Perzeptron (Ziel `#1211`). Gewichte liegen als flache Arrays vor (Zeilen = Ausgabe, Spalten = Eingabe, Schichten hintereinander). Verborgene Schichten nutzen ReLU, die Ausgabe ist linear. Die Auswertung ist sequenziell und ohne Allokation pro Tick; gleiche Eingaben liefern bitgleiche Ausgaben. Ein Import von ONNX-Dateien ist nicht Teil dieser Klasse; Gewichte werden direkt übergeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolicyInferenceBridge(int[] layerSizes, float[] weights, float[] biases)` | Erzeugt die Brücke aus Schichtgrößen und flachen Gewichten. | `layerSizes`: Größen aller Schichten inklusive Eingabe und Ausgabe, mindestens zwei Einträge<br>`weights`: Gewichte aller Schichten hintereinander, je Schicht zeilenweise<br>`biases`: Verschiebungen aller Schichten hintereinander | `IllegalArgumentException`: bei unpassenden Längen oder ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int inputSize()` | Liefert die Eingabegröße. | – | Anzahl der Eingabewerte | – |
| `int outputSize()` | Liefert die Ausgabegröße. | – | Anzahl der Ausgabewerte | – |
| `void infer(float[] observation, float[] output)` | Wertet das Netz für einen Agenten aus. | `observation`: Eingabevektor der Länge `inputSize()`<br>`output`: Ausgabevektor der Länge `outputSize()`, wird überschrieben | – | `IllegalArgumentException`: bei falschen Feldlängen |
| `void inferBatch(float[] observations, int agents, float[] outputs)` | Wertet das Netz für mehrere Agenten nacheinander aus; Eingaben und Ausgaben liegen flach hintereinander. | `observations`: Eingaben aller Agenten, je `inputSize()` Werte<br>`agents`: Anzahl der Agenten<br>`outputs`: Ausgaben aller Agenten, je `outputSize()` Werte | – | `IllegalArgumentException`: bei zu kleinen Feldern |

## `PortalFrustumClipper`

```text
final class PortalFrustumClipper
```

Rekursives Portal-Rendering durch Verengen des Sichtkegels (`#3844`). Der Clipper erzeugt aus einem `PortalSectorCuller` einen `Plan`: je durchquertem Portal einen `Pass` mit dem auf das projizierte Portal-Rechteck verengten Sichtkegel, der Stencil-Referenz (= Rekursionstiefe, siehe `PortalStencilPass`) und den darin liegenden Meshes. Meshes, die in keinem Kegel liegen — hinter Wänden, außerhalb der Portalöffnungen, hinter geschlossenen Portalen oder hinter der Kamera —, landen in `Plan#discarded()` und werden nie gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalFrustumClipper(PortalSectorCuller culler)` | Erzeugt den Clipper. | `culler`: Sektoren, Meshes und Portale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PortalFrustumClipper.Plan clip(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ)` | Berechnet den Render-Plan für eine Kameraposition. | `viewProjection`: View-Projektions-Matrix (OpenGL-Clip-Raum)<br>`eyeX`: Kameraposition X<br>`eyeY`: Kameraposition Y<br>`eyeZ`: Kameraposition Z | Plan; ohne Kamera-Sektor leer, alle Meshes verworfen | – |

## `PortalFrustumClipper.Pass`

```text
static final record PortalFrustumClipper.Pass
```

Ein Zeichendurchgang für einen Sektor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sector` | `int` | Sektor-Index |
| `viaPortal` | `int` | durchquertes Portal oder `-1` für den Kamera-Sektor |
| `depth` | `int` | Rekursionstiefe (Anzahl durchquerter Portale) |
| `stencilRef` | `int` | Stencil-Wert, auf den dieser Durchgang per `EQUAL` testet (`== depth`) |
| `meshes` | `List<String>` | im verengten Kegel liegende Meshes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(int sector, int viaPortal, int depth, int stencilRef, List<String> meshes)` | – | `sector`<br>`viaPortal`<br>`depth`<br>`stencilRef`<br>`meshes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sector()` | – | – | – | – |
| `int viaPortal()` | – | – | – | – |
| `int depth()` | – | – | – | – |
| `int stencilRef()` | – | – | – | – |
| `List<String> meshes()` | – | – | – | – |

## `PortalFrustumClipper.Plan`

```text
static final record PortalFrustumClipper.Plan
```

Ergebnis eines Clip-Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `passes` | `List<PortalFrustumClipper.Pass>` | Durchgänge in Zeichenreihenfolge (Tiefensuche) |
| `visible` | `Set<String>` | Meshes, die in mindestens einem Durchgang gezeichnet werden |
| `discarded` | `Set<String>` | Meshes, die der Clipper vollständig verwirft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(List<PortalFrustumClipper.Pass> passes, Set<String> visible, Set<String> discarded)` | – | `passes`<br>`visible`<br>`discarded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int maxDepth()` | Größte Rekursionstiefe des Plans. | – | Tiefe (`0`, wenn nur der Kamera-Sektor gezeichnet wird, `-1` ohne Durchgänge) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PortalFrustumClipper.Pass> passes()` | – | – | – | – |
| `Set<String> visible()` | – | – | – | – |
| `Set<String> discarded()` | – | – | – | – |

## `PortalRenderPass`

```text
final class PortalRenderPass implements AutoCloseable
```

Rekursives Portal- und Spiegel-Rendering per Stencil (`#1530`), auf den Zuständen von `PortalStencilPass`. Ein Portal ist das Rechteck `[-halfW, halfW] x [-halfH, halfH]` in seiner lokalen xy-Ebene, Vorderseite `+z`. Zeigt ein Portal auf sich selbst, ist es ein Spiegel. Die Rekursion endet bei `maxDepth`; je Frame entstehen keine GL-Objekte. Das Ziel braucht Tiefen- und Stencilpuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalRenderPass()` | Erzeugt den Pass (GL-Kontext erforderlich). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(Matrix4f view, Matrix4f proj, List<PortalRenderPass.Portal> portals, int maxDepth, PortalRenderPass.Scene scene)` | Rendert die Szene mit Portalen; Farbe, Tiefe und Stencil müssen geleert sein. | `view`: Kamera-View<br>`proj`: Projektion<br>`portals`: Portale<br>`maxDepth`: größte Rekursionstiefe (`0..16`)<br>`scene`: Szene | – | – |
| `int sectorsDrawn()` | Zahl der im letzten Frame gezeichneten Sektoren. | – | Anzahl | – |
| `int deepestLevel()` | Größte erreichte Tiefe im letzten Frame. | – | Tiefe | – |
| `void close()` | – | – | – | – |

## `PortalRenderPass.Portal`

```text
static final record PortalRenderPass.Portal
```

Ein Portal.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `transform` | `Matrix4f` | Welt aus lokal (ohne Skalierung) |
| `halfW` | `float` | halbe Breite |
| `halfH` | `float` | halbe Höhe |
| `linked` | `int` | Index des Ausgangsportals (eigener Index = Spiegel) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Portal(Matrix4f transform, float halfW, float halfH, int linked)` | – | `transform`<br>`halfW`<br>`halfH`<br>`linked` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Matrix4f transform()` | – | – | – | – |
| `float halfW()` | – | – | – | – |
| `float halfH()` | – | – | – | – |
| `int linked()` | – | – | – | – |

## `PortalRenderPass.Scene`

```text
static interface PortalRenderPass.Scene
```

Zeichnet die Szene einer Rekursionsstufe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(Matrix4f viewProjection, int depth)` | Zeichnet mit aktivem Stencil- und Tiefentest (Zustände nicht ändern). | `viewProjection`: Kameramatrix der Stufe<br>`depth`: Rekursionsstufe | – | – |

## `PortalSectorCuller`

```text
final class PortalSectorCuller
```

Portal- und Sektor-basiertes Occlusion-Culling für Innenarchitektur (`#1648`). Geschlossene Räume sind Sektoren; sie sind über rechteckige Portal-Öffnungen (Türen, Fenster) verbunden. Ausgehend vom Sektor der Kamera wird der Sichtkegel rekursiv beschnitten: Für jedes offene Portal, das im aktuellen Kegel liegt, entsteht ein engerer Kegel aus den vier Ebenen durch Kameraposition und Portalkante sowie der Portalebene selbst. Nur Meshes, deren Hüllquader alle Ebenen des jeweiligen Kegels schneidet, gelten als sichtbar. Ein geschlossenes Portal (open = false) beendet die Rekursion; Zyklen werden pro Pfad verhindert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalSectorCuller()` | Erzeugt den Culler mit einer maximalen Portal-Rekursionstiefe von 32. | – | – |
| `PortalSectorCuller(int maxDepth)` | Erzeugt den Culler. | `maxDepth`: maximale Anzahl durchquerter Portale entlang eines Sichtpfads | `IllegalArgumentException`: wenn `maxDepth < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addSector(String id, PortalSectorCuller.Aabb bounds)` | Legt einen Raum-Sektor an. | `id`: Name des Sektors<br>`bounds`: Raumvolumen (dient der Zuordnung der Kamera) | Sektor-Index | – |
| `void addMesh(int sector, String id, PortalSectorCuller.Aabb bounds)` | Ordnet einem Sektor ein Mesh zu. | `sector`: Sektor-Index<br>`id`: Mesh-Kennung<br>`bounds`: Hüllquader des Meshes | – | – |
| `int addPortal(int sectorA, int sectorB, double[][] corners)` | Verbindet zwei Sektoren über eine rechteckige Öffnung. Das Portal ist anfangs offen. | `sectorA`: Sektor-Index A<br>`sectorB`: Sektor-Index B<br>`corners`: vier Eckpunkte `[4][3]` des Rechtecks in Umlaufreihenfolge | Portal-Index | `IllegalArgumentException`: wenn nicht genau vier Ecken mit je drei Koordinaten übergeben werden |
| `void setPortalOpen(int portal, boolean open)` | Öffnet oder schließt ein Portal (z. B. eine Tür). | `portal`: Portal-Index<br>`open`: `true` = offen | – | – |
| `PortalSectorCuller.Result cull(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ)` | Ermittelt die sichtbaren Meshes. | `viewProjection`: View-Projektions-Matrix (OpenGL-Clip-Raum, `−w ≤ z ≤ w`)<br>`eyeX`: Kameraposition X<br>`eyeY`: Kameraposition Y<br>`eyeZ`: Kameraposition Z | sichtbare Meshes je Sektor | – |
| `int sectorCount()` | Liefert die Anzahl der Sektoren. | – | Anzahl | – |
| `int meshCount()` | Liefert die Anzahl aller registrierten Meshes. | – | Anzahl | – |

## `PortalSectorCuller.Aabb`

```text
static final record PortalSectorCuller.Aabb
```

Achsparalleler Hüllquader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | kleinste X-Koordinate |
| `minY` | `double` | kleinste Y-Koordinate |
| `minZ` | `double` | kleinste Z-Koordinate |
| `maxX` | `double` | größte X-Koordinate |
| `maxY` | `double` | größte Y-Koordinate |
| `maxZ` | `double` | größte Z-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(double x, double y, double z)` | Prüft, ob ein Punkt im Quader liegt (Ränder eingeschlossen). | `x`: X<br>`y`: Y<br>`z`: Z | `true`, wenn enthalten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double minZ()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double maxZ()` | – | – | – | – |

## `PortalSectorCuller.Result`

```text
static final record PortalSectorCuller.Result
```

Ergebnis eines Culling-Durchlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cameraSector` | `int` | Index des Kamera-Sektors oder `-1`, wenn die Kamera in keinem Sektor liegt |
| `visibleMeshes` | `List<List<String>>` | sichtbare Mesh-Kennungen je Sektor (Index = Sektor-Index, nie `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int cameraSector, List<List<String>> visibleMeshes)` | – | `cameraSector`<br>`visibleMeshes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int visibleCount(int sector)` | Zählt die sichtbaren Meshes eines Sektors. | `sector`: Sektor-Index | Anzahl | – |
| `int totalVisible()` | Zählt alle sichtbaren Meshes. | – | Anzahl über alle Sektoren | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int cameraSector()` | – | – | – | – |
| `List<List<String>> visibleMeshes()` | – | – | – | – |

## `PortalStencilPass`

```text
final class PortalStencilPass
```

Stencil- und Tiefenpuffer-Maskierung für rekursives Portal-Rendering (`#3844`). Je Rekursionsstufe `d` (Stencil-Wert des umgebenden Sektors) laufen vier Schritte mit demselben Portal-Rechteck: `Phase#MARK_PORTAL` erhöht den Stencil innerhalb des sichtbaren Portals auf `d + 1`; `Phase#CLEAR_DEPTH` setzt dort die Tiefe auf die Fernebene zurück; `Phase#DRAW_SECTOR` zeichnet den dahinterliegenden Sektor nur innerhalb der Maske; `Phase#RESTORE_DEPTH` schreibt die Portal-Tiefe zurück und senkt den Stencil wieder auf `d`, damit die Außenwelt korrekt verdeckt bleibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PortalStencilPass.Step> steps(int depth)` | Liefert die vier Zustände einer Rekursionsstufe. | `depth`: Stencil-Wert des umgebenden Sektors (Kamera-Sektor = 0) | Schritte in Zeichenreihenfolge | `IllegalArgumentException`: wenn `depth` negativ ist oder `254` überschreitet |
| `static void apply(PortalStencilPass.Step step)` | Setzt den Zustand im aktuellen GL-Kontext (Stencil-Test wird eingeschaltet). | `step`: Zustand | – | – |
| `static void reset()` | Stellt Farb-/Tiefenmaske zurück und schaltet den Stencil-Test aus. | – | – | – |

## `PortalStencilPass.Phase`

```text
static final enum PortalStencilPass.Phase
```

Schritte einer Rekursionsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MARK_PORTAL` | Portal-Quad zeichnen: Stencil `d → d + 1`, nur wo es nicht verdeckt ist. |
| `CLEAR_DEPTH` | Portal-Quad auf Fernebene zeichnen: Tiefe in der Maske zurücksetzen. |
| `DRAW_SECTOR` | Meshes des Sektors zeichnen, Test `stencil == d + 1`. |
| `RESTORE_DEPTH` | Portal-Quad mit echter Tiefe zeichnen: Tiefe sichern, Stencil `d + 1 → d`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortalStencilPass.Phase[] values()` | – | – | – | – |
| `static PortalStencilPass.Phase valueOf(String name)` | – | `name` | – | – |

## `PortalStencilPass.Step`

```text
static final record PortalStencilPass.Step
```

Ein Render-Zustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `PortalStencilPass.Phase` | Schritt |
| `colorWrite` | `boolean` | ob Farbe geschrieben wird |
| `depthWrite` | `boolean` | ob Tiefe geschrieben wird |
| `depthFunc` | `int` | GL-Tiefenvergleich |
| `stencilRef` | `int` | Referenzwert des Stencil-Tests (`EQUAL`) |
| `stencilOpPass` | `int` | Stencil-Operation bei bestandenem Test (`GL_KEEP`, `GL_INCR`, `GL_DECR`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(PortalStencilPass.Phase phase, boolean colorWrite, boolean depthWrite, int depthFunc, int stencilRef, int stencilOpPass)` | – | `phase`<br>`colorWrite`<br>`depthWrite`<br>`depthFunc`<br>`stencilRef`<br>`stencilOpPass` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PortalStencilPass.Phase phase()` | – | – | – | – |
| `boolean colorWrite()` | – | – | – | – |
| `boolean depthWrite()` | – | – | – | – |
| `int depthFunc()` | – | – | – | – |
| `int stencilRef()` | – | – | – | – |
| `int stencilOpPass()` | – | – | – | – |

## `PoseBuffer`

```text
final class PoseBuffer
```

Structure-of-Arrays-Pose-Speicher für 3D-Skelette (`#4822`). Ein Puffer enthält `poseCount()` lokale Posen eines `SkeletonAsset`s in einem Off-Heap-Segment (`ByteBuffer#allocateDirect(int)`, auf `{@value #ALIGNMENT}` Byte ausgerichtet). Jede Pose ist ein zusammenhängender SoA-Block aus `{@value #FLOATS_PER_BONE}` Kanal-Arrays (`TX TY TZ QX QY QZ QW SX SY SZ`, also Translation, Quaternion, Skalierung), jedes mit `boneStride()` Floats (Bone-Anzahl auf ein Vielfaches von 4 aufgerundet). Dadurch beginnt jedes Kanal-Array jeder Pose auf einer 16-Byte-Grenze (SIMD-tauglich), die Spaltenreihenfolge entspricht exakt der Bone-Reihenfolge des Skeletts, und eine ganze Pose lässt sich mit einer einzigen Bulk-Kopie lesen oder schreiben. Index eines Werts: `pose · poseStride + channel · boneStride + bone` mit `poseStride = 10 · boneStride`. Blend-Operationen arbeiten blockweise auf thread-lokalen Heap-Arbeitsfeldern und sind allokationsfrei. Nicht thread-sicher; disjunkte Posen dürfen aber parallel beschrieben werden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALIGNMENT` | `int` | `16` | Byte-Ausrichtung jedes Kanal-Arrays jeder Pose. |
| `FLOATS_PER_BONE` | `int` | `10` | Anzahl Float-Kanäle je Bone. |
| `TX` | `int` | `0` | Kanal Translation X. |
| `TY` | `int` | `1` | Kanal Translation Y. |
| `TZ` | `int` | `2` | Kanal Translation Z. |
| `QX` | `int` | `3` | Kanal Quaternion X. |
| `QY` | `int` | `4` | Kanal Quaternion Y. |
| `QZ` | `int` | `5` | Kanal Quaternion Z. |
| `QW` | `int` | `6` | Kanal Quaternion W. |
| `SX` | `int` | `7` | Kanal Skalierung X. |
| `SY` | `int` | `8` | Kanal Skalierung Y. |
| `SZ` | `int` | `9` | Kanal Skalierung Z. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseBuffer(SkeletonAsset skeleton, int poseCount)` | Erstellt einen Puffer und initialisiert alle Posen mit der Bind-Pose. | `skeleton`: Skelett (legt Bone-Anzahl und -Reihenfolge fest)<br>`poseCount`: Anzahl Posen (≥ 1) | `IllegalArgumentException`: bei ungültiger Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |
| `int boneCount()` | Liefert die Bone-Anzahl. | – | Bones je Pose | – |
| `int poseCount()` | Liefert die Posen-Anzahl. | – | Posen | – |
| `int boneStride()` | Liefert die Länge eines Kanal-Arrays in Floats (Vielfaches von 4). | – | Bone-Stride | – |
| `int poseStride()` | Liefert den Abstand zweier Posen in Floats (`10 · boneStride`). | – | Posen-Stride | – |
| `long rowByteOffset(int channel, int pose)` | Liefert den Byte-Offset des Kanal-Arrays einer Pose innerhalb des Segments. | `channel`: Kanal `0..9`<br>`pose`: Pose-Index | Byte-Offset | – |
| `int alignmentOffset(long byteOffset)` | Liefert die Fehlausrichtung einer Byte-Position bezogen auf die native Speicheradresse. | `byteOffset`: Byte-Offset im Segment | `0`, wenn die Adresse auf `{@value #ALIGNMENT}` Byte ausgerichtet ist | – |
| `boolean isOffHeap()` | Prüft, ob das Segment off-heap liegt. | – | `true` für direkten Speicher | – |
| `int byteSize()` | Liefert die Segmentgröße in Bytes. | – | Bytes | – |
| `float get(int channel, int pose, int bone)` | Liest einen Wert. | `channel`: Kanal<br>`pose`: Pose-Index<br>`bone`: Bone-Index | Wert | – |
| `void set(int channel, int pose, int bone, float value)` | Schreibt einen Wert. | `channel`: Kanal<br>`pose`: Pose-Index<br>`bone`: Bone-Index<br>`value`: Wert | – | – |
| `void setBone(int pose, int bone, float tx, float ty, float tz, float qx, float qy, float qz, float qw, float sx, float sy, float sz)` | Schreibt alle Kanäle eines Bones. | `pose`: Pose-Index<br>`bone`: Bone-Index<br>`tx`: Translation X<br>`ty`: Translation Y<br>`tz`: Translation Z<br>`qx`: Quaternion X<br>`qy`: Quaternion Y<br>`qz`: Quaternion Z<br>`qw`: Quaternion W<br>`sx`: Skalierung X<br>`sy`: Skalierung Y<br>`sz`: Skalierung Z | – | – |
| `void setBindPose(int pose)` | Setzt eine Pose auf die Bind-Pose des Skeletts. | `pose`: Pose-Index | – | – |
| `void readPose(int pose, float[] out, int offset)` | Liest eine Pose als AoS (`10` Floats je Bone). | `pose`: Pose-Index<br>`out`: Ziel<br>`offset`: Startindex | – | – |
| `void writePose(int pose, float[] in, int offset)` | Schreibt eine Pose aus AoS (`10` Floats je Bone). | `pose`: Pose-Index<br>`in`: Quelle<br>`offset`: Startindex | – | – |
| `void readBlock(int pose, float[] dst, int offset)` | Liest den SoA-Block einer Pose (`poseStride()` Floats) per Bulk-Kopie. | `pose`: Pose-Index<br>`dst`: Ziel<br>`offset`: Startindex im Ziel | – | – |
| `void writeBlock(int pose, float[] src, int offset)` | Schreibt den SoA-Block einer Pose (`poseStride()` Floats) per Bulk-Kopie. | `pose`: Pose-Index<br>`src`: Quelle<br>`offset`: Startindex in der Quelle | – | – |
| `void copyPose(PoseBuffer src, int srcPose, int dstPose)` | Kopiert eine Pose. | `src`: Quellpuffer (gleiche Bone-Anzahl)<br>`srcPose`: Quellpose<br>`dstPose`: Zielpose in diesem Puffer | – | – |
| `void blend(PoseBuffer a, int poseA, PoseBuffer b, int poseB, float weight, int dstPose)` | Mischt zwei Posen: Translation/Skalierung linear, Rotation per kürzestem nlerp. | `a`: Puffer der Pose A<br>`poseA`: Index der Pose A<br>`b`: Puffer der Pose B<br>`poseB`: Index der Pose B<br>`weight`: Gewicht von B (`0` = A, `1` = B)<br>`dstPose`: Zielpose in diesem Puffer (darf A oder B sein) | – | – |
| `static void blendAll(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst)` | Mischt alle Posen zweier gleich großer Puffer auf dem aufrufenden Thread (blockweise Bulk-Kopien, allokationsfrei). | `a`: Puffer A<br>`b`: Puffer B<br>`weight`: Gewicht von B<br>`dst`: Zielpuffer (darf A oder B sein) | – | `IllegalArgumentException`: bei unterschiedlichen Größen |
| `static void blendAll(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst, JobSystem jobs)` | Mischt alle Posen zweier gleich großer Puffer parallel: die Posen werden in zusammenhängende Bereiche geteilt, die als Jobs auf dem `JobSystem` laufen. | `a`: Puffer A<br>`b`: Puffer B<br>`weight`: Gewicht von B<br>`dst`: Zielpuffer (darf A oder B sein)<br>`jobs`: Job-System | – | `IllegalArgumentException`: bei unterschiedlichen Größen |

## `PoseDeltaEncoder`

```text
final class PoseDeltaEncoder
```

Kompakte Netzwerk-Kodierung von Animationszuständen über Zustands-ID und quantisierte Parameter-Deltas (`#4932`). Statt voller Bone-Matrizen werden lediglich geänderte Graph-Parameter (16-Bit-quantisiert in konfigurierbaren Wertebereichen) sowie die Zustands-ID übertragen. Bei typischer Lokomotion mit 20 Hz bleibt die Bandbreite deutlich unter 200 Byte/s, während Server und Client exakt denselben quantisierten Zustand sehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseDeltaEncoder(PoseDeltaEncoder.ParamRange[] schema)` | Erzeugt einen Delta-Encoder bzw. -Decoder für das gegebene Parameter-Schema (höchstens 16 Parameter). | `schema`: Wertebereiche je Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Setzt den Delta-Vergleichszustand zurück (nächstes Paket überträgt wieder alle Werte). | – | – | – |
| `byte[] encode(int stateId, float[] params)` | Kodiert den aktuellen Animationszustand als Delta-Paket. | `stateId`: aktive Zustands-ID (`0..65535`)<br>`params`: aktuelle Parameterwerte | kompaktes Byte-Paket | – |
| `PoseDeltaEncoder.AnimState decode(byte[] packet)` | Wendet ein empfangenes Delta-Paket auf den lokalen Zustand an und liefert den aktuellen Zustand. | `packet`: empfangene Bytes | rekonstruierter Animationszustand | – |
| `PoseDeltaEncoder.AnimState quantizeReference(int stateId, float[] params)` | Quantisiert und dequantisiert einen Zustand lokal zur exakten Server-Referenzprüfung. | `stateId`: Zustands-ID<br>`params`: Parameterwerte | quantisierter Zustand | – |

## `PoseDeltaEncoder.AnimState`

```text
static final record PoseDeltaEncoder.AnimState
```

Kodierter bzw. rekonstruierter Animationszustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stateId` | `int` | aktive Zustands-ID (`0..65535`) |
| `params` | `float[]` | Parameterwerte (Länge entspricht der Schema-Größe) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimState(int stateId, float[] params)` | Defensiv kopierter Konstruktor. | `stateId`: Zustands-ID<br>`params`: Parameterarray | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int stateId()` | – | – | – | – |
| `float[] params()` | – | – | – | – |

## `PoseDeltaEncoder.ParamRange`

```text
static final record PoseDeltaEncoder.ParamRange
```

Wertebereich eines quantisierten Float-Parameters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `min` | `float` | Minimalwert |
| `max` | `float` | Maximalwert (&gt; `min`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParamRange(float min, float max)` | Validiert den Wertebereich. | `min`: Minimalwert<br>`max`: Maximalwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int quantize(float value)` | Quantisiert einen Wert auf `0..65535`. | `value`: Eingangswert | quantisierte 16-Bit-Ganzzahl | – |
| `float dequantize(int q)` | Rekonstruiert den Float-Wert aus einem quantisierten 16-Bit-Wert. | `q`: quantisierter Wert in `0..65535` | rekonstruierter Float | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float min()` | – | – | – | – |
| `float max()` | – | – | – | – |

## `PoseSearchTransition`

```text
final class PoseSearchTransition
```

Sucht beim Übergang in einen Ziel-Clip den Frame mit der geringsten Pose-Distanz als Einstiegspunkt (`#4931`). Bewertet jeden Frame des Ziel-Clips über die gewichtete Summe aus Positionsdifferenz und geodätischer Quaternion-Winkeldifferenz je Bone (optional ohne horizontale Wurzel-Translation).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseSearchTransition()` | Erzeugt einen Pose-Matcher mit Standardgewichten (Position 1.0, Rotation 2.0, Root-XZ ignoriert). | – | – |
| `PoseSearchTransition(float positionWeight, float rotationWeight, boolean ignoreRootXz)` | Erzeugt einen Pose-Matcher mit konfigurierbaren Gewichtungen. | `positionWeight`: Gewicht der Bone-Positionsdistanz (&ge; 0)<br>`rotationWeight`: Gewicht der Quaternion-Winkeldifferenz (&ge; 0)<br>`ignoreRootXz`: `true`, um die horizontale Wurzelverschiebung (Bone 0, X/Z) auszublenden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PoseSearchTransition.SearchResult findBestEntryFrame(PoseBuffer current, int currentIndex, ClipAsset target)` | Sucht im Ziel-Clip den Frame mit der geringsten Pose-Distanz zur aktuellen Pose. | `current`: aktuelle Quell-Pose<br>`currentIndex`: Index der Quell-Pose<br>`target`: Ziel-Clip | Suchergebnis inklusive Vergleich zu Frame 0 | `IllegalArgumentException`: bei abweichender Bone-Anzahl |
| `float poseDistance(float[] a, float[] b, int bones)` | Berechnet die gewichtete Distanz zwischen zwei AoS-Posen (`10` Floats je Bone). | `a`: Pose A<br>`b`: Pose B<br>`bones`: Bone-Anzahl | Distanz (&ge; 0) | – |

## `PoseSearchTransition.SearchResult`

```text
static final record PoseSearchTransition.SearchResult
```

Suchergebnis für einen Ziel-Clip.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bestFrame` | `int` | bester Start-Frame |
| `bestTimeSeconds` | `float` | zugehörige Startzeit in Sekunden |
| `bestError` | `float` | gemessene Pose-Distanz am besten Frame |
| `frameZeroError` | `float` | gemessene Pose-Distanz bei naivem Start an Frame 0 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SearchResult(int bestFrame, float bestTimeSeconds, float bestError, float frameZeroError)` | – | `bestFrame`<br>`bestTimeSeconds`<br>`bestError`<br>`frameZeroError` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float errorReduction()` | Relative Fehlerreduktion gegenüber Frame 0 in `[0, 1]`. | – | Reduktionsanteil (z. B. `0.75` für 75 % weniger Fehler) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int bestFrame()` | – | – | – | – |
| `float bestTimeSeconds()` | – | – | – | – |
| `float bestError()` | – | – | – | – |
| `float frameZeroError()` | – | – | – | – |

## `PoseSnapshotNode`

```text
final class PoseSnapshotNode
```

Speichert und lädt eine Pose bitidentisch als Cache-Knoten (`#4874`). Sichert den kompletten SoA-Block eines `PoseBuffer`s per Bulk-Kopie ohne Umrechnung, sodass die gespeicherte Pose (inkl. `-0.0f` und Denormals) bitgenau wiederhergestellt und optional in eine Zielpose übergeblendet werden kann (z. B. für Ragdoll-Übergänge oder Cutscene-Einstiege).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseSnapshotNode(SkeletonAsset skeleton)` | Erzeugt einen leeren Snapshot-Knoten für das angegebene Skelett. | `skeleton`: Skelett | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void capture(PoseBuffer source, int poseIndex)` | Sichert eine Pose bitidentisch in diesen Knoten. | `source`: Quellpuffer (gleiche Bone-Anzahl)<br>`poseIndex`: Index der zu sichernden Pose | – | – |
| `void restore(PoseBuffer target, int poseIndex)` | Stellt die gespeicherte Pose bitidentisch im Zielpuffer wieder her. | `target`: Zielpuffer (gleiche Bone-Anzahl)<br>`poseIndex`: Zielindex | – | `IllegalStateException`: falls noch keine Pose gespeichert wurde |
| `void blendTo(PoseBuffer targetPose, int targetIndex, float weight, PoseBuffer out, int outIndex)` | Mischt die gespeicherte Pose mit einer Zielpose. | `targetPose`: Zielpose<br>`targetIndex`: Pose-Index in `targetPose`<br>`weight`: Gewicht von `targetPose` (`0` = Snapshot, `1` = Zielpose)<br>`out`: Ausgabepuffer<br>`outIndex`: Pose-Index in `out` | – | `IllegalStateException`: falls noch keine Pose gespeichert wurde |
| `boolean hasSnapshot()` | Prüft, ob eine Pose gespeichert ist. | – | `true`, sobald `capture` aufgerufen wurde | – |
| `void clear()` | Verwirft den gespeicherten Snapshot. | – | – | – |
| `SkeletonAsset skeleton()` | Liefert das zugehörige Skelett. | – | Skelett | – |

## `PoseSource`

```text
interface PoseSource
```

Abtastbare Animationsquelle für die Pose-Pipeline (`#4823`, `#4824`). Implementiert von `ClipAsset` (roh) und `CompressedClip` (komprimiert). Implementierungen müssen thread-sicher lesbar sein, da `AnimGraphRuntime` Charaktere parallel auswertet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Liefert die Dauer in Sekunden. | – | Dauer | – |
| `int boneCount()` | Liefert die Bone-Anzahl der Spuren. | – | Bones | – |
| `void sample(float time, PoseBuffer out, int pose)` | Tastet die Quelle zu einer Zeit ab und schreibt die lokale Pose. | `time`: Zeit in Sekunden (wird auf `[0, duration]` geklemmt)<br>`out`: Zielpuffer<br>`pose`: Zielpose | – | – |

## `PoseSpaceDeformer`

```text
final class PoseSpaceDeformer
```

Pose-Space-Deformer mit Radial-Basis-Function-Interpolation (RBF) für Korrektur-Blendshapes (`#4864`). Bestimmt aus Beispielposen (z. B. Gelenkwinkel in Grad oder Radiant) und zugehörigen Korrekturgewichten exakt die RBF-Koeffizienten über Gaußsche Basisfunktionen `exp(-(ε·r)²)`. Dadurch werden alle Trainingsposen exakt reproduziert (z. B. Ellbogen-Korrektur = `1.0` bei `120°` und `0.0` bei `0°`) und Zwischenwinkel glatt interpoliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoseSpaceDeformer(float[][] samplePoses, float[][] sampleWeights, float epsilon)` | Erzeugt einen RBF-Deformer und löst das Interpolationssystem für alle Zielgewichte. | `samplePoses`: Trainingsposen (`poseCount × inputDim`)<br>`sampleWeights`: Ziel-Blendshape-Gewichte je Trainingspose (`poseCount × outputCount`)<br>`epsilon`: Formparameter des Gauß-Kernels (&gt; 0) | `IllegalArgumentException`: bei inkonsistenten Größen oder singulärer Pose-Matrix |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void evaluate(float[] pose, float[] out)` | Wertet die interpolierten Blendshape-Gewichte für eine Pose aus (ungeklemmt). | `pose`: Eingangs-Posevektor (Länge `inputDim()`)<br>`out`: Zielarray (Länge mindestens `outputCount()`) | – | – |
| `void evaluate(float[] pose, float[] out, boolean clamp01)` | Wertet die interpolierten Blendshape-Gewichte für eine Pose aus. | `pose`: Eingangs-Posevektor (Länge `inputDim()`)<br>`out`: Zielarray (Länge mindestens `outputCount()`)<br>`clamp01`: `true`, um die Ausgabe auf `[0, 1]` zu begrenzen | – | – |
| `int inputDim()` | Liefert die Eingangsdimension. | – | Eingangsdimension | – |
| `int outputCount()` | Liefert die Anzahl der Ausgabekanäle (Blendshape-Gewichte). | – | Ausgabekanäle | – |

## `PostFxComposer`

```text
final class PostFxComposer implements AutoCloseable
```

Ketten- und Verzweigungs-Engine für benutzerdefinierte Post-Processing-Effekte (`#1431`). Der Composer hält eine geordnete Liste von `PassSpec`s. Ein Pass ohne explizite Eingänge liest das Ergebnis seines Vorgängers (Kette; der erste liest `SCENE`); mit expliziten Eingängen kann er beliebige frühere Puffer lesen (Verzweigung/Zusammenführung, z. B. Bloom-Zweig). Aktivieren, Umordnen und Entfernen kompilieren einen frischen `FrameGraph2D`; die physischen Texturen werden über einen internen Pool wiederverwendet, sodass nach jedem Umbau genau die vom Plan benötigten Texturen beim `TextureAllocator` belegt sind (kein Leck). Schlägt ein Umbau fehl (Zyklus, unbekannter Eingang), bleibt der bisherige Zustand unverändert. Die Deklaration ist als `.vjava`-nahe Textform möglich (`parse`): # Kommentar pass bright in=scene out=bright format=RGBA16F pass blur in=bright pass combine in=scene,blur enabled=true present combine

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCENE` | `String` | `"scene"` | Name des importierten HDR-Szenenpuffers (Eingang der Kette). |
| `BACKBUFFER` | `String` | `"backbuffer"` | Name des importierten Ausgabepuffers. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostFxComposer(int width, int height)` | Erzeugt einen Composer mit Zähl-Allokator und allen Farbformaten. | `width`: Breite der Puffer<br>`height`: Höhe der Puffer | – |
| `PostFxComposer(int width, int height, PostFxComposer.TextureAllocator allocator, Set<GpuTextureFormat> device)` | Erzeugt einen Composer. | `width`: Breite der Puffer<br>`height`: Höhe der Puffer<br>`allocator`: Allokator der physischen Texturen<br>`device`: vom Gerät unterstützte Render-Target-Formate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxComposer parse(String dsl, int width, int height, PostFxComposer.TextureAllocator allocator, Set<GpuTextureFormat> device)` | Liest eine Textdeklaration (siehe Klassenbeschreibung). | `dsl`: Quelltext<br>`width`: Breite der Puffer<br>`height`: Höhe der Puffer<br>`allocator`: Allokator<br>`device`: unterstützte Formate | Composer mit kompiliertem Graphen | `IllegalArgumentException`: bei Syntaxfehlern (mit Zeilennummer) oder unlösbarem Graphen |
| `String toDsl()` | Serialisiert den aktuellen Zustand als Textdeklaration (Rundreise mit `parse`). | – | Quelltext | – |
| `void bind(String passName, FrameGraph2D.PassExecutor executor)` | Ordnet die Ausführung eines Passes einem Callback zu. | `passName`: Pass-Name<br>`executor`: Callback (bleibt über Umbauten erhalten) | – | – |
| `void bypassWhenDisabled(String passName)` | Lässt Leser eines abgeschalteten Passes direkt dessen ersten Eingang lesen, statt an einem unbekannten Eingang zu scheitern (`#1538`). | `passName`: Pass-Name | – | – |
| `void addPass(PostFxComposer.PassSpec spec)` | Hängt einen Pass an. | `spec`: Deklaration | – | `IllegalArgumentException`: bei doppeltem Namen/Ausgang<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void addPass(PostFxComposer.PassSpec spec, int index)` | Fügt einen Pass an einer Position ein. | `spec`: Deklaration<br>`index`: Zielposition | – | `IllegalArgumentException`: bei doppeltem Namen/Ausgang<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void removePass(String name)` | Entfernt einen Pass. | `name`: Pass-Name | – | `IllegalArgumentException`: wenn der Pass unbekannt ist<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void movePass(String name, int newIndex)` | Verschiebt einen Pass an eine neue Position. | `name`: Pass-Name<br>`newIndex`: Zielposition in der Liste ohne den Pass | – | `IllegalArgumentException`: wenn der Pass unbekannt ist<br>`IllegalStateException`: bei Zyklus/unlösbarem Graphen (Zustand bleibt unverändert) |
| `void setEnabled(String name, boolean enabled)` | Schaltet einen Pass ein oder aus. | `name`: Pass-Name<br>`enabled`: neuer Zustand | – | `IllegalArgumentException`: wenn der Pass unbekannt ist<br>`IllegalStateException`: bei unlösbarem Graphen (Zustand bleibt unverändert) |
| `void execute()` | Führt die kompilierte Kette aus. | – | – | – |
| `FrameGraph2D.Compiled compiled()` | Liefert den aktuellen kompilierten Plan. | – | Plan | – |
| `List<String> passOrder()` | Liefert die ausgeführten Passes ohne den internen Present-Pass. | – | Pass-Namen in Ausführungsreihenfolge | – |
| `List<PostFxComposer.PassSpec> passes()` | Liefert die deklarierten Passes (inklusive deaktivierter). | – | Kopie der Liste | – |
| `List<Integer> heldTextureIds()` | Liefert die Kennungen der belegten physischen Texturen. | – | Kennungen in Plan-Reihenfolge | – |
| `int recompileCount()` | Liefert die Anzahl der Neukompilierungen. | – | Zähler | – |
| `long lastRecompileNanos()` | Liefert die Dauer des letzten Umbaus. | – | Nanosekunden | – |
| `void close()` | – | – | – | – |

## `PostFxComposer.CountingAllocator`

```text
static final class PostFxComposer.CountingAllocator implements PostFxComposer.TextureAllocator
```

Zählender Headless-Allokator, der Lecks sichtbar macht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CountingAllocator()` | Erzeugt einen leeren Allokator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int acquire(int width, int height, GpuTextureFormat format)` | – | `width`<br>`height`<br>`format` | – | – |
| `void release(int id)` | – | `id` | – | – |
| `int liveCount()` | Liefert die Anzahl derzeit belegter Texturen. | – | belegte Texturen | – |
| `int createdCount()` | Liefert die Gesamtzahl je belegter Texturen. | – | Anzahl der `acquire`-Aufrufe | – |

## `PostFxComposer.PassSpec`

```text
static final record PostFxComposer.PassSpec
```

Deklaration eines Post-FX-Passes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Pass-Name |
| `inputs` | `List<String>` | explizite Eingangspuffer; leer = Ausgang des Vorgängers |
| `output` | `String` | Name des geschriebenen Puffers |
| `format` | `GpuTextureFormat` | Format des Ausgangspuffers |
| `enabled` | `boolean` | `false` blendet den Pass aus der Kompilierung aus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PassSpec(String name, List<String> inputs, String output, GpuTextureFormat format, boolean enabled)` | Prüft die Namen und kopiert die Eingänge. | `name`: Pass-Name<br>`inputs`: explizite Eingänge<br>`output`: Ausgangspuffer<br>`format`: Format<br>`enabled`: aktiv | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxComposer.PassSpec chain(String name)` | Erzeugt eine Kettenstufe (`RGBA16F`, aktiv, Ausgang = Pass-Name). | `name`: Pass-Name | Deklaration | – |
| `static PostFxComposer.PassSpec of(String name, String... inputs)` | Erzeugt eine Stufe mit expliziten Eingängen (`RGBA16F`, aktiv, Ausgang = Pass-Name). | `name`: Pass-Name<br>`inputs`: Eingangspuffer | Deklaration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> inputs()` | – | – | – | – |
| `String output()` | – | – | – | – |
| `GpuTextureFormat format()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |

## `PostFxComposer.TextureAllocator`

```text
static interface PostFxComposer.TextureAllocator
```

Allokator physischer Texturen (GL-Anbindung oder Zähler im Headless-Betrieb).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int acquire(int width, int height, GpuTextureFormat format)` | Belegt eine physische Textur. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`format`: Format | eindeutige Kennung | – |
| `void release(int id)` | Gibt eine Textur frei. | `id`: Kennung aus `acquire` | – | – |

## `PostFxProfileBlender`

```text
final class PostFxProfileBlender
```

Blendet die Uniform-Parameter zweier Post-FX-Composer-Graphen stufenlos über eine Zielzeit (`#1498`). Uniforms heißen `pass.uniform`. Fehlt ein Uniform in einem Profil (Pass nicht vorhanden oder deaktiviert), wird von bzw. zu seinem Neutralwert geblendet (ohne Angabe `0`). LUTs werden über Gewichte gemischt, nie über Indizes. Ein Zonenwechsel während einer laufenden Blende startet beim aktuellen Zustand.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PostFxProfileBlender(PostFxProfileBlender.Profile initial, Map<String, float[]> neutral)` | Erzeugt den Blender. | `initial`: Startzone<br>`neutral`: Neutralwerte für einseitig vorhandene Uniforms | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void transitionTo(PostFxProfileBlender.Profile target, double seconds)` | Beginnt den Übergang in eine neue Zone. | `target`: Zielzone<br>`seconds`: Zielzeit; `0` schaltet beim nächsten `update(double)` um | – | – |
| `PostFxProfileBlender.Profile update(double dt)` | Schreitet die Blende fort. | `dt`: Frame-Dauer in Sekunden | Zustand dieses Frames; nach Ablauf der Zielzeit exakt das Zielprofil | – |
| `boolean isBlending()` | Prüft, ob eine Blende läuft. | – | `true` bis zum Erreichen des Ziels | – |

## `PostFxProfileBlender.Profile`

```text
static final record PostFxProfileBlender.Profile
```

Zustand einer Zone bzw. eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uniforms` | `Map<String, float[]>` | Uniform-Werte nach `pass.uniform` |
| `lutWeights` | `Map<String, Float>` | LUT-Name auf Gewicht; die Gewichte summieren sich auf `1` (leer = keine LUT) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(Map<String, float[]> uniforms, Map<String, Float> lutWeights)` | Kopiert die Karten. | `uniforms`<br>`lutWeights` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PostFxProfileBlender.Profile of(PostFxComposer graph, Map<String, float[]> uniforms, String lut)` | Erzeugt ein Profil aus einem Composer-Graphen; Uniforms deaktivierter oder fehlender Passes entfallen. | `graph`: Graph der Zone<br>`uniforms`: Werte nach `pass.uniform`<br>`lut`: LUT der Zone oder `null` | Profil | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, float[]> uniforms()` | – | – | – | – |
| `Map<String, Float> lutWeights()` | – | – | – | – |

## `PoweredRagdoll`

```text
final class PoweredRagdoll
```

Ragdoll-Animations-Blending über PD-Motoren pro Gelenk (`#4858`). Simuliert je Bone eine lokale Orientierung und Winkelgeschwindigkeit mit einem Proportional-Differential-Regler (PD-Motor), der die simulierte Pose sanft zur Ziel-Animationspose zieht. Ein Trefferimpuls über `applyHitImpulse` versetzt den getroffenen Bone in Bewegung und reduziert kurzzeitig das Motorgewicht; anschließend blendet eine Smoothstep-Rampe den Motor zurück auf volle Stärke, sodass der Charakter ohne Pose-Sprung innerhalb von &le; 1 s zur Animation zurückkehrt. Verwendet Substepping (`{@value #MAX_SUBSTEP}` s), um auch bei größeren Frame-Zeitschritten stabil zu bleiben. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PoweredRagdoll(SkeletonAsset skeleton)` | Erzeugt einen Powered-Ragdoll mit kritisch gedämpften Standard-PD-Werten (`kp = 220`, `kd = 2·sqrt(kp)`). | `skeleton`: Skelett | – |
| `PoweredRagdoll(SkeletonAsset skeleton, float stiffness, float damping)` | Erzeugt einen Powered-Ragdoll mit wählbaren globalen PD-Konstanten. | `skeleton`: Skelett<br>`stiffness`: Federsteifigkeit `kp` (&gt; 0)<br>`damping`: Dämpfung `kd` (&ge; 0) | `IllegalArgumentException`: bei ungültigen Reglerwerten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void resetToPose(PoseBuffer pose, int poseIndex)` | Übernimmt eine Animationspose sofort als Zustand (Winkelgeschwindigkeiten werden genullt). | `pose`: Pose-Puffer<br>`poseIndex`: Pose-Index | – | – |
| `void setBoneGains(int bone, float stiffness, float damping)` | Setzt die PD-Parameter für einen einzelnen Bone. | `bone`: Bone-Index<br>`stiffness`: Steifigkeit (&gt; 0)<br>`damping`: Dämpfung (&ge; 0) | – | – |
| `void applyHitImpulse(int bone, float ix, float iy, float iz, float hitMotorWeight, float rampSeconds)` | Löst einen lokalen Drehimpuls (Treffer) an einem Bone aus und startet die sanfte Rückkehr zur Animation. | `bone`: Bone-Index<br>`ix`: Winkelgeschwindigkeits-Impuls X in rad/s<br>`iy`: Winkelgeschwindigkeits-Impuls Y in rad/s<br>`iz`: Winkelgeschwindigkeits-Impuls Z in rad/s<br>`hitMotorWeight`: anfängliches Motorgewicht direkt nach dem Treffer (`[0, 1]`)<br>`rampSeconds`: Dauer der Smoothstep-Rampe zurück auf volles Motorgewicht (&gt; 0) | – | – |
| `void step(PoseBuffer targetPose, int poseIndex, float dt)` | Schreitet die PD-Simulation um `dt` Sekunden fort und nähert sich `targetPose`. | `targetPose`: Ziel-Animationspose<br>`poseIndex`: Pose-Index in `targetPose`<br>`dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `void writePose(PoseBuffer targetPose, int targetIndex, PoseBuffer out, int outIndex)` | Schreibt die simulierte Pose in `out` (Translation und Skalierung werden aus `targetPose` übernommen). | `targetPose`: Basis-Animationspose für Translation/Skalierung<br>`targetIndex`: Pose-Index in `targetPose`<br>`out`: Zielpuffer<br>`outIndex`: Pose-Index in `out` | – | – |
| `float motorWeight(int bone)` | Liefert das aktuelle effektive Motorgewicht eines Bones in `[0, 1]`. | `bone`: Bone-Index | Motorgewicht | – |
| `float maxAngleError(PoseBuffer targetPose, int poseIndex)` | Liefert den größten Winkelfehler (in Radiant) zwischen simulierter Pose und `targetPose`. | `targetPose`: Ziel-Animationspose<br>`poseIndex`: Pose-Index | maximaler Winkelfehler über alle Bones in Radiant | – |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |

## `PremultipliedAlpha`

```text
final class PremultipliedAlpha
```

Kantenausblutung und Umwandlung nach vormultipliziertem Alpha (`#5650`). `bleedEdges(int, int, byte[])` füllt die Farbe voll transparenter Texel ringweise mit den Farben des Sprite-Randes; das schützt alle Verarbeitungsschritte im nicht vormultiplizierten Raum (Filterung, Mipmaps, Blockkompression, `SRC_ALPHA`-Blending) vor dunklen Säumen. `convert(int, int, byte[])` liefert das vormultiplizierte Ergebnis für `GL_ONE, GL_ONE_MINUS_SRC_ALPHA`; dort sind transparente Texel definitionsgemäß wieder `(0, 0, 0, 0)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] bleedEdges(int width, int height, byte[] rgba)` | Blutet die Randfarben in alle voll transparenten Texel aus; Alpha bleibt unverändert. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: nicht vormultipliziertes RGBA8 | neue Kopie mit ausgebluteten Farben | `IllegalArgumentException`: bei unpassender Puffergröße |
| `static byte[] convert(int width, int height, byte[] rgba)` | Wandelt eine Textur nach vormultipliziertem Alpha um (nach vorheriger Kantenausblutung). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: nicht vormultipliziertes RGBA8 | vormultipliziertes RGBA8 | – |

## `ProceduralGaitController`

```text
final class ProceduralGaitController
```

Prozedurale Laufbewegung für Mehrbeiner (Spinnen, Hunde, Insekten) (`#4861`). Plant Schritte über ein abwechselndes Gangmuster (Phasengruppen), tastet die Bodenhöhe über einen `TerrainSampler` (Schritt-Raycast) ab, führt angehobene Beine auf einem Sinus-Bogen über die lokale Geländehöhe (keine Penetration) und richtet Körperhöhe sowie Nick- und Rollwinkel an den Standfüßen aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralGaitController(List<ProceduralGaitController.LegConfig> legs, ProceduralGaitController.TerrainSampler terrain, float bodyClearance, float stepThreshold, float stepHeight, float stepDuration, float predictionTime)` | Erzeugt einen Controller für ein Mehrbeiner-Rig. | `legs`: Bein-Konfigurationen (mindestens 2)<br>`terrain`: Geländehöhen-Sampler (Schritt-Raycast)<br>`bodyClearance`: gewünschte Körperhöhe über den Füßen in Metern (&gt; 0)<br>`stepThreshold`: Abstand, ab dem ein Standbein einen Schritt auslöst (&gt; 0)<br>`stepHeight`: maximale Schritthöhe über dem Gelände in Metern (&gt; 0)<br>`stepDuration`: Dauer eines Schritts in Sekunden (&gt; 0)<br>`predictionTime`: Vorhaltezeit für die Landepunkt-Planung in Sekunden (&ge; 0) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(float bodyX, float bodyZ, float bodyYaw)` | Platziert alle Füße initial bodennah unter dem Körper. | `bodyX`: Körper-X<br>`bodyZ`: Körper-Z<br>`bodyYaw`: Körper-Yaw in Radiant | – | – |
| `void update(float bodyX, float bodyZ, float bodyYaw, float velX, float velZ, float dt)` | Aktualisiert Schrittplanung, Fußbögen und Körperneigung für einen Zeitschritt. | `bodyX`: Körper-X<br>`bodyZ`: Körper-Z<br>`bodyYaw`: Körper-Yaw in Radiant<br>`velX`: Körpergeschwindigkeit X in m/s<br>`velZ`: Körpergeschwindigkeit Z in m/s<br>`dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `int legCount()` | Liefert die Anzahl der Beine. | – | Bein-Anzahl | – |
| `ProceduralGaitController.LegState legState(int index)` | Liefert den aktuellen Zustand eines Beins. | `index`: Bein-Index | Fußzustand im Weltraum | – |
| `ProceduralGaitController.BodyPose bodyPose()` | Liefert die aus den Standfüßen berechnete Körperpose. | – | Körperhöhe, Nick- und Rollwinkel | – |

## `ProceduralGaitController.BodyPose`

```text
static final record ProceduralGaitController.BodyPose
```

Ausgerichtete Körpertransformation aus den aktuellen Standfüßen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `heightY` | `float` | Körperhöhe Y |
| `pitchRad` | `float` | Nickwinkel (um X) in Radiant |
| `rollRad` | `float` | Rollwinkel (um Z) in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BodyPose(float heightY, float pitchRad, float rollRad)` | – | `heightY`<br>`pitchRad`<br>`rollRad` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float heightY()` | – | – | – | – |
| `float pitchRad()` | – | – | – | – |
| `float rollRad()` | – | – | – | – |

## `ProceduralGaitController.LegConfig`

```text
static final record ProceduralGaitController.LegConfig
```

Beschreibung eines Beins im lokalen Körperraum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Bein-Name |
| `restOffsetX` | `float` | seitlicher Ruhe-Offset X |
| `restOffsetZ` | `float` | Längs-Ruhe-Offset Z |
| `phaseGroup` | `int` | Gangphasen-Gruppe (Beine derselben Gruppe dürfen gleichzeitig schreiten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LegConfig(String name, float restOffsetX, float restOffsetZ, int phaseGroup)` | Validiert den Bein-Namen. | `name`: Bein-Name<br>`restOffsetX`: Ruhe-Offset X<br>`restOffsetZ`: Ruhe-Offset Z<br>`phaseGroup`: Gangphasen-Gruppe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float restOffsetX()` | – | – | – | – |
| `float restOffsetZ()` | – | – | – | – |
| `int phaseGroup()` | – | – | – | – |

## `ProceduralGaitController.LegState`

```text
static final record ProceduralGaitController.LegState
```

Laufzeitzustand eines einzelnen Beins im Weltraum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | aktuelle Fuß-X-Position |
| `y` | `float` | aktuelle Fuß-Y-Position |
| `z` | `float` | aktuelle Fuß-Z-Position |
| `stepping` | `boolean` | `true`, solange das Bein in der Luft ist |
| `stepProgress` | `float` | Fortschritt in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LegState(float x, float y, float z, boolean stepping, float stepProgress)` | – | `x`<br>`y`<br>`z`<br>`stepping`<br>`stepProgress` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `boolean stepping()` | – | – | – | – |
| `float stepProgress()` | – | – | – | – |

## `ProceduralGaitController.TerrainSampler`

```text
static interface ProceduralGaitController.TerrainSampler
```

Raycast-Abstraktion für die Bodenhöhe an einer horizontalen Weltposition.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float sampleHeight(float worldX, float worldZ)` | Liefert die Bodenhöhe an `(worldX, worldZ)`. | `worldX`: Welt-X<br>`worldZ`: Welt-Z | Geländehöhe Y in Metern | – |

## `ProceduralPatternFill`

```text
final class ProceduralPatternFill
```

Prozedurale UI-Muster ohne Assets (`#1471`): Karo, Guilloche, Marmor und Pergament. Alle Funktionen sind in der Kachel periodisch (ganzzahlige Frequenzen, Rauschgitter modulo Periode), Wiederholungen haben keine Naht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform int uPattern; uniform float uTile; uniform vec4 uColorA; uniform vec4 uColorB; uniform uint uSeed; out vec4 fragColor; const float TAU = 6.28318530718; float lattice(ivec2 c, int period) { uvec2 w = uvec2(c % period); uint h = (w.x * 1597334673u) ^ (w.y * 3812015801u) ^ (uSeed * 2654435761u); h *= 1274126177u; return float((h ^ (h >> 16u)) & 0xFFFFu) / 65535.0; } float noise(vec2 uv, int period) { vec2 p = uv * float(period); ivec2 i = ivec2(floor(p)); vec2 f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(lattice(i, period), lattice(i + ivec2(1, 0), period), f.x), mix(lattice(i + ivec2(0, 1), period), lattice(i + ivec2(1, 1), period), f.x), f.y); } float fbm(vec2 uv) { return 0.5 * noise(uv, 4) + 0.25 * noise(uv, 8) + 0.125 * noise(uv, 16) + 0.125 * noise(uv, 32); } void main() { vec2 uv = mod(gl_FragCoord.xy, uTile) / uTile; float k; if (uPattern == 0) { ivec2 c = ivec2(floor(uv * 8.0)); k = float((c.x + c.y) % 2); } else if (uPattern == 1) { float a = sin(TAU * (8.0 * uv.y + 0.5 * sin(TAU * 3.0 * uv.x))); float b = sin(TAU * (8.0 * uv.x + 0.5 * sin(TAU * 3.0 * uv.y))); k = 1.0 - smoothstep(0.0, 0.2, min(abs(a), abs(b))); } else if (uPattern == 2) { k = pow(abs(sin(TAU * (2.0 * uv.x + uv.y) + 6.0 * fbm(uv))), 0.5); } else { k = clamp(0.8 * fbm(uv) + 0.2 * noise(uv, 128), 0.0, 1.0); } fragColor = mix(uColorA, uColorB, k); } "` | Fragment-Shader; `uTile` ist die Kachelgröße in Pixeln, die Farben mischt das Muster. |

## `ProceduralPatternFill.Pattern`

```text
static final enum ProceduralPatternFill.Pattern
```

Mustertyp; `ordinal()` ist der Wert von `uPattern`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHECK` | Karo. |
| `GUILLOCHE` | Guilloche-Linien. |
| `MARBLE` | Marmor. |
| `PARCHMENT` | Pergament. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProceduralPatternFill.Pattern[] values()` | – | – | – | – |
| `static ProceduralPatternFill.Pattern valueOf(String name)` | – | `name` | – | – |

## `ProceduralWetMap`

```text
final class ProceduralWetMap
```

Prozeduraler Pfützen- und Nass-Normal-Generator (`#1574`). Erzeugt aus periodischem Wertrauschen eine Höhenkarte und leitet daraus eine Normal-Map im Format `ARGB` mit Alpha 255 ab. Die Höhenfunktion ist auf beiden Achsen periodisch, daher schließen gegenüberliegende Kanten nahtlos. Flache Pfützenbereiche erhalten die Normale `(0, 0, 1)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] normalMap(int width, int height, long seed, double strength)` | Erzeugt eine kachelbare Normal-Map. | `width`: Breite in Pixeln, positiv<br>`height`: Höhe in Pixeln, positiv<br>`seed`: Startwert des Rauschens<br>`strength`: Stärke der Höhenänderung, nicht negativ | Pixel als `ARGB`, zeilenweise von oben nach unten | – |

## `PropertyCurveTrack`

```text
final class PropertyCurveTrack
```

Animations-Kurve für beliebige skalare Eigenschaften wie Material-Parameter, Lichtintensitäten oder Blendshape-Gewichte (`#4871`). Unterstützt Stufen-, lineare und kubische Hermite-Interpolation mit exakter Abtastung an den Keyframe-Zeitpunkten und binärer Intervallsuche.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PropertyCurveTrack(String propertyName, PropertyCurveTrack.Interpolation interpolation, List<PropertyCurveTrack.Keyframe> keyframes)` | Erzeugt eine Eigenschafts-Kurve. | `propertyName`: eindeutiger Eigenschaftsname (z. B. `"material.emissive"`)<br>`interpolation`: Interpolationsmodus<br>`keyframes`: Keyframes (werden nach Zeit sortiert, mindestens 1) | `IllegalArgumentException`: bei leerer Liste oder doppelten Zeitpunkten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String propertyName()` | Liefert den Eigenschaftsnamen. | – | Name | – |
| `PropertyCurveTrack.Interpolation interpolation()` | Liefert den Interpolationsmodus. | – | Modus | – |
| `List<PropertyCurveTrack.Keyframe> keyframes()` | Liefert die sortierten Keyframes. | – | unveränderliche Keyframe-Liste | – |
| `float evaluate(float time)` | Wertet die Kurve zum Zeitpunkt `time` aus (außerhalb des Bereichs wird auf die Randwerte geklemmt). | `time`: Abfragezeit in Sekunden | interpolierter Wert | – |
| `float evaluateAtFrame(int frame, float frameRate)` | Tastet die Kurve synchron zu einer Frame-Nummer und Abtastrate eines `ClipAsset`s ab. | `frame`: Frame-Index (&ge; 0)<br>`frameRate`: Abtastrate in Hz (&gt; 0) | interpolierter Wert zum Frame-Zeitpunkt `frame / frameRate` | `IllegalArgumentException`: bei ungültiger Frame-Nummer oder Rate |

## `PropertyCurveTrack.Interpolation`

```text
static final enum PropertyCurveTrack.Interpolation
```

Interpolationsmodus zwischen benachbarten Keyframes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STEP` | Konstanter Wert des vorherigen Keyframes bis zum nächsten. |
| `LINEAR` | Lineare Interpolation. |
| `CUBIC_HERMITE` | Kubische Hermite-Interpolation mit Ein- und Ausgangstangenten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PropertyCurveTrack.Interpolation[] values()` | – | – | – | – |
| `static PropertyCurveTrack.Interpolation valueOf(String name)` | – | `name` | – | – |

## `PropertyCurveTrack.Keyframe`

```text
static final record PropertyCurveTrack.Keyframe
```

Ein einzelner Keyframe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `float` | Zeit in Sekunden |
| `value` | `float` | Eigenschaftswert |
| `inTangent` | `float` | Eingangstangente (Steigung pro Sekunde) |
| `outTangent` | `float` | Ausgangstangente (Steigung pro Sekunde) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Keyframe(float time, float value)` | Erzeugt einen Keyframe ohne Tangenten (für `Interpolation#STEP` oder `Interpolation#LINEAR`). | `time`: Zeit in Sekunden<br>`value`: Wert | – |
| `Keyframe(float time, float value, float inTangent, float outTangent)` | – | `time`<br>`value`<br>`inTangent`<br>`outTangent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float time()` | – | – | – | – |
| `float value()` | – | – | – | – |
| `float inTangent()` | – | – | – | – |
| `float outTangent()` | – | – | – | – |

## `Ps1RetroMode`

```text
final class Ps1RetroMode
```

Retro-PS1-Schalter (`#1769`, CPU-Modell): Vertex-Grid-Quantisierung und affine UV-Projektion, global oder pro Material aktivierbar. Ist der Modus aus, liefern alle Funktionen die unveränderten Eingaben zurück, sodass sich das Abschalten rückstandslos auswirkt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ps1RetroMode()` | Erzeugt einen Schalter ohne aktive Übersteuerungen; der Modus ist zunächst aus. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setGlobalEnabled(boolean enabled)` | Setzt den globalen Schalter (z. B. aus einem Kamera-Post-Preset). | `enabled`: `true`, um den Retro-Modus global zu aktivieren | – | – |
| `boolean isGlobalEnabled()` | Liefert den globalen Schalter. | – | `true`, wenn der globale Retro-Modus aktiv ist | – |
| `void setMaterialOverride(String materialId, Boolean enabled)` | Setzt oder entfernt eine materialspezifische Übersteuerung. | `materialId`: Materialkennung<br>`enabled`: Übersteuerung; `null` entfernt sie | – | `NullPointerException`: wenn `materialId` `null` ist |
| `boolean isEnabledFor(String materialId)` | Prüft, ob der Retro-Modus für ein Material wirkt: Materialübersteuerung, sonst der globale Schalter. | `materialId`: Materialkennung | `true`, wenn der Retro-Modus wirkt | – |
| `double snapCoordinate(String materialId, double value, double step)` | Quantisiert eine Vertex-Position auf das Raster, sofern der Modus für das Material aktiv ist. | `materialId`: Materialkennung<br>`value`: Koordinate<br>`step`: Rasterschritt (`> 0`) | quantisierte Koordinate, oder `value` unverändert wenn der Modus aus ist | – |
| `double interpolateUv(String materialId, double uv0, double w0, double uv1, double w1, double t)` | Interpoliert eine UV-Koordinate zwischen zwei Eckpunkten. Im Retro-Modus affin (ohne Perspektivkorrektur), sonst perspektivisch korrekt mit den Gewichten `uv/w` und `1/w`. | `materialId`: Materialkennung<br>`uv0`: UV am Startpunkt<br>`w0`: Clip-W am Startpunkt (`> 0`)<br>`uv1`: UV am Endpunkt<br>`w1`: Clip-W am Endpunkt (`> 0`)<br>`t`: Interpolationsfaktor in `[0, 1]` | interpolierte UV-Koordinate | – |

## `RadianceCascadesGI`

```text
final class RadianceCascadesGI
```

2D-Global-Illumination über Radiance Cascades (`#1424`). Kaskade `i` besitzt Sonden im Abstand `2^i` Pixel mit je `4·4^i` Richtungen und tastet das Distanzintervall `[(4^i−1)/3, (4^(i+1)−1)/3)` ab: lineare Auflösung halbiert sich, Winkelauflösung vervierfacht sich, Intervalllänge vervierfacht sich (Penumbra-Bedingung). Die Zahl der Strahlen ist damit je Kaskade konstant (`raysPerCascade(int)`). Kaskaden werden von oben nach unten zusammengeführt; jeder Strahl der unteren Kaskade wird mit „Bilinear-Fix“ gegen die vier umliegenden Sonden der oberen Kaskade verfolgt: das Segment läuft vom Intervallbeginn der unteren Sonde bis zum Intervallbeginn der jeweiligen oberen Sonde. Dadurch bilden die Segmente aller Kaskaden zusammenhängende Polygonzüge, die exakt per DDA-Zellen- traversierung gegen die Occluder getestet werden — kein Licht durchdringt eine Wand (keine Light-Leaks). Mehrfachstreuung (Farbbluten) entsteht über `bounces`: deckende Zellen strahlen `Emission + Albedo · einfallende Fluenz` der Vorrunde ab. Diese Klasse ist die headless CPU-Referenz; `CASCADE_MERGE_COMPUTE_GLSL` ist der äquivalente GPU-Compute-Pass je Kaskade (Sonden-Atlas als `rgba16f`-Bild).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASE_RAYS` | `int` | `4` | Richtungen der Kaskade 0. |
| `BRANCHING` | `int` | `4` | Verzweigungsfaktor der Richtungen je Kaskade. |
| `CASCADE_MERGE_COMPUTE_GLSL` | `String` | `"#version 430 core layout(local_size_x = 8, local_size_y = 8) in; layout(rgba16f, binding = 0) uniform readonly image2D uUpper; layout(rgba16f, binding = 1) uniform writeonly image2D uCurrent; layout(binding = 2) uniform sampler2D uScene; uniform ivec2 uSceneSize; uniform int uCascade; uniform int uCascadeCount; uniform ivec2 uProbeCount; uniform ivec2 uUpperProbeCount; const float TAU = 6.283185307179586; vec4 traceSegment(vec2 a, vec2 b) { vec2 d = b - a; float len = length(d); int steps = int(ceil(len * 1.5)) + 1; for (int s = 0; s <= steps; s++) { vec2 p = a + d * (float(s) / float(max(steps, 1))); ivec2 c = ivec2(floor(p)); if (c.x < 0 \|\| c.y < 0 \|\| c.x >= uSceneSize.x \|\| c.y >= uSceneSize.y) { return vec4(0.0, 0.0, 0.0, 1.0); } vec4 cell = texelFetch(uScene, c, 0); if (cell.a > 0.5) { return vec4(cell.rgb, 0.0); } } return vec4(0.0, 0.0, 0.0, 1.0); } void main() { ivec2 texel = ivec2(gl_GlobalInvocationID.xy); int rays = 4 << (2 * uCascade); int side = 2 << uCascade; ivec2 probe = texel / side; ivec2 local = texel % side; int ray = local.y * side + local.x; if (probe.x >= uProbeCount.x \|\| probe.y >= uProbeCount.y \|\| ray >= rays) { return; } float spacing = float(1 << uCascade); vec2 p = (vec2(probe) + 0.5) * spacing; float tStart = float((1 << (2 * uCascade)) - 1) / 3.0; float tEnd = float((1 << (2 * uCascade + 2)) - 1) / 3.0; vec3 sum = vec3(0.0); if (uCascade == uCascadeCount - 1) { float ang = (float(ray) + 0.5) * TAU / float(rays); vec2 dir = vec2(cos(ang), sin(ang)); sum = traceSegment(p + dir * tStart, p + dir * tEnd).rgb; } else { vec2 g = p / (2.0 * spacing) - 0.5; ivec2 q0 = ivec2(floor(g)); vec2 f = g - vec2(q0); for (int k = 0; k < 4; k++) { int sub = ray * 4 + k; float ang = (float(sub) + 0.5) * TAU / float(rays * 4); vec2 dir = vec2(cos(ang), sin(ang)); vec3 acc = vec3(0.0); for (int n = 0; n < 4; n++) { ivec2 o = ivec2(n & 1, n >> 1); float w = (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y); ivec2 q = clamp(q0 + o, ivec2(0), uUpperProbeCount - 1); vec2 qp = (vec2(q) + 0.5) * 2.0 * spacing; vec4 seg = traceSegment(p + dir * tStart, qp + dir * tEnd); int upperSide = side * 2; ivec2 upperTexel = q * upperSide + ivec2(sub % upperSide, sub / upperSide); vec3 upper = imageLoad(uUpper, upperTexel).rgb; acc += w * (seg.rgb + seg.a * upper); } sum += acc; } sum *= 0.25; } imageStore(uCurrent, texel, vec4(sum, 1.0)); } "` | GLSL-4.30-Compute-Shader für das Verfolgen und Zusammenführen einer Kaskade (Bilinear-Fix). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadianceCascadesGI(int width, int height, int cascadeCount)` | Erzeugt einen GI-Löser für ein festes Raster. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`cascadeCount`: Anzahl der Kaskaden (`1..8`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int cascadeCount()` | Liefert die Kaskadenzahl. | – | Anzahl | – |
| `static int probeSpacing(int cascade)` | Liefert den Sondenabstand einer Kaskade. | `cascade`: Kaskade | Abstand in Pixeln (`2^i`) | – |
| `static int rayCount(int cascade)` | Liefert die Richtungsanzahl einer Kaskade. | `cascade`: Kaskade | `4 · 4^i` | – |
| `static float intervalStart(int cascade)` | Liefert den Beginn des Distanzintervalls einer Kaskade. | `cascade`: Kaskade | Distanz in Pixeln (`(4^i − 1) / 3`) | – |
| `int probesX(int cascade)` | Liefert die Sondenanzahl in X. | `cascade`: Kaskade | Anzahl | – |
| `int probesY(int cascade)` | Liefert die Sondenanzahl in Y. | `cascade`: Kaskade | Anzahl | – |
| `long raysPerCascade(int cascade)` | Liefert die Strahlenzahl (Sonden × Richtungen) einer Kaskade dieses Lösers. | `cascade`: Kaskade | Strahlen | – |
| `static long raysPerCascade(int width, int height, int cascade)` | Liefert die Strahlenzahl (Sonden × Richtungen) einer Kaskade für eine beliebige Auflösung, ohne Puffer anzulegen (z. B. zur Budgetplanung für 1920×1080). | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`cascade`: Kaskade | Strahlen | – |
| `float[] compute(RadianceCascadesGI.Scene scene, int bounces)` | Berechnet die Fluenz (über alle Richtungen gemittelte Strahldichte) je Pixel. | `scene`: Szene gleicher Größe<br>`bounces`: zusätzliche Streurunden (`0` = nur direktes Licht) | RGB-Fluenz je Pixel (`width * height * 3`); der Puffer wird beim nächsten Aufruf überschrieben | `IllegalArgumentException`: bei abweichender Szenengröße oder negativen Runden |

## `RadianceCascadesGI.Scene`

```text
static final class RadianceCascadesGI.Scene
```

Szene als Zellraster: deckende Zellen mit Emission und Albedo.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene(int width, int height)` | Erzeugt eine leere Szene. | `width`: Breite in Zellen/Pixeln<br>`height`: Höhe in Zellen/Pixeln | `IllegalArgumentException`: bei nicht positiven Abmessungen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Liefert die Breite. | – | Zellen | – |
| `int height()` | Liefert die Höhe. | – | Zellen | – |
| `RadianceCascadesGI.Scene emitter(int x0, int y0, int x1, int y1, float r, float g, float b)` | Füllt ein Rechteck mit einem leuchtenden, deckenden Emitter. | `x0`: linke Zelle (inklusive)<br>`y0`: obere Zelle (inklusive)<br>`x1`: rechte Zelle (exklusive)<br>`y1`: untere Zelle (exklusive)<br>`r`: Emission Rot<br>`g`: Emission Grün<br>`b`: Emission Blau | diese Szene | – |
| `RadianceCascadesGI.Scene wall(int x0, int y0, int x1, int y1, float r, float g, float b)` | Füllt ein Rechteck mit einem deckenden, diffus reflektierenden Occluder. | `x0`: linke Zelle (inklusive)<br>`y0`: obere Zelle (inklusive)<br>`x1`: rechte Zelle (exklusive)<br>`y1`: untere Zelle (exklusive)<br>`r`: Albedo Rot `0..1`<br>`g`: Albedo Grün `0..1`<br>`b`: Albedo Blau `0..1` | diese Szene | – |
| `boolean isOpaque(int x, int y)` | Prüft, ob eine Zelle deckend ist. | `x`: Zelle X<br>`y`: Zelle Y | `true` für Occluder/Emitter | – |
