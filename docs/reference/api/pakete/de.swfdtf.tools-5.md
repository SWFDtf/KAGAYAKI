# `de.swfdtf.tools`: LocCiNotifier bis PlatformSmokeRunner.Step

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `LocCiNotifier`

```text
final class LocCiNotifier
```

Meldet nach einem CI-Lauf neue unübersetzte Wörter je Sprache an einen Discord-kompatiblen Webhook (`#2768`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WEBHOOK_VARIABLE` | `String` | `"LOC_WEBHOOK_URL"` | Umgebungsvariable mit der Webhook-Adresse; sie steht nie in Projektdateien oder Meldungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocCiNotifier.Delta> deltas(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, List<String> languages)` | Vergleicht zwei Stände. | `before`: alter Stand<br>`after`: neuer Stand<br>`languages`: Sprachen | je Sprache die neuen unübersetzten Wörter | – |
| `static String toJson(List<LocCiNotifier.Delta> deltas)` | Webhook-Nachricht mit einem Embed und je Sprache einem Feld. | `deltas`: Stände | JSON | – |
| `static boolean send(URI webhook, List<LocCiNotifier.Delta> deltas)` | Sendet die Meldung, wenn es neue unübersetzte Wörter gibt. | `webhook`: Adresse<br>`deltas`: Stände | `true`, wenn gesendet wurde | `IOException`: bei Netzfehlern oder Ablehnung; die Meldung nennt die Adresse nicht |
| `static void main(String[] args)` | `<projekt> <alte-revision> <sprache>...`; die Adresse kommt aus `{@value #WEBHOOK_VARIABLE}`. | `args`: Argumente | – | `IOException`: bei Fehlern |

## `LocCiNotifier.Delta`

```text
static final record LocCiNotifier.Delta
```

Stand einer Sprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprache |
| `newWords` | `int` | Quellwörter neuer oder geänderter Zeilen ohne Übersetzung |
| `coverage` | `double` | übersetzter Anteil aller Quellwörter im neuen Stand, 0 bis 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(String language, int newWords, double coverage)` | – | `language`<br>`newWords`<br>`coverage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `int newWords()` | – | – | – | – |
| `double coverage()` | – | – | – | – |

## `LocDeltaPackager`

```text
final class LocDeltaPackager
```

Delta-Paket für Übersetzungsagenturen (`#2731`): nur die seit einem Stand neuen oder geänderten Zeilen, mit Fuzzy-Vorschlägen aus dem alten Stand und den zugehörigen Aufnahmen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocDeltaPackager.Entry> delta(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, String language)` | Zeilen, die es im alten Stand nicht gab (neu oder geändert). | `before`: alter Stand<br>`after`: neuer Stand<br>`language`: Name des `translate`-Blocks für die Vorschläge | Zeilen in Skriptreihenfolge | – |
| `static String toJson(List<LocDeltaPackager.Entry> entries)` | Paket als JSON. | `entries`: Zeilen | JSON | – |
| `static VJavaAst.ProjectAst scanRevision(Path projectDir, String revision, Path target)` | Liest den Projektstand eines Git-Tags oder Commits. | `projectDir`: Projektordner in einem Git-Arbeitsbaum<br>`revision`: Tag oder Commit<br>`target`: leerer Ordner, in den die Skripte geschrieben werden | Projekt-AST des Stands | `IOException`: wenn git scheitert |
| `static void main(String[] args)` | `<projekt> <tag> <sprache> <ausgabe.json>`. | `args`: Argumente | – | `IOException`: bei Lese-, Schreib- oder git-Fehlern |

## `LocDeltaPackager.Entry`

```text
static final record LocDeltaPackager.Entry
```

Eine zu übersetzende Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Zeilen-ID wie im Sprecher-Drehbuch |
| `speaker` | `String` | Sprecher |
| `source` | `String` | Quelltext |
| `suggestions` | `List<TranslationFuzzyIndex.Suggestion>` | ähnliche alte Quellzeilen samt Übersetzung, beste zuerst |
| `audio` | `List<String>` | Aufnahmen der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String speaker, String source, List<TranslationFuzzyIndex.Suggestion> suggestions, List<String> audio)` | – | `id`<br>`speaker`<br>`source`<br>`suggestions`<br>`audio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `List<TranslationFuzzyIndex.Suggestion> suggestions()` | – | – | – | – |
| `List<String> audio()` | – | – | – | – |

## `LocReviewWorkspace`

```text
final class LocReviewWorkspace extends Screen
```

Übersetzungs-Ansicht im Studio (`#2747`), im Studio-Modus mit Shift+F4: Zeilenliste, Quelle und Ziel nebeneinander, Vorschau der Dialogbox, Vorschläge und Glossar (`#2699`), Steuerzeichen (`#2749`), ICU-Proben (`#2751`), Lesezeit (`#2776`) und Satzbild (`#2718`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"loc_review"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocReviewWorkspace(ScriptSession session, ScreenManager screens)` | Erzeugt die Ansicht; das Projekt wird beim ersten Öffnen gelesen. | `session`: laufende Sitzung<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void open(String targetLanguage)` | Öffnet eine Zielsprache und springt zur ersten offenen Zeile. | `targetLanguage`: Name des `translate`-Blocks | – | – |
| `void select(int index)` | Wählt eine Zeile; die Liste rückt sie in die Mitte. | `index`: Zeile, wird begrenzt | – | – |
| `void apply(int index)` | Übernimmt einen Vorschlag als Entwurf. | `index`: Nummer des Vorschlags | – | – |

## `LocSnapshotSuite`

```text
final class LocSnapshotSuite
```

Text-Schnappschüsse der Übersetzungen (`#2710`): Umbruch bei fester Breite und ICU-Ausgaben für Beispielwerte. Ändert sich eine Regel, zeigt `diff` die betroffenen Zeilen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> snapshot(VJavaAst.ProjectAst project, int columns)` | Hält Umbruch und ICU-Ausgaben eines Projekts fest. | `project`: Projekt<br>`columns`: Zeilenbreite in Zeichen | eine Zeile je Übersetzung und Beispielwert | – |
| `static List<String> diff(List<String> expected, List<String> actual)` | Vergleicht zwei Schnappschüsse. | `expected`: gespeicherter Schnappschuss<br>`actual`: aktueller Schnappschuss | `-` entfallene und `+` neue Zeilen, leer bei Gleichstand | – |

## `LoreCrossReferenceIndex`

```text
final class LoreCrossReferenceIndex
```

Bidirektionale Querverweise zwischen Lore-Dokumenten (Story-Bible, Charakter-Steckbriefe, `@codex`-Einträge) und Skript-Quellen (`#1340`). Erwähnungen sind ganze Wörter; eine Umbenennung im Skript liefert sofort die Lore-Stellen, die noch den alten Namen tragen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoreCrossReferenceIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void putLoreDocument(String docId, String markdown)` | Legt ein Lore-Dokument an oder ersetzt es. | `docId`: Dokument-Kennung<br>`markdown`: Inhalt | – | – |
| `void putScript(String scriptId, String source)` | Legt ein Skript an oder ersetzt es. | `scriptId`: Skript-Kennung<br>`source`: Quelltext | – | – |
| `List<String> referencingDocuments(String name)` | Liefert die Dokument-Kennungen (Lore und Skripte), in denen `name` als ganzes Wort vorkommt. | `name`: Name, z. B. einer Fraktion | Kennungen in Einfügereihenfolge, Lore vor Skripten | – |
| `List<LoreCrossReferenceIndex.StaleReference> renameInScripts(String oldName, String newName)` | Benennt einen Namen in allen Skripten um und liefert die Lore-Verweise, die nun veraltet sind. | `oldName`: bisheriger Name<br>`newName`: neuer Name | veraltete Lore-Stellen, zeilenweise in Dokumentreihenfolge | – |

## `LoreCrossReferenceIndex.StaleReference`

```text
static final record LoreCrossReferenceIndex.StaleReference
```

Ein veralteter Lore-Verweis nach einer Umbenennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `docId` | `String` | Dokument-Kennung (z. B. `bible/fraktionen.md`) |
| `line` | `int` | 1-basierte Zeilennummer |
| `text` | `String` | Zeileninhalt |
| `oldName` | `String` | nicht mehr gültiger Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaleReference(String docId, int line, String text, String oldName)` | – | `docId`<br>`line`<br>`text`<br>`oldName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String docId()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String oldName()` | – | – | – | – |

## `LqaAuditRunner`

```text
final class LqaAuditRunner
```

LQA-Audit nach MQM/DQF mit gewichtetem Release-Score (`#2650`). Automatische Checks und ihre MQM-Kategorie: Tag-/Platzhalter-Mismatch (Design, major), Längenüberschreitung (Design, minor), Glossar-Verstoß über `GlossaryVerifier` (Terminology, major), ungeprüftes Fuzzy (Accuracy, major), leere Übersetzung (Accuracy, critical), doppelte Leerzeichen/Wörter (Fluency, minor). Score = 100 − 100 · Σ(Schweregrad · Kategoriegewicht) / Quellwörter, mindestens 0. Projekt-Konfiguration `{@value #CONFIG_FILE}` (alle Felder optional): `threshold` (98.0), `maxLengthRatio` (1.3), `glossary` (TBX-Pfad im Projekt), `language` (Glossarsprache), `weights` (Kategorie → Faktor). Fuzzy-Status kommt aus `#, fuzzy`-Einträgen der `.po`-Dateien des Projekts. `backTranslations` nennt eine JSON-Datei `{"Übersetzung": "Rückübersetzung"}`; Abweichungen bei Zahlen, Einheiten und Verneinungen sind kritisch (`#2684`). `StandaloneBuilder` bricht einen Release-Build unter der Schwelle ab, sobald die Datei existiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONFIG_FILE` | `String` | `"lqa.json"` | Konfigurationsdatei im Projektverzeichnis. |
| `DEFAULT_THRESHOLD` | `double` | `98.0` | Standard-Schwelle für Releases. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LqaAuditRunner(double threshold, double maxLengthRatio, GlossaryVerifier glossary, Map<LqaAuditRunner.Category, Double> weights)` | Erzeugt einen Runner. | `threshold`: Mindestpunktzahl<br>`maxLengthRatio`: maximales Längenverhältnis Ziel/Quelle<br>`glossary`: Glossarprüfung oder `null`<br>`weights`: Faktor je Kategorie (fehlende = 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LqaAuditRunner.Report audit(List<LqaAuditRunner.Segment> segments)` | Prüft Segmente. | `segments`: Übersetzungen | Bericht | – |
| `static LqaAuditRunner.Report auditProject(Path projectDir)` | Prüft die Übersetzungsblöcke eines Projekts mit dessen `{@value #CONFIG_FILE}`. | `projectDir`: Projektwurzel | Bericht | `IOException`: bei unlesbarer oder ungültiger Konfiguration |
| `static LqaAuditRunner.Report enforceReleaseGate(Path projectDir, Path reportDir)` | Release-Gate: schreibt `lqa-report.json` und `lqa-report.html` und bricht unter der Schwelle ab. | `projectDir`: Projektwurzel<br>`reportDir`: Zielverzeichnis der Berichte | Bericht | `IOException`: bei Lese- oder Schreibfehlern<br>`IllegalStateException`: wenn der Score unter der Schwelle liegt |

## `LqaAuditRunner.Category`

```text
static final enum LqaAuditRunner.Category
```

MQM-Kategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACCURACY` | Inhaltliche Treue. |
| `FLUENCY` | Sprachfluss. |
| `TERMINOLOGY` | Fachbegriffe. |
| `DESIGN` | Markup und Layout. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LqaAuditRunner.Category[] values()` | – | – | – | – |
| `static LqaAuditRunner.Category valueOf(String name)` | – | `name` | – | – |

## `LqaAuditRunner.Issue`

```text
static final record LqaAuditRunner.Issue
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segment` | `String` | Fundstelle |
| `category` | `LqaAuditRunner.Category` | MQM-Kategorie |
| `severity` | `LqaAuditRunner.Severity` | Schweregrad |
| `check` | `String` | Kennung des Checks |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Issue(String segment, LqaAuditRunner.Category category, LqaAuditRunner.Severity severity, String check, String message)` | – | `segment`<br>`category`<br>`severity`<br>`check`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String segment()` | – | – | – | – |
| `LqaAuditRunner.Category category()` | – | – | – | – |
| `LqaAuditRunner.Severity severity()` | – | – | – | – |
| `String check()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LqaAuditRunner.Report`

```text
static final record LqaAuditRunner.Report
```

Ergebnis eines Audits.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `score` | `double` | Release-Score 0..100 |
| `threshold` | `double` | geforderte Mindestpunktzahl |
| `words` | `int` | Quellwörter |
| `penalties` | `Map<LqaAuditRunner.Category, Double>` | gewichtete Strafpunkte je Kategorie |
| `issues` | `List<LqaAuditRunner.Issue>` | Befunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(double score, double threshold, int words, Map<LqaAuditRunner.Category, Double> penalties, List<LqaAuditRunner.Issue> issues)` | – | `score`<br>`threshold`<br>`words`<br>`penalties`<br>`issues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Prüft die Schwelle. | – | `true`, wenn der Score die Schwelle erreicht | – |
| `String toJson()` | Serialisiert den Bericht maschinenlesbar. | – | Bericht als JSON | – |
| `String toHtml()` | Erzeugt den lesbaren Bericht; alle Texte sind maskiert. | – | eigenständiger HTML-Bericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double score()` | – | – | – | – |
| `double threshold()` | – | – | – | – |
| `int words()` | – | – | – | – |
| `Map<LqaAuditRunner.Category, Double> penalties()` | – | – | – | – |
| `List<LqaAuditRunner.Issue> issues()` | – | – | – | – |

## `LqaAuditRunner.Segment`

```text
static final record LqaAuditRunner.Segment
```

Eine zu prüfende Übersetzung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Fundstelle |
| `source` | `String` | Quelltext |
| `target` | `String` | Übersetzung |
| `fuzzyUnreviewed` | `boolean` | Fuzzy-Treffer ohne Prüfung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(String id, String source, String target, boolean fuzzyUnreviewed)` | – | `id`<br>`source`<br>`target`<br>`fuzzyUnreviewed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `boolean fuzzyUnreviewed()` | – | – | – | – |

## `LqaAuditRunner.Severity`

```text
static final enum LqaAuditRunner.Severity
```

MQM-Schweregrad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MINOR` | Geringfügig. |
| `MAJOR` | Erheblich. |
| `CRITICAL` | Kritisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LqaAuditRunner.Severity[] values()` | – | – | – | – |
| `static LqaAuditRunner.Severity valueOf(String name)` | – | `name` | – | – |

## `MacNotarizationPipeline`

```text
final class MacNotarizationPipeline
```

Codesign-, Notarisierungs- und Staple-Pipeline für macOS-`.app`-Bundles (`#2831`). Reihenfolge von innen nach außen: `.dylib`/`.jnilib`-Einträge in JARs (LWJGL-Natives) signieren und zurückschreiben, lose Mach-O-Dateien und eingebettete Bundles signieren, zuletzt das `.app` selbst (Hardened Runtime + JVM-Entitlements), verifizieren, per `notarytool submit --wait` einreichen, Ticket stapeln und mit `spctl --assess` prüfen. Zugangsdaten liegen ausschließlich im Schlüsselbund (`notarytool store-credentials`); übergeben wird nur der Profilname. Aufruf: `./gradlew notarizeMac` mit `{@value #IDENTITY_ENV}` und `{@value #PROFILE_ENV}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY_ENV` | `String` | `"KAGAYAKI_SIGN_IDENTITY"` | Umgebungsvariable mit der „Developer ID Application“-Identität. |
| `PROFILE_ENV` | `String` | `"KAGAYAKI_NOTARY_PROFILE"` | Umgebungsvariable mit dem `notarytool`-Schlüsselbundprofil. |
| `ENTITLEMENTS` | `String` | `"<?xml version="1.0" encoding="UTF-8"?> <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd"> <plist version="1.0"> <dict> <key>com.apple.security.cs.allow-jit</key><true/> <key>com.apple.security.cs.allow-unsigned-executable-memory</key><true/> <key>com.apple.security.cs.disable-library-validation</key><true/> </dict> </plist> "` | Entitlements, die eine JVM unter Hardened Runtime benötigt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacNotarizationPipeline(MacNotarizationPipeline.CommandRunner runner, String identity)` | Erzeugt die Pipeline. | `runner`: Kommando-Ausführung, z. B. `processRunner()`<br>`identity`: Signier-Identität; `"-"` signiert ad hoc (nur für Tests, nicht notarisierbar) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MacNotarizationPipeline.CommandRunner processRunner()` | Liefert die Standard-Ausführung über `ProcessBuilder` (Zeitlimit 60 Minuten). | – | Runner | – |
| `void sign(Path app)` | Signiert das Bundle rekursiv und verifiziert die Signatur. | `app`: `.app`-Verzeichnis | – | `IOException`: wenn ein Schritt fehlschlägt |
| `String notarize(Path app, String keychainProfile)` | Reicht das signierte Bundle zur Notarisierung ein, stapelt das Ticket und prüft es mit Gatekeeper. | `app`: signiertes `.app`<br>`keychainProfile`: Profilname aus `notarytool store-credentials` | Ausgabe von `spctl` | `IOException`: wenn Apple die Einreichung nicht akzeptiert oder ein Schritt fehlschlägt |
| `static void main(String[] args)` | Kommandozeile: `<App.app>`; Identität und Profil aus der Umgebung. | `args`: Pfad zum Bundle | – | `IOException`: wenn ein Schritt fehlschlägt |

## `MacNotarizationPipeline.CommandRunner`

```text
static interface MacNotarizationPipeline.CommandRunner
```

Führt externe Kommandos aus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MacNotarizationPipeline.Result run(List<String> command)` | Führt ein Kommando aus. | `command`: Programm und Argumente | Ergebnis | `IOException`: wenn das Programm nicht startet oder nicht rechtzeitig endet |

## `MacNotarizationPipeline.Result`

```text
static final record MacNotarizationPipeline.Result
```

Ergebnis eines Kommandos.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exit-Code |
| `output` | `String` | Ausgabe (stdout und stderr) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int exitCode, String output)` | – | `exitCode`<br>`output` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String output()` | – | – | – | – |

## `MaterialPreviewModel`

```text
final class MaterialPreviewModel
```

Headless-Kern der Material-Vorschau (`#4639`) ohne GL-Kontext. Entscheidet bei jeder Änderung eines `ShaderGraphDocument`, ob nur Konstantenwerte geändert wurden (dann genügt ein Uniform-Update, kein neues Programm) oder die Struktur (Knoten, Typen, Verbindungen) sich geändert hat (dann wird neu übersetzt). Erzeugt den Fragment-Quelltext des Graphen. Unterstützte Knotenarten: `uv` (FLOAT2, Varying), `constant` (FLOAT1 oder FLOAT4, als Uniform), `scale` (FLOAT4 × FLOAT1), `mix` (FLOAT4, FLOAT4, FLOAT1) und `output` (FLOAT4). Texturen und Sampler gehören nicht zur Vorschau; andere Knotenarten werden mit einer Fehlermeldung abgewiesen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialPreviewModel()` | Startzustand: Kugel, Studioumgebung, noch kein Graph übersetzt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialPreviewModel.Shape shape()` | Liefert die Vorschauform. | – | Form | – |
| `void setShape(MaterialPreviewModel.Shape shape)` | Wählt die Vorschauform. | `shape`: Form | – | – |
| `MaterialPreviewModel.Environment environment()` | Liefert die gewählte Umgebung. | – | Umgebung | – |
| `void setEnvironment(MaterialPreviewModel.Environment environment)` | Wählt die Umgebung. | `environment`: Umgebung | – | – |
| `MaterialPreviewModel.Update update(ShaderGraphDocument doc)` | Prüft den Graphen gegen den zuletzt übersetzten Stand. | `doc`: aktueller Graph | `Update#RECOMPILED` bei Strukturänderung oder erster Übersetzung, sonst `Update#UNIFORMS_ONLY` | `IllegalArgumentException`: wenn der Graph nicht in der Vorschau darstellbar ist |
| `int recompileCount()` | Anzahl der Übersetzungen seit Erstellung. | – | Zähler | – |
| `int uniformUpdateCount()` | Anzahl der reinen Wertaktualisierungen seit Erstellung. | – | Zähler | – |
| `Map<String, float[]> uniformValues(ShaderGraphDocument doc)` | Liefert die Uniform-Werte des Graphen (je konstantem Knoten `u_<id>`) und die Umgebungstönung `u_env`. | `doc`: Graph | Uniform-Name auf Werte, in Knotenreihenfolge | – |
| `static String fragmentSource(ShaderGraphDocument doc)` | Erzeugt den Fragment-Quelltext des Graphen. | `doc`: Graph mit genau einem Ausgangsknoten `output` | GLSL-330-Fragment-Quelltext | `IllegalArgumentException`: bei nicht unterstützten Knoten, fehlendem oder unverbundenem Ausgang |

## `MaterialPreviewModel.Environment`

```text
static final enum MaterialPreviewModel.Environment
```

Prozedurale Umgebungsvorgaben. Echte HDRI-Dateien liegen im Repository nicht vor; diese Vorgaben ersetzen sie als Farbtönung der Beleuchtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STUDIO` | Neutrale Studiobeleuchtung. |
| `DUSK` | Warmes Abendlicht. |
| `NIGHT` | Kühles Nachtlicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialPreviewModel.Environment[] values()` | – | – | – | – |
| `static MaterialPreviewModel.Environment valueOf(String name)` | – | `name` | – | – |
| `float[] tint()` | Farbtönung der Umgebung als RGB-Werte. | – | Kopie der Werte | – |

## `MaterialPreviewModel.Shape`

```text
static final enum MaterialPreviewModel.Shape
```

Vorschauform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPHERE` | UV-Kugel. |
| `CUBE` | Würfel. |
| `SPRITE_QUAD` | Quad in Bildschirmkoordinaten (ohne Projektion). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialPreviewModel.Shape[] values()` | – | – | – | – |
| `static MaterialPreviewModel.Shape valueOf(String name)` | – | `name` | – | – |

## `MaterialPreviewModel.Update`

```text
static final enum MaterialPreviewModel.Update
```

Ergebnis einer Aktualisierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECOMPILED` | Struktur geändert oder erste Übersetzung: neues Programm nötig. |
| `UNIFORMS_ONLY` | Nur Konstantenwerte geändert: Uniform-Update genügt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialPreviewModel.Update[] values()` | – | – | – | – |
| `static MaterialPreviewModel.Update valueOf(String name)` | – | `name` | – | – |

## `MaterialPreviewViewport`

```text
final class MaterialPreviewViewport implements AutoCloseable
```

OpenGL-Vorschau eines Materials (`#4639`): zeigt den `ShaderGraphDocument` auf Kugel, Würfel oder Sprite-Quad. Konstantenänderungen laufen über `glUniform*` auf dem bestehenden Programm; nur Strukturänderungen (siehe `MaterialPreviewModel#update(ShaderGraphDocument)`) übersetzen und linken neu. Diese Klasse braucht einen aktuellen OpenGL-3.3-Core-Kontext; die Entscheidungslogik ist im Headless-Kern getestet. Nicht eingebaut: Die Vorschau ist nicht in `StudioWindowController` verdrahtet, und es gibt keine echten HDRI-Dateien; die Umgebung ist eine prozedurale Farbtönung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialPreviewViewport(MaterialPreviewModel.Shape shape)` | Erzeugt die Vorschau mit Geometrie und Vertex-Shader. Benötigt einen aktuellen GL-Kontext. | `shape`: Vorschauform | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialPreviewModel.Shape shape()` | Form der Vorschau. | – | Form | – |
| `void setEnvironment(MaterialPreviewModel.Environment environment)` | Wählt die Umgebung (nur Uniform-Update). | `environment`: Umgebung | – | – |
| `MaterialPreviewModel.Update setDocument(ShaderGraphDocument doc)` | Übernimmt den Graphen. Bei Strukturänderung wird neu übersetzt, sonst nur die Uniforms aktualisiert. | `doc`: Graph; die Werte werden beim nächsten Aufruf erneut gelesen | Art der Aktualisierung | `IllegalArgumentException`: wenn der Graph nicht darstellbar ist<br>`IllegalStateException`: wenn Shader oder Programm nicht übersetzt oder gelinkt werden können |
| `void render(int width, int height)` | Zeichnet die Vorschau in den Standard-Framebuffer. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | – | – |
| `float[] centerPixel(int width, int height)` | Liest die Farbe des Bildmittelpunkts nach dem letzten `render(int, int)` aus. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | RGBA-Werte im Bereich 0 bis 1 | – |
| `int programHandle()` | Name des aktuellen GL-Programms; bleibt bei reinen Wertänderungen unverändert. | – | Programm-Handle | – |
| `int linkCount()` | Anzahl der Programm-Links seit Erstellung. | – | Zähler | – |
| `int recompileCount()` | Anzahl der Übersetzungen des Headless-Kerns. | – | Zähler | – |
| `void close()` | Gibt alle GL-Ressourcen frei. | – | – | – |

## `MemoryMonitor`

```text
final class MemoryMonitor implements AutoCloseable
```

Live-Monitor für Heap-Pools, Allokationsrate, GC-Pausen (JMX) und Textur-/Puffer-VRAM (`VramTracker`) als Zeitreihe (`#1246`). Der Sampler läuft in einem Daemon-Thread und ruft nie OpenGL auf. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MemoryMonitor(VramTracker tracker, int capacity)` | Erzeugt einen Monitor. | `tracker`: VRAM-Buchführung<br>`capacity`: maximale Länge der Zeitreihe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<MemoryMonitor.Sample> listener)` | Meldet jeden neuen Messpunkt (auf dem Sampler-Thread). | `listener`: Empfänger | – | – |
| `void start(long periodMillis)` | Startet das periodische Sampling. | `periodMillis`: Abstand in Millisekunden, mindestens 10 | – | – |
| `MemoryMonitor.Sample sample()` | Nimmt sofort einen Messpunkt auf. | – | Messpunkt | – |
| `List<MemoryMonitor.Sample> series()` | Liefert die Zeitreihe. | – | Kopie, ältester Punkt zuerst | – |
| `void close()` | – | – | – | – |

## `MemoryMonitor.Sample`

```text
static final record MemoryMonitor.Sample
```

Ein Messpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nanos` | `long` | Zeitpunkt (`System#nanoTime()`) |
| `heapUsedByPool` | `SortedMap<String, Long>` | belegte Bytes je Heap-Pool |
| `heapUsed` | `long` | belegte Heap-Bytes gesamt |
| `allocationMbPerSecond` | `double` | Allokationsrate aller Threads in MB/s (10^6 Bytes) seit dem vorigen Punkt |
| `gcCount` | `long` | neue Collections seit dem vorigen Punkt |
| `gcPauseMillis` | `long` | dabei akkumulierte GC-Zeit (ohne rein nebenläufige Collectoren) |
| `textureBytes` | `long` | Textur-VRAM |
| `bufferBytes` | `long` | Puffer-VRAM |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(long nanos, SortedMap<String, Long> heapUsedByPool, long heapUsed, double allocationMbPerSecond, long gcCount, long gcPauseMillis, long textureBytes, long bufferBytes)` | – | `nanos`<br>`heapUsedByPool`<br>`heapUsed`<br>`allocationMbPerSecond`<br>`gcCount`<br>`gcPauseMillis`<br>`textureBytes`<br>`bufferBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long nanos()` | – | – | – | – |
| `SortedMap<String, Long> heapUsedByPool()` | – | – | – | – |
| `long heapUsed()` | – | – | – | – |
| `double allocationMbPerSecond()` | – | – | – | – |
| `long gcCount()` | – | – | – | – |
| `long gcPauseMillis()` | – | – | – | – |
| `long textureBytes()` | – | – | – | – |
| `long bufferBytes()` | – | – | – | – |

## `ModDependencyResolver`

```text
final class ModDependencyResolver
```

PubGrub-Abhängigkeits-Resolver für Mods und Plugins mit SemVer-2.0.0-Bereichen sowie `conflicts`- und `provides`-Regeln (`#2825`). Implementiert den PubGrub-Algorithmus (Weizenbaum, 2018): Inkompatibilitäten, Unit-Propagation über eine partielle Lösung mit Entscheidungsebenen, konfliktgetriebenes Lernen mit Rücksprung (Backjumping) und eine Erklärung aus dem Ableitungsbaum. Der Suchraum ist endlich (alle bekannten Releases); ein Term ist daher eine Bitmenge über „nicht ausgewählt“ (`Bit 0`) und die Versionen eines Pakets — positive Terme schließen „nicht ausgewählt“ aus, negative ein. Ergebnisse sind deterministisch (feste Iterationsreihenfolgen, Paketwahl nach wenigsten Kandidaten und Name, höchste passende Version zuerst) und zyklusfest (Zyklen im Abhängigkeitsgraphen sind bloße Inkompatibilitäten, es gibt keine Rekursion über Abhängigkeiten). `provides`: Stellt Mod `X 2.0.0` das virtuelle Paket `api 1.1.0` bereit, wird `api 1.1.0 (via X 2.0.0)` eine eigene Kandidatenversion von `api`, die `X 2.0.0` erfordert. Gibt es einen echten Mod gleichen Namens, konkurrieren beide Kandidatenarten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModDependencyResolver(Collection<ModDependencyResolver.ModRelease> available)` | Erzeugt einen Resolver über die verfügbaren Releases. | `available`: alle bekannten Releases (doppelte `id@version` sind unzulässig) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ModDependencyResolver.Result resolve(Map<String, String> requirements)` | Löst die angeforderten Mods auf. | `requirements`: Mod-Kennung → SemVer-Bereich | `Solved` oder `Unsolvable` | – |

## `ModDependencyResolver.ModRelease`

```text
static final record ModDependencyResolver.ModRelease
```

Ein verfügbares Release eines Mods.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-Kennung |
| `version` | `SemVer.Version` | Version |
| `depends` | `Map<String, String>` | Abhängigkeiten: Mod-Kennung → SemVer-Bereich |
| `conflicts` | `Map<String, String>` | Konflikte: Mod-Kennung → SemVer-Bereich der unverträglichen Versionen |
| `provides` | `Map<String, String>` | bereitgestellte virtuelle Pakete: Kennung → Version |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModRelease(String id, SemVer.Version version, Map<String, String> depends, Map<String, String> conflicts, Map<String, String> provides)` | Validiert und kopiert die Felder (sortiert für deterministische Iteration). | `id`: Mod-Kennung<br>`version`: Version<br>`depends`: Abhängigkeiten<br>`conflicts`: Konflikte<br>`provides`: virtuelle Pakete | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModDependencyResolver.ModRelease of(String id, String version, Map<String, String> depends)` | Kurzform ohne Konflikte und virtuelle Pakete. | `id`: Mod-Kennung<br>`version`: Versionstext<br>`depends`: Abhängigkeiten | Release | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `SemVer.Version version()` | – | – | – | – |
| `Map<String, String> depends()` | – | – | – | – |
| `Map<String, String> conflicts()` | – | – | – | – |
| `Map<String, String> provides()` | – | – | – | – |

## `ModDependencyResolver.Result`

```text
static sealed interface ModDependencyResolver.Result
```

Ergebnis einer Auflösung.

## `ModDependencyResolver.Solved`

```text
static final record ModDependencyResolver.Solved implements ModDependencyResolver.Result
```

Erfolgreiche Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `selection` | `Map<String, SemVer.Version>` | gewählte Version je Mod (sortiert, ohne virtuelle Pakete) |
| `decisions` | `int` | Anzahl Entscheidungen |
| `conflicts` | `int` | Anzahl gelöster Konflikte (gelernte Inkompatibilitäten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Solved(Map<String, SemVer.Version> selection, int decisions, int conflicts)` | – | `selection`<br>`decisions`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, SemVer.Version> selection()` | – | – | – | – |
| `int decisions()` | – | – | – | – |
| `int conflicts()` | – | – | – | – |

## `ModDependencyResolver.Unsolvable`

```text
static final record ModDependencyResolver.Unsolvable implements ModDependencyResolver.Result
```

Unlösbare Anforderungen mit menschenlesbarer Erklärungskette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `explanation` | `List<String>` | nummerierte Begründungszeilen; die letzte endet mit „version solving failed“ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unsolvable(List<String> explanation)` | – | `explanation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String message()` | Liefert die Erklärung als mehrzeiligen Text. | – | Erklärung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> explanation()` | – | – | – | – |

## `ModLockFile`

```text
final class ModLockFile
```

Lock-Datei `mods.lock.json` für reproduzierbare Modpacks und Server (`#2842`). Die Datei friert Mod-IDs, SemVer-Versionen, SHA-256-Prüfsummen und die topologische Ladereihenfolge ein. Vor jeder Initialisierung prüft `loadVerified(Collection, Map, Consumer)` alle Mod-JARs gegen die Lock-Datei; fehlt eine Datei, ist eine Prüfsumme falsch oder liegt eine unbekannte JAR vor, wird mit `HashMismatchException` abgebrochen, bevor auch nur eine Mod initialisiert wurde. Die Lock-Datei enthält keine Dateipfade, daher gibt es keine Pfad-Traversal-Oberfläche. Zustandslos und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT` | `int` | `1` | Format-Version der Lock-Datei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ModLockFile.Entry> lock(Map<String, String> versions, Map<String, List<String>> dependencies, Map<String, Path> jars)` | Erzeugt die Lock-Einträge aus den Mod-JARs und ihrer Abhängigkeitsliste. | `versions`: Mod-ID zu SemVer-Version<br>`dependencies`: Mod-ID zu Abhängigkeits-IDs (muss alle Mods in `versions` abdecken, darf leer sein)<br>`jars`: Mod-ID zu JAR-Pfad | Einträge in topologischer Ladereihenfolge (bei Gleichstand alphabetisch) | `IOException`: wenn eine JAR nicht gelesen werden kann<br>`IllegalArgumentException`: bei fehlender JAR, fehlender Abhängigkeit oder Zyklus |
| `static String toJson(List<ModLockFile.Entry> entries)` | Serialisiert die Lock-Datei als JSON. | `entries`: Einträge | JSON-Text mit Zeilenumbrüchen | – |
| `static List<ModLockFile.Entry> fromJson(String json)` | Liest eine Lock-Datei und validiert jeden Eintrag. | `json`: JSON-Text | Einträge in Dateireihenfolge | `IllegalArgumentException`: bei falschem Format oder ungültigen Feldern |
| `static void verify(Collection<ModLockFile.Entry> lock, Map<String, Path> jars)` | Prüft alle Mods gegen die Lock-Datei, ohne etwas zu laden. | `lock`: Lock-Einträge<br>`jars`: Mod-ID zu JAR-Pfad des aktuellen Modpacks | – | `IOException`: wenn eine JAR nicht gelesen werden kann<br>`HashMismatchException`: bei fehlender, unbekannter oder manipulierter Mod-JAR |
| `static void loadVerified(Collection<ModLockFile.Entry> lock, Map<String, Path> jars, Consumer<ModLockFile.Entry> initializer)` | Prüft das komplette Modpack und initialisiert erst danach alle Mods in Ladereihenfolge. | `lock`: Lock-Einträge<br>`jars`: Mod-ID zu JAR-Pfad<br>`initializer`: Initialisierer je Mod, in `loadOrder`-Reihenfolge | – | `IOException`: bei Lesefehlern<br>`HashMismatchException`: bei Abweichung; in diesem Fall wurde nichts initialisiert |

## `ModLockFile.Entry`

```text
static final record ModLockFile.Entry
```

Eingefrorene Mod in der Lock-Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-ID (Kleinbuchstaben, Ziffern, `_.-`) |
| `version` | `String` | SemVer-Version |
| `sha256` | `String` | SHA-256 der Mod-JAR in Kleinbuchstaben-Hex |
| `loadOrder` | `int` | Position in der topologischen Ladereihenfolge (0 zuerst) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String version, String sha256, int loadOrder)` | Validiert die Felder. | `id`<br>`version`<br>`sha256`<br>`loadOrder` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `int loadOrder()` | – | – | – | – |

## `ModLockFile.HashMismatchException`

```text
static final class ModLockFile.HashMismatchException extends IOException
```

Wird geworfen, wenn eine Mod-JAR nicht exakt der Lock-Datei entspricht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HashMismatchException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung der Abweichung | – |

## `ModLocLayering`

```text
final class ModLocLayering
```

Ladereihenfolge der Übersetzungen aus Spiel, DLCs und Fan-Mods (`#2762`): erst das Spiel, dann DLCs, dann Mods, darin nach Priorität und Name. Spätere Lagen überschreiben nur die Zeilen, die sie enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, ModLocLayering.Entry> resolve(List<ModLocLayering.Layer> layers, String language)` | Legt die Lagen übereinander. | `layers`: Lagen in beliebiger Reihenfolge<br>`language`: Name des `translate`-Blocks | Quelltext auf gewählte Übersetzung | `IOException`: bei Lesefehlern |
| `static void apply(Map<String, ModLocLayering.Entry> resolved, String language, LocalizationManager target)` | Trägt das Ergebnis in die Sprachverwaltung des Spiels ein. | `resolved`: Ergebnis von `resolve`<br>`language`: Sprache<br>`target`: Sprachverwaltung | – | – |

## `ModLocLayering.Entry`

```text
static final record ModLocLayering.Entry
```

Gewählte Übersetzung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Übersetzung |
| `layer` | `String` | Herkunft |
| `overridden` | `List<String>` | Namen der überschriebenen Lagen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String text, String layer, List<String> overridden)` | – | `text`<br>`layer`<br>`overridden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String layer()` | – | – | – | – |
| `List<String> overridden()` | – | – | – | – |

## `ModLocLayering.Kind`

```text
static final enum ModLocLayering.Kind
```

Art einer Lage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE` | Das Spiel. |
| `DLC` | Offizielle Erweiterung. |
| `MOD` | Mod der Community. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModLocLayering.Kind[] values()` | – | – | – | – |
| `static ModLocLayering.Kind valueOf(String name)` | – | `name` | – | – |

## `ModLocLayering.Layer`

```text
static final record ModLocLayering.Layer
```

Eine Lage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Anzeigename |
| `kind` | `ModLocLayering.Kind` | Art |
| `priority` | `int` | innerhalb der Art, größer gewinnt |
| `directory` | `Path` | Ordner mit `.vjava`-Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, ModLocLayering.Kind kind, int priority, Path directory)` | – | `name`<br>`kind`<br>`priority`<br>`directory` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ModLocLayering.Kind kind()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Path directory()` | – | – | – | – |

## `ModSdkExporter`

```text
final class ModSdkExporter
```

Mod-SDK-Export (`#5846`, Befehl `mod-sdk <projectDir> <outDir>`): erzeugt für ein konkretes Spiel ein Paket mit API-Stubs (`api/`), JSON-Schema für Mod-Manifeste (`schema/`), einem Beispielmod (`examples/hello-mod/`) und Dokumentation (`README.md`). Die Ausgabe enthält keine Kopien des Spielquellcodes; ein Mod baut nur gegen die Stubs. Der Projekttitel stammt aus einer Projektdatei und wird vor dem Einsetzen in Quelltext und Doku auf unkritische Zeichen reduziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `API_VERSION` | `String` | `"1.0"` | Version der Mod-Schnittstelle, die das Paket beschreibt. |
| `API_PACKAGE` | `String` | `"de.swfdtf.modsdk"` | Java-Paket der API-Stubs. |
| `EXAMPLE_PACKAGE` | `String` | `"de.swfdtf.modsdk.example"` | Java-Paket des Beispielmods. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModSdkExporter.Result export(Path projectDir, Path outDir)` | Schreibt das SDK-Paket für das Spiel im Projektverzeichnis nach `outDir`. | `projectDir`: Projektverzeichnis mit `project.vjava.json`<br>`outDir`: Zielverzeichnis (wird angelegt) | Ergebnis mit Dateiliste | `IOException`: wenn der Deskriptor fehlt oder nicht geschrieben werden kann |

## `ModSdkExporter.Result`

```text
static final record ModSdkExporter.Result
```

Ergebnis eines Exports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `root` | `Path` | Wurzel des Pakets |
| `files` | `List<String>` | relative Pfade der geschriebenen Dateien in sortierter Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Path root, List<String> files)` | Kopiert die Dateiliste. | `root`<br>`files` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path root()` | – | – | – | – |
| `List<String> files()` | – | – | – | – |

## `ModularSocketSnapper`

```text
final class ModularSocketSnapper
```

Präzisions-Snapping für den Level-Editor: Socket-, Grid-, Vertex- und Surface-Ray-Snap sowie Winkel-Inkremente (`#3848`). Die Drehung eines Prefabs ist eine Vierteldrehung um die Y-Achse (`quarterTurnsY` in `0..3`). Sie wird über Vorzeichenwechsel und Vertauschen von X und Z berechnet, ohne `sin`/`cos`. Dadurch sind Socket-Positionen mit gerundeten Maßen exakt. Ein Socket-Snap liefert die neue Position des beweglichen Prefabs; die Abweichung wird über `socketDeviation(Prefab, Socket, Prefab, Socket)` unabhängig von der Snap-Rechnung gemessen. Nicht in der Studio-Oberfläche verdrahtet; nur als Rechen- und Prüfkomponente verfügbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ANGLE_INCREMENTS` | `Set<Integer>` | – | Erlaubte Winkel-Inkremente in Grad. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModularSocketSnapper.Point rotateY(ModularSocketSnapper.Point p, int quarterTurns)` | Dreht einen lokalen Punkt um die Y-Achse in Vierteldrehungen (exakt, ohne Trigonometrie). | `p`: lokaler Punkt<br>`quarterTurns`: Anzahl der Vierteldrehungen, `0..3` | gedrehter Punkt | – |
| `static ModularSocketSnapper.Point worldSocket(ModularSocketSnapper.Prefab prefab, ModularSocketSnapper.Socket socket)` | Liefert die Weltposition eines Sockets eines platzierten Prefabs. | `prefab`: platziertes Prefab<br>`socket`: Socket am Prefab | Weltposition | – |
| `static ModularSocketSnapper.Prefab snapSocket(ModularSocketSnapper.Prefab moving, ModularSocketSnapper.Socket movingSocket, ModularSocketSnapper.Prefab fixed, ModularSocketSnapper.Socket fixedSocket)` | Schnappt das bewegliche Prefab so an ein festes, dass sich die beiden Sockets an derselben Weltposition treffen. Die Drehung des beweglichen Prefabs bleibt erhalten. | `moving`: bewegliches Prefab (Position wird ignoriert)<br>`movingSocket`: Socket am beweglichen Prefab<br>`fixed`: festes Prefab<br>`fixedSocket`: Socket am festen Prefab | neu platziertes bewegliches Prefab | – |
| `static float socketDeviation(ModularSocketSnapper.Prefab a, ModularSocketSnapper.Socket sa, ModularSocketSnapper.Prefab b, ModularSocketSnapper.Socket sb)` | Misst die Abweichung zweier Sockets unabhängig über die Transformation beider Prefabs. | `a`: erstes Prefab<br>`sa`: Socket am ersten Prefab<br>`b`: zweites Prefab<br>`sb`: Socket am zweiten Prefab | euklidische Distanz der Weltpositionen (exakt `0.0f` bei Übereinstimmung) | – |
| `static float snapToGrid(float value, float step)` | Rastet einen Wert auf ein Gitter ein. | `value`: Wert<br>`step`: Rastergröße, muss größer als 0 sein | nächstes Vielfaches von `step` | – |
| `static float snapAngle(float degrees, int increment)` | Rastet einen Winkel auf ein erlaubtes Inkrement ein. | `degrees`: Winkel in Grad<br>`increment`: Inkrement, einer der Werte in `ANGLE_INCREMENTS` | nächstes Vielfaches des Inkrements in Grad | `IllegalArgumentException`: bei unerlaubtem Inkrement |
| `static ModularSocketSnapper.Point snapToVertex(ModularSocketSnapper.Point point, float[] vertices, float radius)` | Rastet auf den nächsten Vertex innerhalb eines Radius ein, sonst bleibt der Punkt unverändert. | `point`: Punkt<br>`vertices`: Vertices als flaches Array `x,y,z,...`<br>`radius`: maximaler Fangradius, nicht negativ | nächster Vertex im Radius oder der ursprüngliche Punkt | – |
| `static Optional<ModularSocketSnapper.Point> raySurfaceHit(ModularSocketSnapper.Point origin, ModularSocketSnapper.Point dir, float surfaceY)` | Schneidet einen Strahl mit der horizontalen Fläche `y = surfaceY` (Surface-Ray-Snap). | `origin`: Strahlursprung<br>`dir`: Richtung, Y-Komponente darf nicht 0 sein<br>`surfaceY`: Höhe der Fläche | Trefferpunkt, falls der Strahl vorwärts auf die Fläche trifft | – |

