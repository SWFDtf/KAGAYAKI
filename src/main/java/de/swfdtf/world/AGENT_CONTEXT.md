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

P0-Welle 15 (`#3822`–`#3824`, `#3826`) ergänzt die Weltstruktur:

- **WorldPartition (`#3822`)**: `WorldPartitionGrid` (2D/3D-Zellenraster aus `WorldGridCell`s mit deklarierten
  Asset-Abhängigkeiten) und `WorldStreamingScheduler` — Laden auf virtuellen Threads (oder übergebenem `Executor`,
  Adapter auf `assets.AssetIoScheduler`), gemeinsame Abhängigkeiten je Schlüssel einmal geladen und referenzgezählt,
  Zellnutzlast erst nach ihren Abhängigkeiten, Aktivierung im Hauptthread in kleinen Schritten bis zum Frame-Budget,
  Entladen mit Hysterese.
- **Floating Origin (`#3823`)**: `OriginShiftManager` führt den Weltursprung als JOML-`Vector3d`, verschiebt ihn
  (ganzzahlig quantisiert) ab 4096 Einheiten Fokusabstand und rebased alle `OriginRebasable`s; `OriginRebasers`
  liefert Adapter für `Vector3d`-Positionen, `float`-Partikelpuffer, `Matrix4f`-Render-Matrizen und
  `physics.PhysicsWorld` (`shiftOrigin`).
- **Tilemaps (`#3824`)**: `TileChunk16x16` (`short[256]`-IDs, Flags `FLIP_X`/`FLIP_Y`/`ROT_90` als lazy
  `byte[256]`, Dirty-Flag), `TileLayer` (Chunks erst beim ersten Schreiben, Dirty-Liste, `rebuildDirty`, Regionen
  lesen/schreiben, Inhalts-Hash) und `TileLayerStack` (geordnete Ebenen).
- **Portale (`#3826`)**: `PortalGraph` mit `WorldSpace`s (Exterior/Interior) und bidirektionalen `WorldPortal`s
  (Rechteck, reine Translation zwischen den Räumen), Entity-Transfer (`PortalTraveler`: ID, Objekt und
  Geschwindigkeit bleiben erhalten), rekursive Portal-Sichtbarkeit mit `PortalFrustum`-Verengung und `PortalView`s
  (Stencil-Referenz, Clip-Polygon, Portalpfad).

