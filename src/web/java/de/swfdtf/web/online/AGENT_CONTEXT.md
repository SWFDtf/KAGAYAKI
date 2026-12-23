# `de.swfdtf.web.online` – Playground, Live-Beispiele, Netz und Companion (Source-Set `web`)

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `PlaygroundCore` / `PlaygroundMain` | `final class` | `#3323`/`#5362`: Linter und Vorschaulauf (JVM und Wasm), `window.kagayaki.lint/run`. |
| `BrowserWebSocketTransport` | `final class` | `#5079`: Browser-Seite von `net.WebSocketTransport`. |
| `WebRtcTransport` | `final class` | `#5080`: DataChannels (unzuverlässig und zuverlässig) zwischen zwei Browsern. |
| `CompanionClientMain` | `final class` | `#2015`: Browser-Client von `ui.WasmRemoteUiCompanion`. |
| `NetClientMain` / `SessionGame` | `final class` | Testseite der Transporte und gemeinsames deterministisches Spiel. |
| `Bytes` / `OnlineSite` | `final class` | Datagramm-Kopien; Zusammenstellen der Seiten unter `build/web/playground-site`. |
| `PlaygroundBrowserTest`, `NetBrowserTest`, `RemoteEditorBrowserTest`, `CompanionBrowserTest` | Test | Messungen `#3323`, `#5362`, `#6197`, `#5079`, `#5080`, `#5326`, `#2015`. |

Seiten: `resources/…/online/playground.html`, `remote-editor.html` (LSP ohne Monaco), `docs/live-beispiele.html`.
Grenzen: Java-Blöcke (`@->{ … }<<`) und Audio-Stems werden im Browser nicht geprüft; die veröffentlichte Doku braucht
den Inhalt von `build/web/playground-site` (Deployment noch nicht eingerichtet).
Web-Ersatzklassen dazu: `sub.…audio.AudioDecoder`, `sub.…core.WideMath`.
