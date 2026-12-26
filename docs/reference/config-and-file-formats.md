# Konfiguration und Dateiformate

Diese Seite beschreibt jede Datei, die KAGAYAKI liest oder schreibt: Ort, Schlüssel, Typ, Default und Wirkung. Bei Dateien, die nur ein einzelnes Werkzeug oder nur eine Java-API nutzt, steht das dabei. Welche Befehle damit arbeiten, zeigt [Kommandozeile und Build-Tasks](cli-and-build-tasks.md).

## Projektordner

Ein vJava-Projekt ist ein Ordner mit Skripten und Assets. Pflicht ist nur mindestens eine `.vjava`-Datei mit dem Startlabel.

```text
meinspiel/
├── project.vjava.json      Titel, Startlabel, Darstellung
├── main.vjava              Hauptskript, enthält auch den Block startup:
├── ui/screens.vjava        weitere Skripte, Ordner frei wählbar
├── tl/english/             Übersetzungen
├── assets/                 Bilder, Ton, Modelle
├── Kampf.java              eigene Java-Klassen
├── lib/                    fremde JARs
├── plugins/                Engine-Plugins als JAR
├── test/                   JUnit-Tests für testGame
├── kagayaki.toml           Werte für Android und iOS
├── .vjavalint.json         Lint-Regeln
├── .vjavafmt.toml          Formatierung
├── lqa.json                Qualitätsgrenze der Übersetzung
├── perf-budget.json        Leistungsgrenzen
├── saves/                  Spielstände und Einstellungen
├── build/                  Zwischenergebnisse
└── dist/                   Exporte
```

Regeln beim Einlesen:

- Die Engine findet `.vjava`-Dateien in jeder Tiefe und liest sie alphabetisch nach Pfad.
- Nicht durchsucht werden `.git`, `.gradle`, `build`, `saves`, `out` und `dist`.
- Definieren zwei Dateien dasselbe, gewinnt die spätere.
- Den Startbildschirm konfigurierst du im Block `startup:` in `main.vjava`, siehe [Deklarationen](statements/deklarationen.md).
- Die Engine lädt beim Start jedes JAR aus `plugins/`. Plugins laufen mit vollen Rechten.

Welche Asset-Formate gelten, steht unter [Assets und Konventionen](assets-and-conventions.md). Vorlagen legen eine `.gitignore` mit `saves/`, `dist/`, `build/` und `.kagayaki-cache/` an.

## `project.vjava.json`

Die Projektbeschreibung im Stammordner. Format ist JSON. Fehlt die Datei, gelten alle Defaults. Unbekannte Felder ignoriert die Engine.

| Feld | Typ | Default | Wirkung |
| :--- | :--- | :--- | :--- |
| `title` | Text | `Untitled KAGAYAKI Project` | Name des Spiels. |
| `version` | Text | `1.0.0` | Version des Spiels, auch für Android, iOS und den Export. |
| `author` | Text | leer | Erscheint im Info-Fenster und in der Exportbeschreibung. |
| `renderMode` | `2D` oder `3D` | `2D` | Darstellungsart beim Start. Jeder andere Wert zählt als `2D`. |
| `logicalWidth` | Zahl | `1920` | Breite. Werte bis 0 ergeben den Default. |
| `logicalHeight` | Zahl | `1080` | Höhe. Werte bis 0 ergeben den Default. |
| `entryLabel` | Text | `start` | Label, mit dem ein neues Spiel beginnt. |
| `defaultLanguage` | Text | `deutsch` | Sprache, in der die Skripte geschrieben sind. |
| `dialogueMode` | `ADV`, `NVL` oder `BUBBLE` | `ADV` | Dialogdarstellung, bis der Spieler selbst wählt. |
| `windowTitle` | Text | wie `title` | Titel des Spielfensters. |
| `iconPath` | Pfad | leer | Symbol für Web, Android und Prüfungen. Das Desktop-Fenster nutzt es nicht. |
| `vpakEncryptionKey` | Text | leer | Verschlüsselt `game.vpak` beim Export. |
| `accentColorHex` | Farbe `#rrggbb` | leer | Akzentfarbe der eingebauten Oberfläche. |
| `useCustomMainMenuScreen` | Wahrheitswert | `false` | Zeigt deinen eigenen Hauptmenü-Screen. |
| `customMainMenuScreenName` | Text | `template_main_menu` | Name dieses Screens. |
| `java.fullAccess` | Wahrheitswert | `false` | Volle Java-Rechte für eigene Klassen und Freigabe der JARs aus `lib/`. |

`logicalWidth` und `logicalHeight` ändern die Bühne beim Start nicht. Der Web-Export leitet daraus nur Hoch- oder Querformat ab. Die Bühnengröße setzt du mit `--width` und `--height`.

Ein verschlüsseltes Archiv öffnet das Spiel nur mit `--vpak-key=<Schlüssel>`. Die erzeugten Startskripte übergeben den Schlüssel nicht. Hänge ihn beim Aufruf selbst an. Beim Export als JAR hat das Feld keine Wirkung.

```json
{
  "title": "Mein Spiel",
  "version": "1.0.0",
  "author": "Mira",
  "renderMode": "2D",
  "entryLabel": "start",
  "defaultLanguage": "deutsch",
  "dialogueMode": "ADV",
  "windowTitle": "Mein Spiel",
  "iconPath": "assets/icon.png",
  "accentColorHex": "#58a6ff",
  "java": { "fullAccess": false }
}
```

