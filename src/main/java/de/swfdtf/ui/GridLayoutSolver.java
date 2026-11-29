package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

/**
 * Zweidimensionale CSS-Grid-Layout-Engine ({@code #1823}) nach CSS Grid Layout Level 1 (vereinfachter
 * Track-Sizing-Algorithmus, Kapitel 11/12).
 *
 * <p>Unterstützt explizite Tracks ({@code px}, {@code %}, {@code fr}, {@code auto}, {@code minmax()},
 * {@code repeat(n, …)}, {@code repeat(auto-fill, …)}), implizite Tracks ({@code grid-auto-rows}/
 * {@code grid-auto-columns}), {@code grid-template-areas}, Linien-Platzierung mit {@code span}
 * ({@code grid-column}/{@code grid-row}) und dünn besetzte zeilenweise Auto-Platzierung. Spalten werden vor den
 * Zeilen dimensioniert, damit Elemente mit breitenabhängiger Höhe ({@link Item#heightForWidth}) im zweiten Schritt
 * korrekt gemessen werden. Elemente werden in ihren Grid-Bereich gestreckt ({@code stretch}).</p>
 *
 * <p>Vereinfachungen gegenüber der Spezifikation: {@code min-content}/{@code max-content} werden wie {@code auto}
 * behandelt, keine benannten Linien, kein {@code dense}-Packing, keine Ausrichtung außer {@code stretch}/
 * {@code start}.</p>
 */
public final class GridLayoutSolver {

    /** Art einer Track-Grenze. */
    public enum Kind {
        /** Feste Länge in Pixeln. */
        FIXED,
        /** Prozent der Containergröße (nur bei definiter Größe, sonst {@code auto}). */
        PERCENT,
        /** Inhaltsbasiert. */
        AUTO,
        /** Flexibler Anteil ({@code fr}, nur als Maximum). */
        FLEX
    }

    /**
     * Track-Größenfunktion {@code minmax(min, max)}.
     *
     * @param minKind  Art der Untergrenze
     * @param minValue Wert der Untergrenze
     * @param maxKind  Art der Obergrenze
     * @param maxValue Wert der Obergrenze
     */
    public record Track(Kind minKind, float minValue, Kind maxKind, float maxValue) {
        /** Validiert die Grenzen ({@code fr} ist als Untergrenze unzulässig und wird zu {@code auto}). */
        public Track {
            Objects.requireNonNull(minKind, "minKind");
            Objects.requireNonNull(maxKind, "maxKind");
            if (minKind == Kind.FLEX) {
                minKind = Kind.AUTO;
                minValue = 0.0f;
            }
        }

        /**
         * Feste Pixelgröße.
         *
         * @param px Pixel
         * @return Track
         */
        public static Track px(float px) {
            return new Track(Kind.FIXED, px, Kind.FIXED, px);
        }

        /**
         * Flexibler Track {@code n fr} (= {@code minmax(auto, n fr)}).
         *
         * @param fr Anteil
         * @return Track
         */
        public static Track fr(float fr) {
            return new Track(Kind.AUTO, 0.0f, Kind.FLEX, fr);
        }

        /**
         * Inhaltsbasierter Track {@code auto}.
         *
         * @return Track
         */
        public static Track auto() {
            return new Track(Kind.AUTO, 0.0f, Kind.AUTO, 0.0f);
        }

        /**
         * {@code minmax(min, max)} aus zwei einfachen Tracks (es zählt jeweils deren Unter- bzw. Obergrenze).
         *
         * @param min Track für die Untergrenze
         * @param max Track für die Obergrenze
         * @return Track
         */
        public static Track minmax(Track min, Track max) {
            return new Track(min.minKind, min.minValue, max.maxKind, max.maxValue);
        }
    }

    /**
     * Unveränderliche Track-Liste mit optionalem {@code repeat(auto-fill, …)}-Block.
     *
     * @param before   Tracks vor dem Auto-Fill-Block
     * @param autoFill wiederholter Block (leer = keiner)
     * @param after    Tracks nach dem Auto-Fill-Block
     */
    public record TrackList(List<Track> before, List<Track> autoFill, List<Track> after) {
        /** Kopiert die Listen defensiv. */
        public TrackList {
            before = List.copyOf(before);
            autoFill = List.copyOf(autoFill);
            after = List.copyOf(after);
        }

