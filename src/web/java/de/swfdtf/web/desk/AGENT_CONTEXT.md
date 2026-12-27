# `de.swfdtf.web.desk` – Desktop-Oberfläche im Browser (Source-Set `web`)

Gebaut mit `./gradlew webBuild -PwebDesktop` (JavaScript-Backend). Zeichnet `GameRuntimeCoordinator` und
`RenderPipeline2D` wie am Desktop; `org.lwjgl` ist unter `web/sub/org/lwjgl` durch WebGL 2 und Canvas ersetzt.

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `DesktopWebMain` | `final class` | Start: lädt das Projekt ins Dateisystem des Browsers, Bildschleife. |
| `WebGlBridge` | `final class` | WebGL 2 auf der Leinwand. |
| `Browser` | `final class` | Warten auf Bild, Datei, Bild- und Schriftdekodierung. |
| `DomInput` | `final class` | Zeiger und Tastatur als Ereignisse des `InputManager`. |
| `WebAl` | `final class` | Die benutzte OpenAL-Teilmenge und der Tondekoder über Web Audio. |
| `Compat` | `final class` | Ersatz für JDK-Aufrufe, die TeaVM fehlen (Umleitung: `build/DesktopWebPlugin`). |

Noch ohne Wirkung im Browser: Speichern, Einstellungen, Gamepad, Rechts-nach-links-Schrift.
