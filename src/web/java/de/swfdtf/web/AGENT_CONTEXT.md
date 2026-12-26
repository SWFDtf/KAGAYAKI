# `de.swfdtf.web` – Browser-Export (`#5435`, Source-Set `web`)

Nutzung: `src/web/README.md`. Die Pakete `audio`, `storage`, `site` und `stage2d` haben eigene Kontextdateien.

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `DemoVnMain` | `final class` | Browser-Start der demo-vn: Skripte laden, `ScriptRuntime` ausführen, Dialog/Eingabe/Menü als DOM; `useGameCode` meldet eigene Java-Klassen an. |
| `GameDrawTestPage` / `GameDrawBrowserTest` | Test | `@Draw`, verbrauchte Eingaben und `@OnClick` im Browser (drei Engines). |
| `HostBridge` | `final class` | Vertrag `window.KagayakiHost` zur Android-/iOS-Hülle (Speicherstand, Zwischenablage, Bildrate) und Rückrufe Lebenszyklus/Speicher. |
| `PageVisibility` | `final class` | `#5580`: `AudioContext` und Zeitgeber ruhen in verborgenen Tabs. |
| `WebSaveCodec` / `WebStageCodec` | `final class` | Zeilenformat der Spielstände (ohne Reflexion; nur einfache Variablentypen) samt Figuren und Bewegung. |
| `sub.…ui.ScreenManager`, `sub.…state.AchievementProfileStore` | `final class` | Web-Ersatzklassen (DOM-Screens; keine Profildatei). |
| `render.WebGl2Renderer` / `CanvasSurface` | `final class` | WebGL 2 (VAO, UBO, Instancing, Kontextverlust); bildfüllendes Canvas in Gerätepixeln (`#5436`, `#5464`). |
| `sub.…core.WebGl2RenderDevice` | `final class` | GPU-Fassung von `core.WebGl2RenderDevice` für den Browser (`#5436`). |
| `WebGameClasses` / `WebValueCodec` | `final class` | Register und Speicherformat der eigenen `.java`-Klassen. |
| `build.WebGameClassGenerator` | `final class` | Erzeugt je eigener Klasse eine `parser.StaticGameClass`. |
| `OwnJavaBrowserTest` | Test | Eigene `.java`-Klassen im Browser. |
| `DemoVnPlatformBrowserTest` | Test | `#5580` und Speicherstand in der demo-vn. |
| `render.WebGlParityBrowserTest` / `CanvasSurfaceBrowserTest` / `CanvasTestPage` | Test | Abnahme `#5436` / `#5464`. |
| `DemoVnInputBrowserTest` | Test | Gamepad, Touch und Zurück-Taste (`input.js`) in drei Engines. |
| `WebRollback` | `final class` | Laufzeit mit Rollback (`↶`, Bild auf) ohne Serialisierung. |
| `WebStage3DSave` | `final class` | 3D-Bühne im Spielstand (Zeilen `3d…`). |
| `stage3d.*` | | 3D-Bühne im Browser, eigene `AGENT_CONTEXT.md`. |
| `build.JomlWebPlugin` | `final class` | TeaVM-SPI: JOML ohne `sun.misc.Unsafe`, Reflexion und `DecimalFormat`. |
| `WebBlockRegistry` | `final class` | Register der zur Build-Zeit übersetzten `@->{ … }<<`-Blöcke. |
| `DemoVnBrowserTest` | Test | Abnahme: bis zum ersten Auswahlmenü in Chromium, Firefox und WebKit. |
| `build.WebBuild` | `final class` | `webBuild`: Java-Blöcke übersetzen, Startklasse erzeugen, TeaVM-Build, Skripte ablegen. |
| `build.TeaVmWebBuilder` | `final class` | TeaVM nach WebAssembly GC samt Lader; Fehler mit Aufrufkette. |
| `build.WebSubstitutionPolicy` | `final class` | TeaVM-SPI: `de.swfdtf.web.sub.<Paket>` ersetzt die gleichnamige Engine-Klasse. |
| `build.ForbiddenApiGate` | `final class` | `#5509`: Abbruch bei verbotenen APIs in Projektquellen (`PortabilityLinter`) und `plugins/*.jar` (Bytecode). |
| `keep.KeepReflectionPolicy` / `KeepReachPlugin` | `final class` | `#5469`: Keep-Regeln über TeaVM-SPI (`ReflectionPolicy`, `TeaVMPlugin`); Skripttypen der Blöcke behalten auch Methoden (`#5547`). |
| `keep.JsonSchema` / `JsonBinder` / `JsonTypesPage` | `final class` | Projekt-JSON-Typen im Browser lesen (Gson-Databinding übersetzt TeaVM nicht); Schema zur Build-Zeit. |
| `keep.JsonTypesBrowserTest`, `build.ForbiddenApiGateTest`, `build.MinimalVnBrowserTest` | Test | Abnahme `#5469`, `#5509`, `#5546`/`#5547`. |
| `harness.BrowserHarness` / `WebTestServer` / `WebPages` | `final class` | Playwright für drei Engines, Server auf `127.0.0.1`, HTML-Hülle. |
| `sub.…parser.JavaBlockCompiler` / `MemberAccess`, `sub.…core.ProjectDescriptorJson`, `sub.…graphics.TextureManager` | `final class` | Web-Ersatzklassen (kein javac, keine Module, keine Gson-Reflexion, keine Texturen). |

`resources/…web/input/input.js` (von `webBuild` eingebunden): Gamepad-API (A weiter/wählen, B zurück, Y Verlauf, X Auto,
RB/LB Speichern/Laden, Start Menü) und Touch (Tippen weiter, Wisch hoch Verlauf, lang drücken Menü).
`window.kagayakiBack()` für die Android-Zurück-Taste: `true` = Overlay geschlossen, `false` = App darf beenden.

Grenzen: Screens kennen frame, vbox, hbox, grid, fixed, text, textbutton, bar, slider und checkbox (kein `timer`,
keine Bilder-Widgets); Spielstände enthalten wie am Desktop weder `on_interact` noch `attract` oder `collider`, weil
der Motion-Snapshot der Engine sie nicht führt; Gson-`fromJson` der Engine-Klassen läuft im Browser nicht (dafür
`keep.JsonBinder`). Ändert sich eine ersetzte Kernklasse, muss die Ersatzklasse folgen (`webBuild` meldet fehlende
Methoden).

## Eigene `.java`-Dateien

`build/WebBuild` uebersetzt sie mit `GameCodeCompiler` (Sperre und javac-Fehler mit Datei:Zeile), erzeugt mit
`build/WebGameClassGenerator` je Klasse eine `parser.StaticGameClass` (kein Reflexionsaufruf; die Web-Kopie der
Klassendateien bekommt geoeffnete Zugriffsrechte) und traegt sie in `WebGameClasses` ein. Die Startklasse liegt dann
im Standardpaket. TeaVM-Fehler nennen Projektdatei und Zeile. Spielstand und Rollback der Objekte laufen ueber
`WebValueCodec`. Grenzen: kein Hot-Reload; `lib/*.jar` nur, soweit TeaVM sie uebersetzt. Test: `OwnJavaBrowserTest`.
