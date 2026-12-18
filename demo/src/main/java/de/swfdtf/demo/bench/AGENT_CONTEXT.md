# Package `de.swfdtf.demo.bench` — AGENT_CONTEXT

## Zweck
Benchmark-Showcase-Szenen (`ShowcaseBenchmarkSuite.ShowcaseScene`) der Schneewittchen-Demo (P1-Welle 57). Jede Szene
läuft headless als CPU-Referenz in der Suite und mit einem GL-Backend auf echter GPU (Tests:
`demo/src/gpuTest/java`, Task `./gradlew -p demo gpuTest`, lokal auf Apple M3 / OpenGL 4.1, auf CI übersprungen).

## Typen
| Typ | Art | Aufgabe |
| :--- | :--- | :--- |
| `BenchSpriteInstancing` | `final class` | `#3047` „10.000-Glühwürmchen-Sturm“: 10.000 additiv geblendete Sprites mit Sinus-Bewegung; CPU-Referenz `centre`; `Backend`-Schnittstelle. |
| `InstancedSpriteRenderer` | `final class` | GL-3.3-Backend: statische Instanzdaten, Bewegung im Vertex-Shader, genau 1 `glDrawArraysInstanced` je Frame, `RGBA8`-FBO. |
| `BenchDynamicLighting2D` | `final class` | `#3048` „Schattenhöhle der Zwerge“: 64 dynamische Lichter, Normal-/Albedo-Textur, 20 Schattenwurf-Polygone; Pässe `light_culling`, `shadow_map`, `lighting`; `Backend`, `PassSink`, `CpuReferenceBackend`. |
| `LightCulling2D` | `final class` | CPU-Referenz des Kachel-Cullings (64-Bit-Maske je 32-Pixel-Kachel). |
| `ShadowMap2D` | `final class` | CPU-Referenz der 1D-Winkel-Schattenkarte (Strahl-Segment-Schnitt). |
| `DynamicLighting2DRenderer` | `final class` | GL-3.3-Backend ohne Compute: 3 Fullscreen-Pässe, getrennte GPU-Zeit je Pass per `GL_TIME_ELAPSED`, `RG32UI`-Kachelmasken, `R32F`-Schattenkarte, Normal-Map-Beleuchtung. |
| `BenchScriptCoroutineSwarm` | `final class` | `#3049` „1.000-Agenten-Coroutinen“: lädt `npc_swarm.vjava` (Ressource), spawnt 1.000 NPC-`async def` + Hub + Alarmglocke im `CoroutineScheduler`; Java-Spiegel der Skriptformeln. |
| `GlSupport` | package-private | Shader-Compile/Link und GL-Fehlerprüfung. |

## Regeln
- Pass-Dauern werden über `GpuProbe.passNanos` gemeldet und stehen im Report unter `gpuPassMs` getrennt je Pass.
- Die Szenen nutzen keine Compute-Shader (macOS bietet nur OpenGL 4.1); die GPU-Tests vergleichen jede GL-Stufe mit der CPU-Referenz.
- NPC-Skript `src/main/resources/de/swfdtf/demo/bench/npc_swarm.vjava` (vJava-Kernsprache, kein Host-Aufruf, keine Arrays).
