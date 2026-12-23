# Wellenplan Kapitel 22 und 23

Ausbau der offenen Ziele aus Kapitel 22 (`#5222`–`#5421`, Sprach-Ökosystem) und Kapitel 23 (`#5422`–`#5621`, Plattform-Portabilität) in `ZIELE.md`: **358 offene Ziele** (P1: 18, P2: 120, P3: 100, P4: 80, P5: 40) in **32 Wellen** zu je höchstens 12 Zielen.

Entscheidungen (/grill-me 2026-12-18):

- Umfang: komplett `[P0]` bis `[P5]`; nicht erfüllbare Ziele bleiben ehrlich offen.
- Reihenfolge: nach Priorität, dann nach Paket (`core` → `parser` → `lsp` → `platform` → `tools` → `docs`); jede Welle hat genau eine Priorität.
- Verfahren wie bei den P1-Wellen: 12 Ziele, 2 Agenten (A/B; Haiku für einfache, Sonnet für schwere Ziele), strenge Prüfung jedes `*Akzeptanz:*`-Kriteriums, `./gradlew check javadoc test e2eTest gpuTest` plus Demo-Lauf als Gate, Commit je Welle.
- Abhängigkeiten: reine Java-Lösung; keine neuen Bibliotheken ohne Rückfrage. Bibliotheksvorschläge sammle ich in `docs/WELLENPLAN_KAPITEL_22_23.md` unter „Sammelliste“ und frage gesammelt.
- Nutzungslimit: bis ca. 98 % des 5-Stunden-Fensters arbeiten, dann bis zum Reset pausieren (bei Wochenlimit bis zum Wochen-Reset).
- Git: Commit je Welle, Push alle 5 Commits (aktuell 2 lokale Commits zählen mit) oder auf Zuruf; kein Branch.
- Folgen die Ziele `#5621b` und `#5621c` erst nach allen Wellen; `runStudio` bleibt bis dahin unverändert.
- Technische Rückfragen stelle ich während der Wellen; du wirst nur kurz benachrichtigt.

