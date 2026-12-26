# `de.swfdtf.ui`: TimelineCues.Cue bis ZenMode.TypewriterView

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `TimelineCues.Cue`

```text
static final record TimelineCues.Cue implements EngineEvent
```

Marker und zugleich das beim Durchlaufen ausgelöste Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Markername |
| `time` | `double` | Sekunden (`>= 0`) |
| `action` | `TimelineCues.Action` | Art |
| `argument` | `String` | Asset-Pfad, Screen-Name oder Signalnutzlast |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(String name, double time, TimelineCues.Action action, String argument)` | Prüft Name und Zeit. | `name`<br>`time`<br>`action`<br>`argument` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double time()` | – | – | – | – |
| `TimelineCues.Action action()` | – | – | – | – |
| `String argument()` | – | – | – | – |

## `TimelineScrubberWidget`

```text
final class TimelineScrubberWidget extends UiNode
```

Keyframe-Timeline mit Scrubber (`#1916`) über `SceneTimeline`: Spuren, Keyframe-Rauten, Loop-Marker, Abspielkopf mit Einrasten. Die Vorschau wird noch innerhalb des Maus-Ereignisses, also vor dem nächsten Frame, aktualisiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineScrubberWidget(SceneTimeline timeline, double duration)` | Erzeugt das Widget. | `timeline`: Timeline<br>`duration`: Dauer in Sekunden (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPreview(BiConsumer<Double, Map<String, Transform2D>> listener)` | Meldet jede Positionsänderung mit den ausgewerteten Transformationen je Ziel. | `listener`: Vorschau | – | – |
| `void setLoop(double start, double end)` | Setzt die Loop-Marker. | `start`: Anfang<br>`end`: Ende | – | – |
| `void setSnapEnabled(boolean enabled)` | Schaltet das Einrasten. | `enabled`: an oder aus | – | – |
| `void setPlaying(boolean value)` | Startet oder stoppt die Wiedergabe. | `value`: abspielen | – | – |
| `double playhead()` | Abspielposition. | – | Sekunden | – |
| `void seek(double time)` | Setzt die Position und aktualisiert die Vorschau. | `time`: Sekunden | – | – |
| `float toX(double time)` | Bildschirm-X eines Zeitpunkts. | `time`: Sekunden | X | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void dispose()` | Gibt GL-Ressourcen frei. | – | – | – |

## `TimelineWaveform`

```text
final class TimelineWaveform
```

Min/Max-Hüllkurve je Kanal einer Musikspur für den Dope-Sheet-Hintergrund (`#1267`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUCKETS_PER_SECOND` | `int` | `100` | Hüllkurven-Abschnitte je Sekunde. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineWaveform of(AudioDecoder.DecodedAudio audio)` | Berechnet die Hüllkurve; Mono-Spuren liefern einen, alle anderen zwei Kanäle (links, rechts). | `audio`: dekodierte Spur | Wellenform | – |
| `int channels()` | Kanalzahl. | – | `1` oder `2` | – |
| `int buckets()` | Anzahl der Abschnitte. | – | Abschnitte | – |
| `float min(int channel, int bucket)` | Minimum eines Abschnitts. | `channel`: Kanal<br>`bucket`: Abschnitt | Wert `<= 0` | – |
| `float max(int channel, int bucket)` | Maximum eines Abschnitts. | `channel`: Kanal<br>`bucket`: Abschnitt | Wert `>= 0` | – |

## `ToggleSwitch`

```text
class ToggleSwitch extends UiNode
```

Pill-style boolean toggle switch widget supporting mouse clicks and keyboard `Space`/`Enter`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToggleSwitch()` | Creates an untoggled `ToggleSwitch` with an empty label. | – | – |
| `ToggleSwitch(String label)` | Creates an untoggled `ToggleSwitch` with the specified label. | `label`: display text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getLabel()` | Returns the display label. | – | display label | – |
| `ToggleSwitch setLabel(String label)` | Sets the display label. | `label`: label text (null treated as empty string) | `this` | – |
| `boolean isToggled()` | Returns whether the switch is currently on. | – | `true` if on | – |
| `ToggleSwitch setToggled(boolean toggled)` | Sets switch state without invoking `onChanged`. | `toggled`: target state | `this` | – |
| `ToggleSwitch setToggled(boolean toggled, boolean notify)` | Sets switch state and optionally notifies `onChanged`. | `toggled`: target state<br>`notify`: whether to fire change listener | `this` | – |
| `boolean toggle()` | Flips switch state if enabled and notifies `onChanged`. | – | updated toggle state | – |
| `ToggleSwitch setOnChanged(Consumer<Boolean> onChanged)` | Registers a callback invoked when toggle state changes via interaction. | `onChanged`: change listener (nullable) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `TooltipLockManager`

```text
final class TooltipLockManager
```

Regelt, wann ein Tooltip erscheint (`#1961`): Beim ersten Ziel nach der eingestellten Verzögerung; ist schon einer offen (oder gerade geschlossen), öffnet der eines Nachbarn derselben Gruppe sofort. Gruppe ist der gemeinsame Elternknoten, z. B. eine Werkzeugleiste.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DELAY_SECONDS` | `double` | `1.5` | Größte einstellbare Verzögerung. |
| `GRACE_SECONDS` | `double` | `0.3` | So lange bleibt die Sofortöffnung nach dem Verlassen erhalten, etwa im Spalt zwischen zwei Icons. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TooltipLockManager()` | Erzeugt den Verwalter mit der bisherigen Standard-Verzögerung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDelaySeconds(double seconds)` | Setzt die globale Einblendverzögerung. | `seconds`: Sekunden, auf 0 bis `{@value #MAX_DELAY_SECONDS}` geklemmt | – | – |
| `double getDelaySeconds()` | Globale Einblendverzögerung. | – | Sekunden | – |
| `void reset()` | Vergisst Ziel und Gruppe. | – | – | – |
| `UiNode update(UiNode hit, double dt)` | Schreibt die Zeit fort. | `hit`: Knoten mit Tooltip unter Zeiger oder Tastaturfokus, sonst `null`<br>`dt`: Sekunden | Knoten, dessen Tooltip jetzt sichtbar ist, oder `null` | – |

## `TransformGizmo`

```text
final class TransformGizmo extends UiNode
```

Transformations-Gizmo auf dem Live-Canvas (`#1294`): Verschieben, Drehen, Skalieren und Pivot per Maus; beim Loslassen werden die exakten Werte in den ATL-Block des aktiven AST-Knotens geschrieben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROTATE_ARM` | `float` | `80.0` | Abstand des Drehgriffs über dem Pivot. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformGizmo()` | Erzeugt ein Gizmo. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attach(Transform2D current, float nodeWidth, float nodeHeight, SplitEditorDocument source, int line)` | Wählt das Ziel. | `current`: aktuelle Pose (`xpos`/`ypos` = Pivot-Position)<br>`nodeWidth`: Breite des Sprites<br>`nodeHeight`: Höhe des Sprites<br>`source`: Skript<br>`line`: 1-basierte Zeile des aktiven AST-Knotens (`transform` oder `show`) | – | – |
| `Transform2D pose()` | Liefert die aktuelle Pose. | – | Kopie | – |
| `Rect2f handleAt(TransformGizmo.Handle handle)` | Liefert die Lage eines Griffs relativ zum Gizmo-Ursprung. | `handle`: Griff | Punkt als Rechteck der Größe null | – |

## `TransformGizmo.Handle`

```text
static final enum TransformGizmo.Handle
```

Griffarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Verschieben (Fläche). |
| `ROTATE` | Drehen (Griff über dem Pivot). |
| `SCALE` | Skalieren (Eckgriff). |
| `PIVOT` | Pivot-Punkt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TransformGizmo.Handle[] values()` | – | – | – | – |
| `static TransformGizmo.Handle valueOf(String name)` | – | `name` | – | – |

## `TtmlSubtitleParser`

```text
final class TtmlSubtitleParser
```

Parser für TTML-/DFXP-Untertitel (`#2046`) in das `SubtitleTrack`-Modell. Ausgewertet werden `tt`-Wurzelausdehnung, `styling/style` (mit `style`-Verweisen und Vererbung `p -> span`), `layout/region` (`tts:origin`, `tts:extent`, `tts:displayAlign`, `tts:textAlign`), `body/div/p` mit `begin`/`end`/`dur` sowie `span` und `br`. Gestaltung: `tts:color`, `tts:fontSize` (`px`, `%`, `c`), `tts:fontWeight`, `tts:fontStyle`, `tts:textDecoration`, `tts:textOutline`, `tts:textShadow`. Jeder Absatz wird zu einem Ereignis mit fester Position am Regionsanker und Umbruchbreite = Regionsbreite. DOCTYPE-Deklarationen werden abgewiesen (XXE-Schutz).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubtitleTrack parse(String xml)` | Liest ein TTML-Dokument. | `xml`: TTML-Text | Spur mit einem Ereignis je `p`-Element mit gültiger Zeitangabe | `IllegalArgumentException`: bei ungültigem oder DOCTYPE-haltigem XML |

## `TutorialSpotlightOverlay`

```text
final class TutorialSpotlightOverlay extends UiNode
```

Tutorial-Maske (`#1955`): dunkelt alles außer einem pulsierend umrandeten Ausschnitt um das Ziel-Widget ab, zeigt daneben eine Erklärung und lässt Klicks nur ins Ziel durch. Die Lage wird bei jedem Zeichnen und Klicken vom Ziel gelesen und folgt ihm deshalb im selben Frame.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TutorialSpotlightOverlay(UiNode target, String text)` | Erzeugt die Maske. | `target`: Ziel-Widget<br>`text`: Erklärung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Screen asScreen()` | Verpackt die Maske in ein Overlay über allen Screens. | – | Screen | – |
| `Rect2f cutout()` | Ausschnitt um das Ziel. | – | Rechteck | – |
| `Rect2f callout()` | Lage der Erklärung: unter dem Ausschnitt, sonst darüber. | – | Rechteck | – |

## `UiAccessibilityAuditRunner`

```text
final class UiAccessibilityAuditRunner
```

Automatisierter WCAG- und Touch-Target-Auditor für Screens (`#1851`). Nach einem kopflosen Layoutlauf prüft `audit(Screen, Options)` jeden sichtbaren Knoten auf drei Regeln: `RULE_TOUCH_TARGET` (interaktive Widgets mindestens `44 x 44 dp`), `RULE_CONTRAST` (WCAG-2.1-AA-Kontrast von Text gegen den zusammengesetzten Hintergrund: `4,5:1`, großer Text ab `24 px` `3:1`; deaktivierte Widgets sind ausgenommen) und `RULE_NAME` (Screenreader-Name laut `PlatformAccessibilityBridge`; kein Name = kritisch, nur die Widget-ID als Name = Warnung). Jeder Befund trägt den Widget-Pfad `screen/Klasse[Index]#id/...`. Textfarben aus Text-Tags (`{color=…}`) werden nicht ausgewertet. CLI: `UiAccessibilityAuditRunner --project <Ordner> [--out <audit.json>] [--screens a,b] [--no-builtin] [--dp-scale 1.0] [--width 1920] [--height 1080]`. Geprüft werden die `screen`-Definitionen des Projekts und die eingebauten Screens. Exit-Code `0` ohne kritische Verstöße, `1` bei mindestens einem kritischen Verstoß, `2` bei Aufruf- oder Ladefehlern. Das JSON wird in jedem Fall geschrieben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RULE_TOUCH_TARGET` | `String` | `"MIN_TOUCH_TARGET"` | Regel-ID: Mindestgröße interaktiver Widgets. |
| `RULE_CONTRAST` | `String` | `"TEXT_CONTRAST"` | Regel-ID: Textkontrast. |
| `RULE_NAME` | `String` | `"SCREEN_READER_NAME"` | Regel-ID: Screenreader-Beschreibung. |
| `MIN_TOUCH_DP` | `float` | `44.0` | Mindestgröße einer Berührungsfläche in dp. |
| `LARGE_TEXT_PX` | `float` | `24.0` | Ab dieser Schriftgröße (px) gilt der Schwellwert für großen Text. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiAccessibilityAuditRunner.Report audit(Screen screen, UiAccessibilityAuditRunner.Options options)` | Prüft einen Screen nach einem kopflosen Layoutlauf bei `options.width() x options.height()`. | `screen`: Screen (wird gelayoutet)<br>`options`: Einstellungen | Bericht mit genau diesem Screen | – |
| `static UiAccessibilityAuditRunner.Report audit(List<Screen> screens, Map<String, String> skipped, UiAccessibilityAuditRunner.Options options)` | Prüft mehrere Screens. | `screens`: Screens (werden gelayoutet)<br>`skipped`: bereits bekannte, nicht aufgebaute Screens mit Grund<br>`options`: Einstellungen | Bericht | – |
| `static void main(String[] args)` | CLI-Einstiegspunkt; beendet die JVM mit dem Exit-Code von `run(String[], PrintStream, PrintStream)`. | `args`: Argumente, siehe Klassenbeschreibung | – | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt einen CLI-Lauf aus, ohne die JVM zu beenden. | `args`: Argumente, siehe Klassenbeschreibung<br>`out`: Ausgabe für Zusammenfassung und (ohne `--out`) das JSON<br>`err`: Ausgabe für Fehlermeldungen | `0` ohne kritische Verstöße, `1` bei kritischen Verstößen, `2` bei Fehlern | – |

## `UiAccessibilityAuditRunner.Finding`

```text
static final record UiAccessibilityAuditRunner.Finding
```

Ein Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rule` | `String` | Regel-ID |
| `severity` | `UiAccessibilityAuditRunner.Severity` | Schwere |
| `screen` | `String` | Screen-Name |
| `path` | `String` | Widget-Pfad `screen/Klasse[Index]#id/...` |
| `message` | `String` | Beschreibung |
| `measured` | `double` | gemessener Wert (dp bzw. Kontrastverhältnis, `0` bei Namensregel) |
| `required` | `double` | geforderter Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String rule, UiAccessibilityAuditRunner.Severity severity, String screen, String path, String message, double measured, double required)` | – | `rule`<br>`severity`<br>`screen`<br>`path`<br>`message`<br>`measured`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String rule()` | – | – | – | – |
| `UiAccessibilityAuditRunner.Severity severity()` | – | – | – | – |
| `String screen()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `double measured()` | – | – | – | – |
| `double required()` | – | – | – | – |

## `UiAccessibilityAuditRunner.Options`

```text
static final record UiAccessibilityAuditRunner.Options
```

Prüfeinstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | logische Breite des Layoutlaufs |
| `height` | `float` | logische Höhe des Layoutlaufs |
| `dpScale` | `float` | Layoutpixel je dp (`> 0`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `UiAccessibilityAuditRunner.Options` | – | Standard: `1920 x 1080`, ein Pixel je dp. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(float width, float height, float dpScale)` | Validiert die Werte. | `width`: Breite<br>`height`: Höhe<br>`dpScale`: Pixel je dp | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float dpScale()` | – | – | – | – |

## `UiAccessibilityAuditRunner.Report`

```text
static final record UiAccessibilityAuditRunner.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `options` | `UiAccessibilityAuditRunner.Options` | verwendete Einstellungen |
| `screens` | `List<String>` | geprüfte Screens |
| `skipped` | `Map<String, String>` | nicht aufgebaute Screens mit Grund |
| `widgets` | `int` | Anzahl geprüfter sichtbarer Knoten |
| `findings` | `List<UiAccessibilityAuditRunner.Finding>` | Befunde in Baumreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(UiAccessibilityAuditRunner.Options options, List<String> screens, Map<String, String> skipped, int widgets, List<UiAccessibilityAuditRunner.Finding> findings)` | – | `options`<br>`screens`<br>`skipped`<br>`widgets`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long criticalCount()` | Zählt kritische Befunde. | – | Anzahl | – |
| `String toJson()` | Serialisiert den Bericht. | – | formatiertes JSON | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiAccessibilityAuditRunner.Options options()` | – | – | – | – |
| `List<String> screens()` | – | – | – | – |
| `Map<String, String> skipped()` | – | – | – | – |
| `int widgets()` | – | – | – | – |
| `List<UiAccessibilityAuditRunner.Finding> findings()` | – | – | – | – |

## `UiAccessibilityAuditRunner.Severity`

```text
static final enum UiAccessibilityAuditRunner.Severity
```

Schwere eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRITICAL` | Verstoß, der den CLI-Lauf scheitern lässt. |
| `WARNING` | Hinweis ohne Einfluss auf den Exit-Code. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiAccessibilityAuditRunner.Severity[] values()` | – | – | – | – |
| `static UiAccessibilityAuditRunner.Severity valueOf(String name)` | – | `name` | – | – |

## `UiAudioThemeSheet`

```text
final class UiAudioThemeSheet
```

Zentrale Zuordnung von Widget-Rollen zu UI-Klängen, Tonhöhen-Jitter und Ducking (`#1946`). Widgets speichern nur ihre Rolle; der Token wird erst beim Abspielen aufgelöst, sodass ein Überschreiben sofort für alle Widgets der Rolle gilt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUTTON_PRIMARY` | `String` | `"button.primary"` | Rolle für Schaltflächen. |
| `TAB` | `String` | `"tab"` | Rolle für Reiter. |
| `MODAL_OPEN` | `String` | `"modal.open"` | Rolle beim Öffnen eines modalen Screens. |
| `SLIDER_TICK` | `String` | `"slider.tick"` | Rolle für Schieberegler-Schritte. |
| `WIDGET` | `String` | `"widget"` | Rolle aller übrigen Widgets. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiAudioThemeSheet()` | Erzeugt das Standard-Theme mit leisen synthetischen Ticks. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiAudioThemeSheet override(String role, UiAudioThemeSheet.Token token)` | Überschreibt oder ergänzt den Token einer Rolle. | `role`: Rolle<br>`token`: neuer Token | dieses Theme | – |
| `UiAudioThemeSheet.Token resolve(String role)` | Löst eine Rolle auf; unbekannte Rollen fallen auf `WIDGET` zurück. | `role`: Rolle | aktueller Token | – |
| `static String roleOf(UiNode node)` | Liefert die Rolle eines Widgets: ausdrücklich gesetzt oder nach Typ. | `node`: Widget | Rolle | – |

