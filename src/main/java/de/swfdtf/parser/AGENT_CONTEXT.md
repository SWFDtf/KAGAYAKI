# Package `de.swfdtf.parser` — AGENT_CONTEXT

## Zweck des Pakets
Vollständige `.vjava`-Skript-Pipeline von KAGAYAKI (Meilenstein M3 + M4): einrückungsbasierter Lexer (`VJavaLexer`), rekursiv-absteigender AST-Parser (`VJavaParser` / `VJavaAst`), rekursiver Projekt- und Asset-Scanner (`ProjectScanner`), In-Memory-Java-21-Compiler über `javax.tools.JavaCompiler` für `@->{ ... }<<`-Blöcke und benutzerdefinierte Klassen (`JavaBlockCompiler`, `VJavaExecutable`, `VJavaCompileException`), Expressions- und Bedingungs-Evaluator (`ConditionEvaluator`), die nicht-blockierende State-Machine-Skript-Laufzeit (`ScriptRuntime`) sowie der M4-Sitzungskoordinator (`ScriptSession`) für 4-Tier-Persistenz, deterministisches Rollback/Roll-Forward, `HistoryLog`, Save/Load, Lokalisierung und Meta-Progression.

Seit P0-Welle 7 (`#5223`, `#5224`, `#5226`) gibt es zusätzlich einen **verlustfreien, fehlertoleranten CST** (`VJavaCstParser`, Red-Green-Tree aus `GreenNode`/`SyntaxNode`, inkrementelles Reparsing mit `GreenNodeCache`), dessen Knotenarten und typisierte Fassaden aus der formalen Grammatik `src/main/resources/de/swfdtf/parser/vjava.ungram` generiert werden (`VJavaGrammarCodegen` → `VJavaSyntaxKind`, `VJavaCstNodes`, TextMate- und Tree-sitter-Grammatik). Der CST ergänzt die bestehende Pipeline für Werkzeuge (Language-Server, Editoren); Laufzeit und Linter nutzen weiterhin `VJavaLexer`/`VJavaParser`.

Seit P0-Welle 6 (`#1022`–`#1026`) zusätzlich die **getypte vJava-Kernsprache**, die strikt additiv neben den VN-Deklarationen in `.vjava`-Dateien steht (Top-Level-Schlüsselwörter `module`, `import`, `from`, `export`, `pub`, `def`, `async def`, `record`, `struct`, `enum`, `sealed enum`, `let`, `var`; vorher waren diese Zeilen ein Syntaxfehler): `VJavaParser` erfasst sie als `VJavaAst.CoreDeclaration`, `VJavaCoreParser` baut daraus `VJavaCoreAst`, `VJavaModuleSystem` linkt Module (Sichtbarkeit, Zyklen), `VJavaTypeChecker` prüft bidirektional mit Hindley-Milner-Inferenz, `VJavaCoreInterpreter` führt aus (Records/Enums als `VJavaAdtValue`, Coroutines über `CoroutineScheduler`) und `VJavaBytecodeEmitter` übersetzt die skalare Teilsprache über `VJavaSsaIr` und den eigenen `VJavaClassWriter` direkt in JVM-21-Bytecode.

