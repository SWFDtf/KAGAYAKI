# Package `de.swfdtf.web.platform` — AGENT_CONTEXT

Browser-Gegenstücke zu den Plattform-Kernen der Stufe W1 (Source-Set `web`, TeaVM 0.17.0, JSO). Die Java-Kerne
selbst liegen in `de.swfdtf.platform` (Desktop-Runtime) und werden hier unverändert übersetzt.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `WebDisplayBackend` | `final class` | `DisplayBackend` über die Fullscreen-API des Dokuments (`#5463`): ein Monitor (Bildschirm des Browsers), `applyBorderless` = `requestFullscreen`, `applyWindowed` = `exitFullscreen`. |
| `WebAudioUnlock` | `final class` | `AudioUnlockGate.AudioContextHandle` über `AudioContext` (`#5465`): `resume()` gilt als erteilt, wenn der Kontext läuft oder `navigator.userActivation` aktiv ist; `onRunning`, `playTone`. |
| `WebClipboard` | `final class` | Asynchrone `navigator.clipboard`-Anbindung (`#5504`): `copy(text, Result)` und `paste(Result)` mit Rückruf; `CompletableFuture` ist in TeaVM nicht übersetzbar. |
| `WebUrlOpener` | `final class` | `window.open` nach Whitelist-Prüfung mit `UrlLauncher.validate` (`#5505`); neuer Tab ohne `opener`. |
| `WebRangeFetcher` | `final class` | `RangeFetcher` über `fetch` mit `Range`-Header (`#5439`); verlangt `206`, zählt `bytesReceived()`. |
| `WebPlatformTestPage` | `final class` | TeaVM-Testseite mit Fällen `fullscreen`, `audio`, `clipboard`, `url`, `heap`, `range` (URL-Hash); Ergebnisse in `data-*` am `<body>`. |

| Testtyp | Beschreibung |
| :--- | :--- |
| `WebPlatformBrowserTest` | Messung `#5463`, `#5465`, `#5468`, `#5504`, `#5505`, `#5439` in Chromium, Firefox, WebKit (Gradle `webTest`). Baut `WebPlatformTestPage` und ein 800-MB-`.vpak` mit nicht komprimierbarem Inhalt. |
| `WebIsolationBrowserTest` | Messung `#5490`: echter demo-vn-Build aus `webBuild` über `WebPreviewServer`, `crossOriginIsolated` in drei Engines. |

Hinweise: `WebKit` ist nicht Safari (im Bericht vermerken). Der Browser-Heap ist nicht direkt messbar; `WasmHeapMonitor`
wird mit der Summe der Asset-Allokationen gespeist (`#5468`).
