# `de.swfdtf.web` – Browser-Export (`#5435`, Source-Set `web`)

Nutzung: `src/web/README.md`. Die Pakete `audio`, `storage` und `site` haben eigene Kontextdateien.

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `DemoVnMain` | `final class` | Browser-Start der demo-vn: Skripte laden, `ScriptRuntime` ausführen, Dialog/Eingabe/Menü als DOM. |
| `WebBlockRegistry` | `final class` | Register der zur Build-Zeit übersetzten `@->{ … }<<`-Blöcke. |
| `DemoVnBrowserTest` | Test | Abnahme: bis zum ersten Auswahlmenü in Chromium, Firefox und WebKit. |
| `build.WebBuild` | `final class` | `webBuild`: Java-Blöcke übersetzen, Startklasse erzeugen, TeaVM-Build, Skripte ablegen. |
| `build.TeaVmWebBuilder` | `final class` | TeaVM nach WebAssembly GC samt Lader; Fehler mit Aufrufkette. |
| `build.WebSubstitutionPolicy` | `final class` | TeaVM-SPI: `de.swfdtf.web.sub.<Paket>` ersetzt die gleichnamige Engine-Klasse. |
| `harness.BrowserHarness` / `WebTestServer` / `WebPages` | `final class` | Playwright für drei Engines, Server auf `127.0.0.1`, HTML-Hülle. |
| `sub.…parser.JavaBlockCompiler` / `MemberAccess`, `sub.…core.ProjectDescriptorJson`, `sub.…graphics.TextureManager` | `final class` | Web-Ersatzklassen (kein javac, keine Module, keine Gson-Reflexion, keine Texturen). |

Grenzen: keine Bühnengrafik und kein Ton in der demo-vn (`#5436`, `#5437`); Reflexionszugriff in `[…]`-Ausdrücken
auf eigene Typen ist im Browser nicht belegt. Ändert sich eine ersetzte Kernklasse, muss die Ersatzklasse folgen
(`webBuild` meldet fehlende Methoden).
