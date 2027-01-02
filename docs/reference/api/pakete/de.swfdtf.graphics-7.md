# `de.swfdtf.graphics`: LayeredPbr bis MsdfGlyphGenerator.MsdfBitmap

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `LayeredPbr`

```text
final class LayeredPbr
```

Geschichtetes Material (`#1654`): GGX-Basiskeule, darüber Charlie-Sheen und Lack-Keule (Clearcoat); die Fresnel-Farbe der Basis kann durch Dünnschicht-Interferenz (Airy, drei Wellenlängen) ersetzt werden. CPU-Referenz und GLSL-Baustein rechnen identisch. Ergebnis ist BRDF mal `NoL` für Licht der Stärke 1.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"const float LP_PI = 3.14159265358979; // sin2 = \|n x h\|^2 statt 1 - nh^2: vermeidet Auslöschung bei sehr glattem Lack float lpGgx(float nh, float sin2, float r) { float a2 = r * r * r * r; float d = sin2 + nh * nh * a2; return a2 / (LP_PI * d * d); } float lpVis(float nv, float nl, float r) { float a2 = r * r * r * r; float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2); float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2); return 0.5 / max(gv + gl, 1.0e-6); } vec3 lpFilm(float cosT, vec3 f0, float ior, float thickness) { float cos2 = sqrt(max(0.0, 1.0 - (1.0 - cosT * cosT) / (ior * ior))); float r12 = (1.0 - ior) / (1.0 + ior); vec3 sq = sqrt(clamp(f0, 0.0, 0.999)); vec3 base = (1.0 + sq) / (1.0 - sq); vec3 r23 = (ior - base) / (ior + base); vec3 phase = 4.0 * LP_PI * ior * thickness * cos2 / vec3(650.0, 532.0, 450.0); vec3 cross = 2.0 * r12 * r23 * cos(phase); vec3 film = (r12 * r12 + r23 * r23 + cross) / (1.0 + r12 * r12 * r23 * r23 + cross); return film + (1.0 - film) * pow(1.0 - cosT, 5.0); } vec3 layeredBrdf(vec3 n, vec3 v, vec3 l, vec3 albedo, float rough, float metal, float coat, float coatRough, vec3 sheenColor, float sheenRough, float irid, float iridIor, float thickness) { float nl = dot(n, l); float nv = max(dot(n, v), 1.0e-4); if (nl <= 0.0) { return vec3(0.0); } vec3 h = normalize(v + l); float nh = max(dot(n, h), 0.0); float vh = max(dot(v, h), 0.0); vec3 nxh = cross(n, h); float sin2 = dot(nxh, nxh); rough = max(rough, 0.04); vec3 f0 = mix(vec3(0.04), albedo, metal); vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); if (irid > 0.0 && thickness > 0.0) { f = mix(f, lpFilm(vh, f0, iridIor, thickness), irid); } vec3 base = (1.0 - max(f.r, max(f.g, f.b))) * (1.0 - metal) * albedo / LP_PI + f * lpGgx(nh, sin2, rough) * lpVis(nv, nl, rough); float sheenMax = max(sheenColor.r, max(sheenColor.g, sheenColor.b)); if (sheenMax > 0.0) { float inv = 1.0 / max(sheenRough * sheenRough, 1.0e-3); float d = (2.0 + inv) * pow(max(1.0 - nh * nh, 0.0), inv * 0.5) / (2.0 * LP_PI); float vis = 1.0 / max(4.0 * (nl + nv - nl * nv), 1.0e-4); base = base * (1.0 - 0.157 * sheenMax) + sheenColor * d * vis; } float cr = max(coatRough, 0.04); float fc = (0.04 + 0.96 * pow(1.0 - nv, 5.0)) * coat; float lobe = lpGgx(nh, sin2, cr) * lpVis(nv, nl, cr); return (base * (1.0 - fc) + vec3(fc * lobe)) * nl; } "` | GLSL-Funktion `vec3 layeredBrdf(vec3 n, vec3 v, vec3 l, vec3 albedo, float rough, float metal, float coat, float coatRough, vec3 sheenColor, float sheenRough, float irid, float iridIor, float thickness)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] shade(double[] n, double[] v, double[] l, double[] albedo, double roughness, double metallic, LayeredPbr.Layers layers)` | CPU-Referenz. | `n`: Normale (normalisiert)<br>`v`: Richtung zur Kamera<br>`l`: Richtung zum Licht<br>`albedo`: Basisfarbe<br>`roughness`: Rauheit<br>`metallic`: Metallizität<br>`layers`: Schichten | Radianz `(r, g, b)` | – |

## `LayeredPbr.Layers`

```text
static final record LayeredPbr.Layers
```

Schichtparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `coat` | `float` | Clearcoat-Faktor |
| `coatRoughness` | `float` | Lackrauheit |
| `sheenR` | `float` | Sheen rot |
| `sheenG` | `float` | Sheen grün |
| `sheenB` | `float` | Sheen blau |
| `sheenRoughness` | `float` | Sheen-Rauheit |
| `iridescence` | `float` | Iridescence-Faktor |
| `iridescenceIor` | `float` | Film-Brechungsindex |
| `thickness` | `float` | Filmdicke in Nanometern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layers(float coat, float coatRoughness, float sheenR, float sheenG, float sheenB, float sheenRoughness, float iridescence, float iridescenceIor, float thickness)` | – | `coat`<br>`coatRoughness`<br>`sheenR`<br>`sheenG`<br>`sheenB`<br>`sheenRoughness`<br>`iridescence`<br>`iridescenceIor`<br>`thickness` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayeredPbr.Layers of(GltfMaterialExtensions e)` | Schichten aus den glTF-Faktoren (Filmdicke = Maximum, wie ohne Dickentextur). | `e`: Erweiterungsdaten | Schichtparameter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float coat()` | – | – | – | – |
| `float coatRoughness()` | – | – | – | – |
| `float sheenR()` | – | – | – | – |
| `float sheenG()` | – | – | – | – |
| `float sheenB()` | – | – | – | – |
| `float sheenRoughness()` | – | – | – | – |
| `float iridescence()` | – | – | – | – |
| `float iridescenceIor()` | – | – | – | – |
| `float thickness()` | – | – | – | – |

## `LayeredPsdLoader`

```text
final class LayeredPsdLoader
```

Lädt Ebenen aus Photoshop-PSD-Dateien (#1564) als `Document` mit Reihenfolge, Offsets, Deckkraft und Blend-Modus. Unterstützt 8-Bit-RGB(A) im PSD-Format (Version 1) mit unkomprimierten und PackBits-(RLE-)Kanälen. Ebenen liegen in Dateireihenfolge vor: Index 0 ist die unterste Ebene. Pixel werden als nicht-vormultiplizierte RGBA-Bytes (ARGB-`int`) gespeichert. Krita-`.kra`-Dateien und PSB (Version 2) sind nicht unterstützt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayeredPsdLoader.Document load(byte[] data)` | Lädt ein PSD-Dokument aus Bytes. | `data`: Dateiinhalt | geladenes Dokument | `IllegalArgumentException`: bei falscher Signatur, nicht unterstützter Version/Farbtiefe oder abgeschnittenen Daten |

## `LayeredPsdLoader.Document`

```text
static final record LayeredPsdLoader.Document
```

Ein geladenes PSD-Dokument.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Dokumentbreite |
| `height` | `int` | Dokumenthöhe |
| `layers` | `List<LayeredPsdLoader.Layer>` | Ebenen von unten nach oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Document(int width, int height, List<LayeredPsdLoader.Layer> layers)` | – | `width`<br>`height`<br>`layers` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<LayeredPsdLoader.Layer> layers()` | – | – | – | – |

## `LayeredPsdLoader.Layer`

```text
static final record LayeredPsdLoader.Layer
```

Eine Ebene des Dokuments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Ebenenname |
| `left` | `int` | x-Offset der Ebene im Dokument |
| `top` | `int` | y-Offset der Ebene im Dokument |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `opacity` | `int` | Deckkraft 0 bis 255 |
| `blendKey` | `String` | vierstelliger Blend-Modus-Schlüssel, z. B. `norm` oder `mul` |
| `visible` | `boolean` | `true`, wenn die Ebene sichtbar ist |
| `argb` | `int[]` | Pixel als ARGB, zeilenweise, Länge `width * height` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, int left, int top, int width, int height, int opacity, String blendKey, boolean visible, int[] argb)` | Erzeugt eine Ebene mit defensiver Kopie der Pixel. | `name`<br>`left`<br>`top`<br>`width`<br>`height`<br>`opacity`<br>`blendKey`<br>`visible`<br>`argb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] argb()` | Liefert eine Kopie der Pixel. | – | ARGB-Pixel der Ebene | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int left()` | – | – | – | – |
| `int top()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int opacity()` | – | – | – | – |
| `String blendKey()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |

## `LedgeMantleMachine2D`

```text
final class LedgeMantleMachine2D
```

Ledge-Grab-, Hang- und Mantle-Bewegungsautomat (`#1047`) für 2D-Charaktere auf Basis von `PlatformerMotor2D`. Zustände: `State#GROUNDED`, `State#FALLING` (Luft, vom Motor gesteuert), `State#LEDGE_HANG` und `State#MANTLING` (Position vom Automaten gesteuert). Die Kantenerkennung ist ein Doppel-Raycast in Blickrichtung: ein oberer Strahl auf Kopfhöhe (`headMargin` über der Oberkante) muss frei sein, ein unterer Strahl im Greifbereich (`grabBand` unter der Oberkante) muss eine Wand treffen. Die Oberfläche der Kante wird danach per senkrechtem Strahl an der Wand bestimmt; zusätzlich muss oberhalb der Kante Platz zum Stehen sein. Ablauf: `FALLING -> LEDGE_HANG` (Einhängen, Körper an die Kante geschnappt, Geschwindigkeit null), Warten mindestens `hangMinTime`, dann Hochziehen per `climbPressed` nach `MANTLING` (erst senkrecht, dann waagrecht auf die Kante, Gesamtdauer `mantleDuration`) und schließlich `GROUNDED`. `dropPressed` lässt los und sperrt das Greifen für `regrabCooldown` Sekunden. Alles ist deterministisch und ohne Zufall.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LedgeMantleMachine2D(SolidWorld2D world, PlatformerMotor2D motor, LedgeMantleMachine2D.Config config)` | Erzeugt den Automaten. | `world`: Kollisionswelt (dieselbe wie die des Motors)<br>`motor`: Motor des Charakters<br>`config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LedgeMantleMachine2D.State state()` | Aktueller Zustand. | – | Zustand | – |
| `LedgeMantleMachine2D.State update(double dt, double moveX, boolean jumpPressed, boolean climbPressed, boolean dropPressed)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe<br>`jumpPressed`: Sprung im Frame des Tastendrucks<br>`climbPressed`: Hochziehen im Frame des Tastendrucks (nur im Hang wirksam)<br>`dropPressed`: Loslassen im Frame des Tastendrucks (nur im Hang wirksam) | Zustand nach dem Schritt | – |
| `double[] hangPosition()` | Hang-Position (Körper-Oberkante links) der letzten erkannten Kante. | – | `{x, y}` | – |
| `double[] mantleTarget()` | Zielposition (Körper-Oberkante links) des Hochziehens auf die Kante. | – | `{x, y}` | – |

## `LedgeMantleMachine2D.Config`

```text
static final record LedgeMantleMachine2D.Config
```

Parameter der Kantenerkennung und des Hochziehens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `reach` | `double` | Reichweite der Strahlen vor dem Körper in px |
| `headMargin` | `double` | Abstand des oberen Strahls über der Körperoberkante in px |
| `grabBand` | `double` | Tiefe des Greifbereichs unter der Körperoberkante in px |
| `hangDrop` | `double` | Abstand der Körperoberkante unter der Kantenoberfläche beim Hängen in px |
| `hangMinTime` | `double` | Mindestwartezeit im Hang in s |
| `mantleDuration` | `double` | Dauer des Hochziehens in s |
| `regrabCooldown` | `double` | Sperre nach dem Loslassen in s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double reach, double headMargin, double grabBand, double hangDrop, double hangMinTime, double mantleDuration, double regrabCooldown)` | – | `reach`<br>`headMargin`<br>`grabBand`<br>`hangDrop`<br>`hangMinTime`<br>`mantleDuration`<br>`regrabCooldown` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LedgeMantleMachine2D.Config defaults()` | Standardwerte. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double reach()` | – | – | – | – |
| `double headMargin()` | – | – | – | – |
| `double grabBand()` | – | – | – | – |
| `double hangDrop()` | – | – | – | – |
| `double hangMinTime()` | – | – | – | – |
| `double mantleDuration()` | – | – | – | – |
| `double regrabCooldown()` | – | – | – | – |

## `LedgeMantleMachine2D.State`

```text
static final enum LedgeMantleMachine2D.State
```

Zustände des Automaten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GROUNDED` | Auf dem Boden. |
| `FALLING` | In der Luft (Sprung oder Fall). |
| `LEDGE_HANG` | An einer Kante eingehängt und wartend. |
| `MANTLING` | Zieht sich auf die Kante hoch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LedgeMantleMachine2D.State[] values()` | – | – | – | – |
| `static LedgeMantleMachine2D.State valueOf(String name)` | – | `name` | – | – |

## `LensDropController`

```text
final class LensDropController
```

Wassertropfen auf der virtuellen Linse im Kamera-PostFX (Kapitel 4, `#1797`). Tropfen entstehen nur, solange die Kamera frei ist. Befindet sich die Kamera unter einem Dach der `RoofOcclusionMap`, werden keine Tropfen mehr erzeugt, und alle bestehenden Tropfen blenden ab dem Moment des Betretens linear innerhalb von `FADE_SECONDS` aus. Ein Tropfen, der kurz vor dem Betreten entstanden ist, verschwindet daher genauso rechtzeitig. Die Anzeige im Shader wird nicht gebaut. Dies ist das CPU-Modell von Erzeugung und Ausblendung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FADE_SECONDS` | `double` | `2.0` | Ausblendzeit beim Betreten eines überdachten Raumes in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LensDropController(RoofOcclusionMap roof)` | Erzeugt einen Controller. | `roof`: Dachkarte, die bestimmt, ob die Kamera überdacht ist | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updateCamera(double time, double camX, double camY, double camZ)` | Aktualisiert den Überdachungszustand der Kamera. | `time`: aktuelle Zeit in Sekunden<br>`camX`: Kamera-X in Weltkoordinaten<br>`camY`: Kamera-Y in Weltkoordinaten<br>`camZ`: Kamera-Z in Weltkoordinaten | – | – |
| `boolean trySpawn(double time, double u, double v)` | Versucht einen Tropfen zu erzeugen. Unter einem Dach wird nichts erzeugt. | `time`: Erzeugungszeit<br>`u`: horizontale Position, normiert<br>`v`: vertikale Position, normiert | `true`, wenn der Tropfen erzeugt wurde | – |
| `double opacity(double time)` | Deckkraft eines Tropfens zur Zeit `time`. Ohne Überdachung bleibt sie 1; unter einem Dach fällt sie linear von 1 auf 0 innerhalb von `FADE_SECONDS` ab dem Betretungszeitpunkt. | `time`: Zeit in Sekunden | Deckkraft zwischen 0 und 1 | – |
| `double totalOpacity(double time)` | Summe der Deckkräfte aller gespeicherten Tropfen. Null bedeutet, dass die Linse keine Wirkung mehr zeigt. | `time`: Zeit in Sekunden | Summe der Deckkräfte | – |
| `int dropCount()` | Anzahl gespeicherter Tropfen. | – | Tropfenzahl | – |

## `LensDropController.Drop`

```text
static final record LensDropController.Drop
```

Ein Tropfen auf der Linse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `u` | `double` | horizontale Position auf der Linse, normiert |
| `v` | `double` | vertikale Position auf der Linse, normiert |
| `spawnTime` | `double` | Erzeugungszeit in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Drop(double u, double v, double spawnTime)` | – | `u`<br>`v`<br>`spawnTime` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double u()` | – | – | – | – |
| `double v()` | – | – | – | – |
| `double spawnTime()` | – | – | – | – |

## `LensEffectsPass`

```text
final class LensEffectsPass implements AutoCloseable
```

Objektiv-Nachbearbeitung: Verzeichnung, chromatische Aberration und Vignette, an die Brennweite gekoppelt (`#1689`). Divisionsmodell: `quelle = ausgabe / (1 + k·r²)` mit `r` in halben Bildhöhen. Die Umkehrung ist geschlossen lösbar. Picking bildet den Mauspunkt mit `toSource` auf die unverzerrte Szene ab, also mit derselben Abbildung wie der Shader; `toOutput` platziert Overlays. Grün ist der Referenzkanal.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LensEffectsPass()` | Übersetzt den Shader; benötigt einen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] toSource(LensEffectsPass.Lens lens, double x, double y)` | Ausgabepunkt nach Szenenpunkt (für Picking), Koordinaten in halben Bildhöhen um die Mitte. | `lens`: Objektiv<br>`x`: Ausgabe X<br>`y`: Ausgabe Y | Punkt in der unverzerrten Szene | – |
| `static double[] toOutput(LensEffectsPass.Lens lens, double x, double y)` | Exakte Umkehrung von `toSource` für alle im Bild sichtbaren Szenenpunkte. | `lens`: Objektiv<br>`x`: Szene X<br>`y`: Szene Y | Punkt im verzerrten Bild | – |
| `void render(int sceneTexture, int targetFbo, int width, int height, LensEffectsPass.Lens lens)` | Zeichnet die Szene durch das Objektiv. | `sceneTexture`: Szene (linear gefiltert)<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe<br>`lens`: Objektiv | – | – |
| `void close()` | – | – | – | – |

## `LensEffectsPass.Lens`

```text
static final record LensEffectsPass.Lens
```

Objektivparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `k` | `double` | Verzeichnungskoeffizient (`< 0` Tonne, `> 0` Kissen) |
| `chroma` | `double` | radialer Farbversatz |
| `tanHalfFov` | `double` | Tangens des halben vertikalen Bildwinkels |
| `vignette` | `double` | Stärke der cos⁴-Vignette in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lens(double k, double chroma, double tanHalfFov, double vignette)` | – | `k`<br>`chroma`<br>`tanHalfFov`<br>`vignette` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LensEffectsPass.Lens forFocalLength(double focalMm, double strength, double aspect)` | Leitet die Werte aus der Brennweite ab (Kleinbild, 24 mm Sensorhöhe; unter 40 mm Tonne). | `focalMm`: Brennweite in Millimetern<br>`strength`: Effektstärke in `[0, 1]`<br>`aspect`: Breite durch Höhe | Objektiv mit über das ganze Bild monotoner Verzeichnung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double k()` | – | – | – | – |
| `double chroma()` | – | – | – | – |
| `double tanHalfFov()` | – | – | – | – |
| `double vignette()` | – | – | – | – |

## `LensFlareVisibility`

```text
final class LensFlareVisibility
```

Prozedurale Blendenflecken ohne Sprite-Platzierung (`#1766`, CPU-Modell): Die Sichtbarkeit der Flares ist proportional zum Anteil unverdeckter Licht-Pixel im Tiefenpuffer; Geisterpositionen liegen auf der Achse Lichtquelle–Bildmitte.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double unoccludedFraction(boolean[] lightMask, float[] lightDepth, float[] sceneDepth)` | Berechnet den Anteil der Licht-Pixel, die nicht vom Szenen-Tiefenpuffer verdeckt werden. Ein Licht-Pixel ist unverdeckt, wenn seine Tiefe kleiner oder gleich der Szenentiefe ist (näher oder gleich). | `lightMask`: `true` für Pixel, die eine Lichtquelle zeigen<br>`lightDepth`: Tiefe der Lichtquelle je Pixel (gleiche Länge wie `lightMask`)<br>`sceneDepth`: Tiefe der Szene je Pixel (gleiche Länge wie `lightMask`) | Anteil unverdeckter Licht-Pixel in `[0, 1]`; `0` wenn keine Lichtquelle sichtbar ist | `IllegalArgumentException`: wenn die Arrays unterschiedlich lang sind |
| `static double flareAlpha(double unoccludedFraction, double maxAlpha)` | Skaliert die Flare-Deckkraft proportional zur unverdeckten Fläche. | `unoccludedFraction`: Anteil aus `unoccludedFraction(boolean[], float[], float[])`<br>`maxAlpha`: Deckkraft bei voll sichtbarer Lichtquelle in `[0, 1]` | Flare-Deckkraft in `[0, maxAlpha]` | – |
| `static double[][] ghostPositions(double lightX, double lightY, double centerX, double centerY, int count)` | Berechnet Geisterpositionen entlang der Achse Lichtquelle–Bildmitte, ohne manuelle Platzierung. Geist `k` (ab 0) liegt bei `center + (center - light) * factor(k)`, mit `factor(k) = 0.5 + 0.35 k`. | `lightX`: Lichtquelle X in Pixeln<br>`lightY`: Lichtquelle Y in Pixeln<br>`centerX`: Bildmitte X in Pixeln<br>`centerY`: Bildmitte Y in Pixeln<br>`count`: Anzahl der Geister (`>= 0`) | Array aus `[x, y]`-Paaren | `IllegalArgumentException`: wenn `count` negativ ist |

## `LetterboxCameraSync`

```text
final class LetterboxCameraSync
```

Koppelt Kinobalken (`#1765`) an VirtualCamera-Übergänge: Ein Shot startet Kamerafahrt und Balkenanimation mit derselben Dauer. Dialog-Anker und Skip-Button liegen immer im Bereich zwischen den Balken.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOGICAL_WIDTH` | `float` | `1920.0` | Logische Breite des Referenz-Viewports in Pixeln. |
| `LOGICAL_HEIGHT` | `float` | `1080.0` | Logische Höhe des Referenz-Viewports in Pixeln. |
| `CINEMASCOPE_RATIO` | `double` | `2.39` | Seitenverhältnis des Kinoformats 2.39:1. |
| `CINEMASCOPE_BAR_HEIGHT` | `float` | `138.32635` | Balkenhöhe oben und unten für 2.39:1 bei 1920x1080 in logischen Pixeln. |
| `SAFE_MARGIN` | `float` | `16.0` | Abstand der Textbox und des Skip-Buttons zum unteren Balken in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LetterboxCameraSync(CinematicLetterboxController letterbox, CameraDirectorPresets camera)` | Erzeugt die Kopplung um vorhandene Balken- und Kamera-Controller. | `letterbox`: Balken-Controller<br>`camera`: Kamera-Director | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startShot(CameraDirectorPresets.CameraState target, double seconds)` | Startet einen Shot: Kamera fährt zum Ziel und die Balken fahren ins 2.39:1-Format, beide über `seconds`. | `target`: Kamerazustand am Ende des Übergangs<br>`seconds`: Dauer des Übergangs in Sekunden (`>= 0`) | – | `IllegalArgumentException`: wenn `seconds` negativ oder nicht endlich ist |
| `void update(double deltaSeconds)` | Treibt Kamera und Balken um `deltaSeconds` voran. | `deltaSeconds`: Zeitschritt in Sekunden | – | – |
| `Rect2f textBoxRect(float boxHeight)` | Berechnet die Textbox-Fläche am unteren Rand des freien Bereichs zwischen den aktuellen Balken. | `boxHeight`: gewünschte Höhe der Textbox in logischen Pixeln | Rechteck der Textbox; liegt vollständig zwischen den Balken, falls sie hineinpasst | – |
| `Rect2f skipButtonRect(float size)` | Berechnet die Skip-Button-Fläche in der oberen rechten Ecke des freien Bereichs. | `size`: Kantenlänge des quadratischen Buttons in logischen Pixeln | Rechteck des Skip-Buttons | – |
| `CinematicLetterboxController letterbox()` | Liefert den aktuell gültigen Balken-Controller. | – | Balken-Controller | – |

## `LightCookieProjection`

```text
final record LightCookieProjection
```

Projektion einer 2D-Maskentextur (Gobo/Cookie) durch Spot- und Richtungslichter im 3D-Raum (`#1668`). Spots teilen perspektivisch durch die Tiefe entlang der Lichtachse, Richtungslichter projizieren orthografisch; dadurch bleibt das Muster auf beliebig geneigten Flächen unverzerrt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Lichtposition (bei Richtungslicht: Ursprung des Musters) |
| `direction` | `Vec3` | normierte Strahlrichtung |
| `right` | `Vec3` | normierte u-Achse, senkrecht zu `direction` |
| `up` | `Vec3` | normierte v-Achse |
| `halfExtent` | `double` | Spot: `tan` des halben Öffnungswinkels; Richtungslicht: halbe Kantenlänge in Metern |
| `directional` | `boolean` | `true` für Richtungslicht |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"uniform sampler2D uCookie; uniform vec3 uCookiePos; uniform vec3 uCookieDir; uniform vec3 uCookieRight; uniform vec3 uCookieUp; uniform float uCookieExtent; uniform int uCookieDirectional; float cookie(vec3 p) { vec3 rel = p - uCookiePos; float z = dot(rel, uCookieDir); if (uCookieDirectional == 0 && z <= 0.0) { return 0.0; } float scale = uCookieDirectional == 0 ? z * uCookieExtent : uCookieExtent; vec2 uv = vec2(dot(rel, uCookieRight), dot(rel, uCookieUp)) / scale * 0.5 + 0.5; if (any(lessThan(uv, vec2(0.0))) \|\| any(greaterThan(uv, vec2(1.0)))) { return 0.0; } return textureLod(uCookie, uv, 0.0).r; } "` | GLSL-Baustein: `float cookie(vec3 p)` liefert den Maskenwert, außerhalb des Kegels 0. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightCookieProjection(Vec3 position, Vec3 direction, Vec3 right, Vec3 up, double halfExtent, boolean directional)` | – | `position`<br>`direction`<br>`right`<br>`up`<br>`halfExtent`<br>`directional` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] uv(Vec3 p)` | Textur-UV eines Weltpunkts. | `p`: Weltpunkt | `{u, v}` oder `null` außerhalb der Projektion bzw. hinter dem Spot | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |
| `Vec3 right()` | – | – | – | – |
| `Vec3 up()` | – | – | – | – |
| `double halfExtent()` | – | – | – | – |
| `boolean directional()` | – | – | – | – |

## `LightGrid2D`

```text
final class LightGrid2D
```

Gekacheltes 2D-Light-Clustering (`#1457`): bis zu `{@value #MAX_LIGHTS}` Lichter in `{@value #TILE}`²-Kacheln. Die Zuordnung läuft auf der CPU (Compute-Shader gibt es erst ab GL 4.3); der Light-Pass liest Lichter, Kacheln und Indizes aus 2D-Datentexturen (`texelFetch`, damit nach GLSL ES 300 übersetzbar). Ein Licht sind `{@value #STRIDE}` Floats `x, y, radius, r, g, b` in Framebuffer-Pixeln (Ursprung unten links), Abfall `(1 − (d/r)²)²`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILE` | `int` | `16` | Kachelkante in Pixeln. |
| `MAX_LIGHTS` | `int` | `1024` | Größte Lichterzahl. |
| `STRIDE` | `int` | `6` | Floats je Licht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightGrid2D(int width, int height)` | Erzeugt ein Gitter für ein Zielbild. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | `IllegalArgumentException`: bei nicht positiver Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bin(float[] data, int count)` | Ordnet die Lichter den Kacheln zu (Kreis gegen Kachelrechteck). | `data`: Lichtdaten, `{@value #STRIDE}` Floats je Licht<br>`count`: Zahl der Lichter | – | `IllegalArgumentException`: bei mehr als `{@value #MAX_LIGHTS}` Lichtern oder zu kurzem Array |
| `int[] lightsInTile(int tileX, int tileY)` | Lichter einer Kachel. | `tileX`: Kachelspalte<br>`tileY`: Kachelzeile | Lichtindizes | – |
| `float[] shade(int x, int y)` | CPU-Referenz des Light-Pass für ein Pixel. | `x`: Spalte<br>`y`: Zeile (0 = unten) | lineare RGB-Summe | – |

## `LightGrid2D.GlPass`

```text
static final class LightGrid2D.GlPass implements AutoCloseable
```

GL-4.1-Light-Pass; benötigt einen aktiven Kontext und zeichnet in das gebundene Framebuffer-Objekt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Kompiliert Shader und legt die Datentexturen an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(LightGrid2D grid)` | Lädt die Zuordnung hoch und zeichnet den Light-Pass. | `grid`: zuvor mit `LightGrid2D#bin` gefülltes Gitter | – | – |
| `void close()` | – | – | – | – |

## `Lighting2DSystem`

```text
final class Lighting2DSystem
```

2D point-lighting and optional normal-map (`*_n.png`) shading system for atmospheric night, lantern, and fireplace interior scenes.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIGHTING_2D_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec2 vTexCoord; uniform sampler2D uAlbedoTex; uniform sampler2D uNormalTex; uniform int uHasNormalMap; uniform vec3 uAmbientColor; uniform int uLightCount; uniform vec4 uLightPosRadius[8]; uniform vec4 uLightColorIntensity[8]; uniform vec2 uCanvasSize; out vec4 fragColor; void main() { vec4 albedo = texture(uAlbedoTex, vTexCoord); vec3 normal = uHasNormalMap != 0 ? normalize(texture(uNormalTex, vTexCoord).xyz * 2.0 - 1.0) : vec3(0.0, 0.0, 1.0); vec2 fragPx = vTexCoord * uCanvasSize; vec3 accum = uAmbientColor; for (int i = 0; i < min(uLightCount, 8); i++) { vec2 lightPos = uLightPosRadius[i].xy; float radius = max(uLightPosRadius[i].z, 1.0); vec3 lightDir = vec3((lightPos - fragPx) / radius, 0.45); float distRatio = clamp(length(lightPos - fragPx) / radius, 0.0, 1.0); float att = (1.0 - distRatio) * (1.0 - distRatio); float ndl = max(dot(normal, normalize(lightDir)), 0.0); accum += uLightColorIntensity[i].rgb * (uLightColorIntensity[i].w * att * ndl); } fragColor = vec4(albedo.rgb * accum, albedo.a); } "` | GLSL 3.30 Core fragment shader supporting up to 8 dynamic 2D point lights + normal maps. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lighting2DSystem()` | Creates a `Lighting2DSystem` with soft moonlit interior ambient light. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolveNormalMapPath(Path baseAssetPath)` | Resolves the conventional normal-map path (`foo.png -> foo_n.png`) alongside a base sprite. | `baseAssetPath`: base image path | normal-map sibling path | – |
| `void putLight(Lighting2DSystem.PointLight2D light)` | Adds or replaces a `PointLight2D` by its `PointLight2D#id()`. | `light`: point light descriptor | – | – |
| `boolean removeLight(String id)` | Removes a light by ID. | `id`: light identifier | `true` if removed | – |
| `void clearLights()` | Removes all registered lights. | – | – | – |
| `void setAmbientColor(float r, float g, float b)` | Configures the ambient base illumination RGB multiplier. | `r`: ambient red (`>= 0`)<br>`g`: ambient green (`>= 0`)<br>`b`: ambient blue (`>= 0`) | – | – |
| `List<Lighting2DSystem.PointLight2D> getLights()` | Returns an immutable snapshot of active lights. | – | unmodifiable list of `PointLight2D` | – |
| `void update(double dt)` | Advances internal flicker clock by `dt` seconds. | `dt`: frame delta in seconds | – | – |
| `float evaluateFlickerIntensity(Lighting2DSystem.PointLight2D light)` | Evaluates instantaneous effective intensity of a light at the current flicker clock. | `light`: point light | modulated intensity (`>= 0`) | – |
| `float[] evaluateIrradianceAt(float surfaceX, float surfaceY, float normalX, float normalY, float normalZ)` | Evaluates final lit RGB radiance `[r, g, b]` at a surface coordinate and unit normal. | `surfaceX`: surface X in logical pixels<br>`surfaceY`: surface Y in logical pixels<br>`normalX`: normal X in `[-1, 1]`<br>`normalY`: normal Y in `[-1, 1]`<br>`normalZ`: normal Z in `[0, 1]` | accumulated RGB radiance `[r, g, b]` | – |

## `Lighting2DSystem.PointLight2D`

```text
static final record Lighting2DSystem.PointLight2D
```

