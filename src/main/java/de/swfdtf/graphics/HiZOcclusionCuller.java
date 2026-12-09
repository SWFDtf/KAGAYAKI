package de.swfdtf.graphics;

import de.swfdtf.graphics.HiZPyramid.Convention;
import de.swfdtf.graphics.ReversedZDepth.DepthBuffer;
import de.swfdtf.graphics.ReversedZDepth.DepthMode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Zweiphasiges Hi-Z-Occlusion-Culling für verdeckte 3D-Geometrie ({@code #1629}).
 *
 * <p>Je Frame:</p>
 * <ol>
 *   <li><b>Phase 1:</b> Jede Mesh-AABB wird gegen die Hi-Z-Pyramide des <em>Vorframes</em> (mit der View-Projektion des
 *       Vorframes) getestet; alle nicht verdeckten Objekte werden gezeichnet.</li>
 *   <li>Aus dem Tiefenpuffer dieser Objekte entsteht die aktuelle Hi-Z-Pyramide ({@link HiZPyramid}).</li>
 *   <li><b>Phase 2:</b> Die in Phase 1 aussortierten Objekte werden gegen die <em>aktuelle</em> Pyramide mit der
 *       aktuellen View-Projektion erneut getestet; neu enthüllte Nachzügler werden nachgezeichnet.</li>
 *   <li>Der finale Tiefenpuffer wird die Pyramide des nächsten Frames.</li>
 * </ol>
 *
 * <p>Der Test einer AABB ist konservativ (acht Ecken → Bildschirmrechteck, Mip-Ebene mit höchstens 2×2 überdeckten
 * Texeln, nächster Ecktiefenwert gegen den fernsten Pyramidenwert); Objekte am Nahclipping, außerhalb des
 * Tiefenbereichs oder ohne Verlauf gelten als sichtbar. Ein in Phase 2 verworfenes Objekt ist von der Geometrie
 * aus Phase 1 verdeckt und damit auch im vollständigen Bild unsichtbar — das Endbild ist identisch zum Zeichnen
 * aller Objekte, es gibt kein Popping. Im allerersten Frame (kein Verlauf) wird alles gezeichnet.</p>
 */
public final class HiZOcclusionCuller {

    /** Standard-Tiefenversatz (Fensterkoordinaten), um den Test gegen Rundungsfehler abzusichern. */
    public static final float DEFAULT_BIAS = 2.0e-6f;

    /**
     * Cullbares Objekt.
     *
     * @param id  Objekt-ID ({@code > 0})
     * @param min Weltraum-AABB-Minimum {@code (x, y, z)}
     * @param max Weltraum-AABB-Maximum {@code (x, y, z)}
     */
    public record Occludee(int id, float[] min, float[] max) {

        /**
         * Prüft die Eingaben.
         *
         * @param id  Objekt-ID
         * @param min Minimum
         * @param max Maximum
         */
        public Occludee {
            if (id <= 0 || min.length != 3 || max.length != 3) {
                throw new IllegalArgumentException("id > 0 sowie min/max mit je 3 Werten erwartet");
            }
        }
    }

    /** Zeichen-Rückruf des Renderers; ein Aufruf entspricht den Draw-Calls der übergebenen Objekte. */
    public interface Renderer {

        /** Beginnt einen Frame: leert Tiefe und Farbe. */
        void beginFrame();

        /**
         * Zeichnet Objekte in den aktuellen Tiefenpuffer.
         *
         * @param ids Objekt-IDs
         */
        void draw(int[] ids);

        /**
         * Liefert den aktuellen Tiefenpuffer (Zeile 0 zuerst, {@code width · height}).
         *
         * @return Tiefenwerte
         */
        float[] readDepth();
    }

    /**
     * Ergebnis eines Frames.
     *
     * @param total           Anzahl aller Objekte
     * @param phase1Drawn     in Phase 1 gezeichnete Objekte
     * @param phase2Drawn     in Phase 2 nachgezeichnete Objekte (Nachzügler)
     * @param culled          nicht gezeichnete (verdeckte) Objekte
     * @param drawnIds        alle gezeichneten Objekt-IDs in Zeichenreihenfolge
     * @param hadHistory      ob ein Vorframe-Hi-Z vorlag
     */
    public record FrameStats(int total, int phase1Drawn, int phase2Drawn, int culled, int[] drawnIds,
                             boolean hadHistory) {

        /**
         * Liefert die effektiven Draw-Calls.
         *
         * @return Phase 1 + Phase 2
         */
        public int effectiveDrawCalls() {
            return phase1Drawn + phase2Drawn;
        }

        /**
         * Liefert die Einsparung gegenüber dem Zeichnen aller Objekte.
         *
         * @return Anteil {@code 0..1}
         */
        public double drawCallReduction() {
            return total == 0 ? 0.0 : 1.0 - (double) effectiveDrawCalls() / total;
        }
    }

    private final int width;
    private final int height;
    private final Convention convention;
    private final float bias;
    private HiZPyramid history;
    private float[] historyViewProj;

    /**
     * Erzeugt einen Culler ohne Verlauf.
     *
     * @param width      Breite des Tiefenpuffers
     * @param height     Höhe des Tiefenpuffers
     * @param convention Tiefenkonvention (Reversed-Z empfohlen)
     */
    public HiZOcclusionCuller(int width, int height, Convention convention) {
        this(width, height, convention, DEFAULT_BIAS);
    }

    /**
     * Erzeugt einen Culler ohne Verlauf mit explizitem Tiefenversatz.
     *
     * @param width      Breite des Tiefenpuffers
     * @param height     Höhe des Tiefenpuffers
     * @param convention Tiefenkonvention
     * @param bias       Tiefenversatz in Fensterkoordinaten ({@code >= 0})
     */
    public HiZOcclusionCuller(int width, int height, Convention convention, float bias) {
        if (width < 1 || height < 1 || bias < 0.0f) {
            throw new IllegalArgumentException("ungültige Größe oder Bias");
        }
        this.width = width;
        this.height = height;
        this.convention = Objects.requireNonNull(convention, "convention");
        this.bias = bias;
    }

    /** Verwirft den Verlauf (z. B. nach Kameraschnitt); der nächste Frame zeichnet alles in Phase 1. */
    public void reset() {
        history = null;
        historyViewProj = null;
    }

    /**
     * Führt einen Frame aus.
     *
     * @param objects  alle cullbaren Objekte
     * @param viewProj View-Projektion des Frames (Spaltenhauptordnung, 16 Floats)
     * @param renderer Renderer
     * @return Statistik
     */
    public FrameStats frame(List<Occludee> objects, float[] viewProj, Renderer renderer) {
        Objects.requireNonNull(objects, "objects");
        Objects.requireNonNull(renderer, "renderer");
        boolean hadHistory = history != null;
        List<Occludee> phase1 = new ArrayList<>();
        List<Occludee> rejected = new ArrayList<>();
        for (Occludee o : objects) {
            if (hadHistory && isOccluded(history, historyViewProj, o)) {
                rejected.add(o);
            } else {
                phase1.add(o);
            }
        }
        renderer.beginFrame();
        List<Integer> drawn = new ArrayList<>();
        renderer.draw(ids(phase1));
        phase1.forEach(o -> drawn.add(o.id()));
        HiZPyramid fresh = HiZPyramid.build(renderer.readDepth(), width, height, convention);
        List<Occludee> phase2 = new ArrayList<>();
        for (Occludee o : rejected) {
            if (!isOccluded(fresh, viewProj, o)) {
                phase2.add(o);
            }
        }
        if (!phase2.isEmpty()) {
            renderer.draw(ids(phase2));
            phase2.forEach(o -> drawn.add(o.id()));
        }
        history = phase2.isEmpty() ? fresh : HiZPyramid.build(renderer.readDepth(), width, height, convention);
        historyViewProj = viewProj.clone();
        int total = objects.size();
        return new FrameStats(total, phase1.size(), phase2.size(), total - phase1.size() - phase2.size(),
                drawn.stream().mapToInt(Integer::intValue).toArray(), hadHistory);
    }

    private static int[] ids(List<Occludee> list) {
        int[] ids = new int[list.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = list.get(i).id();
        }
        return ids;
    }

    /**
     * Konservativer Verdeckungstest einer AABB gegen eine Hi-Z-Pyramide.
     *
     * @param pyramid  Pyramide (gleiche Konvention wie dieser Culler)
     * @param viewProj View-Projektion, mit der die Pyramide entstanden ist
     * @param object   Objekt
     * @return {@code true}, wenn die AABB garantiert vollständig verdeckt ist
     */
    public boolean isOccluded(HiZPyramid pyramid, float[] viewProj, Occludee object) {
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float nearest = convention == Convention.REVERSED_Z ? Float.NEGATIVE_INFINITY : Float.POSITIVE_INFINITY;
        for (int corner = 0; corner < 8; corner++) {
            float x = (corner & 1) == 0 ? object.min()[0] : object.max()[0];
            float y = (corner & 2) == 0 ? object.min()[1] : object.max()[1];
            float z = (corner & 4) == 0 ? object.min()[2] : object.max()[2];
            float cw = viewProj[3] * x + viewProj[7] * y + viewProj[11] * z + viewProj[15];
            if (cw <= 1.0e-6f) {
                return false; // schneidet die Kameraebene: nicht testbar -> sichtbar
            }
            float nx = (viewProj[0] * x + viewProj[4] * y + viewProj[8] * z + viewProj[12]) / cw;
            float ny = (viewProj[1] * x + viewProj[5] * y + viewProj[9] * z + viewProj[13]) / cw;
            float nz = (viewProj[2] * x + viewProj[6] * y + viewProj[10] * z + viewProj[14]) / cw;
            float wz = convention == Convention.REVERSED_Z ? nz : nz * 0.5f + 0.5f;
            if (wz < 0.0f || wz > 1.0f) {
                return false; // außerhalb des Tiefenbereichs: sichtbar
            }
            minX = Math.min(minX, (nx * 0.5f + 0.5f) * width);
            maxX = Math.max(maxX, (nx * 0.5f + 0.5f) * width);
            minY = Math.min(minY, (ny * 0.5f + 0.5f) * height);
            maxY = Math.max(maxY, (ny * 0.5f + 0.5f) * height);
            nearest = convention.nearer(nearest, wz);
        }
        if (maxX < 0.0f || maxY < 0.0f || minX >= width || minY >= height) {
            return false; // außerhalb des Bildes: Frustum-Culling ist nicht Sache dieses Tests
        }
        int x0 = Math.max(0, (int) Math.floor(minX));
        int y0 = Math.max(0, (int) Math.floor(minY));
        int x1 = Math.min(width - 1, (int) Math.floor(maxX));
        int y1 = Math.min(height - 1, (int) Math.floor(maxY));
        int level = 0;
        while (level < pyramid.levels() - 1
                && ((x1 >> level) - (x0 >> level) > 1 || (y1 >> level) - (y0 >> level) > 1)) {
            level++;
        }
        int w = pyramid.width(level);
        int h = pyramid.height(level);
        int tx0 = Math.min(x0 >> level, w - 1);
        int tx1 = Math.min(x1 >> level, w - 1);
        int ty0 = Math.min(y0 >> level, h - 1);
        int ty1 = Math.min(y1 >> level, h - 1);
        float far = pyramid.get(level, tx0, ty0);
        for (int ty = ty0; ty <= ty1; ty++) {
            for (int tx = tx0; tx <= tx1; tx++) {
                far = convention.farther(far, pyramid.get(level, tx, ty));
            }
        }
        float biased = convention == Convention.REVERSED_Z ? nearest + bias : nearest - bias;
        return convention.isBehind(biased, far);
    }

    /**
     * Software-Renderer (CPU, ohne GPU): rastert Objekt-AABBs (vor der Kamera) als je 12 Dreiecke in
     * einen {@link DepthBuffer} mit Objekt-IDs. Dient als Headless-Fallback und als Referenz für Tests.
     */
    public static final class SoftwareRenderer implements Renderer {

        private final DepthBuffer buffer;
        private final float[] viewProj;
        private final Map<Integer, Occludee> scene = new HashMap<>();

        /**
         * Erzeugt den Renderer.
         *
         * @param width    Breite
         * @param height   Höhe
         * @param mode     Tiefenmodus des Puffers
         * @param viewProj View-Projektion
         * @param scene    alle Objekte (Zugriff über die ID)
         */
        public SoftwareRenderer(int width, int height, DepthMode mode, float[] viewProj, List<Occludee> scene) {
            this.buffer = new DepthBuffer(width, height, mode);
            this.viewProj = viewProj.clone();
            for (Occludee o : scene) {
                this.scene.put(o.id(), o);
            }
        }

        @Override
        public void beginFrame() {
            buffer.clear();
        }

        @Override
        public void draw(int[] ids) {
            for (int id : ids) {
                drawBox(Objects.requireNonNull(scene.get(id), "unbekannte Objekt-ID " + id));
            }
        }

        private void drawBox(Occludee o) {
            float[][] c = new float[8][];
            for (int i = 0; i < 8; i++) {
                float x = (i & 1) == 0 ? o.min()[0] : o.max()[0];
                float y = (i & 2) == 0 ? o.min()[1] : o.max()[1];
                float z = (i & 4) == 0 ? o.min()[2] : o.max()[2];
                c[i] = new float[]{x, y, z};
            }
            int[][] quads = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
            for (int[] q : quads) {
                buffer.drawTriangle(viewProj, c[q[0]], c[q[1]], c[q[2]], o.id());
                buffer.drawTriangle(viewProj, c[q[0]], c[q[2]], c[q[3]], o.id());
            }
        }

        @Override
        public float[] readDepth() {
            float[] depth = new float[buffer.width() * buffer.height()];
            for (int y = 0; y < buffer.height(); y++) {
                for (int x = 0; x < buffer.width(); x++) {
                    depth[y * buffer.width() + x] = buffer.depth(x, y);
                }
            }
            return depth;
        }

        /**
         * Liefert die Objekt-ID eines Pixels des aktuellen Bildes.
         *
         * @param x Spalte
         * @param y Zeile
         * @return ID oder {@code 0}
         */
        public int id(int x, int y) {
            return buffer.id(x, y);
        }
    }
}