## `ModularSocketSnapper.Point`

```text
static final record ModularSocketSnapper.Point
```

Punkt oder Vektor im Raum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | X-Komponente |
| `y` | `float` | Y-Komponente |
| `z` | `float` | Z-Komponente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point(float x, float y, float z)` | – | `x`<br>`y`<br>`z` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |

## `ModularSocketSnapper.Prefab`

```text
static final record ModularSocketSnapper.Prefab
```

Platziertes Prefab.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `ModularSocketSnapper.Point` | Weltposition des Ursprungs |
| `quarterTurnsY` | `int` | Drehung um die Y-Achse in Vierteldrehungen, `0..3` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Prefab(ModularSocketSnapper.Point position, int quarterTurnsY)` | Prüft die Komponenten und den Wertebereich der Drehung. | `position`<br>`quarterTurnsY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ModularSocketSnapper.Point position()` | – | – | – | – |
| `int quarterTurnsY()` | – | – | – | – |

## `ModularSocketSnapper.Socket`

```text
static final record ModularSocketSnapper.Socket
```

Anschlussstelle eines Prefabs in lokalen Koordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Socket-Name, z. B. `east` |
| `local` | `ModularSocketSnapper.Point` | lokale Position relativ zum Prefab-Ursprung (vor der Drehung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Socket(String id, ModularSocketSnapper.Point local)` | Prüft die Komponenten. | `id`<br>`local` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `ModularSocketSnapper.Point local()` | – | – | – | – |

## `MtDraftAdapter`

```text
final class MtDraftAdapter
```

Vorübersetzung über ein OpenAI-kompatibles Backend (`#2733`). Glossarbegriffe gehen mit der Anfrage mit; jede Antwort ist ein ungeprüfter Entwurf. Gesendet wird nur an die ausdrücklich angegebene Adresse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MtDraftAdapter(URI endpoint, String model, String apiKey, TbxGlossary glossary)` | Erzeugt den Adapter. | `endpoint`: Chat-Completions-Adresse, lokal oder beim Anbieter<br>`model`: Modellname<br>`apiKey`: Schlüssel oder `null` für lokale Backends; er erscheint in keiner Meldung<br>`glossary`: Glossar oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MtDraftAdapter.Draft draft(String text, String from, String to)` | Übersetzt eine Zeile als Entwurf. | `text`: Quelltext<br>`from`: Quellsprache, z. B. `de`<br>`to`: Zielsprache, z. B. `en` | Entwurf mit Prüfhinweisen | `IOException`: bei Netzfehlern oder unbrauchbarer Antwort |
| `static String toVjava(String language, List<MtDraftAdapter.Draft> drafts)` | Vorlage für `tl/`: jeder Eintrag ist als `# mt-draft unreviewed` markiert. | `language`: Name des `translate`-Blocks<br>`drafts`: Entwürfe | vJava-Quelltext | – |

## `MtDraftAdapter.Draft`

```text
static final record MtDraftAdapter.Draft
```

Ein Entwurf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext |
| `translation` | `String` | Vorschlag des Backends |
| `problems` | `List<String>` | verlorene Tags oder Glossarbegriffe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draft(String source, String translation, List<String> problems)` | – | `source`<br>`translation`<br>`problems` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String status()` | Entwürfe sind nie geprüft. | – | `unreviewed` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `String translation()` | – | – | – | – |
| `List<String> problems()` | – | – | – | – |

## `MutationTestingGate`

```text
final class MutationTestingGate
```

Mutation-Testing-Gate mit paketweisen Qualitäts-Budgets („Mutation-Testing-Light“, `#3227`). Erzeugt Mutanten auf Quelltextebene (PIT-Standardoperatoren: Bedingungsgrenzen, negierte Bedingungen, Arithmetik/Bit-Operatoren, logische Verknüpfungen, boolesche Rückgabewerte), kompiliert jeden Mutanten mit dem JDK-Compiler gegen die Produktionsklassen und lässt die zugeordneten Tests in einem eigenen „Minion“-JVM-Prozess (Child-First-Klassenlader, Zeitlimit je Mutant, Neustart nach Timeout) laufen. Nicht kompilierbare Mutanten zählen nicht (wie bei PIT). Ein Mutant gilt als getötet, wenn mindestens ein Test fehlschlägt oder das Zeitlimit überschritten wird. Inkrementell: Ergebnisse werden pro Zielklasse unter dem SHA-256 von Quelltext und Testquellen zwischengespeichert, und `selectChanged(List, List)` beschränkt den Lauf auf geänderte Dateien. Das Gate (`GateResult#exitCode()`) blockiert, sobald ein Paket seine Kill-Ratio unterschreitet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OPERATOR_VERSION` | `String` | `"kagayaki-mutation-1"` | Versionskennung der Operatoren (Teil des Cache-Schlüssels). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MutationTestingGate(Path mainClasses, String testRuntimeClasspath, String minionMainClass, Duration timeoutPerMutant, Path workDir, Path cacheFile)` | Erzeugt ein Gate. | `mainClasses`: Produktionsklassen (Klassenpfad für Mutanten-Kompilierung)<br>`testRuntimeClasspath`: Klassenpfad des Minion-Prozesses (Produktion, Tests, JUnit)<br>`minionMainClass`: Hauptklasse des Minions (führt Tests je Mutant aus)<br>`timeoutPerMutant`: Zeitlimit je Mutant<br>`workDir`: Arbeitsverzeichnis für Mutanten-Klassen<br>`cacheFile`: Ergebnis-Cache (inkrementelle Läufe) oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MutationTestingGate.Mutant> generateMutants(String source)` | Erzeugt alle Mutanten eines Quelltexts (Kommentare, Zeichenketten, Importe und Annotationen ausgenommen; Vergleichs- und Arithmetikoperatoren nur mit Leerzeichen auf beiden Seiten, damit Generics unberührt bleiben). | `source`: Quelltext | Mutanten in Quelltextreihenfolge | – |
| `static List<MutationTestingGate.Target> selectChanged(List<MutationTestingGate.Target> targets, List<String> changedFiles)` | Inkrementelle Auswahl: nur Ziele, deren Quelldatei oder Testklassen in der Liste geänderter Dateien (z. B. `git diff --name-only`) vorkommen. | `targets`: alle Ziele<br>`changedFiles`: geänderte Pfade (relativ, mit `/`) | betroffene Ziele | – |
| `MutationTestingGate.GateResult run(List<MutationTestingGate.Target> targets, Map<String, Double> budgets, int maxMutantsPerTarget)` | Führt das Gate aus. | `targets`: Ziele<br>`budgets`: Mindest-Kill-Ratio je Paket<br>`maxMutantsPerTarget`: Höchstzahl Mutanten je Ziel (gleichmäßig verteilte Stichprobe) | Gate-Ergebnis | `IOException`: wenn Dateien nicht gelesen oder Prozesse nicht gestartet werden können |
| `static List<String> testsReferencing(Path testRoot, String simpleName)` | Ermittelt Testklassen, die eine Zielklasse per einfachem Namen referenzieren. | `testRoot`: Wurzel der Testquellen<br>`simpleName`: einfacher Klassenname | voll qualifizierte Testklassen (sortiert) | `IOException`: bei Lesefehlern |

## `MutationTestingGate.GateResult`

```text
static final record MutationTestingGate.GateResult
```

Gate-Ergebnis über alle Pakete.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `killRatios` | `Map<String, Double>` | Kill-Ratio je Paket (`(KILLED + TIMED_OUT) / lebensfähige Mutanten`) |
| `budgets` | `Map<String, Double>` | geforderte Mindest-Ratio je Paket |
| `targets` | `List<MutationTestingGate.TargetResult>` | Einzelergebnisse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GateResult(Map<String, Double> killRatios, Map<String, Double> budgets, List<MutationTestingGate.TargetResult> targets)` | Kopiert die Sammlungen. | `killRatios`: Kill-Ratios<br>`budgets`: Budgets<br>`targets`: Ergebnisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> failingPackages()` | Pakete, die ihr Budget verfehlen (nicht geprüfte Pakete eines inkrementellen Laufs zählen nicht). | – | Paketnamen | – |
| `int exitCode()` | Exit-Code des Gates. | – | 0 wenn alle Budgets erfüllt, sonst 1 | – |
| `String describe()` | Lesbarer Bericht inklusive überlebender Mutanten. | – | Bericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Double> killRatios()` | – | – | – | – |
| `Map<String, Double> budgets()` | – | – | – | – |
| `List<MutationTestingGate.TargetResult> targets()` | – | – | – | – |

## `MutationTestingGate.Mutant`

```text
static final record MutationTestingGate.Mutant
```

Ein Mutant.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Kennung |
| `operator` | `MutationTestingGate.Operator` | Operator |
| `line` | `int` | Zeilennummer (1-basiert) |
| `offset` | `int` | Zeichenposition im Quelltext |
| `original` | `String` | ersetzter Text |
| `replacement` | `String` | Ersatztext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mutant(String id, MutationTestingGate.Operator operator, int line, int offset, String original, String replacement)` | – | `id`<br>`operator`<br>`line`<br>`offset`<br>`original`<br>`replacement` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String apply(String source)` | Wendet den Mutanten auf einen Quelltext an. | `source`: Originalquelltext | mutierter Quelltext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `MutationTestingGate.Operator operator()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `String original()` | – | – | – | – |
| `String replacement()` | – | – | – | – |

## `MutationTestingGate.Operator`

```text
static final enum MutationTestingGate.Operator
```

Mutationsoperator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONDITIONALS_BOUNDARY` | `<` ↔ `<=`, `>` ↔ `>=`. |
| `NEGATE_CONDITIONALS` | `==` ↔ `!=`, `<` → `>=` usw. |
| `MATH` | `+` ↔ `-`, `*` ↔ `/`, `%`, Bit- und Schiebeoperatoren. |
| `LOGICAL` | `&&` ↔ `\|\|`. |
| `BOOLEAN_RETURN` | `return true;` ↔ `return false;`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MutationTestingGate.Operator[] values()` | – | – | – | – |
| `static MutationTestingGate.Operator valueOf(String name)` | – | `name` | – | – |

## `MutationTestingGate.Status`

```text
static final enum MutationTestingGate.Status
```

Status eines Mutanten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KILLED` | Mindestens ein Test schlug fehl. |
| `TIMED_OUT` | Zeitlimit überschritten (zählt als getötet). |
| `SURVIVED` | Alle Tests bestanden. |
| `NON_VIABLE` | Mutant kompiliert nicht (zählt nicht). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MutationTestingGate.Status[] values()` | – | – | – | – |
| `static MutationTestingGate.Status valueOf(String name)` | – | `name` | – | – |

## `MutationTestingGate.Target`

```text
static final record MutationTestingGate.Target
```

Ziel: eine Quelldatei mit den Testklassen, die sie prüfen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `packageName` | `String` | Paket des Ziels (z. B. `de.swfdtf.core`) |
| `sourceFile` | `Path` | Quelldatei |
| `testClasses` | `List<String>` | voll qualifizierte Testklassen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(String packageName, Path sourceFile, List<String> testClasses)` | Kopiert die Liste. | `packageName`: Paket<br>`sourceFile`: Quelldatei<br>`testClasses`: Testklassen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String packageName()` | – | – | – | – |
| `Path sourceFile()` | – | – | – | – |
| `List<String> testClasses()` | – | – | – | – |

## `MutationTestingGate.TargetResult`

```text
static final record MutationTestingGate.TargetResult
```

Ergebnis einer Zielklasse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `MutationTestingGate.Target` | Ziel |
| `statuses` | `Map<String, MutationTestingGate.Status>` | Status je Mutanten-ID |
| `mutants` | `List<MutationTestingGate.Mutant>` | erzeugte Mutanten |
| `cached` | `boolean` | ob das Ergebnis aus dem Cache stammt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetResult(MutationTestingGate.Target target, Map<String, MutationTestingGate.Status> statuses, List<MutationTestingGate.Mutant> mutants, boolean cached)` | Kopiert die Sammlungen. | `target`: Ziel<br>`statuses`: Status<br>`mutants`: Mutanten<br>`cached`: Cache-Treffer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long count(MutationTestingGate.Status status)` | Anzahl Mutanten eines Status. | `status`: Status | Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MutationTestingGate.Target target()` | – | – | – | – |
| `Map<String, MutationTestingGate.Status> statuses()` | – | – | – | – |
| `List<MutationTestingGate.Mutant> mutants()` | – | – | – | – |
| `boolean cached()` | – | – | – | – |

## `NarrativeFlowExtractor`

```text
final class NarrativeFlowExtractor
```

Extrahiert den Story-Flussgraphen eines Skripts aus dessen KIR-Senkung (`IrLowering#lowerScript`). Knoten sind Labels, die vom Einstiegslabel aus erreichbar sind. Eine Kante `A -> B` entsteht, wenn in Label `A` ein Sprung nach Label `B` liegt. Eine Kante hat die Art `EdgeKind#MENU`, wenn der Sprung von einer Auswahlzeile eines `menu` stammt, sonst `EdgeKind#JUMP`. Die Zuordnung von KIR-Blöcken zu Labels folgt den Quellankern: Ein Block gehört dem Label, dessen Zeilenbereich seine erste Anweisung enthält. Sprünge innerhalb desselben Labels sind keine Kanten des Graphen. Sprünge aus `if`-Zweigen werden über den Sprung im Zweig erfasst. Menüoptionen in verschachtelten Blöcken werden als `EdgeKind#JUMP` geführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeFlowExtractor.FlowGraph extract(VJavaAst.ProjectAst project, String entryLabel)` | Senkt das Skript ab dem Einstiegslabel und extrahiert den Flussgraphen. | `project`: gescanntes Projekt<br>`entryLabel`: Einstiegslabel | Flussgraph | `IrLowering.UnsupportedConstructException`: bei Konstrukten, die die KIR-Senkung nicht unterstützt |

## `NarrativeFlowExtractor.Edge`

```text
static final record NarrativeFlowExtractor.Edge implements Comparable<NarrativeFlowExtractor.Edge>
```

Gerichtete Kante zwischen zwei Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quelllabel |
| `to` | `String` | Zielllabel |
| `kind` | `NarrativeFlowExtractor.EdgeKind` | Art der Kante |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, NarrativeFlowExtractor.EdgeKind kind)` | Prüft, dass alle Felder gesetzt sind. | `from`<br>`to`<br>`kind` | `NullPointerException`: bei fehlenden Feldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(NarrativeFlowExtractor.Edge other)` | Sortiert nach Quelle, Ziel und Art. | `other`: andere Kante | Vergleichsergebnis | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `NarrativeFlowExtractor.EdgeKind kind()` | – | – | – | – |

## `NarrativeFlowExtractor.EdgeKind`

```text
static final enum NarrativeFlowExtractor.EdgeKind
```

Art einer Kante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung über `jump` oder über den Abschluss eines Zweiges. |
| `MENU` | Auswahl einer Menüoption, die zu einem anderen Label führt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeFlowExtractor.EdgeKind[] values()` | – | – | – | – |
| `static NarrativeFlowExtractor.EdgeKind valueOf(String name)` | – | `name` | – | – |

## `NarrativeFlowExtractor.FlowGraph`

```text
static final record NarrativeFlowExtractor.FlowGraph
```

Flussgraph eines Skripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entry` | `String` | Einstiegslabel |
| `labels` | `SortedSet<String>` | erreichbare Labels, sortiert |
| `edges` | `SortedSet<NarrativeFlowExtractor.Edge>` | Kanten, sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlowGraph(String entry, SortedSet<String> labels, SortedSet<NarrativeFlowExtractor.Edge> edges)` | Kopiert die Mengen unveränderlich. | `entry`: Einstiegslabel<br>`labels`: Labels<br>`edges`: Kanten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toText()` | Serialisiert den Graphen als deterministischen Text, der sich mit einer Referenz vergleichen lässt. Format: Zeile `entry <label>`, je Label eine Zeile `label <label>`, je Kante eine Zeile `edge <von> -> <nach> <jump\|menu>`. | – | Text mit abschließendem Zeilenumbruch | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entry()` | – | – | – | – |
| `SortedSet<String> labels()` | – | – | – | – |
| `SortedSet<NarrativeFlowExtractor.Edge> edges()` | – | – | – | – |

## `NarrativeLintCli`

```text
final class NarrativeLintCli
```

Kommandozeilen-Einstieg des Narrative-Linters (`#4250`), genutzt vom Gradle-Task `checkNarrative`. Exitcodes: `0` ohne Fehler (Warnungen sind erlaubt), `1` mit mindestens einem Fehler, `2` bei Aufrufs- oder Lesefehlern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exitcode ohne Fehler. |
| `EXIT_ERRORS` | `int` | `1` | Exitcode bei mindestens einem Fehler. |
| `EXIT_USAGE` | `int` | `2` | Exitcode bei Aufrufs- oder Lesefehlern. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt den Linter aus und schreibt Diagnosen samt Zusammenfassung. | `args`: genau ein Argument: Projektverzeichnis<br>`out`: Ausgabe für Diagnosen und Zusammenfassung<br>`err`: Ausgabe für Aufrufs- und Lesefehler | Exitcode, siehe Klassenbeschreibung | – |
| `static void main(String[] args)` | Startpunkt für `java -cp … de.swfdtf.tools.NarrativeLintCli <projektverzeichnis>`. | `args`: Projektverzeichnis | – | – |

## `NarrativeLinter`

```text
final class NarrativeLinter
```

Erweiterbarer Narrative-Linter (`#4250`). Ein Lauf parst alle `.vjava`-Dateien eines Projekts einmal und führt danach die registrierten `Rule`s aus. Jede Regel liefert `Diagnostic`s mit Diagnosecode, Schweregrad und Fundstelle. Der Lauf gilt als fehlgeschlagen, sobald eine Diagnose den Schweregrad `Severity#ERROR` hat. Registrierte Codes: `NAR001` (unerreichbare Szene), `NAR002` (Sackgasse), `NAR003` (Zwangs-Loop ohne Ausgang), `NAR004_UNSAT_GUARD`, `NAR002_ORPHAN_FLAG` (`#4244`), `NAR005_EMPTY_CHOICE` und `NAR006_UNKNOWN_SPEAKER`. Weitere Codes bis `NAR020` entstehen durch zusätzliche `Rule`s, ohne Leerregeln zu erfinden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_EMPTY_CHOICE` | `String` | `"NAR005_EMPTY_CHOICE"` | Diagnosecode für eine leere Auswahlmöglichkeit. |
| `CODE_UNKNOWN_SPEAKER` | `String` | `"NAR006_UNKNOWN_SPEAKER"` | Diagnosecode für einen Sprecher, der in keiner Figurendefinition vorkommt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<NarrativeLinter.Rule> defaultRules()` | Liefert die Standardregeln des Linters. | – | unveränderliche Regelliste | – |
| `static NarrativeLinter.Report lint(Path projectRoot)` | Lintet ein Projekt mit den Standardregeln. | `projectRoot`: Projektwurzel | Bericht | – |
| `static NarrativeLinter.Report lint(Path projectRoot, List<NarrativeLinter.Rule> rules)` | Lintet ein Projekt mit den angegebenen Regeln. | `projectRoot`: Projektwurzel<br>`rules`: auszuführende Regeln | Bericht mit nach Datei, Zeile und Code sortierten Diagnosen | `UncheckedIOException`: bei Lesefehlern |

## `NarrativeLinter.Context`

```text
static final record NarrativeLinter.Context
```

Eingabe einer Regel: Projekt, geparste Skripte, Story-Graph und Einstiegsschlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectRoot` | `Path` | Projektwurzel |
| `scripts` | `List<VJavaAst.ScriptFileAst>` | geparste Skripte |
| `graph` | `StoryGraph` | aus den Skripten abgeleiteter Story-Graph |
| `entryKey` | `String` | Schlüssel des Einstiegslabels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Context(Path projectRoot, List<VJavaAst.ScriptFileAst> scripts, StoryGraph graph, String entryKey)` | Kopiert die Skriptliste defensiv. | `projectRoot`<br>`scripts`<br>`graph`<br>`entryKey` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path projectRoot()` | – | – | – | – |
| `List<VJavaAst.ScriptFileAst> scripts()` | – | – | – | – |
| `StoryGraph graph()` | – | – | – | – |
| `String entryKey()` | – | – | – | – |

## `NarrativeLinter.Diagnostic`

```text
static final record NarrativeLinter.Diagnostic
```

Eine Diagnose mit Fundstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode, z. B. `NAR003` |
| `severity` | `NarrativeLinter.Severity` | Schweregrad |
| `sourceFile` | `String` | Quelldatei (leer, wenn nicht zuordenbar) |
| `lineNumber` | `int` | 1-basierte Zeile (0, wenn nicht zuordenbar) |
| `message` | `String` | menschenlesbare Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, NarrativeLinter.Severity severity, String sourceFile, int lineNumber, String message)` | Prüft die Komponenten. | `code`<br>`severity`<br>`sourceFile`<br>`lineNumber`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `NarrativeLinter.Severity severity()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `NarrativeLinter.Report`

```text
static final record NarrativeLinter.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `diagnostics` | `List<NarrativeLinter.Diagnostic>` | sortierte Diagnosen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<NarrativeLinter.Diagnostic> diagnostics)` | Kopiert die Diagnoseliste defensiv. | `diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long count(NarrativeLinter.Severity severity)` | Anzahl der Diagnosen mit dem Schweregrad. | `severity`: Schweregrad | Anzahl | – |
| `boolean hasErrors()` | Gibt an, ob mindestens ein Fehler vorliegt. | – | `true` bei `Severity#ERROR` | – |
| `String summary()` | Zusammenfassung für Konsole und Gradle-Log. | – | eine Zeile mit Zählern je Schweregrad | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<NarrativeLinter.Diagnostic> diagnostics()` | – | – | – | – |

## `NarrativeLinter.Rule`

```text
static interface NarrativeLinter.Rule
```

Eine Lint-Regel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<NarrativeLinter.Diagnostic> check(NarrativeLinter.Context context)` | Prüft den Kontext. | `context`: Eingabe der Regel | gefundene Diagnosen (leer, wenn keine) | – |

