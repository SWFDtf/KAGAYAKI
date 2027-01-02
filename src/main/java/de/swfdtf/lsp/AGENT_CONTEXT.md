# Package `de.swfdtf.lsp` — AGENT_CONTEXT

## Zweck des Pakets
Sprachserver-Infrastruktur für vJava (P0-Welle 7, `#5222`, `#5225`): ein eigenständiger LSP-3.17-Server
(`VJavaLanguageServer`) über JSON-RPC 2.0 mit LSP-Basisprotokoll-Framing (`JsonRpcConnection`, `Content-Length`)
und austauschbarem Transport (`LspTransport`: stdio, TCP-Socket, beliebige Streams). Statt LSP4J (wäre eine neue
Abhängigkeit) wird das Protokoll mit reinem Java plus dem vorhandenen Gson umgesetzt. Analysen laufen über die
Salsa-artige `AnalysisDatabase`: Dateitexte sind revisionierte Eingaben, abgeleitete Abfragen (Parse, Modulindex,
Modulschnittstelle, Symbole, Typen, Diagnosen) werden memoisiert, ihre Abhängigkeiten automatisch aufgezeichnet und
bei Änderungen lazy mit „Early Cutoff“ (Zurückdatieren unveränderter Ergebnisse) invalidiert; jeder Zugriff landet
im Query-Trace. Typabfragen einer Datei prüfen nur gegen die *Schnittstellen* ihrer Importe — eine Rumpfänderung
invalidiert daher keine Typabfragen anderer Dateien.

