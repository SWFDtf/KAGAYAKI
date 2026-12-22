# Web-Build-Plan (freigegeben am 2026-12-22)

## Entscheidungen

| Frage | Entscheidung |
|---|---|
| Umfang | Alle Web-Ziele |
| Browser | Chromium (vorhanden), Firefox und WebKit per Playwright laden. WebKit ist nicht exakt Safari, das steht im Changelog. |
| Architektur | Eigenes Source-Set `src/web/java`, Desktop-Fat-JAR bleibt unberührt |
| Kern-Code | Portabel umbauen, Desktop-Verhalten durch das Gate abgesichert |
| Reihenfolge | Sofort, parallel zu den laufenden Wellen |
| Abnahme | Nur durch Messung in echten Browser-Engines; rein Subjektives bleibt offen |
| Agenten | 3 sofort (zusätzlich zu den 7 laufenden Wellen-Agenten) |

## Ausgangslage

- TeaVM 0.17.0 und Playwright 1.65.1 sind bereits Abhängigkeiten des Source-Sets `nativeIntegration`.
- `PortableBinaryWasmTest` baut bereits WASM-GC mit TeaVM und führt es mit Node aus.
- LWJGL ist nicht übersetzbar. Grafik, Audio, Speicher und Eingabe brauchen Browser-Implementierungen (JSO).
- Ungeklärt: ob Parser und `ScriptRuntime` mit der TeaVM-Klassenbibliothek übersetzen. Das zeigt Stufe W0.

## Stufen

### W0 Fundament (3 Agenten)

| Agent | Modell | Inhalt | Ziele | Fertig, wenn |
|---|---|---|---|---|
| A | Sonnet | Source-Set `web`, Tasks `webBuild` und `webTest`, Playwright-Harness für 3 Engines, Portierung der Skript-Laufzeit, `demo-vn` bis zum ersten Menü. Besitzt `build.gradle`. | #5435 | Test in Chromium, Firefox, WebKit grün |
| B | Sonnet | Speicher und Audio im Browser (eigene Klassen und eigene Testseiten) | #5437, #5438 | 20 Spielstände nach Neuladen; Crossfade ohne Stille, Latenz unter 50 ms |
| C | Haiku | Auslieferung: Vorschauserver mit Isolations-Headern, Manifest, Service Worker, Range-Zugriff auf `.vpak` | #5490, #5466, #5467, #5439 | `crossOriginIsolated`, Offline-Lauf, unter 20 MB Transfer gemessen |

B und C testen gegen eigene kleine TeaVM-Testseiten, damit sie nicht auf A warten. `#5466` (Offline bis Kapitel 1) schließt erst nach A.

### W1 Darstellung und Plattformfunktionen (nach grünem W0)

`#5436` (WebGL2), `#5463`–`#5465`, `#5468`, `#5469`, `#5504`, `#5505`, `#5509`, `#5546`–`#5549`, `#5580`, `#5595`, `#5855`, `#5923`, `#5925`

### W2 Fortgeschrittenes

`#5517`, `#5518`, `#5520`, `#5521`, `#5514`, `#5340`, `#5341`, `#5362`, `#3323`, `#6197`, `#5079`, `#5080`, `#5326`, `#2015`, `#2421`, `#1204`, `#1611`, `#3819`, `#4812`, `#6065`, `#6094`, `#5600`, `#5621`

Nicht enthalten: Ziele, die mit „Browser“ den Asset-Browser im Studio meinen, und Ziele, die Android oder ChromeOS verlangen.

## Risiken

- TeaVM-Lücken im Kern-Code können den Umbau groß machen. Überschreitet er 30 Dateien, frage ich nach.
- WebGPU, WebXR und NAT-P2P sind headless auf diesem Mac unter Umständen nicht messbar. Solche Ziele bleiben offen.
- `#5467` verlangt Lighthouse. Das wäre ein weiterer Download, den ich vorher erfrage.
- `#5514`, `#4812`, `#1611` setzen ein WebGPU-Backend bzw. einen Vulkan-Vergleich voraus.
- Zehn Agenten teilen sich eine Gradle-Sperre und das Nutzungsfenster. Die Läufe dauern länger.

## Downloads nach Freigabe

Firefox und WebKit über Playwright vom Microsoft-CDN, zusammen ungefähr 200 MB, Ablage in `~/Library/Caches/ms-playwright`.
