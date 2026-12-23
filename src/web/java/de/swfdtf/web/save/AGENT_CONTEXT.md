# Package `de.swfdtf.web.save` — AGENT_CONTEXT

Browser-Ablagen der `state.EphemeralBrowserWasmSaveBridge` (`#2421`).

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `OpfsChunkStore` | `final class` | Origin Private File System; `openIfSupported()` liefert `null`, wenn `createWritable` nicht geht. |
| `IndexedDbChunkStore` | `final class` | IndexedDB (über `storage.BrowserIndexedDbBackend`), Rückfallweg. |
| `Bytes` | `final class` (paketintern) | `byte[]` ↔ `Uint8Array`. |
| `SaveBridgePage` / `SaveBridgeBrowserTest` | Test | 50 MB in drei Engines, längste Hauptthread-Lücke; CRC32C-Ersatz (`sub.java.util.zip.CRC32C`). |