        /**
         * Liste ohne Auto-Fill.
         *
         * @param tracks Tracks
         * @return Track-Liste
         */
        public static TrackList of(Track... tracks) {
            return new TrackList(List.of(tracks), List.of(), List.of());
        }

        /**
         * Expandiert die Liste für eine Containergröße.
         *
         * @param available definite Größe oder {@code NaN}
         * @param gap       Abstand zwischen Tracks
         * @return explizite Tracks
         */
        public List<Track> expand(float available, float gap) {
            List<Track> out = new ArrayList<>(before);
            if (!autoFill.isEmpty()) {
                int repetitions = 1;
                if (!Float.isNaN(available)) {
                    float fixed = 0.0f;
                    for (Track t : before) {
                        fixed += fixedSize(t, available) + gap;
                    }
                    for (Track t : after) {
                        fixed += fixedSize(t, available) + gap;
                    }
                    float repSize = 0.0f;
                    for (Track t : autoFill) {
                        repSize += fixedSize(t, available);
                    }
                    repSize += gap * autoFill.size();
                    if (repSize > 0.0f) {
                        repetitions = Math.max(1, (int) Math.floor((available - fixed + gap) / repSize + 1.0e-4));
                    }
                }
                for (int r = 0; r < repetitions; r++) {
                    out.addAll(autoFill);
                }
            }
            out.addAll(after);
            return out;
        }

        private static float fixedSize(Track t, float available) {
            float max = resolveLength(t.maxKind, t.maxValue, available);
            float min = resolveLength(t.minKind, t.minValue, available);
            if (!Float.isNaN(max) && t.maxKind != Kind.FLEX) {
                return Math.max(Float.isNaN(min) ? 0.0f : min, max);
            }
            return Float.isNaN(min) ? 0.0f : min;
        }
    }

    /**
     * Benannter Grid-Bereich (0-basierte, exklusive Enden).
     *
     * @param rowStart Startzeile
     * @param colStart Startspalte
     * @param rowEnd   Endzeile (exklusiv)
     * @param colEnd   Endspalte (exklusiv)
     */
    public record Area(int rowStart, int colStart, int rowEnd, int colEnd) {
    }

    /** Veränderbarer Grid-Container-Stil. */
    public static final class Template {
        private TrackList columns = TrackList.of();
        private TrackList rows = TrackList.of();
        private Map<String, Area> areas = Map.of();
        private int areaRows;
        private int areaCols;
        private Track autoColumns = Track.auto();
        private Track autoRows = Track.auto();
        private float rowGap;
        private float columnGap;

        /** Erzeugt eine leere Vorlage. */
        public Template() {
        }

        /**
         * Setzt {@code grid-template-columns}.
         *
         * @param css Track-Liste in CSS-Syntax
         * @return diese Vorlage
         */
        public Template columns(String css) {
            this.columns = parseTrackList(css);
            return this;
        }

        /**
         * Setzt {@code grid-template-rows}.
         *
         * @param css Track-Liste in CSS-Syntax
         * @return diese Vorlage
         */
        public Template rows(String css) {
            this.rows = parseTrackList(css);
            return this;
        }

