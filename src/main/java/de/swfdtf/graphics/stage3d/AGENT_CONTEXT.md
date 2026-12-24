# Package `de.swfdtf.graphics.stage3d` — AGENT_CONTEXT

## Zweck des Pakets
Plattformneutrale 3D-Buehne: Zustand, Vorlagen, Uebergaenge, speicherbarer Stand und die schmale
Grafikschnittstelle. Zugriff zur Laufzeit ueber `ScriptRuntime.getStage3d()`; Sprache in `docs/3D.md`.
Blickrichtung: `(-sin yaw*cos p, sin p, -cos yaw*cos p)`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Paketabhängigkeiten (JOML, `java.util`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `Stage3D` | `final class` | Veraenderlicher Buehnenzustand: Vorlagen, Objekte, Lichter, Kamera, Umgebung. |
| `Object3D` | `record` | Vorlage aus `object3d`. |
| `Gl3` | `interface` | Grafikschnittstelle, Teilmenge von GL 3.3, GLES 3.0, WebGL 2. |
| `Stage3DAnimator` | `final class` | Uebergaenge, Zuruecksetzen, `capture`/`restore`. |
| `Stage3DSnapshot` | `record` | Stand fuer Spielstand und Rollback. |
| `Stage3DBuiltins` | `final class` | Grundkoerper, Figur `@figure`, eingebaute Raeume (Boden heisst wie der Raum), Asset-Ordner. |
| `Stage3DViews` | `final class` | Lesende Sicht fuer Skriptausdruecke (`s1.y`). |
| `Stage3DAssets` | `interface` | Dateien, dekodierte RGBA-Bilder und `changed()` fuer Hot-Reload je Plattform (+ `Image`). |
| `LwjglGl3` | `final class` | Desktop-Anbindung an `Gl3`; nur Aufrufe, die der Android-Ersatz auch hat. |
| `package-info` | Paketdoku | Javadoc des Pakets. |

## Öffentliche API-Signaturen

### `Stage3DAnimator`
```java
public void animate(String target, String property, List<Float> values, float seconds)
public void update(float seconds)
public void reset()
public Stage3DSnapshot capture()
public void restore(Stage3DSnapshot snapshot)
```

Gezeichnet wird in `graphics/stage3d/render`; dieses Paket bleibt ein Blatt ausserhalb des Paketzyklus.
`Gl3.saveState()` merkt Ziel, Ausschnitt, Faehigkeiten, Blend, Tiefe, Programm, Netz und Textureinheiten 0/1.