**Warum ein eigener Class-File-Writer (`#1026`)?** Die Class-File-API `java.lang.classfile` ist erst in Java 24 final (22/23 Preview) und unter Java 21 nicht verfügbar; ASM o. Ä. wären neue Abhängigkeiten, `javac` widerspricht der Anforderung „ohne externen `javac`-Aufruf“. `VJavaClassWriter` schreibt daher Konstantenpool, `Code` und `StackMapTable` selbst. Statt `ClassFile.of().verify(...)` prüft `VJavaBytecodeEmitter.verify` die Klasse durch Laden und Linken mit dem HotSpot-Typprüf-Verifier.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.game` (API der eigenen Java-Klassen in `GameHost`, `ReflectiveGameClass`, `ScriptRuntime`, `GameCode`).
- `de.swfdtf.graphics.stage3d`: 3D-Buehnenzustand (`Stage3D`, `Stage3DSnapshot`, `Stage3DBuiltins`).
- `de.swfdtf.core` (`ProjectDescriptor` in `VJavaAst`, `ProjectScanner`, `ScriptSession`; `EngineAPI`, `EngineConfig` in `VJavaExecutable`, `JavaBlockCompiler`, `ScriptRuntime`, `ScriptSession`)
- `de.swfdtf.graphics` (`SceneController`, `SceneGraph`, `SpriteNode`, `TextTagParser` in `VJavaExecutable`, `JavaBlockCompiler`, `ScriptRuntime`, `ScriptSession`; `TextureManager` in `ScriptSession`)
- `de.swfdtf.graphics.stage3d` (`Stage3D` in `ScriptRuntime`)
- `de.swfdtf.math` (`Transform2D`, `ScreenShake` in `JavaBlockCompiler`, `ScriptRuntime`)
- `de.swfdtf.state` (`StateStore`, `PersistentAccess`, `SimpleStateStore`, `SimplePersistentAccess` in `VJavaExecutable`, `JavaBlockCompiler`, `ConditionEvaluator`, `ScriptRuntime`; `LocalizationManager`, `SaveSlotData` in `ScriptRuntime`, `ScriptSession`; `LocalizationManager`, `TranslationEntry` in `VJavaLocalizationBridge`; `RevertableStateStore`, `PersistentState`, `PreferencesState`, `SessionState`, `HistoryLog`, `SaveManager`, `AchievementManager`, `GalleryManager`, `EndingsManager` in `ScriptSession`)
- JDK-Module: `javax.tools.*` (`JavaCompiler`, `ForwardingJavaFileManager`, `DiagnosticCollector`) in `JavaBlockCompiler` und `VJavaCompileException`.
- JDK: `java.lang.invoke.*` (`MethodHandle`, `MethodHandles`, `MethodType`) in `VJavaBytecodeEmitter`; die vJava-Kernsprache (`VJavaCore*`, `VJavaTypeChecker`, `VJavaModuleSystem`, `CoroutineScheduler`, `VJavaSsaIr`, `VJavaClassWriter`, `VJavaBytecodeEmitter`) hat keine Abhängigkeiten außerhalb des eigenen Pakets — einzige Ausnahme: `CoroutineScheduler` nutzt `de.swfdtf.state.ScriptContinuation` für Save/Load (`#1038`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `GameDrawList` | `final class` | `GameCanvas`, die ein Bild als Befehlsliste (`GameDrawList.Command`: `Rect`, `Line`, `Image`, `Text`) festhält und genommene Eingaben mitschreibt (`GameDrawList.Input`, `usedActions`, `consumesClick`); Desktop und Web. `ScriptRuntime.drawGame(name, canvas)` füllt sie, `ScriptRuntime.clickSprite` ist der Treffertest für 2D-`@OnClick`. |
| `GameCode` | `final class` | Projektklassen aus `.java`-Dateien; Ladepunkt fuer vorkompilierte Klassen (`ScriptRuntime.setGameCode`). |
| `GameCodeCompiler` | `final class` | Uebersetzt die `.java`-Dateien mit `javac` (nur Desktop; `web/sub` ersetzt die Klasse). |
| `GameBytecode` | `record` | Uebersetzte Klassendateien mit Quellpfaden. |
| `GameClass` | `interface` | Eine Projektklasse aus Sicht der Laufzeit; Plattformen ohne Reflexion implementieren sie selbst. |
| `PrecompiledGame` | `record` | Beim Export uebersetzte Klassen und Bloecke in `game.vpak`/`game.jar` (`bytecode/kagayaki-java.bin`). |
| `GameFault` | `final class` | Ausnahme aus einer eigenen Java-Klasse. |
| `StaticGameClass` | `abstract class` | `GameClass` ohne Reflexion; der Web-Build erzeugt Unterklassen. |
| `ReflectiveGameClass` | `final class` | `GameClass` ueber Reflexion (paketintern). |
| `GameBytecodeCheck` | `final class` | Sperrliste auf dem Konstantenpool (paketintern). |
| `GameSaveCodec` | `final class` | Projektobjekte durch `SaveValueCodec` (paketintern; `web/sub` ersetzt die Klasse). |
| `GameHost` | `final class` | Objekte, Ereignisse, `@Save`, Spruenge je Laufzeit (paketintern). |
| `VJavaAst` | `final class` | Unveränderliches AST-Modell für `.vjava`-Skripte (`Statement`-Hierarchie, Deklarationen, `ScriptFileAst`, `ProjectAst`). |
| `LanguageEdition` | `enum` | Welle K-14 (`#5335`): Sprachversions-Edition einer `.vjava`-Datei aus dem Kopf (`// vJava-Edition: 1.1`); Edition `V1_1` ist der heutige Sprachstand, unbekannte Editionen werden mit `VJavaParseException` abgelehnt. `parse(Path, String)` parst editionsbewusst. |
| `VJavaAst.Statement` | `sealed interface` | Gemeinsamer Vertrag aller ausführbaren Statements innerhalb von Labels, `if`-Zweigen und `menu`-Optionen (27 Record-Varianten). |
| `VJavaAst.JavaBlockNode` | `record` | Eingebetteter nativer Java-Block (`@->{ ... }<<`) mit eindeutiger `id`, optionaler `description`, `code`, `sourceFile` und `lineNumber`. |
| `VJavaAst.HostCommandStatement` | `record` | Host-Befehl `vfx.<befehl>(...)` mit unausgewerteten Argumenttexten (`#4848`). |
| `ScriptRuntime.HostCommandHandler` | `@FunctionalInterface` | Vom Host je Namensraum registrierter Empfänger (`setHostCommandHandler`); ohne Empfänger `ScriptExecutionException` (`#4848`). |
| `VJavaAst.CharacterDef` | `record` | Charakterdefinition aus `define <id> = Character(...)` mit Farbe, Outline, Bild-/Voice-Tag, Textbox-Skin und Properties. |
| `VJavaAst.ImageDef` | `record` | Eigenständige Bildalias-Deklaration (`image <tag> [attrs...] = "<path>"`). |
| `VJavaAst.LayeredImageDef` | `record` | Mehrstufige Composite-Sprite-Definition (`layeredimage <name>:`) mit `AlwaysLayerEntry`, `GroupLayerEntry` (`AttributeEntry`) und `ConditionalLayerEntry`. |
| `VJavaAst.TransformDef` & `AtlStep` | `record` | Benannte ATL-Transformationsdefinition (`transform <name>:`) aus geschachtelten `AtlStep`-Animations- und Property-Schritten. |
| `VJavaAst.ScreenDef` & `ScreenItem` | `record` | Deklarative UI-Screen-Definition (`screen <name>(params):`) mit `modal`, `zorder` und rekursiven `ScreenItem`-Widgets. |
| `VJavaAst.TranslateBlock` & `TranslateEntry` | `record` | Lokalisierungsblock (`translate <lang> <id>:`) mit Original- und Übersetzungstexten. |
| `VJavaAst.LabelNode` | `record` | Benannter Skript-Einstiegspunkt (`label <name>:`) mit sequenzieller Statement-Liste. |
| `VJavaAst.ScriptFileAst` | `record` | Geparster AST einer einzelnen `.vjava`-Quelldatei vor der projektweiten Zusammenführung. |
| `VJavaAst.ProjectAst` | `record` | Global zusammengeführter Projekt-AST aus `ProjectScanner` inklusive `ProjectDescriptor`, Assets und Duplikat-Warnungen. |
| `VJavaParseException` | `class` | Ungeprüfte Ausnahme bei Lexer-, Einrückungs- oder Syntaxfehlern mit `sourceFile` und 1-basierter `lineNumber`. |
| `VJavaLexer` | `final class` | Zeilen- und einrückungsbewusster Lexer, der VN-Zeilen (`INDENT`/`DEDENT`/`LINE`) sauber von Java-Blöcken (`JAVA_BLOCK`) trennt. |
| `VJavaLexer.TokenType` | `enum` | Token-Kategorien: `INDENT`, `DEDENT`, `LINE`, `JAVA_BLOCK`, `EOF`. |
| `VJavaLexer.Token` | `final class` | Unveränderliches Token mit Typ, Quelldatei, Zeilennummer, Einrückungstiefe, Text, Java-Beschreibung und Java-Quellcode. |
| `VJavaParser` | `final class` | Rekursiv-absteigender Parser, der `Token`-Listen in `ScriptFileAst` überführt. `parse(Path, String, String targetId)` wertet vorher `@platform(...) { … }`-Blöcke über `core.PlatformBlockFilter` aus (Welle K-3, `#5461`). |
| `ProjectScanner` | `final class` | Rekursiver Scanner für `**/*.vjava`, `project.vjava.json` und `assets/` mit deterministischer Sortierung und Last-Wins-Duplikatwarnungen. |
| `VJavaCompileException` | `class` | Ausnahme bei Fehlern des In-Memory-Java-Compilers inklusive zeilen-gemappter `CompileDiagnostic`-Records und generiertem Quellcode. |
| `VJavaCompileException.CompileDiagnostic` | `record` | Strukturierter Compiler-Diagnoseeintrag (`blockId`, `sourceFile`, `lineNumber`, `columnNumber`, `kind`, `message`). |
| `VJavaExecutable` | `@FunctionalInterface` | Laufzeitvertrag für jedes in-memory kompilierte `@->{ ... }<<`-Snippet (`execute(state, persistent, engine, scene)`). |
| `JavaBlockCompiler` | `final class` | In-Memory-Java-21-Compiler; sammelt Imports, benutzerdefinierte Klassen/Typen (`VJavaUserTypes`) und Snippet-Klassen (`VJavaSnippet_<i>`). |
| `JavaBlockCompiler.CompiledProjectBlocks` | `final class` | Registry aller kompilierten `VJavaExecutable`-Instanzen und des zugehörigen In-Memory-`ClassLoader` inklusive `loadUserType`/`findUserType`. |
| `ConditionEvaluator` | `final class` | Rekursiv-absteigender Ausdrucks- und Bedingungs-Evaluator für Arithmetik, Vergleiche, Logik, Ternär-Operator, Reflexions-/Getter-Zugriff, Indexierung und Methodenaufrufe. Index außerhalb des Bereichs (Liste/String/Array) → `IllegalArgumentException` statt roher `IndexOutOfBoundsException` (P0-Welle 22, Fuzzing-Fund `#3223`). |
| `MemberAccess` | `final class` (paketintern) | Reflexions-Zugriffsprüfungen (Module, `trySetAccessible`) für `ConditionEvaluator`; der Web-Build ersetzt die Klasse (`#5435`). |
| `ScriptRuntime` | `final class` | Nicht-blockierende State-Machine-Skript-Laufzeit mit Dialogue/Menu/Input/Pause-Zuständen, ATL-/Scene-/`LayeredImage`-Anbindung (`SceneController.setStateContext` & `registerLayeredImage`), Audio-Bridge, Live-Lokalisierung (`LocalizationManager`), M4-Snapshot-Hooks, `SaveSlotData.SavedScriptPosition`-Serialisierung, `getScriptCallStack()` (`#5830`) sowie `addLabelListener`/`addEndListener` (`#5836`). |
| `ScriptRuntime.Status` | `enum` | Laufzeitzustände: `READY`, `WAITING_DIALOGUE`, `WAITING_MENU`, `WAITING_INPUT`, `PAUSING`, `ENDED`. |
| `ScriptRuntime.DialoguePrompt` | `record` | Aktive Dialogzeile während `WAITING_DIALOGUE` inklusive `lineId`, interpoliertem Text, Voice-Pfad, `alreadyRead` und `nvlMode`. |
| `ScriptRuntime.ChoiceOption` & `MenuPrompt` | `record` | Evaluierte Auswahloptionen (`enabled`, `visible`) und aktiver Menü-Prompt (inklusive `timeoutSeconds` / `remainingSeconds`). |
| `ScriptRuntime.InputPrompt` | `record` | Aktiver Texteingabe-Prompt (`targetVar`, `prompt`, `defaultValue`, `allowChars`, `maxLength`). |
| `ScriptRuntime.AudioBridge` & `AudioEvent` | `interface` / `record` | Entkoppelte Audio-Rückrufschnittstelle (`play`, `queue`, `stop`, `voice`) und protokolliertes Audio-Ereignis. |
| `ScriptRuntime.StackFrame` & `ExecutionSnapshot` | `record` | Call-/Block-Stackframe und unveränderlicher Ausführungs-Snapshot für Subroutinen und deterministisches M4-Rollback. |
| `ScriptRuntime.LoopState` | `record` | Stand einer laufenden `repeat`-/`while`-Schleife je Stapeltiefe; Teil von `ExecutionSnapshot` (Rollback) und je Block-Frame im Spielstand (`SavedStackFrame.block`/`loopRemaining`/`loopIterations`). Ohne diese Felder (alte Stände) wählt das Laden den Block passend zum gespeicherten Prompt. |
| `ScriptSession` | `final class` | M4-Laufzeitsitzungskoordinator, der `ScriptRuntime` mit 4-Tier-Persistenz (`SessionState`, `RevertableStateStore`, `PersistentState`, `PreferencesState`), `HistoryLog`, `SaveManager`, `LocalizationManager`, Meta-Managern (`AchievementManager`, `GalleryManager`, `EndingsManager`) und aktiver Mod-Quelle (`setActiveModsSupplier`/`getActiveMods`, `#5850`) verdrahtet. |
| `ScriptProfiler` | `final class` | Laufzeit-Profiler für Label-/Statement-Ausführungszeiten (`LabelProfile`, Hit-Counts, `hottestLabel()`, `topLabels(int)`, Bericht). |
| `WatchpointEvent` | `record` | Unveränderliches Änderungsereignis für überwachte `StateStore`-Schlüssel (`previousOptional()`, `newOptional()`). |
| `VariableWatchpointManager` | `final class` | Überwacht `StateStore`-Variablen auf Änderungen oder Bedingungserfüllung (`watchKey`, `watchWhen`, `checkAll`) inklusive Historie. |
| `MacroRegistry` | `final class` | Text-Makro-Registry (`{{macro}}`) mit Zyklus-/Tiefenprüfung (`IllegalStateException`) und `Optional`-Lookup. Blockmakros `macro name(a):` expandieren seit Welle K-15 (`#5323`) auch verschachtelt (`fromSource`, `calledMacro`, `expansionStages`; Zyklus ⇒ `VJavaParseException`). |
| `TypeSafeStateView` | `final class` | Typsichere Lese-Fassade über `StateStore` mit `Optional<String|Integer|Long|Double|Boolean|BigDecimal|T>`-Methoden. |
| `VJavaLocalizationBridge` | `final class` | Brücke zwischen `VJavaAst.ProjectAst` und dem AST-freien `LocalizationManager` (`indexProject`, `toTranslationBlocks`, `extractTranslationTemplate`). |
| `HotReloadWatcher` | `final class` | Nicht-blockierender Polling-Dateiwächter für `**/*.vjava` und `project.vjava.json` (`ReloadDelta` mit `added`/`modified`/`deleted`). |
| `ScriptDebugger` | `final class` | Interaktiver AST-Statement-Debugger (`Breakpoint`, `DebugMode`, `stepInto`, `stepOver`, `continueExecution`, Call-Stack-Zusammenfassung). Nach `attach`: Halt vor der Anweisung, bedingte Breakpoints mit `HitCondition` (`#1240`), `addPauseListener`, `addStopListener`/`getPausedStatement` (`#5279`, Anhalten auch bei von der Engine getriebener Laufzeit), `stepBack`/`reverseContinue` (`#1242`). |
| `DebugHistory` | `final class` (package-private) | `#1242`: Variablen, Bühne, Position und Schleifen als Deltas im `TimeTravelSnapshotRing`; Grundlage von `ScriptDebugger.stepBack`/`reverseContinue` nach `attach(runtime)`. |
| `WatchExpressionEvaluator` (+ `WatchNode`, `WatchResult`) | `final class` / `record`s | `#1241`: bleibende Watch-Ausdrücke mit Objektbaum (Map, Liste, Felder; Tiefe 4, Zyklenschutz) und Inline-Diagnose je Eintrag. |
| `ScriptStackInspector` (+ `Frame`) | `final class` / `record` | `#1265`: Callstack samt Variablenstand je `call`-Scope |
| `WatchedStateStore` | package-private `record` | `#1263`: State-Sicht für Java-Blöcke bei aktiven Watchpoints |
| `IncrementalScriptDocument` (+ `SyntaxRun`) | `final class` / `record` | `#1232`: inkrementelles Dokument über `VJavaCstParser.reparse`; Syntax-Runs und Fehler je Top-Level-Knoten zwischengespeichert. |
| `ScriptExecutionException` | `class` | Laufzeitausnahme bei Verstößen gegen Skript-Schutzgrenzen (z. B. `while`-Iterationslimit). |
| `AstJsonSerializer` | `final class` | Strukturierter JSON-Export von `VJavaAst.ProjectAst` für externe Story-, LQA- und CI-Werkzeuge; `cstToJson(String)` exportiert zusätzlich den verlustfreien CST mit Kind, Offsets und Token-Text (`#5387`, Schema-Validierung offen). |
| `SourceDecoder` | `final class` | Kodierungserkennung für Skriptquellen (`#5400`): UTF-8 mit/ohne BOM, UTF-16 mit BOM, Shift_JIS; `decode(byte[])` liefert `Decoded(text, charset)`. Genutzt von `VJavaParser.parse(Path)` und `VJavaLexer.tokenize(Path)`. |
| `AnsiHighlighter` | `final class` | ANSI-Syntaxhervorhebung von vJava-Quelltext auf Basis des CST (`#5386`); `colorAllowed(env, terminal)` respektiert `NO_COLOR`, `TERM=dumb` und Nicht-Terminal-Ausgabe. |
| `TextMateGrammarGenerator` | `final class` | Generator für offizielle TextMate-Syntaxgrammatik (`vjava.tmLanguage.json`) aller DSL-Schlüsselwörter. |
| `VJavaReplEvaluator` | `final class` | Interaktiver Einzelzeilen-REPL-Evaluator für Live-`.vjava`-Befehle und `?`-Ausdrücke in `ScriptRuntime`. |
| `ScriptCoverageTracker` | `final class` | Laufzeit-Coverage-Tracker für Statement- und Branch-Abdeckung je `.vjava`-Datei. |
| `VJavaDslReferenceGenerator` | `final class` | Automatischer Markdown-Referenz-Generator inklusive Parse-Verifikation für jedes `VJavaAst.Statement`. |
| `CompiledScriptBundle` | `final class` | CRC32-geschützte Binärserialisierung voraufgelöster Labels und vorkompilierter JVM-Bytecode-Pakete für `.vpak`-Sofortstart ohne `javac` (`#0080`). |
| `AotSupport` | `final class` | Helfer für den aus `.vjava` erzeugten Java-Code (Listen, Maps, lange und verschlüsselte Texte). |
| `CompiledScripts` | `interface` | Von der Einstiegsklasse eines JAR-Exports implementiert: ASTs aller Skriptdateien. |
| `CompiledGameJar` | `final class` | Liest `game.jar` (`ResourceProvider`): Projektdateien, Skript- und Blockklassen ohne JDK. |
| `VJavaAst.CoreDeclaration` | `record` | Unverändert erfasste Kerndeklaration (`keyword`, rekonstruierter `source` inkl. eingerücktem Rumpf, `sourceFile`, `lineNumber`); neue 13. Komponente `coreDeclarations` von `ScriptFileAst` (12-Argument-Konstruktor bleibt erhalten). |
| `VJavaCoreAst` | `final class` | AST der Kernsprache: `Pos`, `TypeRef` (`NamedTypeRef`, `FunctionTypeRef`), `ModuleUnit`, `ImportDecl`/`ImportItem`, `Decl` (`FunctionDecl`, `RecordDecl`+`RecordKind`, `EnumDecl`+`VariantDecl`, `LetDecl`, `ExportDecl`), `Stmt` (`LetStmt`, `AssignStmt`, `FieldAssignStmt`, `ExprStmt`, `ReturnStmt`, `IfStmt`/`CondBranch`, `WhileStmt`), `Expr` (Literale, `Name`, `FieldAccess`, `Call`, `Lambda`, `Binary`, `Unary`, `IfExpr`, `Match`/`MatchArm`, `Await`) und `Pattern` (`WildcardPattern`, `BindPattern`, `LiteralPattern`, `CtorPattern`) (`#1022`–`#1025`). |
| `VJavaCoreParser` | `final class` | Parser der Kernsprache auf Basis von `VJavaLexer` (Zeilen/Einrückung) plus Zeilen-Tokenizer; `parse`, `parseScriptFile`, `defaultModuleName`, `TOP_LEVEL_KEYWORDS`. |
| `VJavaCoreDesugarer` | `final class` | Löst Spracherweiterungen auf den bestehenden AST auf: hygienische `defmacro`/`quote`/`unquote`-Makros (`#1052`), Destructuring (`#1054`), `?` für `Result`/`Option` (`#1057`), benannte/Standard-/variadische Argumente (`#1062`). Der Parser bildet zudem `extend` (`#1055`), `\|>`/`>>` (`#1059`), Comprehensions (`#1060`) und `gen fn`/`yield` (`#1061`) ab. |
| `VJavaAstMapper` | `class` | Strukturerhaltende Umschreibung von Anweisungen, Ausdrücken und Mustern (Grundlage des Desugarers). |
| `VJavaPatternCoverage` | `final class` | Maranget-Algorithmus für verschachtelte Vollständigkeit (mit Gegenbeispiel) und unerreichbare `match`-Zweige (`#1063`). |
| `VJavaDiagnostic` | `record` | Diagnose (`Code`, `Severity`, Meldung, Position); `VJavaDiagnostic.Code` (u. a. `TYPE_MISMATCH`, `CYCLIC_MODULE_IMPORT`, `SYMBOL_NOT_EXPORTED`, `NON_EXHAUSTIVE_MATCH`, `AWAIT_POSITION`, `UNSUPPORTED_BYTECODE`), `VJavaDiagnostic.Severity`, Ausnahme `VJavaDiagnostic.CompilationFailure`. |
| `VJavaType` | `sealed interface` | Semantische Typen: `Con` (Primitive `Int`/`Float`/`Bool`/`String`/`Unit`, `Async[T]`, ADTs), `Fun`, veränderliche Typvariable `Var` mit `Constraint` (`ORDERED`/`ADDABLE`/`NUMERIC`), `Scheme`; `prune`, `resolve`, `show` (`#1022`). |
| `VJavaTypeChecker` | `final class` | Bidirektionaler Typprüfer mit Hindley-Milner-Inferenz (Let-Ebenen, SCC-weise Generalisierung, Let-Polymorphie für lokale Lambdas, generische ADTs, Erschöpfungsprüfung); `VJavaTypeChecker.Result` mit `typeOf`, `scheme`, `exprType` (`#1022`). |
| `VJavaModuleSystem` | `final class` | Linker: `LinkedModule` (Symboltabellen, Exporte, Namensräume), `SymbolRef`/`SymbolKind`, `Lookup`, `LinkResult`; Zyklenerkennung (`CYCLIC_MODULE_IMPORT`) und topologische Ordnung (`#1024`). |
| `VJavaAdtValue` | `final class` | Laufzeitwert für `record`/`struct`/Enum-Variante mit `Descriptor`/`Kind` und struktureller `equals`/`hashCode` (`#1023`). |
| `VJavaCoreInterpreter` | `final class` | Übersetzt Module in slot-adressierte Ausdrucksknoten und flache Op-Arrays (Stackless-Coroutine-Compiler) und führt sie aus; `fromSource`, `fromUnits`, `fromChecked`, `call`, `global`, `invoke`, `output`, `traceSnapshot` (`#1023`, `#1025`). |
| `CoroutineScheduler` | `final class` | Deterministischer, einthreadiger Scheduler für `async def` (`spawn`, `update(dt)`, `activeCount`); `CoroutineScheduler.Coroutine` = Programmzähler + Slot-Frame (`#1025`); `capture()`/`restore(...)` über `ScriptContinuation`, `Coroutine.line()`/`locals()` (`#1038`). |
| `VJavaConcurrency` | `final class` | P1-Welle 11b (`#1032`, `#1033`): Laufzeitmodell für `Channel` (Ringpuffer, FIFO-Wartelisten, Kapazität 0 = Rendezvous, `close`), `SelectWait`/`ChannelOp` (erster bereiter Zweig in Deklarationsreihenfolge, `else` blockiert nie), `TaskScope` (Kinder, `cancelAll`, `childFailed`), `GroupAwait` (`ALL`/`RACE`/`JOIN`) und `Failure`. Rein kooperativ, einthreadig, deterministisch. |
| `VJavaSsaIr` | `final class` | SSA-IR nach Braun et al. (`Function`, `Block`, `Value`, `ValueKind`, `ValueType`, `TerminatorKind`, `Signatures`, `UnsupportedConstructException`) inkl. Trivial-Phi-Elimination, `dump`, `verifySingleAssignment` (`#1026`); seit `#5227` Quellpositionsanker `Value.pos()` und `Block.terminatorPos()` (Grundlage von KIR in `de.swfdtf.tools.KagayakiIr`). |
| `VJavaClassWriter` | `final class` | Minimaler Class-File-Writer (Version 65): Konstantenpool, `MethodWriter` mit `Label`-Sprungkorrektur, Stapeltiefe und `StackMapTable`-`full_frame`s (`#1026`). |
| `VJavaBytecodeEmitter` | `final class` | Typgeprüfter AST → `VJavaSsaIr` → `.class`-Bytes ohne `javac`; `emit`, `verify`, `Emitted` (`define`, `handle`) (`#1026`). |
| `VJavaCstParser` | `final class` | Fehlertoleranter, verlustfreier CST-Parser (`#5223`): Lexer mit Trivia (Whitespace, Zeilenumbrüche, `#`/`//`-Kommentare) und `ERROR_TOKEN`s, zeilen-/einrückungsbasierte Anweisungen, Pratt-Ausdrucksparser, `ERROR`-Knoten für unerwartete bzw. (leer) fehlende Elemente; `parse`, `print`, `tokenize`, inkrementelles `reparse` über Top-Level-Anker (`#5224`). |
| `VJavaSyntaxTree` | `final class` | CST eines Dokuments (Text, Green-Wurzel, `GreenNodeCache`): `root`, `sourceFile`, `print`, `errors`, `reparse`; `VJavaSyntaxTree.Edit` (Textänderung, `apply`), `VJavaSyntaxTree.Reparse` (inkrementell?, neu geparster Bereich, übernommene Wurzelkinder), `VJavaSyntaxTree.SyntaxError`. |
| `GreenElement` | `sealed interface` | Unveränderliches, positionsfreies Green-Element (`kind`, `width`, `appendText`) (`#5224`). |
| `GreenToken` | `final class` | Green-Blatt: Token-Art + exakter Text. |
| `GreenNode` | `final class` | Green-Knoten: Art, Kinder, summierte Breite; Identität = strukturelles Sharing (`childCount`, `child`, `children`, `firstToken`, `text`). |
| `GreenNodeCache` | `final class` | Internierung von Token (Art, Text) und kleinen Knoten (≤ `MAX_INTERNED_CHILDREN` Kinder, nach Kind-Identität); `token`, `node`, `size`, `hits`, `misses` (`#5224`). |
| `SyntaxElement` | `sealed interface` | Red-Fassade mit Position und Elternzeiger (`kind`, `parent`, `offset`, `endOffset`, `text`, `green`). |
| `SyntaxNode` | `final class` | Red-Knoten, Kinder lazy (`root`, `children`, `childNodes`, `descendants`, `tokens`, `tokenAt`, `ancestors`, `dump`). |
| `SyntaxToken` | `final class` | Red-Token. |
| `VJavaSyntaxKind` | `enum` | **Generiert** aus `vjava.ungram`: Token-Arten (Trivia, Literale, `ERROR_TOKEN`, Schlüsselwörter `*_KW`, Interpunktion) und CST-Knotenarten inkl. `ERROR`; `VJavaSyntaxKind.Category`, `PUNCTUATION`, `keyword`, `isToken`, `isTrivia`, `isKeyword`, `text` (`#5226`). |
| `VJavaCstNodes` | `final class` | **Generiert** aus `vjava.ungram`: typisierte AST-Fassaden je Regel (z. B. `VJavaCstNodes.LabelDecl`, `VJavaCstNodes.FnDecl`, `VJavaCstNodes.BinExpr`) mit Kind-/Token-Zugriffen, Kategorien als `sealed interface` (`VJavaCstNodes.Item`, `VJavaCstNodes.Expr`, `VJavaCstNodes.TypeRef`), `VJavaCstNodes.AstNode`, `VJavaCstNodes.ErrorNode`, `cast` (`#5226`). |
| `VJavaGrammarCodegen` | `final class` | Codegenerator der Grammatik `src/main/resources/de/swfdtf/parser/vjava.ungram` (Single Source of Truth): erzeugt `VJavaSyntaxKind`, `VJavaCstNodes`, `generated/vjava.tmLanguage.json` und `generated/tree-sitter-vjava/grammar.js`; `generate`, `verify`, `write`, `parseGrammar`, `main`; `VJavaGrammarCodegen.Grammar` (`#5226`). Neu erzeugen: `./gradlew generateVJavaGrammar`. |
| `CldrPluralRules` | `final class` | P0-Welle 10 (`#2623`): CLDR-44-Plural- und Ordinalregeln für `en de pl ru ar ja zh fr ga cy he vi` (plus `es it pt nl ko`), aus CLDR-Regelsyntax in einen AST (`Condition`: `Or`, `And`, `Relation`) kompiliert; `Category`, `Operands` (`n i v w f t e`), Sprach-Aliase (`deutsch` → `de`). |
| `IcuMessageCompiler` | `final class` | ICU-MessageFormat-Parser/-Compiler (`#2623`): verschachtelte `plural`/`selectordinal` (Offset, `=n`, `#`), `select`, `number` (Stile + Skeletons), `date`/`time` (Stile + Skeletons), Apostroph-Quoting; Ergebnis `CompiledMessage` mit typgeprüftem Knotenbaum (`Node`: `Text`, `SimpleArg`, `NumberArg`, `DateArg`, `PluralArg`, `SelectArg`, `Pound`) und Argument-Typsignatur (`ArgType`); `compileAll` für Build-Validierung. |
| `VJavaAudioAst` | `final class` | P0-Welle 11 (`#2025`): AST der Adaptive-Music-/DSP-Graph-DSL — `SourceSpan` (1-basierte Zeile/Spalte, `endColumn` exklusiv), `Property` (`key`, Rohwerte, `value`, `number`), `sealed interface AudioDeclaration` mit `MusicGraphDecl` (+ `MusicStateDecl`, `TransitionDecl`, `StingerDecl`), `DspBusDecl`, `DspNodeDecl`, `AudioZoneDecl`; kanonischer Drucker `print` (Round-Trip), `unquote`. Neue 14. Komponente `audioDeclarations` von `ScriptFileAst` (13-Argument-Konstruktor bleibt erhalten). |
| `VJavaAudioDslParser` | `final class` | Parser der Audio-DSL (`#2025`) auf `VJavaLexer`-Tokens plus `VJavaLexer.splitDslWords`; `parse(sourceFile, source)`, `parseDeclaration(tokens)`, `isTopLevelKeyword`; semantische Prüfungen (Zustands-/Stinger-Referenzen, Duplikate). Von `VJavaParser` für `music_graph`/`dsp_bus`/`dsp_node`/`audio_zone` auf oberster Ebene aufgerufen (strikt additiv). |
| `VJavaStage3DDslParser` | `final class` | Paketintern: Zeilen von `object3d`/`room3d` und 3D-Anweisungen. |
| `Stage3DInterpreter` | `final class` | Paketintern: fuehrt 3D-Anweisungen auf der `Stage3D` aus. |
| `Stage3DMeshLoader` | `final class` | Modelldreiecke (glTF, OBJ) fuer die 3D-Kollision; vom Coordinator als Dienst registriert. |
| `VJavaLexer.DslWord` | `record` | Wort-Token einer Audio-DSL-Zeile (`text`, `startOffset`, `endOffset`); `VJavaLexer.AUDIO_DSL_KEYWORDS`/`AUDIO_DSL_TOP_LEVEL_KEYWORDS` (`#2025`). |
| `NarrativeSymbolResolver` | `final class` | P0-Welle 12 (`#4227`): Compiler-Pass zur Auflösung narrativer Referenzen über mehrere `.vjava`-Story-Pakete — `jump`/`call` (inkl. Menü-Sprungzielen, Menü-Timeouts, Ereignis-Auslösern) gegen alle Labels, Flags (freie Bezeichner in Bedingungen) gegen `default`/`$`/lokale/`input`-Variablen, Charakter-IDs, Java-Block-Schlüssel und externe Deklarationen, `codex://`/`evidence://`-URIs in Dialog-/Menütexten gegen extern deklarierte Einträge. Diagnosen `NAR_ERR_UNRESOLVED_REF` (Datei + Zeile) und `NAR_ERR_DUPLICATE_DEF`; `RefKind`, `Reference`, `Diagnostic`, `Result`. |
| `VJavaInputAst` | `final class` | P1-Welle 3 (`#2445`): Unveränderliches AST-Modell für deklarative `input_set`-, `combo`- und `trigger_profile`-Blöcke (`InputDeclaration`, `InputSetDecl`, `ActionBindingDecl`, `ActionValueType`, `ComboDecl`, `TriggerProfileDecl`). Neue 15. Komponente `inputDeclarations` in `ScriptFileAst` bzw. 17. Komponente in `ProjectAst` (abwärtskompatible Konstruktoren bleiben erhalten). |
| `VJavaInputDslParser` | `final class` | P1-Welle 3 (`#2445`): Parser, statischer Typ-/Konfliktprüfer und Compiler für `input_set`/`combo`/`trigger_profile` (inkl. Zykluserkennung über Action-Layer und Prüfung undefinierter Aktionsnamen mit Linter-Code `KGY-INP-104`); integriert in `VJavaParser`, `ProjectScanner` und `tools.VJavaLinter`. |
| `VJavaPhysicsAst` | `final class` | P1-Welle 22 (`#3644`): AST der Physik-Annotationen — `Annotation` (`name`, `arguments` als `Double`/`Boolean`/`String`/`List<Double>`, `number`/`flag`/`numbers`) und `BodyDecl` (`name`, `annotations`, `find`). |
| `VJavaPhysicsDslParser` | `final class` | P1-Welle 22 (`#3644`): Parser und semantische Prüfung von `@Rigidbody`/`@BoxCollider`/`@SphereCollider`/`@CapsuleCollider`/`@Trigger` + `body <Name>`; `isTopLevelStart`, `parse(file, source)`, `parseDeclaration`; von `VJavaParser` als `CoreDeclaration` mit Schlüsselwort `body` abgelegt, Lowering in `de.swfdtf.physics.PhysicsBodyCompiler`. |
| `VJavaTilemapDslParser` | `final class` | P1-Welle 23 (`#3833`): `@tilemap(width,height,tileSize,atlas)`, `@layer(name,atlas,parallax,after)`, `@autotile(layer,rule)` + `tilemap <Name>`; `isTopLevelStart`, `parse`, `parseDeclaration` (Syntax, `VJavaParseException`), `validate(decls, atlasExists)` → `Diagnostic` `WLD-104` (Atlas fehlt, Ebenenzyklus) / `WLD-105` (unbekannte Ebene), `drawOrder`; als `CoreDeclaration` mit Schlüsselwort `tilemap` abgelegt, vom `VJavaLinter` geprüft. |
| `VJavaTilemapAst` | `final class` | Records `Layer`, `AutoTile`, `TilemapDecl`, `Diagnostic` der Tilemap-DSL (`#3833`). |
| `VJavaSsaOptimizer` | `final class` | P1-Welle 12 (`#1034`): In-place-Optimierung der `VJavaSsaIr.Function` bis zum Fixpunkt (Constant Folding, `Int`-Identitäten, Copy Propagation über triviale Phis, Branch Folding, Entfernen unerreichbarer Blöcke, Verschmelzen von Geradeausblöcken, Dead-Code-Elimination); `Report`. Ganzzahl-Division/Rest mit nicht konstantem oder 0-Divisor und `CALL` zählen als Nebenwirkung. Opt-in über `VJavaBytecodeEmitter.emit(checked, module, true)`. |
| `VJavaAudioGraphAnalyzer` | `final class` | P1-Welle 12 (`#2049`): Analyse der Audio-DSL (`Code`: `AUDIO_GRAPH_CYCLE`, `STEM_DURATION_MISMATCH`, `UNREACHABLE_MUSIC_STATE`, `MISSING_STEM_FILE`, `STEM_SAMPLE_RATE_MISMATCH`; `Finding` mit Datei/Zeile/Spalte; `StemProbe`/`StemInfo` liefern Dateimetadaten). Aufgerufen von `tools.VJavaLinter`. |
| `IcuMessageExtractor` | `final class` | P1-Welle 12 (`#2648`, `#2628`): findet ICU-`plural`/`selectordinal`/`select`-Ausdrücke in Textzeilen (`findExpressions`, `arguments`), zerlegt sie in `Slot`s je Fallkette (`decompose`) und erzeugt Zielsprach-Gerüste mit allen CLDR-Kategorien (`skeleton`). `VJavaLocalizationBridge.extractTranslationTemplate` belegt damit die Übersetzungszeile vor. |
| `CodexLinkTokenizer` | `final class` | P1-Welle 12 (`#4232`): Inline-Tokenizer für `[[codex:id\|Text]]`/`[[ev:id]]` in Dialogzeilen (`tokenize`, `render`, `links`, `plainText`; `Text`/`Tag`/`Link` mit zeichengenauen Offsets; `\[[codex:` escaped ein literales Präfix). |
| `InkJsonTranspiler` | `final class` | P1-Welle 12 (`#4234`): übersetzt kompilierte `.ink.json`-Stories (Knots, Stitches, Gathers, Choices, Diverts, Tunnel, Variablen, Glue, Tags) in `.vjava`-Labels; `transpile(json)` liefert `Result` inkl. `unsupported()`-Liste. |
| `YarnLexer` | `final class` | P1-Welle 12b (`#4235`): Lexer für `.yarn`-Dateien (`tokenize`): `Token(kind, line, indent, text, arg, tags)` mit `Kind` `HEADER`/`BODY_START`/`NODE_END`/`TEXT`/`OPTION`/`COMMAND`; trennt `#line:`-Tags und Inline-`<<if>>` an Options ab. |
| `YarnImporter` | `final class` | P1-Welle 12b (`#4235`): Parser/Generator `.yarn` → `.vjava` (`importYarn`): Nodes → Labels (+ `label start:`-Alias), `<<if/elseif/else>>`, `<<set>>`/`<<declare>>` → `$`/`default`, `->`-Shortcut-Options → `menu:` mit Blockauswahlen, `<<jump>>`/`<<stop>>`, Sprecher → `define … Character`, `{$v}` → `[v]`; `Result` mit Statistik, `LineInfo`-Tags und `warnings()`. |
| `DialogueBeatTokenizer` | `final class` | P1-Welle 12b (`#4247`): Inline-Parser für `[beat Nms]`, `[breath]`, `[overlap ±Nms]`, `[cut]` (`tokenize`, `displayText`); `Result(displayText, beats)` mit `Beat(kind, valueMs, textIndex, sourceStart, sourceEnd)`; `[var]`, `[[`, `[beat abc]` bleiben Text, `\[` escaped. |
| `RecoveryStrategy` | `final class` | P1-Welle 12b (`#5247`): tokenbasierte Fehlerwiederherstellung für `.vjava` (`recover`): Token-Einfügung für fehlende `)`/`]`/`}` und Blockdoppelpunkte, Panic-Mode (Sync = Anweisungsende) für Strings/Java-Blöcke und überzählige Klammern; eine `Diagnostic` je Ursache, `Result.repaired()` parst im `VJavaCstParser` fehlerfrei. Nicht in den `VJavaCstParser` eingebaut (Vorverarbeitung). |
| `LineIndex` | `final class` | P1-Welle 12b (`#5248`): Positionstabelle für Byte-Offset (UTF-8) ↔ UTF-16-Offset ↔ `Position(line, column)` (0-basiert); CRLF/LF/CR, Surrogatpaare, bijektiv über alle Zeichengrenzen; `positionAtByte`, `byteOffset`, `positionAtChar`, `charOffset`, `byteToChar`, `charToByte`. |
| `ModalLexer` (+ `Mode`, `Kind`, `Token`, `LexError`, `Result`) | `final class` / `enum`s / `record`s | Welle K-4 (`#5299`): Lexer mit Modi `CODE`, `STRING`, `INTERPOLATION`, `MARKUP`, `JAVA`, `GLSL`; verschachtelte `[ausdruck]`-Interpolation mit Strings beliebiger Tiefe, Inline-Tags `{name=wert}`, Java-Blöcke (`}<<` in Java-Strings beendet nicht) und GLSL nach `/*glsl*/` bzw. `#version`; verlustfrei (`Result.join()`), Fehler mit Zeile/Spalte. Eigenständig, vom `VJavaLexer` unabhängig. |
| `DialogueMarkupParser` (+ `Node`, `Text`, `Interpolation`, `Cue`, `Tag`, `Diagnostic`, `Problem`, `Result`) | `final class` / `sealed interface` / `record`s / `enum` | Welle K-4 (`#5300`): parst Inline-Tags in Dialogtexten (`{b}…{/b}`, `{color=#f00}`, `{w=0.5}`, `{nod}`) zu einem Teilbaum; unbalancierte Tags als `Diagnostic` mit Offset, Länge, Zeile und Spalte (`UNCLOSED_TAG` an der öffnenden, `UNEXPECTED_CLOSE` an der schließenden Klammer); `parse(text[, baseLine, baseColumn])`; `{{`/`[[` sind Escapes, ICU-Platzhalter bleiben Text. |
| `TextMateGrammarEmitter` | `final class` | Welle K-4 (`#5298`): `emit(ungram)` liefert `vjava.tmLanguage.json`; `embedLanguages` ergänzt Interpolation, Inline-Tags, Hex-Farben, Java- (`source.java`) und GLSL-Einbettung (`source.glsl`) und wird von `VJavaGrammarCodegen` aufgerufen. Test-Engine: `TextMateTestTokenizer` (src/test), Beispiele unter `src/test/resources/de/swfdtf/parser/textmate`. |
| `DocCommentParser` (+ `DocComment`) | `final class` / `record` | Welle K-4 (`#5301`): parst `///`-Zeilen zu Fließtext, `@param`-Einträgen, `@returns` und Querverweisen `[[name]]`; `toMarkdown(linkFor)` setzt aufgelöste Verweise als Links, unbekannte bleiben Text. |
| `GrammarFuzzer` | `final class` | Welle K-4 (`#5303`): erzeugt vJava-Programme aus den `ebnf`-Regeln der Referenz (`fromEbnf(text)`, `program(seed)`, `ruleNames()`); Ableitung mit Längen- und Tiefengrenze, danach beschädigte Varianten je Seed; reproduzierbar über den Seed. |
| `PrattExpressionParser` (+ `Expr`, `Operator`, `Assoc`) | `final class` | Welle K-14 (`#5331`): Pratt-Parser mit Präzedenztabelle wie `ConditionEvaluator`, eigene Infix-/Präfix-Operatoren registrierbar. |
| `LayoutResolver` (+ `Kind`, `LayoutToken`, `Result`) | `final class` | Welle K-14 (`#5332`): Offside-Regel mit virtuellen `INDENT`/`DEDENT`; genau eine Diagnose `MIXED_INDENTATION` bei gemischten Tabs/Leerzeichen. |
| `SyntaxExtensionRegistry` (+ `Match`) | `final class` | Welle K-14 (`#5333`): deklarative Plugin-Statements (`quest start {name:string}`) als `HostCommandStatement`; von Parser, Formatter und semantischen Token genutzt (`global()`). |
| `VJavaDerive` (+ `Trait`) | `final class` | `@derive(Eq, Hash, Json, Debug)` vor `record`/`struct`/`enum`; `elaborate(unit)` leitet aus dem AST ab (`#1116`). |
| `VJavaQuasiQuotes` (+ `SvgPath`, `PathSegment`, `Color`, `QuoteError`) | `final class` | `path"…"`, `regex"…"`, `color"…"`: Prüfung beim Parsen, Konstante in `StringLit.constant()` (`#1117`). |
| `ReactiveSignals` (+ `SignalException`) | `final class` | `signal $a = …` mit DAG, `CYCLIC_SIGNAL_GRAPH`, topologische Ein-Pass-Propagation (`#1118`). |
| `VJavaBudgetScheduler` | `final class` | Zeitbudget je Frame, Unterbrechung an Schleifenkanten (`#1120`). |
| `VJavaSlotCoalescer` | `final class` (paketsichtbar) | Lebendigkeit + Graphfärbung der JVM-Local-Slots im Bytecode-Emitter (`#1121`). |
| `VJavaSpecializer` | `final class` | `monomorphize` (skalare Generics, `#1122`), `devirtualize` (Trait-Aufrufe auf Skalaren, `#1123`). |
| `VJavaLoopUnroller` | `final class` | Entrollt Zählschleifen in `@hot`-Funktionen (`#1124`). |
| `VJavaAotConfig` | `final class` | `reflect-config.json` aus emittiertem Bytecode (`#1125`). |
| `VJavaTreeShaker` | `final class` | `shake`, `writeReleaseBytecode` (`#1126`). |
| `VJavaCapabilityChecker` (+ `Capability`, `Violation`) | `final class` | Statische Sandbox-Prüfung vor der Bytecode-Erzeugung (`#1129`). |
| `ExpectedTokenReporter` (+ `Report`) | `final class` | Welle K-14 (`#5334`): Fehlermeldungen mit Erwartung und Korrekturvorschlag (fehlendes `:`, vertipptes Schlüsselwort). |
| `ScriptSessionHandoff` | `final class` | `.ksav`-Zustand einer laufenden `ScriptSession` für `core.SessionHandoff` (`#5603`). |
| `ProjectionalEditorModel` | `final class` | Welle K-29 (`#5411`): Dialoge als Formulare (`Dialogue`), eingerückte Anweisungen als Blöcke (`Logic`), Rest als `Text`; verlustfreier Round-Trip, `save` nur bei parsebarem Ergebnis. |
| `NeuralSyntaxRepair` | `final class` | Welle K-29 (`#5410`): Ein-Schritt-Reparaturen, geprüft mit `VJavaParser`, gereiht durch ein Trigramm-Modell (nicht neuronal); `Suggestion` (`record`). |
| `VJavaScalarReplacement` | `final class` | `apply(ModuleUnit)`: nicht entkommende lokale Records → Skalare, vor `check`/`emit` (`#1066`). |
| `VJavaCallSites` (+ `InlineCacheSite`) | `final class` | `invokedynamic`-Bootstraps mit Inline-Cache und `LambdaMetafactory` (`#1067`); der Emitter nutzt sie noch nicht. |
| `VJavaPackageResolver` (+ `Version`, `Resolution`) | `final class` / `record`s | SemVer-Backtracking, `vjava.lock`, CLI `run`/`main` (`#1068`). |
| `VJavaIncrementalCompiler` (+ `Build`) | `final class` / `record` | Signatur-Hash-Cache je Modul (`#1074`). |
| `VJavaContracts` | `final class` | `release(ModuleUnit)` entfernt Vertragsprüfungen; Parser liefert Debug (`#1071`). |
| `ContractViolationException` | `class` | Verletzter Vertrag oder Refinement-Guard mit Quelldatei/Zeile. |
| `VJavaOption` | `record` | Ergebnis von `.get?(i)` im `ConditionEvaluator` (`#1072`). |
| `VJavaLowering` | `final class` (paketintern) | Senkt Refinements, `ensures`, Invarianten, Extraktoren direkt nach dem Parsen ab. |
| `VJavaSemanticChecks` | `final class` (paketintern) | Orphan-Rule, Effekte, `@pure`, `@deprecated`, Refinement-Konstanten; läuft in `VJavaTypeChecker.check`. |
| `VJavaAstRewriter` | `final class` (paketintern) | Umschreiber/Besucher der Kern-AST. |
| `VJavaHeredoc` | `final class` (paketintern) | `"""…"""`-Vorverarbeitung für `VJavaCoreParser` (`#1073`). |
| `VJavaCognitiveComplexity` | `final class` | `#1167`: kognitive Komplexität je Funktion (`score`, `analyze`), Schwelle `THRESHOLD = 15`, Warnung `HIGH_COGNITIVE_COMPLEXITY`. |
| `VJavaReloadLoader` | `final class` | `#1131`: `reload(checked, module[, traceEnabled])` lädt jedes Modul in einen eigenen `ClassLoader`; Record `Reloaded(loader, type)`. |
| `VJavaDocExamples` | `final class` | `#1164`: `extract(file, source)` liest `///`-Beispiele mit ```` ```vjava ````-Fence und `/// expect:`; `check(example)` prüft sie. |
| `VJavaTraceHooks` | `final class` | `#1170`: Laufzeit-Hook `enter(String)` (JSON-Ereignis) und `drain()`; nur bei aktivem Trace-Flag im Bytecode. |
| `VJavaMemberCompletion` | `final class` | `#1172`: `complete(source, offset)` liefert Felder und Extensions nach einem Punkt (Probe über den Typchecker). |
| `VJavaLiterate` | `final class` | `#1165`: `extractModule(markdown)` sammelt `vjava`-Fences; `compile(file, markdown)` übersetzt sie. |
| `VJavaMermaidExport` | `final class` | `#1168`: `flowchart(fn)` und `stateDiagram(fn)` aus dem SSA-IR (ohne `await`-Zustände). |
| `DotGraphExporter` | `final class` | Graphviz-DOT für den Modul-Importgraphen (`moduleGraph`) und den SSA-Blockgraphen (`blockGraph`, Reverse-Postorder mit Nachfolgerkanten) (`#1173`). Dominatorbäume fehlen. |
| `VJavaBenchmark` & `Result` | `final class` / `record` | Messung einer `Runnable`: Warmup, Median, p99 und Allokation je Aufruf über den Thread-Allokationszähler; `toLine()` liefert `name;median_ns=…;p99_ns=…;alloc_bytes_per_op=…` (`#1174`). Die `@bench`-Direktive in `.vjava` fehlt. |
| `FfiStructLayout` & `Layout`, `Field`, `CType` | `final class` / `record` / `enum` | C-Struct-Layout nach LP64 (natürliche Ausrichtung, Endpadding) aus einer Teilmenge von `struct`-Deklarationen (`parse`), abgeglichen mit `sizeof`/`offsetof` aus `clang` (`#1175`). Keine Panama-Wrapper. |
| `StateMachineTable` & `Runner`, `Diagnostic` | `final class` / `record` | Zustandsautomat aus `zustand -> ereignis -> nächster`-Zeilen als Sprungtabelle `int[][]`, Hooks `onEnter`/`onExit`, statischer Strict-Linter `lint` mit `FSM_UNDECLARED_TRANSITION` (`#1176`). Keine `fsm`-Syntax in `.vjava`. |
| `BehaviorTree` (`Node`, `Leaf`, `Selector`, `Sequence`, `Parallel`, `Status`) | `final class` mit verschachtelten Typen | Verhaltensbaum mit `RUNNING`/`SUCCESS`/`FAILURE`; reaktiver `Selector` bricht niedriger priorisierte laufende Blätter im selben Tick ab (`#1177`). Keine `bt`-Syntax, keine Anbindung an `CoroutineScheduler`. |
| `SmtBoundsObligation` & `Verdict` | `final class` / `enum` | SMT-LIB-Skript (`QF_LIA`) für die Indexgrenzen-Obligation `lo <= i < hi ⇒ 0 <= i < len` und Auswertung der Solver-Ausgabe (`#1202`). Kein Einsatz im Compiler, kein eingebundener Solver. |
| `PatternDecisionTreeCompiler` & `Pat`, `Ctor`, `Wild`, `Adt`, `Row`, `Node`, `Leaf`, `Switch`, `Value` | `final class` mit verschachtelten Records | Maranget-Entscheidungsbaum mit DAG-Teilung; jede Teilposition wird je Pfad höchstens einmal inspiziert (`#1209`). Nicht an `VJavaCoreAst.Match` angebunden. |
| `MmlParser` (`Note`, `MmlException`) | `final class` mit Record | `#2075`: Music Macro Language zu Noten-Ereignissen; Fehler mit Spaltenangabe |
| `IcuValueBlocks` | `final class` | `#2672`, `#2673`: Zahl-, Datums- und Listenblöcke in Dialogtexten. |
| `NumeralStyle` | `final class` | `#2777`: `[x:num]` in arabisch-indischen Ziffern oder Kanji. |
| `GrammarMacros` | Elision (`{elision,…}`) und Zitatzeichen (`{q}`) |
| `IcuPlatform` | `final class` | Plattformteile der ICU-Formatierung, im Web-Build ersetzt. |
| `IcuListFormat` | `final class` | `#2673`: Aufzählungen `and`/`or`/`unit` je Sprache, für `{x, list, …}`. |