**Vereinfachungen gegenüber Recast:** keine Tiles/Border-Regionen, keine Verschmelzung kleiner Regionen
(`mergeRegionArea`) — zu kleine Regionen werden nur entfernt; kein Detail-Mesh (`rcPolyMeshDetail`), keine
Flächentypen außer begehbar/nicht begehbar, keine Pfadsuche/Navigation-Query.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.math` (`Vec3` in Portalen, `OriginRebasers`)
- `de.swfdtf.physics` (`PhysicsWorld` in `OriginRebasers`)
- `de.swfdtf.assets` (`AssetIoScheduler` in `WorldStreamingScheduler.assetIoDependencies`)
- Externe Bibliotheken: JOML (`Vector3d`, `Vector3f`, `Matrix4f`) in `OriginShiftManager`/`OriginRebasers`.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `NavMeshConfig` | `record` | Pipeline-Parameter (Zellgröße/-höhe, Neigung, Höhe, Stufe, Radius, Regionsgröße, Kantenlänge, Fehler, Ecken); `humanoid()`. |
| `Heightfield` | `final class` | Voxel-Spans je Spalte, Rasterisierung und Filter. |
| `CompactHeightfield` | `final class` | Offene Spans, Erosion, Distanzfeld, Watershed-Regionen. |
| `ContourSet` | `final class` | Vereinfachte Regionskonturen inkl. Lochverschmelzung. |
| `PolyMesh` | `final class` | Konvexes Polygon-Mesh mit Nachbarschaften und Hash. |
| `NavMeshBuilder` | `final class` | Gesamte Pipeline `build(verts, tris, config)`. |
| `WorldGridCell` | `final class` | Rasterzelle: Koordinate, Box, Abhängigkeiten, Streaming-Zustand (`#3822`). |
| `WorldGridCell.State` | `enum` | `UNLOADED`, `LOADING`, `LOADED`, `ACTIVATING`, `ACTIVE`, `FAILED`. |
| `WorldPartitionGrid` | `final class` | 2D/3D-Zellenraster mit Radiusabfrage (`#3822`). |
| `WorldStreamingScheduler` | `final class` | Asynchroner Streaming-Scheduler mit Frame-Budget (`#3822`). |
| `WorldStreamingScheduler.DependencyLoader` / `WorldStreamingScheduler.CellLoader` / `WorldStreamingScheduler.CellActivator` / `WorldStreamingScheduler.ActivationTask` / `WorldStreamingScheduler.CellUnloader` | `@FunctionalInterface` | Lade-, Aktivierungs- und Entlade-Rückrufe. |
| `OriginRebasable` | `@FunctionalInterface` | Teilnehmer am Origin-Shift (`#3823`). |
| `OriginShiftManager` | `final class` | Floating-Origin mit `Vector3d`-Ursprung, Schwelle 4096, quantisiertem Shift (`#3823`). |
| `OriginRebasers` | `final class` | Adapter für Positionen, Partikel, Matrizen, Physikwelt (`#3823`). |
| `TileChunk16x16` | `final class` | 16×16-Chunk mit `short`-IDs, lazy Flags, Dirty-Flag (`#3824`). |
| `TileLayer` | `final class` | Tilemap-Ebene mit lazy Chunks und Dirty-Liste (`#3824`). |
| `TileLayer.ChunkRebuilder` | `@FunctionalInterface` | Rückruf für inkrementellen Chunk-Neuaufbau. |
| `TileLayerStack` | `final class` | Geordneter Ebenenstapel (`#3824`). |
| `TileLayerStack.LayerChunkRebuilder` | `@FunctionalInterface` | Neuaufbau-Rückruf mit Ebenenindex. |
| `BlobAutoTiler` | `final class` | `#3828`: 8-Nachbarn-Bitmaske mit Eck-Validierung → 47 kanonische Blob-Tile-Indizes (`tileIndex`, `canonicalMask`, `neighborMask`, `resolve` für Raster/`TileLayer`). |
| `BlobAutoTiler.CellTest` | `@FunctionalInterface` | Terrain-Test einer Zelle. |
| `WangTileSolver` | `final class` | `#3829`: Wang-Kanten-/Ecken-Solver, gewichtete Ziehung, Rückverfolgung, deterministischer `SplitMix64`-Seed. |
| `WangTileSolver.Tile` / `WangTileSolver.Mode` | `record` / `enum` | Kachel mit vier Farben und Gewicht; `EDGE` (N,O,S,W) / `CORNER` (NO,SO,SW,NW). |
| `TileProjection` | `final class` | `#3830`: Orthogonal, Isometrisch (2:1), Staggered-Isometrisch, Hex Pointy/Flat; `tileToWorld` (Mittelpunkt), `worldToTile` (Picking). |
| `TileProjection.TilePos` / `TileProjection.WorldPos` / `TileProjection.Mode` | `record` / `record` / `enum` | Kachel-/Weltkoordinate, Projektionsmodus. |
| `CollisionContourExtractor` | `final class` | `#3832`: Marching Squares über das Kachel-Eckgitter, Schleifen, Douglas-Peucker; `extract`, `extractChunk` → `Polygon` (Eckpunkte, Loch-Flag, Abweichung). |
| `CollisionContourExtractor.Polygon` / `CollisionContourExtractor.SolidTest` | `record` / `@FunctionalInterface` | Konturpolygon in Tile-Einheiten; Solid-Test einer Kachel. |
| `WorldSpace` | `record` | Raum im Portal-Graphen (`#3826`). |
| `WorldSpace.Kind` | `enum` | `EXTERIOR`, `INTERIOR`. |
| `WorldPortal` | `final class` | Bidirektionales Rechteck-Portal zwischen zwei Räumen (`#3826`). |
| `PortalTraveler` | `final class` | Bewegte Entity mit stabiler ID (`#3826`). |
| `PortalFrustum` | `final class` | Konvexes Sichtvolumen, Polygon-Clipping, Verengung durch Portale (`#3826`). |
| `PortalFrustum.Plane` | `record` | Halbraum `n·p + d >= 0`. |
| `PortalView` | `record` | Eintrag des Portal-Renderplans (Raum, Tiefe, Stencil-Ref, Frustum, Clip-Polygon) (`#3826`). |
| `HpaStarPathfinder` | `final class` | `#4435`: HPA*-Cluster-Graph (64er-Cluster, Portale, parallele Intra-Cluster-Dijkstra), `findPath`, `findPathFlat` (Referenz-A*). |
| `HpaStarPathfinder.PathResult` | `record` | Zellpfad, Kosten (10/14), expandierte Knoten. |
| `OffMeshLink` | `record` | `#4436`: Sprung/Leiter/Seilrutsche/Tür, gerichtet oder bidirektional, Fähigkeitsmaske (`CAN_JUMP` …), Zusatzkosten. |
| `OffMeshLink.Kind` | `enum` | `JUMP`, `LADDER`, `ZIPLINE`, `DOOR`. |
| `NavMeshLinkRouter` | `final class` | `#4436`: A* über Polygonschwerpunkte plus Off-Mesh-Links mit Agenten-Flags (`findPath`, `nearestPolygon`). |
| `NavMeshLinkRouter.Path` | `record` | Polygonfolge, genutzte Links, Kosten. |
| `NavMeshTileRebaker` | `final class` | `#4437`: asynchrones Rebake von 32-m-Kacheln auf Worker-Executor, `volatile`-Doppelpuffer-Swap, verwirft überholte Aufträge. |
| `NavMeshTileRebaker.TileGeometry` / `NavMeshTileRebaker.GeometrySource` / `NavMeshTileRebaker.Result` | `record` / `@FunctionalInterface` / `record` | Kachelgeometrie, Geometriequelle, Rebake-Ergebnis mit Worker-Nanosekunden. |
| `WfcTileSet` | `final class` | `#4443`: Gewichte + Adjazenzbitmasken je Richtung (2D/3D). |
| `WfcSolver` | `final class` | `#4443`: WFC mit Entropie-Min-Heap, Propagation, Trail-Backtracking, SplitMix64-Seed. |
| `WfcSolver.Result` | `record` | Gelöst-Flag, Kachelindizes, Backtracks. |
| `WfcTile` / `WfcTile.Symmetry` | `record` / `enum` | `#4444`: Basiskachel mit Sockel-Tags; `NONE`, `ROTATE`, `D4`. |
| `WfcSocketRules` | `final class` | `#4444`: D4-Ableitung, `buildTileSet`, Validator (`KAG-WFC-001/004/005/006`), JSON-Laden, `validateTree` (Build-Schritt per Test in `check`). |
| `WfcSocketRules.Diagnostic` | `record` | Diagnosecode, Kachel, Meldung. |
| `BspDungeonGenerator` | `final class` | `#4445`: BSP-Räume, MST-Korridore plus Schleifen. |
| `BspDungeonGenerator.Config` / `Room` / `Dungeon` | `record` | Parameter, Raum, Ergebnis. |
| `CaveGenerator` | `final class` | `#4446`: 4-5-Zellautomat, Kavernen-Clustering, kürzeste Tunnel; genau eine Komponente. |
| `CaveGenerator.Config` / `CaveGenerator.Cave` | `record` | Parameter, Ergebnis. |
| `BiomeClimateMap` | `final class` | `#4451`: verzerrte Voronoi-Regionen + Klimakurven, stetige Biom-Mischgewichte (Summe 1). |
| `BiomeClimateMap.Biome` | `enum` | Whittaker-Prototypen (9 Biome). |
| `PortalGraph` | `final class` | Portal-Graph mit Transfer (`step`) und Sichtbarkeit (`visibleSpaces`) (`#3826`). |
| `TerrainColliderGenerator` | `final class` | `#3838`: Chunk-Heightfield-Kollider (`HeightfieldShape`) aus `graphics.TerrainHeightmap`, asynchroner Aufbau auf `Executor`, Körperanlage im Physik-Thread (`integrate`), Nachziehen bei `setVerticalScale`/`heightsChanged` (Generationszähler), gleiche Diagonale wie das CDLOD-Mesh. |
| `HlodProxyBuilder` | `final class` | `#3840`: Baken einer World-Cell zu einem Proxy-Mesh (Shelf-Atlas, Quadric-Error-Vereinfachung je Instanz) – `build`, `drawCalls(instances, distance, switchDistance)`. |
| `HlodProxyBuilder.Texture` / `SourceMesh` / `Instance` / `Proxy` | `record`s | Textur, Quell-Mesh, platzierte Instanz, Ergebnis (`triangleCount`, `triangleRatio`, `drawCalls` = 1). |
| `AstronomyCycle` | `final class` | `#3842`: Sonnen-/Mondbahn (Breitengrad, Tag, Stunde) ohne `atan2`/Euler-Winkel, stetige Schattenrichtung (`y > 0`) mit singularitätsfreier Basis, Lichtfarbe/-intensität, Ambient, Dämmerungsphase. |
| `AstronomyCycle.SkyState` / `AstronomyCycle.TwilightPhase` | `record` / `enum` | Himmelszustand; `DAY`, `CIVIL`, `NAUTICAL`, `ASTRONOMICAL`, `NIGHT`. |
| `BiomeGrid` | `final class` | `#3843`: 3D/2D-Biom-Lookup über Temperatur/Feuchtigkeit/Höhe, trilineare Interpolation der 6 Parameter (`FOG_DENSITY`, `LIGHT_R/G/B`, `GROUND_FRICTION`, `SOUNDSCAPE_GAIN`) über die Übergangsbreite (`sample`, `sampleWorld`, `dominant`). |
| `BiomeGrid.Biome` / `BiomeGrid.ClimateMap` | `record` / `final class` | Biom mit 6 Parametern; Klimaraster (bilinear) für die Weltabfrage. |
| `CellStateDiff` | `final class` | `#3851`: Delta-Format (XOR gegen Initialzustand, Varint, CRC-16) der Prop-Zustände einer Zelle: `diff`, `apply`, `cellIndex`. |
| `WorldStateDiffStore` | `final class` | `#3851`: Savegame-Abschnitt (`KWSD`) mit den Deltas aller veränderten Zellen (`capture`, `restore`, `toBytes`, `fromBytes`). |
| `NavArea` | `enum` | Flächenart eines NavMesh-Polygons (`#4461`). |
| `NavQueryFilter` | `final class` | Kostenfaktoren und Ausschlüsse je Fläche (`#4461`). |
| `NavAgentProfile` | `enum` | Agentengrößen mit eigenem Radius und Steigung (`#4462`). |
| `NavMeshLayers` | `final class` | Ein NavMesh je Agentenprofil (`#4462`). |
| `NavMeshCarver` | `final class` | Stanzt temporäre Hindernisse aus dem NavMesh (`#4464`). |
| `NavMeshIndex` | `final class` | Rasterindex: nächstes Polygon, nächster Punkt, Strahl (`#4465`). |
| `NavMeshQuery` | `final class` | `#4434`: A* über den Polygon-Graphen + Simple-Stupid-Funnel mit Agentenradius (Gehrungs-Versatz der Wandecken); `findPath`, `findPolygon`, `of(PolyMesh)`. |
| `NavMeshQuery.PathResult` | `record` | Pfad: `found`, `waypoints`, `polygons`. |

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

