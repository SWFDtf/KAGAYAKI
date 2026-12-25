# `de.swfdtf.web.stage2d` – 2D im Browser (Source-Set `web`)

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `Stage2DView` | `final class` | DOM-Bühne aus dem `SceneController`: Hintergrund, Figuren, Übergänge, 2D-Bewegung, Sprechblasen; ruht bei aktiver 3D-Bühne. |
| `ScreenBoard` | `final class` | Projekt-Screens (HUD, `overlay_screen`, modale Fenster), `key`-Bindungen, Erfolge; Ziel des `ScreenManager`-Ersatzes. |
| `GameMenu` | `final class` | Start-, Pausen- und Speichermenü (Schnellspeicher, Slots 1 bis 6). |
| `Stage2dBrowserTest` | Test | 2d-dem, 3d-dem und demo/project in drei Engines; Screenshots unter `build/web-shots/`. |

`resources/…web/stage2d/stage2d.js`: CSS, Skalierung, Tasten, Gamepad-Stick und Touch-Joystick (`window.kagayaki2d`).