## Öffentliche API-Signaturen

### `GameCode`

```java
public static GameCode of(Collection<GameClass> classes, Map<String, String> sources, List<String> imports, boolean fullAccess)
public static GameCode load(GameBytecode bytecode, List<String> imports, boolean fullAccess, ClassLoader parent)
public static GameCode fromClasses(Collection<Class<?>> types, Map<String, String> sources, List<String> imports, boolean fullAccess)
public String typeName(Class<?> type)
public Map<String, Object> saveState(Object value)
public Object restore(String typeName, Map<String, Object> state)
public Object restoreEnum(String typeName, String constant)
public Object copy(Object value)
public boolean sameState(Object a, Object b)
```

### `GameCodeCompiler`

```java
public static GameCode compile(Path root, List<String> imports, boolean fullAccess, GameCode previous)
public static GameBytecode compileToBytecode(Path root, boolean fullAccess)
```

### `GameBytecode`

```java
public record GameBytecode(Map<String, byte[]> classes, Map<String, String> sources)
```

### `PrecompiledGame`

```java
public record PrecompiledGame(GameBytecode code, List<String> libraries, JavaBlockCompiler.CompiledBytecodePackage blocks)
public static Optional<PrecompiledGame> compile(Path project)   // leer ohne @Java import
public static void install(ScriptRuntime runtime, ResourceProvider archive)
public GameCode load(VJavaAst.ProjectAst project, Path root)
public byte[] write();  public static PrecompiledGame read(byte[] data)
public void copyLibraries(Path project, Path output)
```

