# graphics/stage3d

Plattformneutrale 3D-Buehne. `Stage3D` (Zustand), `Object3D` (Vorlage aus `object3d`), `Gl3` (Grafikschnittstelle,
Teilmenge von GL 3.3, GLES 3.0, WebGL 2). Zugriff zur Laufzeit ueber `ScriptRuntime.getStage3d()`.

`Stage3DAnimator` (Uebergaenge, Zuruecksetzen, `capture`/`restore`), `Stage3DSnapshot` (Spielstand und Rollback),
`Stage3DBuiltins` (Grundkoerper, eingebaute Raeume wie `courtyard`; der Boden heisst wie der Raum),
`Stage3DViews` (lesende Sicht fuer Ausdruecke). Blickrichtung: `(sin yaw*cos p, sin p, -cos yaw*cos p)`.
