# Package `de.swfdtf.web.opfs` — AGENT_CONTEXT

OPFS-Cache (Source-Set `web`; `#5521`). Worker: `src/web/resources/de/swfdtf/web/opfs/opfs.worker.js`.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `OpfsAssetCache` (+ `Ready`, `Done`) | `final class` | Worker startet beim Anlegen (Offline-Start). Gleicht ein Manifest (`name`, `size`, `sum`) mit dem OPFS ab; Netz nur für Fehlendes oder Beschädigtes. |

| Testtyp | Beschreibung |
| :--- | :--- |
| `OpfsCachePage` / `OpfsCacheBrowserTest` | Messung `#5521` (50 x 10 MiB, drei Browserstarts, der dritte offline) in Chromium, Firefox, WebKit. |