Immutable 2D point light descriptor with optional sinusoidal flicker modulation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique light identifier |
| `x` | `float` | light X coordinate in logical canvas space |
| `y` | `float` | light Y coordinate in logical canvas space |
| `radius` | `float` | attenuation radius in pixels (`> 0`) |
| `intensity` | `float` | nominal brightness multiplier (`>= 0`) |
| `colorRgb` | `float[]` | straight RGB tint `[r, g, b]` |
| `flickerAmplitude` | `float` | normalized flicker amplitude in `[0, 1]` |
| `flickerHz` | `float` | flicker frequency in Hz (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointLight2D(String id, float x, float y, float radius, float intensity, float[] colorRgb, float flickerAmplitude, float flickerHz)` | Validates parameters and clones color array. | `id`<br>`x`<br>`y`<br>`radius`<br>`intensity`<br>`colorRgb`<br>`flickerAmplitude`<br>`flickerHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] colorRgb()` | Returns a defensive copy of the RGB tint. | – | 3-element RGB array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `float intensity()` | – | – | – | – |
| `float flickerAmplitude()` | – | – | – | – |
| `float flickerHz()` | – | – | – | – |

## `LightmapBvh`

```text
final class LightmapBvh
```

Bounding-Volume-Hierarchie über Dreiecke für den `PathTracedLightmapBaker` (`#4643`): Median-Split an der längsten Achse, Blätter mit höchstens zwei Dreiecken, iterative Traversierung mit Stack. Doppelte Genauigkeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightmapBvh(double[] triangles)` | Baut die Hierarchie. | `triangles`: Dreiecke, je 9 Doubles (`v0, v1, v2` mit je x, y, z) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Liefert die Zahl der Dreiecke. | – | Anzahl | – |
| `int nodeCount()` | Liefert die Zahl der Knoten. | – | Anzahl | – |
| `int closestHit(double ox, double oy, double oz, double dx, double dy, double dz, double tMax, double[] outT)` | Sucht das nächste Dreieck entlang eines Strahls. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (normalisiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`tMax`: maximale Strahllänge<br>`outT`: `outT[0]` erhält die Trefferdistanz | Dreiecksindex oder -1 | – |
| `boolean occluded(double ox, double oy, double oz, double dx, double dy, double dz, double tMax)` | Prüft, ob entlang des Strahls irgendein Dreieck liegt. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`tMax`: maximale Strahllänge | `true` bei Verdeckung | – |
| `int closestHitBruteForce(double ox, double oy, double oz, double dx, double dy, double dz, double tMax, double[] outT)` | Referenz ohne Hierarchie (alle Dreiecke) zur Prüfung der Traversierung. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`tMax`: maximale Strahllänge<br>`outT`: `outT[0]` erhält die Trefferdistanz | Dreiecksindex oder -1 | – |

## `LightProbeBaker`

```text
final class LightProbeBaker
```

CPU-Referenz des Light-Probe-Bakens (`#3850`): projiziert die Strahldichte einer `LightProbeScene` über Fibonacci-Richtungen auf L2-Spherical-Harmonics. Der GPU-Pfad `LightProbeGlBaker` verwendet dieselben Richtungen und Formeln.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DIRECTIONS` | `int` | `512` | Standard-Strahlenzahl je Probe. |
| `GOLDEN_ANGLE` | `double` | `2.399963229728653` | Goldener Winkel in Radiant. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] direction(int i, int n)` | Fibonacci-Richtung `i` von `n` auf der Einheitskugel. | `i`: Index `0 ≤ i < n`<br>`n`: Gesamtzahl | normierte Richtung `[x, y, z]` | – |
| `static double[] basis(double x, double y, double z)` | Reelle SH-Basis bis L2 (Reihenfolge `Y00, Y1-1, Y10, Y11, Y2-2, Y2-1, Y20, Y21, Y22`). | `x`: Richtung X (normiert)<br>`y`: Richtung Y<br>`z`: Richtung Z | 9 Basiswerte | – |
| `static double[] bakeProbe(LightProbeScene scene, double x, double y, double z, int directions)` | Backt eine einzelne Probe. | `scene`: Szene<br>`x`: Probenposition X<br>`y`: Probenposition Y<br>`z`: Probenposition Z<br>`directions`: Strahlenzahl | 27 Koeffizienten (`coefficient · 3 + channel`) | – |
| `static void bake(LightProbeGrid grid, LightProbeScene scene, int directions)` | Backt das gesamte Gitter auf der CPU; Probes in Geometrie werden aufgefüllt. | `grid`: Gitter<br>`scene`: Szene<br>`directions`: Strahlenzahl je Probe | – | – |

## `LightProbeGlBaker`

```text
final class LightProbeGlBaker
```

GPU-Baker für Light-Probe-Gitter (`#3850`) auf OpenGL 3.3/4.1 (ohne Compute): ein Fullscreen-Draw in eine `RGBA32F`-Textur, ein Fragment je (Probe, SH-Koeffizient). Der Shader integriert `LightProbeBaker#DEFAULT_DIRECTIONS` Fibonacci-Strahlen gegen die analytische `LightProbeScene`. Die Textur ist `9 · countX` breit und `countY · countZ` hoch (Koeffizient = `x % 9`). Ein aktueller GL-Kontext ist erforderlich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core #define MAXP 8 uniform ivec3 uCount; uniform vec3 uOrigin; uniform vec3 uSpacing; uniform int uDirs; uniform vec3 uZenith; uniform vec3 uHorizon; uniform vec3 uGround; uniform vec3 uSunDir; uniform vec3 uSunColor; uniform int uSphereCount; uniform vec4 uSphere[MAXP]; uniform vec3 uSphereAlbedo[MAXP]; uniform vec3 uSphereEmit[MAXP]; uniform int uBoxCount; uniform vec3 uBoxMin[MAXP]; uniform vec3 uBoxMax[MAXP]; uniform vec3 uBoxAlbedo[MAXP]; uniform vec3 uBoxEmit[MAXP]; out vec4 oColor; vec3 sky(vec3 d) { vec3 far = d.y >= 0.0 ? uZenith : uGround; float glow = 0.25 * pow(max(dot(d, uSunDir), 0.0), 8.0); return uHorizon + (far - uHorizon) * abs(d.y) + uSunColor * glow; } vec3 radiance(vec3 o, vec3 d) { float best = 1e30; vec3 albedo = vec3(0.0); vec3 emit = vec3(0.0); vec3 n = vec3(0.0); bool hit = false; for (int s = 0; s < uSphereCount; s++) { vec3 oc = o - uSphere[s].xyz; float b = dot(oc, d); float c = dot(oc, oc) - uSphere[s].w * uSphere[s].w; float disc = b * b - c; if (disc < 0.0) { continue; } float t = -b - sqrt(disc); if (t > 1e-4 && t < best) { best = t; hit = true; albedo = uSphereAlbedo[s]; emit = uSphereEmit[s]; n = (oc + t * d) / uSphere[s].w; } } vec3 sd = vec3(abs(d.x) < 1e-8 ? (d.x < 0.0 ? -1e-8 : 1e-8) : d.x, abs(d.y) < 1e-8 ? (d.y < 0.0 ? -1e-8 : 1e-8) : d.y, abs(d.z) < 1e-8 ? (d.z < 0.0 ? -1e-8 : 1e-8) : d.z); for (int b = 0; b < uBoxCount; b++) { vec3 t1 = (uBoxMin[b] - o) / sd; vec3 t2 = (uBoxMax[b] - o) / sd; vec3 tn3 = min(t1, t2); float tn = max(max(tn3.x, tn3.y), tn3.z); vec3 tf3 = max(t1, t2); float tf = min(min(tf3.x, tf3.y), tf3.z); if (tn <= tf && tn > 1e-4 && tn < best) { best = tn; hit = true; albedo = uBoxAlbedo[b]; emit = uBoxEmit[b]; if (tn == tn3.x) { n = vec3(-sign(sd.x), 0.0, 0.0); } else if (tn == tn3.y) { n = vec3(0.0, -sign(sd.y), 0.0); } else { n = vec3(0.0, 0.0, -sign(sd.z)); } } } if (!hit) { return sky(d); } return emit + albedo * (sky(n) + uSunColor * max(dot(n, uSunDir), 0.0)); } float basis(int c, vec3 d) { if (c == 0) return 0.282095; if (c == 1) return 0.488603 * d.y; if (c == 2) return 0.488603 * d.z; if (c == 3) return 0.488603 * d.x; if (c == 4) return 1.092548 * d.x * d.y; if (c == 5) return 1.092548 * d.y * d.z; if (c == 6) return 0.315392 * (3.0 * d.z * d.z - 1.0); if (c == 7) return 1.092548 * d.x * d.z; return 0.546274 * (d.x * d.x - d.y * d.y); } void main() { ivec2 px = ivec2(gl_FragCoord.xy); int c = px.x % 9; int ix = px.x / 9; int iy = px.y % uCount.y; int iz = px.y / uCount.y; vec3 pos = uOrigin + vec3(ix, iy, iz) * uSpacing; vec3 acc = vec3(0.0); for (int i = 0; i < uDirs; i++) { float y = 1.0 - (float(i) + 0.5) * 2.0 / float(uDirs); float r = sqrt(max(0.0, 1.0 - y * y)); float phi = float(i) * 2.399963229728653; vec3 d = vec3(cos(phi) * r, y, sin(phi) * r); acc += radiance(pos, d) * basis(c, d); } oColor = vec4(acc * (4.0 * 3.14159265358979 / float(uDirs)), 1.0); } "` | Fragment-Shader: SH-Projektion der Strahldichte (gleiche Formeln wie `LightProbeScene`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void bake(LightProbeGrid grid, LightProbeScene scene, int directions)` | Backt das Gitter auf der GPU und liest das Ergebnis zurück; Probes in Geometrie werden aufgefüllt. | `grid`: Gitter (wird beschrieben)<br>`scene`: Szene<br>`directions`: Strahlenzahl je Probe | – | `IllegalStateException`: bei Shader-/FBO-Fehlern |

## `LightProbeGrid`

```text
final class LightProbeGrid
```

Regelmäßiges Gitter von L2-Spherical-Harmonics-Light-Probes über einer Welt-Zelle (`#3850`). Je Probe stehen 9 SH-Koeffizienten à RGB (Layout `probe * 27 + coefficient * 3 + channel`) im `coefficients()`-Feld. Die Probes werden automatisch zellzentriert über die Zelle verteilt (`forCell`); Probes in fester Geometrie bleiben ungültig und werden mit `fillInvalid()` aus gültigen Nachbarn aufgefüllt, damit beim Durchlaufen keine schwarzen Löcher entstehen. `diffuse` interpoliert trilinear und faltet mit dem Cosinus-Kernel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COEFFS` | `int` | `9` | SH-Koeffizienten je Probe (L2). |
| `STRIDE` | `int` | `27` | Floats je Probe (`9 × RGB`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightProbeGrid(double originX, double originY, double originZ, double spacingX, double spacingY, double spacingZ, int countX, int countY, int countZ)` | Erzeugt ein Gitter mit expliziten Abständen. | `originX`: Position der Probe `(0,0,0)` X<br>`originY`: Position der Probe `(0,0,0)` Y<br>`originZ`: Position der Probe `(0,0,0)` Z<br>`spacingX`: Abstand in X<br>`spacingY`: Abstand in Y<br>`spacingZ`: Abstand in Z<br>`countX`: Probes in X<br>`countY`: Probes in Y<br>`countZ`: Probes in Z | `IllegalArgumentException`: wenn eine Anzahl `< 1` oder ein Abstand `<= 0` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightProbeGrid forCell(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int countX, int countY, int countZ)` | Platziert Probes automatisch zellzentriert in einer Welt-Zelle. | `minX`: Zelle: kleinste X-Koordinate<br>`minY`: Zelle: kleinste Y-Koordinate<br>`minZ`: Zelle: kleinste Z-Koordinate<br>`maxX`: Zelle: größte X-Koordinate<br>`maxY`: Zelle: größte Y-Koordinate<br>`maxZ`: Zelle: größte Z-Koordinate<br>`countX`: Probes in X<br>`countY`: Probes in Y<br>`countZ`: Probes in Z | Gitter (noch ungebacken) | – |
| `int countX()` | Probes in X. | – | Anzahl | – |
| `int countY()` | Probes in Y. | – | Anzahl | – |
| `int countZ()` | Probes in Z. | – | Anzahl | – |
| `int probeCount()` | Gesamtzahl der Probes. | – | `countX · countY · countZ` | – |
| `int index(int i, int j, int k)` | Linearer Index einer Probe. | `i`: X-Index<br>`j`: Y-Index<br>`k`: Z-Index | Index (`(k · countY + j) · countX + i`) | – |
| `double[] position(int index)` | Weltposition einer Probe. | `index`: linearer Index | `[x, y, z]` | – |
| `float[] coefficients()` | Rohdaten der SH-Koeffizienten (Layout `probe · 27 + coefficient · 3 + channel`). | – | Feld (direkt, nicht kopiert) | – |
| `void setProbe(int index, double[] sh27)` | Setzt die 27 Koeffizienten einer Probe und markiert sie als gültig. | `index`: linearer Index<br>`sh27`: Koeffizienten (`9 × RGB`) | – | – |
| `void markInvalid(int index)` | Markiert eine Probe als ungültig (liegt in Geometrie). | `index`: linearer Index | – | – |
| `boolean isValid(int index)` | Gibt an, ob eine Probe gebacken und gültig ist. | `index`: linearer Index | `true`, wenn gültig | – |
| `int fillInvalid()` | Füllt ungültige Probes schichtweise mit dem Mittel ihrer bereits gültigen Nachbarn (6er-Nachbarschaft). | – | Anzahl aufgefüllter Probes | `IllegalStateException`: wenn keine einzige Probe gültig ist |
| `double[] diffuse(double x, double y, double z, double nx, double ny, double nz)` | Diffuse Beleuchtung (Irradiance / π, je Kanal `>= 0`) an einer Position für eine Flächennormale; die Koeffizienten werden trilinear interpoliert und mit dem Cosinus-Kernel gefaltet. | `x`: Position X<br>`y`: Position Y<br>`z`: Position Z<br>`nx`: Normale X (normiert)<br>`ny`: Normale Y<br>`nz`: Normale Z | RGB | – |

## `LightProbeScene`

```text
final class LightProbeScene
```

Analytische Strahlungs-Szene für das Baken von Light-Probes (`#3850`): Himmelsverlauf mit weichem Sonnenschein, Kugeln und Quader (Wände) mit Albedo und Emission. Dieselbe Szene liest die CPU-Referenz (`LightProbeBaker`) und der GPU-Shader (`LightProbeGlBaker`); beide rechnen mit denselben Formeln. Getroffene Flächen strahlen `Emission + Albedo · (Himmel(n) + Sonne · max(n·s, 0))` ab (ein Bounce als Näherung der indirekten Beleuchtung).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PRIMITIVES` | `int` | `8` | Höchstzahl je Primitivtyp (Größe der Shader-Uniform-Arrays). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightProbeScene(LightProbeScene.Rgb zenith, LightProbeScene.Rgb horizon, LightProbeScene.Rgb ground, double[] sunDir, LightProbeScene.Rgb sunColor)` | Erzeugt die Szene ohne Primitive. | `zenith`: Himmelsfarbe im Zenit<br>`horizon`: Himmelsfarbe am Horizont<br>`ground`: Bodenfarbe (Halbraum unterhalb des Horizonts)<br>`sunDir`: Richtung zur Sonne (wird normiert)<br>`sunColor`: Sonnenfarbe/-stärke | `IllegalArgumentException`: wenn `sunDir` der Nullvektor ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LightProbeScene add(LightProbeScene.Sphere sphere)` | Fügt eine Kugel hinzu. | `sphere`: Kugel | diese Szene | `IllegalStateException`: wenn bereits `MAX_PRIMITIVES` Kugeln vorhanden sind |
| `LightProbeScene add(LightProbeScene.Box box)` | Fügt einen Quader hinzu. | `box`: Quader | diese Szene | `IllegalStateException`: wenn bereits `MAX_PRIMITIVES` Quader vorhanden sind |
| `List<LightProbeScene.Sphere> spheres()` | Kugeln der Szene. | – | unveränderliche Liste | – |
| `List<LightProbeScene.Box> boxes()` | Quader der Szene. | – | unveränderliche Liste | – |
| `LightProbeScene.Rgb zenith()` | Himmelsfarbe im Zenit. | – | Farbe | – |
| `LightProbeScene.Rgb horizon()` | Himmelsfarbe am Horizont. | – | Farbe | – |
| `LightProbeScene.Rgb ground()` | Bodenfarbe. | – | Farbe | – |
| `double[] sunDir()` | Normierte Richtung zur Sonne. | – | Kopie von `[x, y, z]` | – |
| `LightProbeScene.Rgb sunColor()` | Sonnenfarbe. | – | Farbe | – |
| `boolean isSolid(double x, double y, double z)` | Prüft, ob ein Punkt im Inneren einer Kugel oder eines Quaders liegt (dort ist keine Probe platzierbar). | `x`: X<br>`y`: Y<br>`z`: Z | `true` bei Lage in Geometrie | – |
| `double[] sky(double dx, double dy, double dz)` | Himmelsstrahlung in Richtung `d` (normiert). | `dx`: Richtung X<br>`dy`: Richtung Y<br>`dz`: Richtung Z | RGB-Strahldichte | – |
| `double[] radiance(double ox, double oy, double oz, double dx, double dy, double dz)` | Strahldichte, die ein Strahl vom Ursprung entlang `d` (normiert) einsammelt. | `ox`: Ursprung X<br>`oy`: Ursprung Y<br>`oz`: Ursprung Z<br>`dx`: Richtung X<br>`dy`: Richtung Y<br>`dz`: Richtung Z | RGB-Strahldichte (Himmel oder beleuchtete Trefferfläche) | – |

## `LightProbeScene.Box`

```text
static final record LightProbeScene.Box
```

Achsparalleler Quader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | kleinste X-Koordinate |
| `minY` | `double` | kleinste Y-Koordinate |
| `minZ` | `double` | kleinste Z-Koordinate |
| `maxX` | `double` | größte X-Koordinate |
| `maxY` | `double` | größte Y-Koordinate |
| `maxZ` | `double` | größte Z-Koordinate |
| `albedo` | `LightProbeScene.Rgb` | diffuse Reflexion |
| `emission` | `LightProbeScene.Rgb` | Eigenstrahlung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, LightProbeScene.Rgb albedo, LightProbeScene.Rgb emission)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ`<br>`albedo`<br>`emission` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double minZ()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double maxZ()` | – | – | – | – |
| `LightProbeScene.Rgb albedo()` | – | – | – | – |
| `LightProbeScene.Rgb emission()` | – | – | – | – |

## `LightProbeScene.Rgb`

```text
static final record LightProbeScene.Rgb
```

RGB-Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `double` | Rot |
| `g` | `double` | Grün |
| `b` | `double` | Blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rgb(double r, double g, double b)` | – | `r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double r()` | – | – | – | – |
| `double g()` | – | – | – | – |
| `double b()` | – | – | – | – |

## `LightProbeScene.Sphere`

```text
static final record LightProbeScene.Sphere
```

Kugel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Mittelpunkt X |
| `y` | `double` | Mittelpunkt Y |
| `z` | `double` | Mittelpunkt Z |
| `radius` | `double` | Radius |
| `albedo` | `LightProbeScene.Rgb` | diffuse Reflexion |
| `emission` | `LightProbeScene.Rgb` | Eigenstrahlung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sphere(double x, double y, double z, double radius, LightProbeScene.Rgb albedo, LightProbeScene.Rgb emission)` | – | `x`<br>`y`<br>`z`<br>`radius`<br>`albedo`<br>`emission` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `LightProbeScene.Rgb albedo()` | – | – | – | – |
| `LightProbeScene.Rgb emission()` | – | – | – | – |

## `LightPropagationVolume`

```text
final class LightPropagationVolume
```

Light-Propagation-Volume (`#1713`): virtuelle Punktlichter einer Reflective Shadow Map werden als SH-L1-Keulen in ein 3D-Gitter injiziert und iterativ an die sechs Nachbarzellen weitergegeben. Alles entsteht zur Laufzeit (keine Lightmap). Die Ausbreitung läuft auf der CPU; `upload` legt je Farbkanal eine 3D-Textur an, `GLSL` wertet sie aus. Zellen mit Geometrie leiten kein Licht weiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"uniform sampler3D uR; uniform sampler3D uG; uniform sampler3D uB; uniform vec3 uOrigin; uniform vec3 uExtent; uniform float uCellArea; vec3 lpv(vec3 p, vec3 n) { vec3 uvw = (p - uOrigin) / uExtent; vec4 lobe = vec4(0.886227, -1.023328 * n); return max(vec3(dot(texture(uR, uvw), lobe), dot(texture(uG, uvw), lobe), dot(texture(uB, uvw), lobe)), 0.0) / (3.14159265 * uCellArea); } "` | GLSL-Funktion `vec3 lpv(vec3 p, vec3 n)` mit Uniforms `uR,uG,uB,uOrigin,uExtent,uCellArea`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightPropagationVolume(Vector3f origin, float cell, int size)` | Erzeugt das Volumen. | `origin`: kleinste Ecke<br>`cell`: Zellkante<br>`size`: Zellen je Achse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LightPropagationVolume.Vpl> window(Vector3f corner, Vector3f edgeU, Vector3f edgeV, Vector3f inward, Vector3f sun, Vector3f transmission, int samples)` | Virtuelle Punktlichter eines sonnenbeschienenen Buntglasfensters. | `corner`: Ecke der Scheibe<br>`edgeU`: erste Kante<br>`edgeV`: zweite Kante<br>`inward`: Richtung in den Raum<br>`sun`: Sonnenfarbe<br>`transmission`: Glasfarbe<br>`samples`: Lichter je Kante | Lichter | – |
| `void block(Vector3f p)` | Markiert eine Zelle als Geometrie. | `p`: Punkt in der Zelle | – | – |
| `void update(List<LightPropagationVolume.Vpl> lights, int iterations)` | Injiziert die Lichter (ersetzt den vorigen Stand) und breitet sie aus. | `lights`: virtuelle Lichter<br>`iterations`: Ausbreitungsschritte | – | – |
| `int[] upload(ShaderProgram program)` | Lädt das Volumen als drei 3D-Texturen (R, G, B) und setzt die Uniforms von `GLSL`. | `program`: aktives Programm | Textur-IDs (Aufrufer gibt sie frei) | – |

## `LightPropagationVolume.Vpl`

```text
static final record LightPropagationVolume.Vpl
```

Virtuelles Punktlicht aus der Reflective Shadow Map.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | Position |
| `normal` | `Vector3f` | Abstrahlrichtung |
| `flux` | `Vector3f` | Lichtstrom RGB |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vpl(Vector3f position, Vector3f normal, Vector3f flux)` | – | `position`<br>`normal`<br>`flux` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `Vector3f normal()` | – | – | – | – |
| `Vector3f flux()` | – | – | – | – |