Start: `java -cp … de.swfdtf.lsp.VJavaLanguageServer [--stdio | --socket <port> | --connect <host>:<port>]`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`StudioBridge` in `VJavaLanguageServer` für `#5253`)
- `de.swfdtf.parser` (`DialogueMarkupParser`, `VJavaAst`, `VJavaCoreAst`, `VJavaCoreParser`, `VJavaCstNodes`, `VJavaCstParser`, `VJavaDiagnostic`, `VJavaModuleSystem`, `VJavaParseException`, `SyntaxNode`, `SyntaxToken`, `VJavaParser`, `VJavaSyntaxKind`, `VJavaSyntaxTree`, `VJavaTypeChecker`)
- `de.swfdtf.narrative` (`ChoiceEdge`, `StoryFlowchartExtractor`, `StoryGraph`, `StoryNode` für `NarrativeLinter`)
- `de.swfdtf.tools` (`VJavaScriptFormatter` für `FormattingProvider`)
- Externe Bibliotheken: Gson (bereits vorhanden) für JSON; JDK `java.net` für den Socket-Transport.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `VJavaLanguageServer` | `final class` | LSP-3.17-Server: Lebenszyklus (`initialize`/`initialized`/`shutdown`/`exit`, `-32002` vor Init, `-32600` nach Shutdown, Exit-Code 0/1), Capability-Aushandlung, inkrementelle Textsynchronisation, `publishDiagnostics`, `documentSymbol`, Workspace-Folder-Verwaltung (`#5222`), `attachStudioBridge` (`#5253`), `RequestScheduler`-Dispatch + `$/cancelRequest` + `scheduleBackgroundIndexing` (`#5261`), `ServerHealthMonitor` + `withHeapBudget` (`#5264`), `StructuralSearchService` (`#5313`), `attachSharedRoom` + `vjava/collab/*` (`#5327`). |
| `VJavaLanguageServer.State` | `enum` | `UNINITIALIZED`, `RUNNING`, `SHUTDOWN`, `EXITED`. |
| `VJavaLanguageServer.WorkspaceFolder` | `record` | Workspace-Folder (`uri`, `name`). |
| `ProblemsSummaryProvider` | `final class` | Projektweite Diagnosezusammenfassung (`vjava/problemsSummary`, `#5399`): Summen nach Schweregrad, Diagnosecode und Datei stimmen mit der Gesamtzahl der veröffentlichten Diagnosen überein. |
| `ServerStatusReport` | `final class` | Selbstdiagnose (`vjava/serverStatus`, `#5383`): Klartext-Bericht mit Version, Zustand, Projektmodell, Indexstatus, Cache-Einträgen, Heap und letzten Fehlern (`ErrorLog`, begrenzt auf 10 Einträge). |
| `ReviewBotAdapter` | `final class` | Review-Kommentare aus Diagnosen (`#5384`): filtert auf neu hinzugefügte Diff-Zeilen, erzeugt GitHub- und GitLab-Nutzdaten. Kein Versand, keine HTTP-Anbindung. |
| `AccessibleDiagnostics` | `final class` | Screenreader-taugliche Diagnosetexte (`#5382`): Satzform mit Schweregrad und Position, Symbole werden entfernt, Dateizusammenfassung. |
| `JsonRpcConnection` | `final class` | JSON-RPC-2.0 mit `Content-Length`-Framing über Byte-Streams: `read`, `write`, `request`, `notify`, `respond`, `error`, Fehlercodes inkl. `REQUEST_CANCELLED` (`-32800`, `#5261`). |
| `JsonRpcConnection.Message` | `record` | Gelesene Nachricht (`json` oder `parseError`). |
| `LspTransport` | `interface` | Transport-SPI (`input`, `output`, `close`) mit Fabriken `of`, `stdio`, `socket`, `connect`, `accept`. |
| `LspTransport.StreamTransport` | `final class` | Stream-basierte Referenz-Implementierung (optional mit Socket). |
| `AnalysisDatabase` | `final class` | Salsa-artige Query-Engine: `setFileText`, `applyEdit` (inkrementeller CST), `removeFile`, Abfragen `parse`, `moduleIndex`, `moduleInterface`, `symbols`, `types`, `diagnostics`, Query-Trace (`trace`, `traceSince`, `clearTrace`) (`#5225`). |
| `AnalysisDatabase.QueryKind` | `enum` | `TEXT`, `FILE_SET` (Eingaben), `PARSE`, `MODULE_INDEX`, `MODULE_INTERFACE`, `SYMBOLS`, `TYPES`, `DIAGNOSTICS`. |
| `AnalysisDatabase.EventKind` | `enum` | Trace-Ereignis: `CACHED`, `VALIDATED`, `BACKDATED`, `EXECUTED`. |
| `AnalysisDatabase.QueryKey` | `record` | Abfrageschlüssel (`kind`, `file`). |
| `AnalysisDatabase.QueryEvent` | `record` | Trace-Eintrag (`revision`, `key`, `kind`). |
| `AnalysisDatabase.Severity` | `enum` | `ERROR`, `WARNING`. |
| `AnalysisDatabase.Diagnostic` | `record` | Diagnose (`severity`, `code`, `message`, 1-basiert `line`/`column`). |
| `AnalysisDatabase.ParsedFile` | `record` | CST (`VJavaSyntaxTree`), Kern-AST oder `null`, Syntaxdiagnosen. |
| `AnalysisDatabase.ModuleInterface` | `record` | Schnittstelle einer Datei (Modul, Importe, positionsfreier Fingerabdruck, Stellvertreter-Einheit); Gleichheit ohne Stellvertreter. |
| `AnalysisDatabase.Symbol` | `record` | Dokumentsymbol (`name`, `kind`, `line`, `column`). |
| `AnalysisDatabase.TypeInfo` | `record` | Typen der Top-Level-Namen und Typdiagnosen einer Datei. |
| `DocumentStore` | `final class` | Text und Version offener Dokumente; übersetzt `didChange`-Range-Änderungen (UTF-16) in Offset-Edits und lehnt veraltete Versionen ab (`#5228`). |
| `DocumentStore.Change` | `record` | Änderung mit Range (`startLine`, `startCharacter`, `endLine`, `endCharacter`, `text`) oder Vollersetzung (`full`). |
| `LspPositions` | `final class` | Paketintern: LSP-Position (UTF-16) ↔ Zeichen-Offset. |
| `FileTokenIndex` | `final class` | Paketintern: Token-basierter Symbolindex einer Datei (Labels, Charaktere, Bilder, Definitionen, Funktionen, Variablen, Screens; Verweise jump/call/show/hide). |
| `ProjectIndex` | `final class` | Projektweiter Symbolindex über alle Dokumente mit Aggregaten je Name und Häufigkeiten (Neuaufbau nur bei Textänderung). |
| `IndexPersistence` | `final class` | Paketintern: persistenter Symbol-/Referenzindex je Arbeitsbereich; SHA-256-Abgleich beim Start, nur geänderte `.vjava` werden neu tokenisiert, atomare Speicherung, beschädigte Datei ⇒ Neuaufbau (`#5246`). |
| `WorkspaceIndexSync` | `final class` | Paketintern: verbindet einen Arbeitsbereich mit `IndexPersistence` (`warmStart()` übernimmt unveränderte Datei-Indizes ohne Tokenisierung in den `ProjectIndex`, `persist()`) und `WorkspaceWatcher`; vom Server ab `withIndexDirectory(Path)` genutzt (`#5246`). |
| `WorkspaceWatcher` | `final class` | Paketintern: Dateisystem-Beobachtung per `WatchService` (rekursiv, Ruhefenster, neue Ordner, Überlauf ⇒ Wurzel); der Server nutzt sie, wenn der Client keine eigene Dateibeobachtung registriert (`#5246`). |
| `IndexPersistence.Site` / `IndexPersistence.RefSite` / `IndexPersistence.Refresh` | `record` | Fundort mit relativem Pfad, Abgleichsbilanz (wiederverwendet, neu tokenisiert, entfernt) (`#5246`). |
| `DiagnosticsProvider` | `final class` | Push- und Pull-Diagnosen (`textDocument/diagnostic` mit Result-ID und `unchanged`), Asset-Prüfung `ASSET_MISSING` (`#5229`). |
| `CompletionEngine` | `final class` | Kontextsensitive Vervollständigung: nach `show`/`hide` nur Charaktere und Bilder, nach `jump`/`call` Labels, Ranking nach Kontext und Häufigkeit (`#5230`). |
| `NavigationService` | `final class` | `definition`, `declaration`, `typeDefinition`, `implementation`, `references` über den Projektindex (`#5231`). |
| `HoverProvider` | `final class` | Markdown-Hover mit Signatur, `///`-Dokumentation, Asset-Pfad und Fundort (`#5232`). Welle K-4 (`#5301`): Dokumentation über `DocCommentParser`, `[[label]]` wird zu Links auf die Deklarationszeile (`uri#Lzeile`). |
| `InferredTypeHover` | `final class` (paketsichtbar) | Ergänzt den Hover um den inferierten Typ der Kernsprach-Deklaration (`#1127`). |
| `SemanticTokensProvider` | `final class` | Semantische Token (Label, Charakter, Asset, Variable, Funktion; Modifier `mutable`, `deprecated`) mit Delta-Antworten (`#5233`). |
| `LspWorkspaceEdit` | `record` | Protokollneutrales `WorkspaceEdit` (Offset-Änderungen, Dateiumbenennungen), `apply` (`#5234`, `#5237`, `#5238`). |
| `LspWorkspaceEdit.TextEdit` | `record` | Ersetzung (`offset`, `length`, `newText`). |
| `RenameProvider` | `final class` | `prepareRename`/`rename` für Variablen, Funktionen, Labels, Charaktere mit Konfliktprüfung und Dateiumbenennung (`#5234`). |
| `RenameProvider.Target` | `record` | Umbenennbarer Bereich. |
| `RenameProvider.RenameRejectedException` | `class` | Abgelehnte Umbenennung. |
| `VJavaReferences` | `final class` | Paketintern: klassifiziert Label- und Wert-Vorkommen über den CST. |
| `VJavaReferences.Namespace` | `enum` | `LABEL`, `VALUE`. |
| `VJavaReferences.Role` | `enum` | `DEFINITION`, `ASSIGNMENT`, `REFERENCE`, `NAMED_ARGUMENT`. |
| `VJavaReferences.Occurrence` | `record` | Ein Vorkommen mit Offset und lokalem Gültigkeitsbereich. |
| `SymbolIndex` | `final class` | Hierarchische Dokumentsymbole; persistenter Trigram-Index mit Fuzzy-Suche (`#5235`). |
| `SymbolIndex.DocSymbol` | `record` | Dokumentsymbol mit Bereichen und Kindern. |
| `SymbolIndex.WorkspaceSymbol` | `record` | Workspace-Symbol. |
| `SignatureHelpProvider` | `final class` | Signatur des innersten Aufrufs, aktiver Parameter, Defaults, Named Arguments (`#5236`). |
| `SignatureHelpProvider.Signature` | `record` | Label, Parameter, aktiver Index. |
| `CodeActionProvider` | `final class` | Quickfixes: Label anlegen, Tippfehler korrigieren, Import hinzufügen (`#5237`). |
| `CodeActionProvider.Problem` | `record` | Ungelöster Name. |
| `CodeActionProvider.Action` | `record` | Titel und `LspWorkspaceEdit`. |
| `FormattingProvider` | `final class` | `formatting`/`rangeFormatting`/`onTypeFormatting` über den `VJavaScriptFormatter` (`#5238`). |
| `WorkspaceModel` | `final class` | Liest `kagayaki.project` (JSON: `sourceRoots`, `dependencies`, `assetDirs`), baut Modulgraph, `reload()` ohne Neustart (`#5245`). |
| `CallHierarchyProvider` | `final class` | Welle K-4 (`#5254`): `prepareCallHierarchy`, `callHierarchy/incomingCalls` und `outgoingCalls` für Labels und Funktionen; Aufrufe sind `jump`/`call`-Verweise, der Aufrufer ist der umschließende Block derselben Datei. |
| `InlayHintProvider` | `final class` | Welle K-4 (`#5252`): `textDocument/inlayHint` und `inlayHint/resolve`; Typ-Hinweise aus Literalen bei `define`, Asset-Hinweise bei `image`, Parameter-Namen vor Argumenten von `def`-Funktionen; Tooltips entstehen erst beim Auflösen. |
| `CodeLensProvider` | `final class` | Welle K-4 (`#5253`): Code-Lenses je Label (Verweiszähler, „Ab hier abspielen“, „Test ausführen“) und `workspace/executeCommand`; `PlayFromLabel` ist der Rückruf des Hosts, ohne Host meldet der Befehl einen Fehler. |
| `TypeHierarchyProvider` | `final class` | Welle K-5 (`#5255`): `prepareTypeHierarchy`, `typeHierarchy/supertypes` und `subtypes` für `trait`, `struct`, `record`, `enum`/`sealed enum`; Untertypen eines Traits sind alle Ziele seiner `impl`-Blöcke projektweit, ein Enum hat seine Varianten als Untertypen; nicht deklarierte `impl`-Ziele erscheinen mit der Fundstelle des `impl`-Kopfs. |
| `StructureRangeProvider` | `final class` | Welle K-5 (`#5256`): `foldingRange` (mehrzeilige Blöcke, Java-Blöcke, Strings, Kommentar- und Import-Folgen) und `selectionRange` entlang der CST-Elternkette (Token, Vorfahren mit getrimmtem Bereich, identische Bereiche zusammengefasst). |
| `OccurrenceHighlighter` | `final class` | Welle K-5 (`#5257`): `documentHighlight` mit `Write` (Zuweisung, Variablen-/Parameter-/`define`-Deklaration), `Read` (Verwendung), `Text` (Funktions-/Typ-/Label-Deklaration) und `linkedEditingRange` für gepaarte Dialog-Tags `{b}…{/b}` über den `DialogueMarkupParser`. |
| `AssetLinkProvider` | `final class` | Welle K-5 (`#5258`): `documentLink` für Asset-Pfade in Strings (Ziel = Datei im Arbeitsbereich, fehlende Datei ohne Ziel) und `warnings` (`ASSET_LINK_MISSING`), die `DiagnosticsProvider` einbindet. |
| `AssetLinkProvider.Resolution` | `record` | Ergebnis der Pfadauflösung (`verifiable`, `uri`); Fabriken `found`, `missing`, `unverifiable`. |
| `ColorPresentationProvider` | `final class` | Welle K-5 (`#5259`): `documentColor` (`#rgb`, `#rgba`, `#rrggbb`, `#rrggbbaa`, `rgb()`, `rgba()`) und `colorPresentation`; die erste Darstellung schreibt die Farbe im Format des ursprünglichen Literals zurück. |
| `FileOperationHandler` | `final class` | Welle K-5 (`#5260`): `workspace/willRenameFiles`; zieht `import`/`from … import` (bei Dateien ohne `module`-Deklaration), `include`-Pfade und Asset-Strings nach, auch bei Ordnerumbenennungen. |
| `FileOperationHandler.Rename` | `record` | Angekündigte Umbenennung (`oldUri`, `newUri`). |
| `LspTextLines` | `final class` | Paketintern: Zeilentabelle (Offset ↔ Zeile/Spalte, LSP-`Range`-Objekte). |
| `NarrativeLinter` | `final class` | Welle K-5 (`#5266`): story-spezifische Diagnosen aus Dateitexten (`lint(Map<Path,String>)`): unerreichbare Labels (`NAR001`, eigene Erreichbarkeit ab `start`), Sackgassen ohne `return`/`jump` (`NAR012_DEAD_END_WITHOUT_RETURN`), gelesene, nie gesetzte Flags (`NAR010_NEVER_SET_FLAG`), Charaktere ohne Dialogzeile (`NAR011_CHARACTER_WITHOUT_DIALOG`). Noch nicht in `publishDiagnostics` eingebunden. |
| `NarrativeLinter.Finding` | `record` | Befund (`code`, `file`, `line`, `message`). |
| `RequestScheduler` | `final class` | Welle K-5 / Kap. 22 (`#5261`): Anfragen mit `Priority.INTERACTIVE`/`BACKGROUND` auf einem Arbeitsthread; Hintergrundarbeit gibt an `Context.checkpoint()` wartende interaktive Anfragen ab; `cancel(id)` entspricht `$/cancelRequest`. In `VJavaLanguageServer` verdrahtet. |
| `ProgressReporter` | `final class` | Welle K-5 (`#5262`): `$/progress` mit Work-Done-Token (`begin`, `advance`, `end`); Prozentwert steigt monoton. Noch nicht in die Indexierung verdrahtet. |
| `LspSettings` | `final class` | Welle K-5 (`#5263`): Einstellungen aus `workspace/didChangeConfiguration` (`vjava.diagnostics`, `vjava.formatter.indentSize`, `vjava.features`); `version()` zählt Aktualisierungen. `workspace/configuration`-Abfrage fehlt. |
| `ServerHealthMonitor` | `final class` | Welle K-5 / Kap. 22 (`#5264`): Heap-, Cache- und Anfragezeitüberwachung; `enforceBudget()` verwirft kalte Memos und CSTs über `AnalysisDatabase.evictColdMemos()`. In `VJavaLanguageServer` verdrahtet (Standardbudget 1 GiB). |
| `RefactoringResult` | `record` | Welle K-6: Ergebnis eines Refactorings (`edit` oder Verweigerung mit `warnings`); `applied`, `refused`, `isApplied`, `applyTo`. |
| `AssetReferenceChecker` (+ `Dimensions`) | `final class` / `record` | Welle K-6 / Kap. 22 (`#5267`): Existenz-, Typ-, Dateikopf-Format- (Magic Bytes) und Bildabmessungsprüfung (`PNG`/`GIF`/`BMP`, `@expect-size WxH`, ohne `java.awt`) für `image`, `play`, `voice` und `{font=…}`; Codes `ASSET_TYPE_MISMATCH`, `ASSET_MISSING`, `ASSET_INVALID_FORMAT`, `ASSET_INVALID_DIMENSIONS`; eingebunden in `DiagnosticsProvider`. |
| `LocalizationLinter` | `final class` | Welle K-6 (`#5268`): Übersetzungsdiagnosen für `translate <sprache> strings:` (`LOC_MISSING_KEY`, `LOC_UNUSED_KEY`, `LOC_PLACEHOLDER_MISMATCH` für `{name}`/`[name]`, Markup ausgenommen); eingebunden in `DiagnosticsProvider`. |
| `EmbeddedJavaDelegate` | `final class` | Welle K-6 (`#5269`): Vervollständigung in `@->{ … }<<`-Blöcken mit öffentlichen Methoden der Engine-API (Reflection, `--engine-api <klasse>`); ohne JDT-LS-Weiterleitung. |
| `SnippetCompletionSource` | `final class` | Welle K-6 (`#5271`): Snippets `menu` (zwei Optionen), `screen`, `label`, `character` mit `insertTextFormat` 2; nur mit Client-`snippetSupport`, nicht nach `show`/`hide`/`jump`/`call`. |
| `AutoImportCompletion` | `final class` | Welle K-6 (`#5272`): Exportierte Symbole nicht importierter Module mit `additionalTextEdits` (eine Zeile `from <modul> import <name>`, sortiert im Kopf); ab Präfix, ohne Labels. |
| `RefactoringSupport` | `final class` | Welle K-6: paketinterne Bausteine der Refactorings (CST-Navigation, Einrückung, Namensanalyse `scan`, Seiteneffekt-Prüfung `Purity`, Differenz zu `LspWorkspaceEdit`, Fehlerzählung über eine frische `AnalysisDatabase`). |
| `OrganizeImportsAction` | `final class` | Welle K-6 (`#5273`): `source.organizeImports`; entfernt ungenutzte Imports, behält genutzte Re-Exports (`export x`), fasst `from m import …` zusammen, sortiert und gruppiert; vom Server als Code-Action angeboten (`codeActionKinds`). |
| `ExtractFunctionRefactor` | `final class` | Welle K-6 (`#5274`): `extract(file, start, end, name)` zieht vollständige Anweisungen eines `def`-Rumpfs in eine neue Funktion mit ermittelten Parametern und Rückgabewerten (ein Wert direkt, mehrere als Tupel samt `match`-Auspacken, endendes `return` als `return f(…)`). |
| `LabelRefactorings` | `final class` | Welle K-6 (`#5275`): `extractLabel` (Auswahl → neues Label + `call`) und `inlineLabel` (kleines Label → Rumpf an allen `call`-Stellen, Label entfällt); verweigert bei `jump`/`return`/`->`/`local`/Parametern bzw. Nicht-`call`-Verweisen. |
| `VariableRefactorings` | `final class` | Welle K-6 (`#5276`): `inlineVariable` (verweigert mit Warnung bei Seiteneffekt, Neuzuweisung, verändertem Operanden) und `introduceVariable` (nur wo Reihenfolge und Häufigkeit der Auswertung gleich bleiben). |
| `ChangeSignatureRefactor` | `final class` | Welle K-6 (`#5277`): `change(file, offset, List<ParamSpec>)` ändert Reihenfolge, Namen, Defaults, fügt Parameter hinzu oder entfernt sie (Funktionen und Labels) und schreibt alle Aufrufstellen des Arbeitsbereichs voll positional neu; prüft, dass keine neuen Fehler entstehen. |
| `ChangeSignatureRefactor.ParamSpec` | `record` | Wunsch für einen Parameter (`oldName`, `name`, `type`, `defaultValue`); Fabriken `keep`, `rename`, `added`, `withDefault`. |
| `SafeDeleteAction` | `final class` | Welle K-6 (`#5278`): `safeDelete(file, offset)` löscht ein Top-Level-Symbol nur ohne Verwendung, sonst Abbruch mit allen Verwendungen (`Usage`: Datei, Zeile, Spalte, Vorschau). |
| `SafeDeleteAction.Usage` / `SafeDeleteAction.Result` | `record` | Verwendung und Ergebnis (`deleted`, `edit`, `usages`, `message`). |
| `VJavaDebugAdapter` (+ `TargetFactory`) | `final class` | Welle K-7 (`#5279`): Debug-Adapter nach dem Debug Adapter Protocol (Content-Length-Rahmung, eigenes Nachrichtenformat) für VSCode und IntelliJ: `initialize`, `launch` (eigene Laufzeit) und `attach` (laufende Engine über `DebugTarget`), `setBreakpoints` (Zeile → Anweisung, bedingt und mit Trefferzähler, Zeile ohne Anweisung rückt vor), `configurationDone`, `threads`, `stackTrace`, `scopes`/`variables`, `evaluate` (Watch), `continue`/`next`/`stepIn`/`stepOut`/`stepBack`, `disconnect`. Breakpoints gelten für Anweisungen oberster Ebene eines Labels. Start `--stdio` oder `--socket <port>`. |
| `DebugTarget` | `interface` | Welle K-7 (`#5279`): angeschlossene Skriptumgebung (`runtime`, `debugger`, `execute` auf dem Laufzeit-Thread, `autoAdvance`, `startScript`). |
| `HeadlessDebugTarget` | `final class` | Welle K-7 (`#5279`): eigene `ScriptRuntime` auf einem Einzel-Thread; schaltet Dialoge weiter, wählt Menüs (erste Option) und Eingaben („Player“). |
| `TestDiscoveryProvider` (+ `Kind`, `Status`, `TestItem`, `TestResult`) | `final class` | Welle K-7 (`#5280`): erkennt Labels mit Präfix `test_` (Test) und `playthrough_` (Playthrough), liefert den Testbaum für die VSCode-Testing-API und Startbeschreibungen für IntelliJ-Run-Configs (`kagayaki/test/discover`), führt einzelne Tests headless aus (`kagayaki/test/run`, `workspace/executeCommand` `kagayaki.runTest`). |
| `StructuralSearch` | `final class` | Welle K-14 (`#5313`): strukturelle Projektsuche über Anweisungszeilen; `$name` ist ein Platzhalter für genau ein Wort. |
| `StructuralSearchService` (+ `Match`) | `final class` / `record` | Kap. 22 (`#5313`): schnelle semantische Workspace-Suche (`vjava/structuralSearch`) mit Literal-Vorfilter, konsistenter `$var`-Bindung, Kommentar-/Java-Block-Filterung, `AnalysisDatabase`- und Parallel-Dateisuche (< 500 ms über 1000 Dateien). |
| `StoryGraphExport` | `final class` | Welle K-14 (`#5314`): Story-Graph als JSON (`nodes` mit `kind`, `sourceFile`, `line`; `edges` mit `kind`, `guard`) für Editor-Visualisierungen. LSP-Methode `vjava/storyGraph`. Die Webview selbst liegt außerhalb dieses Pakets. |
| `BranchCoverageAnalyzer` | `final class` | Welle K-14 (`#5315`): Pfadabdeckung bis zu einer Tiefe; Enden mit widersprüchlichen Flag-Forderungen (`flag` und `not flag` auf demselben Pfad) gelten als unerreichbar. Report-Typen `Report`, `Unreachable`. |
| `DataflowDiagnostics` | `final class` | Welle K-14 (`#5316`): KIR-Datenfluss mit Konstantenfaltung (`DF_CONSTANT_CONDITION` für immer wahre/falsche Verzweigungen) und toten reinen Werten (`DF_DEAD_VALUE`); Lesen vor Schreiben liegt nicht vor (SSA). Record `Finding`. |
| `SaveCompatChecker` (+ `Warning`, `SaveReferences`) | `final class` / `record`s | Welle K-14 / Kap. 22 (`#5317`): liest echte GZIP-JSON-`.ksav`-Spielstände (`readSaveFile`/`readSaveDirectory`), meldet entfernte Labels (`SAVE_LABEL_REMOVED`) und entfernte Variablen (`SAVE_VARIABLE_REMOVED`) mit Migrationsvorschlag; in `DiagnosticsProvider` angebunden. |
| `NotebookDocumentSync` | `final class` | Welle K-15 (`#5324`): `notebookDocument/didOpen`, `didChange` (Zellstruktur und Zelltext) und `didClose`; liefert je Zelle ein virtuelles Dokument aus den vorangehenden Zellen, damit die Completion Variablen früherer Zellen sieht. Eingebunden in `VJavaLanguageServer` (Capability `notebookDocumentSync`). |
| `NotebookDocumentSync.Cell` / `NotebookDocumentSync.VirtualDocument` | `record` | Zelle (`uri`, `languageId`, `text`) und virtuelles Dokument (`text`, `lineOffset`). |
| `VJavaReplServer` (+ `Evaluator`) | `final class` | Welle K-15 (`#5325`): zeilenbasierter REPL über Reader/Writer oder TCP (`serve`); `:type <ausdruck>`, Auswertung, `:help`, `:quit`. Der Spielzustand wird über den injizierten `Evaluator` eingebunden. |
| `RemoteLspBridge` | `final class` | Welle K-15 (`#5326`): WebSocket-Server (RFC 6455, reines Java) auf dem Loopback-Interface; je Verbindung eine `VJavaLanguageServer`-Instanz, Textframes ↔ `Content-Length`-Nachrichten. |
| `SharedEditingSession` (+ `Id`, `Op`, `Insert`, `Delete`, `Cursor`) | `final class` | Welle K-15 (`#5327`): RGA-CRDT für gemeinsames Editieren mit Lamport-Zeitstempeln, Tombstones, Pufferung nicht anwendbarer Operationen und Cursor-Synchronisation. |
| `SharedLspRoom` | `final class` | Kap. 22 (`#5327`): kollaborativer CRDT-Raum über `SharedEditingSession` für mehrere an `VJavaLanguageServer` angebundene Editoren (`vjava/collab/join`, `edit`, `cursor`, `sync`, `state`); synchronisiert Text, Cursor und `AnalysisDatabase` konfliktfrei. |
| `LspTraceRecorder` (+ `Event`, `Span`) | `final class` | Welle K-15 (`#5328`): opt-in Latenzen je LSP-Anfrage und verschachtelte Spans; Export im Chrome-Trace-Format (`toChromeTrace`). Der Server erfasst jede Anfrage über `trace()`. |
| `ParallelQueryExecutor` (+ `Query`, `CyclicQueryException`) | `final class` | Welle K-15 (`#5329`): Queries mit Abhängigkeiten auf virtuellen Threads (Fork-Join-Work-Stealing), Zyklenerkennung vor dem Lauf (`findCycle`). |
| `WritingAssistance` | `final class` | Welle K-15 (`#5318`–`#5320`): Schreibhilfen als Diagnosen (über `DiagnosticsProvider.writing`); Wörterbücher `dictionaries/<sprache>.dic`/`.aff`, Projektwörter `dictionaries/project.txt` (`# language: xx`, sonst `de`). |
| `HunspellDictionary` | `final class` | Welle K-15: Hunspell-Leser in reinem Java (PFX/SFX, Kreuzprodukt, `FLAG`, `AF`, `COMPOUNDFLAG`; ohne zweistufige Affixe und `COMPOUNDBEGIN`). |
| `DialogueLines` | `final class` | Welle K-15: paketintern, Dialog-/Erzähltext mit ausgeblendetem Markup und Absatznummern. |
| `DialogueSpellChecker` | `final class` | Welle K-15 (`#5318`): prüft nur Dialogtext; Variablen- und Charakternamen sind keine Tippfehler (`SPELL_UNKNOWN_WORD`). |
| `ProseStyleAnalyzer` | `final class` | Welle K-15 (`#5319`): `STYLE_REPETITION`, `STYLE_LONG_SENTENCE`, `STYLE_READABILITY` (Flesch/Amstad) als Hinweise. |
| `VoiceConsistencyHints` | `final class` | Welle K-15 (`#5320`): Regeln `# @voice siezt`, `duzt`, `endet "…"`, `nie "…"` über `define x = Character(...)`. |
| `MultiRootResolver` | `final class` | Welle K-15 (`#5321`): Definitionen nur aus eigenem Projekt und dessen `dependencies`. |
| `VirtualDocumentProvider` | `final class` | Welle K-15 (`#5322`): schreibgeschützte `vjava-gen://`-Dokumente für Makro-Expansionen (`kagayaki.expandMacro`, `vjava/virtualDocument`); Codecs gibt es nicht. |
| `MacroExpansionHover` | `final class` | Welle K-15 (`#5323`): Hover mit allen Expansionsstufen aus `MacroRegistry`. |
| `QueryCacheSnapshot` | `final class` | P3-Welle K-16 (`#5330`): persistenter Diagnose-Cache zwischen Sitzungen (Datei `query-cache.kqc` im Index-Verzeichnis); je Datei Diagnosen unter einem Fingerabdruck des gesamten Arbeitsbereichs (`fingerprint`), Format und Analyse-Revision (`ANALYSIS_REVISION`) im Kopf; `open`, `lookup`, `store`, `save` (atomar). Eingebunden in `DiagnosticsProvider.compute`, gespeichert beim `shutdown`. |
| `WorkspaceDiagnosticScheduler` (+ `FileReport`, `Sink`) | `final class` / `record` / `interface` | P3-Welle K-16 (`#5361`): Reihenfolge der Workspace-Diagnosen (`order`: geöffnete Dokumente in Öffnungsreihenfolge, dann alphabetisch) und `run`, das jede Datei sofort an einen `Sink` meldet. Der Server beantwortet `workspace/diagnostic` mit `$/progress`-Teilergebnissen je Datei, wenn ein `partialResultToken` mitkommt. |
| `LspMessageBundle` | `final class` | Mehrsprachige Diagnosetexte (`#5381`): `negotiate(locale)` wählt Deutsch, Englisch oder Japanisch aus dem `locale` des `initialize`-Requests (Rückfall Deutsch); `message(key, locale, args)` übersetzt bisher `ASSET_MISSING`. |
| `NarrativeCopilot` | `final class` | Welle K-29 (`#5402`): `textDocument/inlineCompletion` mit Sprechregeln (`speech_*` an `Character`), austauschbares `DialogueModel`, Standard ist ein lokales Bigramm-Modell; `SpeechRules`, `Completion`. |
| `EmbeddingCodeSearch` | `final class` | Welle K-29 (`#5403`): `vjava/semanticSearch`, lokaler TF-IDF-Vektorindex mit festem deutschem Begriffslexikon (keine gelernten Embeddings); `Hit` (`record`). |
| `VJavaMcpServer` | `final class` | `#5404`: MCP-Server (stdio, eine JSON-RPC-Nachricht je Zeile) mit `project_overview`, `search_symbols`, `story_graph`, `story_paths`, `label_source`; ohne Durchfall-Kanten (Laufzeitsemantik). |
| `PlotHoleDetector` | `final class` | `#5414`: meldet tote/abgereiste Figuren, die sprechen oder auftreten, entlang aller Story-Pfade; regelbasiert, ohne Sprachmodell. |
| `LiveValueOverlay` | `final class` | `#5418`: Variablenwerte je Zeile aus der laufenden `ScriptRuntime` als Zeitachse und Inlay-Hints (`VJavaLanguageServer.liveValues`). |
| `SpeculativeAnalysis` | `final class` | `#5421`: paketintern, berechnet Diagnosen wahrscheinlicher nächster Tastendrücke auf einer Spiegel-Datenbank (`enableSpeculativeAnalysis`, in `main` aktiv). |