### `WorldGridCell` & `WorldPartitionGrid`
```java
public final class WorldGridCell {
    public enum State { UNLOADED, LOADING, LOADED, ACTIVATING, ACTIVE, FAILED }
    public int x(); public int y(); public int z(); public int index(); public double size()
    public double centerX(); public double centerY(); public double centerZ()
    public double distanceSquared(double px, double py, double pz, boolean planar)
    public List<String> dependencies(); public void addDependency(String key)   // nur UNLOADED
    public State state()
}
public final class WorldPartitionGrid {
    public WorldPartitionGrid(int cellsX, int cellsY, int cellsZ, double cellSize)
    public static WorldPartitionGrid planar(int cellsX, int cellsZ, double cellSize)
    public boolean isPlanar(); public int cellCount(); public double cellSize()
    public WorldGridCell cell(int x, int y, int z); public WorldGridCell cellAt(int index); public List<WorldGridCell> cells()
    public List<WorldGridCell> cellsWithin(double px, double py, double pz, double radius[, List<WorldGridCell> out])
}
```

### `WorldStreamingScheduler`
```java
public final class WorldStreamingScheduler<P> implements AutoCloseable {
    public static final long DEFAULT_FRAME_BUDGET_NANOS = 1_000_000L;
    public interface DependencyLoader { Object load(String key) throws Exception; }
    public interface CellLoader<P> { P load(WorldGridCell cell, Map<String, Object> dependencies) throws Exception; }
    public interface CellActivator<P> { ActivationTask begin(WorldGridCell cell, P payload); }
    public interface ActivationTask { boolean step(); }          // true = fertig
    public interface CellUnloader<P> { void unload(WorldGridCell cell, P payload); }
    public WorldStreamingScheduler(WorldPartitionGrid grid, DependencyLoader deps, CellLoader<P> loader,
                                   CellActivator<P> activator, CellUnloader<P> unloader, double loadRadius,
                                   double unloadRadius, long frameBudgetNanos[, Executor executor])  // null = Virtual Threads
    public static DependencyLoader assetIoDependencies(AssetIoScheduler io, AssetIoScheduler.Priority priority,
                                                       Function<String, AssetIoScheduler.IoRead> reads)
    public void update(double px, double py, double pz)        // Hauptthread, einmal pro Frame
    public int activeCellCount(); public int countInState(WorldGridCell.State state); public boolean isIdle()
    public Throwable error(WorldGridCell cell)
    public long dependencyLoadCount(); public long cellLoadCount(); public int residentDependencyCount()
    public long frameCount(); public long lastUpdateNanos(); public long maxUpdateNanos()
    public long activationStepCount(); public long frameBudgetNanos()
    public void close()
}
```

