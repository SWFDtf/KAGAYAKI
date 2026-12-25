# AGENT_CONTEXT — `de.swfdtf.web.stage3d`

3D-Bühne im Browser (TeaVM, WASM-GC und JavaScript). Braucht `build/JomlWebPlugin` (JOML ohne `sun.misc.Unsafe`).

| Typ | Art | Aufgabe |
| :-- | :-- | :-- |
| `WebStage3D` | `final class` | Bildschleife, Eingaberegeln wie `ui/Stage3DControls`, Kontextverlust, Qualitätsregler |
| `WebGl3` | `final class` | paketintern: `Gl3` auf WebGL 2 |
| `WebStage3DAssets` | `final class` | paketintern: lädt und dekodiert alles aus `game/stage3d.txt` vor dem Start |
| `Stage3DWebFiles` | `final class` | Build-Schritt: kopiert die 3D-Dateien und schreibt `game/stage3d.txt` |

Geräteseite (Leinwand, Tasten, Pointer-Lock, Finger, Gamepad, HUD): `resources/.../stage3d/stage3d.js`;
`body[data-stage]` (`walk`/`menu`/`stage`) sagt `input.js`, was ihm gerade nicht gehört.

Tests: `Stage3DBrowserTest` (mit `Stage3DTestProject`), Bilder unter `build/web-shots/3d-*.png`;
`Stage3DIntegrationBrowserTest` fährt `3d-dem` mit Startmenü, HUD, Karte und Spielständen (`int-*.png`);
`../WebStage3DSaveTest` prüft Spielstand und Rollback ohne Browser.
