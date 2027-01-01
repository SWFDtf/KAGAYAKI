# `de.swfdtf.platform`: GpuDriverBlocklist bis PointerFrameStream.GestureType

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `GpuDriverBlocklist`

```text
final class GpuDriverBlocklist
```

Sperrliste fehlerhafter GPU-/Treiberkombinationen (`#5527`). Ein Eintrag passt, wenn Hersteller und Renderer-Name die jeweils angegebene Teilzeichenkette enthalten (Groß-/Kleinschreibung egal). Passt ein Eintrag und wurde Vulkan angefordert, wird auf GLES ausgewichen und ein Logeintrag mit dem Grund geschrieben. Die Liste ist leer, bis ein Treiberfehler belegt ist. Nicht belegt: Die Abnahme verlangt eine gemeldete Treiberkennung auf dem Zielsystem. Diese Klasse prüft die Entscheidung gegen gemeldete (auch simulierte) Treiberdaten, nicht gegen echte Treiber.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOG_CATEGORY` | `String` | `"Renderer"` | Log-Kategorie für Sperrlisten-Entscheidungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuDriverBlocklist(List<GpuDriverBlocklist.Entry> entries)` | Erzeugt eine Sperrliste. | `entries`: Einträge, kopiert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuDriverBlocklist empty()` | Liefert eine leere Sperrliste. | – | Liste ohne Einträge | – |
| `GpuDriverBlocklist.Decision resolve(GpuDriverBlocklist.DriverInfo info, GpuDriverBlocklist.Api requested, EngineLogger logger)` | Prüft die angeforderte API gegen die Sperrliste. Vulkan wird bei einem passenden Eintrag durch GLES ersetzt und der Grund protokolliert. GL und GLES bleiben unverändert. | `info`: gemeldete Treiberdaten<br>`requested`: angeforderte API<br>`logger`: Logger für den Rückfall, darf `null` sein | Entscheidung | – |

## `GpuDriverBlocklist.Api`

```text
static final enum GpuDriverBlocklist.Api
```

Grafik-API, auf die die Sperrliste entscheidet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VULKAN` | Vulkan 1.3. |
| `GLES` | OpenGL ES 3 als Rückfall für Vulkan. |
| `GL` | OpenGL 3.3 Core. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuDriverBlocklist.Api[] values()` | – | – | – | – |
| `static GpuDriverBlocklist.Api valueOf(String name)` | – | `name` | – | – |

## `GpuDriverBlocklist.Decision`

```text
static final record GpuDriverBlocklist.Decision
```

Ergebnis der Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `api` | `GpuDriverBlocklist.Api` | tatsächlich zu verwendende Grafik-API |
| `fellBack` | `boolean` | `true`, wenn statt Vulkan auf GLES ausgewichen wurde |
| `reason` | `String` | Grund bei Rückfall (sonst leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decision(GpuDriverBlocklist.Api api, boolean fellBack, String reason)` | Prüft, dass die API gesetzt ist; ein fehlender Grund wird leer. | `api`<br>`fellBack`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GpuDriverBlocklist.Api api()` | – | – | – | – |
| `boolean fellBack()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `GpuDriverBlocklist.DriverInfo`

```text
static final record GpuDriverBlocklist.DriverInfo
```

Gemeldete Treiberdaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vendor` | `String` | Herstellername |
| `renderer` | `String` | Renderer-Bezeichnung |
| `version` | `String` | Treiberversion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DriverInfo(String vendor, String renderer, String version)` | Prüft, dass keine Feldwerte `null` sind. | `vendor`<br>`renderer`<br>`version` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vendor()` | – | – | – | – |
| `String renderer()` | – | – | – | – |
| `String version()` | – | – | – | – |

## `GpuDriverBlocklist.Entry`

```text
static final record GpuDriverBlocklist.Entry
```

Sperreintrag für eine fehlerhafte Kombination.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vendorContains` | `String` | Teilzeichenkette des Herstellers |
| `rendererContains` | `String` | Teilzeichenkette des Renderers |
| `reason` | `String` | Grund für den Logeintrag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String vendorContains, String rendererContains, String reason)` | Prüft, dass alle Felder gesetzt und die Muster nicht leer sind. | `vendorContains`<br>`rendererContains`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vendorContains()` | – | – | – | – |
| `String rendererContains()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `HandheldPerformanceProfile`

```text
final enum HandheldPerformanceProfile
```

Wählbare Leistungsprofile für Handhelds (`#5492`): Bildrate, Renderauflösung und Effektstufe. Die Profile liefern nur Sollwerte. Die tatsächliche Leistungsaufnahme wird nicht gemessen, da hier kein Energiemessgerät angebunden ist. Die Werte werden als Konfigurationsschlüssel ausgegeben, wie bei `DeviceProfile#toConfig()`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BATTERY` | Akku: niedrigste Bildrate und Auflösung, reduzierte Effekte. |
| `BALANCED` | Ausgewogen: 60 Hz bei reduzierter Auflösung und mittleren Effekten. |
| `PERFORMANCE` | Leistung: 60 Hz bei voller Auflösung und allen Effekten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HandheldPerformanceProfile[] values()` | – | – | – | – |
| `static HandheldPerformanceProfile valueOf(String name)` | – | `name` | – | – |
| `String label()` | Anzeigename im Einstellungsmenü. | – | Bezeichnung | – |
| `int targetFps()` | Zielbildrate. | – | Bilder pro Sekunde | – |
| `float resolutionScale()` | Skalierung der Renderauflösung relativ zur Fenstergröße. | – | Faktor zwischen 0 und 1 | – |
| `int effectLevel()` | Effektstufe von 1 (niedrig) bis 3 (hoch). | – | Stufe | – |
| `Map<String, String> toConfig()` | Liefert die Profilwerte als Konfigurationsschlüssel. | – | Schlüssel `display.target_fps`, `render.resolution_scale`, `render.effect_level` | – |

## `HandheldReferenceSpecification`

```text
final record HandheldReferenceSpecification
```

Offene Hardware-Referenz für Community-Handhelds mit garantierter Engine-Kompatibilität (`#5611`). Die Spezifikation beschreibt drei Bereiche vollständig: SoC (Architektur, CPU-Kerne, Grafik-API), Display (Mindest- und Referenzauflösung, Bildwiederholrate) und Speicher (Arbeitsspeicher, Massenspeicher, Speicherstände). Ein Gerät ist kompatibel, wenn es mindestens diese Werte erreicht. Die Grenzwerte in `draft()` sind ein Vorschlag und an die Annahmen der Engine gebunden: GLES 3.0 als Grafik-API, Referenzbild 1920×1080 aus `RenderPipeline2D`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `soc` | `HandheldReferenceSpecification.Soc` | Anforderungen an den Prozessor und die Grafik |
| `display` | `HandheldReferenceSpecification.Display` | Anforderungen an das Display |
| `memory` | `HandheldReferenceSpecification.Memory` | Anforderungen an Arbeits- und Massenspeicher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HandheldReferenceSpecification(HandheldReferenceSpecification.Soc soc, HandheldReferenceSpecification.Display display, HandheldReferenceSpecification.Memory memory)` | – | `soc`<br>`display`<br>`memory` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HandheldReferenceSpecification draft()` | Liefert den Vorschlag der Referenz: Arm-64, vier Kerne, GLES 3.0, 1280×720 bis 1920×1080 bei 60 Hz, 2 GB RAM, 4 GB Massenspeicher und 256 MB für Speicherstände. | – | unveränderlicher Vorschlag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HandheldReferenceSpecification.Soc soc()` | – | – | – | – |
| `HandheldReferenceSpecification.Display display()` | – | – | – | – |
| `HandheldReferenceSpecification.Memory memory()` | – | – | – | – |

## `HandheldReferenceSpecification.Display`

```text
static final record HandheldReferenceSpecification.Display
```

Display-Anforderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minWidth` | `int` | kleinste unterstützte Breite in Pixeln |
| `minHeight` | `int` | kleinste unterstützte Höhe in Pixeln |
| `referenceWidth` | `int` | Referenzbreite des Spielbilds |
| `referenceHeight` | `int` | Referenzhöhe des Spielbilds |
| `minRefreshHz` | `int` | kleinste Bildwiederholrate in Hertz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Display(int minWidth, int minHeight, int referenceWidth, int referenceHeight, int minRefreshHz)` | Prüft die Werte. | `minWidth`<br>`minHeight`<br>`referenceWidth`<br>`referenceHeight`<br>`minRefreshHz` | `IllegalArgumentException`: wenn eine Größe nicht positiv ist oder das Referenzbild kleiner als das Mindestbild |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int minWidth()` | – | – | – | – |
| `int minHeight()` | – | – | – | – |
| `int referenceWidth()` | – | – | – | – |
| `int referenceHeight()` | – | – | – | – |
| `int minRefreshHz()` | – | – | – | – |

## `HandheldReferenceSpecification.GraphicsApi`

```text
static final enum HandheldReferenceSpecification.GraphicsApi
```

Grafik-API, die ein Referenzgerät mindestens bereitstellt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLES_3_0` | OpenGL ES 3.0. |
| `GL_3_3` | OpenGL 3.3 Core. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HandheldReferenceSpecification.GraphicsApi[] values()` | – | – | – | – |
| `static HandheldReferenceSpecification.GraphicsApi valueOf(String name)` | – | `name` | – | – |

## `HandheldReferenceSpecification.Memory`

```text
static final record HandheldReferenceSpecification.Memory
```

Speicheranforderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minRamMegabytes` | `int` | Arbeitsspeicher in Megabyte |
| `minStorageMegabytes` | `int` | freier Massenspeicher in Megabyte |
| `saveCacheMegabytes` | `int` | Platz für Speicherstände und Vorschaubilder in Megabyte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Memory(int minRamMegabytes, int minStorageMegabytes, int saveCacheMegabytes)` | Prüft die Werte. | `minRamMegabytes`<br>`minStorageMegabytes`<br>`saveCacheMegabytes` | `IllegalArgumentException`: wenn ein Wert nicht positiv ist oder der Speicherstand-Cache größer als der freie Massenspeicher ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int minRamMegabytes()` | – | – | – | – |
| `int minStorageMegabytes()` | – | – | – | – |
| `int saveCacheMegabytes()` | – | – | – | – |

## `HandheldReferenceSpecification.Soc`

```text
static final record HandheldReferenceSpecification.Soc
```

Prozessor- und Grafikanforderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `architecture` | `String` | Befehlssatz: `aarch64`, `x86_64` oder `riscv64` |
| `cpuCores` | `int` | Anzahl der CPU-Kerne, mindestens 2 |
| `graphicsApi` | `HandheldReferenceSpecification.GraphicsApi` | Mindestversion der Grafik-API |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Soc(String architecture, int cpuCores, HandheldReferenceSpecification.GraphicsApi graphicsApi)` | Prüft die Werte. | `architecture`<br>`cpuCores`<br>`graphicsApi` | `NullPointerException`: wenn ein Feld `null` ist<br>`IllegalArgumentException`: wenn die Architektur unbekannt oder die Kernzahl unter 2 liegt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String architecture()` | – | – | – | – |
| `int cpuCores()` | – | – | – | – |
| `HandheldReferenceSpecification.GraphicsApi graphicsApi()` | – | – | – | – |

## `HandoffActivity`

```text
final record HandoffActivity
```

Handoff-Aktivität „Lesefortschritt“ für macOS und iOS (`#5575`). Enthält Aktivitätstyp, Titel und das `userInfo`-Wörterbuch mit Kapitel-ID und Zeilenindex. Die Übergabe an `NSUserActivity` erfolgt über eine native Brücke, die hier nicht enthalten ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterId` | `String` | Kapitel-ID |
| `lineIndex` | `int` | Zeilenindex |
| `title` | `String` | Anzeigetitel |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACTIVITY_TYPE` | `String` | `"de.swfdtf.kagayaki.reading"` | Aktivitätstyp, unter dem das Gerät den Lesestand anbietet. |
| `KEY_CHAPTER_ID` | `String` | `"chapterId"` | Schlüssel für die Kapitel-ID im `userInfo`-Wörterbuch. |
| `KEY_LINE_INDEX` | `String` | `"lineIndex"` | Schlüssel für den Zeilenindex im `userInfo`-Wörterbuch. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HandoffActivity(String chapterId, int lineIndex, String title)` | – | `chapterId`<br>`lineIndex`<br>`title` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HandoffActivity of(ResumePoint point)` | Erzeugt die Aktivität aus einem Lesestand. | `point`: Lesestand | Handoff-Aktivität | – |
| `Map<String, Object> userInfo()` | Liefert das `userInfo`-Wörterbuch mit Kapitel-ID und Zeilenindex. | – | unveränderliche Abbildung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chapterId()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `String title()` | – | – | – | – |

## `HdrOutputPath`

```text
final class HdrOutputPath
```

Ausgabepfad für erweiterte Helligkeit (`#5537`): scRGB unter Windows, EDR unter macOS, sonst SDR. Die Klasse wählt den Pfad und begrenzt Helligkeitswerte auf den Headroom des Displays. Der Headroom ist das Verhältnis von Spitzenhelligkeit zu SDR-Weiß; SDR-Weiß entspricht dem Wert `1.0`. Der Pfad selbst wird vom Plattform-Backend mit den Werten aus `ceiling(Mode, float, float)` gespeist. Nicht belegt: Die Abnahme verlangt einen Messwert über SDR-Weiß auf einem aktivierten HDR-Monitor. Diese Klasse prüft nur Auswahl und Begrenzung rechnerisch, ohne Monitormessung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SDR_WHITE_NITS` | `float` | `203.0` | Standard-SDR-Weiß in Nits laut Referenzmodell. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HdrOutputPath.Mode select(HostOs os, boolean hdrActive)` | Wählt den Ausgabemodus aus Betriebssystem und HDR-Zustand des Displays. | `os`: Betriebssystemfamilie des Hosts<br>`hdrActive`: `true`, wenn das Display HDR aktiv hat | `Mode#SCRGB_WINDOWS`, `Mode#EDR_MACOS` oder `Mode#SDR` | – |
| `static float headroom(float peakNits, float sdrWhiteNits)` | Headroom des Displays: Verhältnis von Spitzenhelligkeit zu SDR-Weiß, mindestens 1,0. | `peakNits`: Spitzenhelligkeit des Displays in Nits, positiv<br>`sdrWhiteNits`: SDR-Weiß in Nits, positiv | Headroom ab 1,0 | – |
| `static float ceiling(HdrOutputPath.Mode mode, float peakNits, float sdrWhiteNits)` | Obergrenze für Ausgabewerte im gewählten Modus. | `mode`: Ausgabemodus<br>`peakNits`: Spitzenhelligkeit in Nits<br>`sdrWhiteNits`: SDR-Weiß in Nits | `headroom(float, float)` für HDR-Modi, sonst `1.0` | – |
| `static float clamp(float linear, float ceiling)` | Begrenzt einen linearen Ausgabewert auf `[0, ceiling]`; `NaN` wird zu 0. | `linear`: linearer Wert, 1,0 entspricht SDR-Weiß<br>`ceiling`: Obergrenze aus `ceiling(Mode, float, float)` | geklemmter Wert | – |

## `HdrOutputPath.Mode`

```text
static final enum HdrOutputPath.Mode
```

Ausgabemodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCRGB_WINDOWS` | Windows scRGB (lineare Werte über 1,0). |
| `EDR_MACOS` | macOS Extended Dynamic Range. |
| `SDR` | Kein HDR, Werte bleiben im Bereich 0 bis 1. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HdrOutputPath.Mode[] values()` | – | – | – | – |
| `static HdrOutputPath.Mode valueOf(String name)` | – | `name` | – | – |

## `HeadlessPlatformWindow`

```text
final class HeadlessPlatformWindow implements PlatformWindow
```

Headless Referenz-Fenster (`#5422`): hält Titel, Größe und Cursor-Zustand ohne native Oberfläche. Das echte Desktop-Fenster verwaltet weiterhin `de.swfdtf.graphics.WindowManager` in `EngineApplication`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadlessPlatformWindow(String title, int width, int height, boolean cursorSupported)` | Erzeugt ein Fenster. | `title`: Titel<br>`width`: Breite (&gt; 0)<br>`height`: Höhe (&gt; 0)<br>`cursorSupported`: ob die Plattform einen Mauszeiger hat | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String title()` | – | – | – | – |
| `void setTitle(String title)` | – | `title` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `void onResize(int newWidth, int newHeight)` | – | `newWidth`<br>`newHeight` | – | – |
| `boolean setCursorVisible(boolean visible)` | – | `visible` | – | – |
| `boolean cursorVisible()` | – | – | – | – |

## `HidDescriptorAst`

```text
final class HidDescriptorAst
```