## `NarrativeLinter.Severity`

```text
static final enum NarrativeLinter.Severity
```

Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler: lässt `checkNarrative` scheitern. |
| `WARNING` | Warnung: wird gemeldet, bricht den Lauf aber nicht ab. |
| `INFO` | Hinweis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeLinter.Severity[] values()` | – | – | – | – |
| `static NarrativeLinter.Severity valueOf(String name)` | – | `name` | – | – |

## `NarrativeScriptImporter`

```text
final class NarrativeScriptImporter
```

Gemeinsamer Import von Ink- und Yarn-Spinner-Skripten (`#5373`). Wählt nach Dateiendung: `.yarn` → `YarnImporter`, `.ink.json` (kompiliert) → `InkJsonTranspiler`, `.ink` (Quelltext) → `InkSourceTranslator`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeScriptImporter.Result importScript(String fileName, String source)` | Konvertiert eine Geschichte. | `fileName`: Dateiname mit Endung `.ink`, `.ink.json` oder `.yarn`<br>`source`: Dateiinhalt | Ergebnis | `IllegalArgumentException`: bei unbekannter Endung oder Strukturfehlern |

## `NarrativeScriptImporter.Result`

```text
static final record NarrativeScriptImporter.Result
```

Importergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugtes Skript |
| `warnings` | `List<String>` | nicht abbildbare Konstrukte (leer bei verlustfreiem Import) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, List<String> warnings)` | Kopiert die Warnungen. | `vjava`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void writeTo(Path target, String title)` | Schreibt ein lauffähiges Projekt. | `target`: Projektverzeichnis<br>`title`: Titel | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `NativeImageMetadataGenerator`

