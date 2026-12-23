# Package `de.swfdtf.web.stream` — AGENT_CONTEXT

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `StreamClientPage` | `final class` | `#6094`: WebRTC-Wiedergabe, Eingaben über `core.StreamControlBackchannel`, Qualitätsanzeige; Signalisierung per Textfeld. |
| `StreamClientBrowserTest` | Test | Chromium gegen eine Canvas-Host-Seite (WebKit/Firefox verbinden Seite-zu-Seite nicht); libwebrtc: `nativeIntegration` `StreamClientInteropTest`. |

## Kapitel-Streaming (`#5520`)

Die Logik liegt in `platform.ChapterStreamLoader`.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `WebAssetSource` | `final class` | `ChapterStreamLoader.Source` über `fetch`. |
| `AssetTestServer` | Test | `127.0.0.1`, COOP/COEP, erzeugte Dateien, gemeinsame Bandbreitengrenze, Anfrageprotokoll (auch für `web.opfs`). |
| `ChapterStreamPage` / `ChapterStreamBrowserTest` | Test | Messung `#5520` (4 Kapitel à 6 MB, 10 Mbit/s, 8 s Verweildauer) in Chromium, Firefox, WebKit. |
