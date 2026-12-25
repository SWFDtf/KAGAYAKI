# IntelliJ-Plugin `vjava` & Multi-IDE Suite — AGENT_CONTEXT

Eigenes Gradle-Projekt (nicht Teil des Projekt-Gates). Übersetzt `FileTokenIndex` (LSP), die CST-Klassen,
die String-/Doc-Parser (`DialogueMarkupParser`, `DialogueBeatTokenizer`, `CodexLinkTokenizer`,
`DocCommentParser`, `ModalLexer`) und `VJavaFormatter`/`FormatterConfig` der Engine unverändert mit
(`engineSources` in `build.gradle.kts`).

Tests offline (vorher im Hauptprojekt `./gradlew compileJava processResources installDist`):
`./gradlew --offline test -Pvjava.localTestFramework -Pvjava.localJunit4=<junit-4.13.2.jar>:<hamcrest-core-1.3.jar>:<opentest4j.jar>`

Multi-IDE-Pakete bauen (`build/distributions/` + `build/vscode-dev/`):
`./gradlew buildPlugin packageMultiIde`

Sandbox-IDE direkt starten (optional mit Projektpfad):
`./gradlew runIde` · `./gradlew runIde -Pvjava.openProject=demo/project`

Dokumentation: [docs/INDEX.md](docs/INDEX.md) (`SCHNELLSTART_UND_RUN_IDE.md`, `ARCHITEKTUR_UND_HIGHLIGHTING.md`, `WERKZEUGE_UND_DEBUGGING.md`, `MULTI_IDE_HANDBUCH.md`)

| Ziel | Typen |
| :--- | :--- |
| Basis / Lexer / Highlighting | `VJavaLanguage`, `VJavaFileType`, `VJavaIcons`, `VJavaTokenType`, `VJavaTokenTypes`, `VJavaLexer`, `VJavaParserDefinition`, `VJavaPsiFile`, `VJavaSyntaxHighlighter`, `VJavaSyntaxHighlighterFactory`, `VJavaColorSettingsPage`, `colorSchemes/VJavaDefault.xml`, `colorSchemes/VJavaDarcula.xml` |
| Semantik & Rich-Text | `VJavaSemanticAnnotator`, `VJavaStringAnnotator` (nutzt `DialogueMarkupParser`, `DialogueBeatTokenizer`, `CodexLinkTokenizer`, `ModalLexer`) |
| Java-21-Injection | `VJavaJavaBlockElement`, `VJavaJavaBlockManipulator`, `VJavaJavaInjector` |
| Editor-Komfort | `VJavaCommenter`, `VJavaPairedBraceMatcher`, `VJavaFoldingBuilder`, `VJavaColorProvider` |
| Multi-IDE (`multi-ide/`) | `shared/vjava.tmLanguage.json`, `vscode/` (LSP/DAP-Bridge, WCAG-Themes, Snippets, `.vsix`), `tree-sitter/` (`grammar.js` + Queries), `neovim/`, `textmate/` (`.tmbundle`) |
| Eigene Java-Klassen: `@VJava`-Vervollständigung und Sprung in die `.java`-Datei | `game/VJavaGameClasses` (Textsuche, ohne Java-PSI), `VJavaGameCompletionContributor`, `VJavaGameGotoDeclarationHandler` |
| `#5281` Referenzen, Find Usages | `VJavaPluginSymbols` (`de.swfdtf.lsp`), `VJavaReferenceContributor`, `VJavaReference`, `VJavaFindUsagesProvider`, `VJavaImageReferencesSearch`, `VJavaFiles` |
| `#5282` Go to Symbol | `VJavaGotoSymbolContributor`, `VJavaDeclarationIndex`, Deklarationstypen `def`/`record`/`enum`/`trait`/`type`/`object3d`/`room3d`/`macro`/`theme`/`music_graph`/`input_set` |
| `#5283` Inspektionen | `VJavaUnusedVariableInspection`, `VJavaUnreachableLabelInspection`, `VJavaDeprecatedUsageInspection`, `VJavaRemoveDeclarationFix`, `VJavaUsages`, `VJavaProjectRoot` |
| `#5284` Reformat Code | `VJavaFormattingModelBuilder`, `VJavaFormatPostProcessor`, `VJavaCodeStyleSettings(Provider)` |
| `#5285` Struktur | `VJavaStructureViewFactory`, `VJavaBreadcrumbsProvider` |
| `#5286` Run/Debug | `KagayakiRunConfigurationType`, `KagayakiRunConfiguration`, `KagayakiRunConfigurationEditor`, `KagayakiRunConfigurationProducer`, `KagayakiRunLineMarker`; Engine-Schalter `--start-label` |
| `#5353` Dialogvorschau | `DialoguePreviewToolWindow`, `DialoguePreviewPanel` (Swing-Annäherung der ADV-Textbox, kein Engine-Rendering), `DialoguePreviewModel`, `VJavaAssets` |
| `#5354` Asset-Gutter | `AssetGutterIconProvider`, `AudioPreviewPlayer` (WAV direkt, Ogg über `de.swfdtf.tools.AudioPreviewCli`; braucht `installDist`) |
| `#5355` Story-Graph | `StoryGraphToolWindow`, `StoryGraphPanel` (Kanten: `jump`/`call`) |
| `#5356` XDebugger | `VJavaDebugConfiguration(Type)`, `VJavaDebugRunner`, `VJavaDebugProcess`, `VJavaLineBreakpointType`, `DapClient`; der DAP-Adapter führt das Skript ohne Fenster aus (Dialoge laufen weiter, Menüs wählen die erste Option) |
