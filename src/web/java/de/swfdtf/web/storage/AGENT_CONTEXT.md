# Package `de.swfdtf.web.storage` — AGENT_CONTEXT

Browser-Speicher (Source-Set `web`, TeaVM; `#5438`). Die Spiellogik bleibt `platform.IndexedDbSaveStore`.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `BrowserIndexedDbBackend` | `final class` | `IndexedDbBackend` auf der echten IndexedDB; eine `readwrite`-Transaktion je `commit`, `QuotaExceededError` → `QuotaExceededException`, `navigator.storage.estimate()`. Aufrufe nur aus TeaVM-Threads. |
| `BrowserGameMessages` | `final class` | `Consumer<String>`: Spielmeldung als Einblendung (`role="status"`, Apple-Stil). |



| Testtyp | Beschreibung |
| :--- | :--- |
| `StorageTestPage` / `BrowserStorageTest` | Messung `#5438` in Chromium, Firefox, WebKit (Gradle `webTest`). |