### `OriginRebasable`, `OriginShiftManager` & `OriginRebasers`
```java
public interface OriginRebasable { void rebase(double dx, double dy, double dz); }   // lokal -= d
public final class OriginShiftManager {
    public static final double DEFAULT_THRESHOLD = 4096.0, DEFAULT_QUANTUM = 1.0;
    public OriginShiftManager(); public OriginShiftManager(double threshold, double quantum)   // quantum = 2^k
    public void register(OriginRebasable p); public boolean unregister(OriginRebasable p)
    public boolean update(double localFocusX, double localFocusY, double localFocusZ)   // Shift ab Schwelle
    public boolean shiftBy(double dx, double dy, double dz); public boolean shiftTo(Vector3dc world)
    public Vector3d origin(Vector3d dest); public Vector3d totalShift(Vector3d dest)
    public Vector3d toWorld(double lx, double ly, double lz, Vector3d dest)
    public Vector3d toLocal(Vector3dc world, Vector3d dest); public Vector3f toLocal(Vector3dc world, Vector3f dest)
    public double threshold(); public double quantum(); public long shiftCount(); public int participantCount()
}
public final class OriginRebasers {
    public static OriginRebasable positions(Collection<Vector3d> positions)
    public static OriginRebasable particles(float[] xyz, IntSupplier count)
    public static OriginRebasable matrices(Collection<Matrix4f> matrices)
    public static OriginRebasable physics(PhysicsWorld world)
}
```