## `kagayaki.toml`

Werte für Android, iOS und den Studio-Explorer für Zwischencode. TOML ist ein Textformat mit Tabellen in eckigen Klammern. Die Engine liest nur eine Teilmenge: Texte stehen in doppelten Anführungszeichen, eine Tabelle steht allein in ihrer Zeile.

### `[android]` und `[platform.android]`

Beide Tabellen gelten für `buildAndroid` und `buildAndroidNative`. Steht ein Schlüssel in beiden, gewinnt `[platform.android]`.

| Schlüssel | Default | Wirkung |
| :--- | :--- | :--- |
| `application_id` | `io.github.swfdtf.<ordner>` | Eindeutige App-ID. Der Ordnername wird auf `a` bis `z` und Ziffern gekürzt. |
| `name` | `title` des Projekts | Name der App. |
| `version` | `version` des Projekts | Versionsname. Die interne Nummer ist Hauptversion × 10000 + Nebenversion × 100 + Patch. |
| `orientation` | `landscape` | `landscape` oder `portrait`. Die native App bleibt immer im Querformat. |
| `apk` | `dist/android/app-debug.apk` | APK für die Installation über ADB. |
| `activity` | `.MainActivity` | Startklasse für die Installation über ADB. |

`apk` und `activity` liest nur die Installation über ADB (`port --run` und das Studio). Sie liest ausschließlich `[android]` und verlangt dort `application_id`.

Fest eingestellt sind Mindestversion 29 (Android 10) und Zielversion 36.

### `[ios]` und `[platform.ios]`

Beide Namen meinen dieselbe Tabelle. Schlüssel vor der ersten Tabelle gelten als Grundwerte.

| Schlüssel | Default | Wirkung |
| :--- | :--- | :--- |
| `application_id` | `io.github.swfdtf.<ordner>` | Bundle-ID der App. |
| `orientation` | `landscape` | `landscape` oder `portrait`. |
| `audio_session` | `playback` | `playback` spielt trotz Stummschalter. `ambient` beachtet ihn. |

Ein anderer Wert bei `orientation` oder `audio_session` bricht den Bau ab.

### `[ir]`

| Schlüssel | Default | Wirkung |
| :--- | :--- | :--- |
| `passes` | `["constfold", "simplifycfg", "dce"]` | Liste der Optimierungen, die der Zwischencode-Explorer im Studio zeigt. |

`constfold` rechnet feste Ausdrücke aus, `simplifycfg` vereinfacht Sprünge, `dce` entfernt toten Code. Auf das laufende Spiel wirkt `[ir]` nicht.

```toml
[android]
application_id = "com.example.meinspiel"
name = "Mein Spiel"
orientation = "landscape"

[platform.ios]
application_id = "com.example.meinspiel"
audio_session = "ambient"

[ir]
passes = ["constfold", "dce"]
```

## `.vjavalint.json`

Ändert den Schweregrad von Lint-Befunden für ein Projekt. Die Datei wirkt überall, wo der Linter läuft: Studio, `StudioCliRunner lint` und Export.

| Schlüssel | Typ | Wirkung |
| :--- | :--- | :--- |
| `rules` | Objekt | Je Diagnosecode ein Schweregrad. Du kannst die Codes auch direkt in die oberste Ebene schreiben. |

| Wert | Wirkung |
| :--- | :--- |
| `error` | Fehler, bricht den Export ab |
| `warning`, `warn` | Warnung |
| `info` | Hinweis |
| `off`, `none`, `ignore` | Befund entfällt |

Groß- und Kleinschreibung ist egal. Andere Werte ändern nichts. Eine Datei mit ungültigem JSON wird ohne Meldung übergangen.

```json
{
  "rules": {
    "UNREACHABLE_LABEL": "off",
    "UNDEFINED_SPEAKER": "error"
  }
}
```

Alle Codes stehen unter [Diagnosen und Lints](diagnostics-and-lints.md).

### `.vjavalint.toml` und `vjlint:allow`

Die Klasse `VJavaLintEngine` kennt eine zweite Konfiguration. Kein Befehl, kein Task und nicht das Studio benutzen sie. Sie wirkt nur, wenn du die Klasse selbst aus Java aufrufst.

- `.vjavalint.toml`, Tabelle `[rules]`: Regelname oder Code, dazu `"error"`, `"warning"`, `"info"` oder `"off"`.
- Kommentar `vjlint:allow(<Regel>)` in derselben Zeile oder als reine Kommentarzeile direkt darüber unterdrückt den Befund dieser Zeile.

Zum Unterdrücken im normalen Lint nutzt du `.vjavalint.json`.

## `.vjavafmt.toml`

Einstellungen des Formatters. Er sucht die Datei von der Wurzel bis zum Ordner der formatierten Datei. Die nächstgelegene gewinnt, fehlende Schlüssel erbt sie. Größe höchstens 16 KiB, keine Tabellen. Ein unbekannter Schlüssel ist ein Fehler.