## `UiAudioThemeSheet.Token`

```text
static final record UiAudioThemeSheet.Token
```

Audio-Token einer Rolle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cue` | `String` | `tone:<Hz>`, Cue-ID oder Asset-Pfad |
| `volume` | `float` | Lautstärke in `[0, 1]` |
| `pitchJitter` | `float` | maximale zufällige Tonhöhenabweichung (`0.02` = 2 %) |
| `duckGain` | `float` | Absenkung von Musik/Ambiente, `1` ohne Ducking |
| `duckSeconds` | `double` | Dauer der Absenkung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(String cue, float volume, float pitchJitter, float duckGain, double duckSeconds)` | Prüft die Wertebereiche. | `cue`<br>`volume`<br>`pitchJitter`<br>`duckGain`<br>`duckSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String cue()` | – | – | – | – |
| `float volume()` | – | – | – | – |
| `float pitchJitter()` | – | – | – | – |
| `float duckGain()` | – | – | – | – |
| `double duckSeconds()` | – | – | – | – |

## `UiBindingExpression`

```text
final class UiBindingExpression
```

Einmal übersetzter Bindungsausdruck der Direktiven `bind(…)`, `twoWay($pfad)` und `expr(…)` (`#1829`). Der Ausdruck wird zu einem Baum aus Lambdas kompiliert (keine Reflection, kein erneutes Parsen je Frame) und lässt sich gegen ein Pfad-Schema typprüfen. Grammatik: Zahlen, Zeichenketten, `true`/`false`, `$pfad.teil`, Klammern, `! - * / % + - < <= > >= == != && || ?:`. `+` verkettet, sobald eine Seite eine Zeichenkette ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingExpression.Kind directiveOf(String raw)` | Erkennt eine Direktive in einem Eigenschaftswert. | `raw`: Wert wie `bind($a + 1)`, `twoWay($a)` oder `expr: $a > 0` | Art oder `null`, wenn es keine Direktive ist | – |
| `static UiBindingExpression compile(String raw)` | Übersetzt den Inhalt einer Direktive. | `raw`: Wert, für den `directiveOf(String)` nicht `null` liefert | Ausdruck | `IllegalArgumentException`: bei Syntaxfehlern |
| `Object evaluate(StateStore state)` | Wertet gegen den State aus. | `state`: Variablen | Zahl, Zeichenkette, Wahrheitswert oder `null` | – |
| `UiBindingExpression.Type check(Function<String, UiBindingExpression.Type> schema, List<String> errors)` | Typprüfung gegen ein Schema. | `schema`: Typ je Pfad; `null` bedeutet unbekannter Pfad<br>`errors`: sammelt Fehlermeldungen | Ergebnistyp | – |
| `Set<String> paths()` | Verwendete Pfade ohne `$`. | – | Pfade | – |
| `boolean isSinglePath()` | Ob der Ausdruck genau ein Pfad ist (Voraussetzung für `twoWay`). | – | `true` bei `$pfad` | – |
| `static String format(Object value)` | Darstellung eines Ergebnisses als Text; ganze Zahlen ohne `.0`. | `value`: Wert | Text, für `null` leer | – |
| `String toString()` | – | – | – | – |

## `UiBindingExpression.Kind`

```text
static final enum UiBindingExpression.Kind
```

Art der Direktive.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BIND` | Reaktiv: folgt dem State. |
| `TWO_WAY` | Reaktiv in beide Richtungen. |
| `EXPR` | Einmalig beim Aufbau berechnet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingExpression.Kind[] values()` | – | – | – | – |
| `static UiBindingExpression.Kind valueOf(String name)` | – | `name` | – | – |

## `UiBindingExpression.Type`

```text
static final enum UiBindingExpression.Type
```

Statischer Typ eines Ausdrucks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Zahl. |
| `STRING` | Zeichenkette. |
| `BOOLEAN` | Wahrheitswert. |
| `UNKNOWN` | Nicht statisch bestimmbar. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingExpression.Type[] values()` | – | – | – | – |
| `static UiBindingExpression.Type valueOf(String name)` | – | `name` | – | – |

## `UiCanvasParticleSystem`

```text
class UiCanvasParticleSystem extends UiNode implements AutoCloseable
```

UI-Partikel als gewöhnlicher Knoten (`#1947`): was davor im Baum steht, liegt darunter, was danach kommt, darüber. Alle Partikel gehen in einem instanziierten Draw-Call (`SdfUiBoxShader`) ins Ziel. Bei reduzierter Bewegung stehen die Partikel still (kein Altern) und neue Ausbrüche entfallen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiCanvasParticleSystem(int capacity, BooleanSupplier reduceMotion, long seed)` | Erzeugt das System. | `capacity`: größte Zahl gleichzeitiger Partikel<br>`reduceMotion`: live gelesen, z. B. `preferences::isReduceMotion`<br>`seed`: Startwert der Zufallsfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int burst(UiCanvasParticleSystem.Effect effect, float x, float y, int count)` | Startet Partikel an einem Punkt relativ zum Knoten. | `effect`: Art<br>`x`: X in logischen Pixeln<br>`y`: Y in logischen Pixeln<br>`count`: Wunschzahl, begrenzt auf die freie Kapazität | tatsächlich erzeugte Zahl | – |
| `int activeCount()` | Zahl der lebenden Partikel. | – | Anzahl | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void close()` | – | – | – | – |

## `UiCanvasParticleSystem.Effect`

```text
static final enum UiCanvasParticleSystem.Effect
```

Art eines Ausbruchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEVEL_UP` | Aufsteigende goldene Funken (Level-Up). |
| `CARD_GLITTER` | Kurzes Glitzern an Ort und Stelle (Karten). |
| `CONFETTI` | Fallendes Konfetti. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiCanvasParticleSystem.Effect[] values()` | – | – | – | – |
| `static UiCanvasParticleSystem.Effect valueOf(String name)` | – | `name` | – | – |

## `UiCssSizes`

```text
final class UiCssSizes
```

Layout-Pass für Maßausdrücke (`#1855`) und `aspect-ratio` (`#1856`). `Screen#layout` ruft `apply` bis zur Stabilität und danach `finish`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float parseRatio(String value)` | Liest ein Seitenverhältnis (`16/9`, `16:9` oder Dezimalzahl). | `value`: Text | Breite durch Höhe | `IllegalArgumentException`: bei ungültigem Wert |
| `static boolean apply(UiNode node, float viewWidth, float viewHeight)` | Schreibt ausgewertete Maße in die Vorzugsgrößen. | `node`: Wurzel<br>`viewWidth`: Viewport-Breite<br>`viewHeight`: Viewport-Höhe | `true`, wenn sich etwas geändert hat (neues Layout nötig) | – |
| `static void finish(UiNode node)` | Erzwingt das Seitenverhältnis auf den aufgelösten Flächen, auch wenn ein Container eine Dimension gestreckt hat. | `node`: Wurzel | – | – |

## `UiDirectiveBinder`

```text
final class UiDirectiveBinder
```

Regeln und Verdrahtung der Bindungs-Direktiven an Screen-Widgets (`#1829`): `check` liefert dem Linter Diagnosen, `rewriteTwoWay`/`attach` nutzt der `ScreenAstBuilder`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> check(VJavaAst.ScreenItem item, Function<String, UiBindingExpression.Type> schema)` | Prüft alle Direktiven eines Screen-Elements (ohne Kinder). | `item`: Element<br>`schema`: Typ je StateStore-Pfad; `null` bedeutet unbekannt | Fehlermeldungen, leer wenn alles passt | – |

## `UiEvent`

```text
final record UiEvent
```

Bedienereignis der Oberfläche, unabhängig vom Eingabegerät (`#2015`): lokale Eingabe und Companion-Gerät erzeugen dasselbe Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktion, z. B. `use_item`, `travel` oder `advance` |
| `target` | `String` | Ziel der Aktion (Gegenstands- oder Orts-ID) oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiEvent(String action, String target)` | Prüft die Aktion und ersetzt ein fehlendes Ziel durch Leertext. | `action`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String target()` | – | – | – | – |

## `UiEventReplayHarness`

```text
final class UiEventReplayHarness
```

Zeichnet Maus-, Tastatur-, Fokus- und Größen-Ereignisse mit Zeitstempel auf und spielt sie deterministisch ab (`#1957`). Alle Ereignisse laufen über dieselbe Zustellung, die Zeit kommt aus dem Log und nicht aus der Uhr.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiEventReplayHarness(ScreenManager screens)` | Erzeugt das Harness. | `screens`: Oberfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(long millis, UiEventReplayHarness.Type type, float x, float y, int code, int mods)` | Stellt ein Ereignis zu und zeichnet es auf. | `millis`: Zeit seit Aufnahmebeginn, nicht fallend<br>`type`: Art<br>`x`: X<br>`y`: Y<br>`code`: Code<br>`mods`: Modifier | – | – |
| `String toJson()` | Log als JSON. | – | JSON-Liste | – |
| `int replay(String json)` | Spielt ein Log ab. | `json`: Ausgabe von `toJson()` | Anzahl der Ereignisse | – |
| `String stateHash()` | Prüfsumme des sichtbaren Zustands: Screens, Widgetbaum, Lage, Zustände und Werte. | – | SHA-256 als Hex-Text | – |

## `UiEventReplayHarness.Event`

```text
static final record UiEventReplayHarness.Event
```

Ein Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `millis` | `long` | Zeit seit Aufnahmebeginn |
| `type` | `UiEventReplayHarness.Type` | Art |
| `x` | `float` | X, Breite oder Radweg |
| `y` | `float` | Y oder Höhe |
| `code` | `int` | Taste, Maustaste oder Zeichen |
| `mods` | `int` | Modifier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long millis, UiEventReplayHarness.Type type, float x, float y, int code, int mods)` | – | `millis`<br>`type`<br>`x`<br>`y`<br>`code`<br>`mods` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long millis()` | – | – | – | – |
| `UiEventReplayHarness.Type type()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `int code()` | – | – | – | – |
| `int mods()` | – | – | – | – |

## `UiEventReplayHarness.Type`

```text
static final enum UiEventReplayHarness.Type
```

Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Zeiger bewegt. |
| `DOWN` | Maustaste gedrückt. |
| `UP` | Maustaste losgelassen. |
| `SCROLL` | Mausrad. |
| `KEY` | Taste. |
| `CHAR` | Zeichen. |
| `FOCUS` | Fokus weiter (`code = 0`) oder zurück (`code = 1`). |
| `RESIZE` | Fenstergröße geändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiEventReplayHarness.Type[] values()` | – | – | – | – |
| `static UiEventReplayHarness.Type valueOf(String name)` | – | `name` | – | – |

## `UiGestureRecognizer`

```text
final class UiGestureRecognizer
```

Gesten-Arena vor Scroll-Containern (`#1929`). Pinch, Rotation und Long-Press kommen aus `TouchGestureRecognizer`; hier entscheidet ein Schwellenwinkel deterministisch zwischen Zoom/Drehen und Scrollen, dazu Rand-Wischgesten und Maus (Ziehen als ein Finger, Strg+Rad als Zoom). Die Entscheidung bleibt bis zum Loslassen aller Finger bestehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiGestureRecognizer(Rect2f area, UiGestureRecognizer.Listener listener)` | Erzeugt die Arena. | `area`: Fläche (für Randgesten)<br>`listener`: Empfänger | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setArea(Rect2f bounds)` | Setzt die Fläche. | `bounds`: Fläche | – | – |
| `void setThresholdDegrees(double degrees)` | Schwellenwinkel: Zwei Finger, deren Bewegungsrichtungen weniger voneinander abweichen, scrollen; darüber wird gezoomt oder gedreht. | `degrees`: Grad in `(0, 180)` | – | – |
| `UiGestureRecognizer.Verdict verdict()` | Aktueller Sieger. | – | Verdict | – |
| `void process(TouchGestureRecognizer.TouchPoint point)` | Verarbeitet einen Zeigerpunkt. | `point`: Zeiger | – | – |
| `void poll(long timestampNanos)` | Prüft zeitbasierte Gesten (Long-Press). | `timestampNanos`: Zeit | – | – |
| `void mouseWheel(float x, float y, double scrollY, boolean control)` | Mausrad: mit Strg Zoom, sonst Scrollen. | `x`: Zeiger X<br>`y`: Zeiger Y<br>`scrollY`: Rad<br>`control`: Strg gedrückt | – | – |

## `UiGestureRecognizer.Edge`

```text
static final enum UiGestureRecognizer.Edge
```

Rand, an dem eine Wischgeste beginnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |
| `TOP` | Oben. |
| `BOTTOM` | Unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiGestureRecognizer.Edge[] values()` | – | – | – | – |
| `static UiGestureRecognizer.Edge valueOf(String name)` | – | `name` | – | – |

## `UiGestureRecognizer.Listener`

```text
static interface UiGestureRecognizer.Listener
```

Empfänger der Ergebnisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onScroll(float dx, float dy)` | Scrollbewegung. | `dx`: Pixel<br>`dy`: Pixel | – | – |
| `void onGesture(TouchGestureRecognizer.GestureEvent event)` | Erkannte Multi-Touch-Geste (Pinch, Rotation, Long-Press). | `event`: Ereignis | – | – |
| `void onEdgeSwipe(UiGestureRecognizer.Edge edge)` | Abgeschlossene Rand-Wischgeste. | `edge`: Ausgangsrand | – | – |
| `void onWheelZoom(float factor, float x, float y)` | Zoom per Maus. | `factor`: Faktor<br>`x`: Zentrum X<br>`y`: Zentrum Y | – | – |

## `UiGestureRecognizer.Verdict`

```text
static final enum UiGestureRecognizer.Verdict
```

Sieger der Arena.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDECIDED` | Noch offen. |
| `SCROLL` | Der Scroll-Container erhält die Bewegung. |
| `ZOOM` | Zoom oder Drehung. |
| `EDGE_SWIPE` | Wischen vom Rand. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiGestureRecognizer.Verdict[] values()` | – | – | – | – |
| `static UiGestureRecognizer.Verdict valueOf(String name)` | – | `name` | – | – |

## `UiLabel`

```text
@interface UiLabel
```