## `LightShaftOccluder`

```text
final class LightShaftOccluder
```

Lichtschacht-Okkluder aus einer 2D-Alpha-Maske (`#1773`, CPU-Modell): Spalten mit einer Alpha unter dem Schwellwert lassen die Sonnenstrahlen durch, Spalten darüber (Zinnen, Mauern) blockieren sie. Jeder zusammen- hängende Durchlass ergibt ein eigenes Strahlbündel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LightShaftOccluder.Bundle> shaftBundles(float[] alphaRow, float threshold)` | Ermittelt die Strahlbündel einer Alpha-Zeile. Eine Spalte lässt Licht durch, wenn ihre Alpha kleiner als der Schwellwert ist; NaN gilt als blockierend. | `alphaRow`: Alpha-Werte einer Zeile in `[0, 1]`<br>`threshold`: Schwellwert in `[0, 1]`; Alpha darunter lässt Licht durch | zusammenhängende Durchlässe in Spaltenreihenfolge | – |
| `static boolean[] blockedColumns(float[] alphaRow, float threshold)` | Markiert pro Spalte, ob der Sonnenstrahl blockiert wird. | `alphaRow`: Alpha-Werte einer Zeile<br>`threshold`: Schwellwert; Alpha ab diesem Wert blockiert | `true` je Spalte, wenn blockiert | – |

## `LightShaftOccluder.Bundle`

```text
static final record LightShaftOccluder.Bundle
```

Strahlbündel als halb-offenes Spaltenintervall `[startX, endX)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startX` | `int` | erste durchgelassene Spalte |
| `endX` | `int` | erste nicht mehr durchgelassene Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bundle(int startX, int endX)` | – | `startX`<br>`endX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startX()` | – | – | – | – |
| `int endX()` | – | – | – | – |

## `LinearSrgbUiCompositor`

```text
final class LinearSrgbUiCompositor implements AutoCloseable
```

UI-Farbmischung im linearen Farbraum (`#1934`): Verläufe, Transparenz und Kantenglättung entstehen in einer linearen `RGBA16F`-Ebene; erst `resolve(int)` wandelt nach sRGB. Werte außerhalb des Gamuts werden zur eigenen Helligkeit hin entsättigt statt kanalweise abgeschnitten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LinearSrgbUiCompositor(int width, int height)` | Legt die lineare Ebene an. | `width`: Breite des Ziels<br>`height`: Höhe des Ziels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(float r, float g, float b)` | Füllt die Ebene deckend mit dem Hintergrund. | `r`: Rot (sRGB)<br>`g`: Grün (sRGB)<br>`b`: Blau (sRGB) | – | – |
| `void fill(float x, float y, float w, float h, float radius, float[] from, float[] to)` | Mischt ein abgerundetes Rechteck mit waagrechtem Verlauf in die Ebene. | `x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln (von oben gezählt)<br>`w`: Breite<br>`h`: Höhe<br>`radius`: Eckenradius<br>`from`: linke Farbe, sRGB `r,g,b,a`<br>`to`: rechte Farbe, sRGB `r,g,b,a` | – | – |
| `void resolve(int targetFbo)` | Schreibt die Ebene sRGB-kodiert in das Ziel. | `targetFbo`: Ziel in der Größe der Ebene | – | – |
| `void close()` | – | – | – | – |

## `LitSpriteMaterial`

```text
final class LitSpriteMaterial
```

2D-PBR-Sprite-Material mit Normal-, Specular- und Emissionsanteil (`#1433`). Das Specular-Modell ist Cook-Torrance mit GGX-Verteilung `D`, höhenkorrelierter Smith-Sichtbarkeit `V` und Schlick-Fresnel `F`; der Diffusanteil ist Lambert mit `(1−F(n·v))(1−metallic)`-Gewichtung (blickwinkelabhängig, damit Diffus und Specular zusammen nie mehr Energie liefern als einfällt). Die Emission wird als HDR-Wert (auch `> 1`) unbeleuchtet addiert. Die Rauheit wird auf `[``{@value #MIN_ROUGHNESS}``, 1]` geklemmt, damit `D` endlich bleibt. `shade` ist die CPU-Referenz; `LIT_FUNCTIONS_GLSL` enthält dieselbe Mathematik als GLSL, und `FRAGMENT_GLSL` wendet sie auf Albedo-, Normal-, Material- und Emissionstextur an.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ROUGHNESS` | `float` | `0.045` | Kleinste zulässige Rauheit. |
| `DIELECTRIC_F0` | `float` | `0.04` | Basis-Reflexionsgrad dielektrischer Oberflächen. |
| `LIT_FUNCTIONS_GLSL` | `String` | `"const float PI = 3.14159265358979; float ggxD(float nh, float sin2, float a2) { float d = sin2 + nh * nh * a2; return a2 / (PI * d * d); } float smithV(float nl, float nv, float a2) { float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2); float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2); return 0.5 / max(gv + gl, 1e-5); } vec3 shadeLit(vec3 n, vec3 l, vec3 v, vec3 albedo, float rough, float metal, vec3 emission, vec3 irradiance) { float r = clamp(rough, 0.045, 1.0); float a2 = r * r * r * r; vec3 h = normalize(l + v); float nl = clamp(dot(n, l), 0.0, 1.0); float nv = max(dot(n, v), 1e-4); float nh = clamp(dot(n, h), 0.0, 1.0); float vh = clamp(dot(v, h), 0.0, 1.0); vec3 nxh = cross(n, h); float sin2 = dot(nxh, nxh); vec3 f0 = mix(vec3(0.04), albedo, metal); vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); vec3 fv = f0 + (1.0 - f0) * pow(1.0 - clamp(nv, 0.0, 1.0), 5.0); vec3 spec = f * (ggxD(nh, sin2, a2) * smithV(nl, nv, a2)); vec3 diff = (1.0 - fv) * (1.0 - metal) * albedo / PI; return (diff + spec) * irradiance * nl + emission; } "` | GLSL-Funktionen `shadeLit(...)` mit derselben Mathematik wie `shade`. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core const float PI = 3.14159265358979; float ggxD(float nh, float sin2, float a2) { float d = sin2 + nh * nh * a2; return a2 / (PI * d * d); } float smithV(float nl, float nv, float a2) { float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2); float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2); return 0.5 / max(gv + gl, 1e-5); } vec3 shadeLit(vec3 n, vec3 l, vec3 v, vec3 albedo, float rough, float metal, vec3 emission, vec3 irradiance) { float r = clamp(rough, 0.045, 1.0); float a2 = r * r * r * r; vec3 h = normalize(l + v); float nl = clamp(dot(n, l), 0.0, 1.0); float nv = max(dot(n, v), 1e-4); float nh = clamp(dot(n, h), 0.0, 1.0); float vh = clamp(dot(v, h), 0.0, 1.0); vec3 nxh = cross(n, h); float sin2 = dot(nxh, nxh); vec3 f0 = mix(vec3(0.04), albedo, metal); vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); vec3 fv = f0 + (1.0 - f0) * pow(1.0 - clamp(nv, 0.0, 1.0), 5.0); vec3 spec = f * (ggxD(nh, sin2, a2) * smithV(nl, nv, a2)); vec3 diff = (1.0 - fv) * (1.0 - metal) * albedo / PI; return (diff + spec) * irradiance * nl + emission; } uniform sampler2D uAlbedo; uniform sampler2D uNormal; uniform sampler2D uMaterial; uniform sampler2D uEmission; uniform vec3 uLightDir; uniform vec3 uIrradiance; uniform float uEmissionScale; in vec2 vUv; out vec4 fragColor; void main() { vec4 a = texture(uAlbedo, vUv); vec3 n = normalize(texture(uNormal, vUv).xyz * 2.0 - 1.0); vec2 m = texture(uMaterial, vUv).rg; vec3 e = texture(uEmission, vUv).rgb * uEmissionScale; vec3 c = shadeLit(n, normalize(uLightDir), vec3(0.0, 0.0, 1.0), a.rgb, m.r, m.g, e, uIrradiance); fragColor = vec4(c * a.a, a.a); } "` | Fragment-Shader (GLSL 3.30) für Albedo-/Normal-/Material-/Emissionstextur. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LitSpriteMaterial(float[] albedo, float roughness, float metallic, float[] emission)` | Erzeugt ein Material. | `albedo`: Basisfarbe `r,g,b` in `[0, 1]`<br>`roughness`: Rauheit `[0, 1]` (wird auf `MIN_ROUGHNESS` geklemmt)<br>`metallic`: Metallizität `[0, 1]`<br>`emission`: HDR-Emission `r,g,b` (darf `> 1` sein) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float roughness()` | Liefert die wirksame Rauheit. | – | Rauheit nach Klemmung | – |
| `static double ggxDistribution(double nDotH, double roughness)` | GGX-Normalenverteilung. | `nDotH`: Kosinus zwischen Normale und Halbvektor<br>`roughness`: Rauheit (α = Rauheit²) | `D` | – |
| `static double smithVisibility(double nDotL, double nDotV, double roughness)` | Höhenkorrelierte Smith-GGX-Sichtbarkeit `V = G / (4 n·l n·v)`. | `nDotL`: Kosinus zum Licht<br>`nDotV`: Kosinus zum Betrachter<br>`roughness`: Rauheit | `V` | – |
| `static double fresnelSchlick(double vDotH, double f0)` | Schlick-Fresnel. | `vDotH`: Kosinus zwischen Betrachter und Halbvektor<br>`f0`: Reflexionsgrad bei senkrechtem Einfall | `F` | – |
| `static double specularBrdf(double[] n, double[] l, double[] v, double roughness, double f0)` | Skalarer Specular-Anteil `D·V·F` (ohne `n·l`) für den Kanal mit Basis-Reflexionsgrad `f0`. | `n`: Normale (normiert)<br>`l`: Lichtrichtung (normiert)<br>`v`: Blickrichtung (normiert)<br>`roughness`: Rauheit<br>`f0`: Basis-Reflexionsgrad | BRDF-Wert des Specular-Terms | – |
| `float[] shade(double[] n, double[] l, double[] v, float[] irradiance)` | Berechnet die HDR-Farbe eines Sprite-Pixels (CPU-Referenz zu `LIT_FUNCTIONS_GLSL`). | `n`: Normale (normiert)<br>`l`: Richtung zum Licht (normiert)<br>`v`: Richtung zum Betrachter (normiert)<br>`irradiance`: Lichtfarbe/Bestrahlungsstärke bei senkrechtem Einfall | linearer HDR-Wert `r,g,b` | – |

## `Live2dModelBridge`

```text
final class Live2dModelBridge
```

