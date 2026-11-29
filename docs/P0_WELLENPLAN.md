# P0-Wellenplan (Ausbau v2.x–v3.x)

Umsetzung der 157 offenen `[P0]`-Ziele aus [`ZIELE.md`](../ZIELE.md) in Wellen zu je einem 6er-Block,
geordnet nach Abhängigkeiten (Fundamente zuerst).

**Leitplanken (per `/grill-me` am 2026-11-28 festgelegt):**
- Reines Java 21; native/externe Technik (Vulkan, HarfBuzz, OpenXR, Zstd, Jazzer, PITest, HID …) als SPI mit
  headless Referenz-Implementierung — **keine neuen Abhängigkeiten**.
- Neue Pakete (`ecs`, `physics`, `world`, `gameplay`, `narrative`, `ai`, `vfx`, `net`, `lsp`, `platform`, `assets`,
  `liveops`, `xr`) als echte Pakete unter `src/main/java/de/swfdtf/` mit eigener `AGENT_CONTEXT.md`.
- Pro Welle: Implementierung + Tests, volle Verifikation `./gradlew check javadoc test e2eTest`, Ziele auf `[x]`,
  `ZIELE.md`-Kopfzählung, `docs/CHANGELOG_DEV.md`, betroffene `AGENT_CONTEXT.md`, ein Commit.