| Schlüssel | Typ und Bereich | Default | Wirkung |
| :--- | :--- | :--- | :--- |
| `width` | 40 bis 240 | `100` | Zeilenlänge |
| `indent` | 1 bis 8 | `4` | Leerzeichen je Einrückung |
| `brace_style` | `"same_line"` oder `"next_line"` | `"same_line"` | Lage der öffnenden Klammer |
| `dialogue_wrap` | Wahrheitswert | `false` | bricht lange Dialogzeilen um |
| `max_blank_lines` | 0 bis 5 | `2` | erlaubte Leerzeilen in Folge |

```toml
width = 120
indent = 4
brace_style = "same_line"
dialogue_wrap = false
max_blank_lines = 1
```

## `.vjava-license-header`

Reiner Text mit dem Lizenzkopf deiner Skripte, ohne Kommentarzeichen. Nur `LicenseHeaderLint` liest die Datei.

## `lqa.json`

Qualitätsgrenze für Übersetzungen. Gibt es die Datei, prüft der Export im Profil `release` (Standard) die Übersetzungen und bricht unter der Grenze ab. Die Berichte `lqa-report.json` und `lqa-report.html` liegen im Exportordner. Alle Schlüssel sind optional.

| Schlüssel | Typ | Default | Wirkung |
| :--- | :--- | :--- | :--- |
| `threshold` | Zahl | `98.0` | Mindestpunktzahl von 100 |
| `maxLengthRatio` | Zahl | `1.3` | erlaubte Länge im Verhältnis zum Original |
| `glossary` | Pfad | keiner | Glossar im Format TBX, muss im Projekt liegen |
| `language` | Text | `en` | Sprache im Glossar |
| `weights` | Objekt | je `1` | Faktor je Kategorie `accuracy`, `fluency`, `terminology`, `design` |

Geprüft werden fehlende Übersetzungen, abweichende Tags, Länge, doppelte Wörter und das Glossar. Einträge mit `fuzzy` in `.po`-Dateien gelten als ungeprüft. Kleine Befunde kosten 1, erhebliche 5 und kritische 10 Strafpunkte. Die Summe wird auf die Wortzahl bezogen.

```json
{
  "threshold": 95.0,
  "maxLengthRatio": 1.4,
  "weights": { "design": 0.5 }
}
```

## `perf-budget.json`

Grenzen für `StudioCliRunner perf-budget`. Ein fehlender Schlüssel heißt: keine Grenze.

| Schlüssel | Typ | Wirkung |
| :--- | :--- | :--- |
| `maxFrameMillisP99` | Zahl | längste Schrittdauer in Millisekunden, 1 % der Schritte dürfen darüber liegen |
| `maxDrawCalls` | Zahl | geschätzte Zeichenaufrufe je Bild |
| `maxVramBytes` | Zahl | geschätzter Grafikspeicher aller PNG-Dateien |

Die Prüfung misst ohne Grafikkarte. Die Werte sind Näherungen.

```json
{ "maxFrameMillisP99": 8.0, "maxDrawCalls": 200, "maxVramBytes": 268435456 }
```

## `template.vjava.json`

Beschreibt ein Projekt als Vorlage. `validateAllTemplates` liest es. Zum Spielen ist es nicht nötig. Alle Felder außer `bot` sind Pflicht.

| Feld | Typ | Wirkung |
| :--- | :--- | :--- |
| `schema` | Text | immer `kagayaki.template/v2` |
| `id` | Text | Kennung aus `a` bis `z`, Ziffern und `_` |
| `name` | Text | Anzeigename |
| `engineMinVersion` | Version | kleinste nötige Engine-Version |
| `genre` | Text | freie Genre-Kennung |
| `modules` | Liste | benötigte Sprachmodule, mindestens eines |
| `inputMaps` | Objekt | Aktion und ihre Tasten, zum Beispiel `"menu": ["ESCAPE"]` |
| `assetBudgets.totalBytes` | Zahl über 0 | Grenze für alle Assets |
| `assetBudgets.textureBytes` | Zahl über 0 | Grenze für PNG und JPG |
| `assetBudgets.audioBytes` | Zahl über 0 | Grenze für WAV und OGG |
| `assetBudgets.maxFiles` | Zahl über 0 | höchste Zahl an Asset-Dateien |
| `bot.seed` | Zahl | Startwert des Testspielers, Default `3023` |
| `bot.ticks` | Zahl über 0 | Schritte des Testspielers, Default `3000` |

`inputMaps` beschreibt die Tasten nur. Die Engine belegt danach keine Tasten.

Fehler tragen die Codes `TMPL_SCHEMA_001` (Feld fehlt), `TMPL_SCHEMA_002` (falscher Typ), `TMPL_SCHEMA_003` (unbekanntes Modul), `TMPL_SCHEMA_004` (Engine zu alt), `TMPL_SCHEMA_005` (Tasten ungültig), `TMPL_SCHEMA_006` (Budget ungültig) und `TMPL_SCHEMA_007` (kein passendes JSON).

Das alte Format `kagayaki.template/v1` hebt `migrateTemplateProject` an. Dort heißen die Felder `engine`, `dsl`, `inputs` und `budget.maxBytes`. Zusätzlich erlaubt es `migrationRules`: eine Liste aus Objekten mit `id`, `files`, `pattern` und `replacement`, die Skripte per Suchmuster umschreiben.

## `saves/`