Exportierte Spiele enthalten nie `.java`; `lib/*.jar` liegen (nur mit `fullAccess`) neben dem Spiel, beim Streaming
im Bootstrap-Paket.

### `GameClass`

```java
record Hook(Kind kind, String value, String method)
enum Kind { FRAME, LABEL, CLICK, ZONE, SAVE, LOAD, DRAW }
String name()
String binaryName()
Class<?> type()
Object create(List<Object> args, Game game)
boolean isStatic(String method)
boolean hasEmptyConstructor()
Object call(Object target, String method, List<Object> args, Game game)
Object member(Object target, String member, Game game)
List<Hook> hooks()
void fire(Object target, Hook hook, Object argument, Game game)
boolean hasSaveFields()
Map<String, Object> state(Object target, boolean allFields)
void apply(Object target, Map<String, Object> state)
Object restore(Map<String, Object> state)
```

### `StaticGameClass`

```java
public abstract class StaticGameClass implements GameClass
protected StaticGameClass(Class<?> type, String name, String binaryName, boolean record, boolean abstractType)
protected final void constructor(..); method(..); field(..); gameField(..); constant(..); hook(..)
```

### `GameFault`

```java
public GameFault(String message, Throwable cause)
```

### Eigene Java-Klassen

- Syntax: `@Java import {Kampf, inventar.Rucksack}` vor allen Deklarationen (`ScriptFileAst`/`ProjectAst.javaImports`,
  projektweit vereinigt). Nur in solchen Dateien ist `Kampf.x()` eine eigene Zeile
  (`HostCommandStatement` mit `VJavaAst.JAVA_CALL_NAMESPACE`); `await` steht vor `$ x = ...` oder der Aufrufzeile.
