# Package `de.swfdtf.web.worker` — AGENT_CONTEXT

Web-Worker-Pool mit `SharedArrayBuffer` (Source-Set `web`; `#5517`). Worker-Skript:
`src/web/resources/de/swfdtf/web/worker/pool.worker.js`;
Dekodierung in `decode.js` (`ImageDecoder`, sonst `createImageBitmap`; Letzteres skaliert in Firefox nicht). Verlangt COOP/COEP (`WebPreviewServer` setzt beide).

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `WebWorkerPool` (+ `Done`) | `final class` | `decode(SharedImages)` und `mix(...)` (SIMD-Kern aus `web.simd`) auf N Workern, Rückrufe auf dem Haupt-Thread. |
| `SharedImages` (+ `Loaded`, `Ready`) | `final class` | Komprimierte Bilder und RGBA-Ziel im gemeinsamen Speicher; `decodeOnMainThread` als Vergleich. |

| Testtyp | Beschreibung |
| :--- | :--- |
| `WorkerPoolPage` / `WorkerPoolBrowserTest` | Messung `#5517` (100 Sprites 512x512, 0/1/4 Worker) und Mischabgleich in Chromium, Firefox, WebKit. |
