# `de.swfdtf.physics`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Aabb`

```text
final record Aabb
```

Unveränderliche achsenparallele 3D-Bounding-Box (für 2D-Anwendungen `minZ = maxZ = 0` setzen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | minimale x-Koordinate |
| `minY` | `double` | minimale y-Koordinate |
| `minZ` | `double` | minimale z-Koordinate |
| `maxX` | `double` | maximale x-Koordinate |
| `maxY` | `double` | maximale y-Koordinate |
| `maxZ` | `double` | maximale z-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Aabb ofCenter(Vec3 center, Vec3 half)` | Erzeugt eine Box aus Mittelpunkt und halben Ausdehnungen. | `center`: Mittelpunkt<br>`half`: halbe Ausdehnungen (nicht negativ) | neue Box | – |
| `boolean overlaps(Aabb o)` | Prüft auf Überlappung (Berührung zählt als Überlappung). | `o`: andere Box | `true` bei Überlappung | – |
| `boolean contains(Aabb o)` | Prüft, ob `o` vollständig in dieser Box liegt. | `o`: andere Box | `true`, wenn enthalten | – |
| `Aabb union(Aabb o)` | Vereinigungsbox. | `o`: andere Box | kleinste Box, die beide enthält | – |
| `Aabb fatten(double margin)` | Vergrößert die Box in alle Richtungen. | `margin`: Rand | vergrößerte Box | – |
| `double surfaceArea()` | Oberfläche (Kostenmaß der Surface-Area-Heuristic). | – | Oberfläche `2(xy + yz + zx)` | – |
| `Vec3 center()` | Mittelpunkt. | – | Mittelpunkt der Box | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double minZ()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double maxZ()` | – | – | – | – |

## `AnalyticCollision`

```text
final class AnalyticCollision
```

Geschlossene analytische Narrowphase für Kugeln, Kapseln und Quader (`#3632`). Alle Routinen liefern ein `ContactInfo` (Normale von A nach B, `separation > 0` getrennt, sonst negative Eindringtiefe) und kommen ohne Iteration über Stützfunktionen aus: • Kugel-Kugel: Mittelpunktsabstand. • Kugel-Kapsel und Kapsel-Kapsel: exakter Segment-Segment-Abstand. Die Lösung ist das Minimum aus der inneren kritischen Stelle und den vier Endpunkt-Projektionen; das deckt parallele, kollineare und degenerierte (Länge 0) Strecken ohne Division durch kleine Nenner ab. Bei parallelen, überlappenden Strecken liegt der Kontaktpunkt in der Mitte des Überlappungsbereichs. • Kugel-Quader und Kapsel-Quader: exakter Strecke-OBB-Abstand. Die Abstandsfunktion entlang der Strecke ist konvex und stückweise quadratisch (Knickstellen an den sechs Slab-Ebenen) und wird je Intervall analytisch minimiert. Schneidet die Strecke den Quader, bestimmt die Stelle maximaler Einbettung die Normale (nächste Fläche). Schneiden sich die Kernstrecken zweier Kapseln, ist die Normale nicht durch einen Abstand bestimmt; sie wird dann als Kreuzprodukt der Achsen (bei Parallelität: eine stabile Senkrechte) gewählt und auf B gerichtet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContactInfo sphereSphere(Vec3 centerA, double radiusA, Vec3 centerB, double radiusB)` | Kugel-Kugel. | `centerA`: Mittelpunkt A<br>`radiusA`: Radius A<br>`centerB`: Mittelpunkt B<br>`radiusB`: Radius B | Kontaktinformation (Normale A nach B) | – |
| `static ContactInfo sphereCapsule(Vec3 center, double radius, Vec3 capsuleP0, Vec3 capsuleP1, double capsuleR)` | Kugel (A) gegen Kapsel (B). | `center`: Kugelmittelpunkt<br>`radius`: Kugelradius<br>`capsuleP0`: erster Endpunkt der Kapselachse<br>`capsuleP1`: zweiter Endpunkt der Kapselachse<br>`capsuleR`: Kapselradius | Kontaktinformation (Normale Kugel nach Kapsel) | – |
| `static ContactInfo capsuleCapsule(Vec3 a0, Vec3 a1, double ra, Vec3 b0, Vec3 b1, double rb)` | Kapsel-Kapsel. | `a0`: erster Endpunkt der Achse A<br>`a1`: zweiter Endpunkt der Achse A<br>`ra`: Radius A<br>`b0`: erster Endpunkt der Achse B<br>`b1`: zweiter Endpunkt der Achse B<br>`rb`: Radius B | Kontaktinformation (Normale A nach B) | – |
| `static ContactInfo sphereBox(Vec3 center, double radius, Vec3 boxCenter, Quat boxOrientation, Vec3 halfExtents)` | Kugel (A) gegen Quader (B). | `center`: Kugelmittelpunkt<br>`radius`: Kugelradius<br>`boxCenter`: Quadermittelpunkt<br>`boxOrientation`: Quaderorientierung<br>`halfExtents`: halbe Kantenlängen des Quaders | Kontaktinformation (Normale Kugel nach Quader) | – |
| `static ContactInfo capsuleBox(Vec3 p0, Vec3 p1, double radius, Vec3 boxCenter, Quat boxOrientation, Vec3 halfExtents)` | Kapsel (A) gegen Quader (B) über den exakten Strecke-OBB-Abstand. | `p0`: erster Endpunkt der Kapselachse<br>`p1`: zweiter Endpunkt der Kapselachse<br>`radius`: Kapselradius<br>`boxCenter`: Quadermittelpunkt<br>`boxOrientation`: Quaderorientierung<br>`halfExtents`: halbe Kantenlängen des Quaders | Kontaktinformation (Normale Kapsel nach Quader) | – |
| `static AnalyticCollision.SegmentPoints closestSegmentSegment(Vec3 p0, Vec3 p1, Vec3 q0, Vec3 q1)` | Exakte nächste Punkte zweier Strecken (auch parallel, kollinear oder entartet). | `p0`: Anfang der ersten Strecke<br>`p1`: Ende der ersten Strecke<br>`q0`: Anfang der zweiten Strecke<br>`q1`: Ende der zweiten Strecke | nächste Punkte samt Parametern | – |

## `AnalyticCollision.SegmentPoints`

```text
static final record AnalyticCollision.SegmentPoints
```

Nächste Punkte zweier Strecken.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `s` | `double` | Parameter auf der ersten Strecke `[0, 1]` |
| `t` | `double` | Parameter auf der zweiten Strecke `[0, 1]` |
| `pointA` | `Vec3` | Punkt auf der ersten Strecke |
| `pointB` | `Vec3` | Punkt auf der zweiten Strecke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SegmentPoints(double s, double t, Vec3 pointA, Vec3 pointB)` | – | `s`<br>`t`<br>`pointA`<br>`pointB` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double distance()` | Abstand der beiden Punkte. | – | euklidischer Abstand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double s()` | – | – | – | – |
| `double t()` | – | – | – | – |
| `Vec3 pointA()` | – | – | – | – |
| `Vec3 pointB()` | – | – | – | – |

## `BallSocketJoint`

```text
final class BallSocketJoint extends Joint
```

Kugelgelenk (Spherical) mit optionalem Swing-Kegel-Limit (`#3640`). Sperrt die drei translatorischen Freiheitsgrade: die Ankerpunkte beider Körper fallen zusammen; die Rotation ist frei. Optional begrenzt `setConeLimit(Vec3, Vec3, double)` den Winkel zwischen einer Achse in A und einer Achse in B auf höchstens `maxAngle` (Schulter, Kette). Der Kegel wird wie die Hinge-Limits spekulativ auf Geschwindigkeitsebene und danach auf Positionsebene durchgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BallSocketJoint(RigidBody a, RigidBody b, Vec3 pivotA, Vec3 pivotB)` | Erzeugt ein Kugelgelenk. | `a`: Körper A (statisch erlaubt)<br>`b`: Körper B<br>`pivotA`: Pivot im Körperraum von A<br>`pivotB`: Pivot im Körperraum von B | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCompliance(double compliance)` | Setzt die Nachgiebigkeit `alpha` (m/N) der Punktbedingung. Wirkt nur im `SolverMode#XPBD`-Modus: `0` = hart, größere Werte machen das Gelenk weicher (physikalisch skaliert über `alpha / dt²`, unabhängig von Substep-Zahl und Zeitschritt). | `compliance`: Nachgiebigkeit, nicht negativ | – | – |
| `double compliance()` | Nachgiebigkeit der Punktbedingung (nur XPBD). | – | `alpha` in m/N | – |
| `void setConeLimit(Vec3 axisA, Vec3 axisB, double maxAngle)` | Aktiviert das Swing-Kegel-Limit. | `axisA`: Kegelachse im Körperraum von A (wird normiert)<br>`axisB`: Referenzachse im Körperraum von B (wird normiert); zeigt in Ruhe entlang der Kegelachse<br>`maxAngle`: größter erlaubter Winkel zwischen den Achsen in rad (`0 < maxAngle < π`) | – | – |
| `void disableConeLimit()` | Deaktiviert das Kegel-Limit. | – | – | – |
| `double pivotError()` | Abstand der beiden Pivot-Punkte in der Welt (Soll: 0). | – | Pivot-Abweichung in Metern | – |
| `double coneAngle()` | Aktueller Winkel zwischen den Kegelachsen. | – | Winkel in rad (`0` ohne Kegel-Limit) | – |

## `Body2D`

```text
final class Body2D
```

Starrkörper des 2D-Pfads (`PhysicsWorld2D`, `#3629`): Pose `(x, y, angle)`, skalare Trägheit `I_z` und Form Kreis oder Quader – ohne 3D-Overhead (keine `Vec3`/`Quat`-Objekte, nur `double`-Felder). Masse 0 bedeutet statisch (unendliche Masse und Trägheit). Instanzen werden ausschließlich von der Welt erzeugt. Nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Stabile, aufsteigende Körper-ID. | – | ID | – |
| `Body2D.ShapeType shapeType()` | Form des Körpers. | – | Kreis oder Quader | – |
| `boolean isStatic()` | Prüft, ob der Körper statisch ist. | – | `true` bei Masse 0 | – |
| `double mass()` | Masse. | – | Masse in kg (0 = statisch) | – |
| `double inertia()` | Skalares Massenträgheitsmoment um die z-Achse `I_z`. | – | `I_z` in kg·m² (0 = statisch) | – |
| `double halfWidth()` | Radius (Kreis) bzw. halbe Breite (Quader). | – | halbe Ausdehnung in x | – |
| `double halfHeight()` | Halbe Höhe des Quaders (bei Kreisen gleich dem Radius). | – | halbe Ausdehnung in y | – |
| `double x()` | X-Position des Schwerpunkts. | – | x in Metern | – |
| `double y()` | Y-Position des Schwerpunkts. | – | y in Metern | – |
| `double angle()` | Drehwinkel gegen den Uhrzeigersinn. | – | Winkel in Radiant | – |
| `double vx()` | Lineare Geschwindigkeit in x. | – | m/s | – |
| `double vy()` | Lineare Geschwindigkeit in y. | – | m/s | – |
| `double omega()` | Winkelgeschwindigkeit. | – | rad/s | – |
| `void setPose(double x, double y, double angle)` | Teleportiert den Körper. | `x`: neue x-Position<br>`y`: neue y-Position<br>`angle`: neuer Winkel in Radiant | – | – |
| `void setVelocity(double vx, double vy, double omega)` | Setzt die Geschwindigkeiten (ignoriert für statische Körper). | `vx`: lineare Geschwindigkeit in x<br>`vy`: lineare Geschwindigkeit in y<br>`omega`: Winkelgeschwindigkeit | – | – |
| `double friction()` | Reibungskoeffizient. | – | Reibung | – |
| `void setFriction(double friction)` | Setzt die Reibung (Kontakt: geometrisches Mittel beider Körper). | `friction`: Reibungskoeffizient (nicht negativ) | – | – |
| `double restitution()` | Restitution. | – | Rückprallzahl | – |
| `void setRestitution(double restitution)` | Setzt die Restitution (Kontakt: Maximum beider Körper). | `restitution`: Rückprallzahl `0..1` | – | – |
| `double kineticEnergy()` | Kinetische Energie `½·m·v² + ½·I_z·ω²`. | – | Energie in Joule | – |

## `Body2D.ShapeType`

```text
static final enum Body2D.ShapeType
```

Form eines 2D-Körpers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CIRCLE` | Kreis um den Ursprung. |
| `BOX` | Achsenparalleler Quader im Körperraum (rotiert mit `angle`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Body2D.ShapeType[] values()` | – | – | – | – |
| `static Body2D.ShapeType valueOf(String name)` | – | `name` | – | – |

## `BodyList`

```text
final class BodyList
```

Wiederverwendbare Körperliste für die `overlap*`-Abfragen von `SceneQuery` (`#3637`). Das interne Array wächst nur bei Bedarf; nach dem Einschwingen entstehen keine Allokationen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BodyList(int initialCapacity)` | Erzeugt eine leere Liste. | `initialCapacity`: Anfangskapazität (mindestens 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Anzahl der Körper. | – | Größe | – |
| `RigidBody get(int index)` | Körper `index` (aufsteigende Körper-ID). | `index`: Index `0..size-1` | Körper | – |
| `void clear()` | Leert die Liste. | – | – | – |

## `BoxShape`

```text
final record BoxShape implements ConvexShape
```

Quader mit halben Ausdehnungen um den Körperursprung (`#3624`, `#3626`). Flächen-Index `f = 2 * achse + (negativ ? 1 : 0)`; Flächenecken werden gegen den Uhrzeigersinn (von außen betrachtet) geliefert und tragen stabile Indizes `0..3` für Feature-IDs des Contact-Manifolds.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `halfExtents` | `Vec3` | halbe Kantenlängen (alle positiv) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FACE_COUNT` | `int` | `6` | Anzahl der Flächen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoxShape(Vec3 halfExtents)` | Validiert die Ausdehnungen. | `halfExtents`: halbe Kantenlängen (alle positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 localSupport(Vec3 d)` | – | `d` | – | – |
| `Mat3 localInertia(double mass)` | – | `mass` | – | – |
| `static Vec3 faceNormal(int face)` | Lokale Außennormale einer Fläche. | `face`: Flächen-Index `0..5` | Einheitsnormale | – |
| `Vec3[] faceVertices(int face)` | Lokale Ecken einer Fläche, gegen den Uhrzeigersinn um die Außennormale. | `face`: Flächen-Index `0..5` | vier Eckpunkte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 halfExtents()` | – | – | – | – |

## `BroadphaseMode`

```text
final enum BroadphaseMode
```

Auswahl des Broadphase-Algorithmus der `PhysicsWorld` (`#3623`, `#3652`, `#3653`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BVH` | Inkrementeller Dynamic-AABB-Tree mit Pair-Cache (Standard). |
| `SAP_3D` | Zeitkohärentes 3-Achsen-Sweep-and-Prune mit Insertion-Sort auf Endpunkt-Listen. |
| `SAP_1D` | 1-Achsen-Sweep-and-Prune (X-Achse sortiert, Y/Z beim Sweep geprüft). |
| `SPATIAL_HASH` | Deterministisches Spatial-Hashing-Gitter mit fester Zellgröße. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BroadphaseMode[] values()` | – | – | – | – |
| `static BroadphaseMode valueOf(String name)` | – | `name` | – | – |

## `BroadphasePairCache`

```text
final class BroadphasePairCache
```

Broadphase aus `DynamicAabbTree` und persistentem Pair-Cache potenzieller Kollisionspaare (`#3623`). Nur umgehängte Proxies (Move-Buffer) werden pro Update gegen den Baum abgefragt; neue Paare kommen in eine primitive Open-Addressing-Hashmenge plus eine dichte Liste in Entstehungsreihenfolge (deterministisch). Paare, deren fette AABBs sich nicht mehr überlappen, werden beim Update entfernt. Ein Paar ist als `long` `(min(proxyA, proxyB) << 32) | max(proxyA, proxyB)` kodiert. Allokationsfrei im eingeschwungenen Zustand. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BroadphasePairCache()` | Erzeugt eine Broadphase mit Standard-Rand. | – | – |
| `BroadphasePairCache(DynamicAabbTree tree)` | Erzeugt eine Broadphase über einem vorhandenen (leeren) Baum. | `tree`: zugrunde liegender Baum | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long pairKey(int proxyA, int proxyB)` | Kodiert ein Paar ordnungsunabhängig. | `proxyA`: erste Proxy-ID<br>`proxyB`: zweite Proxy-ID | Paarschlüssel | – |
| `static int proxyA(long key)` | Kleinere Proxy-ID eines Paarschlüssels. | `key`: Paarschlüssel | kleinere Proxy-ID | – |
| `static int proxyB(long key)` | Größere Proxy-ID eines Paarschlüssels. | `key`: Paarschlüssel | größere Proxy-ID | – |
| `void setPairFilter(BroadphasePairCache.ProxyPairFilter filter)` | Setzt den Paarfilter und bewertet vorhandene Paare neu: nicht mehr zugelassene Paare werden entfernt. Neu zugelassene Paare entstehen, sobald die beteiligten Proxies über `requeue(int)` erneut vorgemerkt werden. | `filter`: Filter oder `null` (alles zulassen) | – | – |
| `void requeue(int proxyId)` | Merkt einen Proxy für die Paarsuche des nächsten `updatePairs()` vor. | `proxyId`: Proxy-ID | – | – |
| `DynamicAabbTree tree()` | Zugrunde liegender Baum. | – | Baum | – |
| `int createProxy(Aabb aabb, int userData)` | Legt einen Proxy an und merkt ihn für das nächste Pair-Update vor. | `aabb`: enge Box<br>`userData`: Nutzerwert | Proxy-ID | – |
| `void destroyProxy(int proxyId)` | Entfernt einen Proxy samt aller zugehörigen Paare. | `proxyId`: Proxy-ID | – | – |
| `boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement)` | Aktualisiert einen Proxy; wird er im Baum umgehängt, wird er für das Pair-Update vorgemerkt. | `proxyId`: Proxy-ID<br>`aabb`: neue enge Box<br>`displacement`: Verschiebung seit dem letzten Update | `true`, wenn der Proxy umgehängt wurde | – |
| `int updatePairs()` | Aktualisiert den Pair-Cache: entfernt Paare ohne Fat-AABB-Überlappung und fügt neue Paare der umgehängten Proxies hinzu. | – | Anzahl der Paare im Cache | – |
| `int pairCount()` | Anzahl der Paare im Cache. | – | Paaranzahl | – |
| `long pairAt(int index)` | Liefert ein Paar per Index (Reihenfolge: Entstehungsreihenfolge, deterministisch). | `index`: Index `0..pairCount()-1` | Paarschlüssel | – |
| `boolean containsPair(int proxyA, int proxyB)` | Prüft, ob ein Paar im Cache liegt. | `proxyA`: erste Proxy-ID<br>`proxyB`: zweite Proxy-ID | `true`, wenn vorhanden | – |

## `BroadphasePairCache.ProxyPairFilter`

```text
static interface BroadphasePairCache.ProxyPairFilter
```

Filter über den Nutzerwerten zweier Proxies; verworfene Paare entstehen gar nicht erst im Pair-Cache (`#3633`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean accept(int userDataA, int userDataB)` | Entscheidet über ein Paar. | `userDataA`: Nutzerwert des ersten Proxys<br>`userDataB`: Nutzerwert des zweiten Proxys | `true` = Paar zulassen | – |