## Öffentliche API-Signaturen

### `VJavaLanguageServer`
```java
public final class VJavaLanguageServer {
    public static final String NAME; public static final String VERSION;
    public enum State { UNINITIALIZED, RUNNING, SHUTDOWN, EXITED }
    public record WorkspaceFolder(String uri, String name)
    public VJavaLanguageServer()
    public VJavaLanguageServer(AnalysisDatabase db)
    public static void main(String[] args) throws IOException
    public AnalysisDatabase database()
    public synchronized State state()
    public synchronized List<WorkspaceFolder> workspaceFolders()
    public synchronized boolean initializedNotified()
    public synchronized JsonObject serverCapabilities()
    public int run(LspTransport transport) throws IOException
}
```

### `JsonRpcConnection`
```java
public final class JsonRpcConnection implements AutoCloseable {
    public static final int PARSE_ERROR, INVALID_REQUEST, METHOD_NOT_FOUND, INVALID_PARAMS, INTERNAL_ERROR, SERVER_NOT_INITIALIZED;
    public record Message(JsonObject json, String parseError)
    public JsonRpcConnection(InputStream in, OutputStream out)
    public Message read() throws IOException
    public synchronized void write(JsonObject message) throws IOException
    public void request(int id, String method, JsonElement params) throws IOException
    public void notify(String method, JsonElement params) throws IOException
    public void respond(JsonElement id, JsonElement result) throws IOException
    public void error(JsonElement id, int code, String message) throws IOException
    public void close() throws IOException
}
```

