# `de.swfdtf.vfx`: VfxParamType bis WetSurfacePass

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VfxParamType`

```text
final enum VfxParamType
```

Typ eines Modulparameters (`#4825`); bestimmt die JSON-Kodierung in `.kagvfx`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | 32-Bit-Gleitkommazahl (JSON-Zahl). |
| `INT` | 32-Bit-Ganzzahl (JSON-Zahl ohne Bruchteil). |
| `BOOL` | Wahrheitswert. |
| `VEC3` | Vektor `[x, y, z]`. |
| `COLOR` | Farbe `[r, g, b, a]`. |
| `STRING` | Zeichenkette (z. B. Textur-Pfad). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxParamType[] values()` | – | – | – | – |
| `static VfxParamType valueOf(String name)` | – | `name` | – | – |

## `VfxRandomStream`

```text
final class VfxRandomStream
```

Seedbarer, deterministischer Zufallsstrom nach PCG32 (XSH-RR, 64-Bit-Zustand) je Emitter-Instanz (`#4849`). Gleicher Seed und gleiche Strom-Nummer liefern auf jeder Plattform dieselbe Folge. `state()` und `restore(long)` erlauben das Zurückspulen (Replays, Rollback). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxRandomStream(long seed, long stream)` | Erstellt einen Strom. | `seed`: Startwert<br>`stream`: Strom-Nummer (unterschiedliche Nummern liefern unabhängige Folgen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reseed(long seed, long stream)` | Setzt den Strom neu auf. | `seed`: Startwert<br>`stream`: Strom-Nummer | – | – |
| `int nextInt()` | Liefert die nächsten 32 Zufallsbits. | – | Zufallszahl über den ganzen `int`-Bereich | – |
| `float nextFloat()` | Liefert eine gleichverteilte Zahl in `[0, 1)`. | – | Zufallszahl mit 24 Bit Auflösung | – |
| `long state()` | Liefert den internen Zustand. | – | Zustand für `restore(long)` | – |
| `void restore(long saved)` | Stellt einen früheren Zustand desselben Stroms wieder her. | `saved`: Wert aus `state()` | – | – |

## `VfxScalabilityProfile`

```text
final class VfxScalabilityProfile
```

