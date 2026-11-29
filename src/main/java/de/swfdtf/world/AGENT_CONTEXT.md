# Package `de.swfdtf.world` — AGENT_CONTEXT

## Zweck des Pakets
Welt- und Navigationsbausteine (P0-Welle 14, `#4424`): vollständige Recast-Voxel-NavMesh-Pipeline in reinem Java.

- `Heightfield`: Rasterisierung von Dreiecken per Polygon-Clipping in Voxel-Spans, Markierung begehbarer Dreiecke
  über die Hangneigung, Filter (`filterLowHangingWalkableObstacles`, `filterLedgeSpans`,
  `filterWalkableLowHeightSpans`).
- `CompactHeightfield`: offene Spans mit 4-Nachbarschaft, Erosion um den Agentenradius, Distanzfeld (Chamfer 2/3 +
  Boxfilter), Watershed-Regionen (Level-Stacks, Expand/Flood wie Recast) und Entfernen zu kleiner Regionen.
- `ContourSet`: Konturverfolgung je Region, Douglas-Peucker-Vereinfachung, Unterteilung langer Wandkanten,
  Entfernen degenerierter Segmente, Einfügen von Löchern in die Außenkontur.
- `PolyMesh`: Ear-Clipping-Triangulierung, gieriges Verschmelzen zu konvexen Polygonen, Vertex-Schweißen,
  Kanten-Nachbarschaften, deterministischer FNV-1a-`hash()`.
- `NavMeshBuilder.build` verkettet alle Stufen; `NavMeshConfig` hält die Parameter.

**Vereinfachungen gegenüber Recast:** keine Tiles/Border-Regionen, keine Verschmelzung kleiner Regionen
(`mergeRegionArea`) — zu kleine Regionen werden nur entfernt; kein Detail-Mesh (`rcPolyMeshDetail`), keine
Flächentypen außer begehbar/nicht begehbar, keine Pfadsuche/Navigation-Query.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Paketabhängigkeiten (nur `java.base`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `NavMeshConfig` | `record` | Pipeline-Parameter (Zellgröße/-höhe, Neigung, Höhe, Stufe, Radius, Regionsgröße, Kantenlänge, Fehler, Ecken); `humanoid()`. |
| `Heightfield` | `final class` | Voxel-Spans je Spalte, Rasterisierung und Filter. |
| `CompactHeightfield` | `final class` | Offene Spans, Erosion, Distanzfeld, Watershed-Regionen. |
| `ContourSet` | `final class` | Vereinfachte Regionskonturen inkl. Lochverschmelzung. |
| `PolyMesh` | `final class` | Konvexes Polygon-Mesh mit Nachbarschaften und Hash. |
| `NavMeshBuilder` | `final class` | Gesamte Pipeline `build(verts, tris, config)`. |

## Öffentliche API-Signaturen

### `NavMeshBuilder`
```java
public static PolyMesh build(float[] verts, int[] tris, NavMeshConfig config)
```

### `NavMeshConfig`
```java
public record NavMeshConfig(float cellSize, float cellHeight, float walkableSlopeDegrees, int walkableHeight,
                            int walkableClimb, int walkableRadius, int minRegionArea, int maxEdgeLength,
                            float maxSimplificationError, int maxVertsPerPoly)
public static NavMeshConfig humanoid()
```

### `Heightfield`
```java
public static final int NULL_AREA, WALKABLE_AREA, MAX_HEIGHT
public Heightfield(int width, int height, float[] bmin, float[] bmax, float cs, float ch)
public int width(); public int height(); public int spanCount()
public void addSpan(int x, int z, int spanMin, int spanMax, int spanArea, int flagMergeThr)
public void rasterizeTriangles(float[] verts, int[] tris, float walkableSlopeDeg, int flagMergeThr)
public void filterLowHangingWalkableObstacles(int walkableClimb)
public void filterLedgeSpans(int walkableHeight, int walkableClimb)
public void filterWalkableLowHeightSpans(int walkableHeight)
```

### `CompactHeightfield`
```java
public static final int NOT_CONNECTED
public CompactHeightfield(Heightfield hf, int walkableHeight, int walkableClimb)
public int spanCount(); public int maxDistance(); public int regionCount()
public void erodeWalkableArea(int radius)
public void buildDistanceField()
public void buildRegions(int minRegionArea)
```

### `ContourSet`
```java
public ContourSet(CompactHeightfield chf, float maxError, int maxEdgeLength)
public int size(); public int[] contour(int index); public int region(int index)
```

### `PolyMesh`
```java
public static final int NULL_INDEX
public PolyMesh(ContourSet contours, int maxVertsPerPoly, float[] bmin, float cs, float ch)
public int vertexCount(); public int polygonCount(); public int maxVertsPerPoly()
public int[] polygon(int poly); public int[] neighbors(int poly); public int region(int poly)
public int[] vertexCell(int vertex); public float[] vertexWorld(int vertex)
public boolean allPolygonsConvex()
public long hash()
```

## Architektur-Hinweise
- **Plattformunabhängiger Determinismus**: Rasterisierung nutzt nur IEEE-754-Grundrechenarten (`+ - * /`, `sqrt`,
  `floor`/`ceil`) in fester Reihenfolge und `StrictMath.cos` für den Neigungsschwellwert; ab dem Heightfield ist die
  Pipeline rein ganzzahlig, Hash-Maps werden nur für Lookups (nie für Iterationsreihenfolgen) verwendet. Der
  Golden-Hash des 256×256-m-Testlevels steht in `NavMeshPipelineTest.GOLDEN_HASH` (ermittelt auf macOS ARM64; die
  Linux-Gegenprobe erfolgt über die CI).