Spielstände, dauerhafte Werte und Einstellungen liegen in `<Projekt>/saves`. Das Format der Spielstände und von `persistent.dat` beschreibt [Spielstand-Schema](save-schema.md).

### `preferences.json`

Einstellungen des Spielers. Die Engine schreibt die Datei, normalerweise bearbeitest du sie nicht. Lautstärken und Deckkraft liegen zwischen 0 und 1.

| Schlüssel | Default | Bedeutung |
| :--- | :--- | :--- |
| `masterVolume`, `musicVolume`, `soundVolume` | `1.0`, `0.8`, `0.9` | Gesamt, Musik, Effekte |
| `voiceVolume`, `ambientVolume`, `uiVolume` | `1.0`, `0.7`, `0.9` | Stimmen, Umgebung, Oberfläche |
| `textSpeedCps` | `40.0` | Zeichen je Sekunde, 0 zeigt Text sofort |
| `autoForwardDelaySeconds` | `2.5` | Wartezeit im Auto-Modus |
| `autoReadVoiceWaitSeconds` | `0.75` | Pause nach einer Stimme, 0 bis 10 |
| `skipUnread` | `false` | auch ungelesenen Text überspringen |
| `skipAfterChoices` | `false` | nach einer Auswahl weiter überspringen |
| `fullscreen` | `false` | Vollbild |
| `renderMode` | `2D` | `2D` oder `3D` |
| `language` | `deutsch` | Sprache |
| `dialogueMode` | `ADV` | `ADV`, `NVL` oder `BUBBLE` |
| `selfVoicing` | `false` | Text vorlesen |
| `highContrastDyslexiaFont` | `false` | kontrastreiche, leicht lesbare Schrift |
| `colorVision` | `none` | `none`, `protanopia`, `deuteranopia` oder `tritanopia` |
| `uiTextScale` | `1.0` | Schriftgröße |
| `lineSpacing` | `1.25` | Zeilenabstand, 1,0 bis 2,2 |
| `letterSpacing` | `0.0` | Zeichenabstand in Pixeln, 0 bis 8 |
| `textCharFadeInEnabled` | `true` | Buchstaben blenden ein |
| `textboxOpacity` | `0.88` | Deckkraft der Dialogbox |
| `textBackdropMode` | `BOX` | Hintergrund hinter Text: `BOX`, `DARK_STRIP` oder `NONE` |
| `displayGamma` | `1.0` | Helligkeit, 0,5 bis 2,2 |
| `safezoneMarginPx` | `0` | Randabstand der Anzeige, 0 bis 64 |
| `safeLetterboxUltrawide` | `false` | Bild auf 21:9 erweitern |
| `gamepadDeadzone` | `0.15` | Leerbereich der Sticks, höchstens 0,95 |
| `cameraSensitivity` | `1.0` | Kameratempo, 0,2 bis 3,0 |
| `invertCameraY` | `false` | senkrechte Kameraachse umkehren |
| `hideCursorOnGamepad` | `true` | Mauszeiger beim Gamepad ausblenden |
| `accessibilityCursorStyle` | `DEFAULT` | Aussehen des Mauszeigers |
| `minClickIntervalMs` | `0` | Mindestabstand zwischen Klicks, 0 bis 80 |
| `disableBackspaceTrigger` | `false` | Rücktaste ohne Funktion |
| `scrollWheelRollbackEnabled` | `true` | Mausrad spult zurück |
| `rightClickBehavior` | `MENU` | rechte Maustaste: `MENU` oder `ROLLBACK` |
| `choiceNumberHotkeysEnabled` | `true` | Auswahl per Zifferntaste |
| `choiceStatHints` | `true` | Hinweise auf Werte in Auswahlen |
| `touchControlsEnabled` | `false` | Bedienelemente für Touch |
| `simplifyHoldInputs` | `false` | Halten durch Antippen ersetzen |
| `toggleSkipSprintMode` | `false` | Überspringen und Sprinten umschalten statt halten |
| `muteOnFocusLoss` | `false` | stumm, wenn das Fenster im Hintergrund ist |
| `stopVoiceOnAdvance` | `true` | Stimme beim Weiterklicken beenden |
| `monoAudio` | `false` | Ton in Mono |
| `accessibilityAudioCues` | `false` | Hinweistöne |
| `autosaveOnQuit` | `true` | beim Beenden speichern |
| `saveSlotSortMode` | `LAST_SAVED` | Reihenfolge der Spielstände: `LAST_SAVED` oder `SLOT_NUMBER` |
| `sharedReadLinesAcrossLanguages` | `true` | gelesene Zeilen gelten in allen Sprachen |
| `reduceMotion` | `false` | Bewegung insgesamt verringern |
| `motionStageShake`, `motionUiParallax`, `motionAutoScroll`, `motionSpringOvershoot` | `true` | einzelne Bewegungen: Wackeln, Tiefeneffekt, Rollen, Nachfedern |

### `bubble_layouts.json`

Lage der Sprechblasen, gespeichert vom Editor im Spiel (Umschalt+B im Modus `BUBBLE`). Die Datei ist ein Objekt. Jeder Schlüssel enthält `boxX`, `boxY`, `boxW`, `boxH` für die Blase und `tailX`, `tailY` für die Spitze.

## `~/.kagayaki/studio.json`

