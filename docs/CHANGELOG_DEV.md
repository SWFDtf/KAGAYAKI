# KAGAYAKI — Entwicklungs-Changelog

Dieses Dokument protokolliert chronologisch abgeschlossene Teilmodule, Architektur-Änderungen und Meilensteine von **KAGAYAKI** (`de.swfdtf`, Repository: `https://github.com/SWFDtf/KAGAYAKI`).

---

## [P0-Welle 10] Shaping, ICU-MessageFormat, BiDi, MSDF, Subsetting, XLIFF (#2622–#2627)

* **Keine neuen Pakete, keine neuen Abhängigkeiten**: neue Typen in `de.swfdtf.graphics`, `de.swfdtf.parser` und `de.swfdtf.tools` (Architektur-Matrix unverändert; `tools` nutzt zusätzlich `graphics.OpenTypeFontFile`/`OpenTypeFontBuilder` und `parser.CldrPluralRules`, XML über das JDK-Modul `java.xml`). Kontexte ergänzt: [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [parser](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md), [tools](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Testschriften werden prozedural erzeugt (`OpenTypeFontBuilder`), es wird nichts heruntergeladen.
* **OpenType-Shaping-Pipeline (`#2622`)**: `OpenTypeFontFile` (reiner Java-Parser: `cmap` 4/12, `hmtx`, `glyf`/`loca` inkl. Composites, `GDEF`, `GSUB` 1/4, `GPOS` 2/4/6, Extension-Lookups, `kern`), `OpenTypeFontBuilder` (deterministischer TrueType-Schreiber inkl. GSUB/GPOS/GDEF), SPI `TextShaper` (HarfBuzz-Modell: Glyph-ID, Cluster, Vorschub, Offsets, visuelle Reihenfolge), Referenz `OpenTypeShaper` (Latein: Ligaturen/Kerning/Mark-Attachment; Arabisch: Joining-Analyse → `isol`/`init`/`medi`/`fina`, `rlig`, RTL; Devanagari `dev2`: Silben, Reph, Halbformen, `akhn`, Prä-Basis-Matra, `abvm`) und Fassade `HarfBuzzTextShaper` (LWJGL-HarfBuzz nur per Klassenpfad-Erkennung, Delegation an austauschbares Backend). Beleg: `WaveP0W10ShapingTest` (Cluster-IDs und GPOS-Offsets für Latein, Arabisch, Devanagari). **Vereinfachung:** keine kontextuellen Lookups (GSUB 5/6/8, GPOS 7/8), kein Thai/Khmer-Shaper; Erwartungswerte nach HarfBuzz-Semantik hergeleitet, nicht gegen libharfbuzz gegengeprüft.
* **ICU-MessageFormat- & CLDR-AST-Compiler (`#2623`)**: `CldrPluralRules` (CLDR-44-Kardinal-/Ordinalregeln für `en de pl ru ar ja zh fr ga cy he vi` + `es it pt nl ko`, aus Regelsyntax in einen AST `Or`/`And`/`Relation` kompiliert, Operanden `n i v w f t e`) und `IcuMessageCompiler` (verschachtelte `plural`/`selectordinal` mit `offset:`, `=n`, `#`; `select`; `number`/`date`/`time` mit Stilen und Skeletons; Apostroph-Quoting; `CompiledMessage` mit Argument-Typsignatur und Typprüfung; `compileAll` für Build-Validierung). Beleg: `IcuMessageCompilerTest` — 0 Abweichungen über 12 Sprachfamilien (alle Ganzzahlen 0–10.000 + 5.000 Dezimalzahlen gegen unabhängig formulierte CLDR-Referenz, CLDR-Beispielwerte, formatierte Ausgaben). **Vereinfachung:** keine ICU4J-Gegenprobe (keine Abhängigkeit), kein JVM-Bytecode, sondern vorab validierter Knotenbaum; Zahlen-/Datumsformate aus den JDK-CLDR-Daten.
* **UAX-#9-BiDi-Engine (`#2624`)**: `UnicodeBidiAlgorithm` mit P2/P3, X1–X10 (inkl. `LRI`/`RLI`/`FSI`/`PDI`, Überlaufzähler, Tiefe 125), W1–W7, BD16/N0-Klammerpaaren (inkl. kanonischer Äquivalente und NSM-nach-Klammer-Regel), N1/N2, I1/I2, L1, L2 sowie Läufern für `BidiTest.txt`/`BidiCharacterTest.txt` im Originalformat. Beleg: `UnicodeBidiAlgorithmTest` — Vektoren im Originalformat, differenziell gegen `java.text.Bidi` 29.999/30.000 (99,997 %; die eine Abweichung ist die NSM-nach-Klammer-Regel, die die JDK-ICU-Version nicht umsetzt). **Offen:** die offiziellen Unicode-Dateien liegen nicht im Repository; der Test läuft sie automatisch, sobald sie unter `src/test/resources/unicode/` abgelegt werden.
* **MSDF/MTSDF-Glyphen-Pipeline (`#2625`)**: `MsdfGlyphGenerator` (Kanten aus `glyf`-Umrissen, `edgeColoringSimple`, Pseudo-Distanzen, Clash-Fehlerkorrektur, MTSDF-Alpha, `RGBA16F`-Quantisierung, `RGBA8`-Upload, GLSL-3.30-Shader mit Outline und Drop-Shadow) und Messung `measureEdgeError` gegen die exakte Vektor-Referenz. Beleg: `MsdfGlyphGeneratorTest` — 8-fache Vergrößerung (32-px-Atlas → 256 px): Kantenverschiebung RMS 0,004–0,03 % der Em-Größe (< 1,2 %), Coverage-RMS im Kantenband 0,14–0,66 % für eckige Glyphen, MSDF schlägt Einkanal-SDF an spitzen Ecken. **Offen/Vorbehalt:** GPU-Textzeit < 0,4 ms ist headless nicht messbar; beim Ring „O“ (kleiner Krümmungsradius) liegt der Coverage-RMS bei 4,8 % — die 1,2 % gelten dort nur in der Lesart „Kantenverschiebung relativ zur Em-Größe“.
* **Deterministisches Font-Subsetting (`#2626`)**: `FontSubsetterService` sammelt Codepoints aus `.vjava`, `tl/` und Projekt-JSON (ohne `saves/`/`build/`/`dist/`) plus `DEFAULT_UI_CHARSET`, nummeriert Glyphen kompakt neu (Composite-Komponenten inklusive) und schreibt `cmap`/`glyf`/`loca`/`hmtx`/`hhea`/`maxp`/`head`/`post` neu; `subsetProjectFonts` legt die Ausgaben in ein Staging-Verzeichnis. Beleg: `FontSubsetterServiceTest` — prozedurale CJK-Schrift (6.210 Glyphen, 825 KB) auf die Demo-Codepoints: 124 Glyphen, 17 KB (−97,9 %), 100 % Coverage mit identischen Umrissen, bitidentisch reproduzierbar, von STB TrueType lesbar. **Vereinfachung:** Demo enthält keine echte CJK-Schrift; Layout-Tabellen (`GSUB`/`GPOS`/`GDEF`/`kern`) werden verworfen, CFF-`.otf` unverändert übernommen; noch nicht automatisch in `StandaloneBuilder` eingehängt.
* **XLIFF-2.1-Brücke (`#2627`)**: `Xliff21Bridge` exportiert Dialogzeilen und Menüoptionen mit Kontext-Notes (Sprecher, Label, Datei:Zeile), Segment-Status (`initial`/`translated`/`reviewed`/`final`) und Inline-Tag-Schutz (`<pc>` für gepaarte Tags wie `{color=…}…{/color}`, `<ph>` für `{w}`, `{w=0.5}`, `[var]`, ungepaarte oder gekreuzte Tags; Originaltext in `<originalData>`), importiert `ph`/`pc`/`sc`/`ec` zurück (unbekannte `dataRef`s und DOCTYPE werden abgelehnt) und erzeugt `translate <sprache> strings:`-Blöcke. Beleg: `Xliff21BridgeTest` — Round-Trip Demo-Projekt + Sonderfälle über ein simuliertes CAT-Werkzeug (Text ersetzt, Platzhalter umgestellt, Status gesetzt, neu serialisiert) erhält alle Tags bitidentisch.

---

## [P0-Welle 9b] Restziele #3423, #3625, #1027, #2427, #1822

* **Keine neuen Pakete, keine neuen Abhängigkeiten**; `#1827` bleibt bewusst zurückgestellt. Betroffene Kontexte: [ecs](../src/main/java/de/swfdtf/ecs/AGENT_CONTEXT.md), [physics](../src/main/java/de/swfdtf/physics/AGENT_CONTEXT.md), [core](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md), [platform](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md), [ui](../src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md). `ZIELE.md` unverändert.
* **ECS-Iteration (`#3423`)**: neue Heap-`float[]`-SoA-Spalten je Chunk (`EcsWorld.floatComponent(name, floatCount)`, `ComponentType.floatColumn()`/`floatCount()`, `ArchetypeChunk.floatColumn(type)`); sie zählen weiter zum 16-KiB-Chunk-Budget, `getFloat`/`setFloat` und Strukturänderungen (Archetyp-Wechsel, Despawn-Swap) bedienen beide Speicherarten. Beleg: `ArchetypeChunkLayoutTest.iteratesMillionFloatColumnEntitiesBelowOnePointTwoMillisecondsWithoutAllocation` — 1 Mio. Position/Velocity-Entities single-threaded, bester von 100 Läufen nach 60 Warmup-Läufen < 1,2 ms (gemessen 0,80–0,94 ms, Median 0,92–1,37 ms) bei exakt 0 Byte Heap-Allokation (`ThreadMXBean`). **Ehrlich:** Der Off-Heap-Direct-Buffer-Pfad bleibt bei ≈ 1,9 ms; das Kriterium ist nur über die Heap-Spalten erfüllt.
* **Stapelstabilität ab Spawn (`#3625`)**: `PhysicsWorld` schätzt die Normalimpulse neu entstandener Manifolds aus dem getragenen Gewicht (Körper von oben nach unten, Last gleichmäßig auf Auflage-Manifolds mit Normale steiler als 45°, `Last · |g| · dt` je Manifold) — ein Kontakt-Warmstart beim Spawn statt eines mehrere Ticks langen Einsackens. Beleg: `ContactSolverStackTest` — 20er-Box-Turm, 8 Velocity-Iterationen, 600 Ticks, Drift gemessen **ab Spawn-Pose** ≈ 0,0000 mm < 2 mm. **Ehrlich:** Ein Turm mit ±10 mm seitlichem Versatz bleibt instabil (nicht Teil des Kriteriums, kein Test).
* **Linux-x64-Gegenprobe (`#1027`)**: neuer Workflow `.github/workflows/ci.yml` (ubuntu-latest, Temurin JDK 21, zuerst isoliert `KagayakiMath2DTest`, danach `check javadoc test e2eTest`, Testberichte als Artefakt); `static.yml` unverändert. **Offen:** lokal nicht ausführbar — Push und Auswertung des CI-Laufs stehen aus.
* **Barrierefreiheits-Durchlauf (`#2427`)**: `on_interact` hängt an der Aktion `Interact` (Standard `E`, umbelegbar) in `GameRuntimeCoordinator`; die Weiter-Taste (Leertaste/Enter) löst im Spiel nicht mehr zusätzlich das fokussierte Widget aus — `ScreenManager.suppressWidgetKeyPress(int)` nimmt die Flanke für einen Frame aus dem Widget-Dispatch (Screen-Tastenbelegungen bleiben, die Taste wirkt also mit Fokus genauso wie ohne) (vorher schrieb ein Copilot-`ADVANCE` bei fokussiertem „Q.Save“ den Quick-Slot ein zweites Mal, Q.Load landete dadurch eine Zeile zu weit). `platform.GlfwPointerBridge` speist die GLFW-Mausereignisse des `InputManager` (neu: `RawPointerListener`, `completeFrameInput()`) in eine `PointerFrameStream`; `EngineApplication` installiert sie per Reflexion (kein `core → platform`-Import). Beleg: `P0W9bAccessibilityFullCoverageE2eTest` (Fixtures `e2e/p0w9b/*`), ausschließlich über Bus-Ereignisse: eingebautes Hauptmenü mit allen Untermenüs, „Weiter“ (lädt den neuesten Spielstand = Auto-Save am Auswahlmenü), Laden, „Beenden“; Schnellmenü vollständig (Verlauf, Einstellungen, Auto, Skip, Q.Save/Q.Load, Zurück, Speichern mit Überschreib-Bestätigung, Auswahl überspringen); Auswahlmenü per Switch; Kapitelauswahl, Codex, Beziehungen, Zitatebuch und „Beenden“ über ein `.vjava`-Hauptmenü; alle sechs Arena-Fixtures der E2E-Projekte (Eye-Gaze, Sprach-Halten, Truhe per „untersuchen“ → `E`); alle vier Arena-Vorlagen (`FULL_DEMO`, `ACTION_ADVENTURE_2D`, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB`); beide Demo-Arenen („Schneewittchen“, Waldflucht und Sammelsequenz) vom Hauptmenü bis zum Skriptende. Die Fixture- und Vorlagenlisten werden aus dem Dateisystem abgeleitet, neue Arenen lassen den Test scheitern. `GlfwPointerBridgeTest` deckt die Brücke ab. **Ehrlich:** Headless haben Sprites die Platzhaltergröße 600×960 (keine GL-Textur); in `FULL_DEMO`, `ACTION_ADVENTURE_2D` und der Demo-Sammelsequenz überlappen die Hitboxen daher schon beim Betreten, diese Arenen werden ohne echte Laufstrecke gelöst. Gelaufen wird in den sechs Fixtures, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB` und der Demo-Waldflucht.
* **WPT-Flexbox-Port (`#1822`)**: `WptFlexboxAlignContentPortTest` — 120 wörtlich übernommene `checkLayout('.flexbox div')`-Erwartungen (`data-expected-width/-height`, `data-offset-x/-y`, Toleranz 0,5 px) aus `css/css-flexbox/align-content-horiz-001a.html` (54, vollständig), `align-content-vert-001a.html` (54, vollständig) und `align-content-horiz-002.html` (12: Gruppen „default“ und `flex-start`, `wrap-reverse`), alle bestanden ohne Solver-Änderung. BSD-3-Hinweis der WPT im Dateikopf; übernommen sind nur Zahlenwerte. Container-Herkunft folgt dem Dokumentfluss der Quelle (Body-Margin 8 px, Float- bzw. Blockfluss). **Ehrlich:** Die Fälle decken `align-content` (alle Werte inkl. `start`/`end`/`space-evenly`), `wrap`/`wrap-reverse`, Zeilen und Spalten sowie Stretch auto-großer Elemente ab; `order`, `baseline`, `auto`-Margins und Writing-Modes unterstützt der Solver weiterhin nicht.

---

## [P0-Welle 9] Flexbox/Grid, Signals, virtuelle Listen, Accessibility (#1822–#1827)

* **Keine neuen Pakete**: neue Typen in `de.swfdtf.ui` bzw. `de.swfdtf.state` (Architektur-Matrix unverändert; `ui` nutzt zusätzlich `core.AccessibilityInputBus` und die neuen `state`-Signals); [ui/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md) und [state/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/state/AGENT_CONTEXT.md) ergänzt. Keine neuen Abhängigkeiten. Bestehende Container/Screens bleiben unverändert; `ScreenAstBuilder` kennt zusätzlich `flexbox`, `cssgrid` und den Kind-Block `transition:` (Parser unverändert), `Screen` erhält `getSpringTransitions()`.
* **CSS-Flexbox-Engine (`#1822`)**: `FlexLayoutSolver` (CSS Flexbox Level 1, Kap. 9) mit `flex-direction`, `flex-wrap` inkl. `wrap-reverse`, `justify-content`, `align-items`/`align-self`, `align-content`, `flex-grow`/`-shrink`/`-basis` (Freeze-Schleife mit Min/Max-Verletzungen, Faktorsumme < 1, `min-width: auto`), Gaps, Margins; Pass 1 Flex-Basis/hypothetische Größen/intrinsische Containergröße, Pass 2 flexible Längen, Neumessung der Quergröße aus der aufgelösten Hauptgröße, Ausrichtung. Container `FlexBox`. Beleg: `FlexLayoutSolverTest` — 120 Element-Assertions im Stil von WPT-`checkLayout` (Offset/Breite/Höhe, Toleranz 0,5 px), alle bestanden; plus `.vjava`-`flexbox`-Screen. **Ehrlich:** Die 60 Grundfälle sind den WPT-`css-flexbox`-Themen nachgebildet und von Hand nachgerechnet, nicht wörtlich aus WPT-Dateien portiert; die zweite Hälfte sind deren transponierte (Spalten-)Varianten. Nicht unterstützt: `order`, `baseline`, `auto`-Margins, Writing-Modes.
* **CSS-Grid-Engine (`#1823`)**: `GridLayoutSolver` mit `px`/`%`/`fr`/`auto`/`minmax()`/`repeat(n)`/`repeat(auto-fill)`, impliziten Tracks (`grid-auto-rows/-columns`), `grid-template-areas` (Rechteck-Validierung), `grid-column`/`grid-row` mit `span`, dünn besetzter Auto-Platzierung; Track-Sizing Initialisieren → intrinsisch (Einzel-/Mehrfach-Spans) → Maximieren → `fr` (iterativ) → `auto`-Stretch; Spalten vor Zeilen (Höhe-für-Breite). Container `CssGridBox`, `.vjava`: `cssgrid columns "150px 1fr" rows "60px 1fr" areas "head head | side main"` mit Kind-Properties `grid_area`/`grid_column`/`grid_row`. Beleg: `GridLayoutSolverTest` (handgerechnete Fälle; 50 generierte komplexe Spezifikationen liefern bitgleiche `Rect2f`-Bounds in frischem Solver/umgekehrter Reihenfolge, schlechtester Median je Layout-Pass ≈ 0,013 ms < 0,3 ms). Vereinfacht: `min-/max-content` = `auto`, keine benannten Linien, kein `dense`, nur `stretch`.
* **Reaktive Signals & MVVM-Binding (`#1824`)**: `SignalGraph` (DAG per Konstruktion, Min-Heap nach topologischem Index, glitch-frei, Early Cutoff, `batch`), `SignalNode`, `UiSignal`, `ComputedSignal` (allokationsfreie `Computation` über vorab allokiertes Eingabe-Array), `SignalBinding`, `SignalStateStore` (State-Pfade → Signale) und in `ui` `UiSignalBindings` (`alpha`, `visible`, `enabled`, Breite, `Bar`-Wert, Text). Beleg: `UiSignalBindingsTest` (Änderung von `player.hp` aktualisiert nur Spieler-Balken/Warnung, Gegner-Binding feuert nie und wird nie neu berechnet; 2 × 100.000 `StateStore.set` mit vorab geboxten Werten → 0 Byte Heap-Allokation, Minimum über 5 Messrunden per `ThreadMXBean`) und `SignalGraphTest` (Diamant ohne Glitch, Cutoff, Batch, Restore).
* **Virtualisierte Liste (`#1825`)**: `FenwickTree` (Update/Präfixsumme/Offset-Suche in `O(log n)`) und `VirtualScrollView` mit festem Widget-Pool, Fenstercache (nur neu sichtbare Zeilen werden gebunden), Höhenänderung je Zeile in `O(log n)`, Scissor-Rendering und Mausrad. Beleg: `VirtualScrollViewTest` (100.000 Zeilen 18–80 px, kompletter Durchlauf in 2.722 Frames: Layout Median ≈ 0,004 ms, p99 ≈ 0,007 ms < 0,5 ms, Frame ≈ 0,007 ms ≪ 8,33 ms für 120 FPS; Pool bleibt fest; Fenster/Positionen gegen Präfixsummen geprüft). **Ehrlich:** gemessen wird headless nur der UI-Anteil (Layout + Update), kein GPU-Rendering.
* **Federphysik-Transitions (`#1826`)**: `SpringTransitionEngine` mit Zuständen `normal`/`hover`/`pressed`/`focused`/`disabled` (aus den `UiNode`-Flags), gedämpften Federn (`stiffness`, `damping`, `mass`), RK4 in festen Teilschritten von 1/720 s plus unverbindlichem RK4-Rest-Teilschritt für die Anzeige; `alpha` wird direkt angewandt, `scale`/`offset_x`/`offset_y`/frei benannte Werte über `value(node, property)`. `.vjava`: Kind-Block `transition:` mit Unterblöcken je Zustand. Beleg: `SpringTransitionEngineTest` (vier Federkonfigurationen, 30/60/144 Hz gegeneinander und gegen die analytische Lösung: max. Abweichung ≈ 3,6·10⁻⁷ px < 10⁻⁴ px; 97 Hz ebenfalls; `.vjava`-Block wird geparst und vom Screen fortgeschrieben). Renderer werten `scale`/`offset_*` noch nicht aus.
* **Accessibility-Tree-Brücke (`#1827`)**: `PlatformAccessibilityBridge` (Diff-Synchronisation der sichtbaren Screens, stabile Knoten-IDs, Layout-Container flachgeklopft, Fokus, Live-Regionen, explizite Ansagen, Plattform-Aktionen `PRESS`/`INCREMENT`/`DECREMENT`/`FOCUS` → `AccessibilityInputBus` bzw. Tastenereignisse), `AccessibilityRole`, `AccessibilityNode`, SPI `AccessibilityBackend` und `NativeAccessibilityBackends` (`MacOsBackend` mit `AXRole`/`AXValue`/`AXFocusedUIElementChanged`/`AXAnnouncementRequested`, `WindowsUiaBackend` mit UIA-ControlType-IDs/`LiveSetting`/Ereignissen 20005/20024/20035, `LinuxAtSpiBackend` mit AT-SPI-Rollen/`object:announcement`). Beleg: `PlatformAccessibilityBridgeTest` (parametrisiert über alle drei Backends: Rollen, Werte, Fokus-Ereignisse, Wertänderung per Plattform-Aktion, Live-Region- und Ansage-Priorität, keine Ereignisse bei unverändertem Baum, `PRESS` über den Bus aktiviert den Button, Entfernen leert den Plattform-Baum). **Offen:** Es gibt keine native Anbindung (kein JNI/FFM, Java 21 ohne Preview); die Backends sind headless Referenzen mit austauschbarem `NativeSink`, und es liefen keine Tests gegen echtes VoiceOver/NVDA/Orca auf drei Betriebssystemen — das Akzeptanzkriterium ist damit nicht erfüllt.

---

## [P0-Welle 8] Input-Layer, Input-Ringpuffer, HID-/Touch-/IMU-SPI (#2422–#2427)

* **Keine neuen Pakete**: neue Typen in `de.swfdtf.core` bzw. `de.swfdtf.platform` (Architektur-Matrix unverändert, `platform` nutzt nur `java.base`); [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) und [platform/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md) ergänzt. Keine neuen Abhängigkeiten.
* **Hierarchische Action-Set- und Layer-Stack-Engine (`#2422`)**: `InputActionContext` (sealed), `InputActionSet` (durchlässig oder blockierend), `InputActionLayer` (additiv über einem Eltern-Set) und `InputActionStack` mit deterministischer Auflösung (Priorität, Push-/Aktivierungsreihenfolge, Überschattung je Aktion, Consume-Semantik je Steuerelement, Flanken `justPressed`/`justReleased`) und `ControlReader` über Map oder `InputManager`. Beleg: `InputActionStackTest` (aktiver `AimingLayer` überschattet nur `Trigger` und `Look`, `Pause`/`Move`/`Jump` kommen weiter vom Basis-Set `Gameplay`; Fahrzeug/UI verbrauchen RT bzw. A, blockierender Dialog lässt nichts durch). Das bestehende `InputPriorityStack`/`KeybindingRemapper`-Routing bleibt unverändert.
* **Bit-gepackter Input-Ringpuffer (`#2423`)**: `InputFrameSnapshot` (Tick, 64-Bit-Maske, 16-Bit-quantisierte Achsen, CRC32, Binärformat) und `InputSnapshotRingBuffer` (64 Ticks, Struktur-von-Arrays, allokationsfreies `record`, Serialisierung `KIRB` mit CRC-Prüfung je Snapshot), befüllt pro Simulations-Tick statt pro Render-Frame. Beleg: `InputSnapshotRingBufferTest` (1.000-Tick-Simulation: Neuberechnung aus deserialisierten Snapshots → 0 Bit Abweichung über alle XXH3-Zustands-Hashes; Rollback aus dem bei Tick 700 serialisierten Ring über 64 Ticks hash-identisch; jeder einzelne Bit-Flip eines Snapshots erkannt; < 4 KiB Allokation für 100.000 `record`-Aufrufe).
* **HID-Transport-SPI (`#2424`)**: `HidTransportService`, `HidDevice`, `HidDeviceInfo`, `HidNativeArena` (Arena-Semantik: Segmente gemeinsam freigegeben, danach unzugänglich, Leck-Bilanz), `HidReportDescriptor` (Report-Deskriptor-Parser in reinem Java inkl. Push/Pop, Report-Längen, Feldextraktion mit Vorzeichen) und die headless Referenz `SimulatedHidTransportService`. **Vereinfachung:** `java.lang.foreign` ist in Java 21 Preview und das Projekt baut ohne `--enable-preview` — es gibt daher noch keine hidapi-Anbindung; „nativer“ Speicher sind Direct-Buffer. Beleg: `HidTransportServiceTest` (gemocktes Handle liest 64-Byte-Reports, Overhead bester Lauf ≈ 0,0001 ms je Report, Assertion < 0,1 ms; nach `close()` 0 Bytes lebender Arena-Speicher, prozessweite Bilanz unverändert, Zugriffe werfen; Output-/Feature-Reports; blockierendes Lesen mit Timeout).
* **Unified Multi-Pointer- & Touch-Pipeline v2 (`#2425`)**: `PointerFrameStream` vereinheitlicht Maus (eine persistente ID), Touch (bis 10 Finger, 11. wird verworfen, verlorenes `UP` → `CANCEL`), Stift (Druck, Tilt, Hover → Kontakt mit gleicher ID) und Trackpad-Gesten (`PAN`/`PINCH`/`ROTATE`); sitzungsweit eindeutige, nie recycelte `pointerId`s; Rückrechnung Punkte/Pixel → Framebuffer (HiDPI) → Letterbox-Viewport → logisch. Beleg: `PointerFrameStreamTest` (simulierte 5-Finger-Sequenz mit recycelten nativen IDs: alle 7 `DOWN`, 152 `MOVE`, 7 `UP` verlustfrei, Lebenszyklen `DOWN → MOVE* → UP`, keine ID-Kollision, identische logische Koordinaten für Content-Scale 1,0/1,25/1,5/2,0/2,625/3,0 in Punkt- und Pixel-Eingabe). Die Pipeline ist noch nicht an GLFW angebunden (GLFW hat kein Touch); `InputManager` bleibt unverändert zuständig für Desktop-Maus.
* **6-DoF-IMU-Fusion (`#2426`)**: `ImuFusionEstimator` — Madgwick-Gradientenabstieg (IMU-Variante) auf JOML-`Quaternionf`, Initialisierung aus der Beschleunigung, Gyro-Bias-Schätzung bei erkanntem Stillstand (schnelle, dann langsame Zeitkonstante; kompensiert auch die Gierachse), stetig adaptive Korrekturverstärkung bei großem Schwerkraftfehler im Stillstand, Welt- und Player-Space (`recenter`). Beleg: `ImuFusionEstimatorTest` (simulierte 200-Hz-IMU mit Bias 0,02/−0,015/0,012 rad/s und Rauschen: stationäre Abweichung über 60 s nach 0,5 s Einschwingen ≈ 0,22° < 0,3°; physische 90°-Neigung 150 ms nach Ende ≈ 0,15° < 1°; 90°-Fehlausrichtung konvergiert in ≈ 115 ms auf < 1°). Die Werte stammen aus Simulation, nicht von echter Hardware.
* **Barrierefreiheits-Input-SPI (`#2427`)**: `AccessibilityInputBus` mit `VirtualAction`s (`TAP`/`PRESS`/`RELEASE`, referenzgezählt über mehrere Quellen), `VirtualActionSource` (`SWITCH`, `EYE_GAZE`, `COPILOT`, `VOICE`, `SCRIPTED`) und den Referenzquellen `VirtualActionSources.Queued`, `SwitchScanning`, `EyeGazeDwell`, `VoiceCommands`. Der Bus speist ein virtuelles Gamepad (Slot 15; neu `InputManager.setVirtualGamepadSlot`, damit `pollGamepads()` den Slot nicht trennt) und die Standardtasten ein; `EngineApplication.stepOnce` pumpt ihn, wenn er als Dienst registriert ist. Beleg: `P0W8AccessibilityInputBusE2eTest` (neues Fixture `e2e/p0w8/a11y_bus`; headless, ausschließlich über Bus-Ereignisse: Hauptmenü → Laden, Galerie, Musikraum, Endings, Achievements, Einstellungen, Steuerung, About jeweils öffnen/schließen per Sprache, Start, Dialog per Copilot, Auswahlmenü per Switch-Scanning, Arena-Lauf zur Truhe per Eye-Gaze bis zur Kollisions-Szene, Dialoge bis Skriptende, Hauptmenü per Sprache) und `AccessibilityInputBusTest`. „Beenden“ und `on_interact` (wird von `GameRuntimeCoordinator` bisher nicht mit `E` verdrahtet) sind nicht Teil des Durchlaufs.

---

## [P0-Welle 7] LSP, CST-Parser, inkrementelles Reparsing, KIR (#5222–#5227)

* **Neues Paket `de.swfdtf.lsp`** (darf nur `de.swfdtf.parser` nutzen; Architektur-Matrix in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest` und `F12BuildComplianceE2eTest` ergänzt) mit [lsp/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/lsp/AGENT_CONTEXT.md); neue Typen in [parser/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md) und [tools/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Keine neuen Abhängigkeiten (kein LSP4J); neuer Gradle-Task `generateVJavaGrammar`.
* **vJava-Language-Server (`#5222`)**: `VJavaLanguageServer` spricht LSP 3.17 über JSON-RPC 2.0 mit `Content-Length`-Framing (`JsonRpcConnection`, Gson) und der Transport-SPI `LspTransport` (stdio, TCP-Socket `--socket`/`--connect`, beliebige Streams). Lebenszyklus nach Spezifikation (`-32002` vor `initialize`, `-32600` nach `shutdown`/bei zweitem `initialize`, `exit` → Exit-Code 0 bzw. 1, `-32601`/`-32700`), Capability-Aushandlung (UTF-16, Workspace-Folder nur bei Client-Unterstützung, hierarchische vs. flache Dokumentsymbole, versionierte Diagnosen), inkrementelle Textsynchronisation, `publishDiagnostics`, `documentSymbol`, Workspace-Folder-Verwaltung inkl. Indizierung von `.vjava`-Dateien. Beleg: `LspLifecycleTest` (Initialize, DidOpen mit Typfehler → `publishDiagnostics`, DidChange behebt ihn, Folder-Wechsel, Shutdown → `result: null`, Exit → 0; Exit ohne Shutdown → 1; derselbe Ablauf über einen Loopback-Socket).
* **Fehlertoleranter CST-Parser (`#5223`)**: `VJavaCstParser` erzeugt einen verlustfreien Concrete-Syntax-Tree mit Trivia (Whitespace, Zeilenumbrüche, `#`/`//`-Kommentare) und `ERROR`-Knoten/`ERROR_TOKEN`s (offene Strings/Java-Blöcke, fehlende Elemente als leere `ERROR`-Knoten); Anweisungen zeilen-/einrückungsbasiert, Ausdrücke per Pratt-Parser. Beleg: `VJavaCstParserTest` — `print(parse(src)) == src` für alle 39 `.vjava`-Dateien des Repos plus drei Kernsprach-Programme und für 500 deterministisch zerstörte Varianten (Einfügen von `"`, `@->{`, Einrückung, Löschen, Abschneiden …); gültige Korpusdateien bleiben fehlerknotenfrei, halbfertiger Code bleibt über die Fassaden analysierbar. Laufzeit und Linter nutzen weiterhin `VJavaLexer`/`VJavaParser`.
* **Inkrementelles Reparsing per Red-Green-Tree (`#5224`)**: unveränderliche `GreenNode`/`GreenToken` (positionsfrei, Identität = Sharing), Red-Fassaden `SyntaxNode`/`SyntaxToken` mit Elternzeigern und lazy Kindern, `GreenNodeCache` interniert Token und Knoten mit ≤ 3 Kindern. `VJavaCstParser.reparse` lext/parst nur den Bereich zwischen den benachbarten Top-Level-Ankern und übernimmt alle übrigen Wurzelkinder; Java-Block-Öffnungen o. Ä. fallen auf einen Vollparse zurück. Beleg: `GreenNodeCacheTest` — 10.000-Zeilen-Datei, Einzelzeichen-Edit: bester von 50 Läufen < 1 ms (gemessen ≈ 0,08 ms, Mittel ≈ 0,12 ms; Vollparse ≈ 20 ms), neu geparster Bereich 177 Zeichen, > 99 % aller Elemente und Knoten geteilt (< 200 neue Elemente); neu geparster Bereich unabhängig von der Dateigröße; 400 zufällige Edit-Folgen liefern exakt den Baum eines Vollparse. Die Zeit hängt noch linear (aber nur additiv) von der Zahl der Wurzelkinder ab (Offset-Scan).
* **Analyse-Datenbank (`#5225`)**: `AnalysisDatabase` (Salsa-artig) mit revisionierten Eingaben, memoisierten Abfragen `PARSE`, `MODULE_INDEX`, `MODULE_INTERFACE`, `SYMBOLS`, `TYPES`, `DIAGNOSTICS`, automatischer Abhängigkeitsaufzeichnung, lazy Invalidierung mit Early Cutoff (`BACKDATED`) und Query-Trace. Typabfragen prüfen gegen die Schnittstellen der transitiven Importe (Rümpfe vollständig annotierter Funktionen werden durch einen typgleichen Selbstaufruf ersetzt; unannotierte/`async`-Funktionen bleiben konservativ mit Rumpf Teil der Schnittstelle). Beleg: `AnalysisDatabaseTest` — Rumpfänderung in `game.math`: `MODULE_INTERFACE` wird `BACKDATED`, `TYPES` von `game.combat`/`game.ui` nur `VALIDATED` (keine Neuberechnung); Signaturänderung invalidiert und meldet `TYPE_MISMATCH`; Memoisierung pro Revision, Dateientfernung → `UNKNOWN_MODULE`.
* **Formale Grammatik als Single Source of Truth (`#5226`)**: `src/main/resources/de/swfdtf/parser/vjava.ungram` (ungrammar + Direktiven); `VJavaGrammarCodegen` erzeugt daraus `VJavaSyntaxKind`, die typisierten Fassaden `VJavaCstNodes`, `generated/vjava.tmLanguage.json` und `generated/tree-sitter-vjava/grammar.js` (`./gradlew generateVJavaGrammar`). Beleg: `VJavaGrammarCodegenTest` — Repository-Artefakte == Generatorlauf (sonst schlägt `./gradlew check` fehl), Drift in Grammatik oder generiertem Code wird erkannt, Laufzeit-Enum == Grammatik. Die Tree-sitter-Grammatik benötigt für Einrückung/Java-Blöcke einen externen Scanner, der nicht Teil des Repos ist (Datei wird erzeugt, aber nicht mit der Tree-sitter-CLI kompiliert); die bestehende Plugin-/`TextMateGrammarGenerator`-Grammatik bleibt unverändert.
* **Kompilier-IR KIR (`#5227`)**: `KagayakiIr` (in `tools`) baut auf `VJavaSsaIr` auf (erweitert um Quellanker `Value.pos()`/`Block.terminatorPos()`), mit getypten SSA-Werten, Basisblöcken in RPO, expliziten Kanten (Vorgängerlisten + Terminator-Ziele), Ankern an Instruktionen/Terminatoren, dokumentiertem Textformat (EBNF im Javadoc), Printer, Parser und Verifier. Beleg: `KagayakiIrTest` — verlustfreier Round-Trip `parse(print(m)) == m` und `print(parse(t)) == t` für alle 14 Funktionen der drei Testprogramme (inkl. Bytecode-Benchmark aus `#1026`) sowie für handgeschriebenes KIR mit Fremddatei-Ankern, `NaN`/`-Infinity`/`-0.0`; Parser-Fehler mit Zeilennummer, Verifier erkennt inkonsistente Kanten. KIR deckt wie der Bytecode-Compiler nur die skalare Teilsprache ab.

---

## [P0-Welle 6] vJava-Typsystem, ADTs, Module, Coroutines, Bytecode (#1022–#1027)

* **Keine neuen Pakete**: alle Typen in `de.swfdtf.parser` bzw. `de.swfdtf.math` (Architektur-Matrix unverändert); [parser/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md) und [math/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/math/AGENT_CONTEXT.md) ergänzt. Keine neuen Abhängigkeiten.
* **Getypte vJava-Kernsprache, strikt additiv**: `VJavaParser` erfasst neue Top-Level-Deklarationen (`module`, `import`, `from`, `export`, `pub`, `def`, `async def`, `record`, `struct`, `enum`, `sealed enum`, `let`, `var`) als `VJavaAst.CoreDeclaration` (neue 13. Komponente `coreDeclarations` von `ScriptFileAst`, alter 12-Argument-Konstruktor bleibt); diese Zeilen waren bisher Syntaxfehler, bestehende Skripte inkl. Demo sind unberührt. `VJavaCoreParser` (auf `VJavaLexer` aufbauend) erzeugt `VJavaCoreAst`; Diagnosen über `VJavaDiagnostic`.
* **Bidirektionales Typsystem & HM-Inferenz (`#1022`)**: `VJavaType` und `VJavaTypeChecker` (Algorithmus W mit Let-Ebenen, SCC-weise Generalisierung von Top-Level-Funktionen, Let-Polymorphie für lokale Lambdas, Prüfmodus für Lambdas/`if`/`match`, eingeschränkte Typvariablen für Operatoren, generische Records/Enums, Occurs-Check). Beleg: `VJavaTypeCheckerTest` (sieben fehlerhafte Programme → `TYPE_MISMATCH`; ohne Annotationen inferiert u. a. `compose: ((a) -> b, (c) -> a) -> (c) -> b`, `pairWith: (a) -> (b) -> Pair[a, b]`, `makeScaler: (Float) -> (Float) -> (Float) -> Float`, `map: (List[a], (a) -> b) -> List[b]`).
* **Algebraische Datentypen (`#1023`)**: `record` (unveränderlich), `struct` (veränderlich), parametrisierte Summen-`enum`s, `sealed enum` (erzwingt erschöpfendes `match`, sonst Warnung), verschachtelte Konstruktor-Muster; Laufzeitwerte `VJavaAdtValue` mit struktureller `equals`/`hashCode`; Ausführung über den neuen `VJavaCoreInterpreter`. `sealed` ist als Modifikator für Enums umgesetzt (keine Sealed-Interfaces mit Subtyping). Beleg: `VJavaAlgebraicDataTypesTest` (Parser-AST neben VN-Labels; `Some(Circle(Point(1, 2), 3.0))` zweimal erzeugt → gleich, gleicher Hash, als `HashMap`-Schlüssel nutzbar, `==` im Skript strukturell; Struct-Mutation, Record-Unveränderlichkeit).
* **Module & Sichtbarkeit (`#1024`)**: `VJavaModuleSystem` (Namensraum-Import mit Alias, selektiver Import mit Umbenennung, `pub`/`export`, qualifizierte Typen `gm.Vec`, Doppel-/Unbekannt-Diagnosen, topologische Ordnung). Beleg: `VJavaModuleSystemTest` (Zyklus `a -> b -> c -> a` und Selbstimport → `CYCLIC_MODULE_IMPORT`; privates Symbol per `from … import`, per Alias `gm.secret()` und unqualifiziert unzugänglich (`SYMBOL_NOT_EXPORTED`/`UNKNOWN_SYMBOL`); Module über drei Dateien bzw. in normalen `.vjava`-Skripten lauffähig).
* **Stackless Coroutines (`#1025`)**: `async def`/`await` werden in flache Op-Arrays übersetzt (`AWAIT` = Zustand der State-Machine; Frame = Programmzähler + Slot-Array), `CoroutineScheduler.update(dt)` setzt Coroutines in Spawn-Reihenfolge auf dem aufrufenden Thread fort (`await frame()`, `await sleep(s)`, `await kind()` mit sofortigem Start/Fortsetzen). `await` ist nur auf Statement-Ebene erlaubt (`AWAIT_POSITION`). Beleg: `CoroutineSchedulerTest` (1.000 Coroutines, exakte Trace-Reihenfolge je `update`; verschachtelte Awaits/Sleeps deterministisch; Fortsetzen aus beliebiger Aufruftiefe; ≤ 64 Byte Allokation pro Coroutine und `update` gemessen über `ThreadMXBean` — es bleiben geboxte `Float`-Zwischenwerte, daher „allokationsarm“, nicht allokationsfrei).
* **JVM-Bytecode-Compiler (`#1026`)**: `VJavaSsaIr` (SSA nach Braun et al. mit Trivial-Phi-Elimination), `VJavaClassWriter` (eigener Class-File-Writer v65 mit Konstantenpool und `StackMapTable`, da `java.lang.classfile` in Java 21 fehlt) und `VJavaBytecodeEmitter` (Phi-Auflösung als parallele Kopie über den Operandenstapel). Übersetzt nur die skalare Teilsprache (`Int`/`Float`/`Bool`, Arithmetik, Vergleiche, `&&`/`||`, `if`, `while`, Modulaufrufe); Strings/ADTs/Lambdas/Coroutines bleiben beim Interpreter (`UNSUPPORTED_BYTECODE`). Verifikation statt `ClassFile.of().verify(...)` durch Laden/Linken mit dem HotSpot-Verifier. Beleg: `VJavaBytecodeEmitterTest` (generierte Klasse verifiziert fehlerfrei, kaputter Bytecode → `VerifyError`; Ergebnisse identisch zum Interpreter inkl. NaN-Fällen; `fib(22)` bester von 7 Läufen ≈ 35× schneller als AST-Interpretation, Assertion ≥ 5×).
* **Deterministische 2D-Mathematik (`#1027`)**: `KagayakiMath2D` mit `Vec2`, `Mat3x2`, `Rotor2D`, `Kinematic2D`, Bézier/Catmull-Rom/Hermite-Kernen und eigenen fdlibm-Kernen `sin`/`cos`/`atan2` (keine FMA/Intrinsics; vermeidet auch die Hilfsarrays von `StrictMath` in Java 21). Beleg: `KagayakiMath2DTest` (Golden-Hash über 10.000 Schritte, ermittelt auf macOS ARM64; identisch in getrennten JVMs mit `-Xint`, C1-only und `-Xcomp`; < 1 KiB Allokation über 10.000 Schritte). Auf echter Linux-x64-Hardware wurde nicht ausgeführt (es gibt keinen CI-Testlauf); der fest eingetragene Golden-Hash lässt den Test dort fehlschlagen, falls die Bits abweichen.

---

## [P0-Welle 5] Plattform-SPI, RenderDevice, VFS, FrameDriver (#5422–#5427)

* **Neues Paket `de.swfdtf.platform`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md), Architektur-Matrix `platform → core` in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest`/`F12BuildComplianceE2eTest` ergänzt). Neue `core`-/`tools`-Typen in [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) bzw. [tools/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Keine neuen Abhängigkeiten.
* **Plattform-Dienste-SPI `PlatformServices` (`#5422`)**: bündelt `VirtualFileSystem` (`res://`/`user://`/`cache://`), `PlatformWindow`, `MonotonicClock`, `PlatformThreads` (`WorkerPlatformThreads` bzw. kooperativ `CooperativePlatformThreads`), `PlatformClipboard`, `RenderDevice`, `PlatformCapabilities` und `newFrameDriver()`. Getrennte Backends `DesktopPlatformServices`, `WebPlatformServices`, `AndroidPlatformServices`, `IosPlatformServices` (gemeinsame Basis `AbstractPlatformServices`), registriert über `PlatformServicesRegistry`/`PlatformServicesProvider` (inkl. `ServiceLoader`). Alle Backends sind headless Referenz-Implementierungen (`HeadlessPlatformWindow`, `InMemoryPlatformClipboard`, simulierter Web-Fetch); das echte GLFW-Fenster bleibt bei `EngineApplication`. Beleg: `PlatformServicesContractTest` (parametrisiert über alle vier registrierten Backends: Dateisystem, Fenster, Uhr, Clipboard, Threads, Fähigkeiten/Render-Gerät, Frame-Treiber).
* **Render-Geräte-Abstraktion `RenderDevice` (`#5423`)**: `RenderCommandBuffer` (Clear/Viewport/Scissor/Blend/DrawTriangles), `RenderTarget`, `RenderTargetFormat`, `RenderBlendMode`, `ShaderDialect` und die Backends `Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`. Die Backends laufen headless auf dem neuen `SoftwareRasterizer` (Top-Left-Regel, baryzentrische Interpolation, Premultiplied-Alpha) und bilden ihre API-Unterschiede nach (FP16-`mediump`-Fragmentfarben, kein `RGBA16F` auf GLES3/WebGL2, Texturlimits, Shader-Präambel); ein natives GPU-Backend fehlt noch. `RenderPipeline2D` ist nicht umgestellt. Beleg: `RenderDeviceParityTest` (Referenzszene 320×180 auf GL33 vs. GLES3 und WebGL2: 0 % der Pixel weichen um mehr als 1 LSB ab, ≈ 6,4 % um genau 1 LSB; Assertion < 1 % Pixel mit > 1 LSB Abweichung und mittlerer Kanalfehler < 1 %).
* **Virtuelles Dateisystem mit Mount-Schemata (`#5424`)**: `VirtualFileSystem` (Overlay-Vorrang, Pfadnormalisierung ohne `..`, Schreiben in den ersten beschreibbaren Mount), `VfsSource` mit `DirectoryVfsSource`, `InMemoryVfsSource`, `HttpVfsSource` (austauschbarer `Fetcher`, `HttpURLConnection`-Transport, Cache) und `de.swfdtf.tools.VpakVfsSource`; `VfsPlatformPaths` löst `user://`/`cache://` nach macOS-/Windows-/XDG-Konventionen bzw. Sandbox-Orten auf. Beleg: `VfsMountTest` (96-KiB-Datei byte-identisch aus Verzeichnis, `.vpak` und Mock-HTTP-Quelle; zusätzlich über einen echten lokalen `HttpServer`).
* **Laufzeit-Fähigkeitsmatrix `PlatformCapabilities` (`#5425`)**: unveränderlicher Record (`multithreading`, `floatRenderTargets`, `writableStorage`, `cursor`, `maxTextureSize`), beim Start über `Probe` abgefragt; `CapabilityFallbacks` schaltet ab: kooperative Threads, `RGBA8` statt `RGBA16F`, flüchtige Saves im Speicher, Cursor aus, Mip-Skip für zu große Texturen. Beleg: `CapabilityFallbackTest` (jede der fünf Einschränkungen einzeln plus alle zusammen: simulierter Engine-Start ohne Absturz, genau das fehlende Merkmal abgeschaltet).
* **Ziel-Deskriptor `TargetTriple` (`#5426`)**: `TargetTriple` (`macos-aarch64`, `linux-x86_64`, `windows-x86_64`, `web-wasm32`, `android-arm64`) leitet Natives, Render-Backend, Shader-Dialekt und `BuildModule`s ab; `TargetBuildPlanner` schreibt `build/targets/<triple>/build-plan.properties`; neuer Gradle-Task `./gradlew buildTarget -Ptarget=web-wasm32`. Der Task erzeugt einen Build-Plan (Modulauswahl), noch keine Web-/Android-Artefakte. Beleg: `TargetTripleTest` (alle fünf Tripel, ungültige Tripel, Web-Plan enthält ausschließlich Web-kompatible Module: `engine-core`, `script-runtime`, `render-webgl2`, `audio-webaudio`, `vfs-http`).
* **Invertierte Hauptschleife `FrameDriver` (`#5427`)**: `FrameDriver`/`FrameCallback`, `BlockingLoopFrameDriver` (Desktop, Deadline-Pacing), `HostCallbackFrameDriver` (`requestAnimationFrame`/`CADisplayLink`/`Choreographer`) und `FrameStepper` (Zeitstempel → `FrameClock`/`DeterministicGameLoop`, Halb-Tick-Phasenversatz gegen VSync-Grenzfälle). `EngineApplication` behält ihre GLFW-Schleife. Beleg: `FrameDriverTest` (dieselbe Szene: Desktop-Loop mit Jitter vs. simuliertes rAF → 599 Ticks und identische XXH3-State-Hashes nach 600 Frames; ebenso `CADisplayLink` und `Choreographer`).

---

## [P0-Welle 4] Asset-Datenbank, GUIDs, Importer, Abhängigkeitsgraph (#5622–#5627)

* **Neues Paket `de.swfdtf.assets`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/assets/AGENT_CONTEXT.md), Architektur-Matrix `assets → state` in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest`/`F12BuildComplianceE2eTest` ergänzt). Keine neuen Abhängigkeiten.
* **Import-Datenbank `ImportDatabase` (`#5622`)**: `ImportRecord` (GUID, Quellpfad, Importer-ID/-Version, Einstellungs- und Quell-Hash, Artefakt-Hashes) in `.kagayaki/import.db`. Statt H2-MVStore (neue Abhängigkeit) ein eigener `DurableKvStore`: Append-Log mit genau einem CRC32C-geschützten Datensatz pro Transaktion, `FileChannel.force` als Commit-Punkt, Abschneiden abgerissener Enden beim Öffnen, Kompaktierung per Snapshot + `ATOMIC_MOVE`. Beleg: `ImportDatabaseTest` (Abriss an jeder Byte-Position eines 15-Operationen-Batches, Bit-Flip im Batch und Müll am Dateiende → stets exakt der Zustand vor bzw. nach dem Batch, nie eine Mischung).
* **Stabile Asset-GUIDs über `.vmeta`-Sidecars (`#5623`)**: `AssetGuid` (UUIDv7, monoton), `AssetMeta` (Textformat mit GUID, Importer-ID, Einstellungen), `ImportSettings` (kanonisch sortiert, BLAKE3-Hash) und `AssetGuidIndex` (legt fehlende Sidecars an, Skriptreferenzen `guid:<uuid>`, `moveAsset`, Neuzuordnung verwaister Sidecars per Inhalts-Hash, neue GUID für kopierte Sidecars). Beleg: `AssetGuidSidecarTest` (`bg/park.png → bg/day/park.png` per Studio und per Dateimanager ohne Sidecar: alle vier Skriptreferenzen bleiben gültig, auch nach Index-Neustart).
* **Deterministischer Importer-Vertrag (`#5624`)**: `AssetImporter` (reine Funktion, `execute(...)` übergibt Quellkopie und versiegelt den Kontext), `ImportContext` (einziger Ausgabekanal, validierte eindeutige Artefaktnamen, Abhängigkeitsdeklaration), `ImportResult` (sortiert, `fingerprint`) und Referenz-Importer `PpmTextureImporter` (Netpbm → RGBA8 mit Ganzzahl-Box-Filter-Mipmaps). Beleg: `AssetImporterDeterminismTest` (zweiter JVM-Prozess mit Locale `tr-TR`, anderer Zeitzone, ISO-8859-1 und 1 CPU sowie In-Process-Lauf mit umgekehrter Einstellungsreihenfolge → bitidentische Artefakte und Fingerabdrücke). „Verschiedene Rechner“ ist damit durch abweichende Prozessumgebungen simuliert, nicht durch echte Fremdhardware.
* **Asset-Abhängigkeitsgraph (`#5625`)**: `AssetDependencyGraph` (Knoten `SOURCE`/`SETTINGS`/`IMPORT`/`ARTIFACT`, zyklenfreies Einfügen, transitive topologische Invalidierung) und `AssetImportPipeline` (Änderungserkennung gegen die DB, minimale Reimporte mit Early Cutoff, ein atomarer Batch pro Lauf) mit `SourceAsset`. Beleg: `AssetDependencyGraphTest` (Tileset-Änderung reimportiert genau das Tileset und seine drei Karten, nicht die zwei Karten des anderen Tilesets, die freie Karte oder die Textur; Kommentaränderung mit identischem Artefakt reimportiert keine Karte).
* **Asynchroner Referenz-Handle (`#5626`)**: `AssetHandle<T>` (Zustände `LOADING`/`READY`/`FAILED`/`RELEASED`, nicht blockierendes `getNow`, `await`, `onReady`/`onError`, `retain`/`release`) und `AssetCache<T>` (ein Ladevorgang je GUID, Entladen beim letzten Release — auch wenn der Ladevorgang noch läuft — und Leak-Prüfung `orphanedResources`). Beleg: `AssetHandleTest` (64.000 nebenläufige Acquire/Retain/Release auf 8 Threads → 0 verwaiste und 0 lebende Ressourcen, Lade- = Entladezahl).
* **Prioritäts-I/O-Planer (`#5627`)**: `AssetIoScheduler` (Klassen `IMMEDIATE`/`SCENE`/`PREFETCH`/`BACKGROUND`, FIFO je Klasse, begrenzte Lese-Worker, Dekodierung auf separatem Executor, Abbruch wartender Aufträge). Beleg: `AssetIoSchedulerTest` (szenenkritischer Auftrag überholt 500 wartende Prefetch-Aufträge bei einem Plattenslot und startet in < 5 ms, bester von 5 Läufen; Prioritätsreihenfolge, Slot-Limit 3 eingehalten).

---

## [P0-Welle 3] State-Container, HAMT, Merkle-DAG, Merge, Krypto, FrameClock (#2222–#2227)

* **Keine neuen Pakete**: alle Typen in `de.swfdtf.state` bzw. `de.swfdtf.core` (Architektur-Matrix unverändert, `state` bleibt frei von `core`-Abhängigkeiten); [state/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/state/AGENT_CONTEXT.md) und [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) ergänzt.
* **Binäres KStateV2-Containerformat (`#2222`)**: `KStateV2Codec` (64-Byte-Header mit Magic `KST2`, Version, FNV-1a-64-Schema-Fingerprint, Längen, Payload- und Header-CRC32C; sortierte LEB128/ZigZag-Einträge; 64-Byte-Alignment) und `CorruptSaveHeaderException`. Da `java.lang.foreign` in Java 21 Preview ist, arbeitet der Codec auf einem `byte[]`-Layout mit identischem Header statt `MemorySegment`. Beleg: `KStateV2CodecTest` (10.000 Keys ≈ 0,6 ms bester Lauf auf Apple M3, Assertion < 1,5 ms; jedes der 512 Header-Bit-Flips → `CorruptSaveHeaderException`).
* **Persistenter 32-Wege-HAMT (`#2223`)**: `PersistentStateTrie` (Bitmap-indizierte Knoten, Kollisionsknoten, Pfadkopie, O(1)-`fork()`, `sharedNodeRatio`). Beleg: `PersistentStateTrieTest` (1.000 Mutationen auf 10.000 Keys teilen min. 99,96 % der Knoten mit der Vorgängerversion, Fork teilt die Wurzel).
* **Content-Addressable Merkle-DAG (`#2224`)**: `Blake3` (reine Java-Implementierung, offizielle Testvektoren), `ContentHash`, `TimelineNode` (+ `ChoiceEdge`) und `MerkleTimelineDag` (Payload-Deduplizierung, `importFrom`, Generationen, LCA, `verify`). Beleg: `MerkleTimelineDagTest` (konvergierende Äste teilen denselben Payload-Hash, 5 Knoten / 4 Payloads).
* **Drei-Wege-Merge über Vektoruhren und LCA (`#2225`)**: `VectorClock` und `ThreeWayMergeEngine` (feldweise, symmetrisch; Konflikte nach kausaler Ordnung bzw. deterministischer Kombination; `mergePersistent` vereinigt Freischaltungen und gelesene Zeilen); `SimplePersistentAccess` um `getReadLines()`/`getDataSnapshot()` ergänzt. Beleg: `ThreeWayMergeEngineTest` (disjunkte Fortschritte zweier Geräte ohne Datenverlust, identischer Merge-Knoten auf beiden Geräten, `PersistentAccess`-Flags vereinigt).
* **AEAD-Cross-Save-Verschlüsselung (`#2226`)**: `Hkdf` (RFC 5869), `XChaCha20Poly1305` (eigene HChaCha20-Subkey-Ableitung + JDK-`ChaCha20-Poly1305`) und `CrossSaveCipher` (Umschlag `KXS1`, Klartext-Header als AAD). Beleg: `CrossSaveCipherTest` (RFC-5869- und draft-irtf-cfrg-xchacha-03-Vektoren; jedes geflippte Byte in Header, Nonce, Ciphertext oder Tag → `AEADBadTagException`).
* **Deterministische FrameClock & InputReplayStream (`#2227`)**: `Xxh3` (XXH3-64, offizielle Sanity-Vektoren), `FrameClock` (exakter ganzzahliger Akkumulator), `InputReplayStream` (Inputs, Choices, PRNG-Abrufe, Format `KIR1`) und `DeterministicGameLoop` (Aufnahme/Wiedergabe, SplitMix64 mit Desync-Erkennung). Beleg: `DeterministicFrameClockReplayTest` (10.000-Tick-Aufzeichnung, Wiedergabe bei 30 FPS, 240 FPS und variabler Framerate mit bit-identischen XXH3-64-Hashes je Tick). `EngineApplication` nutzt weiterhin `GameClock`.

---

## [P0-Welle 2] Physik-Kern (Fixed-Step, Broadphase, GJK/EPA, Solver) (#3622–#3627)

* **Neues Paket `de.swfdtf.physics`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/physics/AGENT_CONTEXT.md), Architektur-Matrix `physics → math` in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest`/`F12BuildComplianceE2eTest` ergänzt).
* **Deterministischer Fixed-Timestep-Accumulator-Loop (`#3622`)**: `FixedStepSimulation`, `FixedStepLoop` (ganzzahliger Nanosekunden-Akkumulator, `fixedDelta = 1/60 s` konfigurierbar, Max-Substep-Cap mit `droppedNanos()`, `alpha()`), `PhysicsWorld` (Iteration über stabile, aufsteigende Body-IDs, sortierte Paare/Manifolds) und `RigidBody` (Pose-Historie, `interpolatedPosition`/`interpolatedOrientation`). Beleg: `FixedStepLoopTest` (bitidentische Posen nach 10.000 Ticks bei 16/33/7 ms und gemischten Frame-Deltas, lineare Alpha-Interpolation).
* **Dynamic-AABB-Tree-Broadphase (`#3623`)**: `Aabb`, `DynamicAabbTree` (Struct-of-Arrays, Fat-AABB-Margin + Bewegungsvorhersage, SAH-Einfügen, AVL-artige Rotationen, allokationsfreie Abfragen) und `BroadphasePairCache` (Move-Buffer, primitive Hashmenge, deterministische Paarliste). Beleg: `DynamicAabbTreeTest` (10.000 AABBs, 10 % bewegt pro Frame: Median ≈ 0,25–0,53 ms/Tick auf Apple M3 (je nach Parallellast), Assertion mit großzügiger CI-Schwelle; 0 verpasste Overlaps gegen Brute-Force-Referenz).
* **GJK- & EPA-Narrowphase (`#3624`)**: `SupportFunction`, `ConvexShape`, `BoxShape`, `ConvexHullShape`, `ContactInfo`, `GjkEpa` (Voronoi-Simplex mit baryzentrischen Zeugenpunkten, EPA mit Simplex-Aufblasen für degenerierte Berührungen). Beleg: `GjkEpaTest` (500 zufällige konvexe Polyeder-Paare plus Kante-Kante-, Fläche-Fläche- und Ecke-Fläche-Fälle, Abweichung < 1e-5 zur exakten SAT-Referenz, Konsistenz von Normale und Kontaktpunkten).
* **Sequential-Impulse-Solver mit Warm-Starting (`#3625`)**: `ContactSolver` (PGS, akkumuliertes Clamping `λ ≥ 0`, Normal-Block pro Manifold, zwei Reibungszeilen pro Punkt, Warm-Start, Split-Impulse-Baumgarte). Beleg: `ContactSolverStackTest` (20er-Turm aus 1-m-Boxen, 8 Iterationen: nach 240 Ticks Einschwingen aus dem Kaltstart ≈ 0,26 mm Drift über 600 Ticks, keine Lateralbewegung, kein Jitter).
* **Persistentes Contact-Manifold-Caching (`#3626`)**: `ContactPoint`, `ContactManifold` (≤ 4 Punkte, Feature-ID- und Nähe-Abgleich, Drift-Invalidierung normal/tangential, Max-Area-Reduktion) und `ContactGenerator` (Box-Flächen-Clipping mit Feature-IDs und Referenz-Hysterese, EPA-Einzelpunkt als Fallback). Beleg: `ContactManifoldTest` (stabile 4-Punkt-Manifolds mit konstanten Feature-IDs auf ruhenden Boxen, Warm-Start-Trefferrate 100 % > 95 %).
* **Deterministische Quaternion- & Tensor-Arithmetik (`#3627`)**: `de.swfdtf.math.Vec3`, `Quat`, `Mat3` (FMA-frei, `StrictMath`, `skew`, normierte `exp`-Rotation, `worldTensor = R·I·Rᵀ`). Beleg: `DeterministicRigidMathTest` (identische Bitmuster über 100.000 Iterationen thread-übergreifend und gegen skalare Referenz, keine NaN, keine Norm-/Spur-Drift).

---

## [P0-Welle 1] ECS, Job-System, Arena-Speicher (#3422–#3427)

* **Neues Paket `de.swfdtf.ecs`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/ecs/AGENT_CONTEXT.md), Architektur-Matrix `ecs → core` in `ArchitectureGuardTest`).
* **Generational Entity-ID-Registry (`#3422`)**: `EntityHandle` (64 Bit: 32-Bit-Index, 24-Bit-Generation, 8-Bit-Flags) und `EntityRegistry` mit lock-freiem Treiber-Stack (ABA-Tag) als Recycling-Queue, O(1)-`isAlive()` und Slot-Stilllegung statt Generations-Überlauf. Beleg: `EntityRegistryTest` (1 Mio. Spawn/Despawn-Zyklen, 0 falsche Treffer; Nebenläufigkeit mit 8 Threads).
* **Archetype-Chunk-Speicherlayout SoA (`#3423`)**: `ComponentType`, `Archetype`, `ArchetypeChunk`, `EcsWorld` — 16-KiB-alignierte Off-Heap-Chunks (Direct-Buffer aus `OffHeapBlockPool`, da `MemorySegment` in Java 21 Preview ist), 16-Byte-alignierte Spalten, dichtes Swap-Remove, allokationsfreies `forEachChunk` und paralleles `forEachChunkParallel`. Beleg: `ArchetypeChunkLayoutTest` (1 Mio. Position/Velocity-Entities, 0 Bytes Heap-Allokation; Apple M3: ~1,9 ms single-thread, ~0,6 ms parallel mit 4 Workern).
* **DAG-System-Scheduler (`#3424`)**: `@Read`/`@Write`, `EcsSystem`, `SystemScheduler` (Write/Write- & Read/Write-Konflikte, Kahn-Toposortierung, Parallel-Batches, Ausführung auf `Executor`) und `SchedulerCycleException`. Beleg: `SystemSchedulerTest`.
* **Work-Stealing Job-System (`#3425`)**: `de.swfdtf.core.ChaseLevDeque` und `JobSystem` (Worker-Deques, Injektions-Queue, verschachtelte Kind-Jobs, Helping-Wait, Virtual-Thread-Fibers mit `fiberYield()`, `Stats`). Beleg: `JobSystemTest` (≈205.000 verschachtelte Jobs, >50.000 Jobs/s, >85 % Worker-Auslastung, kein Deadlock).
* **Frame-Linear-Arena & Off-Heap-Pool (`#3426`)**: `de.swfdtf.core.FrameLinearArena` (`ofConfined`/`ofShared`, Bump-Allocator mit Offsets statt Objekten) und `OffHeapBlockPool`; `EngineApplication.registerFrameArena(...)` setzt registrierte Arenen nach jedem Fixed-Step automatisch zurück. Beleg: `FrameLinearArenaTest` (10.000 Frames × 2 MiB, 0 GC-Läufe, konstanter Direct-Memory-Bedarf).
* **Thread-lokale Deferred-CommandBuffer (`#3427`)**: `CommandBuffer` (Single-Writer, vorläufige Handles mit `FLAG_DEFERRED`) und `CommandBufferSet` (Thread-Bindung, deterministischer Flush in Worker-ID-Reihenfolge). Beleg: `CommandBufferDeterminismTest` (8 Worker-Threads, reproduzierbare IDs & Archetypes über mehrere Läufe und gegen sequentielle Referenz).