| Welle | Prio | Agent A | Agent B | Status |
| :--- | :--- | :--- | :--- | :--- |
| K-1 | P1 | `lsp`: `#5246`; `platform`: `#5429`, `#5430`, `#5431`, `#5432`, `#5435` | `platform`: `#5436`, `#5437`, `#5438`, `#5439`, `#5440`, `#5441` | teilweise (2 von 12 erledigt: #5246 #5429; Rest braucht Browser/Android/TeaVM/Windows/Wayland) |
| K-2 | P1 | `platform`: `#5442`, `#5443`, `#5451` | `tools`: `#5243`, `#5244`, `#5447` | übersprungen (alle sechs brauchen Umgebung/Bibliothek; kein Agent gestartet) |
| K-3 | P2 | `core`: `#5461`, `#5462`, `#5479`, `#5480`, `#5481`, `#5482` | `core`: `#5483`, `#5484`, `#5498`, `#5499`, `#5500`, `#5501` | teilweise (5 von 12 erledigt; offen #5479 #5481 #5482 #5483 #5498 #5499 #5501) |
| K-4 | P2 | `core`: `#5502`, `#5511`; `parser`: `#5297`, `#5298`, `#5299`, `#5300` | `parser`: `#5301`, `#5302`, `#5303`; `lsp`: `#5252`, `#5253`, `#5254` | teilweise: erledigt #5298–#5301, #5303, #5254, #5511, #5621d; offen #5297, #5302, #5252, #5253; erledigt auch #5502 |
| K-5 | P2 | `lsp`: `#5255`, `#5256`, `#5257`, `#5258`, `#5259`, `#5260` | `lsp`: `#5261`, `#5262`, `#5263`, `#5264`, `#5265`, `#5266` | teilweise: erledigt #5255–#5260, #5266; offen #5261–#5265 |
| K-6 | P2 | `lsp`: `#5267`, `#5268`, `#5269`, `#5270`, `#5271`, `#5272` | `lsp`: `#5273`, `#5274`, `#5275`, `#5276`, `#5277`, `#5278` | teilweise: erledigt #5268, #5271–#5278; offen #5267, #5269, #5270 |
| K-7 | P2 | `lsp`: `#5279`, `#5280`; `platform`: `#5452`, `#5453`, `#5454`, `#5455` | `platform`: `#5456`, `#5457`, `#5458`, `#5459`, `#5460`, `#5463` | teilweise: erledigt #5452; offen #5279, #5280, #5453–#5460, #5463 |
| K-8 | P2 | `platform`: `#5464`, `#5465`, `#5466`, `#5468`, `#5471`, `#5472` | `platform`: `#5473`, `#5474`, `#5475`, `#5476`, `#5477`, `#5478` | teilweise: erledigt #5476; offen #5464–#5466, #5468, #5471–#5475, #5477, #5478 |
| K-9 | P2 | `platform`: `#5491`, `#5492`, `#5493`, `#5494`, `#5495`, `#5496` | `platform`: `#5497`, `#5503`, `#5504`, `#5505`, `#5506`, `#5507` | teilweise: erledigt #5491, #5494, #5495, #5503, #5507; offen #5492, #5493, #5496, #5497, #5504–#5506 |
| K-10 | P2 | `tools`: `#5281`, `#5282`, `#5283`, `#5284`, `#5285`, `#5286` | `tools`: `#5287`, `#5288`, `#5289`, `#5290`, `#5291`, `#5292` | teilweise: erledigt #5281–#5286; offen #5287–#5292 |
| K-11 | P2 | `tools`: `#5293`, `#5294`, `#5295`, `#5296`, `#5304`, `#5305` | `tools`: `#5306`, `#5307`, `#5308`, `#5309`, `#5310`, `#5311` | teilweise: erledigt #5296, #5304, #5305, #5308, #5309, #5311; offen #5293–#5295, #5306, #5307, #5310 |
| K-12 | P2 | `tools`: `#5467`, `#5469`, `#5470`, `#5485`, `#5486`, `#5487` | `tools`: `#5488`, `#5489`, `#5490`, `#5508`, `#5509`, `#5510` | teilweise: erledigt #5485, #5486, #5508; Rest offen |
| K-13 | P3 | `core`: `#5515`, `#5516`, `#5524`, `#5525`, `#5526`, `#5539` | `core`: `#5540`, `#5541`, `#5548`, `#5549`, `#5550`, `#5552` | teilweise: erledigt #5525, #5540; Rest offen |
| K-14 | P3 | `core`: `#5560`, `#5561`; `parser`: `#5331`, `#5332`, `#5333`, `#5334` | `parser`: `#5335`; `lsp`: `#5313`, `#5314`, `#5315`, `#5316`, `#5317` | teilweise: erledigt #5315, #5316, #5331–#5334; Rest offen |
| K-15 | P3 | `lsp`: `#5318`, `#5319`, `#5320`, `#5321`, `#5322`, `#5323` | `lsp`: `#5324`, `#5325`, `#5326`, `#5327`, `#5328`, `#5329` | teilweise: erledigt #5318–#5324; offen #5325–#5329 |
| K-16 | P3 | `lsp`: `#5330`, `#5361`; `platform`: `#5512`, `#5513`, `#5514`, `#5517` | `platform`: `#5518`, `#5519`, `#5520`, `#5521`, `#5522`, `#5523` | teilweise: erledigt #5361, #5514, #5517, #5518, #5520, #5521; offen #5330, #5512, #5513, #5519, #5522, #5523 |
| K-17 | P3 | `platform`: `#5527`, `#5528`, `#5529`, `#5530`, `#5531`, `#5532` | `platform`: `#5533`, `#5534`, `#5535`, `#5536`, `#5537`, `#5538` | teilweise: erledigt #5527; offen #5528–#5538 |
| K-18 | P3 | `platform`: `#5551`, `#5553`, `#5554`, `#5555`, `#5556`, `#5557` | `platform`: `#5558`, `#5559`; `tools`: `#5312`, `#5336`, `#5337`, `#5338` | teilweise: erledigt #5337, #5338, #5553; offen #5312, #5336, #5551, #5554–#5559 |
| K-19 | P3 | `tools`: `#5339`, `#5340`, `#5341`, `#5342`, `#5343`, `#5344` | `tools`: `#5345`, `#5346`, `#5347`, `#5348`, `#5349`, `#5350` | teilweise: erledigt #5339–#5344, #5348; offen #5345–#5347, #5349, #5350 |
| K-20 | P3 | `tools`: `#5351`, `#5352`, `#5353`, `#5354`, `#5355`, `#5356` | `tools`: `#5357`, `#5358`, `#5359`, `#5360`, `#5542`, `#5543` | teilweise: erledigt #5353–#5356; offen #5351, #5352, #5357–#5360, #5542, #5543 |
| K-21 | P3 | `tools`: `#5544`, `#5545` | `tools`: `#5546`, `#5547` | teilweise: erledigt #5546, #5547; offen #5544, #5545 |
| K-22 | P4 | `core`: `#5581`, `#5582`, `#5583`, `#5592`, `#5593`, `#5600` | `core`: `#5601`; `parser`: `#5385`, `#5386`, `#5387`, `#5400`; `lsp`: `#5381` | teilweise: erledigt #5386, #5400, #5581, #5592, #5593; offen #5381, #5385, #5387, #5582, #5583, #5600, #5601 |
| K-23 | P4 | `lsp`: `#5382`, `#5383`, `#5384`, `#5399`; `platform`: `#5562`, `#5563` | `platform`: `#5564`, `#5565`, `#5566`, `#5567`, `#5568`, `#5573` | teilweise: erledigt #5383, #5399; offen #5382, #5384, #5562–#5568, #5573 |
| K-24 | P4 | `platform`: `#5574`, `#5575`, `#5576`, `#5577`, `#5578`, `#5579` | `platform`: `#5580`, `#5588`, `#5589`, `#5590`, `#5591`, `#5594` | teilweise: erledigt #5589, #5594; offen #5574–#5580, #5588, #5590, #5591 |
| K-25 | P4 | `platform`: `#5595`, `#5596`, `#5597`, `#5598`; `tools`: `#5362`, `#5363` | `tools`: `#5364`, `#5365`, `#5366`, `#5367`, `#5368`, `#5369` | teilweise: erledigt #5363–#5367, #5369, #5598; offen #5362, #5368, #5595–#5597 |
| K-26 | P4 | `tools`: `#5370`, `#5371`, `#5372`, `#5373`, `#5374`, `#5375` | `tools`: `#5376`, `#5377`, `#5378`, `#5379`, `#5380`, `#5388` | teilweise: erledigt #5370–#5372, #5374, #5375, #5377; offen #5373, #5376, #5378–#5380, #5388 |
| K-27 | P4 | `tools`: `#5389`, `#5390`, `#5391`, `#5392`, `#5393`, `#5394` | `tools`: `#5395`, `#5396`, `#5397`, `#5398`, `#5401`, `#5569` | teilweise: erledigt #5389, #5391, #5392, #5396–#5398, #5401; offen #5390, #5393–#5395, #5569 |
| K-28 | P4 | `tools`: `#5570`, `#5571`, `#5572`, `#5584` | `tools`: `#5585`, `#5586`, `#5587`, `#5599` | teilweise: erledigt #5599; offen #5570–#5572, #5584–#5587 |
| K-29 | P5 | `core`: `#5602`, `#5603`, `#5607`, `#5609`, `#5612`, `#5613` | `core`: `#5616`, `#5620`; `parser`: `#5410`, `#5411`; `lsp`: `#5402`, `#5403` | teilweise: erledigt #5402, #5403, #5410, #5411, #5607, #5616, #5620; offen #5602, #5603, #5609, #5612, #5613 |
| K-30 | P5 | `lsp`: `#5404`, `#5414`, `#5418`, `#5421`; `platform`: `#5604`, `#5605` | `platform`: `#5606`, `#5608`, `#5610`, `#5611`, `#5614`, `#5615` | teilweise: erledigt #5414, #5421, #5604, #5605, #5614, #5615; offen #5404, #5418, #5606, #5608, #5610, #5611 |
| K-31 | P5 | `platform`: `#5617`, `#5618`, `#5619`, `#5621`; `tools`: `#5405`, `#5406` | `tools`: `#5407`, `#5408`, `#5409`, `#5412`, `#5413`, `#5415` | teilweise: erledigt #5406–#5409, #5412, #5413, #5621; offen #5405, #5415, #5617–#5619 |
| K-32 | P5 | `tools`: `#5416`, `#5417` | `tools`: `#5419`, `#5420` | teilweise: erledigt #5419; offen #5416, #5417, #5420 |

**Zusatzziel `#5621d` (Startbildschirm im Apple-Stil, 2026-12-19):** wird in Welle K-4 zusätzlich zu den 12 Zielen umgesetzt (Agent mit Sonnet). Konfiguration im Standalone per `.vjava`-`startup`-Block (Logo, Titel, Hintergrund, Mindestdauer, Ladebalken, Überspringen). Leitlinie: `docs/APPLE_STIL_LEITLINIE.md`; sie gilt ab jetzt im ZUSATZ jedes Agenten für neue UI-Ziele (bestehende UI bleibt unverändert).

## Sammelliste (Bibliotheks- und Werkzeugvorschläge)

- **K-1:** TeaVM >= 0.11 (Apache-2.0, JSO-Interop) für `#5435`; Headless-Chromium über Playwright for Java (Apache-2.0) oder Selenium 4 (Apache-2.0) für `#5436`–`#5439` (Browser-Download nötig); Android SDK Platform 34/35 + Emulator-Image + Gradle-Plugin `com.android.application` (Apache-2.0) für `#5440`/`#5441`; Linux-CI-Job mit Weston und Xvfb für `#5431`; Windows-Host für `#5432`; zweiter Monitor plus Schnittstelle in `core`/`graphics` für `#5430`.
- **K-2:** `#5442` iOS-AOT: GraalVM Native Image mit iOS-Target, Xcode-iOS-SDK/Simulator und Testgerät; `#5443` ANGLE (native Metal-Bibliothek, Lizenz BSD-3, Binärdistribution nötig); `#5451` `DisplayModeController` existiert samt Tests, das Kriterium verlangt Moduswechsel auf allen drei Desktop-OS (Windows/Linux-Host fehlt); `#5243` IntelliJ ≥ 2025.2 oder LSP4IJ (EPL-2.0); `#5244` VS Code, TypeScript, npm (`vscode-languageclient`, `@vscode/test-electron`); `#5447` CI-Job `platform-smoke` existiert in `.github/workflows/ci.yml`, der Beleg entsteht erst durch einen grünen Lauf auf GitHub (nach dem nächsten Push prüfen).
- **K-3:** `glslangValidator` (glslang, BSD-3/Apache-2.0) für `#5481`; Mali-Emulation (Arm Mobile Studio Offline Compiler oder Mali-Gerät) für `#5482`; Energiemessgerät oder macOS `powermetrics` mit Messprotokoll für `#5479`; x86_64-Vergleichshost für `#5498`/`#5499`; Windows-Host für `#5501`; Anbindung von `TextureBudgetPolicy` an den Textur-Loader (`#5483`).

- K-4/K-5: tree-sitter-cli 0.25.x (MIT) + Node.js + C-Compiler für #5297 (jtreesitter scheidet aus, braucht Java 22); CI-Runner-Baseline + `--strict` für #5302; Studio-Bridge-Befehlsoberfläche für #5253; echte VS-Code/IntelliJ/Neovim-Sitzungen für #5252/#5265.
- K-6–K-8: Eclipse JDT LS (EPL-2.0, #5269), glslang (BSD-3/Apache-2.0, #5270), Playwright oder Selenium (Apache-2.0) + TeaVM (#5464–#5468), Android SDK/AndroidX Test (#5471, #5472), Android-/iOS-Geräte (#5473–#5478), lwjgl-tinyfd 3.3.6 (optional, #5454), Windows-/Linux-Prüfumgebung (#5453–#5460), VS Code/IntelliJ (#5279, #5280).
- K-9–K-11: Steamworks, Game Center, Google Play Games, iCloud/Drive/Steam-Cloud-SDKs (#5492–#5497), TeaVM + Playwright (#5504), @vscode/test-electron, vscode-languageclient, @vscode/vsce (MIT), ovsx (EPL-2.0) (#5291–#5295; VS Code und Node sind lokal installiert, das `code`-Kommando nicht im Pfad), verifyPlugin + Signierung/Marketplace-Token (#5289, #5290), zweiter Rechner (#5307).
- K-12–K-15/W0: GraalVM JDK 21 (#5470, #5550), Android SDK (#5487), Java-WebSocket (MIT, #5489), lwjgl-shaderc/spvc + naga oder Tint (#5515), lwjgl-vulkan + MoltenVK (#5516), Lighthouse (#5467), 120-Hz-Display (#5539), Linux-/Windows-GL-Host (#5526, #5561).
- K-17–K-19/W1: Android-SDK mit Emulator/Gerät (#5528–#5530, #5532, #5558, #5559), Raspberry Pi 5 (#5533), QEMU-RISC-V (#5534), Windows-ARM64 (#5535), HDR-/VRR-Monitor (#5537, #5538), nativer Launcher (#5551), Wine/Gamescope (#5554, #5555), japicmp (#5345), maven-plugin-api und mvn (#5347), nvim-lspconfig (#5350), echtes Safari (#5463–#5468).
- K-16/K-20/K-22/K-23/W2: Monaco (#5362, #5326), Zed/Helix/Emacs/Sublime (#5351, #5352), Vulkan-Validierungs-Layer (#5513), wasi-sdk und wasmtime (#5519), antlr4 (#5385), JSON-Schema-Validator (#5387), Valhalla-EA (#5601), wabt (#1204), WebXR-Emulator (#6065), Linux-/s390x-/32-Bit-Umgebungen (#5543, #5582, #5583).
- K-23–K-26: github-linguist (#5368), offizielle Ink-Beispielgeschichte und inklecate (#5373), Editor-Läufe (#5376, #5378, #5380), Android-TV-, tvOS- und Headset-Emulator (#5565–#5567), Windows-, Android- und iOS-Umgebungen (#5574–#5579), Playwright mit CPU-Drosselung (#5595).
- K-27–K-32: Eclipse mit LSP4E (#5394), Ren'Py SDK und inklecate (#5390), K oder Lean (#5405), truffle-api und GraalVM (#5416, #5417), naga-cli (#5602), lwjgl-vulkan (#5613), ONNX Runtime oder Core ML mit NPU (#5618), Android-Geräte und -Emulatoren (#5571, #5585–#5587, #5606), QEMU/Unikraft (#5610).
