# `de.swfdtf.ui`: SpeakerCaptionStyler bis UiAccessibilityAuditRunner.Severity

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SpeakerCaptionStyler`

```text
final class SpeakerCaptionStyler
```

Sprecher-farbcodierte Barrierefreiheits-Captions (`#1849`): ordnet Sprechern eindeutige, WCAG-geprüfte Badge-Farben, optionale Namenspräfixe und Richtungspfeile (`<Links`, `Rechts>`) zu. Die Badge-Farbe ist die Schriftfarbe des Sprecherkürzels auf der gewählten `CaptionBox`. Sie wird für jede Box so erzeugt, dass `MIN_CONTRAST` (`7:1`, WCAG AAA) nach der Rundung auf `#RRGGBB` erreicht ist. Eine `CaptionBox` ist nur wählbar, wenn dieser Kontrast überhaupt erreichbar ist: bei Boxen mit Leuchtdichte zwischen `0.093` und `0.30` gibt es weder hell noch dunkel eine Farbe mit `7:1`; `register(CaptionBox)` lehnt sie ab. Boxen sind deckend (`#RRGGBB`), da ein transparenter Hintergrund keinen Kontrast garantieren kann.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_CONTRAST` | `double` | `7.0` | Geforderter Mindestkontrast (WCAG 2.1 AAA, normaler Text). |
| `DEFAULT_BOXES` | `List<SpeakerCaptionStyler.CaptionBox>` | – | Vorgegebene wählbare Boxen (alle erfüllen `MIN_CONTRAST` mit Farbe, Text und Pfeil). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeakerCaptionStyler()` | Erzeugt einen Styler mit `DEFAULT_BOXES` und der Box `Dark Slate`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSelectable(SpeakerCaptionStyler.CaptionBox box)` | Prüft, ob für die Box Farben mit `MIN_CONTRAST` existieren. | `box`: Box | `true`, wenn sie wählbar ist | – |
| `void register(SpeakerCaptionStyler.CaptionBox box)` | Nimmt eine zusätzliche Box in die Auswahl auf. | `box`: Box | – | `IllegalArgumentException`: wenn `7:1` nicht erreichbar ist |
| `List<SpeakerCaptionStyler.CaptionBox> selectableBoxes()` | Liefert alle wählbaren Boxen. | – | unveränderliche Liste | – |
| `void selectBox(SpeakerCaptionStyler.CaptionBox box)` | Wählt die aktive Box. | `box`: Box (muss registriert sein) | – | – |
| `SpeakerCaptionStyler.CaptionBox selectedBox()` | Liefert die aktive Box. | – | Box | – |
| `void setNamePrefix(boolean enabled)` | Schaltet den Namenspräfix ein oder aus. | `enabled`: `true` für `Name:` | – | – |
| `void setDirectionArrows(boolean enabled)` | Schaltet die Richtungspfeile ein oder aus. | `enabled`: `true` für `<` und `>` | – | – |
| `String badgeColor(String speaker)` | Liefert die Badge-Farbe eines Sprechers auf der aktiven Box. Sprecher erhalten in Reihenfolge ihres ersten Auftretens verschiedene Farbtöne (Goldener Winkel). | `speaker`: Sprecher-ID | `#RRGGBB` mit Kontrast `>= 7:1` zur aktiven Box | – |
| `String badgeColor(String speaker, SpeakerCaptionStyler.CaptionBox box)` | Liefert die Badge-Farbe eines Sprechers auf einer beliebigen wählbaren Box. | `speaker`: Sprecher-ID<br>`box`: Box (nach `isSelectable(CaptionBox)`) | `#RRGGBB` mit Kontrast `>= 7:1` zur Box | – |
| `static String textColor(SpeakerCaptionStyler.CaptionBox box)` | Liefert die Textfarbe der Zeile auf der Box (Schwarz oder Weiß, je nach größerem Kontrast). | `box`: Box | `#000000` oder `#ffffff` | – |
| `SpeakerCaptionStyler.StyledCaption style(String speaker, String text, SpeakerCaptionStyler.Direction direction)` | Stylt eine Caption-Zeile. | `speaker`: Sprecher-ID (leer: keine Sprecheranzeige)<br>`text`: gesprochener Text<br>`direction`: Richtung | gestylte Zeile | – |
| `List<String> verifyAll(List<String> speakers)` | Automatische Farbprüfung: erzeugt für alle gegebenen Sprecher auf jeder wählbaren Box die Badge-Farbe und liefert alle Verletzungen von `MIN_CONTRAST` oder der Eindeutigkeit. | `speakers`: Sprecher-IDs | Fehlermeldungen; leer, wenn alles in Ordnung ist | – |

## `SpeakerCaptionStyler.CaptionBox`

```text
static final record SpeakerCaptionStyler.CaptionBox
```

Wählbare, deckende Caption-Box.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Anzeigename |
| `backgroundHex` | `String` | Hintergrund als `#RRGGBB` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptionBox(String name, String backgroundHex)` | Prüft Name und Farbformat. | `name`<br>`backgroundHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String backgroundHex()` | – | – | – | – |

## `SpeakerCaptionStyler.Direction`

```text
static final enum SpeakerCaptionStyler.Direction
```

Anzeige der Sprecherrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Sprecher links im Bild: `<Name`. |
| `RIGHT` | Sprecher rechts im Bild: `Name>`. |
| `NONE` | Mittig oder unbekannt: kein Pfeil. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpeakerCaptionStyler.Direction[] values()` | – | – | – | – |
| `static SpeakerCaptionStyler.Direction valueOf(String name)` | – | `name` | – | – |
| `static SpeakerCaptionStyler.Direction fromScreenX(float speakerX, float screenWidth)` | Leitet die Richtung aus der horizontalen Position des Sprechers ab. | `speakerX`: Mitte des Sprechers in Bildkoordinaten<br>`screenWidth`: Bildbreite | `LEFT` im linken, `RIGHT` im rechten Drittel, sonst `NONE` | – |

## `SpeakerCaptionStyler.StyledCaption`

```text
static final record SpeakerCaptionStyler.StyledCaption
```

Fertig gestylte Caption-Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Präfix aus Namen und Pfeil (leer ohne Präfix) |
| `body` | `String` | gesprochener Text |
| `badgeHex` | `String` | Farbe des Sprecher-Badges |
| `textHex` | `String` | Farbe des Zeilentextes |
| `boxHex` | `String` | Farbe der Caption-Box |
| `direction` | `SpeakerCaptionStyler.Direction` | Richtung |
| `badgeContrast` | `double` | Kontrast Badge zu Box |
| `textContrast` | `double` | Kontrast Text zu Box |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledCaption(String label, String body, String badgeHex, String textHex, String boxHex, SpeakerCaptionStyler.Direction direction, double badgeContrast, double textContrast)` | – | `label`<br>`body`<br>`badgeHex`<br>`textHex`<br>`boxHex`<br>`direction`<br>`badgeContrast`<br>`textContrast` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den Anzeigetext inklusive Präfix und Pfeil. | – | Text ohne Auszeichnung | – |
| `String richText()` | Liefert den Text mit eingefärbtem Sprecher-Badge (`{color=…}`-Tag des Rich-Text-Parsers). | – | Text mit Auszeichnung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String body()` | – | – | – | – |
| `String badgeHex()` | – | – | – | – |
| `String textHex()` | – | – | – | – |
| `String boxHex()` | – | – | – | – |
| `SpeakerCaptionStyler.Direction direction()` | – | – | – | – |
| `double badgeContrast()` | – | – | – | – |
| `double textContrast()` | – | – | – | – |

## `SpeechPreviewPanel`

```text
class SpeechPreviewPanel extends UiNode
```