- Pakete: Ohne `package`-Zeile liegt eine Klasse im Default-Paket (javac-Regel); `ordner.Name` im Import passt auch
  auf den Ordner. Einfache Namen sind projektweit eindeutig. Ordner `lib`, `test`, `tests` werden nicht uebersetzt.
- Aufruf nur ueber `ConditionEvaluator.ScriptObjects` (an den `StateStore` gebunden); die Reflexionssperren der
  Ausdruecke gelten unveraendert. Nur `@VJava`-Methoden und oeffentliche Felder.
- Speichern: `@Save`-Felder der einen Instanz je Klasse liegen als JSON in der Variable `__java.save`; Objekte in
  Skriptvariablen speichern alle nicht-`transient`-Felder. Objekte werden fuer Rollback-Punkte kopiert.
- `await`: `statementIndex` bleibt auf der Anweisung; Spielstand mit Status `AWAITING`, beim Laden neuer Aufruf.


### `VJavaAst`
```java
public final class VJavaAst {
    public sealed interface Statement permits
            JavaBlockStatement, SceneStatement, ShowStatement, HideStatement,
            SayStatement, JumpStatement, CallStatement, ReturnStatement,
            PlayStatement, QueueStatement, StopStatement, VoiceStatement,
            NvlStatement, BlockRollbackStatement, InputStatement,
            MenuStatement, IfStatement, SetVarStatement,
            PauseStatement, WithStatement, WindowStatement {
        String sourceFile();
        int lineNumber();
    }

    public record JavaBlockNode(String id, String description, String code, String sourceFile, int lineNumber) {}
    public record CharacterDef(String id, String displayName, String colorHex, String outlineColorHex, String imageTag, String voiceTag, String textboxSkin, String voiceBleepSound, Map<String, String> properties, String sourceFile, int lineNumber) {}
    public record ImageDef(String tag, List<String> attributes, String assetPath, String sourceFile, int lineNumber) {
        public String fullKey()
    }
    public sealed interface LayeredEntry permits AlwaysLayerEntry, GroupLayerEntry, ConditionalLayerEntry {}
    public record AlwaysLayerEntry(String assetOrExpr) implements LayeredEntry {}
    public record AttributeEntry(String name, boolean isDefault, String assetOrExpr, String conditionExpr) {}
    public record GroupLayerEntry(String groupName, List<AttributeEntry> attributes) implements LayeredEntry {}
    public record ConditionalLayerEntry(String conditionExpr, String assetOrExpr) implements LayeredEntry {}
    public record LayeredImageDef(String name, List<LayeredEntry> entries, String sourceFile, int lineNumber) {}
    public record AtlStep(String kind, float durationSeconds, String easeName, Map<String, String> properties, List<AtlStep> children) {}
    public record TransformDef(String name, List<AtlStep> steps, String sourceFile, int lineNumber) {}
    public record ScreenItem(String keyword, String primaryArg, Map<String, String> properties, List<ScreenItem> children, String sourceFile, int lineNumber) {}
    public record ScreenDef(String name, List<String> parameters, boolean modal, int zOrder, List<ScreenItem> items, String sourceFile, int lineNumber) {}
    public record TranslateEntry(String speaker, String originalText, String translatedText) {}
    public record TranslateBlock(String language, String id, List<TranslateEntry> entries, String sourceFile, int lineNumber) {}
    public record LabelNode(String name, List<Statement> statements, String sourceFile, int lineNumber) {}

    public record JavaBlockStatement(JavaBlockNode block, String sourceFile, int lineNumber) implements Statement {}
    public record SceneStatement(String bgTag, String transitionExpr, String sourceFile, int lineNumber) implements Statement {}
    public record ShowStatement(String tag, List<String> attributes, String positionExpr, String transitionExpr, List<AtlStep> inlineAtl, String sourceFile, int lineNumber) implements Statement {}
    public record HideStatement(String tag, String transitionExpr, String sourceFile, int lineNumber) implements Statement {}
    public record SayStatement(String speakerId, String text, String transitionExpr, String sourceFile, int lineNumber) implements Statement {}
    public record JumpStatement(String targetLabel, boolean isExpression, String sourceFile, int lineNumber) implements Statement {}
    public record CallStatement(String targetLabel, List<String> args, String sourceFile, int lineNumber) implements Statement {}
    public record ReturnStatement(String expression, String sourceFile, int lineNumber) implements Statement {}
    public record PlayStatement(String channel, String assetPath, boolean loop, double fadeInSeconds, double volume, double loopStartSeconds, String sourceFile, int lineNumber) implements Statement {}
    public record QueueStatement(String channel, List<String> assetPaths, String sourceFile, int lineNumber) implements Statement {}
    public record StopStatement(String channel, double fadeOutSeconds, String sourceFile, int lineNumber) implements Statement {}
    public record VoiceStatement(String assetPath, String sourceFile, int lineNumber) implements Statement {}
    public record NvlStatement(String action, String sourceFile, int lineNumber) implements Statement {}
    public record BlockRollbackStatement(String sourceFile, int lineNumber) implements Statement {}
    public record InputStatement(String targetVar, String prompt, String defaultValue, String allowChars, int maxLength, String sourceFile, int lineNumber) implements Statement {}
    public record MenuChoice(String text, String conditionExpr, boolean disabledWhenFalse, List<Statement> body, String inlineJumpTarget, String sourceFile, int lineNumber) {}
    public record MenuStatement(String caption, Double timeoutSeconds, String timeoutJumpLabel, List<MenuChoice> choices, String sourceFile, int lineNumber) implements Statement {}
    public record IfBranch(String conditionExpr, List<Statement> body) {}
    public record IfStatement(List<IfBranch> branches, String sourceFile, int lineNumber) implements Statement {}
    public record SetVarStatement(String varName, String expression, boolean isDefaultOnly, String sourceFile, int lineNumber) implements Statement {}
    public record PauseStatement(Double seconds, String sourceFile, int lineNumber) implements Statement {}
    public record WithStatement(String transitionExpr, String sourceFile, int lineNumber) implements Statement {}
    public record WindowStatement(String action, String sourceFile, int lineNumber) implements Statement {}

    public record ScriptFileAst(
            Path filePath, List<CharacterDef> characters, List<ImageDef> images,
            List<LayeredImageDef> layeredImages, List<TransformDef> transforms,
            List<LabelNode> labels, List<ScreenDef> screens,
            List<TranslateBlock> translations, List<JavaBlockNode> topLevelJavaBlocks,
            List<SetVarStatement> defaultVariables
    ) {}

    public record ProjectAst(
            Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles,
            Map<String, CharacterDef> characters, Map<String, ImageDef> images,
            Map<String, LayeredImageDef> layeredImages, Map<String, TransformDef> transforms,
            Map<String, LabelNode> labels, Map<String, ScreenDef> screens,
            List<TranslateBlock> translations, List<JavaBlockNode> topLevelJavaBlocks,
            List<SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings
    ) { boolean usesStage3d(); }
}
```

### `VJavaParseException`
```java
public class VJavaParseException extends RuntimeException {
    public VJavaParseException(String sourceFile, int lineNumber, String message)
    public VJavaParseException(String sourceFile, int lineNumber, String message, Throwable cause)
    public String getSourceFile()
    public int getLineNumber()
}
```

### `VJavaLexer`
```java
public final class VJavaLexer {
    public enum TokenType { INDENT, DEDENT, LINE, JAVA_BLOCK, EOF }

    public static final class Token {
        public Token(TokenType type, String sourceFile, int lineNumber, int indentColumns, String text, String description, String code)
        public TokenType type()
        public String sourceFile()
        public int lineNumber()
        public int indentColumns()
        public String text()
        public String description()
        public String code()
    }

    public static List<Token> tokenize(Path file) throws IOException
    public static List<Token> tokenize(String source, String sourceFile)
}
```

### `VJavaParser`
```java
public final class VJavaParser {
    public static ScriptFileAst parse(Path filePath) throws IOException
    public static ScriptFileAst parse(Path filePath, String source)
    public static ScriptFileAst parse(List<Token> tokens)
    public static ScriptFileAst parse(Path filePath, List<Token> tokens)
}
```

### `CompiledGameJar`, `CompiledScripts`, `AotSupport`
```java
public final class CompiledGameJar implements ResourceProvider {
    public static CompiledGameJar open(Path jar) throws IOException;
    public static byte[] index(String entryClass, boolean userTypes, List<String> blockClasses,
                               Map<String, String> snippets, Set<String> emptyBlocks);
    public VJavaAst.ProjectAst project(Path projectRoot);
    public List<VJavaAst.ScriptFileAst> scripts(Path projectRoot);
    public JavaBlockCompiler.CompiledProjectBlocks blocks();
}
public interface CompiledScripts { List<VJavaAst.ScriptFileAst> scripts(Path projectRoot); }
// ProjectScanner zusätzlich:
public static List<VJavaAst.ScriptFileAst> parseScripts(Path projectRoot);
public static VJavaAst.ProjectAst assemble(Path projectRoot, ProjectDescriptor descriptor,
        List<VJavaAst.ScriptFileAst> scripts, List<String> assets);
```

### `ProjectScanner`
```java
public final class ProjectScanner {
    public static final Set<String> SKIPPED_DIRECTORIES = Set.of(".git", "build", ".gradle", "saves", "out", "dist");

    public static ProjectAst scan(Path projectRoot)
}
```

### `VJavaCompileException`
```java
public class VJavaCompileException extends RuntimeException {
    public record CompileDiagnostic(String blockId, String sourceFile, int lineNumber, long columnNumber, String kind, String message) {
        public String format()
    }

    public VJavaCompileException(String message)
    public VJavaCompileException(String message, Throwable cause)
    public VJavaCompileException(String blockId, String sourceFile, int lineNumber, List<String> diagnosticMessages)
    public VJavaCompileException(String message, String blockId, String sourceFile, int lineNumber, List<CompileDiagnostic> diagnostics, String generatedSource, Throwable cause)

    public String getBlockId()
    public String getSourceFile()
    public int getLineNumber()
    public List<String> getDiagnosticMessages()
    public List<CompileDiagnostic> getDiagnostics()
    public String getGeneratedSource()
}
```

### `VJavaExecutable`
```java
@FunctionalInterface
public interface VJavaExecutable {
    void execute(StateStore state, PersistentAccess persistent, EngineAPI engine, SceneController scene) throws Exception;
}
```

### `JavaBlockCompiler`
```java
public final class JavaBlockCompiler {
    public static final String GENERATED_PACKAGE = "de.swfdtf.vjava.gen";
    public static final String USER_TYPES_SIMPLE_NAME = "VJavaUserTypes";
    public static final String USER_TYPES_BINARY_NAME = GENERATED_PACKAGE + "." + USER_TYPES_SIMPLE_NAME;

    public static final class CompiledProjectBlocks {
        public VJavaExecutable getExecutable(String blockId)
        public VJavaExecutable requireExecutable(String blockId)
        public boolean hasExecutable(String blockId)
        public Map<String, VJavaExecutable> getExecutables()
        public ClassLoader getClassLoader()
        public Class<?> loadUserType(String simpleName)
        public Optional<Class<?>> findUserType(String simpleName)
        public boolean hasUserTypes()
        public int size()
    }

    public CompiledProjectBlocks compile(VJavaAst.ProjectAst project) throws VJavaCompileException
    public CompiledProjectBlocks compile(List<VJavaAst.JavaBlockNode> blocks) throws VJavaCompileException
    public static List<VJavaAst.JavaBlockNode> collectJavaBlocks(VJavaAst.ProjectAst project)
}
```

### `ConditionEvaluator`

`public interface ScriptObjects`: `Object resolve(String name)`, `boolean owns(Object target)`,
`Object call(Object target, String method, List<Object> args)`, `Object member(Object target, String member)`,
`Object construct(String name, List<Object> args)`.
```java
public final class ConditionEvaluator {
    public ConditionEvaluator()
    public static Object evaluate(String expr, StateStore state, PersistentAccess persistent)
    public static boolean evaluateBoolean(String expr, StateStore state, PersistentAccess persistent)
    public static boolean isTruthy(Object value)
}
```

### `ScriptRuntime`

