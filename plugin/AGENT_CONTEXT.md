# IntelliJ-Plugin `vjava` — AGENT_CONTEXT

Eigenes Gradle-Projekt (nicht Teil des Projekt-Gates). Übersetzt `FileTokenIndex` (LSP), die CST-Klassen und
`VJavaFormatter`/`FormatterConfig` der Engine unverändert mit (`engineSources` in `build.gradle.kts`).

Tests offline (vorher im Hauptprojekt `./gradlew compileJava processResources installDist`):
`./gradlew --offline test -Pvjava.localTestFramework -Pvjava.localJunit4=<junit-4.13.2.jar>:<hamcrest-core-1.3.jar>:<opentest4j.jar>`

| Ziel | Typen |
| :--- | :--- |
| `#5281` Referenzen, Find Usages | `VJavaPluginSymbols` (`de.swfdtf.lsp`), `VJavaReferenceContributor`, `VJavaReference`, `VJavaFindUsagesProvider`, `VJavaImageReferencesSearch`, `VJavaFiles` |
| `#5282` Go to Symbol | `VJavaGotoSymbolContributor`, `VJavaDeclarationIndex`, Deklarationstypen `def`/`record`/`enum`/`trait`/`type` |
| `#5283` Inspektionen | `VJavaUnusedVariableInspection`, `VJavaUnreachableLabelInspection`, `VJavaDeprecatedUsageInspection`, `VJavaRemoveDeclarationFix`, `VJavaUsages`, `VJavaProjectRoot` |
| `#5284` Reformat Code | `VJavaFormattingModelBuilder`, `VJavaFormatPostProcessor`, `VJavaCodeStyleSettings(Provider)` |
| `#5285` Struktur | `VJavaStructureViewFactory`, `VJavaBreadcrumbsProvider` |
| `#5286` Run/Debug | `KagayakiRunConfigurationType`, `KagayakiRunConfiguration`, `KagayakiRunConfigurationEditor`, `KagayakiRunConfigurationProducer`, `KagayakiRunLineMarker`; Engine-Schalter `--start-label` |
| `#5353` Dialogvorschau | `DialoguePreviewToolWindow`, `DialoguePreviewPanel` (Swing-Annäherung der ADV-Textbox, kein Engine-Rendering), `DialoguePreviewModel`, `VJavaAssets` |
| `#5354` Asset-Gutter | `AssetGutterIconProvider`, `AudioPreviewPlayer` (WAV direkt, Ogg über `de.swfdtf.tools.AudioPreviewCli`; braucht `installDist`) |
| `#5355` Story-Graph | `StoryGraphToolWindow`, `StoryGraphPanel` (Kanten: `jump`/`call`) |
| `#5356` XDebugger | `VJavaDebugConfiguration(Type)`, `VJavaDebugRunner`, `VJavaDebugProcess`, `VJavaLineBreakpointType`, `DapClient`; der DAP-Adapter führt das Skript ohne Fenster aus (Dialoge laufen weiter, Menüs wählen die erste Option) |