```text
final class NativeImageMetadataGenerator
```

Erzeugt GraalVM-`native-image`-Metadaten aus einem Smoke-Lauf (`#2846`), ohne GraalVM zu benötigen. Der Lauf (`NativeImageSmoke`) wird in einem eigenen Classloader ausgeführt, der jede geladene `de.swfdtf`-Klasse und jeden über ihn angeforderten Classpath-Ressourcenpfad aufzeichnet. Ergänzt werden statisch alle Klassen des vJava-Laufzeitpakets `de.swfdtf.parser`, die aus Java-Blöcken übersetzten Klassen und alle Ressourcen unter `de/swfdtf`. Die Block-Klassen muss ein Native-Image-Build zusätzlich als vorübersetzten Bytecode auf dem Classpath erhalten. Nicht erfasst: Zugriffe über JNI-Aufrufe aus nativem Code und Ressourcen über andere Classloader.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOCATION` | `String` | `"META-INF/native-image/de.swfdtf/kagayaki"` | Ablage relativ zum Ausgabeverzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeImageMetadataGenerator.Metadata generate(Path projectDir, Path outputDir)` | Führt den Smoke-Lauf aus und schreibt `reflect-config.json`, `jni-config.json`, `resource-config.json` und `reachability-metadata.json`. | `projectDir`: Projekt mit `.vjava`-Skripten<br>`outputDir`: Ausgabeverzeichnis | erfasste Metadaten | `IOException`: wenn der Smoke-Lauf fehlschlägt oder nicht geschrieben werden kann |
| `static SortedSet<String> runtimeClasses()` | Alle Klassen des vJava-Laufzeitpakets, statisch vom Classpath gelesen. | – | vollqualifizierte Namen | `IOException`: bei Lesefehlern |