Zustand des Studios im Benutzerordner. Das Studio schreibt die Datei beim Beenden.

| Schlüssel | Default | Bedeutung |
| :--- | :--- | :--- |
| `lastProjectPath` | keiner | zuletzt geöffnetes Projekt |
| `recentProjectPaths` | leere Liste | letzte Projekte, höchstens 10 |
| `autoLintOnReload` | `true` | Skripte beim Neuladen prüfen |
| `selectedPanel` | `explorer` | aktiver Bereich |
| `layoutPreset` | `DOCKING` | `DOCKING`, `COMPACT` oder `DEBUG` |
| `panelVisibility` | `explorer`, `linter`, `variables` an; `flowGraph` aus | sichtbare Bereiche |
| `themeVariant` | `DARK_SLATE` | Farbschema |
| `uiScale` | `1.0` | Größe, 0,80 bis 1,50 |
| `onboardingTourCompleted` | `false` | Einführung gesehen |
| `userTemplatePaths` | leere Liste | Pfade eigener Vorlagen; die Oberfläche nutzt sie nicht |
| `windowWidth`, `windowHeight` | `1600`, `900` | Fenstergröße |
| `selectedTemplateType` | `FULL_DEMO` | gewählte Vorlage für neue Projekte |

`COMPACT` blendet `flowGraph` und `variables` aus, `DEBUG` zeigt alle vier Bereiche.

Weitere Orte im Benutzerordner: `~/.kagayaki/lsp-index` für den Sprachserver und `~/.kagayaki/themes` für gespeicherte Farbschemas der Klasse `ThemeTokenEditor`, die das Studio nicht öffnet.

### Logdateien

| System | Ordner |
| :--- | :--- |
| macOS | `~/Library/Logs/KAGAYAKI` |
| Windows | `%LOCALAPPDATA%\KAGAYAKI\Logs` |
| Linux | `$XDG_STATE_HOME/KAGAYAKI/logs`, sonst `~/.local/state/KAGAYAKI/logs` |

## Exportordner

`exportGame`, `StandaloneBuilder` und der Export im Studio schreiben diese Dateien:

| Datei | Inhalt |
| :--- | :--- |
| `game.vpak` | Spiel als Archiv, Standard |
| `game.jar` | Spiel als JAR, nur mit `-Pexport=jar`; ersetzt `game.vpak` |
| `run_game.sh`, `run_game.bat` | Startskripte; zusätzliche Argumente reichen sie weiter |
| `kagayaki-standalone.jar` | Laufzeit, wenn du eine angegeben hast |
| `STANDALONE_RUNTIME_README.txt` | Anleitung, wenn die Laufzeit fehlt |
| `standalone-packaging.json` | Beschreibung des Exports |
| `checksums.sha256` | SHA-256 je Datei im Ordner; Unterordner fehlen |
| `lib/` | fremde JARs des Projekts, nur mit `java.fullAccess` |
| `lqa-report.json`, `lqa-report.html` | nur, wenn `lqa.json` existiert |

Mit `-Pobfuscate` liegt neben dem Ordner zusätzlich `<Ordnername>-mapping.txt`. Sie ordnet die neuen Klassennamen den alten zu. Gib sie nicht weiter.

Findet die Engine beim Start mehrere Fassungen, gilt diese Reihenfolge: lose Dateien mit `project.vjava.json`, dann `game.vpak`, dann `game.jar`.

### `standalone-packaging.json`

Die Datei beschreibt den Export. Die Engine liest sie nicht. Fehlende Werte lässt der Export weg.

| Schlüssel | Bedeutung |
| :--- | :--- |
| `title`, `version`, `author`, `renderMode`, `entryLabel` | aus `project.vjava.json` |
| `exportProfile`, `profileJvmOptions` | Profil (`release`, sonst `windows`, `macos`, `linux`, `debug` über die Java-API) und seine JVM-Optionen |
| `assetBudgetWarnings` | Assets über 5 MiB mit `assetPath`, `sizeBytes`, `budgetBytes` |
| `checksumsFile` | Name der Prüfsummendatei |
| `mainClass`, `mainArgs` | Startklasse und ihre Argumente |
| `vpakFile` oder `gameJar` | Name des Spielarchivs |
| `vpakEncrypted` | ob das Archiv verschlüsselt ist |
| `packagedEntries` | Zahl der Einträge |
| `standaloneJar`, `standaloneJarBundled`, `runtimeReferenceFile` | Laufzeit-JAR, ob es beiliegt, sonst der Hinweistext |
| `gradleTask`, `gradleOutputPattern` | wie das Laufzeit-JAR entsteht |
| `launchers.unix`, `launchers.windows` | Startskripte |
| `jvmOptions.macOS`, `jvmOptions.default`, `jvmOptions.activeProfile` | JVM-Optionen |
| `jlink.addModules`, `jlink.stripDebug`, `jlink.compress`, `jlink.noHeaderFiles`, `jlink.noManPages` | Vorschlag für `jlink` |
| `jpackage.name`, `jpackage.appVersion`, `jpackage.input`, `jpackage.mainJar`, `jpackage.mainClass`, `jpackage.arguments`, `jpackage.macJavaOptions` | Vorschlag für `jpackage` |

## `.vpak`