Plattformspezifische Qualitätsskalierung für VFX-Emitter ohne Änderung der Quelldatei (`#4961`). Skaliert Spawn-Raten, Burst-Größen und `maxParticles` über einen konfigurierbaren Multiplikator und erlaubt das Abschalten optionaler Update-Module sowie das Überschreiben des Simulationsziels (CPU/GPU).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxScalabilityProfile(VfxScalabilityProfile.Tier tier)` | Erzeugt ein Profil mit Standardwerten für die gewählte Qualitätsstufe. | `tier`: Qualitätsstufe | – |
| `VfxScalabilityProfile(VfxScalabilityProfile.Tier tier, float spawnMultiplier, Set<VfxModuleType> disabledModules, VfxSimTarget targetOverride)` | Erzeugt ein benutzerdefiniertes Skalierungsprofil. | `tier`: Qualitätsstufe<br>`spawnMultiplier`: Multiplikator für Spawn-Raten und Partikelobergrenzen (&gt; 0)<br>`disabledModules`: optionale Update-Module, die entfernt werden sollen<br>`targetOverride`: optionales Ersatz-Simulationsziel (oder `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EmitterAsset applyTo(EmitterAsset asset)` | Erzeugt eine skalierte Laufzeitkopie des Emitters, ohne das Original-Asset zu verändern. | `asset`: unveränderliches Ausgangs-Asset | skaliertes Asset | – |
| `VfxScalabilityProfile.Tier tier()` | Liefert die Qualitätsstufe. | – | Stufe | – |
| `float spawnMultiplier()` | Liefert den Spawn-Multiplikator. | – | Multiplikator | – |

## `VfxScalabilityProfile.Tier`

```text
static final enum VfxScalabilityProfile.Tier
```

Vordefinierte Qualitätsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOW` | Niedrig: 50 % Partikelbudget. |
| `MEDIUM` | Mittel: 75 % Partikelbudget. |
| `HIGH` | Hoch: 100 % Partikelbudget. |
| `ULTRA` | Ultra: 100 % Partikelbudget ohne abgeschaltete Module. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxScalabilityProfile.Tier[] values()` | – | – | – | – |
| `static VfxScalabilityProfile.Tier valueOf(String name)` | – | `name` | – | – |
| `float defaultMultiplier()` | Liefert den Standard-Spawn-Multiplikator dieser Stufe. | – | Multiplikator in `(0, 1]` | – |

## `VfxScriptApi`

```text
final class VfxScriptApi
```

Effekt-Steuerung aus `.vjava` (`#4848`): `vfx.play`, `vfx.stop`, `vfx.attach` und `vfx.set` mit Typprüfung und Vervollständigung. `execute` passt als Methodenreferenz auf den Host-Befehls-Empfänger der Skript-Laufzeit (`runtime.setHostCommandHandler("vfx", api::execute)`), das Paket bleibt dabei ohne interne Abhängigkeiten. vfx.play("spark", at = hero.hand\_r, id = "s1") // id optional, Standard ist der Effektname vfx.attach("s1", hero.hand\_l) vfx.set("s1", "rate", 20) // rate, sizeScale, tint = \[r, g, b, a\] vfx.stop("s1") `update(float)` setzt je Frame den Ursprung angehefteter Effekte absolut auf die Knochenposition (keine aufsummierten Differenzen, daher driftfrei) und schreitet danach die `VfxWorld` fort. Bereits erzeugte Partikel bleiben im Weltraum. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxScriptApi(VfxWorld world)` | Erstellt die Schnittstelle. | `world`: Laufzeit, in der die Effekte laufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerEffect(String name, EmitterAsset asset)` | Registriert einen Effekt unter einem Skriptnamen. | `name`: Name<br>`asset`: CPU-Emitter | – | – |
| `void bindBones(String object, VfxScriptApi.BoneSource source)` | Macht die Knochen eines Objekts als `objekt.knochen` verfügbar. | `object`: Objektname im Skript<br>`source`: Knochenquelle | – | – |
| `int handle(String id)` | Liefert das Handle eines laufenden Effekts. | `id`: Skript-ID | Handle oder `-1` | – |
| `void check(String command, List<String> arguments)` | Prüft Befehl, Argumentzahl, Namen, Literaltypen, Effektnamen und Knochen, ohne etwas auszuführen. Werte, die erst zur Laufzeit feststehen (Variablen, Ausdrücke bei `set`), prüft `execute`. | `command`: Befehlsname ohne `vfx.`<br>`arguments`: Argumenttexte | – | `IllegalArgumentException`: mit Begründung |
| `void execute(String command, List<String> arguments, Function<String, Object> evaluator)` | Führt einen Befehl aus. | `command`: Befehlsname ohne `vfx.`<br>`arguments`: Argumenttexte<br>`evaluator`: wertet Ausdrücke bei `set` aus | – | `IllegalArgumentException`: bei Typ- oder Namensfehlern |
| `void update(float dt)` | Zieht angeheftete Effekte auf ihre Knochen und aktualisiert die Welt. | `dt`: Zeitschritt in Sekunden | – | – |
| `List<String> complete(String linePrefix)` | Vervollständigt eine angefangene Skriptzeile. | `linePrefix`: Text vom Zeilenanfang bis zum Cursor | Kandidaten für das letzte angefangene Wort, sortiert | – |

## `VfxScriptApi.BoneSource`

```text
static interface VfxScriptApi.BoneSource
```