Parameter-Bridge für Live2D-Cubism-kompatible Modelle (#1562). Hält die Parameter eines Modells (z. B. `ParamAngleX`, `ParamEyeLOpen`) mit Wertebereich und Standardwert. Schreibzugriffe werden auf den Bereich geklemmt, sodass Slider und Skript-Ausdrücke dieselbe Gültigkeitsprüfung durchlaufen. Die Werte werden pro Frame über `snapshot()` an den Mesh-Deformer weitergereicht. Die `.vjava`-Anweisung `set param` ist in dieser Klasse noch nicht angebunden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Live2dModelBridge()` | Erzeugt eine leere Parameter-Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(Live2dModelBridge.Parameter parameter)` | Registriert einen Parameter mit seinem Standardwert. Ein bereits registrierter Name wird ersetzt. | `parameter`: Parameterdefinition | – | – |
| `double set(String id, double value)` | Setzt den Wert eines Parameters und klemmt ihn auf den Wertebereich. | `id`: Parametername<br>`value`: gewünschter Wert | der tatsächlich gesetzte, geklemmte Wert | `IllegalArgumentException`: wenn der Parameter unbekannt oder `value` nicht endlich ist |
| `double get(String id)` | Liefert den aktuellen Wert eines Parameters. | `id`: Parametername | aktueller Wert | `IllegalArgumentException`: wenn der Parameter unbekannt ist |
| `Map<String, Double> snapshot()` | Unveränderliche Momentaufnahme aller Parameterwerte in Registrierungsreihenfolge. | – | Parameternamen mit aktuellen Werten | – |

## `Live2dModelBridge.Parameter`

```text
static final record Live2dModelBridge.Parameter
```

Definition eines Modellparameters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Parametername, z. B. `ParamAngleX` |
| `min` | `double` | kleinster zulässiger Wert |
| `max` | `double` | größter zulässiger Wert |
| `defaultValue` | `double` | Wert nach dem Registrieren |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Parameter(String id, double min, double max, double defaultValue)` | Prüft die Konsistenz der Definition. | `id`<br>`min`<br>`max`<br>`defaultValue` | `IllegalArgumentException`: bei leerem Namen, nicht-endlichen Werten oder `min > max` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double min()` | – | – | – | – |
| `double max()` | – | – | – | – |
| `double defaultValue()` | – | – | – | – |

## `LocalFogVolume`

```text
final record LocalFogVolume
```

Lokales Bodennebel-Volumen als orientierte Box mit weichem Randabfall (`#1675`). Außerhalb der Box ist die Dichte exakt `0.0`; innerhalb steigt sie über die Breite `falloff` glatt auf `density`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec3` | Mittelpunkt |
| `halfExtents` | `Vec3` | halbe Kantenlängen im lokalen Raum |
| `yaw` | `double` | Drehung um die Y-Achse in Radiant |
| `falloff` | `double` | Breite des Randabfalls (`> 0`) |
| `density` | `double` | Extinktion `σt` im Kern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalFogVolume(Vec3 center, Vec3 halfExtents, double yaw, double falloff, double density)` | Prüft die Parameter. | `center`<br>`halfExtents`<br>`yaw`<br>`falloff`<br>`density` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double densityAt(Vec3 p)` | Lokale Dichte an einem Weltpunkt. | `p`: Punkt | Zusatz-Extinktion | – |
| `float[] worldToLocal()` | Welt-zu-Box-Matrix für den Shader. | – | 16 Floats, spaltenweise | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 center()` | – | – | – | – |
| `Vec3 halfExtents()` | – | – | – | – |
| `double yaw()` | – | – | – | – |
| `double falloff()` | – | – | – | – |
| `double density()` | – | – | – | – |

## `LodGroupSelector`

```text
final class LodGroupSelector
```

LODGroup-Auswahl nach Bildschirmhöhen-Anteil (`#1655`): unabhängig von Auflösung und Weltgröße. Stufe `i` gilt, solange `screenHeightRatio * qualityBias >= threshold[i]`; darunter wird nicht gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LodGroupSelector(double... thresholds)` | Erzeugt die Gruppe. | `thresholds`: streng fallende Schwellen (Anteil der Bildschirmhöhe) je LOD-Stufe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setQualityBias(double bias)` | Setzt den Qualitäts-Bias (`> 1` hält feine Stufen länger). | `bias`: Multiplikator `> 0` | – | – |
| `static double screenHeightRatio(double worldHeight, double distance, double fovDegrees)` | Anteil der Bildschirmhöhe, den ein Objekt einnimmt. | `worldHeight`: Objekthöhe in Welteinheiten<br>`distance`: Abstand zur Kamera<br>`fovDegrees`: vertikales Sichtfeld | `screenHeightRatio` | – |
| `int select(double screenHeightRatio)` | Wählt die Stufe. | `screenHeightRatio`: Anteil der Bildschirmhöhe | LOD-Index oder `-1`, wenn ausgeblendet | – |

## `LookAheadCamera2D`

```text
final class LookAheadCamera2D
```

Kamera mit Vorlauf in Laufrichtung, Richtungswechsel-Hysterese und Geschwindigkeitsglättung (`#1096`). Solange sich der Spieler um weniger als die Flip-Deadzone vom weitesten Punkt in Laufrichtung zurückbewegt, bleibt das Ziel unverändert. Erst darüber schwenkt der Vorlauf um. Die Kamera folgt dem Ziel kritisch gedämpft.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LookAheadCamera2D(double playerX, double lead, double deadzone, double smoothTime)` | Erzeugt eine Kamera mit Blick nach rechts. | `playerX`: Startposition des Spielers<br>`lead`: Vorlaufstrecke<br>`deadzone`: Flip-Deadzone<br>`smoothTime`: Glättungszeit in s (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double update(double playerX, double dt)` | Führt die Kamera nach. | `playerX`: Spielerposition<br>`dt`: Schrittweite in s | neue Kameraposition | – |
| `double targetX()` | Ungeglättetes Fokusziel. | – | Ziel X | – |
| `double x()` | Kameraposition. | – | X | – |
| `int facing()` | Aktuelle Blickrichtung. | – | `-1` oder `1` | – |

## `LruGlyphAtlas`

```text
final class LruGlyphAtlas
```

Dynamischer Glyphen-Atlas mit Guillotine-Packing und LRU-Eviction (#1560). Glyphen werden on-the-fly in freie Rechtecke einer Seite gepackt. Ist kein Platz mehr und das Seitenlimit erreicht, wird die am längsten nicht benutzte Seite geleert und wiederverwendet. Der Speicherbedarf bleibt damit fest durch `pageCount * pageSize²` Bytes begrenzt (ein Byte je Pixel, Einkanal-Glyphen). Reine CPU-Verwaltung; der Textur-Upload auf die GPU liegt beim Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PAGE_SIZE` | `int` | `1024` | Standard-Seitenkantenlänge in Pixeln. |
| `DEFAULT_BYTE_BUDGET` | `long` | `16777216` | Standard-Speicherbudget für alle Seiten (16 MB). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LruGlyphAtlas(int pageSize, long byteBudget)` | Erzeugt einen Atlas mit dem angegebenen Seitenformat und Speicherbudget. | `pageSize`: Kantenlänge einer Seite in Pixeln (mindestens 16)<br>`byteBudget`: maximaler Speicher für alle Seiten in Bytes (mindestens eine Seite) | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LruGlyphAtlas.Placement request(int codePoint, int width, int height)` | Liefert die Platzierung einer Glyphe und packt sie bei Bedarf neu. Wiederholte Anfragen aktualisieren die LRU-Reihenfolge. | `codePoint`: Unicode-Codepoint der Glyphe<br>`width`: Breite der Glyphe in Pixeln (größer 0)<br>`height`: Höhe der Glyphe in Pixeln (größer 0) | Platzierung der Glyphe | `IllegalArgumentException`: wenn die Glyphe größer als eine Seite oder nicht positiv ist |
| `boolean contains(int codePoint)` | Prüft, ob eine Glyphe aktuell im Atlas liegt. | `codePoint`: Unicode-Codepoint | `true`, wenn die Glyphe platziert ist | – |
| `int residentGlyphs()` | Anzahl aktuell platzierter Glyphen. | – | Glyphenanzahl | – |
| `long allocatedBytes()` | Speicher aller bisher angelegten Seiten in Bytes; nie größer als das Budget. | – | belegter Atlas-Speicher in Bytes | – |

## `LruGlyphAtlas.Placement`

```text
static final record LruGlyphAtlas.Placement
```

Platzierung einer Glyphe in einer Seite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `page` | `int` | Index der Seite |
| `x` | `int` | linke Kante in der Seite |
| `y` | `int` | obere Kante in der Seite |
| `width` | `int` | Breite der Glyphe |
| `height` | `int` | Höhe der Glyphe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(int page, int x, int y, int width, int height)` | – | `page`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int page()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `LutZoneGrading`

```text
final class LutZoneGrading
```

Color-Grading mit 32³-LUTs und Live-Blending zwischen Kamera-Zonen (`#1710`). Trilineare Interpolation auf dem Residuum `LUT(g) − g`; eine Identitäts-LUT ändert dadurch keinen Wert, bei jedem Mischfaktor. `update` wählt die Zonen-LUT zur Kameraposition und blendet zeitlich über; wechselt die Zone mitten in einer Blende zu einer dritten LUT, beginnt die neue Blende bei der bisherigen Zielfarbe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LUT_SIZE` | `int` | `32` | Verlangte Gittergröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LutZoneGrading(List<LutZoneGrading.Zone> zones, CubeLut3DPass.Lut outside, float fadeSeconds)` | Erzeugt die Steuerung. | `zones`: Zonen, erste passende gewinnt<br>`outside`: LUT außerhalb aller Zonen<br>`fadeSeconds`: Blenddauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(float cameraX, float cameraZ, float dt)` | Aktualisiert Zone und Blendfaktor. | `cameraX`: Kamera X<br>`cameraZ`: Kamera Z<br>`dt`: Zeitschritt in Sekunden | – | – |
| `CubeLut3DPass.Lut from()` | Ausgangs-LUT der Blende. | – | LUT | – |
| `CubeLut3DPass.Lut to()` | Ziel-LUT der Blende. | – | LUT | – |
| `float blend()` | Blendfaktor von `from()` nach `to()`. | – | `0..1` | – |

## `LutZoneGrading.GlPass`

```text
static final class LutZoneGrading.GlPass implements AutoCloseable
```

GPU-Post-Pass; verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Kompiliert den Shader (verlangt einen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int source, int width, int height, int targetFbo, LutZoneGrading state)` | Graduiert die Quelle mit dem aktuellen Blendzustand. | `source`: Quelltextur<br>`width`: Breite<br>`height`: Höhe<br>`targetFbo`: Ziel<br>`state`: Zonen-Zustand | – | – |
| `void close()` | – | – | – | – |

## `LutZoneGrading.Zone`

```text
static final record LutZoneGrading.Zone
```

Kamera-Zone (Rechteck in der XZ-Ebene).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `float` | links |
| `minZ` | `float` | vorn |
| `maxX` | `float` | rechts |
| `maxZ` | `float` | hinten |
| `lut` | `CubeLut3DPass.Lut` | LUT der Zone |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zone(float minX, float minZ, float maxX, float maxZ, CubeLut3DPass.Lut lut)` | – | `minX`<br>`minZ`<br>`maxX`<br>`maxZ`<br>`lut` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minX()` | – | – | – | – |
| `float minZ()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxZ()` | – | – | – | – |
| `CubeLut3DPass.Lut lut()` | – | – | – | – |

## `Material3D`

```text
final class Material3D
```

3D surface material descriptor supporting Cook-Torrance Metallic-Roughness PBR shading, Anime/Toon Cel-shading with stepped light bands, Fresnel transparent water surfaces, alpha-discard cutouts, HDR emissive glow (`> 1.0f`), and shared `TextureManager` lookup keys.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material3D(String name, Material3D.ShaderStyle style, float[] albedoRgba, float metallic, float roughness, float emissiveFactor, int toonBands, float alphaCutoff, boolean transparent, String albedoTexturePath, String normalTexturePath)` | Constructs an immutable `Material3D`. | `name`: material name<br>`style`: shading model<br>`albedoRgba`: 4-element RGBA color<br>`metallic`: metallic factor `[0, 1]`<br>`roughness`: roughness factor `[0, 1]` (`0`=mirror smooth, `1`=diffuse)<br>`emissiveFactor`: emissive glow strength (`> 1.0f` triggers bloom)<br>`toonBands`: quantized cel light step count (`2..3`)<br>`alphaCutoff`: cutout discard threshold `[0, 1]`<br>`transparent`: whether this material requires back-to-front alpha sorting<br>`albedoTexturePath`: shared asset path resolved via `TextureManager`<br>`normalTexturePath`: optional normal map asset path | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Material3D defaultPbr(String name, String hexColor)` | Creates a default matte PBR material with a hex color tint. | `name`: material name<br>`hexColor`: hex albedo tint | default PBR material | – |
| `Material3D withOverrides(String overrideHexColor, float newRoughness, float newMetallic)` | Produces a variant copy overriding albedo tint and/or roughness without duplicating mesh geometry. | `overrideHexColor`: optional hex tint override (nullable)<br>`newRoughness`: optional new roughness (negative retains existing)<br>`newMetallic`: optional new metallic (negative retains existing) | derived `Material3D` | – |
| `static float evaluateCookTorranceGgxNdf(float nDotH, float roughness)` | Evaluates Cook-Torrance specular GGX lobe intensity at perfect half-vector alignment (`N.H`), verifying sharp pinpoint specular highlights at roughness `0.0` vs broad diffuse response at `1.0`. | `nDotH`: half-vector cosine in `[0, 1]`<br>`roughness`: surface roughness in `[0, 1]` | specular NDF response (`>= 0`) | – |
| `static float evaluateToonQuantization(float nDotL, int bands)` | Evaluates quantized anime cel-shading intensity in discrete steps across `[2, 3]` bands. | `nDotL`: diffuse cosine in `[0, 1]`<br>`bands`: step count (`2` or `3`) | quantized cel intensity in `[0.15, 1.0]` | – |
| `static float evaluateFresnelSchlick(float vDotN, float f0)` | Evaluates Schlick Fresnel reflectance factor at viewing angle cosine `vDotN`, driving shimmering water surface reflection weight. | `vDotN`: view cosine `[0, 1]`<br>`f0`: base normal-incidence reflectance (e.g. `0.02f` for water) | Fresnel reflectance weight in `[f0, 1]` | – |
| `Texture resolveSharedAlbedoTexture(TextureManager textureManager)` | Resolves any shared albedo texture via `TextureManager` so 2D sprites and 3D materials deduplicate to the exact same OpenGL texture ID. | `textureManager`: texture cache manager | resolved `Texture`, or `null` when no texture path is configured | – |
| `String getName()` | Returns material name. | – | name | – |
| `Material3D.ShaderStyle getStyle()` | Returns shading style. | – | `ShaderStyle` | – |
| `float[] getAlbedoRgba()` | Returns defensive RGBA copy. | – | 4-element RGBA | – |
| `float getMetallic()` | Returns metallic factor. | – | metallic | – |
| `float getRoughness()` | Returns roughness factor. | – | roughness | – |
| `float getEmissiveFactor()` | Returns emissive multiplier (`> 1` triggers bloom). | – | emissive factor | – |
| `int getToonBands()` | Returns cel-shader step band count. | – | toon bands | – |
| `float getAlphaCutoff()` | Returns alpha cutout discard threshold. | – | alpha cutoff | – |
| `boolean isTransparent()` | Returns whether back-to-front alpha sorting is required. | – | `true` if transparent | – |
| `String getAlbedoTexturePath()` | Returns albedo texture asset path. | – | path or `null` | – |
| `String getNormalTexturePath()` | Returns normal map asset path. | – | path or `null` | – |

## `Material3D.ShaderStyle`

```text
static final enum Material3D.ShaderStyle
```

Rendering shading model for 3D materials.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PBR` | Cook-Torrance metallic-roughness PBR shader. |
| `TOON` | Quantized anime cel-shader paired with inverted-hull outline pass. |
| `WATER` | Fresnel-reflective animated translucent water surface. |
| `CUTOUT` | Alpha-tested foliage / lattice cutout material (`discard` when `a < alphaCutoff`). |
| `DECAL` | Projected surface decal (footprints, runes) with polygon offset. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Material3D.ShaderStyle[] values()` | – | – | – | – |
| `static Material3D.ShaderStyle valueOf(String name)` | – | `name` | – | – |

## `MaterialInstance`

```text
final class MaterialInstance
```

Material-Instanz-System mit Parameter-Overrides (`#4638`): trennt das Material-Template (Shader-Graph) von Instanzen mit überschriebenen Skalaren, Farben und Texturen, die in einem bindless Material-SSBO landen. Ein `Template` beschreibt den Shader (`ShaderGraphCompiler.Result`) und die Parameter mit Standardwerten. Der `Store` registriert ein Template einmal (= genau eine Pipeline, gleich viele Instanzen) und hält den CPU-Spiegel des Material-SSBO. Jede neue Instanz zeigt zunächst auf den gemeinsamen Standard-Datensatz des Templates (kein eigener SSBO-Platz, kein Upload). Der erste Override legt einen eigenen Datensatz an (Copy-on-Write); `Store#flush()` lädt genau einen Upload pro geänderter Instanz hoch, unabhängig davon, wie viele Parameter sich geändert haben. Die Shader lesen die Parameter über den Datensatz-Index (bindless: ein Index statt Descriptor-Sets). Layout eines Datensatzes (std430-artig): `float`/Textur-Index 4 Byte, `vec2` 8 Byte ausgerichtet, `vec3`/`vec4`/Farbe 16 Byte ausgerichtet; Datensatzgröße auf 16 Byte aufgerundet. Der Upload geht über `Sink` (echter Puffer-Upload, im Test ein Zähler).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialInstance.Template template()` | Template der Instanz. | – | Template | – |
| `int recordIndex()` | Index des Datensatzes im Material-SSBO (Slot, nicht Byte-Offset). | – | Slot-Index | – |
| `int pipelineId()` | Pipeline-Id des Templates. | – | Pipeline-Id | – |
| `MaterialInstance set(String param, float... values)` | Überschreibt einen Skalar-, Vektor- oder Farbparameter. | `param`: Parametername<br>`values`: Werte (`kind.components()` Stück) | diese Instanz | – |
| `MaterialInstance setTexture(String param, int bindlessIndex)` | Überschreibt einen Textur-Parameter mit einem Bindless-Index. | `param`: Parametername<br>`bindlessIndex`: Index im Bindless-Heap | diese Instanz | – |

## `MaterialInstance.Param`

```text
static final record MaterialInstance.Param
```

Parameter eines Templates.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `kind` | `MaterialInstance.ParamKind` | Art |
| `defaults` | `float[]` | Standardwerte (`kind.components()` Werte; bei `TEXTURE` der Standard-Texturindex) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Param(String name, MaterialInstance.ParamKind kind, float[] defaults)` | Prüft und kopiert die Standardwerte. | `name`: Name<br>`kind`: Art<br>`defaults`: Standardwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `MaterialInstance.ParamKind kind()` | – | – | – | – |
| `float[] defaults()` | – | – | – | – |

## `MaterialInstance.ParamKind`

```text
static final enum MaterialInstance.ParamKind
```

Art eines Parameters.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | Skalar. |
| `VEC2` | `vec2`. |
| `VEC3` | `vec3`. |
| `VEC4` | `vec4`. |
| `COLOR` | RGBA-Farbe (wie `vec4`). |
| `TEXTURE` | Bindless-Texturindex (`uint`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialInstance.ParamKind[] values()` | – | – | – | – |
| `static MaterialInstance.ParamKind valueOf(String name)` | – | `name` | – | – |
| `int components()` | Anzahl der Komponenten. | – | 1..4 | – |

## `MaterialInstance.Sink`

```text
static interface MaterialInstance.Sink
```

Ziel der SSBO-Uploads (`glBufferSubData`/`vkCmdCopyBuffer`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(long byteOffset, ByteBuffer data)` | Lädt Bytes in den Material-SSBO. | `byteOffset`: Ziel-Offset im SSBO<br>`data`: Daten (`remaining()` Bytes) | – | – |

## `MaterialInstance.Store`

```text
static final class MaterialInstance.Store
```

Material-SSBO: CPU-Spiegel, Slot-Verwaltung, Pipeline-Registrierung und Upload-Zähler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Store(int maxSlots, int stride, MaterialInstance.Sink sink)` | Erzeugt den Store. | `maxSlots`: Zahl der Datensätze im Material-SSBO<br>`stride`: Größe eines Datensatzes in Bytes (Vielfaches von 16, mindestens jede Template-Größe)<br>`sink`: Ziel der Uploads | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int register(MaterialInstance.Template template)` | Registriert ein Template: legt seine Pipeline (je verschiedenem Shader genau eine) und den Standard-Datensatz an. | `template`: Template | Pipeline-Id | `IllegalArgumentException`: wenn der Datensatz des Templates größer als der Stride ist |
| `MaterialInstance instantiate(MaterialInstance.Template template)` | Erzeugt eine Instanz, die zunächst den Standard-Datensatz des Templates teilt. | `template`: registriertes Template | Instanz | `IllegalStateException`: wenn das Template nicht registriert ist |
| `int flush()` | Lädt die Standard-Datensätze neu registrierter Templates (je Template ein Upload) und je geänderter Instanz genau einen Datensatz hoch. | – | Zahl der Uploads dieses Aufrufs | – |
| `int pipelineCount()` | Anzahl der erzeugten Pipelines (eine je verschiedenem Template-Shader). | – | Pipeline-Zahl | – |
| `long uploadCount()` | Gesamtzahl der SSBO-Uploads seit Erzeugung. | – | Uploads | – |
| `long uploadedBytes()` | Gesamtzahl der hochgeladenen Bytes. | – | Bytes | – |
| `ByteBuffer record(MaterialInstance instance)` | Liest den CPU-Spiegel des Datensatzes einer Instanz. | `instance`: Instanz | Kopie des Datensatzes (`stride` Bytes) | – |

## `MaterialInstance.Template`

```text
static final class MaterialInstance.Template
```

Material-Template: Shader-Graph, Parameter und Datensatz-Layout.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Template(String name, ShaderGraphCompiler.Result shader, List<MaterialInstance.Param> params)` | Erzeugt ein Template. | `name`: Name<br>`shader`: kompilierter Shader-Graph<br>`params`: Parameter (eindeutige Namen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Templates. | – | Name | – |
| `ShaderGraphCompiler.Result shader()` | Shader des Templates. | – | kompilierter Shader-Graph | – |
| `int recordSize()` | Datensatzgröße im SSBO. | – | Bytes (Vielfaches von 16) | – |
| `int offsetOf(String param)` | Byte-Offset eines Parameters im Datensatz. | `param`: Parametername | Offset | `IllegalArgumentException`: bei unbekanntem Parameter |

## `MeasureTape3D`

```text
final class MeasureTape3D
```

Messband und Winkelmesser für den 3D-Szenen-Viewport (Kapitel 4, `#1779`). Misst metrische Abstände, Höhen und Neigungswinkel zwischen Raycast-Treffern auf orientierte Quader. Quader besitzen orthonormale Achsen und positive Halbkantenlängen, damit sind Rotation und Skalierung abgedeckt. Alle Rechnungen laufen in doppelter Genauigkeit; die Einheit ist Meter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXACT_TOLERANCE_METERS` | `double` | `0.001` | Toleranz in Metern, mit der gemessene Abstände zwischen Raycast-Treffern exakt sein müssen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<MeasureTape3D.Hit> raycast(MeasureTape3D.Ray ray, MeasureTape3D.Box box)` | Schneidet einen Strahl mit einem orientierten Quader (Slab-Test im lokalen Quadersystem). Nur Treffer vor dem Strahlursprung zählen. Liegt der Ursprung im Quader oder verfehlt der Strahl ihn, ist das Ergebnis leer. | `ray`: Strahl<br>`box`: Quader | der vorderste Treffer, falls vorhanden | – |
| `static Optional<MeasureTape3D.Hit> nearestHit(MeasureTape3D.Ray ray, List<MeasureTape3D.Box> boxes)` | Liefert den vordersten Treffer über mehrere Quader. | `ray`: Strahl<br>`boxes`: Messziele | der nächste Treffer, falls vorhanden | – |
| `static double distance(Vec3 a, Vec3 b)` | Euklidischer Abstand zweier Punkte in Metern. | `a`: erster Punkt<br>`b`: zweiter Punkt | Abstand | – |
| `static double height(Vec3 from, Vec3 to)` | Höhenunterschied entlang der Welt-Y-Achse, etwa für Türhöhen. | `from`: unterer Punkt<br>`to`: oberer Punkt | absoluter Höhenunterschied in Metern | – |
| `static double angleDegrees(Vec3 a, Vec3 vertex, Vec3 c)` | Winkel am Scheitelpunkt zwischen den Strecken zu `a` und `c`. | `a`: erster Endpunkt<br>`vertex`: Scheitelpunkt<br>`c`: zweiter Endpunkt | Winkel in Grad im Bereich 0 bis 180 | – |
| `static double inclinationDegrees(Vec3 from, Vec3 to)` | Neigungswinkel einer Strecke gegen die horizontale Ebene (XZ). | `from`: Startpunkt<br>`to`: Endpunkt | Neigung in Grad im Bereich 0 bis 90 | – |

## `MeasureTape3D.Box`

```text
static final record MeasureTape3D.Box
```

Orientierter Quader als Messziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec3` | Mittelpunkt in Weltkoordinaten |
| `axisX` | `Vec3` | normierte lokale X-Achse |
| `axisY` | `Vec3` | normierte lokale Y-Achse |
| `axisZ` | `Vec3` | normierte lokale Z-Achse |
| `halfExtents` | `Vec3` | positive Halbkantenlängen entlang der drei Achsen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, Vec3 halfExtents)` | Prüft Achsen und Halbkanten. | `center`<br>`axisX`<br>`axisY`<br>`axisZ`<br>`halfExtents` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Achsen nicht orthonormal oder die Halbkanten nicht positiv sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeasureTape3D.Box axisAligned(Vec3 center, Vec3 halfExtents)` | Achsenparalleler Quader. | `center`: Mittelpunkt<br>`halfExtents`: Halbkanten | der Quader | – |
| `static MeasureTape3D.Box yawRotated(Vec3 center, double yawRadians, Vec3 halfExtents)` | Quader, um die Welt-Y-Achse gedreht. | `center`: Mittelpunkt<br>`yawRadians`: Drehung um die Y-Achse in Radiant<br>`halfExtents`: Halbkanten in lokalen Koordinaten | der Quader | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 center()` | – | – | – | – |
| `Vec3 axisX()` | – | – | – | – |
| `Vec3 axisY()` | – | – | – | – |
| `Vec3 axisZ()` | – | – | – | – |
| `Vec3 halfExtents()` | – | – | – | – |

## `MeasureTape3D.Hit`

```text
static final record MeasureTape3D.Hit
```

Raycast-Treffer auf einem Quader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `box` | `MeasureTape3D.Box` | getroffener Quader |
| `distance` | `double` | Abstand entlang des Strahls ab dessen Ursprung in Metern |
| `point` | `Vec3` | Trefferpunkt in Weltkoordinaten |
| `normal` | `Vec3` | Flächennormale am Treffer, zeigt vom Quader weg |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(MeasureTape3D.Box box, double distance, Vec3 point, Vec3 normal)` | – | `box`<br>`distance`<br>`point`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MeasureTape3D.Box box()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `Vec3 point()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |

## `MeasureTape3D.Ray`

```text
static final record MeasureTape3D.Ray
```

Strahl für den Viewport-Raycast. Die Richtung wird beim Erzeugen normiert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `origin` | `Vec3` | Startpunkt in Weltkoordinaten |
| `direction` | `Vec3` | Richtung, darf nicht null-lang sein |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ray(Vec3 origin, Vec3 direction)` | Normiert die Richtung. | `origin`<br>`direction` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Richtung die Länge null hat |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 origin()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |

## `Mesh3D`

```text
final class Mesh3D
```

3D geometry mesh container supporting procedural primitives (plane, cube, sphere, cylinder), Wavefront `.obj`/`.mtl` and binary glTF 2.0 (`.glb`) loading, multi-material `SubMesh` groups, automatic AABB/bounding-sphere computation, MikkTSpace-style orthogonal tangent generation, smooth average normals for gap-free toon outlines, and frame-budgeted async upload.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh3D(String name, float[] positions, float[] normals, float[] uvs, int[] indices, List<Mesh3D.SubMesh> subMeshes, Map<String, Material3D> parsedMaterials)` | Constructs a validated `Mesh3D` with automatic tangent, smooth-normal, and bounding computation. | `name`: mesh identifier<br>`positions`: vertex XYZ triplets (`vertexCount * 3`)<br>`normals`: vertex normal XYZ triplets (nullable; defaults to +Y)<br>`uvs`: vertex UV pairs (`vertexCount * 2`, nullable)<br>`indices`: triangle index list (divisible by 3)<br>`subMeshes`: optional multi-material submesh groups<br>`parsedMaterials`: optional material map loaded from `.mtl` or `.glb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Mesh3D createPlane(float width, float depth)` | Generates a unit XZ plane mesh with exact normalized normals and tangents. | `width`: width along X<br>`depth`: depth along Z | plane `Mesh3D` | – |
| `static Mesh3D createCube(float size)` | Generates a unit box/cube mesh centered at the origin with outward face normals and UVs. | `size`: edge length (`> 0`) | cube `Mesh3D` | – |
| `static Mesh3D createSphere(float radius, int rings, int sectors)` | Generates a UV-mapped sphere primitive centered at origin. | `radius`: sphere radius (`> 0`)<br>`rings`: latitude rings (`>= 4`)<br>`sectors`: longitude sectors (`>= 6`) | sphere `Mesh3D` | – |
| `static Mesh3D createCylinder(float radius, float height, int segments)` | Generates a vertical cylinder primitive centered at origin with unit-length side normals. | `radius`: cylinder radius (`> 0`)<br>`height`: cylinder height (`> 0`)<br>`segments`: radial segments (`>= 6`) | cylinder `Mesh3D` | – |
| `static Mesh3D parseObj(String objSource, String mtlSource, String meshName)` | Parses a Wavefront `.obj` string with optional `.mtl` material definitions cleanly headlessly. | `objSource`: contents of the `.obj` file<br>`mtlSource`: optional contents of sibling `.mtl` file (nullable)<br>`meshName`: diagnostic mesh name | parsed `Mesh3D` with multi-material submeshes | – |
| `static Mesh3D loadObj(Path objPath)` | Loads a Wavefront `.obj` file from disk and automatically loads any referenced sibling `mtllib`. | `objPath`: path to `.obj` file | loaded `Mesh3D` | `IOException`: if file reading fails |
| `static Mesh3D parseGlb(byte[] glbBytes, String meshName)` | Parses a binary glTF 2.0 (`.glb`) container byte array extracting its header, JSON chunk, and binary vertex position/normal/UV/index slices without heavy external dependencies. | `glbBytes`: raw binary glTF 2.0 bytes<br>`meshName`: diagnostic mesh name | parsed `Mesh3D` | – |
| `static Mesh3D loadGlb(Path glbPath)` | Reads and parses a `.glb` file from disk. | `glbPath`: path to binary `.glb` file | loaded `Mesh3D` | `IOException`: if reading fails |
| `static float[] computeTangents(float[] pos, float[] norm, float[] uv, int[] indices)` | Computes MikkTSpace-style orthogonal vertex tangents `(tx, ty, tz, sign)` per vertex. | `pos`: position XYZ array<br>`norm`: normal XYZ array<br>`uv`: UV array<br>`indices`: triangle index list | 4-component tangent array per vertex | – |
| `static float[] computeSmoothNormals(float[] pos, float[] norm)` | Averages coincident-position normals across split hard edges so inverted-hull Toon outlines never tear apart at sharp cube corners. | `pos`: vertex positions<br>`norm`: vertex normals | smoothed average normals per vertex | – |
| `String getName()` | Returns mesh identifier. | – | mesh name | – |
| `int getVertexCount()` | Returns total vertex count. | – | vertex count | – |
| `int getTriangleCount()` | Returns triangle count. | – | triangle count | – |
| `float[] getPositions()` | Returns a copy of XYZ positions. | – | vertex positions | – |
| `float[] getNormals()` | Returns a copy of XYZ normals. | – | vertex normals | – |
| `float[] getUvs()` | Returns a copy of UV coordinates. | – | vertex UVs | – |
| `float[] getTangents()` | Returns a copy of orthogonal XYZW tangents. | – | vertex tangents | – |
| `float[] getSmoothNormals()` | Returns a copy of smooth averaged outline normals. | – | smooth outline normals | – |
| `int[] getIndices()` | Returns a copy of triangle indices. | – | triangle indices | – |
| `List<Mesh3D.SubMesh> getSubMeshes()` | Returns multi-material submesh ranges. | – | unmodifiable list of `SubMesh` | – |
| `Map<String, Material3D> getParsedMaterials()` | Returns parsed materials embedded or referenced alongside the mesh. | – | material map | – |
| `Mesh3D.BoundingBox3D getBoundingBox()` | Returns axis-aligned bounding box. | – | `BoundingBox3D` | – |
| `Mesh3D.BoundingSphere3D getBoundingSphere()` | Returns enclosing bounding sphere. | – | `BoundingSphere3D` | – |

## `Mesh3D.BoundingBox3D`

```text
static final record Mesh3D.BoundingBox3D
```

Immutable axis-aligned 3D bounding box.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `float` | minimum X |
| `minY` | `float` | minimum Y |
| `minZ` | `float` | minimum Z |
| `maxX` | `float` | maximum X |
| `maxY` | `float` | maximum Y |
| `maxZ` | `float` | maximum Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoundingBox3D(float minX, float minY, float minZ, float maxX, float maxY, float maxZ)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean intersects(Mesh3D.BoundingBox3D o)` | Tests intersection between this AABB and another AABB. | `o`: other bounding box | `true` if overlapping on all 3 axes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minX()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float minZ()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxY()` | – | – | – | – |
| `float maxZ()` | – | – | – | – |

## `Mesh3D.BoundingSphere3D`

```text
static final record Mesh3D.BoundingSphere3D
```

Immutable 3D bounding sphere centered around the mesh bounds.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `centerX` | `float` | center X |
| `centerY` | `float` | center Y |
| `centerZ` | `float` | center Z |
| `radius` | `float` | enclosing radius (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoundingSphere3D(float centerX, float centerY, float centerZ, float radius)` | – | `centerX`<br>`centerY`<br>`centerZ`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float centerX()` | – | – | – | – |
| `float centerY()` | – | – | – | – |
| `float centerZ()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `Mesh3D.MeshUploadQueue`

```text
static final class Mesh3D.MeshUploadQueue
```

Frame-budgeted incremental mesh upload scheduler capping GPU upload work per frame (default `2.0 ms`) to avoid frame hitches when streaming 3D sectors.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshUploadQueue()` | Creates a queue with default `2.0 ms` per-frame budget. | – | – |
| `MeshUploadQueue(double maxFrameBudgetMs)` | Creates a queue with an explicit per-frame upload time budget. | `maxFrameBudgetMs`: time budget in milliseconds (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(Mesh3D mesh)` | Enqueues a mesh for budgeted upload preparation. | `mesh`: 3D mesh to prepare | – | – |
| `int processFrameBudget()` | Processes pending uploads until empty or the per-frame budget expires. | – | number of meshes processed in this frame slice | – |
| `int getPendingCount()` | Returns remaining queued meshes. | – | queued count | – |
| `int getUploadedCount()` | Returns total processed meshes so far. | – | uploaded count | – |
| `double getMaxFrameBudgetMs()` | Returns configured per-frame upload budget in ms. | – | budget ms | – |

## `Mesh3D.SubMesh`

```text
static final record Mesh3D.SubMesh
```

Sub-range of triangle indices bound to a named material slot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `materialName` | `String` | assigned material name |
| `firstIndex` | `int` | starting element offset in `getIndices()` |
| `indexCount` | `int` | number of triangle indices in this submesh |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubMesh(String materialName, int firstIndex, int indexCount)` | – | `materialName`<br>`firstIndex`<br>`indexCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String materialName()` | – | – | – | – |
| `int firstIndex()` | – | – | – | – |
| `int indexCount()` | – | – | – | – |

## `MeshIndirectDrawer`

```text
final class MeshIndirectDrawer
```

Zeichnet viele Meshes eines Material-Archetyps aus gemeinsamen Puffern: mit `glMultiDrawElementsIndirect`, sonst als CPU-Schleife mit `glDrawElementsBaseVertex` (`#1672`). VAO samt Indexpuffer und Programm bindet der Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMMAND_INTS` | `int` | `5` | Ints je `DrawElementsIndirectCommand`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshIndirectDrawer()` | Prüft die Fähigkeit des aktuellen Kontexts einmalig. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean usesIndirect()` | Gibt an, ob der Indirect-Pfad genutzt wird. | – | `true` mit Multi-Draw-Indirect | – |
| `static int[] commands(List<MeshIndirectDrawer.Draw> draws)` | Baut die Indirect-Commands (`count, instanceCount, firstIndex, baseVertex, baseInstance`). | `draws`: Meshes | Command-Daten | – |
| `int draw(List<MeshIndirectDrawer.Draw> draws)` | Zeichnet die Meshes (32-Bit-Indizes, Dreiecke). | `draws`: Meshes | abgesetzte Draw-Aufrufe | – |

## `MeshIndirectDrawer.Draw`

```text
static final record MeshIndirectDrawer.Draw
```

Ein sichtbares Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `indexCount` | `int` | Indexzahl |
| `firstIndex` | `int` | erster Index |
| `baseVertex` | `int` | Vertex-Offset |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draw(int indexCount, int firstIndex, int baseVertex)` | – | `indexCount`<br>`firstIndex`<br>`baseVertex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int indexCount()` | – | – | – | – |
| `int firstIndex()` | – | – | – | – |
| `int baseVertex()` | – | – | – | – |

## `MeshletMesh`

```text
final class MeshletMesh
```

Zerlegt ein Mesh beim Import in Meshlets mit höchstens 64 Vertices samt Bounding-Sphere und Normalenkegel, damit abgewandte Gruppen vor dem Draw-Call entfallen (`#1734`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_VERTICES` | `int` | `64` | Höchstzahl verschiedener Vertices je Meshlet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeshletMesh build(Mesh3D mesh)` | Zerlegt ein Mesh (Dreiecke gegen den Uhrzeigersinn = Vorderseite). | `mesh`: Quelle | Meshlets | – |
| `int[] indices()` | `{@return Dreiecksindizes, nach Meshlets gruppiert}` | – | – | – |
| `List<MeshletMesh.Meshlet> meshlets()` | `{@return Meshlets}` | – | – | – |
| `List<MeshletMesh.Meshlet> visible(Vec3 eye)` | Wählt die sichtbaren Meshlets für einen Augpunkt im Objektraum. | `eye`: Kameraposition | nicht abgewandte Meshlets (Bereiche für `glMultiDrawElements`) | – |

## `MeshletMesh.Meshlet`

```text
static final record MeshletMesh.Meshlet
```

Ein Meshlet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstIndex` | `int` | erster Index in `indices()` |
| `indexCount` | `int` | Zahl der Indizes |
| `vertexCount` | `int` | verschiedene Vertices |
| `center` | `Vec3` | Mittelpunkt der Kugel |
| `radius` | `double` | Radius der Kugel |
| `axis` | `Vec3` | Kegelachse |
| `halfAngle` | `double` | halber Öffnungswinkel der Normalen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Meshlet(int firstIndex, int indexCount, int vertexCount, Vec3 center, double radius, Vec3 axis, double halfAngle)` | – | `firstIndex`<br>`indexCount`<br>`vertexCount`<br>`center`<br>`radius`<br>`axis`<br>`halfAngle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isBackfacing(Vec3 eye)` | Konservativer Test: true nur, wenn alle Dreiecke vom Augpunkt abgewandt sind. | `eye`: Kameraposition | ob das Meshlet entfallen darf | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int firstIndex()` | – | – | – | – |
| `int indexCount()` | – | – | – | – |
| `int vertexCount()` | – | – | – | – |
| `Vec3 center()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `Vec3 axis()` | – | – | – | – |
| `double halfAngle()` | – | – | – | – |

## `MeshSlicer`

```text
final class MeshSlicer
```

Schneidet geschlossene 3D-Dreiecksmeshes an Ebenen und schließt die Schnittflächen mit UV-Deckeln (`#1723`); Voronoi-Zerlegung entsteht durch wiederholtes Schneiden an Mittelsenkrechten-Ebenen. Eckpunkte werden positionsgleich verschweißt, Schnittpunkte je Kante nur einmal erzeugt. Konvexe und einfach konkave Querschnitte (auch mehrere getrennte Schleifen) sind abgedeckt; Querschnitte mit Löchern (Schleife in Schleife) werden mit `UnsupportedOperationException` abgelehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeshSlicer.Piece weld(float[] positions, int[] indices, float[] uvs)` | Baut ein verschweißtes Ausgangsmesh. | `positions`: Positionen `x,y,z`<br>`indices`: Dreiecks-Indizes<br>`uvs`: `u,v` je Position oder `null` | verschweißtes Mesh | – |
| `static MeshSlicer.Cut slice(MeshSlicer.Piece mesh, double nx, double ny, double nz, double d)` | Schneidet ein geschlossenes Mesh an der Ebene `n·x = d`. | `mesh`: Ausgangsmesh<br>`nx`: Normale X<br>`ny`: Normale Y<br>`nz`: Normale Z<br>`d`: Ebenenabstand | beide Teile | – |
| `static List<MeshSlicer.Piece> shatter(MeshSlicer.Piece mesh, List<double[]> sites)` | Voronoi-Zerlegung: je Keim die Zelle aus dem Mesh herausschneiden. | `mesh`: geschlossenes Mesh<br>`sites`: Keime `{x,y,z}` | nichtleere Scherben | – |

## `MeshSlicer.Cut`

```text
static final record MeshSlicer.Cut
```

Ergebnis eines Schnitts; eine leere Seite ist `null`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positive` | `MeshSlicer.Piece` | Teil auf der Normalenseite |
| `negative` | `MeshSlicer.Piece` | Teil auf der Gegenseite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cut(MeshSlicer.Piece positive, MeshSlicer.Piece negative)` | – | `positive`<br>`negative` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MeshSlicer.Piece positive()` | – | – | – | – |
| `MeshSlicer.Piece negative()` | – | – | – | – |

## `MeshSlicer.Piece`

```text
static final record MeshSlicer.Piece
```

Mesh mit UVs je Dreiecks-Ecke.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `double[]` | verschweißte Positionen `x,y,z` |
| `indices` | `int[]` | Dreiecks-Indizes (außen gegen den Uhrzeigersinn) |
| `cornerUvs` | `double[]` | `u,v` je Index, gleiche Reihenfolge wie `indices` |
| `capFirstTriangle` | `int` | erstes Deckel-Dreieck des letzten Schnitts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Piece(double[] positions, int[] indices, double[] cornerUvs, int capFirstTriangle)` | – | `positions`<br>`indices`<br>`cornerUvs`<br>`capFirstTriangle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Anzahl Dreiecke. | – | Anzahl | – |
| `boolean isWatertight()` | Prüft, ob jede gerichtete Kante genau eine Gegenkante hat (geschlossene, orientierte Mannigfaltigkeit). | – | `true`, wenn wasserdicht | – |
| `double volume()` | Eingeschlossenes Volumen (Divergenzsatz). | – | Volumen, positiv bei Außenorientierung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `double[] cornerUvs()` | – | – | – | – |
| `int capFirstTriangle()` | – | – | – | – |

## `MipmapGenerator`

```text
final class MipmapGenerator
```

Gammakorrekte Mipmap-Erzeugung beim Import (`#5649`). Gefiltert wird im linearen Farbraum (sRGB-Dekodierung vor, -Kodierung nach dem Filtern) mit einem separierbaren Kaiser-gefensterten Sinc. Die Farbe wird mit Alpha gewichtet, damit transparente Texel nicht abfärben. Je Stufe wird Alpha so skaliert, dass der Anteil der Texel mit `alpha >= 128` dem der Stufe 0 entspricht (Alpha-Coverage-Erhalt). Ein- und Ausgabe sind nicht vormultipliziertes RGBA8. Alle Methoden sind zustandslos und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALPHA_CUTOFF` | `int` | `128` | Alpha-Schwelle (8 Bit), ab der ein Texel als bedeckt zählt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MipmapGenerator.Level> generate(int width, int height, byte[] rgba, boolean preserveCoverage)` | Erzeugt die vollständige Mip-Kette bis 1×1. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: `width * height * 4` Bytes, nicht vormultipliziert<br>`preserveCoverage`: `true`, um die Alpha-Coverage der Stufe 0 zu erhalten | Stufen ab Stufe 0 (unveränderte Kopie der Eingabe) | `IllegalArgumentException`: bei unpassender Puffergröße |
| `static double coverage(byte[] rgba)` | Anteil der Texel mit `alpha >=` `ALPHA_CUTOFF`. | `rgba`: RGBA8-Puffer | Coverage in `[0, 1]` | – |

## `MipmapGenerator.Level`

```text
static final record MipmapGenerator.Level
```

Eine Mip-Stufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `rgba` | `byte[]` | nicht vormultipliziertes RGBA8 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Level(int width, int height, byte[] rgba)` | – | `width`<br>`height`<br>`rgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba()` | – | – | – | – |

## `MipPriorityQueue`

```text
final class MipPriorityQueue
```

Textur-Streaming-Priorisierung (`#1600`): sortiert Textur-Anforderungen so, dass sichtbare Vordergrund-Charaktere vor Story-Vorschauen und vor entfernten Hintergrund-Tiles bedient werden. Vordergrund- Anforderungen erhalten immer die höchste Mip-Stufe (Stufe 0, volle Auflösung). Die Warteschlange arbeitet rein auf CPU-Seite und hat keine GPU-Abhängigkeit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_MIP_LEVEL` | `int` | `8` | Größte ausgegebene Mip-Stufe für entfernte Tiles. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MipPriorityQueue()` | Erstellt eine leere Warteschlange. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void offer(MipPriorityQueue.Request request)` | Reiht eine Anforderung ein. | `request`: Anforderung, darf nicht null sein | – | `NullPointerException`: bei null |
| `Optional<MipPriorityQueue.Request> poll()` | Entnimmt die Anforderung mit der höchsten Priorität. | – | höchstpriorisierte Anforderung oder leer, wenn die Warteschlange leer ist | – |
| `int size()` | Anzahl wartender Anforderungen. | – | Anzahl der Einträge | – |
| `static int mipLevelFor(MipPriorityQueue.Request request)` | Liefert die Mip-Stufe für eine Anforderung. Vordergrund-Charaktere erhalten Stufe 0. Andere Tiles werden mit dem Abstand gröber, Stufe `floor(log2(max(1, Abstand)))` bis `MAX_MIP_LEVEL`. | `request`: Anforderung | Mip-Stufe, 0 = volle Auflösung | – |

## `MipPriorityQueue.Request`

```text
static final record MipPriorityQueue.Request
```

Eine Textur-Anforderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Textur- oder Tile-Kennung |
| `distance` | `double` | Abstand zur Kamera in Welteinheiten (&gt;= 0) |
| `screenArea` | `double` | belegte Bildschirmfläche in Pixeln (&gt;= 0) |
| `foreground` | `boolean` | true für sichtbare Vordergrund-Charaktere |
| `storyPreview` | `boolean` | true für Vorschauen auf kommende Story-Knoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Request(String id, double distance, double screenArea, boolean foreground, boolean storyPreview)` | Prüft die Eingaben der Anforderung. | `id`<br>`distance`<br>`screenArea`<br>`foreground`<br>`storyPreview` | `IllegalArgumentException`: bei leerer Kennung oder negativen Abständen/Flächen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `double screenArea()` | – | – | – | – |
| `boolean foreground()` | – | – | – | – |
| `boolean storyPreview()` | – | – | – | – |

## `MixingCamera`

```text
final class MixingCamera
```

MixingCamera (`#1664`): mischt bis zu acht Sub-Kameras über Gewichte zu einer normierten Pose; Orientierungen werden vorzeichenangeglichen gewichtet summiert und normalisiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CAMERAS` | `int` | `8` | Höchstzahl der Sub-Kameras. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MixingCamera(List<VirtualCamera> cameras)` | Erzeugt die Kamera; anfangs zählt nur die erste Sub-Kamera. | `cameras`: ein bis acht Kameras | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeight(int index, double weight)` | Setzt ein Gewicht. | `index`: Kameraindex<br>`weight`: Gewicht `>= 0` | – | – |
| `VirtualCamera.State state()` | Mischt die Sub-Kameras. | – | gemischter Zustand | `IllegalStateException`: wenn alle Gewichte null sind |

## `Mode7HorizonPass`

```text
final class Mode7HorizonPass
```

CPU-Referenz für die 2D-Mode-7-Horizontebene (`#1586`). Oberhalb der Horizontlinie liegt ein Himmelsgradient von `skyTop` bis `skyHorizon`. Unterhalb wird eine Bodenkarte mit perspektivischer Projektion gezeichnet: Die Tiefe `z = cameraHeight / dy` wächst zum Horizont hin. Ein tiefenbasierter Nebel `f = 1 - exp(-fogDensity * z)` mischt den Boden zur Horizontfarbe, sodass die Linie ohne Kante in den Himmel übergeht. Die GPU-Variante mit Shader ist noch nicht gebaut; diese Klasse liefert die Referenzfarben für Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mode7HorizonPass(int width, int height, double horizonRow, double cameraHeight, double fogDensity, int skyTop, int skyHorizon, int groundA, int groundB)` | Konfiguriert die Ebene. | `width`: Breite in Pixeln, positiv<br>`height`: Höhe in Pixeln, positiv<br>`horizonRow`: Zeile der Horizontlinie, im Bereich `(0, height)`<br>`cameraHeight`: Kamerahöhe über der Ebene, positiv<br>`fogDensity`: Nebeldichte, nicht negativ<br>`skyTop`: Himmelsfarbe am oberen Bildrand als `ARGB`<br>`skyHorizon`: Himmelsfarbe an der Horizontlinie als `ARGB`<br>`groundA`: erste Farbe des Bodenschachbretts als `ARGB`<br>`groundB`: zweite Farbe des Bodenschachbretts als `ARGB` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] render()` | Rendert die komplette Ebene. | – | Pixel als `ARGB`, zeilenweise von oben nach unten | – |

## `MorphTargetGpu`

```text
final class MorphTargetGpu implements AutoCloseable
```

Blendshapes vollständig im Vertex-Shader (`#1688`): Deltas liegen einmalig in einem Texture-Buffer, je Frame werden nur 64 Byte Gewichte in ein UBO geladen. Die CPU verarbeitet keine Vertices.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TARGETS` | `int` | `16` | Höchstzahl paralleler Targets. |
| `FUNCTION_GLSL` | `String` | `"uniform samplerBuffer uMorphDeltas; uniform int uVertexCount; layout(std140) uniform MorphWeights { vec4 uWeights[4]; }; vec3 morphedPosition(vec3 base) { vec3 p = base; for (int t = 0; t < 16; t++) { float w = uWeights[t / 4][t % 4]; if (w != 0.0) p += w * texelFetch(uMorphDeltas, t * uVertexCount + gl_VertexID).xyz; } return p; } "` | GLSL-Funktion `morphedPosition(base)`; nutzt `gl_VertexID`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MorphTargetGpu(float[][] deltas, int vertexCount)` | Lädt die Deltas. | `deltas`: je Target `vertexCount·3` Werte (xyz)<br>`vertexCount`: Vertices des Meshes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeights(float[] values)` | Setzt die Gewichte des Frames. | `values`: Gewichte je Target; fehlende sind `0` | – | – |
| `void bind(int program, int textureUnit)` | Bindet Deltas und Gewichte für das aktive Programm. | `program`: Programm mit `FUNCTION_GLSL`<br>`textureUnit`: freie Textureinheit für den Texture-Buffer | – | – |
| `long uploadedBytes()` | Liefert: seit Erzeugung je Frame hochgeladene Bytes (nur Gewichte). | – | seit Erzeugung je Frame hochgeladene Bytes (nur Gewichte) | – |
| `void close()` | – | – | – | – |

## `MotionMatchingDatabase`

```text
final class MotionMatchingDatabase
```

2D-Motion-Matching-Datenbank für Skelett-Transitionen (Ziel `#1210`). Jeder Animationsframe ist ein Merkmalsvektor, etwa Geschwindigkeit, Blickrichtung und Trajektorie in der Zukunft. Die Merkmale werden über die Datenbank hinweg normiert (Mittelwert und Standardabweichung) und gewichtet. `query` sucht bei jedem Frame den Frame mit minimalem gewichteten Abstand; es gibt keine Übergangskanten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionMatchingDatabase(int dimensions, double[] weights)` | Erzeugt eine leere Datenbank. | `dimensions`: Anzahl der Merkmale je Frame, größer als 0<br>`weights`: Gewicht je Merkmal, Länge gleich `dimensions`, alle nicht negativ | `IllegalArgumentException`: bei ungültigen Angaben |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addFrame(String clip, int frame, double[] feature)` | Fügt einen Animationsframe hinzu; nach dem Hinzufügen muss `build()` erneut aufgerufen werden. | `clip`: Name des Clips<br>`frame`: Frame-Index innerhalb des Clips<br>`feature`: Merkmalsvektor der Länge `dimensions` | – | `IllegalArgumentException`: bei falscher Merkmalslänge |
| `void build()` | Berechnet Normierungsparameter und speichert die normierten Merkmale. | – | – | `IllegalStateException`: wenn die Datenbank leer ist |
| `int query(double[] feature)` | Sucht den Frame mit minimalem gewichteten Abstand zum Anfragevektor (Brute-Force über alle Frames). | `feature`: Anfragevektor in Rohwerten | Index des besten Frames; bei Gleichstand der kleinste Index | `IllegalStateException`: wenn `build()` nicht aufgerufen wurde |
| `int size()` | Liefert die Anzahl der Frames. | – | Frame-Anzahl | – |
| `String clipOf(int index)` | Liefert den Clipnamen eines Frames. | `index`: Frame-Index in der Datenbank | Clipname | – |
| `int frameOf(int index)` | Liefert den Clip-internen Frame-Index. | `index`: Frame-Index in der Datenbank | Frame innerhalb des Clips | – |

## `MotionWarp2D`

```text
final class MotionWarp2D
```

Motion-Warping (`#1146`): verformt laufende Root-Motion in einem Zeitfenster so, dass die Position (und optional die Drehung) am Fensterende auf einem beweglichen Anker endet. Die verbleibende Abweichung wird nach dem Anteil der verbleibenden Autorenbewegung verteilt, ohne Autorenbewegung nach Zeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionWarp2D(RootMotion2D motion, double start, double end)` | Erstellt das Warp-Fenster. | `motion`: Autorenbewegung<br>`start`: Fensteranfang in Sekunden<br>`end`: Fensterende in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RootMotion2D.Delta advance(RootMotion2D.Delta pose, double from, double to, RootMotion2D.Delta anchor)` | Warpt den Abschnitt eines Ticks. | `pose`: aktuelle Weltpose (x, y, Drehung)<br>`from`: Tickanfang<br>`to`: Tickende<br>`anchor`: aktueller Zielanker (x, y, Drehung) | neue Weltpose | – |

## `MovieSprite`

```text
class MovieSprite extends SpriteNode implements AutoCloseable
```

Animated `SpriteNode` wrapping a `VideoPlayer` for cutscenes and looping video backgrounds in the scene graph. Calling `update(double)` advances the underlying `VideoPlayer`, automatically synchronizes sprite dimensions from the active `VideoPlayer.FrameSource`, and binds the latest OpenGL `Texture` when GL uploads are enabled.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MovieSprite()` | Creates a headless-safe `MovieSprite` backed by an internal `VideoPlayer`. | – | – |
| `MovieSprite(String id)` | Creates a headless-safe `MovieSprite` with an optional node identifier. | `id`: optional scene node identifier | – |
| `MovieSprite(boolean glEnabled)` | Creates a `MovieSprite` with explicit OpenGL upload control. | `glEnabled`: `true` to upload decoded video frames to OpenGL textures | – |
| `MovieSprite(String id, boolean glEnabled)` | Creates a `MovieSprite` with an identifier and explicit OpenGL upload control. | `id`: optional scene node identifier<br>`glEnabled`: `true` to upload decoded video frames to OpenGL textures | – |
| `MovieSprite(String id, VideoPlayer videoPlayer)` | Creates a `MovieSprite` wrapping an existing `VideoPlayer`. | `id`: optional scene node identifier<br>`videoPlayer`: backing video player (non-null) | – |
| `MovieSprite(String id, String tag, VideoPlayer videoPlayer)` | Creates a `MovieSprite` wrapping an existing `VideoPlayer` with identifier and tag. | `id`: optional scene node identifier<br>`tag`: optional scene lookup tag<br>`videoPlayer`: backing video player (non-null) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MovieSprite play(Path videoPath)` | Starts playing a video file from disk via `VideoPlayer#play(Path)` and syncs metadata. | `videoPath`: path to the video file | `this` for fluent chaining | – |
| `MovieSprite play(VideoPlayer.FrameSource source)` | Starts playing a custom `VideoPlayer.FrameSource` and syncs sprite state. | `source`: frame source (non-null) | `this` for fluent chaining | – |
| `void pause()` | Pauses video playback on the backing player. | – | – | – |
| `void resume()` | Resumes video playback on the backing player. | – | – | – |
| `void stop()` | Stops video playback and resets the playback cursor. | – | – | – |
| `MovieSprite setLoop(boolean loop)` | Enables or disables looping video playback. | `loop`: `true` to loop playback | `this` for fluent chaining | – |
| `boolean isLoop()` | Returns whether looping video playback is enabled. | – | `true` if looping is enabled | – |
| `void update(double dt)` | – | `dt` | – | – |
| `VideoPlayer getVideoPlayer()` | Returns the backing `VideoPlayer` instance. | – | backing `VideoPlayer` instance | – |
| `void close()` | – | – | – | – |

## `MsdfFontAtlas`

```text
final class MsdfFontAtlas
```

CPU-seitiger MSDF-Schriftatlas für den `MsdfFontRenderer` (`#1847`). Erzeugt je Glyphe ein MTSDF (`MsdfGlyphGenerator`), packt alle Glyphen mit Shelf-Packing in eine Bitmap (Zeile 0 unten, y nach oben) und berechnet das Layout als Instanzdaten für `MsdfTextGlRenderer` (`{@value MsdfTextGlRenderer#INSTANCE_FLOATS}` Floats je Glyphe: Rechteck und UV-Rechteck). Alle Stil- und Layoutgrößen sind in Em angegeben und damit unabhängig von der Atlasauflösung — eine Vergrößerung ändert nur den Em-Pixelfaktor, nie die Atlasdaten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MsdfFontAtlas build(OpenTypeFontFile font, int[] codePoints, int atlasEmPx, double pxRange)` | Erzeugt den Atlas für die gegebenen Code Points. | `font`: geparste Schrift<br>`codePoints`: Code Points, die der Atlas enthalten soll<br>`atlasEmPx`: Atlasauflösung in Pixeln je Em (`>= 8`)<br>`pxRange`: Distanzbereich in Texeln (`> 0`); Effekte (Kontur, Schatten, Glühen) wirken bis `pxRange / 2` Texel | Atlas | – |
| `MsdfGlyphGenerator.MsdfBitmap bitmap()` | Liefert die Atlas-Bitmap (für `MsdfTextGlRenderer#uploadRgba16f`). | – | Atlas-Bitmap, Zeile 0 unten | – |
| `int atlasEmPx()` | Liefert die Atlasauflösung. | – | Pixel je Em im Atlas | – |
| `double pxRange()` | Liefert den Distanzbereich. | – | Distanzbereich in Texeln | – |
| `double maxEffectEm()` | Liefert die größte Wirkdistanz für Kontur, Schatten und Glühen. | – | Distanz in Em (`pxRange / 2 / atlasEmPx`) | – |
| `boolean contains(int codePoint)` | Prüft, ob der Atlas den Code Point enthält (auch Leerzeichen ohne Kontur). | `codePoint`: Code Point | `true`, wenn enthalten | – |
| `MsdfFontAtlas.TextLayout layout(String text, float penX, float penY, float emPx)` | Berechnet das Layout eines Texts (ein Vorschub je Code Point plus Legacy-`kern`). | `text`: Text<br>`penX`: x der Grundlinie am Textanfang in Pixeln<br>`penY`: y der Grundlinie in Pixeln (y nach oben wie im Framebuffer)<br>`emPx`: Schriftgröße in Pixeln je Em (Atlasgröße mal Vergrößerungsfaktor) | Instanzdaten, Anzahl und Vorschub | – |

## `MsdfFontAtlas.TextLayout`

```text
static final record MsdfFontAtlas.TextLayout
```

Ergebnis eines Text-Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `instances` | `float[]` | Instanzdaten (`{@value MsdfTextGlRenderer#INSTANCE_FLOATS}` Floats je Glyphe) |
| `count` | `int` | Anzahl der sichtbaren Glyphen |
| `advancePx` | `float` | Gesamtvorschub des Texts in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextLayout(float[] instances, int count, float advancePx)` | – | `instances`<br>`count`<br>`advancePx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] instances()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `float advancePx()` | – | – | – | – |

## `MsdfFontRenderer`

```text
final class MsdfFontRenderer implements AutoCloseable
```

Multi-Channel-Signed-Distance-Field-Schriftrenderer (`#1847`). Rendert die Glyphen eines `MsdfFontAtlas` mit einem einzigen instanzierten Draw-Call, inklusive auflösungsunabhängiger Kontur, Schlagschatten und Leuchteffekt. Alle Stilgrößen sind in Em angegeben; der Fragment-Shader rechnet sie über die Bildschirm-Pixelreichweite (`fwidth`) in Pixel um, sodass die Kanten bei jeder Vergrößerung (Minifizierung ab `0,4x` bis Vergrößerung auf `6,0x` und darüber) und während UI-Animationen scharf bleiben und Kontur, Schatten und Glühen proportional mitwachsen. Benötigt einen aktuellen OpenGL-3.3-Kontext. Koordinaten sind Framebuffer-Pixel (y nach oben); Premultiplied-Alpha-Blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`) wird vom Aufrufer eingestellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 v_uv; out vec4 fragColor; uniform sampler2D u_msdf; uniform float u_pxRange; uniform vec4 u_textColor; uniform vec4 u_outlineColor; uniform float u_outlineWidth; uniform vec4 u_shadowColor; uniform vec2 u_shadowOffset; uniform float u_shadowSoftness; uniform vec4 u_glowColor; uniform float u_glowWidth; float median(float r, float g, float b) { return max(min(r, g), min(max(r, g), b)); } float screenPxRange() { vec2 unitRange = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0)); vec2 screenTexSize = vec2(1.0) / fwidth(v_uv); return max(0.5 * dot(unitRange, screenTexSize), 1.0); } void main() { vec4 s = texture(u_msdf, v_uv); float spr = screenPxRange(); float d = median(s.r, s.g, s.b) - 0.5; float fill = clamp(spr * d + 0.5, 0.0, 1.0); float outline = clamp(spr * (d + u_outlineWidth) + 0.5, 0.0, 1.0); float sd = texture(u_msdf, v_uv - u_shadowOffset).a - 0.5; float shadow = smoothstep(-u_shadowSoftness, u_shadowSoftness, sd); float glow = 0.0; if (u_glowWidth > 0.0) { float g = clamp(1.0 + (d + u_outlineWidth) / u_glowWidth, 0.0, 1.0); glow = u_glowColor.a * g * g; } vec4 glowLayer = vec4(u_glowColor.rgb * glow, glow); vec4 base = glowLayer + (u_shadowColor * shadow) * (1.0 - glow); base = mix(base, u_outlineColor, outline); fragColor = mix(base, u_textColor, fill); } "` | GLSL-3.30-Fragment-Shader: `MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL` plus Leuchteffekt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MsdfFontRenderer(MsdfFontAtlas atlas, int maxGlyphs)` | Lädt den Atlas auf die GPU und erzeugt den Renderer. | `atlas`: MSDF-Atlas<br>`maxGlyphs`: maximale Glyphen je Draw-Call | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int draw(String text, float x, float y, float scale, MsdfFontRenderer.Style style, int viewportW, int viewportH)` | Zeichnet einen Text mit einem Draw-Call. | `text`: Text<br>`x`: x der Grundlinie am Textanfang (Pixel)<br>`y`: y der Grundlinie (Pixel, nach oben)<br>`scale`: Vergrößerung relativ zur Atlasgröße (`1,0` = `MsdfFontAtlas#atlasEmPx()` Pixel je Em; `0,4`…`6,0` und darüber)<br>`style`: Stil in Em<br>`viewportW`: Zielbreite in Pixeln<br>`viewportH`: Zielhöhe in Pixeln | Anzahl gezeichneter Glyphen | `IllegalArgumentException`: bei `scale <= 0` oder Effekten jenseits von `MsdfFontAtlas#maxEffectEm()` |
| `void close()` | – | – | – | – |

## `MsdfFontRenderer.Style`

```text
static final record MsdfFontRenderer.Style
```

Stil eines Texts; alle Längen in Em.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fillColor` | `float[]` | Füllfarbe RGBA |
| `outlineColor` | `float[]` | Konturfarbe RGBA |
| `outlineWidthEm` | `float` | Konturbreite in Em (`0` = keine) |
| `shadowColor` | `float[]` | Schattenfarbe RGBA |
| `shadowOffsetXEm` | `float` | Schattenversatz in Em nach rechts |
| `shadowOffsetYEm` | `float` | Schattenversatz in Em nach oben (Framebuffer-Richtung) |
| `shadowSoftnessEm` | `float` | Schattenweichheit in Em |
| `glowColor` | `float[]` | Leuchtfarbe RGBA |
| `glowWidthEm` | `float` | Leuchtbreite in Em jenseits der Kontur (`0` = kein Leuchten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Style(float[] fillColor, float[] outlineColor, float outlineWidthEm, float[] shadowColor, float shadowOffsetXEm, float shadowOffsetYEm, float shadowSoftnessEm, float[] glowColor, float glowWidthEm)` | – | `fillColor`<br>`outlineColor`<br>`outlineWidthEm`<br>`shadowColor`<br>`shadowOffsetXEm`<br>`shadowOffsetYEm`<br>`shadowSoftnessEm`<br>`glowColor`<br>`glowWidthEm` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MsdfFontRenderer.Style fill(float r, float g, float b, float a)` | Einfacher Stil: nur Füllung. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha | Stil ohne Kontur, Schatten und Leuchten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] fillColor()` | – | – | – | – |
| `float[] outlineColor()` | – | – | – | – |
| `float outlineWidthEm()` | – | – | – | – |
| `float[] shadowColor()` | – | – | – | – |
| `float shadowOffsetXEm()` | – | – | – | – |
| `float shadowOffsetYEm()` | – | – | – | – |
| `float shadowSoftnessEm()` | – | – | – | – |
| `float[] glowColor()` | – | – | – | – |
| `float glowWidthEm()` | – | – | – | – |

## `MsdfGlyphGenerator`

```text
final class MsdfGlyphGenerator
```

Reine-Java-Erzeugung von Multi-Channel- und Multi-Channel-True-Signed-Distance-Fields (MSDF/MTSDF) aus TrueType-Umrissen (`#2625`), angelehnt an Chlumskys `msdfgen`: • Umriss → Kanten (Linien und quadratische Béziers inklusive impliziter On-Curve-Punkte). • Kantenfärbung (`edgeColoringSimple`): Ecken (Richtungswechsel über ca. 8°, `sin(3 rad)`) wechseln zwischen `CYAN`/`MAGENTA`/`YELLOW`; Konturen ohne Ecke sind `WHITE`; Konturen mit genau einer Ecke werden in Drittel geteilt. • Je Texel und Kanal: nächstgelegene Kante dieses Kanals (Tiebreak über Orthogonalität), Wert = vorzeichenbehaftete Pseudo-Distanz; Alpha (MTSDF) = echte vorzeichenbehaftete Distanz. • Fehlerkorrektur (Clash-Erkennung zwischen Nachbartexeln, Gleichsetzen auf den Median). Die Felder sind normiert: `wert = distanz_px / pxRange + 0.5` (innen &gt; 0.5). Zeile 0 des Bitmaps liegt unten (y nach oben wie im Font); `MsdfBitmap#toRgba8TopDown()` liefert die GPU-Upload-Reihenfolge. `FRAGMENT_SHADER_GLSL` enthält den passenden GLSL-3.30-Fragment-Shader mit Outline und Drop-Shadow.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RED` | `int` | `1` | Kanalmaske Rot. |
| `GREEN` | `int` | `2` | Kanalmaske Grün. |
| `BLUE` | `int` | `4` | Kanalmaske Blau. |
| `CYAN` | `int` | `6` | Farbe Cyan (Grün+Blau). |
| `MAGENTA` | `int` | `5` | Farbe Magenta (Rot+Blau). |
| `YELLOW` | `int` | `3` | Farbe Gelb (Rot+Grün). |
| `WHITE` | `int` | `7` | Farbe Weiß (alle Kanäle). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 v_uv; out vec4 fragColor; uniform sampler2D u_msdf; uniform float u_pxRange; uniform vec4 u_textColor; uniform vec4 u_outlineColor; uniform float u_outlineWidth; uniform vec4 u_shadowColor; uniform vec2 u_shadowOffset; uniform float u_shadowSoftness; float median(float r, float g, float b) { return max(min(r, g), min(max(r, g), b)); } float screenPxRange() { vec2 unitRange = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0)); vec2 screenTexSize = vec2(1.0) / fwidth(v_uv); return max(0.5 * dot(unitRange, screenTexSize), 1.0); } void main() { vec4 s = texture(u_msdf, v_uv); float spr = screenPxRange(); float d = median(s.r, s.g, s.b) - 0.5; float fill = clamp(spr * d + 0.5, 0.0, 1.0); float outline = clamp(spr * (d + u_outlineWidth) + 0.5, 0.0, 1.0); float sd = texture(u_msdf, v_uv - u_shadowOffset).a - 0.5; float shadow = smoothstep(-u_shadowSoftness, u_shadowSoftness, sd); vec4 base = mix(u_shadowColor * shadow, u_outlineColor, outline); fragColor = mix(base, u_textColor, fill); } "` | GLSL-3.30-Fragment-Shader für MSDF/MTSDF-Text mit Outline und Drop-Shadow (Uniforms `u_msdf`, `u_pxRange`, `u_textColor`, `u_outlineColor`, `u_outlineWidth`, `u_shadowColor`, `u_shadowOffset`, `u_shadowSoftness`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float median(float r, float g, float b)` | Median dreier Werte (`max(min(r, g), min(max(r, g), b))`). | `r`: Rot<br>`g`: Grün<br>`b`: Blau | Median | – |
| `static MsdfGlyphGenerator.MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, double scale, double pxRange)` | Erzeugt ein MTSDF eines Umrisses mit automatischem Rahmen. | `outline`: Glyphumriss (Font-Einheiten)<br>`scale`: Pixel je Font-Einheit<br>`pxRange`: Distanzbereich in Texeln (typisch 4) | Bitmap mit Rand von `ceil(pxRange)` Texeln | – |
| `static MsdfGlyphGenerator.MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, int width, int height, double scale, double translateX, double translateY, double pxRange)` | Erzeugt ein MTSDF mit expliziter Abbildung `texel = (font + translate) · scale`. | `outline`: Glyphumriss<br>`width`: Breite in Texeln<br>`height`: Höhe in Texeln<br>`scale`: Pixel je Font-Einheit<br>`translateX`: Verschiebung x (Font-Einheiten)<br>`translateY`: Verschiebung y (Font-Einheiten)<br>`pxRange`: Distanzbereich in Texeln | Bitmap | – |
| `static double referenceSignedDistance(OpenTypeFontFile.GlyphOutline outline, double x, double y)` | Exakte vorzeichenbehaftete Distanz zum Umriss (Font-Einheiten, innen positiv nach Nonzero-Windungsregel). | `outline`: Umriss<br>`x`: x (Font-Einheiten)<br>`y`: y (Font-Einheiten) | Distanz | – |
| `static MsdfGlyphGenerator.EdgeErrorReport measureEdgeError(OpenTypeFontFile.GlyphOutline outline, MsdfGlyphGenerator.MsdfBitmap bitmap, int magnification, int unitsPerEm)` | Misst den Kantenfehler eines MSDF bei Vergrößerung gegen die exakte Vektor-Referenz: Beide Seiten werden mit demselben 1-Pixel-Antialiasing-Filter (`clamp(d + 0.5, 0, 1)`) gerastert; ausgewertet wird das Kantenband (`\|d_ref\| < 1.5` Ausgabepixel). Zusätzlich wird die Kantenverschiebung (`\|d_msdf - d_ref\|`) als RMS in Ausgabepixeln und relativ zur Em-Größe ausgewiesen. | `outline`: Umriss<br>`bitmap`: MSDF (z. B. `MsdfBitmap#quantizedToHalfFloat()`)<br>`magnification`: Vergrößerungsfaktor (z. B. 8)<br>`unitsPerEm`: Em-Größe der Schrift in Font-Einheiten | Fehlerbericht | – |

## `MsdfGlyphGenerator.EdgeErrorReport`

```text
static final record MsdfGlyphGenerator.EdgeErrorReport
```

Ergebnis der Kantenfehler-Messung gegen die Vektor-Referenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rmsEdgeErrorEm` | `double` | RMS der Kantenverschiebung (Distanzfehler im Kantenband) relativ zur Em-Größe |
| `rmsEdgeErrorPx` | `double` | RMS der Kantenverschiebung in Ausgabepixeln |
| `rmsCoverageError` | `double` | RMS der Abdeckungsdifferenz im Kantenband (0..1) |
| `maxCoverageError` | `double` | maximale Abdeckungsdifferenz im Kantenband |
| `edgePixels` | `int` | Anzahl Pixel im Kantenband |
| `magnification` | `int` | Vergrößerungsfaktor |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EdgeErrorReport(double rmsEdgeErrorEm, double rmsEdgeErrorPx, double rmsCoverageError, double maxCoverageError, int edgePixels, int magnification)` | – | `rmsEdgeErrorEm`<br>`rmsEdgeErrorPx`<br>`rmsCoverageError`<br>`maxCoverageError`<br>`edgePixels`<br>`magnification` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double rmsEdgeErrorEm()` | – | – | – | – |
| `double rmsEdgeErrorPx()` | – | – | – | – |
| `double rmsCoverageError()` | – | – | – | – |
| `double maxCoverageError()` | – | – | – | – |
| `int edgePixels()` | – | – | – | – |
| `int magnification()` | – | – | – | – |

## `MsdfGlyphGenerator.MsdfBitmap`

```text
static final record MsdfGlyphGenerator.MsdfBitmap
```

MSDF/MTSDF-Ergebnis (Fließkomma, je Texel `r, g, b, a`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Texeln |
| `height` | `int` | Höhe in Texeln |
| `channels` | `float[]` | normierte Kanalwerte (Zeile 0 unten) |
| `scale` | `double` | Pixel je Font-Einheit |
| `translateX` | `double` | Verschiebung x in Font-Einheiten (Texel = (font + translate) · scale) |
| `translateY` | `double` | Verschiebung y in Font-Einheiten |
| `pxRange` | `double` | Distanzbereich in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MsdfBitmap(int width, int height, float[] channels, double scale, double translateX, double translateY, double pxRange)` | Validiert und kopiert die Kanaldaten. | `width`: Breite<br>`height`: Höhe<br>`channels`: Kanaldaten<br>`scale`: Skalierung<br>`translateX`: Verschiebung x<br>`translateY`: Verschiebung y<br>`pxRange`: Distanzbereich | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] channels()` | Liefert eine Kopie der Kanaldaten. | – | Kanaldaten | – |
| `float texel(int x, int y, int channel)` | Liest einen Kanal eines Texels (mit Randbegrenzung). | `x`: Spalte<br>`y`: Zeile (0 unten)<br>`channel`: 0..3 | Kanalwert | – |
| `float[] sample(double tx, double ty)` | Bilineares Sampling wie `GL_LINEAR` (Texelzentren bei `i + 0.5`). | `tx`: x in Texeln<br>`ty`: y in Texeln | `r, g, b, a` | – |
| `double medianDistance(double tx, double ty)` | Rekonstruiert die vorzeichenbehaftete Distanz in Texeln (Median der RGB-Kanäle). | `tx`: x in Texeln<br>`ty`: y in Texeln | Distanz in Texeln (innen positiv) | – |
| `MsdfGlyphGenerator.MsdfBitmap quantizedToHalfFloat()` | Liefert eine auf IEEE-754-Halbgenauigkeit quantisierte Kopie (entspricht einer `RGBA16F`-Textur). | – | quantisiertes Bitmap | – |
| `byte[] toRgba8TopDown()` | Liefert `RGBA8`-Bytes in GPU-Upload-Reihenfolge (oberste Zeile zuerst), Werte auf `[0, 1]` begrenzt. | – | RGBA8-Daten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `double scale()` | – | – | – | – |
| `double translateX()` | – | – | – | – |
| `double translateY()` | – | – | – | – |
| `double pxRange()` | – | – | – | – |
