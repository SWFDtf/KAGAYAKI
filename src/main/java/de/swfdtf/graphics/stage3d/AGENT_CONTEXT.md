# AGENT_CONTEXT — `de.swfdtf.graphics.stage3d`

Plattformneutrale 3D-Buehne: Zustand und die Schnittstellen, gegen die der Renderer geschrieben ist. Zugriff zur
Laufzeit ueber `ScriptRuntime.getStage3d()`. Das Paket haengt von keinem anderen Engine-Paket ab (es soll ausserhalb
des Paketzyklus bleiben); gezeichnet wird in `graphics/stage3d/render`.

## Enthaltene Typen

| Typ | Art | Aufgabe |
| :-- | :-- | :-- |
| `Stage3D` (+ `Instance`, `PointLight`, `Sun`) | `final class` / `record` | Szenenzustand: Vorlagen, Objekte, Lichter, Kamera, Himmel, Nebel |
| `Object3D` (+ `Shape`) | `record` / `enum` | Vorlage aus `object3d` |
| `Gl3` (+ `TextureFormat`) | `interface` / `enum` | Teilmenge von GL 3.3, GLES 3.0, WebGL 2 |
| `Stage3DAssets` (+ `Image`) | `interface` / `record` | Dateien und dekodierte RGBA-Bilder je Plattform |
| `package-info` | Paketdoku | Javadoc des Pakets |
| `LwjglGl3` | `final class` | Desktop-Anbindung; nur Aufrufe, die der Android-Ersatz auch hat |

## Öffentliche API-Signaturen

### `Gl3`

`Runnable saveState()` merkt Ziel, Ausschnitt, Faehigkeiten, Blend, Tiefe, Programm, Netz und Textureinheiten 0/1.

### `Stage3DAssets`

`byte[] bytes(String path)`, `Image decode(byte[] encoded, String name)`, `default Image image(String path)`.

## Abhängigkeiten

- Keine internen Pakete.