Eigene Java-Klassen: `record Drawer(String name, Consumer<GameCanvas> draw)`, `void setGameCode(GameCode code)`,
`void ensureGameCode()`, `GameCode compileGameCodeFor(VJavaAst.ProjectAst project)`, `ClassLoader saveClassLoader(ClassLoader parent)`, `void prepareSave()`,
`void setGameErrorListener(Consumer<String> listener)`, `boolean hasGameCode()`, `List<Drawer> gameDrawers()`,
`void clickObject(String id)`, `Object textValue(String key)`, `void runExpression(String expression)`.
```java
public final class ScriptRuntime {
    public interface HostCommandHandler { void execute(String command, List<String> arguments, Function<String, Object> evaluator); }
    public void setHostCommandHandler(String namespace, HostCommandHandler handler)
    public enum Status { READY, WAITING_DIALOGUE, WAITING_MENU, WAITING_INPUT, PAUSING, ENDED }

    public record DialoguePrompt(String lineId, String speakerId, String speakerName, String speakerColorHex, String rawText, String interpolatedText, String voicePath, String transitionExpr, boolean alreadyRead, boolean nvlMode) {}
    public record ChoiceOption(int index, String text, boolean enabled, boolean visible, VJavaAst.MenuChoice astChoice) {}
    public record MenuPrompt(String caption, Double timeoutSeconds, double remainingSeconds, List<ChoiceOption> options) {}
    public record InputPrompt(String targetVar, String prompt, String defaultValue, String allowChars, int maxLength) {}
    public interface AudioBridge {
        void play(String ch, String path, boolean loop, double fadeIn, double vol);
        void queue(String ch, List<String> paths);
        void stop(String ch, double fadeOut);
        void voice(String path);
        default void play(String ch, String path, boolean loop, double fadeIn, double vol, double loopStartSeconds)
        default String getActiveVoiceAssetPath()
        default double getActiveVoicePlaybackSeconds()
        default void resumeVoiceAt(String assetPath, double offsetSeconds)
    }
    public record AudioEvent(String action, String channel, String assetPath, List<String> queuedPaths, boolean loop, double fadeSeconds, double volume) {}
    public record StackFrame(String labelName, int statementIndex, List<VJavaAst.Statement> statements, List<VJavaAst.Statement> childStatements, boolean isCallBoundary) {
        public StackFrame(String labelName, int statementIndex)
    }
    public record ExecutionSnapshot(String currentLabel, int statementIndex, List<StackFrame> callStack, Status status, DialoguePrompt activeDialogue, MenuPrompt activeMenu, InputPrompt activeInput, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot) {}

    public ScriptRuntime(VJavaAst.ProjectAst project)
    public ScriptRuntime(VJavaAst.ProjectAst project, EngineAPI engineApi)
    public ScriptRuntime(VJavaAst.ProjectAst project, EngineAPI engineApi, StateStore stateStore, PersistentAccess persistentAccess, SceneController sceneController)

    public JavaBlockCompiler.CompiledProjectBlocks compile() throws VJavaCompileException
    public void start()
    public void start(String entryLabel)
    public void advance()
    public void choose(int optionIndex)
    public void submitInput(String text)
    public void update(double dt)
    public void jumpToLabel(String label)
    public ExecutionSnapshot snapshotExecution()
    public void restoreExecution(ExecutionSnapshot snapshot)
    public boolean relocateExecution(String label, int index, List<StackFrame> frames, MenuPrompt menu)
    public SaveSlotData.SavedScriptPosition toSavedPosition()
    public void restoreSavedPosition(SaveSlotData.SavedScriptPosition pos)

    public Status getStatus()
    public DialoguePrompt getActiveDialogue()
    public MenuPrompt getActiveMenu()
    public InputPrompt getActiveInput()
    public StateStore getStateStore()
    public PersistentAccess getPersistentAccess()
    public SceneController getSceneController()
    public EngineAPI getEngineApi()
    public VJavaAst.ProjectAst getProjectAst()
    public List<AudioEvent> getAudioEvents()
    public void setAudioBridge(AudioBridge audioBridge)
    public AudioBridge getAudioBridge()
    public void setLocalizationManager(LocalizationManager localizationManager)
    public LocalizationManager getLocalizationManager()
    public void setCheckpointListener(Runnable checkpointListener)
    public JavaBlockCompiler.CompiledProjectBlocks getCompiledBlocks()
    public String getCurrentLabel()
    public int getStatementIndex()
    public boolean isNvlMode()
    public List<String> getNvlLines()
    public String getActiveVoicePath()
    public double getPauseRemainingSeconds()
    public String getWindowAction()
}
```

### `ScriptSession`
```java
public final class ScriptSession {
    public ScriptSession(VJavaAst.ProjectAst project, EngineAPI engineApi) throws IOException
    public ScriptSession(VJavaAst.ProjectAst project, EngineAPI engineApi, SceneGraph sceneGraph, TextureManager textureManager, boolean glTextures, Path savesDir) throws IOException
    public ScriptSession(VJavaAst.ProjectAst project, EngineAPI engineApi, SceneController sceneController, Path savesDir) throws IOException

    public void start()
    public void start(String entryLabel)
    public void advance()
    public void choose(int optionIndex)
    public void submitInput(String text)
    public void update(double dt)

    public boolean rollback()
    public boolean rollForward()
    public boolean jumpToHistoryEntry(HistoryLog.HistoryEntry entry)

    public SaveSlotData createSaveSlotData(String slotId, String customName, int thumbWidth, int thumbHeight, byte[] thumbRgba)
    public void saveToSlot(String slotId, String customName, int thumbWidth, int thumbHeight, byte[] thumbRgba) throws IOException
    public void quickSave() throws IOException
    public void quickLoad() throws IOException
    public String autoSave() throws IOException
    public void loadFromSlot(String slotId) throws IOException
    public void saveMetaState() throws IOException

    public ScriptRuntime getRuntime()
    public RevertableStateStore getStateStore()
    public PersistentState getPersistentState()
    public PreferencesState getPreferencesState()
    public SessionState getSessionState()
    public HistoryLog getHistoryLog()
    public SaveManager getSaveManager()
    public LocalizationManager getLocalizationManager()
    public AchievementManager getAchievementManager()
    public GalleryManager getGalleryManager()
    public EndingsManager getEndingsManager()
    public SceneController getSceneController()
    public EngineAPI getEngineApi()
}
```


### Neue Bewegungs-, WASD-, Physik- & Kollisions-Statements (`VJavaAst` & `VJavaParser`)
- `VJavaAst.Statement` erweitert um:
  - `MoveStatement(String tag, double targetX, double targetY, boolean relative, double durationSeconds, String easing, String sourceFile, int lineNumber)` (`move ... to ...`, `move_by ...`)
  - `WasdInitStatement(String tag, double speedPxPerSec, Double minX, Double minY, Double maxX, Double maxY, boolean normalizeDiagonal, String sourceFile, int lineNumber)` (`wasd_init`)
  - `WasdStopStatement(String tag, String sourceFile, int lineNumber)` (`wasd_stop`)
  - `PhysicsInitStatement(String tag, double gravityPxPerSec2, double jumpForcePxPerSec, double groundY, String sourceFile, int lineNumber)` (`physics_init`)
  - `PhysicsStopStatement(String tag, String sourceFile, int lineNumber)` (`physics_stop`)
  - `OnCollideStatement(String tagA, String tagB, String targetLabel, String sourceFile, int lineNumber)` (`on_collide <tagA> <tagB> jump <label>`)
- `ScriptRuntime` verdrahtet alle 6 Statements + `setCollisionJumpListener(targetLabel -> jumpToLabel(targetLabel))` auf `SceneController.getMotionController()`.

### `VJavaLocalizationBridge`
```java
public final class VJavaLocalizationBridge {
    public static void indexProject(LocalizationManager manager, VJavaAst.ProjectAst project)
    public static List<LocalizationManager.TranslationBlock> toTranslationBlocks(VJavaAst.ProjectAst project)
    public static String extractTranslationTemplate(VJavaAst.ProjectAst project, String targetLanguage)
}
```

### Wave P2-4 3D-DSL-Statements (`VJavaAst`, `VJavaParser`, `ScriptRuntime`, `VJavaDslReferenceGenerator`)
- `Scene3DStatement(String prefabOrAsset, String sourceFile, int lineNumber)` (`scene3d <prefabOrAsset>`)
- `Spawn3DStatement(String id, String meshAsset, String x, String y, String z, String sourceFile, int lineNumber)` (`spawn3d [<id>] <mesh> at <x> <y> <z>`)
- `Camera3DStatement(String mode, String x, String y, String z, String duration, String sourceFile, int lineNumber)` (`camera3d <move|look_at> <x> <y> <z> [duration <s>]`)
- `Wasd3DInitStatement(double speed, double fovDegrees, String sourceFile, int lineNumber)` (`wasd3d_init [speed <s>] [fov <f>]`)
- `Fog3DStatement(String colorHex, String density, double heightFalloff, String sourceFile, int lineNumber)` (`fog3d <hexColor> [density <d>] [falloff <f>]`)
- `Material3DStatement(String targetId, String tintHex, double roughness, double metallic, String sourceFile, int lineNumber)` (`material3d <id> tint <hex> [roughness <r>] [metallic <m>]`)

### `VJavaCoreParser`
```java
public final class VJavaCoreParser {
    public static final Set<String> TOP_LEVEL_KEYWORDS
    public static VJavaCoreAst.ModuleUnit parse(String sourceFile, String source)
    public static VJavaCoreAst.ModuleUnit parse(String sourceFile, String source, int firstLine)
    public static VJavaCoreAst.ModuleUnit parseScriptFile(VJavaAst.ScriptFileAst scriptFile)
    public static String defaultModuleName(String sourceFile)
}
```
Syntax (zeilen-/einrückungsbasiert): `module a.b`, `import a.b [as x]`, `from a.b import f, g as h`, `export f, g`, `[pub] [async] def f[T](x: T, y) -> R:` + Block bzw. `= expr`, `record P[T](x: T)`, `struct S(v: Int)`, `[sealed] enum E[T]:` + Varianten `V(f: T)`/`W`, `let`/`var`; Anweisungen `let`, `var`, Zuweisung, `s.f = e`, `return`, `if`/`elif`/`else`, `while`, `pass`; Ausdrücke mit `|| && == != < <= > >= + - * / %`, `!`, `-`, `await e`, Aufruf, Feld-/Modulzugriff, Lambdas `(x, y) => e` / `x => e`, `if c then a else b`, `match e:` + Zweige `Muster => e`. Builtins: `print`, `str`, `toFloat`, `toInt`, `sqrt`, `frame`, `sleep`, `trace`.

### `VJavaModuleSystem`
```java
public final class VJavaModuleSystem {
    public enum SymbolKind { FUNCTION, VALUE, CONSTRUCTOR, VARIANT, TYPE }
    public record SymbolRef(String module, String name, SymbolKind kind, Object declaration, String ownerType) { public String key() }
    public record Lookup(SymbolRef symbol, VJavaDiagnostic.Code error) { public boolean found() }
    public static final class LinkedModule {
        public String name(); public VJavaCoreAst.ModuleUnit unit(); public boolean exports(String name)
        public Set<String> exportedNames(); public Map<String, SymbolRef> ownValues(); public Map<String, SymbolRef> ownTypes()
        public boolean isNamespace(String alias); public Lookup lookupValue(String name); public Lookup lookupType(String name)
        public Lookup lookupQualifiedValue(String alias, String name); public Lookup lookupQualifiedType(String alias, String name)
    }
    public record LinkResult(List<LinkedModule> modules, List<VJavaDiagnostic> diagnostics) { public boolean hasErrors(); public LinkedModule module(String name) }
    public static LinkResult link(List<VJavaCoreAst.ModuleUnit> units)
    public static LinkResult linkScriptFiles(List<VJavaAst.ScriptFileAst> files)
    public static List<String> dependenciesOf(VJavaCoreAst.ModuleUnit unit)
}
```

### `VJavaTypeChecker`
```java
public final class VJavaTypeChecker {
    public static final Set<String> BUILTINS
    public static Result check(VJavaModuleSystem.LinkResult linked)
    public static Result checkUnits(List<VJavaCoreAst.ModuleUnit> units)
    public static Result checkSource(String sourceFile, String source)
    public static final class Result {
        public List<VJavaDiagnostic> diagnostics(); public boolean hasErrors(); public boolean has(VJavaDiagnostic.Code code)
        public VJavaModuleSystem.LinkResult link(); public VJavaType.Scheme scheme(String module, String name)
        public String typeOf(String module, String name); public VJavaType exprType(VJavaCoreAst.Expr expr)
    }
}
```

### `VJavaType`
```java
public sealed interface VJavaType permits VJavaType.Con, VJavaType.Fun, VJavaType.Var {
    Con INT, FLOAT, BOOL, STRING, UNIT; String ASYNC
    static Con async(VJavaType result); static VJavaType prune(VJavaType t); static VJavaType resolve(VJavaType t); static String show(VJavaType t)
    record Con(String id, String displayName, List<VJavaType> args); record Fun(List<VJavaType> params, VJavaType result)
    enum Constraint { NONE, ORDERED, ADDABLE, NUMERIC }; final class Var; record Scheme(List<Var> quantified, VJavaType body)
}
```

### `VJavaDiagnostic`
```java
public record VJavaDiagnostic(Code code, Severity severity, String message, String sourceFile, int line, int column) {
    public static VJavaDiagnostic error(Code code, String message, VJavaCoreAst.Pos pos)
    public static VJavaDiagnostic warning(Code code, String message, VJavaCoreAst.Pos pos)
    public static boolean hasErrors(List<VJavaDiagnostic> diagnostics)
    public static final class CompilationFailure extends RuntimeException { public List<VJavaDiagnostic> diagnostics() }
}
```

### `VJavaAdtValue`
```java
public final class VJavaAdtValue {
    public enum Kind { RECORD, STRUCT, ENUM_VARIANT }
    public record Descriptor(Kind kind, String typeName, String ctorName, List<String> fieldNames) { public int indexOf(String field) }
    public VJavaAdtValue(Descriptor descriptor, Object... fields)
    public Descriptor descriptor(); public String ctorName(); public int arity()
    public Object get(int index); public Object get(String field); public void set(String field, Object value) // nur STRUCT
}
```

### `VJavaCoreInterpreter`
```java
public final class VJavaCoreInterpreter {
    public static final Object UNIT
    public static VJavaCoreInterpreter fromSource(String sourceFile, String source)
    public static VJavaCoreInterpreter fromUnits(List<VJavaCoreAst.ModuleUnit> units)
    public static VJavaCoreInterpreter fromChecked(VJavaTypeChecker.Result checked)
    public Object call(String module, String function, Object... args)   // async def → CoroutineScheduler.Coroutine
    public Object global(String module, String name)
    public Object invoke(Object callee, Object... args)
    public List<String> output(); public long[] traceSnapshot(); public void clearTrace()
}
```
Laufzeitwerte: `Long` (Int), `Double` (Float), `Boolean`, `String`, `UNIT`, `VJavaAdtValue`, Funktionswerte.

### `CoroutineScheduler`
```java
public final class CoroutineScheduler {
    public CoroutineScheduler()
    public Coroutine spawn(VJavaCoreInterpreter interpreter, String module, String function, Object... args)
    public void spawn(Coroutine co)
    public void update(double dt)
    public int activeCount(); public long tick()
    public List<Coroutine> activeCoroutines()
    public ScriptContinuation capture()                                                   // #1038
    public static CoroutineScheduler restore(VJavaCoreInterpreter interpreter, ScriptContinuation snapshot)
    public static final class Coroutine { public String name(); public boolean isDone(); public Object result(); public int programCounter();
                                          public int line(); public List<Object> locals() }
}
```