Quelle der Knochenpositionen eines Objekts (z. B. ein animiertes Skelett).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> boneNames()` | Liefert die Knochennamen (für Prüfung und Vervollständigung). | – | Namen | – |
| `boolean bonePosition(String bone, float[] out)` | Schreibt die aktuelle Weltposition eines Knochens. | `bone`: Knochenname<br>`out`: Ziel für `x y z` | `false`, wenn der Knochen unbekannt ist | – |

## `VfxSimCache`

```text
final class VfxSimCache
```

Deterministisches Simulations-Caching für VFX-Sequenzen inklusive Random-Access-Scrubbing (`#4951`). Zeichnet exakte Frame-Snapshots einer CPU-Effekt-Instanz aus `VfxWorld` auf (Partikelanzahl, Render-Daten und normierte Lebenszeiten) und erlaubt bitidentische Wiedergabe sowie direktes Springen zu beliebigen Zeitpunkten in Zwischensequenzen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxSimCache(float stepDt)` | Erzeugt einen neuen Simulations-Cache mit fester Schrittweite. | `stepDt`: Schrittweite zwischen aufgezeichneten Frames in Sekunden (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(VfxWorld world, int handle, int maxParticles, int frameCount)` | Zeichnet `frameCount` Simulationsschritte einer CPU-Effekt-Instanz auf. | `world`: VFX-Welt<br>`handle`: Handle der aktiven CPU-Instanz<br>`maxParticles`: Puffergröße der Instanz<br>`frameCount`: Anzahl aufzuzeichnender Frames (&ge; 1) | – | – |
| `VfxSimCache.CachedFrame frame(int frameIndex)` | Liefert den gecachten Frame an einem exakten Frame-Index. | `frameIndex`: Index in `[0, frameCount())` | gecachter Frame | – |
| `VfxSimCache.CachedFrame sampleAtTime(float timeSeconds)` | Scrubbing: liefert den nächstgelegenen gecachten Frame zur angegebenen Zeit. | `timeSeconds`: Zielzeit in Sekunden | nächstgelegener Frame | – |
| `boolean matchesLiveBitwise(int frameIndex, VfxWorld world, int handle, int maxParticles)` | Vergleicht einen gecachten Frame bitgenau gegen den aktuellen Zustand einer Live-Instanz. | `frameIndex`: Index im Cache<br>`world`: Live-VFX-Welt<br>`handle`: Live-Instanz-Handle<br>`maxParticles`: Puffergröße | `true` bei bitidentischen Render- und Alterswerten | – |
| `int frameCount()` | Liefert die Anzahl der gecachten Frames. | – | Frame-Anzahl | – |
| `float stepDt()` | Liefert die feste Schrittweite in Sekunden. | – | Sekunden | – |

## `VfxSimCache.CachedFrame`

```text
static final record VfxSimCache.CachedFrame
```