### `TileChunk16x16`, `TileLayer` & `TileLayerStack`
```java
public final class TileChunk16x16 {
    public static final int SIZE = 16, AREA = 256, FLIP_X = 1, FLIP_Y = 2, ROT_90 = 4, FLAG_MASK = 7, MAX_TILE_ID = 0xFFFF;
    public TileChunk16x16()
    public int tileId(int localX, int localY); public int flags(int localX, int localY)
    public boolean set(int localX, int localY, int tileId, int tileFlags)   // true = geändert (-> dirty)
    public boolean isDirty(); public void clearDirty(); public boolean isEmpty(); public int nonEmptyCount()
    public long estimatedBytes()
}
public final class TileLayer {
    public interface ChunkRebuilder { void rebuild(int chunkX, int chunkY, TileChunk16x16 chunk); }
    public TileLayer(String name, int width, int height)
    public String name(); public int width(); public int height(); public int chunksX(); public int chunksY()
    public int tileId(int x, int y); public int tileFlags(int x, int y)
    public boolean setTile(int x, int y, int tileId[, int tileFlags])
    public TileChunk16x16 chunk(int chunkX, int chunkY)             // null = nie beschrieben
    public int allocatedChunkCount(); public int dirtyChunkCount(); public boolean isChunkDirty(int cx, int cy)
    public int rebuildDirty(ChunkRebuilder rebuilder)
    public void readRegion(int x, int y, int w, int h, short[] ids, byte[] flags)
    public void writeRegion(int x, int y, int w, int h, short[] ids, byte[] flags)
    public long estimatedBytes(); public long contentHash()
}
public final class TileLayerStack {
    public interface LayerChunkRebuilder { void rebuild(int layerIndex, int chunkX, int chunkY, TileChunk16x16 chunk); }
    public TileLayerStack(int width, int height)
    public TileLayer addLayer(String name); public TileLayer layer(int index); public TileLayer layer(String name)
    public List<TileLayer> layers(); public int layerCount(); public int width(); public int height()
    public int topLayerAt(int x, int y); public int dirtyChunkCount(); public int rebuildDirty(LayerChunkRebuilder r)
    public long estimatedBytes(); public long contentHash()
}
```