        /**
         * Setzt {@code grid-template-areas}.
         *
         * @param rowStrings je Zeile ein String mit durch Leerzeichen getrennten Namen ({@code .} = leer)
         * @return diese Vorlage
         * @throws IllegalArgumentException bei ungleichen Zeilenlängen oder nicht rechteckigen Bereichen
         */
        public Template areas(String... rowStrings) {
            List<String[]> cells = new ArrayList<>();
            for (String r : rowStrings) {
                String trimmed = r.trim();
                if (!trimmed.isEmpty()) {
                    cells.add(trimmed.split("\\s+"));
                }
            }
            Map<String, int[]> bounds = new LinkedHashMap<>();
            int cols = cells.isEmpty() ? 0 : cells.get(0).length;
            for (int r = 0; r < cells.size(); r++) {
                String[] row = cells.get(r);
                if (row.length != cols) {
                    throw new IllegalArgumentException(
                            "grid-template-areas: ungleiche Spaltenzahl in Zeile " + (r + 1));
                }
                for (int c = 0; c < cols; c++) {
                    String name = row[c];
                    if (name.chars().allMatch(ch -> ch == '.')) {
                        continue;
                    }
                    int[] b = bounds.computeIfAbsent(name, ignored -> new int[] {
                        Integer.MAX_VALUE, Integer.MAX_VALUE, -1, -1
                    });
                    b[0] = Math.min(b[0], r);
                    b[1] = Math.min(b[1], c);
                    b[2] = Math.max(b[2], r + 1);
                    b[3] = Math.max(b[3], c + 1);
                }
            }
            Map<String, Area> result = new LinkedHashMap<>();
            for (Map.Entry<String, int[]> e : bounds.entrySet()) {
                int[] b = e.getValue();
                for (int r = b[0]; r < b[2]; r++) {
                    for (int c = b[1]; c < b[3]; c++) {
                        if (!cells.get(r)[c].equals(e.getKey())) {
                            throw new IllegalArgumentException(
                                    "grid-template-areas: Bereich '" + e.getKey() + "' ist nicht rechteckig");
                        }
                    }
                }
                result.put(e.getKey(), new Area(b[0], b[1], b[2], b[3]));
            }
            this.areas = Map.copyOf(result);
            this.areaRows = cells.size();
            this.areaCols = cols;
            return this;
        }

        /**
         * Setzt {@code grid-auto-columns}/{@code grid-auto-rows}.
         *
         * @param autoCols CSS-Track für implizite Spalten
         * @param autoRowsCss CSS-Track für implizite Zeilen
         * @return diese Vorlage
         */
        public Template autoTracks(String autoCols, String autoRowsCss) {
            this.autoColumns = parseSingleTrack(autoCols);
            this.autoRows = parseSingleTrack(autoRowsCss);
            return this;
        }

        /**
         * Setzt {@code row-gap} und {@code column-gap}.
         *
         * @param row    Zeilenabstand
         * @param column Spaltenabstand
         * @return diese Vorlage
         */
        public Template gap(float row, float column) {
            this.rowGap = row;
            this.columnGap = column;
            return this;
        }

        /**
         * Liefert die benannten Bereiche.
         *
         * @return Name → Bereich
         */
        public Map<String, Area> namedAreas() {
            return areas;
        }
    }

    /** Veränderbares Grid-Element. */
    public static final class Item {
        private String area;
        private int colStart;
        private int colSpan = 1;
        private int rowStart;
        private int rowSpan = 1;
        private float contentWidth;
        private float contentHeight;
        private DoubleUnaryOperator heightForWidth;

        /** Erzeugt ein auto-platziertes Element ohne Inhaltsgröße. */
        public Item() {
        }

        /**
         * Platziert das Element in einem benannten Bereich ({@code grid-area}).
         *
         * @param name Bereichsname
         * @return dieses Element
         */
        public Item area(String name) {
            this.area = name;
            return this;
        }

        /**
         * Setzt {@code grid-column} in CSS-Syntax ({@code "2"}, {@code "1 / 3"}, {@code "1 / span 2"},
         * {@code "span 2"}).
         *
         * @param css Platzierung
         * @return dieses Element
         */
        public Item column(String css) {
            int[] p = parsePlacement(css);
            this.colStart = p[0];
            this.colSpan = p[1];
            return this;
        }

        /**
         * Setzt {@code grid-row} in CSS-Syntax.
         *
         * @param css Platzierung
         * @return dieses Element
         */
        public Item row(String css) {
            int[] p = parsePlacement(css);
            this.rowStart = p[0];
            this.rowSpan = p[1];
            return this;
        }

        /**
         * Setzt die Inhaltsgröße (Beitrag zu {@code auto}-Tracks).
         *
         * @param w Breite
         * @param h Höhe
         * @return dieses Element
         */
        public Item content(float w, float h) {
            this.contentWidth = Math.max(0.0f, w);
            this.contentHeight = Math.max(0.0f, h);
            return this;
        }