Einzelner aufgezeichneter Simulations-Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameIndex` | `int` | Frame-Index |
| `timeSeconds` | `float` | Simulationszeit in Sekunden |
| `particleCount` | `int` | Anzahl lebender Partikel |
| `renderData` | `float[]` | gepackte Render-Daten (`8 * particleCount` Floats) |
| `ages` | `float[]` | normierte Partikelalter (`particleCount` Floats) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CachedFrame(int frameIndex, float timeSeconds, int particleCount, float[] renderData, float[] ages)` | – | `frameIndex`<br>`timeSeconds`<br>`particleCount`<br>`renderData`<br>`ages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isBitIdenticalTo(VfxSimCache.CachedFrame other)` | Prüft bitgenaue Gleichheit sämtlicher Werte gegen einen zweiten Frame. | `other`: Vergleichs-Frame | `true` bei bitidentischen Daten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int frameIndex()` | – | – | – | – |
| `float timeSeconds()` | – | – | – | – |
| `int particleCount()` | – | – | – | – |
| `float[] renderData()` | – | – | – | – |
| `float[] ages()` | – | – | – | – |

## `VfxSimTarget`

```text
final enum VfxSimTarget
```

Simulationsziel eines Emitters (`#4825`, `#4826`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CPU` | Simulation auf der CPU in `VfxWorld`. |
| `GPU` | Simulation über ein `GpuParticleBackend`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxSimTarget[] values()` | – | – | – | – |
| `static VfxSimTarget valueOf(String name)` | – | `name` | – | – |

## `VfxStage`

```text
final enum VfxStage
```

Stufe eines Partikel-Moduls im Modul-Stack eines `EmitterAsset` (`#4825`). Die Deklarationsreihenfolge ist die einzig gültige Reihenfolge im Stack: alle `SPAWN`-Module vor allen `INIT`-Modulen, diese vor `UPDATE` und zuletzt `RENDER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN` | Erzeugungsrate und Bursts. |
| `INIT` | Initialisierung neuer Partikel. |
| `UPDATE` | Simulation je Frame. |
| `RENDER` | Darstellung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VfxStage[] values()` | – | – | – | – |
| `static VfxStage valueOf(String name)` | – | `name` | – | – |

## `VfxWorld`

```text
final class VfxWorld
```

VFX-Laufzeit: verwaltet alle aktiven Effekt-Instanzen, plant CPU- und GPU-Emitter, setzt Partikelbudgets durch und recycelt Instanzen aus einem Pool (`#4826`). Je `update(float)`: • Zeit fortschreiben, Spawn-Bedarf je Instanz bestimmen (Rate, Bursts, Zyklus/Schleife). • Budget-Zuteilung: Instanzen nach Priorität (absteigend, bei Gleichstand ältere zuerst) sortieren und den Bedarf `min(maxParticles, lebend + Spawn)` zuteilen, solange das globale Budget (CPU + GPU) und für CPU-Emitter zusätzlich das CPU-Budget reichen. Instanzen ohne volle Zuteilung sind gedrosselt: sie erzeugen höchstens bis zur Zuteilung und verwerfen überzählige Partikel. • CPU-Emitter auf dem aufrufenden Thread simulieren (SoA-Arrays, allokationsfrei), GPU-Emitter über das `GpuParticleBackend` dispatchen und den Frame einreichen. • Beendete Instanzen in den Pool zurückgeben (Partikel-Arrays werden wiederverwendet). • Zeit-Governor: überschreitet ein Update das CPU-Zeitziel, wird das CPU-Partikelbudget proportional gesenkt; bei deutlicher Unterschreitung langsam wieder angehoben (bis zum konfigurierten Maximum). Der Pool wählt die kleinste passende Instanz (Best Fit nach CPU-Kapazität). Nicht thread-sicher; der Update-Pfad ist nach dem Aufwärmen allokationsfrei (ohne Sub-Emitter-Ereignisse). Optional je CPU-Instanz: Kurven über die Lebenszeit (`#4845`), Emitter-Form (`#4846`), Sub-Emitter (`#4847`) und ein eigener `VfxRandomStream` (`#4849`). Für bitidentische Wiederholungen muss der Zeit-Governor ruhen (Zeitziel `Float#POSITIVE_INFINITY`), da er sonst abhängig von der Wanduhr drosselt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PARTICLE_BUDGET` | `int` | `1000000` | Globales Standard-Partikelbudget (CPU + GPU). |
| `MAX_INSTANCES` | `int` | `65536` | Maximale Anzahl gleichzeitiger Instanzen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VfxWorld(int particleBudget, int cpuParticleBudget, float cpuTimeTargetMillis, GpuParticleBackend gpu, long seed)` | Erstellt eine VFX-Welt. | `particleBudget`: globales Partikelbudget (CPU + GPU)<br>`cpuParticleBudget`: maximales CPU-Partikelbudget (wird vom Governor nach unten angepasst)<br>`cpuTimeTargetMillis`: Zielzeit je Update in Millisekunden für den Governor<br>`gpu`: GPU-Backend<br>`seed`: Zufalls-Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int spawn(EmitterAsset asset, float x, float y, float z)` | Startet eine Effekt-Instanz. | `asset`: Emitter<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z | Handle | `IllegalStateException`: wenn `MAX_INSTANCES` erreicht ist |
| `int spawn(EmitterAsset asset, float x, float y, float z, long seed)` | Startet eine Effekt-Instanz mit eigenem Zufalls-Seed, unabhängig von früheren Starts (`#4849`). | `asset`: Emitter<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z<br>`seed`: Seed des Instanz-Stroms | Handle | `IllegalStateException`: wenn `MAX_INSTANCES` erreicht ist |
| `boolean isAlive(int handle)` | Prüft, ob eine Instanz noch aktiv ist. | `handle`: Handle | `true`, solange die Instanz läuft | – |
| `void stop(int handle)` | Beendet das Erzeugen; die Instanz endet, sobald ihre Partikel gestorben sind. | `handle`: Handle | – | – |
| `int particleCount(int handle)` | Liefert die lebenden Partikel einer Instanz. | `handle`: Handle | Partikel oder `0` | – |
| `int grantedParticles(int handle)` | Liefert die im letzten Update zugeteilte Partikelobergrenze einer Instanz. | `handle`: Handle | Zuteilung oder `0` | – |
| `boolean isThrottled(int handle)` | Prüft, ob eine Instanz im letzten Update gedrosselt wurde. | `handle`: Handle | `true` bei unvollständiger Zuteilung | – |
| `int instanceCount()` | Liefert die Anzahl aktiver Instanzen. | – | Instanzen | – |
| `long poolHits()` | Liefert, wie oft eine Instanz aus dem Pool wiederverwendet wurde. | – | Pool-Treffer | – |
| `long instancesCreated()` | Liefert die Zahl neu angelegter Instanzobjekte. | – | angelegte Instanzen | – |
| `int cpuParticleBudget()` | Liefert das aktuelle CPU-Partikelbudget. | – | CPU-Budget | – |
| `int particleBudget()` | Liefert das globale Partikelbudget. | – | Budget | – |
| `VfxFrameStats lastStats()` | Liefert die Kennzahlen des letzten Updates. | – | Kennzahlen | – |
| `int writeRenderData(int handle, float[] out)` | Schreibt Render-Daten einer CPU-Instanz (`x y z size r g b a` je Partikel). | `handle`: Handle<br>`out`: Ziel (mindestens `8 · particleCount`) | geschriebene Partikel | – |
| `void setPosition(int handle, float x, float y, float z)` | Setzt den Emitter-Ursprung absolut; bereits erzeugte Partikel bleiben im Weltraum. | `handle`: Handle (unbekannte Handles werden ignoriert)<br>`x`: Position X<br>`y`: Position Y<br>`z`: Position Z | – | – |
| `boolean position(int handle, float[] out)` | Liest den Emitter-Ursprung. | `handle`: Handle<br>`out`: Ziel für `x y z` | `false`, wenn die Instanz nicht mehr läuft | – |
| `void setLifetimeCurves(int handle, LifetimeCurveModule curves)` | Hängt Lebenszeit-Kurven an eine CPU-Instanz (vor dem ersten Update setzen, damit die Mischwerte streuen). | `handle`: Handle<br>`curves`: Kurven | – | – |
| `void setShape(int handle, EmitterShapeModule shape)` | Setzt die Emitter-Form einer CPU-Instanz (ersetzt `INIT_POSITION_SPHERE`). | `handle`: Handle<br>`shape`: Form | – | – |
| `void addSubEmitter(int handle, SubEmitterModule module)` | Fügt einer CPU-Instanz einen Sub-Emitter hinzu. | `handle`: Handle<br>`module`: Sub-Emitter | – | – |
| `void setCollisionPlane(int handle, float planeY)` | Setzt die Kollisionsebene `y = planeY`; Partikel darunter kollidieren und sterben. | `handle`: Handle einer CPU-Instanz<br>`planeY`: Höhe der Ebene | – | – |
| `void setSpawnRate(int handle, float rate)` | Ändert die Spawn-Rate einer Instanz. | `handle`: Handle einer CPU-Instanz<br>`rate`: Partikel je Sekunde (`>= 0`) | – | – |
| `void setSizeScale(int handle, float scale)` | Skaliert die Rendergröße einer Instanz. | `handle`: Handle einer CPU-Instanz<br>`scale`: Faktor | – | – |
| `void setTint(int handle, float r, float g, float b, float a)` | Moduliert die Renderfarbe einer Instanz. | `handle`: Handle einer CPU-Instanz<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Deckkraft | – | – |
| `int writeAges(int handle, float[] out)` | Schreibt die normierte Lebenszeit je Partikel (Reihenfolge wie `writeRenderData`). | `handle`: Handle einer CPU-Instanz<br>`out`: Ziel | geschriebene Partikel | – |
| `int writeRotations(int handle, float[] out)` | Schreibt den Drehwinkel je Partikel in Radiant (ohne Kurven `0`). | `handle`: Handle einer CPU-Instanz<br>`out`: Ziel | geschriebene Partikel | – |
| `void setSubEmitterListener(IntConsumer listener)` | Meldet jede durch einen Sub-Emitter erzeugte Kind-Instanz. | `listener`: Empfänger des Handles oder `null` | – | – |
| `long subEmitterSpawns()` | Liefert die Zahl bisher erzeugter Kind-Instanzen. | – | Kind-Instanzen | – |
| `void update(float dt)` | Schreitet alle Instanzen um `dt` fort. | `dt`: Zeitschritt in Sekunden | – | – |