---

## [Roadmap-Abschluss: Wave P0-Final & `#1021` — `1.021 / 1.021` Ziele abgeschlossen] Studio-Persistenz, Custom-Main-Menu-Switch & Gesamtdokumentation

* **Wave P0-Final (`67b20da`, `#0086`, `#0087`, `#0341` + `WaveP0FinalGoalsTest`)**:
  * **Persistente Studio-Workspace-Speicherung (`#0086`)**: `StudioWorkspaceState` (`DEFAULT_TEMPLATE_TYPE = "FULL_DEMO"`, `selectedTemplateType`, `defaultPersistencePath()` unter `~/.kagayaki/studio.json`) wird in `StudioWindowController` beim Initialisieren geladen und beim Beenden (`dispose()` / `saveWorkspaceState()`) automatisch auf Disk gesichert.
  * **Klickbare „Recent Projects“-Buttons (`#0087`)**: `StudioWindowController` rendert alle Recent-Einträge als interaktive `TextButton`s (`openProject(Path)`, `openRecentProject(int)`, `getRecentProjectButtons()`, `getLivePreviewReloadCount()`), wechselt `activeProjectRoot` und triggert den Live-Reload von Window B.
  * **Custom-`.vjava`-Hauptmenü-Umschaltung (`#0341`)**: `ProjectDescriptor` (`useCustomMainMenuScreen`, `customMainMenuScreenName = "template_main_menu"`) und `GameRuntimeCoordinator` (`resolvePrimaryMainMenuScreenName()`, `showPrimaryMainMenu()`, `setUseCustomMainMenuScreen(boolean)`, `hideAllMainMenus()`) schalten überlappungsfrei zwischen Dark-Slate-`MainMenuScreen` und projektspezifischem `.vjava`-Screen um.
