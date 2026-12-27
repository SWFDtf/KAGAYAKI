# `de.swfdtf.graphics`: BarrierPlanner bis ClearShotSelector.Occlusion

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `BarrierPlanner`

```text
final class BarrierPlanner
```

Automatische Sync2-Barrierengenerierung (`#4634`): leitet aus den Ressourcenzuständen eines Render-Graphen minimale `VkImageMemoryBarrier2`-Batches inklusive Layout-Transitionen und Split-Barrieren ab. Je Image wird die Zugriffsfolge der Pässe (Reihenfolge = Ausführungsreihenfolge) in Epochen zerlegt: ein Schreibzugriff beginnt eine Epoche, alle folgenden Lesezugriffe im gleichen Layout teilen sich eine Barriere, deren Ziel-Stages/-Zugriffe die Vereinigung aller Leser der Epoche sind (Look-ahead). Lese-nach-Lese im gleichen Layout braucht keine Barriere. Liegt zwischen Erzeuger und Verbraucher mindestens ein unbeteiligter Pass, wird die Barriere als Split-Barriere (`vkCmdSetEvent2` nach dem Erzeuger, `vkCmdWaitEvents2` vor dem Verbraucher) ausgegeben; sonst als gebündeltes `vkCmdPipelineBarrier2`. Die Barrieren eines Verbrauchers landen in einem Batch. `validate(List, Map, Plan)` ist ein davon unabhängiger Wiedergabe-Prüfer (Sync-Hazard-Check wie die Synchronization-Validation der Khronos-Layer): er meldet fehlende oder zu schwache Abhängigkeiten (RAW, WAR, WAW), falsche `oldLayout`s und Layout-Transitionen ohne Abhängigkeit zum vorigen Zugriff. Annahme: alle Images beginnen als `Layout#UNDEFINED` (transiente Ressourcen des Frames); der Inhalt vor dem ersten Zugriff wird verworfen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STAGE_ALL_COMMANDS` | `long` | `65536` | `VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT`. |
| `STAGE_FRAGMENT_SHADER` | `long` | `128` | `VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT`. |
| `STAGE_FRAGMENT_TESTS` | `long` | `768` | `VK_PIPELINE_STAGE_2_EARLY_FRAGMENT_TESTS_BIT \| LATE_FRAGMENT_TESTS_BIT`. |
| `STAGE_COLOR_OUTPUT` | `long` | `1024` | `VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT`. |
| `STAGE_COMPUTE_SHADER` | `long` | `2048` | `VK_PIPELINE_STAGE_2_COMPUTE_SHADER_BIT`. |
| `STAGE_TRANSFER` | `long` | `4096` | `VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BarrierPlanner.Plan plan(List<BarrierPlanner.Pass> passes, Map<String, BarrierPlanner.Usage> finalUsages)` | Plant die Barrieren eines Passes-Graphen. | `passes`: Pässe in Ausführungsreihenfolge<br>`finalUsages`: Endzustand einzelner Images nach dem letzten Pass (z. B. `Usage#PRESENT`) | Plan | `IllegalArgumentException`: wenn ein Pass dasselbe Image mehrfach benutzt |
| `static List<String> validate(List<BarrierPlanner.Pass> passes, Map<String, BarrierPlanner.Usage> finalUsages, BarrierPlanner.Plan plan)` | Spielt Pässe und Plan nach und meldet Synchronisationsfehler (RAW/WAR/WAW-Hazards, falsche `oldLayout`, Layout-Transitionen ohne Abhängigkeit zum vorigen Zugriff, falsches Layout beim Zugriff, `WAIT_EVENTS` ohne vorheriges `SET_EVENT`). | `passes`: Pässe<br>`finalUsages`: Endzustände<br>`plan`: zu prüfender Plan (geplant oder handgeschrieben) | Fehlermeldungen; leer = keine Validierungsfehler | – |

## `BarrierPlanner.Command`

```text
static final record BarrierPlanner.Command
```

Ein Barrieren-Befehl vor einem Pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `BarrierPlanner.Kind` | Art |
| `beforePass` | `int` | Index des Passes, vor dem der Befehl aufgezeichnet wird (`passes.size()` = nach dem letzten Pass) |
| `event` | `int` | Event-Nummer (nur bei `SET_EVENT`/`WAIT_EVENTS`, sonst `-1`) |
| `barriers` | `List<BarrierPlanner.ImageBarrier>` | zugehörige Barrieren |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Command(BarrierPlanner.Kind kind, int beforePass, int event, List<BarrierPlanner.ImageBarrier> barriers)` | Kopiert die Barrierenliste. | `kind`: Art<br>`beforePass`: Pass-Index<br>`event`: Event<br>`barriers`: Barrieren | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `BarrierPlanner.Kind kind()` | – | – | – | – |
| `int beforePass()` | – | – | – | – |
| `int event()` | – | – | – | – |
| `List<BarrierPlanner.ImageBarrier> barriers()` | – | – | – | – |

## `BarrierPlanner.ImageBarrier`

```text
static final record BarrierPlanner.ImageBarrier
```

Ein `VkImageMemoryBarrier2`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resource` | `String` | Image |
| `srcStage` | `long` | `srcStageMask` |
| `srcAccess` | `long` | `srcAccessMask` |
| `dstStage` | `long` | `dstStageMask` |
| `dstAccess` | `long` | `dstAccessMask` |
| `oldLayout` | `BarrierPlanner.Layout` | altes Layout |
| `newLayout` | `BarrierPlanner.Layout` | neues Layout |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageBarrier(String resource, long srcStage, long srcAccess, long dstStage, long dstAccess, BarrierPlanner.Layout oldLayout, BarrierPlanner.Layout newLayout)` | – | `resource`<br>`srcStage`<br>`srcAccess`<br>`dstStage`<br>`dstAccess`<br>`oldLayout`<br>`newLayout` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean transition()` | Gibt an, ob die Barriere das Layout wechselt. | – | `true` bei Layout-Transition | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String resource()` | – | – | – | – |
| `long srcStage()` | – | – | – | – |
| `long srcAccess()` | – | – | – | – |
| `long dstStage()` | – | – | – | – |
| `long dstAccess()` | – | – | – | – |
| `BarrierPlanner.Layout oldLayout()` | – | – | – | – |
| `BarrierPlanner.Layout newLayout()` | – | – | – | – |

## `BarrierPlanner.Kind`

```text
static final enum BarrierPlanner.Kind
```

Art eines Barrieren-Befehls.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PIPELINE_BARRIER` | `vkCmdPipelineBarrier2`. |
| `SET_EVENT` | `vkCmdSetEvent2` (Erzeuger-Hälfte einer Split-Barriere). |
| `WAIT_EVENTS` | `vkCmdWaitEvents2` (Verbraucher-Hälfte einer Split-Barriere). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BarrierPlanner.Kind[] values()` | – | – | – | – |
| `static BarrierPlanner.Kind valueOf(String name)` | – | `name` | – | – |

## `BarrierPlanner.Layout`

```text
static final enum BarrierPlanner.Layout
```

Image-Layout (`VkImageLayout`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | `VK_IMAGE_LAYOUT_UNDEFINED`. |
| `GENERAL` | `VK_IMAGE_LAYOUT_GENERAL`. |
| `COLOR_ATTACHMENT` | `VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL`. |
| `DEPTH_ATTACHMENT` | `VK_IMAGE_LAYOUT_DEPTH_ATTACHMENT_OPTIMAL`. |
| `DEPTH_READ_ONLY` | `VK_IMAGE_LAYOUT_DEPTH_READ_ONLY_OPTIMAL`. |
| `SHADER_READ_ONLY` | `VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL`. |
| `TRANSFER_SRC` | `VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL`. |
| `TRANSFER_DST` | `VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL`. |
| `PRESENT_SRC` | `VK_IMAGE_LAYOUT_PRESENT_SRC_KHR`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BarrierPlanner.Layout[] values()` | – | – | – | – |
| `static BarrierPlanner.Layout valueOf(String name)` | – | `name` | – | – |

## `BarrierPlanner.Pass`

```text
static final record BarrierPlanner.Pass
```

Render-Pass des Graphen in Ausführungsreihenfolge.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `uses` | `List<BarrierPlanner.Use>` | Image-Nutzungen (je Image höchstens eine) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(String name, List<BarrierPlanner.Use> uses)` | Kopiert die Nutzungsliste. | `name`: Name<br>`uses`: Nutzungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BarrierPlanner.Pass of(String name, BarrierPlanner.Use... uses)` | Kurzschreibweise. | `name`: Name<br>`uses`: Nutzungen | Pass | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<BarrierPlanner.Use> uses()` | – | – | – | – |

## `BarrierPlanner.Plan`

```text
static final record BarrierPlanner.Plan
```

Ergebnis der Planung: Befehle in Aufzeichnungsreihenfolge.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `commands` | `List<BarrierPlanner.Command>` | Befehle sortiert nach `beforePass`; je Position erst `SET_EVENT`, dann `WAIT_EVENTS`, dann `PIPELINE_BARRIER` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(List<BarrierPlanner.Command> commands)` | Kopiert die Befehlsliste. | `commands`: Befehle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int barrierCount()` | Anzahl verschiedener `VkImageMemoryBarrier2` (eine Split-Barriere zählt einmal). | – | Barrierenzahl | – |
| `int commandCount()` | Anzahl der Befehle (`vkCmd*`-Aufrufe). | – | Befehlszahl | – |
| `int splitCount()` | Anzahl der Split-Barrieren. | – | Zahl der `SET_EVENT`-Befehle | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<BarrierPlanner.Command> commands()` | – | – | – | – |

## `BarrierPlanner.Usage`

```text
static final enum BarrierPlanner.Usage
```

Art, wie ein Pass ein Image benutzt: Stage, Zugriff und benötigtes Layout.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TRANSFER_WRITE` | Kopieren in das Image. |
| `TRANSFER_READ` | Kopieren aus dem Image. |
| `COLOR_WRITE` | Color-Attachment beschreiben (inklusive Blending). |
| `DEPTH_WRITE` | Depth-Attachment beschreiben. |
| `DEPTH_READ` | Depth-Attachment nur testen. |
| `FRAGMENT_SAMPLE` | Im Fragment-Shader samplen. |
| `COMPUTE_SAMPLE` | Im Compute-Shader samplen. |
| `FRAGMENT_STORAGE_READ` | Im Fragment-Shader als Storage lesen. |
| `COMPUTE_STORAGE_READ` | Im Compute-Shader als Storage lesen. |
| `COMPUTE_STORAGE_WRITE` | Im Compute-Shader als Storage lesen und schreiben. |
| `PRESENT` | Zur Präsentation übergeben (nur als Endzustand sinnvoll). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BarrierPlanner.Usage[] values()` | – | – | – | – |
| `static BarrierPlanner.Usage valueOf(String name)` | – | `name` | – | – |
| `long stage()` | Pipeline-Stage (`VkPipelineStageFlags2`). | – | Stage-Maske | – |
| `long access()` | Zugriff (`VkAccessFlags2`). | – | Zugriffsmaske | – |
| `BarrierPlanner.Layout layout()` | Benötigtes Layout. | – | Layout | – |
| `boolean writes()` | Gibt an, ob die Nutzung schreibt. | – | `true` bei Schreibzugriff | – |

## `BarrierPlanner.Use`

```text
static final record BarrierPlanner.Use
```

Ressourcennutzung eines Passes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resource` | `String` | Name des Images |
| `usage` | `BarrierPlanner.Usage` | Art der Nutzung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Use(String resource, BarrierPlanner.Usage usage)` | Prüft die Felder. | `resource`: Name des Images<br>`usage`: Art der Nutzung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String resource()` | – | – | – | – |
| `BarrierPlanner.Usage usage()` | – | – | – | – |

## `BezierTessellator`

```text
final class BezierTessellator
```

Zoomabhängige Tessellierung kubischer und quadratischer 2D-Bézierkurven (`#1549`). Die Sehnenabweichung eines Teilstücks der Parameterlänge `h` ist höchstens `h²/8 · max|B''|`. Daraus folgt die Segmentzahl, die die Abweichung beim aktuellen Zoom (Bildschirmpixel je Welteinheit) unter `TOLERANCE_PX` hält; die Reserve zu 0,5 px deckt die spätere Rundung auf `float` ab. Es gibt bewusst keine Obergrenze, die das Fehlerbudget brechen könnte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOLERANCE_PX` | `double` | `0.4` | Angestrebte größte Sehnenabweichung in Bildschirmpixeln (unter der Zusage von 0,5 px). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int segmentCount(double[] p, double zoom)` | Liefert die nötige Segmentzahl einer kubischen Kurve. | `p`: Kontrollpunkte `x0,y0,x1,y1,x2,y2,x3,y3`<br>`zoom`: Bildschirmpixel je Welteinheit (`> 0`) | Segmentzahl (`>= 1`) | `IllegalArgumentException`: bei falscher Länge oder ungültigem Zoom |
| `static double[] tessellate(double[] p, double zoom)` | Tesselliert eine kubische Kurve. | `p`: Kontrollpunkte `x0,y0,…,x3,y3`<br>`zoom`: Bildschirmpixel je Welteinheit | Polylinie `x,y,…` in Weltkoordinaten mit `segmentCount + 1` Punkten | – |
| `static double[] tessellateQuadratic(double[] p, double zoom)` | Tesselliert eine quadratische Kurve (exakt als kubische angehoben). | `p`: Kontrollpunkte `x0,y0,x1,y1,x2,y2`<br>`zoom`: Bildschirmpixel je Welteinheit | Polylinie `x,y,…` | – |

## `BicycleVehicle2D`

```text
final class BicycleVehicle2D
```

Top-Down-Fahrzeugphysik nach dem Einspurmodell mit Drift und Traktion (`#1092`). Weltkoordinaten mit Winkeln im Bogenmaß, Längen in Metern. Vorder- und Hinterachse haben getrennten Seitengrip, der an der Haftgrenze `mu · N` sättigt. Die Handbremse senkt den Grip hinten und bremst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BicycleVehicle2D(BicycleVehicle2D.Config config)` | Erzeugt ein stehendes Fahrzeug im Ursprung. | `config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSpeed(double speed)` | Setzt die Längsgeschwindigkeit und löscht Quer- und Giergeschwindigkeit. | `speed`: m/s | – | – |
| `void step(double dt, double throttle, double steer, boolean handbrake)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in s<br>`throttle`: Gas in `[-1, 1]`<br>`steer`: Lenkwinkel in rad<br>`handbrake`: Handbremse gezogen | – | – |
| `double slipAngle()` | Schwimmwinkel zwischen Fahrzeuglängsachse und Fahrtrichtung. | – | Winkel in rad | – |
| `double x()` | Position X. | – | m | – |
| `double y()` | Position Y. | – | m | – |
| `double heading()` | Ausrichtung. | – | rad | – |
| `double forwardSpeed()` | Längsgeschwindigkeit. | – | m/s | – |
| `double yawRate()` | Giergeschwindigkeit. | – | rad/s | – |

## `BicycleVehicle2D.Config`

```text
static final record BicycleVehicle2D.Config
```

Fahrzeugparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mass` | `double` | Masse in kg |
| `inertia` | `double` | Gierträgheit in kg·m² |
| `frontAxle` | `double` | Abstand Schwerpunkt–Vorderachse in m |
| `rearAxle` | `double` | Abstand Schwerpunkt–Hinterachse in m |
| `frontStiffness` | `double` | Seitensteifigkeit vorn in N/rad |
| `rearStiffness` | `double` | Seitensteifigkeit hinten in N/rad |
| `friction` | `double` | Haftbeiwert |
| `handbrakeGrip` | `double` | Gripfaktor hinten bei Handbremse |
| `engineForce` | `double` | größte Antriebskraft in N |
| `dragCoefficient` | `double` | Luftwiderstand in N/(m/s)² |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double mass, double inertia, double frontAxle, double rearAxle, double frontStiffness, double rearStiffness, double friction, double handbrakeGrip, double engineForce, double dragCoefficient)` | – | `mass`<br>`inertia`<br>`frontAxle`<br>`rearAxle`<br>`frontStiffness`<br>`rearStiffness`<br>`friction`<br>`handbrakeGrip`<br>`engineForce`<br>`dragCoefficient` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BicycleVehicle2D.Config defaults()` | Standardwerte eines Kompaktwagens. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double mass()` | – | – | – | – |
| `double inertia()` | – | – | – | – |
| `double frontAxle()` | – | – | – | – |
| `double rearAxle()` | – | – | – | – |
| `double frontStiffness()` | – | – | – | – |
| `double rearStiffness()` | – | – | – | – |
| `double friction()` | – | – | – | – |
| `double handbrakeGrip()` | – | – | – | – |
| `double engineForce()` | – | – | – | – |
| `double dragCoefficient()` | – | – | – | – |

## `BiDiRtlTextEngine`

```text
final class BiDiRtlTextEngine
```

RTL-Textlayout (`#1883`): arabische Kontextformung (Darstellungsformen B samt Lam-Alef), Umbruch in logischer Reihenfolge und danach visuelle Umordnung je Zeile nach UAX #9. `StyledTextLayout` nutzt das für jeden Spieltext mit RTL-Zeichen; das Spiegeln von Flex-Reihenfolge, Abständen und Pfeilen übernimmt `de.swfdtf.ui.RtlLayoutMirror`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String shape(String text)` | Formt arabische Buchstaben kontextabhängig; anderer Text bleibt unverändert. | `text`: logischer Text | geformter logischer Text | – |
| `static List<BiDiRtlTextEngine.Line> layout(String text, double maxWidth, ToDoubleFunction<String> measure)` | Setzt Text in Zeilen. | `text`: logischer Text, `\n` trennt Absätze<br>`maxWidth`: größte Zeilenbreite<br>`measure`: Breitenmaß | Zeilen von oben nach unten | – |

## `BiDiRtlTextEngine.Line`

```text
static final record BiDiRtlTextEngine.Line
```