Ein `.vpak` ist das Archivformat für Spiele. Es gibt vier Versionen. Der Export schreibt und das Spiel öffnet nur Version 1 und 2.

| Version | Zweck | Genutzt von |
| :--- | :--- | :--- |
| 1 | Archiv ohne Verschlüsselung | Export und Spiel |
| 2 | Archiv mit Verschlüsselung | Export und Spiel |
| 3 | Archiv mit Blöcken zum Nachladen | nur Java-API |
| 4 | Version 3 mit Prüfsummenbaum | nur Java-API |

Hinein kommen `project.vjava.json`, alle `.vjava`-Dateien, `assets/`, `tl/` und `bytecode/`. Draußen bleiben `.java`-Dateien, `kagayaki.toml`, `lib/`, `saves/`, `.git/`, `build/` und `dist/`. Gleicher Inhalt ergibt immer ein bytegleiches Archiv.

### Version 1

Alle Zahlen sind Big Endian, das höchste Byte steht also vorn.

| Abschnitt | Feld | Typ |
| :--- | :--- | :--- |
| Kopf (20 Byte) | Kennung `VPAK` | 4 Byte |
| | Version, hier `1` | u32 |
| | Zahl der Einträge | u32 |
| | Position des Verzeichnisses | u64 |
| Daten | Inhalt je Eintrag, mit Deflate gepackt | Bytes |
| Verzeichnis, je Eintrag | Länge des Pfads, 1 bis 4096 | u32 |
| | Pfad in UTF-8 | Bytes |
| | Position der Daten | u64 |
| | Größe entpackt | u64 |
| | Größe gepackt | u64 |
| | Prüfsumme CRC32 des Inhalts | u64 |

Jeder Eintrag wird gepackt, auch PNG und OGG. Beim Start prüft das Spiel alle Prüfsummen.

### Version 2

Wie Version 1, aber mit Versionsnummer `2` und 16 Byte Salt nach dem Kopf. Daten und Verzeichnis sind mit AES-256 im Modus CTR verschlüsselt.

- Der Schlüssel ist SHA-256 über deinen Text aus `vpakEncryptionKey`.
- Das Salt entsteht aus Schlüssel und Zahl der Einträge, damit gleiche Exporte gleich bleiben.
- Jeder Eintrag hat einen eigenen Startwert aus Salt und Pfad.
- Vor dem Verzeichnis steht verschlüsselt die Kennung `VPAKTOC2`. Daran erkennt das Spiel einen falschen Schlüssel.

Das Verfahren schützt vor Hineinschauen, nicht vor Veränderung. Die CRC32 ist keine Signatur.

### Version 3 und 4

Version 3 (`VpakV3Writer`, `VpakV3Archive`) teilt jeden Eintrag in Blöcke von 128 KiB, einstellbar von 4 KiB bis 16 MiB. So lässt sich mitten im Eintrag lesen.

| Feld im Verzeichnis | Typ |
| :--- | :--- |
| Länge des Pfads | u16 |
| Pfad in UTF-8 | Bytes |
| Verfahren: `1` Zstandard, `2` Deflate | u8 |
| Blockgröße | u32 |
| Größe entpackt | u64 |
| Position der Daten | u64 |
| Größe gespeichert | u64 |

Hinter den Blöcken eines Eintrags steht eine Sprungtabelle im Zstandard-Format. Sie nennt je Block beide Größen und eine Prüfsumme.

Version 4 legt einen Kopf um ein Archiv der Version 3: Kennung `VPAK`, `4`, Blockgröße 64 KiB (u32), Länge (u64), Wurzelprüfsumme (32 Byte), Zahl der Blätter (u32) und die Prüfsummen der Blätter.

### Nachladen: `game.vpak.stream.json`

`VpakStreamPackager` teilt ein Spiel in `bootstrap.vpak` und Kapitelarchive wie `episodic_1.vpak`. Das geht nur über die Java-API. Kein Befehl und nicht das laufende Spiel nutzen es.

| Feld | Bedeutung |
| :--- | :--- |
| `schema` | `kagayaki.vpak.stream/v1` |
| `groups[].id` | Name der Gruppe |
| `groups[].url` | Adresse des Archivs |
| `groups[].size` | Größe in Byte |
| `groups[].sha256` | Prüfsumme |
| `groups[].assetBytes` | Größe der Assets |
| `groups[].labels` | Labels in dieser Gruppe |

### Updates: `.vpatch`

Eine `.vpatch`-Datei macht aus einem alten Archiv ein neues. `VpakDeltaPatcher` erzeugt und wendet sie an, nur über die Java-API.

| Feld | Typ |
| :--- | :--- |
| Kennung `VPATCH01` | 8 Byte |
| Größe und SHA-256 der alten Datei | u64, 32 Byte |
| Größe und SHA-256 der neuen Datei | u64, 32 Byte |
| Zahl der Schritte | u32 |
| Schritte: `1` kopieren, `2` einfügen, `3` Differenz | je Schritt |

Während eines Updates liegen `.vpatch.journal` und Sicherungen mit der Endung `.vpatch-bak` im Spielordner. Bricht das Update ab, stellt `StandaloneMain` beim nächsten Start den alten Stand her.

## Übersetzter Java-Code

### `bytecode/kagayaki-java.bin`