* **Architektur- & Build-Guards (`#0936`, `#0937`)**: Verifiziert über `ArchitectureGuardTest` (0 zirkuläre Imports aus `parser`/`ui`/`tools` in `de.swfdtf.state`, 0 `java.awt.*`/`javax.imageio.*` im Produktivcode).
* **Gesamtdokumentation & HTML-Sync (`#1021`)**: Abschlussabgleich von `README.md`, `docs/` (`ARCHITEKTUR.md`, `API_REFERENZ.md`, `VJAVA_SPEZIFIKATION.md`, `getting-started.md`/`.html`, `sprachreferenz.md`/`.html`, `HANDBUCH_DE.md`, `GUIDE_EN.md`, `CHANGELOG_DEV.md`), betroffenen `AGENT_CONTEXT.md`-Signaturen und [ZIELE.md](../ZIELE.md) (`1.021 / 1.021` `[x]`).

---

## [Roadmap `[P1]` (128), `[P2]` (853) & `[P3]` (24) — Abgeschlossen] Vollpipeline 2D/3D, Studio-IDE, Cloud-Sync & Node-Graph

* **Waves P3-1 bis P3-4 (24 / 24 `[P3]`-Ziele abgeschlossen, Commits `bb1924e`..`4385617`):**
  * **Wave P3-1 (`bb1924e`, `#0056`, `#0079`, `#0080`, `#0213`, `#0530`, `#1018`):** `GridPathfinder2D` (2D-A*), `ScriptRuntime`/`ScriptSession` `hotSwapProject`, `CompiledScriptBundle` & `.vpak`-Vorcompilierung (`META-INF/compiled-scripts.vjc`), `Skeletal2DAdapter`/`Skeletal2DDisplayable`, `CloudSyncManifest` sowie `WebAssemblyFeasibilityAnalyzer` + [WEBASSEMBLY_FEASIBILITY.md](WEBASSEMBLY_FEASIBILITY.md).
  * **Wave P3-2 (`c760810`, `#0268`–`#0339`):** `Advanced3DRenderingServices` (`IblEnvironment3D`, `SsaoPass`, `DepthOfField3D`, `Scene3DPanoramaBaker`, `VolumetricGodRaysPass`, `AmbientLightProbeGrid`, `SubsurfaceScatteringModel`, `RenderDocMarkerScope` in `RenderPipeline3D`).
  * **Wave P3-3 (`3b3d96b`, `#0276`–`#0328`):** `Skeletal3DAnimator` (bis 64 Bones), `ParticleSystem3D`, `InstancedMeshNode`, `AudioEngine`-3D-Listener + `Camera3DAudioListenerBridge`, `VertexWindSystem` und `RigidBody3DPropSimulator`.
  * **Wave P3-4 (`36dfe8e`, `#0128`, `#0163`, `#0169`, `#1019`):** `DialogScriptGitDiffService`, `StudioUndockedWindowManager` + `StudioWindowController`-Anbindung, `DialogPacingLinter` in `VJavaLinter` (`Severity.INFO`) und `VisualNodeGraphEditor` mit verlustfreiem `.vjava`-Round-Trip.