## `VolumetricLight2D`

```text
final class VolumetricLight2D
```

2D-God-Rays: Raymarching vom Pixel zur Lichtquelle gegen einen RGBA-Occluder-Puffer (`#1448`). Beim Eintritt in eine Scheibe wird die Transmission je Farbkanal mit `T = (1 − a) + a · rgb` multipliziert: `a = 0` lässt das Licht unverändert, `a = 1` färbt es vollständig mit `rgb` (schwarz = Wand). Eine Scheibe ist ein zusammenhängender Lauf gleicher Texelwerte entlang des Strahls; sie filtert genau einmal, unabhängig von ihrer Dicke und der Schrittzahl. Weiche Farbverläufe im Occluder-Puffer würden daher mehrfach filtern und sind nicht vorgesehen. Pixelwert: `Lichtfarbe · max(0, 1 − Abstand/Reichweite) · Produkt der T`. `render(float[])` ist die CPU-Referenz; denselben Pass als OpenGL-3.3-Fragment-Shader zeichnet `de.swfdtf.graphics.GlVolumetricLightRenderer`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STEP` | `float` | `0.5` | Abstand der Abtastpunkte in Texeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VolumetricLight2D(int width, int height)` | Erstellt den Pass mit leerem Occluder-Puffer (ohne GL-Aufrufe). | `width`: Breite in Texeln<br>`height`: Höhe in Texeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void light(float x, float y, float r, float g, float b, float reach)` | Setzt die Lichtquelle. | `x`: Position X in Texeln (auch außerhalb des Puffers)<br>`y`: Position Y in Texeln<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`reach`: Reichweite in Texeln (`> 0`) | – | – |
| `void fill(int x, int y, int w, int h, float r, float g, float b, float a)` | Füllt ein Rechteck des Occluder-Puffers (am Rand beschnitten). | `x`: linke Spalte<br>`y`: untere Zeile<br>`w`: Breite<br>`h`: Höhe<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Deckkraft `0..1` | – | – |
| `void render(float[] out)` | Berechnet das Streulicht je Texel (CPU-Referenz). | `out`: Ziel mit `3 · width · height` Werten (RGB) | – | – |
| `int width()` | Pufferbreite. | – | Wert | – |
| `int height()` | Pufferhöhe. | – | Wert | – |
| `float lightX()` | Lichtposition X. | – | Wert | – |
| `float lightY()` | Lichtposition Y. | – | Wert | – |
| `float red()` | Rotanteil des Lichts. | – | Wert | – |
| `float green()` | Grünanteil des Lichts. | – | Wert | – |
| `float blue()` | Blauanteil des Lichts. | – | Wert | – |
| `float range()` | Reichweite des Lichts. | – | Wert | – |
| `void copyOccluder(FloatBuffer out)` | Kopiert den RGBA-Occluder-Puffer zeilenweise (für den Textur-Upload). | `out`: Ziel mit `4 · width · height` freien Werten | – | – |

## `WaterCausticsPass`

```text
final class WaterCausticsPass
```

Interaktive 2D-Wasseroberfläche mit Kaustiken auf dem Beckenboden (`#1443`). Die Höhe `h` folgt der gedämpften Wellengleichung mit isotropem 9-Punkte-Laplace-Operator und reflektierenden Rändern. Licht wird an der Oberfläche um `strength · ∇h` versetzt auf den Boden abgebildet; die Helligkeit dort ist `1 / |det J|` dieser Abbildung (`J = I + strength · Hesse(h)`), begrenzt auf `{@value #MAX_GAIN}`. Ruhiges Wasser ergibt exakt 1. Die Auswertung erfolgt je Quellzelle (Näherung für kleine Versätze). `caustics(float[])` ist die CPU-Referenz; denselben Pass als OpenGL-3.3-Fragment-Shader zeichnet `de.swfdtf.graphics.GlWaterCausticsRenderer`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_GAIN` | `float` | `8.0` | Obergrenze der Kaustik-Helligkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WaterCausticsPass(int width, int height, float waveSpeed, float damping, float strength)` | Erstellt die Wasseroberfläche (ohne GL-Aufrufe). | `width`: Zellen in X (`>= 3`)<br>`height`: Zellen in Y (`>= 3`)<br>`waveSpeed`: Wellengeschwindigkeit in Zellen je Schritt (`0 < v <= 0.7`, Stabilität)<br>`damping`: Anteil der Bewegung, der je Schritt erhalten bleibt (`0 < d <= 1`)<br>`strength`: Brechungsstärke (Tiefe mal Brechungsfaktor) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void drop(float x, float y, float radius, float depth)` | Setzt einen Tropfen als gaußförmige Delle. | `x`: Zentrum X in Zellen<br>`y`: Zentrum Y in Zellen<br>`radius`: Radius (Standardabweichung) in Zellen<br>`depth`: Tiefe der Delle | – | – |
| `void step()` | Rechnet einen Wellenschritt. | – | – | – |
| `float h(int x, int y)` | Höhe an einer Zelle (außerhalb liegende Koordinaten werden an den Rand geklemmt). | `x`: Spalte<br>`y`: Zeile | Höhe relativ zur Ruhelage | – |
| `void caustics(float[] out)` | Berechnet die Boden-Helligkeit je Zelle (CPU-Referenz). | `out`: Ziel mit `width · height` Werten | – | – |
| `int width()` | Gitterbreite. | – | Zellen in X | – |
| `int height()` | Gitterhöhe. | – | Zellen in Y | – |
| `float strength()` | Brechungsstärke. | – | Stärke | – |
| `void copyHeights(FloatBuffer out)` | Kopiert das Höhenfeld zeilenweise (für den Textur-Upload). | `out`: Ziel mit `width · height` freien Werten | – | – |