## `NativeImageMetadataGenerator.Metadata`

```text
static final record NativeImageMetadataGenerator.Metadata
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `SortedSet<String>` | reflektiv registrierte Klassen |
| `jniClasses` | `SortedSet<String>` | Klassen mit `native`-Methoden |
| `resources` | `SortedSet<String>` | Ressourcenpfade |
| `directory` | `Path` | Verzeichnis der geschriebenen Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Metadata(SortedSet<String> classes, SortedSet<String> jniClasses, SortedSet<String> resources, Path directory)` | – | `classes`<br>`jniClasses`<br>`resources`<br>`directory` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SortedSet<String> classes()` | – | – | – | – |
| `SortedSet<String> jniClasses()` | – | – | – | – |
| `SortedSet<String> resources()` | – | – | – | – |
| `Path directory()` | – | – | – | – |

## `NativeImageSmoke`

```text
final class NativeImageSmoke
```

Begrenzter Headless-Smoke-Lauf eines Projekts für `NativeImageMetadataGenerator` (`#2846`): parsen, starten, Dialoge weiterschalten und jeweils die erste Menüoption wählen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void run(Path projectDir)` | Führt den Smoke-Lauf aus. | `projectDir`: Projektwurzel | – | – |
| `static void main(String[] args)` | CLI-Einstieg für einen Lauf in eigener JVM. | `args`: `<projektverzeichnis>` | – | – |

## `NoveltyPlaytestBot`

```text
final class NoveltyPlaytestBot
```

Playtest-Bot mit Neugier-Exploration per Novelty-Search (`#1412`). Der Bot wählt in jedem Schritt die Aktion, deren Folgezustand am seltensten besucht wurde; Gleichstände entscheidet der Zufall. Nach jedem Ende startet er neu am Anfangszustand. Zum Vergleich dient `randomWalk(Game, long, int, int)`, das gleichverteilt zufällige Aktionen wählt. Die Klasse prüft nur Zustandsmodelle; eine Anbindung an vJava-Projekte und Java-Minispiele folgt separat.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NoveltyPlaytestBot.Result noveltySearch(NoveltyPlaytestBot.Game game, long seed, int totalEndings, int maxSteps)` | Sucht Enden per Novelty-Search. | `game`: Spielmodell<br>`seed`: Startwert des Zufalls für Gleichstände<br>`totalEndings`: Anzahl der Enden, bei deren Fund der Lauf endet<br>`maxSteps`: Obergrenze der Schritte | Ergebnis des Laufs | – |
| `static NoveltyPlaytestBot.Result randomWalk(NoveltyPlaytestBot.Game game, long seed, int totalEndings, int maxSteps)` | Sucht Enden mit gleichverteilten Zufallsaktionen, zum Vergleich mit `noveltySearch`. | `game`: Spielmodell<br>`seed`: Startwert des Zufalls<br>`totalEndings`: Anzahl der Enden, bei deren Fund der Lauf endet<br>`maxSteps`: Obergrenze der Schritte | Ergebnis des Laufs | – |

## `NoveltyPlaytestBot.Game`

```text
static interface NoveltyPlaytestBot.Game
```

Zustandsmodell eines Spiels; Zustände sind als `long` kodiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long initialState()` | Anfangszustand jedes Durchlaufs. | – | kodierter Anfangszustand | – |
| `int actionCount()` | Anzahl der Aktionen in jedem Zustand. | – | Anzahl Aktionen, größer als 0 | – |
| `long apply(long state, int action)` | Folgezustand nach einer Aktion. | `state`: aktueller Zustand<br>`action`: Aktion im Bereich `[0, actionCount())` | Folgezustand | – |
| `boolean isEnding(long state)` | Prüft, ob ein Zustand ein Ende darstellt. | `state`: Zustand | `true` bei einem Ende | – |

## `NoveltyPlaytestBot.Result`

```text
static final record NoveltyPlaytestBot.Result
```

Ergebnis eines Testlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `steps` | `int` | Anzahl ausgeführter Schritte bis zum Abbruch |
| `endingsFound` | `int` | Anzahl verschiedener gefundener Enden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int steps, int endingsFound)` | – | `steps`<br>`endingsFound` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int steps()` | – | – | – | – |
| `int endingsFound()` | – | – | – | – |

## `NumericUnitQaCheck`

```text
final class NumericUnitQaCheck
```