### `LspTransport`
```java
public interface LspTransport extends AutoCloseable {
    InputStream input(); OutputStream output(); void close() throws IOException;
    static LspTransport of(InputStream in, OutputStream out)
    static LspTransport stdio()
    static LspTransport socket(Socket socket) throws IOException
    static LspTransport connect(String host, int port) throws IOException
    static LspTransport accept(ServerSocket server) throws IOException
}
```

### `AnalysisDatabase`
```java
public final class AnalysisDatabase {
    public enum QueryKind { TEXT, FILE_SET, PARSE, MODULE_INDEX, MODULE_INTERFACE, SYMBOLS, TYPES, DIAGNOSTICS }
    public enum EventKind { CACHED, VALIDATED, BACKDATED, EXECUTED }
    public enum Severity { ERROR, WARNING }
    public record QueryKey(QueryKind kind, String file)
    public record QueryEvent(long revision, QueryKey key, EventKind kind)
    public record Diagnostic(Severity severity, String code, String message, int line, int column)
    public record ParsedFile(String file, VJavaSyntaxTree syntax, VJavaCoreAst.ModuleUnit unit, List<Diagnostic> diagnostics)
    public record ModuleInterface(String module, List<String> imports, String fingerprint, VJavaCoreAst.ModuleUnit stub)
    public record Symbol(String name, String kind, int line, int column)
    public record TypeInfo(String module, Map<String, String> types, List<Diagnostic> diagnostics)
    public AnalysisDatabase()
    public synchronized boolean setFileText(String file, String text)
    public synchronized void applyEdit(String file, VJavaSyntaxTree.Edit edit)
    public synchronized void removeFile(String file)
    public synchronized String fileText(String file)
    public synchronized Set<String> files()
    public synchronized long revision()
    public synchronized ParsedFile parse(String file)
    public synchronized Map<String, String> moduleIndex()
    public synchronized ModuleInterface moduleInterface(String file)
    public synchronized List<Symbol> symbols(String file)
    public synchronized TypeInfo types(String file)
    public synchronized List<Diagnostic> diagnostics(String file)
    public synchronized List<QueryEvent> trace()
    public synchronized List<QueryEvent> traceSince(int mark)
    public synchronized void clearTrace()
}
```

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