Split-Screen-Spalte, die die Vorlesetexte des `FocusSpeechNarrator` mitlaufen lässt (`#1366`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeechPreviewPanel(FocusSpeechNarrator narrator)` | Erzeugt die Spalte. | `narrator`: Quelle | – |

## `SplashScreen`

```text
class SplashScreen extends Screen
```

Cold-start boot splash and loading overlay (`#0382`) displaying the KAGAYAKI brand, `EngineVersion` banner, load progress bar, and click/key skip in quick-test/demo mode.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"splash_screen"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplashScreen()` | Creates a splash screen (`Z = 550`) showing engine version metadata and progress. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setProgress(float value, String message)` | Updates normalized load progress `[0, 1]` and status caption. | `value`: progress fraction<br>`message`: optional status message (null keeps existing) | – | – |
| `float getProgress()` | Returns current splash loading progress in `[0, 1]`. | – | progress fraction | – |
| `SplashScreen setSkippable(boolean skippable)` | Enables or disables skipping via click/Space/Enter (e.g., demo/quick-test mode). | `skippable`: `true` to allow skipping before progress reaches `1.0` | `this` | – |
| `boolean isSkippable()` | Returns whether skipping is permitted. | – | `true` if skippable | – |
| `SplashScreen setOnComplete(Runnable onComplete)` | Sets callback invoked once when splash loading finishes or is skipped. | `onComplete`: completion callback (nullable) | `this` | – |
| `boolean trySkip()` | Skips the splash screen if `isSkippable()` is `true`. | – | `true` if skipped now | – |
| `boolean isDismissed()` | Returns whether this splash screen has completed and dismissed. | – | `true` when dismissed | – |
| `String getVersionBannerText()` | Returns displayed version banner text. | – | formatted engine version string | – |

## `SplitEditorDocument`

```text
final class SplitEditorDocument
```

Ein geöffnetes Dokument, das sich beliebig viele Editor-Ansichten teilen (`#1228`). Alle Ansichten lesen denselben `PieceTableEditor`; eine Änderung ist damit ohne Kopie oder Nachrichten sofort sichtbar. Beobachter werden synchron innerhalb des Änderungsaufrufs informiert, um Cursor und Scroll-Anker nachzuführen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitEditorDocument(String path, String text)` | Öffnet ein Dokument. | `path`: Dateipfad (Identität und Reitertitel)<br>`text`: Anfangsinhalt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String path()` | Liefert den Dateipfad. | – | Pfad | – |
| `PieceTable table()` | Liefert den aktuellen Textstand. | – | Piece-Table | – |
| `void replace(int offset, int length, String text)` | Ersetzt einen Bereich. | `offset`: Start<br>`length`: entfernte Zeichen<br>`text`: eingefügter Text | – | – |
| `boolean undo()` | Macht den letzten Schritt rückgängig. | – | `true`, falls etwas geändert wurde | – |
| `boolean redo()` | Stellt den zuletzt zurückgenommenen Schritt wieder her. | – | `true`, falls etwas geändert wurde | – |
| `void markSaved()` | Merkt den aktuellen Stand als gespeichert. | – | – | – |
| `boolean isDirty()` | Prüft, ob ungespeicherte Änderungen vorliegen. | – | `true`, falls geändert | – |

## `SplitEditorManager`

```text
final class SplitEditorManager extends UiNode
```

Split-Editor mit verschachtelten Editor-Gruppen und Tab-Leisten (`#1228`, `#1229`). Die Gruppen sind die `TabWellNode`s eines `DockLayoutEngine`-Baums, ein Reiter ist ein Panel darin. Jeder Reiter besitzt seine `SplitEditorPane`; beim Verschieben zwischen Gruppen wandert dieses Objekt mit, Cursor und Scroll-Position bleiben daher unverändert. Maus: Linksklick aktiviert, Ziehen sortiert um oder verschiebt in eine andere Gruppe, Mittelklick schließt (außer bei angehefteten Reitern), die Schaltfläche am rechten Rand öffnet die Liste der Reiter, die nicht in die Leiste passen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TAB_HEIGHT` | `float` | `26.0` | Höhe der Tab-Leiste. |
| `TAB_WIDTH` | `float` | `140.0` | Breite eines Reiters. |
| `OVERFLOW_WIDTH` | `float` | `24.0` | Breite der Überlauf-Schaltfläche. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitEditorManager()` | Erzeugt einen leeren Editor mit einer Gruppe. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> groups()` | Liefert die Gruppen-IDs in Baumreihenfolge. | – | IDs | – |
| `String activeGroup()` | Liefert die aktive Gruppe. | – | Gruppen-ID | – |
| `List<SplitEditorManager.Tab> tabs(String group)` | Liefert die Reiter einer Gruppe in Anzeigereihenfolge. | `group`: Gruppen-ID | Reiter | – |
| `Optional<SplitEditorManager.Tab> activeTab(String group)` | Liefert den aktiven Reiter einer Gruppe. | `group`: Gruppen-ID | Reiter oder leer | – |
| `SplitEditorManager.Tab open(SplitEditorDocument document, boolean preview)` | Öffnet ein Dokument in der aktiven Gruppe. Eine Vorschau ersetzt die bisherige Vorschau der Gruppe. | `document`: Dokument<br>`preview`: `true` für den Vorschaumodus | Reiter | – |
| `SplitEditorManager.Tab split(String tabId, SplitNode.Orientation orientation)` | Teilt die Gruppe eines Reiters und zeigt dessen Dokument in der neuen Gruppe in einer unabhängigen Ansicht. | `tabId`: Ausgangsreiter<br>`orientation`: `HORIZONTAL` = nebeneinander, `VERTICAL` = übereinander | Reiter der neuen Gruppe | – |
| `void activate(String tabId)` | Aktiviert einen Reiter und fokussiert seine Ansicht. | `tabId`: Reiter | – | – |
| `void setPinned(String tabId, boolean pinned)` | Heftet einen Reiter an (er rückt zu den angehefteten nach vorn) oder löst ihn. | `tabId`: Reiter<br>`pinned`: neuer Zustand | – | – |
| `boolean close(String tabId)` | Schließt einen Reiter; angeheftete Reiter sind geschützt. | `tabId`: Reiter | `true`, falls geschlossen | – |
| `void move(String tabId, String group, int index)` | Verschiebt einen Reiter an eine Position einer Gruppe (Umsortieren oder Gruppenwechsel). | `tabId`: Reiter<br>`group`: Zielgruppe<br>`index`: Zielposition | – | – |
| `Rect2f groupBounds(String group)` | Liefert den Bereich einer Gruppe (inklusive Tab-Leiste). | `group`: Gruppen-ID | Rechteck in logischen Koordinaten | – |
| `Optional<Rect2f> tabBounds(String tabId)` | Liefert das Rechteck eines in der Leiste sichtbaren Reiters. | `tabId`: Reiter | Rechteck oder leer, falls der Reiter im Überlauf liegt | – |
| `List<SplitEditorManager.Tab> visibleTabs(String group)` | Liefert die in der Leiste gezeigten Reiter; der aktive ist immer darunter. | `group`: Gruppen-ID | sichtbare Reiter | – |
| `List<SplitEditorManager.Tab> overflowTabs(String group)` | Liefert die Reiter der Überlauf-Liste. | `group`: Gruppen-ID | verdeckte Reiter | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |
| `boolean dispatchCharTyped(char ch)` | – | `ch` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `String groupOf(String tabId)` | Liefert die Gruppe eines Reiters. | `tabId`: Reiter | Gruppen-ID | – |

## `SplitEditorManager.Tab`

```text
static final class SplitEditorManager.Tab
```

Ein Reiter samt Ansicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die Reiter-ID. | – | ID | – |
| `SplitEditorPane pane()` | Liefert die Ansicht. | – | Ansicht | – |
| `boolean pinned()` | Prüft, ob der Reiter angeheftet ist. | – | `true`, falls angeheftet | – |
| `boolean preview()` | Prüft, ob der Reiter im kursiven Vorschaumodus ist. | – | `true` für Vorschau | – |
| `String title()` | Liefert den Titel (Dateiname). | – | Titel | – |

## `SplitEditorPane`

```text
final class SplitEditorPane extends UiNode
```

Eine Ansicht auf ein `SplitEditorDocument` mit eigenem Cursor und eigener Scroll-Position (`#1228`, `#1229`). Die sichtbaren Zeilen werden bei jedem Zugriff aus dem gemeinsamen Dokument gelesen. Ändert eine andere Ansicht Zeilen oberhalb des eigenen Ausschnitts, wandert der Scroll-Anker mit, der Ausschnitt bleibt stehen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LINE_HEIGHT` | `float` | `18.0` | Zeilenhöhe in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitEditorPane(SplitEditorDocument document)` | Erzeugt eine Ansicht. | `document`: geteiltes Dokument | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitEditorDocument document()` | Liefert das Dokument. | – | Dokument | – |
| `int cursor()` | Liefert die Cursor-Position als Zeichen-Offset. | – | Offset | – |
| `void setCursor(int offset)` | Setzt den Cursor (auf das Dokument geklemmt). | `offset`: Zeichen-Offset | – | – |
| `double scrollY()` | Liefert den vertikalen Scroll-Versatz. | – | Pixel | – |
| `double scrollX()` | Liefert den horizontalen Scroll-Versatz. | – | Pixel | – |
| `void scrollTo(double x, double y)` | Setzt beide Scroll-Versätze. | `x`: horizontal in Pixeln<br>`y`: vertikal in Pixeln | – | – |
| `int firstVisibleLine()` | Liefert die erste sichtbare Zeile. | – | Zeilenindex | – |
| `List<String> visibleLines()` | Liefert die aktuell sichtbaren Zeilen, direkt aus dem Dokument gelesen. | – | Zeilen ohne Zeilenumbruch | – |

## `SplitNode`

```text
final class SplitNode extends DockNode
```

Binäre Teilung des Docking-Baums (`#1222`) mit stufenlosem Teilungsverhältnis.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitNode(String id, SplitNode.Orientation orientation, double ratio, DockNode first, DockNode second)` | Erzeugt eine Teilung. | `id`: Knoten-ID<br>`orientation`: Richtung<br>`ratio`: Anteil des ersten Kindes am verfügbaren Platz (`0..1`)<br>`first`: erstes Kind (links bzw. oben)<br>`second`: zweites Kind (rechts bzw. unten) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitNode.Orientation orientation()` | Liefert die Richtung. | – | Richtung | – |
| `double ratio()` | Liefert das Teilungsverhältnis. | – | Anteil des ersten Kindes | – |
| `void setRatio(double ratio)` | Setzt das Teilungsverhältnis stufenlos. | `ratio`: Anteil `0..1` | – | – |
| `DockNode first()` | Liefert das erste Kind. | – | erstes Kind | – |
| `DockNode second()` | Liefert das zweite Kind. | – | zweites Kind | – |
| `int minWidth(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int minHeight(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int depth()` | – | – | – | – |

## `SplitNode.Orientation`

```text
static final enum SplitNode.Orientation
```

Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Kinder nebeneinander (vertikaler Splitter-Griff). |
| `VERTICAL` | Kinder übereinander (horizontaler Splitter-Griff). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplitNode.Orientation[] values()` | – | – | – | – |
| `static SplitNode.Orientation valueOf(String name)` | – | `name` | – | – |

## `SplitPaneWidget`

```text
class SplitPaneWidget extends UiNode
```

Stufenloser Split-Pane-Container (`#1843`): teilt Arbeits- oder HUD-Bereiche in zwei Kind-Panels mit verschiebbarem Divider, `minSize`-Klemmen und Doppelklick-Reset. Das Teilungsverhältnis (`getRatio()`) bezieht sich auf den Platz abzüglich Divider und bleibt beim Verkleinern des Elternfensters erhalten; sichtbar geklemmt wird nur im Layout. Ein Kind-Panel unterschreitet seine `minSize` nie: Reicht der Platz für beide Mindestgrößen nicht, behalten beide ihre Mindestgröße und das zweite Panel ragt über den Rand hinaus (`isOverflowing()`; beim Rendern wird auf die Bounds beschnitten). Verschachtelte `SplitPaneWidget`s melden ihre Mindestgröße über `minimumSize()` an das Elternpanel weiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DIVIDER_THICKNESS` | `float` | `6.0` | Standarddicke des Dividers in logischen Pixeln. |
| `DOUBLE_CLICK_NANOS` | `long` | `400000000` | Maximaler Abstand zweier Klicks für den Doppelklick-Reset in Nanosekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitPaneWidget(SplitPaneWidget.Orientation orientation)` | Erzeugt einen Split-Pane mit Teilungsverhältnis `0.5`. | `orientation`: Richtung der Teilung | – |
| `SplitPaneWidget(SplitPaneWidget.Orientation orientation, double initialRatio)` | Erzeugt einen Split-Pane. | `orientation`: Richtung der Teilung<br>`initialRatio`: Anteil des ersten Panels am verfügbaren Platz (`0..1`); zugleich Reset-Wert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplitPaneWidget setPanes(UiNode firstPane, UiNode secondPane)` | Setzt beide Kind-Panels (ersetzt vorhandene). | `firstPane`: linkes bzw. oberes Panel<br>`secondPane`: rechtes bzw. unteres Panel | `this` | – |
| `UiNode getFirstPane()` | Liefert das erste Panel. | – | Panel oder `null` | – |
| `UiNode getSecondPane()` | Liefert das zweite Panel. | – | Panel oder `null` | – |
| `SplitPaneWidget.Orientation getOrientation()` | Liefert die Teilungsrichtung. | – | Richtung | – |
| `SplitPaneWidget setMinSizes(float firstMin, float secondMin)` | Setzt die Mindestgrößen der Panels entlang der Teilungsachse (die Querachse bleibt unbeschränkt). | `firstMin`: Mindestgröße des ersten Panels (`>= 0`)<br>`secondMin`: Mindestgröße des zweiten Panels (`>= 0`) | `this` | – |
| `SplitPaneWidget setMinSize(int pane, float width, float height)` | Setzt die Mindestgröße eines Panels in beiden Achsen. | `pane`: `0` für das erste, `1` für das zweite Panel<br>`width`: Mindestbreite (`>= 0`)<br>`height`: Mindesthöhe (`>= 0`) | `this` | – |
| `double getRatio()` | Liefert das Teilungsverhältnis. | – | Anteil des ersten Panels am Platz ohne Divider (`0..1`) | – |
| `SplitPaneWidget setRatio(double newRatio)` | Setzt das Teilungsverhältnis (wird beim Layout an die Mindestgrößen geklemmt). | `newRatio`: Anteil `0..1` | `this` | – |
| `SplitPaneWidget setDefaultRatio(double value)` | Setzt den Wert, auf den ein Doppelklick auf den Divider zurücksetzt. | `value`: Anteil `0..1` | `this` | – |
| `SplitPaneWidget resetRatio()` | Setzt das Teilungsverhältnis auf den Standardwert zurück. | – | `this` | – |
| `SplitPaneWidget setDividerThickness(float thickness)` | Setzt die Dicke des Dividers. | `thickness`: Dicke in logischen Pixeln (`>= 1`) | `this` | – |
| `float getDividerThickness()` | Liefert die Dicke des Dividers. | – | Dicke in logischen Pixeln | – |
| `SplitPaneWidget setClock(LongSupplier nanoClock)` | Ersetzt die Zeitquelle für die Doppelklick-Erkennung (Tests). | `nanoClock`: Zeitquelle in Nanosekunden | `this` | – |
| `boolean isOverflowing()` | Liefert, ob der Platz für beide Mindestgrößen fehlt und das zweite Panel überragt. | – | `true` bei Überlauf | – |
| `boolean isDragging()` | Liefert, ob der Divider gerade gezogen wird. | – | `true` beim Ziehen | – |
| `Vec2f minimumSize()` | Liefert die kleinste Größe, bei der beide Panels (samt verschachtelter Split-Panes) ihre Mindestgröße halten. | – | Mindestbreite und -höhe inklusive Padding | – |
| `float firstPaneSize(float mainLength)` | Liefert die geklemmte Größe des ersten Panels entlang der Teilungsachse für die gegebene Gesamtlänge. | `mainLength`: Länge des Inhaltsbereichs entlang der Teilungsachse | Größe des ersten Panels (mindestens dessen `minSize`) | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `Rect2f dividerBounds()` | Liefert das Rechteck des Dividers im aktuellen Layout. | – | Divider-Bounds in logischen Koordinaten | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | – | `lx`<br>`ly` | – | – |

## `SplitPaneWidget.Orientation`

```text
static final enum SplitPaneWidget.Orientation
```

Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Panels nebeneinander, vertikaler Divider. |
| `VERTICAL` | Panels übereinander, horizontaler Divider. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplitPaneWidget.Orientation[] values()` | – | – | – | – |
| `static SplitPaneWidget.Orientation valueOf(String name)` | – | `name` | – | – |

## `SplitScreenHudLayout`

```text
final class SplitScreenHudLayout
```

Lokaler Split-Screen für 2 bis 4 Spieler (`#1942`): je Viewport ein eigener `ScreenManager` mit eigenem Fokus und eigenen Modal-Screens; Layout und Zeichnen bleiben im Viewport.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitScreenHudLayout(int players, float width, float height)` | Teilt die Fläche auf. | `players`: 2 bis 4<br>`width`: logische Breite<br>`height`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Rect2f> partition(int players, float width, float height)` | Viewports ohne Überlappung: 2 nebeneinander, 3 oben einer und unten zwei, 4 im Raster. | `players`: 2 bis 4<br>`width`: Breite<br>`height`: Höhe | Rechtecke je Spieler | – |
| `int players()` | Liefert die Spielerzahl. | – | Anzahl | – |
| `Rect2f viewport(int player)` | Liefert den Viewport eines Spielers. | `player`: ab 0 | Rechteck | – |
| `ScreenManager manager(int player)` | Liefert den Screen-Stapel eines Spielers (eigener Fokus, eigene Modals). | `player`: ab 0 | Stapel | – |
| `void update(int player, double dt, InputManager input)` | Aktualisiert einen Spieler mit dessen Eingabe. | `player`: ab 0<br>`dt`: Sekunden<br>`input`: Eingabe dieses Spielers oder `null` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | Zeichnet alle Spieler, jeweils auf den eigenen Viewport beschnitten. | `pipeline`: Pipeline<br>`fontManager`: Schriften<br>`textureManager`: Texturen<br>`elapsedSeconds`: Zeit | – | – |

## `SpringTransitionEngine`

```text
final class SpringTransitionEngine
```

Deklarative UI-State-Machine mit Federphysik-Transitions (`#1826`). Jeder gebundene `UiNode` befindet sich in genau einem `VisualState` (`normal`, `hover`, `pressed`, `focused`, `disabled`), abgeleitet aus seinen Flags. Für jede animierte Eigenschaft (`alpha`, `scale`, `offset_x`, `offset_y` oder frei benannt) zieht eine gedämpfte harmonische Feder (`m·x'' = −k·(x − Ziel) − c·x'`) den Wert zum Zielwert des aktuellen Zustands. `alpha` wird direkt auf `UiNode#setAlpha(float)` angewandt, alle anderen Werte sind über `value(UiNode, String)` für Renderer abrufbar. Bildratenunabhängigkeit: Die Integration erfolgt per klassischem Runge-Kutta 4. Ordnung in festen Teilschritten von `SUBSTEP_SECONDS` (1/720 s, gemeinsamer Teiler von 30, 60, 72, 90, 120, 144, 180, 240 Hz). Der nicht durch Teilschritte gedeckte Rest eines Frames wird als unverbindlicher RK4-Teilschritt vom letzten festen Zustand aus angezeigt, ohne den Zustand fortzuschreiben. Damit liegen alle Bildraten auf derselben Zielkurve.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUBSTEP_SECONDS` | `double` | `0.001388888888888889` | Fester Integrations-Teilschritt in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpringTransitionEngine()` | Erzeugt eine leere Engine. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bind(UiNode node, SpringTransitionEngine.TransitionSpec spec)` | Bindet eine Transition an einen Knoten (ersetzt eine bestehende Bindung). | `node`: Knoten<br>`spec`: Transition | – | – |
| `void setOvershootAllowed(boolean allowed)` | Erlaubt oder sperrt das Überschwingen aller laufenden und künftigen Federn (`#1911`). | `allowed`: `false` klemmt auf kritische Dämpfung | – | – |
| `SpringTransitionEngine.TransitionSpec specOf(UiNode node)` | Liefert die Transition eines Knotens. | `node`: Knoten | Transition oder `null` | – |
| `SpringTransitionEngine.VisualState stateOf(UiNode node)` | Liefert den aktuellen visuellen Zustand eines gebundenen Knotens. | `node`: Knoten | Zustand oder `null` | – |
| `double value(UiNode node, String property)` | Liefert den animierten Wert einer Eigenschaft. | `node`: Knoten<br>`property`: Eigenschaft | Wert oder `NaN`, falls nicht animiert | – |
| `long substeps()` | Liefert die Anzahl ausgeführter fester Teilschritte. | – | Teilschritte | – |
| `void update(double dt)` | Rückt alle Federn um `dt` Sekunden vor: Zustände auflösen, Ziele setzen, feste RK4-Teilschritte integrieren und den Rest als Vorschau anzeigen. | `dt`: Framezeit in Sekunden | – | – |

## `SpringTransitionEngine.Spring`

```text
static final class SpringTransitionEngine.Spring
```

Einzelne gedämpfte Feder mit RK4-Integration.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spring(SpringTransitionEngine.SpringParams params, double start)` | Erzeugt eine ruhende Feder. | `params`: Parameter<br>`start`: Startwert (= Ziel) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOvershootAllowed(boolean allowed)` | Erlaubt oder sperrt das Überschwingen (`#1911`); gesperrt gilt mindestens kritische Dämpfung. | `allowed`: `true` für die eigenen Parameter | – | – |
| `double dampingRatio()` | Wirksamer Dämpfungsgrad `zeta`. | – | `zeta` | – |
| `void setTarget(double value)` | Setzt den Zielwert. | `value`: Ziel | – | – |
| `double target()` | Liefert den Zielwert. | – | Ziel | – |
| `double value()` | Liefert die zuletzt angezeigte Position (inkl. Rest-Teilschritt). | – | Position | – |
| `double velocity()` | Liefert die Geschwindigkeit des letzten festen Zustands. | – | Geschwindigkeit | – |
| `void reset(double newPosition, double newVelocity)` | Übernimmt Position und Geschwindigkeit, z. B. nach einer Geste (`#1869`). Das Ziel bleibt. | `newPosition`: Position<br>`newVelocity`: Geschwindigkeit in Einheiten je Sekunde | – | – |
| `void step(double h)` | Integriert einen festen RK4-Schritt und übernimmt den Zustand. | `h`: Schrittweite in Sekunden | – | – |
| `void preview(double remainder)` | Berechnet den Anzeigewert `remainder` Sekunden nach dem letzten festen Zustand, ohne ihn zu übernehmen. | `remainder`: Rest in Sekunden (≥ 0) | – | – |
| `boolean isAtRest()` | Liefert, ob die Feder (nahezu) ruht. | – | `true`, wenn Abstand und Geschwindigkeit unter `1e-6` liegen | – |

## `SpringTransitionEngine.SpringParams`

```text
static final record SpringTransitionEngine.SpringParams
```

Federparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stiffness` | `double` | Federkonstante `k` (&gt; 0) |
| `damping` | `double` | Dämpfung `c` (≥ 0) |
| `mass` | `double` | Masse `m` (&gt; 0) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `SpringTransitionEngine.SpringParams` | – | Standard wie bei gängigen UI-Federn: `k = 170, c = 26, m = 1`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpringParams(double stiffness, double damping, double mass)` | Validiert die Parameter. | `stiffness`<br>`damping`<br>`mass` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double stiffness()` | – | – | – | – |
| `double damping()` | – | – | – | – |
| `double mass()` | – | – | – | – |

## `SpringTransitionEngine.TransitionSpec`

```text
static final class SpringTransitionEngine.TransitionSpec
```

Deklarative Transition (`.vjava`-Block `transition:`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionSpec(SpringTransitionEngine.SpringParams params)` | Erzeugt eine Transition. | `params`: Federparameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SpringTransitionEngine.TransitionSpec set(SpringTransitionEngine.VisualState state, String property, double value)` | Setzt den Zielwert einer Eigenschaft in einem Zustand. | `state`: Zustand<br>`property`: Eigenschaft<br>`value`: Zielwert | diese Transition | – |
| `SpringTransitionEngine.SpringParams params()` | Liefert die Federparameter. | – | Parameter | – |
| `List<String> properties()` | Liefert alle animierten Eigenschaften. | – | Eigenschaftsnamen | – |
| `double targetFor(SpringTransitionEngine.VisualState state, String property)` | Liefert den Zielwert einer Eigenschaft im Zustand (Rückfall: `normal`, dann Eigenschafts-Default `1` für `alpha`/`scale`, sonst `0`). | `state`: Zustand<br>`property`: Eigenschaft | Zielwert | – |

## `SpringTransitionEngine.VisualState`

```text
static final enum SpringTransitionEngine.VisualState
```

Visueller Interaktionszustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Ruhezustand. |
| `HOVER` | Maus über dem Element. |
| `PRESSED` | Gedrückt. |
| `FOCUSED` | Fokussiert (Tastatur/Gamepad). |
| `DISABLED` | Deaktiviert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpringTransitionEngine.VisualState[] values()` | – | – | – | – |
| `static SpringTransitionEngine.VisualState valueOf(String name)` | – | `name` | – | – |
| `static SpringTransitionEngine.VisualState of(UiNode node)` | Leitet den Zustand aus den Flags eines Knotens ab (Priorität: disabled, pressed, hover, focused, normal). | `node`: Knoten | Zustand | – |
| `static SpringTransitionEngine.VisualState parse(String name)` | Parst einen `.vjava`-Zustandsnamen. | `name`: z. B. `"hover"` | Zustand | `IllegalArgumentException`: bei unbekanntem Namen |

## `StaggeredChoreography`

```text
final class StaggeredChoreography
```

Gestaffelte Ein- und Ausblendung der Kinder eines Containers (`#1867`). Die Verzögerung je Kind ist höchstens `stagger`; reicht der Gesamtdeckel nicht, wird sie gestaucht, sodass die letzte Verzögerung plus Dauer nie über `cap` liegt. Eingaben werden nie gesperrt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaggeredChoreography(UiNode container, StaggeredChoreography.Timing timing)` | Bindet die Choreografie an einen Container; sie startet beim ersten `update(double)` mit dem Einblenden. | `container`: Container<br>`timing`: Zeitwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReduceMotion(boolean reduce)` | Bei reduzierter Bewegung blenden alle Kinder gleichzeitig (ohne Versatz). | `reduce`: `true` ohne Versatz | – | – |
| `void enter()` | Startet das Einblenden vom angezeigten Wert aus. | – | – | – |
| `void exit()` | Startet das Ausblenden vom angezeigten Wert aus. | – | – | – |
| `double delayMillis(int index, int count)` | Startverzögerung eines Kindes. | `index`: Position<br>`count`: Anzahl der Kinder | Verzögerung in Millisekunden | – |
| `double totalMillis(int count)` | Zeit, bis die letzte Animation fertig ist; nie größer als der Deckel. | `count`: Anzahl der Kinder | Millisekunden | – |
| `boolean isFinished()` | Ist die laufende Choreografie abgeschlossen? | – | `true` nach der Gesamtzeit | – |
| `void update(double dt)` | Schreibt die Deckkraft fort. | `dt`: Sekunden | – | – |

## `StaggeredChoreography.Timing`

```text
static final record StaggeredChoreography.Timing
```

Zeitwerte in Millisekunden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `staggerMillis` | `double` | Wunschversatz je Kind |
| `durationMillis` | `double` | Blenddauer je Kind |
| `capMillis` | `double` | Gesamtdeckel |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `StaggeredChoreography.Timing` | – | Standard: `stagger 35ms`, Dauer 150 ms, Deckel 280 ms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Timing(double staggerMillis, double durationMillis, double capMillis)` | Prüft die Werte. | `staggerMillis`<br>`durationMillis`<br>`capMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StaggeredChoreography.Timing parse(Map<String, String> props)` | Liest deklarative Eigenschaften `stagger`, `duration`, `cap` (z. B. `35ms`). | `props`: Eigenschaften | Zeitwerte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double staggerMillis()` | – | – | – | – |
| `double durationMillis()` | – | – | – | – |
| `double capMillis()` | – | – | – | – |

## `StatusBadge`

```text
final class StatusBadge extends UiNode
```

Statusanzeige, die Farbe (aus `StatusPalette`) und Form gemeinsam trägt (`#1834`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SIZE` | `float` | `28.0` | Bevorzugte Kantenlänge in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusBadge(StatusPalette.Status status)` | Erzeugt die Anzeige. | `status`: dargestellter Status | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StatusBadge setAccessibilityMode(ColorBlindnessFilter.AccessibilityMode newMode)` | Schaltet die Palette um. | `newMode`: Barrierefreiheitsmodus | `this` | – |
| `String colorHex()` | Aktuell gezeichnete Farbe. | – | Hex-Farbe | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `StatusEffectBarWidget`

```text
final class StatusEffectBarWidget extends UiNode
```

Buff-/Debuff-Leiste (`#1874`) mit Stapelzahl, Restsekunden und radialem Cooldown-Sweep. Der abgelaufene Anteil wird als Uhrzeigersektor gezeichnet und per GPU-Scissor auf das Icon beschnitten. Läuft ein Effekt aus, gleiten die Nachbarn per Feder nach, statt zu springen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ICON` | `float` | `48.0` | Kantenlänge eines Icons. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusEffectBarWidget()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(String id, String iconPath, String colorHex, double seconds, int stacks)` | Fügt einen Effekt hinzu oder erneuert ihn. | `id`: Kennung<br>`iconPath`: Texturpfad (darf `null` sein)<br>`colorHex`: Hintergrundfarbe<br>`seconds`: Dauer<br>`stacks`: Stapelzahl | – | – |
| `void setReduceMotion(boolean reduce)` | Schaltet „Bewegung reduzieren“: Nachbarn springen. | `reduce`: `true` für keine Bewegung | – | – |
| `List<String> activeIds()` | Aktive Effekte in Anzeigereihenfolge. | – | Kennungen | – |
| `double iconX(String id)` | Angezeigte x-Position eines Icons relativ zur Leiste. | `id`: Kennung | x | – |
| `float sweepDegrees(String id)` | Abgelaufener Winkel des Sweeps. | `id`: Kennung | Grad in `[0, 360]` | – |
| `String label(String id)` | Beschriftung: Restsekunden (aufgerundet) und Stapel. | `id`: Kennung | z. B. `"3s x2"` | – |
| `void update(double dt)` | – | `dt` | – | – |

## `StatusPalette`

```text
final class StatusPalette
```

Statusfarben je Farbfehlsichtigkeit (`#1834`). Für Protanopie, Deuteranopie und Tritanopie ersetzen hochkontrastige Paletten die Standardfarben; sie halten unter LMS-Simulation paarweise einen CIEDE2000-Abstand von mindestens 25 und gegen `ThemePalette#CANVAS_BG` einen Kontrast von mindestens 3:1. Zusätzlich trägt jeder Status eine eigene Form (`Status#symbolRows()`), damit die Farbe nie der einzige Träger ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusPalette forMode(ColorBlindnessFilter.AccessibilityMode mode)` | Palette zum Barrierefreiheitsmodus. | `mode`: Modus; alle außer den drei Dichromasien liefern die Standardfarben | Palette | – |
| `String color(StatusPalette.Status status)` | Farbe eines Status. | `status`: Status | Hex-Farbe | – |

## `StatusPalette.Status`

```text
static final enum StatusPalette.Status
```

Statusarten mit redundantem Symbol (7×7-Raster, `#` = gefüllt).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Erfolg: Haken. |
| `WARNING` | Warnung: Dreieck. |
| `ERROR` | Fehler: Kreuz. |
| `INFO` | Hinweis: i. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusPalette.Status[] values()` | – | – | – | – |
| `static StatusPalette.Status valueOf(String name)` | – | `name` | – | – |
| `String[] symbolRows()` | Symbolzeilen von oben nach unten. | – | Kopie des 7×7-Rasters | – |

## `StatusTelemetryBar`

```text
final class StatusTelemetryBar extends HBox
```

Statusleiste mit kompakten Telemetrie-Badges und Detail-Popups (`#1306`): Git, Linter, FPS/VRAM, Hot-Swap und Indexierung. Das Linter-Badge führt direkt zum obersten Fehler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StatusTelemetryBar(StatusTelemetryBar.ProblemPanel problemPanel)` | Erzeugt die Leiste. | `problemPanel`: Ziel des Linter-Badges | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setGit(String branch, List<String> dirty)` | Setzt den Git-Status. | `branch`: Zweig<br>`dirty`: geänderte Dateien | – | – |
| `void setProblems(List<StatusTelemetryBar.Problem> problems)` | Setzt die Linter-Meldungen. | `problems`: Meldungen | – | – |
| `void setPerformance(double fps, long vramBytes)` | Setzt Leistungswerte. | `fps`: Bilder pro Sekunde<br>`vramBytes`: belegter Grafikspeicher | – | – |
| `void setHotSwap(String status)` | Setzt den Hot-Swap-Status. | `status`: Text | – | – |
| `void setIndexing(int done, int total)` | Setzt den Indexierungs-Fortschritt. | `done`: fertige Dateien<br>`total`: Dateien insgesamt | – | – |
| `List<String> popupLines()` | Liefert die Zeilen des offenen Popups. | – | Zeilen, leer ohne Popup | – |

## `StatusTelemetryBar.Badge`

```text
static final enum StatusTelemetryBar.Badge
```

Badge-Art.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GIT` | Git-Status. |
| `LINTER` | Linter-Zähler. |
| `PERFORMANCE` | Bildrate und Grafikspeicher. |
| `HOT_SWAP` | Hot-Swap-Status. |
| `INDEXING` | Indexierungs-Fortschritt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StatusTelemetryBar.Badge[] values()` | – | – | – | – |
| `static StatusTelemetryBar.Badge valueOf(String name)` | – | `name` | – | – |

## `StatusTelemetryBar.Problem`

```text
static final record StatusTelemetryBar.Problem
```

Linter-Meldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `error` | `boolean` | Fehler (sonst Warnung) |
| `file` | `String` | Datei |
| `line` | `int` | Zeile |
| `message` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Problem(boolean error, String file, int line, String message)` | – | `error`<br>`file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean error()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `StatusTelemetryBar.ProblemPanel`

```text
static final class StatusTelemetryBar.ProblemPanel extends UiNode
```

Problem-Panel: Fehler zuerst, je nach Datei und Zeile.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProblemPanel()` | Erzeugt ein geschlossenes Panel. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setProblems(List<StatusTelemetryBar.Problem> values)` | Setzt die Meldungen. | `values`: Meldungen | – | – |
| `void focusTop()` | Öffnet bzw. fokussiert das Panel und wählt den obersten Fehler. | – | – | – |
| `StatusTelemetryBar.Problem selected()` | Liefert die gewählte Meldung. | – | Meldung oder `null` | – |

## `StealthAwarenessArcWidget`

```text
final class StealthAwarenessArcWidget extends UiNode
```

Tarn- und Entdeckungsbogen um das Fadenkreuz (`#1877`). Mehrere Gegner werden auf die höchste Wahrnehmung aggregiert; deren Richtung liefert den Richtungsvektor. Ein optionaler Puls meldet sich ab `Level#SEARCHING` in kürzeren Abständen, je höher die Stufe ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StealthAwarenessArcWidget()` | Erzeugt das Widget ohne Inhalt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setThreats(List<StealthAwarenessArcWidget.Threat> threats)` | Übernimmt alle Gegner eines Frames. | `threats`: Gegner | – | – |
| `void setPulse(Runnable sound)` | Setzt den akustischen Puls (`null` = aus). | `sound`: spielt den Ton | – | – |
| `double awareness()` | Höchste Wahrnehmung. | – | `[0, 1]` | – |
| `StealthAwarenessArcWidget.Level level()` | Stufe zur höchsten Wahrnehmung. | – | Stufe | – |
| `Vec2f direction()` | Richtungsvektor zur stärksten Bedrohung (Bildschirmkoordinaten, vorn = oben). | – | Einheitsvektor oder Nullvektor | – |
| `void update(double dt)` | – | `dt` | – | – |

## `StealthAwarenessArcWidget.Level`

```text
static final enum StealthAwarenessArcWidget.Level
```

Wahrnehmungsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAWARE` | Nichts bemerkt. |
| `SUSPICIOUS` | Misstrauisch. |
| `SEARCHING` | Sucht. |
| `ALERTED` | Alarmiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StealthAwarenessArcWidget.Level[] values()` | – | – | – | – |
| `static StealthAwarenessArcWidget.Level valueOf(String name)` | – | `name` | – | – |

## `StealthAwarenessArcWidget.Threat`

```text
static final record StealthAwarenessArcWidget.Threat
```

Wahrnehmung eines Gegners.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `awareness` | `double` | `0` bis `1` (alarmiert) |
| `bearingDegrees` | `double` | Richtung relativ zum Blick, im Uhrzeigersinn, `0` = vorn |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Threat(double awareness, double bearingDegrees)` | – | `awareness`<br>`bearingDegrees` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double awareness()` | – | – | – | – |
| `double bearingDegrees()` | – | – | – | – |

## `StickyScrollContainer`

```text
class StickyScrollContainer extends UiNode
```

Scroll-Container mit `position: sticky` (`#1853`): Sektionsüberschriften kleben am oberen Rand, bis die nächste sie hinausschiebt; die erste Tabellenspalte klebt beim waagerechten Scrollen am linken Rand. Die Scroll-Offsets werden auf ganze Pixel gerastet und alle Positionen daraus abgeleitet, damit nichts zittert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StickyScrollContainer()` | Erzeugt einen leeren Container. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StickyScrollContainer addSection(UiNode header)` | Beginnt eine Sektion mit klebender Überschrift. | `header`: Überschrift mit bevorzugter Höhe | `this` | – |
| `StickyScrollContainer addRow(UiNode row)` | Fügt eine Zeile an. | `row`: Zeile mit bevorzugter Höhe | `this` | – |
| `StickyScrollContainer addRow(UiNode firstColumn, UiNode cells)` | Fügt eine Tabellenzeile mit klebender erster Spalte an. | `firstColumn`: erste Zelle; sollte einen Hintergrund haben<br>`cells`: übrige Zellen | `this` | – |
| `StickyScrollContainer setColumnWidths(float firstColumnWidth, float totalWidth)` | Legt die Spaltenmaße fest. | `firstColumnWidth`: Breite der ersten Spalte<br>`totalWidth`: Gesamtbreite inklusive erster Spalte (`0` = Sichtbreite) | `this` | – |
| `void setScroll(double x, double y)` | Setzt die Scroll-Offsets (geklemmt). | `x`: waagerecht<br>`y`: senkrecht | – | – |
| `double getScrollY()` | Senkrechter Offset. | – | Offset | – |
| `double getScrollX()` | Waagerechter Offset. | – | Offset | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |

## `StickyScrollHeader`

```text
final class StickyScrollHeader extends UiNode
```

Fixiert die umschließenden Block-Kopfzeilen am oberen Editorrand (`#1255`). Ein Klick springt zur Zeile. Bezugszeile ist die Cursorzeile; fixiert werden alle umschließenden Kopfzeilen, die oberhalb des sichtbaren Ausschnitts liegen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ScriptOutline.Block> headers()` | Liefert die fixierten Kopfzeilen von außen nach innen. | – | Blöcke | – |
| `Rect2f headerBounds(int index)` | Liefert das Rechteck einer fixierten Zeile. | `index`: Position in `headers()` | Rechteck | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `StreamerPrivacyMaskMode`

```text
final class StreamerPrivacyMaskMode
```

Streamer- und Datenschutz-Modus (`#1966`): ersetzt Dateipfade und den Benutzernamen durch neutrale Angaben. Ab dem Beginn eines absoluten Pfads fällt der Rest der Zeile weg, damit auch Pfade mit Leerzeichen verschwinden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PATH` | `String` | `"‹Pfad›"` | Ersatz für einen Pfad. |
| `USER` | `String` | `"‹Profil›"` | Ersatz für den Benutzernamen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String mask(String text)` | Maskiert einen Anzeigetext. | `text`: Text oder `null` | Text ohne Pfade und Benutzernamen | – |

## `StructuredQuery`

```text
final class StructuredQuery
```

Abfragesprache `rarity:epic tag:fire level>=10` (`#1926`). Fehlerhafte Tokens werden einzeln markiert und beim Filtern übersprungen; die übrigen gelten weiter. Freie Wörter suchen im Feld `name`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StructuredQuery parse(String text)` | Zerlegt eine Abfrage. | `text`: Eingabe | geparste Abfrage | – |
| `List<StructuredQuery.Token> tokens()` | Tokens in Textreihenfolge. | – | Tokens | – |
| `boolean matches(Map<String, ?> item)` | Prüft einen Datensatz; Sammlungen (z. B. Tags) passen, wenn ein Element passt. | `item`: Feldname zu Wert | `true`, wenn alle gültigen Tokens passen | – |

## `StructuredQuery.Token`

```text
static final record StructuredQuery.Token
```

Ein Token mit Quellposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Anfang im Text |
| `end` | `int` | Ende (exklusiv) |
| `field` | `String` | Feldname oder leer bei freiem Wort |
| `operator` | `String` | Operator oder leer |
| `value` | `String` | Wert ohne Anführungszeichen |
| `operatorStart` | `int` | Anfang des Operators oder -1 |
| `error` | `String` | Fehlertext oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(int start, int end, String field, String operator, String value, int operatorStart, String error)` | – | `start`<br>`end`<br>`field`<br>`operator`<br>`value`<br>`operatorStart`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean valid()` | Gültigkeit. | – | `true` ohne Fehler | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `String field()` | – | – | – | – |
| `String operator()` | – | – | – | – |
| `String value()` | – | – | – | – |
| `int operatorStart()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `StructuredQueryFilterBar`

```text
final class StructuredQueryFilterBar extends UiNode
```

Suchleiste mit Syntax-Einfärbung und Autocomplete-Dropdown für `StructuredQuery` (`#1926`). Feldnamen und Werte der Vorschläge stammen aus dem Schema; Pfeile wählen, Tab oder Enter übernehmen, Escape schließt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StructuredQueryFilterBar(Map<String, List<String>> schema)` | Erzeugt die Leiste. | `schema`: Feldname zu bekannten Werten (Reihenfolge bestimmt die Vorschläge) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOnChange(Consumer<StructuredQuery> listener)` | Meldet Änderungen. | `listener`: Empfänger | – | – |
| `void setText(String value)` | Setzt den Text. | `value`: Abfrage | – | – |
| `String getText()` | Aktueller Text. | – | Text | – |
| `StructuredQuery query()` | Aktuelle Abfrage. | – | geparst | – |
| `List<StructuredQueryFilterBar.Span> spans()` | Farbabschnitte; nur das fehlerhafte Token ist `SpanKind#ERROR`. | – | Abschnitte | – |
| `List<String> suggestions()` | Vorschläge für das letzte Token. | – | vollständige Token-Texte | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | – | `lx`<br>`ly`<br>`button` | – | – |

## `StructuredQueryFilterBar.Span`

```text
static final record StructuredQueryFilterBar.Span
```

Eingefärbter Abschnitt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Anfang |
| `end` | `int` | Ende (exklusiv) |
| `kind` | `StructuredQueryFilterBar.SpanKind` | Bedeutung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(int start, int end, StructuredQueryFilterBar.SpanKind kind)` | – | `start`<br>`end`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `StructuredQueryFilterBar.SpanKind kind()` | – | – | – | – |

## `StructuredQueryFilterBar.SpanKind`

```text
static final enum StructuredQueryFilterBar.SpanKind
```

Bedeutung eines eingefärbten Abschnitts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Freies Wort. |
| `FIELD` | Feldname. |
| `OPERATOR` | Operator. |
| `VALUE` | Wert. |
| `ERROR` | Fehlerhaftes Token. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StructuredQueryFilterBar.SpanKind[] values()` | – | – | – | – |
| `static StructuredQueryFilterBar.SpanKind valueOf(String name)` | – | `name` | – | – |

## `StudioCueService`

```text
final class StudioCueService
```

Optionale Töne und Randblitze für Studio-Ereignisse (`#1363`). Ton und visueller Cue sind getrennt abschaltbar; bei deaktiviertem Audio wird der Tonausgang nie aufgerufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioCueService(Consumer<StudioCueService.Event> sound)` | Erzeugt den Dienst; Audio ist zunächst aus. | `sound`: Tonausgang | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setAudioEnabled(boolean enabled)` | Schaltet die Töne. | `enabled`: `true` für Ton | – | – |
| `void setReduceMotion(boolean reduce)` | Bewegung reduzieren: ruhiger Rahmen ohne Ausblenden. | `reduce`: `true` zum Reduzieren | – | – |
| `void configure(StudioCueService.Event event, StudioCueService.VisualCue cue)` | Konfiguriert den visuellen Cue eines Ereignisses. | `event`: Ereignis<br>`cue`: Cue | – | – |
| `void signal(StudioCueService.Event event)` | Meldet ein Ereignis. | `event`: Ereignis | – | – |
| `void attach(ScriptDebugger debugger)` | Verbindet die Breakpoint-Treffer des Debuggers. | `debugger`: Debugger | – | – |
| `StudioCueService.VisualCue activeCue()` | Liefert den gerade sichtbaren Cue. | – | Cue oder `null` | – |
| `UiNode overlay()` | Liefert das Overlay, das den Randblitz zeichnet. | – | Widget, das die ganze Fläche bedecken soll | – |

## `StudioCueService.Event`

```text
static final enum StudioCueService.Event
```

Ereignis.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BUILD_FINISHED` | Build abgeschlossen. |
| `LINT_ERROR` | Linter-Fehler. |
| `BREAKPOINT_HIT` | Breakpoint erreicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioCueService.Event[] values()` | – | – | – | – |
| `static StudioCueService.Event valueOf(String name)` | – | `name` | – | – |

## `StudioCueService.VisualCue`

```text
static final record StudioCueService.VisualCue
```

Visueller Cue eines Ereignisses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `colorHex` | `String` | Randfarbe |
| `seconds` | `double` | Dauer; `0` schaltet den Blitz ab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisualCue(String colorHex, double seconds)` | Prüft die Werte. | `colorHex`<br>`seconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String colorHex()` | – | – | – | – |
| `double seconds()` | – | – | – | – |

## `StudioKeymap`

```text
final class StudioKeymap
```

Tastenbelegung der Studio-Aktionen mit Mehrfach-Chords (`#1290`), z. B. `Ctrl+K Ctrl+C`. Kollisionen (gleiche Folge oder Präfix) werden gemeldet; `keybindings.json` ist die Persistenz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioKeymap()` | Erzeugt eine leere Belegung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioKeymap studioDefaults()` | Erzeugt die Vorgabebelegung der Studio-Aktionen. | – | Keymap | – |
| `static List<StudioKeymap.Stroke> parse(String chord)` | Zerlegt eine Folge wie `"Ctrl+K Ctrl+C"`. | `chord`: Text | Anschläge | – |
| `List<StudioKeymap.Conflict> bind(String action, String chord)` | Belegt eine Aktion neu. Die Belegung gilt auch bei Kollision; die Warnung steht im Ergebnis. | `action`: Aktion<br>`chord`: Folge | Kollisionen dieser Belegung | – |
| `List<StudioKeymap.Conflict> conflicts()` | Liefert alle Kollisionen. | – | Paare mit gleicher Folge oder Präfixbeziehung | – |
| `Optional<String> chordOf(String action)` | Liefert die Folge einer Aktion. | `action`: Aktion | Text oder leer | – |
| `Optional<String> press(int key, int mods)` | Verarbeitet einen Tastendruck. | `key`: GLFW-Taste<br>`mods`: GLFW-Modifikatoren | ausgelöste Aktion; leer bei Teilfolge oder unbelegter Taste | – |
| `boolean isChordPending()` | Prüft, ob eine Teilfolge aussteht. | – | `true` nach dem ersten Anschlag eines Chords | – |
| `void export(Path file)` | Exportiert die Belegung. | `file`: Zieldatei `keybindings.json` | – | `IOException`: bei Schreibfehlern |
| `void load(Path file)` | Lädt eine exportierte Belegung über die vorhandene. | `file`: Quelldatei | – | `IOException`: bei Lesefehlern |

## `StudioKeymap.Conflict`

```text
static final record StudioKeymap.Conflict
```

Kollision zweier Belegungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktion |
| `other` | `String` | kollidierende Aktion |
| `chord` | `String` | Folge der kollidierenden Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(String action, String other, String chord)` | – | `action`<br>`other`<br>`chord` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String other()` | – | – | – | – |
| `String chord()` | – | – | – | – |

## `StudioKeymap.Stroke`

```text
static final record StudioKeymap.Stroke
```

Ein Anschlag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `int` | GLFW-Taste |
| `mods` | `int` | GLFW-Modifikatoren (Ctrl, Shift, Alt, Super) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stroke(int key, int mods)` | – | `key`<br>`mods` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int key()` | – | – | – | – |
| `int mods()` | – | – | – | – |

## `StudioPerspectiveManager`

```text
final class StudioPerspectiveManager extends UiNode
```

Perspektiven-Umschalter des Studios mit Toolbar, Kurzbefehlen und je Perspektive gemerktem Docking-Layout (`#1231`). Jede Perspektive behält ihren `DockLayoutEngine`-Baum, ihre Seitenleisten, ihre Werkzeugpalette und (falls Fenster-Zugriff gesetzt ist) ihre Fenstergeometrie. Umschalten per Toolbar-Button oder `Ctrl/Cmd+1` bis `Ctrl/Cmd+4`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOOLBAR_HEIGHT` | `float` | `30.0` | Höhe der Toolbar. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioPerspectiveManager()` | Erzeugt den Umschalter mit den vier Standard-Layouts; aktiv ist `STORY`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DockWorkspace workspace()` | Liefert die Docking-Fläche. | – | Fläche | – |
| `StudioPerspectiveManager.Perspective current()` | Liefert die aktive Perspektive. | – | Perspektive | – |
| `List<String> activeSidebars()` | Liefert die Seitenleisten der aktiven Perspektive. | – | Panel-IDs | – |
| `List<String> toolPalette()` | Liefert die Werkzeugpalette der aktiven Perspektive. | – | Werkzeug-IDs | – |
| `void configure(List<String> sidebars, List<String> tools)` | Ändert Seitenleisten und Werkzeugpalette der aktiven Perspektive. | `sidebars`: Seitenleisten<br>`tools`: Werkzeuge | – | – |
| `void setWindowAccess(Supplier<StudioPerspectiveManager.WindowGeometry> reader, Consumer<StudioPerspectiveManager.WindowGeometry> writer)` | Setzt den Zugriff auf das Studio-Fenster. | `reader`: liest die aktuelle Geometrie<br>`writer`: stellt eine Geometrie her | – | – |
| `TextButton button(StudioPerspectiveManager.Perspective perspective)` | Liefert den Toolbar-Button einer Perspektive. | `perspective`: Perspektive | Button | – |
| `void switchTo(StudioPerspectiveManager.Perspective perspective)` | Wechselt die Perspektive und stellt ihre zuletzt genutzte Geometrie wieder her. | `perspective`: Ziel | – | – |
| `String toJson()` | Serialisiert alle Perspektiven (über Neustarts hinweg). | – | JSON | – |
| `void restore(String json)` | Stellt den Zustand aus `toJson()` wieder her. | `json`: JSON | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `StudioPerspectiveManager.Perspective`

```text
static final enum StudioPerspectiveManager.Perspective
```

Die vier Perspektiven; die Reihenfolge entspricht den Kurzbefehlen 1 bis 4.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORY` | Schreiben. |
| `DIRECTOR` | Inszenieren. |
| `DEBUGGER` | Fehlersuche. |
| `PROFILER` | Leistungsmessung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioPerspectiveManager.Perspective[] values()` | – | – | – | – |
| `static StudioPerspectiveManager.Perspective valueOf(String name)` | – | `name` | – | – |

## `StudioPerspectiveManager.WindowGeometry`

```text
static final record StudioPerspectiveManager.WindowGeometry
```

Position und Größe des Studio-Fensters.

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
| `WindowGeometry(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `StudioRoleProfile`

```text
final enum StudioRoleProfile
```

Produktionsrollen im Studio (`#1333`): ausgeblendete Docking-Panels, standardmäßig aktive Linter-Regeln und bevorzugte Befehle der Command-Palette.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WRITER` | Autorinnen und Autoren. |
| `ARTIST` | Grafik. |
| `ENGINEER` | Technik. |
| `QA` | Qualitätssicherung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioRoleProfile[] values()` | – | – | – | – |
| `static StudioRoleProfile valueOf(String name)` | – | `name` | – | – |
| `Set<String> hiddenPanels()` | Liefert die ausgeblendeten Panel-IDs. | – | IDs | – |
| `Set<String> lintRules()` | Liefert die standardmäßig aktiven Linter-Regel-Codes. | – | Codes | – |
| `int priority(String commandName)` | Priorität eines Befehls: früher genannte Stichworte zählen mehr. | `commandName`: Anzeigename | `0` ohne Bezug zur Rolle | – |
| `void apply(DockWorkspace workspace, String fullLayout, MultiModeCommandPalette palette)` | Wendet die Rolle auf Arbeitsfläche und Palette an. | `workspace`: Docking-Arbeitsfläche<br>`fullLayout`: Layout mit allen Panels als JSON (`DockLayoutEngine#toJson()`)<br>`palette`: Befehlspalette | – | – |

## `StudioTextField`

```text
class StudioTextField extends UiNode
```

Einzeiliges Studio-Textfeld mit Bidi-fähiger Caret-Navigation (`#2635`). Links/Rechts bewegen den Caret um genau ein angezeigtes Zeichen (visuelle Navigation, siehe `BidiTextModel`); Shift erweitert die Auswahl als lückenloses visuelles Intervall. An Richtungswechseln gehört der logische Einfügeoffset zu zwei Plätzen, dort liefert `caretView()` einen zweiten (geteilten) Caret. Eingaben ändern den logischen Text; Backspace/Entf löschen logisch (bzw. die ganze Auswahl). Das Widget ist eigenständig nutzbar, aber noch nicht in `tools.StudioWindowController` eingebaut.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FONT_SIZE` | `float` | `20.0` | Vorgabeschriftgröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioTextField()` | Erzeugt ein leeres Textfeld mit Vorschubmessung über die Engine-Schrift. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioTextField setAdvance(BidiTextModel.Advance advance)` | Ersetzt die Vorschubfunktion (Tests, Sonderschriften) und berechnet das Modell neu. | `advance`: Vorschub je Zeichen | `this` | – |
| `StudioTextField setText(String value)` | Setzt den Text; der Caret wandert ans Ende der Anzeige. | `value`: neuer Text (`null` wie leer) | `this` | – |
| `String getText()` | Liefert den logischen Text. | – | Text | – |
| `StudioTextField setFontSize(float size)` | Setzt die Schriftgröße. | `size`: Größe in Pixeln (`> 0`) | `this` | – |
| `StudioTextField setOnChanged(Consumer<String> onChanged)` | Registriert einen Beobachter für Textänderungen. | `onChanged`: Beobachter oder `null` | `this` | – |
| `BidiTextModel model()` | Liefert das Bidi-Modell des aktuellen Textes. | – | Modell | – |
| `int getCaretSlot()` | Liefert den visuellen Caret-Platz. | – | Platz `0..n` | – |
| `int getAnchorSlot()` | Liefert den visuellen Ankerplatz der Auswahl. | – | Platz `0..n` | – |
| `int getCaretOffset()` | Liefert den logischen Offset des Carets. | – | Offset `0..n` | – |
| `StudioTextField setCaretSlot(int slot, boolean extend)` | Setzt den Caret auf einen Platz. | `slot`: Platz `0..n`<br>`extend`: `true` behält den Anker (Auswahl erweitern) | `this` | – |
| `StudioTextField moveVisual(int delta, boolean extend)` | Bewegt den Caret visuell. | `delta`: `-1` = ein angezeigtes Zeichen nach links, `+1` nach rechts<br>`extend`: `true` erweitert die Auswahl | `this` | – |
| `StudioTextField.CaretView caretView()` | Liefert die Caret-Geometrie (aktiver und ggf. zweiter Caret). | – | Caret-Ansicht | – |
| `List<Rect2f> selectionRects(float height)` | Liefert die Auswahl als Rechteckliste relativ zum linken Textrand (höchstens ein, stets lückenloses Rechteck). | `height`: Höhe der Rechtecke | Rechtecke, leer ohne Auswahl | – |
| `boolean hasSelection()` | Liefert, ob eine Auswahl besteht. | – | `true` bei nicht leerer Auswahl | – |
| `String getSelectedText()` | Liefert den markierten Text in logischer Reihenfolge. | – | markierter Text, leer ohne Auswahl | – |
| `void insert(String inserted)` | Fügt Text am Caret ein (ersetzt eine bestehende Auswahl). | `inserted`: einzufügender Text | – | – |
| `void backspace()` | Löscht die Auswahl bzw. das logisch vorangehende Zeichen. | – | – | – |
| `void deleteForward()` | Löscht die Auswahl bzw. das logisch folgende Zeichen. | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `StudioTextField.CaretView`

```text
static final record StudioTextField.CaretView
```

Sichtbare Caret-Geometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `primaryX` | `float` | X des aktiven Carets relativ zum linken Textrand |
| `secondaryX` | `float` | X des zweiten Carets am Richtungswechsel, sonst `NaN` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaretView(float primaryX, float secondaryX)` | – | `primaryX`<br>`secondaryX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isSplit()` | Liefert, ob ein geteilter Caret gezeichnet wird. | – | `true` bei zwei Carets | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float primaryX()` | – | – | – | – |
| `float secondaryX()` | – | – | – | – |

## `StudioThemePipetteTool`

```text
final class StudioThemePipetteTool extends Screen
```

Pipette mit Kontrastprüfung für das Studio (`#1973`): scharfgestellt liegt sie unsichtbar über der Vorschau, der nächste Klick wählt das Pixel, und der Render-Schritt meldet dessen Kontrast zur gewählten Textfarbe nach WCAG für normalen Text (AA ab 4,5 : 1, AAA ab 7 : 1).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"theme_pipette"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioThemePipetteTool(ScreenManager screens)` | Erzeugt das Werkzeug. | `screens`: Screen-Stapel des Spiels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void arm(String hex, Consumer<StudioThemePipetteTool.Result> onResult)` | Stellt die Pipette scharf. | `hex`: Textfarbe `#rrggbb`<br>`onResult`: Empfänger der Messung | – | `IllegalArgumentException`: wenn die Farbe ungültig ist |
| `boolean pending()` | Ob ein Klick auf seine Messung wartet. | – | wartet | – |
| `void sample(byte[] rgba, int width, int height, int logicalWidth)` | Wertet den Klick auf dem fertigen Bild aus. | `rgba`: RGBA8, obere Zeile zuerst<br>`width`: Bildbreite<br>`height`: Bildhöhe<br>`logicalWidth`: Canvas-Breite | – | – |

## `StudioThemePipetteTool.Result`

```text
static final record StudioThemePipetteTool.Result
```

Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `background` | `String` | Farbe des Pixels als `#rrggbb` |
| `text` | `String` | Textfarbe |
| `ratio` | `double` | Kontrastverhältnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String background, String text, double ratio)` | – | `background`<br>`text`<br>`ratio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean aa()` | WCAG AA. | – | bestanden | – |
| `boolean aaa()` | WCAG AAA. | – | bestanden | – |
| `String message()` | Zeile für die Anzeige. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String background()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `double ratio()` | – | – | – | – |

## `StyledSubtitleRenderer`

```text
final class StyledSubtitleRenderer
```

Layout und Darstellung gestalteter ASS/SSA- und TTML-Untertitel (`#2046`). `layout(SubtitleTrack, long, int, int)` löst zu einem Zeitpunkt alle aktiven Ereignisse in ganzzahlige Pixelrechtecke auf: Skalierung von der Skriptauflösung auf die Zielauflösung (Schrift und Vertikales mit `H/PlayResY`, Horizontales mit `W/PlayResX`), Ausrichtung `\an1..9`, feste Positionen (`\pos`, `\move`), Ränder, Umbruch an Leerzeichen, Karaoke (`\k`, `\kf`, `\ko`), `\t`-Farbverläufe, Vier-Ecken-Verläufe (`\1vc`), Ein-/Ausblenden und Kollisionsvermeidung wie in libass: Ereignisse ohne feste Position weichen in derselben Ebene bereits platzierten Blöcken in Ausrichtungsrichtung aus (unten: nach oben, sonst nach unten), Ereignisse mit `\pos` bleiben exakt an ihrer Position und dürfen überlappen. Der Zeitpunkt ist rein funktional, es gibt keinen verborgenen Zustand. `rasterize(Frame)` zeichnet die Zellen deterministisch in einen `0xAARRGGBB`-Puffer (Schatten, Kontur, Füllung je Ereignis; Quelle-über-Ziel in Ganzzahlarithmetik) und ist die Grundlage der pixelgenauen Konformitätstests; `draw` zeichnet dasselbe Ergebnis mit Engine-Schrift. Nicht umgesetzt: Glyph-Konturen/Weichzeichnung (`\blur`), `\clip`, Rotationen, `BorderStyle=3` und das ausgleichende Umbruchverfahren von `WrapStyle=0` (es wird gierig umgebrochen).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledSubtitleRenderer()` | Erzeugt einen Renderer mit `MonospaceMetrics`. | – | – |
| `StyledSubtitleRenderer(StyledSubtitleRenderer.TextMetrics metrics)` | Erzeugt einen Renderer mit eigener Metrik. | `metrics`: Textmessung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StyledSubtitleRenderer.Frame layout(SubtitleTrack track, long timeMs, int width, int height)` | Löst alle zum Zeitpunkt aktiven Ereignisse in Pixelgeometrie auf. | `track`: Spur<br>`timeMs`: Zeitpunkt in Millisekunden<br>`width`: Zielbreite in Pixeln<br>`height`: Zielhöhe in Pixeln | Frame mit Zeilen in Zeichenreihenfolge | – |
| `int[] rasterize(StyledSubtitleRenderer.Frame frame)` | Zeichnet einen Frame deterministisch in einen Puffer: je Ereignis Schatten, Kontur, Füllung (Zellrechtecke der Textstücke; Kontur = Rechteck um `outlinePx` erweitert, Schatten = Kontur um `shadowPx` versetzt). Quelle-über-Ziel in Ganzzahlarithmetik, Ebenen und Dateireihenfolge wie in `Frame`. | `frame`: Frame | `width * height` Pixel als `0xAARRGGBB` (nicht vormultipliziert, Start transparent) | – |
| `void draw(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, StyledSubtitleRenderer.Frame frame)` | Zeichnet einen Frame mit der Engine-Schrift: Schatten, Kontur (acht Versätze) und Füllung je Textstück, Karaoke-Teilfüllung per Scissor. | `pipeline`: 2D-Pipeline<br>`fontManager`: Schriften (kopflos `null`)<br>`textureManager`: Texturen<br>`frame`: Frame aus `layout` | – | – |

## `StyledSubtitleRenderer.EngineTextMetrics`

```text
static final class StyledSubtitleRenderer.EngineTextMetrics implements StyledSubtitleRenderer.TextMetrics
```

Metrik der Engine-Schrift (Kopfloser Rückfall inklusive).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineTextMetrics()` | Erzeugt die Engine-Metrik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | – | `text`<br>`sizePx`<br>`bold`<br>`italic` | – | – |
| `float lineHeight(float sizePx)` | – | `sizePx` | – | – |

## `StyledSubtitleRenderer.Frame`

```text
static final record StyledSubtitleRenderer.Frame
```

Ergebnis eines Layoutlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Zielbreite in Pixeln |
| `height` | `int` | Zielhöhe in Pixeln |
| `lines` | `List<StyledSubtitleRenderer.LineItem>` | Zeilen in Zeichenreihenfolge (Ebene, dann Dateireihenfolge) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(int width, int height, List<StyledSubtitleRenderer.LineItem> lines)` | Kopiert die Liste defensiv. | `width`: Zielbreite<br>`height`: Zielhöhe<br>`lines`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<StyledSubtitleRenderer.LineItem> lines()` | – | – | – | – |

## `StyledSubtitleRenderer.LineItem`

```text
static final record StyledSubtitleRenderer.LineItem
```

Eine gesetzte Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cueIndex` | `int` | Index des Ereignisses in `SubtitleTrack#cues()` |
| `layer` | `int` | Ebene |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `runs` | `List<StyledSubtitleRenderer.RunItem>` | Textstücke von links nach rechts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineItem(int cueIndex, int layer, int x, int y, int width, int height, List<StyledSubtitleRenderer.RunItem> runs)` | Kopiert die Liste defensiv. | `cueIndex`: Ereignisindex<br>`layer`: Ebene<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`runs`: Textstücke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den zusammengesetzten Zeilentext. | – | Text der Stücke | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int cueIndex()` | – | – | – | – |
| `int layer()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<StyledSubtitleRenderer.RunItem> runs()` | – | – | – | – |

## `StyledSubtitleRenderer.MonospaceMetrics`

```text
static final class StyledSubtitleRenderer.MonospaceMetrics implements StyledSubtitleRenderer.TextMetrics
```

Deterministische Metrik: Breite `0,5 em` je Zeichen, Zeilenhöhe `1 em`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MonospaceMetrics()` | Erzeugt die Standardmetrik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | – | `text`<br>`sizePx`<br>`bold`<br>`italic` | – | – |
| `float lineHeight(float sizePx)` | – | `sizePx` | – | – |

## `StyledSubtitleRenderer.RunItem`

```text
static final record StyledSubtitleRenderer.RunItem
```

Ein Textstück mit Pixelgeometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `fill` | `int` | Füllfarbe (ARGB) |
| `secondary` | `int` | Farbe des noch nicht gefüllten Karaoke-Anteils |
| `outlineColor` | `int` | Konturfarbe |
| `shadowColor` | `int` | Schattenfarbe |
| `outlinePx` | `int` | Konturbreite in Pixeln |
| `shadowPx` | `int` | Schattenversatz in Pixeln |
| `filledWidth` | `int` | Breite des mit `fill` gefüllten Anteils von links (`0..width`) |
| `gradient` | `int[]` | Vier-Ecken-Verlauf der Füllung oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunItem(String text, int x, int y, int width, int height, int fill, int secondary, int outlineColor, int shadowColor, int outlinePx, int shadowPx, int filledWidth, int[] gradient)` | Kopiert den Verlauf defensiv. | `text`: Text<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`fill`: Füllfarbe<br>`secondary`: Sekundärfarbe<br>`outlineColor`: Konturfarbe<br>`shadowColor`: Schattenfarbe<br>`outlinePx`: Konturbreite<br>`shadowPx`: Schattenversatz<br>`filledWidth`: gefüllte Breite<br>`gradient`: Verlauf oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int fill()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int shadowColor()` | – | – | – | – |
| `int outlinePx()` | – | – | – | – |
| `int shadowPx()` | – | – | – | – |
| `int filledWidth()` | – | – | – | – |
| `int[] gradient()` | – | – | – | – |

## `StyledSubtitleRenderer.TextMetrics`

```text
static interface StyledSubtitleRenderer.TextMetrics
```

Textmessung; austauschbar, damit Tests und Engine dieselbe Geometrie ableiten können.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | Liefert die Breite eines Textes. | `text`: Text<br>`sizePx`: Schriftgröße in Pixeln<br>`bold`: fett<br>`italic`: kursiv | Breite in Pixeln | – |
| `float lineHeight(float sizePx)` | Liefert die Zeilenhöhe. | `sizePx`: Schriftgröße in Pixeln | Höhe in Pixeln | – |

## `SubtitleTrack`

```text
final record SubtitleTrack
```

Format-neutrales Datenmodell gestalteter Untertitel (`#2046`): Ergebnis von `AssSubtitleParser` (ASS/SSA) und `TtmlSubtitleParser` (TTML), Eingabe für `StyledSubtitleRenderer`. Alle Längen sind in den Koordinaten der Skriptauflösung (`playResX()` x `playResY()`); Farben sind `0xAARRGGBB` (Alpha `255` = deckend, also bereits in die übliche Richtung gewandelt; ASS speichert die Transparenz invertiert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playResX` | `int` | Breite der Skriptauflösung |
| `playResY` | `int` | Höhe der Skriptauflösung |
| `scaledBorderAndShadow` | `boolean` | `true`: Kontur und Schatten skalieren mit der Zielauflösung |
| `wrapStyle` | `int` | ASS-`WrapStyle` (`0..3`; `2` = kein automatischer Umbruch) |
| `styles` | `Map<String, SubtitleTrack.Style>` | benannte Stile |
| `cues` | `List<SubtitleTrack.Cue>` | Ereignisse in Dateireihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubtitleTrack(int playResX, int playResY, boolean scaledBorderAndShadow, int wrapStyle, Map<String, SubtitleTrack.Style> styles, List<SubtitleTrack.Cue> cues)` | Kopiert die Collections defensiv. | `playResX`: Breite der Skriptauflösung<br>`playResY`: Höhe der Skriptauflösung<br>`scaledBorderAndShadow`: Kontur-/Schatten-Skalierung<br>`wrapStyle`: Umbruchstil<br>`styles`: Stile<br>`cues`: Ereignisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int playResX()` | – | – | – | – |
| `int playResY()` | – | – | – | – |
| `boolean scaledBorderAndShadow()` | – | – | – | – |
| `int wrapStyle()` | – | – | – | – |
| `Map<String, SubtitleTrack.Style> styles()` | – | – | – | – |
| `List<SubtitleTrack.Cue> cues()` | – | – | – | – |

## `SubtitleTrack.Cue`

```text
static final record SubtitleTrack.Cue
```

Ein Untertitel-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `int` | Ebene (höhere Ebenen liegen oben) |
| `startMs` | `long` | Beginn in Millisekunden |
| `endMs` | `long` | Ende in Millisekunden (ausschließlich) |
| `styleName` | `String` | Stilname |
| `alignment` | `int` | Ziffernblock-Ausrichtung `1..9` |
| `marginL` | `int` | linker Rand in Skript-Pixeln |
| `marginR` | `int` | rechter Rand in Skript-Pixeln |
| `marginV` | `int` | vertikaler Rand in Skript-Pixeln |
| `posX` | `Float` | feste X-Position (`\pos`) oder `null` |
| `posY` | `Float` | feste Y-Position oder `null` |
| `move` | `SubtitleTrack.Move` | Bewegung oder `null` |
| `fadeInMs` | `long` | Einblenddauer |
| `fadeOutMs` | `long` | Ausblenddauer |
| `wrapWidth` | `float` | Umbruchbreite in Skript-Pixeln bei fester Position oder `0` (Ränder gelten) |
| `lines` | `List<List<SubtitleTrack.Span>>` | Zeilen (`\N`) mit ihren Spans |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(int layer, long startMs, long endMs, String styleName, int alignment, int marginL, int marginR, int marginV, Float posX, Float posY, SubtitleTrack.Move move, long fadeInMs, long fadeOutMs, float wrapWidth, List<List<SubtitleTrack.Span>> lines)` | Kopiert die Zeilenlisten defensiv. | `layer`: Ebene<br>`startMs`: Beginn<br>`endMs`: Ende<br>`styleName`: Stilname<br>`alignment`: Ausrichtung<br>`marginL`: linker Rand<br>`marginR`: rechter Rand<br>`marginV`: vertikaler Rand<br>`posX`: feste X-Position<br>`posY`: feste Y-Position<br>`move`: Bewegung<br>`fadeInMs`: Einblenddauer<br>`fadeOutMs`: Ausblenddauer<br>`wrapWidth`: Umbruchbreite<br>`lines`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isPositioned()` | Liefert, ob das Ereignis eine feste Position trägt (`\pos` oder `\move`) und deshalb keiner Kollisionsvermeidung unterliegt. | – | `true` bei fester Position | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int layer()` | – | – | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |
| `String styleName()` | – | – | – | – |
| `int alignment()` | – | – | – | – |
| `int marginL()` | – | – | – | – |
| `int marginR()` | – | – | – | – |
| `int marginV()` | – | – | – | – |
| `Float posX()` | – | – | – | – |
| `Float posY()` | – | – | – | – |
| `SubtitleTrack.Move move()` | – | – | – | – |
| `long fadeInMs()` | – | – | – | – |
| `long fadeOutMs()` | – | – | – | – |
| `float wrapWidth()` | – | – | – | – |
| `List<List<SubtitleTrack.Span>> lines()` | – | – | – | – |

## `SubtitleTrack.KaraokeKind`

```text
static final enum SubtitleTrack.KaraokeKind
```

Karaoke-Art einer Silbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Karaoke. |
| `K` | `\k`: Silbe springt zu Beginn auf die Füllfarbe. |
| `KF` | `\kf`/`\K`: Füllfarbe läuft während der Silbe von links nach rechts durch. |
| `KO` | `\ko`: wie `\k`, aber die Kontur erscheint erst zu Beginn der Silbe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubtitleTrack.KaraokeKind[] values()` | – | – | – | – |
| `static SubtitleTrack.KaraokeKind valueOf(String name)` | – | `name` | – | – |

## `SubtitleTrack.Move`

```text
static final record SubtitleTrack.Move
```

Bewegung (`\move`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x1` | `float` | Startpunkt X |
| `y1` | `float` | Startpunkt Y |
| `x2` | `float` | Endpunkt X |
| `y2` | `float` | Endpunkt Y |
| `startMs` | `long` | Bewegungsbeginn relativ zum Ereignisbeginn |
| `endMs` | `long` | Bewegungsende relativ zum Ereignisbeginn (`<= startMs`: ganze Dauer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Move(float x1, float y1, float x2, float y2, long startMs, long endMs)` | – | `x1`<br>`y1`<br>`x2`<br>`y2`<br>`startMs`<br>`endMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x1()` | – | – | – | – |
| `float y1()` | – | – | – | – |
| `float x2()` | – | – | – | – |
| `float y2()` | – | – | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |

## `SubtitleTrack.Span`

```text
static final record SubtitleTrack.Span
```

Zusammenhängender Text mit einheitlicher Gestaltung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text ohne Steuerzeichen (`\h` als `U+00A0`) |
| `fontSize` | `float` | Schriftgröße in Skript-Pixeln |
| `bold` | `boolean` | fett |
| `italic` | `boolean` | kursiv |
| `underline` | `boolean` | unterstrichen |
| `strikeOut` | `boolean` | durchgestrichen |
| `scaleX` | `float` | horizontale Skalierung in Prozent |
| `scaleY` | `float` | vertikale Skalierung in Prozent |
| `spacing` | `float` | Zeichenabstand in Skript-Pixeln |
| `primary` | `int` | Füllfarbe |
| `secondary` | `int` | Karaoke-Farbe vor der Hervorhebung |
| `outlineColor` | `int` | Konturfarbe |
| `backColor` | `int` | Schattenfarbe |
| `outline` | `float` | Konturbreite in Skript-Pixeln |
| `shadow` | `float` | Schattenversatz in Skript-Pixeln |
| `gradient` | `int[]` | Vier-Ecken-Verlauf `{oben links, oben rechts, unten links, unten rechts}` (`\1vc`) oder `null` |
| `karaoke` | `SubtitleTrack.KaraokeKind` | Karaoke-Art |
| `karaokeStart` | `long` | Silbenbeginn relativ zum Ereignisbeginn |
| `karaokeLength` | `long` | Silbendauer |
| `transforms` | `List<SubtitleTrack.Transform>` | Animationen in Reihenfolge ihres Auftretens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(String text, float fontSize, boolean bold, boolean italic, boolean underline, boolean strikeOut, float scaleX, float scaleY, float spacing, int primary, int secondary, int outlineColor, int backColor, float outline, float shadow, int[] gradient, SubtitleTrack.KaraokeKind karaoke, long karaokeStart, long karaokeLength, List<SubtitleTrack.Transform> transforms)` | Kopiert die Transformationsliste und den Verlauf defensiv. | `text`: Text<br>`fontSize`: Schriftgröße<br>`bold`: fett<br>`italic`: kursiv<br>`underline`: unterstrichen<br>`strikeOut`: durchgestrichen<br>`scaleX`: horizontale Skalierung<br>`scaleY`: vertikale Skalierung<br>`spacing`: Zeichenabstand<br>`primary`: Füllfarbe<br>`secondary`: Karaoke-Farbe<br>`outlineColor`: Konturfarbe<br>`backColor`: Schattenfarbe<br>`outline`: Konturbreite<br>`shadow`: Schattenversatz<br>`gradient`: Verlauf oder `null`<br>`karaoke`: Karaoke-Art<br>`karaokeStart`: Silbenbeginn<br>`karaokeLength`: Silbendauer<br>`transforms`: Animationen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SubtitleTrack.Span withText(String newText)` | Liefert eine Kopie mit anderem Text (für Zeilenumbruch). | `newText`: neuer Text | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean underline()` | – | – | – | – |
| `boolean strikeOut()` | – | – | – | – |
| `float scaleX()` | – | – | – | – |
| `float scaleY()` | – | – | – | – |
| `float spacing()` | – | – | – | – |
| `int primary()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int backColor()` | – | – | – | – |
| `float outline()` | – | – | – | – |
| `float shadow()` | – | – | – | – |
| `int[] gradient()` | – | – | – | – |
| `SubtitleTrack.KaraokeKind karaoke()` | – | – | – | – |
| `long karaokeStart()` | – | – | – | – |
| `long karaokeLength()` | – | – | – | – |
| `List<SubtitleTrack.Transform> transforms()` | – | – | – | – |

## `SubtitleTrack.Style`

```text
static final record SubtitleTrack.Style
```

Stil eines Ereignisses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Stilname |
| `fontName` | `String` | Schriftname |
| `fontSize` | `float` | Schriftgröße in Skript-Pixeln |
| `primary` | `int` | Füllfarbe |
| `secondary` | `int` | Karaoke-Farbe vor der Hervorhebung |
| `outlineColor` | `int` | Konturfarbe |
| `backColor` | `int` | Schattenfarbe |
| `bold` | `boolean` | fett |
| `italic` | `boolean` | kursiv |
| `underline` | `boolean` | unterstrichen |
| `strikeOut` | `boolean` | durchgestrichen |
| `scaleX` | `float` | horizontale Skalierung in Prozent |
| `scaleY` | `float` | vertikale Skalierung in Prozent |
| `spacing` | `float` | zusätzlicher Zeichenabstand in Skript-Pixeln |
| `outline` | `float` | Konturbreite in Skript-Pixeln |
| `shadow` | `float` | Schattenversatz in Skript-Pixeln |
| `alignment` | `int` | Ziffernblock-Ausrichtung `1..9` |
| `marginL` | `int` | linker Rand |
| `marginR` | `int` | rechter Rand |
| `marginV` | `int` | vertikaler Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Style(String name, String fontName, float fontSize, int primary, int secondary, int outlineColor, int backColor, boolean bold, boolean italic, boolean underline, boolean strikeOut, float scaleX, float scaleY, float spacing, float outline, float shadow, int alignment, int marginL, int marginR, int marginV)` | – | `name`<br>`fontName`<br>`fontSize`<br>`primary`<br>`secondary`<br>`outlineColor`<br>`backColor`<br>`bold`<br>`italic`<br>`underline`<br>`strikeOut`<br>`scaleX`<br>`scaleY`<br>`spacing`<br>`outline`<br>`shadow`<br>`alignment`<br>`marginL`<br>`marginR`<br>`marginV` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String fontName()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `int primary()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int backColor()` | – | – | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean underline()` | – | – | – | – |
| `boolean strikeOut()` | – | – | – | – |
| `float scaleX()` | – | – | – | – |
| `float scaleY()` | – | – | – | – |
| `float spacing()` | – | – | – | – |
| `float outline()` | – | – | – | – |
| `float shadow()` | – | – | – | – |
| `int alignment()` | – | – | – | – |
| `int marginL()` | – | – | – | – |
| `int marginR()` | – | – | – | – |
| `int marginV()` | – | – | – | – |

## `SubtitleTrack.Transform`

```text
static final record SubtitleTrack.Transform
```

Animierte Änderung (`\t`); `null`-Felder bleiben unberührt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startMs` | `long` | Beginn relativ zum Ereignisbeginn |
| `endMs` | `long` | Ende relativ zum Ereignisbeginn |
| `accel` | `float` | Beschleunigungsexponent (`1` = linear) |
| `primary` | `Integer` | Ziel-Füllfarbe |
| `outlineColor` | `Integer` | Ziel-Konturfarbe |
| `fontSize` | `Float` | Ziel-Schriftgröße |
| `outline` | `Float` | Ziel-Konturbreite |
| `shadow` | `Float` | Ziel-Schattenversatz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transform(long startMs, long endMs, float accel, Integer primary, Integer outlineColor, Float fontSize, Float outline, Float shadow)` | – | `startMs`<br>`endMs`<br>`accel`<br>`primary`<br>`outlineColor`<br>`fontSize`<br>`outline`<br>`shadow` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |
| `float accel()` | – | – | – | – |
| `Integer primary()` | – | – | – | – |
| `Integer outlineColor()` | – | – | – | – |
| `Float fontSize()` | – | – | – | – |
| `Float outline()` | – | – | – | – |
| `Float shadow()` | – | – | – | – |

## `SwitchScanningNavigator`

```text
final class SwitchScanningNavigator
```

Ein-Tasten-Bedienung (`#1881`): Gruppen (gemeinsamer Container) und darin Steuerelemente werden im Takt durchlaufen; ein Druck wählt. Dialoge erhalten ein Ziel „Weiter“, modale Screens ein Ziel „Zurück“, Regler „weniger/mehr“, offene Auswahlfelder „hoch/runter“. Die Auswahl wird zusätzlich oben links angeschrieben, weil Gruppen, „Weiter“ und „Zurück“ keinen eigenen Fokusrahmen haben. Freie Texteingabe ist nicht abgedeckt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SwitchScanningNavigator(ScreenManager screens, int glfwKey, double intervalSeconds)` | Erzeugt den Navigator und reserviert die Taste. | `screens`: Screen-Stack<br>`glfwKey`: die einzige Eingabetaste<br>`intervalSeconds`: Taktintervall | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Gibt die Taste wieder frei und entfernt Hervorhebung und Anzeige. | – | – | – |
| `void update(double dt, InputManager input)` | Treibt Takt und Taste; je Frame nach `ScreenManager#update` aufrufen. | `dt`: Sekunden<br>`input`: Eingabe | – | – |
| `String highlightedId()` | Beschriftung des hervorgehobenen Einzelziels. | – | ID oder leer während der Gruppenwahl | – |
| `List<String> highlightedGroup()` | Beschriftungen der hervorgehobenen Gruppe. | – | Beschriftungen | – |
| `String highlightedLabel()` | Beschriftung des hervorgehobenen Einzelziels. | – | Text oder leer | – |

## `TabPanel`

```text
class TabPanel extends UiNode
```

Multi-tabbed UI container with clickable tab strip headers and `Ctrl+Tab` wrapping.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabPanel()` | Creates an empty `TabPanel`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TabPanel addTab(String title, UiNode content)` | Appends a new named tab containing `content` as its panel body. | `title`: tab header title<br>`content`: tab body container/node | `this` | – |
| `TabPanel selectTab(int index)` | Selects the tab at `index`, clamping out-of-range values modulo tab count if non-empty. | `index`: target tab index | `this` | – |
| `TabPanel cycleTab(boolean reverse)` | Cycles to the next or previous tab, wrapping cleanly around ends. | `reverse`: `true` to move backward, `false` to move forward | `this` | – |
| `int getActiveTabIndex()` | Returns the zero-based active tab index. | – | active tab index | – |
| `int getTabCount()` | Returns the number of registered tabs. | – | tab count | – |
| `String getActiveTabTitle()` | Returns the title of the currently active tab, or `""` if empty. | – | active tab title | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `TabWellNode`

```text
final class TabWellNode extends DockNode
```

Blatt des Docking-Baums (`#1222`): ein Tab-Container mit geordneten Panel-IDs und aktivem Reiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_WIDTH` | `int` | `64` | Mindestbreite eines Tab-Containers in Pixeln. |
| `MIN_HEIGHT` | `int` | `48` | Mindesthöhe eines Tab-Containers in Pixeln (Reiterleiste + Inhalt). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabWellNode(String id, List<String> tabs, int activeIndex)` | Erzeugt einen Tab-Container. | `id`: Knoten-ID<br>`tabs`: Panel-IDs in Reiterreihenfolge<br>`activeIndex`: aktiver Reiter (wird geklemmt) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> tabs()` | Liefert die Panel-IDs (unveränderliche Kopie). | – | Reiter | – |
| `int activeIndex()` | Liefert den aktiven Reiterindex. | – | Index | – |
| `String activeTab()` | Liefert die aktive Panel-ID. | – | Panel-ID oder `null` bei leerem Container | – |
| `void activate(int index)` | Aktiviert einen Reiter. | `index`: Reiterindex | – | – |
| `void addTab(String panelId)` | Fügt ein Panel als aktiven Reiter hinzu. | `panelId`: Panel-ID | – | – |
| `boolean removeTab(String panelId)` | Entfernt ein Panel. | `panelId`: Panel-ID | `true`, falls vorhanden | – |
| `void moveTab(String panelId, int index)` | Verschiebt einen Reiter an eine neue Position; der aktive Reiter bleibt aktiv. | `panelId`: Panel-ID<br>`index`: Zielposition (wird geklemmt) | – | – |
| `int minWidth(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int minHeight(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int depth()` | – | – | – | – |

## `TelemetryCornerHud`

```text
final class TelemetryCornerHud extends Screen
```

Kleines Telemetrie-HUD in einer Bildschirmecke (`#1965`): Bildrate, Frametime mit Verlaufslinie, belegter Texturspeicher und Renderer. Gezeichnet wird mit Ausschnitt-Löschen und eigener 3×5-Schrift, ohne Speicher anzufordern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"telemetry_hud"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TelemetryCornerHud(LongSupplier textureBytes, float canvasWidth, float canvasHeight)` | Erzeugt das HUD. | `textureBytes`: belegter Texturspeicher in Byte<br>`canvasWidth`: logische Breite<br>`canvasHeight`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCorner(TelemetryCornerHud.Corner value)` | Legt die Ecke fest. | `value`: Ecke | – | – |
| `void record(double seconds)` | Nimmt die Dauer eines Frames auf. | `seconds`: Dauer | – | – |
| `void draw(RenderPipeline2D pipeline)` | Zeichnet das HUD in den aktuellen Framebuffer der Pipeline. | `pipeline`: Pipeline | – | – |

## `TelemetryCornerHud.Corner`

```text
static final enum TelemetryCornerHud.Corner
```

Ecke.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP_LEFT` | Oben links. |
| `TOP_RIGHT` | Oben rechts. |
| `BOTTOM_LEFT` | Unten links. |
| `BOTTOM_RIGHT` | Unten rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TelemetryCornerHud.Corner[] values()` | – | – | – | – |
| `static TelemetryCornerHud.Corner valueOf(String name)` | – | `name` | – | – |

## `TextButton`

```text
class TextButton extends UiNode
```

Interactive Dark-Slate button widget displaying rich text and reacting to mouse clicks as well as keyboard `Enter`/`Space` activation when focused.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FONT_SIZE` | `float` | `22.0` | Default label font size in logical pixels. |
| `DEFAULT_CORNER_RADIUS` | `float` | `6.0` | Default corner radius in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextButton(String label, Runnable onClick)` | Creates a `TextButton` with the given label and click handler. | `label`: button label text<br>`onClick`: click callback (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextButton setText(String text)` | Updates the button label text. | `text`: new label text (null treated as empty string) | `this` | – |
| `String getText()` | Returns button label text. | – | button label text | – |
| `TextButton setOnClick(Runnable onClick)` | Updates the click callback invoked on mouse click or focused Enter/Space key press. | `onClick`: callback (nullable) | `this` | – |
| `Runnable getOnClick()` | Returns configured click callback. | – | configured click callback | – |
| `TextButton setSelected(boolean selected)` | Sets the active/selected toggle state (styled with `ThemePalette#ACTIVE_SELECTED`). | `selected`: `true` when selected | `this` | – |
| `boolean isSelected()` | Returns `true` if selected. | – | `true` if selected | – |
| `TextButton setFontSize(float fontSize)` | Sets the label font size in logical pixels. | `fontSize`: font size (`> 0`) | `this` | – |
| `float getFontSize()` | Returns label font size. | – | label font size | – |
| `TextButton setReduceMotion(boolean reduceMotion)` | Enables or disables reduced motion for button hover scaling (`#0396`). | `reduceMotion`: `true` to keep hover scale pinned at `1.0` | `this` | – |
| `boolean isReduceMotion()` | Returns whether reduced-motion hover snap is enabled. | – | `true` if reduced motion is active | – |
| `float getHoverScale()` | Returns current animated hover scale factor in `[1.0, 1.04]` (`#0396`). | – | hover scale multiplier | – |
| `void updateHoverAnimation(double dt)` | Advances hover scale interpolation over `dt` seconds. | `dt`: delta seconds | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `String getCurrentSurfaceColorHex()` | Returns the resolved Dark-Slate `ThemePalette` surface hex color for the current state: `ThemePalette#DISABLED`, `ThemePalette#ACTIVE_SELECTED`, `ThemePalette#ACCENT_HOVER`, or `ThemePalette#ELEVATED`. | – | active surface hex color | – |
| `String getCurrentBorderColorHex()` | Returns the resolved `ThemePalette` border hex color for the current interaction state. | – | active border hex color | – |
| `String getCurrentTextColorHex()` | Returns the resolved `ThemePalette` label text hex color for the current state. | – | active text hex color | – |
| `void click()` | Triggers the configured `onClick` action if the button is enabled. | – | – | – |
| `Rect2f getContentBounds()` | Im Lesbarkeitsprofil darf das größere Label den senkrechten Innenrand mitnutzen (`#1835`). | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `TextInput`

```text
class TextInput extends UiNode
```

Interactive single-line text input box supporting character whitelisting, maximum length clamping, Backspace deletion, placeholder text, and Enter submission.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `340.0` | Default preferred width in logical pixels. |
| `DEFAULT_HEIGHT` | `float` | `44.0` | Default preferred height in logical pixels. |
| `DEFAULT_FONT_SIZE` | `float` | `20.0` | Default input font size in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextInput(String initialText, Consumer<String> onSubmit)` | Creates a `TextInput` field. | `initialText`: initial text value (nullable)<br>`onSubmit`: callback invoked on Enter key press (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextInput setText(String text)` | Sets the current input text, applying any active character filter and length cap. | `text`: new text value (null treated as empty) | `this` | – |
| `int getCursorIndex()` | Returns current zero-based caret offset inside `getText()`. | – | cursor character index | – |
| `TextInput setCursorIndex(int cursorIndex)` | Moves the caret to `cursorIndex`, clamped to `[0, getText().length()]`. | `cursorIndex`: desired cursor position | `this` | – |
| `String getText()` | Returns current input text. | – | current input text | – |
| `TextInput setPlaceholder(String placeholder)` | Sets placeholder text shown in muted color when the input is empty. | `placeholder`: placeholder string (null treated as empty) | `this` | – |
| `String getPlaceholder()` | Returns placeholder text. | – | placeholder text | – |
| `TextInput setAllowChars(String allowChars)` | Restricts typed characters to those contained in `allowChars` (null/empty allows all). | `allowChars`: whitelist string (nullable) | `this` | – |
| `String getAllowChars()` | Returns allowed-character whitelist, or `null`. | – | allowed-character whitelist, or `null` | – |
| `TextInput setMaxLength(int maxLength)` | Sets the maximum number of characters (`<= 0` means unlimited). | `maxLength`: max character count | `this` | – |
| `int getMaxLength()` | Returns maximum allowed length (`0` when unlimited). | – | maximum allowed length (`0` when unlimited) | – |
| `TextInput setOnSubmit(Consumer<String> onSubmit)` | Sets the Enter-submit callback. | `onSubmit`: submit callback (nullable) | `this` | – |
| `TextInput setOnChanged(Consumer<String> onChanged)` | Sets an optional live-change callback invoked whenever characters are inserted or deleted. | `onChanged`: change listener (nullable) | `this` | – |
| `TextInput setFontSize(float fontSize)` | Sets the text font size in logical pixels. | `fontSize`: font size (`> 0`) | `this` | – |
| `float getFontSize()` | Returns font size in logical pixels. | – | font size in logical pixels | – |
| `TextInput setMultiline(boolean multiline)` | Enables or disables preservation of newline and tab characters for multiline editors. | `multiline`: `true` to allow newlines and tabs | `this` | – |
| `boolean isMultiline()` | Returns whether multiline characters (`\n`, `\r`, `\t`) are preserved. | – | `true` if multiline mode is enabled | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `TextWidget`

```text
class TextWidget extends UiNode
```

Rich-text UI widget powered by `TextTagParser` and `StyledTextLayout`, supporting word wrapping, drop shadows, progressive `StyledTextLayout.TypewriterController` reveal, and automatic headless `FontManager` fallback.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FONT_SIZE` | `float` | `24.0` | Default text size in logical pixels. |
| `DEFAULT_LINE_SPACING` | `float` | `1.15` | Default line height multiplier. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextWidget(String text)` | Creates a `TextWidget` displaying the given raw or rich-tagged text. | `text`: text content (may contain `{b}`, `{color=...}`, etc.) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextWidget setText(String text)` | Replaces the text content and rebuilds the rich-text parse tree and typewriter state. | `text`: new text (null treated as empty string) | `this` | – |
| `String getText()` | Returns the displayed text with `{action:name}` tags already resolved to their current prompt glyphs (identical to `getSourceText()` without a resolver). | – | displayed text | – |
| `String getSourceText()` | Returns the text as set, including unresolved `{action:name}` tags. | – | source text | – |
| `TextWidget setActionGlyphResolver(ActionGlyphResolver resolver)` | Binds the resolver that expands `{action:name}` tags (`#2442`); the text is rebuilt in the next `update(double)` whenever `ActionGlyphResolver#revision()` changes. | `resolver`: resolver or `null` to leave tags unresolved | `this` | – |
| `ActionGlyphResolver getActionGlyphResolver()` | Returns the bound prompt glyph resolver. | – | resolver or `null` | – |
| `TextWidget setFontSize(float fontSize)` | Sets base font size in logical pixels. | `fontSize`: font size (`> 0`) | `this` | – |
| `float getFontSize()` | Returns base font size in logical pixels. | – | base font size in logical pixels | – |
| `TextWidget setLineSpacing(float lineSpacing)` | Sets line spacing multiplier. | `lineSpacing`: line spacing multiplier (`> 0`) | `this` | – |
| `float getLineSpacing()` | Returns line spacing multiplier. | – | line spacing multiplier | – |
| `TextWidget setColorHex(String colorHex)` | Sets default foreground text color hex string. | `colorHex`: hex color (defaults to `ThemePalette#TEXT_PRIMARY` if null/blank) | `this` | – |
| `String getColorHex()` | Returns foreground hex color. | – | foreground hex color | – |
| `TextWidget setDropShadow(boolean dropShadow)` | Enables or disables a subtle drop shadow behind rendered glyphs. | `dropShadow`: `true` to enable drop shadow | `this` | – |
| `boolean isDropShadow()` | Returns `true` if drop shadow is enabled. | – | `true` if drop shadow is enabled | – |
| `TextWidget setTypewriterCps(float cps)` | Configures progressive typewriter reveal speed in characters per second (`<= 0` disables). | `cps`: reveal speed in characters per second | `this` | – |
| `float getTypewriterCps()` | Returns configured typewriter CPS (`0` when disabled). | – | configured typewriter CPS (`0` when disabled) | – |
| `TextWidget setFontManager(FontManager fontManager)` | Sets an explicit `FontManager` for layout and rendering (optional). | `fontManager`: font manager (nullable) | `this` | – |
| `StyledTextLayout.TypewriterController getTypewriter()` | Returns active `StyledTextLayout.TypewriterController`, or `null` if disabled. | – | active `StyledTextLayout.TypewriterController`, or `null` if disabled | – |
| `StyledTextLayout getLayout()` | Returns the computed `StyledTextLayout`, building it lazily with headless fallback if needed. | – | computed `StyledTextLayout` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `ThemeContrastChecker`

```text
final class ThemeContrastChecker
```

WCAG-2.2-Kontrastprüfung der `theme`-Blöcke (`#1905`). Token mit `text`, `foreground`, `fg` oder `title` im Namen gelten als Vordergrund, solche mit `bg`, `background`, `surface` oder `panel` als Hintergrund; geprüft wird je Theme jedes Paar mit deckenden `#rrggbb`-Werten, Vererbung und `var()` aufgelöst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MINIMUM_RATIO` | `double` | `4.5` | Mindestkontrast für Fließtext. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ThemeContrastChecker.Violation> check(Map<String, String> config)` | Prüft alle Themes der Konfiguration. | `config`: zusammengeführte Projekt-Konfiguration | Verstöße | – |
| `static double ratio(String first, String second)` | WCAG-Kontrastverhältnis zweier Farben. | `first`: `#rrggbb`<br>`second`: `#rrggbb` | Verhältnis `[1, 21]` | – |

## `ThemeContrastChecker.Violation`

```text
static final record ThemeContrastChecker.Violation
```

Unterschrittenes Paar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `theme` | `String` | Theme |
| `foreground` | `String` | Vordergrund-Token |
| `background` | `String` | Hintergrund-Token |
| `ratio` | `double` | Kontrastverhältnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String theme, String foreground, String background, double ratio)` | – | `theme`<br>`foreground`<br>`background`<br>`ratio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String message()` | Meldungstext mit ungerundet abgeschnittenem Wert. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String theme()` | – | – | – | – |
| `String foreground()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `double ratio()` | – | – | – | – |

## `ThemePalette`

```text
final class ThemePalette
```

Canonical KAGAYAKI Dark Immersive UI color palette (Blueprint Section 6.2).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CANVAS_BG` | `String` | `"#0d0e15"` | Canvas / deepest background (`#0d0e15`). |
| `PANEL_SURFACE` | `String` | `"#161822"` | Panel / card surface (`#161822`). |
| `PANEL_GLASS` | `String` | `"#161822d9"` | Semi-transparent frosted glass modal backdrop (`#161822d9`). |
| `ELEVATED` | `String` | `"#1f2232"` | Elevated interactive surface such as buttons &amp; dialogue box (`#1f2232`). |
| `BORDER` | `String` | `"#2e334a"` | 1px structural border lines (`#2e334a`). |
| `ACCENT_IDLE` | `String` | `"#388bfd"` | Primary accent in idle state (`#388bfd`). |
| `ACCENT_HOVER` | `String` | `"#58a6ff"` | Hover and keyboard focus accent (`#58a6ff`). |
| `ACTIVE_SELECTED` | `String` | `"#f0883e"` | Active / selected highlight (`#f0883e`). |
| `DISABLED` | `String` | `"#8b949e7f"` | Disabled text / control tint (`#8b949e7f`). |
| `TEXT_PRIMARY` | `String` | `"#f0f6fc"` | Primary readable body text (`#f0f6fc`). |
| `TEXT_MUTED` | `String` | `"#8b949e"` | Secondary muted label text (`#8b949e`). |
| `SUCCESS` | `String` | `"#3fb950"` | Success status accent (`#3fb950`). |
| `WARNING` | `String` | `"#d29922"` | Warning / caution accent (`#d29922`). |
| `ERROR` | `String` | `"#f85149"` | Error / destructive action accent (`#f85149`). |
| `WCAG_AA_NORMAL_CONTRAST` | `double` | `4.5` | WCAG 2.1 Level AA minimum contrast ratio for normal body text (`4.5:1`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] straightRgba(String hex)` | Parses a hex string into straight RGBA floats `[r, g, b, a]`. | `hex`: `#RRGGBB` or `#RRGGBBAA` | 4-float straight RGBA array | – |
| `static float[] premultipliedRgba(String hex, float alphaMultiplier)` | Parses a hex string and converts to premultiplied RGBA scaled by `alphaMultiplier`. | `hex`: `#RRGGBB` or `#RRGGBBAA`<br>`alphaMultiplier`: additional opacity multiplier | 4-float premultiplied RGBA array | – |
| `static double relativeLuminance(String hex)` | Computes WCAG 2.1 relative luminance in `[0.0, 1.0]` for an sRGB hex color. | `hex`: color hex string (`#RRGGBB` or `#RRGGBBAA`) | relative luminance | – |
| `static double contrastRatio(String foregroundHex, String backgroundHex)` | Computes WCAG 2.1 contrast ratio between foreground and background colors (`1.0`..`21.0`). | `foregroundHex`: foreground color hex<br>`backgroundHex`: background color hex | contrast ratio (`>= 1.0`) | – |
| `static boolean meetsWcagAA(String foregroundHex, String backgroundHex)` | Returns whether the contrast ratio between `foregroundHex` and `backgroundHex` meets WCAG 2.1 Level AA (`>= 4.5:1`). | `foregroundHex`: foreground color hex<br>`backgroundHex`: background color hex | `true` if compliant with WCAG AA normal text contrast | – |
| `static String resolveProjectAccentHex(ProjectDescriptor descriptor)` | Resolves project accent hex from `descriptor`, falling back to `ACCENT_HOVER` (`#58a6ff`) when unset or invalid (`#0409`). | `descriptor`: project descriptor (nullable) | resolved `#RRGGBB` or `#RRGGBBAA` accent hex string | – |

## `ThemePalette.ThemeVariant`

```text
static final enum ThemePalette.ThemeVariant
```

Curated Studio &amp; UI color theme variants (`#0129`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DARK_SLATE` | Default KAGAYAKI Dark Slate palette. |
| `MIDNIGHT_HIGH_CONTRAST` | High-contrast dark palette for accessibility and bright studio rooms. |
| `DAYLIGHT` | Soft daylight palette for brightly lit workspaces. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThemePalette.ThemeVariant[] values()` | – | – | – | – |
| `static ThemePalette.ThemeVariant valueOf(String name)` | – | `name` | – | – |
| `String displayName()` | Returns the human-readable theme display name. | – | human-readable theme display name | – |
| `String canvasBg()` | Returns the canvas background hex color. | – | canvas background hex | – |
| `String panelSurface()` | Returns the panel surface hex color. | – | panel surface hex | – |
| `String panelGlass()` | Returns the semi-transparent glass modal hex color. | – | semi-transparent glass modal hex | – |
| `String elevated()` | Returns the elevated surface hex color. | – | elevated control/button background hex | – |
| `String border()` | Returns the structural border hex color. | – | border color hex | – |
| `String accentIdle()` | Returns the idle accent hex color. | – | idle accent color hex | – |
| `String accentHover()` | Returns the hover/focus accent hex color. | – | hover/focus accent color hex | – |
| `String activeSelected()` | Returns the selected highlight hex color. | – | selected highlight color hex | – |
| `String textPrimary()` | Returns the primary text hex color. | – | primary text color hex | – |
| `String textMuted()` | Returns the secondary muted text hex color. | – | muted text color hex | – |
| `String success()` | Returns the success indicator hex color. | – | success color hex | – |
| `String warning()` | Returns the warning indicator hex color. | – | warning color hex | – |
| `String error()` | Returns the error indicator hex color. | – | error color hex | – |
| `static ThemePalette.ThemeVariant fromNameOrDefault(String raw)` | Resolves a variant by enum name or display name, defaulting to `DARK_SLATE`. | `raw`: candidate variant string (nullable) | matching `ThemeVariant` | – |

## `ThemeTokenEditor`

```text
final class ThemeTokenEditor
```

Token-Editor für Studio-Themes (`#1289`): Farben, Abstände, Rundungen und Schriftgewichte mit sofortigem Refresh über `UiThemeTokenSheet`, Speichern als JSON mit automatischer Kontrastprüfung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThemeTokenEditor(String name, UiThemeTokenSheet sheet)` | Erzeugt einen Editor mit den Dark-Slate-Vorgaben. | `name`: Theme-Name (Buchstaben, Ziffern, `-`, `_`)<br>`sheet`: Token-Blatt der Oberfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> defaults()` | Liefert alle editierbaren Tokens mit Vorgabewerten. | – | Token zu Wert | – |
| `Map<String, String> tokens()` | Liefert den aktuellen Token-Stand. | – | unveränderliche Kopie | – |
| `boolean set(String token, String value)` | Ändert ein Token und aktualisiert die Oberfläche sofort. | `token`: bekanntes Token<br>`value`: Farbe `#rrggbb[aa]` bzw. Zahl | `false`, falls Token unbekannt oder Wert ungültig | – |
| `List<ThemeTokenEditor.Contrast> contrasts()` | Prüft die Kontrastpaare des Themes. | – | Ergebnis je Paar (WCAG AA, 4,5:1) | – |
| `static Path defaultDirectory()` | Liefert das Standardverzeichnis `~/.kagayaki/themes`. | – | Verzeichnis | – |
| `List<ThemeTokenEditor.Contrast> save(Path directory)` | Speichert das Theme und prüft dabei die Kontraste. | `directory`: Zielverzeichnis, üblicherweise `defaultDirectory()` | nicht erfüllte Kontrastpaare | `IOException`: bei Schreibfehlern |
| `void load(Path directory)` | Lädt gespeicherte Token-Werte; unbekannte oder ungültige Einträge werden übergangen. | `directory`: Quellverzeichnis | – | `IOException`: bei Lesefehlern |
| `UiNode createPanel()` | Baut das Bedienfeld: je Token ein Eingabefeld, Änderungen wirken sofort. | – | Wurzelknoten | – |

## `ThemeTokenEditor.Contrast`

```text
static final record ThemeTokenEditor.Contrast
```

Kontrastprüfung eines Farbpaars.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `foreground` | `String` | Token des Vordergrunds |
| `background` | `String` | Token des Hintergrunds |
| `ratio` | `double` | WCAG-Verhältnis |
| `required` | `double` | Mindestverhältnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contrast(String foreground, String background, double ratio, double required)` | – | `foreground`<br>`background`<br>`ratio`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passes()` | Prüft die Mindestanforderung. | – | `true`, falls erfüllt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String foreground()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `double ratio()` | – | – | – | – |
| `double required()` | – | – | – | – |

## `TimelineCues`

```text
final class TimelineCues
```

Benannte Marker auf der Zeitachse, die beim Abspielen Ereignisse auslösen (`#1271`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineCues()` | Zeitachse ohne Marker. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(TimelineCues.Cue cue)` | Fügt einen Marker hinzu. | `cue`: Marker | – | – |
| `List<TimelineCues.Cue> cues()` | Alle Marker nach Zeit. | – | unveränderliche Sicht | – |
| `void fire(double from, double to, Consumer<? super TimelineCues.Cue> sink)` | Löst alle Marker im Intervall `(from, to]` aus; lückenlos aneinandergereihte Intervalle feuern jeden Marker genau einmal. | `from`: Start (exklusiv; `-1` zu Beginn der Wiedergabe)<br>`to`: Ende (inklusiv)<br>`sink`: Empfänger, z. B. `bus::publish` | – | – |

## `TimelineCues.Action`

```text
static final enum TimelineCues.Action
```

Was ein Marker auslöst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAY_SFX` | `play sfx`. |
| `SCREEN` | `screen`. |
| `EVENT` | Benutzerdefiniertes Signal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineCues.Action[] values()` | – | – | – | – |
| `static TimelineCues.Action valueOf(String name)` | – | `name` | – | – |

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