* **Waves P2-1 bis P2-12 (`853 / 853` `[P2]`-Ziele) & Waves 1–7 (`128 / 128` `[P1]`-Ziele):**
  * Vollständiger Ausbau von vJava 1.1 DSL (`VJavaDslReferenceGenerator`, 73 Statement-Typen), 3D-Renderpipeline, OpenAL/DSP, 4-Tier-Saves & Cloud/LQA-Werkzeugen, 9 Projektvorlagen (inkl. Schneewittchen-Demo), `.vpak`/VFS/Modding, Checkstyle/Javadoc/`e2eTest`-Compliance-Suite sowie Handbüchern ([HANDBUCH_DE.md](HANDBUCH_DE.md), [GUIDE_EN.md](GUIDE_EN.md)).

---

## [Ziele #0001–#0010 & `ZIELE.md` Roadmap — Abgeschlossen] Objektbewegung, WASD, Physik, Studio-Hauptmenü & Demo-Vorlage

* **Roadmap [`ZIELE.md`](../ZIELE.md)**:
  * **1.020 konkrete, priorisierte, testbare Ziele (`#0001`–`#1020`)** über 12 Fachkapitel (vJava-DSL, Studio-IDE, 2D-Rendering, 3D-Pipeline, UI, Audio, Save/State, Input, i18n, Build/Modding, Demo/Templates, QA/Docs).
  * Ziele **`#0001`–`#0010`** direkt vollständig implementiert, getestet und abgehakt (`[x]`).
