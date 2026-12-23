# Package `de.swfdtf.web.simd` — AGENT_CONTEXT

SIMD-Mixer-Kern (Source-Set `web`; `#5518`). Noch nicht in das Wiedergabe-Worklet von `web.audio` eingebaut.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `SimdMixerModule` | `final class` | Erzeugt das WASM-SIMD-Modul (`mix`: lineares Resampling und Panning, je 4 Frames) als Bytefolge. |
| `WebSimdMixer` | `final class` | Stimmenverwaltung und 10-ms-Block auf dem Haupt-Thread; wird auch vom Worker-Pool als Referenz genutzt. |

| Testtyp | Beschreibung |
| :--- | :--- |
| `SimdMixerPage` / `SimdMixerBrowserTest` | Messung `#5518` (64 Stimmen, Abgleich mit skalarer Referenz) in Chromium, Firefox, WebKit. |