Eintrag im Archiv mit fertig übersetzten Java-Klassen. Er entsteht nur, wenn ein Skript `@Java import` benutzt. Dann enthält er auch die Java-Blöcke der Skripte.

Hat dein Projekt nur Java-Blöcke der Form `@->{ }<<` und kein `@Java import`, fehlt der Eintrag. Das Spiel übersetzt die Blöcke dann beim Spieler und braucht dort ein JDK statt nur einer JRE. Mit `-Pexport=jar` umgehst du das.

### `game.jar`

Das ganze Spiel als JAR. Skripte und Java-Blöcke liegen als Klassen darin, das Inhaltsverzeichnis in `META-INF/kagayaki/game.idx`. Mit `-PencryptStrings` sind die Skripttexte verschleiert, Übersetzungen tragen die Endung `.kenc`. Das hält neugierige Blicke ab und ist keine starke Verschlüsselung.

### `build/.vjava-cache`

Zwischenspeicher für übersetzte Java-Blöcke, je Fassung eine Datei `<Prüfsumme>.vjc`. Du kannst den Ordner jederzeit löschen.

`META-INF/compiled-scripts.vjc` ist ein weiteres Format der Klasse `CompiledScriptBundle`. Kein Export schreibt es, und das Spiel liest es nicht.

## Mods

Das Laden von Mods ist als Java-API vorhanden (Paket `de.swfdtf.liveops`). Das laufende Spiel ruft sie nicht auf: Ein Ordner mit Mods hat ohne eigenen Java-Code keine Wirkung. Den Stand beschreibt [Verpacken und Modding](../how-to/packaging-and-modding.md).

### `mod.toml`

Beschreibung eines Mods, höchstens 64 KiB.

| Schlüssel | Pflicht | Bedeutung |
| :--- | :--- | :--- |
| `id` | ja | Kennung, beginnt mit einem Buchstaben, dann `a` bis `z`, Ziffern, `_`, `-`; höchstens 64 Zeichen |
| `version` | ja | Version der Form `1.2.3` |
| `name` | nein | Anzeigename, Default ist `id` |
| `capabilities` | nein | Rechte, mit Komma getrennt: `net`, `fs.read`, `fs.write` |
| `hooks` | nein | Namen der genutzten Einstiegspunkte, mit Komma getrennt |
| `[dependencies]` | nein | Mod-ID und Versionsbereich |
| `[conflicts]` | nein | Mod-ID und Versionsbereich |

Versionsbereiche kennen `*`, `=`, `>=`, `>`, `<=`, `<`, `^` und `~`. Mehrere Bedingungen trennst du mit Komma oder Leerzeichen, alle müssen stimmen. Andere Tabellen sind ein Fehler. Unbekannte Schlüssel ganz oben werden ohne Meldung übergangen.

```toml
id = "neue_kostueme"
version = "1.0.0"
name = "Neue Kostüme"
capabilities = "fs.read"

[dependencies]
basis = ">=1.2.0, <2.0.0"
```

Ein Paket darf gepackt 64 MiB, entpackt 256 MiB und 4096 Dateien groß sein.

### Weitere Mod-Dateien

| Datei | Schlüssel | Stand |
| :--- | :--- | :--- |
| `mods-state.properties` | je abgeschaltetem Mod eine Zeile `<id>=disabled` | schreibt `ModLibrary` |
| `mods.lock.json` | `format` (`1`), `mods[].id`, `mods[].version`, `mods[].sha256`, `mods[].loadOrder` | nur Klasse `ModLockFile`, sonst ungenutzt |
| `<name>.vpatch.json` | `target` (Zieldatei) und `patch` (Schritte nach RFC 6902) oder `merge` (Objekt nach RFC 7386) | nur Klasse `ModJsonPatchEngine` |
| `kagayaki-plugin.properties` | `id`, `version`, `module`, `entry`, `capabilities` | nur Klasse `PluginModuleLayerLoader`; normale Plugins in `plugins/` brauchen sie nicht |
| `plugin.json` | `id`, `displayName`, `version`, `minEngineApiVersion`, `permissions` | schreibt `GameVfsAndModServices` als Startvorlage; niemand liest sie |
| `mod.json` | `id`, `version`, `entryClass`, `apiVersion`, optional `gameVersion` | Beispiel aus `StudioCliRunner mod-sdk`; das Spiel lädt sie nicht |
| `sdk.json` | `game`, `gameVersion`, `apiVersion`, `apiPackage` | Beschreibung im Mod-SDK |

## Pakete

vJava kennt Pakete mit fertigen Skripten. Einen Installationsbefehl gibt es nicht, die Klasse `VJavaPackageClient` nutzt du aus Java.

### `vjava.package.json`

| Schlüssel | Bedeutung |
| :--- | :--- |
| `name` | Paketname, beginnt mit einem Buchstaben, dann `a` bis `z`, Ziffern, `_`, `-` |
| `version` | Version der Form `1.2.3` |
| `description` | kurze Beschreibung |
| `license` | Lizenzkürzel |
| `dependencies` | Objekt aus Paketname und Versionsbereich |

Installierte Pakete liegen in `vjava_packages/`.

### `vjava.lock`

Hält die gewählten Versionen fest. Zwei Werkzeuge schreiben unter demselben Namen verschiedene Formate. Mische sie nicht in einem Ordner.