Vergleicht Zahlen, Einheiten und Verneinungen zwischen Quelle und Übersetzung (`#2685`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(String source, String target)` | Vergleicht Zahlen, Einheiten und Verneinungen. | `source`: Quelltext<br>`target`: Übersetzung | `QA_NUMBER_MISMATCH`, `QA_UNIT_MISMATCH` (Fehler), `QA_NEGATION_MISMATCH` (Warnung) | – |

## `OfficialTemplateCatalog`

```text
final class OfficialTemplateCatalog
```

Katalog der offiziellen Vorlagen mit ihren Template-Manifest-v2-Deklarationen (`#3022`). Jede `ProjectTemplateGenerator.TemplateType` erhält Genre, DSL-Module, Input-Maps und Asset-Budgets; `materialize(ProjectTemplateGenerator.TemplateType, Path)` erzeugt die Vorlage samt `template.vjava.json`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOTAL_BUDGET` | `long` | `4194304` | Gesamtbudget je offizieller Vorlage (4 MiB; generierte Vorlagen liegen deutlich unter 2 MB). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TemplateManifest> all()` | Liefert die Manifeste aller offiziellen Vorlagen in Enum-Reihenfolge. | – | Manifeste | – |
| `static TemplateManifest manifestFor(ProjectTemplateGenerator.TemplateType type)` | Liefert das Manifest einer offiziellen Vorlage. | `type`: Vorlagentyp | Manifest v2 | – |
| `static Path materialize(ProjectTemplateGenerator.TemplateType type, Path targetDir)` | Erzeugt eine offizielle Vorlage in `targetDir` und schreibt ihr Manifest. | `type`: Vorlagentyp<br>`targetDir`: Zielverzeichnis | Projekt-Wurzel | `IOException`: bei Schreibfehlern |

## `OpenAlLoopbackMixdown`

```text
final class OpenAlLoopbackMixdown
```

Rendert Stimmen über das echte OpenAL-Backend ohne Audiogerät in einen Float-Puffer (`#3246`). Dafür dient die Erweiterung `ALC_SOFT_loopback`: der Mixer läuft deterministisch und schneller als Echtzeit, HRTF und Ausgangs-Limiter sind abgeschaltet, damit der Puffer den reinen Mixdown zeigt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHANNELS` | `int` | `2` | Kanalzahl des Mixdowns (Stereo). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSupported(int sampleRate)` | Prüft, ob die OpenAL-Bibliothek Loopback-Rendering mit Stereo-Float anbietet. | `sampleRate`: Abtastrate in Hz | `true` wenn `render` lauffähig ist | – |
| `static float[] render(List<OpenAlLoopbackMixdown.Voice> voices, int sampleRate, int frames)` | Rendert alle Stimmen gleichzeitig ab Zeitpunkt 0 und liefert den Stereo-Mixdown. | `voices`: Stimmen (mindestens eine)<br>`sampleRate`: Abtastrate in Hz<br>`frames`: Anzahl zu rendernder Frames (`> 0`) | interleaved Stereo-Samples (`frames * 2`) | `IllegalStateException`: wenn OpenAL kein Loopback-Rendering anbietet oder ein OpenAL-Fehler auftritt |

## `OpenAlLoopbackMixdown.Voice`

```text
static final record OpenAlLoopbackMixdown.Voice
```

Eine Mono-Stimme des Mixdowns.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `audio` | `AudioDecoder.DecodedAudio` | Quelle (mono, 16-Bit-PCM wird hochgeladen) |
| `gain` | `float` | Quellenlautstärke (&ge; 0) |
| `pan` | `float` | Stereoposition von `-1` (links) bis `1` (rechts) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Voice(AudioDecoder.DecodedAudio audio, float gain, float pan)` | Prüft Kanalzahl, Lautstärke und Panning. | `audio`<br>`gain`<br>`pan` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AudioDecoder.DecodedAudio audio()` | – | – | – | – |
| `float gain()` | – | – | – | – |
| `float pan()` | – | – | – | – |

## `PackagingAndDistributionServices`

```text
final class PackagingAndDistributionServices
```

Chapter 10 packaging, compression optimization, deterministic parallel \`.vpak\` building, Ed25519 signature verification, delta patching, content deduplication, ZIP-bomb / Zip-Slip safe extraction, target platform launcher generation, compliance/troubleshooting bundles, case/Windows filename portability validation, update manifest parsing, and build synchronization checks (`#0774`–`#0780`, `#0782`–`#0821`, `#0825`–`#0849`).

## `PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils`

```text
static final class PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils
```

Content-addressable asset deduplication helper (`#0789`) and deterministic/streaming VPAK utilities (`#0774`, `#0775`, `#0779`, `#0780`, `#0800`, `#0801`, `#0815`, `#0828`, `#0829`, `#0842`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArchiveSecurityAndPerfUtils()` | Creates an `ArchiveSecurityAndPerfUtils`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isPreCompressedMedia(String relativePath)` | Returns whether an asset format is already compressed so archivers use Store mode (`#0774`). | `relativePath`: archive path | `true` for PNG/OGG/JPEG/WEBP media | – |
| `static byte[] readFileRangeStreaming(Path file, long offset, int length)` | Reads a specific byte range from disk via `FileChannel` without buffering the whole file (`#0775`, `#0829`). | `file`: source file path<br>`offset`: byte start offset (`>= 0`)<br>`length`: byte count to read (`>= 0`) | exact read bytes | `IOException`: if read fails |
| `static PackagingAndDistributionServices.PackagingReport analyzeAndCompressParallel(Map<String, byte[]> filesByPath, Set<String> excludedPaths, int threadCount)` | Compresses entries in parallel over `threadCount` workers keeping deterministic sorted TOC order and zeroed timestamps, returning bit-identical output SHA-256 across runs (`#0779`, `#0800`, `#0807`, `#0811`, `#0816`). | `filesByPath`: sorted/arbitrary map of relative path -&gt; raw bytes<br>`excludedPaths`: optional unused paths omitted from release pack (`#0811`)<br>`threadCount`: worker threads (`>= 1`) | `PackagingReport` summary | `IOException`: if parallel compression fails |
| `static Map<String, String> buildContentDeduplicationIndex(Map<String, byte[]> logicalFiles)` | Deduplicates identical asset byte payloads via SHA-256 content-addressable storage while preserving all logical archive path bindings (`#0789`). | `logicalFiles`: map of logical path -&gt; raw bytes | map of logical path -&gt; shared SHA-256 content hash | – |
| `static Map<String, byte[]> applyDeltaPatch(Map<String, byte[]> currentEntries, String actualBaseSha, PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle patch)` | Applies a `DeltaPatchBundle` strictly verifying base SHA-256 before mutating entries (`#0780`). | `currentEntries`: existing base archive map<br>`actualBaseSha`: computed SHA-256 hex digest of base archive<br>`patch`: patch delta bundle | patched sorted entry map | – |
| `static KeyPair generateEd25519KeyPair()` | Generates a Java 21 native `Ed25519` signing keypair (`#0815`). | – | `KeyPair` using Ed25519 | – |
| `static byte[] signEd25519(byte[] data, PrivateKey privateKey)` | Signs arbitrary archive bytes with Ed25519 (`#0815`). | `data`: archive bytes<br>`privateKey`: signing key | Ed25519 signature bytes | – |
| `static void verifyEd25519OrThrow(byte[] data, byte[] signature, PublicKey publicKey)` | Verifies archive Ed25519 signature, throwing `SecurityException` on tampering (`#0815`). | `data`: archive bytes<br>`signature`: signature bytes<br>`publicKey`: verification public key | – | – |
| `static List<Path> extractZipSafely(Path zipPath, Path targetDir, long maxUncompressedBytes, PackagingAndDistributionServices.ExtractionProgressListener listener)` | Extracts ZIP project/mod template enforcing Zip-Slip protection (`#0801`), ZIP bomb byte limit (`#0842`), and optional progress callback (`#0828`). | `zipPath`: input ZIP archive<br>`targetDir`: destination directory<br>`maxUncompressedBytes`: bomb limit across all entries before allocation<br>`listener`: optional extraction progress callback | list of extracted target files | `IOException`: if archive exceeds limits, escapes destination, or I/O fails |
| `static String sha256Hex(byte[] bytes)` | Computes lowercase SHA-256 hex digest. | `bytes`: payload bytes | 64-char SHA-256 hex string | – |

## `PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle`

```text
static final record PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle
```

Delta manifest pairing base archive SHA-256 against changed/deleted entry lists (`#0780`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseArchiveSha256` | `String` | required SHA-256 hex digest of v1.0.0 base archive |
| `updatedPayloads` | `Map<String, byte[]>` | changed or added entries map |
| `deletedPaths` | `List<String>` | removed entry paths |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeltaPatchBundle(String baseArchiveSha256, Map<String, byte[]> updatedPayloads, List<String> deletedPaths)` | – | `baseArchiveSha256`<br>`updatedPayloads`<br>`deletedPaths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String baseArchiveSha256()` | – | – | – | – |
| `Map<String, byte[]> updatedPayloads()` | – | – | – | – |
| `List<String> deletedPaths()` | – | – | – | – |

## `PackagingAndDistributionServices.ExtractionProgressListener`

```text
static interface PackagingAndDistributionServices.ExtractionProgressListener
```

Extraction progress listener callback (`#0828`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onEntryProgress(int currentEntry, int totalEntries, String fileName)` | Invoked before extracting each archive entry. | `currentEntry`: 1-based current index<br>`totalEntries`: total entry count<br>`fileName`: normalized entry path | – | – |

## `PackagingAndDistributionServices.LauncherAndComplianceGenerator`

```text
static final class PackagingAndDistributionServices.LauncherAndComplianceGenerator
```

Generates OS-tuned launcher scripts, third-party legal attributions, troubleshooting HTML, store/build manifests, GitHub Actions CI YAML, and crash reports (`#0777`, `#0782`, `#0786`, `#0788`, `#0803`–`#0805`, `#0809`, `#0818`, `#0821`, `#0826`, `#0837`, `#0841`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LauncherAndComplianceGenerator()` | Creates a `LauncherAndComplianceGenerator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String buildUnixLauncherScript(int maxHeapMb, boolean enablePerfOverlay)` | Generates POSIX shell launcher script with Java &gt;= 21 guard, G1GC tuning, optional macOS `-XstartOnFirstThread`, optional `--perf-overlay`, and `"$@"` arg passthrough (`#0777`, `#0803`, `#0809`, `#0821`, `#0841`). | `maxHeapMb`: configured `-Xmx` size in MiB<br>`enablePerfOverlay`: default perf overlay toggle | bash script string | – |
| `static String buildWindowsBatchLauncher(int maxHeapMb)` | Generates Windows batch launcher with `%*` passthrough and G1GC flags (`#0777`, `#0821`). | `maxHeapMb`: configured max heap in MiB | batch script content | – |
| `static String buildThirdPartyNoticeText(String projectTitle)` | Generates third-party open-source `NOTICE.txt` synchronizing versions from `build.gradle` (`#0782`, `#0837`). | `projectTitle`: project display name | formatted attribution notice | – |
| `static String buildOfflineTroubleshootingHtml(String gameTitle)` | Builds offline diagnostic `TROUBLESHOOTING.html` containing zero network/telemetry links (`#0805`). | `gameTitle`: title of exported game | self-contained HTML help page | – |
| `static String buildStoreManifestJson(Path projectDir, String title, String defaultLang)` | Generates `store_manifest.json` deriving supported languages from `tl/` and default language (`#0826`). | `projectDir`: root directory<br>`title`: project title<br>`defaultLang`: base language | formatted JSON manifest | `IOException`: if directory read fails |
| `static Path writeCrashReport(Path targetDir, String engineVersion, String gitCommit, Throwable failure)` | Writes standalone crash report file containing EngineVersion, OS, Java version, and stacktrace (`#0786`, `#0818`). | `targetDir`: output folder<br>`engineVersion`: KAGAYAKI version<br>`gitCommit`: commit hash (nullable)<br>`failure`: captured exception | written report file path | `IOException`: if writing fails |
| `static String buildStarterGithubActionsWorkflow()` | Generates starter GitHub Actions CI workflow YAML for automated linting &amp; Gradle checks (`#0788`). | – | YAML workflow content | – |

## `PackagingAndDistributionServices.PackagingReport`

```text
static final record PackagingAndDistributionServices.PackagingReport
```

Packaging throughput and media size summary (`#0807`, `#0816`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rawBytes` | `long` | total uncompressed bytes |
| `compressedBytes` | `long` | total packed payload bytes |
| `elapsedMs` | `long` | wall-clock duration in milliseconds |
| `topLargestPaths` | `List<String>` | top-10 largest relative entry paths |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PackagingReport(long rawBytes, long compressedBytes, long elapsedMs, List<String> topLargestPaths)` | – | `rawBytes`<br>`compressedBytes`<br>`elapsedMs`<br>`topLargestPaths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double compressionRatio()` | Computes compression ratio in `[0, 1]` (lower = smaller output). | – | compressed / raw ratio | – |
| `double throughputMbPerSec()` | Computes throughput in MiB/s. | – | packaging throughput | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long rawBytes()` | – | – | – | – |
| `long compressedBytes()` | – | – | – | – |
| `long elapsedMs()` | – | – | – | – |
| `List<String> topLargestPaths()` | – | – | – | – |

## `PackagingAndDistributionServices.PlatformTarget`

```text
static final enum PackagingAndDistributionServices.PlatformTarget
```

Target OS distribution filter trimming unused native libraries (`#0776`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS_ONLY` | macOS Intel + ARM64 only. |
| `WINDOWS_ONLY` | Windows x64 + ARM64 only. |
| `LINUX_ONLY` | Linux x64 + ARM64 only. |
| `ALL_DESKTOP` | All desktop OSes combined. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PackagingAndDistributionServices.PlatformTarget[] values()` | – | – | – | – |
| `static PackagingAndDistributionServices.PlatformTarget valueOf(String name)` | – | `name` | – | – |
| `boolean includesClassifier(String classifier)` | Returns whether a dependency native classifier should be bundled for this target (`#0776`). | `classifier`: e.g. `"natives-windows"` | `true` if needed | – |

## `PackagingAndDistributionServices.PortabilityAndReleaseValidator`

```text
static final class PackagingAndDistributionServices.PortabilityAndReleaseValidator
```

Cross-platform filename/portability checks, lockfile concurrency protection, isolated Studio temp build dirs, Git release-notes formatter, update manifest parser, demo edition filter, and `build.gradle` version &amp; LWJGL native sync verification (`#0790`, `#0792`, `#0795`, `#0802`, `#0819`, `#0820`, `#0825`, `#0832`, `#0834`–`#0836`, `#0843`, `#0844`, `#0846`, `#0849`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortabilityAndReleaseValidator()` | Creates a `PortabilityAndReleaseValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<FileChannel> tryAcquireSaveDirLock(Path lockFile)` | Acquires exclusive project lockfile protecting `saves/` against dual-instance writes (`#0790`). | `lockFile`: target lockfile path | opened channel holding exclusive `FileLock` if free, empty if already locked | `IOException`: if opening lockfile fails |
| `static Path allocateIsolatedBuildDir(Path baseTempDir, String projectName)` | Returns unique isolated temporary compile/workspace path preventing multi-instance collision (`#0846`). | `baseTempDir`: base temp dir<br>`projectName`: project key | normalized isolated path containing PID &amp; UUID suffix | – |
| `static List<String> auditCrossPlatformFilenames(List<String> referencedPaths, Set<String> actualDiskPaths)` | Detects case-sensitive path mismatches between referenced paths and physical disk files (`#0835`) plus Windows reserved filenames (`#0836`). | `referencedPaths`: logical paths referenced by scripts<br>`actualDiskPaths`: actual relative file paths on filesystem | list of portability error strings | – |
| `static void assertSafeExportOutputDir(Path projectRoot, Path outputDir)` | Prevents recursive export directly into project root except inside `projectRoot/dist/` (`#0820`). | `projectRoot`: normalized project dir<br>`outputDir`: normalized export dir | – | – |
| `static boolean verifyExportedPackage(Path distDir)` | Verifies exported standalone `dist/` directory integrity (\`game.vpak\`, launchers, POSIX exec flag) (`#0795`, `#0802`, `#0832`). | `distDir`: distribution output folder | true if required artifacts exist and archive opens cleanly | `IOException`: if reading archive fails |
| `static List<String> auditBuildGradleSync(String buildGradleText, String expectedVersion)` | Checks build.gradle for exact project version and all 6 LWJGL native module lines (`#0825`, `#0849`). | `buildGradleText`: full `build.gradle` content<br>`expectedVersion`: expected project version of `build.gradle` | list of missing checks (empty when fully synced) | – |
| `static String formatReleaseNotesFromCommits(List<String> commitSubjects)` | Groups commit subject lines into structured Release Notes sections (`feat:`, `fix:`, `docs:`) (`#0843`). | `commitSubjects`: raw commit subject lines | Markdown release notes string | – |
| `static Optional<String> checkUpdateManifestOfflineSafe(String manifestJson, String currentVersion)` | Parses optional offline-safe auto-updater JSON manifest without performing network I/O (`#0844`). | `manifestJson`: raw JSON or null/blank if offline<br>`currentVersion`: running game version | newer version tag if explicitly present and strictly higher | – |
| `static List<String> filterDemoEditionPaths(List<String> allPaths, Set<String> allowedChapters)` | Filters paths for \`--edition=demo\` builds keeping only allowed demo chapters (`#0792`). | `allPaths`: all archive paths<br>`allowedChapters`: demo chapter filename tokens | kept archive paths | – |
| `static List<Path> upgradeLegacyProjectWithBackups(Path projectRoot, Map<String, String> missingScreens)` | Upgrades legacy project folder backing up existing scripts cleanly before adding missing screens (`#0834`). | `projectRoot`: project root<br>`missingScreens`: map of relative screen path -&gt; default content to create if absent | list of newly created or backed-up files | `IOException`: if filesystem update fails |
| `static Set<String> listRelativeFiles(Path rootDir)` | Recursively collects regular file relative paths inside `rootDir` safely (`#0813`). | `rootDir`: project root directory | sorted set of Unix relative paths | `IOException`: if tree walk fails |

## `PaletteExtractor`

```text
final class PaletteExtractor
```

Dominante 5-Farben-Palette per Median-Cut und Ähnlichkeitssuche in OKLab (`#1283`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COLORS` | `int` | `5` | Farben je Palette. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> extract(PngImageCodec.Image image)` | Extrahiert die Palette aus den deckenden Pixeln, häufigste Farbe zuerst. | `image`: Bild | bis zu `{@value #COLORS}` Farben `#rrggbb` | – |
| `static double[] oklab(String hex)` | OKLab-Koordinaten einer Farbe. | `hex`: `#rrggbb` | L, a, b | – |
| `static List<String> rank(List<String> reference, Map<String, List<String>> candidates)` | Sortiert Kandidaten nach farblicher Nähe zur Referenz. | `reference`: Referenzpalette<br>`candidates`: Pfad zu Palette | Pfade, ähnlichste zuerst | – |
| `static void exportCharacter(Path file, String id, String displayName, List<String> palette)` | Schreibt die Palette als `Character`-Definition: erste Farbe als `color`, zweite als `outline_color`, alle Swatches als Kommentar. | `file`: Zielskript<br>`id`: Charakter-ID<br>`displayName`: Anzeigename<br>`palette`: Palette (nicht leer) | – | `IOException`: bei Schreibfehlern |

## `ParallelLocAudit`

```text
final class ParallelLocAudit
```

Prüft Übersetzungsdateien aller Sprachen parallel auf virtuellen Threads (`#2739`): leere Übersetzungen und verlorene Tags oder Platzhalter. Unveränderte Dateien (gleicher Hash) werden nicht erneut geprüft.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParallelLocAudit()` | Neue Prüfung mit leerem Cache. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ParallelLocAudit.Finding> audit(Path root)` | Prüft alle `.vjava`-Dateien eines Ordners, typisch `tl/`. | `root`: Ordner | Befunde in Dateireihenfolge | `IOException`: bei Lesefehlern |
| `int checkedFiles()` | Beim letzten Lauf wirklich geprüfte Dateien. | – | Anzahl | – |

## `ParallelLocAudit.Finding`

```text
static final record ParallelLocAudit.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Datei |
| `line` | `int` | Zeile ab 1 |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(Path file, int line, String message)` | – | `file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ParticleEditorPanel`

```text
final class ParticleEditorPanel
```

Modell des Partikel-Editors mit Modul-Stack (`#4844`): Module hinzufügen, umordnen, entfernen und parametrieren. Parameteränderungen wirken auf eine laufende Vorschau-Instanz in `VfxWorld`, ohne den Effekt neu zu starten. Für Parameter mit Live-Setter (`SPAWN_RATE.rate` über `setSpawnRate`, `INIT_COLOR.color` über `setTint`) geschieht das direkt; alle anderen Parameter melden `Applied#restartRequired()`, weil der Simulationsstand sonst nicht konsistent wäre. Die Reihenfolge der Stufen `SPAWN → INIT → UPDATE → RENDER` wird bei jeder Änderung geprüft. Noch nicht eingebaut: die grafische Studio-Ansicht. Dieses Modell ist die Grundlage für ein Panel mit Kurven-Editoren.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIVE_BUDGET_MILLIS` | `double` | `50.0` | Schwelle, unterhalb derer eine Parameteränderung als sofort wirksam gilt (Millisekunden). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleEditorPanel(VfxWorld world, EmitterAsset initial, long seed)` | Erzeugt das Panel und startet eine Vorschau-Instanz des Effekts. | `world`: CPU-Laufzeit für die Vorschau<br>`initial`: Ausgangs-Emitter<br>`seed`: Zufallsstartwert der Vorschau | `NullPointerException`: bei fehlenden Argumenten<br>`IllegalArgumentException`: bei ungültiger Stufenreihenfolge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int previewHandle()` | Liefert das Handle der Vorschau-Instanz. | – | Instanz-Handle | – |
| `List<VfxModule> modules()` | Liefert die aktuelle Modulliste in Stack-Reihenfolge. | – | unveränderliche Kopie | – |
| `int addModule(VfxModuleType type)` | Fügt ein Modul mit Standardparametern ein, nach allen Modulen gleicher oder früherer Stufe. | `type`: Modultyp | Index des eingefügten Moduls | – |
| `void removeModule(int index)` | Entfernt ein Modul. | `index`: Index im Stack | – | – |
| `void moveModule(int from, int to)` | Verschiebt ein Modul. Die Stufenreihenfolge muss danach gültig bleiben. | `from`: Quellindex<br>`to`: Zielindex | – | `IllegalArgumentException`: wenn die Stufenreihenfolge verletzt würde |
| `ParticleEditorPanel.Applied setParam(int index, String name, VfxParam value)` | Setzt einen Parameter eines Moduls und wendet ihn auf die laufende Vorschau an, wenn ein Live-Setter existiert. | `index`: Modulindex<br>`name`: Parametername<br>`value`: neuer Wert | Ergebnis mit Dauer der Anwendung | `IllegalArgumentException`: bei unbekanntem Parameter oder Typfehler |
| `EmitterAsset asset()` | Liefert den Emitter mit dem aktuellen Modul-Stack, etwa zum Speichern als `.kagvfx`. | – | neuer Emitter-Wert mit gleichem Kopf | – |

## `ParticleEditorPanel.Applied`

```text
static final record ParticleEditorPanel.Applied
```

Ergebnis einer Parameteränderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `liveApplied` | `boolean` | `true`, wenn die Änderung auf die laufende Vorschau angewendet wurde |
| `restartRequired` | `boolean` | `true`, wenn der Parameter nur über einen Neustart wirkt |
| `nanos` | `long` | Dauer der Anwendung in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Applied(boolean liveApplied, boolean restartRequired, long nanos)` | – | `liveApplied`<br>`restartRequired`<br>`nanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean liveApplied()` | – | – | – | – |
| `boolean restartRequired()` | – | – | – | – |
| `long nanos()` | – | – | – | – |

## `ParticlePresets`

```text
final class ParticlePresets
```

Mitgelieferte Partikel-Presets für den Editor (`#1328`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EmitterAsset snowGentle()` | Sanfter Schneefall. | – | Emitter `snow_gentle` | – |

## `PatchChainPlanner`

```text
final class PatchChainPlanner
```

Berechnet im Updater den Download-kleinsten Weg durch verfügbare `.vpatch`-Kanten (`#2843`). Jede Kante beschreibt einen Patch von einer Version zur nächsten bzw. direkt zu einer späteren Version (zusammengefasster Direkt-Patch). Die Kosten einer Kante sind ihre Download-Größe in Bytes. Der Algorithmus ist Dijkstra mit deterministischer Tie-Break-Reihenfolge (weniger Schritte, dann Versionsname). Ein Direkt-Patch wird gewählt, wenn er billiger ist als jede Kette über Zwischenversionen; das Zusammensetzen der Patch-Bytes selbst übernimmt `VpakDeltaPatcher` und ist hier nicht enthalten. Zustandslos und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<PatchChainPlanner.Plan> plan(Collection<PatchChainPlanner.Edge> edges, String from, String to)` | Sucht den Pfad mit minimaler Gesamtgröße von `from` nach `to`. | `edges`: verfügbare Patch-Kanten<br>`from`: installierte Version<br>`to`: Zielversion | bester Pfad oder leer, wenn keiner existiert | `ArithmeticException`: wenn die Summe der Kosten einen `long` überläuft |

## `PatchChainPlanner.Edge`

```text
static final record PatchChainPlanner.Edge
```

Gerichtete Patch-Kante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Ausgangsversion |
| `to` | `String` | Zielversion |
| `bytes` | `long` | Download-Größe des Patches in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, long bytes)` | Validiert die Kante. | `from`<br>`to`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `long bytes()` | – | – | – | – |

## `PatchChainPlanner.Plan`

```text
static final record PatchChainPlanner.Plan
```

Gefundener Patch-Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `versions` | `List<String>` | Versionen entlang des Pfads, Start zuerst |
| `totalBytes` | `long` | Summe der Download-Größen aller Kanten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(List<String> versions, long totalBytes)` | Erzeugt einen unveränderlichen Plan. | `versions`<br>`totalBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int hops()` | Anzahl der anzuwendenden Patches. | – | Anzahl der Kanten im Pfad | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> versions()` | – | – | – | – |
| `long totalBytes()` | – | – | – | – |

## `PerformanceBenchmarkRunner`

```text
final class PerformanceBenchmarkRunner
```

Deterministic micro-benchmark runner measuring core KAGAYAKI subsystem throughput for regression tracking and generating `docs/BENCHMARKS.md` (`#0947`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PerformanceBenchmarkRunner()` | Creates a new `PerformanceBenchmarkRunner`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PerformanceBenchmarkRunner.BenchmarkSuiteReport runAll()` | Executes all reproducible KAGAYAKI micro-benchmarks and returns the structured report. | – | measured `BenchmarkSuiteReport` | – |
| `String formatMarkdown(PerformanceBenchmarkRunner.BenchmarkSuiteReport report)` | Formats a `BenchmarkSuiteReport` into Markdown suitable for `docs/BENCHMARKS.md`. | `report`: benchmark report to format (must not be `null`) | formatted Markdown report | – |
| `void writeMarkdown(Path outputPath, PerformanceBenchmarkRunner.BenchmarkSuiteReport report)` | Writes the formatted benchmark Markdown report to `outputPath`. | `outputPath`: target Markdown file path (must not be `null`)<br>`report`: benchmark suite report (must not be `null`) | – | `IOException`: if creating directories or writing fails |
| `static void main(String[] args)` | CLI entrypoint executing benchmarks and writing `docs/BENCHMARKS.md` (or a custom path). | `args`: optional first argument overriding destination Markdown file path | – | `IOException`: if writing the report fails |

## `PerformanceBenchmarkRunner.BenchmarkMetric`

```text
static final record PerformanceBenchmarkRunner.BenchmarkMetric
```

Single measured benchmark metric entry.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | descriptive benchmark identifier |
| `iterations` | `int` | measured loop count |
| `totalNanos` | `long` | total elapsed nanoseconds over the measured iterations |
| `avgMicros` | `double` | average latency per iteration in microseconds |
| `opsPerSecond` | `double` | throughput in operations per second |
| `notes` | `String` | workload context description |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BenchmarkMetric(String name, int iterations, long totalNanos, double avgMicros, double opsPerSecond, String notes)` | Validates non-negative counts and finite timings. | `name`<br>`iterations`<br>`totalNanos`<br>`avgMicros`<br>`opsPerSecond`<br>`notes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int iterations()` | – | – | – | – |
| `long totalNanos()` | – | – | – | – |
| `double avgMicros()` | – | – | – | – |
| `double opsPerSecond()` | – | – | – | – |
| `String notes()` | – | – | – | – |

## `PerformanceBenchmarkRunner.BenchmarkSuiteReport`

```text
static final record PerformanceBenchmarkRunner.BenchmarkSuiteReport
```

Aggregated benchmark suite execution report with host environment metadata.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `engineVersion` | `String` | KAGAYAKI engine version string |
| `javaVersion` | `String` | JVM runtime version |
| `osName` | `String` | operating system name |
| `osArch` | `String` | processor architecture |
| `metrics` | `List<PerformanceBenchmarkRunner.BenchmarkMetric>` | ordered immutable list of benchmark metrics |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BenchmarkSuiteReport(String engineVersion, String javaVersion, String osName, String osArch, List<PerformanceBenchmarkRunner.BenchmarkMetric> metrics)` | Enforces non-null metadata and immutable metric list. | `engineVersion`<br>`javaVersion`<br>`osName`<br>`osArch`<br>`metrics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String engineVersion()` | – | – | – | – |
| `String javaVersion()` | – | – | – | – |
| `String osName()` | – | – | – | – |
| `String osArch()` | – | – | – | – |
| `List<PerformanceBenchmarkRunner.BenchmarkMetric> metrics()` | – | – | – | – |

## `PerformanceBudgetGate`

```text
final class PerformanceBudgetGate
```

CI-Performance-Budget-Gate (`#3232`, Messbasis `#3231`): liest das JMH-JSON-Profil (`./gradlew jmh`), vergleicht jede Messung mit einer gespeicherten Baseline und markiert Einbrüche über `DEFAULT_THRESHOLD_PERCENT` Prozent als Fehler (Exit-Code `EXIT_REGRESSION`). Verglichen werden die Primärmetrik (Zeit je Operation bzw. Durchsatz, Richtung je nach JMH-Modus) und, falls in der Baseline vorhanden, die Allokationsrate `gc.alloc.rate.norm` (Bytes je Operation; Wachstum um mehr als die Schwelle und mehr als `ALLOCATION_NOISE_FLOOR_BYTES`). Fehlt eine Baseline-Messung im aktuellen Profil, schlägt das Gate ebenfalls fehl. Eine Baseline gilt nur für die Umgebung, auf der sie aufgenommen wurde (`environment()`); bei abweichender Umgebung wird der Vergleich ohne Fehler übersprungen, außer `strict` ist gesetzt. Die „Varianz“ eines Profils ist die relative Standardabweichung (Variationskoeffizient in Prozent) der Iterationsmesswerte über alle Forks; `varianceViolations(List, double)` prüft sie gegen `MAX_VARIANCE_PERCENT`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASELINE_SCHEMA` | `String` | `"kagayaki.perf-baseline/v1"` | Kennung des Baseline-Formats. |
| `DEFAULT_THRESHOLD_PERCENT` | `double` | `5.0` | Standard-Schwelle für Regressionen in Prozent. |
| `MAX_VARIANCE_PERCENT` | `double` | `3.0` | Höchste zulässige relative Standardabweichung eines Profils in Prozent. |
| `ALLOCATION_NOISE_FLOOR_BYTES` | `double` | `1024.0` | Absoluter Mindestzuwachs in Bytes je Operation, ab dem eine Allokationsregression zählt (die gemessene Rate schwankt bei kleinen Allokationen um mehrere hundert Bytes, ohne dass sich der Code geändert hat). |
| `EXIT_REGRESSION` | `int` | `2` | Exit-Code: Regression oder Varianzverletzung. |
| `EXIT_USAGE` | `int` | `1` | Exit-Code: falsche Aufrufargumente oder unlesbare Dateien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String environment()` | Beschreibt die laufende Umgebung für Baselines. | – | `os.name/os.arch/<Kerne> cores/java <Feature-Version>` | – |
| `static List<PerformanceBudgetGate.Measurement> parseJmh(String json)` | Liest ein JMH-JSON-Profil. | `json`: Inhalt von `-rf json` | Messungen in Dateireihenfolge | `IllegalArgumentException`: wenn das JSON kein JMH-Profil ist |
| `static List<PerformanceBudgetGate.Measurement> parseJmh(Path file)` | Liest ein JMH-JSON-Profil aus einer Datei. | `file`: Profildatei | Messungen | `IOException`: bei Lesefehlern |
| `static List<String> varianceViolations(List<PerformanceBudgetGate.Measurement> measurements, double maxPercent)` | Liefert alle Messungen, deren relative Standardabweichung die Grenze erreicht oder überschreitet. | `measurements`: Messungen<br>`maxPercent`: Grenze in Prozent | lesbare Meldungen (leer = alle unter der Grenze) | – |
| `static String baselineJson(List<PerformanceBudgetGate.Measurement> measurements, String environment, double thresholdPercent)` | Erzeugt das JSON einer Baseline aus einem Profil. | `measurements`: Messungen<br>`environment`: Aufnahmeumgebung<br>`thresholdPercent`: Schwelle in Prozent | JSON-Text | – |
| `static PerformanceBudgetGate.Baseline parseBaseline(String json)` | Liest eine Baseline. | `json`: Baseline-JSON | Baseline | `IllegalArgumentException`: bei falschem Schema |
| `static PerformanceBudgetGate.Verdict compare(List<PerformanceBudgetGate.Measurement> current, PerformanceBudgetGate.Baseline baseline, String environment, boolean strict)` | Vergleicht ein Profil mit der Baseline. | `current`: aktuelle Messungen<br>`baseline`: Baseline<br>`environment`: aktuelle Umgebung (siehe `environment()`)<br>`strict`: `true`: auch bei fremder Umgebung vergleichen | Urteil | – |
| `static String describe(PerformanceBudgetGate.Verdict verdict)` | Formatiert ein Urteil für die Konsole. | `verdict`: Urteil | mehrzeiliger Bericht | – |
| `static int runCli(String[] args, PrintStream out)` | Kommandozeile: `compare <profil.json> <baseline.json> [--strict]`, `update <profil.json> <baseline.json>` oder `variance <profil.json>`. | `args`: Argumente<br>`out`: Ausgabe | Exit-Code (`0`, `EXIT_USAGE` oder `EXIT_REGRESSION`) | – |
| `static void main(String[] args)` | Einstiegspunkt für Gradle (`perfGate`). | `args`: siehe `runCli(String[], PrintStream)` | – | – |

## `PerformanceBudgetGate.Baseline`

```text
static final record PerformanceBudgetGate.Baseline
```

Gespeicherte Baseline.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `environment` | `String` | Aufnahmeumgebung |
| `thresholdPercent` | `double` | Regressionsschwelle in Prozent |
| `entries` | `SortedMap<String, PerformanceBudgetGate.Measurement>` | Messwerte je Benchmark-Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Baseline(String environment, double thresholdPercent, SortedMap<String, PerformanceBudgetGate.Measurement> entries)` | Kopiert die Einträge unveränderlich. | `environment`<br>`thresholdPercent`<br>`entries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String environment()` | – | – | – | – |
| `double thresholdPercent()` | – | – | – | – |
| `SortedMap<String, PerformanceBudgetGate.Measurement> entries()` | – | – | – | – |

## `PerformanceBudgetGate.Finding`

```text
static final record PerformanceBudgetGate.Finding
```

Befund zu einer Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `benchmark` | `String` | Benchmark-Name |
| `status` | `PerformanceBudgetGate.Status` | Ergebnis |
| `baselineScore` | `double` | Baseline-Wert |
| `currentScore` | `double` | aktueller Wert (`Double#NaN` bei `Status#MISSING`) |
| `regressionPercent` | `double` | Verschlechterung in Prozent (negativ = besser) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String benchmark, PerformanceBudgetGate.Status status, double baselineScore, double currentScore, double regressionPercent)` | – | `benchmark`<br>`status`<br>`baselineScore`<br>`currentScore`<br>`regressionPercent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean failing()` | Gibt an, ob der Befund das Gate fehlschlagen lässt. | – | `true` bei Regression, Allokationsregression oder fehlender Messung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String benchmark()` | – | – | – | – |
| `PerformanceBudgetGate.Status status()` | – | – | – | – |
| `double baselineScore()` | – | – | – | – |
| `double currentScore()` | – | – | – | – |
| `double regressionPercent()` | – | – | – | – |

## `PerformanceBudgetGate.Measurement`

```text
static final record PerformanceBudgetGate.Measurement
```

Eine Messung aus dem JMH-Profil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `benchmark` | `String` | vollqualifizierter Benchmark-Name |
| `mode` | `String` | JMH-Modus (`avgt`, `thrpt`, `sample`, `ss`) |
| `unit` | `String` | Einheit der Primärmetrik |
| `score` | `double` | Mittelwert der Primärmetrik |
| `relativeStdDevPercent` | `double` | relative Standardabweichung der Iterationswerte in Prozent |
| `allocBytesPerOp` | `double` | Allokation in Bytes je Operation oder `Double#NaN` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Measurement(String benchmark, String mode, String unit, double score, double relativeStdDevPercent, double allocBytesPerOp)` | Prüft Pflichtfelder. | `benchmark`<br>`mode`<br>`unit`<br>`score`<br>`relativeStdDevPercent`<br>`allocBytesPerOp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean higherIsBetter()` | Gibt an, ob ein höherer Wert besser ist. | – | `true` bei Durchsatz-Modi | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String benchmark()` | – | – | – | – |
| `String mode()` | – | – | – | – |
| `String unit()` | – | – | – | – |
| `double score()` | – | – | – | – |
| `double relativeStdDevPercent()` | – | – | – | – |
| `double allocBytesPerOp()` | – | – | – | – |

## `PerformanceBudgetGate.Status`

```text
static final enum PerformanceBudgetGate.Status
```

Ergebnis eines Einzelvergleichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Innerhalb des Budgets. |
| `IMPROVED` | Schneller als die Baseline (informativ). |
| `REGRESSION` | Zeit/Durchsatz verschlechtert sich um mehr als die Schwelle. |
| `ALLOCATION_REGRESSION` | Allokationsrate wächst um mehr als die Schwelle. |
| `MISSING` | Benchmark der Baseline fehlt im Profil. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PerformanceBudgetGate.Status[] values()` | – | – | – | – |
| `static PerformanceBudgetGate.Status valueOf(String name)` | – | `name` | – | – |

## `PerformanceBudgetGate.Verdict`

```text
static final record PerformanceBudgetGate.Verdict
```

Gesamturteil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `findings` | `List<PerformanceBudgetGate.Finding>` | Befunde je Baseline-Eintrag |
| `skipped` | `boolean` | `true`, wenn der Vergleich wegen fremder Umgebung übersprungen wurde |
| `note` | `String` | Hinweistext bei `skipped`, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Verdict(List<PerformanceBudgetGate.Finding> findings, boolean skipped, String note)` | Kopiert die Befunde unveränderlich. | `findings`<br>`skipped`<br>`note` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Gibt an, ob das Gate besteht. | – | `true`, wenn übersprungen oder kein Befund fehlschlägt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<PerformanceBudgetGate.Finding> findings()` | – | – | – | – |
| `boolean skipped()` | – | – | – | – |
| `String note()` | – | – | – | – |

## `PitestBudgetGate`

```text
final class PitestBudgetGate
```

Paketweites Qualitäts-Gate für PITest-Mutationsberichte (`mutations.xml`, `#3227`). Liest die Ergebnisse des PITest-Gradle-Plugins (`info.solidsoft.pitest`), aggregiert getötete (`KILLED` und `TIMED_OUT`) gegen alle bewerteten Mutanten je Java-Paket und bricht mit Exit-Code `1` ab, sobald ein konfiguriertes Paket fehlt oder sein Budget unterschreitet. Zudem bildet `selectChangedTargets(List, List)` geänderte Quell- oder Testdateien für inkrementelle PITest-Läufe auf Klassenfilter ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BUDGETS` | `Map<String, Double>` | – | Standardbudgets für den CI-Gate-Lauf: mindestens 85 % getötete Mutanten in `core` und `state`. |
| `EXIT_OK` | `int` | `0` | Exit-Code bei erfüllten Budgets. |
| `EXIT_BUDGET_FAILED` | `int` | `1` | Exit-Code bei verfehltem Budget oder fehlendem Zielpaket. |
| `EXIT_USAGE` | `int` | `2` | Exit-Code bei ungültigen Argumenten oder nicht lesbarem XML-Bericht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, PitestBudgetGate.PackageStats> parseReport(Path xmlFile)` | Parst einen PITest-`mutations.xml`-Bericht und aggregiert die Ergebnisse je Paket. | `xmlFile`: Pfad zur `mutations.xml` | Statistiken je Paket | `IOException`: bei Lese- oder XML-Syntaxfehlern |
| `static Map<String, PitestBudgetGate.PackageStats> parseReport(InputStream input)` | Parst einen PITest-`mutations.xml`-Stream (XXE-gesichert) und aggregiert je Paket. | `input`: XML-Eingabestrom | Statistiken je Paket | `IOException`: bei Lese- oder XML-Syntaxfehlern |
| `static PitestBudgetGate.GateResult evaluate(Map<String, PitestBudgetGate.PackageStats> stats, Map<String, Double> budgets)` | Prüft die aggregierten Paketstatistiken gegen die geforderten Mindest-Kill-Ratios. | `stats`: Statistiken je Paket<br>`budgets`: Mindest-Kill-Ratios im Bereich `[0.0, 1.0]` | Prüfergebnis mit Exit-Code und fehlgeschlagenen Paketen | – |
| `static List<String> selectChangedTargets(List<String> changedPaths, List<String> configuredTargets)` | Wählt für einen inkrementellen PITest-Lauf jene Klassen aus `configuredTargets` aus, deren Quelldatei oder zugehöriger `*Test`-Name in `changedPaths` vorkommt. | `changedPaths`: geänderte Repository-Pfade (z. B. aus `git diff --name-only`)<br>`configuredTargets`: konfigurierte vollqualifizierte Zielklassennamen | gefilterte, duplikatfreie Klassenliste in Konfigurationsreihenfolge | – |
| `static void main(String[] args)` | CI-Einstieg; beendet die JVM mit dem Ergebnis-Exit-Code. | `args`: `[--xml <pfad>] [--budget <paket>=<ratio>]...` | – | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die Budgetprüfung programmatisch aus. | `args`: Argumente (`--xml <pfad>`, `--budget <paket>=<ratio>`)<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code (`EXIT_OK`, `EXIT_BUDGET_FAILED` oder `EXIT_USAGE`) | – |

## `PitestBudgetGate.GateResult`

```text
static final record PitestBudgetGate.GateResult
```

Gesamtergebnis einer Budgetprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stats` | `Map<String, PitestBudgetGate.PackageStats>` | Statistiken je gefundenem Paket |
| `budgets` | `Map<String, Double>` | geforderte Mindest-Kill-Ratios je Paket |
| `failingPackages` | `List<String>` | Pakete, die fehlen oder ihr Budget unterschreiten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GateResult(Map<String, PitestBudgetGate.PackageStats> stats, Map<String, Double> budgets, List<String> failingPackages)` | Erstellt unveränderliche Kopien. | `stats`: Statistiken je Paket<br>`budgets`: geforderte Budgets<br>`failingPackages`: verfehlte Pakete | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int exitCode()` | Liefert den Prozess-Exit-Code (`0` bei Erfolg, `1` bei Verstoß). | – | Exit-Code | – |
| `String describe()` | Formatiert einen kompakten, menschenlesbaren Bericht. | – | mehrzeilige Zusammenfassung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, PitestBudgetGate.PackageStats> stats()` | – | – | – | – |
| `Map<String, Double> budgets()` | – | – | – | – |
| `List<String> failingPackages()` | – | – | – | – |

## `PitestBudgetGate.PackageStats`

```text
static final record PitestBudgetGate.PackageStats
```

Aggregierte Mutationsstatistik eines Pakets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `packageName` | `String` | Java-Paketname |
| `killed` | `int` | getötete Mutanten (`KILLED` oder `TIMED_OUT`) |
| `survived` | `int` | überlebende Mutanten (`SURVIVED`) |
| `noCoverage` | `int` | unabgedeckte Mutanten (`NO_COVERAGE`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PackageStats(String packageName, int killed, int survived, int noCoverage)` | Prüft Invarianten. | `packageName`: Java-Paketname<br>`killed`: getötete Mutanten<br>`survived`: überlebende Mutanten<br>`noCoverage`: unabgedeckte Mutanten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int total()` | Gesamtzahl der bewerteten Mutanten. | – | `killed + survived + noCoverage` | – |
| `double killRatio()` | Anteil getöteter Mutanten im Intervall `[0.0, 1.0]`. | – | Kill-Ratio (`0.0` bei `total() == 0`) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String packageName()` | – | – | – | – |
| `int killed()` | – | – | – | – |
| `int survived()` | – | – | – | – |
| `int noCoverage()` | – | – | – | – |

## `PlatformCodecHints`

```text
final class PlatformCodecHints
```

Kontextbezogene Plattformhinweise für Videoreferenzen im vJava-Quelltext (`#5572`). Erkannt werden Dateinamen in String-Literalen, deren Endung im Browser nicht zuverlässig abspielbar ist (`.mkv`, `.avi`, `.wmv`, `.flv`, `.mov`). Die Prüfung ist eine textuelle Heuristik: sie kennt weder den Codec innerhalb des Containers noch die Zielplattform im Detail.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PlatformCodecHints.Hint> scanSource(String fileName, String source)` | Sucht nicht webfähige Videoreferenzen in einem Quelltext. | `fileName`: Anzeigename der Datei für die Hinweise<br>`source`: vollständiger Quelltext | Hinweise in Zeilenreihenfolge, leer wenn keine Referenz gefunden wurde | – |

## `PlatformCodecHints.Hint`

```text
static final record PlatformCodecHints.Hint
```

Hinweis zu einer Fundstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Anzeigename der Datei |
| `line` | `int` | Zeilennummer ab 1 |
| `extension` | `String` | gefundene Dateiendung |
| `message` | `String` | Hinweistext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hint(String file, int line, String extension, String message)` | – | `file`<br>`line`<br>`extension`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String extension()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `PlatformProfileResolver`

```text
final class PlatformProfileResolver
```

Löst vererbbare Plattformprofile aus `profiles/*.toml` auf (`#5584`). Jede Datei enthält Zeilen der Form `schluessel = "wert"`; Leerzeilen und `#`-Kommentare sind erlaubt. Der optionale Schlüssel `extends` nennt ein Basisprofil im selben Verzeichnis. Das Profil übernimmt dessen Werte und überschreibt nur die eigenen Schlüssel. Zyklen, fehlende Basisprofile und ungültige Zeilen werden mit einer `IOException` abgewiesen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROFILE_DIR` | `String` | `"profiles"` | Verzeichnis der Profildateien relativ zur Projektwurzel. |
| `EXTENDS_KEY` | `String` | `"extends"` | Schlüssel, der das Basisprofil nennt; wird nicht in die Effektivwerte übernommen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformProfileResolver(Path projectRoot)` | Erzeugt einen Auflöser für ein Projekt. | `projectRoot`: Projektwurzel, unterhalb derer `profiles/` liegt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, String> resolve(String profile)` | Liefert die Effektivwerte eines Profils einschließlich aller geerbten Schlüssel. | `profile`: Profilname ohne Dateiendung, z. B. `steamdeck` | unveränderliche Werte ohne `extends` | `IOException`: bei fehlendem Profil, Zyklus, ungültigem Namen oder ungültiger Zeile |

## `PlatformScreenshotGallery`

```text
final class PlatformScreenshotGallery
```

Plattformvergleichs-Galerie für eine Szene (`#5570`). Sie hält die Screenshots derselben Szene je Plattform, schaltet zwischen ihnen um und berechnet ein Differenzbild. Ein Szenenordner enthält je Plattform eine Datei `<plattform>.png`. Die Galerie ist das Modell hinter der Oberfläche; eine Anzeige in der Studio-Oberfläche ist hier nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformScreenshotGallery(String scene, List<PlatformScreenshotGallery.Shot> shots)` | Erzeugt eine Galerie. | `scene`: Szenenname<br>`shots`: Screenshots in Anzeigereihenfolge; mindestens einer, Plattformnamen eindeutig, gleiche Größe | `IllegalArgumentException`: bei leerer Liste, doppelter Plattform oder abweichender Bildgröße |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformScreenshotGallery load(Path sceneDir)` | Lädt alle `<plattform>.png` eines Szenenordners in alphabetischer Reihenfolge. | `sceneDir`: Ordner der Szene | Galerie mit der Szene als Name | `IOException`: bei Lesefehlern oder ungültigen PNG-Dateien |
| `String scene()` | Szenenname. | – | Name der Szene | – |
| `List<String> platforms()` | Plattformen in Anzeigereihenfolge. | – | unveränderliche Liste der Plattformnamen | – |
| `PlatformScreenshotGallery.Shot selected()` | Aktuell angezeigter Screenshot. | – | ausgewählter Screenshot | – |
| `PlatformScreenshotGallery.Shot select(String platform)` | Wählt eine Plattform aus. | `platform`: Plattformname | ausgewählter Screenshot | `IllegalArgumentException`: wenn die Plattform nicht in der Galerie liegt |
| `PlatformScreenshotGallery.Shot next()` | Schaltet zur nächsten Plattform weiter; nach der letzten folgt wieder die erste. | – | neu ausgewählter Screenshot | – |
| `PngImageCodec.Image difference(String first, String second)` | Differenzbild zweier Plattformen: unterschiedliche Pixel rot, gleiche schwarz, jeweils undurchsichtig. | `first`: erste Plattform<br>`second`: zweite Plattform | Differenzbild in derselben Größe | `IllegalArgumentException`: wenn eine Plattform unbekannt ist |
| `int differingPixels(String first, String second)` | Anzahl der Pixel, die sich zwischen zwei Plattformen unterscheiden. | `first`: erste Plattform<br>`second`: zweite Plattform | Anzahl unterschiedlicher Pixel | `IllegalArgumentException`: wenn eine Plattform unbekannt ist |

## `PlatformScreenshotGallery.Shot`

```text
static final record PlatformScreenshotGallery.Shot
```

Screenshot einer Plattform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platform` | `String` | Plattformname |
| `image` | `PngImageCodec.Image` | Pixeldaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shot(String platform, PngImageCodec.Image image)` | Prüft die Angaben. | `platform`: Plattformname, nicht leer<br>`image`: Pixeldaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String platform()` | – | – | – | – |
| `PngImageCodec.Image image()` | – | – | – | – |

## `PlatformSimulator`

```text
final class PlatformSimulator
```

Bildet die Grenzen eines Zielprofils auf dem Desktop ab (`#5485`): Fenstergröße, Safe-Area sowie Warnungen zu Thread-Nutzung in Java-Blöcken und zu großen Texturen. Die Thread-Prüfung ist textbasiert; Texturlimit und Single-Thread werden nur gemeldet, nicht erzwungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> analyze(TargetProfile profile, VJavaAst.ProjectAst project, Path root)` | Sammelt die Warnungen eines Projekts für ein Profil. | `profile`: Zielprofil<br>`project`: Projekt-AST oder `null`, wenn das Projekt nicht parsebar ist<br>`root`: Projektwurzel | Warnungen | – |
| `static SafeAreaProvider safeArea(TargetProfile profile)` | Safe-Area-Anbieter für den logischen Canvas 1920×1080. | `profile`: Zielprofil | Anbieter | – |
| `static int[] windowSize(TargetProfile profile, int maxWidth, int maxHeight)` | Fenstergröße im Seitenverhältnis des Profils, höchstens in den Grenzen und nie größer als das Gerät. | `profile`: Zielprofil<br>`maxWidth`: größte Breite<br>`maxHeight`: größte Höhe | `{Breite, Höhe}` | – |

## `PlatformSmokeRunner`

```text
final class PlatformSmokeRunner
```

Plattform-Smoke-Test (`#5447`): führt Boot (Starterprojekt anlegen und Deskriptor laden), Szene laden (Skript-Lint ohne Fehler) und Speichern (Save-Slot schreiben und zurücklesen) headless aus. Das Gesamtbudget beträgt `BUDGET` (60 s); überschreitet ein Schritt es, scheitert der Lauf mit Exitcode `1`. Jeder Schritt läuft auf einem Daemon-Thread, damit ein hängender Schritt den Prozess nicht blockiert. Ein headless Boot startet kein Fenster und keine OpenGL-Kontexte; das ist Aufgabe der GPU-Tests.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUDGET` | `Duration` | – | Gesamtbudget eines Smoke-Laufs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformSmokeRunner.Report run(List<PlatformSmokeRunner.Step> steps, Duration budget)` | Führt Schritte nacheinander mit einem gemeinsamen Zeitbudget aus; der erste Fehler beendet den Lauf. | `steps`: Schritte<br>`budget`: Gesamtbudget | Ergebnis | – |
| `static List<PlatformSmokeRunner.Step> defaultSteps(Path workDir)` | Liefert die drei Standardschritte Boot, Szene laden und Speichern in einem Arbeitsverzeichnis. | `workDir`: leeres oder neu anzulegendes Arbeitsverzeichnis | Schritte | – |
| `static void main(String[] args)` | Startet den Smoke-Lauf in einem frischen Temp-Verzeichnis und beendet den Prozess mit dem Ergebnis. | `args`: nicht verwendet | – | `IOException`: wenn das Arbeitsverzeichnis nicht angelegt werden kann |

## `PlatformSmokeRunner.Report`

```text
static final record PlatformSmokeRunner.Report
```

Gesamtergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `os` | `String` | Betriebssystem laut `os.name` |
| `passed` | `boolean` | `true`, wenn alle Schritte bestanden |
| `steps` | `List<PlatformSmokeRunner.StepResult>` | Ergebnisse in Ausführungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String os, boolean passed, List<PlatformSmokeRunner.StepResult> steps)` | – | `os`<br>`passed`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String os()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `List<PlatformSmokeRunner.StepResult> steps()` | – | – | – | – |

## `PlatformSmokeRunner.Step`

```text
static final record PlatformSmokeRunner.Step
```

Ein benannter Schritt des Smoke-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Schrittname |
| `action` | `Callable<String>` | Aktion, liefert eine Detailzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String name, Callable<String> action)` | – | `name`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Callable<String> action()` | – | – | – | – |
