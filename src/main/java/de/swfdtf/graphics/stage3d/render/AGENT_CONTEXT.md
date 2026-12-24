# AGENT_CONTEXT — `de.swfdtf.graphics.stage3d.render`

Zeichnet `Stage3D` gegen `Gl3`. Eigene Ziele mit Tiefenpuffer, danach Ausgabe in das gebundene Ziel; der GL-Zustand
bleibt. Gierwinkel und Drehungen rechtsdrehend (positiver Gierwinkel blickt nach links), Objektdrehung Y, X, Z.
`textureRepeat` gilt je Welteinheit; `position` ist der Fusspunkt. Ohne aktive Buehne entsteht kein GL-Objekt.

## Enthaltene Typen

| Typ | Art | Aufgabe |
| :-- | :-- | :-- |
| `package-info` | Paketdoku | Javadoc des Pakets |
| `Stage3DRenderer` | `final class` | Schatten, Himmel, Objekte, Bloom; `dispose()` gibt alles frei |
| `Stage3DBackdrop` | `final class` | Buehne als `RenderPipeline2D.Backdrop`, Renderer erst bei Bedarf |
| `ProjectStage3DAssets` | `final class` | Assets aus Projektordner oder `ResourceProvider` |
| `StageResources` (+ `Mesh`, `Part`) | `final class` / `record` | paketintern: Netze, Texturen, glTF und OBJ auf der GPU |
| `StageGeometry` (+ `Data`) | `final class` / `record` | paketintern: Grundformen mit UVs in Metern |
| `StageShaders` | `final class` | paketintern: GLSL, gueltig als 330 core und 300 es |

## Öffentliche API-Signaturen

### `Stage3DRenderer`

`Stage3DRenderer(Gl3 gl, Stage3DAssets assets, Consumer<String> warnings)`, `void render(Stage3D stage)`,
`void dispose()`.

### `Stage3DBackdrop`

`boolean active()`, `void draw()`, `boolean started()`, `void dispose()`.

## Abhängigkeiten

- `de.swfdtf.core`: `ResourceProvider`.
- `de.swfdtf.graphics`: `GltfImporter`, `GltfModel`, `Mesh3D`, `Material3D`, `TextureManager`, `RenderPipeline2D`.
- `de.swfdtf.graphics.stage3d`: `Stage3D`, `Object3D`, `Gl3`, `Stage3DAssets`, `Stage3DBuiltins`.