* **`.vjava` Objektbewegung, WASD, 2D-Physik & Kollision (`VJavaMovementAndPhysicsTest`)**:
  * `VJavaAst` & `VJavaParser`: 6 neue Statements (`move`, `move_by` mit `duration` & Easing `linear`/`ease_in`/`ease_out`/`ease_in_out`; `wasd_init`/`wasd_stop` inkl. Speed, Bounds & Diagonal-Normalisierung; `physics_init`/`physics_stop` mit Schwerkraft/Sprung/Bodenlandung; `on_collide <tagA> <tagB> jump <label>`).
  * `de.swfdtf.graphics.ObjectMotionController` + Integration in `SceneController`, `ScriptRuntime`, `VJavaLinter` (`MISSING_COLLIDE_TARGET`), `ScriptFlowGraphExporter` und `GameRuntimeCoordinator` (inkl. WASD-Shortcut-Schutz & `.vjava` Screen-Aktionen `Start()`, `ShowMenu()`, `Jump()`, `QuickSave()`, `QuickLoad()`, `Quit()`).
* **`EngineVersion`, Studio-Hauptmenü & Demo-Vorlage (`StudioMainMenuAndTemplateDemoTest`)**:
  * `de.swfdtf.core.EngineVersion`: Zentrale Engine- (`KAGAYAKI v1.0.0`), DSL- (`vJava 1.1`) und Projekt-Versionsbanner.
  * `StudioWindowController`: Startet im integrierten Project Hub (`StudioView.MAIN_MENU` / `studio_main_menu`) mit Versionsanzeige, „Neues Projekt“-Button, Vorlagenwahl (`FULL_DEMO` / `STARTER` / `MINIMAL`), Recent Projects (`StudioWorkspaceState`) und „Workspace öffnen“ / „Hauptmenü“-Umschaltung.
  * `ProjectTemplateGenerator`: `TemplateType.FULL_DEMO` liefert komplettes Demo-Vorlage-Spiel inkl. `template_main_menu` (mit Version), `template_save_screen` / `template_load_screen` (6 Slots + QuickSave), `template_preferences_screen`, verzweigter Story + Lip-Sync + EN-Übersetzung sowie interaktiver `wasd_arena` (`player.png`, `goal_star.png`, `chime.wav`) mit `0 Errors, 0 Warnings`; `STARTER` bleibt als klassischer Default abwärtskompatibel.

---

## [Welle 4 — Abgeschlossen (60 / 60 Features)] Schneewittchen-Demo-Integration (`demo/`)

* **`de.swfdtf.demo.features` (`Wave4DemoProgressionTest`)**:
  1. `SnowWhiteChapterCatalog` (7 Schneewittchen-Kapitel in `ChapterRegistry` + Label-Unlock).
  2. `SnowWhiteCodexCatalog` (8 Märchen-Codex-Einträge über `CodexGlossaryManager`).
  3. `SnowWhiteAffinityDirector` (Meilenstein-gesteuerte Zuneigung für `jaeger`, `zwerge`, `prinz`, `koenigin`).
  4. `SnowWhiteQuoteBook` (deduplizierte, durchsuchbare Zitat-Lesezeichen mit atomarer JSON-Persistenz).
  5. `SnowWhiteReadingStats` (Lese-Fortschritt kombiniert mit `ScriptWordCountAnalyzer`).
* **`de.swfdtf.demo.director` (`Wave4DemoDirectorTest`)**:
  6. `SnowWhiteWeatherDirector` (Kapitel-Wetter-Choreographie über `WeatherOverlayController`).
  7. `SnowWhiteCameraChoreographer` (Kapitel-Kamera- & Letterbox-Presets).
  8. `SnowWhiteAudioShowcase` (Audio-Cues, Ducking, Ambient-Crossfade, Captions & Voice-Bookmarks).
  9. `SnowWhiteAccessibilityProfile` (Presets `STANDARD`, `HIGH_CONTRAST`, `AUTO_CINEMA` inkl. JSON-Save/Load).
  10. `SnowWhiteScreenshotShowcase` (prozedurale Kapitel-Vorschau-PNGs über `ScreenshotCaptureService` ohne `java.awt`).
* **`de.swfdtf.demo.qa` & `demo.Main` (`Wave4DemoQaTest`)**:
  11. `SnowWhitePlaythroughSuite` (Automatisierte Playthroughs über alle 3 `ChoiceStrategy`-Modi).
  12. `SnowWhiteFlowAndTranslationReport` (Mermaid/DOT, Übersetzungsabdeckung & Asset-Audit als Markdown).
  13. `SnowWhiteIntegrityAuditor` (SHA-256-Manifest, Asset-Metadaten, Pre-Flight & `.vpak`-CRC32-Prüfung).
  14. `SnowWhiteDiagnosticExporter` (Profiling, Watchpoints, State-Diff & JSON-Diagnosebundle).
  15. `SnowWhiteShowcaseCli` & CLI-Flags `--showcase`, `--preflight`, `--flow-graph` + Gradle-Task `runDemoShowcase`.

---

## [Welle 3 — Abgeschlossen] 15 Gameplay-, Grafik-, Audio- & Accessibility-Features

* **`de.swfdtf.graphics` (`Wave3GraphicsFeaturesTest`)**:
  1. `WeatherOverlayController` (dynamische Wetter-Presets `CLEAR`/`RAIN`/`SNOW`/`FOG`/`EMBERS`, Wind, Nebel-Tint & `ParticleSystem`-Sync).
  2. `ColorBlindnessFilter` (`ColorMatrix4f`-Barrierefreiheitsfilter für Protanopie, Deuteranopie, Tritanopie, High-Contrast & Grayscale).
  3. `CameraDirectorPresets` (kinematische Kamera-Presets mit `Transform2D`-Interpolation).
  4. `ScreenshotCaptureService` (pure STB-PNG-Aufnahme über `TextureManager.writePng` ohne `java.awt`).
  5. `CinematicLetterboxController` (animierte Kinobalken im `1920x1080`-Raum).
* **`de.swfdtf.audio` (`Wave3AudioFeaturesTest`)**:
  6. `AudioDuckingController` (Attack/Release-BGM-Absenkung bei aktiver Sprachausgabe).
  7. `AmbientCrossfadeMixer` (mehrschichtiger Ambient-Soundscape-Mixer mit Presets).
  8. `ClosedCaptionQueue` (Untertitel-Warteschlange für `DIALOGUE`/`SFX`/`MUSIC`).
  9. `AudioCueRegistry` (logische Audio-Cues mit Gson-JSON-Export/-Import).
  10. `VoicePlaybackBookmark` (begrenzter Voice-Line-Wiedergabeverlauf nach Zeile und Sprecher).
* **`de.swfdtf.state` (`Wave3GameplayFeaturesTest`)**:
  11. `AutoReadController` (dynamisches CPS-Auto-Read mit `waitForVoice`).
  12. `SkipModeController` (`OFF`/`READ_ONLY`/`ALL` mit `stopOnChoice`).
  13. `ChapterRegistry` (Kapitelauswahl & Freischaltung über `PersistentAccess`).
  14. `CodexGlossaryManager` (Codex/Glossar mit Suche, Kategorien & `PersistentAccess`).
  15. `RelationshipAffinityTracker` (Charakter-Zuneigungsstufen `HOSTILE`..`DEVOTED`, Events & optionale `StateStore`-Bindung).