| Welle | Ziele | Thema | Status |
| ---: | :--- | :--- | :--- |
| 1 | `#3422`–`#3427` | ECS, Job-System, Arena-Speicher | erledigt (5/6 — `#3423` offen: <1,2 ms für 1 Mio. Entities single-threaded nicht erreicht, ≈1,9 ms) |
| 2 | `#3622`–`#3627` | Physik-Kern (Fixed-Step, Broadphase, GJK/EPA, Solver) | erledigt (5/6 — `#3625` offen: Turm sackt beim Spawn ca. 108 mm durch, < 2 mm erst nach Einschwingphase) |
| 3 | `#2222`–`#2227` | State-Container, HAMT, Merkle-DAG, Merge, Krypto, FrameClock | erledigt |
| 4 | `#5622`–`#5627` | Asset-Datenbank, GUIDs, Importer, Abhängigkeitsgraph | erledigt |
| 5 | `#5422`–`#5427` | Plattform-SPI, RenderDevice, VFS, FrameDriver | erledigt (6/6 — RenderDevices headless per Software-Rasterizer, `buildTarget` erzeugt nur Build-Plan, `EngineApplication` noch nicht auf `FrameDriver` umgestellt) |
| 6 | `#1022`–`#1027` | vJava-Typsystem, ADTs, Module, Coroutines, Bytecode | erledigt (5/6 — `#1027` offen: Linux-x64-Gegenprobe des Golden-Hash fehlt (nur macOS ARM64 gelaufen); Bytecode nur für die skalare Teilsprache, Verifikation per HotSpot-Verifier statt `ClassFile.verify` (Java 21); Coroutines allokationsarm, nicht allokationsfrei) |
| 7 | `#5222`–`#5227` | LSP, CST-Parser, inkrementelles Reparsing, KIR | erledigt (6/6 — LSP ohne LSP4J auf Gson-Basis; Tree-sitter-Grammatik generiert, externer Scanner nicht enthalten; KIR nur für die skalare Teilsprache) |
| 8 | `#2422`–`#2427` | Input-Layer, Input-Ringpuffer, HID-/Touch-/IMU-SPI | erledigt (5/6 — `#2427` offen: E2E deckt nur Hauptmenü + 1 Arena-Szene ab, nicht alle Menüs/Szenen, ohne „Beenden“; `on_interact` noch nicht an `E` gebunden; HID/IMU nur simuliert, `PointerFrameStream` nicht an GLFW angebunden) |
| 9 | `#1822`–`#1827` | Flexbox/Grid, Signals, virtuelle Listen, Accessibility | erledigt (4/6 — `#1822` offen: Flexbox-Tests sind 120 handgerechnete Fälle zu WPT-Themen, keine wörtlich portierten WPT-Assertions; `#1827` offen: OS-Screenreader-Backends nur als headless Referenz-SPI ohne JNI/FFM, keine Tests gegen echtes VoiceOver/NVDA/Orca; `#1822`-Assertions WPT-nachgebildet statt wörtlich portiert; `#1825` misst nur den UI-Anteil ohne GPU-Rendering) |
| 9b | `#3423`, `#3625`, `#1027`, `#2427`, `#1822` | Restziele der Wellen 1, 2, 6, 8, 9 | `#3423` offen (Ziel verlangt Off-Heap-Chunks; <1,2 ms nur über neue Heap-`float[]`-Spalten: bester Lauf 0,80–0,94 ms, 0 Byte; Off-Heap-Pfad weiter ≈1,9 ms) · `#3625` erfüllt (Spawn-Warmstart, Drift ab Spawn ≈0 mm) · `#1027` erfüllt (Golden-Hash auf GitHub Actions ubuntu-latest x64 grün, Run 46270102683) · `#2427` erfüllt (alle Standard-Menüs inkl. „Beenden“, alle Arena-Szenen der E2E-Fixtures, Vorlagen und Demo nur über den Bus; headless lösen einige Arenen wegen 600×960-Platzhalter-Hitboxen sofort aus) · `#1822` erfüllt (120 wörtlich portierte WPT-`align-content`-Assertions) · `#1827` zurückgestellt |
| 10 | `#2622`–`#2627` | Shaping, ICU-MessageFormat, BiDi, MSDF, Subsetting, XLIFF | erledigt (4/6 — `#2623` offen: Abgleich gegen unabhängige CLDR-Referenz statt ICU4J-Referenzausgaben; `#2624` erfüllt (nachgeholt): offizielle Unicode-18-Dateien BidiTest.txt 770.241/770.241 und BidiCharacterTest.txt 91.707/91.707 bestanden; `#2625` offen: GPU-Zeit headless nicht messbar, Ring „O“ 4,8 % Abdeckungsfehler in strenger Lesart; `#2622` Shaping-Referenz in reinem Java, HarfBuzz nur SPI, Erwartungswerte nicht gegen libharfbuzz geprüft; `#2626` mit prozeduraler CJK-Schrift (Demo bündelt keine), noch nicht in StandaloneBuilder) |
| 11 | `#2022`–`#2027` | Audio-Graph, Stem-Clock, Bus-Matrix, DSP-DSL, LUFS | erledigt (5/6 — `#2023` offen: 8 Stems nur prozedural statt OGG/Opus, 30 min nur Positions-Simulation; `#2022` Lasttest im Freewheel mit Deadline-Underruns, kein OpenAL-Sink; `#2024` noch nicht in AudioEngine/Skriptbefehl; `#2025` CST-/TextMate-Grammatik kennt Audio-DSL noch nicht; `#2027` EBU-3341-Fälle 1–6, 9 prozedural, 7/8 und True-Peak-Suite nicht wörtlich) |
| 12 | `#4222`–`#4227` | Narrative-IR, Beziehungsgraph, Barks, Stage-Director | erledigt (6/6 — `#4225` `@stage` per eigenständigem Parser, noch nicht in `VJavaParser`/`ScriptRuntime`/`SceneController`; `#4226` noch nicht an `ScriptRuntime`-Menüs gekoppelt; `#4227` Codex/Evidence per externer Deklaration, ohne LSP-Anbindung) |
| 13 | `#4022`–`#4027` | Stats, Items, Inventar, Combat, Quests, Ökonomie | erledigt (6/6 — `#4025` Modusgleichheit der Gesamtergebnisse nur bei gleicher Zugreihenfolge (gleiche Geschwindigkeiten), sonst je Modus deterministisch; `#4026` Quest-Textformat eigenständig, keine vJava-Syntax/UI; Gameplay-Systeme noch nicht an Skriptbefehle/ECS/UI angebunden) |
| 14 | `#4422`–`#4427` | Behavior-Tree, Blackboard, NavMesh, GOAP, Seeds, ORCA | erledigt (5/6 — `#4424` erfüllt (nachgeholt): Golden-Hash der NavMesh-Pipeline auf Linux x64 per CI bestätigt (Run zu 0df6dfe); `#4426` offen: PractRand nicht ausführbar, eigene Statistik-Batterie über 1 GB; `#4425` 0,2 ms hart nur für Rückwärtssuche geprüft (vorwärts ≈ 0,16 ms); `#4427` ohne statische Hindernisse, Szenario mit verzahnten Bahnen) |
| 15 | `#3822`–`#3827` | WorldPartition, Floating-Origin, Tilemaps, Terrain, Editor | erledigt (5/6 — `#3825` offen: nur CPU-Referenz des Morph-Shaders geprüft, kein RenderDoc-/echter Shader-Test, GL-Pfad nicht in RenderPipeline3D; `#3822` Frame-Drops als Main-Thread-Arbeit ohne Rendering gemessen; `#3823` ECS/Scene3D/Partikel nur per Adapter; `#3826` Portale nur Translation, Stencil nur als Renderplan; `#3827` Editor-Logik headless, nicht im Studio) |
| 16 | `#1422`–`#1427` | 2D-Render-Graph, Deferred-2D, GI, Batching, SDF | erledigt (3/6 — `#1423` offen: MRT nur als CPU-Referenz, kein echter GL-FBO-Test; `#1424` offen: <2,5 ms GPU-Zeit headless nicht messbar (CPU-Referenz gegen Brute-Force stimmt); `#1425` offen: ≥120 FPS nur als CPU-Budget belegt, kein GL-4.6-Backend; `#1426` erfüllt (nachgeholt): CLI-Validator Exit 0 auf macOS lokal sowie Linux und Windows in CI (Run zu f10d111); GL-Pfad nirgends in RenderPipeline2D verdrahtet) |
| 17 | `#1622`–`#1627` | 3D-Render-Graph, Snapshot, Forward+, Reversed-Z, CSM, Kamera | erledigt (3/6 — `#1624` offen: < 4 ms auf GPU headless nicht messbar (CPU-Referenz bitidentisch zur Brute-Force-Ausleuchtung); `#1625` offen: 0 Z-Fighting-Pixel nur mit CPU-Referenz der Tiefenpipeline belegt, kein echter GL-Tiefenpuffer; `#1627` offen bis Linux-Gegenprobe des Golden-Hash per CI (nur macOS ARM64); `#1626` Kantenvarianz über Weltstichproben der CPU-Referenz; nichts davon in `RenderPipeline3D` verdrahtet) |
| 18 | `#4622`–`#4627` | Vulkan-Backend-SPI, Bindless, Timeline, Allokator | offen |
| 19 | `#4822`–`#4827` | Pose-Buffer, Anim-Graph, Clip-Codec, VFX-Laufzeit | offen |
| 20 | `#5022`–`#5027` | Transport, deterministische Welt, Rollback-Netcode | offen |
| 21 | `#2822`–`#2827` | Plugin-Isolation, `.vpak` v3, Resolver, Delta-Patches | offen |
| 22 | `#3222`–`#3227` | Architektur-Fitness, Fuzzing, SBOM, Signaturen, Bild-Regression | offen |
| 23 | `#1222`–`#1227` | Docking, Multi-Monitor, Piece-Table, Time-Travel, Git-Kern | offen |
| 24 | `#3022`–`#3027` | Template-Manifest v2, Template-Bots, Genre-Kernel, Benchmarks | offen |
| 25 | `#5822`–`#5827` | Consent, Telemetrie, Crash-Reporter, Mods, Remote-Config | offen |
| 26 | `#6022`–`#6027` | KI-Provider, XR-Session/Stereo, Provenance, EngineKernel, RFC | offen |
| 27 | `#6222` | Gesamtdokumentation (Capstone, ganz zuletzt nach allen v2/v3-Zielen) | zurückgestellt |