Abstrakter Syntaxbaum eines binären USB-HID-Report-Deskriptors (`#2450`) in reinem Java — gedacht für beliebige Spezialcontroller (HOTAS, Lenkräder, Pedale), deren Layout erst zur Laufzeit bekannt ist. Der Parser versteht Short- und Long-Items, Global-Items (Usage Page, Logical/Physical Min/Max, Unit, Unit Exponent, Report Size/Count/ID, Push/Pop), Local-Items (Usage, Usage Min/Max inkl. erweiterter 32-Bit-Usages, Delimiter) sowie Collections und die Main-Items Input/Output/Feature. Aus dem Baum lassen sich Achsen (Usage Pages `0x01` Generic Desktop und `0x02` Simulation Controls) und Buttons (Usage Page `0x09`) mit exakten Bit-Offsets ableiten und aus Reports lesen. Bit-Offsets zählen ab dem Ende des Report-ID-Bytes; `readAxis`/`readButton` erwarten den vollständigen Report (inklusive ID-Byte, falls `usesReportIds()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PAGE_GENERIC_DESKTOP` | `int` | `1` | Usage Page Generic Desktop. |
| `PAGE_SIMULATION` | `int` | `2` | Usage Page Simulation Controls (Lenkrad, Gas, Bremse, Kupplung, Ruder, Schub …). |
| `PAGE_BUTTON` | `int` | `9` | Usage Page Button. |
| `USAGE_HAT_SWITCH` | `int` | `57` | Usage Hat Switch auf Generic Desktop. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<HidDescriptorAst.Node> roots()` | Liefert die Wurzelknoten (Top-Level-Collections). | – | Knoten | – |
| `boolean usesReportIds()` | Ob der Deskriptor Report-IDs nutzt. | – | `true`, wenn Byte 0 eines Reports die ID ist | – |
| `List<HidDescriptorAst.Field> fields()` | Liefert alle Felder in Deskriptor-Reihenfolge (flach). | – | Felder | – |
| `List<HidDescriptorAst.Axis> axes()` | Liefert alle Input-Achsen (Variable-Felder auf Usage Page `0x01`/`0x02`). | – | Achsen in Deskriptor-Reihenfolge | – |
| `List<HidDescriptorAst.Button> buttons()` | Liefert alle Input-Buttons (Variable-Felder auf Usage Page `0x09`, je 1 Bit). | – | Buttons in Deskriptor-Reihenfolge | – |
| `HidDescriptorAst.Axis findAxis(int page, int id)` | Sucht eine Achse. | `page`: Usage Page<br>`id`: Usage-ID | Achse oder `null` | – |
| `long readAxis(byte[] report, HidDescriptorAst.Axis axis)` | Liest den Rohwert einer Achse (vorzeichenerweitert, wenn `Axis#signed()`). | `report`: vollständiger Report<br>`axis`: Achse | Wert | `IllegalArgumentException`: wenn der Report zu kurz ist |
| `boolean readButton(byte[] report, HidDescriptorAst.Button button)` | Liest den Pegel eines Buttons. | `report`: vollständiger Report<br>`button`: Button | `true`, wenn gedrückt | `IllegalArgumentException`: wenn der Report zu kurz ist |
| `static HidDescriptorAst parse(byte[] descriptor)` | Parst einen Report-Deskriptor. | `descriptor`: Roh-Bytes | Syntaxbaum | `IllegalArgumentException`: bei abgeschnittenen Items, Pop ohne Push, unbalancierten Collections oder Delimitern |

## `HidDescriptorAst.Axis`

```text
static final record HidDescriptorAst.Axis
```

Eine Achse (analoger Wert oder Hat-Switch) als Bitfeld.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `usage` | `HidDescriptorAst.Usage` | Usage (Page `0x01` oder `0x02`) |
| `reportId` | `int` | Report-ID |
| `bitOffset` | `int` | Bit-Offset hinter dem Report-ID-Byte |
| `bitSize` | `int` | Breite in Bits |
| `logicalMin` | `int` | logisches Minimum |
| `logicalMax` | `int` | logisches Maximum |
| `physicalMin` | `int` | physikalisches Minimum |
| `physicalMax` | `int` | physikalisches Maximum |
| `relative` | `boolean` | ob der Wert relativ ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Axis(HidDescriptorAst.Usage usage, int reportId, int bitOffset, int bitSize, int logicalMin, int logicalMax, int physicalMin, int physicalMax, boolean relative)` | – | `usage`<br>`reportId`<br>`bitOffset`<br>`bitSize`<br>`logicalMin`<br>`logicalMax`<br>`physicalMin`<br>`physicalMax`<br>`relative` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean signed()` | Ob die Achse vorzeichenbehaftet gelesen wird. | – | `true` bei negativem logischem Minimum | – |
| `boolean isHat()` | Ob es der Hat-Switch ist. | – | `true` bei `0x01:0x39` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HidDescriptorAst.Usage usage()` | – | – | – | – |
| `int reportId()` | – | – | – | – |
| `int bitOffset()` | – | – | – | – |
| `int bitSize()` | – | – | – | – |
| `int logicalMin()` | – | – | – | – |
| `int logicalMax()` | – | – | – | – |
| `int physicalMin()` | – | – | – | – |
| `int physicalMax()` | – | – | – | – |
| `boolean relative()` | – | – | – | – |

## `HidDescriptorAst.Button`

```text
static final record HidDescriptorAst.Button
```

Ein Button als einzelnes Bit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `int` | Button-Nummer (Usage-ID auf Page `0x09`, ab 1) |
| `reportId` | `int` | Report-ID |
| `bitOffset` | `int` | Bit-Offset hinter dem Report-ID-Byte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Button(int number, int reportId, int bitOffset)` | – | `number`<br>`reportId`<br>`bitOffset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int number()` | – | – | – | – |
| `int reportId()` | – | – | – | – |
| `int bitOffset()` | – | – | – | – |

## `HidDescriptorAst.Collection`

```text
static final record HidDescriptorAst.Collection implements HidDescriptorAst.Node
```

Eine Collection (`0xA1 … 0xC0`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `collectionType` | `int` | Typ (0 Physical, 1 Application, 2 Logical …) |
| `usage` | `HidDescriptorAst.Usage` | Usage der Collection (Page `0` und ID `0`, falls nicht angegeben) |
| `children` | `List<HidDescriptorAst.Node>` | Kindknoten in Deskriptor-Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Collection(int collectionType, HidDescriptorAst.Usage usage, List<HidDescriptorAst.Node> children)` | Kopiert die Kinder unveränderlich. | `collectionType`: Typ<br>`usage`: Usage<br>`children`: Kinder | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int collectionType()` | – | – | – | – |
| `HidDescriptorAst.Usage usage()` | – | – | – | – |
| `List<HidDescriptorAst.Node> children()` | – | – | – | – |

## `HidDescriptorAst.Field`

```text
static final record HidDescriptorAst.Field implements HidDescriptorAst.Node
```

Ein Input-/Output-/Feature-Item.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `HidDescriptorAst.ReportType` | Report-Typ |
| `reportId` | `int` | Report-ID (`0` ohne IDs) |
| `usages` | `List<HidDescriptorAst.Usage>` | Usage je Element (leer bei Konstant-Feldern); kürzer als `count` = letzte wiederholt |
| `bitOffset` | `int` | Bit-Offset hinter dem Report-ID-Byte |
| `bitSize` | `int` | Bits je Element |
| `count` | `int` | Anzahl Elemente |
| `logicalMin` | `int` | logisches Minimum |
| `logicalMax` | `int` | logisches Maximum |
| `physicalMin` | `int` | physikalisches Minimum (Standard: logisches Minimum) |
| `physicalMax` | `int` | physikalisches Maximum (Standard: logisches Maximum) |
| `unit` | `int` | Unit-Code |
| `unitExponent` | `int` | Unit-Exponent (vorzeichenbehaftet, 4 Bit) |
| `flags` | `int` | Main-Item-Flags (Bit 0 Konstant, Bit 1 Variable, Bit 2 Relativ) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Field(HidDescriptorAst.ReportType type, int reportId, List<HidDescriptorAst.Usage> usages, int bitOffset, int bitSize, int count, int logicalMin, int logicalMax, int physicalMin, int physicalMax, int unit, int unitExponent, int flags)` | Kopiert die Usages unveränderlich. | `type`: Report-Typ<br>`reportId`: Report-ID<br>`usages`: Usages<br>`bitOffset`: Bit-Offset<br>`bitSize`: Bits je Element<br>`count`: Anzahl<br>`logicalMin`: logisches Minimum<br>`logicalMax`: logisches Maximum<br>`physicalMin`: physikalisches Minimum<br>`physicalMax`: physikalisches Maximum<br>`unit`: Unit<br>`unitExponent`: Unit-Exponent<br>`flags`: Flags | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isConstant()` | Ob das Feld konstant (Padding) ist. | – | `true` bei Konstante | – |
| `boolean isVariable()` | Ob das Feld ein Variable-Feld ist (ein Wert je Usage; sonst Array). | – | `true` bei Variable | – |
| `HidDescriptorAst.Usage usage(int index)` | Usage des Elements `index`. | `index`: Elementindex | Usage oder `null`, wenn das Feld keine Usages hat | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HidDescriptorAst.ReportType type()` | – | – | – | – |
| `int reportId()` | – | – | – | – |
| `List<HidDescriptorAst.Usage> usages()` | – | – | – | – |
| `int bitOffset()` | – | – | – | – |
| `int bitSize()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `int logicalMin()` | – | – | – | – |
| `int logicalMax()` | – | – | – | – |
| `int physicalMin()` | – | – | – | – |
| `int physicalMax()` | – | – | – | – |
| `int unit()` | – | – | – | – |
| `int unitExponent()` | – | – | – | – |
| `int flags()` | – | – | – | – |

## `HidDescriptorAst.Node`

```text
static sealed interface HidDescriptorAst.Node
```

Knoten des Baums: `Collection` oder `Field`.

## `HidDescriptorAst.ReportType`

```text
static final enum HidDescriptorAst.ReportType
```

Typ eines Main-Item-Felds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Input-Report. |
| `OUTPUT` | Output-Report. |
| `FEATURE` | Feature-Report. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HidDescriptorAst.ReportType[] values()` | – | – | – | – |
| `static HidDescriptorAst.ReportType valueOf(String name)` | – | `name` | – | – |

## `HidDescriptorAst.Usage`

```text
static final record HidDescriptorAst.Usage
```

Eine Usage mit Page.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `page` | `int` | Usage Page |
| `id` | `int` | Usage-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Usage(int page, int id)` | – | `page`<br>`id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int page()` | – | – | – | – |
| `int id()` | – | – | – | – |

## `HidDevice`

```text
interface HidDevice extends AutoCloseable
```

Geöffnetes HID-Handle (`#2424`) mit Input-, Output- und Feature-Reports, entsprechend `hid_device` aus hidapi. Report-Puffer enthalten wie bei hidapi an Index 0 die Report-ID (bzw. 0 bei Geräten ohne IDs, die beim Lesen dann entfällt). Nach `close()` werfen alle Operationen `IllegalStateException`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HidDeviceInfo info()` | Gerätebeschreibung. | – | Info | – |
| `byte[] reportDescriptor()` | Roh-Report-Deskriptor des Geräts. | – | Kopie des Deskriptors | – |
| `int read(byte[] buffer, int timeoutMs)` | Liest den nächsten Input-Report. | `buffer`: Zielpuffer<br>`timeoutMs`: Wartezeit in ms (`0` = nicht blockierend, `-1` = unbegrenzt) | gelesene Bytes, `0` bei Timeout | – |
| `int write(byte[] report)` | Sendet einen Output-Report. | `report`: Report inkl. Report-ID an Index 0 | geschriebene Bytes | – |
| `int getFeatureReport(byte[] buffer)` | Liest einen Feature-Report; `buffer[0]` enthält die angefragte Report-ID. | `buffer`: Puffer | gelesene Bytes inkl. Report-ID | – |
| `int sendFeatureReport(byte[] report)` | Sendet einen Feature-Report. | `report`: Report inkl. Report-ID an Index 0 | geschriebene Bytes | – |
| `boolean isOpen()` | Ob das Handle offen ist. | – | `true`, wenn offen | – |
| `void close()` | Schließt das Handle und gibt seinen nativen Speicher frei (idempotent). | – | – | – |

## `HidDeviceInfo`

```text
final record HidDeviceInfo
```

Beschreibung eines enumerierten HID-Geräts (`#2424`), entsprechend `hid_device_info` aus hidapi.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | plattformspezifischer Gerätepfad (eindeutig je Service) |
| `vendorId` | `int` | USB-Vendor-ID |
| `productId` | `int` | USB-Product-ID |
| `serialNumber` | `String` | Seriennummer (leer, falls unbekannt) |
| `manufacturer` | `String` | Herstellername |
| `product` | `String` | Produktname |
| `usagePage` | `int` | primäre Usage-Page der obersten Collection |
| `usage` | `int` | primäre Usage der obersten Collection |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HidDeviceInfo(String path, int vendorId, int productId, String serialNumber, String manufacturer, String product, int usagePage, int usage)` | Validiert die Pflichtfelder. | `path`: Gerätepfad<br>`vendorId`: Vendor-ID<br>`productId`: Product-ID<br>`serialNumber`: Seriennummer<br>`manufacturer`: Hersteller<br>`product`: Produkt<br>`usagePage`: Usage-Page<br>`usage`: Usage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int vendorId()` | – | – | – | – |
| `int productId()` | – | – | – | – |
| `String serialNumber()` | – | – | – | – |
| `String manufacturer()` | – | – | – | – |
| `String product()` | – | – | – | – |
| `int usagePage()` | – | – | – | – |
| `int usage()` | – | – | – | – |

## `HidNativeArena`

```text
final class HidNativeArena implements AutoCloseable
```

Begrenzte Lebensdauer für nativen Speicher eines HID-Handles (`#2424`), nachgebildet nach `java.lang.foreign.Arena` (in Java 21 noch Preview). Segmente liegen in Direct-Buffern außerhalb des Heaps; `close()` gibt alle Segmente gemeinsam frei, danach wirft jeder Zugriff `IllegalStateException`. Ein späteres FFM-Backend ersetzt die Direct-Buffer durch `MemorySegment`s einer echten `Arena`; die prozessweite Bilanz `liveBytesGlobal()` erlaubt Leck-Prüfungen in Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HidNativeArena()` | Erzeugt eine offene Arena. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long liveBytesGlobal()` | Prozessweit noch nicht freigegebene Bytes aller Arenen. | – | Bytes | – |
| `HidNativeArena.Segment allocate(int byteSize)` | Alloziert ein genulltes Segment. | `byteSize`: Größe in Bytes (`> 0`) | Segment | `IllegalStateException`: wenn die Arena geschlossen ist |
| `boolean isAlive()` | Ob die Arena noch offen ist. | – | `true`, wenn offen | – |
| `long allocatedBytes()` | Aktuell belegte Bytes dieser Arena (0 nach `close()`). | – | Bytes | – |
| `int segmentCount()` | Anzahl lebender Segmente. | – | Anzahl | – |
| `void close()` | Gibt alle Segmente frei (idempotent). | – | – | – |

## `HidNativeArena.Segment`

```text
static final class HidNativeArena.Segment
```

Natives Speichersegment einer `HidNativeArena`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int byteSize()` | Größe in Bytes. | – | Bytes | – |
| `boolean isAlive()` | Ob das Segment noch gültig ist. | – | `true`, solange die Arena offen ist | – |
| `void copyFrom(byte[] src, int offset, int length)` | Kopiert `length` Bytes aus `src` an den Segmentanfang. | `src`: Quelle<br>`offset`: Quell-Offset<br>`length`: Länge (`<= byteSize()`) | – | – |
| `void copyTo(byte[] dst, int offset, int length)` | Kopiert `length` Bytes vom Segmentanfang nach `dst`. | `dst`: Ziel<br>`offset`: Ziel-Offset<br>`length`: Länge (`<= byteSize()`) | – | – |
| `HidNativeArena owner()` | Besitzende Arena. | – | Arena | – |

## `HidReportDescriptor`

```text
final record HidReportDescriptor
```

Geparster HID-Report-Deskriptor (`#2424`) nach USB HID 1.11 §6.2.2 in reinem Java: Short-Items (Main, Global inkl. Push/Pop, Local), Long-Items werden übersprungen. Liefert je Report-Typ und Report-ID die Felder mit Bit-Offset, Bitbreite, Anzahl, Usages und logischem Wertebereich sowie die Report-Längen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fields` | `List<HidReportDescriptor.Field>` | alle Felder in Deskriptor-Reihenfolge |
| `usesReportIds` | `boolean` | ob der Deskriptor Report-IDs nutzt (dann ist Byte 0 eines Reports die ID) |
| `topLevelUsagePage` | `int` | Usage-Page der ersten Application-Collection |
| `topLevelUsage` | `int` | Usage der ersten Application-Collection |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HidReportDescriptor(List<HidReportDescriptor.Field> fields, boolean usesReportIds, int topLevelUsagePage, int topLevelUsage)` | Kopiert die Felder unveränderlich. | `fields`: Felder<br>`usesReportIds`: Report-IDs genutzt<br>`topLevelUsagePage`: Usage-Page<br>`topLevelUsage`: Usage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HidReportDescriptor parse(byte[] descriptor)` | Parst einen Report-Deskriptor. | `descriptor`: Roh-Bytes | geparster Deskriptor | `IllegalArgumentException`: bei abgeschnittenen Items, Pop ohne Push oder unbalancierten Collections |
| `List<HidReportDescriptor.Field> fields(HidReportDescriptor.ReportType type, int reportId)` | Felder eines Reports. | `type`: Report-Typ<br>`reportId`: Report-ID | Felder in Deskriptor-Reihenfolge | – |
| `int reportLength(HidReportDescriptor.ReportType type, int reportId)` | Länge eines Reports in Bytes inkl. Report-ID-Byte (falls genutzt). | `type`: Report-Typ<br>`reportId`: Report-ID | Bytes (`0`, wenn es den Report nicht gibt) | – |
| `int maxReportLength()` | Größte Report-Länge über alle Typen und IDs. | – | Bytes | – |
| `HidReportDescriptor.Field findField(HidReportDescriptor.ReportType type, int usagePage, int usage)` | Sucht das erste Feld mit der Usage. | `type`: Report-Typ<br>`usagePage`: Usage-Page<br>`usage`: Usage | Feld oder `null` | – |
| `long read(byte[] report, HidReportDescriptor.ReportType type, int usagePage, int usage)` | Liest den Wert einer Usage aus einem Report. | `report`: Report-Bytes<br>`type`: Report-Typ<br>`usagePage`: Usage-Page<br>`usage`: Usage | Wert | `IllegalArgumentException`: wenn die Usage nicht im Report liegt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<HidReportDescriptor.Field> fields()` | – | – | – | – |
| `boolean usesReportIds()` | – | – | – | – |
| `int topLevelUsagePage()` | – | – | – | – |
| `int topLevelUsage()` | – | – | – | – |

## `HidReportDescriptor.Field`

```text
static final record HidReportDescriptor.Field
```

Ein Main-Item-Feld.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `HidReportDescriptor.ReportType` | Report-Typ |
| `reportId` | `int` | Report-ID (0 ohne IDs) |
| `usagePage` | `int` | Usage-Page |
| `usages` | `List<Integer>` | Usages je Element (leer bei Konstant-/Padding-Feldern) |
| `bitOffset` | `int` | Bit-Offset hinter dem Report-ID-Byte |
| `bitSize` | `int` | Bits je Element |
| `count` | `int` | Anzahl Elemente |
| `logicalMin` | `int` | logisches Minimum |
| `logicalMax` | `int` | logisches Maximum |
| `flags` | `int` | Main-Item-Flags (Bit 0 = Konstant, Bit 1 = Variable, Bit 2 = Relativ) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Field(HidReportDescriptor.ReportType type, int reportId, int usagePage, List<Integer> usages, int bitOffset, int bitSize, int count, int logicalMin, int logicalMax, int flags)` | Kopiert die Usages unveränderlich. | `type`: Report-Typ<br>`reportId`: Report-ID<br>`usagePage`: Usage-Page<br>`usages`: Usages<br>`bitOffset`: Bit-Offset<br>`bitSize`: Bits je Element<br>`count`: Anzahl<br>`logicalMin`: logisches Minimum<br>`logicalMax`: logisches Maximum<br>`flags`: Flags | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isConstant()` | Ob es ein Konstant-/Padding-Feld ist. | – | `true` bei Konstante | – |
| `int usage(int index)` | Usage des Elements `index` (letzte Usage wird wiederholt, wie in der HID-Spezifikation). | `index`: Elementindex | Usage oder `-1` | – |
| `long value(byte[] report, int index, boolean usesReportIds)` | Liest Element `index` aus einem Report (inkl. Report-ID-Byte, falls genutzt). Vorzeichenbehaftet, wenn `logicalMin()` negativ ist. | `report`: Report-Bytes<br>`index`: Elementindex<br>`usesReportIds`: ob Byte 0 die Report-ID ist | Wert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HidReportDescriptor.ReportType type()` | – | – | – | – |
| `int reportId()` | – | – | – | – |
| `int usagePage()` | – | – | – | – |
| `List<Integer> usages()` | – | – | – | – |
| `int bitOffset()` | – | – | – | – |
| `int bitSize()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `int logicalMin()` | – | – | – | – |
| `int logicalMax()` | – | – | – | – |
| `int flags()` | – | – | – | – |

## `HidReportDescriptor.ReportType`

```text
static final enum HidReportDescriptor.ReportType
```

Report-Typ eines Felds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Input-Report (Gerät → Host). |
| `OUTPUT` | Output-Report (Host → Gerät). |
| `FEATURE` | Feature-Report (bidirektional). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HidReportDescriptor.ReportType[] values()` | – | – | – | – |
| `static HidReportDescriptor.ReportType valueOf(String name)` | – | `name` | – | – |

## `HidTransportService`

```text
interface HidTransportService extends AutoCloseable
```

Plattformübergreifende HID-Transport-SPI (`#2424`) für Input-, Output- und Feature-Reports. Die vorgesehene native Implementierung bindet `hidapi` über die Foreign Function &amp; Memory API (`java.lang.foreign`) ohne JNI an. Da FFM in Java 21 noch Preview ist (und das Projekt ohne `--enable-preview` baut), liefert die Engine derzeit die headless Referenz `SimulatedHidTransportService`; nativer Report-Speicher wird über `HidNativeArena` mit Arena-Semantik verwaltet, so dass ein FFM-Backend dieselbe SPI ohne API-Änderung erfüllen kann.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | Name des Backends (z. B. `simulated`, `hidapi-ffm`). | – | Name | – |
| `List<HidDeviceInfo> enumerate()` | Enumeriert angeschlossene Geräte. | – | Geräte in stabiler Reihenfolge | – |
| `Optional<HidDeviceInfo> find(int vendorId, int productId)` | Sucht das erste Gerät mit passender Vendor-/Product-ID. | `vendorId`: Vendor-ID<br>`productId`: Product-ID | Gerät oder leer | – |
| `HidDevice open(String path)` | Öffnet ein Gerät. | `path`: Gerätepfad aus `enumerate()` | offenes Handle | `IllegalArgumentException`: wenn der Pfad unbekannt ist |
| `int openHandleCount()` | Anzahl offener Handles. | – | Anzahl | – |
| `long liveNativeBytes()` | Noch nicht freigegebener nativer Speicher aller Handles dieses Service. | – | Bytes | – |
| `void close()` | Schließt alle offenen Handles. | – | – | – |

## `HostOs`

```text
final enum HostOs
```

Betriebssystemfamilie des Hosts für die Desktop-Integrationen (`#5456` bis `#5460`). Erkannt wird über `os.name`; alle übrigen Systeme ergeben `OTHER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS (Darwin). |
| `WINDOWS` | Windows. |
| `LINUX` | Linux und andere freedesktop-kompatible Systeme. |
| `OTHER` | Alle übrigen Systeme. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HostOs[] values()` | – | – | – | – |
| `static HostOs valueOf(String name)` | – | `name` | – | – |
| `static HostOs current()` | Liefert das Betriebssystem der laufenden JVM. | – | erkannte Familie | – |
| `static HostOs of(String osName)` | Ordnet einen `os.name`-Wert einer Familie zu. | `osName`: Wert von `os.name`, `null` gilt als unbekannt | erkannte Familie oder `OTHER` | – |

## `HttpRangeFetcher`

```text
final class HttpRangeFetcher implements RangeFetcher
```

`RangeFetcher` über `HttpURLConnection` (`java.base`) mit `Range`-Header (`#5439`). Antwortet der Server mit `200` statt `206`, wird abgebrochen, statt das ganze Archiv zu laden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HttpRangeFetcher(Duration timeout)` | Erzeugt den Fetcher. | `timeout`: Verbindungs- und Lese-Timeout | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RangeFetcher.Part fetch(URI uri, long offset, long length)` | – | `uri`<br>`offset`<br>`length` | – | `IOException` |

## `IframeSandboxMode`

```text
final record IframeSandboxMode
```

Kompatibilitätsmodus für eingeschränkte Iframe-Sandboxen (`#5557`). Ohne `allow-same-origin` wirft der Zugriff auf IndexedDB einen `SecurityError`. Dann halten Spielstände nur im Arbeitsspeicher, und der Spieler erhält einen Hinweis. Ist Vollbild gesperrt, soll der Aufrufer die Zeichenfläche auf die Fenstergröße des Iframes ziehen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `storage` | `IndexedDbBackend` | Speicher für Spielstände |
| `persistent` | `boolean` | `true`, wenn Spielstände das Neuladen überstehen |
| `fillWindowInsteadOfFullscreen` | `boolean` | `true`, wenn die Browser-Vollbildfunktion gesperrt ist |
| `notices` | `List<String>` | Hinweise für den Spieler |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STORAGE_NOTICE` | `String` | `"Spielstände gehen beim Schließen dieser Seite verloren (eingeschränkte Einbettung)."` | Hinweis bei flüchtigen Spielständen. |
| `FULLSCREEN_NOTICE` | `String` | `"Vollbild ist hier gesperrt; das Spiel füllt stattdessen das Fenster."` | Hinweis bei gesperrtem Vollbild. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IframeSandboxMode(IndexedDbBackend storage, boolean persistent, boolean fillWindowInsteadOfFullscreen, List<String> notices)` | Kopiert die Hinweise. | `storage`<br>`persistent`<br>`fillWindowInsteadOfFullscreen`<br>`notices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IframeSandboxMode open(Callable<IndexedDbBackend> persistentStorage, boolean fullscreenAllowed)` | Prüft die Umgebung und wählt die Ausweichlösungen. | `persistentStorage`: öffnet den dauerhaften Speicher; scheitert in der Sandbox mit einer Ausnahme<br>`fullscreenAllowed`: `document.fullscreenEnabled` | gewählter Modus | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `IndexedDbBackend storage()` | – | – | – | – |
| `boolean persistent()` | – | – | – | – |
| `boolean fillWindowInsteadOfFullscreen()` | – | – | – | – |
| `List<String> notices()` | – | – | – | – |

## `ImmersiveCutoutLayout`

```text
final class ImmersiveCutoutLayout
```

Android-Immersive-Mode und Display-Cutout-Layout (`#5472`). Im Immersive-Modus werden Statusleiste und Navigationsleiste ausgeblendet; das Rendering nutzt den gesamten Bildschirm (`renderArea()`). Textinhalte liegen in `safeArea()`: dem Bildschirm minus der Cutout-Ränder (aus `WindowInsets.getDisplayCutout()`) und, solange sichtbar, der Systemleisten. Eine Wischgeste blendet die Leisten vorübergehend ein (`onSystemBarsVisibilityChanged(boolean, Insets)`); der Controller verlangt danach über den `BarsHider` das erneute Ausblenden. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImmersiveCutoutLayout(int width, int height, ImmersiveCutoutLayout.BarsHider hider)` | Erzeugt das Layout und fordert den Immersive-Modus an. | `width`: Bildschirmbreite in Pixeln<br>`height`: Bildschirmhöhe in Pixeln<br>`hider`: Ausblender für die Systemleisten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onCutoutInsets(ImmersiveCutoutLayout.Insets cutoutInsets)` | Setzt die Cutout-Ränder aus den `WindowInsets`. | `cutoutInsets`: sichere Ränder des Display-Cutouts | – | – |
| `void onSystemBarsVisibilityChanged(boolean visible, ImmersiveCutoutLayout.Insets bars)` | Meldet sichtbare Systemleisten (nach Wischgeste) bzw. deren Verschwinden. | `visible`: `true`, wenn die Leisten (wieder) eingeblendet sind<br>`bars`: Höhe/Breite der sichtbaren Leisten | – | – |
| `ImmersiveCutoutLayout.Rect renderArea()` | Fläche, in die gerendert wird: der gesamte Bildschirm. | – | Vollbild-Rechteck | – |
| `ImmersiveCutoutLayout.Rect safeArea()` | Sichere Fläche für Text und Bedienelemente. | – | Rechteck ohne Cutout und sichtbare Leisten | – |
| `static boolean clearOfCutouts(ImmersiveCutoutLayout.Rect text, List<ImmersiveCutoutLayout.Rect> cutouts)` | Prüft, ob ein Textblock mit keinem Cutout-Bereich überlappt. | `text`: Textrechteck<br>`cutouts`: Cutout-Rechtecke (`DisplayCutout.getBoundingRects()`) | `true`, wenn keine Überlappung | – |

## `ImmersiveCutoutLayout.BarsHider`

```text
static interface ImmersiveCutoutLayout.BarsHider
```

Blendet die Systemleisten aus (`WindowInsetsController.hide`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void hideSystemBars()` | Fordert das Ausblenden der Systemleisten an. | – | – | – |

## `ImmersiveCutoutLayout.Insets`

```text
static final record ImmersiveCutoutLayout.Insets
```

Ränder in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `int` | links |
| `top` | `int` | oben |
| `right` | `int` | rechts |
| `bottom` | `int` | unten |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `ImmersiveCutoutLayout.Insets` | – | Keine Ränder. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Insets(int left, int top, int right, int bottom)` | – | `left`<br>`top`<br>`right`<br>`bottom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ImmersiveCutoutLayout.Insets max(ImmersiveCutoutLayout.Insets o)` | Komponentenweises Maximum. | `o`: anderer Rand | Maximum | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int left()` | – | – | – | – |
| `int top()` | – | – | – | – |
| `int right()` | – | – | – | – |
| `int bottom()` | – | – | – | – |

## `ImmersiveCutoutLayout.Rect`

```text
static final record ImmersiveCutoutLayout.Rect
```

Rechteck in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rect(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean intersects(ImmersiveCutoutLayout.Rect o)` | Prüft Überlappung. | `o`: anderes Rechteck | `true` bei positiver Schnittfläche | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `IndexedDbBackend`

```text
interface IndexedDbBackend
```

Minimale transaktionale Key-Value-Schnittstelle nach dem Vorbild von IndexedDB (`#5438`). Im Browser über die IndexedDB-API implementiert (Object-Stores, `readwrite`-Transaktionen), in Tests über `InMemoryIndexedDbBackend`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `IndexedDbBackend.Transaction begin()` | Beginnt eine Transaktion. | – | Transaktion | `IOException`: bei Backend-Fehlern |
| `IndexedDbBackend.StorageEstimate estimate()` | Fragt Nutzung und Quota ab. | – | Schätzung | `IOException`: bei Backend-Fehlern |

## `IndexedDbBackend.StorageEstimate`

```text
static final record IndexedDbBackend.StorageEstimate
```

Geschätzte Speichernutzung (`navigator.storage.estimate()`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `usage` | `long` | belegte Bytes |
| `quota` | `long` | verfügbare Bytes insgesamt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StorageEstimate(long usage, long quota)` | – | `usage`<br>`quota` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long usage()` | – | – | – | – |
| `long quota()` | – | – | – | – |

## `IndexedDbBackend.Transaction`

```text
static interface IndexedDbBackend.Transaction extends AutoCloseable
```

Eine Lese-/Schreibtransaktion; ohne `commit()` wird beim Schließen verworfen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] get(String store, String key)` | Liest einen Wert. | `store`: Object-Store<br>`key`: Schlüssel | Wert oder `null` | `IOException`: bei Backend-Fehlern |
| `void put(String store, String key, byte[] value)` | Schreibt einen Wert (wirksam erst mit `commit()`). | `store`: Object-Store<br>`key`: Schlüssel<br>`value`: Wert | – | `IOException`: bei Backend-Fehlern |
| `void delete(String store, String key)` | Löscht einen Wert (wirksam erst mit `commit()`). | `store`: Object-Store<br>`key`: Schlüssel | – | `IOException`: bei Backend-Fehlern |
| `List<String> keys(String store)` | Alle Schlüssel eines Stores. | `store`: Object-Store | Schlüssel | `IOException`: bei Backend-Fehlern |
| `void commit()` | Übernimmt alle Änderungen atomar. | – | – | `IOException`: bei sonstigen Fehlern<br>`QuotaExceededException`: wenn der Speicher nicht reicht (nichts wird übernommen) |
| `void close()` | – | – | – | `IOException` |

## `IndexedDbSaveStore`

```text
final class IndexedDbSaveStore
```

IndexedDB-Spielstandspeicher: persistiert Spielstände und Einstellungen im Browser transaktional und erkennt Quota-Überschreitungen frühzeitig (`#5438`). Spielstände liegen im Object-Store `{@value #SAVES}`, Einstellungen im Store `{@value #SETTINGS}`. Jeder Schreibvorgang ist eine einzelne Transaktion (alles oder nichts). Vor dem Öffnen der Transaktion wird die Speicherschätzung des Backends mit der Größe der neuen Daten verglichen: Würde die Quota überschritten, wird nichts geschrieben und eine Spielmeldung abgesetzt (`Result#QUOTA_EXCEEDED`); ab `{@value #LOW_SPACE_PERCENT}` % Belegung meldet `Result#SAVED_LOW_SPACE` eine Warnung. Meldet das Backend erst beim Commit einen `QuotaExceededException`, wird derselbe Pfad genommen. Nicht thread-sicher je Instanz; der Inhalt liegt im Backend und übersteht ein Neuladen der Seite.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVES` | `String` | `"saves"` | Object-Store der Spielstände. |
| `SETTINGS` | `String` | `"settings"` | Object-Store der Einstellungen. |
| `LOW_SPACE_PERCENT` | `int` | `90` | Belegung in Prozent, ab der gewarnt wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IndexedDbSaveStore(IndexedDbBackend backend, Consumer<String> gameMessages)` | Erzeugt den Speicher. | `backend`: IndexedDB-Backend<br>`gameMessages`: Senke für Spielmeldungen an den Spieler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `IndexedDbSaveStore.Result save(String slotId, byte[] data)` | Speichert einen Spielstand. | `slotId`: Slot-Kennung<br>`data`: serialisierter Spielstand | Ausgang | `IOException`: bei Backend-Fehlern außer Quota |
| `IndexedDbSaveStore.Result saveAll(Map<String, byte[]> slots)` | Speichert mehrere Spielstände in einer einzigen Transaktion. | `slots`: Slot-Kennung auf Daten | Ausgang | `IOException`: bei Backend-Fehlern außer Quota |
| `Optional<byte[]> load(String slotId)` | Lädt einen Spielstand. | `slotId`: Slot-Kennung | Daten oder leer | `IOException`: bei Backend-Fehlern |
| `List<String> slotIds()` | Alle vorhandenen Slot-Kennungen. | – | sortierte Kennungen | `IOException`: bei Backend-Fehlern |
| `void delete(String slotId)` | Löscht einen Spielstand. | `slotId`: Slot-Kennung | – | `IOException`: bei Backend-Fehlern |
| `IndexedDbSaveStore.Result saveSettings(byte[] settings)` | Speichert die Einstellungen. | `settings`: serialisierte Einstellungen | Ausgang | `IOException`: bei Backend-Fehlern außer Quota |
| `Optional<byte[]> loadSettings()` | Lädt die Einstellungen. | – | Daten oder leer | `IOException`: bei Backend-Fehlern |

## `IndexedDbSaveStore.Result`

```text
static final enum IndexedDbSaveStore.Result
```

Ausgang eines Schreibvorgangs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVED` | Gespeichert. |
| `SAVED_LOW_SPACE` | Gespeichert, aber der Speicher wird knapp (Warnung wurde gemeldet). |
| `QUOTA_EXCEEDED` | Nichts gespeichert, weil die Quota überschritten würde (Meldung wurde abgesetzt). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IndexedDbSaveStore.Result[] values()` | – | – | – | – |
| `static IndexedDbSaveStore.Result valueOf(String name)` | – | `name` | – | – |

## `InMemoryIndexedDbBackend`

```text
final class InMemoryIndexedDbBackend implements IndexedDbBackend
```

Referenz-`IndexedDbBackend` im Speicher mit atomaren Transaktionen und fester Quota (`#5438`). Der Inhalt überlebt das Verwerfen eines `IndexedDbSaveStore` (Simulation eines Seiten-Neuladens), solange die Backend-Instanz lebt. Thread-sicher über einen internen Monitor.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryIndexedDbBackend(long quota)` | Erzeugt ein leeres Backend. | `quota`: Quota in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `IndexedDbBackend.Transaction begin()` | – | – | – | – |
| `IndexedDbBackend.StorageEstimate estimate()` | – | – | – | – |

## `InMemoryPlatformClipboard`

```text
final class InMemoryPlatformClipboard implements PlatformClipboard
```

Headless Referenz-Zwischenablage (`#5422`). Eine native Anbindung (GLFW `glfwSetClipboardString`, `navigator.clipboard`, `UIPasteboard`, `ClipboardManager`) implementiert `PlatformClipboard` direkt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryPlatformClipboard()` | Erzeugt eine leere Zwischenablage. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<String> getText()` | – | – | – | – |
| `void setText(String value)` | – | `value` | – | – |

## `IosPlatformServices`

```text
final class IosPlatformServices extends AbstractPlatformServices
```

iOS-Backend der `PlatformServices` (`#5422`). `res://` aus dem App-Bundle, `user://` unter `Library/Application Support`, `cache://` unter `Library/Caches` des App-Containers; GLES 3 (ANGLE auf Metal), kein Cursor, Takt durch `CADisplayLink`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IosPlatformServices(VfsSource resources, VfsPlatformPaths paths)` | Erzeugt das Backend. | `resources`: Ressourcenquelle für `res://`<br>`paths`: Sandbox-Orte für `user://` und `cache://` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IosPlatformServices forSandbox(Path root)` | Backend in einer Sandbox: `res/` als Ressourcen, `Library/Application Support` und `Library/Caches` unterhalb von `root`. | `root`: Sandbox-Wurzel | Backend | – |
| `PlatformKind kind()` | – | – | – | – |
| `FrameDriver newFrameDriver()` | – | – | – | – |

## `ItchChannel`

```text
final record ItchChannel
```

itch.io-Channel eines Build-Ziels (`#2838`): `win-x64`, `win-arm64`, `osx-universal`, `linux-x64`, `linux-arm64`. Die Namen enthalten OS- und Architektur-Token, an denen itch.io beim Push die Plattform des Channels automatisch erkennt (Auto-Tagging). Das Ziel stammt aus dem `<os>-<arch>`-Triple von `-Ptarget` (Gradle-Task `buildTarget`) bzw. aus `os.name`/`os.arch`, wie es `build.gradle` für die Natives ermittelt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Channel-Name |
| `platform` | `String` | `windows`, `osx` oder `linux` (Wert des `platform`-Felds im Manifest `.itch.toml`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItchChannel(String name, String platform)` | – | `name`<br>`platform` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ItchChannel fromTriple(String triple)` | Leitet den Channel aus einem Triple ab. | `triple`: `<os>-<arch>`, z. B. `windows-x86_64`, `macos-arm64`, `linux-x64` | Channel | `IllegalArgumentException`: bei unbekanntem Triple oder nicht von itch.io-Desktop-Channels abgedeckten Zielen (Web, Android, iOS) |
| `static ItchChannel of(String os, String arch)` | Leitet den Channel aus Betriebssystem- und Architekturnamen ab (Werte von `os.name`/`os.arch` oder Triple-Bestandteile). | `os`: Betriebssystemname<br>`arch`: Architekturname | Channel | `IllegalArgumentException`: bei nicht unterstützter Kombination |
| `static ItchChannel host()` | Ermittelt den Channel des laufenden Systems. | – | Channel des Hosts | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String platform()` | – | – | – | – |

## `ItchManifest`

```text
final class ItchManifest
```

Erzeugt und validiert `.itch.toml`-Manifeste für den itch.io-Launcher (`#2838`). Unterstützt wird die für `[[actions]]` nötige TOML-Teilmenge (Tabellen-Arrays, Strings, Booleans, String-Arrays, Kommentare). Validierung vor dem Upload: mindestens eine Action, je Action `name` und relativer `path` (ohne `..`, nicht absolut, existiert im Build-Ordner, falls angegeben), eindeutige Namen, bekannte `platform`-Werte, `sandbox` als Boolean, `args` als String-Array.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `".itch.toml"` | Dateiname des Manifests. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generate(ItchChannel channel, String launchPath)` | Erzeugt ein Manifest mit der Action `play`. | `channel`: Ziel-Channel<br>`launchPath`: relativer Pfad der Startdatei im Build-Ordner (`.exe`, `.app`, ausführbare Datei) | TOML-Text | `IllegalArgumentException`: wenn der Pfad absolut ist, `..` enthält oder Anführungszeichen nutzt |
| `static List<String> validate(String toml, Path buildDir)` | Validiert ein Manifest. | `toml`: Manifest-Text<br>`buildDir`: Build-Ordner zur Existenzprüfung der Pfade oder `null` | Liste der Fehler (leer = gültig) | – |

## `ItchPushAdapter`

```text
final class ItchPushAdapter
```

itch.io-Push-Adapter für `butler` (`#2838`): ermittelt den Ziel-Channel (`ItchChannel`), erzeugt das `.itch.toml`-Manifest (`ItchManifest`), validiert es und prüft den Build-Ordner mit `butler validate`, bevor `butler push` läuft. CLI-Argumente (`run`): `--dir <Build-Ordner> --launch <relativer Startpfad> --user <itch-Nutzer> --game <Spiel> [--target <os>-<arch>] [--version <Version>] [--dry-run]`. Mit `--dry-run` entsteht das Manifest, `butler validate` wird ausgeführt und der geplante `butler push`-Aufruf nur ausgegeben. Exit-Codes: `0` Erfolg, `1` ungültige Argumente oder Manifest, `2` `butler validate` fehlgeschlagen, `3` `butler` nicht startbar, sonst der Exit-Code von `butler push`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItchPushAdapter(ItchPushAdapter.ButlerClient butler)` | Erzeugt den Adapter. | `butler`: `butler`-Client | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ItchPushAdapter.ButlerClient processClient(String executable)` | Erzeugt einen Client, der die ausführbare Datei `butler` als Prozess startet. | `executable`: Programmname oder Pfad (z. B. `butler`) | Client | – |
| `int run(String[] args, PrintStream out)` | Führt die CLI aus. | `args`: Kommandozeilenargumente<br>`out`: Ausgabe | Exit-Code | – |

## `ItchPushAdapter.ButlerClient`

```text
static interface ItchPushAdapter.ButlerClient
```

Führt `butler` aus (austauschbar für Tests).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ItchPushAdapter.ButlerResult run(List<String> arguments)` | Führt `butler` mit Argumenten aus. | `arguments`: Argumente ohne den Programmnamen | Exit-Code und Ausgabe | `IOException`: wenn `butler` nicht gestartet werden kann |

## `ItchPushAdapter.ButlerResult`

```text
static final record ItchPushAdapter.ButlerResult
```

Ergebnis eines `butler`-Aufrufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exit-Code |
| `output` | `String` | Ausgabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ButlerResult(int exitCode, String output)` | – | `exitCode`<br>`output` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String output()` | – | – | – | – |

## `KioskMode`

```text
final class KioskMode
```

Leerlauf-Überwachung des Kiosk- und Messemodus (`#5596`). Meldet, sobald die konfigurierte Zeit ohne Eingabe verstrichen ist; der Aufrufer setzt daraufhin das Spiel auf den Titelbildschirm zurück. Nach jedem Zurücksetzen beginnt die Frist neu. Die Uhr ist injizierbar, damit die Logik ohne echte Wartezeit prüfbar ist. Nicht thread-sicher; Eingaben und `poll()` kommen vom Haupt-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_IDLE_TIMEOUT` | `Duration` | – | Standardfrist ohne Eingabe: zwei Minuten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KioskMode(MonotonicClock clock, Duration idleTimeout, Runnable onIdleReset)` | Erzeugt die Überwachung. Der Zähler startet mit dem Zeitpunkt der Erzeugung. | `clock`: monotone Uhr<br>`idleTimeout`: Frist ohne Eingabe; muss positiv sein<br>`onIdleReset`: Aufruf bei Ablauf der Frist (z. B. Rückkehr zum Titel) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onInput()` | Registriert eine Benutzereingabe und setzt die Frist zurück. | – | – | – |
| `boolean poll()` | Prüft die Frist. Ist sie abgelaufen, wird `onIdleReset` genau einmal aufgerufen und die Frist beginnt neu. | – | `true`, wenn das Zurücksetzen in diesem Aufruf ausgelöst wurde | – |

## `LanDiscoveryPacket`

```text
final record LanDiscoveryPacket
```

mDNS-Ankündigung eines Geräts im lokalen Netz (`#5619`). Kodiert eine DNS-Antwort mit PTR-Eintrag für `{@value #SERVICE_TYPE}` und SRV-Eintrag mit dem TCP-Port. Versand per Multicast übernimmt der Aufrufer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `deviceId` | `String` | stabile Geräte-ID (Buchstaben, Ziffern, Bindestrich; höchstens 40 Zeichen) |
| `port` | `int` | TCP-Port des Sync-Dienstes |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SERVICE_TYPE` | `String` | `"_kagayaki._tcp.local"` | DNS-SD-Dienstname. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanDiscoveryPacket(String deviceId, int port)` | Prüft die Felder. | `deviceId`: Geräte-ID<br>`port`: TCP-Port | `IllegalArgumentException`: bei ungültiger ID oder ungültigem Port |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode()` | Kodiert die Ankündigung als DNS-Antwort. | – | Paketbytes | – |
| `static LanDiscoveryPacket decode(byte[] packet)` | Dekodiert eine Ankündigung. Komprimierte Namen werden unterstützt. | `packet`: Paketbytes | Ankündigung | `IllegalArgumentException`: bei abgeschnittenen Paketen oder fehlendem SRV-Eintrag |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String deviceId()` | – | – | – | – |
| `int port()` | – | – | – | – |

## `LanSaveSync`

```text
final class LanSaveSync implements AutoCloseable
```

Spielstand-Abgleich zwischen Geräten im lokalen Netz (`#5619`). Ein Gerät kündigt sich per `LanDiscoveryPacket` an; der Peer lädt daraufhin über TCP den Spielstand, sofern er neuer ist. Die Prüfsumme (SHA-256) wird vor der Übernahme verifiziert. Die Ankündigung wird per UDP an einen gegebenen Port gesendet, nicht per Multicast; ein Abgleich zwischen zwei physischen Geräten ist damit nicht belegt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanSaveSync(String deviceId, long version, byte[] save)` | Startet Ankündigungs-Socket und Sync-Server auf dem Loopback-Interface. | `deviceId`: Geräte-ID nach den Regeln von `LanDiscoveryPacket`<br>`version`: Versionsnummer des lokalen Spielstands<br>`save`: Spielstand-Bytes | `IOException`: wenn die Sockets nicht geöffnet werden können |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int discoveryPort()` | Liefert den UDP-Port für Ankündigungen. | – | Port | – |
| `int syncPort()` | Liefert den TCP-Port des Sync-Servers. | – | Port | – |
| `long version()` | Liefert die Versionsnummer des lokalen Spielstands. | – | Version | – |
| `byte[] save()` | Liefert eine Kopie des lokalen Spielstands. | – | Spielstand-Bytes | – |
| `void announceTo(int peerDiscoveryPort)` | Kündigt dieses Gerät per UDP-Paket an einen Ankündigungs-Port an. | `peerDiscoveryPort`: Ankündigungs-Port des Peers | – | `IOException`: bei Sendefehlern |
| `LanDiscoveryPacket awaitAnnouncement()` | Wartet auf eine Ankündigung eines Peers. | – | dekodierte Ankündigung | `IOException`: bei Zeitüberschreitung oder Socket-Fehler |
| `boolean pullFrom(LanDiscoveryPacket peer)` | Lädt den Spielstand eines Peers, wenn dessen Version neuer ist. | `peer`: Ankündigung des Peers | `true`, wenn der Spielstand übernommen wurde | `IOException`: bei Verbindungs- oder Prüfsummenfehlern |
| `void close()` | – | – | – | `IOException` |

## `LightweightModePolicy`

```text
final class LightweightModePolicy
```

Entscheidet, ob der Leichtgewichtsmodus für schwache Hardware gilt (`#5595`): reduzierte Renderauflösung, nur ein Worker-Thread und abgeschaltete Effekte. Als schwach gilt ein Gerät mit höchstens zwei Kernen oder eine gemessene mittlere Bildzeit über dem 30-FPS-Budget. Die Entscheidung ist rein rechnerisch; die Messung der Bildrate auf einem gedrosselten Browserprofil ist eine eigene Prüfung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAME_BUDGET_MILLIS` | `double` | `33.333333333333336` | Bildzeit-Budget für 30 FPS in Millisekunden. |
| `LIGHTWEIGHT_RENDER_SCALE` | `double` | `0.75` | Renderauflösung im Leichtgewichtsmodus relativ zur Vollauflösung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightweightModePolicy.Settings decide(int availableCores, double averageFrameMillis)` | Wählt die Einstellungen für das Gerät. | `availableCores`: verfügbare Prozessorkerne, mindestens 1<br>`averageFrameMillis`: mittlere Bildzeit in Millisekunden; `NaN` wenn noch nicht gemessen | Einstellungen; im Leichtgewichtsmodus skaliert, mit einem Worker und ohne Effekte | `IllegalArgumentException`: bei weniger als einem Kern |

## `LightweightModePolicy.Settings`

```text
static final record LightweightModePolicy.Settings
```

Ergebnis der Entscheidung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `renderScale` | `double` | Skalierung der Renderauflösung (1.0 = voll) |
| `workerThreads` | `int` | Anzahl der Worker-Threads |
| `effectsEnabled` | `boolean` | `true`, wenn Partikel- und Nachbearbeitungseffekte laufen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(double renderScale, int workerThreads, boolean effectsEnabled)` | – | `renderScale`<br>`workerThreads`<br>`effectsEnabled` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double renderScale()` | – | – | – | – |
| `int workerThreads()` | – | – | – | – |
| `boolean effectsEnabled()` | – | – | – | – |

## `LowMemoryResponder`

```text
final class LowMemoryResponder
```

Reagiert auf Speicherdruck des Betriebssystems (`#5478`) mit gestaffelter Räumung der Textur-, Audio- und Skript-Caches. Die Stufen wirken kumulativ von der günstigsten Räumung bis zur vollständigen Leerung: • `Level#MODERATE`: Skript-Caches vollständig, Audio-Caches zur Hälfte. • `Level#LOW`: zusätzlich Textur-Caches zur Hälfte, Audio-Caches vollständig. • `Level#CRITICAL`: alle Caches vollständig. Ein fehlschlagender Cache bricht die übrigen Räumungen nicht ab; er wird im `Report` gezählt. Die OS-Anbindung ist hier als reine Übersetzung umgesetzt: `fromAndroidTrimLevel(int)` bildet die `onTrimMemory`-Stufen explizit ab, weil die Android-Konstanten nicht nach Schwere geordnet sind (`UI_HIDDEN` = 20 ist milder als `RUNNING_CRITICAL` = 15). `fromIosMemoryWarning()` gilt für `didReceiveMemoryWarning`, das keine Stufe liefert. Die WebView-Hüllen rufen beides im Web-Build auf; dort ist bisher nur der Audio-Cache registriert. Eine Senkung des gesamten Engine-Speichers um 40 % ist nicht belegt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LowMemoryResponder()` | Erzeugt einen Responder ohne registrierte Caches. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(LowMemoryResponder.ReclaimableCache cache)` | Registriert einen Cache. | `cache`: zu räumender Cache | – | – |
| `LowMemoryResponder.Report respond(LowMemoryResponder.Level level)` | Wendet die Stufe an: jeder Cache wird mit dem Anteil seiner Kategorie geräumt. | `level`: Speicherdruck-Stufe | Bilanz der Räumung | – |
| `static LowMemoryResponder.Level fromAndroidTrimLevel(int trimLevel)` | Übersetzt eine Android-`onTrimMemory`-Stufe in eine Stufe dieser Klasse. | `trimLevel`: Android-Konstante, z. B. `20` für `TRIM_MEMORY_UI_HIDDEN` | Stufe | `IllegalArgumentException`: bei unbekannter Konstante |
| `static LowMemoryResponder.Level fromIosMemoryWarning()` | Stufe für `didReceiveMemoryWarning`. iOS liefert keine Schwere; die Warnung gilt als mittlerer Druck. | – | `Level#LOW` | – |

## `LowMemoryResponder.Category`

```text
static final enum LowMemoryResponder.Category
```

Kategorie eines registrierten Caches.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Textur- und Bild-Caches. |
| `AUDIO` | Audio-Puffer-Caches. |
| `SCRIPT` | Skript- und Parser-Caches. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LowMemoryResponder.Category[] values()` | – | – | – | – |
| `static LowMemoryResponder.Category valueOf(String name)` | – | `name` | – | – |

## `LowMemoryResponder.Level`

```text
static final enum LowMemoryResponder.Level
```

Speicherdruck-Stufe, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MODERATE` | Leichter Druck: günstige Räumung. |
| `LOW` | Mittlerer Druck: auch Texturen werden halbiert. |
| `CRITICAL` | Kritischer Druck: alle registrierten Caches werden geleert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LowMemoryResponder.Level[] values()` | – | – | – | – |
| `static LowMemoryResponder.Level valueOf(String name)` | – | `name` | – | – |

## `LowMemoryResponder.ReclaimableCache`

```text
static interface LowMemoryResponder.ReclaimableCache
```

Ein Cache, der Speicher auf Anforderung freigeben kann.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LowMemoryResponder.Category category()` | Kategorie für die gestaffelte Räumung. | – | Kategorie | – |
| `long residentBytes()` | Aktuell belegter, freigebbarer Speicher. | – | Bytes | – |
| `long trim(double fraction)` | Gibt einen Anteil des belegten Speichers frei. | `fraction`: Anteil zwischen `0.0` (nichts) und `1.0` (alles) | tatsächlich freigegebene Bytes | – |

## `LowMemoryResponder.Report`

```text
static final record LowMemoryResponder.Report
```

Ergebnis einer Reaktion auf Speicherdruck.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `LowMemoryResponder.Level` | angewendete Stufe |
| `residentBefore` | `long` | freigebbarer Speicher aller Caches vor der Räumung |
| `residentAfter` | `long` | freigebbarer Speicher aller Caches nach der Räumung |
| `failedCaches` | `int` | Anzahl Caches, deren Räumung eine Ausnahme warf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(LowMemoryResponder.Level level, long residentBefore, long residentAfter, int failedCaches)` | – | `level`<br>`residentBefore`<br>`residentAfter`<br>`failedCaches` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LowMemoryResponder.Level level()` | – | – | – | – |
| `long residentBefore()` | – | – | – | – |
| `long residentAfter()` | – | – | – | – |
| `int failedCaches()` | – | – | – | – |

## `MacGameModeInfo`

```text
final class MacGameModeInfo
```

Info.plist-Eintrag, der einen macOS-App-Bundle als Spiel kennzeichnet (`#5536`). Der Schlüssel `LSApplicationCategoryType` mit dem Wert `public.app-category.games` ist die Kategorie, anhand derer macOS Spiele-Apps behandelt. `UniversalMacBundler` übernimmt den Eintrag in jedes erzeugte Bundle. Nicht belegt: Die Abnahme verlangt, dass sich Game Mode auf macOS 14+ im Vollbild sichtbar aktiviert. Diese Klasse erzeugt und prüft nur den Plist-Eintrag. Ob macOS daraufhin Game Mode aktiviert, ist auf einem Mac mit macOS 14+ zu messen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CATEGORY_KEY` | `String` | `"LSApplicationCategoryType"` | Plist-Schlüssel der App-Kategorie. |
| `GAMES_CATEGORY` | `String` | `"public.app-category.games"` | Kategoriewert für Spiele. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String plistEntry()` | Liefert den Plist-Eintrag als XML-Fragment für das `<dict>` eines Bundles. | – | `<key>…</key><string>…</string>` als eine Zeile ohne Zeilenumbruch | – |
| `static boolean isGameApp(String infoPlistXml)` | Prüft, ob ein Info.plist-Text den Spielkategorie-Eintrag enthält. | `infoPlistXml`: Inhalt einer `Info.plist`; `null` gilt als leer | `true`, wenn Schlüssel und Spielkategorie als Paar vorkommen | – |

## `MacMenuBar`

```text
final class MacMenuBar
```

Einträge des macOS-Anwendungsmenüs und ihre Tastenkürzel (`#5455`): Über, Einstellungen (Cmd+Komma) und Beenden (Cmd+Q). GLFW legt unter macOS bereits ein Anwendungsmenü an, dessen Eintrag „Beenden“ ein Schließen-Ereignis für alle Fenster auslöst. Dieses Ereignis behandelt `QuitCoordinator` als geordnetes Beenden. Die Klasse bündelt die Aktionen der Einträge und verteilt Tastenereignisse auf sie; das Anlegen zusätzlicher nativer Menüeinträge (Objective-C-Laufzeit) ist nicht Teil dieser Klasse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacMenuBar(Runnable about, Runnable preferences, Runnable quit)` | Erzeugt das Menü. | `about`: Aktion „Über“<br>`preferences`: Aktion „Einstellungen“<br>`quit`: Aktion „Beenden“, üblicherweise `QuitCoordinator#requestQuit()` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<MacMenuBar.Item> items()` | Liefert die Einträge in Menüreihenfolge. | – | Über, Einstellungen, Beenden | – |
| `void activate(MacMenuBar.Item item)` | Führt die Aktion eines Eintrags aus. | `item`: Eintrag | – | – |
| `boolean handleKey(int key, int mods)` | Verarbeitet einen Tastendruck und löst bei Cmd+Komma bzw. Cmd+Q die Aktion aus. | `key`: GLFW-Taste<br>`mods`: GLFW-Modifikatoren | `true`, wenn das Kürzel einen Eintrag ausgelöst hat | – |

## `MacMenuBar.Item`

```text
static final enum MacMenuBar.Item
```

Menüeintrag des Anwendungsmenüs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ABOUT` | „Über …“. |
| `PREFERENCES` | „Einstellungen …“ mit Cmd+Komma. |
| `QUIT` | „Beenden“ mit Cmd+Q. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MacMenuBar.Item[] values()` | – | – | – | – |
| `static MacMenuBar.Item valueOf(String name)` | – | `name` | – | – |
| `String title()` | Liefert den Menütitel. | – | Titel | – |
| `int key()` | Liefert die GLFW-Taste des Kürzels mit Cmd. | – | Tastencode oder -1 ohne Kürzel | – |

## `MacNotchLayout`

```text
final class MacNotchLayout
```

Layout für macOS-Vollbild auf Geräten mit Kamera-Aussparung (`#5591`). Die Aussparung liegt oben mittig. Im Modus `Mode#BELOW_NOTCH` beginnt die Inhaltsfläche unter der Aussparung; im Modus `Mode#AROUND_NOTCH` nutzt sie die breitere Seite neben der Aussparung über die volle Höhe. In beiden Fällen überlappt die Inhaltsfläche die Aussparung nicht. Nicht belegt: die Aussparungsmaße kommen vom Aufrufer (macOS `safeAreaInsets` fehlt); ein echtes Notch-Modell steht hier nicht zur Verfügung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacNotchLayout(int width, int height, ImmersiveCutoutLayout.Rect notch)` | Erstellt das Layout für einen Bildschirm. | `width`: Bildschirmbreite in Punkten<br>`height`: Bildschirmhöhe in Punkten<br>`notch`: Rechteck der Aussparung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ImmersiveCutoutLayout.Rect textArea(MacNotchLayout.Mode mode)` | Berechnet die Inhaltsfläche für den gewählten Modus. | `mode`: Anordnung um die Aussparung | Inhaltsrechteck innerhalb des Bildschirms, ohne Überlappung mit der Aussparung | – |

## `MacNotchLayout.Mode`

```text
static final enum MacNotchLayout.Mode
```

Anordnung der Inhaltsfläche um die Aussparung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BELOW_NOTCH` | Inhalt beginnt unterhalb der Aussparung. |
| `AROUND_NOTCH` | Inhalt nutzt die breitere Seite neben der Aussparung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MacNotchLayout.Mode[] values()` | – | – | – | – |
| `static MacNotchLayout.Mode valueOf(String name)` | – | `name` | – | – |

## `MacOsMainThreadRelauncher`

```text
final class MacOsMainThreadRelauncher
```

Selbstneustart der JVM auf macOS mit `-XstartOnFirstThread` (`#5429`). GLFW/Cocoa verlangt, dass die Hauptschleife auf dem ersten Thread des Prozesses läuft. Wird die Anwendung per Doppelklick auf das JAR gestartet, fehlt das Flag. `relaunchIfNeeded(String[])` erkennt das (macOS, Flag weder in den JVM-Argumenten noch über die JVM-Variable `JAVA_STARTED_ON_FIRST_THREAD_<pid>`), startet die JVM per `ProcessBuilder` mit dem Flag, allen ursprünglichen JVM-Argumenten, demselben Klassenpfad (`-jar` bzw. `-cp` + Hauptklasse) und den unveränderten Programmargumenten neu und liefert dessen Exit-Code. Ein Systemproperty `{@value #RELAUNCHED_PROPERTY}` im Kind verhindert Schleifen; headless Läufe (`--headless`, `--benchmark-suite`) und `{@value #SKIP_PROPERTY}``=true` starten nicht neu. Zustandslos, thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLAG` | `String` | `"-XstartOnFirstThread"` | JVM-Flag für den ersten Thread. |
| `RELAUNCHED_PROPERTY` | `String` | `"kagayaki.relaunched"` | Wird im neu gestarteten Kind gesetzt (Schleifenschutz). |
| `SKIP_PROPERTY` | `String` | `"kagayaki.noRelaunch"` | Wenn `true`, wird nie neu gestartet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OptionalInt relaunchIfNeeded(String[] args)` | Startet bei Bedarf neu. | `args`: Programmargumente von `main` | Exit-Code des neuen Prozesses oder leer, wenn kein Neustart nötig war | – |
| `static OptionalInt relaunchIfNeeded(MacOsMainThreadRelauncher.Context context, String[] args, MacOsMainThreadRelauncher.ProcessStarter starter)` | Startet bei Bedarf neu (Kontext und Starter injizierbar). | `context`: beschreibt den laufenden Prozess<br>`args`: Programmargumente<br>`starter`: startet den Kindprozess | Exit-Code des Kindes oder leer, wenn kein Neustart nötig war | `IllegalStateException`: wenn der Neustart scheitert |
| `static boolean needsRestart(MacOsMainThreadRelauncher.Context context, String[] args)` | Entscheidet, ob ein Neustart nötig ist. | `context`: Prozessbeschreibung<br>`args`: Programmargumente | `true` auf macOS ohne `{@value #FLAG}` (und nicht headless/übersprungen) | – |
| `static List<String> buildCommand(MacOsMainThreadRelauncher.Context context, String[] args)` | Baut die Kommandozeile des Neustarts: `java -XstartOnFirstThread <JVM-Argumente> -D… (-jar JAR \| -cp CP Hauptklasse) <Programmargumente>`. | `context`: Prozessbeschreibung<br>`args`: Programmargumente (unverändert übernommen) | Kommandozeile | – |

## `MacOsMainThreadRelauncher.Context`

```text
static final record MacOsMainThreadRelauncher.Context
```

Beschreibung des laufenden Prozesses (für Tests austauschbar).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `osName` | `String` | `os.name` |
| `jvmArguments` | `List<String>` | JVM-Eingabeargumente (ohne Klassenpfad und Programmargumente) |
| `environment` | `Map<String, String>` | Umgebungsvariablen |
| `pid` | `long` | Prozess-ID |
| `classPath` | `String` | `java.class.path` |
| `javaCommand` | `String` | `sun.java.command` (Hauptklasse bzw. JAR gefolgt von Argumenten) |
| `javaExecutable` | `String` | Pfad der `java`-Datei |
| `properties` | `Map<String, String>` | relevante Systemproperties |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Context(String osName, List<String> jvmArguments, Map<String, String> environment, long pid, String classPath, String javaCommand, String javaExecutable, Map<String, String> properties)` | Kopiert die Sammlungen. | `osName`: Betriebssystem<br>`jvmArguments`: JVM-Argumente<br>`environment`: Umgebung<br>`pid`: Prozess-ID<br>`classPath`: Klassenpfad<br>`javaCommand`: Startkommando<br>`javaExecutable`: Java-Datei<br>`properties`: Properties | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MacOsMainThreadRelauncher.Context current()` | Beschreibt den aktuellen Prozess. | – | Kontext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String osName()` | – | – | – | – |
| `List<String> jvmArguments()` | – | – | – | – |
| `Map<String, String> environment()` | – | – | – | – |
| `long pid()` | – | – | – | – |
| `String classPath()` | – | – | – | – |
| `String javaCommand()` | – | – | – | – |
| `String javaExecutable()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |

## `MacOsMainThreadRelauncher.ProcessStarter`

```text
static interface MacOsMainThreadRelauncher.ProcessStarter
```

Startet einen Prozess (für Tests austauschbar).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int run(List<String> command)` | Startet das Kommando, wartet auf sein Ende und liefert den Exit-Code. | `command`: Kommandozeile | Exit-Code | `IOException`: wenn der Prozess nicht startet<br>`InterruptedException`: wenn das Warten unterbrochen wird |

## `MoltenVkLoader`

```text
final class MoltenVkLoader implements AutoCloseable
```

Lädt `libMoltenVK.dylib` (Vulkan-auf-Metal) auf macOS und richtet Vulkan über die Portability-Enumeration ein (`#4630`). Ablauf von `load(Path, Consumer)`: Die Bibliothek wird per FFM geöffnet (`ForeignFunctions`, ohne Preview-Schalter), die Instanz mit `VK_KHR_portability_enumeration` und dem Flag `VK_INSTANCE_CREATE_ENUMERATE_PORTABILITY_BIT_KHR` erzeugt, damit Portability-Geräte sichtbar werden. Für das erste Gerät wird `VK_KHR_portability_subset` als zu aktivierende Geräte-Extension vorgemerkt (die Spezifikation verlangt das Aktivieren, sobald das Gerät sie anbietet) und über `VkPhysicalDevicePortabilitySubsetFeaturesKHR` abgefragt, welche Teilmengen-Merkmale fehlen (z. B. `triangleFans`, `events`). Die Liste der nicht unterstützten Merkmale geht als `PortabilityReport` an den Renderer-Empfänger. `smokeRender(int, int)` rendert (Clear) in ein Offscreen-Image und liest die Pixel zurück; das ist der Kern des `MoltenVkSmokeTest`. Alle Strukturen werden als native `ByteBuffer` mit LP64-Offsets (arm64/x86-64) gebaut. Nicht thread-sicher; `close()` zerstört die Instanz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIBRARY_NAME` | `String` | `"libMoltenVK.dylib"` | Dateiname der MoltenVK-Bibliothek. |
| `PORTABILITY_ENUMERATION` | `String` | `"VK_KHR_portability_enumeration"` | Instanz-Extension für die Portability-Enumeration. |
| `PORTABILITY_SUBSET` | `String` | `"VK_KHR_portability_subset"` | Geräte-Extension, die bei Portability-Geräten aktiviert werden muss. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<Path> findLibrary(List<Path> directories)` | Sucht `{@value #LIBRARY_NAME}` in den Verzeichnissen. | `directories`: Suchverzeichnisse | erste gefundene Datei | – |
| `static Optional<Path> findVulkanLoader(List<Path> directories)` | Sucht den Khronos-Vulkan-Loader (`libvulkan.1.dylib`/`libvulkan.dylib`); nur er bietet `{@value #PORTABILITY_ENUMERATION}` an und findet MoltenVK über die ICD-Manifeste. | `directories`: Suchverzeichnisse | erste gefundene Datei | – |
| `static Optional<MoltenVkLoader> loadDefault(Consumer<MoltenVkLoader.PortabilityReport> sink)` | Lädt MoltenVK aus den üblichen Suchpfaden: bevorzugt über den Vulkan-Loader mit Portability-Enumeration, sonst (Loader fehlt oder findet kein Gerät) direkt `{@value #LIBRARY_NAME}`. | `sink`: Empfänger des `PortabilityReport` (Renderer) | geladener Lader oder leer, wenn keine Bibliothek gefunden wird | `MoltenVkException`: wenn eine Bibliothek vorhanden, aber nicht nutzbar ist |
| `static MoltenVkLoader load(Path library, Consumer<MoltenVkLoader.PortabilityReport> sink)` | Lädt MoltenVK aus einer Datei, erzeugt die Instanz (mit Portability-Enumeration, wenn angeboten) und meldet den Bericht. | `library`: Pfad zu `libMoltenVK.dylib` oder zum Vulkan-Loader `libvulkan.dylib`<br>`sink`: Empfänger des `PortabilityReport` (Renderer) | Lader | `MoltenVkException`: wenn Laden, Instanz- oder Geräteerzeugung scheitern |
| `static RenderBackendSelector.VulkanProbe probe(List<Path> directories)` | Prüfung für den `RenderBackendSelector`: lädt MoltenVK testweise und schließt es wieder. | `directories`: Suchverzeichnisse | Prüfung | – |
| `MoltenVkLoader.PortabilityReport report()` | Bericht über das gewählte Gerät. | – | Bericht | – |
| `Path library()` | Pfad der geladenen Bibliothek. | – | Pfad | – |
| `MoltenVkLoader.SmokeResult smokeRender(int width, int height)` | Rendert ein Offscreen-Image (Clear auf Magenta `0xFFFF00FF`) und liest es in einen Host-Puffer zurück. | `width`: Breite<br>`height`: Höhe | Ergebnis mit Pixelprüfung | `MoltenVkException`: bei Vulkan-Fehlern |
| `void close()` | – | – | – | – |

## `MoltenVkLoader.MoltenVkException`

```text
static final class MoltenVkLoader.MoltenVkException extends RuntimeException
```

Fehler beim Laden oder Verwenden von MoltenVK.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MoltenVkException(String message)` | Erzeugt den Fehler. | `message`: Meldung | – |
| `MoltenVkException(String message, Throwable cause)` | Erzeugt den Fehler mit Ursache. | `message`: Meldung<br>`cause`: Ursache | – |

## `MoltenVkLoader.PortabilityReport`

```text
static final record MoltenVkLoader.PortabilityReport
```

Ergebnis der Geräteprüfung, das an den Renderer gemeldet wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `library` | `Path` | Pfad der geladenen Bibliothek |
| `viaVulkanLoader` | `boolean` | `true`, wenn der Khronos-Loader (`libvulkan`) MoltenVK als ICD lädt |
| `deviceName` | `String` | Name des gewählten Geräts |
| `apiVersion` | `int` | vom Gerät gemeldete Vulkan-Version (gepackt) |
| `portabilityEnumeration` | `boolean` | `true`, wenn die Instanz mit Portability-Enumeration erzeugt wurde |
| `portabilitySubset` | `boolean` | `true`, wenn das Gerät `VK_KHR_portability_subset` anbietet |
| `enabledDeviceExtensions` | `List<String>` | bei der Geräteerzeugung zu aktivierende Extensions |
| `unsupportedFeatures` | `List<String>` | Namen der nicht unterstützten Portability-Teilmengen-Merkmale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortabilityReport(Path library, boolean viaVulkanLoader, String deviceName, int apiVersion, boolean portabilityEnumeration, boolean portabilitySubset, List<String> enabledDeviceExtensions, List<String> unsupportedFeatures)` | Kopiert die Listen. | `library`: Bibliothek<br>`viaVulkanLoader`: Khronos-Loader<br>`deviceName`: Gerätename<br>`apiVersion`: Version<br>`portabilityEnumeration`: Enumeration aktiv<br>`portabilitySubset`: Subset angeboten<br>`enabledDeviceExtensions`: aktivierte Extensions<br>`unsupportedFeatures`: fehlende Merkmale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isUnsupported(String feature)` | Gibt an, ob ein Merkmal fehlt. | `feature`: Merkmalsname (z. B. `triangleFans`) | `true`, wenn nicht unterstützt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path library()` | – | – | – | – |
| `boolean viaVulkanLoader()` | – | – | – | – |
| `String deviceName()` | – | – | – | – |
| `int apiVersion()` | – | – | – | – |
| `boolean portabilityEnumeration()` | – | – | – | – |
| `boolean portabilitySubset()` | – | – | – | – |
| `List<String> enabledDeviceExtensions()` | – | – | – | – |
| `List<String> unsupportedFeatures()` | – | – | – | – |

## `MoltenVkLoader.SmokeResult`

```text
static final record MoltenVkLoader.SmokeResult
```

Ergebnis des Offscreen-Smoke-Renders.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `firstPixel` | `int` | erster Pixel als `0xAARRGGBB` |
| `uniformPixels` | `boolean` | `true`, wenn alle Pixel identisch sind |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmokeResult(int width, int height, int firstPixel, boolean uniformPixels)` | – | `width`<br>`height`<br>`firstPixel`<br>`uniformPixels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int firstPixel()` | – | – | – | – |
| `boolean uniformPixels()` | – | – | – | – |

## `MonotonicClock`

```text
interface MonotonicClock
```

Monotone Plattformuhr (`#5422`): `System.nanoTime` (Desktop/Android), `performance.now` (Web), `mach_absolute_time` (iOS).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long nanoTime()` | Aktueller monotoner Zeitpunkt. | – | Nanosekunden seit einem beliebigen, festen Ursprung; nie fallend | – |
| `static MonotonicClock system()` | Uhr auf `System#nanoTime()`. | – | Systemuhr | – |

## `NativeFileDialog`

```text
final class NativeFileDialog implements FileDialog
```

Native Betriebssystem-Dateidialoge ohne eigene Bibliothek (`#5454`). Statt LWJGL-tinyfd (neue Abhängigkeit) startet die Klasse die Dialogwerkzeuge des Systems als Prozess: `osascript` (macOS, Cocoa-Dialog), `powershell` mit `System.Windows.Forms` (Windows) sowie `zenity` oder `kdialog` (Linux). Der Dateifilter wird an den Dialog übergeben, sodass dieser nur passende Dateien zur Auswahl anbietet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeFileDialog()` | Erzeugt einen Dialog für das laufende System. | – | – |
| `NativeFileDialog(NativeFileDialog.Os os, NativeFileDialog.Runner runner, Predicate<String> toolAvailable)` | Erzeugt einen Dialog mit austauschbarem Prozessstart (Tests). | `os`: Betriebssystemfamilie<br>`runner`: Prozessstart<br>`toolAvailable`: prüft, ob ein Programm im Suchpfad liegt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<Path> openFile(String title, Path startDir, FileDialogFilter filter)` | – | `title`<br>`startDir`<br>`filter` | – | `IOException` |
| `Optional<Path> saveFile(String title, Path startDir, FileDialogFilter filter)` | – | `title`<br>`startDir`<br>`filter` | – | `IOException` |
| `Optional<Path> chooseDirectory(String title, Path startDir)` | – | `title`<br>`startDir` | – | `IOException` |
| `List<String> openCommand(String title, Path startDir, FileDialogFilter filter)` | Baut das Kommando für einen Öffnen-Dialog; sichtbar, damit der Filter ohne Anzeige prüfbar ist. | `title`: Titel<br>`startDir`: Startordner oder `null`<br>`filter`: Filter oder `null` | Kommando mit Argumenten | `IOException`: wenn kein Dialogwerkzeug verfügbar ist |

## `NativeFileDialog.Os`

```text
static final enum NativeFileDialog.Os
```

Betriebssystemfamilie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS. |
| `WINDOWS` | Windows. |
| `LINUX` | Linux und andere Unix-Systeme. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeFileDialog.Os[] values()` | – | – | – | – |
| `static NativeFileDialog.Os valueOf(String name)` | – | `name` | – | – |
| `static NativeFileDialog.Os of(String osName)` | Bestimmt die Familie aus `os.name`. | `osName`: Wert von `os.name` | Familie | – |
| `static NativeFileDialog.Os current()` | Liefert die Familie des laufenden Systems. | – | Familie | – |

## `NativeFileDialog.ProcessResult`

```text
static final record NativeFileDialog.ProcessResult
```

Ergebnis eines Dialogprozesses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exit-Code |
| `stdout` | `String` | Standardausgabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProcessResult(int exitCode, String stdout)` | – | `exitCode`<br>`stdout` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String stdout()` | – | – | – | – |

## `NativeFileDialog.Runner`

```text
static interface NativeFileDialog.Runner
```

Startet einen Prozess und wartet auf sein Ende.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NativeFileDialog.ProcessResult run(List<String> command)` | Führt das Kommando aus. | `command`: Kommando mit Argumenten | Exit-Code und Ausgabe | `IOException`: wenn der Prozess nicht startet |

## `NativeIntegrityException`

```text
final class NativeIntegrityException extends RuntimeException
```

Eine native Bibliothek stimmt nicht mit dem erwarteten SHA-256-Wert überein (`#5428`); sie wird nicht geladen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeIntegrityException(String libraryPath, String message)` | Erzeugt die Ausnahme. | `libraryPath`: relativer Pfad der Bibliothek im Manifest<br>`message`: Beschreibung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String libraryPath()` | Relativer Pfad der betroffenen Bibliothek. | – | Pfad | – |

## `NativeLoader`

```text
final class NativeLoader
```

Entpackt native Bibliotheken (LWJGL) passend zu Betriebssystem und Architektur in ein versioniertes Benutzer-Cache-Verzeichnis und prüft sie per SHA-256, bevor sie geladen werden (`#5428`). Die erwarteten Hashes stammen aus dem `Source`-Manifest (bei `ClasspathSource` die Datei `SHA256SUMS` im Plattformordner des JARs). `prepare()` legt `<cache>/<version>/<plattform>/` an, entpackt fehlende Dateien atomar (Temp-Datei, Hash prüfen, verschieben) und lässt bereits vorhandene unverändert, sofern ihr Hash stimmt (Zweitstart ohne erneutes Entpacken). Eine abweichende Datei — im Cache manipuliert oder in der Quelle beschädigt — führt zu `NativeIntegrityException`; geladen wird nie eine ungeprüfte Datei. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LWJGL_LIBRARY_PATH` | `String` | `"org.lwjgl.librarypath"` | Systemeigenschaft, die LWJGL das Verzeichnis der Natives mitteilt. |
| `MANIFEST_NAME` | `String` | `"SHA256SUMS"` | Name der Manifest-Datei je Plattformordner. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeLoader(Path cacheRoot, String version, NativeLoader.Source source, NativeLoader.LibraryLoader libraryLoader, Consumer<String> log)` | Erzeugt den Lader. | `cacheRoot`: Cache-Wurzel (siehe `defaultCacheRoot`)<br>`version`: Engine-/Natives-Version (eigener Unterordner je Version)<br>`source`: Quelle samt Manifest<br>`libraryLoader`: lädt Bibliotheken<br>`log`: Protokollsenke (Deutsch, eine Zeile je Ereignis) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String platformId(String osName, String arch)` | Plattformkennung aus Betriebssystem und Architektur. | `osName`: `os.name`<br>`arch`: `os.arch` | z. B. `macos-arm64` | – |
| `static Path defaultCacheRoot(String osName, Path home, UnaryOperator<String> env)` | Benutzer-Cache-Wurzel nach Betriebssystemkonvention. | `osName`: `os.name`<br>`home`: Benutzerverzeichnis<br>`env`: Umgebungsvariable (`LOCALAPPDATA`, `XDG_CACHE_HOME`) oder `null` | Wurzel | – |
| `static List<NativeLoader.Entry> parseManifest(String text)` | Parst ein Manifest im Format `<sha256> <pfad>` (eine Zeile je Datei, `#` = Kommentar). | `text`: Manifest-Text | Einträge | – |
| `static String sha256(Path file)` | Berechnet den SHA-256 einer Datei. | `file`: Datei | Hex-String | `IOException`: bei Lesefehlern |
| `NativeLoader.Result prepare()` | Stellt sicher, dass alle Natives im Cache liegen und stimmen; entpackt nur Fehlendes. | – | Ergebnis | `NativeIntegrityException`: wenn eine vorhandene oder entpackte Datei nicht zum Manifest passt<br>`UncheckedIOException`: bei E/A-Fehlern |
| `void load(String relativePath)` | Prüft die Datei erneut per SHA-256 und lädt sie danach. | `relativePath`: Pfad laut Manifest | – | `NativeIntegrityException`: bei Hash-Abweichung (die Datei wird nicht geladen)<br>`IllegalStateException`: wenn `prepare()` nicht aufgerufen wurde oder der Pfad unbekannt ist |
| `void configureLwjgl()` | Setzt `{@value #LWJGL_LIBRARY_PATH}` auf das Cache-Verzeichnis, damit LWJGL die geprüften Dateien verwendet. Vorher muss `prepare()` erfolgreich gewesen sein. | – | – | – |

## `NativeLoader.ClasspathSource`

```text
static final class NativeLoader.ClasspathSource implements NativeLoader.Source
```

Natives aus `<root>/<plattform>/` im Klassenpfad (JAR).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClasspathSource(ClassLoader loader, String root, String platformId)` | Erzeugt die Quelle. | `loader`: Klassenlader<br>`root`: Ressourcenwurzel ohne Schrägstrich am Anfang/Ende<br>`platformId`: Plattformkennung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String platformId()` | – | – | – | – |
| `List<NativeLoader.Entry> entries()` | – | – | – | `IOException` |
| `InputStream open(NativeLoader.Entry entry)` | – | `entry` | – | `IOException` |

## `NativeLoader.Entry`

```text
static final record NativeLoader.Entry
```

Eintrag des Manifests.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Pfad (Schrägstriche) |
| `sha256` | `String` | Hex-SHA-256 (Kleinbuchstaben) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String path, String sha256)` | Normalisiert den Hash auf Kleinbuchstaben. | `path`: relativer Pfad (Schrägstriche)<br>`sha256`: Hex-SHA-256 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String sha256()` | – | – | – | – |

## `NativeLoader.LibraryLoader`

```text
static interface NativeLoader.LibraryLoader
```

Lädt eine native Bibliothek per absolutem Pfad (Standard: `System#load(String)`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void load(String absolutePath)` | Lädt die Datei. | `absolutePath`: absoluter Pfad | – | – |

## `NativeLoader.Result`

```text
static final record NativeLoader.Result
```

Ergebnis von `prepare()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `directory` | `Path` | Verzeichnis der Natives |
| `extracted` | `int` | Anzahl neu entpackter Dateien |
| `reused` | `int` | Anzahl unverändert wiederverwendeter Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Path directory, int extracted, int reused)` | – | `directory`<br>`extracted`<br>`reused` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path directory()` | – | – | – | – |
| `int extracted()` | – | – | – | – |
| `int reused()` | – | – | – | – |

## `NativeLoader.Source`

```text
static interface NativeLoader.Source
```

Quelle der Natives samt vertrauenswürdigem Manifest.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String platformId()` | Kennung der Plattform (`macos-arm64`, `windows-x64`, `linux-arm64` …). | – | Kennung | – |
| `List<NativeLoader.Entry> entries()` | Manifest der Bibliotheken. | – | Einträge | `IOException`: bei Lesefehlern |
| `InputStream open(NativeLoader.Entry entry)` | Öffnet den Inhalt eines Eintrags. | `entry`: Eintrag | Datenstrom (vom Aufrufer zu schließen) | `IOException`: wenn nicht lesbar |

## `OfflineStorefrontService`

```text
final class OfflineStorefrontService implements StorefrontService
```

DRM-freier Offline-Store-Dienst (`#2826`): Standard für Standalone-Builds und automatischer Fallback, wenn kein Store-Client läuft. Persistiert unter einem lokalen Verzeichnis (`achievements.txt`, `cloud/<slot>.sav`, `workshop/<id>.ugc`); Schreibvorgänge erfolgen atomar (temporäre Datei + `ATOMIC_MOVE`). Ohne Verzeichnis arbeitet der Dienst rein im Speicher. Ein Overlay gibt es nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OfflineStorefrontService(Path root, String userId)` | Erzeugt einen Offline-Dienst. | `root`: Datenverzeichnis oder `null` für reinen Speicherbetrieb<br>`userId`: lokale Benutzer-ID (z. B. Profilname) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StorefrontKind kind()` | – | – | – | – |
| `String userId()` | – | – | – | – |
| `boolean unlockAchievement(String achievementId)` | – | `achievementId` | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | – | `achievementId` | – | – |
| `Set<String> unlockedAchievements()` | – | – | – | – |
| `void writeCloudSave(String slot, byte[] data)` | – | `slot`<br>`data` | – | – |
| `Optional<byte[]> readCloudSave(String slot)` | – | `slot` | – | – |
| `StorefrontService.OverlayStatus overlayStatus()` | – | – | – | – |
| `List<StorefrontService.WorkshopItem> workshopItems()` | – | – | – | – |
| `StorefrontService.WorkshopItem publishWorkshopItem(String title, byte[] content)` | – | `title`<br>`content` | – | – |
| `List<String> cloudSlots()` | Liefert alle gespeicherten Slot-Namen. | – | sortierte Slot-Namen | – |

## `OneEuroFilter`

```text
final class OneEuroFilter
```

Eindimensionaler One-Euro-Filter (Casiez, Roussel, Vogel 2012) mit adaptiver Grenzfrequenz: bei ruhigem Signal stark glättend (`minCutoff`), bei schneller Bewegung nimmt die Grenzfrequenz mit `beta` und der geglätteten Geschwindigkeit zu. Die Abtastzeit wird aus den Zeitstempeln bestimmt (variable Abtastrate). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OneEuroFilter(double minCutoff, double beta, double derivativeCutoff)` | Erstellt einen Filter. | `minCutoff`: Grenzfrequenz in Hz bei Stillstand (`> 0`)<br>`beta`: Geschwindigkeitskoeffizient (`>= 0`, Einheit s/Signaleinheit)<br>`derivativeCutoff`: Grenzfrequenz der Geschwindigkeitsglättung in Hz (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double filter(double raw, long timestampNanos)` | Glättet einen Messwert. | `raw`: Rohwert<br>`timestampNanos`: Zeitstempel in Nanosekunden (monoton steigend) | geglätteter Wert | – |
| `void reset(double newValue, long timestampNanos)` | Setzt den Filterzustand hart auf einen Wert (z. B. nach einer Sakkade). | `newValue`: neuer Zustand<br>`timestampNanos`: Zeitstempel in Nanosekunden | – | – |
| `double value()` | Liefert den aktuellen Ausgabewert. | – | letzter gefilterter Wert | – |
| `boolean isInitialized()` | Gibt an, ob bereits ein Wert verarbeitet wurde. | – | `true` nach dem ersten `filter`/`reset` | – |

## `ParkModeController`

```text
final class ParkModeController
```

Infotainment-Parkmodus (`#5605`): pausiert das Spiel und sperrt Eingaben, solange das Fahrzeug nicht geparkt ist, und setzt beim Parken fort. Eine vom Spieler selbst gesetzte Pause bleibt erhalten. Bewertung Android Automotive: Apps der Kategorie „Video/Spiel“ dürfen dort nur im Parkzustand laufen; der Fahrzustand käme über `android.car` (`CarUxRestrictionsManager`). Diese Brücke braucht Android-SDK und Automotive-Emulator und ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParkModeController(VehicleStateSource source, GameClock clock)` | Koppelt die Simulationsuhr an das Fahrzeug. | `source`: Fahrzustand<br>`clock`: Uhr der Engine | – |
| `ParkModeController(VehicleStateSource source, BooleanSupplier paused, Consumer<Boolean> setPaused)` | Koppelt ein beliebiges pausierbares System an das Fahrzeug. | `source`: Fahrzustand<br>`paused`: liest den Pausenzustand<br>`setPaused`: setzt den Pausenzustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean allowsInput()` | Gibt an, ob Spieleingaben angenommen werden dürfen. | – | `false` während der Fahrt | – |

## `PerformanceHintReporter`

```text
final class PerformanceHintReporter
```

Meldet Ziel- und Ist-Arbeitszeit eines Frames an ein Performance-Hint-Ziel (`#5528`). Die Ziel-Frametime folgt aus der Bildrate (`1e9 / fps` ns). Jeder abgeschlossene Frame meldet seine tatsächliche Arbeitszeit. Unter Android ist das Ziel die ADPF-`PerformanceHintManager`-Sitzung; hier wird ausschließlich die `PerformanceHintSink`-Schnittstelle bedient. Nicht belegt: Die Abnahme verlangt eine gemessene Verringerung der Frame-Zeit-Varianz um 20 % auf unterstützten Android-Geräten. Ohne Gerät und Messlauf ist sie nicht erfüllt. Diese Klasse prüft nur, dass die richtigen Werte an die Schnittstelle gehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PerformanceHintReporter(PerformanceHintReporter.PerformanceHintSink sink, int targetFps)` | Erzeugt den Reporter und setzt das Ziel. | `sink`: Ziel für die Meldungen<br>`targetFps`: Bildrate, muss positiv sein | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTargetFps(int fps)` | Ändert die Bildrate und meldet das neue Ziel. | `fps`: neue Bildrate, muss positiv sein | – | – |
| `void frameFinished(long workNanos)` | Meldet die Arbeitszeit eines abgeschlossenen Frames. | `workNanos`: tatsächliche Arbeitszeit, nicht negativ | – | `IllegalArgumentException`: bei negativer Arbeitszeit |
| `long targetNanos()` | Liefert das aktuelle Ziel. | – | Ziel-Frametime in Nanosekunden | – |
| `long frames()` | Liefert die Zahl der gemeldeten Frames. | – | Frames | – |

## `PerformanceHintReporter.PerformanceHintSink`

```text
static interface PerformanceHintReporter.PerformanceHintSink
```

Ziel für die Performance-Hint-Anbindung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updateTarget(long targetNanos)` | Setzt die Ziel-Frametime. | `targetNanos`: Ziel in Nanosekunden | – | – |
| `void reportActual(long actualNanos)` | Meldet die tatsächliche Arbeitszeit eines Frames. | `actualNanos`: Arbeitszeit in Nanosekunden | – | – |

## `PlatformAchievementService`

```text
final class PlatformAchievementService
```

Vereinheitlicht Freischaltungen über einen `AchievementRemote` mit persistenter Offline-Warteschlange (`#5495`). Freischaltungen werden sofort in die Warteschlange geschrieben und, falls der Dienst erreichbar ist, direkt gemeldet. Bleibt der Dienst offline, wartet die Meldung im Speicher (`queueUri`) auch über einen Neustart hinweg. Beim Abgleich fragt der Dienst zuerst den Zustand ab. Dadurch wird eine Kennung, die nach dem Senden, aber vor dem Entfernen aus der Warteschlange unterbrochen wurde, nach dem Neustart nicht erneut gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformAchievementService(AchievementRemote remote, VirtualFileSystem storage, String queueUri)` | Erzeugt den Dienst und lädt eine vorhandene Warteschlange. | `remote`: Erfolgsdienst der Plattform<br>`storage`: Speicher, in dem die Warteschlange liegt<br>`queueUri`: Speicherort der Warteschlange, z. B. `user://achievements/pending.txt` | `UncheckedIOException`: wenn die Warteschlange nicht lesbar ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void unlock(String achievementId)` | Schaltet eine Erfolgskennung frei und meldet sie, sofern der Dienst erreichbar ist. | `achievementId`: Erfolgskennung, nicht leer | – | `UncheckedIOException`: wenn die Warteschlange nicht geschrieben werden kann |
| `int flush()` | Meldet alle wartenden Kennungen, sofern der Dienst erreichbar ist. Bereits gemeldete Kennungen werden nicht erneut gesendet. | – | Anzahl der in diesem Aufruf neu gemeldeten Kennungen | `UncheckedIOException`: wenn die Warteschlange nicht geschrieben werden kann |
| `List<String> pending()` | Liefert die noch nicht bestätigten Kennungen in Reihenfolge der Freischaltung. | – | unveränderliche Kopie | – |

## `PlatformCapabilities`

```text
final record PlatformCapabilities
```

Unveränderliche Laufzeit-Fähigkeitsmatrix, beim Start über eine `Probe` abgefragt (`#5425`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `multithreading` | `boolean` | echte Hintergrund-Threads verfügbar |
| `floatRenderTargets` | `boolean` | Float-Render-Targets (`RGBA16F`) farbrenderbar |
| `writableStorage` | `boolean` | persistenter Schreibzugriff auf `user://` |
| `cursor` | `boolean` | Mauszeiger vorhanden |
| `maxTextureSize` | `int` | maximale Texturkantenlänge in Pixeln |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_TEXTURE_SIZE` | `int` | `2048` | Von OpenGL ES 3.0 garantierte Mindest-Texturgröße. |
| `LARGE_TEXTURE_SIZE` | `int` | `8192` | Texturgröße, ab der `Feature#LARGE_TEXTURES` als unterstützt gilt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformCapabilities(boolean multithreading, boolean floatRenderTargets, boolean writableStorage, boolean cursor, int maxTextureSize)` | Validiert die Werte. | `multithreading`: echte Hintergrund-Threads verfügbar<br>`floatRenderTargets`: Float-Render-Targets farbrenderbar<br>`writableStorage`: persistenter Schreibzugriff<br>`cursor`: Mauszeiger vorhanden<br>`maxTextureSize`: maximale Texturkantenlänge (mindestens `MIN_TEXTURE_SIZE`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformCapabilities probe(PlatformCapabilities.Probe probe)` | Fragt alle Fähigkeiten genau einmal ab; eine zu kleine Texturgröße wird auf `MIN_TEXTURE_SIZE` angehoben. | `probe`: Abfrage | unveränderliche Matrix | – |
| `static PlatformCapabilities full()` | Matrix mit allen Merkmalen (typischer Desktop). | – | volle Matrix | – |
| `boolean supports(PlatformCapabilities.Feature feature)` | Prüft ein Merkmal. | `feature`: Merkmal | `true`, wenn verfügbar | – |
| `PlatformCapabilities without(PlatformCapabilities.Feature feature)` | Kopie mit einem abgeschalteten Merkmal (Simulation einer Einschränkung). | `feature`: abzuschaltendes Merkmal | eingeschränkte Matrix | – |
| `Set<PlatformCapabilities.Feature> missingFeatures()` | Alle nicht verfügbaren Merkmale. | – | Menge der fehlenden Merkmale | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean multithreading()` | – | – | – | – |
| `boolean floatRenderTargets()` | – | – | – | – |
| `boolean writableStorage()` | – | – | – | – |
| `boolean cursor()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |

## `PlatformCapabilities.Feature`

```text
static final enum PlatformCapabilities.Feature
```

Einzeln abschaltbares Merkmal.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MULTITHREADING` | Hintergrund-Threads. |
| `FLOAT_RENDER_TARGETS` | Float-Render-Targets. |
| `WRITABLE_STORAGE` | Persistenter Schreibzugriff. |
| `CURSOR` | Mauszeiger. |
| `LARGE_TEXTURES` | Texturen ab `LARGE_TEXTURE_SIZE`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformCapabilities.Feature[] values()` | – | – | – | – |
| `static PlatformCapabilities.Feature valueOf(String name)` | – | `name` | – | – |

## `PlatformCapabilities.Probe`

```text
static interface PlatformCapabilities.Probe
```

Abfrage-Schnittstelle, die ein Backend beim Start beantwortet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean multithreading()` | Hintergrund-Threads verfügbar. | – | Ergebnis | – |
| `boolean floatRenderTargets()` | Float-Render-Targets verfügbar. | – | Ergebnis | – |
| `boolean writableStorage()` | Persistenter Schreibzugriff verfügbar. | – | Ergebnis | – |
| `boolean cursor()` | Mauszeiger vorhanden. | – | Ergebnis | – |
| `int maxTextureSize()` | Maximale Texturgröße. | – | Kantenlänge in Pixeln | – |

## `PlatformClipboard`

```text
interface PlatformClipboard
```

Text-Zwischenablage der Plattform (`#5422`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<String> getText()` | Liest den aktuellen Text. | – | Text oder leer, wenn die Ablage keinen Text enthält | – |
| `void setText(String text)` | Setzt den Text. | `text`: neuer Inhalt (nicht `null`) | – | – |

## `PlatformKind`

```text
final enum PlatformKind
```

Plattformfamilie eines `PlatformServices`-Backends (`#5422`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop (Windows, macOS, Linux) mit GLFW-Fenster und blockierender Schleife. |
| `WEB` | Browser (WebAssembly/WebGL 2) mit `requestAnimationFrame`. |
| `ANDROID` | Android mit `Choreographer`. |
| `IOS` | iOS mit `CADisplayLink`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformKind[] values()` | – | – | – | – |
| `static PlatformKind valueOf(String name)` | – | `name` | – | – |

## `PlatformLogDirectory`

```text
final class PlatformLogDirectory
```

Konventionsort für Logdateien je Betriebssystem (`#5507`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolve(HostOs os, String userHome, Map<String, String> env, String appId)` | Löst den Logordner auf. • macOS: `~/Library/Logs/<app>` • Windows: `%LOCALAPPDATA%\<app>\Logs` • Linux/sonstige: `$XDG_STATE_HOME/<app>/logs` bzw. `~/.local/state/<app>/logs` | `os`: Betriebssystemfamilie<br>`userHome`: Wert von `user.home`<br>`env`: Umgebungsvariablen<br>`appId`: Anwendungskennung (Verzeichnisname) | Logordner (nicht zwingend vorhanden) | – |
| `static Path current(String appId)` | Logordner des laufenden Prozesses. | `appId`: Anwendungskennung | Logordner | – |

## `PlatformModuleDescriptor`

```text
final record PlatformModuleDescriptor
```

Selbstbeschreibender Deskriptor eines Plattform-Plugins in der Community-Registry (`#5614`). Das Format ist eine Textdatei mit `schlüssel=wert`-Zeilen: `id`, `name`, `version` und `kinds` (kommagetrennte Namen aus `PlatformKind`). Unbekannte Schlüssel werden ignoriert, damit spätere Versionen des Formats ältere Leser nicht brechen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung aus Kleinbuchstaben, Ziffern, Punkt und Bindestrich |
| `name` | `String` | Anzeigename |
| `version` | `String` | Version des Moduls |
| `kinds` | `Set<PlatformKind>` | Plattformfamilien, für die das Modul gedacht ist; mindestens eine |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformModuleDescriptor(String id, String name, String version, Set<PlatformKind> kinds)` | Prüft die Felder und erzeugt eine unveränderliche Kopie der Plattformmenge. | `id`<br>`name`<br>`version`<br>`kinds` | `NullPointerException`: wenn ein Feld `null` ist<br>`IllegalArgumentException`: wenn die Kennung ungültig oder die Plattformmenge leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformModuleDescriptor parse(String text)` | Liest einen Deskriptor aus dem Textformat. | `text`: Dateiinhalt in UTF-8 | geprüfter Deskriptor | `IllegalArgumentException`: wenn ein Pflichtschlüssel fehlt, eine Plattform unbekannt oder eine Zeile ohne `=` ist |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `Set<PlatformKind> kinds()` | – | – | – | – |

## `PlatformModuleRegistry`

```text
final class PlatformModuleRegistry
```

Verzeichnis-Registry für signierte Plattform-Plugins (`#5614`). Jedes Modul besteht aus `<id>.pmod` (Deskriptor, siehe `PlatformModuleDescriptor`) und `<id>.pmod.sig` (Base64-kodierte Ed25519-Signatur über den Bytes des Deskriptors). `load(String)` prüft die Signatur mit dem vertrauenswürdigen Schlüssel, bevor der Deskriptor gelesen wird. Ein Modul ohne gültige Signatur wird abgewiesen, ohne dass Dateiinhalte weiterverarbeitet werden. Dies ist ein Prototyp mit lokalem Verzeichnis. Eine Netz-Registry wäre eine eigene Schicht über dieser Prüfung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MODULE_SUFFIX` | `String` | `".pmod"` | Dateiendung eines Deskriptors. |
| `SIGNATURE_SUFFIX` | `String` | `".sig"` | Dateiendung der Signatur zu einem Deskriptor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformModuleRegistry(Path directory, PublicKey trustedKey)` | Erzeugt eine Registry über einem Verzeichnis. | `directory`: Verzeichnis mit den Modul- und Signaturdateien<br>`trustedKey`: öffentlicher Ed25519-Schlüssel des Registry-Betreibers | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlatformModuleRegistry.Result load(String moduleId)` | Lädt ein Modul und prüft zuerst seine Signatur. | `moduleId`: Kennung des Moduls, zugleich Dateiname ohne Endung | Ergebnis mit Deskriptor bei Annahme oder Ablehnungsgrund | `IOException`: wenn vorhandene Dateien nicht gelesen werden können |
| `static String sign(byte[] content, PrivateKey key)` | Signiert Deskriptorbytes mit Ed25519; für den Herausgeber der Registry gedacht. | `content`: Dateiinhalt des Deskriptors<br>`key`: privater Ed25519-Schlüssel | Base64-kodierte Signatur für die `.sig`-Datei | `GeneralSecurityException`: wenn der Algorithmus nicht verfügbar ist |

## `PlatformModuleRegistry.Result`

```text
static final record PlatformModuleRegistry.Result
```

Ergebnis eines Ladeversuchs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `descriptor` | `PlatformModuleDescriptor` | Deskriptor, wenn das Modul angenommen wurde; sonst `null` |
| `rejection` | `String` | Ablehnungsgrund, wenn das Modul abgewiesen wurde; sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(PlatformModuleDescriptor descriptor, String rejection)` | – | `descriptor`<br>`rejection` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean accepted()` | Gibt an, ob das Modul angenommen wurde. | – | `true` bei gültiger Signatur und gültigem Deskriptor | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PlatformModuleDescriptor descriptor()` | – | – | – | – |
| `String rejection()` | – | – | – | – |

## `PlatformOverlayWatcher`

```text
final class PlatformOverlayWatcher
```

Meldet das Öffnen und Schließen von Plattform-Overlays an das Spiel (`#5497`). Wird einmal pro Simulationsschritt abgefragt und meldet nur Zustandswechsel. Erkannt wird das Steam-Overlay (`GameOverlayActivated_t` über `SteamStorefrontProvider`); System-Overlays liefern unter GLFW kein eigenes Ereignis und sind nicht abgedeckt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformOverlayWatcher(BooleanSupplier overlayOpen, Consumer<Boolean> listener)` | Erzeugt den Wächter. | `overlayOpen`: Abfrage des Overlay-Zustands<br>`listener`: Empfänger der Zustandswechsel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean attachSteam(EngineApplication app, SteamStorefrontProvider steam)` | Initialisiert Steam und hängt den Wächter in die Hauptschleife der Engine. | `app`: Engine, deren `GameHost` benachrichtigt wird<br>`steam`: Steam-Anbindung | `true`, wenn Steam verfügbar ist und überwacht wird | – |
| `void poll()` | Fragt den Zustand ab und meldet einen Wechsel. | – | – | – |

## `PlatformServices`

```text
interface PlatformServices extends AutoCloseable
```

Service-Provider-Interface für alle Plattformdienste (`#5422`). Bündelt Dateisystem (`VirtualFileSystem` mit `res://`, `user://`, `cache://`), Fenster, Monotonuhr, Threads, Zwischenablage, Fähigkeitsmatrix und Frame-Treiber. Getrennte Implementierungen: `DesktopPlatformServices`, `WebPlatformServices`, `AndroidPlatformServices`, `IosPlatformServices`; registriert über `PlatformServicesRegistry`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlatformKind kind()` | Plattformfamilie. | – | Art | – |
| `VirtualFileSystem fileSystem()` | Virtuelles Dateisystem dieser Plattform. | – | VFS | – |
| `PlatformWindow window()` | Fenster bzw. Zeichenfläche. | – | Fenster | – |
| `MonotonicClock clock()` | Monotone Uhr. | – | Uhr | – |
| `PlatformThreads threads()` | Thread-Dienst. | – | Threads | – |
| `PlatformClipboard clipboard()` | Zwischenablage. | – | Zwischenablage | – |
| `RenderDevice renderDevice()` | Render-Gerät dieser Plattform (`Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`). | – | Render-Gerät | – |
| `PlatformCapabilities capabilities()` | Beim Start abgefragte Fähigkeiten. | – | Fähigkeitsmatrix | – |
| `FrameDriver newFrameDriver()` | Frame-Treiber, der den Takt dieser Plattform vorgibt. | – | neuer Treiber | – |
| `void close()` | Gibt Threads und andere Ressourcen frei. | – | – | – |

## `PlatformServicesProvider`

```text
interface PlatformServicesProvider
```

Service-Provider eines `PlatformServices`-Backends (`#5422`). Zusätzliche Backends können per `java.util.ServiceLoader` (`META-INF/services/de.swfdtf.platform.PlatformServicesProvider`) registriert werden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlatformKind kind()` | Plattformfamilie des Backends. | – | Art | – |
| `PlatformServices create(Path sandboxRoot)` | Erzeugt das Backend in einer Sandbox (Ressourcen unter `root/res`, beschreibbare Orte darunter). | `sandboxRoot`: Sandbox-Wurzel | neues Backend | – |
| `static PlatformServicesProvider of(PlatformKind kind, Function<Path, PlatformServices> factory)` | Provider aus Art und Fabrik. | `kind`: Plattformfamilie<br>`factory`: Fabrik | Provider | – |

## `PlatformServicesRegistry`

```text
final class PlatformServicesRegistry
```

Registry aller `PlatformServicesProvider` (`#5422`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformServicesRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformServicesRegistry withBuiltIns()` | Registry mit den vier mitgelieferten Backends (Desktop, Web, Android, iOS) und allen per `ServiceLoader` gefundenen Providern. | – | befüllte Registry | – |
| `static PlatformKind detect(String osName, String vmVendor)` | Ermittelt die Plattformfamilie des laufenden Prozesses. | `osName`: Wert von `os.name`<br>`vmVendor`: Wert von `java.vm.vendor` | erkannte Familie (Standard `PlatformKind#DESKTOP`) | – |
| `PlatformServicesRegistry register(PlatformServicesProvider provider)` | Registriert einen Provider (spätere Registrierungen derselben Art haben Vorrang bei `provider`). | `provider`: Provider | diese Registry | – |
| `List<PlatformServicesProvider> providers()` | Alle registrierten Provider in Registrierungsreihenfolge. | – | Provider | – |
| `Optional<PlatformServicesProvider> provider(PlatformKind kind)` | Zuletzt registrierter Provider einer Art. | `kind`: Plattformfamilie | Provider oder leer | – |
| `PlatformServices create(PlatformKind kind, Path sandboxRoot)` | Erzeugt ein Backend. | `kind`: Plattformfamilie<br>`sandboxRoot`: Sandbox-Wurzel | Backend | `IllegalStateException`: wenn kein Provider registriert ist |

## `PlatformThreads`

```text
interface PlatformThreads extends AutoCloseable
```

Thread-Dienst der Plattform (`#5422`). Mit Hintergrund-Threads (`WorkerPlatformThreads`) laufen Aufgaben sofort parallel; ohne (`CooperativePlatformThreads`, z. B. Web ohne `SharedArrayBuffer`) werden sie in eine Warteschlange gestellt und vom Haupt-Thread mit `runPending()` abgearbeitet. Aufrufer rufen `runPending()` daher einmal pro Frame auf; bei echten Threads ist es ein No-op.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsBackgroundThreads()` | Gibt an, ob Aufgaben auf echten Hintergrund-Threads laufen. | – | `true` bei Multithreading | – |
| `int workerCount()` | Anzahl paralleler Worker. | – | Worker-Anzahl (`0` bei kooperativer Ausführung) | – |
| `<T> CompletableFuture<T> submit(Callable<T> task)` | Reicht eine Aufgabe ein. | `task`: Aufgabe | Future des Ergebnisses | – |
| `int runPending()` | Arbeitet auf dem aufrufenden Thread wartende Aufgaben ab. | – | Anzahl ausgeführter Aufgaben | – |
| `void close()` | Beendet die Worker; wartende Aufgaben werden verworfen. | – | – | – |

## `PlatformUserService`

```text
final class PlatformUserService
```

Plattform-Benutzerdienst (`#5494`): angemeldete Nutzer, Nutzerwechsel und getrennte Spielstände je Konto. Jedes Konto bekommt unter `user://accounts/<hex>/saves/` einen eigenen Bereich. Die Kontokennung wird hexkodiert, damit beliebige Zeichen keinen Pfad verändern können. Beim Wechsel wird die Spielstandsliste des neuen Kontos sofort neu geladen und die Wechsel-Listener werden benachrichtigt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACCOUNT_ROOT` | `String` | `"user://accounts/"` | Präfix aller Kontobereiche im `user://`-Schema. |
| `SAVE_SUFFIX` | `String` | `".ksav"` | Dateiendung der Spielstände. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformUserService(VirtualFileSystem storage, List<PlatformUserService.PlatformUser> users)` | Erzeugt den Dienst mit einer Liste angemeldeter Konten; das erste Konto ist aktiv. | `storage`: Speicher unter `user://`<br>`users`: angemeldete Konten, mindestens eines, ohne doppelte IDs | `IllegalArgumentException`: bei leerer oder doppelter Kontoliste |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<PlatformUserService.PlatformUser> users()` | Liefert alle angemeldeten Konten in Registrierungsreihenfolge. | – | unveränderliche Liste | – |
| `PlatformUserService.PlatformUser current()` | Liefert das aktuell aktive Konto. | – | aktives Konto | – |
| `List<String> saveSlots()` | Liefert die Spielstandsliste des aktiven Kontos, sortiert. | – | Dateinamen der `.ksav`-Stände | – |
| `void onSwitch(Consumer<PlatformUserService.PlatformUser> listener)` | Registriert einen Listener, der nach jedem Nutzerwechsel mit dem neuen Konto aufgerufen wird. | `listener`: Empfänger | – | – |
| `void switchTo(String userId)` | Wechselt das aktive Konto, lädt dessen Spielstandsliste und benachrichtigt die Listener. | `userId`: Kennung eines angemeldeten Kontos | – | `IllegalArgumentException`: wenn das Konto nicht angemeldet ist |
| `static String storageRoot(String userId)` | Liefert den Speicherbereich eines Kontos. | `userId`: Kontokennung | Wurzel, z. B. `user://accounts/616c696365/` | – |

## `PlatformUserService.PlatformUser`

```text
static final record PlatformUserService.PlatformUser
```

Angemeldetes Plattformkonto.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Kontokennung, nicht leer |
| `displayName` | `String` | anzuzeigender Name, nicht leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformUser(String id, String displayName)` | Prüft die Felder. | `id`<br>`displayName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String displayName()` | – | – | – | – |

## `PlatformWindow`

```text
interface PlatformWindow
```

Fenster- bzw. Oberflächenmodell der Plattform (`#5422`). Auf Desktop ein GLFW-Fenster, im Web ein Canvas, auf Mobilgeräten die Vollbild-Oberfläche. Größenänderungen meldet der Host über `onResize(int, int)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String title()` | Fenstertitel. | – | Titel | – |
| `void setTitle(String title)` | Setzt den Titel (ohne Wirkung, wo die Plattform keinen Titel kennt). | `title`: Titel | – | – |
| `int width()` | Breite der Zeichenfläche in Pixeln. | – | Breite | – |
| `int height()` | Höhe der Zeichenfläche in Pixeln. | – | Höhe | – |
| `void onResize(int width, int height)` | Vom Host gemeldete Größenänderung. | `width`: neue Breite (&gt; 0)<br>`height`: neue Höhe (&gt; 0) | – | – |
| `boolean setCursorVisible(boolean visible)` | Versucht, den Mauszeiger ein- oder auszublenden. | `visible`: gewünschte Sichtbarkeit | tatsächliche Sichtbarkeit nach dem Aufruf (`false` auf Plattformen ohne Cursor) | – |
| `boolean cursorVisible()` | Aktuelle Cursor-Sichtbarkeit. | – | `true`, wenn ein Cursor sichtbar ist | – |

## `PlayerProfileStore`

```text
final class PlayerProfileStore
```

Getrennte Spielerprofile auf geteilten Rechnern, etwa in Schullaboren, ohne Betriebssystemkonten (`#5598`). Jedes Profil liegt in einem eigenen Unterverzeichnis `<root>/<profil>/` und besitzt seinen eigenen `ScopedSaveStore`. Dadurch sieht ein Profil nur die eigenen Spielstände. Profilkennungen sind auf `[A-Za-z0-9_-]` beschränkt, damit keine Pfade ausbrechen können.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerProfileStore(Path root)` | Erzeugt den Profilspeicher. | `root`: Wurzelverzeichnis aller Profile (wird angelegt) | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void createProfile(String profileId)` | Legt ein Profil an. Ein bereits vorhandenes Profil bleibt unverändert. | `profileId`: Profilkennung | – | `IOException`: bei Dateisystemfehlern |
| `List<String> profiles()` | Alle angelegten Profile, sortiert. | – | Profilkennungen | `IOException`: bei Lesefehlern |
| `ScopedSaveStore savesOf(String profileId)` | Spielstandspeicher eines bestehenden Profils. | `profileId`: Profilkennung | Speicher, der nur auf das Profil zugreift | `IOException`: bei Dateisystemfehlern<br>`IllegalArgumentException`: wenn das Profil nicht angelegt ist |

## `PointerFrameStream`

```text
final class PointerFrameStream
```

Vereinheitlichte Multi-Pointer- und Touch-Pipeline v2 (`#2425`). Fasst Maus, Multi-Touch (bis `MAX_TOUCH_CONTACTS` Finger), Stift (Druck, Tilt, Hover) und Trackpad-Gesten zu einem Ereignisstrom zusammen. Jeder Kontakt erhält eine sitzungsweit eindeutige, nie wiederverwendete `pointerId` (die nativen IDs der Plattform werden oft recycelt). Koordinaten werden je nach `Units` von Fenster-Punkten oder physischen Pixeln über die HiDPI-Skalierung in den Framebuffer und über die Letterbox-Viewport-Rückrechnung in logische Koordinaten überführt. Lebenszyklus je Kontakt: `DOWN → MOVE* → UP|CANCEL`; Maus und Stift liefern ohne Kontakt `HOVER`. Ereignisse werden gesammelt und pro Frame mit `drainFrame()` abgeholt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TOUCH_CONTACTS` | `int` | `10` | Maximal gleichzeitig verfolgte Touch-Kontakte. |
| `PALM_MAJOR_AXIS` | `float` | `45.0` | Touch-Kontakte mit größerer Ausdehnung (logische Pixel) gelten als Handballen (`#2466`). |
| `EDGE_MARGIN` | `float` | `24.0` | Randstreifen (logische Pixel), in dem während der Stiftnutzung kein Finger zählt (`#2466`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerFrameStream(PointerFrameStream.Units units, PointerFrameStream.Letterbox letterbox)` | Erzeugt die Pipeline. | `units`: Einheit der Rohkoordinaten<br>`letterbox`: Anfangs-Abbildung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLetterbox(PointerFrameStream.Letterbox value)` | Aktualisiert Fenstergröße/HiDPI-Faktor (z. B. beim Wechsel auf einen anderen Monitor). Laufende Kontakte behalten ihre pointerId. | `value`: neue Abbildung | – | – |
| `PointerFrameStream.Letterbox letterbox()` | Aktuelle Abbildung. | – | Letterbox | – |
| `double[] toLogical(double x, double y)` | Rechnet Rohkoordinaten in logische Koordinaten um. | `x`: X in `Units`<br>`y`: Y in `Units` | `[logicalX, logicalY]` | – |
| `boolean submit(PointerFrameStream.RawPointer raw)` | Speist ein Rohereignis ein. | `raw`: Rohereignis | `false`, wenn es verworfen wurde (11. Finger, MOVE/UP ohne DOWN) | – |
| `boolean submitGesture(PointerFrameStream.GestureType type, PointerFrameStream.Phase phase, float x, float y, float panX, float panY, float scale, float rotationDeg, long timestampNanos)` | Speist ein Trackpad-Gesten-Update ein (`DOWN` beginnt, `MOVE` aktualisiert, `UP` beendet). | `type`: Gestenart<br>`phase`: Phase<br>`x`: Fokuspunkt X in `Units`<br>`y`: Fokuspunkt Y in `Units`<br>`panX`: Verschiebung X in `Units`<br>`panY`: Verschiebung Y in `Units`<br>`scale`: relativer Zoomfaktor<br>`rotationDeg`: Rotation in Grad<br>`timestampNanos`: Zeitstempel | `false`, wenn Update/Ende ohne Beginn | – |
| `PointerFrameStream.PointerFrame drainFrame()` | Holt alle seit dem letzten Aufruf gesammelten Ereignisse als Frame ab. | – | Frame | – |
| `static TouchGestureRecognizer.TouchFrame toTouchFrame(PointerFrameStream.PointerFrame frame)` | Überführt die Touch-Kontakte eines `PointerFrame`s in ein `TouchGestureRecognizer.TouchFrame`. | `frame`: abgeholter Pointer-Frame | Touch-Frame für `TouchGestureRecognizer` | – |
| `List<TouchGestureRecognizer.GestureEvent> drainFrameTo(TouchGestureRecognizer recognizer)` | Holt den nächsten Frame ab und wertet seine Touch-Ereignisse direkt im `TouchGestureRecognizer` aus. | `recognizer`: Multi-Touch-Gestenerkenner | erkannte Gestenereignisse dieses Frames | – |
| `int touchCount()` | Anzahl aktiver Touch-Kontakte. | – | Anzahl | – |
| `int rejectedContacts()` | Anzahl wegen des Kontaktlimits verworfener Finger. | – | Anzahl | – |
| `void cancelAll(long timestampNanos)` | Bricht alle Kontakte und Gesten ab (z. B. Fokusverlust) und erzeugt `CANCEL`-Ereignisse. | `timestampNanos`: Zeitstempel | – | – |

## `PointerFrameStream.GestureEvent`

```text
static final record PointerFrameStream.GestureEvent
```

Normalisierte Trackpad-Geste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gestureId` | `long` | eindeutige ID der Geste |
| `type` | `PointerFrameStream.GestureType` | Gestenart |
| `phase` | `PointerFrameStream.Phase` | `DOWN` (Beginn), `MOVE`, `UP` (Ende) |
| `logicalX` | `float` | logisches X des Fokuspunkts |
| `logicalY` | `float` | logisches Y des Fokuspunkts |
| `panX` | `float` | Verschiebung X in logischen Einheiten |
| `panY` | `float` | Verschiebung Y in logischen Einheiten |
| `scale` | `float` | relativer Zoomfaktor dieses Updates |
| `rotationDeg` | `float` | Rotation dieses Updates in Grad |
| `timestampNanos` | `long` | Zeitstempel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GestureEvent(long gestureId, PointerFrameStream.GestureType type, PointerFrameStream.Phase phase, float logicalX, float logicalY, float panX, float panY, float scale, float rotationDeg, long timestampNanos)` | – | `gestureId`<br>`type`<br>`phase`<br>`logicalX`<br>`logicalY`<br>`panX`<br>`panY`<br>`scale`<br>`rotationDeg`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long gestureId()` | – | – | – | – |
| `PointerFrameStream.GestureType type()` | – | – | – | – |
| `PointerFrameStream.Phase phase()` | – | – | – | – |
| `float logicalX()` | – | – | – | – |
| `float logicalY()` | – | – | – | – |
| `float panX()` | – | – | – | – |
| `float panY()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `float rotationDeg()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `PointerFrameStream.GestureType`

```text
static final enum PointerFrameStream.GestureType
```

Art einer Trackpad-Geste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PAN` | Zwei-Finger-Verschieben/Scrollen. |
| `PINCH` | Zoomen per Pinch. |
| `ROTATE` | Rotieren. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointerFrameStream.GestureType[] values()` | – | – | – | – |
| `static PointerFrameStream.GestureType valueOf(String name)` | – | `name` | – | – |