### `VJavaSsaIr`
```java
public final class VJavaSsaIr {
    public enum ValueType { INT, FLOAT, BOOL, VOID }   // J, D, Z, V
    public enum ValueKind { CONST, PARAM, BINARY, COMPARE, NEGATE, NOT, BUILTIN, CALL, PHI }
    public enum TerminatorKind { JUMP, BRANCH, RETURN }
    public static Function build(VJavaCoreAst.FunctionDecl fd, VJavaTypeChecker.Result checked, Signatures signatures)
    public static ValueType valueType(VJavaType type)
    public static final class Function { name(); paramTypes(); returnType(); descriptor(); entry(); callees(); resolve(Value); isReplaced(Value); reversePostOrder(); livePhiCount(); verifySingleAssignment(); dump() }
    public static final class Block; public static final class Value; public interface Signatures; public static final class UnsupportedConstructException
    // #5227: Quellanker
    Value.pos() -> VJavaCoreAst.Pos (null bei Phis); Block.terminatorPos() -> VJavaCoreAst.Pos
}
```

### `VJavaClassWriter`
```java
public final class VJavaClassWriter {
    public VJavaClassWriter(String internalName)
    public int utf8(String); public int classRef(String); public int methodRef(String owner, String name, String descriptor)
    public int longConstant(long); public int doubleConstant(double)
    public MethodWriter method(int access, String name, String descriptor)
    public byte[] toByteArray()
    public static final class Label { public Label(); public int position() }
    public static final class MethodWriter { op, var, ldc2, invokeStatic, jump, mark, frame, frameLocals, maxLocals, maxStack, position }
}
```

### `VJavaBytecodeEmitter`
```java
public final class VJavaBytecodeEmitter {
    public static Emitted emit(VJavaTypeChecker.Result checked, String module)
    public static Optional<String> verify(String className, byte[] bytes)
    public record Emitted(String className, byte[] bytes, Map<String, VJavaSsaIr.Function> functions, List<VJavaDiagnostic> diagnostics) {
        public Class<?> define(); public MethodHandle handle(Class<?> type, String function)
    }
}
```
Übersetzt werden nur monomorphe Funktionen mit `Int`/`Float`/`Bool`-Parametern und `Int`/`Float`/`Bool`/`Unit`-Rückgabe aus der skalaren Teilsprache (Locals, Arithmetik, Vergleiche, `&&`/`||`, `if`, `while`, `return`, Modulfunktionsaufrufe, `toFloat`/`toInt`/`sqrt`); alles andere wird mit `UNSUPPORTED_BYTECODE` übersprungen und bleibt beim Interpreter.

### `VJavaCstParser` & `VJavaSyntaxTree` (P0-Welle 7, #5223/#5224)
```java
public final class VJavaCstParser {
    public static VJavaSyntaxTree parse(String text)
    public static VJavaSyntaxTree parse(String text, GreenNodeCache cache)
    public static String print(GreenElement element)
    public static List<GreenToken> tokenize(String text)
    public static VJavaSyntaxTree reparse(VJavaSyntaxTree old, VJavaSyntaxTree.Edit edit)
}
public final class VJavaSyntaxTree {
    public VJavaSyntaxTree(String text, GreenNode green, GreenNodeCache cache, Reparse reparse)
    public record Edit(int offset, int deletedLength, String insertedText) { public String apply(String source) }
    public record Reparse(boolean incremental, int reparsedOffset, int reparsedLength, int reusedRootChildren)
    public record SyntaxError(int offset, int length, String message)
    public String text(); public GreenNode green(); public GreenNodeCache cache(); public Reparse reparse()
    public SyntaxNode root(); public VJavaCstNodes.SourceFile sourceFile(); public String print(); public List<SyntaxError> errors()
}
```
Garantie: `parse(src).print().equals(src)` für jede Eingabe; Syntaxfehler sind `ERROR`-Knoten/`ERROR_TOKEN`s im Baum. Inkrementell: neu gelext/geparst wird nur der Bereich zwischen dem letzten Top-Level-Anker vor und dem ersten hinter der Änderung (Anker = Wurzelkind-Knoten in Spalte 0, nicht `elif`/`else`); alle anderen Wurzelkinder werden per Identität übernommen. Öffnet die Änderung z. B. einen Java-Block ohne `}<<`, wird vollständig neu geparst.

### `GreenElement`, `GreenNode`, `GreenToken`, `GreenNodeCache`, `SyntaxElement`, `SyntaxNode`, `SyntaxToken` (#5224)
```java
public sealed interface GreenElement permits GreenNode, GreenToken { VJavaSyntaxKind kind(); int width(); void appendText(StringBuilder out); }
public final class GreenToken implements GreenElement { public GreenToken(VJavaSyntaxKind kind, String text); public String text() }
public final class GreenNode implements GreenElement {
    public GreenNode(VJavaSyntaxKind kind, List<? extends GreenElement> children)
    public int childCount(); public GreenElement child(int index); public List<GreenElement> children(); public GreenToken firstToken(); public String text()
}
public final class GreenNodeCache {
    public static final int MAX_INTERNED_CHILDREN = 3;
    public GreenToken token(VJavaSyntaxKind kind, String text); public GreenNode node(VJavaSyntaxKind kind, List<GreenElement> children)
    public int size(); public long hits(); public long misses()
}
public sealed interface SyntaxElement permits SyntaxNode, SyntaxToken { kind(); parent(); offset(); endOffset(); text(); green() }
public final class SyntaxNode implements SyntaxElement {
    public static SyntaxNode root(GreenNode green)
    public List<SyntaxElement> children(); public List<SyntaxNode> childNodes(); public List<SyntaxNode> descendants()
    public List<SyntaxToken> tokens(); public SyntaxToken tokenAt(int position); public List<SyntaxNode> ancestors(); public String dump()
}
public final class SyntaxToken implements SyntaxElement
```

### `VJavaGrammarCodegen`, `VJavaSyntaxKind`, `VJavaCstNodes` (#5226)
```java
public final class VJavaGrammarCodegen {
    public static final String GRAMMAR_PATH, SYNTAX_KIND_PATH, CST_NODES_PATH, TEXTMATE_PATH, TREE_SITTER_PATH;
    public record Grammar(List<String> tokenKinds, List<String> nodeKinds, Map<String, List<String>> categories, List<String> keywords)
    public static Grammar parseGrammar(String grammarText)
    public static Map<String, String> generate(String grammarText)
    public static List<String> verify(Path repoRoot) throws IOException
    public static List<String> write(Path repoRoot) throws IOException
    public static void main(String[] args) throws IOException      // <repoRoot> [--check]
}
public enum VJavaSyntaxKind {   // GENERIERT
    WHITESPACE, NEWLINE, COMMENT, IDENT, INT_NUMBER, FLOAT_NUMBER, STRING, JAVA_BLOCK, ERROR_TOKEN, *_KW, COLON2, …, SOURCE_FILE, …, ERROR;
    public enum Category { TRIVIA, LITERAL, ERROR, KEYWORD, PUNCT, NODE }
    public static final List<VJavaSyntaxKind> PUNCTUATION;
    public Category category(); public String text(); public boolean isToken(); public boolean isTrivia(); public boolean isKeyword()
    public static VJavaSyntaxKind keyword(String text)
}
public final class VJavaCstNodes {   // GENERIERT: je Regel eine Fassade mit cast(SyntaxNode) und Zugriffen
    public interface AstNode { SyntaxNode syntax(); default String text() }
    public static AstNode cast(SyntaxNode node)
    public sealed interface Item extends AstNode permits ModuleDecl, ImportDecl, …, CommandStmt
    public static final class LabelDecl implements Item { Name name(); ParamList paramList(); Block block(); SyntaxToken labelKw(); SyntaxToken colon() }
    public static final class ErrorNode implements AstNode { boolean isMissing() }
}
```
Grammatik-Format: ungrammar plus Direktiven `@literal`, `@trivia`, `@error`, `@punct` (siehe Kopf von `vjava.ungram`). Eine Regel aus reinen Regel-Alternativen wird zur Kategorie (`sealed interface`), alle anderen zu einer Knotenart. `VJavaGrammarCodegenTest` vergleicht Repository und Generatorlauf — veraltete Artefakte brechen `./gradlew check`.

### P0-Welle 10: `CldrPluralRules`, `IcuMessageCompiler` (#2623)
```java
public final class CldrPluralRules {
    public enum Category { ZERO, ONE, TWO, FEW, MANY, OTHER; String keyword(); static Category fromKeyword(String) }
    public record Operands(double n, long i, int v, int w, long f, long t, int e) { static of(BigDecimal) / of(Number) / of(String) }
    public sealed interface Condition permits Or, And, Relation { boolean test(Operands operands); }
    public static CldrPluralRules forLanguage(String language, boolean ordinal)
    public static String normalizeLanguage(String language)
    public static Set<String> supportedLanguages()
    public static Condition compile(String rule)
    public Category select(Operands operands) / select(Number number)
    public Set<Category> categories(); public String language(); public boolean isOrdinal(); public Map<Category, Condition> rules()
}

public final class IcuMessageCompiler {
    public enum ArgType { ANY, NUMBER, DATE, SELECT }
    public sealed interface Node permits Text, SimpleArg, NumberArg, DateArg, PluralArg, SelectArg, Pound {}
    public static final class CompiledMessage {
        public String pattern(); public Locale locale(); public List<Node> nodes();
        public Map<String, ArgType> argumentTypes();
        public String format(Map<String, ?> args)   // IllegalArgumentException bei fehlenden/falsch typisierten Argumenten
    }
    public static CompiledMessage compile(String pattern, Locale locale)
    public static Map<String, CompiledMessage> compileAll(Map<String, String> patterns, Locale locale)
}
```
Hinweis: Es wird kein JVM-Bytecode erzeugt; „kompiliert“ heißt hier vorab geparster, validierter, unveränderlicher Knotenbaum. Zahlen-/Datumsformate kommen aus den JDK-CLDR-Daten (`NumberFormat`, `DateTimeFormatter.ofLocalizedPattern`).

### P0-Welle 11: Audio-DSL `VJavaAudioAst`, `VJavaAudioDslParser` (#2025)
```java
public final class VJavaLexer {
    public static final Set<String> AUDIO_DSL_TOP_LEVEL_KEYWORDS; // music_graph, dsp_bus, dsp_node, audio_zone
    public static final Set<String> AUDIO_DSL_KEYWORDS;           // + state, transition, stinger
    public record DslWord(String text, int startOffset, int endOffset) {}
    public static List<DslWord> splitDslWords(String lineText)
}

public final class VJavaAudioAst {
    public record SourceSpan(String sourceFile, int startLine, int startColumn, int endLine, int endColumn) {}
    public record Property(String key, List<String> values, SourceSpan span) { String value(int); double number(int); }
    public sealed interface AudioDeclaration permits MusicGraphDecl, DspBusDecl, DspNodeDecl, AudioZoneDecl {
        String name(); SourceSpan span();
    }
    public record MusicGraphDecl(String name, List<Property> properties, List<MusicStateDecl> states,
            List<TransitionDecl> transitions, List<StingerDecl> stingers, SourceSpan span) {}
    public record MusicStateDecl(String name, List<Property> properties, SourceSpan span) {}
    public record TransitionDecl(String from, String to, String trigger, List<Property> properties, SourceSpan span) {}
    public record StingerDecl(String name, String asset, List<Property> properties, SourceSpan span) {}
    public record DspBusDecl(String name, String parent, List<Property> properties, List<DspNodeDecl> nodes,
            SourceSpan span) {}
    public record DspNodeDecl(String kind, String name, List<Property> properties, SourceSpan span) {}
    public record AudioZoneDecl(String name, List<Property> properties, SourceSpan span) {}
    public static String unquote(String raw)
    public static String print(List<? extends AudioDeclaration> declarations)
}

public final class VJavaAudioDslParser {
    public static List<VJavaAudioAst.AudioDeclaration> parse(String sourceFile, String source)
    public static VJavaAudioAst.AudioDeclaration parseDeclaration(List<VJavaLexer.Token> tokens)
    public static boolean isTopLevelKeyword(String keyword)
}
```
Grammatik (Blöcke per Einrückung, `:` genau dann, wenn ein Block folgt):
```
music_graph forest:
    tempo 112
    state calm:
        stem "music/forest_pad.ogg" gain -3.0
    state danger
    transition calm -> danger on "enemy_spotted":
        quantize bar
        fade 2.0
        stinger hit
    stinger hit "music/stinger_hit.ogg"
dsp_bus music -> master:
    gain -6.0
    dsp_node lowpass music_lp:
        cutoff 8000
dsp_node reverb cave_verb
audio_zone cave:
    bounds 0 0 0 12 6 20
```
`VJavaAst.ScriptFileAst.audioDeclarations()` enthält die Deklarationen einer Datei; `de.swfdtf.audio.AudioBusMatrix.fromDeclarations` baut daraus die Bus-Hierarchie.

### P0-Welle 12: `NarrativeSymbolResolver` (#4227)
```java
public final class NarrativeSymbolResolver {
    public static final String NAR_ERR_UNRESOLVED_REF; public static final String NAR_ERR_DUPLICATE_DEF;
    public enum RefKind { JUMP, CALL, FLAG, CODEX, EVIDENCE }
    public record Reference(RefKind kind, String target, String sourceFile, int line)
    public record Diagnostic(String code, RefKind kind, String target, String sourceFile, int line, String message)
    public record Result(List<Reference> references, Map<RefKind, Set<String>> definitions, List<Diagnostic> diagnostics) {
        public boolean isClean(); public List<Diagnostic> unresolved();
    }
    public NarrativeSymbolResolver()
    public NarrativeSymbolResolver addScript(VJavaAst.ScriptFileAst script)
    public NarrativeSymbolResolver addPackage(Path packageRoot)
    public NarrativeSymbolResolver declare(RefKind kind, String id)
    public Result resolve()
}
```
Codex-/Beweis-Einträge werden (noch) nicht in `.vjava` deklariert, sondern per `declare(CODEX|EVIDENCE, id)` z. B. aus `state.CodexGlossaryManager` übergeben; die ältere Link-Form `{a=codex:id}` wird nicht geprüft.

### P1-Welle 3: Input-Action- & Combo-DSL (`VJavaInputAst`, `VJavaInputDslParser`, #2445)
```java
public final class VJavaInputDslParser {
    public static final Set<String> TOP_LEVEL_KEYWORDS = Set.of("input_set", "combo", "trigger_profile");
    public static final String CODE_UNDEFINED_OR_CYCLE = "KGY-INP-104";
    public static List<VJavaInputAst.InputDeclaration> parse(String sourceFile, String source)
    public static List<Diagnostic> validate(List<VJavaInputAst.InputDeclaration> declarations)
    public static CompiledInputConfig compile(String sourceFile, String source) / compile(List<InputDeclaration>)
}
```

