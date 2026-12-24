# Package `de.swfdtf.web.audio` — AGENT_CONTEXT

Browser-Audio (Source-Set `web`, TeaVM; `#5437`). Worklet: `src/web/resources/de/swfdtf/web/audio/mixer.worklet.js`.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `WebAudioMixer` | `final class` | `ScriptRuntime.AudioBridge` auf `AudioWorklet`: `resume`, `load(url)`, `registerSamples`/`load(path, bytes)`, `play`/`queue`/`stop`/`voice`, Streaming (`openStream`/`append`/`endStream`), `buses()` (`AudioBusMatrix`) + `syncBuses`, `setVolume`. Räumbarer Audio-Cache (`LowMemoryResponder.ReclaimableCache`, `#5478`); `Reloader` lädt geräumte Dateien beim nächsten `play`/`queue` neu. |



| Testtyp | Beschreibung |
| :--- | :--- |
| `AudioTestPage` / `BrowserAudioTest` | Messung `#5437` (Latenz, Lücken, Busse) in Chromium, Firefox, WebKit (Gradle `webTest`). |
