# `de.swfdtf.world`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AstronomyCycle`

```text
final class AstronomyCycle
```

Physikalisch motivierter Sonnen- und Mondbahn-Solver mit Kopplung an Richtungslicht, Schattenkaskaden und Ambient (`#3842`). Modell: Die Sonne läuft auf der Ekliptik (ekliptikale Länge aus dem Tag des Jahres, Schiefe 23,44°); Deklination und Rektaszension liefern zusammen mit dem Stundenwinkel (Ortszeit) und dem Breitengrad die Richtung im lokalen Horizontsystem. Der Mond folgt der Sonne mit der Elongation seines synodischen Alters und einer Bahnneigung von 5,145°; seine Beleuchtung ist `(1 − cos Elongation) / 2`. Zeitrefraktion, Zeitgleichung und Mondparallaxe werden vernachlässigt. Gimbal-Lock-frei: Alle Richtungen entstehen direkt als Einheitsvektoren (Ost, oben, Nord) aus Skalarprodukten von Sinus/Kosinus – Azimut/Elevation mit `atan2` werden nirgends verwendet. Die Schatten-Basis (`SkyState#shadowRight()`, `SkyState#shadowUp()`) nutzt eine singularitätsfreie Orthonormalbasis, deren einzige Singularität bei Licht aus dem Boden liegt; die Schattenrichtung zeigt jedoch stets nach oben. Koordinaten: `+X` Ost, `+Y` oben, `+Z` Nord. Alle Ausgaben sind stetige Funktionen der Zeit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SYNODIC_MONTH_DAYS` | `double` | `29.530588` | Länge des synodischen Monats in Tagen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AstronomyCycle(double latitudeDegrees, double newMoonDay)` | Erzeugt den Solver. | `latitudeDegrees`: Breitengrad in Grad (`-90..90`)<br>`newMoonDay`: Tag des Jahres (kontinuierlich), an dem Neumond ist | – |
| `AstronomyCycle(double latitudeDegrees)` | Erzeugt den Solver mit Neumond am Tag 0. | `latitudeDegrees`: Breitengrad in Grad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AstronomyCycle.SkyState evaluate(double dayOfYear, double hour)` | Berechnet den Himmelszustand. | `dayOfYear`: Tag des Jahres (`1` = 1. Januar; Bruchteile erlaubt)<br>`hour`: Ortszeit in Stunden (`12` = Sonnenhöchststand, außerhalb `0..24` erlaubt) | Himmelszustand | – |

## `AstronomyCycle.SkyState`

```text
static final record AstronomyCycle.SkyState
```

Zustand des Himmels zu einem Zeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sunDirection` | `Vec3` | Einheitsvektor zur Sonne (Horizontsystem) |
| `moonDirection` | `Vec3` | Einheitsvektor zum Mond |
| `sunElevation` | `double` | Sonnenhöhe in Radiant (`-π/2..π/2`) |
| `moonElevation` | `double` | Mondhöhe in Radiant |
| `moonIllumination` | `double` | beleuchteter Anteil der Mondscheibe (`0..1`) |
| `twilight` | `AstronomyCycle.TwilightPhase` | Dämmerungsphase |
| `shadowDirection` | `Vec3` | Einheitsvektor zur dominanten Lichtquelle für Schatten (stets `y > 0`) |
| `shadowRight` | `Vec3` | Rechts-Achse der Schattenkaskaden-Lichtansicht |
| `shadowUp` | `Vec3` | Oben-Achse der Schattenkaskaden-Lichtansicht |
| `shadowElevation` | `double` | Höhenwinkel der Schattenrichtung in Radiant (für Kaskaden-Splits) |
| `cascadeStretch` | `double` | Schattenlängenfaktor `1 / sin(Höhe)` (begrenzt auf 20) |
| `lightRadiance` | `Vec3` | Richtungslicht (Farbe × Intensität, stetig; Sonne + Mond) |
| `ambientIntensity` | `double` | Ambient-Intensität (`0..1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkyState(Vec3 sunDirection, Vec3 moonDirection, double sunElevation, double moonElevation, double moonIllumination, AstronomyCycle.TwilightPhase twilight, Vec3 shadowDirection, Vec3 shadowRight, Vec3 shadowUp, double shadowElevation, double cascadeStretch, Vec3 lightRadiance, double ambientIntensity)` | – | `sunDirection`<br>`moonDirection`<br>`sunElevation`<br>`moonElevation`<br>`moonIllumination`<br>`twilight`<br>`shadowDirection`<br>`shadowRight`<br>`shadowUp`<br>`shadowElevation`<br>`cascadeStretch`<br>`lightRadiance`<br>`ambientIntensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double lightIntensity()` | Intensität des Richtungslichts. | – | größte Komponente von `lightRadiance()` | – |
| `Vec3 lightColor()` | Normierte Lichtfarbe (Mondfarbe bei verschwindender Intensität). | – | Farbe mit größter Komponente `1` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 sunDirection()` | – | – | – | – |
| `Vec3 moonDirection()` | – | – | – | – |
| `double sunElevation()` | – | – | – | – |
| `double moonElevation()` | – | – | – | – |
| `double moonIllumination()` | – | – | – | – |
| `AstronomyCycle.TwilightPhase twilight()` | – | – | – | – |
| `Vec3 shadowDirection()` | – | – | – | – |
| `Vec3 shadowRight()` | – | – | – | – |
| `Vec3 shadowUp()` | – | – | – | – |
| `double shadowElevation()` | – | – | – | – |
| `double cascadeStretch()` | – | – | – | – |
| `Vec3 lightRadiance()` | – | – | – | – |
| `double ambientIntensity()` | – | – | – | – |

## `AstronomyCycle.TwilightPhase`

```text
static final enum AstronomyCycle.TwilightPhase
```

Dämmerungsphase nach Sonnenhöhe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAY` | Sonne über dem Horizont. |
| `CIVIL` | Bürgerliche Dämmerung (0° bis −6°). |
| `NAUTICAL` | Nautische Dämmerung (−6° bis −12°). |
| `ASTRONOMICAL` | Astronomische Dämmerung (−12° bis −18°). |
| `NIGHT` | Nacht (unter −18°). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AstronomyCycle.TwilightPhase[] values()` | – | – | – | – |
| `static AstronomyCycle.TwilightPhase valueOf(String name)` | – | `name` | – | – |

## `BiomeClimateMap`

```text
final class BiomeClimateMap
```

Whittaker-Biom- und Voronoi-Klimakarte (`#4451`). Die Welt ist in verzerrte Voronoi-Regionen (Zellgröße `regionSize`, Domain-Warping mit glattem Value-Noise) unterteilt. Jede Region trägt eigene Temperatur-, Niederschlags- und Höhenabweichungen; diese werden mit einer Softmax-Gewichtung der Punktabstände (statt harter Zellgrenzen) interpoliert, sodass die Klimawerte überall stetig sind. Temperatur folgt einer Breitengrad-Lookup-Kurve (stückweise linear) abzüglich der Höhenabkühlung, Niederschlag einer Lookup-Kurve über Noise, die Höhe aus fraktalem Noise. Das Klima `(T, P, H)` wird über Gauß-Kerne um die Whittaker-Prototypen der `Biome`s in Mischgewichte übersetzt, die auf Summe 1 normiert sind. Alle Gewichte sind reine, stetige Funktionen der Weltkoordinate – es gibt keine Kachel- oder Chunk-Kanten. Unveränderlich und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BIOME_COUNT` | `int` | – | Anzahl der Biome. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BiomeClimateMap(long seed, double regionSize, double blendWidth, double latitudePeriod)` | Erzeugt die Karte. | `seed`: Seed<br>`regionSize`: mittlere Größe der Voronoi-Regionen in Weltmetern (größer als 0)<br>`blendWidth`: Breite der Übergangsmasken im Klimaraum (0,02–0,5; größer = weichere Übergänge)<br>`latitudePeriod`: Weltmeter für einen Breitengrad-Zyklus der Temperaturkurve | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void weights(double x, double z, double[] out)` | Berechnet die Mischgewichte am Weltpunkt. | `x`: Weltkoordinate X<br>`z`: Weltkoordinate Z<br>`out`: Ausgabe mit `BIOME_COUNT` Einträgen (Index = `Biome#ordinal()`), Summe 1,0 | – | – |
| `BiomeClimateMap.Biome dominant(double x, double z)` | Biom mit dem größten Gewicht. | `x`: Weltkoordinate X<br>`z`: Weltkoordinate Z | dominantes Biom | – |
| `double[] climate(double x, double z)` | Klima am Weltpunkt. | `x`: Weltkoordinate X<br>`z`: Weltkoordinate Z | `{Temperatur, Niederschlag, Höhe}` jeweils in 0–1 | – |

## `BiomeClimateMap.Biome`

```text
static final enum BiomeClimateMap.Biome
```

Biome mit Whittaker-Prototyp (Temperatur, Niederschlag, Höhe; jeweils 0–1).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OCEAN` | Meer. |
| `TUNDRA` | Tundra. |
| `TAIGA` | Taiga. |
| `TEMPERATE_FOREST` | Gemäßigter Wald. |
| `GRASSLAND` | Grasland. |
| `DESERT` | Wüste. |
| `SAVANNA` | Savanne. |
| `RAINFOREST` | Tropischer Regenwald. |
| `MOUNTAIN` | Gebirge. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BiomeClimateMap.Biome[] values()` | – | – | – | – |
| `static BiomeClimateMap.Biome valueOf(String name)` | – | `name` | – | – |

## `BiomeGrid`

```text
final class BiomeGrid
```

Biom-Lookup-Grid über den Klimaachsen Temperatur, Feuchtigkeit und Höhe mit trilinearer Parameter-Interpolation (`#3843`). Jede Achse ist durch aufsteigende Schwellwerte in Klassen geteilt; die Klassen bilden ein 3D-Gitter von `Biome`s (2D-Verteilung: Höhenachse ohne Schwellwerte). Um jede Schwelle liegt ein Übergangsband der Breite `width`: dort wird zwischen den beiden angrenzenden Klassen weich (Smoothstep) überblendet, außerhalb gilt die Klasse unverändert. Die 6 Parameter (`FOG_DENSITY`, `LIGHT_R`, `LIGHT_G`, `LIGHT_B`, `GROUND_FRICTION`, `SOUNDSCAPE_GAIN`) werden über die bis zu acht beteiligten Biome trilinear gewichtet; die Funktion ist daher überall stetig und höchstens `1,5 · Δ / width`-Lipschitz je Achse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAMETER_COUNT` | `int` | `6` | Anzahl der interpolierten Biomparameter. |
| `FOG_DENSITY` | `int` | `0` | Index: Nebeldichte. |
| `LIGHT_R` | `int` | `1` | Index: Lichtfarbe Rot. |
| `LIGHT_G` | `int` | `2` | Index: Lichtfarbe Grün. |
| `LIGHT_B` | `int` | `3` | Index: Lichtfarbe Blau. |
| `GROUND_FRICTION` | `int` | `4` | Index: Bodenreibung. |
| `SOUNDSCAPE_GAIN` | `int` | `5` | Index: Lautstärke der Soundscape des Bioms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BiomeGrid(double[] temperatureThresholds, double[] humidityThresholds, double[] altitudeThresholds, double[] widths, BiomeGrid.Biome[] table)` | Erzeugt das Grid. | `temperatureThresholds`: aufsteigende Temperaturschwellen<br>`humidityThresholds`: aufsteigende Feuchtigkeitsschwellen<br>`altitudeThresholds`: aufsteigende Höhenschwellen (leer = 2D-Verteilung)<br>`widths`: Übergangsbreite je Achse `{Temperatur, Feuchtigkeit, Höhe}` in Achseneinheiten (`> 0`; benachbarte Schwellen mindestens so weit auseinander)<br>`table`: Biome indiziert `(t · nH + h) · nA + a` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int binCount(int axis)` | Anzahl der Klassen je Achse. | `axis`: `0` Temperatur, `1` Feuchtigkeit, `2` Höhe | Klassenzahl | – |
| `void sample(double temperature, double humidity, double altitude, double[] out)` | Interpolierte Parameter für ein Klima. | `temperature`: Temperatur<br>`humidity`: Feuchtigkeit<br>`altitude`: Höhe<br>`out`: Ausgabe der `{@value #PARAMETER_COUNT}` Parameter | – | – |
| `void sampleWorld(BiomeGrid.ClimateMap climate, double x, double y, double z, double[] out)` | Interpolierte Parameter an einer Weltposition. | `climate`: Klimakarte (Temperatur, Feuchtigkeit)<br>`x`: Welt X<br>`y`: Welt Y (Höhenachse)<br>`z`: Welt Z<br>`out`: Ausgabe der `{@value #PARAMETER_COUNT}` Parameter | – | – |
| `BiomeGrid.Biome dominant(double temperature, double humidity, double altitude)` | Biom mit dem größten Gewicht (für kategoriale Daten wie die Soundscape-Kennung). | `temperature`: Temperatur<br>`humidity`: Feuchtigkeit<br>`altitude`: Höhe | dominantes Biom | – |

## `BiomeGrid.Biome`

```text
static final record BiomeGrid.Biome
```

Biom mit den sechs Parametern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `parameters` | `double[]` | Werte in der Reihenfolge der Index-Konstanten |
| `soundscapeId` | `int` | Kennung der Soundscape (für Crossfades; die Lautstärke wird über `SOUNDSCAPE_GAIN` interpoliert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Biome(String name, double[] parameters, int soundscapeId)` | Prüft die Parameterzahl und kopiert das Array. | `name`<br>`parameters`<br>`soundscapeId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double[] parameters()` | – | – | – | – |
| `int soundscapeId()` | – | – | – | – |

## `BiomeGrid.ClimateMap`

```text
static final class BiomeGrid.ClimateMap
```

Klimakarte: Temperatur und Feuchtigkeit als Raster, bilinear abgetastet; die Höhe ist die Welt-Y-Koordinate.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClimateMap(int width, int depth, double cellSize, float[] temperature, float[] humidity)` | Erzeugt die Karte. | `width`: Samples in X (mindestens 2)<br>`depth`: Samples in Z (mindestens 2)<br>`cellSize`: Rasterabstand in Metern<br>`temperature`: Temperatur je Sample (zeilenweise)<br>`humidity`: Feuchtigkeit je Sample (zeilenweise) | – |

## `BlobAutoTiler`

```text
final class BlobAutoTiler
```

Regelbasierte 8-Nachbarn-Bitmasken-Auflösung für das 47-Tile-Blob-Set (`#3828`). Jede Zelle bildet aus ihren acht Nachbarn eine Bitmaske (`N`, `NE`, `E`, `SE`, `S`, `SW`, `W`, `NW`). Eck-Validierung: Ein Eck-Bit zählt nur, wenn beide angrenzenden Kanten-Nachbarn ebenfalls gesetzt sind – andernfalls ist die Ecke durch die Kante verdeckt und das Bit wird verworfen. Dadurch kollabieren die 256 möglichen Nachbarschaften auf genau 47 kanonische Masken; deren Index (aufsteigend nach Maskenwert, `0..46`) ist der Tile-Index im Blob-Set. Die Klasse ist zustandslos und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `N` | `int` | `1` | Nachbar-Bit Nord (Zelle darüber, `y - 1`). |
| `NE` | `int` | `2` | Nachbar-Bit Nordost. |
| `E` | `int` | `4` | Nachbar-Bit Ost (`x + 1`). |
| `SE` | `int` | `8` | Nachbar-Bit Südost. |
| `S` | `int` | `16` | Nachbar-Bit Süd (Zelle darunter, `y + 1`). |
| `SW` | `int` | `32` | Nachbar-Bit Südwest. |
| `W` | `int` | `64` | Nachbar-Bit West (`x - 1`). |
| `NW` | `int` | `128` | Nachbar-Bit Nordwest. |
| `TILE_COUNT` | `int` | `47` | Anzahl der Tiles im Blob-Set. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int canonicalMask(int mask)` | Wendet die Eck-Validierung an: Eck-Bits ohne beide angrenzenden Kanten-Bits werden gelöscht. | `mask`: rohe 8-Bit-Nachbarmaske | kanonische Maske (eine von 47) | `IllegalArgumentException`: wenn `mask` nicht in `0..255` liegt |
| `static int tileIndex(int mask)` | Liefert den Tile-Index `0..46` einer rohen Nachbarmaske (inklusive Eck-Validierung). | `mask`: rohe 8-Bit-Nachbarmaske | Tile-Index im Blob-Set | `IllegalArgumentException`: wenn `mask` nicht in `0..255` liegt |
| `static int maskOf(int tileIndex)` | Die kanonische Maske zu einem Tile-Index. | `tileIndex`: Index `0..46` | kanonische Maske | `IndexOutOfBoundsException`: bei ungültigem Index |
| `static int neighborMask(BlobAutoTiler.CellTest terrain, int x, int y)` | Berechnet die rohe Nachbarmaske einer Zelle. | `terrain`: Terrain-Test (Zellen außerhalb des Rasters liefert der Aufrufer selbst)<br>`x`: Spalte<br>`y`: Zeile | Nachbarmaske `0..255` | – |
| `static int[] resolve(int[] terrainIds, int width, int height, int terrainId, boolean outsideIsTerrain)` | Löst ein Raster auf: Jede Zelle des gewählten Terrain-Typs erhält ihren Blob-Tile-Index, alle anderen `-1`. Nachbarn außerhalb des Rasters zählen als `outsideIsTerrain`. | `terrainIds`: Terrain-Typ je Zelle, Zeile für Zeile (`width * height`)<br>`width`: Rasterbreite<br>`height`: Rasterhöhe<br>`terrainId`: aufzulösender Terrain-Typ; andere Typen gelten als „nicht verbunden“ (Übergang)<br>`outsideIsTerrain`: Verhalten am Rasterrand | Tile-Index je Zelle (`-1` = kein Tile dieses Terrains) | `IllegalArgumentException`: bei inkonsistenter Rastergröße |
| `static int[] resolve(TileLayer layer, int terrainTileId, boolean outsideIsTerrain)` | Löst eine `TileLayer`-Ebene auf: Zellen mit der Tile-ID `terrainTileId` werden zu Blob-Indizes. | `layer`: Tilemap-Ebene<br>`terrainTileId`: ID des Terrains im Rohlayer<br>`outsideIsTerrain`: Verhalten am Rand der Ebene | Tile-Index je Zelle (Zeile für Zeile, `-1` = nicht dieses Terrain) | – |

## `BlobAutoTiler.CellTest`

```text
static interface BlobAutoTiler.CellTest
```

Abfrage, ob eine Zelle zum aufzulösenden Terrain-Typ gehört.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(int x, int y)` | Prüft eine Zelle. | `x`: Spalte (kann außerhalb des Rasters liegen)<br>`y`: Zeile (kann außerhalb des Rasters liegen) | `true`, wenn die Zelle zum Terrain gehört | – |

## `BspDungeonGenerator`

```text
final class BspDungeonGenerator
```

BSP-Dungeon-Layout-Generator (`#4445`). Die Fläche wird rekursiv per Binary Space Partitioning in Blätter unterteilt. Die Teilungsachse folgt dem konfigurierbaren maximalen Seitenverhältnis (zu breite Zellen werden vertikal, zu hohe horizontal geteilt, sonst zufällig). Jedes Blatt erhält einen Raum, der mindestens `roomPadding` Zellen Abstand zum Blattrand hält – Räume benachbarter Blätter überlappen daher nie. Die Räume werden über einen Minimum Spanning Tree (Prim, Abstand der Raummittelpunkte) mit L-förmigen Korridoren verbunden; zusätzlich entstehen mit `loopChance` Schleifen zu den drei nächsten Nachbarräumen. Gleicher Seed liefert dasselbe Layout.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BspDungeonGenerator.Dungeon generate(BspDungeonGenerator.Config cfg, long seed)` | Erzeugt einen Dungeon. | `cfg`: Parameter<br>`seed`: Seed | Dungeon | – |

## `BspDungeonGenerator.Config`

```text
static final record BspDungeonGenerator.Config
```

Parameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Kartenbreite |
| `height` | `int` | Kartenhöhe |
| `minLeafSize` | `int` | minimale Blattkantenlänge (mindestens `minRoomSize + 2 * roomPadding`) |
| `maxLeafSize` | `int` | Blätter über dieser Kantenlänge werden stets geteilt |
| `maxAspect` | `double` | maximales Seitenverhältnis eines Blatts (mindestens 1) |
| `roomPadding` | `int` | Abstand der Räume zum Blattrand (mindestens 1) |
| `minRoomSize` | `int` | minimale Raumkantenlänge |
| `loopChance` | `double` | Wahrscheinlichkeit je zusätzlichem Nachbarschaftskorridor (0–1) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int width, int height, int minLeafSize, int maxLeafSize, double maxAspect, int roomPadding, int minRoomSize, double loopChance)` | Validiert die Parameter. | `width`: Kartenbreite<br>`height`: Kartenhöhe<br>`minLeafSize`: minimale Blattgröße<br>`maxLeafSize`: maximale Blattgröße<br>`maxAspect`: maximales Seitenverhältnis<br>`roomPadding`: Raum-Padding<br>`minRoomSize`: minimale Raumgröße<br>`loopChance`: Schleifenwahrscheinlichkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BspDungeonGenerator.Config standard()` | Vorgabe für 64×64-Karten. | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int minLeafSize()` | – | – | – | – |
| `int maxLeafSize()` | – | – | – | – |
| `double maxAspect()` | – | – | – | – |
| `int roomPadding()` | – | – | – | – |
| `int minRoomSize()` | – | – | – | – |
| `double loopChance()` | – | – | – | – |

## `BspDungeonGenerator.Dungeon`

```text
static final record BspDungeonGenerator.Dungeon
```

Erzeugter Dungeon.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `floor` | `boolean[]` | begehbare Zellen (`y * width + x`) |
| `rooms` | `List<BspDungeonGenerator.Room>` | Räume |
| `corridors` | `int` | Anzahl der Korridore (MST-Kanten plus Schleifen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Dungeon(int width, int height, boolean[] floor, List<BspDungeonGenerator.Room> rooms, int corridors)` | – | `width`<br>`height`<br>`floor`<br>`rooms`<br>`corridors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean[] floor()` | – | – | – | – |
| `List<BspDungeonGenerator.Room> rooms()` | – | – | – | – |
| `int corridors()` | – | – | – | – |

## `BspDungeonGenerator.Room`

```text
static final record BspDungeonGenerator.Room
```

Rechteckiger Raum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `w` | `int` | Breite |
| `h` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Room(int x, int y, int w, int h)` | – | `x`<br>`y`<br>`w`<br>`h` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int centerX()` | Mittelpunkt X. | – | X | – |
| `int centerY()` | Mittelpunkt Y. | – | Y | – |
| `boolean overlaps(BspDungeonGenerator.Room o)` | Prüft Überlappung. | `o`: anderer Raum | `true`, wenn sich die Rechtecke überlappen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |

## `CaveGenerator`

```text
final class CaveGenerator
```

Cellular-Automata-Höhlengenerator (`#4446`). Ablauf: (1) Zufallsfüllung mit der konfigurierbaren Füllrate (Wandanteil, typisch 42–52 %) innerhalb des Innenbereichs, der Rand von `borderPadding` Zellen bleibt Wand. (2) Mehrstufiger 4-5-Zellautomat: eine Zelle wird zur Wand, wenn sie Wand ist und mindestens 4 der 8 Nachbarn Wände sind, oder wenn sie Boden ist und mindestens 5 Nachbarn Wände sind (außerhalb der Karte zählt als Wand). (3) Kavernen-Clustering: Bodenkomponenten (4er-Nachbarschaft) unter `minCavernSize` werden zugeschüttet. (4) Getrennte Inseln werden an die größte Kaverne angeschlossen: eine Breitensuche von der Hauptkaverne durch den Innenbereich findet den kürzesten Tunnel zur nächsten Insel und gräbt ihn aus; das wiederholt sich bis genau eine Komponente übrig ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CaveGenerator.Cave generate(CaveGenerator.Config cfg, long seed)` | Erzeugt eine Höhle mit genau einer zusammenhängenden begehbaren Komponente. | `cfg`: Parameter<br>`seed`: Seed | Höhle | – |

## `CaveGenerator.Cave`

```text
static final record CaveGenerator.Cave
```

Erzeugte Höhle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `floor` | `boolean[]` | begehbare Zellen (`y * width + x`) |
| `tunnels` | `int` | Anzahl gegrabener Tunnel |
| `filledPockets` | `int` | Anzahl zugeschütteter Kleinstkavernen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cave(int width, int height, boolean[] floor, int tunnels, int filledPockets)` | – | `width`<br>`height`<br>`floor`<br>`tunnels`<br>`filledPockets` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int floorCount()` | Anzahl begehbarer Zellen. | – | Bodenzellen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean[] floor()` | – | – | – | – |
| `int tunnels()` | – | – | – | – |
| `int filledPockets()` | – | – | – | – |

## `CaveGenerator.Config`

```text
static final record CaveGenerator.Config
```

Parameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `fillRate` | `double` | Anteil zufällig gesetzter Wandzellen (0,3–0,6; vorgesehen 0,42–0,52) |
| `iterations` | `int` | Anzahl der 4-5-Stufen (mindestens 1) |
| `borderPadding` | `int` | Randabstand, der immer Wand bleibt (mindestens 1) |
| `minCavernSize` | `int` | Mindestgröße einer Kaverne, kleinere werden zugeschüttet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(int width, int height, double fillRate, int iterations, int borderPadding, int minCavernSize)` | Validiert die Parameter. | `width`: Breite<br>`height`: Höhe<br>`fillRate`: Füllrate<br>`iterations`: Stufen<br>`borderPadding`: Randabstand<br>`minCavernSize`: minimale Kavernengröße | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CaveGenerator.Config standard(double fillRate)` | Vorgabe für eine 128×128-Karte. | `fillRate`: Füllrate | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `double fillRate()` | – | – | – | – |
| `int iterations()` | – | – | – | – |
| `int borderPadding()` | – | – | – | – |
| `int minCavernSize()` | – | – | – | – |

## `CellStateDiff`

```text
final class CellStateDiff
```

Kompaktes Delta-Format für die Objektzustände einer Partition-Zelle (`#3851`). Der Zustand jedes statischen Props ist ein `long` (z. B. Flags: Truhe geöffnet, Baum gefällt, Wand zerstört, dazu Lebenspunkte). Gespeichert werden nur Props, deren Zustand vom Initialzustand abweicht: byte Version (1) varint Zellindex varint Anzahl Props der Zelle (Konsistenzprüfung beim Wiederherstellen) varint Anzahl geänderter Props je Änderung: varint Indexabstand zum vorigen geänderten Prop, varint (neu XOR initial) short Prüfsumme (CRC-32, untere 16 Bit) über alle vorherigen Bytes Ein XOR gegen den Initialzustand hält typische Flag-Änderungen bei einem Byte; unveränderte Props kosten nichts. Das Laden des Initialzustands (Level-Daten) ist Aufgabe des Aufrufers.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERSION` | `int` | `1` | Formatversion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] diff(int cellIndex, long[] initial, long[] current)` | Serialisiert die Abweichungen. | `cellIndex`: Zellindex<br>`initial`: Initialzustand aller Props<br>`current`: aktueller Zustand (gleiche Länge) | Delta als Bytefolge | – |
| `static int cellIndex(byte[] diff)` | Zellindex eines Deltas. | `diff`: Delta | Zellindex | – |
| `static long[] apply(byte[] diff, long[] initial)` | Stellt den Zustand durch Anwenden des Deltas auf den Initialzustand her. | `diff`: Delta<br>`initial`: Initialzustand | neuer Zustandsvektor | `IllegalArgumentException`: bei beschädigten Daten oder abweichender Propzahl |

## `CollisionContourExtractor`

```text
final class CollisionContourExtractor
```

Extrahiert geschlossene 2D-Kollisionskonturen aus soliden Tile-Chunks und vereinfacht sie (`#3832`). Marching Squares: Die Abtastung läuft über das Eckgitter der Kacheln – jede Gitterzelle sind die vier Kacheln um einen Gitterpunkt. Je Zelle ergeben sich aus dem 4-Bit-Fall die gerichteten Randsegmente (Feststoff liegt links der Laufrichtung); an Sattelzellen (zwei diagonale Feststoff-Kacheln) werden die Konturen so gepaart, dass diagonal berührende Blöcke getrennte Polygone bleiben. Die Segmente verlaufen exakt entlang der Kachelkanten, die Kontur weicht also nicht von der Kachelgrenze ab. Die Segmentketten werden zu geschlossenen Schleifen verbunden, kollineare Punkte entfernt und anschließend per Douglas-Peucker mit Toleranz `epsilon` vereinfacht. Koordinaten sind in Tile-Einheiten: Die Kachel `(x, y)` belegt das Quadrat `[x, x+1] × [y, y+1]`. Äußere Konturen haben positive, Löcher negative vorzeichenbehaftete Fläche (Feststoff links, Y-Achse beliebig). Die Klasse ist zustandslos und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<CollisionContourExtractor.Polygon> extract(int originX, int originY, int width, int height, CollisionContourExtractor.SolidTest solid, double epsilon)` | Extrahiert die Konturen eines Rasterbereichs; Kacheln außerhalb gelten als leer. | `originX`: Linke Kachelspalte des Bereichs<br>`originY`: Obere Kachelzeile des Bereichs<br>`width`: Breite in Kacheln<br>`height`: Höhe in Kacheln<br>`solid`: Solidtest in absoluten Kachelkoordinaten<br>`epsilon`: Douglas-Peucker-Toleranz in Tile-Einheiten (nicht negativ) | Polygone in Tile-Einheiten (absolute Koordinaten), deterministisch sortiert | `IllegalArgumentException`: bei negativer Größe oder Toleranz |
| `static List<CollisionContourExtractor.Polygon> extractChunk(TileLayer layer, int chunkX, int chunkY, IntPredicate solidId, double epsilon)` | Extrahiert die Konturen eines `TileChunk16x16`-Bereichs einer Ebene. | `layer`: Tilemap-Ebene<br>`chunkX`: Chunk-Spalte<br>`chunkY`: Chunk-Zeile<br>`solidId`: Prädikat auf Tile-IDs (`true` = solide)<br>`epsilon`: Douglas-Peucker-Toleranz in Tile-Einheiten | Polygone in absoluten Kachelkoordinaten der Ebene | – |

## `CollisionContourExtractor.Polygon`

```text
static final record CollisionContourExtractor.Polygon
```

Geschlossenes Kollisionspolygon.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `xy` | `double[]` | Eckpunkte als `x0, y0, x1, y1, ...` (nicht wiederholt geschlossen) |
| `hole` | `boolean` | `true` bei einem Loch (negative Fläche) |
| `maxDeviation` | `double` | größter Abstand der Rohkontur-Punkte von der vereinfachten Kontur (Tile-Einheiten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Polygon(double[] xy, boolean hole, double maxDeviation)` | – | `xy`<br>`hole`<br>`maxDeviation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Anzahl der Eckpunkte. | – | Eckpunkte | – |
| `double signedArea()` | Vorzeichenbehaftete Fläche (Shoelace). | – | Fläche in Tile-Einheiten² | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] xy()` | – | – | – | – |
| `boolean hole()` | – | – | – | – |
| `double maxDeviation()` | – | – | – | – |

## `CollisionContourExtractor.SolidTest`

```text
static interface CollisionContourExtractor.SolidTest
```

Solidtest einer Kachel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isSolid(int x, int y)` | Prüft eine Kachel. | `x`: Kachelspalte<br>`y`: Kachelzeile | `true`, wenn die Kachel solide ist | – |

## `CompactHeightfield`

```text
final class CompactHeightfield
```

Kompaktes Heightfield der Recast-Pipeline (`#4424`): nur die begehbaren Oberflächen (offene Spans) mit 4-Nachbarschaftsverbindungen, Erosion um den Agentenradius, Distanzfeld zur Kante und Watershed-Regionen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NOT_CONNECTED` | `int` | `63` | Kennung „nicht verbunden“ einer Richtung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompactHeightfield(Heightfield hf, int walkableHeight, int walkableClimb)` | Baut das kompakte Heightfield aus allen begehbaren Spans. | `hf`: gefiltertes Heightfield<br>`walkableHeight`: Durchgangshöhe in Zellen<br>`walkableClimb`: Stufenhöhe in Zellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int spanCount()` | Anzahl der offenen Spans. | – | Spananzahl | – |
| `int maxDistance()` | Größter Wert des Distanzfelds. | – | maximale Distanz | – |
| `int regionCount()` | Anzahl vergebener Regionen (IDs `1..maxRegions`). | – | Regionsanzahl | – |
| `void erodeWalkableArea(int radius)` | Entfernt begehbare Fläche näher als `radius` Zellen an Kanten (Chamfer-Distanz 2/3). | `radius`: Agentenradius in Zellen | – | – |
| `void buildDistanceField()` | Berechnet das Distanzfeld zur nächsten Flächengrenze und glättet es mit einem 3×3-Boxfilter. | – | – | – |
| `void buildRegions(int minRegionArea)` | Partitioniert die begehbare Fläche per Watershed über das Distanzfeld in Regionen, entfernt Regionen kleiner `minRegionArea` und nummeriert die übrigen lückenlos in Entstehungsreihenfolge. | `minRegionArea`: minimale Regionsgröße in Spans | – | – |

## `ContourSet`

```text
final class ContourSet
```

Regionskonturen der Recast-Pipeline (`#4424`): je Region wird der Rand Zelle für Zelle abgelaufen, per Douglas-Peucker vereinfacht, an zu langen Wandkanten unterteilt und Löcher werden über eine schnittfreie Diagonale in die Außenkontur eingefügt. Alle Koordinaten sind ganzzahlige Zellkoordinaten `(x, y, z, flags)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContourSet(CompactHeightfield chf, float maxError, int maxEdgeLength)` | Baut die Konturen aller Regionen. | `chf`: kompaktes Heightfield mit Regionen<br>`maxError`: maximale Abweichung der Vereinfachung in Zellen<br>`maxEdgeLength`: maximale Wandkantenlänge in Zellen (0 = unbegrenzt) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Anzahl der Konturen. | – | Konturanzahl | – |
| `int[] contour(int index)` | Kopie der Konturpunkte `(x, y, z, flags)`. | `index`: Konturindex | Punkte | – |
| `int region(int index)` | Region einer Kontur. | `index`: Konturindex | Regions-ID | – |

## `Heightfield`

```text
final class Heightfield
```

Voxel-Heightfield der Recast-Pipeline (`#4424`): je Spalte `(x, z)` eine nach Höhe sortierte, verkettete Liste massiver Spans `[smin, smax)` mit Flächenkennung. Dreiecke werden per Polygon-Clipping exakt in die Zellen rasterisiert; danach entfernen Filter niedrige Hindernisse, Kanten und zu niedrige Durchgänge.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NULL_AREA` | `int` | `0` | Flächenkennung „nicht begehbar“. |
| `WALKABLE_AREA` | `int` | `63` | Flächenkennung „begehbar“. |
| `MAX_HEIGHT` | `int` | `65535` | Größte darstellbare Span-Höhe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Heightfield(int width, int height, float[] bmin, float[] bmax, float cs, float ch)` | Erzeugt ein leeres Heightfield. | `width`: Zellen in x<br>`height`: Zellen in z<br>`bmin`: minimale Weltkoordinate (x, y, z)<br>`bmax`: maximale Weltkoordinate (x, y, z)<br>`cs`: Zellgröße<br>`ch`: Zellhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Zellen in x. | – | Breite | – |
| `int height()` | Zellen in z. | – | Tiefe | – |
| `int spanCount()` | Anzahl belegter Spans. | – | Spananzahl | – |
| `void addSpan(int x, int z, int spanMin, int spanMax, int spanArea, int flagMergeThr)` | Fügt einen Span ein und verschmilzt überlappende Spans derselben Spalte. | `x`: Spalte x<br>`z`: Spalte z<br>`spanMin`: Unterkante<br>`spanMax`: Oberkante<br>`spanArea`: Flächenkennung<br>`flagMergeThr`: Toleranz, innerhalb derer die Flächenkennung der Oberkante übernommen wird | – | – |
| `void rasterizeTriangles(float[] verts, int[] tris, float walkableSlopeDeg, int flagMergeThr)` | Rasterisiert Dreiecke; Dreiecke mit Normalen-y über `cos(walkableSlope)` werden begehbar markiert. | `verts`: Vertices (x, y, z)<br>`tris`: Dreiecksindizes<br>`walkableSlopeDeg`: maximale Neigung in Grad<br>`flagMergeThr`: Stufenhöhe in Zellen (Flächenübernahme beim Verschmelzen) | – | – |
| `void filterLowHangingWalkableObstacles(int walkableClimb)` | Macht nicht begehbare Spans begehbar, wenn sie höchstens `walkableClimb` über einem begehbaren Span darunter liegen (Bordsteine, Stufen). | `walkableClimb`: Stufenhöhe in Zellen | – | – |
| `void filterLedgeSpans(int walkableHeight, int walkableClimb)` | Entfernt begehbare Spans an Abbruchkanten und an zu steilen Übergängen. | `walkableHeight`: Durchgangshöhe in Zellen<br>`walkableClimb`: Stufenhöhe in Zellen | – | – |
| `void filterWalkableLowHeightSpans(int walkableHeight)` | Entfernt begehbare Spans mit zu geringer Durchgangshöhe. | `walkableHeight`: Durchgangshöhe in Zellen | – | – |

## `HlodProxyBuilder`

```text
final class HlodProxyBuilder
```

Baked mehrere Gebäude-/Prop-Meshes einer World-Cell zu einem einzigen, vereinfachten Proxy-Mesh mit zusammengeführtem Atlas (`#3840`). Ablauf: (1) Texturen aller Instanzen werden per Shelf-Packing in einen Atlas gelegt und die UVs umgerechnet, (2) alle Instanzen werden mit ihrer Welttransformation zu einem Mesh vereinigt (Vertices werden je Instanz über die Position geschweißt), (3) das Mesh wird per Quadric-Error-Metrics (Garland/Heckbert, Kantenkollaps mit Flip-Schutz) bis zur Zieldreieckszahl vereinfacht. Der Kollaps erfolgt nur innerhalb einer Instanz, sodass Gebäude nicht verschmelzen; eine geschlossene Instanz kann nicht unter vier Dreiecke fallen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SWITCH_DISTANCE` | `double` | `300.0` | Standard-Umschaltdistanz zum Proxy in Metern. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int drawCalls(int instances, double distance, double switchDistance)` | Drawcalls einer Zelle bei einer Kameradistanz. | `instances`: Original-Instanzen (je ein Drawcall)<br>`distance`: Distanz zur Zelle in Metern<br>`switchDistance`: ab (exklusive) dieser Distanz wird der Proxy gezeichnet | `1` beim Proxy, sonst die Instanzzahl | – |
| `static HlodProxyBuilder.Proxy build(List<HlodProxyBuilder.Instance> instances, double targetRatio)` | Baked den Proxy einer Zelle. | `instances`: Instanzen (mindestens eine)<br>`targetRatio`: Zielanteil der Dreiecke (`0 < r <= 1`) | Proxy; `Proxy#triangleRatio()` kann über dem Ziel liegen, wenn geschlossene Instanzen nicht weiter vereinfacht werden können | – |

## `HlodProxyBuilder.Instance`

```text
static final record HlodProxyBuilder.Instance
```

Platzierte Instanz (ein Drawcall im Original).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mesh` | `HlodProxyBuilder.SourceMesh` | Quell-Mesh |
| `transform` | `Matrix4f` | Welttransformation |
| `texture` | `HlodProxyBuilder.Texture` | Textur der Instanz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Instance(HlodProxyBuilder.SourceMesh mesh, Matrix4f transform, HlodProxyBuilder.Texture texture)` | Kopiert die Matrix. | `mesh`<br>`transform`<br>`texture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `HlodProxyBuilder.SourceMesh mesh()` | – | – | – | – |
| `Matrix4f transform()` | – | – | – | – |
| `HlodProxyBuilder.Texture texture()` | – | – | – | – |

## `HlodProxyBuilder.Proxy`

```text
static final record HlodProxyBuilder.Proxy
```

Ergebnis: ein Proxy-Mesh mit Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | `xyz` je Vertex (Weltkoordinaten) |
| `uvs` | `float[]` | `uv` je Vertex (Atlas) |
| `indices` | `int[]` | Dreiecksindizes |
| `atlas` | `HlodProxyBuilder.Texture` | zusammengeführter Atlas |
| `sourceDrawCalls` | `int` | Drawcalls der Original-Zelle |
| `sourceTriangles` | `int` | Dreiecke der Original-Zelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Proxy(float[] positions, float[] uvs, int[] indices, HlodProxyBuilder.Texture atlas, int sourceDrawCalls, int sourceTriangles)` | – | `positions`<br>`uvs`<br>`indices`<br>`atlas`<br>`sourceDrawCalls`<br>`sourceTriangles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Dreieckszahl des Proxys. | – | Anzahl Dreiecke | – |
| `double triangleRatio()` | Anteil an der ursprünglichen Dreieckszahl. | – | Verhältnis `0..1` | – |
| `int drawCalls()` | Drawcalls des Proxys. | – | immer `1` (ein Mesh, ein Atlas) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `float[] uvs()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `HlodProxyBuilder.Texture atlas()` | – | – | – | – |
| `int sourceDrawCalls()` | – | – | – | – |
| `int sourceTriangles()` | – | – | – | – |

## `HlodProxyBuilder.SourceMesh`

```text
static final record HlodProxyBuilder.SourceMesh
```

Quell-Mesh einer Instanz in lokalen Koordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | `xyz` je Vertex |
| `uvs` | `float[]` | `uv` je Vertex (0..1 bezogen auf die Instanztextur) |
| `indices` | `int[]` | Dreiecksindizes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourceMesh(float[] positions, float[] uvs, int[] indices)` | Prüft Längen und kopiert die Arrays. | `positions`<br>`uvs`<br>`indices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Dreieckszahl. | – | Anzahl Dreiecke | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `float[] uvs()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `HlodProxyBuilder.Texture`

```text
static final record HlodProxyBuilder.Texture
```

Textur einer Instanz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `argb` | `int[]` | Pixel (`width * height`, zeilenweise) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Texture(int width, int height, int[] argb)` | Prüft die Pixelzahl. | `width`<br>`height`<br>`argb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int[] argb()` | – | – | – | – |

## `HpaStarPathfinder`

```text
final class HpaStarPathfinder
```

Hierarchischer HPA\*-Pathfinder (`#4435`) auf einem 8-Nachbarn-Gitter ohne Ecken-Schneiden. Die Karte wird in quadratische Cluster (Vorgabe 64×64 Zellen = 64 m bei 1 m Zellgröße) zerlegt. Jeder Durchgang zwischen zwei Nachbarclustern wird zu einem Portal-Knotenpaar (kurze Durchgänge: Mitte, lange: beide Enden). Im Vorlauf werden die Distanzen zwischen allen Portalen eines Clusters per begrenzter Dijkstra-Suche berechnet (parallel je Cluster) und als Intra-Cluster-Kanten gespeichert. Eine Anfrage verbindet Start und Ziel mit den Portalen ihres Clusters, sucht per A\* im abstrakten Graphen und verfeinert den Pfad je Cluster. Kosten sind ganzzahlig (`{@value #STRAIGHT}` gerade, `{@value #DIAGONAL}` diagonal). Nach dem Konstruktor unveränderlich und damit thread-sicher für parallele Anfragen. Der Pfad ist gültig, aber (wie bei HPA\* üblich) nicht zwingend kostenminimal.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STRAIGHT` | `int` | `10` | Kosten eines geraden Schritts. |
| `DIAGONAL` | `int` | `14` | Kosten eines diagonalen Schritts. |
| `DEFAULT_CLUSTER_SIZE` | `int` | `64` | Standard-Clustergröße in Zellen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HpaStarPathfinder(int width, int height, boolean[] walkable, int clusterSize)` | Baut den Cluster-Graphen (Vorberechnung). | `width`: Kartenbreite in Zellen<br>`height`: Kartenhöhe in Zellen<br>`walkable`: begehbare Zellen, `y * width + x`; wird nicht kopiert und darf nicht mehr verändert werden<br>`clusterSize`: Clusterkantenlänge in Zellen (mindestens 2) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int portalCount()` | Anzahl der Portal-Knoten des abstrakten Graphen. | – | Knotenanzahl | – |
| `HpaStarPathfinder.PathResult findPath(int sx, int sy, int gx, int gy)` | Hierarchische Pfadsuche. | `sx`: Start-X<br>`sy`: Start-Y<br>`gx`: Ziel-X<br>`gy`: Ziel-Y | Ergebnis (ohne Pfad, wenn Start/Ziel blockiert oder nicht verbunden) | – |
| `HpaStarPathfinder.PathResult findPathFlat(int sx, int sy, int gx, int gy)` | Flache A\*-Suche über die gesamte Karte (Referenz für Vergleiche). | `sx`: Start-X<br>`sy`: Start-Y<br>`gx`: Ziel-X<br>`gy`: Ziel-Y | Ergebnis mit kostenminimalem Pfad | – |
| `int setWalkable(int[] cells, boolean walkable)` | Ändert die Begehbarkeit einzelner Zellen und rechnet nur die betroffenen Cluster-Grenzen und Cluster neu (`#4466`). Früher gefundene Pfade prüft man danach mit `isValid(PathResult)`. | `cells`: Zellindizes `y * width + x`<br>`walkable`: neue Begehbarkeit | Anzahl der Cluster-Grenzen, deren Übergänge sich geändert haben | – |
| `boolean isValid(HpaStarPathfinder.PathResult path)` | Ob ein früher gefundener Pfad auf dem jetzigen Gitter noch begehbar ist. | `path`: Pfad | `false`, wenn er eine inzwischen gesperrte Zelle oder Ecke berührt | – |

## `HpaStarPathfinder.PathResult`

```text
static final record HpaStarPathfinder.PathResult
```

Ergebnis einer Pfadsuche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cells` | `int[]` | Zellindizes (`y * width + x`) von Start bis Ziel, `null` wenn kein Pfad existiert |
| `cost` | `int` | Gesamtkosten des Pfads (0 ohne Pfad) |
| `expanded` | `int` | Anzahl expandierter Knoten (abstrakte und Zellknoten, inkl. Verfeinerung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PathResult(int[] cells, int cost, int expanded)` | – | `cells`<br>`cost`<br>`expanded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean found()` | Prüft, ob ein Pfad gefunden wurde. | – | `true` bei gefundenem Pfad | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[] cells()` | – | – | – | – |
| `int cost()` | – | – | – | – |
| `int expanded()` | – | – | – | – |

## `NavAgentProfile`

```text
final enum NavAgentProfile
```

Agentengrößen mit eigenem NavMesh (`#4462`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SMALL` | Kleine Wesen. |
| `HUMAN` | Menschengroß; passt durch eine 1,2-m-Tür. |
| `LARGE` | Große Gegner. |
| `VEHICLE` | Fahrzeuge. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NavAgentProfile[] values()` | – | – | – | – |
| `static NavAgentProfile valueOf(String name)` | – | `name` | – | – |
| `float radius()` | Radius in Metern. | – | Radius | – |
| `float slopeDegrees()` | Steigungsgrenze in Grad. | – | Grad | – |
| `NavMeshConfig config(float cellSize, float cellHeight)` | Bau-Konfiguration für dieses Profil. | `cellSize`: horizontale Zellgröße<br>`cellHeight`: vertikale Zellgröße | Konfiguration | – |

## `NavArea`

```text
final enum NavArea
```

Semantische Flächenart eines NavMesh-Polygons (`#4461`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GROUND` | Normaler Boden. |
| `ROAD` | Straße. |
| `MUD` | Schlamm. |
| `WATER` | Wasser. |
| `HAZARD` | Gefahrenbereich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NavArea[] values()` | – | – | – | – |
| `static NavArea valueOf(String name)` | – | `name` | – | – |

## `NavMeshBuilder`

```text
final class NavMeshBuilder
```

Vollständige Recast-Voxel-NavMesh-Pipeline in reinem Java (`#4424`): Rasterisierung in ein `Heightfield`, Filter, `CompactHeightfield` mit Erosion, Distanzfeld und Watershed-Regionen, `ContourSet` und konvexes `PolyMesh`. Ab dem Heightfield arbeitet die Pipeline ausschließlich mit Ganzzahlen; die Rasterisierung nutzt nur IEEE-754-Grundrechenarten in fester Reihenfolge. Gleiche Eingabe ergibt daher auf jeder Plattform bitidentische Polygone.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PolyMesh build(float[] verts, int[] tris, NavMeshConfig config)` | Baut ein NavMesh. | `verts`: Vertices (x, y, z) in Metern<br>`tris`: Dreiecksindizes (gegen den Uhrzeigersinn von oben betrachtet = begehbare Oberseite)<br>`config`: Parameter | Polygon-Mesh | – |

## `NavMeshCarver`

```text
final class NavMeshCarver
```

Stanzt temporäre Box- und Zylinder-Hindernisse aus den Polygonen eines NavMeshes (`#4464`). Das Ursprungs-Mesh bleibt unverändert; ohne Hindernisse liefert `query()` genau dieses zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshCarver(NavMeshQuery base)` | Verwaltet Hindernisse auf einem Mesh. | `base`: Ursprungs-Mesh | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addBox(double cx, double y, double cz, double halfX, double halfZ, double yaw)` | Fügt eine gedrehte Box hinzu. | `cx`: Mitte x<br>`y`: Unterkante<br>`cz`: Mitte z<br>`halfX`: halbe Breite<br>`halfZ`: halbe Tiefe<br>`yaw`: Drehung um y in Radiant | Kennung | – |
| `int addCylinder(double cx, double y, double cz, double radius)` | Fügt einen Zylinder hinzu (als umschriebenes Zwölfeck). | `cx`: Mitte x<br>`y`: Unterkante<br>`cz`: Mitte z<br>`radius`: Radius | Kennung | – |
| `void remove(int id)` | Entfernt ein Hindernis. | `id`: Kennung | – | – |
| `NavMeshQuery query()` | Das Mesh mit allen aktuellen Hindernissen. | – | Abfrage | – |

## `NavMeshConfig`

```text
final record NavMeshConfig
```

Parameter der Recast-NavMesh-Pipeline (`#4424`). Längen in Zellen sind ganzzahlig, damit alle späteren Stufen in Ganzzahl-Arithmetik und damit plattformunabhängig bitgenau laufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cellSize` | `float` | horizontale Zellgröße in Metern |
| `cellHeight` | `float` | vertikale Zellgröße in Metern |
| `walkableSlopeDegrees` | `float` | maximal begehbare Hangneigung in Grad |
| `walkableHeight` | `int` | minimale Durchgangshöhe in Zellen |
| `walkableClimb` | `int` | maximale Stufenhöhe in Zellen |
| `walkableRadius` | `int` | Agentenradius in Zellen (Erosion) |
| `minRegionArea` | `int` | minimale Regionsgröße in Spans |
| `maxEdgeLength` | `int` | maximale Konturkantenlänge in Zellen (0 = unbegrenzt) |
| `maxSimplificationError` | `float` | maximale Abweichung der vereinfachten Kontur in Zellen |
| `maxVertsPerPoly` | `int` | maximale Eckenzahl konvexer Polygone (3–12) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshConfig(float cellSize, float cellHeight, float walkableSlopeDegrees, int walkableHeight, int walkableClimb, int walkableRadius, int minRegionArea, int maxEdgeLength, float maxSimplificationError, int maxVertsPerPoly)` | Validiert die Parameter. | `cellSize`: horizontale Zellgröße<br>`cellHeight`: vertikale Zellgröße<br>`walkableSlopeDegrees`: maximale Neigung<br>`walkableHeight`: Durchgangshöhe<br>`walkableClimb`: Stufenhöhe<br>`walkableRadius`: Agentenradius<br>`minRegionArea`: minimale Regionsgröße<br>`maxEdgeLength`: maximale Kantenlänge<br>`maxSimplificationError`: maximale Abweichung<br>`maxVertsPerPoly`: maximale Eckenzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NavMeshConfig humanoid()` | Vorgabe für menschengroße Agenten (Radius 0,5 m, Höhe 2 m, Stufe 0,5 m, 45°). | – | Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float cellSize()` | – | – | – | – |
| `float cellHeight()` | – | – | – | – |
| `float walkableSlopeDegrees()` | – | – | – | – |
| `int walkableHeight()` | – | – | – | – |
| `int walkableClimb()` | – | – | – | – |
| `int walkableRadius()` | – | – | – | – |
| `int minRegionArea()` | – | – | – | – |
| `int maxEdgeLength()` | – | – | – | – |
| `float maxSimplificationError()` | – | – | – | – |
| `int maxVertsPerPoly()` | – | – | – | – |

## `NavMeshIndex`

```text
final class NavMeshIndex
```

Räumlicher Index über ein NavMesh für schnelle Punkt- und Strahlabfragen (`#4465`). Ein gleichmäßiges Raster in der x/z-Ebene; Abfragen allokieren nichts (außer dem Ergebnis eines Strahls). Gilt für den Stand des Meshes beim Erzeugen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshIndex(NavMeshQuery mesh)` | Baut den Index. | `mesh`: NavMesh mit mindestens einem Polygon | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int findNearestPoly(double px, double py, double pz)` | Polygon unter dem Punkt (bei Stockwerken das höhennächste), sonst das waagrecht nächste. | `px`: x<br>`py`: y<br>`pz`: z | Polygonindex | – |
| `Vec3 closestPoint(double px, double py, double pz)` | Nächster Punkt auf dem NavMesh. | `px`: x<br>`py`: y<br>`pz`: z | Punkt auf dem nächsten Polygon | – |
| `NavMeshIndex.RayHit raycast(Vec3 from, Vec3 to, NavQueryFilter filter)` | Geradlinige Sicht auf dem NavMesh: läuft von Polygon zu Polygon, bis das Ziel oder ein Rand erreicht ist. | `from`: Start auf dem Mesh<br>`to`: Ziel<br>`filter`: gesperrte Flächen zählen als Wand | Ergebnis | – |

## `NavMeshIndex.RayHit`

```text
static final record NavMeshIndex.RayHit
```

Ergebnis eines Strahls auf dem NavMesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hit` | `boolean` | `true`, wenn der Strahl an einem Rand oder gesperrten Polygon endet |
| `t` | `double` | Anteil der Strecke bis zum Ende, `0..1` |
| `point` | `Vec3` | Endpunkt in der Ebene (Höhe linear zwischen Start und Ziel) |
| `polygon` | `int` | letztes erreichtes Polygon, `-1` wenn der Start nicht auf dem Mesh liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RayHit(boolean hit, double t, Vec3 point, int polygon)` | – | `hit`<br>`t`<br>`point`<br>`polygon` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean hit()` | – | – | – | – |
| `double t()` | – | – | – | – |
| `Vec3 point()` | – | – | – | – |
| `int polygon()` | – | – | – | – |

## `NavMeshLayers`

```text
final class NavMeshLayers
```

Registry mehrerer NavMesh-Lagen, eine je `NavAgentProfile` (`#4462`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshLayers(float[] verts, int[] tris, float cellSize, float cellHeight)` | Baut alle Lagen aus derselben Geometrie. | `verts`: Vertices<br>`tris`: Dreiecke<br>`cellSize`: horizontale Zellgröße<br>`cellHeight`: vertikale Zellgröße | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NavMeshQuery layer(NavAgentProfile profile)` | NavMesh eines Profils. | `profile`: Profil | Abfrage | – |
| `NavMeshQuery.PathResult findPath(NavAgentProfile profile, Vec3 start, Vec3 end)` | Pfad im NavMesh des Profils; der Radius steckt schon im Mesh. | `profile`: Profil<br>`start`: Start<br>`end`: Ziel | Pfad | – |

## `NavMeshLinkRouter`

```text
final class NavMeshLinkRouter
```

Pfadsuche (A\*) über die Polygone eines `PolyMesh` samt `OffMeshLink`s (`#4436`). Knoten sind die Polygonschwerpunkte; Kanten sind die Polygonnachbarschaften (Kosten = Schwerpunktabstand) und die Off-Mesh-Links (Kosten = Weg zum Linkstart + Linklänge + `OffMeshLink#extraCost()` + Weg vom Linkende). Ein Link wird nur genutzt, wenn der Agent alle erforderlichen Fähigkeits-Bits besitzt. Unveränderlich nach dem Konstruktor und thread-sicher. Die Wegglättung (Funnel) übernimmt `NavMeshQuery`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshLinkRouter(PolyMesh mesh, List<OffMeshLink> links)` | Erzeugt den Router. | `mesh`: NavMesh<br>`links`: Off-Mesh-Links (Endpunkte müssen auf einem Polygon liegen) | `IllegalArgumentException`: wenn ein Linkende keinem Polygon zugeordnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int nearestPolygon(Vec3 p)` | Polygon unter einem Punkt (Polygon enthält den Punkt in der XZ-Ebene, geringste Höhendifferenz) oder, falls keines, das Polygon mit dem nächsten Schwerpunkt. | `p`: Punkt | Polygonindex oder `-1` | – |
| `NavMeshLinkRouter.Path findPath(Vec3 start, Vec3 goal, int agentFlags)` | Sucht den kostengünstigsten Pfad. | `start`: Startpunkt<br>`goal`: Zielpunkt<br>`agentFlags`: Fähigkeits-Bitmaske des Agenten | Pfad oder `null`, wenn das Ziel nicht erreichbar ist | – |

## `NavMeshLinkRouter.Path`

```text
static final record NavMeshLinkRouter.Path
```

Gefundener Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `polygons` | `int[]` | Polygonindizes von Start- bis Zielpolygon |
| `links` | `List<OffMeshLink>` | in dieser Reihenfolge durchquerte Off-Mesh-Links |
| `cost` | `double` | Gesamtkosten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Path(int[] polygons, List<OffMeshLink> links, double cost)` | – | `polygons`<br>`links`<br>`cost` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[] polygons()` | – | – | – | – |
| `List<OffMeshLink> links()` | – | – | – | – |
| `double cost()` | – | – | – | – |

## `NavMeshQuery`

```text
final class NavMeshQuery
```

Pfadsuche auf einem NavMesh: A\* über den Polygon-Graphen mit anschließender Glättung durch den Simple-Stupid-Funnel-Algorithmus über die Portal-Kanten (`#4434`). Der Graph hat je Polygon einen Knoten; Kanten sind die Nachbarschaften. Die Pfadkosten laufen über die Portalmittelpunkte (wie bei Detour), die Heuristik ist die euklidische Distanz zum Ziel. Aus dem Polygon-Korridor entstehen Portale (links/rechts, orientierungsunabhängig bestimmt); der Funnel liefert den kürzesten Weg durch den Korridor, dessen Wegpunkte ausschließlich Portalecken sind. Agentenradius: Jede Portalecke an einer Wand wird um den Radius von den angrenzenden Wänden nach innen versetzt (Gehrung: Schnittpunkt der um `radius` versetzten Wandgeraden, bei nur einer Wand entlang ihrer Normalen). Der Funnel läuft über diese versetzten Ecken, die Wegpunkte und Segmente bleiben dadurch außerhalb der um den Radius aufgeweiteten Hindernispolygone. Ist ein Portal zu schmal, wird es auf seinen Mittelpunkt reduziert. Doppelte und kollineare Zwischenpunkte werden entfernt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshQuery(float[] verts, int[][] polys, int[][] neighbors)` | Erzeugt eine Abfrage über beliebigen Polygondaten. | `verts`: Vertices `xyz`<br>`polys`: Eckindizes je Polygon (konvex, Orientierung beliebig)<br>`neighbors`: Nachbarpolygon je Kante (Kante `k` = Ecke `k` → `k+1`); negativ = Wand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NavMeshQuery of(PolyMesh mesh)` | Erzeugt eine Abfrage über einem gebauten `PolyMesh`. | `mesh`: NavMesh | Abfrage | – |
| `static NavMeshQuery fromPolygons(float[] verts, int[][] polys)` | Baut eine Abfrage aus konvexen Polygonen; Nachbarn sind Polygone mit gemeinsamer Kante (`#4461`). | `verts`: Vertices als `x,y,z`-Tripel<br>`polys`: Vertex-Indizes je Polygon | Abfrage | – |
| `int polygonCount()` | Anzahl der Polygone. | – | Anzahl | – |
| `NavArea area(int polygon)` | Fläche eines Polygons (`#4461`). | `polygon`: Polygon | Flächenart | – |
| `void setArea(int polygon, NavArea area)` | Weist einem Polygon eine Flächenart zu (`#4461`). | `polygon`: Polygon<br>`area`: Flächenart | – | – |
| `int findPolygon(double px, double py, double pz)` | Polygon, das den Punkt in der XZ-Ebene enthält. | `px`: X<br>`py`: Y (wählt bei überlappenden Ebenen das nächstliegende Polygon)<br>`pz`: Z | Polygonindex oder `-1` | – |
| `NavMeshQuery.PathResult findPath(Vec3 start, Vec3 end, double agentRadius)` | Sucht einen geglätteten Pfad. | `start`: Startposition<br>`end`: Zielposition<br>`agentRadius`: Agentenradius (nicht negativ) | Ergebnis (`found == false`, wenn Start/Ziel außerhalb des Meshes oder nicht verbunden) | – |
| `NavMeshQuery.PathResult findPath(Vec3 start, Vec3 end, double agentRadius, NavQueryFilter filter)` | Wie `findPath(Vec3, Vec3, double)` mit Flächenkosten und ausgeschlossenen Flächen (`#4461`). | `start`: Start<br>`end`: Ziel<br>`agentRadius`: Abstand zu Wandecken<br>`filter`: Kosten und Ausschlüsse | Pfad | – |

## `NavMeshQuery.PathResult`

```text
static final record NavMeshQuery.PathResult
```

Ergebnis einer Pfadsuche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `found` | `boolean` | `true`, wenn Start und Ziel verbunden sind |
| `waypoints` | `List<Vec3>` | geglätteter Pfad inklusive Start und Ziel (leer, wenn nicht gefunden) |
| `polygons` | `int[]` | Polygon-Korridor von Start- zu Zielpolygon |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PathResult(boolean found, List<Vec3> waypoints, int[] polygons)` | – | `found`<br>`waypoints`<br>`polygons` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean found()` | – | – | – | – |
| `List<Vec3> waypoints()` | – | – | – | – |
| `int[] polygons()` | – | – | – | – |

## `NavMeshTileRebaker`

```text
final class NavMeshTileRebaker
```

Asynchrones Neu-Voxelisieren einzelner NavMesh-Kacheln zur Laufzeit (`#4437`). Die Welt ist in `{@value #TILE_SIZE}`-m-Kacheln unterteilt. Bei Zerstörung oder Bauplatzierung markiert der Hauptthread den betroffenen Bereich (`invalidate`); die zugehörigen Kacheln werden auf einem übergebenen Worker-`Executor` mit `NavMeshBuilder` neu gebaut. Das Ergebnis entsteht im Hintergrundpuffer und wird per einzelnem `volatile`-Schreibzugriff als Vordergrundpuffer veröffentlicht (Doppelpuffer-Swap): Leser im Hauptthread sehen entweder die alte oder die neue Kachel, nie einen Zwischenzustand, und werden nie blockiert. Überholte Aufträge (neuere Anforderung derselben Kachel) werden verworfen. Vereinfachung gegenüber Recast-Tiled-NavMeshes: jede Kachel wird unabhängig gebaut, ohne Rand-Padding und ohne Portalverbindung zu Nachbarkacheln.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILE_SIZE` | `float` | `32.0` | Kantenlänge einer Kachel in Metern. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMeshTileRebaker(NavMeshConfig config, NavMeshTileRebaker.GeometrySource source, Executor executor)` | Erzeugt den Rebaker. | `config`: NavMesh-Parameter<br>`source`: Geometriequelle<br>`executor`: Worker-Executor (Eigentümer ist der Aufrufer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<NavMeshTileRebaker.Result> rebakeTile(int tileX, int tileZ)` | Fordert den Neuaufbau einer Kachel an; kehrt sofort zurück (nur ein atomarer Zähler und ein Task-Submit). | `tileX`: Kachelindex X<br>`tileZ`: Kachelindex Z | Future mit dem Ergebnis | – |
| `List<CompletableFuture<NavMeshTileRebaker.Result>> invalidate(float minX, float minZ, float maxX, float maxZ)` | Markiert einen Weltbereich als verändert und baut alle berührten Kacheln neu. | `minX`: Minimum X (Meter)<br>`minZ`: Minimum Z (Meter)<br>`maxX`: Maximum X (Meter)<br>`maxZ`: Maximum Z (Meter) | je betroffener Kachel ein Future | – |
| `PolyMesh mesh(int tileX, int tileZ)` | Aktuell veröffentlichtes Mesh einer Kachel (lock-frei, für den Hauptthread). | `tileX`: Kachelindex X<br>`tileZ`: Kachelindex Z | Mesh oder `null`, wenn noch nichts gebaut wurde oder die Kachel leer ist | – |
| `long version(int tileX, int tileZ)` | Anzahl der Swaps einer Kachel. | `tileX`: Kachelindex X<br>`tileZ`: Kachelindex Z | Version (0 = nie veröffentlicht) | – |

## `NavMeshTileRebaker.GeometrySource`

```text
static interface NavMeshTileRebaker.GeometrySource
```

Liefert die Geometrie einer Kachel; wird auf dem Worker-Thread aufgerufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NavMeshTileRebaker.TileGeometry geometry(float minX, float minZ, float maxX, float maxZ)` | Liefert die Geometrie für den Bereich einer Kachel. | `minX`: Kachel-Minimum X (Meter)<br>`minZ`: Kachel-Minimum Z (Meter)<br>`maxX`: Kachel-Maximum X (Meter)<br>`maxZ`: Kachel-Maximum Z (Meter) | Geometrie; leer, wenn die Kachel keine Fläche enthält | – |

## `NavMeshTileRebaker.Result`

```text
static final record NavMeshTileRebaker.Result
```

Ergebnis eines Rebakes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tileX` | `int` | Kachelindex X |
| `tileZ` | `int` | Kachelindex Z |
| `published` | `boolean` | `true`, wenn das Ergebnis veröffentlicht wurde (`false`: überholt) |
| `workerNanos` | `long` | Rechenzeit auf dem Worker in Nanosekunden (Geometrie + Voxelisierung + Mesh) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int tileX, int tileZ, boolean published, long workerNanos)` | – | `tileX`<br>`tileZ`<br>`published`<br>`workerNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int tileX()` | – | – | – | – |
| `int tileZ()` | – | – | – | – |
| `boolean published()` | – | – | – | – |
| `long workerNanos()` | – | – | – | – |

## `NavMeshTileRebaker.TileGeometry`

```text
static final record NavMeshTileRebaker.TileGeometry
```

Dreiecksgeometrie einer Kachel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `verts` | `float[]` | Vertices (x, y, z) |
| `tris` | `int[]` | Dreiecksindizes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileGeometry(float[] verts, int[] tris)` | – | `verts`<br>`tris` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] verts()` | – | – | – | – |
| `int[] tris()` | – | – | – | – |

## `NavQueryFilter`

```text
final class NavQueryFilter
```

Kostenfaktoren und Ausschlüsse je Flächenart für eine Pfadsuche (`#4461`). Unveränderlich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `NavQueryFilter` | – | Alle Flächen erlaubt, Faktor 1. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NavQueryFilter exclude(NavArea area)` | Schließt eine Flächenart aus. | `area`: Flächenart | neuer Filter | – |
| `NavQueryFilter withCost(NavArea area, double factor)` | Setzt den Kostenfaktor einer Flächenart. | `area`: Flächenart<br>`factor`: Faktor `> 0` | neuer Filter | – |
| `boolean excludes(NavArea area)` | Ob die Flächenart gesperrt ist. | `area`: Flächenart | `true` wenn gesperrt | – |
| `double cost(NavArea area)` | Kostenfaktor. | `area`: Flächenart | Faktor | – |

## `OffMeshLink`

```text
final record OffMeshLink
```

Spezialverbindung eines NavMeshs außerhalb der Polygonnachbarschaft (`#4436`): Sprung, Leiter, Seilrutsche oder Tür. Ein Link kann bidirektional oder gerichtet (`start` → `end`) sein, verlangt eine Fähigkeits-Bitmaske des Agenten und verursacht zusätzliche Traversalkosten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `OffMeshLink.Kind` | Art der Verbindung |
| `start` | `Vec3` | Startpunkt (Weltkoordinaten) |
| `end` | `Vec3` | Endpunkt (Weltkoordinaten) |
| `bidirectional` | `boolean` | `true`: auch von `end` nach `start` nutzbar |
| `requiredFlags` | `int` | Fähigkeits-Bits (z. B. `CAN_JUMP`), die ein Agent alle besitzen muss |
| `extraCost` | `double` | zusätzliche Kosten für die Traversierung (zur Streckenlänge addiert, nicht negativ) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WALK` | `int` | `1` | Normales Laufen (jeder Agent). |
| `CAN_JUMP` | `int` | `2` | Agent darf springen. |
| `CAN_CLIMB` | `int` | `4` | Agent darf Leitern klettern. |
| `CAN_ZIPLINE` | `int` | `8` | Agent darf Seilrutschen nutzen. |
| `CAN_OPEN_DOORS` | `int` | `16` | Agent darf Türen öffnen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffMeshLink(OffMeshLink.Kind kind, Vec3 start, Vec3 end, boolean bidirectional, int requiredFlags, double extraCost)` | Prüft die Parameter. | `kind`: Art<br>`start`: Startpunkt<br>`end`: Endpunkt<br>`bidirectional`: beidseitig nutzbar<br>`requiredFlags`: erforderliche Fähigkeits-Bits<br>`extraCost`: Zusatzkosten (nicht negativ) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean usableBy(int agentFlags)` | Prüft, ob ein Agent mit den angegebenen Fähigkeiten den Link nutzen darf. | `agentFlags`: Fähigkeits-Bitmaske des Agenten | `true`, wenn alle `requiredFlags()` gesetzt sind | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `OffMeshLink.Kind kind()` | – | – | – | – |
| `Vec3 start()` | – | – | – | – |
| `Vec3 end()` | – | – | – | – |
| `boolean bidirectional()` | – | – | – | – |
| `int requiredFlags()` | – | – | – | – |
| `double extraCost()` | – | – | – | – |

## `OffMeshLink.Kind`

```text
static final enum OffMeshLink.Kind
```

Art der Spezialverbindung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung über Gräben oder von Kanten. |
| `LADDER` | Leiter. |
| `ZIPLINE` | Seilrutsche. |
| `DOOR` | Tür. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OffMeshLink.Kind[] values()` | – | – | – | – |
| `static OffMeshLink.Kind valueOf(String name)` | – | `name` | – | – |

## `OriginRebasable`

```text
interface OriginRebasable
```

Teilnehmer am Floating-Origin-Rebasing (`#3823`): Entities, Partikelpuffer, Physik-Bodies, Render-Matrizen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void rebase(double dx, double dy, double dz)` | Der Weltursprung wurde um `(dx, dy, dz)` verschoben; alle lokalen Positionen sind um genau diesen Betrag zu verringern. Die Verschiebung ist ganzzahlig quantisiert (siehe `OriginShiftManager`). | `dx`: Verschiebung X<br>`dy`: Verschiebung Y<br>`dz`: Verschiebung Z | – | – |

## `OriginRebasers`

```text
final class OriginRebasers
```

Fertige `OriginRebasable`-Adapter für die typischen Teilnehmer des Floating-Origin-Rebasings (`#3823`): Entity-Positionen, Partikelpuffer, Physik-Bodies und Render-Matrizen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OriginRebasable positions(Collection<Vector3d> positions)` | Doppelt genaue lokale Entity-Positionen (die Sammlung wird bei jedem Shift durchlaufen, darf also wachsen). | `positions`: lokale Positionen | Teilnehmer | – |
| `static OriginRebasable particles(float[] xyz, IntSupplier count)` | Partikelpuffer im Format `x, y, z` je Partikel (`float`). | `xyz`: Positionspuffer<br>`count`: liefert die aktuelle Anzahl lebender Partikel | Teilnehmer | – |
| `static OriginRebasable matrices(Collection<Matrix4f> matrices)` | Modell-/Weltmatrizen (Translation in `m30..m32`). | `matrices`: Matrizen | Teilnehmer | – |
| `static OriginRebasable physics(PhysicsWorld world)` | Alle Starrkörper einer Physikwelt über `PhysicsWorld#shiftOrigin(Vec3)`. | `world`: Physikwelt | Teilnehmer | – |

## `OriginShiftManager`

```text
final class OriginShiftManager
```

Floating-Origin-Rebasing-System (`#3823`). Die absolute Weltposition wird doppelt genau als `Vector3d` geführt: `welt = origin + lokal`. Alle Laufzeitsysteme arbeiten in lokalen Koordinaten nahe dem Ursprung. Entfernt sich der Fokus (Kamera/Spieler) weiter als die Schwellen-Distanz (Standard 4096 Einheiten) vom Ursprung, wird der Ursprung auf den Fokus verschoben und jeder registrierte `OriginRebasable` um denselben Betrag zurückversetzt. Verlustfreiheit: Die Verschiebung wird auf ein Vielfaches von `quantum` (Standard `1.0`, eine Zweierpotenz) gerundet. Für alle Positionen im Fokusbereich (`delta/2 <= lokal <= 2·delta` je Achse, also alles, was nach dem Shift näher am Ursprung liegt) ist `lokal - delta` nach dem Sterbenz-Lemma exakt; Relativlagen und Kollisionsabfragen dort bleiben bitgenau erhalten. Weit entfernte Objekte, deren lokale Koordinate durch den Shift betragsmäßig wächst, verlieren höchstens ein halbes ulp der neuen Koordinate.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_THRESHOLD` | `double` | `4096.0` | Standard-Schwellen-Distanz in Welteinheiten. |
| `DEFAULT_QUANTUM` | `double` | `1.0` | Standard-Quantisierung der Verschiebung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OriginShiftManager()` | Erzeugt einen Manager mit `DEFAULT_THRESHOLD` und `DEFAULT_QUANTUM`. | – | – |
| `OriginShiftManager(double threshold, double quantum)` | Erzeugt einen Manager. | `threshold`: Schwellen-Distanz (`> 0`)<br>`quantum`: Quantisierung der Verschiebung (Zweierpotenz `> 0`) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(OriginRebasable participant)` | Registriert einen Teilnehmer (Reihenfolge = Rebasing-Reihenfolge). | `participant`: Teilnehmer | – | – |
| `boolean unregister(OriginRebasable participant)` | Entfernt einen Teilnehmer. | `participant`: Teilnehmer | `true`, wenn er registriert war | – |
| `boolean update(double localFocusX, double localFocusY, double localFocusZ)` | Prüft den Fokus und verschiebt bei Überschreiten der Schwelle den Ursprung auf ihn. | `localFocusX`: Fokus X in lokalen Koordinaten<br>`localFocusY`: Fokus Y in lokalen Koordinaten<br>`localFocusZ`: Fokus Z in lokalen Koordinaten | `true`, wenn ein Shift stattfand | – |
| `boolean shiftBy(double dx, double dy, double dz)` | Verschiebt den Ursprung (quantisiert) um einen lokalen Versatz und rebased alle Teilnehmer. | `dx`: gewünschte Verschiebung X<br>`dy`: gewünschte Verschiebung Y<br>`dz`: gewünschte Verschiebung Z | `true`, wenn die quantisierte Verschiebung nicht null ist | – |
| `boolean shiftTo(Vector3dc world)` | Verschiebt den Ursprung (quantisiert) auf eine absolute Weltposition. | `world`: neue Ursprungsposition in Weltkoordinaten | `true`, wenn verschoben wurde | – |
| `Vector3d origin(Vector3d dest)` | Aktueller Weltursprung. | `dest`: Zielvektor | `dest` | – |
| `Vector3d totalShift(Vector3d dest)` | Summe aller bisherigen Verschiebungen. | `dest`: Zielvektor | `dest` | – |
| `Vector3d toWorld(double localX, double localY, double localZ, Vector3d dest)` | Weltposition aus lokalen Koordinaten (`origin + lokal`). | `localX`: lokal X<br>`localY`: lokal Y<br>`localZ`: lokal Z<br>`dest`: Zielvektor | `dest` | – |
| `Vector3d toLocal(Vector3dc world, Vector3d dest)` | Lokale doppelt genaue Koordinaten einer Weltposition. | `world`: Weltposition<br>`dest`: Zielvektor | `dest` | – |
| `Vector3f toLocal(Vector3dc world, Vector3f dest)` | Lokale `float`-Koordinaten (für Render-Matrizen) einer Weltposition; die Differenz wird doppelt genau gebildet und erst dann gerundet. | `world`: Weltposition<br>`dest`: Zielvektor | `dest` | – |
| `double threshold()` | Schwellen-Distanz. | – | Distanz | – |
| `double quantum()` | Quantisierung der Verschiebung. | – | Quantum | – |
| `long shiftCount()` | Anzahl bisheriger Shifts. | – | Anzahl | – |
| `int participantCount()` | Anzahl registrierter Teilnehmer. | – | Anzahl | – |

## `PolyMesh`

```text
final class PolyMesh
```

Konvexes Polygon-Mesh als Endprodukt der Recast-Pipeline (`#4424`). Jede Kontur wird per Ear-Clipping trianguliert, die Dreiecke werden gierig (längste gemeinsame Kante zuerst) zu konvexen Polygonen mit höchstens `maxVertsPerPoly` Ecken verschmolzen, Vertices geschweißt und Nachbarschaften über gemeinsame Kanten bestimmt. Sämtliche Rechnungen sind ganzzahlig; `hash()` ist daher plattformunabhängig.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NULL_INDEX` | `int` | `-1` | Kennung „kein Vertex / kein Nachbar“. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolyMesh(ContourSet contours, int maxVertsPerPoly, float[] bmin, float cs, float ch)` | Baut das Polygon-Mesh. | `contours`: Konturen<br>`maxVertsPerPoly`: maximale Eckenzahl<br>`bmin`: Weltursprung der Zellkoordinaten<br>`cs`: Zellgröße<br>`ch`: Zellhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Anzahl der Vertices. | – | Vertexanzahl | – |
| `int polygonCount()` | Anzahl der Polygone. | – | Polygonanzahl | – |
| `int maxVertsPerPoly()` | Maximale Eckenzahl je Polygon. | – | Eckenzahl | – |
| `int[] polygon(int poly)` | Vertex-Indizes eines Polygons. | `poly`: Polygonindex | Indizes (ohne `NULL_INDEX`-Auffüllung) | – |
| `int[] neighbors(int poly)` | Nachbarpolygone je Kante (Kante `k` verbindet Ecke `k` und `k + 1`). | `poly`: Polygonindex | Nachbarindizes oder `NULL_INDEX` | – |
| `int region(int poly)` | Region eines Polygons. | `poly`: Polygonindex | Regions-ID | – |
| `int[] vertexCell(int vertex)` | Ganzzahlige Zellkoordinaten eines Vertex. | `vertex`: Vertexindex | `(x, y, z)` | – |
| `float[] vertexWorld(int vertex)` | Weltkoordinaten eines Vertex. | `vertex`: Vertexindex | `(x, y, z)` in Metern | – |
| `boolean allPolygonsConvex()` | Prüft, ob alle Polygone strikt konvex und gegen den Uhrzeigersinn im Recast-Sinn orientiert sind. | – | `true`, wenn alle Polygone konvex sind | – |
| `long hash()` | Deterministischer 64-Bit-FNV-1a-Hash über Vertices, Polygone, Nachbarschaften und Regionen. | – | Hash | – |

## `PortalFrustum`

```text
final class PortalFrustum
```

Konvexes Sichtvolumen aus Halbräumen für das Portal-Clipping (`#3826`). Ein Punkt liegt innen, wenn für alle Ebenen `n·p + d >= 0` gilt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalFrustum(List<PortalFrustum.Plane> planes)` | Erzeugt ein Sichtvolumen aus Ebenen. | `planes`: Ebenen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortalFrustum perspective(Vec3 eye, Vec3 forward, Vec3 up, double fovYRadians, double aspect, double near, double far)` | Perspektivisches Kamera-Frustum. | `eye`: Kameraposition<br>`forward`: Blickrichtung<br>`up`: Oben-Vektor<br>`fovYRadians`: vertikaler Öffnungswinkel<br>`aspect`: Seitenverhältnis Breite/Höhe<br>`near`: Nahebene<br>`far`: Fernebene | Frustum | – |
| `static PortalFrustum throughPolygon(Vec3 eye, List<Vec3> polygon, PortalFrustum.Plane near)` | Sichtvolumen vom Auge durch ein konvexes Polygon (Portalöffnung), begrenzt durch eine Nahebene. | `eye`: Auge<br>`polygon`: konvexes Polygon (mindestens 3 Punkte)<br>`near`: Nahebene (typisch die Portalebene, Innenseite hinter dem Portal) | Frustum | – |
| `List<PortalFrustum.Plane> planes()` | Ebenen. | – | unveränderliche Liste | – |
| `boolean contains(Vec3 p)` | Ob ein Punkt innen liegt. | `p`: Punkt | `true` innen (inklusive Rand) | – |
| `boolean intersectsSphere(Vec3 center, double radius)` | Konservativer Kugeltest. | `center`: Mittelpunkt<br>`radius`: Radius | `false`, wenn die Kugel sicher außerhalb liegt | – |
| `List<Vec3> clip(List<Vec3> polygon)` | Schneidet ein konvexes Polygon gegen alle Ebenen (Sutherland-Hodgman). | `polygon`: Polygon | geclipptes Polygon (leer oder mindestens 3 Punkte) | – |
| `PortalFrustum translated(Vec3 offset)` | Verschiebt das Sichtvolumen (z. B. in das Koordinatensystem eines Ziel-Sublevels). | `offset`: Verschiebung | verschobenes Frustum | – |

## `PortalFrustum.Plane`

```text
static final record PortalFrustum.Plane
```

Halbraum-Ebene `n·p + d >= 0`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `normal` | `Vec3` | Einheitsnormale (zeigt ins Innere) |
| `d` | `double` | Abstandsterm |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plane(Vec3 normal, double d)` | Prüft die Normale. | `normal`: Normale<br>`d`: Abstandsterm | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortalFrustum.Plane through(Vec3 normal, Vec3 point)` | Ebene durch einen Punkt. | `normal`: Einheitsnormale ins Innere<br>`point`: Punkt auf der Ebene | Ebene | – |
| `double distance(Vec3 p)` | Vorzeichenbehafteter Abstand. | `p`: Punkt | Abstand (positiv = innen) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 normal()` | – | – | – | – |
| `double d()` | – | – | – | – |

## `PortalGraph`

```text
final class PortalGraph
```

Interior/Exterior-Portal-Graph (`#3826`): Räume (`WorldSpace`) als Knoten, bidirektionale `WorldPortal`s als Kanten. Bietet übergangslosen Entity-Transfer (`step(double)`) und rekursive Portal-Sichtbarkeit mit verengten Sichtvolumina und Stencil-Referenzen (`visibleSpaces`). Nicht thread-sicher; wird vom Simulations-Hauptthread fortgeschrieben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_STENCIL_VIEWS` | `int` | `255` | Größte zulässige Rekursionstiefe (8-Bit-Stencil). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalGraph()` | Erzeugt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WorldSpace addSpace(String name, WorldSpace.Kind kind)` | Legt einen Raum an. | `name`: Name<br>`kind`: Art | neuer Raum | – |
| `WorldPortal link(WorldSpace spaceA, Vec3 centerA, WorldSpace spaceB, Vec3 centerB, Vec3 normal, Vec3 up, double halfWidth, double halfHeight)` | Verbindet zwei Räume über ein rechteckiges Portal. | `spaceA`: Raum A (eigene Welt auf der Vorderseite, meist die Außenwelt)<br>`centerA`: Mittelpunkt in Koordinaten von A<br>`spaceB`: Raum B (eigene Welt auf der Rückseite, meist das Interior)<br>`centerB`: Mittelpunkt in Koordinaten von B<br>`normal`: Normale der Vorderseite<br>`up`: Oben-Richtung der Öffnung<br>`halfWidth`: halbe Breite<br>`halfHeight`: halbe Höhe | neues Portal | – |
| `List<WorldSpace> spaces()` | Alle Räume. | – | unveränderliche Liste | – |
| `List<WorldPortal> portalsOf(WorldSpace space)` | Alle Portale eines Raums. | `space`: Raum | unveränderliche Liste | – |
| `PortalTraveler spawn(long entityId, WorldSpace space, Vec3 position, Vec3 velocity)` | Fügt eine bewegte Entity hinzu. | `entityId`: eindeutige ID<br>`space`: Startraum<br>`position`: Position im Startraum<br>`velocity`: Geschwindigkeit | Entity | `IllegalArgumentException`: bei doppelter ID |
| `PortalTraveler traveler(long entityId)` | Entity über ihre ID. | `entityId`: ID | Entity oder `null` | – |
| `List<PortalTraveler> travelersIn(WorldSpace space)` | Entities in einem Raum (in Spawn-Reihenfolge). | `space`: Raum | neue Liste | – |
| `int step(double dt)` | Integriert alle Entities um `dt` und transferiert jede, deren Bewegungssegment ein Portal ihres Raums durch die Öffnung kreuzt, in den Zielraum (höchstens ein Transfer pro Entity und Schritt). | `dt`: Zeitschritt in Sekunden | Anzahl der Transfers | – |
| `List<PortalView> visibleSpaces(WorldSpace cameraSpace, Vec3 eye, PortalFrustum frustum, int maxDepth)` | Ermittelt rekursiv alle durch Portale sichtbaren Räume. Ein Portal wird nur betrachtet, wenn das Auge auf der eigenen Seite des Raums liegt und das (gegen das aktuelle Sichtvolumen geclippte) Öffnungspolygon nicht leer ist; das Sichtvolumen wird dann auf dieses Polygon verengt und in den Zielraum verschoben. | `cameraSpace`: Raum der Kamera<br>`eye`: Kameraposition in `cameraSpace`<br>`frustum`: Kamera-Sichtvolumen in `cameraSpace`<br>`maxDepth`: maximale Portaltiefe (`>= 0`) | Renderplan, Wurzel zuerst, Tiefensuche in Portalreihenfolge | – |

## `PortalTraveler`

```text
final class PortalTraveler
```

Eine bewegte Entity im `PortalGraph` (`#3826`). Beim Durchschreiten eines Portals wechselt nur der Raum und die Position wird verschoben; Entity-ID, Objektidentität und Geschwindigkeit bleiben erhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long entityId()` | Stabile Entity-ID. | – | ID | – |
| `WorldSpace space()` | Aktueller Raum. | – | Raum | – |
| `Vec3 position()` | Position in Koordinaten des aktuellen Raums. | – | Position | – |
| `Vec3 velocity()` | Lineare Geschwindigkeit (Einheiten pro Sekunde). | – | Geschwindigkeit | – |
| `void setVelocity(Vec3 velocity)` | Setzt die Geschwindigkeit. | `velocity`: neue Geschwindigkeit | – | – |
| `int transferCount()` | Anzahl bisheriger Portal-Transfers. | – | Anzahl | – |

## `PortalView`

```text
final record PortalView
```

Ein sichtbarer Raum im Portal-Renderplan (`#3826`). Der Wurzel-Eintrag ist der Kameraraum (Tiefe 0, kein Clip-Polygon); jeder weitere Eintrag entsteht durch den Blick durch eine Portalkette und wird per Stencil-Referenz `stencilRef()` auf das Clip-Polygon beschränkt (bzw. in ein eigenes Render-Target gezeichnet).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `space` | `WorldSpace` | sichtbarer Raum |
| `depth` | `int` | Rekursionstiefe (Anzahl durchquerter Portale) |
| `stencilRef` | `int` | eindeutiger Stencil-Referenzwert (`0` = Wurzel) |
| `eye` | `Vec3` | Kameraposition in Koordinaten von `space` |
| `frustum` | `PortalFrustum` | auf die Portalöffnung verengtes Sichtvolumen in Koordinaten von `space` |
| `clipPolygon` | `List<Vec3>` | sichtbarer Teil der letzten Portalöffnung in Koordinaten von `space` (leer für die Wurzel) |
| `portalPath` | `List<Integer>` | IDs der durchquerten Portale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalView(WorldSpace space, int depth, int stencilRef, Vec3 eye, PortalFrustum frustum, List<Vec3> clipPolygon, List<Integer> portalPath)` | Kopiert die Listen unveränderlich. | `space`: Raum<br>`depth`: Tiefe<br>`stencilRef`: Stencil-Referenz<br>`eye`: Kamera<br>`frustum`: Sichtvolumen<br>`clipPolygon`: Clip-Polygon<br>`portalPath`: Portalpfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean mayShow(Vec3 center, double radius)` | Ob eine Kugel in diesem Raum durch die Portalkette sichtbar sein kann (Sichtbarkeits-Clipping). | `center`: Mittelpunkt in Koordinaten von `space`<br>`radius`: Radius | `true`, wenn die Kugel das verengte Sichtvolumen schneidet | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `WorldSpace space()` | – | – | – | – |
| `int depth()` | – | – | – | – |
| `int stencilRef()` | – | – | – | – |
| `Vec3 eye()` | – | – | – | – |
| `PortalFrustum frustum()` | – | – | – | – |
| `List<Vec3> clipPolygon()` | – | – | – | – |
| `List<Integer> portalPath()` | – | – | – | – |

## `TerrainColliderGenerator`

```text
final class TerrainColliderGenerator
```

Kachelbasierter Generator statischer Physik-Heightfield-Kollider aus einer `HeightSource` (`#3838`). Die Heightmap wird in Chunks zu je `chunkCells × chunkCells` Zellen zerlegt; benachbarte Chunks teilen ihre Randsamples, sodass keine Nähte entstehen. Der Aufbau der `HeightfieldShape`s läuft asynchron auf einem `Executor`; das Anlegen der Körper in der `PhysicsWorld` geschieht ausschließlich im Aufrufer-Thread über `integrate(int)` (die Physikwelt ist nicht thread-sicher). Synchronisation zum visuellen Terrain: Die Kollider verwenden dieselben Rasterpunkte, denselben Rasterabstand (`HeightSource#spacing()`), dieselbe Diagonale je Zelle (von `(x, z)` nach `(x+1, z+1)`, wie das CDLOD-Gittermesh) und dieselbe vertikale Skalierung wie die GPU. Nach Editor-Deltas (`heightsChanged`) oder einer neuen Skalierung (`setVerticalScale`) werden die betroffenen Chunks neu aufgebaut; veraltete Ergebnisse (Generationszähler) werden verworfen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TerrainColliderGenerator(PhysicsWorld world, TerrainColliderGenerator.HeightSource map, int chunkCells, double originX, double originY, double originZ, Executor executor)` | Erzeugt den Generator (ohne bereits Chunks zu bauen). | `world`: Physikwelt, in der die statischen Körper angelegt werden<br>`map`: Höhenquelle des visuellen Terrains<br>`chunkCells`: Zellen je Chunk-Seite (mindestens 1)<br>`originX`: Weltposition des Samples `(0, 0)` in X<br>`originY`: vertikaler Versatz des Terrains<br>`originZ`: Weltposition des Samples `(0, 0)` in Z<br>`executor`: Ausführung des asynchronen Chunk-Aufbaus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int chunksX()` | Anzahl Chunks in X. | – | Chunks je Zeile | – |
| `int chunksZ()` | Anzahl Chunks in Z. | – | Chunks je Spalte | – |
| `double verticalScale()` | Aktuelle vertikale Skalierung. | – | Faktor auf die Heightmap-Werte | – |
| `void start()` | Startet den asynchronen Aufbau aller Chunks (Aufrufer-Thread). | – | – | – |
| `void setVerticalScale(double scale)` | Setzt die vertikale Skalierung des visuellen Terrains und baut alle Chunks neu. | `scale`: neuer Faktor (positiv) | – | – |
| `void heightsChanged(int x0, int z0, int w, int h)` | Meldet geänderte Rasterpunkte (Editor-Delta) und baut die betroffenen Chunks neu. | `x0`: erster Samplespalte<br>`z0`: erste Samplezeile<br>`w`: Breite in Samples<br>`h`: Höhe in Samples | – | – |
| `int integrate(int maxChunks)` | Legt fertig gebaute Chunks als statische Körper an (Physik-Thread). | `maxChunks`: Obergrenze je Aufruf (Frame-Budget) | Anzahl in der Welt angelegter bzw. ersetzter Körper | – |
| `boolean isComplete()` | Gibt an, ob alle angeforderten Chunks gebaut und integriert wurden. | – | `true`, wenn nichts mehr aussteht | – |
| `RigidBody body(int cx, int cz)` | Körper eines Chunks. | `cx`: Chunk-Spalte<br>`cz`: Chunk-Zeile | Körper oder `null`, solange nicht integriert | – |
| `int bodyCount()` | Anzahl integrierter Chunk-Körper. | – | Zahl nicht-`null` Körper | – |
| `double heightAt(double worldX, double worldZ)` | Höhe des physikalischen Heightfields an einer Weltposition. | `worldX`: Welt X<br>`worldZ`: Welt Z | Höhe (Welt Y) oder `NaN` außerhalb oder in nicht integrierten Chunks | – |

## `TerrainColliderGenerator.HeightSource`

```text
static interface TerrainColliderGenerator.HeightSource
```

Höhenquelle des visuellen Terrains (Adapter z. B. für `graphics.TerrainHeightmap`; das Paket `world` hängt nicht von `graphics` ab).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int samplesX()` | Samples in X. | – | Anzahl (mindestens 2) | – |
| `int samplesZ()` | Samples in Z. | – | Anzahl (mindestens 2) | – |
| `double spacing()` | Rasterabstand. | – | Abstand in Metern | – |
| `void readRect(int x0, int z0, int w, int h, float[] out)` | Liest ein Rechteck zeilenweise. | `x0`: erste Spalte<br>`z0`: erste Zeile<br>`w`: Breite<br>`h`: Höhe<br>`out`: Ziel (`w * h`) | – | – |

## `TileChunk16x16`

```text
final class TileChunk16x16
```

Speicherkompakter 16×16-Tile-Chunk (`#3824`): Tile-IDs als `short[256]` (ID `0` = leer), Transformationsflags (`FLIP_X`, `FLIP_Y`, `ROT_90`) als erst bei Bedarf angelegtes `byte[256]` und ein Dirty-Flag für inkrementelle Neuaufbauten (Mesh/Collider).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIZE` | `int` | `16` | Kantenlänge in Tiles. |
| `AREA` | `int` | `256` | Tiles pro Chunk. |
| `FLIP_X` | `int` | `1` | Horizontal gespiegelt. |
| `FLIP_Y` | `int` | `2` | Vertikal gespiegelt. |
| `ROT_90` | `int` | `4` | Um 90° im Uhrzeigersinn gedreht (vor den Spiegelungen angewandt). |
| `FLAG_MASK` | `int` | `7` | Maske aller gültigen Flags. |
| `MAX_TILE_ID` | `int` | `65535` | Größte Tile-ID (`short` vorzeichenlos interpretiert). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileChunk16x16()` | Erzeugt einen leeren, sauberen Chunk. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int tileId(int localX, int localY)` | Tile-ID an einer lokalen Position. | `localX`: X in `[0, 16)`<br>`localY`: Y in `[0, 16)` | ID (`0` = leer) | – |
| `int flags(int localX, int localY)` | Transformationsflags an einer lokalen Position. | `localX`: X in `[0, 16)`<br>`localY`: Y in `[0, 16)` | Flags | – |
| `boolean set(int localX, int localY, int tileId, int tileFlags)` | Setzt ein Tile; markiert den Chunk nur bei tatsächlicher Änderung als dirty. Leere Tiles (ID `0`) tragen keine Flags; übergebene Flags werden dann verworfen. | `localX`: X in `[0, 16)`<br>`localY`: Y in `[0, 16)`<br>`tileId`: ID in `[0, 65535]`<br>`tileFlags`: Flags (Teilmenge von `FLAG_MASK`) | `true`, wenn sich ID oder Flags geändert haben | `IllegalArgumentException`: bei ungültiger ID oder Flags |
| `boolean isDirty()` | Ob seit dem letzten `clearDirty()` eine Änderung erfolgte. | – | Dirty-Flag | – |
| `void clearDirty()` | Setzt das Dirty-Flag zurück (nach dem Neuaufbau). | – | – | – |
| `boolean isEmpty()` | Ob kein Tile belegt ist. | – | `true` bei leerem Chunk | – |
| `int nonEmptyCount()` | Anzahl belegter Tiles. | – | Anzahl | – |
| `long estimatedBytes()` | Geschätzte Heap-Belegung (Objektkopf, Felder, Arrays mit 16-Byte-Kopf, 8-Byte-Ausrichtung). | – | Bytes | – |

## `TileLayer`

```text
final class TileLayer
```

Eine Tilemap-Ebene aus `TileChunk16x16`-Chunks (`#3824`). Chunks werden erst beim ersten Schreiben angelegt; eine leere Ebene belegt nur das Referenz-Array der Chunks. Geänderte Chunks werden in Reihenfolge ihrer ersten Änderung in einer Dirty-Liste geführt und per `rebuildDirty(ChunkRebuilder)` inkrementell neu aufgebaut.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileLayer(String name, int width, int height)` | Erzeugt eine leere Ebene. | `name`: Ebenenname<br>`width`: Breite in Tiles (`>= 1`)<br>`height`: Höhe in Tiles (`>= 1`) | `IllegalArgumentException`: bei ungültigen Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Ebenenname. | – | Name | – |
| `int width()` | Breite in Tiles. | – | Breite | – |
| `int height()` | Höhe in Tiles. | – | Höhe | – |
| `int chunksX()` | Chunks entlang X. | – | Anzahl | – |
| `int chunksY()` | Chunks entlang Y. | – | Anzahl | – |
| `int tileId(int x, int y)` | Tile-ID an einer Position. | `x`: Tile X<br>`y`: Tile Y | ID (`0` = leer) | – |
| `int tileFlags(int x, int y)` | Transformationsflags an einer Position. | `x`: Tile X<br>`y`: Tile Y | Flags | – |
| `boolean setTile(int x, int y, int tileId)` | Setzt ein Tile ohne Flags. | `x`: Tile X<br>`y`: Tile Y<br>`tileId`: ID | `true` bei Änderung | – |
| `boolean setTile(int x, int y, int tileId, int tileFlags)` | Setzt ein Tile; markiert genau den betroffenen Chunk als dirty, wenn sich etwas ändert. | `x`: Tile X<br>`y`: Tile Y<br>`tileId`: ID<br>`tileFlags`: Transformationsflags | `true` bei Änderung | – |
| `TileChunk16x16 chunk(int chunkX, int chunkY)` | Chunk an einer Chunk-Koordinate. | `chunkX`: Chunk X<br>`chunkY`: Chunk Y | Chunk oder `null`, wenn nie beschrieben | – |
| `int allocatedChunkCount()` | Anzahl angelegter Chunks. | – | Anzahl | – |
| `int dirtyChunkCount()` | Anzahl als dirty markierter Chunks. | – | Anzahl | – |
| `boolean isChunkDirty(int chunkX, int chunkY)` | Ob ein Chunk dirty ist. | `chunkX`: Chunk X<br>`chunkY`: Chunk Y | Dirty-Flag | – |
| `int rebuildDirty(TileLayer.ChunkRebuilder rebuilder)` | Baut alle dirty Chunks in Reihenfolge ihrer ersten Änderung neu auf und setzt ihr Flag zurück. | `rebuilder`: Rückruf | Anzahl neu aufgebauter Chunks | – |
| `void readRegion(int x, int y, int w, int h, short[] ids, byte[] flags)` | Liest ein Rechteck zeilenweise in Puffer der Länge `w * h`. | `x`: Start X<br>`y`: Start Y<br>`w`: Breite<br>`h`: Höhe<br>`ids`: Ziel für IDs<br>`flags`: Ziel für Flags | – | – |
| `void writeRegion(int x, int y, int w, int h, short[] ids, byte[] flags)` | Schreibt ein Rechteck aus zeilenweisen Puffern der Länge `w * h`. | `x`: Start X<br>`y`: Start Y<br>`w`: Breite<br>`h`: Höhe<br>`ids`: IDs<br>`flags`: Flags | – | – |
| `long estimatedBytes()` | Geschätzte Heap-Belegung der Ebene (Referenz-Array mit 4-Byte-Referenzen, angelegte Chunks, Dirty-Liste). | – | Bytes | – |
| `long contentHash()` | Inhalts-Hash (FNV-1a) über alle nicht leeren Chunks samt Position; unabhängig davon, ob leere Chunks angelegt sind. | – | Hash | – |

## `TileLayer.ChunkRebuilder`

```text
static interface TileLayer.ChunkRebuilder
```

Rückruf für den inkrementellen Neuaufbau eines geänderten Chunks.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void rebuild(int chunkX, int chunkY, TileChunk16x16 chunk)` | Baut einen Chunk neu auf (Mesh, Collider …). | `chunkX`: Chunk-Koordinate X<br>`chunkY`: Chunk-Koordinate Y<br>`chunk`: Chunk | – | – |

## `TileLayerStack`

```text
final class TileLayerStack
```

Geordneter Stapel gleich großer `TileLayer`-Ebenen (`#3824`); Index `0` liegt ganz unten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileLayerStack(int width, int height)` | Erzeugt einen leeren Stapel. | `width`: Breite in Tiles<br>`height`: Höhe in Tiles | `IllegalArgumentException`: bei ungültigen Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TileLayer addLayer(String name)` | Fügt oben eine leere Ebene hinzu. | `name`: eindeutiger Name | neue Ebene | `IllegalArgumentException`: bei doppeltem Namen |
| `TileLayer layer(int index)` | Ebene über ihren Index. | `index`: Index (`0` = unten) | Ebene | – |
| `TileLayer layer(String name)` | Ebene über ihren Namen. | `name`: Name | Ebene | `IllegalArgumentException`: wenn unbekannt |
| `List<TileLayer> layers()` | Alle Ebenen von unten nach oben. | – | unveränderliche Sicht | – |
| `int layerCount()` | Anzahl der Ebenen. | – | Anzahl | – |
| `int width()` | Breite in Tiles. | – | Breite | – |
| `int height()` | Höhe in Tiles. | – | Höhe | – |
| `int topLayerAt(int x, int y)` | Index der obersten Ebene mit belegtem Tile an einer Position. | `x`: Tile X<br>`y`: Tile Y | Ebenenindex oder `-1`, wenn überall leer | – |
| `int dirtyChunkCount()` | Summe der dirty Chunks über alle Ebenen. | – | Anzahl | – |
| `int rebuildDirty(TileLayerStack.LayerChunkRebuilder rebuilder)` | Baut alle dirty Chunks aller Ebenen neu auf. | `rebuilder`: Rückruf | Anzahl neu aufgebauter Chunks | – |
| `long estimatedBytes()` | Geschätzte Heap-Belegung aller Ebenen. | – | Bytes | – |
| `long contentHash()` | Inhalts-Hash über alle Ebenen (Namen und Inhalte). | – | Hash | – |

## `TileLayerStack.LayerChunkRebuilder`

```text
static interface TileLayerStack.LayerChunkRebuilder
```

Rückruf für den inkrementellen Neuaufbau eines geänderten Chunks einer Ebene.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void rebuild(int layerIndex, int chunkX, int chunkY, TileChunk16x16 chunk)` | Baut einen Chunk neu auf. | `layerIndex`: Ebenenindex<br>`chunkX`: Chunk X<br>`chunkY`: Chunk Y<br>`chunk`: Chunk | – | – |

## `TileProjection`

```text
final class TileProjection
```

Einheitlicher Adapter zwischen Kachelkoordinaten und Weltkoordinaten für orthogonale, isometrische (2:1-Diamond), gestaffelt-isometrische und hexagonale (Pointy-/Flat-Top) Raster inklusive Screen-to-Tile-Picking (`#3830`). Konvention: `tileToWorld(int, int)` liefert den Mittelpunkt der Kachel; Kachel `(0, 0)` liegt mit ihrem Mittelpunkt im Ursprung, die Y-Achse zeigt nach unten (Bildschirmkonvention). Alle Modi unterstützen negative Koordinaten. Die Hex-Raster verwenden „Odd-R“- (Pointy) bzw. „Odd-Q“-Offsetkoordinaten (ungerade Zeilen bzw. Spalten sind um eine halbe Kachel versetzt), die gestaffelte Isometrie versetzt ungerade Zeilen um eine halbe Kachelbreite (Tiled-Konvention, Stagger-Achse Y). Bei Hex-Rastern mit ungleichmäßigem Seitenverhältnis wird das Raster affin gestreckt, Picking bleibt exakt. Unveränderlich und thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileProjection(TileProjection.Mode mode, double tileWidth, double tileHeight)` | Erzeugt eine Projektion. | `mode`: Projektionsmodus<br>`tileWidth`: Kachelbreite (positiv, bei Hex: Flachbreite der umschließenden Box)<br>`tileHeight`: Kachelhöhe (positiv) | `IllegalArgumentException`: bei nicht positiver Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TileProjection.Mode mode()` | Projektionsmodus. | – | Modus | – |
| `double tileWidth()` | Kachelbreite. | – | Breite | – |
| `double tileHeight()` | Kachelhöhe. | – | Höhe | – |
| `TileProjection.WorldPos tileToWorld(int tx, int ty)` | Mittelpunkt einer Kachel in Weltkoordinaten. | `tx`: Kachelspalte<br>`ty`: Kachelzeile | Weltposition des Kachelmittelpunkts | – |
| `TileProjection.TilePos worldToTile(double wx, double wy)` | Kachel unter einem Weltpunkt (Picking). | `wx`: Weltposition X<br>`wy`: Weltposition Y | Kachelkoordinate | – |

## `TileProjection.Mode`

```text
static final enum TileProjection.Mode
```

Projektionsmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ORTHOGONAL` | Rechteckraster. |
| `ISOMETRIC` | Isometrisches 2:1-Diamantraster, `x` nach rechts-unten, `y` nach links-unten. |
| `STAGGERED_ISOMETRIC` | Gestaffelt-isometrisch (Diamant-Kacheln in versetzten Zeilen). |
| `HEX_POINTY` | Hexagone mit Spitze nach oben, Odd-R-Offset. |
| `HEX_FLAT` | Hexagone mit flacher Oberkante, Odd-Q-Offset. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TileProjection.Mode[] values()` | – | – | – | – |
| `static TileProjection.Mode valueOf(String name)` | – | `name` | – | – |

## `TileProjection.TilePos`

```text
static final record TileProjection.TilePos
```

Kachelkoordinate.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Spalte |
| `y` | `int` | Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TilePos(int x, int y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `TileProjection.WorldPos`

```text
static final record TileProjection.WorldPos
```

Weltkoordinate.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | horizontale Position |
| `y` | `double` | vertikale Position (nach unten wachsend) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldPos(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `WangTileSolver`

```text
final class WangTileSolver
```

Stochastischer Wang-Tile-Solver für 2-Kanten- und 2-Ecken-Sets (`#3829`). Ein Wang-Tile trägt an seinen vier Kanten (`Mode#EDGE`: Nord, Ost, Süd, West) oder an seinen vier Ecken (`Mode#CORNER`: Nordost, Südost, Südwest, Nordwest) Farbwerte. Benachbarte Kacheln müssen an der gemeinsamen Kante bzw. in den gemeinsamen Eckpunkten dieselbe Farbe tragen. Der Solver füllt das Feld zeilenweise; unter allen passenden Kacheln wird gewichtet gezogen (ohne Zurücklegen). Läuft die Suche in eine Sackgasse, geht sie chronologisch zurück und probiert die nächste Kachel. Alle Zufallsentscheidungen stammen aus einem `SplitMix64`-Strom des Seeds – gleiche Eingaben liefern bitidentische Felder. Nicht thread-sicher während `solve(int, int, long)`; die Kachelliste ist unveränderlich.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WangTileSolver(WangTileSolver.Mode mode, List<WangTileSolver.Tile> tiles)` | Erzeugt einen Solver. | `mode`: Kanten- oder Ecken-Modus<br>`tiles`: Kachelsatz (mindestens eine Kachel) | `IllegalArgumentException`: bei leerem Satz |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<WangTileSolver.Tile> completeSet(int colors, double weight)` | Erzeugt den vollständigen Satz aller `colors^4` Kachel-Kombinationen (z. B. 16 Kacheln bei 2 Farben). | `colors`: Anzahl der Farben (1..8)<br>`weight`: einheitliches Gewicht | alle Kacheln in lexikografischer Reihenfolge | – |
| `WangTileSolver.Mode mode()` | Modus des Solvers. | – | Kanten- oder Ecken-Modus | – |
| `List<WangTileSolver.Tile> tiles()` | Kachelsatz. | – | unveränderliche Liste | – |
| `void setStepBudgetPerCell(long stepsPerCell)` | Setzt das Rückverfolgungs-Budget (Schritte je Zelle); danach scheitert die Suche. | `stepsPerCell`: Budget je Zelle (mindestens 1) | – | – |
| `int[] solve(int width, int height, long seed)` | Erzeugt ein Feld. | `width`: Breite in Kacheln<br>`height`: Höhe in Kacheln<br>`seed`: deterministischer Seed | Kachelindizes (Zeile für Zeile) in `tiles()` | `IllegalStateException`: wenn der Satz das Feld nicht innerhalb des Budgets lückenlos füllen kann |
| `int countViolations(int[] field, int width, int height)` | Zählt Kanten- bzw. Eck-Verletzungen eines Feldes (Referenzprüfung, 0 bei gültigem Ergebnis). | `field`: Kachelindizes (Zeile für Zeile)<br>`width`: Breite<br>`height`: Höhe | Anzahl der nicht passenden Nachbarschaften | – |

## `WangTileSolver.Mode`

```text
static final enum WangTileSolver.Mode
```

Art der Randbedingung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EDGE` | Kanten-Farben in der Reihenfolge Nord, Ost, Süd, West. |
| `CORNER` | Ecken-Farben in der Reihenfolge Nordost, Südost, Südwest, Nordwest. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WangTileSolver.Mode[] values()` | – | – | – | – |
| `static WangTileSolver.Mode valueOf(String name)` | – | `name` | – | – |

## `WangTileSolver.Tile`

```text
static final record WangTileSolver.Tile
```

Eine Wang-Kachel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `c0` | `int` | Nord (EDGE) bzw. Nordost (CORNER) |
| `c1` | `int` | Ost (EDGE) bzw. Südost (CORNER) |
| `c2` | `int` | Süd (EDGE) bzw. Südwest (CORNER) |
| `c3` | `int` | West (EDGE) bzw. Nordwest (CORNER) |
| `weight` | `double` | Auswahlgewicht (größer als 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tile(int c0, int c1, int c2, int c3, double weight)` | Prüft das Gewicht. | `c0`<br>`c1`<br>`c2`<br>`c3`<br>`weight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int c0()` | – | – | – | – |
| `int c1()` | – | – | – | – |
| `int c2()` | – | – | – | – |
| `int c3()` | – | – | – | – |
| `double weight()` | – | – | – | – |

## `WfcSocketRules`

```text
final class WfcSocketRules
```

D4-Symmetrie-Ableitung und Adjazenz-Validierung für WFC-Kacheln (`#4444`). `deriveD4` erzeugt aus Basiskacheln mit Sockel-Tags alle rotierten und gespiegelten Varianten (doppelte Sockel-Muster werden zusammengefasst, das Gesamtgewicht der Basiskachel bleibt erhalten). `validate` prüft vor der Laufzeit, ob jede Kachel in einem unendlichen Gitter platzierbar ist: zunächst direkt (jeder Sockel braucht eine passende Gegenkachel, sonst `{@value #CODE_DEAD_SOCKET}`), dann über einen Arc-Consistency-Fixpunkt (Kacheln, deren Nachbarn sich gegenseitig wegbrechen: `{@value #CODE_RULE_CYCLE}`). Bleibt keine Kachel übrig, meldet der Validator `{@value #CODE_UNSATISFIABLE}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_INVALID` | `String` | `"KAG-WFC-001"` | Ungültige Kachel- oder Dateidefinition. |
| `CODE_DEAD_SOCKET` | `String` | `"KAG-WFC-004"` | Tote Sockel-Konfiguration: ein Sockel hat keine passende Gegenkachel. |
| `CODE_RULE_CYCLE` | `String` | `"KAG-WFC-005"` | Kachel fällt über einen nicht erfüllbaren Regelzyklus weg. |
| `CODE_UNSATISFIABLE` | `String` | `"KAG-WFC-006"` | Kein Tile des Satzes ist platzierbar. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean matches(String a, String b)` | Prüft, ob zwei Sockel-Tags aneinander passen. | `a`: Sockel der einen Kachel<br>`b`: Sockel der gegenüberliegenden Kachel | `true` bei Übereinstimmung | – |
| `static List<WfcTile> deriveD4(List<WfcTile> tiles)` | Leitet alle D4-Varianten ab. | `tiles`: Basiskacheln | abgeleitete Kacheln; Identität = Basisname, sonst `<name>#r<90\|180\|270>` bzw. `#m<0\|90\|180\|270>` für gespiegelte | – |
| `static WfcTileSet buildTileSet(List<WfcTile> derived)` | Baut aus bereits abgeleiteten Kacheln einen 2D-`WfcTileSet`. | `derived`: Kacheln (z. B. aus `deriveD4`) | Tile-Satz in Reihenfolge der Liste | – |
| `static List<WfcSocketRules.Diagnostic> validate(List<WfcTile> base)` | Validiert Basiskacheln (nach D4-Ableitung). | `base`: Basiskacheln | Diagnosen; leer, wenn der Satz in Ordnung ist | – |
| `static List<WfcTile> loadJson(Path file)` | Lädt Basiskacheln aus einer `.wfc.json`-Datei: `{"tiles":[{"name":"a","n":"x","e":"x","s":"x","w":"x","weight":1,"symmetry":"D4"}]}`. | `file`: Datei | Kacheln | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: bei ungültigem Inhalt |
| `static List<WfcSocketRules.Diagnostic> validateTree(Path root)` | Validiert alle `*.wfc.json`-Dateien unter einem Verzeichnis (Build-Schritt). | `root`: Wurzelverzeichnis (darf fehlen) | Diagnosen aller Dateien | `IOException`: bei Lesefehlern des Verzeichnisbaums |

## `WfcSocketRules.Diagnostic`

```text
static final record WfcSocketRules.Diagnostic
```

Diagnosemeldung des Validators.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode `KAG-WFC-nnn` |
| `tile` | `String` | betroffene Kachel (oder Dateiname bzw. leer) |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, String tile, String message)` | – | `code`<br>`tile`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String tile()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `WfcSolver`

```text
final class WfcSolver
```

Konfliktgesteuerter Wave-Function-Collapse-Solver für 2D- und 3D-Tile-Grids (`#4443`). Jede Zelle hält eine Bitmenge möglicher Kacheln. Gewählt wird stets die Zelle mit der kleinsten Shannon-Entropie `H = ln(Σw) − Σ(w·ln w)/Σw` über einen Min-Heap (veraltete Einträge werden per Versionszähler verworfen; ein fester, seed-abhängiger Rauschterm bricht Gleichstände). Nach jeder Wahl propagiert eine Arc-Consistency-Schleife die Einschränkungen auf die Nachbarn. Bei einem Widerspruch werden alle Änderungen über ein Trail-Protokoll zurückgenommen, die zuletzt gewählte Kachel ausgeschlossen und die nächste probiert (chronologisches Backtracking). Alle Zufallsentscheidungen stammen aus `SplitMix64`; gleicher Seed liefert dasselbe Ergebnis. Der Solver ist zustandslos zwischen den Aufrufen und damit thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_BACKTRACKS` | `int` | `20000` | Standardgrenze für Rücksprünge. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WfcSolver(WfcTileSet set)` | Erzeugt einen Solver. | `set`: Tile-Satz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WfcSolver.Result solve(int width, int height, long seed)` | Löst ein 2D-Gitter. | `width`: Breite<br>`height`: Höhe<br>`seed`: Seed | Ergebnis | – |
| `WfcSolver.Result solve(int width, int height, int depth, long seed, int maxBacktracks)` | Löst ein 2D- oder 3D-Gitter. | `width`: Breite (x)<br>`height`: Höhe (y)<br>`depth`: Tiefe (z), 1 für 2D<br>`seed`: Seed<br>`maxBacktracks`: Obergrenze für Rücksprünge (danach Misserfolg) | Ergebnis | – |

## `WfcSolver.Result`

```text
static final record WfcSolver.Result
```

Ergebnis eines Solver-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `solved` | `boolean` | `true`, wenn jede Zelle widerspruchsfrei belegt wurde |
| `tiles` | `int[]` | Kachelindex je Zelle (`x + w * (y + h * z)`), bei Misserfolg `null` |
| `backtracks` | `int` | Anzahl der aufgelösten Widersprüche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(boolean solved, int[] tiles, int backtracks)` | – | `solved`<br>`tiles`<br>`backtracks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean solved()` | – | – | – | – |
| `int[] tiles()` | – | – | – | – |
| `int backtracks()` | – | – | – | – |

## `WfcTile`

```text
final record WfcTile
```

Basis-Kachel mit Sockel-Tags an den vier Kanten (`#4444`). Ein Sockel-Tag ist ein Name. Ein Name ohne Vorzeichen ist symmetrisch und passt zu sich selbst (`"road"` ↔ `"road"`). Ein Name mit Suffix `+` oder `-` ist chiral und passt nur zum Gegenstück mit umgekehrtem Vorzeichen (`"arc+"` ↔ `"arc-"`); das Vorzeichen wird im Uhrzeigersinn entlang der Kante gelesen. Rotation erhält Vorzeichen, Spiegelung kehrt sie um.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `north` | `String` | Sockel Nord (−y) |
| `east` | `String` | Sockel Ost (+x) |
| `south` | `String` | Sockel Süd (+y) |
| `west` | `String` | Sockel West (−x) |
| `weight` | `double` | Auswahlgewicht (größer als 0) |
| `symmetry` | `WfcTile.Symmetry` | Symmetrieklasse, aus der Varianten abgeleitet werden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WfcTile(String name, String north, String east, String south, String west, double weight, WfcTile.Symmetry symmetry)` | – | `name`<br>`north`<br>`east`<br>`south`<br>`west`<br>`weight`<br>`symmetry` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String north()` | – | – | – | – |
| `String east()` | – | – | – | – |
| `String south()` | – | – | – | – |
| `String west()` | – | – | – | – |
| `double weight()` | – | – | – | – |
| `WfcTile.Symmetry symmetry()` | – | – | – | – |

## `WfcTile.Symmetry`

```text
static final enum WfcTile.Symmetry
```

Symmetrieklasse der Variantenableitung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Nur die Kachel selbst. |
| `ROTATE` | Die vier Drehungen (C4). |
| `D4` | Alle acht Elemente der Diedergruppe D4 (Drehungen und Spiegelungen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WfcTile.Symmetry[] values()` | – | – | – | – |
| `static WfcTile.Symmetry valueOf(String name)` | – | `name` | – | – |

## `WfcTileSet`

```text
final class WfcTileSet
```

Tile-Satz für den `WfcSolver` (`#4443`): Gewichte und Adjazenzregeln je Richtung. Richtungen: `0 = +x`, `1 = -x`, `2 = +y`, `3 = -y`, `4 = +z`, `5 = -z`; die Gegenrichtung ist `dir ^ 1`. 2D-Sätze verwenden die Richtungen 0–3, 3D-Sätze 0–5. Adjazenzen werden stets symmetrisch eingetragen. Nach der Konfiguration nur noch lesend verwenden (thread-sicher).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WfcTileSet(int dimensions, double[] weights)` | Erzeugt einen leeren Satz ohne erlaubte Nachbarschaften. | `dimensions`: 2 oder 3<br>`weights`: Auswahlgewicht je Kachel (alle größer als 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void allow(int dir, int a, int b)` | Erlaubt, dass Kachel `b` in Richtung `dir` neben Kachel `a` liegt (und umgekehrt). | `dir`: Richtung von `a` nach `b`<br>`a`: Kachelindex<br>`b`: Kachelindex | – | – |
| `boolean isAllowed(int dir, int a, int b)` | Prüft eine Nachbarschaft. | `dir`: Richtung von `a` nach `b`<br>`a`: Kachelindex<br>`b`: Kachelindex | `true`, wenn erlaubt | – |
| `int tileCount()` | Anzahl der Kacheltypen. | – | Anzahl | – |
| `int dimensions()` | Dimension des Satzes. | – | 2 oder 3 | – |
| `double weight(int tile)` | Gewicht einer Kachel. | `tile`: Kachelindex | Gewicht | – |

## `WorldGridCell`

```text
final class WorldGridCell
```

Eine Zelle des WorldPartition-Rasters (`#3822`): ganzzahlige Rasterkoordinate, achsenparallele Weltgrenzen, deklarierte Abhängigkeiten (gemeinsam genutzte Assets) und der vom `WorldStreamingScheduler` gepflegte Streaming-Zustand. Zustand und Abhängigkeiten werden nur vom Hauptthread verändert; der Zustand ist `volatile`, damit Diagnosewerkzeuge ihn aus anderen Threads lesen können.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int x()` | Rasterkoordinate X. | – | Zellindex entlang X | – |
| `int y()` | Rasterkoordinate Y (bei 2D-Rastern immer `0`). | – | Zellindex entlang Y | – |
| `int z()` | Rasterkoordinate Z. | – | Zellindex entlang Z | – |
| `int index()` | Linearer Index im Raster. | – | Index in `[0, cellCount)` | – |
| `double size()` | Kantenlänge der Zelle in Welteinheiten. | – | Zellgröße | – |
| `double centerX()` | Weltmittelpunkt X. | – | Mittelpunkt X | – |
| `double centerY()` | Weltmittelpunkt Y. | – | Mittelpunkt Y | – |
| `double centerZ()` | Weltmittelpunkt Z. | – | Mittelpunkt Z | – |
| `double distanceSquared(double px, double py, double pz, boolean planar)` | Quadrierter Abstand eines Punkts zur Zellbox (0 innerhalb). | `px`: Punkt X<br>`py`: Punkt Y<br>`pz`: Punkt Z<br>`planar`: `true`, um Y zu ignorieren (2D-Raster) | quadrierter Abstand | – |
| `List<String> dependencies()` | Deklarierte Abhängigkeiten (Asset-Schlüssel), in Einfügereihenfolge. | – | unveränderliche Sicht | – |
| `void addDependency(String key)` | Fügt eine Abhängigkeit hinzu (Duplikate werden ignoriert). Nur im Zustand `State#UNLOADED` erlaubt. | `key`: Asset-Schlüssel | – | `IllegalStateException`: wenn die Zelle bereits gestreamt wird |
| `WorldGridCell.State state()` | Aktueller Streaming-Zustand. | – | Zustand | – |
| `String toString()` | – | – | – | – |

## `WorldGridCell.State`

```text
static final enum WorldGridCell.State
```

Streaming-Zustand einer Zelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNLOADED` | Nicht geladen. |
| `LOADING` | Abhängigkeiten und Zellnutzlast werden im Hintergrund geladen. |
| `LOADED` | Geladen, wartet auf (budgetierte) Aktivierung im Hauptthread. |
| `ACTIVATING` | Aktivierung läuft schrittweise im Hauptthread. |
| `ACTIVE` | Vollständig aktiv. |
| `FAILED` | Laden ist fehlgeschlagen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldGridCell.State[] values()` | – | – | – | – |
| `static WorldGridCell.State valueOf(String name)` | – | `name` | – | – |

## `WorldPartitionGrid`

```text
final class WorldPartitionGrid
```

Räumliches 2D-/3D-Zellenraster der WorldPartition (`#3822`). Ein 2D-Raster hat genau eine Zellschicht in Y (`cellsY == 1`) und ignoriert die Y-Koordinate bei Abstandsabfragen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldPartitionGrid(int cellsX, int cellsY, int cellsZ, double cellSize)` | Erzeugt ein Raster ab dem Weltursprung. | `cellsX`: Zellen entlang X (`>= 1`)<br>`cellsY`: Zellen entlang Y (`1` = 2D-Raster)<br>`cellsZ`: Zellen entlang Z (`>= 1`)<br>`cellSize`: Kantenlänge einer Zelle (`> 0`) | `IllegalArgumentException`: bei ungültigen Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldPartitionGrid planar(int cellsX, int cellsZ, double cellSize)` | Erzeugt ein 2D-Raster in der XZ-Ebene. | `cellsX`: Zellen entlang X<br>`cellsZ`: Zellen entlang Z<br>`cellSize`: Kantenlänge einer Zelle | neues 2D-Raster | – |
| `boolean isPlanar()` | Ob das Raster zweidimensional ist. | – | `true` bei genau einer Y-Schicht | – |
| `int cellCount()` | Anzahl aller Zellen. | – | Zellanzahl | – |
| `double cellSize()` | Kantenlänge einer Zelle. | – | Zellgröße | – |
| `WorldGridCell cell(int x, int y, int z)` | Zelle an einer Rasterkoordinate. | `x`: Zellindex X<br>`y`: Zellindex Y<br>`z`: Zellindex Z | Zelle | `IndexOutOfBoundsException`: außerhalb des Rasters |
| `WorldGridCell cellAt(int index)` | Zelle über ihren linearen Index. | `index`: Index in `[0, cellCount)` | Zelle | – |
| `List<WorldGridCell> cells()` | Alle Zellen in Indexreihenfolge. | – | unveränderliche Liste | – |
| `List<WorldGridCell> cellsWithin(double px, double py, double pz, double radius, List<WorldGridCell> out)` | Sammelt alle Zellen, deren Box höchstens `radius` vom Punkt entfernt ist, in Indexreihenfolge. Es werden nur Zellen im Bereich der Radius-Box untersucht. | `px`: Punkt X<br>`py`: Punkt Y<br>`pz`: Punkt Z<br>`radius`: Radius (`>= 0`)<br>`out`: Zielliste (wird nicht geleert) | `out` | – |
| `List<WorldGridCell> cellsWithin(double px, double py, double pz, double radius)` | Bequemlichkeitsvariante von `cellsWithin(double, double, double, double, List)`. | `px`: Punkt X<br>`py`: Punkt Y<br>`pz`: Punkt Z<br>`radius`: Radius | neue Liste der Zellen | – |

## `WorldPortal`

```text
final class WorldPortal
```

Bidirektionales Portal zwischen zwei `WorldSpace`s (`#3826`): ein Rechteck mit derselben Orientierung in beiden Räumen, dessen Mittelpunkte sich nur durch eine Translation unterscheiden. Konvention: In Raum `spaceA()` liegt die eigene Welt auf der Vorderseite (`+normal`); man durchschreitet das Portal von vorn nach hinten. In Raum `spaceB()` liegt die eigene Welt auf der Rückseite; man kehrt von hinten nach vorn zurück. Da nur verschoben wird, bleiben Richtungen (also Geschwindigkeiten) beim Transfer bitgenau erhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Portal-ID. | – | ID | – |
| `WorldSpace spaceA()` | Raum A (eigene Welt auf der Vorderseite). | – | Raum | – |
| `WorldSpace spaceB()` | Raum B (eigene Welt auf der Rückseite). | – | Raum | – |
| `boolean touches(WorldSpace space)` | Ob das Portal den Raum berührt. | `space`: Raum | `true` für A oder B | – |
| `WorldSpace other(WorldSpace space)` | Gegenüberliegender Raum. | `space`: A oder B | der andere Raum | – |
| `Vec3 center(WorldSpace space)` | Mittelpunkt in Koordinaten eines Raums. | `space`: A oder B | Mittelpunkt | – |
| `Vec3 offsetFrom(WorldSpace from)` | Translation von Koordinaten des Raums `from` in den gegenüberliegenden Raum. | `from`: A oder B | Versatz | – |
| `Vec3 normal()` | Normale (Vorderseite, Einheitsvektor). | – | Normale | – |
| `Vec3 up()` | Orthonormierter Oben-Vektor in der Portalebene. | – | Oben | – |
| `Vec3 right()` | Rechts-Vektor in der Portalebene. | – | Rechts | – |
| `double halfWidth()` | Halbe Breite. | – | Breite / 2 | – |
| `double halfHeight()` | Halbe Höhe. | – | Höhe / 2 | – |
| `double sideDistance(WorldSpace space, Vec3 p)` | Vorzeichenbehafteter Abstand zur Portalebene in einem Raum, so orientiert, dass die eigene Welt des Raums positiv ist. | `space`: A oder B<br>`p`: Punkt in Koordinaten von `space` | Abstand (positiv = eigene Seite) | – |
| `List<Vec3> corners(WorldSpace space)` | Die vier Ecken der Öffnung in Koordinaten eines Raums. | `space`: A oder B | Ecken (konvexes Viereck) | – |
| `boolean crossedBy(WorldSpace space, Vec3 from, Vec3 to)` | Ob ein Bewegungssegment das Portal von der eigenen Seite des Raums aus durch die Öffnung durchquert. | `space`: Raum, in dem sich der Körper befindet<br>`from`: Startpunkt<br>`to`: Endpunkt | `true` bei Durchquerung | – |

## `WorldSpace`

```text
final record WorldSpace
```

Ein durch Portale verbundener Raum (`#3826`): Außenwelt-Bereich (z. B. eine WorldPartition-Zelle) oder gekapseltes Interior-Sublevel mit eigenem Koordinatensystem.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | eindeutige ID im `PortalGraph` |
| `name` | `String` | Anzeigename |
| `kind` | `WorldSpace.Kind` | Art des Raums |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldSpace(int id, String name, WorldSpace.Kind kind)` | Prüft die Komponenten. | `id`: ID (`>= 0`)<br>`name`: Name<br>`kind`: Art | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `WorldSpace.Kind kind()` | – | – | – | – |

## `WorldSpace.Kind`

```text
static final enum WorldSpace.Kind
```

Art eines Raums.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EXTERIOR` | Außenwelt. |
| `INTERIOR` | Gekapseltes Interior-Sublevel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldSpace.Kind[] values()` | – | – | – | – |
| `static WorldSpace.Kind valueOf(String name)` | – | `name` | – | – |

## `WorldStateDiffStore`

```text
final class WorldStateDiffStore
```

Savegame-Abschnitt mit den Zustands-Deltas aller veränderten Zellen (`#3851`). Format: `"KWSD"`, Version, `varint` Zellzahl, je Zelle `varint` Zellindex, `varint` Länge und die `CellStateDiff`-Bytes. Zellen ohne Abweichung werden nicht gespeichert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldStateDiffStore()` | Erzeugt einen leeren Abschnitt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void capture(int cellIndex, long[] initial, long[] current)` | Erfasst den Zustand einer Zelle; ohne Abweichung wird ein vorhandenes Delta entfernt. | `cellIndex`: Zellindex<br>`initial`: Initialzustand<br>`current`: aktueller Zustand | – | – |
| `long[] restore(int cellIndex, long[] initial)` | Stellt den Zustand einer Zelle her. | `cellIndex`: Zellindex<br>`initial`: Initialzustand | gespeicherter Zustand oder Kopie des Initialzustands, falls die Zelle unverändert ist | – |
| `int cellCount()` | Anzahl gespeicherter (veränderter) Zellen. | – | Zellzahl | – |
| `byte[] toBytes()` | Serialisiert den Abschnitt. | – | Bytes für das Savegame | – |
| `static WorldStateDiffStore fromBytes(byte[] data)` | Liest einen Abschnitt. | `data`: Bytes | Store | `IllegalArgumentException`: bei ungültigem Format |

## `WorldStreamingScheduler`

```text
final class WorldStreamingScheduler<P> implements AutoCloseable
```

Asynchroner Streaming-Scheduler der WorldPartition (`#3822`). Ablauf je Zelle: `UNLOADED → LOADING → LOADED → ACTIVATING → ACTIVE`. Abhängigkeiten (gemeinsam genutzte Assets) werden je Schlüssel genau einmal geladen und referenzgezählt; die Zellnutzlast wird erst geladen, wenn alle Abhängigkeiten der Zelle vorliegen. Sämtliches Laden läuft auf virtuellen Threads (oder einem übergebenen `Executor`); der Hauptthread blockiert nie. Die Aktivierung (z. B. Entities anlegen, Puffer hochladen) ist in kleine Schritte zerlegt und wird pro Frame nur so lange ausgeführt, bis das Frame-Budget aufgebraucht ist. `update(double, double, double)` und alle Abfragen sind nur aus dem Hauptthread aufzurufen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FRAME_BUDGET_NANOS` | `long` | `1000000` | Standard-Frame-Budget für die Aktivierung: 1 ms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldStreamingScheduler(WorldPartitionGrid grid, WorldStreamingScheduler.DependencyLoader dependencyLoader, WorldStreamingScheduler.CellLoader<P> cellLoader, WorldStreamingScheduler.CellActivator<P> activator, WorldStreamingScheduler.CellUnloader<P> unloader, double loadRadius, double unloadRadius, long frameBudgetNanos)` | Erzeugt einen Scheduler mit eigenem Virtual-Thread-Executor. | `grid`: Raster<br>`dependencyLoader`: Lader für Abhängigkeiten<br>`cellLoader`: Lader für Zellnutzlasten<br>`activator`: Aktivierung im Hauptthread<br>`unloader`: Entladen im Hauptthread<br>`loadRadius`: Zellen innerhalb dieses Radius werden gestreamt<br>`unloadRadius`: Zellen außerhalb dieses Radius werden entladen (`>= loadRadius`, Hysterese)<br>`frameBudgetNanos`: Aktivierungsbudget pro Frame in Nanosekunden | – |
| `WorldStreamingScheduler(WorldPartitionGrid grid, WorldStreamingScheduler.DependencyLoader dependencyLoader, WorldStreamingScheduler.CellLoader<P> cellLoader, WorldStreamingScheduler.CellActivator<P> activator, WorldStreamingScheduler.CellUnloader<P> unloader, double loadRadius, double unloadRadius, long frameBudgetNanos, Executor executor)` | Erzeugt einen Scheduler mit frei wählbarem Executor. | `grid`: Raster<br>`dependencyLoader`: Lader für Abhängigkeiten<br>`cellLoader`: Lader für Zellnutzlasten<br>`activator`: Aktivierung im Hauptthread<br>`unloader`: Entladen im Hauptthread<br>`loadRadius`: Zellen innerhalb dieses Radius werden gestreamt<br>`unloadRadius`: Zellen außerhalb dieses Radius werden entladen (`>= loadRadius`, Hysterese)<br>`frameBudgetNanos`: Aktivierungsbudget pro Frame in Nanosekunden (`> 0`)<br>`executor`: Executor für das Laden; `null` = eigener Virtual-Thread-Executor | `IllegalArgumentException`: bei ungültigen Radien oder Budget |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WorldStreamingScheduler.DependencyLoader assetIoDependencies(AssetIoScheduler io, AssetIoScheduler.Priority priority, Function<String, AssetIoScheduler.IoRead> reads)` | Adapter, der Abhängigkeiten über den Prioritäts-I/O-Planer der Asset-Pipeline liest (`AssetIoScheduler#submitRead`); das Warten geschieht auf dem (virtuellen) Lade-Thread. | `io`: I/O-Planer<br>`priority`: Prioritätsklasse der Lesevorgänge<br>`reads`: liefert den Lesevorgang je Schlüssel | Abhängigkeitslader, der `byte[]` liefert | – |
| `void update(double px, double py, double pz)` | Aktualisiert das Streaming für die aktuelle Beobachterposition (einmal pro Frame im Hauptthread): fordert neue Zellen an, entlädt entfernte, übernimmt fertige Ladevorgänge und aktiviert Zellen im Rahmen des Frame-Budgets. | `px`: Beobachter X<br>`py`: Beobachter Y<br>`pz`: Beobachter Z | – | `IllegalStateException`: nach `close()` |
| `void update(double px, double py, double pz, double vx, double vy, double vz)` | Wie `update(double, double, double)`, zusätzlich mit Geschwindigkeitsvektor des Beobachters für den vorausschauenden Lade-Kegel (`enableLookAhead`, `#3841`). | `px`: Beobachter X<br>`py`: Beobachter Y<br>`pz`: Beobachter Z<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`vz`: Geschwindigkeit Z | – | `IllegalStateException`: nach `close()` |
| `void enableLookAhead(double distance, double halfAngleRadians)` | Aktiviert den vorausschauenden Lade-Kegel entlang des Geschwindigkeitsvektors: Zellen, deren Mittelpunkt im Kegel mit Länge `distance` und halbem Öffnungswinkel `halfAngleRadians` liegt, werden zusätzlich zum Laderadius angefordert. Entladen bleibt am (größeren) Entladeradius, daher entsteht beim Richtungswechsel kein Thrashing (`#3841`). | `distance`: Kegellänge (`0 < distance <= unloadRadius`)<br>`halfAngleRadians`: halber Öffnungswinkel (`0 < a <= PI/2`) | – | `IllegalStateException`: wenn `unloadRadius <= loadRadius` (keine Hysterese)<br>`IllegalArgumentException`: bei ungültigen Werten |
| `int activeCellCount()` | Anzahl vollständig aktiver Zellen. | – | aktive Zellen | – |
| `int countInState(WorldGridCell.State state)` | Anzahl der Zellen in einem Zustand. | `state`: Zustand | Anzahl | – |
| `boolean isIdle()` | Ob nichts mehr lädt und keine Aktivierung aussteht. | – | `true` im Ruhezustand | – |
| `Throwable error(WorldGridCell cell)` | Ladefehler einer Zelle im Zustand `WorldGridCell.State#FAILED`. | `cell`: Zelle | Fehler oder `null` | – |
| `long dependencyLoadCount()` | Anzahl tatsächlich ausgeführter Abhängigkeits-Ladevorgänge (gemeinsame Abhängigkeiten zählen einmal). | – | Anzahl | – |
| `long unloadCount()` | Anzahl bisher entladener (bzw. verworfener) Zellen. | – | Anzahl | – |
| `long cellLoadCount()` | Anzahl ausgeführter Zell-Ladevorgänge. | – | Anzahl | – |
| `int residentDependencyCount()` | Anzahl aktuell referenzierter Abhängigkeiten. | – | Anzahl | – |
| `long frameCount()` | Anzahl bisheriger `update`-Aufrufe. | – | Frames | – |
| `long lastUpdateNanos()` | Hauptthread-Zeit des letzten `update`-Aufrufs. | – | Nanosekunden | – |
| `long maxUpdateNanos()` | Längste Hauptthread-Zeit eines `update`-Aufrufs. | – | Nanosekunden | – |
| `long activationStepCount()` | Anzahl ausgeführter Aktivierungsschritte. | – | Schritte | – |
| `long frameBudgetNanos()` | Konfiguriertes Frame-Budget. | – | Nanosekunden | – |
| `void close()` | Beendet den eigenen Executor (laufende Ladevorgänge werden unterbrochen); ein übergebener Executor bleibt unberührt. | – | – | – |

## `WorldStreamingScheduler.ActivationTask`

```text
static interface WorldStreamingScheduler.ActivationTask
```

Schrittweise Aktivierung; ein Schritt sollte deutlich unter dem Frame-Budget bleiben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean step()` | Führt einen kleinen Arbeitsschritt aus. | – | `true`, wenn die Aktivierung abgeschlossen ist | – |

## `WorldStreamingScheduler.CellActivator`

```text
static interface WorldStreamingScheduler.CellActivator<P>
```

Beginnt die Aktivierung einer geladenen Zelle im Hauptthread.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WorldStreamingScheduler.ActivationTask begin(WorldGridCell cell, P payload)` | Erzeugt die schrittweise Aktivierungsaufgabe. | `cell`: Zelle<br>`payload`: geladene Nutzlast | Aktivierungsaufgabe | – |

## `WorldStreamingScheduler.CellLoader`

```text
static interface WorldStreamingScheduler.CellLoader<P>
```

Lädt die Nutzlast einer Zelle (läuft im Hintergrund, nachdem alle Abhängigkeiten vorliegen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `P load(WorldGridCell cell, Map<String, Object> dependencies)` | Lädt die Zellnutzlast. | `cell`: Zelle<br>`dependencies`: geladene Abhängigkeiten in Deklarationsreihenfolge | Nutzlast (nicht `null`) | `Exception`: bei Ladefehlern |

## `WorldStreamingScheduler.CellUnloader`

```text
static interface WorldStreamingScheduler.CellUnloader<P>
```

Gibt eine (teilweise) aktivierte Zelle im Hauptthread wieder frei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void unload(WorldGridCell cell, P payload)` | Entlädt die Zelle. | `cell`: Zelle<br>`payload`: Nutzlast | – | – |

## `WorldStreamingScheduler.DependencyLoader`

```text
static interface WorldStreamingScheduler.DependencyLoader
```

Lädt eine Abhängigkeit (läuft im Hintergrund).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object load(String key)` | Lädt das Asset zum Schlüssel. | `key`: Asset-Schlüssel | geladenes Asset (nicht `null`) | `Exception`: bei Ladefehlern |