### P1-Welle 11: Typschranken, Null-Safety, Mustervergleich (#1028, #1029, #1030)
- **Traits & Schranken (`#1028`):** `trait Name:` (eingerückte Signaturzeilen `def m(p: T) -> R`, `Self` = Implementierer) und
  `impl Trait for Typ:` (Signaturzeilen) sind neue `Decl`s (`TraitDecl`, `ImplDecl`, `MethodSig`). Typparameter tragen
  Schranken und Varianz: `[T: Comparable + Clone]` oder `<T: Comparable>`, `[+T, -U]` (`TypeParam`, `Variance`;
  `FunctionDecl`/`RecordDecl`/`EnumDecl.typeParamDecls()`, `typeParams()` bleibt die Namensliste, alte Konstruktoren bleiben).
  Eingebaut (Prelude im Typprüfer): `Comparable` (`def compare(other: Self) -> Int`; Int, Float, String) und
  `Clone` (`def clone() -> Self`; Int, Float, Bool, String). Verletzung → `UNSATISFIED_TYPE_BOUND` mit Trait und fehlender
  Signatur; auch für unvollständige `impl`s. **Grenzen:** Varianz wird nur erfasst (kein Subtyping); `impl`/`trait` sind
  reine Typebene (kein Laufzeit-Dispatch der Methoden); Traits ohne eigene Typparameter; Typparameter bleiben flexible
  Variablen (nicht starr).
- **Null-Safety (`#1029`):** `T?` (`NullableTypeRef`, `VJavaType.nullable`), `null`, `a?.f`, `a ?: b`; `T` weitet sich implizit
  zu `T?` (nie umgekehrt). Zugriff/Aufruf/Operator auf `T?` ohne Prüfung → `NULLABLE_DEREF`. Smart Cast für unveränderliche
  Bindungen (`let`/Parameter) nach `x != null` (if/elif/else, `&&`, `||`, `!`, `if`-Ausdruck, Guard) und nach
  `if x == null: return …`. Methoden aus `impl`s sind über `x.m(...)` aufrufbar (nur Typprüfung).
- **Mustervergleich (`#1030`):** `Muster when bedingung => ausdruck` (`MatchArm.guard`, Guards werden in Deklarationsreihenfolge
  nur bei Musterreffer ausgewertet, gebundene Namen sind sichtbar, im Guard sind `x => …`-Lambdas ausgeschaltet),
  Tupel `(a, b)` / Listen `[a, b]` als Literale und Muster (`TupleLit`, `ListLit`, `TuplePattern`, `ListPattern` mit
  `..rest`), Typen `(A, B)` und `List[T]`. Guard-Zweige zählen nicht zur Erschöpfung; verschachtelte, nur teilweise
  deckende Konstruktormuster senken den `sealed`-Fehler auf eine Warnung.
- Neue `VJavaDiagnostic.Code`: `UNSATISFIED_TYPE_BOUND`, `NULLABLE_DEREF`. Neue Top-Level-Schlüsselwörter: `trait`, `impl`.

### P1-Welle 12: SSA-Optimierung, Audio-Graph-Analyse, ICU-Extraktor, Codex-Tokenizer, Ink-Transpiler
```java
public final class VJavaSsaOptimizer {
    public record Report(int foldedValues, int propagatedPhis, int foldedBranches, int removedBlocks, int removedValues) { boolean changed() }
    public static Report optimize(VJavaSsaIr.Function fn)          // #1034, in-place, idempotent
}
// VJavaBytecodeEmitter: emit(checked, module, boolean optimize); VJavaSsaIr-Felder jetzt paketsichtbar (nicht final: Value.block)

public final class VJavaAudioGraphAnalyzer {                         // #2049
    public enum Code { AUDIO_GRAPH_CYCLE, STEM_DURATION_MISMATCH, UNREACHABLE_MUSIC_STATE, MISSING_STEM_FILE, STEM_SAMPLE_RATE_MISMATCH }
    public record StemInfo(int sampleRate, double durationSeconds); public interface StemProbe { Optional<StemInfo> probe(String assetPath); }
    public record Finding(Code code, String message, String sourceFile, int line, int column)
    public static List<Finding> analyze(List<? extends VJavaAudioAst.AudioDeclaration> declarations, StemProbe probe)
}

public final class IcuMessageExtractor {                             // #2648 / #2628
    public enum Kind { PLURAL, SELECTORDINAL, SELECT }
    public record Expression(int start, int end, String text); public record Argument(String name, Kind kind)
    public record Slot(String path, String sourceText, boolean addedForTarget)
    public static List<Expression> findExpressions(String text); public static boolean containsIcu(String text)
    public static List<Argument> arguments(String expression)       // IllegalArgumentException bei ungültigem ICU (z. B. ohne other)
    public static List<Slot> decompose(String text, String targetLanguage)
    public static String skeleton(String text, String targetLanguage)  // pl -> {n, plural, one {} few {} many {} other {}}
}

public final class CodexLinkTokenizer {                              // #4232
    public enum LinkKind { CODEX, EVENT }
    public sealed interface Token permits Text, Tag, Link { int start(); int end(); String raw(); }
    public record Link(int start, int end, String raw, LinkKind kind, String id, int idStart, int idEnd, int labelStart, int labelEnd, List<Token> label, int displayStart, int displayEnd)
    public static List<Token> tokenize(String text); public static String render(List<? extends Token> tokens)
    public static List<Link> links(String text); public static String plainText(String text)
}

public final class InkJsonTranspiler {                               // #4234
    public record Result(String vjava, List<String> labels, int knots, int stitches, int textLines, int choices, int diverts, int variables, List<String> unsupported)
    public static Result transpile(String inkJson)
}
```
- `tools.VJavaLinter` meldet zusätzlich `AUDIO_GRAPH_CYCLE`, `STEM_DURATION_MISMATCH`, `STEM_SAMPLE_RATE_MISMATCH`, `MISSING_STEM_FILE`, `UNREACHABLE_MUSIC_STATE` (`#2049`) sowie `ICU_SCHEMA_MISMATCH`/`ICU_SYNTAX_ERROR` (`#2628`).
- Ink-Abbildung: Knot → `label knot`, Stitch → `label knot.stitch`, innere Container (Gathers, Choice-Zweige, Positions-Diverts) → eigene Labels mit statischer Fortsetzung; Once-only-Choices über `ink_seen_<label>`.

## P1-Welle 11b/12 (Agent A): Closures, Channels, Scopes, Tailrec, Typ-Aliase, Traits (`#1031`–`#1033`, `#1035`–`#1037`)

- **Closures (`#1031`)**: Erfasste Variablen leben in `Cell`-Objekten (Lua-Upvalues). Jede Deklarationsausführung erzeugt eine neue Zelle (Zellen pro Schleifendurchlauf); Closures kopieren die Zell-Referenzen. Ein `CaptureScan` markiert vorab, welche Deklarationen geboxt werden. Lokales `def` (`LocalFunStmt`), Funktionstypen und die Builtins `map`, `filter`, `fold`.
- **Channels (`#1032`)**: `channel(cap)`, `send`, `recv` (liefert `T?`, `null` nach `close`), `close`, Statement `select:` mit `recv(ch) as v:`, `send(ch, v):` und `else:`. Typen `Channel[T]` (auch `Channel<T>`). Neue Coroutine-Zustände `READY`, `WAIT_CHANNEL`, `WAIT_GROUP`, `CANCELLED`, `FAILED`.
- **Strukturierte Nebenläufigkeit (`#1033`)**: `task_scope s:`, `spawn(s, task)`, `cancel(s)`, `cancel_task`, `is_cancelled`, `await_all`, `await_race`. `cancel()` ist synchron und kaskadiert, d. h. alle offenen Kinder sind im selben Tick `isCancelled`. Das Verlassen des Blocks wartet auf alle Kinder (Return bricht Rest ab). Ein fehlgeschlagenes Kind bricht Geschwister ab und lässt den Besitzer fehlschlagen. Ungescopte Fehler ohne Gruppen-Warter werden wie bisher aus `update()` geworfen.
- **`@tailrec` / `@inline` (`#1035`)**: Annotationen in derselben oder der vorangehenden Zeile (auch in VN-`.vjava`-Dateien). `@tailrec` prüft alle Selbstaufrufe auf Endposition (`INVALID_TAILREC`); Interpreter: `TAIL`-Marker mit Parameter-Neubindung, SSA: Schleifenkopf mit Phis. `@inline`: Expansion in der SSA (einzeilige, nicht rekursive Helfer, Tiefe <= 8). Grenze: `match` im Endaufruf läuft nur im Interpreter, der Emitter meldet es als Diagnose.
- **Typ-Aliase, Union, Newtype (`#1036`)**: `typealias Name[T] = Typ` (transparent, Zyklenschutz), `A | B` (flach, sortiert, implizites Widening, Typmuster `x: T`, Erschöpfung), `newtype Name = Typ` (nominell, Laufzeit/JVM identisch zum Grundtyp, `.value`, keine Operatoren). Unions von Newtypes sind verboten (`INVALID_TYPE_DECLARATION`).
- **Traits (`#1037`)**: Methodenkörper in `trait` (Default-Methoden) und `impl`, `self`, `Self`. Fehlende Pflichtmethode: `MISSING_TRAIT_METHOD`; falsche Signatur: `UNSATISFIED_TYPE_BOUND`. Laufzeit-Dispatch über Methodentabellen je Typschlüssel.
- **Neue Diagnose-Codes**: `INVALID_TAILREC`, `MISSING_TRAIT_METHOD`, `INVALID_TYPE_DECLARATION`.
- **Bekannte Grenzen**: Coroutine-Snapshots (`capture()`) schlagen für Coroutinen mit `Cell`s oder `Channel`s fehl (`IllegalStateException`); Channels/Scopes sind nicht im Bytecode-Emitter (nur skalare Teilmenge).

## P1-Welle 14 (Agent A): `preload` (`#5644`)
- `VJavaAst.PreloadStatement(boolean chapter, String target, ...)`: `preload chapter "<label>"` bzw. `preload asset "<pfad>"`.
- `ScriptRuntime.PreloadHandler` (`preloadChapter`, `preloadAsset`) per `setPreloadHandler`; ohne Handler ist `preload` ein No-op. Implementierung: `de.swfdtf.assets.SceneAssetSwitcher`.

## P1-Welle 22 (Agent A): Physik-Annotationen (`#3644`)
- `VJavaPhysicsAst` (`Annotation`, `BodyDecl`) und `VJavaPhysicsDslParser`: Annotationszeilen `@Rigidbody(mass=…)`, `@BoxCollider(size=[x,y,z])`, `@SphereCollider(radius=…)`, `@CapsuleCollider(radius=…, height=…)`, `@Trigger` gefolgt von `body <Name>` auf oberster Ebene; semantische Prüfung (genau ein Collider, Wertebereiche, doppelte/unbekannte Annotationen/Argumente) mit `VJavaParseException` (Datei/Zeile).
- `VJavaParser` legt die Deklaration als `VJavaAst.CoreDeclaration` mit Schlüsselwort `body` ab (kein neues Record-Feld); `VJavaCoreParser.parseScriptFile` überspringt sie. Lowering auf `PhysicsWorld`: `de.swfdtf.physics.PhysicsBodyCompiler`.
- `behavior <Name> { ... }` (`#4428`): `VJavaParser` erfasst den geklammerten Block als `CoreDeclaration` mit Schlüsselwort `behavior`; `VJavaCoreParser.parseScriptFile` überspringt ihn. Übersetzung: `de.swfdtf.ai.BehaviorDslCompiler`.

## P1-Welle 36 (Agent B): `theme`-Block (`#1842`)

`VJavaParser` akzeptiert top-level `theme <name> [extends <parent>]:` mit Zeilen `--token = wert` und legt sie als `configValues`-Einträge `theme.<name>.<--token|extends>` ab (gelesen von `ui.UiThemeTokenSheet#load`).

## `startup`-Block (`#5621d`)

`VJavaParser` akzeptiert top-level `startup:` mit Zeilen `schluessel = wert` (wie `config`) und legt sie als `configValues`-Einträge `startup.<schlüssel>` ab (gelesen von `core.StartupConfig#fromConfigValues`; Logo, Titel, Untertitel, Hintergrund, `min_duration`, `progress_bar`, `skip_key`, `reduced_motion`, `enabled`). Keine AST-Änderung; `tools.StartupConfigLoader` parst nur die `main.vjava`.

## Kapitel-1-Compilerziele (#1066–#1075, #1112–#1115)

Syntax: `fn` = `def`; `$name`-Globale; `@pure`, `@serializable`, `@deprecated("…")`; `pub use a.b::X as Y`;
`requires`/`ensures` (mit `result`); `struct S(v: Int) invariant v >= 0`; Effekte `def f() -> T !io !scene !state`
(nur deklarierte Funktionen, Builtins zählen nicht); `Int<lo..hi>`, `Int<lo..=hi>`, `NonEmptyList[T]`;
`def Polar.unapply(v)` als Muster `Polar(r, t)` (nur im selben Modul); `r"…"`; neue Builtin `atan2`.
Grenzen: Invarianten nur bei Konstruktion im eigenen Modul; Heredocs nur in eigenständigen Kernquellen.

## Kapitel 1: `@async_iter` (`#1119`)

`@async_iter async def f(out: Channel[T])` erlaubt `yield x` (= `await send(out, x)`) und schließt den Kanal am Ende;
Backpressure entsteht durch die Kanalkapazität, z. B. `channel(1)` (`#1119`).

`ScriptRuntime.setLabelListener(Consumer<String>)` meldet jedes betretene Label (`#1331`).

## 3D (docs/3D.md)
- `VJavaStage3DDslParser`: Zeilen von `object3d`/`room3d` und 3D-Anweisungen; `Stage3DInterpreter` fuehrt sie auf der
  `Stage3D` aus (beide paketintern).
- `VJavaAst.Declaration3D` (`Object3DDecl`, `Room3DDecl`) in `ScriptFileAst`/`ProjectAst.declarations3d`.
- Neue Anweisungen: `Despawn3DStatement`, `Set3DStatement`, `Light3DStatement`, `Sun3DStatement`, `Sky3DStatement`,
  `Bloom3DStatement`, `Hide3DStatement`.
- `ConditionEvaluator.evaluate(expr, state, persistent, fallback)` loest unbekannte Namen auf (`s1.y`).
- `ExecutionSnapshot.stage3d` und `SaveSlotData.SavedScriptPosition.stage3d` tragen den Buehnenstand.

## Music Macro Language (#2075)

`MmlParser.parse(String)` liefert `Note`-Ereignisse; Fehler als `MmlException` mit Spalte.