---

## [Welle 2 — Abgeschlossen] 15 Studio-Tooling-, Analyse- & Authoring-Features (`de.swfdtf.tools`)

* **Analyse & Suche (`Wave2AnalysisToolsTest`)**:
  1. `ScriptFlowGraphExporter` (Mermaid `flowchart TD` & Graphviz DOT aus `ProjectAst` inkl. unerreichbarer Labels).
  2. `ScriptWordCountAnalyzer` (Wort-/Zeichen-/Dialogstatistik pro Sprecher & geschätzte Lesezeit).
  3. `UnusedAssetDetector` (Cross-Referenzierung von `assets/**` gegen Skript-, `LayeredImage`- & `Screen`-Referenzen).
  4. `TranslationCoverageAuditor` (Übersetzungsabdeckung je Sprache inkl. fehlender Texte).
  5. `ProjectSearchService` (Volltext- und Regex-Suche über `**/*.vjava`).
* **Authoring, Formatierung, Diffing & Lesezeichen (`Wave2AuthoringToolsTest`)**:
  6. `VJavaScriptFormatter` (4-Space-Normalisierung unter Erhalt von `@->{ ... }<<`-Blöcken).
  7. `StateSnapshotDiffService` (strukturierter Vergleich zweier State-Maps oder `SaveSlotData`).
  8. `AssetMetadataInspector` (PNG-`IHDR`- & WAV-`RIFF`-Inspektion ohne `java.awt`).
  9. `LabelBookmarkManager` (kategorisierte Label-Lesezeichen mit atomarer JSON-Persistenz).
  10. `VJavaLinterAutoFixer` (idempotente Auto-Fixes für fehlende Sprecher & `jump`/`call`-Stubs).
* **Automatisierung, Palette & Release-Prüfung (`Wave2ReleaseToolsTest`)**:
  11. `AutomatedPlaythroughRunner` (Headless-Playthrough-Bot mit `ChoiceStrategy` & Label-Coverage).
  12. `StudioCommandPalette` (durchsuchbare Befehlspalette mit Verlauf).
  13. `ExportPreFlightChecker` (Release-Checkliste aus `ProjectDescriptor`, `VJavaLinter`, Assets & Übersetzungen).
  14. `VpakManifestInspector` (vollständige `.vpak`-CRC32-Verifikation & Extension-Größenbericht).
  15. `StudioWorkspaceState` (atomare JSON-Persistenz für Studio-Workspace-Präferenzen).

---

## [Welle 1 & GUI-/Demo-Reparatur — Abgeschlossen] Dual-Window-Reparatur & 15 Fundament-Features

### GUI-, Kontext- & Einstiegspunkt-Reparaturen (`main` & `demo`)
* `EngineApplication`: Sauberes OpenGL-Kontext-Switching (`studioWindow.makeCurrent()` / `gameWindow.makeCurrent()`) bei Studio-Bridge-Initialisierung, Render-Pipeline-Umschaltung und `close()`, damit VAOs/FBOs von Fenster A und Fenster B strikt im jeweiligen OpenGL-Kontext leben.
* `StudioWindowController`: Eigenen `InputManager` (`getStudioInput()`) für Fenster A mit Retina/HiDPI-Viewport-Skalierung an `GLFW` und `ScreenManager` verdrahtet, sodass Studio-Toolbar und Panels auf Klicks reagieren.
* `Main` & `StandaloneMain`: Automatischer Projekt-Fallback auf `demo/project`, falls kein explizites `--project` / `--standalone` übergeben wurde und im Arbeitsverzeichnis keine `project.vjava.json` liegt.
* `build.gradle`: `mockito-core` & `mockito-junit-jupiter` (`5.14.2`) ergänzt; verifiziert durch `MainEntryPointsTest` und erweiterte Tests in `EngineApplicationTest` & `EndToEndEngineTest`.

### 15 Neue Fundament-Features (Welle 1)
* **`de.swfdtf.core` (`Wave1CoreFeaturesTest`)**:
  1. `EngineEvent`, `EventSubscription`, `EngineEventBus` (typisierter Pub/Sub-Bus mit Prioritäten & Fehlerisolation).
  2. `EngineCommand`, `CommandStack` (Undo/Redo-Verlauf mit Max-Tiefe & `Optional<String>`-Vorschau).
  3. `EnginePlugin`, `PluginRegistry` (Plugin-Lebenszyklus gegen `EngineAPI`).
  4. `KeybindingRemapper` (konfigurierbare GLFW-Tastenbelegung mit Konflikterkennung, Swap & JSON-Export/-Import).
  5. `GamepadNavigationRouter` (D-Pad/Stick-UI-Navigation mit Deadzone & Repeat-Timing).
* **`de.swfdtf.parser` (`Wave1ParserFeaturesTest`)**:
  6. `ScriptProfiler` (Label-/Statement-Timing-Profiling, Hit-Counts, `hottestLabel()`, Bericht).
  7. `WatchpointEvent`, `VariableWatchpointManager` (`StateStore`-Überwachung mit Prädikaten & Historie).
  8. `MacroRegistry` (`{{macro}}`-Ersetzung mit Zyklus- & Tiefenerkennung).
  9. `TypeSafeStateView` (typsichere `Optional`-Lese-Fassade inkl. `BigDecimal`).
  10. `HotReloadWatcher` (nicht-blockierender Dateisystem-Poller für `.vjava` und `project.vjava.json`).
* **`de.swfdtf.state` (`Wave1StateFeaturesTest`)**:
  11. `AutoSaveScheduler` (rotierende Auto-Saves nach Zeit oder Dialogschritten).
  12. `SaveSlotQueryService` (Tagging, Suche, Filterung & Sortierung über `SaveSlotData`).
  13. `SaveMigrationStep`, `SaveMigrationService` (versionierte Save-Migrations-Pipeline).
* **`de.swfdtf.tools` (`Wave1ToolsFeaturesTest`)**:
  14. `AssetChecksumVerifier` (SHA-256-Manifest & Integritätsprüfung für `assets/**`).
  15. `DiagnosticBundleExporter` (atomarer JSON-Diagnoseexport mit Log, Config, Lint & Metriken).

---

## [M7 — Abgeschlossen] Dual-Window-Studio, Live-Regisseur, Entwickler-Inspektoren, VJavaLinter, Starter-Generator, VPAK-Export & Gesamtintegration

### Erweiterung `de.swfdtf`, `de.swfdtf.core` & `de.swfdtf.ui`
* `Main`: Um `--create-template <dir>` / `--create-template=<dir>` erweitert; generiert über `ProjectTemplateGenerator` ein vollständiges Starterprojekt und übergibt `--project <dir>` an `EngineConfig.fromArgs(...)`.
* `GameHost` (`de.swfdtf.core`): Neues Lifecycle-Interface (`init`, `update`, `renderUi`, `onReload`, `dispose`), das `EngineApplication` von der Spiel-Laufzeit in `de.swfdtf.ui` entkoppelt.
* `EngineApplication`: Um `EngineApplication(EngineConfig, StudioBridge, GameHost)`, `getGameHost()`, automatische Reflection-Instanziierung von `GameRuntimeCoordinator` (sofern `project.vjava.json` vorhanden) sowie Integration von `gameHost.update`/`renderUi`/`onReload`/`dispose` in den 60-Hz-Loop erweitert.
* `GameRuntimeCoordinator` (`de.swfdtf.ui`, `implements GameHost`): Verdrahtet `ProjectScanner`, `ScriptSession`, `AudioEngine`, `LipSyncAnalyzer`, `TextToSpeechService`, `AnimationEngine`, `TransitionManager`, `ScreenManager`, alle 3 Dialog-Modi, alle eingebauten System-/Meta-Screens, globale Spiel-Shortcuts und (im Studio-Modus) `LiveDirectorOverlay` sowie `DeveloperInspectors`.

### Paket `de.swfdtf.tools`
* `ProjectTemplateGenerator`: Erzeugt ohne `java.awt` lauffähige, Lint-saubere Starterprojekte (`project.vjava.json`, `main.vjava` mit eingebetteten Java-Klassen, `layeredimage` inkl. Lip-Sync-`mouth`-Gruppe und Verzweigung, `ui/screens.vjava`, `tl/english/translations.vjava` sowie prozedurale PNG- und WAV-Assets).
* `VJavaLinter` (+ `Severity`, `LintIssue`, `LintReport`): Statischer Projekt-Validator für `MISSING_ENTRY_LABEL`, `MISSING_JUMP_TARGET`, `MISSING_CALL_TARGET`, `MISSING_MENU_TARGET`, `MISSING_TIMEOUT_TARGET`, `UNREACHABLE_LABEL`, `MISSING_ASSET`, `UNDEFINED_SPEAKER`, `DUPLICATE_DEFINITION`, `PARSE_ERROR` und In-Memory-Java-21-Kompilierung (`JAVA_COMPILE_ERROR`).
* `VpakArchiver` (+ `VpakEntryInfo`, `VpakArchive`): Binärer `.vpak`-Container (`MAGIC = "VPAK"`, `FORMAT_VERSION = 1`) mit Deflate-Kompression, CRC32-Integritätsprüfung, Pfad-Traversal-Schutz beim Entpacken (`extractAll`) und deterministischer Archivierungsreihenfolge.
* `StandaloneBuilder` (+ `BuildResult`): Exportiert lint-geprüfte Projekte mit `game.vpak`, `run_game.sh` (inkl. `-XstartOnFirstThread` auf macOS), `run_game.bat` (`de.swfdtf.StandaloneMain --standalone .`), optionalem `kagayaki-standalone.jar` und `standalone-packaging.json` (`jlink`/`jpackage`-Deskriptor).
* `LiveDirectorOverlay` (`extends Screen`, `Z = 1000`, `D`-Toggle): Live-Bühneninspektor für aktive Sprites, Attribute und Transform-Slider (`xpos`, `ypos`, `zoom`, `alpha`) inklusive atomarem Zurückschreiben von `show <tag>` in `.vjava`-Dateien (`updateShowLineInScript`).
* `DeveloperInspectors` (`extends Screen`, `Z = 1000`): Live-Reload (`Shift+R`), Style-Inspector (`Shift+I`, `StyleInspectionResult`), Coordinate-Picker (`Shift+C`, `PickedCoordinate`), Live-Java-Konsole (`Shift+O`, `ConsoleExecutionResult`) und Label-Warping (`warpToLabel`).
* `StudioWindowController` (`implements StudioBridge`): Dual-Window-Studio-Controller für Fenster A mit Toolbar, Projekt-Explorer, Lint-Zusammenfassung, Live-Variableninspektor, `EngineLogger`-Konsole, 2D/3D-RenderMode-Umschaltung und Standalone-Export.
* JUnit-6-Tests in `src/test/java/de/swfdtf/tools/` (`DirectorAndInspectorsTest`, `ToolsPackagerAndTemplateTest`, `EndToEndEngineTest`).

### Dokumentation
* `src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/AGENT_CONTEXT.md`, `src/main/java/de/swfdtf/core/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md` auf den finalen M7-Stand aktualisiert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Projekt-Endstand von Meilenstein M7 aktualisiert.

---

## [M6 — Abgeschlossen] `LayeredImage`, Dark-Slate-UI-System, `ScreenAstBuilder`, 3 Dialog-Modi & Eingebaute System-/Meta-Screens

### Erweiterung `de.swfdtf.graphics` & `de.swfdtf.parser`
* `LayeredImage` (+ `LayerRenderInfo`, `Builder`, `implements CustomDisplayable`): Mehrstufiges Composite-Sprite aus `VJavaAst.LayeredImageDef` oder `Builder` mit `always`-, `group`- (inkl. `0.20s`-Crossfade bei Attributwechsel und `LipSyncAnalyzer`-Anbindung auf Gruppe `"mouth"`) und bedingten `if`-Ebenen.
* `SceneController`: Um `registerLayeredImage`, `getLayeredImageDefinition`, `setStateContext(StateStore, PersistentAccess)` und `update(double dt)` erweitert; `showSprite(...)` erzeugt oder aktualisiert bei registrierter `LayeredImageDef` direkt einen `LayeredImage`-basierten `SpriteNode`.
* `ScriptRuntime`: Verdrahtet `StateStore`/`PersistentAccess` (`setStateContext`) und `projectAst.layeredImages()` (`registerLayeredImage`) automatisch mit `SceneController`.
* JUnit-6-Test in `src/test/java/de/swfdtf/graphics/LayeredImageTest.java` (4 Tests).

### Paket `de.swfdtf.ui`
* **Kern & Theme**: `ThemePalette` (Dark-Slate-Hexkonstanten `#0d0e15`–`#f85149` + RGBA-/Premultiplied-Helfer), `UiNode`, `Screen` (+ `KeyBinding`, `ScreenTimer`), `ScreenManager` (Z-sortierter Screen-Stack, Modal-Blockierung, `Tab`/`Shift+Tab`-Focus-Traversal, `InputManager`-Routing) sowie paketinterne Helfer `UiRenderSupport` (`ScissorState` via `GL11.glScissor`, Scrollbar, Headless-`FontManager`-Fallback) und `UiMediaSupport` (`PreviewImageNode` mit STB-PNG-Dekodierung).
* **Layout-Container**: `VBox`, `HBox`, `Grid`, `Fixed` (+ `AlignmentSpec`), `Frame` (Dark-Slate oder `NineSliceDrawable`), `WindowBox`, `Viewport` (Scissor-Clipping + Scrollbar-Dragging) und `VpGrid` (Row-Virtualisierung `[firstVisibleRow..lastVisibleRow]`).
* **Widgets & AST-Builder**: `TextWidget` (`TextTagParser` + `StyledTextLayout` + `TypewriterController`), `TextButton`, `ImageButton`, `Hotspot`, `Hotbar`, `Imagemap`, `Bar`, `VBar`, `Slider`, `TextInput` (`allowChars`/`maxLength`/Caret), `DragItem`, `DragGroup`, `CustomDisplayableWidget` sowie `ScreenAstBuilder` (`screen`-AST-Instanziierung mit `if`/`elif`/`else`, `key`/`timer`, `VariableValue`/`VariableInputValue`, `custom`-Displayables und Action-Dispatcher).
* **3 Dialog-Modi & In-Game-Overlays**: `AdvDialogueScreen` (`(140, 790, 1640, 250)`, `PreferencesState`-CPS, `0.055s`-Voice-Bleep-Drosselung, Auto/Skip/TTS, QuickMenu-Leiste), `NvlDialogueScreen` (Vollbild-`Viewport` aus `ScriptRuntime.getNvlLines()`), `BubbleDialogueScreen` (+ `BubbleLayoutConfig`, `BubbleEntry`, dynamischer Sprite-Anker-Tail, Retain-Modus, `Shift+B`-Layout-Editor mit `saves/bubble_layouts.json`), `QuickMenuScreen` (`Z = 210`), `ChoiceMenuScreen` (inkl. Timeout-`Bar`) und `InputOverlayScreen`.
* **Eingebaute System-, Meta- & Toast-Screens**: `MainMenuScreen` (inkl. automatischem `Continue` über neuesten Save-Slot), `SaveLoadScreen` (5×6 manuelle Slots + `QUICK`/`AUTO`-Tabs, Custom-Namen, STB-PNG-Thumbnails, Löschen), `PreferencesScreen` (Audio/Text/Modus/Sprache/RenderMode/TTS/Dyslexie/UI-Scale), `ControlsScreen` (`ALL`/`KEYBOARD`/`MOUSE`/`GAMEPAD`), `AboutScreen`, `HistoryLogScreen` (`Replay Voice` + `Jump Back`), `GalleryScreen` (`VpGrid` + Variationen + Vollbild-Zoom), `MusicRoomScreen` (16-Band-`VBar`-Spektrum), `EndingsTreeScreen` (Eltern-Kind-Routenbaum + Completion-`Bar`), `AchievementsScreen` (Maskierung versteckter gesperrter Achievements als `"???"`) und `NotificationToastOverlay` (`AchievementManager.pollToast()` + `SKIPPING >>`/`AUTO >`-Status-Pill).
* JUnit-6-Tests in `src/test/java/de/swfdtf/ui/` (`UiLayoutAndWidgetsTest`, `DialogueModesTest`, `BuiltInScreensTest`) — insgesamt **157** grüne Tests in **43** Suites laut `build/test-results/test/` über alle Pakete (`audio`, `core`, `git`, `graphics`, `math`, `parser`, `state`, `ui`).