## `WaterImpulseEmitter`

```text
final class WaterImpulseEmitter
```

Speist Lauf- und Sprung-Ereignisse von Charakteren als Druckimpulse in eine 2D-Wasseroberfläche ein (`#1473`). Die Oberfläche folgt der Wellengleichung mit 5-Punkte-Laplace und einer absorbierenden Randzone (Sponge): Dort werden Höhe und Geschwindigkeit je Schritt gedämpft, sodass auslaufende Wellen den Rand verlassen und nicht reflektiert werden. Ein Impuls ist ein Dipol in Bewegungsrichtung: vorne positiv, hinten halb so stark negativ. Damit folgen Wellen der Bewegungsrichtung. Ein Sprung erzeugt einen stärkeren, ungerichteten Impuls. Längeneinheit ist eine Zelle, Zeiteinheit ein Simulationsschritt. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_WAVE_SPEED` | `float` | `0.7` | Größte zulässige Wellengeschwindigkeit in Zellen je Schritt (Stabilität des 5-Punkte-Schemas). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WaterImpulseEmitter(int width, int height, float waveSpeed, int absorbWidth)` | Erstellt die Wasseroberfläche. | `width`: Zellen in X (`>= 8`)<br>`height`: Zellen in Y (`>= 8`)<br>`waveSpeed`: Wellengeschwindigkeit in Zellen je Schritt (`0 < v <= MAX_WAVE_SPEED`)<br>`absorbWidth`: Breite der absorbierenden Randzone in Zellen (`>= 1`, kleiner als die halbe Größe) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void characterStep(float x, float y, float vx, float vy, boolean jump)` | Meldet einen Schritt eines Charakters und speist den passenden Impuls ein. | `x`: Position X in Zellen<br>`y`: Position Y in Zellen<br>`vx`: Geschwindigkeit X in Zellen je Schritt<br>`vy`: Geschwindigkeit Y in Zellen je Schritt<br>`jump`: `true` bei einem Sprung (ungerichteter, stärkerer Impuls) | – | – |
| `void step()` | Führt einen Simulationsschritt aus. | – | – | – |
| `float h(int x, int y)` | Liefert die Höhe einer Zelle. | `x`: Zelle X<br>`y`: Zelle Y | Höhe der Oberfläche | – |
| `double energy()` | Liefert die gesamte Wellenenergie (Summe der quadrierten Höhen). | – | Energie der Oberfläche | – |
| `int width()` | Liefert die Breite der Oberfläche. | – | Zellen in X | – |
| `int height()` | Liefert die Höhe der Oberfläche. | – | Zellen in Y | – |

## `WeatherVolumeEmitter`

```text
final class WeatherVolumeEmitter
```

Kamera-zentriertes Wettersystem (Regen/Schnee) mit Dach-Okklusion über eine Höhenkarte (`#4953`). Simuliert Partikel innerhalb eines Quaders um die aktuelle Kameraposition und prüft an jeder Position die `RoofHeightMap`. Partikel unterhalb eines Daches werden sofort abgefangen, sodass unter überdachten Zonen exakt `0` Regenpartikel fallen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WeatherVolumeEmitter(int maxParticles, float halfExtent, float volumeHeight, float fallSpeed, long seed)` | Erzeugt einen Wetter-Volumen-Emitter. | `maxParticles`: maximale Partikelanzahl (&ge; 1)<br>`halfExtent`: halbe Breite/Tiefe des Volumens um die Kamera (&gt; 0)<br>`volumeHeight`: Höhe des Volumens (&gt; 0)<br>`fallSpeed`: Fallgeschwindigkeit in m/s (&gt; 0)<br>`seed`: deterministischer Zufalls-Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(float dt, float cameraX, float cameraY, float cameraZ, WeatherVolumeEmitter.RoofHeightMap roofs)` | Bewegt das Volumen um die Kamera und aktualisiert alle Wetterpartikel unter Berücksichtigung der Dachkarte. | `dt`: Zeitschritt in Sekunden (&ge; 0)<br>`cameraX`: Kamera-X<br>`cameraY`: Kamera-Y<br>`cameraZ`: Kamera-Z<br>`roofs`: Höhenkarte der Dächer | – | – |
| `int countUnderRoof(WeatherVolumeEmitter.RoofHeightMap roofs)` | Zählt alle aktiven Partikel, die sich unterhalb einer überdachten Höhe befinden (muss `0` sein). | `roofs`: Dach-Höhenkarte | Anzahl verletzender Partikel | – |
| `int activeCount()` | Liefert die Anzahl aktuell aktiver Wetterpartikel. | – | aktive Partikel | – |
| `float[] position(int index)` | Liefert eine Kopie der X-, Y- und Z-Position eines Partikels. | `index`: Partikelindex | `[x, y, z]` | – |
| `boolean isActive(int index)` | Prüft, ob ein Partikel aktiv ist. | `index`: Partikelindex | `true`, wenn aktiv | – |