Eine Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `logical` | `String` | geformter Text in logischer Reihenfolge |
| `visual` | `String` | Text in Anzeigereihenfolge von links nach rechts |
| `rightToLeft` | `boolean` | Absatzrichtung |
| `width` | `double` | gemessene Breite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(String logical, String visual, boolean rightToLeft, double width)` | – | `logical`<br>`visual`<br>`rightToLeft`<br>`width` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String logical()` | – | – | – | – |
| `String visual()` | – | – | – | – |
| `boolean rightToLeft()` | – | – | – | – |
| `double width()` | – | – | – | – |

## `BillboardOrientation`

```text
final class BillboardOrientation
```

Billboard-Ausrichtung (voll sphärisch oder an der Y-Achse gesperrt) und Z-Sortierung mit Tie-Breaker für 2.5D (`#1669`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BACK_TO_FRONT` | `Comparator<BillboardOrientation.SortKey>` | – | Zeichenreihenfolge von hinten nach vorn; bei gleicher Tiefe gewinnt (zuletzt) die größere Kennung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BillboardOrientation.Basis orient(BillboardOrientation.Mode mode, Vec3 position, Vec3 camera, Vec3 fallbackForward)` | Berechnet die Basis eines Billboards. | `mode`: Ausrichtungsart<br>`position`: Mittelpunkt des Billboards<br>`camera`: Kameraposition<br>`fallbackForward`: Blickrichtung der Kamera; wird genutzt, wenn die Kamera genau darüber steht | Basis | – |

## `BillboardOrientation.Basis`

```text
static final record BillboardOrientation.Basis
```

Orthonormale Basis eines Billboards.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `right` | `Vec3` | Rechtsachse |
| `up` | `Vec3` | Hochachse |
| `normal` | `Vec3` | Normale (zur Kamera) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Basis(Vec3 right, Vec3 up, Vec3 normal)` | – | `right`<br>`up`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 right()` | – | – | – | – |
| `Vec3 up()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |

## `BillboardOrientation.Mode`

```text
static final enum BillboardOrientation.Mode
```

Art der Ausrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPHERICAL` | Normale zeigt voll zur Kamera. |
| `CYLINDRICAL_Y` | Zylindrisch: Hochachse bleibt Welt-Y, die Normale bleibt horizontal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BillboardOrientation.Mode[] values()` | – | – | – | – |
| `static BillboardOrientation.Mode valueOf(String name)` | – | `name` | – | – |

## `BillboardOrientation.SortKey`

```text
static final record BillboardOrientation.SortKey
```

Sortiereintrag eines Billboards.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `viewDepth` | `double` | Tiefe entlang der Blickachse (größer = weiter weg) |
| `zBias` | `double` | Bias; größer zieht die Ebene nach vorn |
| `id` | `long` | eindeutige Kennung, entscheidet deckungsgleiche Ebenen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SortKey(double viewDepth, double zBias, long id)` | – | `viewDepth`<br>`zBias`<br>`id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double viewDepth()` | – | – | – | – |
| `double zBias()` | – | – | – | – |
| `long id()` | – | – | – | – |

## `BillboardShadowProxy`

```text
final class BillboardShadowProxy implements CascadedShadowMaps.CasterScene
```

2.5D-Billboard-Shadow-Caster-Proxy (`#1633`): Silhouette-Cutout-Extrusion für 2D-Charaktere. Ein kamera-zugewandtes Sprite würde bei seitlichem Licht kantenparallel gesehen und seinen Schatten verlieren. Der Proxy ist stattdessen eine lichtausgerichtete Ebene: sie enthält die Welt-Hoch-Achse der Figur, ihre Normale zeigt horizontal zur Sonne (Azimut folgt der Lichtrichtung), und sie trägt das Alpha-Test-Cutout des Sprites (`AlphaMask`). Rendert man diese Ebene in alle Shadow-Cascades, entsteht auf den Empfängern (z. B. Treppenstufen) die korrekte schräg projizierte Silhouette der Figur — unabhängig vom Sonnenazimut, mit der perspektivischen Streckung durch den Lichteinfallswinkel. Die Klasse ist ein `CascadedShadowMaps.CasterScene`: `firstHit` schneidet den Lichtstrahl mit den Proxy-Ebenen (Alpha-Test) und einer optionalen statischen Szene und liefert den nächsten Treffer, wie ihn die Rasterisierung der Cascade-Tiefenpässe ergibt. `GlPass` zeichnet dieselben Proxys mit Alpha-Test in einen Tiefenpuffer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core uniform mat4 uLightViewProj; uniform vec4 uFeet; uniform vec4 uRight; uniform vec4 uUp; out vec2 vUv; void main() { vec2 c = vec2(float(gl_VertexID & 1), float((gl_VertexID >> 1) & 1)); vec3 world = uFeet.xyz + uRight.xyz * (c.x - 0.5) + uUp.xyz * c.y; vUv = vec2(c.x, 1.0 - c.y); gl_Position = uLightViewProj * vec4(world, 1.0); } "` | GLSL-330-Vertex-Shader: Proxy-Quad aus `gl_VertexID` (Triangle-Strip) in Licht-Clip-Koordinaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uColor; uniform float uAlphaCutoff; in vec2 vUv; out vec4 fragColor; void main() { if (texture(uColor, vUv).a < uAlphaCutoff) { discard; } fragColor = vec4(1.0); } "` | GLSL-330-Fragment-Shader: Alpha-Test des Cutouts; geschrieben wird nur Tiefe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BillboardShadowProxy(CascadedShadowMaps.CasterScene staticScene)` | Erzeugt den Proxy-Satz. | `staticScene`: statische Schattenwerfer (z. B. Treppe) oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BillboardShadowProxy add(BillboardShadowProxy.Sprite sprite)` | Registriert ein Sprite. | `sprite`: Sprite | dieser Proxy-Satz | – |
| `void orient(Vec3 lightDir)` | Richtet alle Proxys am Licht aus (je Bild vor dem Cascade-Rendering aufrufen, z. B. bei rotierender Sonne). | `lightDir`: Richtung, in die das Licht scheint | – | – |
| `static BillboardShadowProxy.Proxy orientProxy(BillboardShadowProxy.Sprite sprite, Vec3 lightDir)` | Berechnet die lichtausgerichtete Proxy-Ebene eines Sprites. | `sprite`: Sprite<br>`lightDir`: Lichtrichtung (normiert) | Proxy; bei (fast) senkrechtem Licht behält die Ebene die Ausrichtung der Kamera-Rechtsachse | – |
| `List<BillboardShadowProxy.Proxy> proxies()` | Liefert die aktuell ausgerichteten Proxys. | – | unveränderliche Liste | – |
| `static double hitProxy(BillboardShadowProxy.Proxy proxy, Vec3 origin, Vec3 direction, double maxT)` | Schneidet einen Strahl mit einer Proxy-Ebene und prüft den Alpha-Test. | `proxy`: Proxy<br>`origin`: Strahlursprung<br>`direction`: Strahlrichtung<br>`maxT`: maximale Strecke | Strecke bis zum undurchsichtigen Treffer oder `Double.POSITIVE_INFINITY` | – |
| `double firstHit(Vec3 origin, Vec3 direction, double maxT)` | – | `origin`<br>`direction`<br>`maxT` | – | – |
| `static boolean overlapsCascade(BillboardShadowProxy.Proxy proxy, CascadedShadowMaps.Cascade cascade, Vec3 lightRight, Vec3 lightUp)` | Prüft, ob die Proxy-Ebene eines Sprites das Licht-Fenster einer Cascade berührt (Rendern in jede Cascade, die den Werfer überlappt). | `proxy`: Proxy<br>`cascade`: Cascade-Zustand nach `CascadedShadowMaps#update`<br>`lightRight`: Rechtsachse des Licht-Raums<br>`lightUp`: Hochachse des Licht-Raums | `true`, wenn die Proxy-Ebene im Fenster der Cascade liegt | – |

## `BillboardShadowProxy.AlphaMask`

```text
static final record BillboardShadowProxy.AlphaMask
```

Alpha-Maske eines Sprites (Zeile 0 = Oberkante).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Texeln |
| `height` | `int` | Höhe in Texeln |
| `opaque` | `boolean[]` | `width·height` Flags, `true` = undurchsichtig (Alpha über der Schwelle) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlphaMask(int width, int height, boolean[] opaque)` | – | `width`<br>`height`<br>`opaque` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BillboardShadowProxy.AlphaMask fromAlpha(int width, int height, float[] alpha, float cutoff)` | Erzeugt eine Maske aus Alpha-Werten. | `width`: Breite<br>`height`: Höhe<br>`alpha`: Alpha je Texel (`0..1`)<br>`cutoff`: Alpha-Schwelle des Tests | Maske | – |
| `boolean opaqueAt(double u, double v)` | Tastet die Maske ab. | `u`: horizontal `0..1`<br>`v`: vertikal `0..1` (0 = Oberkante) | `true`, wenn der Texel undurchsichtig ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean[] opaque()` | – | – | – | – |

## `BillboardShadowProxy.GlPass`

```text
static final class BillboardShadowProxy.GlPass implements AutoCloseable
```

GPU-Ausführung: zeichnet einen Proxy mit Alpha-Test in den gebundenen Tiefenpuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(BillboardShadowProxy.Proxy proxy, int colorTex, float[] lightViewProj, float alphaCutoff)` | Zeichnet den Proxy eines Sprites. | `proxy`: Proxy<br>`colorTex`: Sprite-Textur (Alpha = Cutout)<br>`lightViewProj`: Licht-View-Projektion der Cascade (16 Floats, column-major)<br>`alphaCutoff`: Alpha-Schwelle | – | – |
| `void close()` | – | – | – | – |

## `BillboardShadowProxy.Proxy`

```text
static final record BillboardShadowProxy.Proxy
```

Lichtausgerichtete Proxy-Ebene eines Sprites.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sprite` | `BillboardShadowProxy.Sprite` | Quell-Sprite |
| `normal` | `Vec3` | horizontale Ebenennormale (zur Sonne) |
| `right` | `Vec3` | Rechtsachse der Ebene in Richtung der Kamera-Rechtsachse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Proxy(BillboardShadowProxy.Sprite sprite, Vec3 normal, Vec3 right)` | – | `sprite`<br>`normal`<br>`right` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `BillboardShadowProxy.Sprite sprite()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |
| `Vec3 right()` | – | – | – | – |

## `BillboardShadowProxy.Sprite`

```text
static final record BillboardShadowProxy.Sprite
```

Ein Charakter-Sprite als Schattenwerfer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `feet` | `Vec3` | Fußpunkt (Mitte der Unterkante, Welt) |
| `width` | `double` | Breite in Metern |
| `height` | `double` | Höhe in Metern |
| `cameraRight` | `Vec3` | Rechtsachse der Kamera (bestimmt die Spiegelrichtung des Cutouts) |
| `mask` | `BillboardShadowProxy.AlphaMask` | Alpha-Maske |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sprite(Vec3 feet, double width, double height, Vec3 cameraRight, BillboardShadowProxy.AlphaMask mask)` | – | `feet`<br>`width`<br>`height`<br>`cameraRight`<br>`mask` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 feet()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `Vec3 cameraRight()` | – | – | – | – |
| `BillboardShadowProxy.AlphaMask mask()` | – | – | – | – |

## `BindlessDescriptorHeap`

```text
final class BindlessDescriptorHeap
```

Globaler Bindless-Descriptor-Heap mit Descriptor-Indexing (`#4623`). Modelliert genau ein Descriptor-Set mit drei `UPDATE_AFTER_BIND | PARTIALLY_BOUND`-Array-Bindings (Sampled-Images, Storage-Buffer, Sampler) mit je bis zu `MAX_DESCRIPTORS` Einträgen. Das Set wird einmal gebunden; neue Ressourcen werden per Update-after-bind in freie Slots geschrieben, ohne das Set neu zu binden. Shader adressieren Ressourcen über 32-Bit-Handles im Push-Constant-Block: 31..30 Descriptor-Typ (`DescriptorType#ordinal()`) 29..20 Generation (10 Bit, erkennt veraltete Handles nach Slot-Wiederverwendung) 19..0 Slot-Index (bis 1 048 575 ≥ `MAX_DESCRIPTORS`) Freigaben werden mit der Frame-Nummer der letzten Nutzung vorgemerkt und erst nach `retireFrames(long)` — wenn die GPU diesen Frame abgeschlossen hat — in die Freiliste übernommen. Ein Slot wird so nie überschrieben, solange ein Frame-in-Flight ihn noch liest. Die Buchführung ist allokationsfrei (Freilisten als `int`-Stapel, Freigaben als Ringpuffer).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DESCRIPTORS` | `int` | `500000` | Maximale Einträge je Binding. |
| `INVALID_HANDLE` | `int` | `-1` | Ungültiges Handle. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindlessDescriptorHeap(int capacityPerType)` | Erzeugt einen Heap. | `capacityPerType`: Einträge je Binding (`1..``MAX_DESCRIPTORS`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<BindlessDescriptorHeap.Binding> layout()` | Set-Layout des globalen Sets. | – | Bindings 0..2 | – |
| `void recordSetBind()` | Vermerkt das (einmalige) Binden des globalen Sets (`vkCmdBindDescriptorSets`). | – | – | – |
| `int setBindCount()` | Anzahl der bisherigen Set-Bindungen. | – | Anzahl | – |
| `int allocate(BindlessDescriptorHeap.DescriptorType type, Object resource)` | Belegt einen Slot und schreibt den Descriptor (Update-after-bind). | `type`: Descriptor-Typ<br>`resource`: Ressource (Image-View, Buffer, Sampler) | 32-Bit-Handle | `IllegalStateException`: wenn das Binding voll ist |
| `void update(int handle, Object resource)` | Überschreibt den Descriptor eines gültigen Handles. | `handle`: Handle<br>`resource`: neue Ressource | – | – |
| `Object resolve(int handle)` | Löst ein Handle wie der Shader auf. | `handle`: Handle | Ressource | `IllegalStateException`: bei ungültigem oder veraltetem Handle |
| `boolean isValid(int handle)` | Prüft, ob ein Handle gültig (belegt und aktuelle Generation) ist. | `handle`: Handle | `true`, wenn gültig | – |
| `void release(int handle, long lastUsedInFrame)` | Merkt ein Handle zur Freigabe vor; der Slot bleibt bis `retireFrames(long)` belegt. | `handle`: Handle<br>`lastUsedInFrame`: Frame-Nummer der letzten GPU-Nutzung (monoton nicht fallend) | – | `IllegalStateException`: bei ungültigem oder bereits vorgemerktem Handle |
| `int retireFrames(long completedFrame)` | Übernimmt alle Freigaben, deren Frame die GPU abgeschlossen hat, in die Freilisten. | `completedFrame`: zuletzt abgeschlossener Frame (z. B. Timeline-Wert) | Anzahl recycelter Slots | – |
| `int liveCount(BindlessDescriptorHeap.DescriptorType type)` | Anzahl belegter Slots (inkl. vorgemerkter Freigaben). | `type`: Descriptor-Typ | Anzahl | – |
| `int highWaterMark(BindlessDescriptorHeap.DescriptorType type)` | Höchster je benutzter Slot + 1 (partiell gebundenes Array: alles darüber ist ungeschrieben). | `type`: Descriptor-Typ | High-Water-Mark | – |
| `int pendingReleaseCount()` | Anzahl vorgemerkter, noch nicht recycelter Freigaben. | – | Anzahl | – |
| `long descriptorWrites()` | Anzahl geschriebener Descriptoren (`vkUpdateDescriptorSets`-Einträge). | – | Anzahl | – |
| `int capacity()` | Kapazität je Binding. | – | Kapazität | – |
| `static BindlessDescriptorHeap.DescriptorType typeOf(int handle)` | Descriptor-Typ eines Handles. | `handle`: Handle | Typ | – |
| `static int indexOf(int handle)` | Slot-Index eines Handles (der Shader indiziert damit das Binding-Array). | `handle`: Handle | Index | – |
| `static int generationOf(int handle)` | Generation eines Handles. | `handle`: Handle | Generation | – |
| `String toString()` | – | – | – | – |

## `BindlessDescriptorHeap.Binding`

```text
static final record BindlessDescriptorHeap.Binding
```

Binding-Beschreibung des globalen Set-Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `binding` | `int` | Binding-Nummer |
| `type` | `BindlessDescriptorHeap.DescriptorType` | Descriptor-Typ |
| `count` | `int` | Array-Größe |
| `flags` | `Set<String>` | `VkDescriptorBindingFlags` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binding(int binding, BindlessDescriptorHeap.DescriptorType type, int count, Set<String> flags)` | – | `binding`<br>`type`<br>`count`<br>`flags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int binding()` | – | – | – | – |
| `BindlessDescriptorHeap.DescriptorType type()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `Set<String> flags()` | – | – | – | – |

## `BindlessDescriptorHeap.DescriptorType`

```text
static final enum BindlessDescriptorHeap.DescriptorType
```

Descriptor-Typ eines Bindings.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAMPLED_IMAGE` | `VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE` (Binding 0). |
| `STORAGE_BUFFER` | `VK_DESCRIPTOR_TYPE_STORAGE_BUFFER` (Binding 1). |
| `SAMPLER` | `VK_DESCRIPTOR_TYPE_SAMPLER` (Binding 2). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BindlessDescriptorHeap.DescriptorType[] values()` | – | – | – | – |
| `static BindlessDescriptorHeap.DescriptorType valueOf(String name)` | – | `name` | – | – |

## `BindlessTexturePool`

```text
final class BindlessTexturePool implements AutoCloseable
```

Bindless-Texture-Registry (`#1504`): nutzt `GL_ARB_bindless_texture`, sonst (z. B. Apple Silicon) automatisch `GL_TEXTURE_2D_ARRAY`-Seiten je Bildgröße. Verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BindlessTexturePool(int layersPerPage)` | Erzeugt den Pool mit dem per Feature-Probe gewählten Pfad. | `layersPerPage`: Layer je Array-Seite | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BindlessTexturePool.Path choose(boolean bindlessSupported)` | Pfadwahl aus dem Probe-Ergebnis. | `bindlessSupported`: ob die Extension vorhanden ist | Pfad | – |
| `BindlessTexturePool.Path path()` | Gewählter Pfad. | – | Pfad | – |
| `BindlessTexturePool.Ref register(int width, int height, ByteBuffer rgba)` | Lädt ein RGBA8-Bild und registriert es. | `width`: Breite<br>`height`: Höhe<br>`rgba`: direkter Puffer mit `width·height·4` Bytes | Verweis | – |
| `int pageCount()` | Anzahl der Array-Seiten. | – | Seiten | – |
| `void close()` | – | – | – | – |

## `BindlessTexturePool.Path`

```text
static final enum BindlessTexturePool.Path
```

Gewählter Pfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BINDLESS` | Bindless-Handles. |
| `TEXTURE_2D_ARRAY` | Texture-Arrays. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BindlessTexturePool.Path[] values()` | – | – | – | – |
| `static BindlessTexturePool.Path valueOf(String name)` | – | `name` | – | – |

## `BindlessTexturePool.Ref`

```text
static final record BindlessTexturePool.Ref
```

Verweis auf eine registrierte Textur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `texture` | `int` | GL-Textur |
| `layer` | `int` | Array-Layer (`0` beim Bindless-Pfad) |
| `handle` | `long` | Bindless-Handle (`0` beim Array-Pfad) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ref(int texture, int layer, long handle)` | – | `texture`<br>`layer`<br>`handle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int texture()` | – | – | – | – |
| `int layer()` | – | – | – | – |
| `long handle()` | – | – | – | – |

## `BlendListCamera`

```text
final class BlendListCamera
```

BlendList-Kamera (`#1665`): spielt eine Liste von Shots mit Haltezeit und Blend-Kurve ab. Der Zustand ergibt sich allein aus der Gesamtzeit, große und kleine Zeitschritte liefern daher dasselbe Ergebnis.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlendListCamera(List<BlendListCamera.Shot> shots, Runnable onEnd)` | Erzeugt die Sequenz. | `shots`: Shots (mindestens einer)<br>`onEnd`: End-Signal, wird genau einmal ausgelöst | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double duration()` | Gesamtdauer der Sequenz. | – | Sekunden | – |
| `boolean isFinished()` | Gibt an, ob das Ende erreicht ist. | – | `true` nach dem End-Signal | – |
| `VirtualCamera.State update(double dt)` | Schreitet fort und liefert den Kamerazustand. | `dt`: Zeitschritt in Sekunden | Zustand | – |

## `BlendListCamera.Shot`

```text
static final record BlendListCamera.Shot
```

Ein Eintrag der Sequenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `camera` | `VirtualCamera` | Kamera |
| `hold` | `double` | Haltezeit in Sekunden |
| `curve` | `CameraBrain.BlendCurve` | Kurve der Überblendung vom Vorgänger (`CUT` = harter Schnitt) |
| `blendSeconds` | `double` | Dauer der Überblendung (beim ersten Shot und bei `CUT` ohne Wirkung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shot(VirtualCamera camera, double hold, CameraBrain.BlendCurve curve, double blendSeconds)` | Validiert den Shot. | `camera`: Kamera<br>`hold`: Haltezeit<br>`curve`: Kurve<br>`blendSeconds`: Blenddauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VirtualCamera camera()` | – | – | – | – |
| `double hold()` | – | – | – | – |
| `CameraBrain.BlendCurve curve()` | – | – | – | – |
| `double blendSeconds()` | – | – | – | – |

## `BlendSpace1D`

```text
final class BlendSpace1D
```

1D-Blend-Space (`#4828`): Clips auf einer Parameterachse, linear zwischen den beiden Nachbarn gemischt. Außerhalb des Bereichs wird geklemmt; auf einem Sample-Wert wird ausschließlich dessen Clip abgetastet. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlendSpace1D(SkeletonAsset skeleton, List<BlendSpace1D.Sample> samples)` | Erzeugt einen Blend-Space. | `skeleton`: Skelett aller Clips<br>`samples`: mindestens ein Sample mit paarweise verschiedenen Werten (wird nach `x` sortiert) | `IllegalArgumentException`: bei leerer Liste oder doppelten Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BlendSpace1D.Weights weights(float x)` | Berechnet die Gewichte für einen Parameterwert. | `x`: Parameter | Gewichte | – |
| `void evaluate(float x, float phase, PoseBuffer out, int pose)` | Mischt die Pose für einen Parameterwert. | `x`: Parameter<br>`phase`: normierte Zeit `0..1`<br>`out`: Zielpuffer<br>`pose`: Zielpose | – | – |

## `BlendSpace1D.Sample`

```text
static final record BlendSpace1D.Sample
```

Clip an einer Parameterposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Parameterwert |
| `clip` | `PoseSource` | Clip |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(float x, PoseSource clip)` | – | `x`<br>`clip` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `PoseSource clip()` | – | – | – | – |

## `BlendSpace1D.Weights`

```text
static final record BlendSpace1D.Weights
```

Gewichte zweier Nachbarn; die Summe ist 1.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `int` | unterer Sample-Index (in Parameterreihenfolge) |
| `b` | `int` | oberer Sample-Index |
| `wa` | `double` | Gewicht von `a` |
| `wb` | `double` | Gewicht von `b` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Weights(int a, int b, double wa, double wb)` | – | `a`<br>`b`<br>`wa`<br>`wb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int a()` | – | – | – | – |
| `int b()` | – | – | – | – |
| `double wa()` | – | – | – | – |
| `double wb()` | – | – | – | – |

## `BlendSpace2D`

```text
final class BlendSpace2D
```

2D-Blend-Space mit Delaunay-Triangulierung (`#4828`). Jeder Clip liegt an einem Punkt des Parameterraums. Ein Parameterpunkt wird mit den baryzentrischen Gewichten der enthaltenden Delaunay-Zelle gemischt; Punkte außerhalb der konvexen Hülle werden auf den nächsten Hüllpunkt geklemmt. Auf einem Sample-Punkt wird ausschließlich dessen Clip abgetastet (bitgleich). Die Clips werden an derselben normierten Phase abgetastet (`phase · duration`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlendSpace2D(SkeletonAsset skeleton, List<BlendSpace2D.Sample> samples)` | Trianguliert die Sample-Punkte. | `skeleton`: Skelett aller Clips<br>`samples`: mindestens drei nicht kollineare Samples mit paarweise verschiedenen Positionen | `IllegalArgumentException`: bei zu wenigen, doppelten oder kollinearen Punkten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Anzahl der Delaunay-Dreiecke. | – | Dreiecke | – |
| `int[] triangle(int index)` | Sample-Indizes eines Dreiecks (gegen den Uhrzeigersinn). | `index`: Dreieck | Kopie des Indextripels | – |
| `BlendSpace2D.Weights weights(float x, float y)` | Berechnet die Gewichte für einen Parameterpunkt. | `x`: erster Parameter<br>`y`: zweiter Parameter | Gewichte (Summe 1, alle ≥ 0 bis auf Rundung) | – |
| `void evaluate(float x, float y, float phase, PoseBuffer out, int pose)` | Mischt die Pose für einen Parameterpunkt. | `x`: erster Parameter<br>`y`: zweiter Parameter<br>`phase`: normierte Zeit `0..1`<br>`out`: Zielpuffer<br>`pose`: Zielpose | – | – |

## `BlendSpace2D.Sample`

```text
static final record BlendSpace2D.Sample
```

Clip an einer Parameterposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | erster Parameter |
| `y` | `float` | zweiter Parameter |
| `clip` | `PoseSource` | Clip |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(float x, float y, PoseSource clip)` | – | `x`<br>`y`<br>`clip` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `PoseSource clip()` | – | – | – | – |

## `BlendSpace2D.Weights`

```text
static final record BlendSpace2D.Weights
```

Gewichte einer Zelle; die Summe ist 1.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `a` | `int` | erster Sample-Index |
| `b` | `int` | zweiter Sample-Index |
| `c` | `int` | dritter Sample-Index |
| `wa` | `double` | Gewicht von `a` |
| `wb` | `double` | Gewicht von `b` |
| `wc` | `double` | Gewicht von `c` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Weights(int a, int b, int c, double wa, double wb, double wc)` | – | `a`<br>`b`<br>`c`<br>`wa`<br>`wb`<br>`wc` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int a()` | – | – | – | – |
| `int b()` | – | – | – | – |
| `int c()` | – | – | – | – |
| `double wa()` | – | – | – | – |
| `double wb()` | – | – | – | – |
| `double wc()` | – | – | – | – |

## `BoneNode2D`

```text
final class BoneNode2D
```

Knoten einer 2D-Knochenhierarchie (`#1042`): lokale Translation, Rotation (Radiant), Skalierung und Länge sowie die zuletzt von `Skeleton2D#update()` berechnete Weltmatrix. Die lokale Matrix ist `T · R · S`; die Weltmatrix ist `Welt(Eltern) · Lokal`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Knochens (im Skelett eindeutig). | – | Name | – |
| `BoneNode2D parent()` | Elternknochen. | – | Elternknochen oder `null` für eine Wurzel | – |
| `List<BoneNode2D> children()` | Kindknochen. | – | unveränderliche Sicht auf die Kinder | – |
| `BoneNode2D setLocal(double x, double y, double rotation, double scaleX, double scaleY)` | Setzt die lokale Transformation. | `x`: lokale Translation X<br>`y`: lokale Translation Y<br>`rotation`: lokale Rotation in Radiant<br>`scaleX`: lokale Skalierung X<br>`scaleY`: lokale Skalierung Y | `this` | – |
| `BoneNode2D setRotation(double rotation)` | Setzt nur die lokale Rotation. | `rotation`: Rotation in Radiant | `this` | – |
| `double rotation()` | Lokale Rotation. | – | Rotation in Radiant | – |
| `double length()` | Knochenlänge entlang der lokalen X-Achse. | – | Länge | – |
| `KagayakiMath2D.Mat3x2 localMatrix()` | Lokale Matrix `T · R · S`, aus den aktuellen Werten berechnet. | – | interne Matrix (nicht verändern) | – |
| `KagayakiMath2D.Mat3x2 worldMatrix()` | Zuletzt berechnete Weltmatrix. | – | interne Matrix (nicht verändern) | – |
| `double worldX()` | Welt-X des Gelenks (Knochenursprung). | – | X | – |
| `double worldY()` | Welt-Y des Gelenks (Knochenursprung). | – | Y | – |
| `double tipX()` | Welt-X der Knochenspitze (`Weltmatrix · (Länge, 0)`). | – | X | – |
| `double tipY()` | Welt-Y der Knochenspitze (`Weltmatrix · (Länge, 0)`). | – | Y | – |

## `BoneSocket`

```text
final record BoneSocket
```

Benannter Socket mit Offset-Transform an einem Bone (`#4850`) für Waffen, Hüte und VFX. Die angehängten Objekte werden über `Rig` geführt: `Rig#update` wird nach der Animations- und IK-Auswertung eines Frames aufgerufen und berechnet die Socket-Matrizen direkt aus der Pose dieses Frames, ohne Zwischenspeicher aus dem Vorframe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Socket-Name |
| `bone` | `String` | Name des tragenden Bones |
| `offset` | `Matrix4f` | Transform relativ zum Bone (wird kopiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoneSocket(String name, String bone, Matrix4f offset)` | Prüft die Werte und kopiert den Offset. | `name`: eindeutiger Socket-Name<br>`bone`: Name des tragenden Bones<br>`offset`: Transform relativ zum Bone | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Matrix4f offset()` | Liefert den Offset. | – | Kopie des Offsets | – |
| `BoneSocket child(String childName, Matrix4f childOffset)` | Erzeugt einen Socket, der relativ zu diesem sitzt (z. B. Griff oder Mündung an einer Waffe). | `childName`: Name des neuen Sockets<br>`childOffset`: Transform relativ zu diesem Socket | neuer Socket am selben Bone | – |
| `Matrix4f modelMatrix(SkeletonAsset skeleton, float[] modelMatrices)` | Berechnet die Socket-Matrix im Modellraum. | `skeleton`: Skelett<br>`modelMatrices`: Modellmatrizen der Pose (`16` Floats je Bone) | `Bone-Modellmatrix · Offset` | `IllegalArgumentException`: wenn das Skelett den Bone nicht kennt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String bone()` | – | – | – | – |

## `BoneSocket.Rig`

```text
static final class BoneSocket.Rig
```

Sockets und Attachments eines Charakters.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rig(SkeletonAsset skeleton)` | Erstellt ein leeres Rig. | `skeleton`: Skelett des Charakters | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(BoneSocket socket)` | Registriert einen Socket. | `socket`: Socket | – | `IllegalArgumentException`: bei unbekanntem Bone oder doppeltem Namen |
| `void attach(String socketName, Consumer<Matrix4f> target)` | Hängt ein Objekt an einen Socket. | `socketName`: Socket<br>`target`: erhält bei jedem `update` die Welt-Matrix (Kopie behalten, Instanz wird wiederverwendet) | – | – |
| `boolean detach(String socketName, Consumer<Matrix4f> target)` | Löst ein Objekt vom Socket. | `socketName`: Socket<br>`target`: zuvor angehängtes Objekt | `true`, wenn es angehängt war | – |
| `void update(PoseBuffer pose, int poseIndex, Matrix4f characterWorld)` | Hierarchie-Update nach der Animation: berechnet alle Socket-Matrizen aus der Pose und schiebt sie an die angehängten Objekte. | `pose`: ausgewertete Pose dieses Frames<br>`poseIndex`: Posenindex<br>`characterWorld`: Welt-Transform des Charakters | – | – |
| `Matrix4f worldMatrix(String socketName)` | Liefert die Welt-Matrix des letzten Updates. | `socketName`: Socket | Kopie der Matrix | – |

## `BookPageCurl3D`

```text
final class BookPageCurl3D
```

Isometrische Buchseiten-Biegung für 3D-Tagebücher (Kapitel 4, `#1782`). Die Seite wird als Bogen um die Heftkante (Spine bei `s = 0`) gebogen. Der Biegewinkel ist `phi = pi * t` für Fortschritt `t` in `[0, 1]`, der Biegeradius `r = W / phi`. Jeder Punkt mit Bogenabstand `s` zur Kante liegt damit bei `theta = s / r` auf dem Kreisbogen. Die Bogenlänge vom Spine bis zur Kante ist dadurch exakt `W` für jedes `t`; die Seite dehnt sich nicht. Alle Zeilen der Seite (Parameter `y`) folgen derselben Biegung, daher ist die Abbildung zylindrisch, nicht konisch mit zeilenabhängigem Radius. Dies ist das CPU-Referenzmodell der Vertex-Abbildung. Ein GLSL-Vertex-Shader mit GPU-Test ist nicht Teil dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BEND_RADIANS` | `double` | `3.141592653589793` | Maximaler Biegewinkel in Radiant, bei `t = 1`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Vec3 bend(double arcFromSpine, double y, double pageWidth, double t)` | Position eines Seitenpunkts nach der Biegung. | `arcFromSpine`: Bogenabstand zur Heftkante, zwischen 0 und `pageWidth`<br>`y`: Höhe auf der Seite, unverändert<br>`pageWidth`: Seitenbreite, positiv<br>`t`: Fortschritt des Umblätterns, zwischen 0 und 1 | Weltposition des Punkts | `IllegalArgumentException`: wenn Breite oder Fortschritt außerhalb des gültigen Bereichs liegen |
| `static double arcLength(double pageWidth, double t, double y, int samples)` | Bogenlänge vom Spine bis zur Kante, berechnet als Summe feiner Sehnen über `samples` Abschnitte. | `pageWidth`: Seitenbreite, positiv<br>`t`: Fortschritt, zwischen 0 und 1<br>`y`: Höhe der Zeile<br>`samples`: Anzahl der Abschnitte, mindestens 1 | geschätzte Bogenlänge; sie unterschätzt die echte Länge nur um höchstens `O(1 / samples^2)` | `IllegalArgumentException`: bei ungültigen Argumenten |

## `BoxProjectedProbes`

```text
final class BoxProjectedProbes
```

Parallax-korrigierte Box-Projected-IBL-Reflection-Probes (`#1635`). Eine Probe ist eine lokale Raum-Cubemap, aufgenommen an einer Position innerhalb eines Proxy-Volumens (AABB, z. B. Thronsaal oder Flur). Beim Nachschlagen wird der Reflexionsstrahl nicht unendlich weit angenommen, sondern ab dem Oberflächenpunkt gegen die AABB geschnitten; der Cubemap-Lookup nutzt die Richtung vom Probenzentrum zum Schnittpunkt (`parallaxCorrect`, Methode nach Lagarde). Damit bleibt das Spiegelbild eines Raumdetails (z. B. einer Säule an der Wand) an seiner Weltposition verankert, während die Kamera wandert. Überlappende Probes werden über ihr Proxy-Gewicht gemischt: das Gewicht einer Probe steigt von `0` am Rand der AABB über die Überblendstrecke glatt auf `1` (`weight`); `weights` normiert die Gewichte so, dass die Summe `1` ergibt, wobei ein fehlender Anteil an die Fallback-Cubemap (Himmel/global) geht. Dadurch gibt es beim Übergang zwischen Probes keine Sprünge.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core vec3 boxProject(vec3 worldPos, vec3 R, vec3 boxMin, vec3 boxMax, vec3 probePos) { vec3 first = (boxMax - worldPos) / R; vec3 second = (boxMin - worldPos) / R; vec3 furthest = max(first, second); float t = min(min(furthest.x, furthest.y), furthest.z); return worldPos + R * t - probePos; } float probeWeight(vec3 worldPos, vec3 boxMin, vec3 boxMax, float blendDistance) { vec3 d = min(worldPos - boxMin, boxMax - worldPos); float m = min(min(d.x, d.y), d.z); float t = clamp(m / blendDistance, 0.0, 1.0); return t * t * (3.0 - 2.0 * t); } "` | GLSL-330-Auszug: Parallax-Korrektur und glatte Randgewichtung einer Probe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BoxProjectedProbes.Capture capture(BoxProjectedProbes.Probe probe, BoxProjectedProbes.Tracer tracer, int size)` | Nimmt die Cubemap einer Probe auf. | `probe`: Probe<br>`tracer`: Szene<br>`size`: Kantenlänge einer Seite | Aufnahme | – |
| `static Vec3 parallaxCorrect(Vec3 worldPos, Vec3 reflect, BoxProjectedProbes.Probe probe)` | Korrigiert die Lookup-Richtung per Box-Projektion (Strahl ab Oberflächenpunkt gegen die Proxy-AABB). Liegt der Punkt außerhalb der AABB, bleibt die Richtung unverändert. | `worldPos`: Oberflächenpunkt (Welt)<br>`reflect`: Reflexionsrichtung (Welt, nicht notwendig normiert)<br>`probe`: Probe | normierte Lookup-Richtung für die Cubemap der Probe | – |
| `static double weight(Vec3 worldPos, BoxProjectedProbes.Probe probe)` | Berechnet das Proxy-Gewicht einer Probe an einem Punkt: `0` außerhalb und am Rand der AABB, `1` ab `blendDistance` Abstand zum Rand, dazwischen glatt (`smoothstep`). | `worldPos`: Punkt (Welt)<br>`probe`: Probe | Gewicht `0..1` | – |
| `static double[] weights(List<BoxProjectedProbes.Probe> probes, Vec3 worldPos)` | Normierte Mischgewichte aller Probes plus Fallback. Überschreitet die Summe der Probe-Gewichte `1`, werden sie normiert; sonst erhält die Fallback-Cubemap den Rest. | `probes`: Probes<br>`worldPos`: Punkt (Welt) | Gewichte je Probe, als letztes Element der Fallback-Anteil; Summe stets `1` | – |
| `static double[] reflection(List<BoxProjectedProbes.Probe> probes, List<BoxProjectedProbes.Capture> captures, BoxProjectedProbes.Capture fallback, Vec3 worldPos, Vec3 reflect)` | Wertet die Reflexion aus allen Probes aus: je Probe parallax-korrigierter Lookup, gemischt nach `weights`; der Fallback wird unkorrigiert (unendlich weit) abgetastet. | `probes`: Probes<br>`captures`: Aufnahmen, parallel zu `probes`<br>`fallback`: Fallback-Aufnahme (z. B. Himmel)<br>`worldPos`: Oberflächenpunkt<br>`reflect`: Reflexionsrichtung | gemischtes RGB | – |

## `BoxProjectedProbes.Capture`

```text
static final record BoxProjectedProbes.Capture
```

Aufgenommene Cubemap einer Probe mit Farbe und Trefferstrecke je Texel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `size` | `int` | Kantenlänge einer Seite |
| `color` | `float[][]` | RGB-Floats je Seite (`size·size·3`) |
| `distance` | `float[][]` | Trefferstrecke je Seite (`size·size`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Capture(int size, float[][] color, float[][] distance)` | – | `size`<br>`color`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] sample(Vec3 d)` | Tastet die Farbe in Richtung `d` ab (Nächster-Nachbar). | `d`: Richtung (nicht notwendig normiert) | RGB | – |
| `double sampleDistance(Vec3 d)` | Liefert die gespeicherte Trefferstrecke des Texels in Richtung `d`. | `d`: Richtung (nicht notwendig normiert) | Strecke vom Probenzentrum | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int size()` | – | – | – | – |
| `float[][] color()` | – | – | – | – |
| `float[][] distance()` | – | – | – | – |

## `BoxProjectedProbes.Probe`

```text
static final record BoxProjectedProbes.Probe
```

Eine Reflection-Probe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Aufnahmeposition der Cubemap (innerhalb der AABB) |
| `boxMin` | `Vec3` | Minimum der Proxy-AABB |
| `boxMax` | `Vec3` | Maximum der Proxy-AABB |
| `blendDistance` | `double` | Überblendstrecke vom Rand nach innen (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Probe(Vec3 position, Vec3 boxMin, Vec3 boxMax, double blendDistance)` | Prüft die Parameter. | `position`<br>`boxMin`<br>`boxMax`<br>`blendDistance` | `IllegalArgumentException`: bei umgekehrter AABB oder nicht positiver Überblendstrecke |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 boxMin()` | – | – | – | – |
| `Vec3 boxMax()` | – | – | – | – |
| `double blendDistance()` | – | – | – | – |

## `BoxProjectedProbes.Tracer`

```text
static interface BoxProjectedProbes.Tracer
```

Strahlverfolgung der Szene für die Aufnahme einer Probe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] trace(Vec3 origin, Vec3 direction)` | Verfolgt einen Strahl. | `origin`: Startpunkt<br>`direction`: normierte Richtung | `{r, g, b, t}` mit Farbe und Strecke bis zum Treffer | – |

## `BreadcrumbTrail`

```text
final class BreadcrumbTrail
```

Breadcrumb-Marker für die Device-Lost-Diagnose (`#4648`): Vor und nach jedem Pass wird ein Marker geschrieben (`vkCmdWriteBufferMarkerAMD` bzw. `vkCmdSetCheckpointNV`); nach `VK_ERROR_DEVICE_LOST` verrät der letzte gelesene Marker, welcher Pass die GPU zum Absturz brachte. Ohne Treiber-Erweiterung bleibt nur `Backend#CPU_SUBMISSION`: dann kennt man nur den zuletzt eingereichten Pass, nicht den zuletzt ausgeführten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BreadcrumbTrail(BreadcrumbTrail.Backend backend)` | Erzeugt einen Trail. | `backend`: Marker-Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(String pass)` | Schreibt den Start-Marker eines Passes. | `pass`: Pass-Name | – | – |
| `void end(String pass)` | Schreibt den End-Marker des laufenden Passes. | `pass`: Pass-Name | – | – |
| `FrameGraph2D.PassExecutor tracked(FrameGraph2D.PassExecutor inner)` | Umhüllt einen Render-Graph-Pass-Executor mit Begin/End-Markern. | `inner`: eigentlicher Executor | markierender Executor | – |
| `String runningPass()` | Liefert den Pass, der gerade lief (Start-, aber kein End-Marker). | – | Pass-Name oder `null` | – |
| `String lastCompletedPass()` | Liefert den zuletzt vollständig abgeschlossenen Pass. | – | Pass-Name oder `null` | – |
| `List<String> recentMarkers()` | Liefert die letzten Marker (max. 32), älteste zuerst. | – | Markerliste | – |
| `BreadcrumbTrail.Backend backend()` | Liefert das Marker-Backend. | – | Backend | – |
| `void reset()` | Verwirft alle Marker (nach einem Neustart). | – | – | – |

## `BreadcrumbTrail.Backend`

```text
static final enum BreadcrumbTrail.Backend
```

Quelle der Marker.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMD_BUFFER_MARKER` | `VK_AMD_buffer_marker`. |
| `NV_CHECKPOINTS` | `VK_NV_device_diagnostic_checkpoints`. |
| `CPU_SUBMISSION` | Rückfall ohne GPU-Marker: nur CPU-seitige Einreichung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BreadcrumbTrail.Backend[] values()` | – | – | – | – |
| `static BreadcrumbTrail.Backend valueOf(String name)` | – | `name` | – | – |
| `String extension()` | Liefert den Namen der Vulkan-Erweiterung. | – | Erweiterungsname oder `null` beim CPU-Rückfall | – |
| `static BreadcrumbTrail.Backend select(Collection<String> deviceExtensions)` | Wählt das beste verfügbare Backend (AMD vor NV vor CPU). | `deviceExtensions`: aktivierte Geräteerweiterungen | Backend | – |

## `BrushStrokePainter`

```text
final class BrushStrokePainter
```

Pinselstrich-Maske (`#1619`): wandelt eine SDF-Form in Strichdeckung um. Das Strichfeld ist im Weltraum verankert. Es hängt nur von Weltkoordinaten ab und nicht von Kameraposition oder Zeit, daher bleiben Striche beim Schwenken an ihrer Welt-Stelle und flimmern nicht im Bildschirmraum. Die Klasse ist CPU-seitig und nicht als Ölmalerei-Shader umgesetzt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STROKE_CELL` | `double` | `4.0` | Kantenlänge einer Strich-Zelle in Welteinheiten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double strokeValue(double worldX, double worldY)` | Strichwert an einem Weltpunkt, im Bereich \[0, 1). Der Wert ist eine Hash-Funktion der Strich-Zelle und nicht von Kamera oder Zeit abhängig. | `worldX`: Weltkoordinate x<br>`worldY`: Weltkoordinate y | Strichwert | – |
| `static double[] paint(BrushStrokePainter.Sdf sdf, int width, int height, double cameraX, double cameraY)` | Malt eine Maske für ein Kamera-Fenster. Pixel `(px, py)` entspricht Weltpunkt `(px + cameraX, py + cameraY)`. | `sdf`: Form in Weltkoordinaten<br>`width`: Breite in Pixeln (&gt; 0)<br>`height`: Höhe in Pixeln (&gt; 0)<br>`cameraX`: Kameraversatz x in Welteinheiten<br>`cameraY`: Kameraversatz y in Welteinheiten | Deckung je Pixel, zeilenweise, Länge `width * height` | `IllegalArgumentException`: bei ungültiger Größe |

## `BrushStrokePainter.Sdf`

```text
static interface BrushStrokePainter.Sdf
```

Signierte Distanzfunktion einer Form in Weltkoordinaten; negativ innerhalb der Form.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance(double worldX, double worldY)` | Signierte Distanz eines Weltpunkts zur Form. | `worldX`: Weltkoordinate x<br>`worldY`: Weltkoordinate y | negative Werte innerhalb der Form, positive außerhalb | – |

## `BSplinePath2D`

```text
final class BSplinePath2D implements PathSegment2D
```

Uniforme und nicht-uniforme B-Spline-Bahn (`#1076`), ausgewertet mit dem De-Boor-Algorithmus. Grad `k`, `n` Kontrollpunkte und `n + k + 1` nicht fallende Knoten; der gültige Knotenbereich ist `[t_k, t_n]`. Bei einfachen inneren Knoten ist ein kubischer Spline C2-stetig. `evaluate` erwartet den Knotenparameter, die Methoden aus `PathSegment2D` den normierten Parameter `[0, 1]`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BSplinePath2D(double[] controlPoints, int degree, double[] knots)` | Erzeugt eine B-Spline-Bahn. | `controlPoints`: Kontrollpunkte als `x0, y0, ...`<br>`degree`: Grad `k >= 0`, kleiner als die Punktanzahl<br>`knots`: `n + k + 1` nicht fallende Knoten | `IllegalArgumentException`: bei unpassenden Längen oder fallenden Knoten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BSplinePath2D uniform(double[] controlPoints, int degree)` | Uniformer B-Spline mit Knoten `0, 1, 2, ...` (berührt die Endpunkte im Allgemeinen nicht). | `controlPoints`: Kontrollpunkte als `x0, y0, ...`<br>`degree`: Grad | Bahn | – |
| `double domainStart()` | Kleinster gültiger Knotenparameter. | – | `t_k` | – |
| `double domainEnd()` | Größter gültiger Knotenparameter. | – | `t_n` | – |
| `double[] evaluate(double t)` | Wertet die Kurve mit dem De-Boor-Algorithmus aus. | `t`: Knotenparameter, wird auf den Gültigkeitsbereich geklemmt | `{x, y}` | – |
| `double[] point(double u)` | – | `u` | – | – |
| `double[] derivative(double u)` | – | `u` | – | – |
| `double[] secondDerivative(double u)` | – | `u` | – | – |

## `BuildAssetOptimizer`

```text
final class BuildAssetOptimizer
```

Entfernt beim Paketieren überschüssige Mip-Level oberhalb der Zielauflösung (`#1579`). Ein Mip-Level bleibt erhalten, wenn seine längere Kante höchstens `targetMaxEdge` beträgt. Die größeren Level davor werden verworfen. Für das Zielprofil 720p ist die Zielkante `TARGET_720P_EDGE`, weil ein 720p-Bild an der Längsseite höchstens 1280 Pixel braucht. Diese Klasse rechnet die Größen nach; ein CLI-Exporter für ganze Pakete ist noch nicht gebaut.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_720P_EDGE` | `int` | `1280` | Längere Kante des Zielprofils 720p in Pixeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BuildAssetOptimizer.Report optimize(int width, int height, int bytesPerPixel, int targetMaxEdge)` | Berechnet den Speicher einer Textur mit vollständiger und gekürzter Mip-Kette. | `width`: Breite der Basisstufe in Pixeln, positiv<br>`height`: Höhe der Basisstufe in Pixeln, positiv<br>`bytesPerPixel`: Bytes je Pixel, positiv<br>`targetMaxEdge`: größte erlaubte lange Kante der erhaltenen Stufen, positiv | Speicherbilanz | – |

## `BuildAssetOptimizer.Report`

```text
static final record BuildAssetOptimizer.Report
```

Ergebnis einer Optimierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstKeptLevel` | `int` | erster erhaltener Mip-Level, 0 ist die Basisstufe |
| `originalBytes` | `long` | Speicher der vollständigen Mip-Kette |
| `optimizedBytes` | `long` | Speicher nach dem Entfernen der überschüssigen Level |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int firstKeptLevel, long originalBytes, long optimizedBytes)` | – | `firstKeptLevel`<br>`originalBytes`<br>`optimizedBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double reductionPercent()` | Relative Verkleinerung in Prozent. | – | Anteil der eingesparten Bytes, `0..100` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int firstKeptLevel()` | – | – | – | – |
| `long originalBytes()` | – | – | – | – |
| `long optimizedBytes()` | – | – | – | – |

## `BuoyancyZone2D`

```text
final class BuoyancyZone2D
```

Wasserzone mit archimedischem Auftrieb und quadratischem Strömungswiderstand (`#1090`). Bildschirmkoordinaten (Y nach unten). Die Dichte eines Körpers ist relativ zum Wasser (`1.0`). Der Auftrieb ist proportional zur eingetauchten Fläche der Hitbox. Zusätzlich zum quadratischen Widerstand wirkt eine kleine lineare Zähigkeit, damit Körper in endlicher Zeit zur Ruhe kommen (quadratischer Widerstand allein klingt nur wie `1/t` ab).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BuoyancyZone2D(double minX, double surfaceY, double maxX, double bottomY, double gravity, double quadraticDrag, double linearDrag)` | Erzeugt eine Zone. | `minX`: linke Kante<br>`surfaceY`: Wasseroberfläche<br>`maxX`: rechte Kante<br>`bottomY`: Grund<br>`gravity`: Schwerkraft (positiv)<br>`quadraticDrag`: Widerstandsbeiwert je Längeneinheit<br>`linearDrag`: lineare Zähigkeit je Sekunde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setFlow(double x, double y)` | Setzt die Strömung. | `x`: Geschwindigkeit X<br>`y`: Geschwindigkeit Y | – | – |
| `double submergedFraction(BuoyancyZone2D.Body body)` | Eingetauchter Flächenanteil der Hitbox. | `body`: Körper | Wert in `[0, 1]` | – |
| `void step(BuoyancyZone2D.Body body, double dt)` | Simuliert Schwerkraft, Auftrieb und Widerstand. | `body`: Körper<br>`dt`: Schrittweite in s | – | – |

## `BuoyancyZone2D.Body`

```text
static final class BuoyancyZone2D.Body
```

Schwimmender Körper (Mittelpunkt, Maße, Dichte, Geschwindigkeit).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Body(double x, double y, double width, double height, double density)` | Erzeugt einen ruhenden Körper. | `x`: Mittelpunkt X<br>`y`: Mittelpunkt Y<br>`width`: Breite<br>`height`: Höhe<br>`density`: Dichte relativ zum Wasser (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Mittelpunkt X. | – | X | – |
| `double y()` | Mittelpunkt Y. | – | Y | – |
| `double vx()` | Geschwindigkeit X. | – | X-Anteil | – |
| `double vy()` | Geschwindigkeit Y. | – | Y-Anteil | – |
| `void impulse(double dvx, double dvy)` | Addiert eine Geschwindigkeitsänderung (Schwimmzug). | `dvx`: Änderung X<br>`dvy`: Änderung Y | – | – |

## `BurnEdgeDissolve`

```text
final class BurnEdgeDissolve
```

Masken-Dissolve mit glühender Brennlinie und Aschekante (`#1468`). Maskenwerte unterhalb der Schwelle sind verbrannt, darüber folgen Glut (Breite `uEdgeWidth`, HDR-Farbe `uEmissive`) und Asche (`uAshWidth`, `uAshColor`). Bei Fortschritt 0 ist nichts, bei 1 alles verbrannt, ohne Restglut. Ein HDR-Ziel (z. B. `RGBA16F`) erhält Werte über 1.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uSprite; uniform sampler2D uMask; uniform float uProgress; uniform float uEdgeWidth; uniform float uAshWidth; uniform vec3 uEmissive; uniform vec3 uAshColor; out vec4 fragColor; void main() { vec4 sprite = texture(uSprite, vUv); float m = texture(uMask, vUv).r; float band = uEdgeWidth + uAshWidth; float threshold = uProgress * (1.001 + band) - band; if (m < threshold) { fragColor = vec4(0.0); } else if (m < threshold + uEdgeWidth) { fragColor = vec4(uEmissive * sprite.a, sprite.a); } else if (m < threshold + band) { float k = (m - threshold - uEdgeWidth) / uAshWidth; fragColor = vec4(mix(uAshColor * sprite.a, sprite.rgb, k), sprite.a); } else { fragColor = sprite; } } "` | Fragment-Shader für ein vormultipliziertes Sprite und eine Maske im Rotkanal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BurnEdgeDissolve.Zone zone(float mask, float progress, float edgeWidth, float ashWidth)` | CPU-Referenz der Zonenwahl. | `mask`: Maskenwert in `[0, 1]`<br>`progress`: Fortschritt in `[0, 1]`<br>`edgeWidth`: Glutbreite in Maskeneinheiten<br>`ashWidth`: Aschebreite in Maskeneinheiten | Zone | – |

## `BurnEdgeDissolve.Zone`

```text
static final enum BurnEdgeDissolve.Zone
```

Bereich eines Pixels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BURNED` | Verbrannt. |
| `EMBER` | Glutlinie. |
| `ASH` | Asche. |
| `INTACT` | Unberührt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BurnEdgeDissolve.Zone[] values()` | – | – | – | – |
| `static BurnEdgeDissolve.Zone valueOf(String name)` | – | `name` | – | – |

## `Camera3D`

```text
final class Camera3D
```

Full 3D camera controller backed by JOML `Matrix4f`, supporting perspective &amp; orthographic projections, configurable FOV (`50°–110°`), keyframed `moveTo`/`lookAt` transitions, `wasd3d_init` first-person/orbit controls with `±89°` gimbal-lock guard, accessibility strafe-tilt toggle, SpringArm wall collision, spline `CameraRail` tracks, quadratic-decay trauma shake, frustum AABB culling, inverse-MVP raycasting (`pick3d`), and stereo eye matrices.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera3D()` | Creates a default `Camera3D` positioned above +Z looking toward origin. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setFovDegrees(float fovDegrees)` | Sets perspective FOV clamped safely to `[50°, 110°]` for comfort. | `fovDegrees`: FOV in degrees | – | – |
| `float getFovDegrees()` | Returns active vertical FOV in degrees. | – | FOV in degrees | – |
| `void setProjectionMode(Camera3D.ProjectionMode mode)` | Switches between perspective and orthographic projections. | `mode`: projection mode | – | – |
| `Camera3D.ProjectionMode getProjectionMode()` | Returns active projection mode. | – | `ProjectionMode` | – |
| `void setOrthoHalfExtent(float halfExtent)` | Configures orthographic half-height extent. | `halfExtent`: extent in world units | – | – |
| `void setStrafeTiltEnabled(boolean enabled)` | Enables or disables accessibility-sensitive strafe roll tilt. | `enabled`: true to allow ±1.5° tilt | – | – |
| `boolean isStrafeTiltEnabled()` | Returns whether strafe tilt is enabled. | – | true if enabled | – |
| `float getCurrentStrafeTiltDegrees()` | Returns current strafe roll tilt angle in degrees (exact 0.0f when disabled). | – | roll angle | – |
| `void setPosition(float x, float y, float z)` | Sets camera position directly. | `x`: world X position<br>`y`: world Y position<br>`z`: world Z position | – | – |
| `void setLookAt(float x, float y, float z)` | Sets camera look-at target directly. | `x`: target X position<br>`y`: target Y position<br>`z`: target Z position | – | – |
| `void moveTo(Vector3f destPos, Vector3f destLookAt, double durationSeconds)` | Starts a smooth keyframed camera move + look-at transition. | `destPos`: target world position<br>`destLookAt`: target look-at point<br>`durationSeconds`: transition duration in seconds | – | – |
| `void applyWasdInput(float forwardInput, float rightInput, float yawDeltaDeg, float pitchDeltaDeg, float moveSpeed, double dt)` | Applies First-Person `wasd3d_init` input with strict pitch clamping inside `[-89°, +89°]` preventing gimbal lock, plus optional ±1.5° strafe tilt. | `forwardInput`: forward/backward axis `[-1, 1]`<br>`rightInput`: strafe left/right axis `[-1, 1]`<br>`yawDeltaDeg`: mouse horizontal turn delta in degrees<br>`pitchDeltaDeg`: mouse vertical pitch delta in degrees<br>`moveSpeed`: units per second<br>`dt`: delta time in seconds | – | – |
| `void enterDialogFocus(Vector3f npcFocusPos, Vector3f camOffset, double durationSec)` | Smoothly enters dialog close-up framing while preserving the exploration pose so returning restores it. | `npcFocusPos`: look-at target for conversation partner<br>`camOffset`: camera offset during dialog<br>`durationSec`: blend duration in seconds | – | – |
| `void exitDialogFocus(double durationSec)` | Smoothly returns from dialogue focus back to the exact saved exploration pose. | `durationSec`: blend duration in seconds | – | – |
| `boolean triggerShotPreset(Camera3D.ShotPreset preset, double nowSeconds)` | Evaluates shot/reverse-shot dialogue preset obeying minimum hold duration. | `preset`: target shot preset<br>`nowSeconds`: current timeline clock | `true` if the shot cut executed | – |
| `void addTrauma(float amount)` | Adds Perlin-style camera trauma (`[0, 1]`) decaying quadratically back to rest. | `amount`: trauma impulse in `[0, 1]` | – | – |
| `float getTrauma()` | Returns active camera trauma level. | – | trauma in `[0, 1]` | – |
| `void update(double dt)` | Advances keyframed transitions and trauma decay by `dt` seconds. | `dt`: frame delta in seconds | – | – |
| `static Vector3f resolveSpringArmPosition(Vector3f playerPivot, Vector3f desiredOffset, List<Mesh3D.BoundingBox3D> wallColliders)` | Resolves third-person SpringArm camera position pulled cleanly inward whenever an obstacle box lies between player pivot and desired camera offset. | `playerPivot`: focus point on player<br>`desiredOffset`: desired camera offset from pivot<br>`wallColliders`: obstacle bounding boxes | collision-safe camera position never clipping behind walls | – |
| `Matrix4f getViewMatrix()` | Computes JOML view matrix incorporating any active trauma jitter and strafe tilt. | – | JOML view `Matrix4f` | – |
| `Matrix4f getProjectionMatrix(float aspect)` | Computes perspective or orthographic JOML projection matrix for viewport `aspect`. | `aspect`: width / height aspect ratio (`> 0`) | JOML projection `Matrix4f` | – |
| `Matrix4f[] computeStereoViewMatrices(float eyeSeparation)` | Computes left &amp; right eye view matrices for experimental anaglyph stereoscopic 3D preview. | `eyeSeparation`: pupil distance in world units (e.g. `0.064f`) | 2-element array `[leftView, rightView]` | – |
| `float[] projectWorldPoint(Vector3f worldPos, int width, int height)` | Projects a world-space point into top-left pixel screen coordinates `[x, y, ndcZ]` cleanly headlessly. | `worldPos`: world coordinate<br>`width`: viewport width in pixels<br>`height`: viewport height in pixels | 3-element array `[screenX, screenY, ndcZ]` | – |
| `boolean isAabbInFrustum(Mesh3D.BoundingBox3D box, float aspect)` | Tests whether a world-space AABB intersects the camera viewing frustum. | `box`: world AABB<br>`aspect`: viewport aspect ratio | `true` if inside or intersecting frustum | – |
| `Camera3D.Ray3D screenPointToRay(float mouseX, float mouseY, float width, float height)` | Builds a world-space picking ray (`pick3d`) from top-left screen mouse coordinates. | `mouseX`: screen X<br>`mouseY`: screen Y<br>`width`: viewport width<br>`height`: viewport height | world-space `Ray3D` | – |
| `static float rayIntersectsAabbDistance(Camera3D.Ray3D ray, Mesh3D.BoundingBox3D box)` | Slab-method ray-vs-AABB intersection returning hit distance along `ray`, or `Float#NaN` on miss. | `ray`: world ray<br>`box`: world AABB | non-negative distance along ray, or `Float.NaN` | – |
| `Vector3f getPosition()` | Returns camera position copy. | – | position | – |
| `Vector3f getTarget()` | Returns camera target copy. | – | look-at target | – |
| `float getPitchDegrees()` | Returns clamped pitch angle in `[-89, 89]` degrees. | – | pitch | – |
| `float getYawDegrees()` | Returns yaw angle in degrees. | – | yaw | – |
| `float getNearClip()` | Returns camera near clip plane distance. | – | near clip distance | – |
| `float getFarClip()` | Returns camera far clip plane distance. | – | far clip distance | – |

## `Camera3D.CameraRail`

```text
static final record Camera3D.CameraRail
```

Smooth spline camera rail / dolly track mapping normalized progress `t in [0, 1]` to a position and forward tangent LookAt target.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `waypoints` | `List<Vector3f>` | ordered 3D control points (at least 2 points) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraRail(List<Vector3f> waypoints)` | Validates at least 2 waypoints. | `waypoints` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector3f samplePosition(float t)` | Evaluates interpolated position along the rail at normalized `t in [0, 1]`. | `t`: normalized rail progress | world-space position | – |
| `Vector3f sampleTangent(float t)` | Evaluates unit tangent direction along the rail at `t in [0, 1]`. | `t`: normalized rail progress | unit forward tangent direction | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Vector3f> waypoints()` | – | – | – | – |

## `Camera3D.ProjectionMode`

```text
static final enum Camera3D.ProjectionMode
```

Camera projection mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PERSPECTIVE` | Standard 3D perspective projection. |
| `ORTHOGRAPHIC` | Distortion-free orthographic/isometric projection preserving parallel edges. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Camera3D.ProjectionMode[] values()` | – | – | – | – |
| `static Camera3D.ProjectionMode valueOf(String name)` | – | `name` | – | – |

## `Camera3D.Ray3D`

```text
static final record Camera3D.Ray3D
```

World-space ray generated by inverse-MVP mouse unprojection for `pick3d`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `origin` | `Vector3f` | world-space ray origin |
| `direction` | `Vector3f` | normalized ray direction |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ray3D(Vector3f origin, Vector3f direction)` | – | `origin`<br>`direction` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f origin()` | – | – | – | – |
| `Vector3f direction()` | – | – | – | – |

## `Camera3D.ShotPreset`

```text
static final record Camera3D.ShotPreset
```

Shot/reverse-shot camera angle preset for 3D dialogue scenes with minimum hold time clamping.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | preset identifier |
| `position` | `Vector3f` | camera position |
| `lookAt` | `Vector3f` | focal target |
| `minHoldSec` | `double` | minimum duration in seconds before switching |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotPreset(String name, Vector3f position, Vector3f lookAt, double minHoldSec)` | – | `name`<br>`position`<br>`lookAt`<br>`minHoldSec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Vector3f position()` | – | – | – | – |
| `Vector3f lookAt()` | – | – | – | – |
| `double minHoldSec()` | – | – | – | – |

## `CameraAimComposer`

```text
final class CameraAimComposer
```

Composer-Aim-Controller (`#1658`): dreht eine Kamera per Yaw/Pitch so, dass ein Ziel an einer eingestellten Bildschirmposition erscheint. Die Dämpfung ist ein kritisch gedämpfter Alpha-Beta-Filter: Sprünge werden weich ausgeglichen, gleichmäßige Zielbewegung ohne bleibenden Schleppfehler verfolgt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraAimComposer(double screenX, double screenY, double aspect, double damping)` | Erzeugt den Composer. | `screenX`: Soll-Position horizontal (`0` links, `1` rechts)<br>`screenY`: Soll-Position vertikal (`0` oben, `1` unten)<br>`aspect`: Seitenverhältnis Breite/Höhe<br>`damping`: Zeitkonstante in Sekunden (`0` = starr) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(Quat rotation)` | Übernimmt Yaw/Pitch einer Ausgangsorientierung als Startwert der Dämpfung. | `rotation`: Orientierung | – | – |
| `VirtualCamera.State update(VirtualCamera.State state, Vec3 target, double dt)` | Führt die Kamera um einen Zeitschritt nach. | `state`: Kamerazustand (Position und Sichtfeld bleiben erhalten)<br>`target`: Zielpunkt in Weltkoordinaten<br>`dt`: Zeitschritt in Sekunden | Zustand mit neuer Orientierung | – |

## `CameraAnimationGltf`

```text
final class CameraAnimationGltf
```

glTF-Kamera-Austausch für Kamerarails und Blender-Fahrten (Kapitel 4, `#1800`). Exportiert Kamerapositionen und Blickrichtungen als glTF-2.0-Node-Animation (Kanäle `translation` und `rotation`, Interpolation `LINEAR`) zusammen mit einer perspektivischen Kamera mit statischem `yfov` in Radiant. Der Import wertet die Animation über `GltfModel#worldMatrices(int, float)` aus, Elternknoten-Transformationen fließen also mit ein. Nicht unterstützt: animiertes Sichtfeld (benötigt `KHR_animation_pointer`). Der Export schreibt ein statisches `yfov`. Die Blickrichtung wird als Vorwärtsvektor gespeichert, nicht als Blickziel mit Abstand.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String export(double yfovRadians, List<CameraAnimationGltf.Key> keys)` | Erzeugt das glTF-JSON mit eingebettetem Puffer (base64-`data:`-URI). | `yfovRadians`: vertikales Sichtfeld in Radiant, zwischen 0 und pi<br>`keys`: mindestens ein Keyframe, streng aufsteigende Zeiten | vollständige glTF-Datei als Text | `IllegalArgumentException`: bei ungültigen Argumenten |
| `static void write(Path file, double yfovRadians, List<CameraAnimationGltf.Key> keys)` | Schreibt das Ergebnis von `export(double, List)` in eine Datei. | `file`: Zieldatei<br>`yfovRadians`: vertikales Sichtfeld in Radiant<br>`keys`: Keyframes | – | `IOException`: bei Schreibfehlern |
| `static CameraAnimationGltf.Track read(Path file)` | Liest die erste Kamera-Animation einer glTF- oder GLB-Datei aus. Positionen und Blickrichtungen werden an den Zeitpunkten des Translationskanals über die Weltmatrix des Kameraknotens ausgewertet. | `file`: glTF- oder GLB-Datei | Sichtfeld und Keyframes | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: wenn die Datei keine perspektivische Kamera mit Animation enthält |

## `CameraAnimationGltf.Key`

```text
static final record CameraAnimationGltf.Key
```

Ein Kamera-Keyframe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `double` | Zeit in Sekunden, streng aufsteigend über die Liste |
| `position` | `Vec3` | Kameraposition in Weltkoordinaten |
| `forward` | `Vec3` | Blickrichtung, wird normiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Key(double time, Vec3 position, Vec3 forward)` | Prüft Zeit und Richtung und normiert die Richtung. | `time`<br>`position`<br>`forward` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Zeit ungültig oder die Blickrichtung null-lang ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double time()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 forward()` | – | – | – | – |

## `CameraAnimationGltf.Track`

```text
static final record CameraAnimationGltf.Track
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `yfovRadians` | `double` | vertikales Sichtfeld in Radiant |
| `keys` | `List<CameraAnimationGltf.Key>` | Keyframes der Kamera in Weltkoordinaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Track(double yfovRadians, List<CameraAnimationGltf.Key> keys)` | – | `yfovRadians`<br>`keys` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double yfovRadians()` | – | – | – | – |
| `List<CameraAnimationGltf.Key> keys()` | – | – | – | – |

## `CameraBrain`

```text
final class CameraBrain
```

Zentraler Kamera-Koordinator mit Priority-Stack und deterministischem State-Blending (`#1627`). Je `update(double)` wird unter allen aktivierten `VirtualCamera`s die mit der höchsten Priorität live geschaltet; bei Gleichstand gewinnt die Kamera, deren Priorität bzw. Aktivierung sich zuletzt geändert hat (danach die zuerst registrierte). Wechselt die Live-Kamera, blendet der Brain vom eingefrorenen aktuellen Ausgabezustand (auch mitten in einer laufenden Überblendung) über `BlendCurve` zum laufenden Zustand der neuen Kamera — Position, Rotation, Sichtfeld und Tiefenunschärfe. Determinismus: Alle Berechnungen laufen in `double` mit IEEE-754-Semantik (Java 17+ ohne FMA-Kontraktion), Trigonometrie ausschließlich über `StrictMath`, die Kurven sind Polynome. Bei festem `dt` sind die Kameramatrizen daher auf allen Plattformen bitidentisch.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraBrain(CameraBrain.BlendCurve curve, double blendSeconds)` | Erzeugt einen Kamera-Brain. | `curve`: Ease-Kurve der Überblendung<br>`blendSeconds`: Dauer der Überblendung in Sekunden (`0` = Schnitt) | `IllegalArgumentException`: bei negativer Dauer |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(VirtualCamera camera)` | Registriert eine Kamera. | `camera`: Kamera | – | `IllegalArgumentException`: bei doppeltem Namen |
| `boolean unregister(VirtualCamera camera)` | Entfernt eine Kamera; war sie live, wird beim nächsten `update` übergeblendet. | `camera`: Kamera | `true`, wenn sie registriert war | – |
| `void update(double dt)` | Schreitet um `dt` fort: Prioritätswahl, ggf. Überblendungsstart, Auswertung des Ausgabezustands. | `dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `VirtualCamera liveCamera()` | Liefert die Live-Kamera. | – | Kamera oder `null` | – |
| `VirtualCamera.State output()` | Liefert den aktuellen (ggf. überblendeten) Ausgabezustand. | – | Zustand oder `null` vor dem ersten `update` | – |
| `boolean isBlending()` | Gibt an, ob gerade übergeblendet wird. | – | `true` während einer Überblendung | – |
| `double blendProgress()` | Liefert den Überblendungsfortschritt. | – | `0..1`, `1` ohne laufende Überblendung | – |
| `float[] viewMatrix(float[] out)` | Schreibt die View-Matrix des Ausgabezustands (Spaltenhauptordnung). | `out`: Ziel (16 Floats) | `out` | `IllegalStateException`: vor dem ersten `update` |
| `float[] projectionMatrix(double aspect, double near, double far, float[] out)` | Schreibt die perspektivische Projektionsmatrix (OpenGL-Konvention) des Ausgabezustands. | `aspect`: Seitenverhältnis<br>`near`: Near-Plane<br>`far`: Far-Plane<br>`out`: Ziel (16 Floats, Spaltenhauptordnung) | `out` | `IllegalStateException`: vor dem ersten `update` |
| `void applyTo(Camera3D camera)` | Überträgt Position, Blickpunkt und Sichtfeld des Ausgabezustands auf eine `Camera3D`. | `camera`: Zielkamera | – | `IllegalStateException`: vor dem ersten `update` |

## `CameraBrain.BlendCurve`

```text
static final enum CameraBrain.BlendCurve
```

Ease-Kurve der Überblendung (Polynome, plattformunabhängig).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CUT` | Harter Schnitt. |
| `LINEAR` | Linear. |
| `EASE_IN_OUT` | Smoothstep `3t² − 2t³`. |
| `EASE_IN` | Quadratisch beschleunigend. |
| `EASE_OUT` | Quadratisch abbremsend. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CameraBrain.BlendCurve[] values()` | – | – | – | – |
| `static CameraBrain.BlendCurve valueOf(String name)` | – | `name` | – | – |
| `double apply(double t)` | Wertet die Kurve aus. | `t`: Fortschritt `0..1` | Gewicht `0..1` | – |

## `CameraConfiner`

```text
final class CameraConfiner
```

Confiner (`#1663`): verschiebt eine Kamera so, dass Auge und alle vier Ecken der Near-Plane in einem konvexen Volumen (Halbräume) liegen. Die Position ist die Projektion auf den Schnitt der eingerückten Halbräume (Dykstra). Passt die Near-Plane nicht in den Raum, wird das Sichtfeld verkleinert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CameraConfiner box(Vec3 min, Vec3 max)` | Achsenparallele Raumbox. | `min`: Minimum<br>`max`: Maximum | Confiner | – |
| `static CameraConfiner polygon(double[] xy)` | Konvexes Polygon in der XY-Ebene (2D-Szenen; Z bleibt frei). | `xy`: Eckpunkte `x0, y0, x1, y1, …` in beliebigem Umlaufsinn | Confiner | – |
| `VirtualCamera.State confine(VirtualCamera.State state, double aspect, double near)` | Klemmt einen Kamerazustand ein. | `state`: Zustand<br>`aspect`: Seitenverhältnis<br>`near`: Near-Distanz | Zustand, dessen Near-Plane vollständig im Volumen liegt | `IllegalStateException`: wenn selbst bei minimalem Sichtfeld kein Platz ist |

## `CameraDirectorPresets`

```text
final class CameraDirectorPresets
```

Cinematic 2D camera controller providing curated `CameraPreset` shots and smooth frame-rate-independent interpolation into `Transform2D` stage transforms.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraDirectorPresets()` | Creates a `CameraDirectorPresets` controller initialized to `CameraState#DEFAULT`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CameraDirectorPresets.CameraState getPresetState(CameraDirectorPresets.CameraPreset preset)` | Returns the canonical target `CameraState` for a given `CameraPreset`. | `preset`: camera preset (must not be `null`) | immutable preset `CameraState` | `NullPointerException`: if `preset` is `null` |
| `void applyPreset(CameraDirectorPresets.CameraPreset preset, double durationSeconds)` | Smoothly transitions the active camera toward the target state of `preset`. | `preset`: target camera preset (must not be `null`)<br>`durationSeconds`: transition duration in seconds (`>= 0.0`) | – | `NullPointerException`: if `preset` is `null`<br>`IllegalArgumentException`: if `durationSeconds < 0.0` or non-finite |
| `void transitionTo(CameraDirectorPresets.CameraState target, double durationSeconds)` | Smoothly transitions the active camera from its current state toward `target`. | `target`: destination camera state (must not be `null`)<br>`durationSeconds`: transition duration in seconds (`>= 0.0`) | – | `NullPointerException`: if `target` is `null`<br>`IllegalArgumentException`: if `durationSeconds < 0.0` or non-finite |
| `void zoomTo(float focusX, float focusY, float zoom, double durationSeconds, float logicalWidth, float logicalHeight)` | Focuses and zooms the camera onto a logical world point `(focusX, focusY)` within a viewport of size `(logicalWidth, logicalHeight)`. | `focusX`: target logical X focal point<br>`focusY`: target logical Y focal point<br>`zoom`: target zoom multiplier (`> 0.0f`)<br>`durationSeconds`: transition duration in seconds (`>= 0.0`)<br>`logicalWidth`: logical viewport width (`> 0.0f`)<br>`logicalHeight`: logical viewport height (`> 0.0f`) | – | – |
| `void zoomToNode(SceneNode node, float zoom, double durationSeconds, float logicalWidth, float logicalHeight)` | Focuses and zooms smoothly onto the center (or portrait focus point) of a `SceneNode`. | `node`: target scene node (must not be `null`)<br>`zoom`: target zoom multiplier (`> 0.0f`)<br>`durationSeconds`: transition duration in seconds (`>= 0.0`)<br>`logicalWidth`: logical viewport width (`> 0.0f`)<br>`logicalHeight`: logical viewport height (`> 0.0f`) | – | – |
| `void update(double deltaSeconds)` | Advances any active camera transition by `deltaSeconds`. | `deltaSeconds`: elapsed frame time in seconds (`>= 0.0`) | – | `IllegalArgumentException`: if `deltaSeconds < 0.0` or non-finite |
| `CameraDirectorPresets.CameraState getCurrentState()` | Returns the active interpolated `CameraState`. | – | current camera state | – |
| `CameraDirectorPresets.CameraState getTargetState()` | Returns the target `CameraState` of the latest transition. | – | target camera state | – |
| `boolean isTransitioning()` | Returns whether a camera transition is currently running. | – | `true` if transitioning | – |
| `Transform2D toTransform2D(float logicalWidth, float logicalHeight)` | Converts the active `CameraState` into a center-anchored `Transform2D` for a stage of dimensions `(logicalWidth, logicalHeight)`. | `logicalWidth`: logical viewport width in pixels (`> 0.0f`)<br>`logicalHeight`: logical viewport height in pixels (`> 0.0f`) | configured `Transform2D` | `IllegalArgumentException`: if `logicalWidth <= 0.0f`, `logicalHeight <= 0.0f`, or either dimension is non-finite |

## `CameraDirectorPresets.CameraPreset`

```text
static final enum CameraDirectorPresets.CameraPreset
```

Predefined cinematic camera framing presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ESTABLISHING` | Neutral full-frame establishing shot centered at `zoom = 1.0f`. |
| `CLOSE_UP` | Tighter close-up shot with subtle upward framing bias. |
| `DRAMATIC_TILT` | Dutch-angle dramatic tilt with moderate zoom-in. |
| `PAN_LEFT_TO_RIGHT` | Horizontal pan offset shot across the stage. |
| `ZOOM_PULSE` | Subtle rhythmic zoom-in pulse. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CameraDirectorPresets.CameraPreset[] values()` | – | – | – | – |
| `static CameraDirectorPresets.CameraPreset valueOf(String name)` | – | `name` | – | – |

## `CameraDirectorPresets.CameraState`

```text
static final record CameraDirectorPresets.CameraState
```

Immutable camera framing state in logical coordinates.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | horizontal camera offset in logical pixels (must be finite) |
| `y` | `float` | vertical camera offset in logical pixels (must be finite) |
| `zoom` | `float` | camera zoom multiplier (must be finite and `> 0.0f`) |
| `rotationDegrees` | `float` | clockwise camera tilt in degrees (must be finite) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `CameraDirectorPresets.CameraState` | – | Neutral default camera framing: centered, unzoomed, zero rotation. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraState(float x, float y, float zoom, float rotationDegrees)` | Validates finiteness and positive zoom constraints. | `x`<br>`y`<br>`zoom`<br>`rotationDegrees` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float zoom()` | – | – | – | – |
| `float rotationDegrees()` | – | – | – | – |

## `CameraImpulse`

```text
final class CameraImpulse
```

Räumliche 6D-Kameraerschütterungen (`#1662`): `Source` beschreibt einen abklingenden Positions- und Rotationsimpuls mit Richtung und Reichweite, `Listener` sammelt Impulse und lenkt eine Kamera aus.

## `CameraImpulse.Listener`

```text
static final class CameraImpulse.Listener
```

Empfänger, der aktive Impulse hält.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Listener()` | Erzeugt einen Empfänger ohne Impulse. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void emit(CameraImpulse.Source source)` | Nimmt einen Impuls an. | `source`: Quelle | – | – |
| `void advance(double dt)` | Schreitet in der Zeit fort und entfernt abgeklungene Impulse. | `dt`: Zeitschritt in Sekunden | – | – |
| `CameraImpulse.Offset offset(Vec3 listenerPosition)` | Summiert die Auslenkung an einem Ort. | `listenerPosition`: Kameraposition | Auslenkung; exakt `0.0` außerhalb aller Reichweiten | – |
| `VirtualCamera.State apply(VirtualCamera.State state)` | Wendet die Auslenkung auf einen Kamerazustand an. | `state`: Zustand | ausgelenkter Zustand | – |

## `CameraImpulse.Offset`

```text
static final record CameraImpulse.Offset
```

Auslenkung einer Kamera.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Positionsversatz |
| `rotation` | `Vec3` | Drehvektor (Radiant) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Offset(Vec3 position, Vec3 rotation)` | – | `position`<br>`rotation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 rotation()` | – | – | – | – |

## `CameraImpulse.Source`

```text
static final record CameraImpulse.Source
```

Impulsquelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition |
| `direction` | `Vec3` | Richtung mal Positionsamplitude |
| `rotation` | `Vec3` | Rotationsamplitude als Drehvektor (Radiant) |
| `duration` | `double` | Abklingdauer in Sekunden |
| `frequency` | `double` | Schwingfrequenz in Hertz |
| `dissipationDistance` | `double` | Reichweite; ab hier wirkt nichts mehr |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Source(Vec3 position, Vec3 direction, Vec3 rotation, double duration, double frequency, double dissipationDistance)` | Validiert die Quelle. | `position`: Position<br>`direction`: Richtung<br>`rotation`: Drehvektor<br>`duration`: Dauer<br>`frequency`: Frequenz<br>`dissipationDistance`: Reichweite | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |
| `Vec3 rotation()` | – | – | – | – |
| `double duration()` | – | – | – | – |
| `double frequency()` | – | – | – | – |
| `double dissipationDistance()` | – | – | – | – |

## `CameraRail2D`

```text
final class CameraRail2D
```

Kamera auf einer Autoren-Spline-Schiene mit Look-Target-Blending (`#1149`). Die Kameraposition ist immer ein Punkt der Schiene: Eine Spielerposition wird auf den Parameter der nächstgelegenen Schienenstelle projiziert und dort abgelegt. Das Blickziel blendet zwischen Spieler und Point-of-Interest mit einer Smoothstep-Gewichtung; Sichtfeldübergänge verwenden dieselbe Gewichtung und sind dadurch an den Grenzen C1-stetig, weil die Ableitung der Smoothstep-Funktion dort null ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraRail2D(CentripetalSpline2D rail)` | Erzeugt eine Kamera-Schiene über einer Spline. | `rail`: Autoren-Spline, deren Definitionsbereich die Schiene bildet | `NullPointerException`: wenn `rail` null ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double project(double px, double py)` | Projiziert eine Weltposition auf den nächstgelegenen Schienenparameter. | `px`: Spieler-X<br>`py`: Spieler-Y | Schienenparameter im Definitionsbereich der Spline | – |
| `double[] position(double u, double[] out)` | Liefert die Kameraposition auf der Schiene zum Parameter `u`. | `u`: Schienenparameter<br>`out`: Ziel für `x, y`; wird neu angelegt, wenn null | Feld mit `x, y` der Kameraposition | – |
| `static double[] lookTarget(double px, double py, double poiX, double poiY, double poiWeight, double[] out)` | Berechnet das Blickziel als Blend zwischen Spieler und Point-of-Interest. | `px`: Spieler-X<br>`py`: Spieler-Y<br>`poiX`: Point-of-Interest-X<br>`poiY`: Point-of-Interest-Y<br>`poiWeight`: Gewicht des Point-of-Interest in `[0, 1]`, wird begrenzt<br>`out`: Ziel für `x, y`; wird neu angelegt, wenn null | Feld mit `x, y` des Blickziels | – |
| `static double blendFov(double fovFrom, double fovTo, double t)` | Interpoliert das Sichtfeld C1-stetig zwischen zwei Werten. | `fovFrom`: Sichtfeld am Anfang<br>`fovTo`: Sichtfeld am Ende<br>`t`: Fortschritt in `[0, 1]`, wird begrenzt | interpoliertes Sichtfeld | – |
| `static double smoothstep(double t)` | Smoothstep-Gewichtung `3t² - 2t³` mit verschwindender Ableitung an den Grenzen. | `t`: Eingabe, wird auf `[0, 1]` begrenzt | geglättete Gewichtung in `[0, 1]` | – |

## `CameraShakePresets`

```text
final class CameraShakePresets
```

Kuratiertes Register erzählerischer Kamera-Erschütterungen (`#1775`). Jedes Preset ist eine parametrisierte Frequenz- und Hüllkurve; alle Amplituden werden mit einem globalen Accessibility-Intensitätsmultiplikator `0.0..1.0` skaliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraShakePresets(double intensity)` | Erzeugt das Register mit einem Intensitätsmultiplikator. | `intensity`: Multiplikator, geklemmt auf `[0, 1]` | `IllegalArgumentException`: wenn `intensity` nicht endlich ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setIntensity(double intensity)` | Setzt den globalen Accessibility-Intensitätsmultiplikator. | `intensity`: Multiplikator, geklemmt auf `[0, 1]` | – | `IllegalArgumentException`: wenn `intensity` nicht endlich ist |
| `double intensity()` | Liefert den aktuellen Intensitätsmultiplikator. | – | Multiplikator in `[0, 1]` | – |
| `ScreenShake create(CameraShakePresets.Preset preset)` | Erzeugt eine Erschütterung für ein Preset, skaliert mit dem globalen Intensitätsmultiplikator. | `preset`: gewünschtes Preset | neue `ScreenShake`-Instanz | `NullPointerException`: wenn `preset` `null` ist |

## `CameraShakePresets.Preset`

```text
static final enum CameraShakePresets.Preset
```

Erzählerische Erschütterungsprofile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EARTHQUAKE` | Starkes, kurzes Beben mit hoher Frequenz. |
| `TRAIN_RUMBLE` | Dauerhaftes, tiefes Rumpeln mit moderater Frequenz. |
| `HEARTBEAT` | Pulsierendes Schlagen in regelmäßigem Takt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CameraShakePresets.Preset[] values()` | – | – | – | – |
| `static CameraShakePresets.Preset valueOf(String name)` | – | `name` | – | – |
| `float baseAmplitudeX()` | Liefert die horizontale Basisamplitude in Pixeln. | – | Amplitude X | – |
| `float baseAmplitudeY()` | Liefert die vertikale Basisamplitude in Pixeln. | – | Amplitude Y | – |

## `CarvedNavMesh2D`

```text
final class CarvedNavMesh2D
```

NavMesh mit Obstacle-Carving zur Laufzeit (`#1086`). Die Grundfläche wird einmal wie bei `NavMesh2D` trianguliert. Ein konvexes Hindernis (Tor, Kiste, eingestürzte Brücke) wird nur aus den berührten Dreiecken ausgestanzt; diese zerfallen dabei in konvexe Teilstücke. Alle übrigen Dreiecke bleiben unverändert. Nachbarschaften (überlappende kollineare Kanten) werden erst bei der Pfadsuche bestimmt, neue Anfragen sehen eine Änderung daher sofort.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CarvedNavMesh2D(double[] outer, List<double[]> holes)` | Erzeugt das Mesh. | `outer`: Außenpolygon als `x0, y0, ...`<br>`holes`: feste Hindernisse im gleichen Format | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addObstacle(double[] polygon)` | Stanzt ein konvexes Hindernis ein. | `polygon`: konvexes Polygon als `x0, y0, ...` in beliebiger Umlaufrichtung | Kennung zum Entfernen | – |
| `boolean removeObstacle(int id)` | Entfernt ein Hindernis und stellt die betroffenen Dreiecke wieder her. | `id`: Kennung aus `addObstacle` | `true`, wenn das Hindernis existierte | – |
| `int polygonCount()` | Anzahl begehbarer Teilpolygone. | – | Anzahl | – |
| `NavMesh2D.PathResult findPath(double sx, double sy, double gx, double gy)` | Sucht einen Pfad über die Kantenmitten der Teilpolygone. | `sx`: Start-X<br>`sy`: Start-Y<br>`gx`: Ziel-X<br>`gy`: Ziel-Y | Ergebnis | – |

## `CascadedShadowMaps`

```text
final class CascadedShadowMaps
```

Cascaded Shadow Maps mit stabilisiertem Texel-Snapping (`#1626`). Das Kamera-Frustum wird in `{@value #CASCADE_COUNT}` Kaskaden geteilt; die Grenzen mischen logarithmische und lineare Teilung (`computeSplits`, „Practical Split Scheme“ mit `λ`). Jede Kaskade wird von der Hüllkugel ihres Frustum-Abschnitts umschlossen. Deren Radius hängt nur von Sichtfeld, Seitenverhältnis und den Grenzen ab (nicht von der Kameraausrichtung) und wird zusätzlich auf `1/16` Einheit aufgerundet — so bleibt die Texelgröße `2r/Auflösung` unter Drehung konstant. Der Kugelmittelpunkt wird im Licht-Raum auf ganze Texel gerastet; damit liegen alle Texelzentren der Shadow-Map an festen Weltpositionen, und Kameraschwenks verschieben das Raster nur um ganze Texel (kein Kantenflimmern). Der Licht-Raum ist eine feste Orthonormalbasis aus Lichtrichtung und Welt-Hoch-Achse. Die CPU-Referenz rendert die Shadow-Maps über eine `CasterScene` (Tiefe des ersten Treffers je Texelzentrum, wie die Rasterisierung an Pixelzentren) und beantwortet Schattenabfragen wie der Shader `FRAGMENT_SHADER_GLSL`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CASCADE_COUNT` | `int` | `4` | Anzahl der Kaskaden. |
| `RADIUS_QUANTUM` | `double` | `0.0625` | Raster für die Radius-Aufrundung (Einheiten). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2DArray uShadowMaps; uniform mat4 uLightViewProj[4]; uniform vec4 uSplitFar; uniform float uBias; in vec3 vWorldPos; in float vViewDepth; out vec4 fragColor; float shadowFactor() { int cascade = 3; for (int i = 0; i < 4; ++i) { if (vViewDepth < uSplitFar[i]) { cascade = i; break; } } vec4 ls = uLightViewProj[cascade] * vec4(vWorldPos, 1.0); vec3 uvz = ls.xyz * 0.5 + 0.5; float occluder = texture(uShadowMaps, vec3(uvz.xy, float(cascade))).r; return uvz.z - uBias > occluder ? 0.0 : 1.0; } void main() { fragColor = vec4(vec3(shadowFactor()), 1.0); } "` | GLSL-330-Fragment-Shader-Auszug: Kaskadenwahl über die View-Tiefe und Tiefenvergleich. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CascadedShadowMaps(int resolution, double lambda, double casterMargin)` | Erzeugt das CSM-System. | `resolution`: Shadow-Map-Auflösung je Kaskade (gerade, &gt; 0)<br>`lambda`: Mischfaktor log/linear `0..1` (`1` = rein logarithmisch)<br>`casterMargin`: Verlängerung der Tiefe Richtung Licht für Werfer außerhalb der Hüllkugel | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CascadedShadowMaps texelSnapping(boolean enabled)` | Schaltet die Stabilisierung per Texel-Snapping um (Standard: an; aus nur für Vergleichsmessungen). | `enabled`: `true` für Snapping | dieses System | – |
| `CascadedShadowMaps blendOverlap(double fraction)` | Erweitert jede Kaskade ab der zweiten um einen Anteil ihres Beginns nach vorn, damit sie das Überblendband vor der Grenze abdeckt (`#1666`); Standard `0`. | `fraction`: Anteil `0..<1` | dieses System | – |
| `float[] depthMap(int cascade)` | Tiefenkarte einer Kaskade (`y · Auflösung + x`). | `cascade`: Kaskade | Kopie der normierten Tiefen | – |
| `float[] lightMatrix(int cascade)` | Spaltenweise Matrix von Weltkoordinaten nach `(u, v, Tiefe)` in `0..1` einer Kaskade. | `cascade`: Kaskade | 16 Floats | – |
| `static double[] computeSplits(double near, double far, int count, double lambda)` | Berechnet die Kaskadengrenzen nach dem Practical Split Scheme. | `near`: Near-Plane<br>`far`: Far-Plane<br>`count`: Kaskadenanzahl<br>`lambda`: Mischfaktor (`1` = logarithmisch, `0` = linear) | `count + 1` Grenzen, beginnend mit `near`, endend mit `far` | – |
| `void update(Vec3 cameraPos, Vec3 forward, double fovYDegrees, double aspect, double near, double far, Vec3 lightDirection, CascadedShadowMaps.CasterScene scene)` | Berechnet alle Kaskaden für eine Kameraposition und rendert die Shadow-Maps der CPU-Referenz. | `cameraPos`: Kameraposition (Welt)<br>`forward`: Blickrichtung (normiert)<br>`fovYDegrees`: vertikales Sichtfeld<br>`aspect`: Seitenverhältnis<br>`near`: Near-Plane<br>`far`: Far-Plane<br>`lightDirection`: Richtung, in die das Licht scheint (normiert)<br>`scene`: Schattenwerfer (`null` = Maps nicht rendern) | – | – |
| `int selectCascade(double viewDepth)` | Wählt die Kaskade für eine View-Tiefe. | `viewDepth`: positive View-Tiefe | Kaskadenindex oder `-1` jenseits der letzten Grenze | – |
| `CascadedShadowMaps.Cascade cascade(int i)` | Liefert eine Kaskade. | `i`: Index | Zustand nach dem letzten `update` | – |
| `int resolution()` | Liefert die Auflösung je Kaskade. | – | Texel je Kante | – |
| `int texelOf(int cascade, Vec3 worldPos)` | Liefert den Texelindex eines Weltpunkts in einer Kaskade. | `cascade`: Kaskade<br>`worldPos`: Weltposition | `y · Auflösung + x` oder `-1` außerhalb der Map | – |
| `int shadowed(Vec3 worldPos, double viewDepth, double bias)` | Beantwortet eine Schattenabfrage wie der Shader (Kaskadenwahl, Texel-Lookup, Tiefenvergleich). | `worldPos`: Empfängerposition<br>`viewDepth`: View-Tiefe des Empfängers<br>`bias`: Tiefen-Bias (Welteinheiten) | `1` = verschattet, `0` = beleuchtet, `-1` = außerhalb aller Kaskaden | – |

## `CascadedShadowMaps.Cascade`

```text
static final record CascadedShadowMaps.Cascade
```

Zustand einer Kaskade nach `update`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `splitNear` | `double` | View-Tiefe des Abschnittsbeginns |
| `splitFar` | `double` | View-Tiefe des Abschnittsendes |
| `radius` | `double` | Radius der (aufgerundeten) Hüllkugel |
| `texelSize` | `double` | Weltgröße eines Texels |
| `originU` | `double` | Licht-Raum-u der linken Kante |
| `originV` | `double` | Licht-Raum-v der unteren Kante |
| `depthNear` | `double` | Licht-Raum-Tiefe der nahen Ebene |
| `depthRange` | `double` | Tiefenumfang |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cascade(double splitNear, double splitFar, double radius, double texelSize, double originU, double originV, double depthNear, double depthRange)` | – | `splitNear`<br>`splitFar`<br>`radius`<br>`texelSize`<br>`originU`<br>`originV`<br>`depthNear`<br>`depthRange` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double splitNear()` | – | – | – | – |
| `double splitFar()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `double texelSize()` | – | – | – | – |
| `double originU()` | – | – | – | – |
| `double originV()` | – | – | – | – |
| `double depthNear()` | – | – | – | – |
| `double depthRange()` | – | – | – | – |

## `CascadedShadowMaps.CasterScene`

```text
static interface CascadedShadowMaps.CasterScene
```

Szene der Schattenwerfer für die CPU-Referenz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double firstHit(Vec3 origin, Vec3 direction, double maxT)` | Liefert die Strecke bis zum ersten Treffer entlang eines Strahls. | `origin`: Startpunkt (Welt)<br>`direction`: normierte Richtung (Lichtrichtung)<br>`maxT`: maximale Strecke | Strecke oder `Double.POSITIVE_INFINITY` ohne Treffer | – |

## `CascadeFade`

```text
final class CascadeFade
```

Lineare Überblendung benachbarter Shadow-Kaskaden und weiches Ausblenden am Maximalradius (`#1666`). Im Band vor jeder Grenze wird die Sichtbarkeit beider Kaskaden gemischt, am Ende der letzten Kaskade gegen „beleuchtet“. Die Kaskaden brauchen dafür `CascadedShadowMaps#blendOverlap` `>= blendFraction`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"float cascadeBlend(float viewDepth, float splitFar, float blendFraction) { float start = splitFar * (1.0 - blendFraction); return smoothstep(start, splitFar, viewDepth); } float cascadeLit(sampler2DArray maps, mat4 light, int layer, vec3 p, float bias) { vec3 q = (light * vec4(p, 1.0)).xyz; vec2 size = vec2(textureSize(maps, 0).xy); vec2 t = q.xy * size - 0.5; ivec2 i = ivec2(floor(t)); if (any(lessThan(i, ivec2(0))) \|\| any(greaterThanEqual(i + 1, ivec2(size)))) { return 1.0; } vec2 f = t - vec2(i); float r = q.z - bias; float a = r > texelFetch(maps, ivec3(i, layer), 0).r ? 0.0 : 1.0; float b = r > texelFetch(maps, ivec3(i + ivec2(1, 0), layer), 0).r ? 0.0 : 1.0; float c = r > texelFetch(maps, ivec3(i + ivec2(0, 1), layer), 0).r ? 0.0 : 1.0; float d = r > texelFetch(maps, ivec3(i + 1, layer), 0).r ? 0.0 : 1.0; return mix(mix(a, b, f.x), mix(c, d, f.x), f.y); } "` | GLSL: Überblendgewicht und gefilterter Vergleich; `bias` ist auf die Tiefe normiert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CascadeFade(CascadedShadowMaps maps, double blendFraction)` | Erzeugt die Überblendung. | `maps`: Kaskaden<br>`blendFraction`: Bandbreite als Anteil der Grenztiefe (`0..<1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double weight(double viewDepth, double splitFar)` | Gewicht wie im Shader. | `viewDepth`: View-Tiefe<br>`splitFar`: Grenze der Kaskade | `0` vor dem Band, `1` ab der Grenze | – |
| `double visibility(Vec3 worldPos, double viewDepth, double bias)` | Überblendete Sichtbarkeit. | `worldPos`: Empfänger<br>`viewDepth`: View-Tiefe<br>`bias`: Tiefen-Bias | `0` verschattet bis `1` beleuchtet | – |

## `CascadeRefreshScheduler`

```text
final class CascadeRefreshScheduler
```

Zeitplan für die Aktualisierung der Shadow-Cascades: jede Cascade wird nur in jedem `period`-ten Frame neu gerendert (`#1760`). Die nahen Cascades (C1, C2) haben Periode 1, also 60 Hz. Die entfernten (C3, C4) haben Periode 2 und 4. Alle Perioden beginnen bei Frame 0, deshalb rendern im ersten Frame alle Cascades. Eine übersprungene Cascade behält ihre zuletzt gerenderte Matrix; das Halten der Matrix übernimmt der Aufrufer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CascadeRefreshScheduler(int... periods)` | Erzeugt einen Zeitplan. | `periods`: Periode je Cascade in Frames, jeder Eintrag größer oder gleich 1 | `IllegalArgumentException`: bei leerem Array oder Periode kleiner 1 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CascadeRefreshScheduler standard()` | Standardplan: C1 und C2 jeden Frame, C3 jeden zweiten, C4 jeden vierten Frame. | – | Zeitplan mit den Perioden `1, 1, 2, 4` | – |
| `boolean renders(int cascade, long frame)` | Ob die Cascade in diesem Frame gerendert wird. | `cascade`: Index der Cascade ab 0<br>`frame`: Frame-Nummer ab 0 | `true`, wenn gerendert wird | – |
| `long renderCount(long frames)` | Anzahl der Cascade-Renders über einen Zeitraum. | `frames`: Anzahl der Frames ab Frame 0 | Summe der Renders aller Cascades | – |
| `double savingsRatio(long frames)` | Anteil der eingesparten Renders gegenüber dem Rendern jeder Cascade in jedem Frame. | `frames`: Anzahl der Frames ab Frame 0, größer 0 | Einsparung im Bereich `0..1` | – |

## `CasSharpenPass`

```text
final class CasSharpenPass implements AutoCloseable
```

Kontrastadaptives Schärfen (Verfahren nach AMD FidelityFX CAS, eigene Umsetzung) beim Hochskalieren vor der UI-Komposition. Das Ergebnis wird auf Minimum und Maximum der Nachbarschaft begrenzt und erzeugt deshalb keine Ringing-Halos (`#1732`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CasSharpenPass()` | Übersetzt den Shader; braucht einen aktiven GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int source, float sharpness, int targetFbo, int width, int height)` | Skaliert und schärft. | `source`: niedrig aufgelöstes Bild (linear gefiltert)<br>`sharpness`: 0 bis 1<br>`targetFbo`: Ziel in nativer Größe<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `CcdIkSolver2D`

```text
final class CcdIkSolver2D
```

CCD-IK-Solver (Cyclic Coordinate Descent) für offene 2D-Ketten mit Winkel-Dämpfung (`#1079`) und Gelenkschranken (`#1080`). Jede Iteration dreht die Gelenke vom Endeffektor zur Wurzel in Richtung Ziel, je Gelenk um höchstens `maxStepDeg`. Zusätzlich ändert sich jedes Gelenk je `solve`-Aufruf (also je Frame) insgesamt um höchstens `maxDeltaDeg`: springt das Ziel über die Gelenkachse, dreht die Kette weich nach, statt um 180° umzuschlagen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CcdIkSolver2D(double[] jointX, double[] jointY, double maxStepDeg, double maxDeltaDeg)` | Erzeugt eine Kette aus Gelenkpositionen. | `jointX`: Gelenk-X, Index 0 ist die feste Wurzel<br>`jointY`: Gelenk-Y<br>`maxStepDeg`: größter Drehwinkel je Gelenk und Iteration in Grad (positiv)<br>`maxDeltaDeg`: größte Gesamtänderung je Gelenk und Aufruf in Grad (positiv) | `IllegalArgumentException`: bei weniger als zwei Gelenken oder nicht positiven Winkeln |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setConstraint(int joint, HingeConstraint2D constraint)` | Begrenzt das Gelenk eines Segments; die Stellung wird sofort gültig gemacht. | `joint`: Endgelenk des Segments ab 1<br>`constraint`: Schranke relativ zum Elternsegment | – | – |
| `double jointAngle(int joint)` | Relativer Winkel des Segments, das in `joint` endet. | `joint`: Gelenkindex ab 1 | Winkel in Radiant | – |
| `double x(int joint)` | X eines Gelenks. | `joint`: Gelenkindex | X | – |
| `double y(int joint)` | Y eines Gelenks. | `joint`: Gelenkindex | Y | – |
| `CcdIkSolver2D.Result solve(double tx, double ty, double tolerance, int maxIterations)` | Führt die Kette an das Ziel heran. | `tx`: Ziel-X<br>`ty`: Ziel-Y<br>`tolerance`: zulässiger Abstand der Spitze<br>`maxIterations`: Iterationsobergrenze | Ergebnis | – |

## `CcdIkSolver2D.Result`

```text
static final record CcdIkSolver2D.Result
```

Ergebnis eines Solver-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `iterations` | `int` | ausgeführte Iterationen |
| `converged` | `boolean` | `true`, wenn die Spitze innerhalb der Toleranz liegt |
| `error` | `double` | Abstand der Spitze zum Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int iterations, boolean converged, double error)` | – | `iterations`<br>`converged`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int iterations()` | – | – | – | – |
| `boolean converged()` | – | – | – | – |
| `double error()` | – | – | – | – |

## `CdlodTerrain`

```text
final class CdlodTerrain
```

CDLOD-Quadtree-Terrain (Continuous Distance-Dependent Level of Detail, nach Strugar 2009) mit Vertex-Morphing (`#3825`). Aufbau: Ein Quadtree über einer `TerrainHeightmap`; LOD `0` ist die feinste Stufe (Blätter), LOD `lodCount - 1` die Wurzel. Jeder Knoten wird mit demselben regelmäßigen Gitter aus `gridDim × gridDim` Quads gezeichnet (GPU-Instancing: ein Mesh, eine Instanz je Knoten, siehe `gridMesh(int)` und `instanceData(List)`); Viertel eines Elternknotens, deren Kind nicht ausgewählt wurde, werden mit einem halb so großen Gitter auf der LOD-Stufe des Elternknotens gezeichnet. Auswahl: Jede Stufe `l` hat einen Sichtbereich `range(l) = lod0Range · 2^l`. Ein Knoten wird verfeinert, wenn seine 3D-Box die Kugel mit Radius `range(l - 1)` um die Kamera schneidet. Morphing: Im Vertex-Shader (`VERTEX_SHADER_GLSL`, CPU-Referenz `morphVertex`) wird jeder Vertex abhängig vom Kameraabstand `d` mit `k = clamp((d - morphStart) / (morphEnd - morphStart))` auf das Gitter der nächstgröberen Stufe gezogen (`morphed = world0 - fract(grid / 2) · 2 · spacing · k`, in Weltkoordinaten, damit Kantenvertices benachbarter Knoten auch in Float bitgleich sind); die Höhe wird an der gemorphten Position abgetastet. `morphEnd(l) = range(l)`, `morphStart(l) = range(l-1) + (range(l) - range(l-1)) · morphStartRatio`. Der Konstruktor erzwingt `diag(l) <= morphStart(l+1) - range(l)` (3D-Diagonale eines Knotens der Stufe `l` inklusive Höhenspanne). Daraus folgt: An einer Grenze zwischen Stufe `l` und `l+1` ist der feine Knoten vollständig gemorpht (`k = 1`) und der grobe noch gar nicht (`k = 0`) — die Kanten sind lückenlos und ohne T-Junctions, benachbarte Knoten unterscheiden sich um höchstens eine Stufe, und beim Wechsel der Auswahl ist die Geometrie stetig (kein Aufspringen).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aGrid; layout(location = 1) in vec4 aInstance; uniform sampler2D uHeightmap; uniform vec2 uHeightmapSamples; uniform float uSampleSpacing; uniform vec3 uCamera; uniform vec2 uMorph[16]; uniform mat4 uViewProjection; out float vHeight; out vec2 vWorldXZ; float sampleHeight(vec2 xz) { vec2 uv = (xz / uSampleSpacing + 0.5) / uHeightmapSamples; return texture(uHeightmap, uv).r; } vec2 morphVertex(vec2 grid, vec2 world0, float spacing, float k) { vec2 fracPart = fract(grid * 0.5) * 2.0; return world0 - fracPart * (spacing * k); } void main() { float spacing = aInstance.z; vec2 m = uMorph[int(aInstance.w)]; vec2 world0 = aInstance.xy + aGrid * spacing; float dist = distance(uCamera, vec3(world0.x, sampleHeight(world0), world0.y)); float k = m.y > m.x ? clamp((dist - m.x) / (m.y - m.x), 0.0, 1.0) : step(m.y, dist); vec2 world = morphVertex(aGrid, world0, spacing, k); float h = sampleHeight(world); vHeight = h; vWorldXZ = world; gl_Position = uViewProjection * vec4(world.x, h, world.y, 1.0); } "` | GLSL-330-Vertex-Shader des instanziierten Terrain-Renderers. Attribut 0: Gitterposition in Quads, Attribut 1 (pro Instanz): `(x, z, spacing, lod)`. Die Morph-Logik entspricht exakt `morphVertex`. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in float vHeight; uniform vec2 uHeightRange; out vec4 fragColor; void main() { float t = clamp((vHeight - uHeightRange.x) / max(uHeightRange.y - uHeightRange.x, 1e-6), 0.0, 1.0); fragColor = vec4(mix(vec3(0.20, 0.35, 0.15), vec3(0.85, 0.85, 0.80), t), 1.0); } "` | Passender GLSL-330-Fragment-Shader (Höhen-Farbverlauf). |
| `MAX_LODS` | `int` | `16` | Größte unterstützte Stufenanzahl (Größe des Uniform-Arrays `uMorph`). |
| `INSTANCE_FLOATS` | `int` | `4` | Gleitkomma-Werte je Instanz in `instanceData(List)`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CdlodTerrain(TerrainHeightmap heightmap, int gridDim, int lodCount, double lod0Range, double morphStartRatio)` | Baut den Quadtree über einer Höhenkarte. | `heightmap`: Höhenkarte mit `gridDim · 2^(lodCount-1) + 1` Samples je Seite<br>`gridDim`: Quads je Knotenseite (Vielfaches von 4)<br>`lodCount`: Anzahl der Stufen (`1..16`)<br>`lod0Range`: Sichtbereich der feinsten Stufe<br>`morphStartRatio`: Beginn des Morph-Bereichs relativ zwischen zwei Stufen (`(0, 1]`) | `IllegalArgumentException`: bei unpassenden Maßen oder zu kleinen Sichtbereichen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TerrainHeightmap heightmap()` | Höhenkarte. | – | Höhenkarte | – |
| `int gridDim()` | Quads je Knotenseite. | – | `gridDim` | – |
| `int lodCount()` | Anzahl der Stufen. | – | Stufen | – |
| `double nodeSize(int lod)` | Kantenlänge eines Knotens einer Stufe. | `lod`: Stufe | Größe | – |
| `double range(int lod)` | Sichtbereich (= Morph-Ende) einer Stufe. | `lod`: Stufe | Radius | – |
| `double morphStart(int lod)` | Morph-Beginn einer Stufe. | `lod`: Stufe | Abstand | – |
| `List<CdlodTerrain.SelectedNode> select(double camX, double camY, double camZ)` | Wählt die zu zeichnenden Knoten für eine Kameraposition (Algorithmus nach CDLOD). | `camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z | ausgewählte Knoten (überdecken die Terrainfläche lückenlos und überlappungsfrei) | – |
| `static double morphFactor(double distance, double start, double end)` | Morph-Faktor wie im Shader. | `distance`: Abstand Kamera–Vertex<br>`start`: Morph-Beginn<br>`end`: Morph-Ende | `k` in `[0, 1]` | – |
| `double[] morphVertex(CdlodTerrain.SelectedNode node, int gx, int gz, double camX, double camY, double camZ, double[] out)` | CPU-Referenz des Vertex-Shaders: gemorphte Weltposition eines Gitter-Vertex. | `node`: Knoten<br>`gx`: Gitterindex X in `[0, quads]`<br>`gz`: Gitterindex Z in `[0, quads]`<br>`camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z<br>`out`: Ziel `{x, y, z}` (Länge 3) | `out` | – |
| `double surfaceHeight(List<CdlodTerrain.SelectedNode> selection, double camX, double camY, double camZ, double x, double z)` | Höhe der gezeichneten (gemorphten, triangulierten) Oberfläche an einer Weltposition — CPU-Referenz für Picking und Tests. | `selection`: Auswahl aus `select`<br>`camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z<br>`x`: Welt X<br>`z`: Welt Z | Höhe oder `NaN`, wenn kein Knoten den Punkt überdeckt | – |
| `static CdlodTerrain.GridMesh gridMesh(int quads)` | Erzeugt das gemeinsame Gitter-Mesh für das Instancing. | `quads`: Quads je Seite (`>= 1`) | Mesh mit `(quads+1)²` Vertices und `6·quads²` Indizes | – |
| `static float[] instanceData(List<CdlodTerrain.SelectedNode> nodes)` | Instanzpuffer für einen instanziierten Draw-Call: je Knoten `(x, z, spacing, lod)`. | `nodes`: Knoten (z. B. nur volle Knoten oder nur Viertel, je Gitter-Mesh ein Draw-Call) | Puffer der Länge `nodes.size() · INSTANCE_FLOATS` | – |
| `float[] morphUniforms()` | Uniform-Werte `uMorph` (je Stufe `(morphStart, morphEnd)`). | – | Puffer der Länge `2 · lodCount` | – |

## `CdlodTerrain.GridMesh`

```text
static final record CdlodTerrain.GridMesh
```

Regelmäßiges Gitter-Mesh für das Instancing.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `quads` | `int` | Quads je Seite |
| `positions` | `float[]` | Gitterpositionen `(gx, gz)` je Vertex in Quad-Einheiten |
| `indices` | `int[]` | Dreiecksindizes (Diagonale je Quad von `(i, j)` nach `(i+1, j+1)`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridMesh(int quads, float[] positions, int[] indices)` | – | `quads`<br>`positions`<br>`indices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Anzahl Vertices. | – | `(quads + 1)²` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int quads()` | – | – | – | – |
| `float[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `CdlodTerrain.SelectedNode`

```text
static final record CdlodTerrain.SelectedNode
```

Ein ausgewählter Knoten bzw. Knotenviertel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Welt-X der Ecke |
| `z` | `double` | Welt-Z der Ecke |
| `size` | `double` | Kantenlänge |
| `lod` | `int` | Stufe (bestimmt Vertex-Abstand und Morph-Bereich) |
| `quads` | `int` | Quads je Seite (`gridDim` oder `gridDim / 2` für Viertel) |
| `minY` | `float` | minimale Höhe in der Fläche |
| `maxY` | `float` | maximale Höhe in der Fläche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectedNode(double x, double z, double size, int lod, int quads, float minY, float maxY)` | – | `x`<br>`z`<br>`size`<br>`lod`<br>`quads`<br>`minY`<br>`maxY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double spacing()` | Vertex-Abstand. | – | `size / quads` | – |
| `boolean contains(double px, double pz)` | Ob ein Punkt in der Fläche liegt (Ränder eingeschlossen). | `px`: Welt X<br>`pz`: Welt Z | `true`, wenn enthalten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double size()` | – | – | – | – |
| `int lod()` | – | – | – | – |
| `int quads()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float maxY()` | – | – | – | – |

## `CdlodTerrainRenderer`

```text
final class CdlodTerrainRenderer
```

GPU-instanziierter OpenGL-Renderer für `CdlodTerrain` (`#3825`). Zeichnet die CDLOD-Auswahl mit genau zwei instanziierten Draw-Calls (volles Gitter und Viertelgitter) über `CdlodTerrain#VERTEX_SHADER_GLSL` / `CdlodTerrain#FRAGMENT_SHADER_GLSL`; die Höhenkarte liegt als `R32F`-Textur mit linearer Filterung vor. `captureVertices` führt denselben Vertex-Shader per Transform-Feedback aus und liefert die gemorphten Weltpositionen aller Gitter-Vertices — die Grundlage des Shader-Unit-Tests auf echter GPU (lückenlose LOD-Übergänge, keine T-Junctions). Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CdlodTerrainRenderer(CdlodTerrain terrain)` | Kompiliert die Shader und lädt Höhenkarte und Gitter-Meshes hoch. | `terrain`: Terrain | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setHoleMask(TerrainHoleMask mask)` | Aktiviert eine Lochmaske (`#3839`): Fragmente in markierten Zellen werden verworfen, Nachbarzellen bleiben unverändert. Spätere Änderungen an der Maske werden beim nächsten `draw` hochgeladen. | `mask`: Maske mit `samplesX - 1` × `samplesZ - 1` Zellen oder `null` zum Abschalten | – | `IllegalArgumentException`: wenn die Zellzahl nicht zur Höhenkarte passt |
| `int draw(List<CdlodTerrain.SelectedNode> selection, double camX, double camY, double camZ, float[] viewProjection)` | Zeichnet die Auswahl mit zwei instanziierten Draw-Calls in den aktuell gebundenen Framebuffer. | `selection`: Auswahl aus `CdlodTerrain#select`<br>`camX`: Kamera X (für Morphing)<br>`camY`: Kamera Y<br>`camZ`: Kamera Z<br>`viewProjection`: View-Projection-Matrix (16 Floats, spaltenweise) | Anzahl der abgesetzten Draw-Calls | – |
| `float[][] captureVertices(List<CdlodTerrain.SelectedNode> selection, double camX, double camY, double camZ)` | Führt den Vertex-Shader per Transform-Feedback für alle Gitter-Vertices der Auswahl aus. | `selection`: Auswahl aus `CdlodTerrain#select`<br>`camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z | je Knoten (in Auswahl-Reihenfolge) `(quads+1)²` Vertices zeilenweise (`gz` außen) mit je `(x, y, z)` der gemorphten Weltposition | – |
| `float heightMin()` | Kleinste Höhe der Höhenkarte (unteres Ende von `uHeightRange`). | – | Höhe | – |
| `float heightMax()` | Größte Höhe der Höhenkarte (oberes Ende von `uHeightRange`). | – | Höhe | – |
| `void dispose()` | Gibt alle GL-Ressourcen frei. | – | – | – |

## `ChaikinPathSmoother`

```text
final class ChaikinPathSmoother
```

Chaikin-Corner-Cutting für Gitterpfade (Ziel `#1190`). Jede Kante `A→B` wird durch `Q = A + t·(B−A)` und `R = A + (1−t)·(B−A)` ersetzt. Ein Durchlauf wird nur übernommen, wenn kein neues Segment eine gesperrte Zelle im offenen Inneren schneidet (exakter Segment-gegen-Zelle-Test statt Punktproben). Sonst wird `t` halbiert; ist auch dann kein gültiger Schnitt möglich, bleibt der Durchlauf aus und der Pfad unverändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] smooth(double[] xy, int iterations, ChaikinPathSmoother.BlockedCell blocked)` | Glättet einen Polygonzug über mehrere Chaikin-Durchläufe. | `xy`: Stützpunkte als flaches Array `x0, y0, x1, y1, …` in Zellkoordinaten, mindestens zwei Punkte<br>`iterations`: Anzahl der Durchläufe, nicht negativ<br>`blocked`: Sperrprüfung der Zellen | geglättete Stützpunkte; bei gesperrtem Schnitt die unveränderte Eingabe (als Kopie) | `IllegalArgumentException`: bei ungültigen Argumenten |

## `ChaikinPathSmoother.BlockedCell`

```text
static interface ChaikinPathSmoother.BlockedCell
```

Prüft, ob eine Gitterzelle gesperrt ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isBlocked(int x, int y)` | Liefert `true`, wenn die Zelle begehbar nicht ist. | `x`: Zellen-Index in x-Richtung, Zelle `x` umfasst `[x, x+1)`<br>`y`: Zellen-Index in y-Richtung | `true` bei gesperrter Zelle | – |

## `ChannelPackerCli`

```text
final class ChannelPackerCli
```

Kommandozeilen-Werkzeug, das Graustufen-Maps verlustfrei in eine RGBA-Datei packt (`#1597`). Belegung: Rot = Roughness, Grün = Metallic, Blau = AO, Alpha = Height. Fehlt ein Eingabekanal, wird er mit dem konfigurierbaren Default-Wert gefüllt (Standard `255`). Die Eingaben werden per Kanal übernommen, ohne Umrechnung, daher ist das Ergebnis verlustfrei. Aufruf: `--out ziel.png [--roughness r.png] [--metallic m.png] [--ao a.png] [--height h.png] [--default-roughness 0..255] [--default-metallic 0..255] [--default-ao 0..255] [--default-height 0..255]`. Exit-Code `0` bei Erfolg, `1` bei Ein-/Ausgabefehlern, `2` bei Aufruffehlern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exit-Code bei Erfolg. |
| `EXIT_IO` | `int` | `1` | Exit-Code bei Ein-/Ausgabefehlern. |
| `EXIT_USAGE` | `int` | `2` | Exit-Code bei fehlerhaftem Aufruf. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstiegspunkt der Kommandozeile. | `args`: Kommandozeilen-Argumente | – | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt das Werkzeug aus und liefert den Exit-Code. | `args`: Kommandozeilen-Argumente<br>`out`: Ausgabe für Hinweise<br>`err`: Ausgabe für Fehler | Exit-Code `EXIT_OK`, `EXIT_IO` oder `EXIT_USAGE` | – |

## `CinematicLetterboxController`

```text
final class CinematicLetterboxController
```

Controller for smoothly animated top and bottom cinematic letterbox bars in logical `1920x1080` display coordinates.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BAR_HEIGHT` | `float` | `120.0` | Default cinematic letterbox bar height in logical `1920x1080` pixels. |
| `DEFAULT_TRANSITION_SECONDS` | `double` | `0.45` | Default transition duration in seconds used by `engageDefault()`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CinematicLetterboxController()` | Creates a `CinematicLetterboxController` initialized in the inactive state (`barHeight = 0.0f`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void engage(float barHeight, double transitionSeconds)` | Animates the letterbox bars toward `barHeight` over `transitionSeconds`. | `barHeight`: target height of each bar in logical pixels (`>= 0.0f`)<br>`transitionSeconds`: animation duration in seconds (`>= 0.0`) | – | `IllegalArgumentException`: if `barHeight < 0.0f` or non-finite, or if `transitionSeconds < 0.0` or non-finite |
| `void engageDefault()` | Animates the letterbox bars to `DEFAULT_BAR_HEIGHT` over `DEFAULT_TRANSITION_SECONDS`. | – | – | – |
| `void release(double transitionSeconds)` | Animates the letterbox bars back to `0.0f` over `transitionSeconds`. | `transitionSeconds`: retraction duration in seconds (`>= 0.0`) | – | `IllegalArgumentException`: if `transitionSeconds < 0.0` or non-finite |
| `void update(double deltaSeconds)` | Advances the letterbox animation by `deltaSeconds`. | `deltaSeconds`: elapsed frame time in seconds (`>= 0.0`) | – | `IllegalArgumentException`: if `deltaSeconds < 0.0` or non-finite |
| `float getCurrentBarHeight()` | Returns the current interpolated height of each letterbox bar in logical pixels. | – | current bar height (`>= 0.0f`) | – |
| `boolean isActive()` | Returns whether the letterbox bars are currently visible or animating toward a non-zero height. | – | `true` if `currentBarHeight > 0.0f` or `targetBarHeight > 0.0f` | – |
| `Rect2f getTopBarRect(float logicalWidth)` | Computes the top letterbox bar rectangle spanning `[0, logicalWidth] x [0, currentBarHeight]`. | `logicalWidth`: logical viewport width in pixels (`> 0.0f`) | top bar `Rect2f` | `IllegalArgumentException`: if `logicalWidth <= 0.0f` or non-finite |
| `Rect2f getBottomBarRect(float logicalWidth, float logicalHeight)` | Computes the bottom letterbox bar rectangle anchored to the bottom of the logical viewport. | `logicalWidth`: logical viewport width in pixels (`> 0.0f`)<br>`logicalHeight`: logical viewport height in pixels (`> 0.0f`) | bottom bar `Rect2f` | `IllegalArgumentException`: if either dimension is `<= 0.0f` or non-finite |

## `CleanPixelRotate`

```text
final class CleanPixelRotate implements AutoCloseable
```

Konturerhaltende Pixel-Art-Drehung per Shader (`#1493`). Die 1-px-Kontur wird nicht Texel für Texel abgetastet, sondern als Streckenzug zwischen benachbarten Kontur-Texeln gedreht: Ein Zielpixel gehört zur Kontur, wenn sein zurückgedrehter Mittelpunkt höchstens `{@value #BAND}` Texel von einer Strecke entfernt ist. Die Füllung wird nächstgelegen abgetastet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BAND` | `float` | `0.5` | Halbe Konturbreite in Texeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CleanPixelRotate(int[] rgba, int width, int height, int outlineColor)` | Lädt das Sprite. | `rgba`: Pixel `0xRRGGBBAA`, erste Zeile unten<br>`width`: Breite<br>`height`: Höhe<br>`outlineColor`: Konturfarbe `0xRRGGBBAA` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(float centreX, float centreY, double radians)` | Zeichnet das um die Sprite-Mitte gedrehte Sprite in den gebundenen Framebuffer (1 Texel = 1 Pixel). | `centreX`: Mitte X in Pixeln<br>`centreY`: Mitte Y in Pixeln<br>`radians`: Drehwinkel gegen den Uhrzeigersinn | – | – |
| `void close()` | – | – | – | – |

## `ClearShotSelector`

```text
final class ClearShotSelector
```

ClearShot (`#1661`): hält die Live-Kamera, solange sie freie Sicht auf das Ziel hat, und wechselt bei Verdeckung spätestens nach `cooldown` auf die beste unverdeckte Kamera (höchste Priorität, dann nächste).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClearShotSelector(List<VirtualCamera> cameras, ClearShotSelector.Occlusion occlusion, double cooldown)` | Erzeugt den Selector; die erste Kamera ist zunächst live. | `cameras`: Kameras (mindestens eine)<br>`occlusion`: Sichtlinienprüfung<br>`cooldown`: Mindestabstand zweier Wechsel in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualCamera update(Vec3 target, double dt)` | Aktualisiert die Auswahl. | `target`: Zielpunkt<br>`dt`: Zeitschritt in Sekunden | Live-Kamera | – |

## `ClearShotSelector.Occlusion`

```text
static interface ClearShotSelector.Occlusion
```

Sichtlinienprüfung (z. B. Raycast gegen die Physikwelt).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blocked(Vec3 from, Vec3 to)` | Prüft die Strecke. | `from`: Kameraposition<br>`to`: Zielpunkt | `true`, wenn ein Hindernis dazwischen liegt | – |