### Dokumentation
* `src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` (`LayeredImage`, `SceneController`) und `src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md` (`ScriptRuntime`) aktualisiert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M6 aktualisiert.

---

## [M5 — Abgeschlossen] OpenAL-Audio-Mixer, DSP, Lip-Sync, TTS, ATL-Animationen, Dual-FBO-Transitions, Partikel & Video-Playback

### Paket `de.swfdtf.audio`
* `AudioDsp` (+ `FilterType`, `BiquadFilter`): Direct-Form-II-Transposed Second-Order-IIR-Biquad-Filter (`createLowpass`, `createHighpass`, `createBandpass`), RMS-Berechnung (`computeRms`), Hann-gefensterte logarithmische Radix-2-DFT-Spektrumbänder (`computeSpectrumBands`) und Goertzel-Analyse (`computeGoertzelMagnitude`).
* `AudioDecoder` (+ `DecodedAudio`): Dekodierung von `.ogg` (`STBVorbis`) und `.wav` (8/16-Bit PCM, 32-Bit IEEE-Float), 16-Bit-WAV-Encoder (`encodeWav`), Sample-Konverter (`floatToPcm16`, `pcm16ToFloat`) sowie prozedurale Synthese (`synthesizeTone`, `synthesizeChord`, `synthesizeVoiceBleep`).
* `AudioChannel` (+ `ChannelSnapshot`): Benannter Mixer-Kanal mit Fade-In/Fade-Out, Dual-Slot-Crossfading, FIFO-Queue, optionalem `BiquadFilter`, Echtzeit-RMS/-Spektrum, optionaler OpenAL-Source-Verwaltung und Rollback-Snapshots.
* `AudioEngine`: Zentraler OpenAL-Audio-Manager (`implements AutoCloseable, ScriptRuntime.AudioBridge`) für `music`, `sound`, `voice`, `ambient` und benutzerdefinierte Kanäle mit Headless-Virtual-Mixer-Fallback, `PreferencesState`-Lautstärkekopplung, `LocalizationManager`-`tl/<lang>/`-Auflösung, `playVoiceBleep` und `snapshotAllChannels`/`restoreAllChannels`.
* `LipSyncAnalyzer` (+ `MouthShape`): Attack/Release-Hüllkurven-Glättung vom Voice-RMS (`AudioEngine.getActiveVoiceRms()`) zu `openness` (`[0, 1]`) und `MouthShape` (`CLOSED`, `HALF_OPEN`, `OPEN`).
* `TextToSpeechService`: Nicht-blockierender Virtual-Thread-Self-Voicing-Dienst (`implements AutoCloseable`) mit `TextTagParser`-Markup-Bereinigung (`stripRichTextTags`) und plattformspezifischer OS-Sprachausgabe (`say`, `spd-say`/`espeak`, PowerShell `SpeechSynthesizer`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/audio/` (`AudioDecoderAndChannelTest`, `AudioDspTest`, `AudioEngineAndLipSyncTest`).

### Erweiterung `de.swfdtf.graphics`
* `ATLTransform` (+ `Builder`): Ausführbare ATL-Transformations-Timelines aus `VJavaAst.AtlStep` / `TransformDef` (`fromAst`) oder Fluent-`Builder` mit `set`, `linear`/`ease*`/`cubicBezier`-Interpolation, `pause`, `repeat`, `parallel`, `block`, `choice`, `crop` und `matrixcolor`-Ausdrücken (`parseColorMatrix`) auf `Transform2D`.
* `AnimationEngine`: Zentraler Timeline-Manager für aktive, per ID an `SceneNode`s gebundene `ATLTransform`-Instanzen inklusive Abschluss-Callbacks.
* `Transition` (+ `Kind`): Unveränderlicher Deskriptor und Ausdrucksparser (`Transition.parse`) für 20 Übergangstypen (`NONE`, `DISSOLVE`, `FADE`, `PIXELLATE`, `MOVE`, `EASE`, `WIPE_*`, `SLIDE_*`, `PUSH_*`, `IRIS_*`, `BLINDS`, `SQUARES`, `IMAGE_DISSOLVE`, `MULTIPLE`).
* `TransitionManager`: Headless-Transitions-Timeline-State-Machine (inklusive `MULTIPLE`-Sub-Step-Tracking) und OpenGL-3.3-Core-Dual-FBO-Shader-Compositor (`initGl`, `captureFromFbo`, `renderComposite`, `disposeGl`).
* `ParticleSystem` (+ `EmitterKind`, `Particle`, `ParticleEmitter`): GPU-batchbares und headless simulierbares 2D-Partikelsystem (`implements CustomDisplayable`) mit 5 Presets (`snowBlossom`, `rain`, `cherryBlossoms`, `sparks`, `dust`) zur Anbindung an `SceneGraph.LAYER_FOREGROUND`.
* `VideoPlayer` (+ `State`, `FrameSource`, `ProceduralTestFrameSource`, `FfmpegProcessFrameSource`) & `MovieSprite`: FPS-genauer Video-Playback-Controller mit Virtual-Thread-FFmpeg-Streaming und Szenengraph-Sprite-Wrapper (`extends SpriteNode`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/graphics/` (`ATLAndAnimationTest`, `ParticleAndVideoTest`, `TransitionManagerTest`) — insgesamt **140** grüne Tests laut `build/test-results/test/` über alle Pakete (`audio`, `core`, `git`, `graphics`, `math`, `parser`, `state`).

### Dokumentation
* `src/main/java/de/swfdtf/audio/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` um `ATLTransform`, `AnimationEngine`, `Transition`, `TransitionManager`, `ParticleSystem`, `VideoPlayer` und `MovieSprite` erweitert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M5 aktualisiert.

---

## [M4 — Abgeschlossen] 4-Tier-State, Deterministisches Rollback, Save/Load, `HistoryLog`, Meta-Manager, `LocalizationManager` & `ScriptSession`

### Paket `de.swfdtf.state`
* `Revertable<S>`, `RevertableMap<K, V>` & `RevertableList<E>`: Generischer Snapshot-Vertrag sowie zyklus- und tiefensichere Container (`cloneValue`, `deepEquals`) für Collections, Arrays, `Transform2D`, `Serializable` und Referenz-Erhalt für nicht-serialisierbare `@->{ ... }<<`-POJOs.
* `RevertableStateStore` (+ `Checkpoint`): Transaktionale `StateStore`-Implementierung mit automatischer Checkpoint-Aufzeichnung, deterministischem `rollback()`/`rollForward()`, Erhalt der Roll-Forward-Spur bei identischem Replay, Branch-Trimming bei Verzweigung, `jumpToCheckpoint(long)` für `HistoryLog`-Jump-Back und unumkehrbaren `block_rollback`-Barrieren (`rollbackBarrierBefore`).
* `SessionState` (Tier 1): Transiente Sitzungsverwaltung (Startzeit, `updatePlaytime(double)`, aktiver Save-Slot, Auto-Save-Zeitstempel, Session-Flags).
* `PersistentState` (Tier 3): Atomar geschriebene GZIP-JSON-Persistenz (`saves/persistent.dat`) für globale Variablen, gelesene Dialogzeilen (`readLines`) sowie CG-/Track-/Ending-/Achievement-Freischaltungen (`implements PersistentAccess`).
* `PreferencesState` (Tier 4): Menschenlesbare JSON-Konfiguration (`saves/preferences.json`) für Audio-Pegel, Textgeschwindigkeit, Auto-Forward-Delay, Skip-Verhalten, Render-Modus, Sprache, Dialogmodus und Barrierefreiheit (`normalizeDefaults()`).
* `HistoryLog` (+ `HistoryEntry`): Kapazitätsbegrenzter (`DEFAULT_MAX_ENTRIES = 500`) Dialog-Backlog mit `checkpointId`-Korrelation, `getRecentEntries(int)`, `truncateAfterCheckpoint(long)` und `snapshot()`/`restore(...)`.
* `SaveValueCodec`, `SaveSlotData` (+ `SaveMetadata`, `SavedStackFrame`, `SavedScriptPosition`) & `SaveManager` (Tier 2): Atomare GZIP-JSON-Spielstände (`saves/<slotId>.ksav`) mit LWJGL-STB-PNG-Thumbnails (`encodeRgbaToPng` ohne `java.awt`), Seitenabfrage (`listPageSlots`), Quick-Save (`"quick"`), rotierendem Auto-Save (`auto_1`..`auto_3`) und typerhaltender JSON-Serialisierung inklusive `__vjavaClass`-Rekonstruktion für benutzerdefinierte `@->{ ... }<<`-Klassen.
* `AchievementManager` (+ `AchievementDef`, `AchievementToast`), `GalleryManager` (+ `GalleryEntry`) & `EndingsManager` (+ `EndingDef`): Thread-sichere Meta-Game-Manager auf Basis von `PersistentAccess` (inklusive Toast-Queue, CG-Variationen und Eltern-Kind-Endings-Baum mit Completion-Prozentwert).
* `LocalizationManager`: Live-Sprachwechsel mit Listenern, Indizierung von `VJavaAst.TranslateBlock`-Einträgen (`translateDialogue`, `translateUi`), `tl/<lang>/`-Asset-Auflösung (`resolveLocalizedAsset`) und automatischer `.vjava`-Übersetzungsvorlagen-Generierung (`extractTranslationTemplate`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/state/` (`LocalizationManagerTest`, `MetaManagersTest`, `PersistenceAndHistoryTest`, `RevertableStateStoreTest`, `SaveManagerTest`).

### Erweiterung `de.swfdtf.parser`
* `ScriptRuntime`: Um Live-Lokalisierung (`setLocalizationManager`, `getLocalizationManager`, Übersetzung von Dialogen, Menü-Captions, Menü-Optionen und Input-Prompts vor `[var]`-Interpolation) sowie Save-Slot-Positionsexport/-import (`toSavedPosition`, `restoreSavedPosition`) erweitert.
* `ScriptSession`: High-Level-Sitzungskoordinator, der `ScriptRuntime` mit `RevertableStateStore`, `PersistentState`, `PreferencesState`, `SessionState`, `HistoryLog`, `SaveManager`, `LocalizationManager`, `AchievementManager`, `GalleryManager` und `EndingsManager` verbindet, alle Services in `EngineAPI` registriert und Rollback-, History-, Quick-Save-/Quick-Load- sowie Auto-Save-Operationen bereitstellt.
* JUnit-6-Integrationstest in `src/test/java/de/swfdtf/parser/ScriptRollbackAndSaveIntegrationTest.java` — insgesamt **121** grüne Tests laut `build/test-results/test/` über alle Pakete.

### Dokumentation
* `src/main/java/de/swfdtf/state/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md` vollständig auf M4 aktualisiert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M4 aktualisiert.

---

## [M3 — Abgeschlossen] `.vjava`-Lexer, Parser, `ProjectScanner`, In-Memory-Java-Compiler, `SceneController`, `StateStore` & `ScriptRuntime`

### Paket `de.swfdtf.parser`
* `VJavaAst`: Unveränderliches AST-Modell mit `Statement`-Hierarchie (21 Record-Varianten), `JavaBlockNode`, `CharacterDef`, `ImageDef`, `LayeredImageDef` (`AlwaysLayerEntry`, `GroupLayerEntry`, `AttributeEntry`, `ConditionalLayerEntry`), `TransformDef` (`AtlStep`), `ScreenDef` (`ScreenItem`), `TranslateBlock` (`TranslateEntry`), `LabelNode`, `ScriptFileAst` und `ProjectAst`.
* `VJavaLexer` (+ `TokenType`, `Token`) & `VJavaParseException`: Einrückungsbewusster Lexer (`INDENT`/`DEDENT`/`LINE`/`JAVA_BLOCK`/`EOF`, 4-Spalten-Tab-Expansion, `#`/`//`-Kommentare) mit sauberer Isolation eingebetteter `@->{ ... }<<`-Java-Blöcke (inklusive `:: Kode für VN: ...`-Header und Java-String-/Textblock-/Kommentar-Tracking).
* `VJavaParser`: Rekursiv-absteigender Parser für alle `.vjava`-Top-Level-Deklarationen (`define`, `default`, `$`, `image`, `layeredimage`, `transform`, `screen`, `translate`, `label`, `@->{ ... }<<`) und Label-Statements (`scene`, `show`, `hide`, `with`, `play`, `queue`, `stop`, `voice`, `menu` inline/eingerückt/timed, `if`/`elif`/`else`, `jump`/`call`/`return`, `input`, `nvl`, `window`, `pause`, `block_rollback`, `pass`, `$`, Dialoge).
* `ProjectScanner`: Rekursiver Scanner für `**/*.vjava` (unter Auslassung von `.git`, `build`, `.gradle`, `saves`, `out`, `dist`), `project.vjava.json` (`ProjectDescriptor`) und `assets/` mit lexikografischer Sortierung und Last-Wins-Duplikatwarnungen.
* `JavaBlockCompiler` (+ `CompiledProjectBlocks`), `VJavaExecutable` & `VJavaCompileException` (+ `CompileDiagnostic`): In-Memory-Java-21-Compiler via `ToolProvider.getSystemJavaCompiler()` und `ForwardingJavaFileManager` (ohne temporäre Dateien). Kompiliert benutzerdefinierte Klassen/Records/Enums/Interfaces/Unterklassen und statische Helfer in `de.swfdtf.vjava.gen.VJavaUserTypes` sowie Snippets in `VJavaSnippet_<i>` mit Bindings `(state, persistent, engine, scene)` und zeilen-gemappten Compiler-Diagnosen.
* `ConditionEvaluator`: Rekursiv-absteigender Ausdrucks- und Bedingungs-Evaluator (Arithmetik, Vergleiche, Logik `&&`/`||`/`!`/`and`/`or`/`not`, Ternär `?:`, Feld-/Record-/Getter-Zugriffe, Indexierung, Methodenaufrufe, `state`, `persistent`, `Math` und KAGAYAKI-Truthiness).
* `ScriptRuntime` (+ `Status`, `DialoguePrompt`, `ChoiceOption`, `MenuPrompt`, `InputPrompt`, `AudioBridge`, `AudioEvent`, `StackFrame`, `ExecutionSnapshot`): Nicht-blockierende State-Machine-Skript-Laufzeit mit `[var]`-Interpolation (`TextTagParser`), NVL-Modus, Call-Stack, timed `menu`/`pause`-Countdowns, `AudioBridge`, `EngineAPI`-Service-Registrierung und M4-Snapshot-/Checkpoint-Hooks.
* JUnit-6-Tests in `src/test/java/de/swfdtf/parser/` (`VJavaLexerAndParserTest`, `ProjectScannerTest`, `JavaBlockCompilerTest`, `ConditionEvaluatorTest`, `ScriptRuntimeIntegrationTest`) — insgesamt **101** Tests laut `build/test-results/test/` über alle Pakete.

### Paket `de.swfdtf.state`
* `StateStore` & `SimpleStateStore`: Vertragsinterface (`state`-Binding) inklusive Typ-Coercion, `snapshotMap`/`restoreMap` und `blockRollback` sowie thread-sichere M3-In-Memory-Implementierung.
* `PersistentAccess` & `SimplePersistentAccess`: Vertragsinterface (`persistent`-Binding) für globale Variablen, Read-Tracking (`markLineRead`/`isLineRead`) sowie CG-/Track-/Ending-/Achievement-Freischaltungen inklusive thread-sicherer In-Memory-Implementierung.

### Erweiterung `de.swfdtf.graphics`
* `SceneController` (+ `StageEntry`, `StageSnapshot`): High-Level-Bühnensteuerung (`scene`-Binding) für `setScene`, `showSprite` (inklusive automatischem Positionserhalt bei wiederholtem Tag ohne `at`), `hideSprite`, eingebaute Positionen (`left`, `center`, `truecenter`, `right`, `offscreenleft`, `offscreenright`, `reset`), `image`/`transform`-Registrierung sowie `snapshotState`/`restoreState`.

### Dokumentation
* `src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/state/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` um `SceneController`, `StageEntry` und `StageSnapshot` erweitert.
* `docs/VJAVA_SPEZIFIKATION.md`, `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md` und `docs/CHANGELOG_DEV.md` vollständig auf Meilenstein M3 aktualisiert.

---

## [M2 — Abgeschlossen] Texturen (`STBImage`), 9-Slice, `SpriteNode`, `CustomDisplayable` & Rich-Text-/Typografie-Pipeline

### Erweiterung `de.swfdtf.graphics` (ohne `java.awt`)
* `Texture`: Premultiplied-`RGBA8`-OpenGL-Textur-Handle (`GL_LINEAR`, `GL_CLAMP_TO_EDGE`) inklusive `premultiplyRgba`, `createFromRgba`, `bind`/`unbind` und `isFallback()`-Flag.
* `TextureManager`: Reiner `STBImage`/`STBImageWrite`-Asset-Loader und kanonischer Pfad-Cache (`loadTexture`, `readImageFileRgba`, `writePng`) mit prozeduraler `128×128`-Magenta/Dunkelviolett-Schraffur (`generateMissingAssetRgba`) und `EngineLogger`-Warnung bei fehlenden/defekten Dateien.
* `NineSliceDrawable` (+ `SliceQuad`): 9-Slice-UI-Panel-Renderer (4 Ecken, 4 Kanten, 1 Zentrum) mit proportionalem Corner-Clamping bei kleinen Zielmaßen und Pivot-Rotation.
* `CustomDisplayable` & `SpriteNode`: Erweiterbarer Displayable-Vertrag (`update`, `render`, `getPreferredWidth/Height`) und VN-Sprite-Knoten (`imageTag`, `attributes`, `assetPath`) mit direkter Unterstützung für `Texture`, `NineSliceDrawable` und `CustomDisplayable`.
* `SceneNode` & `RenderPipeline2D`: `SceneNode.shouldDrawStandardQuad()`-Hook ergänzt; `RenderPipeline2D` um Pivot-Rotation (`drawTexturedQuad(..., rotateDegrees, originX, originY)` / `drawTexturedQuadPivot(...)`), `getLogicalProjection()` sowie Custom-Render-Kontext (`getCurrentRenderBounds`, `getCurrentEffectiveAlpha`, `getCurrentEffectiveColorMatrix`, `getCurrentRotationDegrees`, `getCurrentAnchorX/Y`) erweitert.
* `TextTagParser`: Vollständiger Rich-Text-Parser (`interpolateVariables`, `parse`) für `[var]`-Interpolation, `[[`/`{{`-Escaping, Inline-Styles (`{b}`, `{i}`, `{u}`, `{s}`, `{sc}`, `{plain}`, `{color}`, `{alpha}`, `{size}`, `{font}`, `{k}`), Flow-Cues (`{w}`, `{w=t}`, `{p}`, `{p=t}`, `{nw}`, `{fast}`, `{cps=n}`), Furigana (`{rb}...{/rb}{rt}...{/rt}`), Inline-Bilder (`{image=...}` mit `\uFFFC`), Hyperlinks (`{a=...}...{/a}`) sowie Text-Shader-Tags (`{wave}`, `{jitter}`/`{shake}`, `{gradient=c1,c2}`).
* `FontAtlas`: Dynamischer `STBTruetype`-Glyphenatlas (Premultiplied `RGBA8`, Shelf-Packing bis `4096×4096`, Kerning-Cache) inklusive autarkem CPU-Bitmap-Fallback (ASCII, `äöüÄÖÜß`, Typografie-Symbole, CJK-Boxen) für Headless/fehlende Fonts.
* `FontManager`: Zentrale Font-Registry (In-Memory, Datei, Asset-Root, Klassenpfad-Ressourcen, optionale System-Font-Erkennung) und globale Barrierefreiheits-Einstellungen (`dyslexiaFriendlyMode`, `globalTextScale`).
* `StyledTextLayout` (+ `TypewriterController`, `GlyphQuad`, `LineDecoration`, `RubyLayout`, `InlineImageLayout`, `HyperlinkHitbox`, `TextLine`): Wortumbruch (inkl. CJK), Drop-Shadow/Outline, zentrierte Furigana-Positionierung, Hyperlink-Hit-Testing, Echtzeit-Animation (`wave`, `jitter`, `gradient`) und deterministischer Typewriter-Controller.
* JUnit-6-Tests in `src/test/java/de/swfdtf/graphics/` (`TextureMathTest`, `NineSliceDrawableTest`, `SpriteNodeTest`, `TextTagParserTest`, `StyledTextLayoutTest`) ergänzt — insgesamt **83** grüne Unit-Tests über alle Pakete.

### Dokumentation
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` um alle M2-Klassen, Records und aktualisierten Signaturen von `RenderPipeline2D`/`SceneNode` ergänzt.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M2 aktualisiert.

---

## [M1 — Abgeschlossen] Grafik-Subsystem, WindowManager, `EngineApplication` & Einstiegspunkte

### Paket `de.swfdtf` (Einstiegspunkte)
* `Main`: Primärer Einstiegspunkt; startet `EngineApplication` standardmäßig in `EngineMode.STUDIO_DUAL_WINDOW`, sofern `--standalone` nicht explizit in den CLI-Argumenten angegeben wurde.
* `StandaloneMain`: Dedizierter Einstiegspunkt für exportierte Standalone-Builds (`packageStandalone`); erzwingt `EngineMode.STANDALONE_GAME`.

### Erweiterung `de.swfdtf.core`
* `EngineApplication` (+ `EngineApplication.Updatable`): Top-Level-Laufzeitkoordinator (`AutoCloseable`) mit Initialisierung, deterministischer 60-Hz-Fixed-Timestep-Schleife (`run()`, `stepOnce(double)`), dynamischer `StudioBridge`-Einbindung (`de.swfdtf.tools.StudioWindowController`), `switchRenderPipeline(RenderMode)`, Service-Registrierung (`SceneGraph`, `EngineApplication`, `IRenderPipeline`), `--headless`- und `--smoke-test`-Unterstützung (5 Frames).
* JUnit-6-Tests in `src/test/java/de/swfdtf/core/EngineApplicationTest.java` ergänzt.

### Paket `de.swfdtf.graphics`
* `RenderMode`: Backend-Modus-Enum (`MODE_2D`, `MODE_3D`) inklusive `fromString(String)`.
* `IRenderPipeline`: Einheitliches Render-Pipeline-Interface (`init`, `beginFrame`, `renderSceneGraph`, `endFrame`, `getMode`, `dispose`).
* `Framebuffer`: OpenGL-Offscreen-FBO mit `RGBA8`-Farbtextur (`GL_LINEAR`, `GL_CLAMP_TO_EDGE`), `resize` und Top-to-Bottom-Readback (`readPixelsRgba`).
* `ShaderProgram`: OpenGL-3.3-Core-GLSL-Compiler/-Linker mit Uniform-Location-Caching und Matrix-/Vektor-/Skalar-Settern.
* `GlfwWindow` & `WindowManager`: GLFW-Lebenszyklus-Management für Dual-Window (`initDualWindows` mit gemeinsamem OpenGL-Objekt-Namespace zwischen Game-Fenster B und Studio-Fenster A) sowie Standalone-Modus (`initStandaloneWindow`), inklusive HiDPI-Framebuffer-Tracking und per-Window-`GLCapabilities`.
* `SceneGraph`, `SceneLayer` & `SceneNode`: Z-sortierter Szenengraph mit 8 vorregistrierten Standard-Ebenen (`-100` bis `1000`), `ScreenShake` auf Weltebenen (`< Z_SCREENS`), 2.5D-Maus-Parallax, hierarchischer Vererbung (Bounds, Alpha, `ColorMatrix4f`), SDF-Rounded-Rectangles/Borders, Hex-Farbparser (`parseHexRgba`) und `onCustomRender`-Hook.
* `RenderPipeline2D`: Produktive OpenGL-3.3-Core-2D-Pipeline mit `1920×1080`-Offscreen-FBO, Premultiplied-Alpha-Blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`), SDF-Rechtecken, texturierten Quads und Letterbox-/Pillarbox-Blit auf `#0d0e15` (`computeLetterboxViewport`).
* `RenderPipeline3DStub`: Architektonischer 3D-Stub (`FOV = 75.0f`, `Z_NEAR = 100.0f`, `Z_FAR = 100000.0f`, `computeCameraDistanceZ`) mit kontrolliertem Warning-Logging über `EngineLogger`.
* JUnit-6-Tests in `src/test/java/de/swfdtf/graphics/` (`SceneGraphTest`, `RenderPipeline2DMathTest`, `RenderPipeline3DStubTest`) angelegt.

### Dokumentation
* `src/main/java/de/swfdtf/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/core/AGENT_CONTEXT.md` um `EngineApplication`, `EngineApplication.Updatable` und interne Paketabhängigkeiten ergänzt.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M1 aktualisiert.

---

## [M1 — Start] Fundament: Gradle-Build, `math`, `core` & `git` *(aktueller Arbeitsstand vor M1-Commit)*

### Build- & Projekt-Setup (`build.gradle`, `settings.gradle`)
* Java 21 Toolchain (`sourceCompatibility` / `targetCompatibility = 21`) mit UTF-8 Compiler-Encoding.
* LWJGL `3.3.6` BOM und Plattform-Natives-Erkennung (`lwjgl`, `lwjgl-glfw`, `lwjgl-opengl`, `lwjgl-openal`, `lwjgl-stb`) für Windows, macOS (inkl. `-XstartOnFirstThread`) und Linux (x64 & arm64).
* Abhängigkeiten: `org.joml:joml:1.10.8`, `com.google.code.gson:gson:2.11.0`, `org.junit:junit-bom:6.0.0` (JUnit Jupiter).
* Gradle-Tasks in Gruppe `kagayaki`: `runStudio`, `runStandalone`, `packageStandalone` (schließt `StudioWindowController*` und `**/AGENT_CONTEXT.md` aus).

### Paket `de.swfdtf.math`
* `Vec2f`: Unveränderlicher 2D-Vektor mit `ZERO`, `ONE`, `HALF`, `add`, `sub`, `scale`, `lerp`, `length`, `distance`.
* `Rect2f`: Achsenparalleles Rechteck mit `right`, `bottom`, `centerX`, `centerY`, `contains`, `intersects`, `translate`, `inset`.
* `ColorMatrix4f`: Premultiplied-Alpha-4×4-Matrix (Column-Major) mit `identity`, `ofColumnMajor`, `ofRowMajor`, `brightness`, `contrast`, `saturation` (Rec. 709), `hueRotate` (Rodrigues), `tint`, `opacity`, `invert`, `multiply`, `lerp`, `toFloatArray`, `applyPremultiplied`.
* `Easing` & `Easing.EaseType`: `linear`, `ease`, `easeIn`, `easeOut`, `easeInOut`, `smoothstep`, `cubicBezier`, `evaluate`.
* `Transform2D`: Ren'Py-kompatibles 2D-Transformationsmodell (`xpos`/`ypos`, `xanchor`/`yanchor`, `xalign`/`yalign`, `zoom`/`xzoom`/`yzoom`, `rotate`, `alpha`, `blur`, `colorMatrix`, `crop`, `parallaxX`/`parallaxY`, `copy`, `lerpTo`, `resolveBounds`).
* `ScreenShake`: Gedämpfte harmonische Oszillation (`vpunch`, `hpunch`, `custom`) mit Blueprint-Defaults (`A = 30.0f`, `lambda = 5.0f`, `omega = 40.0f`, `durationSeconds = 1.0f`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/math/` angelegt.

### Paket `de.swfdtf.core`
* `EngineMode`: `STUDIO_DUAL_WINDOW`, `STANDALONE_GAME`.
* `EngineConfig` (+ `EngineConfig.Builder`): Unveränderliche Engine-Konfiguration mit CLI-Parser `fromArgs` (`--studio`, `--standalone`, `--project`, `--mode`/`--render-mode`, `--2d`/`--3d`, `--width`, `--height`, `--vsync`/`--no-vsync`, `--fps`/`--target-fps`, `--smoke-test`, `--headless`).
* `ProjectDescriptor`: Gson-Persistenz für `project.vjava.json` (`load`, `save`, `createDefault`, `normalizeDefaults`).
* `EngineLogger` (+ `Level`, `LogEntry`): Thread-sicherer Ringpuffer-Logger (`DEFAULT_CAPACITY = 2000`) mit Listener-Fan-Out und optionaler Konsolenausgabe.
* `GameClock`: Deterministische 60-Hz-Fixed-Timestep-Simulation (`FIXED_TIMESTEP = 1.0 / 60.0`, `MAX_FRAME_DELTA = 0.25`, `MAX_STEPS_PER_FRAME = 15`), Pause, `timeScale`, Interpolations-Alpha und FPS-Messung.
* `InputManager`: Zentralisiertes GLFW-Input-Tracking (Tastatur, Modifier, Unicode-Texteingabe via `drainTypedChars`, Letterbox-Viewport-Mausprojektion, Scroll-Deltas, Gamepads mit Deadzone) inklusive Headless-Test-Methoden.
* `EngineAPI`: Öffentliche Skript-/UI-Fassade (`ENGINE_VERSION = "KAGAYAKI 1.0.0"`, `RENDER_BACKEND_NAME = "LWJGL 3 / OpenGL 3.3 Core"`) mit Properties und typisiertem Service-Locator.
* `StudioBridge`: Entkopplungsschnittstelle zwischen Core-Runtime und Studio-UI (`tools`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/core/` angelegt.

### Paket `de.swfdtf.git`
* `GitController` (+ `CommandResult`): Nicht-interaktive Git-CLI-Steuerung (`init`, `status`, `add`, `commit`, `push`, `log`, `isGitRepository`) mit `GIT_TERMINAL_PROMPT=0`, 30-Sekunden-Default-Timeout und erzwungener Commit-Policy (`ALLOWED_COMMIT_TYPES`: `feat`, `fix`, `arch`, `render`, `parser`, `audio`, `ui`, `docs`, `test`, `build`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/git/` angelegt.

### Dokumentation
* Lokale `AGENT_CONTEXT.md` für `de.swfdtf.math`, `de.swfdtf.core` und `de.swfdtf.git` erstellt.
* Globale Dokumentation in `/docs/` (`ARCHITEKTUR.md`, `VJAVA_SPEZIFIKATION.md`, `CHANGELOG_DEV.md`, `API_REFERENZ.md`) initialisiert.

---

## [Initial] Projekt-Initialisierung
* Commit `178919a`: `Created Project KAGAYAKI` (Basis-Repository auf `main`).
