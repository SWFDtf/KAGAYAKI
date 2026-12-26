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
| `Stage3DSimulation` | `final class` | Begehen: Figur, Kameras, Zonen, Klick, Touch, Debug-Flugkamera, fester Schritt. |
| `Stage3DSettings` | `record` | `world3d.*` aus dem `config:`-Block. |
| `Stage3DInput` | `record` (+ `Pointer`, `Phase`) | Geraeteunabhaengige Eingaben eines Bildes. |
| `Stage3DMeshes` | `interface` | Modelldreiecke fuer Kollision und Anklicken. |
| `Stage3DColliders` | `final class` | paketintern: Kaesten, Zylinder, Dreiecke, Strahl. |
| `Stage3DPhysics` | `final class` | paketintern: `dynamic`-Koerper. |
| `Stage3DPath` | `final class` | paketintern: A* zum Hinlaufen. |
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

### `Stage3DSimulation`
```java
public String update(float seconds, boolean walking, Stage3DInput input)
public void explore(String mode)
public void stop()
public void zone(Stage3DSnapshot.Zone zone)
public void walkTo(float x, float z)
public void setDebug(boolean value)
public Stage3DSnapshot capture(Stage3DSnapshot base)
public void restore(Stage3DSnapshot.World world)
```

Gezeichnet wird in `graphics/stage3d/render`; dieses Paket bleibt ein Blatt ausserhalb des Paketzyklus.
`Gl3.saveState()` merkt Ziel, Ausschnitt, Faehigkeiten, Blend, Tiefe, Programm, Netz und Textureinheiten 0/1.

### Ergaenzungen fuer die 3D-Demo
```java
public float[] Stage3D.screenTop(String id, float width, float height)
public String Stage3DSimulation.target()
public void Stage3DSimulation.toggleCamera()
Object3D.Shape.BILLBOARD
Stage3DInput(forward, right, up, lookYaw, lookPitch, interact, pointers, viewWidth, viewHeight, sprint, jump)
```

`Stage3DSimulation`: `void setExtraClickable(Set<String> ids)`, `List<String> takeClicked()`,
`List<String> takeEnteredZones()` (fuer `@OnClick`/`@OnZone`).