## `CapsuleShape`

```text
final record CapsuleShape implements ConvexShape
```

Kapsel (Zylinder mit Halbkugel-Kappen) entlang der lokalen Y-Achse (`#3632`). Die Kernstrecke liegt von `(0, -halfHeight, 0)` bis `(0, +halfHeight, 0)`; alle Punkte der Form haben höchstens `radius` Abstand zu dieser Strecke. `halfHeight == 0` ergibt eine Kugel. Die Stützfunktion ist `±halfHeight·ŷ + radius·d/|d|`, die Trägheit setzt sich aus Zylinder und zwei Halbkugeln zusammen (Parallel- Axis-Theorem für die Kappen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `halfHeight` | `double` | halbe Länge der Kernstrecke (nicht negativ) |
| `radius` | `double` | Radius (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CapsuleShape(double halfHeight, double radius)` | Validiert die Maße. | `halfHeight`: halbe Länge der Kernstrecke (nicht negativ)<br>`radius`: Radius (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 localSupport(Vec3 direction)` | – | `direction` | – | – |
| `Mat3 localInertia(double mass)` | – | `mass` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double halfHeight()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `CcdMode`

```text
final enum CcdMode
```

Modus der kontinuierlichen Kollisionserkennung eines `RigidBody` (`#3634`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine kontinuierliche Erkennung (diskrete Schritte). |
| `SWEPT` | Swept-Test mit Conservative Advancement: Die Positionsintegration wird auf den Time of Impact begrenzt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CcdMode[] values()` | – | – | – | – |
| `static CcdMode valueOf(String name)` | – | `name` | – | – |

## `CharacterController`

```text
final class CharacterController
```

Kinematischer Character-Controller-Kern (`#3643`) auf Basis von Kapsel-Sweeps (`SceneQuery`). Die Kapsel ist an der Y-Achse ausgerichtet; `position()` ist ihr Mittelpunkt. Bewegung folgt der Collide-and-Slide-Schleife: Die Kapsel wird entlang der Restbewegung geschwenkt, bis auf die Skin-Width vor die Fläche gefahren, die Restbewegung wird an der Fläche projiziert und der Vorgang bis zu `maxIterations()`-mal wiederholt. Horizontal- und Vertikalanteil werden getrennt behandelt: • begehbare Flächen (Winkel zur Senkrechten `<= maxSlopeAngle`): horizontale Bewegung läuft mit erhaltener Geschwindigkeit an der Schräge entlang; die Gravitations-Projektion bricht an begehbaren Flächen ab, der Charakter rutscht nicht ab; • zu steile Flächen : die Restbewegung wird projiziert und nie nach oben gelenkt (kein Erklimmen), die Gravitation gleitet an ihnen ab; • spitze Ecken : bei zwei einander zugewandten Flächen wird entlang der Kreuzungslinie (Crease) weitergeglitten, statt zwischen den Flächen hin- und herzuspringen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SKIN_WIDTH` | `double` | `0.02` | Standard-Skin-Width in Metern. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CharacterController(SceneQuery query, double radius, double height, Vec3 position)` | Erzeugt einen Controller. | `query`: Szenenabfrage der Welt, gegen die geschwenkt wird<br>`radius`: Kapselradius (positiv)<br>`height`: Gesamthöhe der Kapsel (mindestens `2 * radius`)<br>`position`: Startposition des Kapselmittelpunkts | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 position()` | Mittelpunkt der Kapsel. | – | aktuelle Position | – |
| `void setPosition(Vec3 position)` | Setzt die Position (Teleport) und verwirft Fall-Geschwindigkeit und Bodenkontakt. | `position`: neue Position | – | – |
| `double maxSlopeAngle()` | Steilster begehbarer Neigungswinkel. | – | Winkel in rad | – |
| `void setMaxSlopeAngle(double radians)` | Setzt den steilsten begehbaren Neigungswinkel. | `radians`: Winkel zwischen Fläche und Horizontale in rad (`0 < radians < π/2`) | – | – |
| `double skinWidth()` | Abstand, den die Kapsel zu Flächen einhält. | – | Skin-Width in Metern | – |
| `void setSkinWidth(double skinWidth)` | Setzt die Skin-Width. | `skinWidth`: Abstand zu Flächen in Metern (positiv) | – | – |
| `int maxIterations()` | Maximale Slide-Iterationen je Bewegung. | – | Iterationszahl | – |
| `void setMaxIterations(int maxIterations)` | Setzt die maximale Zahl der Slide-Iterationen. | `maxIterations`: mindestens 1 | – | – |
| `void setLayerMask(int layerMask)` | Setzt die Layer-Maske der Sweeps. | `layerMask`: Maske (`-1` = alle) | – | – |
| `void setGravity(double gravity)` | Setzt die Fallbeschleunigung für `update(Vec3, double)`. | `gravity`: Beschleunigung in m/s² (positiv = nach unten) | – | – |
| `boolean isGrounded()` | Ob die Kapsel auf einer begehbaren Fläche steht. | – | `true` bei Bodenkontakt | – |
| `Vec3 groundNormal()` | Normale der Standfläche (Senkrechte, solange nicht `isGrounded()`). | – | Einheitsnormale | – |
| `double verticalVelocity()` | Aktuelle Fall-Geschwindigkeit (nach oben positiv). | – | Vertikalgeschwindigkeit in m/s | – |
| `void setVerticalVelocity(double verticalVelocity)` | Setzt die Vertikalgeschwindigkeit (z. B. Sprung) und löst den Bodenkontakt. | `verticalVelocity`: Geschwindigkeit in m/s (nach oben positiv) | – | – |
| `Vec3 update(Vec3 horizontalVelocity, double dt)` | Ein Zeitschritt: Gravitation integrieren und `horizontalVelocity * dt` plus Fallbewegung ausführen. | `horizontalVelocity`: gewünschte Horizontalgeschwindigkeit (die Y-Komponente wird ignoriert)<br>`dt`: Schrittweite in Sekunden | tatsächliche Verschiebung | – |
| `Vec3 move(Vec3 displacement)` | Bewegt den Charakter um `displacement` mit Collide-and-Slide. | `displacement`: gewünschte Verschiebung | tatsächliche Verschiebung | – |

## `CollisionPairFilter`

```text
interface CollisionPairFilter
```

Optionaler Filter-Callback einer `PhysicsWorld` für Körperpaare (`#3633`). Wird bei der Paarbildung der Broadphase aufgerufen, nachdem Kategorie-/Masken-Bits und `LayerMatrix` das Paar zugelassen haben. Der Callback muss deterministisch und symmetrisch sein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean shouldCollide(RigidBody a, RigidBody b)` | Entscheidet, ob ein Paar kollidieren darf. | `a`: erster Körper<br>`b`: zweiter Körper | `true` = Paar bleibt erhalten | – |

## `CombineMode`

```text
final enum CombineMode
```

Regel, nach der zwei Material-Werte (Reibung bzw. Restitution) zu einem Kontaktwert verschmolzen werden (`#3651`). Haben beide Materialien unterschiedliche Modi, gewinnt der Modus mit der höheren `priority()` (`AVERAGE` &lt; `MIN` &lt; `MULTIPLY` &lt; `MAX`), wie bei gängigen Physik-Engines.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AVERAGE` | Arithmetisches Mittel `(a + b) / 2`. |
| `MIN` | Kleinerer Wert. |
| `MULTIPLY` | Produkt `a · b`. |
| `MAX` | Größerer Wert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CombineMode[] values()` | – | – | – | – |
| `static CombineMode valueOf(String name)` | – | `name` | – | – |
| `int priority()` | Rang bei unterschiedlichen Modi beider Kontaktpartner (höher gewinnt). | – | Priorität | – |
| `double combine(double a, double b)` | Verschmilzt zwei Werte. | `a`: Wert des ersten Materials<br>`b`: Wert des zweiten Materials | kombinierter Wert | – |
| `static CombineMode resolve(CombineMode a, CombineMode b)` | Wählt den gültigen Modus eines Kontaktpaars. | `a`: Modus des ersten Materials<br>`b`: Modus des zweiten Materials | Modus mit der höheren Priorität (bei Gleichstand `a`) | – |

## `CompoundShape`

```text
final class CompoundShape implements ConvexShape
```

Zusammengesetzte Form aus mehreren konvexen Sub-Collidern unter einem einzigen `RigidBody` (`#3635`). Jedes `Child` trägt Form, Lage im Autorenraum (Position und Orientierung) und Masse. Gesamtmasse und Schwerpunkt ergeben sich als Summe bzw. massengewichtetes Mittel; der Trägheitstensor um den Schwerpunkt ist `Σ (R·I_i·Rᵀ + m_i·(|d|²·E − d·dᵀ))` mit `d = p_i − COM` (Parallel-Axis-Theorem, vollständig inklusive Deviationsmomenten). Körperraum: Der Körperursprung ist der Schwerpunkt; `localSupport(Vec3)` und alle Kind-Lagen sind auf ihn bezogen. Beim Anlegen mit `PhysicsWorld.createBody(compound, mass, comPosition, orientation)` ist `comPosition` also die Weltposition des Schwerpunkts, die Masse skaliert den Tensor (`mass/totalMass`). Die Kontakterzeugung (`ContactGenerator`) prüft Compounds kindweise; `localSupport(Vec3)` liefert nur die konvexe Hülle der Vereinigung (für Broadphase-AABB und Hüllradius).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompoundShape(List<CompoundShape.Child> children)` | Erzeugt die Compound-Form und berechnet Masse, Schwerpunkt und Trägheit. | `children`: mindestens ein Sub-Collider | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<CompoundShape.Child> children()` | Sub-Collider mit auf den Schwerpunkt bezogenen Positionen (Körperraum). | – | unveränderliche Liste | – |
| `double totalMass()` | Gesamtmasse (Summe der Kindmassen). | – | Masse in kg | – |
| `Vec3 centerOfMass()` | Schwerpunkt im Autorenraum. | – | Schwerpunkt | – |
| `Mat3 inertiaAboutCenterOfMass()` | Trägheitstensor um den Schwerpunkt für die Gesamtmasse (Achsen des Autorenraums). | – | Tensor | – |
| `Vec3 localSupport(Vec3 direction)` | – | `direction` | – | – |
| `Mat3 localInertia(double mass)` | – | `mass` | – | – |

## `CompoundShape.Child`

```text
static final record CompoundShape.Child
```

Sub-Collider.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shape` | `ConvexShape` | konvexe Form im Kindraum |
| `position` | `Vec3` | Kindursprung im Autorenraum |
| `orientation` | `Quat` | Kindorientierung im Autorenraum |
| `mass` | `double` | Masse des Kinds in kg (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Child(ConvexShape shape, Vec3 position, Quat orientation, double mass)` | Validiert das Kind. | `shape`: konvexe Form im Kindraum<br>`position`: Kindursprung im Autorenraum<br>`orientation`: Kindorientierung im Autorenraum<br>`mass`: Masse des Kinds in kg (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ConvexShape shape()` | – | – | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat orientation()` | – | – | – | – |
| `double mass()` | – | – | – | – |

## `ContactGenerator`

```text
final class ContactGenerator
```

Erzeugt Kontaktpunkte für ein Körperpaar aus GJK/EPA (`#3624`) und – für Quader – Flächen-Clipping mit Feature-IDs (`#3626`). Die GJK/EPA-Normale bestimmt Referenz- und Inzidenzfläche (mit Hysterese zugunsten von A). Die Inzidenzfläche wird nach Sutherland-Hodgman gegen die Seitenebenen der Referenzfläche geclippt; jeder Punkt erhält eine Feature-ID aus Referenzfläche, Inzidenzfläche und Ecken-/Clip-Kennung. Kanten-Kanten-Kontakte und allgemeine Hüllen liefern einen einzelnen EPA-Punkt ohne Feature-ID, der persistent im Manifold akkumuliert wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContactGenerator.Result generate(RigidBody a, RigidBody b, double speculativeMargin)` | Erzeugt Kontakte für `(a, b)`. | `a`: Körper A<br>`b`: Körper B<br>`speculativeMargin`: maximaler positiver Abstand, bis zu dem (spekulative) Kontakte erzeugt werden | Kontakte | – |

## `ContactGenerator.Result`

```text
static final record ContactGenerator.Result
```

Ergebnis der Kontakterzeugung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `points` | `List<ContactPoint>` | Kontaktpunkte (ggf. leer) |
| `complete` | `boolean` | `true`, wenn der Satz vollständig ist (Clipping) und den Cache ersetzt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<ContactPoint> points, boolean complete)` | – | `points`<br>`complete` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ContactPoint> points()` | – | – | – | – |
| `boolean complete()` | – | – | – | – |

## `ContactInfo`

```text
final record ContactInfo
```

Ergebnis der GJK/EPA-Narrowphase für ein Formpaar `(A, B)` (`#3624`). Die Normale zeigt von `A` nach `B`. Bei Durchdringung gilt `pointA - pointB ≈ normal * depth` (`pointA` ist der tiefste Punkt von A in B, `pointB` der tiefste Punkt von B in A); verschiebt man B um `normal * depth`, berühren sich die Formen nur noch. Bei Trennung sind `pointA`/`pointB` die nächstgelegenen Punkte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `intersecting` | `boolean` | `true`, wenn sich die Formen durchdringen oder berühren |
| `separation` | `double` | Abstand (`> 0` getrennt) bzw. negative Eindringtiefe |
| `normal` | `Vec3` | Einheits-Kontaktnormale von A nach B |
| `pointA` | `Vec3` | Welt-Kontaktpunkt auf A |
| `pointB` | `Vec3` | Welt-Kontaktpunkt auf B |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContactInfo(boolean intersecting, double separation, Vec3 normal, Vec3 pointA, Vec3 pointB)` | – | `intersecting`<br>`separation`<br>`normal`<br>`pointA`<br>`pointB` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double depth()` | Eindringtiefe (0 bei Trennung). | – | nicht negative Tiefe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean intersecting()` | – | – | – | – |
| `double separation()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |
| `Vec3 pointA()` | – | – | – | – |
| `Vec3 pointB()` | – | – | – | – |

## `ContactManifold`

```text
final class ContactManifold
```

Persistentes Contact-Manifold eines Körperpaars mit bis zu vier Punkten (`#3626`). Neue Kontaktpunkte werden über ihre Feature-ID (Fallback: räumliche Nähe) mit dem Vorframe abgeglichen und übernehmen bei Treffer die akkumulierten Impulse (Warm-Start). Gecachte Punkte, deren lokale Anker in Normal- oder Tangentialrichtung zu weit gedriftet sind, werden automatisch verworfen. Mehr als vier Kandidaten werden mit einer Maximal-Aufspannflächen-Heuristik reduziert (tiefster Punkt, entferntester Punkt, maximale Dreiecksfläche, maximal außerhalb des Dreiecks liegender vierter Punkt).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_POINTS` | `int` | `4` | Maximale Punktanzahl. |
| `DEFAULT_BREAKING_THRESHOLD` | `double` | `0.02` | Standard-Drift-Schwelle (m) für Invalidierung und Nähe-Abgleich. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContactManifold(RigidBody bodyA, RigidBody bodyB, double breakingThreshold)` | Erzeugt ein leeres Manifold. | `bodyA`: Körper A<br>`bodyB`: Körper B<br>`breakingThreshold`: Drift-Schwelle in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RigidBody bodyA()` | Körper A. | – | Körper A | – |
| `RigidBody bodyB()` | Körper B. | – | Körper B | – |
| `int pointCount()` | Anzahl der Punkte. | – | `0..MAX_POINTS` | – |
| `ContactPoint point(int index)` | Liefert einen Punkt. | `index`: Index | Kontaktpunkt | – |
| `void clear()` | Verwirft alle gecachten Punkte. | – | – | – |
| `int refresh()` | Aktualisiert die gecachten Punkte auf die aktuellen Posen und verwirft gedriftete Punkte. | – | Anzahl verworfener Punkte | – |
| `int update(List<ContactPoint> fresh, boolean replaceAll)` | Übernimmt neue Kontaktpunkte und gleicht sie mit dem Cache ab. | `fresh`: neue Punkte des aktuellen Ticks<br>`replaceAll`: `true`: vollständiger Satz (Clipping) ersetzt den Cache; `false`: Punkte werden persistent hinzugefügt (z. B. Einzelpunkte aus EPA) | Anzahl der Cache-Treffer (warm gestartete Punkte) | – |
| `static List<ContactPoint> reduce(List<ContactPoint> candidates)` | Reduziert eine Kandidatenmenge auf höchstens vier Punkte mit maximaler Aufspannfläche. | `candidates`: Kandidaten (mindestens ein Punkt) | höchstens vier Punkte in deterministischer Reihenfolge | – |

## `ContactPoint`

```text
final class ContactPoint
```

Einzelner Kontaktpunkt eines `ContactManifold` inklusive akkumulierter Impulse für Warm-Starting (`#3625`, `#3626`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NO_FEATURE` | `int` | `-1` | Feature-ID für Punkte ohne topologische Kennung (Abgleich nur über Nähe). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContactPoint(int featureId, RigidBody bodyA, RigidBody bodyB, Vec3 worldA, Vec3 worldB, Vec3 normal)` | Erzeugt einen Kontaktpunkt. | `featureId`: Feature-ID (oder `NO_FEATURE`)<br>`bodyA`: Körper A<br>`bodyB`: Körper B<br>`worldA`: Weltpunkt auf A<br>`worldB`: Weltpunkt auf B<br>`normal`: Einheitsnormale von A nach B | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int featureId()` | Feature-ID (stabile topologische Kennung, z. B. Referenzfläche + Clip-Kante/Ecke). | – | Feature-ID | – |
| `Vec3 worldA()` | Weltpunkt auf A. | – | Weltpunkt | – |
| `Vec3 worldB()` | Weltpunkt auf B. | – | Weltpunkt | – |
| `Vec3 normal()` | Kontaktnormale von A nach B. | – | Einheitsnormale | – |
| `double separation()` | Abstand entlang der Normalen (negativ = Durchdringung). | – | Separation | – |
| `double normalImpulse()` | Akkumulierter Normalimpuls (immer `>= 0`). | – | Normalimpuls | – |
| `boolean warmStarted()` | Prüft, ob der Punkt im aktuellen Tick aus dem Cache warm gestartet wurde. | – | `true` bei Cache-Treffer | – |

## `ContactSolver`

```text
final class ContactSolver
```

Sequential-Impulse-/Projected-Gauss-Seidel-Kontaktlöser mit Warm-Starting (`#3625`). Pro Kontaktpunkt werden eine Normalzeile (akkumuliertes Clamping `λ ≥ 0`) und zwei Tangentialzeilen (Coulomb-Reibungskegel `|λt| ≤ μ·λn` mit Haft-/Gleitreibung, `PhysicsMaterial`) gelöst. Die akkumulierten Impulse des Vorframes werden vor der ersten Iteration aufgebracht (Warm-Start). Positionsfehler werden per Split-Impulse abgebaut: Ein Baumgarte-Term mit Slop wirkt nur auf Pseudo-Geschwindigkeiten, die ausschließlich in die Positionsintegration eingehen – so entsteht kein Rückprall und keine Energiezufuhr. Spekulative Kontakte (`separation > 0`) erlauben eine Annäherung bis genau zur Berührung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_VELOCITY_ITERATIONS` | `int` | `8` | Standardanzahl der Velocity-Iterationen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContactSolver(int velocityIterations, double baumgarte, double linearSlop)` | Erzeugt einen Löser. | `velocityIterations`: Anzahl der PGS-Iterationen (≥ 1)<br>`baumgarte`: Baumgarte-Faktor `0..1`<br>`linearSlop`: tolerierte Eindringtiefe in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int velocityIterations()` | Anzahl der Velocity-Iterationen. | – | Iterationen | – |
| `void setVelocityIterations(int velocityIterations)` | Setzt die Anzahl der Velocity-Iterationen. | `velocityIterations`: Iterationen (≥ 1) | – | – |
| `void solve(List<ContactManifold> manifolds, double dt)` | Löst alle Kontakte für einen Zeitschritt (Vorbereitung, Warm-Start, Iterationen). | `manifolds`: Manifolds in deterministischer Reihenfolge<br>`dt`: Zeitschritt in Sekunden | – | – |

## `ContinuousCollision`

```text
final class ContinuousCollision
```

Time of Impact (TOI) zweier bewegter konvexer Körper per Conservative Advancement (`#3634`). Die Körper bewegen sich über den Schritt `dt` linear (Geschwindigkeit) und rotieren mit konstanter Winkelgeschwindigkeit. Aus dem GJK-Abstand `d` und einer oberen Schranke der Annäherungsgeschwindigkeit `max(0, v_rel·n) + |ω_A|·R_A + |ω_B|·R_B` (`R` = Hüllradius um den Körperursprung) folgt ein sicherer Zeitschritt `(d − Zielabstand)/Schranke`, bei dem sich die Körper garantiert nicht berühren. Die Iteration endet, sobald der Abstand im Zielfenster liegt (Treffer), die Annäherung endet oder `t ≥ 1` erreicht ist. Liegt der Start bereits innerhalb der spekulativen Reichweite, entfällt der Test (der Kontaktlöser begrenzt die Annäherung). Dadurch kann ein dünnes Hindernis nicht übersprungen werden, egal wie schnell der Körper ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_DISTANCE` | `double` | `0.01` | Abstand (m), auf dem der Körper vor dem Hindernis angehalten wird (innerhalb der spekulativen Reichweite). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double timeOfImpact(RigidBody moving, RigidBody other, double dt)` | Berechnet den Time of Impact von `moving` gegen `other` über einen Schritt. | `moving`: Körper, dessen Bewegung begrenzt werden soll<br>`other`: Hindernis (darf selbst bewegt sein)<br>`dt`: Schrittweite in Sekunden | Bruchteil `[0, 1)` des Schritts bis zum Treffer, oder `1.0` (kein Treffer) | – |

## `ConvexHullShape`

```text
final class ConvexHullShape implements ConvexShape
```

Konvexe Hülle einer Punktwolke, ausschließlich über die Stützfunktion beschrieben (`#3624`). Die Hülle wird nicht explizit berechnet: Die Stützfunktion maximiert das Skalarprodukt über alle Punkte (bei Gleichstand gewinnt der kleinste Index, deterministisch). Der Trägheitstensor wird über die lokale AABB der Punktwolke angenähert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConvexHullShape(List<Vec3> points)` | Erzeugt die Form. | `points`: mindestens ein Punkt im Körperraum | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConvexHullShape quickHull(List<Vec3> cloud)` | Erzeugt die Form aus der minimalen konvexen Hülle einer Punktwolke (`QuickHull`, `#3647`). | `cloud`: mindestens vier nicht komplanare Punkte | Form über den Hüllpunkten | – |
| `List<Vec3> points()` | Punkte der Wolke. | – | unveränderliche Kopie | – |
| `Vec3 localSupport(Vec3 d)` | – | `d` | – | – |
| `Mat3 localInertia(double mass)` | – | `mass` | – | – |

## `ConvexShape`

```text
interface ConvexShape
```

Konvexe Kollisionsform, definiert über ihre lokale Stützfunktion (`#3624`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 localSupport(Vec3 direction)` | Stützpunkt im lokalen Körperraum. | `direction`: lokale Suchrichtung | lokaler Stützpunkt | – |
| `Mat3 localInertia(double mass)` | Trägheitstensor im Körperraum für die gegebene Masse. | `mass`: Masse in kg (positiv) | lokaler Trägheitstensor | – |
| `SupportFunction transformed(Vec3 position, Quat orientation)` | Welt-Stützfunktion für eine Pose. | `position`: Weltposition des Körperursprungs<br>`orientation`: Weltorientierung | Stützfunktion im Weltraum | – |
| `Aabb worldBounds(Vec3 position, Quat orientation)` | Exakte Welt-AABB über sechs Stützabfragen entlang der Koordinatenachsen. | `position`: Weltposition<br>`orientation`: Weltorientierung | Welt-AABB | – |

## `DistanceJoint`

```text
final class DistanceJoint extends Joint
```

Abstands-, Feder-Dämpfer- und Seil-Gelenk (`#3656`). Modi: • Starrer Stab (`frequencyHz == 0`, `minDistance == maxDistance == length`): hält den Ankerabstand exakt. • Feder-Dämpfer (`frequencyHz > 0`): konfigurierbare Eigenfrequenz `f` (Hz) und Dämpfungsverhältnis `ζ`. Im Standardbereich (`ω·dt < 1.5` und `ζ·ω·dt < 0.8`) arbeitet der Löser mit mittelpunktgedämpftem semi-implizitem Euler (exakte Amplitude bei `ζ = 0`, O((ζ·ω·dt)²) Dämpfungsfehler &lt; 0,01 % bei 1 Hz / 60 Hz); für sehr steife oder stark überdämpfte Federn fällt er stabil auf die implizite Form zurück. • Seil-Modus (`setRopeMode(double)` bzw. `minDistance = 0`): wirkt nur als Zugkraft bei Überschreiten von `maxDistance`; darunter ist das Seil schlaff.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DistanceJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB)` | Erzeugt einen Abstands-Joint mit der aktuellen Welt-Ankerdistanz als Ruhelänge. | `a`: Körper A (statisch erlaubt)<br>`b`: Körper B<br>`localAnchorA`: Anker im Körperraum von A<br>`localAnchorB`: Anker im Körperraum von B | – |
| `DistanceJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB, double length)` | Erzeugt einen Abstands-Joint mit expliziter Ruhelänge. | `a`: Körper A (statisch erlaubt)<br>`b`: Körper B<br>`localAnchorA`: Anker im Körperraum von A<br>`localAnchorB`: Anker im Körperraum von B<br>`length`: Ruhelänge in Metern (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double length()` | Ruhelänge in Metern. | – | Ruhelänge | – |
| `void setLength(double length)` | Setzt die Ruhelänge (und zieht bei gleichem `min == max` beide Grenzen nach). | `length`: Ruhelänge in Metern (`>= 0`) | – | – |
| `double minDistance()` | Untere Abstandsgrenze (`0` im Seil-Modus). | – | Mindestabstand in m | – |
| `double maxDistance()` | Obere Abstandsgrenze. | – | Höchstabstand in m | – |
| `void setLimits(double minDistance, double maxDistance)` | Setzt die Abstandsgrenzen `[minDistance, maxDistance]`. Mit `minDistance = 0` arbeitet das Gelenk als reines Zugseil. | `minDistance`: untere Grenze (`>= 0`)<br>`maxDistance`: obere Grenze (`>= minDistance`) | – | – |
| `void setRopeMode(double maxLength)` | Schaltet in den reinen Seil-Modus (`minDistance = 0`, `maxDistance = maxLength`). | `maxLength`: maximale Seillänge in Metern (`>= 0`) | – | – |
| `double frequencyHz()` | Konfigurierte Eigenfrequenz in Hz (`0` = starrer Stab/Seil). | – | Frequenz in Hz | – |
| `double dampingRatio()` | Konfiguriertes Dämpfungsverhältnis `ζ` (`0` = ungedämpft, `1` = kritisch gedämpft). | – | Dämpfungsverhältnis | – |
| `void setSpring(double frequencyHz, double dampingRatio)` | Konfiguriert den Feder-Dämpfer. | `frequencyHz`: Eigenfrequenz in Hz (`>= 0`; `0` = starr)<br>`dampingRatio`: Dämpfungsverhältnis `ζ >= 0` | – | – |
| `double currentDistance()` | Aktueller Weltabstand der beiden Ankerpunkte. | – | Abstand in Metern | – |

## `DynamicAabbTree`

```text
final class DynamicAabbTree
```

Inkrementeller Dynamic-AABB-Tree (BVH) für die Broadphase (`#3623`). Blätter speichern „fette“ AABBs (enge Box + `margin` + Bewegungsvorhersage), sodass kleine Bewegungen kein Umhängen erfordern. Beim Einfügen wählt eine Surface-Area-Heuristic (SAH) den kostengünstigsten Geschwister- knoten; auf dem Rückweg zur Wurzel halten AVL-artige Baum-Rotationen die Höhe balanciert. Alle Knotendaten liegen in primitiven Arrays (Struct-of-Arrays), Abfragen nutzen einen wiederverwendeten Stack und sind allokationsfrei. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NULL_NODE` | `int` | `-1` | Ungültiger Knoten-/Proxy-Index. |
| `DEFAULT_MARGIN` | `double` | `0.1` | Standard-Rand der fetten AABBs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DynamicAabbTree()` | Erzeugt einen leeren Baum mit `DEFAULT_MARGIN`. | – | – |
| `DynamicAabbTree(double margin)` | Erzeugt einen leeren Baum. | `margin`: Rand der fetten AABBs (nicht negativ) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int createProxy(Aabb aabb, int userData)` | Fügt ein Blatt ein. | `aabb`: enge Box des Objekts<br>`userData`: beliebiger Nutzerwert | Proxy-ID | – |
| `void destroyProxy(int proxyId)` | Entfernt ein Blatt. | `proxyId`: Proxy-ID | – | – |
| `boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement)` | Aktualisiert ein Blatt. Liegt die neue enge Box noch innerhalb der fetten Box, passiert nichts. | `proxyId`: Proxy-ID<br>`aabb`: neue enge Box<br>`displacement`: Verschiebung seit dem letzten Update (zur Vorhersage-Erweiterung) | `true`, wenn das Blatt neu eingefügt wurde | – |
| `Aabb fatAabb(int proxyId)` | Liefert die fette Box eines Blatts. | `proxyId`: Proxy-ID | fette AABB | – |
| `int userData(int proxyId)` | Liefert den Nutzerwert eines Blatts. | `proxyId`: Proxy-ID | Nutzerwert | – |
| `boolean fatOverlaps(int proxyA, int proxyB)` | Prüft, ob sich die fetten Boxen zweier Blätter überlappen. | `proxyA`: erstes Blatt<br>`proxyB`: zweites Blatt | `true` bei Überlappung | – |
| `void query(Aabb aabb, DynamicAabbTree.ProxyCallback callback)` | Meldet alle Blätter, deren fette Box `aabb` überlappt. | `aabb`: Abfragebox<br>`callback`: Empfänger | – | – |
| `void queryFat(int proxyId, DynamicAabbTree.ProxyCallback callback)` | Meldet alle Blätter, deren fette Box die fette Box von `proxyId` überlappt (inklusive des Blatts selbst). | `proxyId`: Abfrage-Blatt<br>`callback`: Empfänger | – | – |
| `void raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxT, double ex, double ey, double ez, DynamicAabbTree.RayCallback callback)` | Strahlabfrage mit Early-Exit (`#3636`, `#3637`): traversiert den Baum entlang des Strahls, besucht nahe Kinder zuerst und beschneidet Teilbäume jenseits der vom Callback gemeldeten Obergrenze. Mit einer Aufweitung `(ex, ey, ez) > 0` werden die Knotenboxen um diese Halbausdehnung vergrößert (Sweep einer Form mit dieser Ausdehnung um den Strahlursprung). Allokationsfrei. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (nicht notwendig normiert; `maxT` gilt in Vielfachen davon)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxT`: maximale Strahlparameter-Obergrenze<br>`ex`: Aufweitung x<br>`ey`: Aufweitung y<br>`ez`: Aufweitung z<br>`callback`: Empfänger, liefert die jeweils neue Obergrenze | – | – |
| `void raycast(DynamicAabbTree.RayCursor c, double ox, double oy, double oz, double dx, double dy, double dz, double maxT, double ex, double ey, double ez, DynamicAabbTree.RayCallback callback)` | Wie `raycast(double, double, double, double, double, double, double, double, double, double, RayCallback)`, aber mit eigenem `RayCursor`: Mehrere Threads dürfen den Baum gleichzeitig abfragen, solange jeder seinen eigenen Cursor nutzt und der Baum währenddessen nicht verändert wird. | `c`: Arbeitsspeicher des aufrufenden Threads<br>`ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxT`: maximale Strahlparameter-Obergrenze<br>`ex`: Aufweitung x<br>`ey`: Aufweitung y<br>`ez`: Aufweitung z<br>`callback`: Empfänger, liefert die jeweils neue Obergrenze | – | – |
| `void rebuild()` | Baut die inneren Knoten neu auf (Top-Down, Median-Teilung entlang der längsten Schwerpunktachse). Die Blätter und damit alle Proxy-IDs bleiben unverändert. Sinnvoll nach dem Massenladen, z. B. nach dem Laden eines Levels: ein ausbalancierter Baum mit wenig Überlappung beschleunigt Strahl- und Überlappungsabfragen deutlich. | – | – | – |
| `int proxyCount()` | Anzahl der Blätter. | – | Proxy-Anzahl | – |
| `int height()` | Höhe des Baums (Blatt = 0, leerer Baum = 0). | – | Baumhöhe | – |
| `void validate()` | Prüft alle Strukturinvarianten (Eltern-Verweise, Höhen, Blattanzahl, umschließende Boxen). | – | – | `IllegalStateException`: bei verletzter Invariante |

## `DynamicAabbTree.ProxyCallback`

```text
static interface DynamicAabbTree.ProxyCallback
```

Callback für Baumabfragen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hit(int proxyId)` | Wird für jedes überlappende Blatt aufgerufen. | `proxyId`: Proxy-ID des Blatts | `false`, um die Abfrage abzubrechen | – |

## `DynamicAabbTree.RayCallback`

```text
static interface DynamicAabbTree.RayCallback
```

Callback für Strahlabfragen (`raycast`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double hit(int proxyId, double maxT)` | Wird für jedes vom Strahl getroffene Blatt aufgerufen, nahe Blätter zuerst (Heuristik). | `proxyId`: Proxy-ID des Blatts<br>`maxT`: aktuelle Obergrenze der Strahldistanz | neue Obergrenze (nicht größer als `maxT`); ein negativer Wert bricht die Abfrage ab | – |

## `DynamicAabbTree.RayCursor`

```text
static final class DynamicAabbTree.RayCursor
```

Veränderlicher Arbeitsspeicher einer Strahlabfrage (Strahlparameter und Traversierungs-Stack).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RayCursor()` | Erzeugt einen Cursor. | – | – |

## `FixedJoint`

```text
final class FixedJoint extends Joint
```

Starres 6-DOF-Weld-Gelenk mit optionaler Compliance sowie `breakForce` und `breakTorque` (`#3655`). Sperrt alle drei translatorischen und drei rotatorischen Freiheitsgrade zwischen zwei Körpern. Optionale Nachgiebigkeiten (`setLinearCompliance(double)`, `setAngularCompliance(double)`) machen die Verbindung federnd weich (skaliert über `α / dt²`, wie bei XPBD). Überschreitet die gemessene Reaktionskraft `|λ_lin| / dt` oder das Reaktionsmoment `|λ_ang| / dt` die konfigurierte Schwelle, wird das Gelenk deterministisch am Ende der Geschwindigkeitsphase entfernt und löst `JointBreakListener#onJointBreak` aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FixedJoint(RigidBody a, RigidBody b, Vec3 worldAnchor)` | Erzeugt ein starres Gelenk an einem gemeinsamen Weltanker. | `a`: Körper A (statisch erlaubt)<br>`b`: Körper B<br>`worldAnchor`: Verbindungspunkt im Weltraum | – |
| `FixedJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB)` | Erzeugt ein starres Gelenk mit lokalen Ankerpunkten. | `a`: Körper A (statisch erlaubt)<br>`b`: Körper B<br>`localAnchorA`: Anker im Körperraum von A<br>`localAnchorB`: Anker im Körperraum von B | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double linearCompliance()` | Lineare Nachgiebigkeit `α` (m/N); `0` = starr. | – | Compliance in m/N | – |
| `void setLinearCompliance(double compliance)` | Setzt die lineare Nachgiebigkeit (`0` = starr). | `compliance`: nicht negativer, endlicher Wert in m/N | – | – |
| `double angularCompliance()` | Rotatorische Nachgiebigkeit `α` (rad/(N·m)); `0` = starr. | – | Compliance in rad/(N·m) | – |
| `void setAngularCompliance(double compliance)` | Setzt die rotatorische Nachgiebigkeit (`0` = starr). | `compliance`: nicht negativer, endlicher Wert in rad/(N·m) | – | – |
| `double breakForce()` | Konfigurierte Bruchkraft in Newton (`Double#POSITIVE_INFINITY` = unzerbrechlich). | – | Bruchkraft in N | – |
| `void setBreakForce(double breakForce)` | Setzt die Bruchkraft in Newton (`Double#POSITIVE_INFINITY` zum Deaktivieren). | `breakForce`: Schwelle `>= 0` | – | – |
| `double breakTorque()` | Konfiguriertes Bruchmoment in N·m (`Double#POSITIVE_INFINITY` = unzerbrechlich). | – | Bruchmoment in N·m | – |
| `void setBreakTorque(double breakTorque)` | Setzt das Bruchmoment in N·m (`Double#POSITIVE_INFINITY` zum Deaktivieren). | `breakTorque`: Schwelle `>= 0` | – | – |
| `boolean isBroken()` | Gibt an, ob das Gelenk gebrochen ist. | – | `true` nach Bruch | – |
| `double lastForce()` | Reaktionskraft des letzten gelösten Schritts in Newton. | – | Betrag der Kraft in N | – |
| `double lastTorque()` | Reaktionsmoment des letzten gelösten Schritts in N·m. | – | Betrag des Moments in N·m | – |
| `double linearError()` | Aktueller Ankerabstand in Metern (Soll: 0). | – | Positionsfehler in m | – |
| `double angularError()` | Aktueller Winkelfehler gegenüber der Anfangsorientierung in rad (Soll: 0). | – | Rotationsfehler in rad | – |

## `FixedStepLoop`

```text
final class FixedStepLoop
```

Deterministischer Fixed-Timestep-Accumulator-Loop (`#3622`). Variable Frame-Deltas werden in einem ganzzahligen Nanosekunden-Akkumulator gesammelt (keine Gleitkomma-Rundungsdrift) und in feste Schritte `fixedDelta` zerlegt. Der Simulation wird stets derselbe `double`-Schritt übergeben, sodass der Zustand nach `n` Ticks nur von `n` abhängt – nicht von der Frame-Zerlegung. Ein Max-Substep-Cap verhindert die „Spiral of Death“: überschüssige Zeit wird verworfen und in `droppedNanos()` protokolliert. `alpha()` liefert den Restanteil für die lineare Render-Interpolation zwischen vorherigem und aktuellem Tick.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FIXED_DELTA` | `double` | `0.016666666666666666` | Standard-Schritt 1/60 s. |
| `DEFAULT_MAX_SUBSTEPS` | `int` | `8` | Standard-Obergrenze an Substeps pro Frame. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FixedStepLoop(FixedStepSimulation simulation)` | Erzeugt einen Loop mit `DEFAULT_FIXED_DELTA` und `DEFAULT_MAX_SUBSTEPS`. | `simulation`: fortzuschreibende Simulation | – |
| `FixedStepLoop(FixedStepSimulation simulation, double fixedDelta, int maxSubSteps)` | Erzeugt einen Loop. | `simulation`: fortzuschreibende Simulation<br>`fixedDelta`: fester Schritt in Sekunden (positiv)<br>`maxSubSteps`: maximale Ticks pro `advance(double)`-Aufruf (≥ 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int advance(double frameDeltaSeconds)` | Schreibt die Simulation um ein Frame-Delta fort. | `frameDeltaSeconds`: verstrichene Echtzeit in Sekunden (negative Werte zählen als 0) | Anzahl ausgeführter Ticks | – |
| `int advanceNanos(long frameDeltaNanos)` | Schreibt die Simulation um ein Frame-Delta in Nanosekunden fort. | `frameDeltaNanos`: verstrichene Echtzeit in Nanosekunden (negative Werte zählen als 0) | Anzahl ausgeführter Ticks | – |
| `double alpha()` | Render-Alpha: Anteil des Akkumulators an einem festen Schritt. | – | Wert in `[0, 1)` | – |
| `double fixedDelta()` | Fester Schritt in Sekunden. | – | `fixedDelta` | – |
| `int maxSubSteps()` | Maximale Ticks pro Frame. | – | Substep-Cap | – |
| `long tickCount()` | Anzahl bisher ausgeführter Ticks. | – | Tick-Zähler | – |
| `long droppedNanos()` | Wegen des Substep-Caps verworfene Zeit. | – | verworfene Nanosekunden | – |
| `long accumulatorNanos()` | Aktueller Akkumulatorstand. | – | Rest-Nanosekunden (`< fixedDeltaNanos`) | – |

## `FixedStepSimulation`

```text
interface FixedStepSimulation
```

Simulation, die ausschließlich in festen Zeitschritten fortgeschrieben wird (`#3622`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double fixedDelta)` | Führt genau einen festen Simulationsschritt aus. | `fixedDelta`: fester Zeitschritt in Sekunden (bei jedem Aufruf identisch) | – | – |

## `GjkEpa`

```text
final class GjkEpa
```

GJK- und EPA-Narrowphase für beliebige konvexe Stützfunktionen (`#3624`). Ablauf: Der Gilbert-Johnson-Keerthi-Algorithmus nähert den zum Ursprung nächstgelegenen Punkt der Minkowski-Differenz `A − B` über einen Simplex (Punkt, Kante, Dreieck, Tetraeder) mit Voronoi-Regionen und baryzentrischen Koordinaten an. Enthält die Differenz den Ursprung, wird der Simplex bei Bedarf zu einem Tetraeder aufgeblasen (degenerierte Berührungen) und der Expanding-Polytope-Algorithmus erweitert das Polytop bis zur exakten nächstgelegenen Randfläche. Deren Normale, Abstand und die baryzentrisch rekonstruierten Stützpunkte liefern Kontaktnormale, Eindringtiefe und Welt-Kontaktpunkte. Rechnet vollständig in `double`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContactInfo collide(SupportFunction a, SupportFunction b)` | Berechnet Abstand bzw. Durchdringung zweier konvexer Formen. | `a`: Stützfunktion der Form A (Weltraum)<br>`b`: Stützfunktion der Form B (Weltraum) | Kontaktergebnis | – |

## `HeightfieldShape`

```text
final class HeightfieldShape extends TerrainShape
```

Speichereffizienter Höhenfeld-Kollider über einem regulären 2D-Raster (`#3645`). Gespeichert wird je Rasterpunkt nur ein `float` (4 Byte); X/Z ergeben sich aus dem Index und `cellSize()`. Jede Zelle wird in zwei Dreiecke geteilt (Diagonale `(x, z) → (x+1, z+1)`): Dreieck `2·Zelle` = `(v00, v01, v11)`, Dreieck `2·Zelle+1` = `(v00, v11, v10)`. Nachbarn entstehen rein arithmetisch, die AABB-Abfrage berechnet den Zellbereich direkt und verwirft Zellen anhand ihrer Höhenspanne. Der lokale Ursprung liegt an der Minimalecke des Rasters; die Höhe steht in der Y-Achse. Optional werden Kontaktnormalen geglättet: Die Normalen der Rasterpunkte (zentrale Differenzen, ohne Speicherbedarf) werden baryzentrisch über das Dreieck interpoliert; dadurch ändert sich die Normale beim Überrollen von Kanten stetig.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeightfieldShape(int columns, int rows, double cellSize, float[] heights, boolean smoothNormals)` | Erzeugt ein Höhenfeld. | `columns`: Rasterpunkte in X (mindestens 2)<br>`rows`: Rasterpunkte in Z (mindestens 2)<br>`cellSize`: Kantenlänge einer Zelle in Metern<br>`heights`: Höhen zeilenweise (`z * columns + x`), wird kopiert<br>`smoothNormals`: `true` = geglättete Kontaktnormalen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setHoleCells(HeightfieldShape.HoleCells holes)` | Setzt die Lochmaske: Dreiecke in Loch-Zellen werden von `query`, `heightAt` und der Kantennachbarschaft (`neighbor`) ausgelassen, sodass Strahlen, Kamera, Licht-Sichtlinien und Charakter-Collider ungehindert hindurchgehen, die Nachbarzellen aber unverändert tragen. | `holes`: Maske oder `null` für ein geschlossenes Gelände | – | – |
| `int columns()` | Rasterpunkte in X. | – | Spaltenzahl | – |
| `int rows()` | Rasterpunkte in Z. | – | Zeilenzahl | – |
| `double cellSize()` | Zellgröße. | – | Kantenlänge in Metern | – |
| `double bytesPerVertex()` | Speicher der Höhendaten je Rasterpunkt. | – | Bytes pro Vertex (4) | – |
| `Aabb localBounds()` | – | – | – | – |
| `int triangleCount()` | – | – | – | – |
| `Vec3 vertex(int triangle, int corner)` | – | `triangle`<br>`corner` | – | – |
| `int neighbor(int triangle, int edge)` | – | `triangle`<br>`edge` | – | – |
| `void query(Aabb box, TerrainShape.TriangleVisitor visitor)` | – | `box`<br>`visitor` | – | – |
| `double heightAt(double x, double z)` | Höhe an einer Stelle, baryzentrisch über das Dreieck interpoliert. | `x`: lokale X-Koordinate<br>`z`: lokale Z-Koordinate | Höhe oder `NaN` außerhalb des Rasters bzw. in einer Loch-Zelle | – |
| `Vec3 normalAt(double x, double z)` | Geglättete Oberflächennormale an einer Stelle. | `x`: lokale X-Koordinate<br>`z`: lokale Z-Koordinate | Einheitsnormale (nach oben) oder `null` außerhalb des Rasters | – |

## `HeightfieldShape.HoleCells`

```text
static interface HeightfieldShape.HoleCells
```

Zellmaske für Löcher (`#3839`): Zellen, in denen das Gelände nicht existiert (Höhleneingänge, Tunnel).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isHole(int cellX, int cellZ)` | Ob eine Zelle ein Loch ist. | `cellX`: Zellspalte (`0 .. columns - 2`)<br>`cellZ`: Zellzeile (`0 .. rows - 2`) | `true`, wenn die Zelle kollisionsfrei ist | – |

## `HingeJoint`

```text
final class HingeJoint extends Joint
```

Scharniergelenk (Revolute) mit Winkel-Limits, Restitution und Motor (`#3639`). Pivot und Achse sind im lokalen Raum beider Körper angegeben. Das Gelenk sperrt drei translatorische und zwei rotatorische Freiheitsgrade; frei bleibt die Drehung um die gemeinsame Achse. Der Winkel ist die relative Drehung von B gegenüber A um die Achse von A (rechte-Hand-Regel), gemessen ab der Anfangspose (`angle() == 0` bei Erzeugung) und über `±π` hinweg fortlaufend. Limit: `[minAngle, maxAngle]` wird spekulativ auf Geschwindigkeitsebene durchgesetzt (der Löser lässt höchstens den Rest bis zur Grenze pro Schritt zu) und anschließend auf Positionsebene nachgeführt; dadurch gibt es auch bei hoher Winkelgeschwindigkeit praktisch kein Überschwingen. Eine Restitution `e > 0` reflektiert die Aufprall-Winkelgeschwindigkeit (ab 1 rad/s) mit dem Faktor `e`. Motor: treibt die relative Winkelgeschwindigkeit auf `targetVelocity` mit höchstens `maxMotorTorque`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HingeJoint(RigidBody a, RigidBody b, Vec3 pivotA, Vec3 pivotB, Vec3 axisA, Vec3 axisB)` | Erzeugt ein Scharnier. | `a`: Körper A (z. B. Rahmen; statisch erlaubt)<br>`b`: Körper B (z. B. Tür/Pendel)<br>`pivotA`: Pivot im Körperraum von A<br>`pivotB`: Pivot im Körperraum von B<br>`axisA`: Drehachse im Körperraum von A (wird normiert)<br>`axisB`: Drehachse im Körperraum von B (wird normiert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLimits(double minAngle, double maxAngle)` | Aktiviert das Winkel-Limit. | `minAngle`: untere Grenze in rad (relativ zur Anfangspose)<br>`maxAngle`: obere Grenze in rad (`>= minAngle`) | – | – |
| `void disableLimit()` | Deaktiviert das Winkel-Limit. | – | – | – |
| `void setLimitRestitution(double restitution)` | Setzt die Restitution an den Limits (Standard 0). | `restitution`: Faktor `0..1` | – | – |
| `void setMotor(double targetVelocity, double maxMotorTorque)` | Aktiviert den Motor. | `targetVelocity`: Ziel-Winkelgeschwindigkeit in rad/s (Vorzeichen = Drehsinn um die Achse von A)<br>`maxMotorTorque`: maximales Drehmoment in N·m (nicht negativ) | – | – |
| `void disableMotor()` | Deaktiviert den Motor. | – | – | – |
| `double angle()` | Aktueller Gelenkwinkel. | – | Winkel in rad relativ zur Anfangspose | – |
| `double angularSpeed()` | Relative Winkelgeschwindigkeit um die Gelenkachse. | – | `(ωB − ωA)·achse` in rad/s | – |
| `boolean isLimitEnabled()` | Gibt an, ob ein Limit aktiv ist. | – | `true` bei aktivem Limit | – |

## `HullMesh`

```text
final class HullMesh
```

Geschlossene konvexe Hüllfläche in Half-Edge-Darstellung (`#3647`). Jede Fläche ist ein (ggf. durch Epsilon-Coplanar-Merging vergrößertes) konvexes Polygon mit gegen den Uhrzeigersinn (von außen gesehen) geordneten Ecken. Jede Kante besteht aus zwei gerichteten Half-Edges (`twin`); `next` verkettet die Half-Edges einer Fläche zyklisch.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Anzahl der Ecken. | – | Eckenzahl `V` | – |
| `int edgeCount()` | Anzahl der (ungerichteten) Kanten. | – | Kantenzahl `E` | – |
| `int faceCount()` | Anzahl der Flächen. | – | Flächenzahl `F` | – |
| `int halfEdgeCount()` | Anzahl der gerichteten Half-Edges (`2·E`, wenn die Hülle geschlossen ist). | – | Half-Edge-Zahl | – |
| `Vec3 vertex(int index)` | Eckpunkt. | `index`: Eckenindex | Position | – |
| `List<Vec3> vertices()` | Alle Eckpunkte. | – | unveränderliche Liste | – |
| `int origin(int halfEdge)` | Startecke einer Half-Edge. | `halfEdge`: Half-Edge-Index | Eckenindex | – |
| `int next(int halfEdge)` | Nächste Half-Edge derselben Fläche. | `halfEdge`: Half-Edge-Index | Index der Nachfolger-Half-Edge | – |
| `int twin(int halfEdge)` | Gegenläufige Half-Edge der Nachbarfläche. | `halfEdge`: Half-Edge-Index | Index oder `-1`, wenn die Kante offen ist | – |
| `int face(int halfEdge)` | Fläche einer Half-Edge. | `halfEdge`: Half-Edge-Index | Flächenindex | – |
| `int faceEdge(int face)` | Eine Half-Edge der Fläche. | `face`: Flächenindex | Half-Edge-Index | – |
| `Vec3 faceNormal(int face)` | Nach außen zeigende Flächennormale. | `face`: Flächenindex | Einheitsnormale | – |
| `double faceOffset(int face)` | Ebenenabstand `n·p` der Fläche. | `face`: Flächenindex | Abstand vom Ursprung | – |
| `int[] faceVertices(int face)` | Eckenindizes einer Fläche in Umlaufreihenfolge. | `face`: Flächenindex | Eckenindizes | – |
| `int eulerCharacteristic()` | Euler-Charakteristik `V - E + F` (2 für eine geschlossene Kugel-Topologie). | – | `V - E + F` | – |
| `boolean isClosed()` | Prüft die Half-Edge-Topologie: jede Half-Edge hat eine Zwillingskante, deren Zwilling sie selbst ist und die in entgegengesetzter Richtung dieselben Ecken verbindet. | – | `true`, wenn die Hülle geschlossen und konsistent ist | – |
| `boolean isConvex(double tolerance)` | Prüft die Konvexität: Alle Ecken liegen hinter oder auf jeder Flächenebene. | `tolerance`: erlaubte Überschreitung in Metern | `true`, wenn die Hülle konvex ist | – |

## `IslandBuilder`

```text
final class IslandBuilder
```

Gruppiert dynamische Körper über ihre Kontakt-Constraints per Union-Find in unabhängige Islands (`#3630`). Zwei Körper gehören zum selben Island, wenn ein `ContactManifold` mit mindestens einem Punkt sie verbindet. Statische Körper verbinden nie (sie haben keine Dynamik, die sich überträgt), Manifolds zu statischen Körpern hängen aber am Island des dynamischen Partners. Union-Find mit Pfadkompression und Union-by-Size; die Island-Reihenfolge ist deterministisch (nach kleinster Position in der Eingabeliste). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IslandBuilder()` | Erzeugt einen Builder (die internen Arrays wachsen bei Bedarf und werden wiederverwendet). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<IslandBuilder.Island> build(List<RigidBody> bodies, List<ContactManifold> manifolds)` | Baut die Islands. | `bodies`: Körper, die gruppiert werden sollen (statische werden ignoriert)<br>`manifolds`: Kontakt-Constraints | Islands in deterministischer Reihenfolge | – |

## `IslandBuilder.Island`

```text
static final record IslandBuilder.Island
```

Ein unabhängiger Island.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bodies` | `List<RigidBody>` | Körper in Eingabereihenfolge |
| `manifolds` | `List<ContactManifold>` | Manifolds, an denen mindestens ein Körper des Islands beteiligt ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Island(List<RigidBody> bodies, List<ContactManifold> manifolds)` | – | `bodies`<br>`manifolds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<RigidBody> bodies()` | – | – | – | – |
| `List<ContactManifold> manifolds()` | – | – | – | – |

## `Joint`

```text
abstract sealed class Joint
```

Basis aller Gelenke (`#3639`–`#3641`): Sequential-Impulse-Gelenke zwischen zwei Körpern. Der `PhysicsWorld`-Schritt bereitet jedes aktive Gelenk vor (`prepare`: Jacobi-Daten, Warm-Start mit den akkumulierten Impulsen), löst die Geschwindigkeitsbedingungen mit wechselnder Iterationsrichtung (symmetrisches Gauss-Seidel, schnelle Ausbreitung entlang von Ketten) nach den Kontakten und korrigiert nach der Positionsintegration verbliebene Positions-/Winkelfehler per nichtlinearem Gauss-Seidel (`solvePosition()`) direkt an der Pose, ohne Energie einzubringen. Gelenke zwischen zwei dynamischen Körpern halten diese wach; verbundene Körper kollidieren standardmäßig nicht miteinander.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final RigidBody bodyA()` | Erster Körper. | – | Körper A | – |
| `final RigidBody bodyB()` | Zweiter Körper. | – | Körper B | – |
| `final boolean isCollideConnected()` | Gibt an, ob die verbundenen Körper miteinander kollidieren (Standard `false`). | – | `true`, wenn Kontakte zwischen A und B erzeugt werden | – |
| `final void setCollideConnected(boolean collideConnected)` | Legt fest, ob die verbundenen Körper kollidieren. Muss vor `PhysicsWorld#addJoint(Joint)` gesetzt werden. | `collideConnected`: `true` = Kontakte zwischen A und B zulassen | – | – |

## `JointBreakListener`

```text
interface JointBreakListener
```

Callback für gebrochene Gelenke (`#3655`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onJointBreak(Joint joint, double force, double torque)` | Wird deterministisch nach dem Lösen der Geschwindigkeiten aufgerufen, sobald ein Gelenk seine konfigurierte Bruchschwelle (`breakForce` oder `breakTorque`) überschritten hat. | `joint`: das gebrochene Gelenk (bereits aus der Welt entfernt)<br>`force`: gemessene Reaktionskraft in Newton<br>`torque`: gemessenes Reaktionsmoment in N·m | – | – |

## `LayerMatrix`

```text
final class LayerMatrix
```

Symmetrische 32×32-Kollisionsmatrix über Ebenen-Indizes `0..31` (`#3633`). Ein Körper gehört über seine Kategorie-Bits zu einer oder mehreren Ebenen (Bit `i` = Ebene `i`). Zwei Körper dürfen kollidieren, wenn mindestens ein Ebenenpaar `(i, j)` mit `i` aus Kategorie A und `j` aus Kategorie B in der Matrix freigegeben ist. Die Matrix ist standardmäßig vollständig freigegeben und stets symmetrisch (`setCollides(int, int, boolean)` schreibt beide Einträge).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LAYERS` | `int` | `32` | Anzahl der Ebenen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LayerMatrix()` | Erzeugt eine Matrix, in der alle Ebenen miteinander kollidieren. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCollides(int layerA, int layerB, boolean collides)` | Gibt ein Ebenenpaar frei oder sperrt es (symmetrisch). | `layerA`: erste Ebene `0..31`<br>`layerB`: zweite Ebene `0..31`<br>`collides`: `true` = Kollision erlaubt | – | – |
| `boolean collides(int layerA, int layerB)` | Prüft ein Ebenenpaar. | `layerA`: erste Ebene `0..31`<br>`layerB`: zweite Ebene `0..31` | `true`, wenn die Kollision erlaubt ist | – |
| `boolean collidesMasks(int categoryA, int categoryB)` | Prüft zwei Kategorie-Bitmasken: erlaubt, wenn mindestens ein Ebenenpaar freigegeben ist. | `categoryA`: Kategorie-Bits von A<br>`categoryB`: Kategorie-Bits von B | `true`, wenn die Kollision erlaubt ist | – |

## `ObbSat`

```text
final class ObbSat
```

Separating-Axis-Test für zwei orientierte Quader (OBB) mit 15 Achsen und Sutherland-Hodgman-Face-Clipping (`#3631`). Getestet werden 3 Flächennormalen von A (Achsen `0..2`), 3 von B (`3..5`) und die 9 Kreuzprodukte der Kantenrichtungen (`6 + 3·i + j` für Kante `i` von A und Kante `j` von B). Die Achse mit der kleinsten Durchdringung liefert die Kontaktnormale (von A nach B). Bei einer Flächenachse wird die Inzidenzfläche des anderen Quaders gegen die vier Seitenebenen der Referenzfläche geclippt und auf bis zu vier Kontaktpunkte reduziert; bei einer Kantenachse entsteht ein Punkt aus den nächsten Punkten der beiden Kanten. Flächenachsen werden bei annähernd gleicher Tiefe bevorzugt (stabilere Manifolds). Reines `double`-Rechnen ohne GJK-Iteration; eigenständig nutzbar (die `ContactGenerator`-Pipeline der `PhysicsWorld` verwendet weiter GJK/EPA).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `AXIS_COUNT` | `int` | `15` | Anzahl der getesteten Trennachsen (6 Flächen + 9 Kanten-Kanten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ObbSat.Result collide(Vec3 posA, Quat oriA, Vec3 halfA, Vec3 posB, Quat oriB, Vec3 halfB)` | Prüft zwei OBBs und erzeugt Kontakte. | `posA`: Mittelpunkt von A<br>`oriA`: Orientierung von A (normiert)<br>`halfA`: halbe Kantenlängen von A<br>`posB`: Mittelpunkt von B<br>`oriB`: Orientierung von B (normiert)<br>`halfB`: halbe Kantenlängen von B | Ergebnis oder `null`, wenn eine Trennachse existiert | – |

## `ObbSat.Contact`

```text
static final record ObbSat.Contact
```

Kontaktpunkt des SAT.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `point` | `Vec3` | Weltpunkt (Mitte zwischen den beiden Oberflächen) |
| `depth` | `double` | Durchdringungstiefe entlang der Normale (≥ 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contact(Vec3 point, double depth)` | – | `point`<br>`depth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 point()` | – | – | – | – |
| `double depth()` | – | – | – | – |

## `ObbSat.Result`

```text
static final record ObbSat.Result
```

SAT-Ergebnis für ein überlappendes Paar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `axis` | `int` | Index der Achse mit der geringsten Durchdringung (`0..14`) |
| `depth` | `double` | Durchdringungstiefe entlang dieser Achse |
| `normal` | `Vec3` | Einheitsnormale von A nach B |
| `contacts` | `List<ObbSat.Contact>` | 1 bis 4 Kontaktpunkte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int axis, double depth, Vec3 normal, List<ObbSat.Contact> contacts)` | – | `axis`<br>`depth`<br>`normal`<br>`contacts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isFaceAxis()` | Gibt an, ob die Kontaktnormale eine Flächennormale ist. | – | `true` für Achsen `0..5` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int axis()` | – | – | – | – |
| `double depth()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |
| `List<ObbSat.Contact> contacts()` | – | – | – | – |

## `PhysicsBodyBuilder`

```text
final class PhysicsBodyBuilder
```

Fluenter Builder für Starrkörper (`#3644`). Zielobjekt des `.vjava`-Compiler-Lowerings (`PhysicsBodyCompiler`); kann auch direkt im Code benutzt werden und erzeugt über `spawn(PhysicsWorld, Vec3, Quat)` beliebig viele Körper.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsBodyBuilder()` | Erzeugt einen Builder ohne Form (statisch, Reibung/Restitution aus den Standardwerten des Körpers). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PhysicsBodyBuilder shape(ConvexShape shape)` | Setzt eine beliebige konvexe Form. | `shape`: Form | `this` | – |
| `PhysicsBodyBuilder box(Vec3 size)` | Quader über seine vollen Kantenlängen. | `size`: Kantenlängen in x, y, z | `this` | – |
| `PhysicsBodyBuilder sphere(double radius)` | Kugel. | `radius`: Radius | `this` | – |
| `PhysicsBodyBuilder capsule(double radius, double height)` | Kapsel entlang Y über Gesamthöhe und Radius. | `radius`: Radius<br>`height`: Gesamthöhe inklusive Halbkugeln (mindestens `2 * radius`) | `this` | – |
| `PhysicsBodyBuilder mass(double mass)` | Masse; `0` (Standard) = statischer Körper. | `mass`: Masse in kg | `this` | – |
| `PhysicsBodyBuilder friction(double friction)` | Reibungskoeffizient. | `friction`: Reibung (nicht negativ) | `this` | – |
| `PhysicsBodyBuilder restitution(double restitution)` | Restitution. | `restitution`: Restitution (nicht negativ) | `this` | – |
| `PhysicsBodyBuilder linearDamping(double damping)` | Lineare Dämpfung. | `damping`: Dämpfung (nicht negativ) | `this` | – |
| `PhysicsBodyBuilder angularDamping(double damping)` | Winkeldämpfung. | `damping`: Dämpfung (nicht negativ) | `this` | – |
| `PhysicsBodyBuilder gravityScale(double scale)` | Schwerkraft-Skalierung. | `scale`: Faktor | `this` | – |
| `PhysicsBodyBuilder ccd(boolean enabled)` | Kontinuierliche Kollisionserkennung (`CcdMode#SWEPT`). | `enabled`: `true` = Swept-CCD | `this` | – |
| `PhysicsBodyBuilder trigger(boolean trigger)` | Trigger-Volume (keine Kontaktauflösung, nur Überlappungsereignisse). | `trigger`: `true` = Trigger | `this` | – |
| `ConvexShape shape()` | Form. | – | Form oder `null`, wenn noch keine gesetzt ist | – |
| `double mass()` | Masse. | – | Masse in kg (`0` = statisch) | – |
| `boolean isTrigger()` | Ob ein Trigger erzeugt wird. | – | `true` bei Trigger | – |
| `RigidBody spawn(PhysicsWorld world, Vec3 position, Quat orientation)` | Erzeugt einen Körper in der Welt. | `world`: Zielwelt<br>`position`: Startposition<br>`orientation`: Startorientierung | neuer Körper | `IllegalStateException`: wenn keine Form gesetzt wurde |

## `PhysicsBodyCompiler`

```text
final class PhysicsBodyCompiler
```

Compiler-Lowering der `.vjava`-Physik-Annotationen auf den `PhysicsBodyBuilder` (`#3644`). Abbildung: `@Rigidbody(mass=m, ...)` → `mass(m)` (ohne die Annotation ist der Körper statisch), `@BoxCollider(size=[x,y,z])` → `box(size)` (volle Kantenlängen), `@SphereCollider(radius=r)` → `sphere(r)`, `@CapsuleCollider(radius=r, height=h)` → `capsule(r, h)`, `@Trigger` → `trigger(true)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PhysicsBodyBuilder lower(VJavaPhysicsAst.BodyDecl decl)` | Lowering einer geparsten Deklaration. | `decl`: Deklaration (bereits semantisch geprüft) | konfigurierter Builder | – |
| `static Map<String, PhysicsBodyBuilder> compileSource(String sourceFile, String source)` | Parst und kompiliert alle Physik-Deklarationen eines Quelltexts. | `sourceFile`: logische Quelldatei<br>`source`: `.vjava`-Quelltext | Builder je Körpername in Dateireihenfolge | – |
| `static Map<String, PhysicsBodyBuilder> compile(VJavaAst.ScriptFileAst file)` | Kompiliert die Physik-Deklarationen einer vom `VJavaParser` geparsten Skriptdatei. | `file`: geparste Skriptdatei | Builder je Körpername in Dateireihenfolge | – |

## `PhysicsMaterial`

```text
final record PhysicsMaterial
```

Coulomb-Reibungskegel- und Restitutions-Materialmodell (`#3651`). Die Haftreibung `staticFriction` gilt, solange der Kontakt haftet: Die tangentiale Kontaktkraft darf den Kegel `|Ft| ≤ μs · Fn` nicht verlassen. Wird er überschritten, gleitet der Kontakt, und die Gleitreibung `dynamicFriction` begrenzt die Tangentialkraft (`|Ft| = μd · Fn`). Eine Fläche beginnt daher auf einer schiefen Ebene exakt bei `atan(μs)` zu rutschen. Die Restitution wirkt nur, wenn die Annäherungs- geschwindigkeit größer als `restitutionThreshold` ist (kein Jitter im Ruhekontakt). Zwei Materialien werden über `combine(PhysicsMaterial, PhysicsMaterial)` zu den Kontaktwerten verschmolzen; Reibung und Restitution haben je einen eigenen `CombineMode`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `staticFriction` | `double` | Haftreibungskoeffizient μs (nicht negativ) |
| `dynamicFriction` | `double` | Gleitreibungskoeffizient μd (nicht negativ, üblicherweise ≤ μs) |
| `restitution` | `double` | Rückprallzahl `0..1` |
| `restitutionThreshold` | `double` | Mindest-Annäherungsgeschwindigkeit in m/s, ab der Restitution wirkt (nicht negativ) |
| `frictionCombine` | `CombineMode` | Combine-Modus für Haft- und Gleitreibung |
| `restitutionCombine` | `CombineMode` | Combine-Modus für Restitution und Schwelle |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_RESTITUTION_THRESHOLD` | `double` | `1.0` | Standard-Restitutionsschwelle in m/s. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsMaterial(double staticFriction, double dynamicFriction, double restitution, double restitutionThreshold, CombineMode frictionCombine, CombineMode restitutionCombine)` | Prüft die Wertebereiche. | `staticFriction`<br>`dynamicFriction`<br>`restitution`<br>`restitutionThreshold`<br>`frictionCombine`<br>`restitutionCombine` | – |
| `PhysicsMaterial(double staticFriction, double dynamicFriction, double restitution)` | Material mit Standard-Schwelle und `CombineMode#AVERAGE` für Reibung und Restitution. | `staticFriction`: Haftreibung μs<br>`dynamicFriction`: Gleitreibung μd<br>`restitution`: Rückprallzahl `0..1` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PhysicsMaterial withCombine(CombineMode friction, CombineMode restitution)` | Neues Material mit anderen Combine-Modi. | `friction`: Modus für Reibung<br>`restitution`: Modus für Restitution | Kopie mit geänderten Modi | – |
| `static double criticalSlideAngle(double staticFriction)` | Neigungswinkel der schiefen Ebene, ab dem ein ruhender Körper zu rutschen beginnt: `atan(μs)` gegen die Horizontale. | `staticFriction`: Haftreibung μs des Kontakts | kritischer Winkel in Radiant | – |
| `static PhysicsMaterial.Combined combine(PhysicsMaterial a, PhysicsMaterial b)` | Verschmilzt zwei Materialien zu den Kontaktwerten; je Größe gilt der Modus mit der höheren Priorität. | `a`: erstes Material<br>`b`: zweites Material | Kontaktwerte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double staticFriction()` | – | – | – | – |
| `double dynamicFriction()` | – | – | – | – |
| `double restitution()` | – | – | – | – |
| `double restitutionThreshold()` | – | – | – | – |
| `CombineMode frictionCombine()` | – | – | – | – |
| `CombineMode restitutionCombine()` | – | – | – | – |

## `PhysicsMaterial.Combined`

```text
static final record PhysicsMaterial.Combined
```

Kontaktwerte zweier verschmolzener Materialien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `staticFriction` | `double` | μs des Kontakts |
| `dynamicFriction` | `double` | μd des Kontakts |
| `restitution` | `double` | Rückprallzahl des Kontakts |
| `restitutionThreshold` | `double` | Schwelle des Kontakts in m/s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Combined(double staticFriction, double dynamicFriction, double restitution, double restitutionThreshold)` | – | `staticFriction`<br>`dynamicFriction`<br>`restitution`<br>`restitutionThreshold` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double staticFriction()` | – | – | – | – |
| `double dynamicFriction()` | – | – | – | – |
| `double restitution()` | – | – | – | – |
| `double restitutionThreshold()` | – | – | – | – |

## `PhysicsWorld`

```text
final class PhysicsWorld implements FixedStepSimulation
```

Deterministische 3D-Starrkörperwelt (`#3622`–`#3626`). Ein `step(double)` führt aus: Pose-Historie sichern → Broadphase (`BroadphasePairCache`) → Narrowphase (`ContactGenerator`, GJK/EPA + Box-Clipping) mit persistenten `ContactManifold`s → Schwerkraft → `ContactSolver` (PGS mit Warm-Starting) → semi-implizite Positionsintegration. Körper werden in aufsteigender ID-Reihenfolge, Paare und Manifolds nach `(idA, idB)` sortiert verarbeitet; identische Eingaben liefern daher bitidentische Posen. Nicht thread-sicher. Kontakt-Warmstart beim Spawn (P0-Welle 9b): Neu entstandene Manifolds haben keinen Vorframe-Impuls. Damit ein frisch gespawnter Stapel nicht erst über viele Frames „einsackt“, bis sich die Warm-Start-Impulse durch die Kette aufgebaut haben, werden ihre Normalimpulse aus dem getragenen Gewicht geschätzt: Körper werden entlang der Schwerkraft von oben nach unten durchlaufen, jeder Körper verteilt seine Masse plus die auf ihm lastende Masse gleichmäßig auf seine Auflage-Manifolds (Normale steiler als 45° gegen die Schwerkraft), und ein neues Manifold erhält `Last · |g| · dt` (auf die Normale projiziert, gleichmäßig auf die Punkte verteilt). Der PGS-Löser korrigiert die Schätzung anschließend wie jeden Warm-Start (akkumuliertes Clamping `λ ≥ 0`). Sleeping (`#3630`): Nach jedem Schritt gruppiert der `IslandBuilder` die aktiven Körper über ihre Kontakte; ein Island, dessen Körper alle Zeit lang unter den Geschwindigkeitsschwellen blieben, schläft ein. Schlafende Körper werden weder integriert noch gelöst noch in der Narrowphase gegeneinander/gegen Statik geprüft; ein bewegter Körper, der sie berührt, weckt den ganzen Island. Sind alle Körper statisch oder schlafend, kostet `step(double)` nur eine Schleife über die Körper.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_GRAVITY` | `Vec3` | – | Standard-Schwerkraft. |
| `SPECULATIVE_MARGIN` | `double` | `0.02` | Abstand, bis zu dem spekulative Kontakte erzeugt werden (m). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsWorld()` | Erzeugt eine Welt mit 8 Velocity-Iterationen, Split-Impulse-Baumgarte 0,5 und 0,2 mm Slop. | – | – |
| `PhysicsWorld(ContactSolver solver)` | Erzeugt eine Welt mit eigenem Löser. | `solver`: Kontaktlöser | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSolverMode(SolverMode mode)` | Wählt den Löser-Modus (`#3642`); der Wechsel weckt alle Körper und verwirft die persistenten Manifolds. | `mode`: `SolverMode#SEQUENTIAL_IMPULSE` (Standard) oder `SolverMode#XPBD` | – | – |
| `SolverMode solverMode()` | Aktueller Löser-Modus. | – | Modus | – |
| `void setXpbdSubsteps(int substeps)` | Setzt die Substep-Zahl des `SolverMode#XPBD`-Modus (Standard 10). | `substeps`: Substeps je Schritt, mindestens 1 | – | – |
| `void setXpbdIterations(int iterations)` | Setzt die Zahl der Löser-Runden je Substep im XPBD-Modus (Standard 4). | `iterations`: Runden je Substep, mindestens 1 | – | – |
| `int xpbdSubsteps()` | Substep-Zahl des XPBD-Modus. | – | Substeps je Schritt | – |
| `void setLayerMatrix(LayerMatrix matrix)` | Setzt die Ebenen-Matrix (`#3633`); `null` = alle Ebenen kollidieren. Wirkt auf neu entstehende Paare, bestehende Paare werden sofort neu bewertet. | `matrix`: Matrix oder `null` | – | – |
| `void setPairFilter(CollisionPairFilter filter)` | Setzt den optionalen Filter-Callback pro Welt (`#3633`); `null` = kein Filter. | `filter`: Callback oder `null` | – | – |
| `BroadphaseMode broadphaseMode()` | Aktiver Broadphase-Algorithmus (`#3623`, `#3652`, `#3653`). | – | Modus | – |
| `void setBroadphaseMode(BroadphaseMode mode)` | Wechselt den Broadphase-Algorithmus und übernimmt alle vorhandenen Körper in die neue Struktur. `SceneQuery` und `TriggerSystem` arbeiten weiterhin auf dem BVH-Baum (`BroadphaseMode#BVH`). | `mode`: neuer Modus | – | – |
| `void setSpatialHashCellSize(double cellSize)` | Setzt die feste Zellgröße für `BroadphaseMode#SPATIAL_HASH` (Standard `1.0`). | `cellSize`: positive Zellgröße in Metern | – | – |
| `boolean isSpeculativeContactsEnabled()` | Gibt an, ob geschwindigkeits- und rotationsabhängige spekulative Kontakte (`#3654`) aktiv sind. | – | `true`, wenn aktiv | – |
| `void setSpeculativeContactsEnabled(boolean enabled)` | Aktiviert oder deaktiviert geschwindigkeits- und rotationsabhängige spekulative Kontakte (`#3654`; Standard `false`). | `enabled`: `true` = aktiv | – | – |
| `void setJointBreakListener(JointBreakListener listener)` | Setzt den Listener für gebrochene Gelenke (`#3655`). | `listener`: Callback oder `null` | – | – |
| `void refreshCollisionFilter()` | Bewertet alle Paare nach Änderung von Kategorie-/Masken-Bits, Matrix oder Callback neu: nicht mehr erlaubte Paare verschwinden aus der Broadphase, neu erlaubte entstehen im nächsten Schritt. | – | – | – |
| `RigidBody createBody(ConvexShape shape, double mass, Vec3 position, Quat orientation)` | Legt einen Körper an; die ID wird aufsteigend vergeben. | `shape`: konvexe Form<br>`mass`: Masse in kg (`0` = statisch)<br>`position`: Startposition<br>`orientation`: Startorientierung | neuer Körper | – |
| `void removeBody(RigidBody body)` | Entfernt einen Körper samt Broadphase-Proxy und Manifolds. | `body`: zu entfernender Körper | – | – |
| `void addJoint(Joint joint)` | Fügt ein Gelenk hinzu (`#3639`–`#3641`); beide Körper müssen zu dieser Welt gehören. Verbundene Körper kollidieren nur bei collideConnected. | `joint`: Gelenk | – | – |
| `void removeJoint(Joint joint)` | Entfernt ein Gelenk. | `joint`: Gelenk | – | – |
| `List<Joint> joints()` | Alle Gelenke in Einfügereihenfolge. | – | unveränderliche Sicht | – |
| `void setJointIterations(int velocityIterations, int positionIterations)` | Setzt die Iterationszahlen des Gelenklösers (Standard 30 Geschwindigkeits-, 10 Positionsiterationen). | `velocityIterations`: Geschwindigkeitsiterationen (mindestens 1)<br>`positionIterations`: Positionsiterationen (mindestens 0) | – | – |
| `void rebuildBroadphase()` | Baut den Broadphase-Baum neu auf (Bulk-Optimierung nach dem Massenladen); Körper, Proxy-IDs und Paare bleiben unverändert, Strahl- und Überlappungsabfragen werden schneller. | – | – | – |
| `void setSleepingEnabled(boolean enabled)` | Schaltet das Einschlafen ruhender Islands ein oder aus (Standard: ein). Beim Ausschalten werden alle Körper geweckt. | `enabled`: `true` = Sleeping aktiv | – | – |
| `boolean isSleepingEnabled()` | Gibt an, ob Sleeping aktiv ist. | – | `true`, wenn aktiv | – |
| `void setSleepThresholds(double linear, double angular, double timeSeconds)` | Setzt die Schwellen, unter denen ein Körper als ruhend gilt, und die nötige Ruhezeit (Standard 0,05 m/s, 0,05 rad/s, 0,5 s). | `linear`: lineare Schwelle in m/s<br>`angular`: Winkel-Schwelle in rad/s<br>`timeSeconds`: Ruhezeit in Sekunden, bevor ein Island einschläft | – | – |
| `int sleepingBodyCount()` | Anzahl schlafender Körper. | – | Zahl der Körper im Sleep-Zustand | – |
| `void shiftOrigin(Vec3 offset)` | Verschiebt den Koordinatenursprung der Welt (Floating-Origin-Rebasing, `#3823`): Alle Körper werden um `-offset` verschoben (Position und Vorgänger-Pose für die Render-Interpolation), ihre Broadphase-Proxies sofort nachgeführt. Geschwindigkeiten, Orientierungen und Manifolds (lokale Anker) bleiben unverändert. | `offset`: Verschiebung des Ursprungs in alten Weltkoordinaten | – | – |
| `ByteBuffer snapshot()` | Schreibt den vollständigen Simulationszustand (`#3648`) in einen kompakten Puffer: Posen und Geschwindigkeiten aller Körper, Schlafzustand samt Islands, Kontakt-Manifolds mit Warm-Start-Impulsen, die akkumulierten Gelenk-Lambdas und den Schrittzähler. Formen, Massen, Materialien und Gelenk-Konfiguration gehören nicht dazu. Der Puffer ist auf `position 0 .. limit` lesebereit. | – | Snapshot (Big-Endian, `double` als Rohbits) | – |
| `void restore(ByteBuffer snapshot)` | Stellt einen mit `snapshot()` erzeugten Zustand wieder her (`#3648`). Die Welt muss dieselben Körper (gleiche IDs) und Gelenke in gleicher Reihenfolge enthalten. Die Broadphase wird neu aufgebaut; ab dem nächsten `step(double)` läuft die Simulation bitidentisch zum Original weiter. | `snapshot`: Puffer ab seiner aktuellen Position (wird verbraucht) | – | `IllegalArgumentException`: wenn der Puffer kein Snapshot ist, abgeschnitten ist oder nicht zur Welt passt |
| `List<RigidBody> bodies()` | Körper in ID-Reihenfolge. | – | unveränderliche Sicht | – |
| `void setGravity(Vec3 gravity)` | Setzt die Schwerkraft. | `gravity`: Beschleunigung in m/s² | – | – |
| `long stepCount()` | Anzahl ausgeführter Schritte. | – | Schrittzähler | – |
| `ContactManifold manifold(RigidBody a, RigidBody b)` | Liefert das Manifold eines Körperpaars, falls vorhanden. | `a`: erster Körper<br>`b`: zweiter Körper | Manifold oder `null` | – |
| `List<ContactManifold> manifolds()` | Alle aktiven Manifolds in `(idA, idB)`-Reihenfolge. | – | Kopie der Manifold-Liste | – |
| `double warmStartHitRate()` | Warm-Start-Cache-Trefferrate seit dem letzten `resetStatistics()`. | – | Treffer / Kandidaten (1, wenn noch keine Kandidaten) | – |
| `void resetStatistics()` | Setzt die Warm-Start-Statistik zurück. | – | – | – |
| `void step(double dt)` | – | `dt` | – | – |

## `PhysicsWorld2D`

```text
final class PhysicsWorld2D implements FixedStepSimulation
```

Dedizierter 2D-Starrkörperpfad (`#3629`) für reine 2D-Visual-Novels und Plattformer, ohne 3D-Overhead. Körper (`Body2D`) tragen `x, y, angle` und eine skalare Trägheit `I_z`; Formen sind Kreise und (rotierte) Quader. Ein `step(double)` läuft allokationsfrei im Dauerbetrieb: Spatial-Hash-Broadphase (eine Zelle je Körper, Halb-Nachbarschaft mit exakter Zellprüfung) → Narrowphase (Kreis-Kreis, Kreis-Quader, Quader-Quader per 2D-SAT mit Referenzkanten-Clipping, ≤ 2 Kontaktpunkte je Paar = Manifold) → Warm-Start über eine primitive Hashtabelle → Sequential-Impulse-Löser (Normal + Coulomb-Reibung, Restitution, Baumgarte-Positionskorrektur) → semi-implizite Integration. Statische Körper werden separat per AABB gegen alle dynamischen getestet (für wenige große Kollider wie Boden/Wände gedacht; Kosten ∝ dynamisch × statisch). Deterministisch (feste Reihenfolge nach Körper-ID und Zellen), kein Sleeping. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ITERATIONS` | `int` | `2` | Standard-Anzahl der Velocity-Iterationen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsWorld2D()` | Erzeugt eine leere Welt mit Schwerkraft `(0, -9.81)`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Body2D createCircle(double x, double y, double radius, double mass)` | Legt einen Kreis an. | `x`: x-Position<br>`y`: y-Position<br>`radius`: Radius (positiv)<br>`mass`: Masse in kg (`0` = statisch) | neuer Körper | – |
| `Body2D createBox(double x, double y, double halfWidth, double halfHeight, double angle, double mass)` | Legt einen Quader an. | `x`: x-Position<br>`y`: y-Position<br>`halfWidth`: halbe Breite (positiv)<br>`halfHeight`: halbe Höhe (positiv)<br>`angle`: Startwinkel in Radiant<br>`mass`: Masse in kg (`0` = statisch) | neuer Körper | – |
| `List<Body2D> bodies()` | Alle Körper in ID-Reihenfolge. | – | unveränderliche Sicht | – |
| `void setGravity(double gx, double gy)` | Setzt die Schwerkraft. | `gx`: Beschleunigung in x (m/s²)<br>`gy`: Beschleunigung in y (m/s²) | – | – |
| `void setVelocityIterations(int iterations)` | Setzt die Zahl der Velocity-Iterationen. | `iterations`: Iterationen (≥ 1) | – | – |
| `int contactCount()` | Anzahl der Kontaktpunkte des letzten Schritts. | – | Kontaktpunkte | – |
| `long stepCount()` | Anzahl ausgeführter Schritte. | – | Schrittzähler | – |
| `void step(double dt)` | – | `dt` | – | – |

## `QueryHit`

```text
final class QueryHit
```

Wiederverwendbares, veränderliches Trefferergebnis für Strahl- und Shape-Abfragen (`#3636`, `#3637`). Die Felder werden von `SceneQuery` überschrieben; wer das Ergebnis behalten will, kopiert es mit `copyFrom(QueryHit)`. Zugriffe über primitive Getter erzeugen keine Objekte.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueryHit()` | Erzeugt ein leeres Ergebnis (ohne Treffer). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RigidBody body()` | Getroffener Körper. | – | Körper oder `null` ohne Treffer | – |
| `double distance()` | Distanz entlang der normierten Richtung (Strahl: Eintrittsabstand; Shape-Cast: Time-of-Impact-Distanz). | – | Distanz in Metern | – |
| `double pointX()` | Trefferpunkt x (Oberflächenpunkt des getroffenen Körpers). | – | Weltkoordinate | – |
| `double pointY()` | Trefferpunkt y. | – | Weltkoordinate | – |
| `double pointZ()` | Trefferpunkt z. | – | Weltkoordinate | – |
| `double normalX()` | Oberflächennormale x (Einheitsvektor, vom getroffenen Körper weg zur Abfrage hin). | – | Komponente | – |
| `double normalY()` | Oberflächennormale y. | – | Komponente | – |
| `double normalZ()` | Oberflächennormale z. | – | Komponente | – |
| `double u()` | Textur-Koordinate u (Quader: `[0, 1]` je Fläche; Kugel: Längengrad `[0, 1]`; sonst planare Projektion in Metern, siehe `SceneQuery`). Bei Shape-Casts 0. | – | u | – |
| `double v()` | Textur-Koordinate v (Kugel: Breitengrad `[0, 1]`). | – | v | – |
| `boolean startedInside()` | Gibt an, ob die Abfrage bereits im Inneren des Körpers begann (Distanz 0, Normale gegen die Richtung). | – | `true` bei Start im Inneren | – |
| `Vec3 point()` | Trefferpunkt als Vektor (allokiert). | – | Punkt | – |
| `Vec3 normal()` | Normale als Vektor (allokiert). | – | Normale | – |
| `void copyFrom(QueryHit other)` | Kopiert alle Felder. | `other`: Quelle | – | – |

## `QueryHitList`

```text
final class QueryHitList
```

Wiederverwendbare Trefferliste für `SceneQuery#raycastAll` (`#3636`, `#3637`). Die `QueryHit`-Objekte werden einmalig angelegt und bei `clear()` nur zurückgesetzt; im eingeschwungenen Zustand entstehen daher keine Allokationen. Nach der Abfrage ist die Liste nach Distanz (bei Gleichstand nach Körper-ID) aufsteigend sortiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueryHitList(int initialCapacity)` | Erzeugt eine leere Liste. | `initialCapacity`: vorab angelegte Treffer-Objekte (mindestens 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Anzahl der Treffer. | – | Größe | – |
| `QueryHit get(int index)` | Treffer `index`. | `index`: Index `0..size-1` | Treffer (wiederverwendet!) | – |
| `void clear()` | Leert die Liste, die Objekte bleiben erhalten. | – | – | – |

## `QuickHull`

```text
final class QuickHull
```

3D-QuickHull (`#3647`): erzeugt aus einer beliebigen Punktwolke die minimale konvexe Hülle als `HullMesh` (Half-Edge-Struktur). Ablauf: Start-Tetraeder aus Extrempunkten, danach wird je Fläche mit Außenpunkten der entfernteste Punkt („Auge“) gewählt, die vom Auge sichtbaren Flächen entfernt und der Horizont mit einem Dreiecksfächer geschlossen. Außenpunkte entfernter Flächen werden auf die neuen Flächen verteilt. Abschließend werden benachbarte Dreiecke, deren Ecken alle innerhalb des Epsilons in der Ebene eines Ausgangsdreiecks liegen, zu einem Polygon verschmolzen (Epsilon-Coplanar-Merging); Ecken, die nur auf zwei Flächen liegen (kollinear), entfallen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_RELATIVE_EPSILON` | `double` | `1.0E-9` | Relatives Standard-Epsilon (bezogen auf die Summe der größten Koordinatenbeträge). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HullMesh build(List<Vec3> points)` | Berechnet die konvexe Hülle mit dem Standard-Epsilon. | `points`: mindestens vier nicht komplanare Punkte | Hülle | `IllegalArgumentException`: bei weniger als vier Punkten oder entarteter (flacher) Wolke |
| `static HullMesh build(double[] xyz, int count, double relativeEpsilon)` | Berechnet die konvexe Hülle aus einem flachen Koordinatenfeld. | `xyz`: Koordinaten `x0, y0, z0, x1, ...`<br>`count`: Punktzahl<br>`relativeEpsilon`: Epsilon relativ zur Summe der größten Koordinatenbeträge | Hülle | `IllegalArgumentException`: bei weniger als vier Punkten oder entarteter (flacher) Wolke |

## `RigidBody`

```text
final class RigidBody
```

Starrkörper der `PhysicsWorld` mit stabiler ID, konvexer Form und Pose-Historie für die Render-Interpolation (`#3622`). Körper mit Masse 0 sind statisch (unendliche Masse, werden nicht integriert). Die ID wird von der Welt aufsteigend vergeben und bestimmt die deterministische Iterationsreihenfolge. Integrator-Parameter (`#3628`): semi-impliziter Euler mit Gravity-Scale, linearem und angularem Damping (`v ← v / (1 + dt·d)`) sowie optionaler gyroskopischer Korrektur (implizit, ein Newton-Schritt im Körperraum). Ruhende Körper können einschlafen (`#3630`, siehe `PhysicsWorld#setSleepingEnabled(boolean)`); Setter und `wakeUp()` wecken den ganzen Island.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Stabile, aufsteigend vergebene Körper-ID. | – | ID | – |
| `ConvexShape shape()` | Kollisionsform. | – | Form | – |
| `int categoryBits()` | Kategorie-Bits des Körpers (Standard 1): zu welchen Ebenen er gehört (`#3633`). | – | 32-Bit-Kategoriemaske | – |
| `int maskBits()` | Masken-Bits des Körpers (Standard alle gesetzt): mit welchen Kategorien er kollidieren darf (`#3633`). | – | 32-Bit-Kollisionsmaske | – |
| `void setCollisionBits(int categoryBits, int maskBits)` | Setzt Kategorie- und Masken-Bits. Ein Paar kollidiert nur, wenn `(A.mask & B.category) != 0` und `(B.mask & A.category) != 0`. Bestehende Paare werden erst nach `PhysicsWorld#refreshCollisionFilter()` neu bewertet. | `categoryBits`: Kategoriemaske<br>`maskBits`: Kollisionsmaske | – | – |
| `CcdMode ccdMode()` | Modus der kontinuierlichen Kollisionserkennung (`#3634`). | – | `CcdMode#NONE` (Standard) oder `CcdMode#SWEPT` | – |
| `void setCcdMode(CcdMode ccdMode)` | Setzt den CCD-Modus. | `ccdMode`: neuer Modus | – | – |
| `boolean isStatic()` | Prüft, ob der Körper statisch ist. | – | `true` bei Masse 0 | – |
| `double inverseMass()` | Inverse Masse. | – | `1/m` bzw. 0 für statische Körper | – |
| `Mat3 inverseInertiaWorld()` | Inverser Welt-Trägheitstensor `R * I_local⁻¹ * Rᵀ` der aktuellen Orientierung. | – | inverser Welt-Tensor | – |
| `Vec3 position()` | Aktuelle Position (Ende des letzten Ticks). | – | Weltposition | – |
| `void setPosition(Vec3 position)` | Setzt die Position (teleportiert, ohne Interpolation). | `position`: neue Weltposition | – | – |
| `Quat orientation()` | Aktuelle Orientierung. | – | Weltorientierung | – |
| `void setOrientation(Quat orientation)` | Setzt die Orientierung (teleportiert, ohne Interpolation). | `orientation`: neue Orientierung | – | – |
| `Vec3 previousPosition()` | Position zu Beginn des letzten Ticks. | – | vorherige Position | – |
| `Quat previousOrientation()` | Orientierung zu Beginn des letzten Ticks. | – | vorherige Orientierung | – |
| `Vec3 interpolatedPosition(double alpha)` | Lineare Render-Interpolation `prev + (cur - prev) * alpha`. | `alpha`: Render-Alpha aus `FixedStepLoop#alpha()` (`0..1`) | interpolierte Position | – |
| `Quat interpolatedOrientation(double alpha)` | Normierte lineare Interpolation der Orientierung. | `alpha`: Render-Alpha (`0..1`) | interpolierte Orientierung | – |
| `Vec3 linearVelocity()` | Lineare Geschwindigkeit. | – | Geschwindigkeit in m/s | – |
| `void setLinearVelocity(Vec3 v)` | Setzt die lineare Geschwindigkeit (ignoriert für statische Körper). | `v`: neue Geschwindigkeit | – | – |
| `Vec3 angularVelocity()` | Winkelgeschwindigkeit im Weltraum. | – | Winkelgeschwindigkeit in rad/s | – |
| `void setAngularVelocity(Vec3 w)` | Setzt die Winkelgeschwindigkeit (ignoriert für statische Körper). | `w`: neue Winkelgeschwindigkeit | – | – |
| `double friction()` | Reibungskoeffizient. | – | Reibung | – |
| `void setFriction(double friction)` | Setzt den Reibungskoeffizienten. | `friction`: Reibung (nicht negativ) | – | – |
| `double restitution()` | Restitution (Rückprallzahl `0..1`); 0 = vollständig inelastisch. | – | Restitution | – |
| `void setRestitution(double restitution)` | Setzt die Restitution. Beim Kontakt gilt das Maximum beider Körper. | `restitution`: Rückprallzahl `0..1` | – | – |
| `PhysicsMaterial material()` | Explizites Material (`#3651`); `null`, solange nur die einfachen Werte `friction()`/`restitution()` gelten. | – | Material oder `null` | – |
| `void setMaterial(PhysicsMaterial material)` | Setzt ein Material mit Haft-/Gleitreibung, Restitution, Schwelle und Combine-Modi. Ein gesetztes Material ersetzt für Kontakte die einfachen Werte `setFriction(double)`/`setRestitution(double)`; `null` stellt diese wieder her. | `material`: Material oder `null` | – | – |
| `double linearDamping()` | Lineares Damping. | – | Dämpfungskoeffizient in 1/s | – |
| `void setLinearDamping(double damping)` | Setzt das lineare Damping (`v ← v / (1 + dt·d)`, unbedingt stabil). | `damping`: Koeffizient in 1/s (nicht negativ) | – | – |
| `double angularDamping()` | Winkel-Damping. | – | Dämpfungskoeffizient in 1/s | – |
| `void setAngularDamping(double damping)` | Setzt das Winkel-Damping (`ω ← ω / (1 + dt·d)`). | `damping`: Koeffizient in 1/s (nicht negativ) | – | – |
| `double gravityScale()` | Skalierung der Schwerkraft für diesen Körper. | – | Gravity-Scale (Standard 1) | – |
| `void setGravityScale(double gravityScale)` | Setzt die Gravity-Scale. | `gravityScale`: Faktor auf die Weltschwerkraft (0 = schwerelos, negativ = Auftrieb) | – | – |
| `boolean isGyroscopic()` | Gibt an, ob die gyroskopische Drehmomentkorrektur aktiv ist. | – | `true`, wenn aktiv | – |
| `void setGyroscopic(boolean gyroscopic)` | Schaltet die gyroskopische Korrektur (`ω × Iω`) ein oder aus. Sie ist nur für Körper mit unterschiedlichen Hauptträgheitsmomenten relevant (Tumbling, Rotor-Präzession). | `gyroscopic`: `true` = aktiv | – | – |
| `double kineticEnergy()` | Translatorische kinetische Energie plus Rotationsenergie. | – | `½·m·\|v\|² + ½·ωᵀ·I_world·ω` in Joule (0 für statische Körper) | – |
| `boolean isSleeping()` | Gibt an, ob der Körper schläft (nicht integriert, nicht gelöst). | – | `true` im Sleep-Zustand | – |
| `void wakeUp()` | Weckt den Körper samt seinem gesamten schlafenden Island. | – | – | – |
| `SupportFunction support()` | Welt-Stützfunktion der aktuellen Pose. | – | Stützfunktion | – |
| `Aabb worldBounds()` | Welt-AABB der aktuellen Pose. | – | AABB | – |
| `Vec3 toLocal(Vec3 world)` | Rechnet einen Weltpunkt in den Körperraum um. | `world`: Weltpunkt | lokaler Punkt | – |
| `Vec3 toWorld(Vec3 local)` | Rechnet einen lokalen Punkt in den Weltraum um. | `local`: lokaler Punkt | Weltpunkt | – |
| `boolean isTrigger()` | Gibt an, ob der Körper ein Trigger-Volume ist: Er löst keine Kontakte auf, meldet Überlappungen aber über das `TriggerSystem` (`#3638`). | – | `true` bei Trigger | – |
| `void setTrigger(boolean trigger)` | Markiert den Körper als Trigger-Volume (`#3638`); bestehende Manifolds verschwinden im nächsten Schritt. | `trigger`: `true` = Trigger | – | – |

## `SceneQuery`

```text
final class SceneQuery
```

Räumliche Abfragen über den Dynamic-AABB-Tree einer `PhysicsWorld` (`#3636`, `#3637`). Strahlen (`#3636`): `raycastFirst`, `raycastAll` und `raycastAny` traversieren den BVH entlang des Strahls (nahe Knoten zuerst), beschneiden Teilbäume jenseits der besten Distanz (Early-Exit, Distanz-Grenze) und filtern per `LayerSource` gegen eine Layer-Maske. Quader und Kugeln werden analytisch getroffen (Slab-Test bzw. quadratische Gleichung), alle übrigen konvexen Formen über einen GJK-Strahltest (`GjkRay`); die Normale ist exakt, die UV-Koordinaten sind: Quader `[0, 1]` je Fläche (Achsenreihenfolge `(a+1) mod 3, (a+2) mod 3` der getroffenen Achse `a` im Körperraum), Kugel (Längen-/Breitengrad `[0, 1]` im Körperraum), sonst planare Projektion des Körperraum-Trefferpunkts in Metern auf die beiden Nebenachsen der dominanten Normalenachse. Beginnt ein Strahl im Inneren, ist die Distanz 0 und `QueryHit#startedInside()` gesetzt. Bei gleicher Distanz gewinnt die kleinere Körper-ID. Shape-Casts (`#3637`): `sphereCast`, `boxCast` und `capsuleCast` liefern die exakte Time-of-Impact-Distanz und die Normale (vom getroffenen Körper zur gecasteten Form hin) über denselben GJK-Sweep gegen die Minkowski-Differenz. `overlapSphere`, `overlapBox` und `overlapAabb` liefern alle Körper, deren Form die Abfrageform berührt oder durchdringt (exakte Form, nicht nur AABB). Alle Abfragen laufen mit `double`-Primitiven und wiederverwendbaren Ergebnisobjekten (`QueryHit`, `QueryHitList`, `BodyList`) ohne Heap-Allokation für Quader, Kugeln und `ConvexHullShape`; für andere `ConvexShape`-Typen fällt die Stützfunktion auf eine allokierende Variante zurück. Die Abfragen sehen den Stand des letzten `PhysicsWorld#step(double)` (fette Broadphase-Boxen) plus direkt angelegte/entfernte Körper; die exakten Formtests nutzen die aktuelle Pose. Eine Instanz ist nicht thread-sicher; mehrere Instanzen (je Thread eine) dürfen dieselbe Welt gleichzeitig abfragen, solange sie nicht gleichzeitig verändert wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneQuery(PhysicsWorld world)` | Erzeugt die Abfrage-Engine für eine Welt. | `world`: Welt, deren Broadphase-Tree benutzt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLayerSource(SceneQuery.LayerSource source)` | Setzt die Quelle der Layer-Bits (Standard: `RigidBody#categoryBits()`, Standard-Kategorie 1). | `source`: Layer-Quelle, z. B. die Kategorie-Bits des Kollisionsfilters | – | – |
| `boolean raycastFirst(Vec3 origin, Vec3 direction, double maxDistance, int layerMask, QueryHit out)` | Nächster Strahltreffer. | `origin`: Ursprung<br>`direction`: Richtung (wird normiert)<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnis (wird überschrieben) | `true` bei Treffer | – |
| `boolean raycastFirst(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out)` | Nächster Strahltreffer (primitive Variante). | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz (nicht negativ)<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnis (wird überschrieben) | `true` bei Treffer | – |
| `boolean raycastAny(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance, int layerMask)` | Beliebiger Strahltreffer (bricht beim ersten Treffer ab, z. B. für Sichtlinien-Tests). | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle) | `true`, wenn irgendein Körper getroffen wird | – |
| `boolean raycastAny(Vec3 origin, Vec3 direction, double maxDistance, int layerMask)` | Beliebiger Strahltreffer (Vektor-Variante). | `origin`: Ursprung<br>`direction`: Richtung (wird normiert)<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle) | `true`, wenn irgendein Körper getroffen wird | – |
| `int raycastAll(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance, int layerMask, QueryHitList out)` | Alle Strahltreffer, aufsteigend nach Distanz sortiert. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnisliste (wird zuerst geleert) | Zahl der Treffer | – |
| `int raycastAll(Vec3 origin, Vec3 direction, double maxDistance, int layerMask, QueryHitList out)` | Alle Strahltreffer (Vektor-Variante). | `origin`: Ursprung<br>`direction`: Richtung (wird normiert)<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnisliste (wird zuerst geleert) | Zahl der Treffer | – |
| `boolean raycastFirstLinear(double ox, double oy, double oz, double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out)` | Lineare Referenzsuche (ohne BVH) für den nächsten Treffer; dient Vergleichen und Tests. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnis (wird überschrieben) | `true` bei Treffer | – |
| `boolean sphereCast(double cx, double cy, double cz, double radius, double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out)` | Kugel-Cast: bewegt eine Kugel entlang einer Richtung und liefert den ersten Kontakt. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`cz`: Mittelpunkt z<br>`radius`: Radius (positiv)<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnis: TOI-Distanz, Normale zur Kugel hin, Kontaktpunkt auf dem Körper | `true` bei Treffer | – |
| `boolean boxCast(double cx, double cy, double cz, double hx, double hy, double hz, Quat orientation, double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out)` | Quader-Cast mit beliebiger Orientierung. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`cz`: Mittelpunkt z<br>`hx`: halbe Kante x (Körperraum der Box)<br>`hy`: halbe Kante y<br>`hz`: halbe Kante z<br>`orientation`: Orientierung der Box<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnis | `true` bei Treffer | – |
| `boolean capsuleCast(double x0, double y0, double z0, double x1, double y1, double z1, double radius, double dx, double dy, double dz, double maxDistance, int layerMask, QueryHit out)` | Kapsel-Cast. | `x0`: Segmentanfang x<br>`y0`: Segmentanfang y<br>`z0`: Segmentanfang z<br>`x1`: Segmentende x<br>`y1`: Segmentende y<br>`z1`: Segmentende z<br>`radius`: Radius (positiv)<br>`dx`: Richtung x (wird normiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`maxDistance`: maximale Distanz<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnis | `true` bei Treffer | – |
| `int overlapSphere(double cx, double cy, double cz, double radius, int layerMask, BodyList out)` | Alle Körper, die eine Kugel berühren oder durchdringen. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`cz`: Mittelpunkt z<br>`radius`: Radius (positiv)<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnisliste (wird zuerst geleert), aufsteigend nach Körper-ID | Zahl der Körper | – |
| `int overlapBox(double cx, double cy, double cz, double hx, double hy, double hz, Quat orientation, int layerMask, BodyList out)` | Alle Körper, die einen orientierten Quader berühren oder durchdringen. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`cz`: Mittelpunkt z<br>`hx`: halbe Kante x<br>`hy`: halbe Kante y<br>`hz`: halbe Kante z<br>`orientation`: Orientierung der Box<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnisliste (wird zuerst geleert), aufsteigend nach Körper-ID | Zahl der Körper | – |
| `int overlapAabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int layerMask, BodyList out)` | Alle Körper, die eine achsenparallele Box berühren oder durchdringen (exakter Formtest, nicht nur AABB). | `minX`: Minimum x<br>`minY`: Minimum y<br>`minZ`: Minimum z<br>`maxX`: Maximum x<br>`maxY`: Maximum y<br>`maxZ`: Maximum z<br>`layerMask`: Layer-Maske (`-1` = alle)<br>`out`: Ergebnisliste (wird zuerst geleert), aufsteigend nach Körper-ID | Zahl der Körper | – |

## `SceneQuery.LayerSource`

```text
static interface SceneQuery.LayerSource
```

Liefert die Layer-Bits eines Körpers (Bit gesetzt = Körper gehört zu dieser Layer).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int layerBits(RigidBody body)` | Layer-Bits des Körpers. | `body`: Körper | 32-Bit-Layer-Maske | – |

## `SliderJoint`

```text
final class SliderJoint extends Joint
```

Schubgelenk (Prismatic) mit Linear-Limits und Linear-Motor (`#3641`). B gleitet entlang der lokalen Achse von A (Standard: lokale X-Achse). Gesperrt sind die komplette relative Rotation (3 DOF, gegenüber der Anfangsorientierung) und die Translation senkrecht zur Achse (2 DOF); die Bewegung entlang der Achse ist reibungsfrei, solange weder Limit noch Motor aktiv sind. Die Translation ist `t = (ankerB − ankerA)·achse` in der Welt; das Limit `[minDistance, maxDistance]` und der Motor beziehen sich auf `t`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SliderJoint(RigidBody a, RigidBody b, Vec3 anchorA, Vec3 anchorB)` | Erzeugt ein Schubgelenk entlang der lokalen X-Achse von A. | `a`: Körper A (Schiene; statisch erlaubt)<br>`b`: Körper B (Schlitten)<br>`anchorA`: Ankerpunkt im Körperraum von A<br>`anchorB`: Ankerpunkt im Körperraum von B | – |
| `SliderJoint(RigidBody a, RigidBody b, Vec3 anchorA, Vec3 anchorB, Vec3 axisA)` | Erzeugt ein Schubgelenk entlang einer frei wählbaren lokalen Achse von A. | `a`: Körper A (Schiene; statisch erlaubt)<br>`b`: Körper B (Schlitten)<br>`anchorA`: Ankerpunkt im Körperraum von A<br>`anchorB`: Ankerpunkt im Körperraum von B<br>`axisA`: Gleitachse im Körperraum von A (wird normiert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLimits(double minDistance, double maxDistance)` | Aktiviert das lineare Limit. | `minDistance`: untere Grenze der Translation in m<br>`maxDistance`: obere Grenze in m (`>= minDistance`) | – | – |
| `void disableLimit()` | Deaktiviert das lineare Limit. | – | – | – |
| `void setMotor(double targetSpeed, double maxMotorForce)` | Aktiviert den Linear-Motor. | `targetSpeed`: Zielgeschwindigkeit entlang der Achse in m/s<br>`maxMotorForce`: maximale Kraft in N (nicht negativ) | – | – |
| `void disableMotor()` | Deaktiviert den Linear-Motor. | – | – | – |
| `double translation()` | Aktuelle Translation entlang der Achse. | – | `(ankerB − ankerA)·achse` in m | – |
| `double lateralError()` | Abweichung senkrecht zur Achse (Soll: 0). | – | Länge der Quer-Abweichung in m | – |
| `double rotationError()` | Rotationsabweichung gegenüber der Anfangs-Relativorientierung (Soll: 0). | – | Winkel in rad | – |
| `double speed()` | Geschwindigkeit von B relativ zu A entlang der Achse. | – | Geschwindigkeit in m/s | – |

## `SolverMode`

```text
final enum SolverMode
```

Wählbarer Löser-Modus einer `PhysicsWorld` (`#3642`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SEQUENTIAL_IMPULSE` | Sequential Impulses / PGS mit persistenten Manifolds (Standard). |
| `XPBD` | Extended Position-Based Dynamics: Substepping, positionsbasierte Kontakte und Kugelgelenke mit physikalisch skalierter Nachgiebigkeit `alpha / h²`, Geschwindigkeiten aus Positionsdifferenzen. Sehr stabil bei hohen Massenverhältnissen und langen Ketten. Scharnier- und Schubgelenke werden positionsbasiert (hart) projiziert, Motoren und Geschwindigkeits-Limits dieser Gelenke entfallen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SolverMode[] values()` | – | – | – | – |
| `static SolverMode valueOf(String name)` | – | `name` | – | – |

## `SpatialHashBroadphase`

```text
final class SpatialHashBroadphase
```

Deterministische Spatial-Hash-Grid-Broadphase mit fester Zellgröße (`#3653`). Einheitliche Proxies (Ausdehnung auf jeder Achse &le; `cellSize`) werden über ihren Mittelpunkt genau einmal in das Hash-Gitter eingetragen; die Halb-Nachbarschaft (5 Zellen in 2D, 14 in 3D) liefert jedes überlappende Paar exakt einmal ohne Deduplizierungs-Hashmenge. Jede Kette speichert die exakten ganzzahligen Zellkoordinaten `(cx, cy, cz)`, sodass Hash-Kollisionen niemals Objekte oder Paare verlieren. Übergroße Proxies (z. B. große Böden/Wände) werden separat gegen alle aktiven Proxies geprüft. Deterministisch und allokationsfrei im eingeschwungenen Zustand. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpatialHashBroadphase()` | Erzeugt eine Spatial-Hash-Broadphase mit fester Zellgröße `1.0`. | – | – |
| `SpatialHashBroadphase(double cellSize)` | Erzeugt eine Spatial-Hash-Broadphase mit der angegebenen Zellgröße. | `cellSize`: feste Zellgröße in Metern (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double cellSize()` | Feste Zellgröße. | – | Zellgröße in Metern | – |
| `int proxyCount()` | Anzahl aktiver Proxies. | – | Proxy-Anzahl | – |
| `void setPairFilter(BroadphasePairCache.ProxyPairFilter filter)` | Setzt den Paarfilter (wirkt ab dem nächsten `updatePairs()`). | `filter`: Filter oder `null` (alles zulassen) | – | – |
| `int createProxy(Aabb aabb, int data)` | Legt einen neuen Proxy an. | `aabb`: AABB des Objekts<br>`data`: Nutzerwert (z. B. Körper-ID) | Proxy-ID | – |
| `void destroyProxy(int proxyId)` | Entfernt einen Proxy. | `proxyId`: Proxy-ID | – | – |
| `boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement)` | Aktualisiert die AABB eines Proxys. | `proxyId`: Proxy-ID<br>`aabb`: neue AABB<br>`displacement`: Verschiebung (ungenutzt) | `true`, wenn sich die Box geändert hat | – |
| `int userData(int proxyId)` | Liefert den Nutzerwert eines Proxys. | `proxyId`: Proxy-ID | Nutzerwert | – |
| `int updatePairs()` | Baut das Hash-Gitter neu auf und erzeugt die Liste aller überlappenden Paare. | – | Paaranzahl | – |
| `int pairCount()` | Anzahl der Paare des letzten `updatePairs()`. | – | Paaranzahl | – |
| `long pairAt(int index)` | Liefert ein Paar per Index. | `index`: Index `0..pairCount()-1` | Paarschlüssel | – |
| `boolean containsPair(int proxyA, int proxyB)` | Prüft, ob ein Paar in der aktuellen Paarliste enthalten ist. | `proxyA`: erste Proxy-ID<br>`proxyB`: zweite Proxy-ID | `true`, wenn vorhanden | – |

## `SpeculativeContacts`

```text
final class SpeculativeContacts
```

Generator für geschwindigkeits- und rotationsabhängige spekulative Kontakte (`#3654`). Schnell bewegte oder stark rotierende Körper (z. B. ein Propeller mit 120 rad/s) überschreiten innerhalb eines einzelnen Zeitschritts `dt` die feste Basis-Margin (`PhysicsWorld#SPECULATIVE_MARGIN`). Diese Klasse berechnet die konservative Sweep-Margin `(|v| + |ω|·R)·dt` für Broadphase und Narrowphase. Liegt ein Körperpaar außerhalb der Basis-Margin, aber innerhalb der kombinierten Sweep-Margin, bestimmt ein Conservative-Advancement-Pass den ersten Berührungsbruchteil `toi ∈ [0, 1)` und erzeugt einen spekulativen Kontaktpunkt mit exakter Abstands-/Geschwindigkeitsgrenze für den `ContactSolver` – ganz ohne teures Substepping.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TARGET_DISTANCE` | `double` | `0.005` | Abstand (m), auf dem ein spekulativer Kontakt vor der Oberfläche anhält. |
| `DEFAULT_MAX_MARGIN` | `double` | `10.0` | Standard-Obergrenze für die erzeugte Sweep-Margin pro Körper (m). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double boundingRadius(RigidBody body)` | Berechnet den Hüllradius eines Körpers um seinen lokalen Ursprung. | `body`: Körper | Radius in Metern | – |
| `static double rotationMargin(RigidBody body, double dt)` | Konservative zusätzliche Broadphase-Margin aus der Winkelgeschwindigkeit eines Körpers über `dt`. | `body`: Körper<br>`dt`: Zeitschritt in Sekunden | zusätzliche Margin `min(\|ω\|·R·dt, DEFAULT_MAX_MARGIN)` | – |
| `static double pairMargin(RigidBody a, RigidBody b, double dt, double baseMargin)` | Geschwindigkeitsabhängige spekulative Margin für ein Körperpaar über `dt`. | `a`: Körper A<br>`b`: Körper B<br>`dt`: Zeitschritt in Sekunden<br>`baseMargin`: feste Mindest-Margin (z. B. `PhysicsWorld#SPECULATIVE_MARGIN`) | kombinierte Margin in Metern | – |
| `static Aabb sweepBounds(RigidBody body, double dt)` | Erweiterte Broadphase-Box eines Körpers für spekulative Kontakte (berücksichtigt Translation und Rotation). | `body`: Körper<br>`dt`: Zeitschritt in Sekunden | umschließende AABB für die Broadphase | – |
| `static ContactGenerator.Result generate(RigidBody a, RigidBody b, double dt, double baseMargin)` | Erzeugt Kontakte für `(a, b)` inklusive geschwindigkeits- und rotationsabhängiger spekulativer Kontakte. Liegt das Paar bereits innerhalb von `baseMargin`, wird direkt an `ContactGenerator#generate(RigidBody, RigidBody, double)` delegiert. | `a`: Körper A<br>`b`: Körper B<br>`dt`: Zeitschritt in Sekunden<br>`baseMargin`: Basis-Margin in Metern | Kontakte (inkl. spekulativer Punkte, sofern ein Treffer innerhalb `[0, dt)` droht) | – |

## `SphereShape`

```text
final record SphereShape implements ConvexShape
```

Kugel um den Körperursprung (`#3628`); Stützfunktion `r · d/|d|`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `double` | Radius in Metern (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SphereShape(double radius)` | Validiert den Radius. | `radius`: Radius in Metern (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 localSupport(Vec3 direction)` | – | `direction` | – | – |
| `Mat3 localInertia(double mass)` | – | `mass` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double radius()` | – | – | – | – |

## `SupportFunction`

```text
interface SupportFunction
```

Stützfunktion einer konvexen Menge im Weltraum (`#3624`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec3 support(Vec3 direction)` | Liefert den am weitesten in Richtung `direction` liegenden Punkt der Menge. | `direction`: Suchrichtung (muss nicht normiert sein) | Stützpunkt im Weltraum | – |

## `SweepAndPruneBroadphase`

```text
final class SweepAndPruneBroadphase
```

Zeitkohärente Sweep-and-Prune-Broadphase in 1D- und 3D-Variante (`#3652`). Jeder Proxy trägt zwei Endpunkte pro Achse (`min`, `max`); Gleichstände werden so aufgelöst, dass `min` vor `max` liegt, sodass Berührungen wie in `Aabb#overlaps(Aabb)` als Überlappung zählen. Im Modus `Mode#SAP_3D` sortiert ein Insertion-Sort alle drei Achsen inkrementell und pflegt die Paarliste direkt beim Überkreuzen zweier Endpunkte (O(1)-Entfernen per Swap-Remove). Im Modus `Mode#SAP_1D` wird nur die X-Achse sortiert und anschließend per Sweep über aktive Intervalle auf Y/Z-Überlappung geprüft. Deterministisch (stabile Reihenfolge bei Sortierung und Paarprüfung), allokationsfrei im eingeschwungenen Zustand. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SweepAndPruneBroadphase()` | Erzeugt eine 3D-SAP-Broadphase ohne zusätzlichen Rand (exakte AABBs). | – | – |
| `SweepAndPruneBroadphase(SweepAndPruneBroadphase.Mode mode)` | Erzeugt eine SAP-Broadphase im gewählten Modus ohne zusätzlichen Rand. | `mode`: `Mode#SAP_1D` oder `Mode#SAP_3D` | – |
| `SweepAndPruneBroadphase(SweepAndPruneBroadphase.Mode mode, double margin)` | Erzeugt eine SAP-Broadphase. | `mode`: `Mode#SAP_1D` oder `Mode#SAP_3D`<br>`margin`: zusätzlicher Rand für fette AABBs (nicht negativ) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SweepAndPruneBroadphase.Mode mode()` | Aktiver Betriebsmodus. | – | SAP-Modus | – |
| `int proxyCount()` | Anzahl aktiver Proxies. | – | Proxy-Anzahl | – |
| `void setPairFilter(BroadphasePairCache.ProxyPairFilter filter)` | Setzt den Paarfilter und entfernt nicht mehr zugelassene Paare. Neu zugelassene Paare werden beim nächsten `updatePairs()` nach `requeue(int)` wieder aufgenommen. | `filter`: Filter oder `null` (alles zulassen) | – | – |
| `void requeue(int proxyId)` | Merkt einen erneuten Filterabgleich für das nächste `updatePairs()` vor. | `proxyId`: Proxy-ID | – | – |
| `int createProxy(Aabb aabb, int data)` | Legt einen neuen Proxy an. | `aabb`: enge Box<br>`data`: Nutzerwert (z. B. Körper-ID) | Proxy-ID | – |
| `void destroyProxy(int proxyId)` | Entfernt einen Proxy samt seiner Endpunkte und Paare. | `proxyId`: Proxy-ID | – | – |
| `boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement)` | Aktualisiert einen Proxy. Liegt die neue Box innerhalb der fetten Box, passiert nichts. | `proxyId`: Proxy-ID<br>`aabb`: neue enge Box<br>`displacement`: Verschiebung (für Schnittstellenkompatibilität; ungenutzt) | `true`, wenn die gespeicherten Schranken geändert wurden | – |
| `int userData(int proxyId)` | Liefert den Nutzerwert eines Proxys. | `proxyId`: Proxy-ID | Nutzerwert | – |
| `int updatePairs()` | Sortiert die Endpunkte inkrementell nach und aktualisiert die Paarliste. | – | Anzahl der überlappenden Paare | – |
| `int pairCount()` | Anzahl der aktuell gefundenen Paare. | – | Paaranzahl | – |
| `long pairAt(int index)` | Liefert ein Paar per Index. | `index`: Index `0..pairCount()-1` | Paarschlüssel (`BroadphasePairCache#pairKey(int, int)`) | – |
| `boolean containsPair(int proxyA, int proxyB)` | Prüft, ob ein Paar in der aktuellen Paarliste liegt. | `proxyA`: erste Proxy-ID<br>`proxyB`: zweite Proxy-ID | `true`, wenn vorhanden | – |

## `SweepAndPruneBroadphase.Mode`

```text
static final enum SweepAndPruneBroadphase.Mode
```

Betriebsmodus der Endpunkt-Sortierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAP_1D` | 1D-Sortierung entlang X mit anschließendem Sweep und Y/Z-Prüfung. |
| `SAP_3D` | Inkrementelle 3-Achsen-Sortierung (X, Y, Z) mit persistenter Paarmenge. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SweepAndPruneBroadphase.Mode[] values()` | – | – | – | – |
| `static SweepAndPruneBroadphase.Mode valueOf(String name)` | – | `name` | – | – |

## `TerrainShape`

```text
abstract sealed class TerrainShape implements ConvexShape
```

Gemeinsame Basis statischer, nicht konvexer Terrain-Kollider (`#3645`, `#3646`). Ein Terrain besteht aus Dreiecken mit stabilen Indizes, einer AABB-Abfrage und der Kantennachbarschaft der Dreiecke. Als `ConvexShape` liefert es nur die Hüllbox (für Broadphase und Welt-AABB); die eigentlichen Kontakte erzeugt `TerrainContacts` dreiecksweise. Terrain-Körper müssen statisch sein (Masse 0).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `abstract Aabb localBounds()` | Lokale Hüllbox des gesamten Terrains. | – | Bounds im Körperraum | – |
| `abstract void query(Aabb box, TerrainShape.TriangleVisitor visitor)` | Besucht alle Dreiecke, deren Bounds die (lokale) Box überlappen. | `box`: Abfragebox im Körperraum<br>`visitor`: Besucher | – | – |
| `abstract int triangleCount()` | Anzahl der Dreiecke. | – | Dreieckszahl | – |
| `abstract Vec3 vertex(int triangle, int corner)` | Eckpunkt eines Dreiecks im Körperraum. | `triangle`: Dreiecksindex<br>`corner`: Ecke 0..2 (Umlauf gegen den Uhrzeigersinn von der Vorderseite) | Eckpunkt | – |
| `abstract int neighbor(int triangle, int edge)` | Nachbardreieck über eine Kante. Kante `e` verbindet Ecke `e` mit Ecke `(e + 1) % 3`. | `triangle`: Dreiecksindex<br>`edge`: Kante 0..2 | Index des Nachbarn oder `-1` am Rand bzw. bei nicht-mannigfaltiger Kante | – |
| `final Vec3 localSupport(Vec3 d)` | – | `d` | – | – |
| `final Mat3 localInertia(double mass)` | – | `mass` | – | – |

## `TerrainShape.TriangleVisitor`

```text
static interface TerrainShape.TriangleVisitor
```

Besucher für Dreiecke einer AABB-Abfrage.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void accept(int triangle)` | Wird je Dreieck aufgerufen, dessen Bounds die Abfragebox überlappen. | `triangle`: Dreiecksindex | – | – |

## `TriangleMeshShape`

```text
final class TriangleMeshShape extends TerrainShape
```

Statisches Dreiecksnetz mit Midpoint-Split-BVH und Kanten-Nachbarschaft (`#3646`). Der BVH wird einmalig über die Dreiecksschwerpunkte aufgebaut: jeder Knoten teilt die Dreiecke an der Mitte der längsten Schwerpunktachse; Blätter enthalten höchstens `LEAF_SIZE` Dreiecke. Eckpunkte mit identischen Koordinaten werden verschweißt, so dass die Kantenadjazenz auch bei „zerlegten“ Netzen (jedes Dreieck eigene Ecken) stimmt. Die Adjazenz ermöglicht das Internal-Edge-Normal-Welding in `TerrainContacts`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEAF_SIZE` | `int` | `4` | Maximale Dreieckszahl je BVH-Blatt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriangleMeshShape(double[] vertices, int[] indices)` | Erzeugt ein Netz. | `vertices`: Eckpunkte `x0, y0, z0, x1, ...`<br>`indices`: Dreiecksindizes (Vielfaches von 3, Umlauf gegen den Uhrzeigersinn von der Vorderseite) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int bvhDepth()` | Tiefe des BVH. | – | Zahl der Ebenen | – |
| `int bvhNodeCount()` | Anzahl der BVH-Knoten. | – | Knotenzahl | – |
| `Aabb localBounds()` | – | – | – | – |
| `int triangleCount()` | – | – | – | – |
| `Vec3 vertex(int triangle, int corner)` | – | `triangle`<br>`corner` | – | – |
| `int neighbor(int triangle, int edge)` | – | `triangle`<br>`edge` | – | – |
| `void query(Aabb box, TerrainShape.TriangleVisitor visitor)` | – | `box`<br>`visitor` | – | – |

## `TriggerListener`

```text
interface TriggerListener
```

Empfänger der Trigger-Volume-Ereignisse eines `TriggerSystem` (`#3638`). Alle Methoden sind leer vorimplementiert; Implementierungen überschreiben nur, was sie brauchen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onTriggerEnter(RigidBody trigger, RigidBody other)` | Ein Körper betritt ein Trigger-Volume (erster Schritt der Überlappung). | `trigger`: Trigger-Körper<br>`other`: eintretender Körper | – | – |
| `void onTriggerStay(RigidBody trigger, RigidBody other)` | Ein Körper bleibt im Trigger-Volume (jeder weitere Schritt der Überlappung). | `trigger`: Trigger-Körper<br>`other`: verweilender Körper | – | – |
| `void onTriggerExit(RigidBody trigger, RigidBody other)` | Ein Körper verlässt das Trigger-Volume oder wurde samt Trigger/Körper entfernt (letztes Ereignis des Paars). | `trigger`: Trigger-Körper (möglicherweise bereits aus der Welt entfernt)<br>`other`: austretender Körper (möglicherweise bereits aus der Welt entfernt) | – | – |

## `TriggerSystem`

```text
final class TriggerSystem
```

Trigger-Volume-Lebenszyklus (`#3638`): erkennt Überlappungen von Körpern mit Trigger-Körpern und meldet `Enter → Stay* → Exit`. Trigger-Körper erzeugen im `PhysicsWorld#step(double)` keine Kontakte und lösen keine Impulse auf; sie werden hier ausschließlich geometrisch geprüft (Broadphase-Abfrage, danach exakter GJK-Test). Der Zustand liegt in zwei abwechselnd genutzten Mengen (Double-Buffer, nach Paarschlüssel sortiert, daher deterministische Ereignisreihenfolge): `update()` baut die aktuelle Menge auf und vergleicht sie mit der des Vorschritts. Paare nur im aktuellen Puffer feuern `Enter`, Paare in beiden `Stay`, Paare nur im Vorschritt `Exit`. Wird ein beteiligter Körper entfernt, fehlt das Paar im aktuellen Puffer und feuert genau einmal `Exit` — es bleiben keine hängenden `Stay`-Ereignisse. Trigger-Trigger-Paare werden nicht gemeldet. Aufruf nach jedem Physik-Schritt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerSystem(PhysicsWorld world, TriggerListener listener)` | Erzeugt das System. | `world`: Welt, deren Trigger-Körper überwacht werden<br>`listener`: Empfänger der Ereignisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int overlapCount()` | Anzahl der Paare, die im letzten `update()` überlappten. | – | Zahl der aktuell überlappenden Trigger-Paare | – |
| `void update()` | Ermittelt die Überlappungen und feuert die Ereignisse des Schritts (Exit, dann Enter/Stay je Paarschlüssel). | – | – | – |