        /**
         * Setzt eine breitenabhängige Inhaltshöhe (z. B. umbrechender Text).
         *
         * @param function Breite des Grid-Bereichs → Höhe
         * @return dieses Element
         */
        public Item heightForWidth(DoubleUnaryOperator function) {
            this.heightForWidth = function;
            return this;
        }
    }

    /**
     * Ergebnis eines Layout-Laufs.
     *
     * @param width        Containerbreite
     * @param height       Containerhöhe
     * @param columnSizes  Spaltenbreiten
     * @param rowSizes     Zeilenhöhen
     * @param items        Bereich je Element (Eingabereihenfolge), relativ zum Container
     */
    public record Result(float width, float height, float[] columnSizes, float[] rowSizes, List<Rect2f> items) {
        /** Kopiert die Daten defensiv. */
        public Result {
            columnSizes = columnSizes.clone();
            rowSizes = rowSizes.clone();
            items = List.copyOf(items);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Result r
                    && Float.compare(width, r.width) == 0
                    && Float.compare(height, r.height) == 0
                    && Arrays.equals(columnSizes, r.columnSizes)
                    && Arrays.equals(rowSizes, r.rowSizes)
                    && items.equals(r.items);
        }

        @Override
        public int hashCode() {
            return Objects.hash(width, height, Arrays.hashCode(columnSizes), Arrays.hashCode(rowSizes), items);
        }

        @Override
        public String toString() {
            return "Result[" + width + "x" + height + ", cols=" + Arrays.toString(columnSizes)
                    + ", rows=" + Arrays.toString(rowSizes) + ", items=" + items + "]";
        }
    }

    private static final float EPSILON = 1.0e-4f;

    /** Erzeugt einen zustandslosen Solver. */
    public GridLayoutSolver() {
    }

    /**
     * Berechnet das Layout.
     *
     * @param template Vorlage
     * @param width    Containerbreite (definit)
     * @param height   Containerhöhe oder {@code NaN} für {@code auto}
     * @param items    Elemente
     * @return Track-Größen und Element-Bereiche
     */
    public Result solve(Template template, float width, float height, List<Item> items) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(items, "items");
        List<Track> cols = new ArrayList<>(template.columns.expand(width, template.columnGap));
        List<Track> rows = new ArrayList<>(template.rows.expand(height, template.rowGap));
        while (cols.size() < template.areaCols) {
            cols.add(template.autoColumns);
        }
        while (rows.size() < template.areaRows) {
            rows.add(template.autoRows);
        }
        if (cols.isEmpty()) {
            cols.add(template.autoColumns);
        }

        int n = items.size();
        int[] rs = new int[n];
        int[] re = new int[n];
        int[] cs = new int[n];
        int[] ce = new int[n];
        place(template, items, cols, rows, rs, re, cs, ce);

        float[] colSizes = sizeTracks(cols, width, template.columnGap, n, cs, ce, i -> items.get(i).contentWidth);
        float[] colOffsets = offsets(colSizes, template.columnGap);
        float[] rowSizes = sizeTracks(rows, height, template.rowGap, n, rs, re, i -> {
            Item it = items.get(i);
            if (it.heightForWidth != null) {
                float w = span(colOffsets, colSizes, cs[i], ce[i]);
                return (float) it.heightForWidth.applyAsDouble(w);
            }
            return it.contentHeight;
        });
        float[] rowOffsets = offsets(rowSizes, template.rowGap);