| Schlüssel | `VJavaPackageClient` | `VJavaPackageResolver` |
| :--- | :--- | :--- |
| `lockVersion` | `1` | `1` |
| `requirements` | gewünschte Bereiche | fehlt |
| `packages.<name>.version` | ja | ja |
| `packages.<name>.dependencies` | ja | ja |
| `packages.<name>.sha256`, `packages.<name>.publicKey`, `packages.<name>.license` | ja | fehlt |

`DependencyAuditor` erwartet das Format von `VJavaPackageClient`.

### Eingaben der Paketwerkzeuge

| Datei | Aufbau |
| :--- | :--- |
| Manifest für `VJavaPackageResolver` | `dependencies` (Name und Bereich) und `packages` (Name, Version, deren Abhängigkeiten) |
| `advisories.json` für `DependencyAuditor` | Liste `advisories` mit `id`, `package`, `affected`, `fixed`, `summary` |

Erlaubte Lizenzen sind MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause, ISC, Zlib, CC0-1.0 und MPL-2.0.

```json
{
  "dependencies": { "a": "^1.0" },
  "packages": { "a": { "1.2.0": { "b": "~1.4" } }, "b": { "1.4.1": {} } }
}
```

## Assets

### `<datei>.vmeta`

Begleitdatei eines Assets, zum Beispiel `park.png.vmeta`. Eine Zuweisung je Zeile, `#` leitet Kommentare ein.

| Schlüssel | Bedeutung |
| :--- | :--- |
| `guid` | feste Kennung des Assets, Pflicht |
| `importer` | Kennung des Importers, Pflicht, zum Beispiel `kagayaki.texture.png` |
| `setting.<name>` | Einstellung des Importers |

### Ordner `.kagayaki/`

Arbeitsdaten im Projektordner. Du kannst ihn löschen, Tags und Notizen gehen dann verloren.

| Datei | Inhalt | Genutzt von |
| :--- | :--- | :--- |
| `import.db` | Stand der Importe | `AssetImportPipeline` |
| `cache/` | fertige Importergebnisse | `ArtifactCache` |
| `asset-catalog.db` | Asset-Verzeichnis | `AssetCatalogIndex` |
| `asset-tags.json` | `version`, `rules`, `automatic`, `manual` | `AssetTagStore`, nur Java-API |
| `scratch.md` | Notizen | `ProjectScratchpad`, nur Java-API |

### `tl/<sprache>/tl_version.txt`

Eine Zeile mit der Engine-Version, für die eine Übersetzung gedacht ist. `LocalizationAdvancedServices` warnt bei Abweichung. Das laufende Spiel wertet sie nicht aus.

## Dateien für Entwicklung und Verteilung

| Datei | Schlüssel | Genutzt von |
| :--- | :--- | :--- |
| `build/targets/<ziel>/build-plan.properties` | `target`, `modules`, `natives`, `renderBackend`, `shaderDialect` | Ergebnis von `buildTarget` |
| `perf/baseline.json`, `perf/parser-baseline.json` | `schema` (`kagayaki.perf-baseline/v1`), `environment`, `thresholdPercent`, `benchmarks.<name>` mit `mode`, `unit`, `score`, optional `allocBytesPerOp` | `perfGate`, `parserPerfGate` |
| `security/cve-mirror.json` | `schema` (`kagayaki.cve-mirror/v1`), `entries[]` mit `cve`, `cvss`, `affected[]` (`group`, `name`, `classifier`, `versionStartIncluding`, `versionStartExcluding`, `versionEndIncluding`, `versionEndExcluding`) | `cveAudit`; im Repository nicht enthalten |
| `security/cve-suppressions.json` | `schema` (`kagayaki.cve-suppressions/v1`), `suppressions[]` mit `cve`, `coordinate`, `reason`, optional `expires` | `cveAudit`; im Repository nicht enthalten |
| `src/main/save-schemas/<Klasse>.schema` | Zeilen `record <Klasse>`, `compatibility <Modus>`, `field <Name> <Typ> required` oder `optional` | `verifySaveSchema` |
| `device-profiles.json` | `version`, `profiles[]` mit `id`, `name`, `category`, `platform`, `width`, `height`, `dpi`, `safeArea`, `gpuClass`, `textureLimit`, `singleThread` | mitgelieferte Gerätevorschau des Studios |
| `profiles/<name>.toml` | `extends` und beliebige Paare `schluessel = "wert"` | nur Klasse `PlatformProfileResolver`, sonst ungenutzt |
| `.itch.toml` | Tabellen `[[actions]]` mit `name`, `path` (beide Pflicht), `platform` (`windows`, `linux`, `osx`), `args`, `sandbox`, `scope`, `icon`, `console`, `locales` | nur Klassen `ItchManifest` und `ItchPushAdapter` |
| `.vscode/launch.json` | Startkonfigurationen für VS Code | schreibt `VSCodeLaunchConfigGenerator`, nur Java-API |

### Build-Dateien aus `setupIde`

`setupIde` legt `build.gradle` und `settings.gradle` in dein Spiel. Sie binden die Engine, `lib/*.jar` und JUnit ein und definieren den Task `testGame`. Die Dateien helfen der IDE und den Tests. Das Spiel startet auch ohne sie.
