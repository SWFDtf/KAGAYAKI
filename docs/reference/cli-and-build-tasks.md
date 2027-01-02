# Kommandozeile und Build-Tasks

Diese Seite listet jeden selbst definierten Gradle-Task, jede Kommandozeilenklasse, jede Systemeigenschaft und jede Umgebungsvariable von KAGAYAKI. Ein *Task* ist ein benannter Arbeitsschritt des Build-Werkzeugs Gradle. Welche Dateien die Werkzeuge lesen und schreiben, steht in [Konfiguration und Dateiformate](config-and-file-formats.md).

## Grundregeln

- Starte Gradle im Stammordner des Repositorys mit `./gradlew <task>`, unter Windows mit `gradlew.bat <task>`.
- Eine Property übergibst du mit `-Pname=wert`. Bei Schaltern wie `-Pobfuscate` zählt nur, dass sie da sind. Auch `-Pobfuscate=false` schaltet sie ein.
- Relative Pfade gelten ab dem Stammordner des Repositorys.
- Scheitert ein Task, endet Gradle selbst immer mit Exitcode `1`. Die Exitcodes in den Tabellen gelten für den direkten Start der Java-Klasse.
- Voraussetzung ist ein JDK 21. Weitere Voraussetzungen stehen beim Task.
- Wirft eine Klasse eine Ausnahme, ohne sie selbst zu behandeln, endet der Java-Prozess mit Exitcode `1`.

Es gibt drei getrennte Builds mit eigenen Tasks und dazu das Gradle-Plugin für eigene Spiele:

| Build | Aufruf | Zweck |
| :--- | :--- | :--- |
| Haupt-Build | `./gradlew <task>` | Engine, Web, Android, iOS, Prüfungen |
| Demo | `./gradlew -p demo <task>` | Schneewittchen-Demo |
| IntelliJ-Plugin | `./gradlew -p plugin <task>` | Editor-Erweiterungen |
| Gradle-Plugin `io.github.swfdtf` | im eigenen Spielprojekt | Spiel starten, anlegen, exportieren |

Die Ordner `2d-dem` und `3d-dem` sind reine vJava-Projekte ohne eigene Build-Datei. Du startest sie mit `runStandalone`.

## Alle `-P`-Properties des Haupt-Builds

| Property | Default | Gelesen von |
| :--- | :--- | :--- |
| `-PkagayakiVersion` | `1.5.0-SNAPSHOT` | Version der Bibliothek, `releaseLibraryJar`, `releaseAllJar`, `docsZip`, Veröffentlichung |
| `-PkagayakiProject` | keiner | `runStudio`, `runStandalone`, `transformJava`, `setupIde`, `testGame`, `exportGame`, `bakeFontPack` |
| `-PoutputDir` | `build/export` | `exportGame` |
| `-Pexport` | `vpak` | `exportGame`; erlaubt sind `vpak` und `jar` |
| `-Pobfuscate` | aus (Schalter) | `exportGame` mit `-Pexport=jar` |
| `-PencryptStrings` | aus (Schalter) | `exportGame` mit `-Pexport=jar` |
| `-PkagayakiBundleType` | `app-image` | `jpackageBundle` |
| `-PwebProject` | `demo/project` | `webBuild`, `webRun`, `webTest`; Ersatz für `-PmobileProject` bei den WebView-Hüllen |
| `-PmobileProject` | `demo/project` | alle Android- und iOS-Tasks |
| `-PandroidWasm` | aus (Schalter) | `webBuildAndroid` |
| `-PkgReference` | aus (Schalter) | `assembleAndroidNative` |
| `-PpseudoProject` | `demo/project` | `pseudoLocScreenCheck` |
| `-PgraalvmHome` | `GRAALVM_HOME` | `buildIosNative` |
| `-Ptarget` | keiner, Pflicht | `buildTarget` |
| `-PtestLocale` | Sprache des Systems | `test`; zum Beispiel `tr` oder `de` |
| `-PskipMutationGate` | aus (Schalter) | `test` |
| `-PfuzzTestSeconds` | `4` | `test` |
| `-PgrammarFuzzCount` | `1000000` | `test` |
| `-PfuzzSeconds` | `600` | `fuzzDsl` |
| `-PfuzzSeed` | `3223` | `fuzzDsl` |
| `-PsaveSchemaScan` | Klassen von `main` | `verifySaveSchema` |
| `-PsaveSchemaSnapshots` | `src/main/save-schemas` | `verifySaveSchema` |
| `-PsaveSchemaUpdate` | aus (Schalter) | `verifySaveSchema` |
| `-PjmhArgs` | leer | `jmhBench`, `jmh` |
| `-PperfStrict` | aus (Schalter) | `perfGate`, `parserPerfGate` |
| `-PmutationChanged` | leer, also alles; sonst geänderte Dateien, mit Komma getrennt | `mutationGate` |
| `-PpitestChanged` | leer, also die festen Zielklassen; sonst geänderte Dateien, mit Komma getrennt | `pitest`, `pitestGate` |
| `-PnullawayPackages` | `de.swfdtf.core.api` | `compileJava` |
| `-PrequireShaderTools` | aus (Schalter) | `validateShaders` |
| `-PnarrativeProject` | `demo/project` | `checkNarrative` |
| `-Pl10nProject` | `demo/project` | `auditLocalization` |
| `-PallocFrames` | `1000` | `jfrAllocGate` |
| `-PallocMaxBytes` | `1024` | `jfrAllocGate` |
| `-PbatchMaxDrawCalls` | `12` | `drawCallBenchmark` |
| `-PfontMinHitRate` | `98.0` | `fontAtlasBenchmark` |
| `-PgcCollector` | `zgc` | `gcPauseBudgetTest`; erlaubt sind `zgc`, `g1`, `current` |
| `-PgcDurationSeconds` | `60` | `gcPauseBudgetTest` |
| `-PgcMaxPauseMs` | `2.0` | `gcPauseBudgetTest` |
| `-PbootProject` | `demo/project`, sonst temporäre `FULL_DEMO` | `coldBootGate` |
| `-PbootBudgetMs` | `1200` | `coldBootGate` |
| `-PuiAuditProject` | `demo/project`, sonst temporäre `FULL_DEMO` | `uiLayoutAudit` |
| `-PtemplateProject` | keiner, Pflicht | `migrateTemplateProject` |
| `-PtemplateDirs` | leer | `validateAllTemplates` |
| `-PsbomSigningKey` | keiner | `sbom` |
| `-PsbomSigningPub` | keiner | `sbom` |

## Spiel starten und bearbeiten

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `runStandalone` | Startet `de.swfdtf.StandaloneMain`, also nur das Spielfenster. | keine | `-PkagayakiProject` (optional) |
| `runStudio` | Startet `de.swfdtf.Main --studio`, also Studio und Spielfenster. | keine | `-PkagayakiProject` (optional) |
| `run` | Startet `de.swfdtf.Main`. Der Task kommt aus dem Gradle-Plugin `application`. | keine | `--args="<Argumente>"` |
| `transformJava` | Übersetzt jede `.vjava`-Datei in lesbaren Java-Quelltext unter `build/generated/vjava`. Schreibt nur geänderte Dateien. | keine | `-PkagayakiProject` (Pflicht) |
| `bakeFontPack` | Backt die Schriften des Projekts in allen Oberflächengrößen auf allen Kernen vor; der Start liest sie nur noch ein. | keine | `-PkagayakiProject` (Pflicht) |
| `setupIde` | Legt `build.gradle` und `settings.gradle` im Spielordner an, damit die IDE deine `.java`-Dateien versteht. Vorhandene Dateien bleiben, auch die `.kts`-Fassungen. | keine | `-PkagayakiProject` (Pflicht) |
| `testGame` | Führt die JUnit-Tests aus `<Projekt>/test` aus. JARs aus `<Projekt>/lib` liegen auf dem Klassenpfad. | keine | `-PkagayakiProject` (Pflicht) |
| `runPlayground` | Startet den Formatter-Spielplatz auf `http://127.0.0.1:8765/`. | keine | keine |

