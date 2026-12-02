package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Portal-basierter Raum- und Schallausbreitungs-Graph ({@code #2031}).
 *
 * <p>Räume ({@link AudioRoom}) sind achsenparallele Volumes, Portale ({@link AudioPortal}, z. B. Türen) verbinden je
 * zwei Räume. Zwischen Quelle, Hörer und den Portalen eines Raums bestehen geradlinige Kanten (Räume gelten als
 * konvex); das Gewicht ist die euklidische Länge. {@link #findPath} sucht per Dijkstra den kürzesten akustischen
 * Ausbreitungspfad und liefert neben der Pfadlänge eine <em>virtuelle Quellposition</em>: Sie liegt in Richtung des
 * letzten Portals vor dem Hörer, im Abstand der gesamten Pfadlänge. Wird diese Position an
 * {@code AudioEngine.computeSpatialPan} bzw. 3D-Panning gegeben, wandert der Schall zur offenen Tür, statt durch
 * massive Wände zu panen. Geschlossene Portale ({@link #setPortalOpen}) sperren den Pfad.</p>
 */
public final class AudioRoomGraph {

    /** Mindestabstand, ab dem ein Wegpunkt als Richtungsgeber taugt. */
    private static final double MIN_DIRECTION_DISTANCE = 1.0e-4;

    /**
     * Raum-Volume.
     *
     * @param id  Raumname
     * @param min Minimalecke
     * @param max Maximalecke
     */
    public record AudioRoom(String id, Vector3fc min, Vector3fc max) {

        /**
         * Validiert und kopiert die Ecken.
         */
        public AudioRoom {
            Objects.requireNonNull(id, "id must not be null");
            min = new Vector3f(min);
            max = new Vector3f(max);
        }

        /**
         * Prüft, ob ein Punkt im Raum liegt (Ränder inklusive).
         *
         * @param p Punkt
         * @return {@code true} wenn enthalten
         */
        public boolean contains(Vector3fc p) {
            return p.x() >= min.x() && p.x() <= max.x()
                    && p.y() >= min.y() && p.y() <= max.y()
                    && p.z() >= min.z() && p.z() <= max.z();
        }

        /**
         * Volumen des Raums.
         *
         * @return Kubikmeter
         */
        public double volume() {
            return (double) (max.x() - min.x()) * (max.y() - min.y()) * (max.z() - min.z());
        }
    }

    /**
     * Portal (Tür, Durchgang) zwischen zwei Räumen.
     *
     * @param id       Portalname
     * @param roomA    erster Raum
     * @param roomB    zweiter Raum
     * @param position Mittelpunkt der Öffnung
     */
    public record AudioPortal(String id, String roomA, String roomB, Vector3fc position) {

        /**
         * Validiert und kopiert die Position.
         */
        public AudioPortal {
            Objects.requireNonNull(id, "id must not be null");
            Objects.requireNonNull(roomA, "roomA must not be null");
            Objects.requireNonNull(roomB, "roomB must not be null");
            position = new Vector3f(position);
        }
    }

    /**
     * Ergebnis einer Pfadsuche.
     *
     * @param reachable             ob ein offener Pfad existiert
     * @param length                Pfadlänge in Metern ({@code Infinity} wenn nicht erreichbar)
     * @param waypoints             Quelle, durchlaufene Portale, Hörer (leer wenn nicht erreichbar)
     * @param portalIds             durchlaufene Portale in Reihenfolge Quelle → Hörer
     * @param virtualSourcePosition Position, aus der der Hörer den Schall wahrzunehmen hat (bei nicht
     *                              erreichbar: die echte Quellposition)
     */
    public record PropagationPath(boolean reachable, double length, List<Vector3fc> waypoints,
                                  List<String> portalIds, Vector3fc virtualSourcePosition) {
    }

    private final Map<String, AudioRoom> rooms = new LinkedHashMap<>();
    private final Map<String, AudioPortal> portals = new LinkedHashMap<>();
    private final Map<String, Boolean> open = new LinkedHashMap<>();

    /**
     * Erzeugt einen leeren Graphen.
     */
    public AudioRoomGraph() {
    }

    /**
     * Registriert einen Raum.
     *
     * @param room Raum
     */
    public void addRoom(AudioRoom room) {
        rooms.put(room.id(), room);
    }

    /**
     * Registriert ein Portal (zunächst offen).
     *
     * @param portal Portal
     * @throws IllegalArgumentException wenn ein verbundener Raum unbekannt ist
     */
    public void addPortal(AudioPortal portal) {
        if (!rooms.containsKey(portal.roomA()) || !rooms.containsKey(portal.roomB())) {
            throw new IllegalArgumentException("portal " + portal.id() + " references unknown room");
        }
        portals.put(portal.id(), portal);
        open.put(portal.id(), Boolean.TRUE);
    }

    /**
     * Öffnet oder schließt ein Portal.
     *
     * @param portalId Portalname
     * @param isOpen   {@code true} = offen
     */
    public void setPortalOpen(String portalId, boolean isOpen) {
        if (!portals.containsKey(portalId)) {
            throw new IllegalArgumentException("unknown portal " + portalId);
        }
        open.put(portalId, isOpen);
    }

    /**
     * Zustand eines Portals.
     *
     * @param portalId Portalname
     * @return {@code true} wenn offen
     */
    public boolean isPortalOpen(String portalId) {
        return Boolean.TRUE.equals(open.get(portalId));
    }

    /**
     * Findet den kleinsten Raum, der einen Punkt enthält.
     *
     * @param p Punkt
     * @return Raum-ID oder {@code null}
     */
    public String roomAt(Vector3fc p) {
        AudioRoom best = null;
        for (AudioRoom r : rooms.values()) {
            if (r.contains(p) && (best == null || r.volume() < best.volume())) {
                best = r;
            }
        }
        return best == null ? null : best.id();
    }

    /**
     * Sucht den kürzesten akustischen Ausbreitungspfad per Dijkstra.
     *
     * @param source   Quellposition
     * @param listener Hörerposition
     * @return Pfad; nicht erreichbar, wenn ein Punkt in keinem Raum liegt oder alle Verbindungen geschlossen sind
     */
    public PropagationPath findPath(Vector3fc source, Vector3fc listener) {
        String srcRoom = roomAt(source);
        String lisRoom = roomAt(listener);
        Vector3f srcCopy = new Vector3f(source);
        if (srcRoom == null || lisRoom == null) {
            return unreachable(srcCopy);
        }
        // Knoten: 0 = Quelle, 1 = Hörer, 2.. = offene Portale
        List<Vector3fc> pos = new ArrayList<>();
        List<List<String>> nodeRooms = new ArrayList<>();
        List<String> nodePortal = new ArrayList<>();
        pos.add(new Vector3f(source));
        nodeRooms.add(List.of(srcRoom));
        nodePortal.add(null);
        pos.add(new Vector3f(listener));
        nodeRooms.add(List.of(lisRoom));
        nodePortal.add(null);
        for (AudioPortal p : portals.values()) {
            if (isPortalOpen(p.id())) {
                pos.add(p.position());
                nodeRooms.add(List.of(p.roomA(), p.roomB()));
                nodePortal.add(p.id());
            }
        }
        int n = pos.size();
        double[] dist = new double[n];
        int[] prev = new int[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(prev, -1);
        dist[0] = 0.0;
        PriorityQueue<double[]> queue = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        queue.add(new double[] {0.0, 0});
        boolean[] done = new boolean[n];
        while (!queue.isEmpty()) {
            double[] top = queue.poll();
            int u = (int) top[1];
            if (done[u]) {
                continue;
            }
            done[u] = true;
            if (u == 1) {
                break;
            }
            for (int v = 0; v < n; v++) {
                if (done[v] || v == u || Collections.disjoint(nodeRooms.get(u), nodeRooms.get(v))) {
                    continue;
                }
                double d = dist[u] + pos.get(u).distance(pos.get(v));
                if (d < dist[v]) {
                    dist[v] = d;
                    prev[v] = u;
                    queue.add(new double[] {d, v});
                }
            }
        }
        if (Double.isInfinite(dist[1])) {
            return unreachable(srcCopy);
        }
        List<Vector3fc> waypoints = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int at = 1; at != -1; at = prev[at]) {
            waypoints.add(pos.get(at));
            if (nodePortal.get(at) != null) {
                ids.add(nodePortal.get(at));
            }
        }
        Collections.reverse(waypoints);
        Collections.reverse(ids);
        Vector3f virtual = virtualPosition(waypoints, listener, dist[1]);
        return new PropagationPath(true, dist[1], List.copyOf(waypoints), List.copyOf(ids), virtual);
    }

    private static Vector3f virtualPosition(List<Vector3fc> waypoints, Vector3fc listener, double length) {
        for (int i = waypoints.size() - 2; i >= 0; i--) {
            Vector3f dir = new Vector3f(waypoints.get(i)).sub(listener);
            if (dir.length() > MIN_DIRECTION_DISTANCE) {
                return dir.normalize().mul((float) length).add(listener);
            }
        }
        return new Vector3f(listener);
    }

    private static PropagationPath unreachable(Vector3f source) {
        return new PropagationPath(false, Double.POSITIVE_INFINITY, List.of(), List.of(), source);
    }
}