        List<Rect2f> rects = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            rects.add(new Rect2f(
                    colOffsets[cs[i]], rowOffsets[rs[i]],
                    span(colOffsets, colSizes, cs[i], ce[i]),
                    span(rowOffsets, rowSizes, rs[i], re[i])
            ));
        }
        float usedW = total(colSizes, template.columnGap);
        float usedH = total(rowSizes, template.rowGap);
        return new Result(
                Float.isNaN(width) ? usedW : width,
                Float.isNaN(height) ? usedH : height,
                colSizes, rowSizes, rects
        );
    }

    @FunctionalInterface
    private interface Contribution {
        float of(int item);
    }

    private static void place(
            Template template, List<Item> items, List<Track> cols, List<Track> rows,
            int[] rs, int[] re, int[] cs, int[] ce
    ) {
        int n = items.size();
        boolean[] placed = new boolean[n];
        List<boolean[]> occupied = new ArrayList<>();
        // 1. Bereiche und vollständig definierte Positionen.
        for (int i = 0; i < n; i++) {
            Item it = items.get(i);
            if (it.area != null) {
                Area a = template.areas.get(it.area);
                if (a == null) {
                    throw new IllegalArgumentException("Unbekannter grid-area-Name: " + it.area);
                }
                rs[i] = a.rowStart();
                re[i] = a.rowEnd();
                cs[i] = a.colStart();
                ce[i] = a.colEnd();
                placed[i] = true;
            } else if (it.rowStart > 0 && it.colStart > 0) {
                rs[i] = it.rowStart - 1;
                re[i] = rs[i] + it.rowSpan;
                cs[i] = it.colStart - 1;
                ce[i] = cs[i] + it.colSpan;
                placed[i] = true;
            }
            if (placed[i]) {
                ensureTracks(template, cols, rows, re[i], ce[i]);
                mark(occupied, rs[i], re[i], cs[i], ce[i], cols.size());
            }
        }
        // 2. Definierte Zeile, automatische Spalte.
        for (int i = 0; i < n; i++) {
            Item it = items.get(i);
            if (placed[i] || it.rowStart <= 0) {
                continue;
            }
            int r = it.rowStart - 1;
            int span = Math.min(it.colSpan, Math.max(1, cols.size()));
            int c = 0;
            while (!free(occupied, r, r + it.rowSpan, c, c + span)) {
                c++;
            }
            rs[i] = r;
            re[i] = r + it.rowSpan;
            cs[i] = c;
            ce[i] = c + span;
            placed[i] = true;
            ensureTracks(template, cols, rows, re[i], ce[i]);
            mark(occupied, rs[i], re[i], cs[i], ce[i], cols.size());
        }
        // 3. Auto-Platzierung (zeilenweise, dünn besetzt).
        int cursorRow = 0;
        int cursorCol = 0;
        for (int i = 0; i < n; i++) {
            if (placed[i]) {
                continue;
            }
            Item it = items.get(i);
            int colCount = cols.size();
            if (it.colStart > 0) {
                int c = it.colStart - 1;
                int r = cursorRow;
                while (!free(occupied, r, r + it.rowSpan, c, c + it.colSpan)) {
                    r++;
                }
                rs[i] = r;
                cs[i] = c;
            } else {
                int span = Math.min(it.colSpan, colCount);
                while (true) {
                    if (cursorCol + span > colCount) {
                        cursorCol = 0;
                        cursorRow++;
                        continue;
                    }
                    if (free(occupied, cursorRow, cursorRow + it.rowSpan, cursorCol, cursorCol + span)) {
                        break;
                    }
                    cursorCol++;
                }
                rs[i] = cursorRow;
                cs[i] = cursorCol;
                cursorCol += span;
                ce[i] = cs[i] + span;
                re[i] = rs[i] + it.rowSpan;
                ensureTracks(template, cols, rows, re[i], ce[i]);
                mark(occupied, rs[i], re[i], cs[i], ce[i], cols.size());
                continue;
            }
            re[i] = rs[i] + it.rowSpan;
            ce[i] = cs[i] + it.colSpan;
            ensureTracks(template, cols, rows, re[i], ce[i]);
            mark(occupied, rs[i], re[i], cs[i], ce[i], cols.size());
        }
    }

    private static void ensureTracks(Template template, List<Track> cols, List<Track> rows, int rowEnd, int colEnd) {
        while (cols.size() < colEnd) {
            cols.add(template.autoColumns);
        }
        while (rows.size() < rowEnd) {
            rows.add(template.autoRows);
        }
    }

    private static void mark(List<boolean[]> occupied, int r0, int r1, int c0, int c1, int colCount) {
        for (int r = r0; r < r1; r++) {
            while (occupied.size() <= r) {
                occupied.add(new boolean[Math.max(colCount, c1)]);
            }
            boolean[] row = occupied.get(r);
            if (row.length < c1) {
                row = Arrays.copyOf(row, Math.max(c1, colCount));
                occupied.set(r, row);
            }
            for (int c = c0; c < c1; c++) {
                row[c] = true;
            }
        }
    }

    private static boolean free(List<boolean[]> occupied, int r0, int r1, int c0, int c1) {
        for (int r = r0; r < r1 && r < occupied.size(); r++) {
            boolean[] row = occupied.get(r);
            for (int c = c0; c < c1 && c < row.length; c++) {
                if (row[c]) {
                    return false;
                }
            }
        }
        return true;
    }

    private static float[] sizeTracks(
            List<Track> tracks, float available, float gap, int n, int[] start, int[] end, Contribution contribution
    ) {
        int count = tracks.size();
        float[] base = new float[count];
        float[] limit = new float[count];
        boolean[] flex = new boolean[count];
        boolean[] autoMin = new boolean[count];
        boolean[] autoMax = new boolean[count];
        for (int t = 0; t < count; t++) {
            Track tr = tracks.get(t);
            float min = resolveLength(tr.minKind(), tr.minValue(), available);
            float max = resolveLength(tr.maxKind(), tr.maxValue(), available);
            autoMin[t] = Float.isNaN(min);
            base[t] = autoMin[t] ? 0.0f : min;
            flex[t] = tr.maxKind() == Kind.FLEX;
            autoMax[t] = !flex[t] && Float.isNaN(max);
            limit[t] = flex[t] ? Float.POSITIVE_INFINITY : (autoMax[t] ? -1.0f : max);
        }
        float[] contrib = new float[n];
        for (int i = 0; i < n; i++) {
            contrib[i] = contribution.of(i);
        }
        // Einzeln überspannende Elemente.
        for (int i = 0; i < n; i++) {
            if (end[i] - start[i] != 1) {
                continue;
            }
            int t = start[i];
            if (autoMin[t]) {
                base[t] = Math.max(base[t], contrib[i]);
            }
            if (autoMax[t]) {
                limit[t] = Math.max(limit[t], contrib[i]);
            }
        }
        // Mehrfach überspannende Elemente ohne flexible Tracks.
        for (int i = 0; i < n; i++) {
            if (end[i] - start[i] < 2) {
                continue;
            }
            boolean crossesFlex = false;
            float sum = gap * (end[i] - start[i] - 1);
            int autoCount = 0;
            for (int t = start[i]; t < end[i]; t++) {
                crossesFlex |= flex[t];
                sum += base[t];
                if (autoMin[t]) {
                    autoCount++;
                }
            }
            float extra = contrib[i] - sum;
            if (extra <= 0.0f || autoCount == 0) {
                continue;
            }
            int targetCount = 0;
            for (int t = start[i]; t < end[i]; t++) {
                if (autoMin[t] && (!crossesFlex || flex[t])) {
                    targetCount++;
                }
            }
            if (targetCount == 0) {
                continue;
            }
            for (int t = start[i]; t < end[i]; t++) {
                if (autoMin[t] && (!crossesFlex || flex[t])) {
                    base[t] += extra / targetCount;
                }
            }
        }
        for (int t = 0; t < count; t++) {
            if (limit[t] < base[t]) {
                limit[t] = base[t];
            }
        }
        float gaps = count > 1 ? gap * (count - 1) : 0.0f;
        boolean definite = !Float.isNaN(available);
        // Maximieren (nicht-flexible Tracks bis zur Obergrenze).
        if (definite) {
            float free = available - gaps - sum(base);
            for (int guard = 0; guard < count && free > EPSILON; guard++) {
                int growable = 0;
                for (int t = 0; t < count; t++) {
                    if (!flex[t] && limit[t] > base[t] + EPSILON) {
                        growable++;
                    }
                }
                if (growable == 0) {
                    break;
                }
                float share = free / growable;
                for (int t = 0; t < count; t++) {
                    if (!flex[t] && limit[t] > base[t] + EPSILON) {
                        float add = Math.min(share, limit[t] - base[t]);
                        base[t] += add;
                        free -= add;
                    }
                }
            }
        }
        // Flexible Tracks.
        boolean anyFlex = false;
        for (boolean f : flex) {
            anyFlex |= f;
        }
        if (anyFlex) {
            float frSize;
            if (definite) {
                frSize = findFrSize(tracks, base, flex, available - gaps);
            } else {
                frSize = 0.0f;
                for (int t = 0; t < count; t++) {
                    if (flex[t]) {
                        float f = tracks.get(t).maxValue();
                        frSize = Math.max(frSize, f > 1.0f ? base[t] / f : base[t]);
                    }
                }
            }
            for (int t = 0; t < count; t++) {
                if (flex[t]) {
                    base[t] = Math.max(base[t], frSize * tracks.get(t).maxValue());
                }
            }
        } else if (definite) {
            // auto-Tracks strecken (content-distribution normal).
            float free = available - gaps - sum(base);
            int autos = 0;
            for (int t = 0; t < count; t++) {
                if (autoMax[t]) {
                    autos++;
                }
            }
            if (free > EPSILON && autos > 0) {
                for (int t = 0; t < count; t++) {
                    if (autoMax[t]) {
                        base[t] += free / autos;
                    }
                }
            }
        }
        return base;
    }

    private static float findFrSize(List<Track> tracks, float[] base, boolean[] flex, float space) {
        int count = tracks.size();
        boolean[] inflexible = new boolean[count];
        float frSize = 0.0f;
        for (int guard = 0; guard <= count; guard++) {
            float leftover = space;
            float flexSum = 0.0f;
            for (int t = 0; t < count; t++) {
                if (flex[t] && !inflexible[t]) {
                    flexSum += tracks.get(t).maxValue();
                } else {
                    leftover -= base[t];
                }
            }
            if (flexSum <= 0.0f) {
                return 0.0f;
            }
            frSize = Math.max(0.0f, leftover) / Math.max(1.0f, flexSum);
            boolean changed = false;
            for (int t = 0; t < count; t++) {
                if (flex[t] && !inflexible[t] && frSize * tracks.get(t).maxValue() < base[t] - EPSILON) {
                    inflexible[t] = true;
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
        }
        return frSize;
    }

    private static float resolveLength(Kind kind, float value, float available) {
        return switch (kind) {
            case FIXED -> value;
            case PERCENT -> Float.isNaN(available) ? Float.NaN : available * value / 100.0f;
            case AUTO, FLEX -> Float.NaN;
        };
    }

    private static float sum(float[] values) {
        float s = 0.0f;
        for (float v : values) {
            s += v;
        }
        return s;
    }

    private static float total(float[] sizes, float gap) {
        return sum(sizes) + (sizes.length > 1 ? gap * (sizes.length - 1) : 0.0f);
    }

    private static float[] offsets(float[] sizes, float gap) {
        float[] out = new float[sizes.length];
        float cursor = 0.0f;
        for (int i = 0; i < sizes.length; i++) {
            out[i] = cursor;
            cursor += sizes[i] + gap;
        }
        return out;
    }

    private static float span(float[] offsets, float[] sizes, int from, int to) {
        return offsets[to - 1] + sizes[to - 1] - offsets[from];
    }

    /**
     * Parst eine CSS-Track-Liste, z. B. {@code "200px 1fr minmax(100px, 2fr) repeat(auto-fill, 80px)"}.
     *
     * @param css Track-Liste (leer = keine expliziten Tracks)
     * @return Track-Liste
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public static TrackList parseTrackList(String css) {
        List<Track> before = new ArrayList<>();
        List<Track> autoFill = new ArrayList<>();
        List<Track> after = new ArrayList<>();
        List<Track> current = before;
        for (String token : splitTopLevel(css == null ? "" : css.trim(), ' ')) {
            String lower = token.toLowerCase(Locale.ROOT);
            if (lower.startsWith("repeat(") && lower.endsWith(")")) {
                List<String> args = splitTopLevel(token.substring(7, token.length() - 1), ',');
                if (args.size() != 2) {
                    throw new IllegalArgumentException("repeat() erwartet zwei Argumente: " + token);
                }
                List<Track> inner = new ArrayList<>();
                for (String t : splitTopLevel(args.get(1).trim(), ' ')) {
                    inner.add(parseSingleTrack(t));
                }
                String countArg = args.get(0).trim().toLowerCase(Locale.ROOT);
                if ("auto-fill".equals(countArg) || "auto-fit".equals(countArg)) {
                    if (!autoFill.isEmpty()) {
                        throw new IllegalArgumentException("Nur ein repeat(auto-fill) erlaubt: " + css);
                    }
                    autoFill.addAll(inner);
                    current = after;
                } else {
                    int times = Integer.parseInt(countArg);
                    for (int r = 0; r < times; r++) {
                        current.addAll(inner);
                    }
                }
            } else {
                current.add(parseSingleTrack(token));
            }
        }
        return new TrackList(before, autoFill, after);
    }

    /**
     * Parst eine einzelne Track-Größe ({@code 100px}, {@code 25%}, {@code 2fr}, {@code auto},
     * {@code minmax(a, b)}).
     *
     * @param css Track
     * @return Track
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public static Track parseSingleTrack(String css) {
        String t = css.trim().toLowerCase(Locale.ROOT);
        if (t.startsWith("minmax(") && t.endsWith(")")) {
            List<String> args = splitTopLevel(t.substring(7, t.length() - 1), ',');
            if (args.size() != 2) {
                throw new IllegalArgumentException("minmax() erwartet zwei Argumente: " + css);
            }
            return Track.minmax(parseSingleTrack(args.get(0)), parseSingleTrack(args.get(1)));
        }
        if ("auto".equals(t) || "min-content".equals(t) || "max-content".equals(t)) {
            return Track.auto();
        }
        try {
            if (t.endsWith("fr")) {
                return Track.fr(Float.parseFloat(t.substring(0, t.length() - 2)));
            }
            if (t.endsWith("%")) {
                float p = Float.parseFloat(t.substring(0, t.length() - 1));
                return new Track(Kind.PERCENT, p, Kind.PERCENT, p);
            }
            if (t.endsWith("px")) {
                return Track.px(Float.parseFloat(t.substring(0, t.length() - 2)));
            }
            return Track.px(Float.parseFloat(t));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Ungültige Track-Größe: " + css, ex);
        }
    }

    /**
     * Parst {@code grid-column}/{@code grid-row}.
     *
     * @param css z. B. {@code "2"}, {@code "1 / 3"}, {@code "1 / span 2"}, {@code "span 3"}
     * @return {@code [startLinie (1-basiert, 0 = auto), span]}
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    public static int[] parsePlacement(String css) {
        String[] parts = css.trim().toLowerCase(Locale.ROOT).split("/");
        int start = 0;
        int span = 1;
        String first = parts[0].trim();
        if (first.startsWith("span")) {
            span = Integer.parseInt(first.substring(4).trim());
        } else if (!"auto".equals(first)) {
            start = Integer.parseInt(first);
        }
        if (parts.length > 1) {
            String second = parts[1].trim();
            if (second.startsWith("span")) {
                span = Integer.parseInt(second.substring(4).trim());
            } else if (!"auto".equals(second)) {
                int end = Integer.parseInt(second);
                span = start > 0 ? Math.max(1, end - start) : 1;
            }
        }
        if (span < 1 || start < 0) {
            throw new IllegalArgumentException("Ungültige Grid-Platzierung: " + css);
        }
        return new int[] {start, span};
    }

    private static List<String> splitTopLevel(String text, char separator) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
            }
            boolean sep = depth == 0 && (ch == separator || (separator == ' ' && Character.isWhitespace(ch)));
            if (sep) {
                if (!cur.toString().isBlank()) {
                    out.add(cur.toString().trim());
                }
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        if (!cur.toString().isBlank()) {
            out.add(cur.toString().trim());
        }
        return out;
    }
}