### `WorldSpace`, `WorldPortal`, `PortalTraveler`, `PortalFrustum`, `PortalView` & `PortalGraph`
```java
public record WorldSpace(int id, String name, Kind kind) { public enum Kind { EXTERIOR, INTERIOR } }
public final class WorldPortal {
    public int id(); public WorldSpace spaceA(); public WorldSpace spaceB()
    public boolean touches(WorldSpace s); public WorldSpace other(WorldSpace s)
    public Vec3 center(WorldSpace s); public Vec3 offsetFrom(WorldSpace from)
    public Vec3 normal(); public Vec3 up(); public Vec3 right(); public double halfWidth(); public double halfHeight()
    public double sideDistance(WorldSpace s, Vec3 p)        // > 0 = eigene Seite des Raums
    public List<Vec3> corners(WorldSpace s)
    public boolean crossedBy(WorldSpace s, Vec3 from, Vec3 to)
}
public final class PortalTraveler {
    public long entityId(); public WorldSpace space(); public Vec3 position(); public Vec3 velocity()
    public void setVelocity(Vec3 v); public int transferCount()
}
public final class PortalFrustum {
    public record Plane(Vec3 normal, double d) { public static Plane through(Vec3 n, Vec3 p); public double distance(Vec3 p) }
    public PortalFrustum(List<Plane> planes)
    public static PortalFrustum perspective(Vec3 eye, Vec3 forward, Vec3 up, double fovY, double aspect, double near, double far)
    public static PortalFrustum throughPolygon(Vec3 eye, List<Vec3> polygon, Plane near)
    public List<Plane> planes(); public boolean contains(Vec3 p); public boolean intersectsSphere(Vec3 c, double r)
    public List<Vec3> clip(List<Vec3> polygon); public PortalFrustum translated(Vec3 offset)
}
public record PortalView(WorldSpace space, int depth, int stencilRef, Vec3 eye, PortalFrustum frustum,
                         List<Vec3> clipPolygon, List<Integer> portalPath) { public boolean mayShow(Vec3 c, double r) }
public final class PortalGraph {
    public static final int MAX_STENCIL_VIEWS = 255;
    public PortalGraph()
    public WorldSpace addSpace(String name, WorldSpace.Kind kind)
    public WorldPortal link(WorldSpace a, Vec3 centerA, WorldSpace b, Vec3 centerB, Vec3 normal, Vec3 up,
                            double halfWidth, double halfHeight)
    public List<WorldSpace> spaces(); public List<WorldPortal> portalsOf(WorldSpace s)
    public PortalTraveler spawn(long entityId, WorldSpace s, Vec3 position, Vec3 velocity)
    public PortalTraveler traveler(long entityId); public List<PortalTraveler> travelersIn(WorldSpace s)
    public int step(double dt)                                  // Anzahl Transfers
    public List<PortalView> visibleSpaces(WorldSpace cameraSpace, Vec3 eye, PortalFrustum frustum, int maxDepth)
}
```

