package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Interior/Exterior-Portal-Graph ({@code #3826}): Räume ({@link WorldSpace}) als Knoten, bidirektionale
 * {@link WorldPortal}s als Kanten. Bietet übergangslosen Entity-Transfer ({@link #step(double)}) und rekursive
 * Portal-Sichtbarkeit mit verengten Sichtvolumina und Stencil-Referenzen ({@link #visibleSpaces}).
 *
 * <p>Nicht thread-sicher; wird vom Simulations-Hauptthread fortgeschrieben.</p>
 */
public final class PortalGraph {

    /** Größte zulässige Rekursionstiefe (8-Bit-Stencil). */
    public static final int MAX_STENCIL_VIEWS = 255;

    private final List<WorldSpace> spaces = new ArrayList<>();
    private final List<WorldPortal> portals = new ArrayList<>();
    private final List<List<WorldPortal>> portalsBySpace = new ArrayList<>();
    private final Map<Long, PortalTraveler> travelers = new LinkedHashMap<>();

    /**
     * Erzeugt einen leeren Graphen.
     */
    public PortalGraph() {
    }

    /**
     * Legt einen Raum an.
     *
     * @param name Name
     * @param kind Art
     * @return neuer Raum
     */
    public WorldSpace addSpace(String name, WorldSpace.Kind kind) {
        WorldSpace s = new WorldSpace(spaces.size(), name, kind);
        spaces.add(s);
        portalsBySpace.add(new ArrayList<>());
        return s;
    }

    /**
     * Verbindet zwei Räume über ein rechteckiges Portal.
     *
     * @param spaceA     Raum A (eigene Welt auf der Vorderseite, meist die Außenwelt)
     * @param centerA    Mittelpunkt in Koordinaten von A
     * @param spaceB     Raum B (eigene Welt auf der Rückseite, meist das Interior)
     * @param centerB    Mittelpunkt in Koordinaten von B
     * @param normal     Normale der Vorderseite
     * @param up         Oben-Richtung der Öffnung
     * @param halfWidth  halbe Breite
     * @param halfHeight halbe Höhe
     * @return neues Portal
     */
    public WorldPortal link(WorldSpace spaceA, Vec3 centerA, WorldSpace spaceB, Vec3 centerB, Vec3 normal, Vec3 up,
                            double halfWidth, double halfHeight) {
        checkSpace(spaceA);
        checkSpace(spaceB);
        WorldPortal p = new WorldPortal(portals.size(), spaceA, centerA, spaceB, centerB, normal, up, halfWidth,
                halfHeight);
        portals.add(p);
        portalsBySpace.get(spaceA.id()).add(p);
        portalsBySpace.get(spaceB.id()).add(p);
        return p;
    }

    private void checkSpace(WorldSpace s) {
        Objects.requireNonNull(s, "space");
        if (s.id() >= spaces.size() || !spaces.get(s.id()).equals(s)) {
            throw new IllegalArgumentException("Raum gehört nicht zu diesem Graphen: " + s.name());
        }
    }

    /**
     * Alle Räume.
     *
     * @return unveränderliche Liste
     */
    public List<WorldSpace> spaces() {
        return Collections.unmodifiableList(spaces);
    }

    /**
     * Alle Portale eines Raums.
     *
     * @param space Raum
     * @return unveränderliche Liste
     */
    public List<WorldPortal> portalsOf(WorldSpace space) {
        checkSpace(space);
        return Collections.unmodifiableList(portalsBySpace.get(space.id()));
    }

    /**
     * Fügt eine bewegte Entity hinzu.
     *
     * @param entityId eindeutige ID
     * @param space    Startraum
     * @param position Position im Startraum
     * @param velocity Geschwindigkeit
     * @return Entity
     * @throws IllegalArgumentException bei doppelter ID
     */
    public PortalTraveler spawn(long entityId, WorldSpace space, Vec3 position, Vec3 velocity) {
        checkSpace(space);
        if (travelers.containsKey(entityId)) {
            throw new IllegalArgumentException("Entity existiert bereits: " + entityId);
        }
        PortalTraveler t = new PortalTraveler(entityId, space, position, velocity);
        travelers.put(entityId, t);
        return t;
    }

    /**
     * Entity über ihre ID.
     *
     * @param entityId ID
     * @return Entity oder {@code null}
     */
    public PortalTraveler traveler(long entityId) {
        return travelers.get(entityId);
    }

    /**
     * Entities in einem Raum (in Spawn-Reihenfolge).
     *
     * @param space Raum
     * @return neue Liste
     */
    public List<PortalTraveler> travelersIn(WorldSpace space) {
        List<PortalTraveler> out = new ArrayList<>();
        for (PortalTraveler t : travelers.values()) {
            if (t.space().equals(space)) {
                out.add(t);
            }
        }
        return out;
    }

    /**
     * Integriert alle Entities um {@code dt} und transferiert jede, deren Bewegungssegment ein Portal ihres Raums
     * durch die Öffnung kreuzt, in den Zielraum (höchstens ein Transfer pro Entity und Schritt).
     *
     * @param dt Zeitschritt in Sekunden
     * @return Anzahl der Transfers
     */
    public int step(double dt) {
        int transfers = 0;
        for (PortalTraveler t : travelers.values()) {
            Vec3 from = t.position();
            Vec3 to = from.addScaled(t.velocity(), dt);
            WorldPortal crossed = null;
            for (WorldPortal p : portalsBySpace.get(t.space().id())) {
                if (p.crossedBy(t.space(), from, to)) {
                    crossed = p;
                    break;
                }
            }
            if (crossed == null) {
                t.moveTo(to);
            } else {
                WorldSpace target = crossed.other(t.space());
                t.transfer(target, to.add(crossed.offsetFrom(t.space())));
                transfers++;
            }
        }
        return transfers;
    }

    /**
     * Ermittelt rekursiv alle durch Portale sichtbaren Räume. Ein Portal wird nur betrachtet, wenn das Auge auf der
     * eigenen Seite des Raums liegt und das (gegen das aktuelle Sichtvolumen geclippte) Öffnungspolygon nicht leer
     * ist; das Sichtvolumen wird dann auf dieses Polygon verengt und in den Zielraum verschoben.
     *
     * @param cameraSpace Raum der Kamera
     * @param eye         Kameraposition in {@code cameraSpace}
     * @param frustum     Kamera-Sichtvolumen in {@code cameraSpace}
     * @param maxDepth    maximale Portaltiefe ({@code >= 0})
     * @return Renderplan, Wurzel zuerst, Tiefensuche in Portalreihenfolge
     */
    public List<PortalView> visibleSpaces(WorldSpace cameraSpace, Vec3 eye, PortalFrustum frustum, int maxDepth) {
        checkSpace(cameraSpace);
        if (maxDepth < 0) {
            throw new IllegalArgumentException("maxDepth < 0");
        }
        List<PortalView> views = new ArrayList<>();
        collect(cameraSpace, eye, frustum, List.of(), List.of(), -1, 0, maxDepth, views);
        return views;
    }

    private void collect(WorldSpace space, Vec3 eye, PortalFrustum frustum, List<Vec3> clip, List<Integer> path,
                         int cameFrom, int depth, int maxDepth, List<PortalView> views) {
        if (views.size() > MAX_STENCIL_VIEWS) {
            return;
        }
        views.add(new PortalView(space, depth, views.size(), eye, frustum, clip, path));
        if (depth == maxDepth) {
            return;
        }
        for (WorldPortal p : portalsBySpace.get(space.id())) {
            if (p.id() == cameFrom || !(p.sideDistance(space, eye) > 0.0)) {
                continue;
            }
            List<Vec3> visible = frustum.clip(p.corners(space));
            if (visible.isEmpty()) {
                continue;
            }
            Vec3 c = p.center(space);
            Vec3 inward = p.spaceA().equals(space) ? p.normal().negate() : p.normal();
            PortalFrustum narrowed = PortalFrustum.throughPolygon(eye, visible, PortalFrustum.Plane.through(inward,
                    c));
            Vec3 offset = p.offsetFrom(space);
            List<Vec3> movedClip = new ArrayList<>(visible.size());
            for (Vec3 v : visible) {
                movedClip.add(v.add(offset));
            }
            List<Integer> nextPath = new ArrayList<>(path);
            nextPath.add(p.id());
            collect(p.other(space), eye.add(offset), narrowed.translated(offset), movedClip, nextPath, p.id(),
                    depth + 1, maxDepth, views);
        }
    }
}