Ohne `-PkagayakiProject` suchen `runStudio` und `runStandalone` das Projekt selbst. Die Reihenfolge steht bei [`Main`](#main).

```bash
./gradlew runStandalone -PkagayakiProject=2d-dem
./gradlew runStudio -PkagayakiProject=meinspiel
./gradlew run --args="--project meinspiel --start-label kapitel2"
./gradlew testGame -PkagayakiProject=meinspiel
```

## Spiel exportieren und verpacken

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `exportGame` | Exportiert ein Spiel samt Laufzeit-JAR und Startskripten nach `build/export`. | `packageStandalone` | `-PkagayakiProject` (Pflicht), `-PoutputDir`, `-Pexport`, `-Pobfuscate`, `-PencryptStrings` |
| `packageStandalone` | Baut `build/dist/kagayaki-standalone-1.0.0.jar` mit Hauptklasse `de.swfdtf.StandaloneMain`, ohne Studio-Fenster. Enthält nur die Natives des Build-Rechners. | keine | keine |
| `jpackageBundle` | Baut mit `jpackage` eine App samt Java-Laufzeit in `build/jpackage`. Dein Spiel ist nicht enthalten. | `packageStandalone` | `-PkagayakiBundleType` |
| `notarizeMac` | Signiert und notarisiert `build/jpackage/KAGAYAKI.app`. Braucht macOS sowie `KAGAYAKI_SIGN_IDENTITY` und `KAGAYAKI_NOTARY_PROFILE`. | keine; führe vorher `jpackageBundle` aus | keine |
| `releaseLibraryJar` | Bibliothek als `build/release/kagayaki-<version>.jar`. | keine | `-PkagayakiVersion` |
| `releaseAllJar` | Allein lauffähige JAR mit Spiel, Studio und Natives für sechs Desktop-Plattformen: `build/release/kagayaki-<version>-all.jar`. | keine | `-PkagayakiVersion` |
| `docsZip` | Packt Nutzer-Doku nach `build/distributions/kagayaki-docs-<version>.zip`. | keine | `-PkagayakiVersion` |
| `buildTarget` | Schreibt nur einen Plan nach `build/targets/<ziel>/build-plan.properties`. Es entsteht kein Programm. | keine | `-Ptarget` (Pflicht), zum Beispiel `web-wasm32` |
| `sbom` | Schreibt eine Stückliste aller Bibliotheken (CycloneDX) nach `build/reports/sbom/bom.json` und prüft Lizenzen. Signiert nur, wenn beide Schlüssel gesetzt sind. | keine | `-PsbomSigningKey`, `-PsbomSigningPub` |
| `releaseDryRun` | Probelauf vor einem Release. Danach laufen in der Demo `check`, `lintDemo` und `packageDemo`. | `check`, `javadoc`, `packageStandalone` | keine |

Die Nummer `1.0.0` in den Namen von `packageStandalone` und `jpackageBundle` ist die feste Projektversion. `-PkagayakiVersion` ändert sie nicht.

```bash
./gradlew exportGame -PkagayakiProject=meinspiel
./gradlew exportGame -PkagayakiProject=meinspiel -Pexport=jar -Pobfuscate -PencryptStrings -PoutputDir=/tmp/release
./gradlew jpackageBundle -PkagayakiBundleType=dmg
```

Die Schritte im Zusammenhang erklärt [Bauen und verteilen](../how-to/build-and-distribute.md).

### Veröffentlichen

Die Tasks kommen aus dem Gradle-Plugin `maven-publish`. Der Build legt die Publikation `mavenJava` und die Ziele fest.

| Task | Ziel | Voraussetzung |
| :--- | :--- | :--- |
| `publishToMavenLocal` | lokales Maven-Verzeichnis | keine |
| `publishMavenJavaPublicationToCentralRepository` | Maven Central | `CENTRAL_USERNAME`, `CENTRAL_PASSWORD`; feste Versionen zusätzlich `SIGNING_KEY` und `SIGNING_PASSWORD` |
| `publishMavenJavaPublicationToGitHubPackagesRepository` | GitHub Packages | nur vorhanden, wenn `GITHUB_TOKEN` gesetzt ist; dazu `GITHUB_ACTOR` |

## Web

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `webBuild` | Baut das Projekt als installierbare Web-App mit der Desktop-Oberfläche (JavaScript, WebGL 2) nach `build/web/demo-vn`. Mit `-PwebHtml` die frühere HTML-Oberfläche (WebAssembly, Größenbericht in `build/web/demo-vn-work/size-report.html`). | keine | `-PwebProject`, `-PwebHtml` |
| `webRun` | Baut wie `webBuild` und liefert die Seite unter `http://127.0.0.1:8000` aus. | `webBuild` | `-PwebPort`, wie `webBuild` |
| `webTest` | Testet die HTML-Oberfläche in Chromium, Firefox und WebKit (eigener Bau nach `build/web-html`). Entfällt bei `CI=true`. | `webTestSite` | `-PwebProject` |

```bash
./gradlew webBuild -PwebProject=2d-dem
```

Der Ausgabeordner heißt immer `demo-vn`, auch bei einem anderen Projekt.

## Android

`-PmobileProject` wählt das Spiel. Fehlt es, gilt bei der WebView-Hülle `-PwebProject`, sonst `demo/project`. Alle Bau-Tasks brauchen das Android-SDK. Gesucht wird es in `ANDROID_HOME`, sonst in `~/Library/Android/sdk`.

### WebView-Hülle

Das Spiel läuft hier als Web-Build in einer Browser-Ansicht.

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `webBuildAndroid` | Web-Build für die Hülle nach `build/web-android`. Standard ist JavaScript, mit Schalter WebAssembly. | keine | `-PmobileProject`, `-PwebProject`, `-PandroidWasm` |
| `generateAndroidProject` | Schreibt das Gradle-Projekt der App nach `build/android` und kopiert den Gradle-Wrapper dazu. | `webBuildAndroid` | `-PmobileProject` |
| `writeAndroidLocalProperties` | Schreibt den SDK-Pfad nach `build/android/local.properties`. | `generateAndroidProject` | keine |
| `assembleAndroidDebug` | Baut in `build/android` mit `assembleDebug` und `bundleRelease`. | `writeAndroidLocalProperties` | keine |
| `buildAndroid` | Kopiert `app-debug.apk` und das unsignierte `app-release.aab` nach `<Projekt>/dist/android`. | `assembleAndroidDebug` | `-PmobileProject` |

### Native App

Die Engine läuft hier direkt auf Android, ohne WebView.

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `generateAndroidNativeProject` | Schreibt Manifest, Symbole und App-Werte nach `build/android-native/wrapper`. | keine | `-PmobileProject` |
| `assembleAndroidNative` | Baut `experiments/android-native`. Reicht `--offline` weiter. Mit `-PkgReference` entsteht zusätzlich `build/android-native/inner/gen/reference.txt` mit der Dialogfolge am Desktop. | `generateAndroidNativeProject`, `jar` | `-PmobileProject`, `-PkgReference` |
| `buildAndroidNative` | Kopiert `app-native-debug.apk` und das unsignierte `app-native-release.aab` nach `<Projekt>/dist/android`. | `assembleAndroidNative` | `-PmobileProject` |

Der innere Build `experiments/android-native` definiert zwei eigene Tasks. Du rufst sie nicht selbst auf:

| Task | Zweck | Abhängigkeiten |
| :--- | :--- | :--- |
| `compileTools` | Übersetzt das Vorbereitungswerkzeug. | keine |
| `precompile` | Übersetzt die Java-Blöcke des Spiels und packt das Projekt in die App-Daten. Läuft vor `preBuild`. | `compileTools` |

`assembleAndroidNative` übergibt ihm `-PkgProject`, `-PkgEngine`, `-PkgWrapper` und `-PkgBuild`. Fehlt eine davon, bricht der innere Build ab.

```bash
./gradlew buildAndroid -PmobileProject=meinspiel
./gradlew buildAndroidNative -PmobileProject=meinspiel
```

## iOS

Alle Bau-Tasks brauchen macOS mit Xcode.

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `webBuildJs` | Web-Build als JavaScript nach `build/web-js`. | keine | `-PmobileProject`, `-PwebProject` |
| `generateIosProject` | Schreibt das Xcode-Projekt der WebView-Hülle nach `build/ios`. | `webBuildJs` | `-PmobileProject`, `-PwebProject` |
| `buildIos` | Baut die unsignierte Simulator-App nach `build/ios/products`. | `generateIosProject` | `-PmobileProject`, `-PwebProject` |
| `nativeIosPlist` | Schreibt `build/ios-native/Info.plist` für die native App. | keine | `-PmobileProject` |
| `buildIosNative` | Baut die native App mit GraalVM Native Image. Inoffizieller Weg, braucht GraalVM CE 25 und einen Mac mit Apple-Chip. | `jar`, `nativeIosPlist` | `-PmobileProject`, `-PgraalvmHome` |

```bash
./gradlew buildIos -PmobileProject=meinspiel
./gradlew buildIosNative -PmobileProject=meinspiel -PgraalvmHome=/pfad/zu/graalvm/Contents/Home
```

## Prüfen und testen

`check` führt die üblichen Prüfungen aus (Tests, Checkstyle) und dazu `verifySaveSchema` und `verifyDocSnippets`. Gibt es `security/cve-mirror.json`, gehört auch `cveAudit` dazu.

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `test` | JUnit-Tests aus `src/test/java`. Der Build ergänzt nur die Properties. | Standard | `-PtestLocale`, `-PskipMutationGate`, `-PfuzzTestSeconds`, `-PgrammarFuzzCount` |
| `e2eTest` | Ende-zu-Ende-Tests aus `src/e2eTest/java`. | keine | keine |
| `gpuTest` | OpenGL-Tests aus `src/gpuTest/java`, eine JVM je Testklasse. Entfällt bei `CI=true`. | `packageStandalone` | keine |
| `uiGoldenTest` | UI-Screens gegen Referenz-PNGs (SSIM), läuft auch bei `CI=true`; braucht einen OpenGL-Kontext (`xvfb-run`). | keine | keine |
| `installPlaywrightChromium` | Lädt nur den Testbrowser Chromium. Entfällt bei `CI=true`. | keine | keine |
| `nativeIntegrationTest` | Tests für WebAssembly, WebRTC und FFmpeg. Nicht Teil von `check`, entfällt bei `CI=true`. | `installPlaywrightChromium` | keine |
| `jacocoTestReport` | Bericht der Testabdeckung als XML und HTML. | `test` | keine |
| `verifySaveSchema` | Prüft gespeicherte Datentypen gegen alte Schemas. | `testClasses` | `-PsaveSchemaScan`, `-PsaveSchemaSnapshots`, `-PsaveSchemaUpdate` |
| `verifyDocSnippets` | Übersetzt `java`-Blöcke und prüft `vjava`-Blöcke in `docs/**/*.md`. | `classes` | keine |
| `validateAllTemplates` | Prüft alle Projektvorlagen in sechs Stufen. Der Exitcode steht in `build/template-validation.exit`. | keine | `-PtemplateDirs=a,b` |
| `checkNarrative` | Prüft die Story auf Logikfehler. Nicht Teil von `check`. | keine | `-PnarrativeProject` |
| `auditLocalization` | Prüft Übersetzungen auf fehlende Keys, verwaiste Einträge und Platzhalter-/ICU-Typfehler. Teil von `check`. | keine | `-Pl10nProject` |
| `pseudoLocScreenCheck` | Prüft alle eingebauten Screens mit Pseudotext auf Überläufe. | `classes` | `-PpseudoProject` |
| `jfrAllocGate` | Profiliert Render-Loop-Allokationen per JFR und erzwingt `< 1 KB/Frame`. Nicht Teil von `check`. | `classes` | `-PallocFrames`, `-PallocMaxBytes` |
| `drawCallBenchmark` | Misst Draw-Calls und State-Changes für 1.000 gemischte Sprites, Partikel und Glyphen (`<= 12`). Nicht Teil von `check`. | `classes` | `-PbatchMaxDrawCalls` |
| `fontAtlasBenchmark` | Prüft Cache-Trefferrate (`> 98 %`) und Atlas-Wachstum von `FontAtlas` unter Multi-Script-Last. Nicht Teil von `check`. | `classes` | `-PfontMinHitRate` |
| `gcPauseBudgetTest` | Misst Stop-the-World-GC-Pausen und Safepoints unter ZGC/G1GC (`<= 2,0 ms` bei ZGC). Nicht Teil von `check`. | `classes` | `-PgcCollector`, `-PgcDurationSeconds`, `-PgcMaxPauseMs` |
| `coldBootGate` | Misst die Startzeit einer frischen Kind-JVM bis zum ersten Titelbild-Frame (`< 1.200 ms`). Nicht Teil von `check`. | `classes` | `-PbootProject`, `-PbootBudgetMs` |
| `uiLayoutAudit` | Prüft alle eingebauten UI-Screens in 720p/1080p/4K/Ultrawide und 5 Sprachen auf Überlappungen und abgeschnittene Labels. Nicht Teil von `check`. | `classes` | `-PuiAuditProject` |
| `platformSmoke` | Kurzer Start ohne Fenster: starten, Szene laden, speichern. Budget 60 Sekunden. | `classes` | keine |
| `mutationGate` | Verändert Code absichtlich und prüft, ob Tests das merken. | `testClasses` | `-PmutationChanged=a,b` |
| `pitestGate` | Mutationstests mit PITest, je Paket mindestens 85 %. | `pitest` | `-PpitestChanged=a,b` |
| `validateShaders` | Prüft die GLSL-Shader der Engine, mit glslang und spirv-val, wenn vorhanden. | `classes` | `-PrequireShaderTools` |
| `fuzzDsl` | Füttert Lexer, Parser und Bedingungen mit Zufallseingaben. | keine | `-PfuzzSeconds`, `-PfuzzSeed` |
| `cveAudit` | Meldet bekannte Sicherheitslücken ab CVSS 7,0. Entfällt ohne `security/cve-mirror.json`. | keine | keine |
| `migrateTemplateProject` | Hebt ein altes Vorlagenprojekt auf Manifest v2. Legt `<Projekt>.backup-v1` an. | keine | `-PtemplateProject` (Pflicht) |

```bash
./gradlew check
./gradlew checkNarrative -PnarrativeProject=meinspiel
./gradlew validateAllTemplates -PtemplateDirs=vorlagen/a,vorlagen/b
./gradlew test -PtestLocale=tr -PskipMutationGate
```

## Leistung messen

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `jmhBench` | Führt die JMH-Messungen aus. Ergebnis: `build/reports/jmh/results.json`. | `jmhClasses` | `-PjmhArgs` |
| `jmh` | Misst die häufigsten Codepfade der Engine. Ergebnis: `build/reports/jmh/profile.json`. Danach läuft `jmhVariance`. | `jmhClasses`, `classes` | `-PjmhArgs` |
| `jmhVariance` | Scheitert, wenn eine Messung in `profile.json` um 3 % oder mehr streut. | keine | keine |
| `perfGate` | Vergleicht `profile.json` mit `perf/baseline.json`. Scheitert ab mehr als 5 % Verschlechterung. | keine | `-PperfStrict` |
| `perfBaseline` | Übernimmt `profile.json` als neue `perf/baseline.json`. | keine | keine |
| `parserPerfGate` | Vergleicht `results.json` mit `perf/parser-baseline.json`. Die Grenze steht in der Datei (10 %). | keine | `-PperfStrict` |
| `parserPerfBaseline` | Schreibt `perf/parser-baseline.json` neu. Setze `thresholdPercent` danach von Hand wieder auf `10.0`. | keine | keine |
| `compilerShootout` | Vergleicht vJava mit Ren'Py und Ink. Ergebnis: `build/reports/shootout/report.md`. | keine | keine |

```bash
./gradlew jmhBench -PjmhArgs="ParserBenchmarks"
./gradlew parserPerfGate -PperfStrict
```

## Quelltext und Doku erzeugen

| Task | Zweck und Ergebnis | Abhängigkeiten | Properties |
| :--- | :--- | :--- | :--- |
| `generateBuildInfo` | Schreibt die Klasse `BuildInfo` mit der Version. Läuft automatisch vor dem Übersetzen. | keine | `-PkagayakiVersion` |
| `generateVJavaGrammar` | Erzeugt Syntaxklassen sowie TextMate- und Tree-sitter-Grammatik aus `vjava.ungram`. | keine | keine |
| `generateApiReference` | Erzeugt die Java-API unter `docs/reference/api/pakete` aus Signaturen und Javadoc neu. | `compileApiDoclet` | keine |
| `compileApiDoclet` | Übersetzt das Doclet aus `scripts/docs`. Läuft automatisch vor `generateApiReference`. | keine | keine |
| `generateGrammarDiagrams` | Erzeugt `docs/grammatik-diagramme.html`. | keine | keine |
| `highlightDocs` | Färbt vJava-Blöcke in `docs/*.html` ein und schreibt `editors/highlighting`. | keine | keine |

## Tasks der Demo

Aufruf: `./gradlew -p demo <task>`. Keiner dieser Tasks liest eine Property. Alle arbeiten mit `demo/project`. Außer `gpuTest` starten alle die Klasse `de.swfdtf.demo.Main`.

| Task | Zweck und Ergebnis | Abhängigkeiten |
| :--- | :--- | :--- |
| `runDemoAuto` | Spielt die Demo automatisch in der Konsole durch (`--auto`). | keine |
| `runDemoInteractive` | Spielt die Demo in der Konsole mit deinen Eingaben (`--interactive`). | keine |
| `runDemoStudio` | Öffnet die Demo im Studio (`--studio`). | keine |
| `runDemoStandalone` | Öffnet die Demo im Spielfenster (`--standalone`). | keine |
| `runDemoShowcase` | Schreibt einen Bericht nach `demo/build/showcase` (`--showcase`). | keine |
| `lintDemo` | Prüft die Skripte (`--lint`). | `lintDemoAkt2` |
| `lintDemoAkt2` | Prüft das Projekt `demo/akt2` (`--lint-akt2`). | keine |
| `packageDemo` | Exportiert die Demo nach `demo/build/dist` (`--export`). | keine |
| `gpuTest` | OpenGL-Tests der Demo. Gehört hier zu `check`, entfällt bei `CI=true`. | keine |

## Tasks des Gradle-Plugins `io.github.swfdtf`

Das Plugin nutzt du im eigenen Spielprojekt. Es wendet `application` an und trägt Engine und Natives ein. Eine eigene Extension, also einen Konfigurationsblock in `build.gradle`, gibt es nicht. Die Hauptklasse ist `game.Main`, wenn `src/main/java/game/Main.java` existiert, sonst `de.swfdtf.Main`. Die Einrichtung zeigt [Als Bibliothek verwenden](../how-to/use-as-library.md).

| Task | Zweck | Properties mit Default |
| :--- | :--- | :--- |
| `run` | Startet das Spiel. | `-Pdir`: wird nur übergeben, wenn du sie setzt |
| `runStudio` | Startet das Studio. | `-Pdir`: wie bei `run` |
| `createProject` | Legt ein vJava-Projekt aus einer Vorlage an. | `-Pdir` (`project`), `-Ptemplate` (`STARTER`), `-PwithMain` (aus; nur der Wert `true` zählt) |
| `setupIde` | Legt Build-Dateien für die IDE an. | `-Pdir` (`project`) |
| `transformJava` | Schreibt Java-Quelltext nach `build/generated/vjava`. | `-PkagayakiProject`, sonst `-Pdir`, sonst `project` |
| `bakeFontPack` | Schreibt `assets/fonts/prebaked.msdfpack` in das Projekt. | `-PkagayakiProject` |
| `exportGame` | Exportiert das Spiel. | `-PkagayakiProject`, sonst `-Pdir`, sonst `project`; `-PoutputDir` (`build/export`), `-Pexport` (`vpak`), `-PstandaloneJar` (keiner), `-Pobfuscate`, `-PencryptStrings` |

`-PstandaloneJar` nennt das Laufzeit-JAR, das der Export beilegt. Ohne diese Angabe liegt nur ein Hinweistext bei. Alle Vorlagennamen stehen in [Vorlagen](templates.md).

```bash
./gradlew createProject -Ptemplate=TOP_DOWN_RPG -Pdir=project -PwithMain=true
./gradlew run
./gradlew exportGame -Pexport=jar -PstandaloneJar=/pfad/zu/kagayaki-standalone.jar
```

## Tasks des IntelliJ-Plugins

Aufruf: `./gradlew -p plugin <task>`. Führe für die Tests vorher `./gradlew compileJava` im Stammordner aus.

| Task | Zweck und Ergebnis | Abhängigkeiten |
| :--- | :--- | :--- |
| `engineSources` | Kopiert geteilte Engine-Klassen nach `plugin/build/engine-src`. Läuft automatisch. | keine |
| `packageVsCodeVsix` | Erweiterung für VS Code: `vjava-vscode-1.1.0.vsix` in `plugin/build/distributions`. | keine |
| `packageTextMateBundle` | TextMate-Paket: `vjava-textmate-bundle-1.1.0.zip`. | keine |
| `packageTreeSitterNeovim` | Tree-sitter und Neovim: `vjava-neovim-treesitter-1.1.0.zip`. | keine |
| `prepareVsCodeDev` | Entpackte VS-Code-Erweiterung in `plugin/build/vscode-dev`. | keine |
| `packageMultiIde` | Baut alle Editor-Pakete. | `packageVsCodeVsix`, `packageTextMateBundle`, `packageTreeSitterNeovim`, `prepareVsCodeDev` |

Angepasst sind außerdem `generateLexer` (Lexer aus `VJavaLexer.flex`), `runIde` (Test-IDE) und `test`.

| Property | Default | Wirkung |
| :--- | :--- | :--- |
| `-Pvjava.openProject` | keiner | Projekt, das `runIde` öffnet |
| `-Pvjava.engineRuntime` | keiner | Klassenpfad der Engine für `test`, landet in `kagayaki.runtime` |
| `-Pvjava.localTestFramework` | keiner | lokales Test-Framework statt Download |
| `-Pvjava.localJunit4` | leer | JUnit-4-JARs, mit `:` getrennt, statt Download |

## Kommandozeilenklassen aufrufen

Jede Klasse in diesem Abschnitt hat eine `main`-Methode und liegt im Paket `de.swfdtf` oder darunter. Am einfachsten nutzt du die lauffähige JAR aus `releaseAllJar`. Sie enthält alle Klassen der Engine:

```bash
./gradlew releaseAllJar -PkagayakiVersion=1.5.0
java -cp build/release/kagayaki-1.5.0-all.jar de.swfdtf.tools.StudioCliRunner lint meinspiel
```

In spitzen Klammern stehen Pflichtargumente, in eckigen Klammern optionale. Der Editor-Aufruf eines Servers (LSP, DAP, MCP) läuft direkt über `java`, damit keine Gradle-Ausgabe das Protokoll stört.

## Spielstart

### `Main`

Klasse: `de.swfdtf.Main`. Startet Spiel oder Studio. Ohne Modusflag startet das Spielfenster.

| Flag | Argument | Default | Wirkung |
| :--- | :--- | :--- | :--- |
| `--studio` | keines | aus | Studio und Spielfenster. |
| `--standalone` | optionaler Projektordner | an | Nur das Spielfenster. |
| `--project` | Ordner | siehe unten | Projektordner. Auch als erstes freies Argument möglich. |
| `--mode`, `--render-mode` | `2D` oder `3D` | `2D` | Darstellungsart. Steht im Projekt `renderMode` auf `3D`, startet das Spiel immer in 3D. |
| `--2d`, `--3d` | keines | aus | Kurzform für `--mode`. |
| `--width` | Zahl über 0 | `1920` | Logische Breite der Bühne. |
| `--height` | Zahl über 0 | `1080` | Logische Höhe der Bühne. |
| `--fps`, `--target-fps` | Zahl über 0 | `120` | Ziel-Bildrate. |
| `--vsync`, `--no-vsync` | keines | an | Bildsynchronisation. `--vsync=false` geht auch. |
| `--start-label` | Labelname | aus dem Projekt | Label, bei dem das Spiel beginnt. |
| `--vpak-key` | Schlüssel | keiner | Öffnet ein verschlüsseltes `.vpak`-Archiv. |
| `--headless` | keines | aus | Ohne sichtbares Fenster. |
| `--smoke-test` | keines | aus | Beendet sich nach wenigen Bildern von selbst. |
| `--create-template` | Ordner | keiner | Legt ein `STARTER`-Projekt an und startet es. |
| `--benchmark-suite` | keines | aus | Führt nur die Messreihe aus, siehe unten. |

Flags mit Wert verstehen auch die Schreibweise `--project=meinspiel`. Ein unbekanntes Flag beendet den Start mit `Unknown CLI argument`, Exitcode `1`.

Ohne Projektangabe sucht `Main` die Datei `project.vjava.json` der Reihe nach in `.`, `project` und `demo/project`.

`--create-template` prüft nicht, ob der Ordner leer ist. Vorhandene Dateien mit gleichem Namen werden überschrieben. Nutze für neue Projekte besser [`CreateProjectCli`](#createprojectcli).

Schreibe den Schlüssel als `--vpak-key=<Schlüssel>`. In der Form mit Leerzeichen hält `Main` den Schlüssel für einen Projektordner und sucht dann nicht mehr selbst nach dem Projekt.

`--benchmark-suite` nimmt eigene Optionen:

| Option | Default | Wirkung |
| :--- | :--- | :--- |
| `--frames` | `1200` | gemessene Bilder |
| `--warmup` | `120` | Bilder zum Warmlaufen |
| `--output` | `build/reports/benchmark.json` | Berichtsdatei |

Exitcodes der Messreihe: `0` fertig, `1` falscher Aufruf, `3` ungültiger Bericht.

Unter macOS startet sich `Main` bei Bedarf selbst neu, damit das Fenster im ersten Thread läuft. Das entfällt bei `--headless`, `--benchmark-suite` und `kagayaki.noRelaunch=true`.

```bash
java -cp kagayaki-all.jar de.swfdtf.Main --studio --project meinspiel
java -cp kagayaki-all.jar de.swfdtf.Main meinspiel --start-label=kapitel2 --fps 60
```

### `StandaloneMain`

Klasse: `de.swfdtf.StandaloneMain`. Startklasse exportierter Spiele. Sie nimmt dieselben Flags wie `Main` und sucht das Projekt genauso. `--create-template` und `--benchmark-suite` kennt sie nicht und bricht damit ab. Ein `--studio` wird ignoriert, es startet immer das Spielfenster.

Vor dem Start macht sie ein abgebrochenes Update des Spielarchivs rückgängig. In einer Gamescope-Sitzung (Steam Deck) schaltet sie VSync ein. Bei Fernspiel vergrößert sie die Schrift.

```bash
java -jar kagayaki-standalone.jar --standalone meinspiel
```

## Projekte anlegen, prüfen und exportieren

### `CreateProjectCli`

Klasse: `de.swfdtf.tools.CreateProjectCli`. Legt ein Projekt aus einer [Vorlage](templates.md) an.

| Flag | Default | Wirkung |
| :--- | :--- | :--- |
| `--dir` | `project` | Zielordner. Er muss fehlen oder leer sein. |
| `--template` | `STARTER` | Vorlagenname. Groß- und Kleinschreibung ist egal, `-` gilt wie `_`. |
| `--with-main` | aus | Schreibt zusätzlich die Startklasse `game/Main.java`. |
| `--java-dir` | `src/main/java` | Quellordner für die Startklasse. |

Exitcodes: `0` angelegt, `1` Schreibfehler, `2` ungültige Angabe, Zielordner nicht leer oder Startklasse schon vorhanden.

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.CreateProjectCli --dir meinspiel --template top-down-rpg
```

### `StudioCliRunner`

Klasse: `de.swfdtf.tools.StudioCliRunner`. Studio-Funktionen ohne Fenster. Aufruf: `StudioCliRunner <Befehl> <Projekt> [Ausgabe]`.

| Befehl | Wirkung | Exitcodes |
| :--- | :--- | :--- |
| `lint <Projekt>` | Prüft die Skripte. Mit `--json` entsteht ein Bericht nach `cli-report.schema.json`. Einzelne Befunde erscheinen im Textmodus nur, wenn mindestens ein Fehler dabei ist. | `0` ohne Fehler, `1` mit Fehlern, `2` falscher Aufruf |
| `build <Projekt> [Ordner]` | Prüft per Linter und baut das Standalone-Paket (Standard: `<Projekt>/build/standalone`). Unterstützt `--json`. | `0` gebaut, `1` Fehler, `2` falscher Aufruf |
| `pack <Projekt> [Archiv.vpak]` | Packt das Projekt als `.vpak`-Archiv (Standard: `<Projekt>/build/game.vpak`). Unterstützt `--json`. | `0` gepackt, `1` Fehler, `2` falscher Aufruf |
| `test <Projekt>` | Prüft per Linter und spielt das Projekt automatisch ohne Fenster durch. Unterstützt `--json`. | `0` bestanden, `1` Fehler, `2` falscher Aufruf |
| `bench <Projekt>` | Führt die headless Showcase-Benchmark-Suite (120 Frames, 20 Warmup) aus. Unterstützt `--json`. | `0` fertig, `1` Fehler, `2` falscher Aufruf, `3` ungültiger Bericht |
| `l10n-audit <Projekt>` | Prüft alle Zielsprachen gegen die Basis-Locale auf fehlende Keys, verwaiste Einträge und Platzhalter-/ICU-Typfehler. Unterstützt `--json`. | `0` sauber, `1` Befunde, `2` falscher Aufruf |
| `preflight <Projekt>` | Prüfliste vor dem Export. | `0` bereit, `1` nicht bereit |
| `release-check <Projekt>` | Prüft die Bereitschaft für ein Release. | `0` bereit, `1` nicht bereit |
| `story-lint <Projekt>` | Sucht unerreichbare Story-Teile und unerfüllbare Bedingungen ab Label `start`. | `0` ohne Befund, `1` mit Befund |
| `perf-budget <Projekt>` | Spielt automatisch durch und vergleicht mit `perf-budget.json`. | `0` im Budget, `1` überschritten, `2` Datei fehlt oder ist ungültig |
| `flow-graph <Projekt> <Datei>` | Schreibt den Story-Graphen. Endung `.dot` ergibt Graphviz, sonst Mermaid. | `0`, `2` ohne Datei |
| `html-report <Projekt> <Datei>` | Schreibt eine HTML-Übersicht. | `0`, `2` ohne Datei |
| `standalone-build <Projekt> <Ordner>` | Exportiert als `game.vpak`, ohne Laufzeit-JAR. | `0`, `1` bei Fehler, `2` ohne Ordner |
| `mod-sdk <Projekt> <Ordner>` | Schreibt ein Paket für Mod-Autoren. Das Spiel lädt diese Mods nicht. | `0`, `2` ohne Ordner |
| `port <Projekt> --target android [--run] [--adb <Pfad>]` | Prüft die Portierung. Mit `--run` installiert und startet es eine fertige APK. | `0`, `1` Fehler, `2` falscher Aufruf |
| `import --all [--fail-on-warning] [--project <Ordner>]` | Importiert testweise alle PNG- und glTF-Dateien bis 64 MiB, ohne etwas zu speichern. | `0`, `1` Fehler (mit `--fail-on-warning` auch Warnungen), `2` falscher Aufruf |
| `--list` | Listet alle Diagnosecodes. | `0` |
| `--explain <Code>` | Erklärt einen Diagnosecode. | `0`, `1` unbekannter Code, `2` ohne Code |

Ein unbekannter Befehl endet mit `2`, eine Ausnahme mit `1`. Der Hilfetext des Programms nennt `mod-sdk`, `port`, `import`, `--list` und `--explain` nicht. Die Codes erklärt [Diagnosen und Lints](diagnostics-and-lints.md).

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner lint meinspiel
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner flow-graph meinspiel build/story.dot
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner --explain MISSING_JUMP_TARGET
```

### `StandaloneBuilder`

Klasse: `de.swfdtf.tools.StandaloneBuilder`. Der Export hinter `exportGame`.

| Flag | Default | Wirkung |
| :--- | :--- | :--- |
| `--project <Ordner>` | Pflicht | Spielprojekt |
| `--out <Ordner>` | Pflicht | Zielordner |
| `--export <Format>` | `vpak` | `vpak` oder `jar` |
| `--runtime <JAR>` | keines | Laufzeit-JAR, das beigelegt wird |
| `--obfuscate` | aus | Benennt Klassen um und entfernt Debug-Daten. Nur mit `--export jar`. |
| `--encrypt-strings` | aus | Verschleiert Texte. Nur mit `--export jar`. |

Exitcodes: `0` fertig, `1` bei jedem Fehler. Lint-Fehler brechen den Export ab. Was im Zielordner liegt, steht unter [Exportordner](config-and-file-formats.md#exportordner).

### `FormatterCli`

Klasse: `de.swfdtf.tools.FormatterCli`, auch `vjfmt` genannt. Formatiert `.vjava`-Dateien. Ordner durchsucht sie mit Unterordnern.

| Flag | Wirkung |
| :--- | :--- |
| `--check` | Meldet unformatierte Dateien, ändert nichts. |
| `--diff` | Zeigt die Änderungen, ändert nichts. |
| `--stdin` | Liest von der Standardeingabe und schreibt auf die Standardausgabe. |
| `--root <Ordner>` | Wurzel für die Suche nach `.vjavafmt.toml`. |

Exitcodes: `0` in Ordnung, `1` unformatierte Dateien bei `--check` oder `--diff`, `2` falscher Aufruf oder Verarbeitungsfehler.

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.FormatterCli --check meinspiel
```

### `UiAccessibilityAuditRunner`

Klasse: `de.swfdtf.ui.UiAccessibilityAuditRunner`. Prüft Kontrast und Größe der Bedienelemente.

| Flag | Default | Wirkung |
| :--- | :--- | :--- |
| `--project <Ordner>` | Pflicht | Spielprojekt |
| `--out <Datei>` | Standardausgabe | JSON-Bericht |
| `--screens <a,b>` | alle | nur diese Screens |
| `--no-builtin` | aus | eingebaute Screens auslassen |
| `--dp-scale <Zahl>` | `1.0` | Skalierung für die Mindestgröße von 44 dp |
| `--width <Zahl>`, `--height <Zahl>` | `1920`, `1080` | Prüfauflösung |

Exitcodes: `0` ohne kritischen Befund, `1` mit kritischem Befund, `2` Fehler.

### Weitere Projektwerkzeuge

| Klasse | Aufruf | Zweck | Exitcodes |
| :--- | :--- | :--- | :--- |
| `de.swfdtf.tools.NarrativeLintCli` | `<Projekt>` | Story-Prüfung hinter `checkNarrative` | `0`, `1` Fehler gefunden, `2` falscher Aufruf |
| `de.swfdtf.tools.LintAutofixer` | `<Projekt> [--fix]` | Linter mit Diagnosen; `--fix` wendet die sicheren Korrekturen an (`StudioCliRunner vjlint` bzw. `lint --fix`) | `0` sauber, `1` Fehler, `2` falscher Aufruf |
| `de.swfdtf.tools.LocalizationAudit` | `<Projekt> [--json]` | Lokalisierungs-Audit hinter `auditLocalization` | `0` sauber, `1` Befunde, `2` falscher Aufruf |
| `de.swfdtf.tools.JfrAllocationProfilerGate` | `[--frames N] [--warmup N] [--max-bytes-per-frame B]` | JFR-Allokations-Gate hinter `jfrAllocGate` | `0` im Budget, `1` überschritten, `2` Fehler |
| `de.swfdtf.tools.DrawCallBatchBenchmark` | `[--max-draw-calls N]` | Batching-Benchmark hinter `drawCallBenchmark` | `0` im Limit, `1` überschritten, `2` falscher Aufruf |
| `de.swfdtf.tools.FontAtlasBenchmark` | `[--min-hit-rate P] [--iterations N]` | Multi-Script-Glyphen-Cache-Benchmark hinter `fontAtlasBenchmark` | `0` bestanden, `1` verfehlt, `2` falscher Aufruf |
| `de.swfdtf.core.GcPauseBudgetRunner` | `[--seconds N] [--max-pause-ms X] [--no-jfr]` | GC-Pausen- und Safepoint-Test hinter `gcPauseBudgetTest` | `0` im Budget, `1` überschritten, `2` falscher Aufruf |
| `de.swfdtf.tools.ColdBootTimerGate` | `[--project <Ordner>] [--budget-ms N]` bzw. `--probe <Ordner>` | Cold-Boot- und Time-to-First-Frame-Gate hinter `coldBootGate` | `0` im Budget, `1` überschritten/Fehler, `2` falscher Aufruf |
| `de.swfdtf.tools.UiLayoutAuditGate` | `[<Projekt>]` | Layout-Overlap- und Truncation-Prüfung hinter `uiLayoutAudit` | `0` ohne Überlappung, `1` Überlappung, `2` Fehler |
| `de.swfdtf.core.ProjectResourceAudit` | `[Projekt]` | findet unbenutzte Assets | `0` sauber, `1` Funde, `2` Fehler |
| `de.swfdtf.tools.VJavaToJava` | `<Projekt> <Ausgabe>` | schreibt Java-Quelltext | `0`, `1` Fehler |
| `de.swfdtf.tools.IdeSetup` | `<Projekt>` | legt Build-Dateien für die IDE an | `0`, `1` Fehler, `2` falscher Aufruf |
| `de.swfdtf.tools.LicenseHeaderLint` | `[--fix] [--header <Datei>] <Projekt>` | prüft Lizenzköpfe; `--fix` ergänzt sie | `0`, `1` Köpfe fehlen, `2` Fehler |
| `de.swfdtf.tools.DocTestRunner` | `<Datei oder Ordner>` | führt `vjava`-Beispiele in `///`-Kommentaren aus | `0`, `1` Fehlschlag, `2` falscher Aufruf |
| `de.swfdtf.tools.VdocTestCli` | `[Ordner]` | prüft dieselben Beispiele und meldet Datei und Zeile; Default `.` | `0`, `1` Fehlschlag |
| `de.swfdtf.tools.StoryGraphStructuralDiff` | `<vorher.kstg> <nachher.kstg>` | vergleicht zwei Story-Graphen | `0` verträglich, `1` bricht Spielstände, `2` falscher Aufruf |
| `de.swfdtf.tools.TemplateProjectMigrator` | `<Projekt>` | hebt Vorlagenprojekte auf Manifest v2 | `0`, `1` Fehler, `2` falscher Aufruf |
| `de.swfdtf.tools.TemplateValidationGate` | `[--official] [--work <Ordner>] <Vorlagen>` | prüft Vorlagen; `--official` nimmt alle eingebauten dazu | `0`, `1` falscher Aufruf, `2` Vorlage fehlerhaft |
| `de.swfdtf.core.NetScriptBindings` | `<skript.vjava> [name=wert] [--timeout=<Sekunden>]` | führt ein Netzwerkskript aus | `0`, auch wenn das Skript mit `FAILED` endet; `1` falscher Aufruf |

### Pakete und Sicherheit

| Klasse | Aufruf | Zweck | Exitcodes |
| :--- | :--- | :--- | :--- |
| `de.swfdtf.parser.VJavaPackageResolver` | `<manifest.json>` | wählt Paketversionen und schreibt `vjava.lock` | `0`, `1` keine Lösung, `2` falscher Aufruf |
| `de.swfdtf.tools.DependencyAuditor` | `<Projekt> <advisories.json> [Registry]` | prüft Pakete aus `vjava.lock` auf Lücken und Lizenzen | `0`, `1` Lücke gefunden, `2` falscher Aufruf |
| `de.swfdtf.tools.DependencyCveAudit` | `<mirror.json> <suppressions.json> <JARs>` | prüft JARs auf bekannte Lücken; `-` statt der zweiten Datei heißt: keine Ausnahmen | `0`, `1` Lücke gefunden, `2` falscher Aufruf |
| `de.swfdtf.tools.CycloneDxSbomGenerator` | `<bom.json> <Name> <Version> [--key <PKCS8> --pub <X509>] <JARs>` | schreibt die Stückliste | `0`, `1` falscher Aufruf, `2` Lizenzproblem |
| `de.swfdtf.tools.SecretScanner` | `[--stdin] [Dateien]` | sucht Schlüssel und Zugangsdaten | `0` sauber, `1` Fund |
| `de.swfdtf.tools.VJavaPreCommitHooks` | `<Repository>` | prüft vorgemerkte `.vjava`-Dateien; unformatierte korrigiert es im Arbeitsordner und blockiert | `0`, `1` Commit blockiert, `2` Fehler |

### Übersetzung und Sprachaufnahmen

Alle Klassen liegen im Paket `de.swfdtf.tools`.

| Klasse | Argumente | Wirkung |
| :--- | :--- | :--- |
| `HiddenCharSanitizer` | `<ordner> [--fix]` | Findet unsichtbare Zeichen, mit `--fix` werden sie entfernt. Exitcode 1 bei offenen Befunden. |
| `IcuMigrationCli` | `<projekt> [--write]` | Stellt Mehrzahl-Texte auf ICU-Syntax um. Ohne `--write` nur Bericht. |
| `LocCiNotifier` | `<projekt> <alte-revision> <sprache>...` | Meldet geänderte Texte je Sprache an den Webhook aus der Umgebung. |
| `LocDeltaPackager` | `<projekt> <tag> <sprache> <ausgabe.json>` | Packt die seit dem Tag geänderten Zeilen für Übersetzer. |
| `PseudoLocScreenCheck` | `<projekt> [basisliste]` | Prüft Screens mit Pseudotext auf Überläufe. |
| `ReadabilityReport` | `<projekt> de\|en [sprache]` | Lesbarkeits-Index je Kapitel. |
| `RemoteLocSyncCli` | `push\|pull <projekt> <komponenten-url> <kürzel> [sprache] [--dry-run]` | Abgleich mit Weblate. |
| `RenameLocKey` | `<projekt> <alt> <neu>` | Benennt einen Übersetzungsschlüssel in allen Dateien um. |
| `SheetSyncBridge` | `import\|export <projekt> <blatt.csv> <spalte=sprache>...` | Abgleich mit einem als CSV exportierten Tabellenblatt. |
| `VJavaLocMergeDriver` | `<basis> <eigene> <fremde>` | Git-Merge-Treiber für Übersetzungsdateien; schreibt in die eigene Datei. |
| `VoiceImportCheck` | `<ordner>` | Prüft neue Sprachaufnahmen. Exitcode 1 bei Befunden. |

## Server für Editoren

| Klasse | Aufruf | Zweck |
| :--- | :--- | :--- |
| `de.swfdtf.lsp.VJavaLanguageServer` | `[--stdio]`, `--socket <Port>` oder `--connect <Host>:<Port>`, dazu optional `--engine-api <Klasse>` | Sprachserver (LSP). Index in `~/.kagayaki/lsp-index`. Der Exitcode kommt aus dem Protokoll. |
| `de.swfdtf.lsp.VJavaDebugAdapter` | `[--stdio]` oder `--socket <Port>` | Debug-Adapter (DAP) |
| `de.swfdtf.lsp.VJavaMcpServer` | `[Projekt]` | lesender Zugriff auf Symbole und Story-Graph über das Protokoll MCP; Default `.` |
| `de.swfdtf.tools.FormatterPlayground` | `[Port]` | Webseite zum Ausprobieren des Formatters; Default `8765` |
| `de.swfdtf.tools.DocSandboxRunner` | `[--docs <Ordner>] [--port <Port>]` | Interaktives HTML-Handbuch mit lokalem vJava-Worker (`POST /run`, `POST /preview`, `GET /snippets`); Default `docs` und `8766` |
| `de.swfdtf.tools.AdditionalIdeClients` | `<Zielordner> <Klassenpfad>` | schreibt ein Eclipse-Plugin, das den Sprachserver startet; `2` bei falschem Aufruf |

`--socket` lauscht nur auf dem eigenen Rechner. `--socket` und `--connect` müssen an erster Stelle stehen.

## Grafik und Ton

### `ChannelPackerCli`

Klasse: `de.swfdtf.graphics.ChannelPackerCli`. Packt Graustufenbilder in die Kanäle eines Material-Bildes.

| Flag | Default | Wirkung |
| :--- | :--- | :--- |
| `--out <PNG>` | Pflicht | Zieldatei |
| `--roughness <PNG>`, `--metallic <PNG>`, `--ao <PNG>`, `--height <PNG>` | keines | Quellbild je Kanal |
| `--default-roughness <Zahl>`, `--default-metallic <Zahl>`, `--default-ao <Zahl>`, `--default-height <Zahl>` | `255` | Wert von 0 bis 255 für fehlende Bilder |

Exitcodes: `0` fertig, `1` Lese- oder Schreibfehler, `2` falscher Aufruf.

| Klasse | Aufruf | Zweck | Exitcodes |
| :--- | :--- | :--- | :--- |
| `de.swfdtf.graphics.ShaderValidatorCli` | `[--engine-core] [--external] [Dateien]` | prüft Shader (`.vert`, `.frag`, `.comp`, `.glsl`, `.vjava`); `--engine-core` prüft die Shader der Engine, `--external` nutzt installierte Prüfprogramme | `0`, `1` ungültig, `2` falscher Aufruf |
| `de.swfdtf.tools.AudioPreviewCli` | `<Eingabe> <Ausgabe.wav>` | wandelt OGG oder WAV in WAV um | `0`, `1` Fehler |

## Mobile und Web

Diese Klassen stecken hinter den Tasks von oben.

| Klasse | Aufruf | Zweck |
| :--- | :--- | :--- |
| `de.swfdtf.web.build.WebBuild` | `<Ausgabe> <Projekt> [web\|desktop\|wasm\|js]` | Web-Build. `desktop` ist die Desktop-Oberfläche (Standard von `webBuild`), `web` (ohne Angabe) die installierbare App mit HTML-Oberfläche, `wasm` lässt App-Manifest und Service Worker weg, `js` erzeugt JavaScript. |
| `de.swfdtf.tools.AndroidWrapperGenerator` | `<Projekt> <Web-Build> <Ausgabe>` | Android-Projekt mit WebView |
| `de.swfdtf.tools.AndroidNativeGenerator` | `<Projekt> <Ausgabe>` | Werte für die native Android-App |
| `de.swfdtf.tools.IosProjectGenerator` | `<Web-Build> <Projekt> <Ausgabe>` oder `--plist <Vorlage> <Projekt> <Info.plist>` | Xcode-Projekt oder nur die `Info.plist` |
| `de.swfdtf.tools.WasmSizeProfiler` | `<Modul.wasm> <Bericht.html>` | Größenbericht |
| `de.swfdtf.tools.TargetBuildPlanner` | `<Ziel> <Ausgabe>` | Plan hinter `buildTarget` |
| `de.swfdtf.tools.MacNotarizationPipeline` | `<App.app>` | Signieren und Notarisieren |
| `de.swfdtf.tools.NativeImageSmoke` | `<Projekt>` | kurzer Selbsttest für GraalVM Native Image |

Alle enden mit `0` bei Erfolg und `1` bei einer Ausnahme.

Im Quellordner `src/web` liegen weitere Klassen mit `main`. Der Browser startet sie, nicht du:

- Seiten mit Funktion: `DemoVnMain` (das Spiel), `PlaygroundMain` (Spielplatz), `CompanionClientMain` (Zweitgerät), `NetClientMain` (Netzwerkprobe), `WebStudioPage` (Studio-Prototyp).
- Testseiten: `GameDrawTestPage`, `WebPlatformTestPage`, `OpfsCachePage`, `AudioTestPage`, `WorkerPoolPage`, `CanvasTestPage`, `StorageTestPage`, `SimdMixerPage`, `ChapterStreamPage`, `StreamClientPage`, `SaveBridgePage`, `JsonTypesPage`.
- `GlPostFxReference <Ordner>` ist ein Hilfsprogramm der Browsertests am Desktop. Es schreibt `reference.bin`.

## Entwicklung der Engine

| Klasse | Aufruf | Zweck | Exitcodes |
| :--- | :--- | :--- | :--- |
| `de.swfdtf.state.SchemaEvolutionValidator` | `--snapshots <Ordner> [--classes <Ordner>] [--record <Klasse>] [--update]` | prüft Spielstand-Schemas; `--classes` und `--record` sind wiederholbar | `0`, `1` Verstoß, `2` falscher Aufruf |
| `de.swfdtf.state.SaveMigrationDryRunCli` | `migrate --dry-run <Ordner>` | Migrationsprobe über `.ksav`-Dateien, ändert nichts | `0`, `1` Fehlschlag, `2` falscher Aufruf |
| `de.swfdtf.state.SaveInspectorDecryptionCli` | `decrypt --key-file <Datei> [--format json] <Spielstand>` | entschlüsselt einen Spielstand zur Diagnose | `0`, sonst Fehler |
| `de.swfdtf.state.DotGraphTimelineExporter` | `<Eingabe.tsv> <Ausgabe.mmd\|.dot>` | Speicherbaum als Mermaid- oder Graphviz-Diagramm | `0`, `1` Dateifehler, `2` falscher Aufruf |
| `de.swfdtf.state.SchemaBackwardCompatGenerator` | `<alt> <neu> <vonVersion> <nachVersion> <Ordner>` | Gerüst für einen Migrationsschritt | `0`, `1` Fehler, `2` falscher Aufruf |
| `de.swfdtf.state.CloudSyncConflictSimulatorCli` | `[Runden] [Startwert]` | Konvergenztest der Sync-Strukturen; Default `10000` und `0` | `0`, `1` Abweichung |
| `de.swfdtf.state.SaveSlotStressFuzzCli` | `[Eingaben] [Startwert]` | beschädigte Speicherstände gegen den Parser; Default `10000` und `0` | `0`, `1` Fund |
| `de.swfdtf.state.BinaryJsonDualCodecBridge` | `<Datei.kstate>` oder `--install <Repository>` | zeigt einen Spielstand als Text; `--install` richtet den `git diff`-Treiber ein | `0`, `1` Fehler, `2` falscher Aufruf |
| `de.swfdtf.tools.TimelineMemoryProfiler` | `<Speicherordner>` | Speicherbedarf je Spielstand und Variable | `0`, `2` falscher Aufruf |
| `de.swfdtf.tools.DocSnippetVerifier` | `[Ordner]` | prüft Doku-Beispiele; Default `docs` | `0`, `1` Fehlschlag |
| `de.swfdtf.parser.VJavaGrammarCodegen` | `[Repository] [--check]` | erzeugt Grammatikdateien; `--check` vergleicht nur und braucht den Ordner davor | `0`, `1` Abweichung |
| `de.swfdtf.tools.GrammarRailroadDocs` | `[Repository]` | Syntaxdiagramme; Default `.` | `0`, `1` Fehler |
| `de.swfdtf.tools.ContextCardBuilder` | `<Projekt> <Paket> <Quelle> <Ziel>` | XLIFF mit Kontextbild je Label | `0`, `1` Fehler |
| `de.swfdtf.tools.TitleCardBatch` | `<Projekt> <Vorlage.svg> <Ziel> <Sprache>...` | Titelkarten je Sprache | `0`, `1` Fehler |
| `de.swfdtf.tools.FontPackBaker` | `<Projekt>` | backt `assets/fonts/prebaked.msdfpack` | `0`, `1` Fehler |
| `de.swfdtf.tools.ShikiVJavaTheme` | `[Repository]` | Farbschemas und Doku-Seiten; Default `.` | `0`, `1` Fehler |
| `de.swfdtf.tools.PerformanceBudgetGate` | `compare <Profil> <Baseline> [--strict]`, `update <Profil> <Baseline>` oder `variance <Profil>` | Leistungsvergleich; auf einem anderen Rechner überspringt `compare` ohne `--strict` | `0`, `1` falscher Aufruf, `2` Verschlechterung |
| `de.swfdtf.tools.PerformanceBenchmarkRunner` | `[Ziel.md]` | Messbericht. Default ist `docs/BENCHMARKS.md`, die Datei wird überschrieben. | `0`, `1` Fehler |
| `de.swfdtf.tools.CompilerShootout` | `[Ordner]` | Vergleich mit anderen Compilern | `0`, `1` Fehler |
| `de.swfdtf.tools.DslFuzzer` | `[Sekunden] [Startwert]` | Zufallstests; Default `600` und `3223` | `0`, `1` Fund |
| `de.swfdtf.tools.PlatformSmokeRunner` | ohne Argumente | Kurztest hinter `platformSmoke` | `0`, `1` Fehlschlag |
| `de.swfdtf.core.DeterministicReplayHarness` | `[Startwert] [Ticks]` | prüft, ob Wiederholungen bitgleich sind; Default `3242` und `600` | `0`, `1` Abweichung |
| `de.swfdtf.audio.AudioBenchmark` | ohne Argumente | misst DSP, Faltung, Resampler und Nahfeld-HRTF, Ausgabe als JSON | `0` |
| `de.swfdtf.platform.DeviceProfileLoader` | ohne Argumente | zeigt das erkannte Geräteprofil | `0` |
| `de.swfdtf.liveops.IngestServer` | `[Port] [Datei]` | nimmt Telemetrie auf `127.0.0.1` an; Default `8080` und `ingest-events.ndjson` | läuft bis zum Abbruch |
| `de.swfdtf.liveops.CrashWatchdog` | `<PID> <Absturzordner> <Arbeitsordner>` | überwacht den Spielprozess; die Engine startet ihn selbst | `0`, `2` falscher Aufruf |
| `de.swfdtf.tools.MutationGateMain` | `[--changed <Dateien>]` | Prüfung hinter `mutationGate`; liegt in `src/test` | `0`, sonst Budget verfehlt |
| `de.swfdtf.tools.PitestBudgetGate` | `--xml <mutations.xml>` | Prüfung hinter `pitestGate` | `0`, sonst Budget verfehlt |
| `de.swfdtf.tools.ShaderSpirvValidator` | `[--require-tools]` | Prüfung hinter `validateShaders` | `0`, sonst Fehler |
| `de.swfdtf.core.FrameTimePercentileTracker` | Bibliotheksklasse (Dienst in `EngineApplication`) | allokationsfreies HDR-Histogramm für P50/P95/P99/P99.9-Framezeiten (`#3253`) | — |

## Kommandozeile der Demo

Klasse: `de.swfdtf.demo.Main`. Es gilt das zuletzt genannte Modusflag. Ohne Angabe gilt `--auto`.

| Flag | Wirkung |
| :--- | :--- |
| `--auto` | spielt in der Konsole automatisch durch |
| `--interactive` | spielt in der Konsole mit deinen Eingaben |
| `--studio` | öffnet das Studio |
| `--standalone` | öffnet das Spielfenster |
| `--lint` | prüft die Skripte, Exitcode `1` bei Fehlern |
| `--lint-akt2` | prüft Akt 2, Exitcode `1` auch bei Warnungen |
| `--preflight` | Prüfliste vor dem Export, Exitcode `1` wenn nicht bereit |
| `--flow-graph` | gibt den Story-Graphen als Mermaid aus |
| `--generate-assets` | erzeugt Bilder und Töne der Demo |
| `--export <Ordner>` | exportiert die Demo |
| `--showcase <Ordner>` | schreibt fünf Berichtsdateien |
| `--project <Ordner>` | wählt den Projektordner |

`de.swfdtf.demo.qa.SnowWhiteShowcaseCli` schreibt dieselben Berichte direkt. Sie nimmt `--project <Ordner>` und `--output <Ordner>` (gleichbedeutend mit `--showcase`, Default `build/showcase`).

## Systemeigenschaften

Eine Systemeigenschaft setzt du beim Start der JVM mit `-Dname=wert`, vor dem Klassennamen.

### Für Spiel und Werkzeuge

| Eigenschaft | Default | Wirkung |
| :--- | :--- | :--- |
| `kagayaki.reducedMotion` | nicht gesetzt | `true` oder `1` zeigt den Startbildschirm ohne Bewegung. Hat Vorrang vor `KAGAYAKI_REDUCED_MOTION`. |
| `kagayaki.ffmpeg` | nicht gesetzt | Pfad zu `ffmpeg`. Hat Vorrang vor `KAGAYAKI_FFMPEG`. |
| `kagayaki.noRelaunch` | `false` | `true` verhindert den Neustart unter macOS. |
| `kagayaki.affinity` | an | `false` schaltet die Bindung von Threads an Prozessorkerne ab. |
| `kagayaki.debug` | `false` | `true` schaltet die Debug-Ansichten des Renderers und strenge Speicherprüfungen ein. |
| `kagayaki.relaunched` | intern | Die Engine setzt sie beim Neustart unter macOS selbst. |
| `kagayaki.crashRecovery` | `false` | `true` schaltet die Absturz-Erkennung auch im Headless-Lauf ein. Mit Fenster ist sie immer an, im Studio nie. |

### Für Build und Tests

| Eigenschaft | Gesetzt durch | Wirkung |
| :--- | :--- | :--- |
| `kagayaki.skipMutationGate` | `-PskipMutationGate` | überspringt den Mutationstest in `test` |
| `kagayaki.fuzzSeconds` | `-PfuzzTestSeconds` | Dauer der Zufallstests |
| `kagayaki.grammarFuzzCount` | `-PgrammarFuzzCount` | Zahl der Grammatikproben |
| `kagayaki.standaloneJar` | `gpuTest` | Pfad des Laufzeit-JAR |
| `kagayaki.nativeWorkDir` | `nativeIntegrationTest` | Arbeitsordner |
| `kagayaki.audio.device` | Web-Start | `true` öffnet auch bei `headless` das Tonausgabegerät (Desktop-Oberfläche im Browser) |
| `kagayaki.webDir` | `webTest` | Ordner des Web-Builds, Default `build/web` (`webTest` setzt `build/web-html`) |
| `kagayaki.web.keep` | Web-Build | Klassen, die TeaVM für Reflexion behält |
| `kagayaki.updateGoldens` | von Hand | `true` schreibt Referenzbilder und -töne neu |
| `kagayaki.updateSnapshots` | von Hand | `true` schreibt Textreferenzen neu |
| `kagayaki.repo.root` | von Hand | Stammordner für die Ende-zu-Ende-Tests |
| `kagayaki.e2e.allowPendingSkip` | von Hand | `true` überspringt noch fehlende Funktionen, statt zu scheitern |
| `kagayaki.root` | Plugin-Build | Stammordner für die Plugin-Tests |
| `kagayaki.runtime` | `-Pvjava.engineRuntime` | Klassenpfad für die Plugin-Tests |
| `vjava.engine.dir` | von Hand | Engine-Ordner für die Tonvorschau im IntelliJ-Plugin |
| `jqwik.database` | `test` | Ablage der jqwik-Testdaten |

`test` reicht `-D`-Angaben auf der Gradle-Kommandozeile nicht an die Test-JVM weiter. Nutze dafür die `-P`-Properties oder die Umgebungsvariablen.

## Umgebungsvariablen

### Eigene Variablen von KAGAYAKI

| Variable | Wirkung |
| :--- | :--- |
| `KAGAYAKI_REDUCED_MOTION` | `true` oder `1` zeigt den Startbildschirm ohne Bewegung. |
| `KAGAYAKI_FFMPEG` | Pfad zu `ffmpeg`. |
| `KAGAYAKI_STANDALONE_JAR` | Laufzeit-JAR für `run_game.sh` und `run_game.bat`. |
| `KAGAYAKI_SIGN_IDENTITY` | Signaturname für `notarizeMac`. |
| `KAGAYAKI_NOTARY_PROFILE` | Schlüsselbundprofil von `notarytool` für `notarizeMac`. |
| `KAGAYAKI_RENPY`, `KAGAYAKI_INKLECATE` | Pfade der Vergleichsprogramme für `compilerShootout`. |
| `KAGAYAKI_TEST_KEYRING` | Jeder Wert außer `false` ersetzt den Schlüsselbund des Systems durch einen Testspeicher. |
| `KAGAYAKI_DPAPI_FILE` | Intern: Übergabe an PowerShell beim Schlüsselbund unter Windows. |
| `KAGAYAKI_SCANNER` | Anderer Pfad zum `SecretScanner` für den Hook `scripts/hooks/pre-push`. |
| `KAGAYAKI_UPDATE_GOLDENS` | Schreibt Referenzdateien neu. `test` erwartet den Wert `1`, `gpuTest` den Wert `true`. |
| `KAGAYAKI_GC_SECONDS` | Dauer des Speichertests in `gpuTest`, Default `15`. |
| `KAGAYAKI_SOAK_SECONDS` | Dauer des Dauertests in `gpuTest`, Default `30`. |
| `KAGAYAKI_CLIPBOARD_TEST` | `true` schaltet den Test der Zwischenablage in `gpuTest` ein. |
| `KAGAYAKI_THE_QUESTION` | Pfad zum Ren'Py-Beispiel für einen Importtest. |
| `KAGAYAKI_GLTF_SAMPLES` | Pfad zu den glTF-Beispielen für einen Importtest. |

### Build und Veröffentlichung

| Variable | Wirkung |
| :--- | :--- |
| `CI` | `true` überspringt GPU-, Browser- und native Tests. Jeder Wert außer `false` schaltet außerdem den Test-Schlüsselbund ein. |
| `GITHUB_ACTIONS` | Schaltet den Test-Schlüsselbund ein. |
| `ANDROID_HOME` | Ordner des Android-SDK. |
| `GRAALVM_HOME` | GraalVM für `buildIosNative`, falls `-PgraalvmHome` fehlt. |
| `GITHUB_TOKEN`, `GITHUB_ACTOR` | Zugang zu GitHub Packages. |
| `CENTRAL_USERNAME`, `CENTRAL_PASSWORD` | Zugang zu Maven Central. |
| `SIGNING_KEY`, `SIGNING_PASSWORD` | PGP-Schlüssel für feste Versionen. |
| `SOURCE_DATE_EPOCH` | Zeitstempel der Stückliste aus `sbom`. Ohne Angabe gilt der 1. Januar 1970. |
| `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD` | Setzen `nativeIntegrationTest` und `webTest` selbst auf `1`. |

### Variablen des Systems

Diese Werte setzt das Betriebssystem oder ein Startprogramm. Die Engine liest sie nur.

| Variable | Wofür |
| :--- | :--- |
| `PATH` | Suche nach Hilfsprogrammen |
| `LANGUAGE`, `LC_ALL`, `LC_MESSAGES`, `LANG` | Sprache des Systems |
| `NO_COLOR`, `TERM` | farbige Ausgabe im Terminal |
| `XDG_STATE_HOME`, `XDG_DATA_HOME`, `XDG_CONFIG_HOME`, `XDG_CACHE_HOME` | Ablageorte unter Linux |
| `APPDATA`, `LOCALAPPDATA` | Ablageorte unter Windows |
| `WAYLAND_DISPLAY`, `DISPLAY`, `XDG_SESSION_TYPE`, `XDG_RUNTIME_DIR` | Wahl zwischen Wayland und X11 |
| `XDG_CURRENT_DESKTOP`, `GAMESCOPE_WAYLAND_DISPLAY`, `SWAYSOCK`, `I3SOCK` | Erkennung von Desktop, Gamescope, Sway und i3 |
| `DXVK_HDR`, `ENABLE_HDR_WSI` | HDR-Ausgabe unter Gamescope |
| `DBUS_SESSION_BUS_ADDRESS` | Dateidialoge und Schlüsselbund unter Linux |
| `FLATPAK_ID`, `SNAP`, `SNAP_NAME` | Erkennung einer abgeschotteten Umgebung |
| `SteamDeck`, `SteamOS`, `SteamGameId` | Erkennung von Steam und Steam Deck |
| `SteamStreaming`, `SUNSHINE_CLIENT_WIDTH`, `SESSIONNAME` | Erkennung von Fernspiel |
| `WINEPREFIX`, `WINEDLLPATH`, `STEAM_COMPAT_DATA_PATH` | Erkennung von Wine und Proton |
| `JAVA_STARTED_ON_FIRST_THREAD_<PID>` | Start im ersten Thread unter macOS |