## P1-Wellen 23/24 (Agent A): `#3833`, `#3838`, `#3840`–`#3843`, `#3851`, `#4434`

- **`WorldStreamingScheduler` (`#3841`)**: neu `enableLookAhead(distance, halfAngle)` (verlangt `unloadRadius > loadRadius`,
  `distance <= unloadRadius`), `update(px, py, pz, vx, vy, vz)` lädt zusätzlich Zellen im Kegel entlang der Geschwindigkeit,
  `unloadCount()`. Entladen bleibt am `unloadRadius`; Kegelzellen liegen innerhalb davon, daher kein Thrashing.
- **Tilemap-DSL (`#3833`)**: Syntax/Parser in `de.swfdtf.parser` (`VJavaTilemapDslParser`, `VJavaTilemapAst`); `VJavaLinter`
  meldet `WLD-104` (fehlender Atlas, zyklische Ebenen) und `WLD-105` (unbekannte Ebene); `StudioCliRunner lint` liefert Exit-Code 1.
- **Terrain-Kollider (`#3838`)**: `SceneQuery` prüft Terrain-Körper per Dreiecks-Raycast (Möller-Trumbore); zuvor wurde die konvexe
  Hülle getroffen. `HeightfieldShape.vertex` lieferte für das zweite Dreieck einer Zelle `(v01, v11, v10)` statt
  `(v00, v11, v10)` und ist korrigiert.
- **NavMeshQuery (`#4434`)**: Wegpunkte außer Start/Ziel sind versetzte Portalecken (Gehrung) – bei Radius 0 exakt Korridorecken.

## Architektur-Hinweise
- **Plattformunabhängiger Determinismus**: Rasterisierung nutzt nur IEEE-754-Grundrechenarten (`+ - * /`, `sqrt`,
  `floor`/`ceil`) in fester Reihenfolge und `StrictMath.cos` für den Neigungsschwellwert; ab dem Heightfield ist die
  Pipeline rein ganzzahlig, Hash-Maps werden nur für Lookups (nie für Iterationsreihenfolgen) verwendet. Der
  Golden-Hash des 256×256-m-Testlevels steht in `NavMeshPipelineTest.GOLDEN_HASH` (ermittelt auf macOS ARM64; die
  Linux-Gegenprobe erfolgt über die CI).
- **Streaming-Budget (`#3822`)**: `update` misst seine eigene Zeit und bricht die Aktivierung ab, sobald das Budget
  erreicht ist (mindestens ein Schritt pro Frame, damit es vorangeht). Ein einzelner `ActivationTask.step()` muss
  daher deutlich kürzer als das Budget sein. Laden blockiert nur virtuelle Threads; Zustandsänderungen der Zellen und
  die Referenzzählung der Abhängigkeiten erfolgen ausschließlich im Hauptthread.
- **Floating Origin (`#3823`)**: Render-Matrizen sollten aus den doppelt genauen lokalen Positionen erzeugt oder erst
  nahe dem Ursprung angelegt werden; der Shift selbst ist für `float`-Werte im Fokusbereich exakt, kann aber bereits
  vorher verlorene Genauigkeit nicht zurückholen.
- **Portale (`#3826`)**: Die Räume eines Portals unterscheiden sich nur durch eine Translation (keine Rotation);
  daher bleibt die Geschwindigkeit beim Transfer bitgenau erhalten. Der Renderplan (`PortalView`) ist headless; das
  Zeichnen mit Stencil/Render-Targets übernimmt der jeweilige Renderer.

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