Beschriftung einer Record-Komponente für `RecordSchemaFormBuilder` (`#1932`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value()` | Angezeigter Text. | – | Beschriftung | – |

## `UiLayoutDirection`

```text
final enum UiLayoutDirection
```

Schreib- und Layoutrichtung der Oberfläche (`#2634`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LTR` | Links nach rechts. |
| `RTL` | Rechts nach links (Arabisch, Hebräisch, Persisch, Urdu …). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiLayoutDirection[] values()` | – | – | – | – |
| `static UiLayoutDirection valueOf(String name)` | – | `name` | – | – |
| `static UiLayoutDirection forLanguage(String language)` | Leitet die Richtung aus einer Sprachkennung ab. Erkannt werden BCP-47-/POSIX-Kennungen (`ar_SA`, `ar-EG`, `he`) sowie ausgeschriebene Sprachnamen (`arabic`). | `language`: Sprachkennung, darf `null` sein | `RTL` für rechts-nach-links-Sprachen, sonst `LTR` | – |

## `UiNode`

```text
abstract class UiNode
```

Base layout and interaction node for all KAGAYAKI declarative UI containers and widgets.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int activeModifiers()` | Liefert die beim laufenden Maus-Ereignis gehaltenen GLFW-Modifikatoren (gesetzt vom `ScreenManager`; Maus-Dispatch selbst trägt keine Maske). | – | GLFW-Modifikator-Bitmaske | – |
| `Map<String, String> getThemeStyle()` | Liefert die Theme-Bindungen dieses Knotens (`#1842`): Eigenschaft zu `var(--token)`-Ausdruck bzw. lokale Token-Überschreibung (`--name` zu Wert). | – | unveränderliche Zuordnung | – |
| `UiNode setThemeStyle(Map<String, String> style)` | Setzt die Theme-Bindungen; angewendet werden sie von `UiThemeTokenSheet`. | `style`: Zuordnung (darf `null` sein) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | Computes preferred dimensions given available container space. | `availableWidth`: available width in logical pixels<br>`availableHeight`: available height in logical pixels | desired `Vec2f` dimensions | – |
| `void layout(Rect2f resolvedBounds)` | Assigns resolved layout bounds and recursively lays out children. | `resolvedBounds`: resolved bounds in logical canvas coordinates | – | – |
| `void update(double dt)` | Advances animations/timers for this node and visible children. | `dt`: frame delta in seconds | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | Renders this node and its visible children via `RenderPipeline2D`. | `pipeline`: active 2D render pipeline<br>`fontManager`: font manager (nullable in headless tests)<br>`textureManager`: texture manager (nullable in headless tests)<br>`elapsedSeconds`: total elapsed clock seconds for animated text/effects | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | Dispatches a mouse move event in logical canvas coordinates and updates `hovered`. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | deepest hovered interactive node, if any | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | Dispatches a mouse button press event in top-down z-order (last child first). | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`button`: GLFW mouse button code | `true` if consumed by this node or a descendant | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | Dispatches a mouse button release event. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`button`: GLFW mouse button code | `true` if handled | – |
| `boolean dispatchMouseScroll(float lx, float ly, double scrollY)` | Dispatches mouse wheel scrolling inside bounds. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`scrollY`: scroll wheel delta | `true` if consumed | – |
| `boolean dispatchKeyPressed(int key, int mods)` | Dispatches a key press to this node or its children. | `key`: GLFW key code<br>`mods`: active GLFW modifier flags | `true` if consumed | – |
| `boolean dispatchCharTyped(char ch)` | Dispatches a typed Unicode character to this node or its children. | `ch`: typed Unicode character | `true` if consumed | – |
| `void setHoveredDeep(boolean hovered)` | Sets the hoveredDeep value. | `hovered`: the hovered argument | – | – |
| `UiNode addChild(UiNode child)` | Executes `addChild`. | `child`: the child argument | the resulting value | – |
| `boolean removeChild(UiNode child)` | Executes `removeChild`. | `child`: the child argument | the resulting value | – |
| `void clearChildren()` | Executes `clearChildren`. | – | – | – |
| `List<UiNode> getChildren()` | Returns the children value. | – | the resulting value | – |
| `UiNode getParent()` | Returns the parent value. | – | the resulting value | – |
| `Rect2f getContentBounds()` | Returns the contentBounds value. | – | the resulting value | – |
| `UiNode setPadding(float all)` | Sets the padding value. | `all`: the all argument | the resulting value | – |
| `UiNode setPadding(float horizontal, float vertical)` | Executes `setPadding`. | `horizontal`: the horizontal argument<br>`vertical`: the vertical argument | the resulting value | – |
| `UiNode setPadding(float left, float top, float right, float bottom)` | Executes `setPadding`. | `left`: the left argument<br>`top`: the top argument<br>`right`: the right argument<br>`bottom`: the bottom argument | the resulting value | – |
| `String getId()` | Returns the id value. | – | the resulting value | – |
| `UiNode setId(String id)` | Sets the id value. | `id`: the id argument | the resulting value | – |
| `Rect2f getBounds()` | Returns the bounds value. | – | the resulting value | – |
| `UiNode setBounds(Rect2f bounds)` | Sets the bounds value. | `bounds`: the bounds argument | the resulting value | – |
| `float getPreferredWidth()` | Returns the preferredWidth value. | – | the resulting value | – |
| `UiNode setPreferredWidth(float w)` | Sets the preferredWidth value. | `w`: the w argument | the resulting value | – |
| `float getPreferredHeight()` | Returns the preferredHeight value. | – | the resulting value | – |
| `UiNode setPreferredHeight(float h)` | Sets the preferredHeight value. | `h`: the h argument | the resulting value | – |
| `UiNode setPreferredSize(float w, float h)` | Executes `setPreferredSize`. | `w`: the w argument<br>`h`: the h argument | the resulting value | – |
| `float getPaddingLeft()` | Returns the paddingLeft value. | – | the resulting value | – |
| `float getPaddingTop()` | Returns the paddingTop value. | – | the resulting value | – |
| `float getPaddingRight()` | Returns the paddingRight value. | – | the resulting value | – |
| `float getPaddingBottom()` | Returns the paddingBottom value. | – | the resulting value | – |
| `boolean isVisible()` | Returns whether visible is active. | – | the resulting value | – |
| `UiNode setVisible(boolean visible)` | Sets the visible value. | `visible`: the visible argument | the resulting value | – |
| `boolean isEnabled()` | Returns whether enabled is active. | – | the resulting value | – |
| `UiNode setEnabled(boolean enabled)` | Sets the enabled value. | `enabled`: the enabled argument | the resulting value | – |
| `int getTabIndex()` | Manueller Platz in der Tab-Reihenfolge (`#1903`): positive Werte zuerst und aufsteigend, `0` in Baumreihenfolge, negative werden von Tab übersprungen. | – | Tab-Index | – |
| `UiNode setTabIndex(int index)` | Setzt den Tab-Index (`#1903`). | `index`: Tab-Index | dieser Knoten | – |
| `boolean isFocusable()` | Returns whether focusable is active. | – | the resulting value | – |
| `UiNode setFocusable(boolean focusable)` | Sets the focusable value. | `focusable`: the focusable argument | the resulting value | – |
| `boolean isHovered()` | Returns whether hovered is active. | – | the resulting value | – |
| `boolean isFocused()` | Returns whether focused is active. | – | the resulting value | – |
| `UiNode setFocused(boolean focused)` | Sets the focused value. | `focused`: the focused argument | the resulting value | – |
| `boolean isPressed()` | Returns whether pressed is active. | – | the resulting value | – |
| `float getAlpha()` | Returns the alpha value. | – | the resulting value | – |
| `UiNode setAlpha(float alpha)` | Sets the alpha value. | `alpha`: the alpha argument | the resulting value | – |
| `String getBackgroundColorHex()` | Returns the backgroundColorHex value. | – | the resulting value | – |
| `UiNode setBackgroundColorHex(String hex)` | Sets the backgroundColorHex value. | `hex`: the hex argument | the resulting value | – |
| `String getBorderColorHex()` | Returns the borderColorHex value. | – | the resulting value | – |
| `UiNode setBorderColorHex(String hex)` | Sets the borderColorHex value. | `hex`: the hex argument | the resulting value | – |
| `float getBorderThickness()` | Returns the borderThickness value. | – | the resulting value | – |
| `UiNode setBorderThickness(float t)` | Sets the borderThickness value. | `t`: the t argument | the resulting value | – |
| `float getCornerRadius()` | Returns the cornerRadius value. | – | the resulting value | – |
| `UiNode setCornerRadius(float r)` | Sets the cornerRadius value. | `r`: the r argument | the resulting value | – |
| `String getAudioRole()` | Liefert die Audio-Rolle für das `UiAudioThemeSheet` (`#1946`). | – | Rolle oder `null` für die Rolle nach Widget-Typ | – |
| `UiNode setAudioRole(String role)` | Setzt die Audio-Rolle, z. B. `button.primary`. | `role`: Rolle oder `null` | dieser Knoten | – |
| `String getTooltipText()` | Returns the hover tooltip text associated with this UI node. | – | tooltip text (empty string if unset) | – |
| `UiNode setTooltipText(String tooltipText)` | Sets hover tooltip text shown when the pointer rests over this UI node. | `tooltipText`: tooltip text (null treated as empty) | `this` | – |
| `boolean isMirrored()` | Liefert, ob dieser Knoten gerade horizontal gespiegelt (RTL) angeordnet ist (`#2634`). Widgets mit interner Laufrichtung (Fortschrittsbalken, Scrollbar, Navigationspfeile) werten das Flag beim Zeichnen aus. | – | `true` bei aktivem RTL-Spiegeln | – |
| `List<UiResponsive.Rule> getResponsiveRules()` | Liefert die responsiven `@media`-/`@container`-Regeln dieses Knotens (`#1846`). | – | unveränderliche Regelliste | – |
| `UiNode setResponsiveRules(List<UiResponsive.Rule> rules)` | Setzt die responsiven Regeln; ausgewertet werden sie bei jedem `Screen#layout(float, float)`. | `rules`: Regeln (darf `null` sein) | `this` | – |
| `int getZIndex()` | Liefert den `z-index` dieses Knotens (`#1852`). | – | Stapelwert, Standard `0` | – |
| `UiNode setZIndex(int value)` | Setzt den `z-index` gegenüber den Geschwistern. Jeder Knoten bildet für seine Kinder einen eigenen Stapelkontext (`isolation: isolate` gilt damit immer): Kinder durchbrechen nie die Ebene ihres Elternteils. | `value`: Stapelwert; höher liegt weiter oben, bei Gleichstand zählt die Kind-Reihenfolge | `this` | – |
| `UiStateStyles getStateStyles()` | Liefert die Pseudo-Klassen-Styles (`#1861`). | – | Styles oder `null` | – |
| `UiNode setStateStyles(UiStateStyles styles)` | Setzt die Pseudo-Klassen-Styles; sie überlagern beim Zeichnen die Grundwerte. | `styles`: Styles oder `null` | `this` | – |
| `boolean isInvalid()` | Liefert, ob der Knoten als ungültig markiert ist (`:invalid`). | – | `true` bei ungültiger Eingabe | – |
| `UiNode setInvalid(boolean value)` | Markiert den Knoten als ungültig. | `value`: `true` bei ungültiger Eingabe | `this` | – |
| `UiNode setAspectRatio(float ratio)` | Setzt das Seitenverhältnis Breite/Höhe (`#1856`); wirkt, wenn höchstens eine Dimension vorgegeben ist. | `ratio`: Verhältnis, `0` schaltet ab | `this` | – |
| `float getAspectRatio()` | Liefert das Seitenverhältnis. | – | Breite durch Höhe oder `0` | – |
| `UiNode setSizeExpressions(CssExpression width, CssExpression height)` | Setzt vorkompilierte Maßausdrücke (`#1855`); ausgewertet werden sie bei jedem Screen-Layout. | `width`: Breite oder `null`<br>`height`: Höhe oder `null` | `this` | – |

## `UiPolishAndServices`

```text
final class UiPolishAndServices
```

Cohesive suite of runtime UI polish, accessibility, layout auditing, skinning, and interactive HUD helpers completing Wave P2-5 Chapter 5 goals (`#0358`–`#0425`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f applySafezoneMargin(Rect2f baseBounds, PreferencesState prefs, float logicalWidth, float logicalHeight)` | Computes horizontal safezone-inset bounds honoring `PreferencesState#getSafezoneMarginPx()` symmetrically (`#0398`). | `baseBounds`: unpadded edge HUD bounds<br>`prefs`: active preferences state<br>`logicalWidth`: logical canvas width<br>`logicalHeight`: logical canvas height | clamped bounds inside safezone margins | – |

## `UiPolishAndServices.AdaptiveDialogueBoxCalculator`

```text
static final class UiPolishAndServices.AdaptiveDialogueBoxCalculator
```

Calculates adaptive dialogue container height for long translations and speaker plaque alignment based on active character X coordinate (`#0416`, `#0417`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeBoxHeight(float baseHeight, int lineCount, float lineHeightPx)` | Computes adaptive dialogue box height preventing overflow when wrapped lines exceed 4. | `baseHeight`: default box height (e.g. `250 px`)<br>`lineCount`: wrapped dialogue line count<br>`lineHeightPx`: height per wrapped line | adaptive height `>= baseHeight` | – |
| `static UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment computeNameBoxAlignment(float speakerStageX, float logicalWidth)` | Determines horizontal speaker plaque alignment from speaker sprite stage X (`[0..1920]`). | `speakerStageX`: speaker center X position in logical pixels<br>`logicalWidth`: logical stage width | `NameBoxAlignment` | – |

## `UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment`

```text
static final enum UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment
```

Plaque alignment relative to character stage position.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Align speaker plaque left above left-stage characters. |
| `CENTER` | Align speaker plaque center above centered characters or narrator. |
| `RIGHT` | Align speaker plaque right above right-stage characters. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment[] values()` | – | – | – | – |
| `static UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment valueOf(String name)` | – | `name` | – | – |

## `UiPolishAndServices.BubbleCollisionResolver`

```text
static final class UiPolishAndServices.BubbleCollisionResolver
```

Resolves vertical collisions among simultaneous speech bubbles while keeping character eye exclusion rectangles unobstructed (`#0380`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Rect2f> resolveOverlaps(List<Rect2f> bubbles, List<Rect2f> eyeZones, float paddingPx)` | Adjusts bubble rectangles in place so no two bubbles overlap and none cover eye zones. | `bubbles`: mutable list of bubble bounds<br>`eyeZones`: head/eye exclusion rectangles<br>`paddingPx`: minimum separation gap in pixels | resolved non-overlapping list of `Rect2f` bounds | – |

## `UiPolishAndServices.ChoiceHistoryTracker`

```text
static final class UiPolishAndServices.ChoiceHistoryTracker
```

Tracks previously picked menu options globally inside `PersistentAccess` across playthroughs and saves (`#0422`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void recordChoice(PersistentAccess persistent, String labelName, String optionText)` | Records that `optionText` under `labelName` was chosen previously. | `persistent`: persistent cross-save store<br>`labelName`: menu label identifier<br>`optionText`: visible option text | – | – |
| `static boolean wasPreviouslyChosen(PersistentAccess persistent, String labelName, String optionText)` | Returns whether `optionText` under `labelName` was already picked before. | `persistent`: persistent cross-save store<br>`labelName`: menu label identifier<br>`optionText`: visible option text | `true` if chosen in any prior run | – |

## `UiPolishAndServices.ControlLegendFormatter`

```text
static final class UiPolishAndServices.ControlLegendFormatter
```

Generates live keyboard &amp; controller binding legend strings for About/Help overlays reflecting custom remappings (`#1004`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControlLegendFormatter()` | Creates a `ControlLegendFormatter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> formatBindings(KeybindingRemapper remapper, String language)` | Formats ordered legend rows from `remapper` (`#1004`). | `remapper`: keybinding remapper (must not be `null`)<br>`language`: locale language code (`"de"` or `"en"`) | immutable list of `"action: keyName"` legend lines | – |

## `UiPolishAndServices.DialoguePunctuationPacer`

```text
static final class UiPolishAndServices.DialoguePunctuationPacer
```

Evaluates punctuation pauses (`180 ms`) and explicit `{p}` cues during typewriter text reveal, disabling all pauses when instant text mode is active (`#0384`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PUNCTUATION_PAUSE_SEC` | `double` | `0.18` | Standard punctuation pause duration in seconds. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double computePauseSeconds(char ch, boolean explicitCue, double textSpeedCps, double maxCps)` | Computes pause duration in seconds after character `ch` (or `{p}` tag), returning `0.0` when instant reveal (`textSpeedCps >= maxCps`) is active. | `ch`: revealed character<br>`explicitCue`: `true` when an explicit `{p}` pause tag was reached<br>`textSpeedCps`: active characters-per-second speed<br>`maxCps`: threshold treated as instant reveal | pause delay in seconds | – |

## `UiPolishAndServices.GalleryViewerController`

```text
static final class UiPolishAndServices.GalleryViewerController
```

Fullscreen CG zoom, pan, double-click Fit-to-Screen reset, and variation switcher backing `GalleryScreen` (`#0370`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GalleryViewerController()` | Creates a new CG gallery viewer controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setZoom(float zoom)` | Adjusts zoom clamped within `[1.0, 4.0]`. | `zoom`: target zoom scale | – | – |
| `void pan(float dx, float dy)` | Pans current CG view offset. | `dx`: delta X<br>`dy`: delta Y | – | – |
| `void onDoubleClickReset()` | Handles double-click resetting zoom cleanly to `1.0x` Fit-to-Screen and centering pan. | – | – | – |
| `int switchVariation(int delta, int totalVariations)` | Advances variation index wrapping around `totalVariations`. | `delta`: step (`+1` / `-1`)<br>`totalVariations`: total variation count | updated 0-based variation index | – |
| `float getZoom()` | Returns current zoom scale (`1.0`..`4.0`). | – | zoom factor | – |
| `float getPanX()` | Returns current X pan offset. | – | pan X | – |
| `float getPanY()` | Returns current Y pan offset. | – | pan Y | – |
| `int getVariationIndex()` | Returns active variation index. | – | variation index | – |

## `UiPolishAndServices.GameplayStatsPresenter`

```text
static final class UiPolishAndServices.GameplayStatsPresenter
```

Tracks live gameplay session statistics (pausing cleanly while menus are open) and formats main-menu completion badges alongside `EngineVersion` (`#0386`, `#0400`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameplayStatsPresenter()` | Creates a new gameplay statistics presenter. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tickPlayTime(double dt, boolean pauseMenuOpen)` | Advances active play timer unless the pause/main menu is currently open. | `dt`: delta seconds<br>`pauseMenuOpen`: `true` when pause overlay suppresses play time counting | – | – |
| `void updateStats(int readLines, int unlockedEndings, int totalEndings)` | Updates progression counters shown in About/Status and MainMenu screens. | `readLines`: number of dialogue lines read<br>`unlockedEndings`: number of discovered endings<br>`totalEndings`: total defined endings | – | – |
| `double getActivePlaySeconds()` | Returns accumulated active gameplay duration in seconds. | – | active play time in seconds | – |
| `int getCompletionPercent()` | Computes completion percentage `[0..100]` across discovered endings. | – | completion percent | – |
| `String formatMainMenuBadge()` | Formats the MainMenu status badge string showing completion percent and engine version. | – | main-menu badge text | – |

## `UiPolishAndServices.HotbarInventoryBinder`

```text
static final class UiPolishAndServices.HotbarInventoryBinder
```

Binds clickable UI inventory hotbar items to `$selected_item` in `StateStore` and optional label/use callbacks (`#0363`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotbarInventoryBinder()` | Creates a new hotbar inventory binder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerItem(String itemId, Runnable onSelect)` | Registers a usable item slot with an action callback. | `itemId`: item identifier<br>`onSelect`: optional callback triggered when item is selected | – | – |
| `void selectItem(String itemId, StateStore stateStore)` | Selects `itemId`, sets `selected_item` in `stateStore`, and runs its callback. | `itemId`: selected item identifier<br>`stateStore`: active state store | – | – |

## `UiPolishAndServices.HoverGlossaryPreview`

```text
static final class UiPolishAndServices.HoverGlossaryPreview
```

Lightweight hover preview popup state for inline codex/glossary links that automatically dismisses on dialogue advance (`#0393`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoverGlossaryPreview()` | Creates a new hover glossary preview controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void showTerm(String termId, String summary)` | Activates the glossary hover preview for a term ID and summary. | `termId`: codex term identifier<br>`summary`: short explanation text | – | – |
| `void onDialogueAdvance()` | Clears active popup preview when advancing to the next dialogue line. | – | – | – |
| `boolean isVisible()` | Returns whether a glossary preview popup is active. | – | `true` if visible | – |
| `String getActiveSummary()` | Returns summary text shown in the hover popup. | – | summary text or null | – |

## `UiPolishAndServices.HudVisibilityController`

```text
static final class UiPolishAndServices.HudVisibilityController
```

Manages screenshot-friendly HUD hiding via `H` key or middle mouse click (`#0358`), refusing `H` whenever a `TextInput` currently holds keyboard focus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HudVisibilityController()` | Creates a new HUD visibility controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean toggleWithHKey(boolean textInputFocused)` | Handles pressing the `H` key. | `textInputFocused`: `true` if the user is typing in a text field | current HUD hidden state after handling | – |
| `boolean toggleWithMiddleClick()` | Toggles HUD visibility on middle mouse button click. | – | updated HUD hidden state | – |
| `boolean restoreOnPrimaryClick()` | Restores hidden HUD cleanly on the next standard mouse click. | – | `true` if this click restored a hidden HUD and should be consumed | – |
| `boolean isHudHidden()` | Returns whether dialogue box, quick menu, and HUD are currently hidden. | – | `true` when HUD is hidden | – |

## `UiPolishAndServices.InputDevicePromptFamily`

```text
static final enum UiPolishAndServices.InputDevicePromptFamily
```

Active input device family controlling prompt glyphs (`#0411`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Standard PC keyboard and mouse glyphs. |
| `XBOX` | Xbox / XInput controller glyphs. |
| `PLAYSTATION` | PlayStation controller glyphs. |
| `NINTENDO` | Nintendo Switch controller glyphs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiPolishAndServices.InputDevicePromptFamily[] values()` | – | – | – | – |
| `static UiPolishAndServices.InputDevicePromptFamily valueOf(String name)` | – | `name` | – | – |

## `UiPolishAndServices.MusicRoomSeekController`

```text
static final class UiPolishAndServices.MusicRoomSeekController
```

Seek bar and Repeat-One controller for `MusicRoomScreen` (`#0371`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicRoomSeekController()` | Creates a new music room seek controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTrackDurationSeconds(double trackDurationSeconds)` | Sets active track duration in seconds. | `trackDurationSeconds`: total duration in seconds | – | – |
| `double seekByProgressClick(float normalizedRatio)` | Seeks to normalized progress bar click position `[0..1]`, returning target second. | `normalizedRatio`: clicked X ratio along seek bar | target playback position in seconds | – |
| `boolean toggleRepeatOne()` | Toggles Repeat-One track looping mode. | – | new Repeat-One state | – |
| `double getPositionSeconds()` | Returns current playback position in seconds. | – | playback position | – |
| `boolean isRepeatOne()` | Returns whether Repeat-One is enabled. | – | `true` if Repeat-One is active | – |

## `UiPolishAndServices.PromptGlyphMapper`

```text
static final class UiPolishAndServices.PromptGlyphMapper
```

Automatically swaps UI action glyphs (`[Space]` vs `[A]` vs `[✕]`) according to the most recently observed input device (`#0411`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PromptGlyphMapper()` | Creates a new prompt glyph mapper defaulting to keyboard glyphs. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setActiveFamily(UiPolishAndServices.InputDevicePromptFamily family)` | Updates the active prompt glyph family from latest input event. | `family`: active device family | – | – |
| `UiPolishAndServices.InputDevicePromptFamily getActiveFamily()` | Returns the active prompt glyph family. | – | device family | – |
| `String getPromptGlyph(String action)` | Resolves the localized prompt glyph token for an abstract UI action (`confirm`, `cancel`, `menu`). | `action`: abstract action identifier | display glyph badge (e.g., `"[Space]"`, `"[A]"`, `"[✕]"`) | – |

## `UiPolishAndServices.SaveSlotMetaManager`

```text
static final class UiPolishAndServices.SaveSlotMetaManager
```

Manages custom save-slot labels, favorite write-protection pinning, and `1..9` keyboard page jumping (`#0392`, `#0401`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotMetaManager()` | Creates a new save-slot metadata manager. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void renameSlot(String slotId, String label)` | Renames a save slot with a player-chosen label. | `slotId`: save slot identifier<br>`label`: custom label | – | – |
| `String getSlotLabel(String slotId)` | Returns custom slot label if present. | `slotId`: save slot identifier | custom label or empty string | – |
| `void setPinned(String slotId, boolean pinned)` | Pins or unpins a save slot to protect against accidental overwrite/deletion. | `slotId`: save slot identifier<br>`pinned`: `true` to enable write protection | – | – |
| `boolean isPinned(String slotId)` | Returns whether `slotId` is favorite-pinned. | `slotId`: save slot identifier | `true` when write-protected | – |
| `boolean canModifySlot(String slotId, boolean explicitUnlock)` | Checks whether overwriting/deleting `slotId` is allowed unless explicitly unlocked. | `slotId`: save slot identifier<br>`explicitUnlock`: `true` when player explicitly confirmed unlocking | `true` if modification is permitted | – |
| `int jumpToPage(int pageNumber, int totalPages)` | Jumps directly to save-slot page `[1..9]` via number hotkeys. | `pageNumber`: requested 1-based page number<br>`totalPages`: maximum available pages | resulting active page number | – |
| `int getCurrentPage()` | Returns current 1-based page index. | – | active page | – |

## `UiPolishAndServices.SpeakerDimmingDirector`

```text
static final class UiPolishAndServices.SpeakerDimmingDirector
```

Smoothly dims non-speaking sprites to `0.72` alpha/brightness while brightening the active speaker to `1.0` over `0.15 s` (`#0361`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIM_ALPHA` | `float` | `0.72` | Canonical non-speaking brightness/alpha target. |
| `BLEND_DURATION_SECONDS` | `double` | `0.15` | Transition duration in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeakerDimmingDirector()` | Creates a new speaker dimming director. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setActiveSpeakerTag(String speakerTag)` | Sets the currently speaking character sprite tag. | `speakerTag`: speaking tag (null/blank means narrator, dimming none) | – | – |
| `void update(SceneController controller, double dt)` | Advances alpha interpolation across all active stage sprites on `controller`. | `controller`: active scene stage controller<br>`dt`: frame delta seconds | – | – |
| `float getSpriteBrightness(String spriteTag)` | Returns tracked alpha multiplier for `spriteTag`. | `spriteTag`: sprite tag | alpha in `[0.72, 1.0]` | – |

## `UiPolishAndServices.TabOrderAuditor`

```text
static final class UiPolishAndServices.TabOrderAuditor
```

Walks a `Screen` UI tree to verify keyboard focus/Tab reachability across visible focusable widgets (`#0981`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabOrderAuditor()` | Creates a `TabOrderAuditor`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> collectFocusableIds(Screen screen)` | Collects IDs of all visible, enabled, focusable widgets in pre-order traversal (`#0981`). | `screen`: UI screen to audit (must not be `null`) | immutable list of focusable node identifiers | – |

## `UiPolishAndServices.UiCue`

```text
static final enum UiPolishAndServices.UiCue
```

UI audio cues routed by `UiSoundCueRouter` (`#0381`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Pointer or keyboard focus entered a widget. |
| `CLICK` | Button or menu option activated. |
| `BACK` | Screen closed or navigated back. |
| `SAVE` | Game progress saved to a slot. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiPolishAndServices.UiCue[] values()` | – | – | – | – |
| `static UiPolishAndServices.UiCue valueOf(String name)` | – | `name` | – | – |

## `UiPolishAndServices.UiLayoutOverlapAuditor`

```text
static final class UiPolishAndServices.UiLayoutOverlapAuditor
```

Audits built-in `Screen`s across standard and compact resolutions (`1920x1080`, `1280x720`, `800x600`) to detect unintended sibling button overlaps (`#0419`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> findSiblingButtonOverlaps(List<Screen> screens, float width, float height)` | Audits sibling interactive widgets within `screens` at `(width, height)`. | `screens`: screens to lay out and inspect<br>`width`: logical test width<br>`height`: logical test height | list of overlap descriptions (empty means 0 overlaps) | – |

## `UiPolishAndServices.UiSkinRegistry`

```text
static final class UiPolishAndServices.UiSkinRegistry
```

Registers project-level `NineSliceDrawable` UI skins with seamless fallback to the default Dark-Slate vector style (`#0377`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiSkinRegistry()` | Creates an empty UI skin registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerSkin(String slotKey, NineSliceDrawable drawable)` | Registers a custom nine-slice skin under a widget slot key (e.g. `"dialogue_box"`). | `slotKey`: UI slot key<br>`drawable`: custom nine-slice border skin | – | – |
| `NineSliceDrawable resolveSkinOrFallback(String slotKey)` | Resolves a registered custom skin or returns `null` to trigger clean Dark-Slate fallback. | `slotKey`: UI slot key | registered `NineSliceDrawable`, or `null` for vector fallback | – |

## `UiPolishAndServices.UiSoundCueRouter`

```text
static final class UiPolishAndServices.UiSoundCueRouter
```

Routes UI sound cues while strictly honoring SFX mute (`volume <= 0`) (`#0381`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiSoundCueRouter()` | Creates a new UI sound cue router. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSfxVolume(float sfxVolume)` | Updates active SFX volume multiplier `[0, 1]`. | `sfxVolume`: normalized SFX gain | – | – |
| `float getSfxVolume()` | Returns configured SFX volume. | – | SFX gain in `[0, 1]` | – |
| `boolean trigger(UiPolishAndServices.UiCue cue)` | Emits a UI sound cue if SFX gain is above zero. | `cue`: UI sound cue | `true` if the cue was emitted (not muted) | – |
| `List<UiPolishAndServices.UiCue> getEmittedCues()` | Returns unmodifiable list of recorded non-muted cues. | – | emitted UI cues | – |

## `UiPolishAndServices.UiWidgetTreeDumper`

```text
static final class UiPolishAndServices.UiWidgetTreeDumper
```

Debug inspector utility (`Shift+U`, `#0414`) formatting a readable widget tree dump with computed `Rect2f` layout bounds across all visible screens.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String dump(ScreenManager manager)` | Dumps all visible screens and nested `UiNode` bounds registered in `manager`. | `manager`: screen manager to inspect | structured multi-line hierarchy report | – |

## `UiPolishAndServices.WasdArenaHudGuide`

```text
static final class UiPolishAndServices.WasdArenaHudGuide
```

Walkable arena control hint banner tied to `wasd_init` / `wasd_stop` (`#0394`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BANNER_TEXT` | `String` | `"[WASD] Bewegen · [Leertaste] Springen · [Esc] Menü"` | Canonical German/localized control banner text. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WasdArenaHudGuide()` | Creates a new hidden WASD arena HUD guide. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void syncFromWasdState(boolean wasdActive)` | Updates guide visibility from active exploration state. | `wasdActive`: `true` when `wasd_init` is active | – | – |
| `boolean isVisible()` | Returns whether the WASD HUD guide is visible. | – | `true` if active | – |

## `UiRange`

```text
@interface UiRange
```

Zulässiger Zahlenbereich einer Record-Komponente für `RecordSchemaFormBuilder` (`#1932`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double min()` | Untergrenze. | – | Minimum | – |
| `double max()` | Obergrenze. | – | Maximum | – |

## `UiResponsive`

```text
final class UiResponsive
```

Responsive `@media`- und `@container`-Layout-Queries (`#1846`): schalten Flex-/Grid-Richtung, Schriftgrößen, Sichtbarkeit und Maße von Widgets anhand von Viewport-Aspect oder Breite des Elterncontainers um. In `.vjava` stehen die Regeln als Block innerhalb eines Widgets: flexbox direction=row: &#64;media (orientation: portrait): direction column &#64;container (max-width: 700): font\_size 18 Bedingungen sind `(feature: wert)`-Gruppen, mit `and` verknüpft. Features: `orientation` (`portrait`, `landscape`, `square`), `aspect`/`min-aspect`/`max-aspect` (Breite durch Höhe, geschrieben `9:16`, `9/16` oder als Dezimalzahl) sowie `min-width`, `max-width`, `min-height`, `max-height` in logischen Pixeln. `@media` wertet den Viewport aus, `@container` die Inhaltsfläche des Elternknotens. Überschreibbare Eigenschaften: `direction`, `wrap`, `gap` (Flexbox), `cols` (GridBox), `spacing` (VBox/HBox), `font_size` (Text, Button), `visible`, `alpha`, `width`, `height` (Pixel oder `%` des Elternknotens) sowie `xalign`/`yalign` (Kinder von `Fixed` mit Ausrichtung). Greift keine Regel mehr, kehrt der Knoten zu seinen ursprünglichen Werten zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PASSES` | `int` | `4` | Maximale Anzahl Layout-Durchläufe, bis die Regeln stabil sind. |
| `PROPERTIES` | `Set<String>` | – | Eigenschaften, die Regeln überschreiben dürfen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String encodeKey(UiResponsive.Kind kind, String condition, String property)` | Kodiert eine Regel-Eigenschaft als Schlüssel der `ScreenItem`-Eigenschaften, z. B. `@media (orientation: portrait)\|direction`. | `kind`: Art<br>`condition`: Bedingung<br>`property`: Eigenschaft | Schlüssel | – |
| `static boolean isRuleKey(String key)` | Liefert, ob der Schlüssel eine Regel kodiert. | `key`: Eigenschaftsschlüssel | `true` bei `@media`/`@container` | – |
| `static Map<String, String> plainProperties(Map<String, String> properties)` | Entfernt alle Regel-Schlüssel aus einer Eigenschaftszuordnung. | `properties`: Widget-Eigenschaften | Zuordnung ohne Regeln | – |
| `static List<UiResponsive.Rule> rulesOf(Map<String, String> properties)` | Dekodiert die Regeln aus Widget-Eigenschaften. | `properties`: Widget-Eigenschaften | Regeln in Reihenfolge der Bedingungen | `IllegalArgumentException`: bei ungültiger Bedingung oder Eigenschaft |
| `static List<String> check(Map<String, String> properties)` | Prüft die Regeln eines Widgets ohne Aufbau (für den Linter). | `properties`: Widget-Eigenschaften | Fehlermeldungen; leer, wenn alles gültig ist | – |
| `static boolean apply(UiNode root, float viewportWidth, float viewportHeight)` | Wertet die Regeln aller Knoten unterhalb von `root` aus und schreibt geänderte Eigenschaften. | `root`: Wurzel<br>`viewportWidth`: Viewport-Breite<br>`viewportHeight`: Viewport-Höhe | `true`, wenn sich mindestens eine Eigenschaft geändert hat (neues Layout nötig) | – |

## `UiResponsive.Kind`

```text
static final enum UiResponsive.Kind
```

Art der Abfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MEDIA` | Viewport-Abfrage. |
| `CONTAINER` | Abfrage der Elterncontainer-Fläche. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiResponsive.Kind[] values()` | – | – | – | – |
| `static UiResponsive.Kind valueOf(String name)` | – | `name` | – | – |
| `String keyword()` | Liefert das `.vjava`-Schlüsselwort. | – | `@media` oder `@container` | – |

## `UiResponsive.Rule`

```text
static final record UiResponsive.Rule
```

Eine Abfrage samt Überschreibungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `UiResponsive.Kind` | `Kind#MEDIA` oder `Kind#CONTAINER` |
| `condition` | `String` | Bedingung, z. B. `(orientation: portrait)` |
| `properties` | `Map<String, String>` | Eigenschaft zu Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rule(UiResponsive.Kind kind, String condition, Map<String, String> properties)` | Prüft Bedingung und Eigenschaften und kopiert die Zuordnung. | `kind`<br>`condition`<br>`properties` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiResponsive.Rule media(String condition, Map<String, String> properties)` | Erzeugt eine `@media`-Regel. | `condition`: Bedingung<br>`properties`: Überschreibungen | Regel | – |
| `static UiResponsive.Rule container(String condition, Map<String, String> properties)` | Erzeugt eine `@container`-Regel. | `condition`: Bedingung<br>`properties`: Überschreibungen | Regel | – |
| `boolean matches(UiResponsive.Size size)` | Prüft die Bedingung. | `size`: Viewport bzw. Containerfläche, je nach `kind()` | `true`, wenn alle Gruppen zutreffen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiResponsive.Kind kind()` | – | – | – | – |
| `String condition()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |

## `UiResponsive.Size`

```text
static final record UiResponsive.Size
```

Messgrößen, gegen die eine Bedingung geprüft wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | Breite in logischen Pixeln |
| `height` | `float` | Höhe in logischen Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Size(float width, float height)` | – | `width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `UiShaderEffectNode`

```text
class UiShaderEffectNode extends UiNode implements AutoCloseable
```

Container, der auf seinen Teilbaum einen Post-Effekt legt (`#1922`). Bei reduzierten Effekten werden die Kinder direkt gezeichnet; das Layout ist in beiden Fällen dasselbe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiShaderEffectNode(UiLayerPass.Effect effect, BooleanSupplier reducedEffects)` | Erzeugt den Effekt-Container. | `effect`: Effekt<br>`reducedEffects`: live gelesen, z. B. `preferences::isReduceMotion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiShaderEffectNode add(UiNode child)` | Fügt ein Kind hinzu. | `child`: Kind | `this` | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `void close()` | – | – | – | – |

## `UiSignalBindings`

```text
final class UiSignalBindings
```

Bindet `SignalNode`s aus `de.swfdtf.state` an `UiNode`-Eigenschaften (`#1824`). Die numerischen Bindungen (`alpha`, `visible`, `enabled`, Bar-Wert, bevorzugte Größe) sind im Steady-State allokationsfrei; Textbindungen erzeugen naturgemäß Strings, sofern der Signalwert kein String ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SignalBinding bindAlpha(UiNode node, SignalNode signal)` | Bindet `UiNode#setAlpha(float)`. | `node`: Knoten<br>`signal`: Signal (Wert 0..1) | Binding | – |
| `static SignalBinding bindVisible(UiNode node, SignalNode signal)` | Bindet `UiNode#setVisible(boolean)` (sichtbar bei Wert ≠ 0). | `node`: Knoten<br>`signal`: Signal | Binding | – |
| `static SignalBinding bindEnabled(UiNode node, SignalNode signal)` | Bindet `UiNode#setEnabled(boolean)` (aktiv bei Wert ≠ 0). | `node`: Knoten<br>`signal`: Signal | Binding | – |
| `static SignalBinding bindPreferredWidth(UiNode node, SignalNode signal)` | Bindet `UiNode#setPreferredWidth(float)`. | `node`: Knoten<br>`signal`: Signal (Pixel) | Binding | – |
| `static SignalBinding bindBarValue(Bar bar, SignalNode signal)` | Bindet `Bar#setValue(float)`. | `bar`: Balken<br>`signal`: Signal | Binding | – |
| `static SignalBinding bindText(TextWidget text, SignalNode signal)` | Bindet `TextWidget#setText(String)` an den Objektwert (Rückfall: numerischer Wert). | `text`: Text-Widget<br>`signal`: Signal | Binding | – |

## `UiSnippetHistoryDrawer`

```text
final class UiSnippetHistoryDrawer extends VBox
```

Schublade mit fertigen Flexbox-/Grid-Mustern und den zuletzt kopierten Widget-Blöcken (`#1982`). Ein Klick fügt den Block als eigene Zeilen an der Cursorposition ein, eingerückt wie die Umgebung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HISTORY_LIMIT` | `int` | `25` | Höchstzahl gemerkter Blöcke. |
| `PATTERNS` | `List<List<String>>` | – | Fertige Muster: Titel und Block. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiSnippetHistoryDrawer(Supplier<TextInput> editor)` | Erzeugt die Schublade. | `editor`: Ziel-Editor oder `null`, wenn keiner offen ist | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void observeClipboard(String copied)` | Übernimmt einen Inhalt der Zwischenablage, wenn er neu ist und wie ein Widget-Block aussieht. | `copied`: Zwischenablage | – | – |
| `List<String> history()` | Gemerkte Blöcke, neueste zuerst. | – | Kopie | – |
| `boolean insert(String block)` | Fügt einen Block an der Cursorposition ein. | `block`: Block ohne Einrückung | ob ein Editor offen war | – |

## `UiStateStyles`

```text
final class UiStateStyles
```

Pseudo-Klassen-Styles eines Widgets (`#1861`). In `.vjava`: textbutton "Start": :hover: background "#202840" :focus-visible: border\_color "#58a6ff" border\_thickness 2 Treffen mehrere Zustände zu, gewinnt der später in `Pseudo` genannte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BACKGROUND` | `String` | `"background"` | Hintergrundfarbe. |
| `BORDER_COLOR` | `String` | `"border_color"` | Rahmenfarbe. |
| `BORDER_THICKNESS` | `String` | `"border_thickness"` | Rahmenstärke in Pixeln. |
| `COLOR` | `String` | `"color"` | Textfarbe (Buttons). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiStateStyles of(Map<String, String> properties)` | Liest die Zustandsblöcke aus Widget-Eigenschaften (Schlüssel `:zustand\|eigenschaft`). | `properties`: Widget-Eigenschaften | Styles oder `null`, wenn keine vorhanden sind | `IllegalArgumentException`: bei unbekanntem Zustand oder unbekannter Eigenschaft |
| `static Map<String, String> plainProperties(Map<String, String> properties)` | Entfernt alle Zustands-Schlüssel. | `properties`: Widget-Eigenschaften | Zuordnung ohne Zustandsblöcke | – |
| `String resolve(UiNode node, String property, String base)` | Liefert den wirksamen Wert. | `node`: Knoten<br>`property`: Eigenschaft<br>`base`: Grundwert | Wert des höchstpriorisierten aktiven Zustands oder `base` | – |

## `UiStateStyles.Pseudo`

```text
static final enum UiStateStyles.Pseudo
```

Unterstützte Pseudo-Klassen in aufsteigender Priorität.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Zeiger über dem Widget. |
| `FOCUS` | Widget hat den Fokus. |
| `FOCUS_VISIBLE` | Fokus per Tastatur oder Gamepad. |
| `CHECKED` | Checkbox oder Schalter ist an. |
| `INVALID` | Als ungültig markiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiStateStyles.Pseudo[] values()` | – | – | – | – |
| `static UiStateStyles.Pseudo valueOf(String name)` | – | `name` | – | – |
| `boolean matches(UiNode node)` | Prüft, ob der Zustand auf den Knoten zutrifft. | `node`: Knoten | `true`, wenn aktiv | – |

## `UiStyleHotPatchBridge`

```text
final class UiStyleHotPatchBridge implements AutoCloseable
```

Lokale Socket-Brücke, die Tokens, Abstände und Flex-Eigenschaften in das laufende Vorschau-Spiel patcht (`#1937`). Nur Loopback, mit Einmal-Schlüssel. Empfang im Hintergrund, Anwenden auf dem Render-Thread, ohne Neubau der Szene.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiStyleHotPatchBridge(Runnable wake)` | Startet die Spielseite auf einem freien Port. | `wake`: wird bei jedem Empfang aufgerufen, z. B. `GLFW::glfwPostEmptyEvent` | `IOException`: wenn kein Socket geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Port. | – | Loopback-Port | – |
| `String key()` | Schlüssel, den das Studio vorlegen muss. | – | Hex-Text | – |
| `int applyPending(UiNode root, UiThemeTokenSheet themes)` | Wendet alle empfangenen Patches an (Render-Thread) und layoutet neu. | `root`: laufender Widget-Baum<br>`themes`: Token-Sheet des Baums | Anzahl angewandter Patches | – |
| `int applyPending(List<UiNode> roots, UiThemeTokenSheet themes)` | Wie `applyPending(UiNode, UiThemeTokenSheet)` für mehrere Bäume, etwa alle sichtbaren Screens. | `roots`: Widget-Bäume<br>`themes`: Token-Sheet | Anzahl angewandter Patches | – |
| `void close()` | – | – | – | `IOException` |

## `UiStyleHotPatchBridge.Client`

```text
static final class UiStyleHotPatchBridge.Client implements AutoCloseable
```

Studio-Seite: hält eine Verbindung offen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Client(int port, String key)` | Verbindet mit dem Spiel. | `port`: Port<br>`key`: Schlüssel | `IOException`: bei Verbindungsfehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(String nodeId, String property, String value)` | Sendet eine Änderung. | `nodeId`: Knoten-ID oder leer<br>`property`: Eigenschaft oder Token<br>`value`: Wert (ohne Zeilenumbruch und Tab) | – | `IOException`: bei Verbindungsfehlern |
| `void close()` | – | – | – | `IOException` |

## `UiStyleHotPatchBridge.Patch`

```text
static final record UiStyleHotPatchBridge.Patch
```

Ein Patch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeId` | `String` | Knoten-ID, leer für Theme-Tokens |
| `property` | `String` | Token (`--name`) oder Eigenschaft |
| `value` | `String` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Patch(String nodeId, String property, String value)` | – | `nodeId`<br>`property`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeId()` | – | – | – | – |
| `String property()` | – | – | – | – |
| `String value()` | – | – | – | – |

## `UiThemeTokenSheet`

```text
final class UiThemeTokenSheet
```

Design-Token- und Theme-System mit kaskadierenden Variablen und Live-Wechsel (`#1842`). Themes entstehen in `.vjava` per `theme <name> [extends <parent>]:` oder per `defineTheme`. Widgets binden Eigenschaften mit `var(--token)` bzw. `var(--token, ersatz)`; eine Eigenschaft `--token` an einem Container überschreibt den Wert für dessen Teilbaum. Kaskade: lokale Überschreibung, aktives Theme, dessen Eltern-Themes, Ersatzwert. `activate` schreibt alle gebundenen Styles sofort in die bestehenden Widgets (kein AST-Neubau), sodass bereits der nächste Frame sie zeigt. Nicht auflösbare Token lassen die Eigenschaft unverändert. Nur aus dem UI-Thread verwenden. Live themebar: `background`, `border_color`, `color` (Text, Balken), `corner_radius`, `border_thickness`, `alpha`, `padding`, `xpadding`, `ypadding`, `spacing` (VBox, HBox, GridBox), `size` (Text, Button), `width`/`xsize`, `height`/`ysize`. `var()` an anderen Eigenschaften wird nicht gebunden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiThemeTokenSheet()` | Erzeugt ein leeres Token-Sheet. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void defineTheme(String name, String parent, Map<String, String> tokens)` | Definiert oder ersetzt ein Theme. Das erste definierte Theme wird aktiv. | `name`: Name<br>`parent`: Eltern-Theme oder `null`<br>`tokens`: Token (`--name`) zu Wert | – | – |
| `void load(Map<String, String> config)` | Lädt die aus `theme`-Blöcken erzeugten Einträge `theme.<name>.<--token\|extends>`. Aktiv wird `config: theme = "..."`, sonst `default`, sonst der alphabetisch erste Name. | `config`: zusammengeführte Projekt-Konfiguration | – | – |
| `void setToken(String token, String value)` | Ändert ein Token des aktiven Themes (Live-Patch, `#1937`) und aktualisiert die Widget-Bäume. | `token`: Token (`--name`)<br>`value`: Wert | – | – |
| `boolean activate(String name)` | Wechselt das aktive Theme und aktualisiert alle angemeldeten Widget-Bäume. | `name`: Theme-Name | `false`, wenn das Theme unbekannt ist | – |
| `String getActiveTheme()` | Liefert das aktive Theme. | – | Name oder `null` | – |
| `void attach(UiNode root)` | Meldet einen Widget-Baum an (schwach referenziert) und wendet das aktive Theme an. Später hinzugefügte Kinder werden beim nächsten Wechsel bzw. `refresh()` erfasst. | `root`: Wurzel | – | – |
| `void refresh()` | Wendet das aktive Theme erneut auf alle angemeldeten Bäume an. | – | – | – |
| `String resolve(String expression)` | Löst einen Ausdruck mit `var(...)`-Verweisen gegen das aktive Theme auf. | `expression`: Ausdruck | Wert oder `null` bei unbekanntem Token oder Zyklus | – |

## `UiTranslations`

```text
final class UiTranslations
```

Built-in five-language (`deutsch`, `english`, `french`, `spanish`, `japanese`) UI localization catalog for KAGAYAKI system screens, with project-level `LocalizationManager` overrides and safe fallback to English for unknown locales.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String resolve(LocalizationManager localizationManager, String key, String fallback)` | Resolves a localized UI string via project `LocalizationManager` overrides first, then the built-in 5-language catalog, and finally English / `fallback`. | `localizationManager`: active localization manager (nullable)<br>`key`: canonical UI translation key (e.g. `"ui.start"`)<br>`fallback`: non-blank default fallback string | non-blank localized label string | – |

## `VBar`

```text
class VBar extends UiNode
```

Vertical bottom-to-top progress/gauge bar widget styled with the Dark-Slate `ThemePalette`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `24.0` | Default preferred width in logical pixels. |
| `DEFAULT_HEIGHT` | `float` | `200.0` | Default preferred height in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VBar(float value, float max)` | Creates a vertical `VBar` with initial `value` and upper bound `max`. | `value`: initial value<br>`max`: maximum value (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VBar setValue(float value)` | Sets the current bar value, clamped to `[0, max]`. | `value`: new value | `this` | – |
| `float getValue()` | Returns current bar value. | – | current bar value | – |
| `VBar setRange(float max)` | Updates the upper bound `max` and re-clamps the current value. | `max`: maximum value (`> 0`) | `this` | – |
| `float getMax()` | Returns maximum range value. | – | maximum range value | – |
| `float getNormalizedValue()` | Returns normalized fill fraction in `[0, 1]`. | – | normalized fill fraction in `[0, 1]` | – |
| `VBar setFillColorHex(String fillColorHex)` | Sets the fill color hex string. | `fillColorHex`: hex color | `this` | – |
| `String getFillColorHex()` | Returns fill color hex string. | – | fill color hex string | – |
| `VBar setTrackColorHex(String trackColorHex)` | Sets the background track color hex string. | `trackColorHex`: hex color | `this` | – |
| `String getTrackColorHex()` | Returns track color hex string. | – | track color hex string | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `VBox`

```text
class VBox extends UiNode
```

Vertical stacking layout container measuring children and assigning sequential vertical bounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VBox()` | Creates an empty `VBox`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VBox setSpacing(float spacing)` | Sets vertical spacing in logical pixels between consecutive visible children. | `spacing`: spacing in pixels (`>= 0`) | `this` | – |
| `float getSpacing()` | Returns vertical spacing between children. | – | vertical spacing between children | – |
| `VBox setFillWidth(boolean fillWidth)` | Configures whether children are stretched horizontally to fill the container's content width. | `fillWidth`: `true` to stretch children to content width | `this` | – |
| `boolean isFillWidth()` | Returns `true` if children stretch to content width. | – | `true` if children stretch to content width | – |
| `VBox setAlignCenterX(boolean alignCenterX)` | Configures whether non-stretched children are horizontally centered within the content box. | `alignCenterX`: `true` to center children horizontally | `this` | – |
| `boolean isAlignCenterX()` | Returns `true` if children are horizontally centered. | – | `true` if children are horizontally centered | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `VectorIcon`

```text
final enum VectorIcon
```

Strich-Icons als Vektorpfade auf einem 24er-Raster (`#1357`). Gerastert wird mit analytischer Kantenglättung aus dem Abstandsfeld direkt in der Zielauflösung, nie durch Hochskalieren einer Bitmap.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOME` | Startseite. |
| `NEW` | Neu. |
| `SAVE` | Speichern. |
| `LINT` | Prüfen. |
| `PLAY` | Abspielen. |
| `PAUSE` | Pause. |
| `RELOAD` | Neu laden. |
| `ARROW` | Mauszeiger (Cursor-Theme). |
| `HAND` | Zeigehand (Cursor-Theme). |
| `IBEAM` | Texteinfügemarke (Cursor-Theme). |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GRID` | `double` | `24.0` | Kantenlänge des Rasters. |
| `STROKE` | `double` | `2.0` | Strichbreite in Rastereinheiten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VectorIcon[] values()` | – | – | – | – |
| `static VectorIcon valueOf(String name)` | – | `name` | – | – |
| `List<double[]> polylines()` | Liefert die geglätteten Teilpfade als Streckenzüge `x0,y0,x1,y1,...` im 24er-Raster. | – | Streckenzüge | – |
| `static double distance(List<double[]> lines, double x, double y)` | Abstand eines Rasterpunkts zur Strichmitte. | `lines`: Ergebnis von `polylines()`<br>`x`: x<br>`y`: y | Abstand in Rastereinheiten | – |
| `byte[] rasterize(int pixels, int rgb)` | Rastert das Icon. | `pixels`: Kantenlänge in Gerätepixeln<br>`rgb`: Farbe `0xRRGGBB` | RGBA mit geradem Alpha, zeilenweise von oben | – |

## `Viewport`

```text
class Viewport extends UiNode
```

Scrollable clipping container supporting vertical mouse-wheel scrolling and interactive scrollbar dragging.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SCROLL_STEP` | `float` | `48.0` | Default scroll wheel step in logical pixels per wheel notch. |
| `SCROLLBAR_WIDTH` | `float` | `8.0` | Scrollbar track width in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Viewport()` | Creates an empty `Viewport`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Viewport setScrollY(float scrollY)` | Sets the vertical scroll offset, clamped to `[0, getMaxScrollY()]`. | `scrollY`: desired scroll offset in logical pixels | `this` | – |
| `Viewport setScrollX(float scrollX)` | Sets the horizontal scroll offset, clamped to `[0, getMaxScrollX()]`. | `scrollX`: desired horizontal scroll offset in logical pixels | `this` | – |
| `float getScrollY()` | Returns current vertical scroll offset in logical pixels. | – | current vertical scroll offset in logical pixels | – |
| `float getScrollX()` | Returns current horizontal scroll offset in logical pixels. | – | current horizontal scroll offset in logical pixels | – |
| `float getMaxScrollY()` | Returns maximum scrollable vertical offset (`max(0, contentHeight - innerHeight)`). | – | maximum scrollable vertical offset (`max(0, contentHeight - innerHeight)`) | – |
| `float getMaxScrollX()` | Returns maximum scrollable horizontal offset (`max(0, contentWidth - innerWidth)`). | – | maximum scrollable horizontal offset | – |
| `float getContentHeight()` | Returns total measured vertical height of child content. | – | total measured vertical height of child content | – |
| `float getContentWidth()` | Returns maximum measured horizontal width of child content. | – | measured horizontal content width | – |
| `Viewport setScrollbarVisible(boolean scrollbarVisible)` | Sets whether the vertical scrollbar track and thumb are drawn when content overflows. | `scrollbarVisible`: `true` to show the scrollbar | `this` | – |
| `boolean isScrollbarVisible()` | Returns `true` if the scrollbar is visible. | – | `true` if the scrollbar is visible | – |
| `Viewport setScrollStep(float scrollStep)` | Configures the scroll step per mouse wheel notch. | `scrollStep`: scroll step in logical pixels (`> 0`) | `this` | – |
| `float getScrollStep()` | Returns scroll step per mouse wheel notch. | – | scroll step per mouse wheel notch | – |
| `boolean isDraggingScrollbar()` | Returns `true` while the user is dragging the scrollbar thumb. | – | `true` while the user is dragging the scrollbar thumb | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `VirtualScrollView`

```text
class VirtualScrollView extends UiNode
```

Virtualisierte Scroll-Liste bzw. Datentabelle für 100.000+ Zeilen unterschiedlicher Höhe (`#1825`). Zeilenhöhen liegen in einem `FenwickTree`; die erste sichtbare Zeile wird per Binary Lifting in `O(log n)` aus dem Scroll-Offset bestimmt, die Zeilen-Oberkante per Präfixsumme. Nur die Zeilen im sichtbaren Fenster werden gebunden, gelayoutet, gerendert und hit-getestet. Die Zeilen-Widgets stammen aus einem festen Pool, der nur wächst, bis er das größte sichtbare Fenster abdeckt; ein Fenstercache (Slot → Zeile) sorgt dafür, dass beim Scrollen nur neu sichtbar gewordene Zeilen über `RowAdapter#bindRow(UiNode, int)` neu gebunden werden. Höhenänderungen einzelner Zeilen kosten `O(log n)` (`setRowHeight(int, float)`). Für Tabellen liefert der Adapter z. B. eine `HBox` mit Zellen-Widgets je Zeile.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualScrollView(VirtualScrollView.RowAdapter adapter)` | Erzeugt die Liste und liest alle Zeilenhöhen einmalig (`O(n)`). | `adapter`: Datenquelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void notifyDataChanged()` | Liest nach einer Datenänderung alle Zeilenhöhen neu ein und verwirft den Fenstercache. | – | – | – |
| `void setRowHeight(int row, float height)` | Ändert die Höhe einer Zeile in `O(log n)`. | `row`: Zeile<br>`height`: neue Höhe | – | – |
| `double getContentHeight()` | Liefert die Gesamthöhe aller Zeilen. | – | Inhaltshöhe | – |
| `double rowTop(int row)` | Liefert die Oberkante einer Zeile im Inhalt. | `row`: Zeile | Offset | – |
| `double getMaxScrollY()` | Liefert den maximalen Scroll-Offset. | – | maximaler Offset (≥ 0) | – |
| `void setScrollY(double value)` | Setzt den Scroll-Offset (geklemmt). | `value`: Offset | – | – |
| `void scrollBy(double delta)` | Verschiebt den Scroll-Offset. | `delta`: Verschiebung in Pixeln | – | – |
| `void scrollToRow(int row)` | Scrollt, bis die Zeile oben sichtbar ist. | `row`: Zeile | – | – |
| `double getScrollY()` | Liefert den Scroll-Offset. | – | Offset | – |
| `void setScrollStep(float step)` | Setzt die Scroll-Schrittweite pro Mausrad-Raste. | `step`: Pixel pro Raste | – | – |
| `int getFirstVisibleRow()` | Liefert die erste sichtbare Zeile des letzten Layouts. | – | Zeile oder `-1` | – |
| `int getLastVisibleRow()` | Liefert die letzte sichtbare Zeile des letzten Layouts. | – | Zeile oder `-1` | – |
| `int getPoolSize()` | Liefert die Größe des Widget-Pools. | – | Anzahl erzeugter Zeilen-Widgets | – |
| `long getBindCount()` | Liefert die Anzahl der bisherigen `RowAdapter#bindRow`-Aufrufe. | – | Bind-Aufrufe | – |
| `int getLastRowsVisited()` | Liefert, wie viele Zeilen das letzte Layout angefasst hat. | – | Zeilen im Fenster | – |
| `UiNode widgetForRow(int row)` | Liefert das Widget, das gerade eine Zeile darstellt. | `row`: Zeile | Widget oder `null`, wenn die Zeile nicht im Fenster liegt | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `VirtualScrollView.RowAdapter`

```text
static interface VirtualScrollView.RowAdapter
```

Datenquelle und Widget-Fabrik.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int rowCount()` | Liefert die Zeilenanzahl. | – | Anzahl | – |
| `float rowHeight(int row)` | Liefert die Höhe einer Zeile. | `row`: Zeile | Höhe in logischen Pixeln (≥ 0) | – |
| `UiNode createRowWidget()` | Erzeugt ein neues, wiederverwendbares Zeilen-Widget. | – | Widget | – |
| `void bindRow(UiNode widget, int row)` | Bindet ein (recyceltes) Widget an eine Zeile. | `widget`: Widget aus dem Pool<br>`row`: Zeile | – | – |

## `VirtualTouchOverlay`

```text
class VirtualTouchOverlay extends UiNode
```

Virtuelles Analog-Stick- und Radial-Aktionsbutton-Overlay für Touchscreens (`#2437`). Stick: Im `StickMode#FLOATING`-Modus zentriert eine Berührung in der Stick-Zone (Standard: linke Hälfte des Overlays, also beide linken Quadranten) den Stick am Touch-Punkt; im `StickMode#FIXED`-Modus bleibt der Ursprung fest und nur Berührungen nahe dem Stick greifen ihn. Die Auslenkung wird auf den Stickradius normiert, innerhalb des Totzonen-Rings (`setDeadzone(float)`) liefert der Stick `(0, 0)`, außerhalb wird der Rest auf `[0, 1]` umskaliert. Die Achsen sind ein JOML-`Vector2f` in `[-1, 1]` mit Gamepad-Konvention (`+x` rechts, `+y` nach unten). Bei `setOriginTracking(boolean)` folgt der Ursprung dem Finger, sobald dieser den Radius verlässt. Aktionsbuttons: Auf einem Kreisbogen um `setButtonAnchor(float, float)` angeordnet, Berührung löst `setOnButton(BiConsumer)` aus. Mehrere Finger arbeiten unabhängig (Stick + Buttons). Eingaben kommen über `handle(TouchGestureRecognizer.TouchPoint)`; optional bildet `setMouseEmulation(boolean)` die linke Maustaste auf einen Pointer ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualTouchOverlay()` | Erzeugt ein Overlay mit Floating-Stick (Radius 110, Totzone 15 %). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualTouchOverlay setStickMode(VirtualTouchOverlay.StickMode mode)` | Wählt den Stick-Modus. | `mode`: Modus | `this` | – |
| `VirtualTouchOverlay.StickMode getStickMode()` | Liefert den Stick-Modus. | – | Modus | – |
| `VirtualTouchOverlay setStickRadius(float radius)` | Setzt den Stickradius. | `radius`: Radius in Layoutpixeln (`> 0`) | `this` | – |
| `float getStickRadius()` | Liefert den Stickradius. | – | Radius | – |
| `VirtualTouchOverlay setDeadzone(float fraction)` | Setzt die Totzone als Anteil des Radius. | `fraction`: Anteil in `[0, 1)` | `this` | – |
| `float getDeadzone()` | Liefert die Totzone. | – | Anteil des Radius | – |
| `VirtualTouchOverlay setOriginTracking(boolean enabled)` | Schaltet das Ursprungs-Tracking ein: Der Ursprung folgt dem Finger, sobald dieser den Radius verlässt. | `enabled`: `true` zum Mitführen des Ursprungs | `this` | – |
| `VirtualTouchOverlay setStickZone(Rect2f zone)` | Legt die Zone fest, in der ein Floating-Stick entstehen darf. | `zone`: Rechteck in Overlay-Koordinaten, `null` für die linke Hälfte der Overlay-Fläche | `this` | – |
| `Rect2f getStickZone()` | Liefert die wirksame Stick-Zone. | – | gesetzte Zone oder linke Hälfte der Overlay-Fläche | – |
| `VirtualTouchOverlay setFixedOrigin(float x, float y)` | Setzt den festen Ursprung für `StickMode#FIXED`. | `x`: X in Overlay-Koordinaten<br>`y`: Y in Overlay-Koordinaten | `this` | – |
| `VirtualTouchOverlay setButtonAnchor(float x, float y)` | Setzt den Mittelpunkt des Aktionsbutton-Bogens. | `x`: X<br>`y`: Y | `this` | – |
| `VirtualTouchOverlay setButtonArc(float ringRadius, float size, float startDegrees, float endDegrees)` | Setzt Geometrie des Button-Bogens. | `ringRadius`: Abstand der Buttonmittelpunkte vom Anker<br>`size`: Buttondurchmesser (mindestens 44, die Touch-Zielgröße)<br>`startDegrees`: Startwinkel (0 = rechts, 90 = unten, Uhrzeigersinn)<br>`endDegrees`: Endwinkel | `this` | – |
| `VirtualTouchOverlay addActionButton(String id, String label)` | Fügt einen Radial-Aktionsbutton hinzu; alle Buttons verteilen sich gleichmäßig auf dem Bogen. | `id`: Aktions-ID<br>`label`: Beschriftung | `this` | – |
| `VirtualTouchOverlay setOnButton(BiConsumer<String, Boolean> listener)` | Registriert den Button-Beobachter. | `listener`: erhält Aktions-ID und `true` (gedrückt) bzw. `false` (losgelassen) | `this` | – |
| `VirtualTouchOverlay setMouseEmulation(boolean enabled)` | Erlaubt die linke Maustaste als Touch-Ersatz (Desktop-Test). | `enabled`: `true` zum Aktivieren | `this` | – |
| `Vector2f getAxes()` | Liefert die aktuellen Stickachsen als Kopie. | – | Achsen mit `x, y` in `[-1, 1]` | – |
| `Vector2fc axes()` | Liefert die Stickachsen ohne Allokation (nur lesen). | – | unveränderliche Sicht auf die Achsen | – |
| `boolean isStickActive()` | Liefert, ob der Stick gerade gehalten wird. | – | `true` bei aktivem Stick | – |
| `Vector2fc stickOrigin()` | Liefert den aktuellen Stick-Ursprung. | – | Ursprung in Overlay-Koordinaten (bei Floating-Stick der Touch-Punkt) | – |
| `Vector2fc stickThumb()` | Liefert die Position des Daumens (Stick-Knopf). | – | Position in Overlay-Koordinaten | – |
| `Vector2f buttonCenter(String id)` | Liefert den Mittelpunkt eines Aktionsbuttons. | `id`: Aktions-ID | Mittelpunkt | `IllegalArgumentException`: bei unbekannter ID |
| `boolean isButtonDown(String id)` | Liefert, ob ein Aktionsbutton gehalten wird. | `id`: Aktions-ID | `true` bei gedrücktem Button | – |
| `float getButtonSize()` | Liefert den Buttondurchmesser. | – | Durchmesser in Layoutpixeln | – |
| `boolean handle(TouchGestureRecognizer.TouchPoint point)` | Verarbeitet einen Touch-Kontaktpunkt. | `point`: Kontakt | `true`, wenn der Kontakt von Stick oder Button beansprucht wird | – |
| `boolean touchDown(long pointerId, float x, float y)` | Beginnt einen Kontakt. | `pointerId`: Pointer-ID<br>`x`: X in Overlay-Koordinaten<br>`y`: Y in Overlay-Koordinaten | `true`, wenn beansprucht | – |
| `boolean touchMove(long pointerId, float x, float y)` | Bewegt einen Kontakt. | `pointerId`: Pointer-ID<br>`x`: X<br>`y`: Y | `true`, wenn der Kontakt dem Stick gehört | – |
| `boolean touchUp(long pointerId)` | Beendet einen Kontakt. | `pointerId`: Pointer-ID | `true`, wenn der Kontakt zu Stick oder Button gehörte | – |

## `VirtualTouchOverlay.StickMode`

```text
static final enum VirtualTouchOverlay.StickMode
```

Verhalten des Sticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOATING` | Ursprung entsteht am Touch-Punkt innerhalb der Stick-Zone. |
| `FIXED` | Ursprung ist fest, der Stick ist nur nahe dem Ursprung greifbar. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualTouchOverlay.StickMode[] values()` | – | – | – | – |
| `static VirtualTouchOverlay.StickMode valueOf(String name)` | – | `name` | – | – |

## `VirtualTreeView`

```text
final class VirtualTreeView extends VirtualScrollView
```

Virtualisierter Baum-Explorer (`#1862`): Die sichtbaren Knoten liegen als flache Liste vor, gezeichnet werden nur die Zeilen im Ausschnitt (`VirtualScrollView`). Auf- und Zuklappen oberhalb des Ausschnitts gleicht den Scroll-Offset aus, sodass die sichtbaren Zeilen stehen bleiben. Bedienung: Klick, Links/Rechts auf der Auswahl.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `28.0` | Zeilenhöhe in logischen Pixeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualTreeView of(List<VirtualTreeView.TreeNode> roots)` | Erzeugt die Ansicht. | `roots`: Wurzelknoten | Ansicht | – |
| `int visibleRowCount()` | Sichtbare (nicht zugeklappte) Zeilen. | – | Anzahl | – |
| `VirtualTreeView.TreeNode nodeAt(int row)` | Knoten einer Zeile. | `row`: Zeile | Knoten | – |
| `void refresh()` | Baut die flache Liste nach Änderungen am Baum neu auf. | – | – | – |
| `void toggle(int row)` | Klappt den Knoten der Zeile auf oder zu. | `row`: Zeile | – | – |

## `VirtualTreeView.TreeNode`

```text
static final class VirtualTreeView.TreeNode
```

Ein Baumknoten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TreeNode(String label)` | Erzeugt einen Knoten. | `label`: Beschriftung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualTreeView.TreeNode add(VirtualTreeView.TreeNode child)` | Hängt ein Kind an; danach `VirtualTreeView#refresh()` rufen, falls der Baum schon angezeigt wird. | `child`: Kind | `this` | – |
| `String label()` | Beschriftung. | – | Text | – |
| `boolean isExpanded()` | Liefert, ob der Knoten aufgeklappt ist. | – | `true`, wenn aufgeklappt | – |

## `VoiceCommandUiRouter`

```text
final class VoiceCommandUiRouter
```

Ordnet Schlüsselwörter einer lokalen Spracherkennung (`#1976`) ausdrücklich freigegebenen Aktionen zu. Unbekannte Wörter tun nichts; während ein Textfeld den Fokus hat, wird nichts ausgelöst. Eine Erkennung selbst bringt die Engine nicht mit: sie liefert die Wörter an `route(String)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceCommandUiRouter(ScreenManager screens)` | Erzeugt den Router. | `screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VoiceCommandUiRouter bind(String keyword, String screenName, String widgetId)` | Gibt ein Schlüsselwort für genau einen Knopf frei. Er wird nur gedrückt, wenn sein Screen Eingaben annimmt und der Knopf sichtbar und freigeschaltet ist. | `keyword`: Schlüsselwort<br>`screenName`: Screen des Knopfs<br>`widgetId`: ID des Knopfs | dieser Router | – |
| `VoiceCommandUiRouter bind(String keyword, BooleanSupplier action)` | Gibt ein Schlüsselwort für eine Aktion frei. | `keyword`: Schlüsselwort<br>`action`: Aktion; `false`, wenn sie gerade nicht zulässig ist | dieser Router | – |
| `boolean route(String token)` | Verarbeitet ein erkanntes Wort. | `token`: erkanntes Wort | ob eine Aktion ausgelöst wurde | – |

## `VpGrid`

```text
class VpGrid extends UiNode
```

Virtualized scrollable grid container computing the visible row range `[firstVisibleRow..lastVisibleRow]` for large save-slot pages and CG galleries. Only children falling within the visible row range are laid out, rendered, and hit-tested, enabling smooth performance even with thousands of entries.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SCROLL_STEP` | `float` | `64.0` | Default scroll wheel step in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpGrid(int columns, float cellWidth, float cellHeight)` | Creates a virtualized scrollable grid. | `columns`: number of columns per row (`>= 1`)<br>`cellWidth`: fixed cell width in logical pixels (`> 0`)<br>`cellHeight`: fixed cell height in logical pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VpGrid setSpacing(float h, float v)` | Configures horizontal and vertical spacing between grid cells. | `h`: horizontal spacing in pixels (`>= 0`)<br>`v`: vertical spacing in pixels (`>= 0`) | `this` | – |
| `int getColumns()` | Returns column count. | – | column count | – |
| `float getCellWidth()` | Returns fixed cell width. | – | fixed cell width | – |
| `float getCellHeight()` | Returns fixed cell height. | – | fixed cell height | – |
| `float getHorizontalSpacing()` | Returns horizontal spacing between cells. | – | horizontal spacing between cells | – |
| `float getVerticalSpacing()` | Returns vertical spacing between rows. | – | vertical spacing between rows | – |
| `VpGrid setScrollY(float scrollY)` | Sets the vertical scroll offset, clamped to `[0, getMaxScrollY()]`. | `scrollY`: scroll offset in logical pixels | `this` | – |
| `float getScrollY()` | Returns current vertical scroll offset. | – | current vertical scroll offset | – |
| `float getMaxScrollY()` | Returns maximum vertical scroll offset. | – | maximum vertical scroll offset | – |
| `float getTotalContentHeight()` | Returns total logical height of all rows. | – | total logical height of all rows | – |
| `int getTotalRows()` | Returns total number of rows across all visible children. | – | total number of rows across all visible children | – |
| `int getFirstVisibleRow()` | Returns inclusive index of the first visible row. | – | inclusive index of the first visible row | – |
| `int getLastVisibleRow()` | Returns inclusive index of the last visible row (`-1` when empty). | – | inclusive index of the last visible row (`-1` when empty) | – |
| `VpGrid setScrollbarVisible(boolean scrollbarVisible)` | Sets whether the vertical scrollbar is rendered when content overflows. | `scrollbarVisible`: `true` to show scrollbar | `this` | – |
| `boolean isScrollbarVisible()` | Returns `true` if scrollbar is enabled. | – | `true` if scrollbar is enabled | – |
| `VpGrid setScrollStep(float scrollStep)` | Sets the scroll step per mouse wheel notch. | `scrollStep`: scroll step in logical pixels (`> 0`) | `this` | – |
| `float getScrollStep()` | Returns scroll step per mouse wheel notch. | – | scroll step per mouse wheel notch | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `WasmRemoteUiCompanion`

```text
final class WasmRemoteUiCompanion implements AutoCloseable
```

Spiegelt Inventar, Weltkarte und Dialoglog in den Browser eines zweiten Geräts und nimmt dessen Touch-Aktionen als `UiEvent` entgegen (`#2015`). Der Browser-Client ist `de.swfdtf.web.online.CompanionClientMain` (WebAssembly). Protokoll (Text): Client `auth <token>`, danach `event <nr> <aktion> <ziel>`. Server `state` gefolgt von Zeilen `I⇥gegenstand`, `M⇥id⇥name⇥0|1`, `L⇥text` sowie `ack <nr>`, sobald das Spiel das Ereignis verarbeitet hat. Ohne gültiges Token wird getrennt. Ereignisse werden erst in `pump(Consumer)` auf dem Spiel-Thread ausgeliefert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WasmRemoteUiCompanion(InetAddress bind, int port, Function<String, LocalWebSocketServer.Resource> pages)` | Startet den Spiegel. | `bind`: Adresse; für ein Tablet im lokalen Netz dessen Netzwerkadresse, sonst Loopback<br>`port`: Port; `0` wählt einen freien Port<br>`pages`: Dateien des Browser-Clients je Pfad oder `null` | `IOException`: wenn der Port nicht gebunden werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Gebundener Port. | – | Port | – |
| `String token()` | Kopplungs-Token; gehört in den Fragmentteil der Adresse (`…/index.html#<token>`). | – | Token | – |
| `int devices()` | Angemeldete Geräte. | – | Anzahl | – |
| `void publish(WasmRemoteUiCompanion.Snapshot snapshot)` | Veröffentlicht einen neuen Stand an alle Geräte. | `snapshot`: Stand | – | – |
| `void pump(Consumer<UiEvent> sink)` | Liefert wartende Ereignisse auf dem aufrufenden Thread aus und bestätigt sie. | `sink`: derselbe Empfänger wie für lokale Eingaben | – | – |
| `void close()` | – | – | – | – |

## `WasmRemoteUiCompanion.Location`

```text
static final record WasmRemoteUiCompanion.Location
```

Ort auf der Weltkarte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung für `travel` |
| `name` | `String` | Anzeigename |
| `visited` | `boolean` | ob der Ort schon besucht wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Location(String id, String name, boolean visited)` | – | `id`<br>`name`<br>`visited` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean visited()` | – | – | – | – |

## `WasmRemoteUiCompanion.Snapshot`

```text
static final record WasmRemoteUiCompanion.Snapshot
```

Gespiegelter Stand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `inventory` | `List<String>` | Gegenstände |
| `map` | `List<WasmRemoteUiCompanion.Location>` | Orte |
| `log` | `List<String>` | Dialoglog, älteste Zeile zuerst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(List<String> inventory, List<WasmRemoteUiCompanion.Location> map, List<String> log)` | – | `inventory`<br>`map`<br>`log` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> inventory()` | – | – | – | – |
| `List<WasmRemoteUiCompanion.Location> map()` | – | – | – | – |
| `List<String> log()` | – | – | – | – |

## `WidgetInspector`

```text
final class WidgetInspector extends UiNode
```

Widget-Inspektor über einem `Screen` (`#1301`): Klick wählt ein Element, das Overlay zeigt Margin, Padding, Anker und Pixelgrenzen; Padding-Änderungen layouten den Screen sofort neu.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WidgetInspector()` | Erzeugt einen Inspektor ohne Screen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attach(Screen target, float width, float height)` | Wählt den untersuchten Screen. | `target`: Screen<br>`width`: logische Breite<br>`height`: logische Höhe | – | – |
| `UiNode selected()` | Liefert das gewählte Element. | – | Knoten oder `null` | – |
| `WidgetInspector.Boxes boxes()` | Berechnet die Boxen des gewählten Elements. | – | Boxen oder `null` ohne Auswahl | – |
| `void setSelectedPadding(float left, float top, float right, float bottom)` | Setzt das Padding des gewählten Elements und layoutet den Screen sofort neu. | `left`: links<br>`top`: oben<br>`right`: rechts<br>`bottom`: unten | – | – |
| `TextInput paddingField()` | Baut das Eingabefeld für ein gleichmäßiges Padding. | – | Feld; Enter wendet den Wert an | – |

## `WidgetInspector.Boxes`

```text
static final record WidgetInspector.Boxes
```

Berechnete Boxen eines Elements.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | Pixelgrenzen |
| `margin` | `float[]` | Abstände zum Inhaltsbereich des Elternknotens: links, oben, rechts, unten |
| `content` | `Rect2f` | Inhaltsbereich innerhalb des Paddings |
| `anchorX` | `float` | relative Lage im freien Platz des Elternknotens, `0..1` |
| `anchorY` | `float` | wie `anchorX`, vertikal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Boxes(Rect2f bounds, float[] margin, Rect2f content, float anchorX, float anchorY)` | – | `bounds`<br>`margin`<br>`content`<br>`anchorX`<br>`anchorY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `float[] margin()` | – | – | – | – |
| `Rect2f content()` | – | – | – | – |
| `float anchorX()` | – | – | – | – |
| `float anchorY()` | – | – | – | – |

## `WindowBox`

```text
class WindowBox extends UiNode
```

Elevated Dark-Slate window container featuring a styled title header bar above its content area.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HEADER_HEIGHT` | `float` | `40.0` | Default title header bar height in logical pixels. |
| `DEFAULT_TITLE_FONT_SIZE` | `float` | `20.0` | Default title font size in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowBox()` | Creates an untitled `WindowBox`. | – | – |
| `WindowBox(String title)` | Creates a `WindowBox` with the specified window title. | `title`: window header title text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WindowBox setTitle(String title)` | Updates the window header title text. | `title`: header title (null treated as empty string) | `this` | – |
| `String getTitle()` | Returns current window title text. | – | current window title text | – |
| `WindowBox setHeaderHeight(float headerHeight)` | Configures the title header bar height in logical pixels. | `headerHeight`: header bar height (`>= 0`) | `this` | – |
| `float getHeaderHeight()` | Returns title header bar height in logical pixels. | – | title header bar height in logical pixels | – |
| `WindowBox setTitleFontSize(float titleFontSize)` | Configures the header title font size. | `titleFontSize`: font size in logical pixels (`> 0`) | `this` | – |
| `float getTitleFontSize()` | Returns header title font size. | – | header title font size | – |
| `Rect2f getWindowContentBounds()` | Returns the bounds reserved for the window's content area below the header bar. | – | content area `Rect2f` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `WindowSnapGrid`

```text
final class WindowSnapGrid
```

Magnetische Einrastkanten und Kacheln für frei positionierte Studio-Fenster (`#1339`). Alle Rechnungen sind ganzzahlig auf den sichtbaren Außenrahmen; eingerastete Kanten liegen exakt aufeinander.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOLERANCE` | `int` | `8` | Standard-Toleranz in Pixeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WindowSnapGrid.Snap snap(DockLayoutEngine.PixelRect moving, List<DockLayoutEngine.PixelRect> others, DockLayoutEngine.PixelRect workArea)` | Rastet ein bewegtes Fenster an Nachbarn und Arbeitsbereich ein; die Größe bleibt gleich. | `moving`: bewegtes Fenster<br>`others`: übrige Fenster<br>`workArea`: Arbeitsbereich des Monitors | eingerastete Lage | – |
| `static DockLayoutEngine.PixelRect tile(DockLayoutEngine.PixelRect workArea, WindowSnapGrid.Edge side)` | Liefert die linke oder rechte Hälfte des Arbeitsbereichs; bei ungerader Breite erhält die rechte Hälfte das zusätzliche Pixel, sodass keine Lücke entsteht. | `workArea`: Arbeitsbereich<br>`side`: `Edge#LEFT` oder `Edge#RIGHT` | Rechteck | – |
| `static Set<WindowSnapGrid.Edge> sharedEdges(DockLayoutEngine.PixelRect rect, List<DockLayoutEngine.PixelRect> others)` | Liefert die Kanten, die bündig an einem Nachbarn anliegen. | `rect`: Fenster<br>`others`: übrige Fenster | Kanten | – |

## `WindowSnapGrid.Edge`

```text
static final enum WindowSnapGrid.Edge
```

Fensterkante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `TOP` | Oben. |
| `RIGHT` | Rechts. |
| `BOTTOM` | Unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WindowSnapGrid.Edge[] values()` | – | – | – | – |
| `static WindowSnapGrid.Edge valueOf(String name)` | – | `name` | – | – |

## `WindowSnapGrid.Snap`

```text
static final record WindowSnapGrid.Snap
```

Ergebnis des Einrastens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rect` | `DockLayoutEngine.PixelRect` | neues Außenrechteck |
| `hiddenBorders` | `Set<WindowSnapGrid.Edge>` | Kanten, an denen das bewegte Fenster keinen Rahmen zeichnet, weil der Nachbar ihn stellt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snap(DockLayoutEngine.PixelRect rect, Set<WindowSnapGrid.Edge> hiddenBorders)` | – | `rect`<br>`hiddenBorders` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DockLayoutEngine.PixelRect rect()` | – | – | – | – |
| `Set<WindowSnapGrid.Edge> hiddenBorders()` | – | – | – | – |

## `WireframeAccessibilitySkin`

```text
final class WireframeAccessibilitySkin
```

Hochkontrast-Skin aus reinen Konturen (`#1956`): Jede Hintergrundfläche und jede `NineSliceDrawable`-Textur wird zu einer schwarzen Fläche mit `2 px` Konturlinie (SDF). Fokus, Hover und Auswahl zeichnen die Kontur gelb.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void setActive(boolean value)` | Schaltet den Skin für die gesamte Oberfläche. | `value`: aktiv | – | – |
| `static boolean active()` | Liefert, ob der Skin aktiv ist. | – | aktiv | – |

## `WorkspaceSessionManager`

```text
final class WorkspaceSessionManager
```

Benannte Arbeitskontexte (`#1291`): Editor-Tabs je Split-Gruppe, Breakpoints, Watch-Ausdrücke und Timeline-Zoom.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorkspaceSessionManager(ScriptDebugger debugger, Function<String, SplitEditorDocument> loader)` | Erzeugt den Verwalter. | `debugger`: Debugger mit den Breakpoints<br>`loader`: öffnet ein Dokument zum Pfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitEditorManager editors()` | Liefert die Editorfläche des aktuellen Kontexts; nach `switchTo(String)` ist es eine neue. | – | Editorfläche | – |
| `List<String> watches()` | Liefert die veränderbare Watch-Liste. | – | Ausdrücke | – |
| `double timelineZoom()` | Liefert den Timeline-Zoom. | – | Faktor | – |
| `void setTimelineZoom(double zoom)` | Setzt den Timeline-Zoom. | `zoom`: Faktor | – | – |
| `Set<String> names()` | Liefert die Namen der gespeicherten Kontexte. | – | Namen | – |
| `WorkspaceSessionManager.Session save(String name)` | Speichert den aktuellen Kontext unter einem Namen. | `name`: Name | gespeicherter Stand | – |
| `boolean switchTo(String name)` | Ersetzt den aktuellen Kontext durch einen gespeicherten. | `name`: Name | `false`, falls unbekannt | – |
| `void write(Path file)` | Schreibt alle Kontexte als JSON. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `void read(Path file)` | Liest Kontexte aus JSON hinzu. | `file`: Quelldatei | – | `IOException`: bei Lesefehlern |

## `WorkspaceSessionManager.BreakpointState`

```text
static final record WorkspaceSessionManager.BreakpointState
```

Gespeicherter Breakpoint.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Label |
| `index` | `int` | Statement-Index |
| `predicate` | `String` | Bedingung oder `null` |
| `operator` | `String` | Trefferfilter-Operator oder `null` |
| `operand` | `int` | Trefferfilter-Operand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BreakpointState(String label, int index, String predicate, String operator, int operand)` | – | `label`<br>`index`<br>`predicate`<br>`operator`<br>`operand` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `int index()` | – | – | – | – |
| `String predicate()` | – | – | – | – |
| `String operator()` | – | – | – | – |
| `int operand()` | – | – | – | – |

## `WorkspaceSessionManager.Session`

```text
static final record WorkspaceSessionManager.Session
```

Kompletter Kontext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `groups` | `List<List<WorkspaceSessionManager.TabState>>` | Reiter je Split-Gruppe |
| `activeGroup` | `int` | Index der aktiven Gruppe |
| `breakpoints` | `List<WorkspaceSessionManager.BreakpointState>` | Breakpoints |
| `watches` | `List<String>` | Watch-Ausdrücke |
| `timelineZoom` | `double` | Zoomfaktor |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Session(List<List<WorkspaceSessionManager.TabState>> groups, int activeGroup, List<WorkspaceSessionManager.BreakpointState> breakpoints, List<String> watches, double timelineZoom)` | – | `groups`<br>`activeGroup`<br>`breakpoints`<br>`watches`<br>`timelineZoom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<List<WorkspaceSessionManager.TabState>> groups()` | – | – | – | – |
| `int activeGroup()` | – | – | – | – |
| `List<WorkspaceSessionManager.BreakpointState> breakpoints()` | – | – | – | – |
| `List<String> watches()` | – | – | – | – |
| `double timelineZoom()` | – | – | – | – |

## `WorkspaceSessionManager.TabState`

```text
static final record WorkspaceSessionManager.TabState
```

Gespeicherter Reiter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Datei |
| `cursor` | `int` | Cursor-Offset |
| `pinned` | `boolean` | angeheftet |
| `active` | `boolean` | im Vordergrund seiner Gruppe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabState(String path, int cursor, boolean pinned, boolean active)` | – | `path`<br>`cursor`<br>`pinned`<br>`active` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int cursor()` | – | – | – | – |
| `boolean pinned()` | – | – | – | – |
| `boolean active()` | – | – | – | – |

## `WorldMapCanvasWidget`

```text
final class WorldMapCanvasWidget extends UiNode
```

Weltkarte (`#1875`) mit Kachel- und Vektor-Layer, Schnellreisepunkten, eigenen Markierungen und Pfadlinien. Das Mausrad zoomt so, dass die Weltkoordinate unter dem Zeiger bleibt; deshalb wird die Ansicht nicht an den Kartenrand geklemmt. Linke Taste zieht oder wählt, rechte setzt eine Markierung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ZOOM` | `double` | `0.25` | Kleinster Zoom (Pixel je Welteinheit). |
| `MAX_ZOOM` | `double` | `16.0` | Größter Zoom. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldMapCanvasWidget()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setView(double x, double y, double next)` | Zentriert die Ansicht. | `x`: Welt-x<br>`y`: Welt-y<br>`next`: Zoom | – | – |
| `double zoom()` | Zoom. | – | Pixel je Welteinheit | – |
| `void setLayerVisible(WorldMapCanvasWidget.Layer layer, boolean visible)` | Schaltet einen Layer. | `layer`: Layer<br>`visible`: sichtbar | – | – |
| `boolean isLayerVisible(WorldMapCanvasWidget.Layer layer)` | Ist der Layer sichtbar? | `layer`: Layer | Zustand | – |
| `void addTile(Rect2f area, String colorHex)` | Fügt eine Kachel in Weltkoordinaten hinzu. | `area`: Fläche<br>`colorHex`: Farbe | – | – |
| `void addLine(double x0, double y0, double x1, double y1, String colorHex)` | Fügt eine Vektorlinie hinzu. | `x0`: Start x<br>`y0`: Start y<br>`x1`: Ende x<br>`y1`: Ende y<br>`colorHex`: Farbe | – | – |
| `void addFastTravel(WorldMapCanvasWidget.Pin pin)` | Fügt einen Schnellreisepunkt hinzu. | `pin`: Punkt | – | – |
| `void setPath(List<WorldMapCanvasWidget.Pin> points)` | Setzt das Pfad-Overlay. | `points`: Stützpunkte | – | – |
| `void setTravelListener(Consumer<WorldMapCanvasWidget.Pin> listener)` | Beobachter für Klicks auf Schnellreisepunkte. | `listener`: Beobachter | – | – |
| `List<WorldMapCanvasWidget.Pin> markers()` | Eigene Markierungen. | – | Markierungen | – |
| `double worldX(double sx)` | Welt-x unter einem Bildschirm-x. | `sx`: Bildschirm-x | Welt-x | – |
| `double worldY(double sy)` | Welt-y unter einem Bildschirm-y. | `sy`: Bildschirm-y | Welt-y | – |
| `double screenX(double wx)` | Bildschirm-x eines Welt-x. | `wx`: Welt-x | Bildschirm-x | – |
| `double screenY(double wy)` | Bildschirm-y eines Welt-y. | `wy`: Welt-y | Bildschirm-y | – |

## `WorldMapCanvasWidget.Layer`

```text
static final enum WorldMapCanvasWidget.Layer
```

Schaltbarer Layer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TILES` | Kacheln. |
| `VECTOR` | Vektorlinien. |
| `PATH` | Pfad-Overlay. |
| `PINS` | Schnellreise und Markierungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldMapCanvasWidget.Layer[] values()` | – | – | – | – |
| `static WorldMapCanvasWidget.Layer valueOf(String name)` | – | `name` | – | – |

## `WorldMapCanvasWidget.Pin`

```text
static final record WorldMapCanvasWidget.Pin
```

Punkt auf der Karte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung |
| `x` | `double` | Welt-x |
| `y` | `double` | Welt-y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pin(String id, double x, double y)` | – | `id`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `WorldProjectedFloatingText`

```text
final class WorldProjectedFloatingText extends UiNode
```

Schwebetexte an 3D-/2D-Weltpositionen (`#1873`), per JOML-ViewProjection in die Widget-Fläche projiziert und an den Rand geklemmt. Punkte hinter der Kamera (`w <= 0`) werden je nach `Behind` verworfen oder an den unteren Rand gepinnt. 2D-Welten übergeben eine orthografische Matrix und `z = 0`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldProjectedFloatingText()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setViewProjection(Matrix4f matrix)` | Übernimmt die aktuelle Kamera. | `matrix`: Projektion mal View | – | – |
| `void add(float worldX, float worldY, float worldZ, String text, String colorHex, double seconds, float rise, WorldProjectedFloatingText.Behind behind)` | Fügt einen Text hinzu. | `worldX`: Welt-x<br>`worldY`: Welt-y<br>`worldZ`: Welt-z<br>`text`: Zahl, Pin oder Hinweis<br>`colorHex`: Farbe<br>`seconds`: Lebensdauer<br>`rise`: Aufstieg in Pixeln über die Lebensdauer<br>`behind`: Verhalten hinter der Kamera | – | – |
| `int size()` | Anzahl lebender Texte. | – | Anzahl | – |
| `Optional<WorldProjectedFloatingText.Projected> project(float worldX, float worldY, float worldZ, WorldProjectedFloatingText.Behind behind)` | Projiziert einen Weltpunkt in die Widget-Fläche. | `worldX`: Welt-x<br>`worldY`: Welt-y<br>`worldZ`: Welt-z<br>`behind`: Verhalten hinter der Kamera | Position oder leer, wenn verworfen | – |
| `void update(double dt)` | – | `dt` | – | – |

## `WorldProjectedFloatingText.Behind`

```text
static final enum WorldProjectedFloatingText.Behind
```

Verhalten für Punkte hinter der Kamera.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DISCARD` | Nicht zeigen. |
| `PIN_BOTTOM` | An den unteren Rand pinnen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldProjectedFloatingText.Behind[] values()` | – | – | – | – |
| `static WorldProjectedFloatingText.Behind valueOf(String name)` | – | `name` | – | – |

## `WorldProjectedFloatingText.Projected`

```text
static final record WorldProjectedFloatingText.Projected
```

Ergebnis einer Projektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Bildschirm-x |
| `y` | `float` | Bildschirm-y |
| `clamped` | `boolean` | an den Rand geklemmt |
| `behind` | `boolean` | hinter der Kamera |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Projected(float x, float y, boolean clamped, boolean behind)` | – | `x`<br>`y`<br>`clamped`<br>`behind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `boolean clamped()` | – | – | – | – |
| `boolean behind()` | – | – | – | – |

## `WrapBox`

```text
class WrapBox extends UiNode
```

Responsive flexbox-like wrapping container (`#0376`) that flows visible child nodes horizontally and automatically wraps onto new rows when `getContentBounds()` width is exceeded.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WrapBox()` | Creates a `WrapBox` with default `8 px` gaps. | – | – |
| `WrapBox(float horizontalSpacing, float verticalSpacing)` | Creates a `WrapBox` with explicit horizontal and vertical item gaps. | `horizontalSpacing`: gap between sibling items on the same row<br>`verticalSpacing`: gap between wrapped rows | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WrapBox setHorizontalSpacing(float horizontalSpacing)` | Sets horizontal spacing between items in a row. | `horizontalSpacing`: non-negative gap in pixels | `this` | – |
| `float getHorizontalSpacing()` | Returns horizontal item spacing. | – | horizontal spacing in pixels | – |
| `WrapBox setVerticalSpacing(float verticalSpacing)` | Sets vertical spacing between wrapped rows. | `verticalSpacing`: non-negative gap in pixels | `this` | – |
| `float getVerticalSpacing()` | Returns vertical row spacing. | – | vertical spacing in pixels | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `ZenMode`

```text
final class ZenMode
```

Zen-Mode (`#1308`): `F11` blendet alle Docks außer der Schreibfläche aus und stellt das vorherige Docking danach exakt wieder her; die Ansicht hält die Schreibzeile mittig und dimmt andere Absätze.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZenMode(DockWorkspace workspace, String editorPanel)` | Erzeugt den Umschalter. | `workspace`: Docking-Fläche<br>`editorPanel`: Panel-ID der Schreibfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActive()` | Prüft, ob der Zen-Mode aktiv ist. | – | Zustand | – |
| `void toggle()` | Wechselt zwischen Zen-Mode und vorherigem Docking. | – | – | – |
| `boolean handleKey(int key)` | Verarbeitet `F11`. | `key`: GLFW-Taste | `true`, falls verbraucht | – |

## `ZenMode.TypewriterView`

```text
static final class ZenMode.TypewriterView extends UiNode
```

Schreibfläche mit Typewriter-Scroll.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypewriterView(SplitEditorPane editor)` | Erzeugt die Ansicht. | `editor`: Editor, dessen Cursor verfolgt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDimming(boolean on)` | Schaltet das Abdunkeln umliegender Absätze. | `on`: Zustand | – | – |
| `float lineTop(int line)` | Liefert die Oberkante einer Zeile; die Cursorzeile liegt stets vertikal mittig. | `line`: Zeile | y-Koordinate | – |
| `float lineAlpha(int line)` | Liefert die Deckkraft einer Zeile. | `line`: Zeile | 1 im Absatz des Cursors, sonst gedimmt | – |
| `boolean dispatchCharTyped(char ch)` | – | `ch` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |
