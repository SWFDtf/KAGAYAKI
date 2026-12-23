# Package `de.swfdtf.web.gpu` — AGENT_CONTEXT

WebGPU-Exporte (`#1611`, `#3819`). Laufzeit ist JavaScript/WGSL unter `resources/de/swfdtf/web/gpu`.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `WebGpuRenderBackend` (+ `Plan`, `Pass`) | `final class` / `record` | `PostFxComposer`-Graph → WGSL-Pässe (und GLSL-Referenz); Effekte nach Passname (`blur`, `combine`, …). |
| `GlPostFxReference` | `final class` | Desktop-OpenGL-3.3-Referenz als eigener Prozess. |
| `WebGpuPhysicsExport` (+ `Scene`) | `final class` / `record` | XPBD-Tuch mit Compute-Shadern; keine `.vjava`-Übersetzung. |
| `WebGpuSupport` | `final class` (paketintern) | Chromium (`--enable-unsafe-webgpu`) und WebKit; Firefox headless ohne Adapter. |
| `WebGpuPostFxBrowserTest` / `WebGpuSoftBodyBrowserTest` | Test | ±2 LSB gegen Desktop-GL; 10 000 Partikel bei 60 FPS. |

## WebGPU-Rendergerät (`#5514`)

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `WebGpuRenderDevice` | `final class` | `core.RenderDevice` auf WebGPU: WGSL, Bind-Group-Layout, Pipeline je `RenderBlendMode`, nur `RGBA8`. |
| `WebGpuParityBrowserTest` | Test | Referenzszene gegen `Gl33RenderDevice` in Chromium (`--enable-unsafe-webgpu`) und WebKit. |