## `WeatherVolumeEmitter.RoofHeightMap`

```text
static interface WeatherVolumeEmitter.RoofHeightMap
```

Liefert die Dach- bzw. Hindernishöhe an `(x, z)`; `Float#NEGATIVE_INFINITY` bedeutet freier Himmel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float roofHeightAt(float x, float z)` | Gibt die maximale Dachhöhe bei `(x, z)` zurück. | `x`: Welt-X<br>`z`: Welt-Z | Dachhöhe Y oder `Float#NEGATIVE_INFINITY`, falls nicht überdacht | – |

## `WetSurfacePass`

```text
final class WetSurfacePass
```

Screen-Space-Regenwellen, Pfützen und Nass-Roughness für Böden (`#1545`). Die Nässe je Pixel ist `rain · (1 − occlusion)`. Überdachte Pixel, deren Occlusion-Maske 1 ist, bleiben vollständig trocken: Albedo und Roughness werden unverändert übernommen. Auf nassen Pixeln sinkt die Roughness zu einem glatten Wert nahe 0,05, die Albedo wird dunkler. Regentropfen erzeugen Kreiswellen: Eine Welle breitet sich mit konstanter Geschwindigkeit aus und klingt mit dem Alter ab. Die Wellenhöhe wird als Helligkeitsänderung auf nassen Pixeln addiert. Das Modell ist ein CPU-Referenzpfad.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WET_ROUGHNESS` | `float` | `0.05` | Glatte Roughness einer nassen Oberfläche. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WetSurfacePass(int width, int height, float[] occlusion)` | Erstellt den Pass. | `width`: Breite in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`)<br>`occlusion`: Occlusion-Maske, 1 = überdacht, Länge `width * height` | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addDrop(float x, float y, float birth)` | Fügt einen Regentropfen hinzu, der zum Zeitpunkt `birth` auf `(x, y)` auftrifft. | `x`: Position X in Pixeln<br>`y`: Position Y in Pixeln<br>`birth`: Zeitpunkt des Aufschlags in Sekunden | – | – |
| `void apply(float[] albedo, float[] roughness, float rain, float time, float[] outAlbedo, float[] outRoughness)` | Berechnet die Nass-Ausgabe. | `albedo`: Albedo RGB je Pixel, Länge `width * height * 3`<br>`roughness`: Roughness je Pixel, Länge `width * height`<br>`rain`: Regenstärke im Bereich `[0, 1]`<br>`time`: Zeit in Sekunden<br>`outAlbedo`: Ziel für Albedo, gleiche Länge wie `albedo`<br>`outRoughness`: Ziel für Roughness, gleiche Länge wie `roughness` | – | `IllegalArgumentException`: bei falschen Längen oder `rain` außerhalb von \[0, 1\] |
| `float ripple(float x, float y, float time)` | Summiert die Kreiswellen aller Tropfen an einer Pixelposition. | `x`: Pixel X (Mitte)<br>`y`: Pixel Y (Mitte)<br>`time`: Zeit in Sekunden | Wellenhöhe im Bereich `[-1, 1]` | – |
