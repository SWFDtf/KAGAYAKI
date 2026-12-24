package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

/**
 * CSS-Flexbox-Layout-Engine ({@code #1822}) nach dem Algorithmus aus CSS Flexible Box Layout Level 1, Kapitel 9.
 *
 * <p>Unterstützt {@code flex-direction}, {@code flex-wrap}, {@code justify-content}, {@code align-items}/
 * {@code align-self}, {@code align-content}, {@code flex-grow}, {@code flex-shrink}, {@code flex-basis},
 * {@code row-gap}/{@code column-gap}, Min-/Max-Klemmung inklusive automatischer Mindestgröße
 * ({@code min-width: auto}) und Margins. Die Berechnung läuft in zwei Pässen: Pass 1 ermittelt Flex-Basis,
 * hypothetische Hauptgrößen und (bei {@code auto}-Containergröße) die intrinsische Containergröße; Pass 2 löst
 * die flexiblen Längen je Zeile auf, misst die Quergröße abhängiger Inhalte mit der aufgelösten Hauptgröße neu
 * ({@link ItemStyle#crossSizeForMain(DoubleUnaryOperator)}) und richtet Zeilen und Elemente aus.</p>
 *
 * <p>Nicht abgedeckt: {@code order}, {@code baseline}-Ausrichtung, {@code auto}-Margins und Writing-Modes.
 * Alle Längen sind logische Pixel; {@link Float#NaN} steht für {@code auto}.</p>
 */
public final class FlexLayoutSolver {

    /** Wert für {@code auto}-Längen. */
    public static final float AUTO = Float.NaN;

    /** {@code flex-direction}. */
    public enum Direction {
        /** Hauptachse horizontal, links nach rechts. */
        ROW,
        /** Hauptachse horizontal, rechts nach links. */
        ROW_REVERSE,
        /** Hauptachse vertikal, oben nach unten. */
        COLUMN,
        /** Hauptachse vertikal, unten nach oben. */
        COLUMN_REVERSE
    }

    /** {@code flex-wrap}. */
    public enum Wrap {
        /** Einzeilig. */
        NOWRAP,
        /** Mehrzeilig, Zeilen in Querrichtung vorwärts. */
        WRAP,
        /** Mehrzeilig, Zeilen in Querrichtung rückwärts. */
        WRAP_REVERSE
    }

    /** {@code justify-content}. */
    public enum Justify {
        /** Am Hauptachsen-Anfang. */
        FLEX_START,
        /** Am Hauptachsen-Ende. */
        FLEX_END,
        /** Zentriert. */
        CENTER,
        /** Freiraum zwischen den Elementen. */
        SPACE_BETWEEN,
        /** Freiraum um jedes Element (halber Rand). */
        SPACE_AROUND,
        /** Gleicher Freiraum überall. */
        SPACE_EVENLY
    }

    /** {@code align-items} bzw. {@code align-self}. */
    public enum Align {
        /** Nur für {@code align-self}: übernimmt {@code align-items} des Containers. */
        AUTO,
        /** Am Querachsen-Anfang. */
        FLEX_START,
        /** Am Querachsen-Ende. */
        FLEX_END,
        /** Zentriert. */
        CENTER,
        /** Auf Zeilenhöhe strecken (nur bei {@code auto}-Quergröße). */
        STRETCH
    }

    /** {@code align-content}. */
    public enum AlignContent {
        /** Zeilen am Querachsen-Anfang. */
        FLEX_START,
        /** Zeilen am Querachsen-Ende. */
        FLEX_END,
        /** Zeilen zentriert. */
        CENTER,
        /** Freiraum zwischen den Zeilen. */
        SPACE_BETWEEN,
        /** Freiraum um jede Zeile. */
        SPACE_AROUND,
        /** Gleicher Freiraum überall. */
        SPACE_EVENLY,
        /** Freiraum gleichmäßig auf die Zeilen verteilen ({@code normal}). */
        STRETCH
    }

    /** Veränderbarer Container-Stil (Inhaltsbox, ohne Padding). */
    public static final class ContainerStyle {
        private Direction direction = Direction.ROW;
        private Wrap wrap = Wrap.NOWRAP;
        private Justify justifyContent = Justify.FLEX_START;
        private Align alignItems = Align.STRETCH;
        private AlignContent alignContent = AlignContent.STRETCH;
        private float width = AUTO;
        private float height = AUTO;
        private float rowGap;
        private float columnGap;

        /** Erzeugt einen Stil mit CSS-Initialwerten. */
        public ContainerStyle() {
        }

        /**
         * Setzt {@code flex-direction}.
         *
         * @param value Richtung
         * @return dieser Stil
         */
        public ContainerStyle direction(Direction value) {
            this.direction = Objects.requireNonNull(value, "value");
            return this;
        }

        /**
         * Setzt {@code flex-wrap}.
         *
         * @param value Umbruchmodus
         * @return dieser Stil
         */
        public ContainerStyle wrap(Wrap value) {
            this.wrap = Objects.requireNonNull(value, "value");
            return this;
        }

        /**
         * Setzt {@code justify-content}.
         *
         * @param value Ausrichtung
         * @return dieser Stil
         */
        public ContainerStyle justifyContent(Justify value) {
            this.justifyContent = Objects.requireNonNull(value, "value");
            return this;
        }

        /**
         * Setzt {@code align-items}.
         *
         * @param value Ausrichtung ({@link Align#AUTO} wird als {@link Align#STRETCH} behandelt)
         * @return dieser Stil
         */
        public ContainerStyle alignItems(Align value) {
            Objects.requireNonNull(value, "value");
            this.alignItems = value == Align.AUTO ? Align.STRETCH : value;
            return this;
        }

        /**
         * Setzt {@code align-content}.
         *
         * @param value Ausrichtung
         * @return dieser Stil
         */
        public ContainerStyle alignContent(AlignContent value) {
            this.alignContent = Objects.requireNonNull(value, "value");
            return this;
        }

        /**
         * Setzt die Inhaltsbox-Größe; {@link #AUTO} erzwingt intrinsische Größe.
         *
         * @param w Breite oder {@link #AUTO}
         * @param h Höhe oder {@link #AUTO}
         * @return dieser Stil
         */
        public ContainerStyle size(float w, float h) {
            this.width = w;
            this.height = h;
            return this;
        }

        /**
         * Setzt {@code row-gap} und {@code column-gap}.
         *
         * @param row    Abstand zwischen Zeilen (vertikal)
         * @param column Abstand zwischen Spalten (horizontal)
         * @return dieser Stil
         */
        public ContainerStyle gap(float row, float column) {
            this.rowGap = row;
            this.columnGap = column;
            return this;
        }

        /**
         * Liefert {@code flex-direction}.
         *
         * @return Richtung
         */
        public Direction direction() {
            return direction;
        }

        /**
         * Liefert {@code flex-wrap}.
         *
         * @return Umbruchmodus
         */
        public Wrap wrap() {
            return wrap;
        }

        /**
         * Liefert {@code justify-content}.
         *
         * @return Ausrichtung
         */
        public Justify justifyContent() {
            return justifyContent;
        }

        /**
         * Liefert {@code align-items}.
         *
         * @return Ausrichtung
         */
        public Align alignItems() {
            return alignItems;
        }

        /**
         * Liefert {@code align-content}.
         *
         * @return Ausrichtung
         */
        public AlignContent alignContent() {
            return alignContent;
        }

        /**
         * Liefert die Breite.
         *
         * @return Breite oder {@link #AUTO}
         */
        public float width() {
            return width;
        }

        /**
         * Liefert die Höhe.
         *
         * @return Höhe oder {@link #AUTO}
         */
        public float height() {
            return height;
        }

        /**
         * Liefert {@code row-gap}.
         *
         * @return Zeilenabstand
         */
        public float rowGap() {
            return rowGap;
        }

        /**
         * Liefert {@code column-gap}.
         *
         * @return Spaltenabstand
         */
        public float columnGap() {
            return columnGap;
        }
    }

    /** Veränderbarer Element-Stil (Border-Box-Größen). */
    public static final class ItemStyle {
        private float grow;
        private float shrink = 1.0f;
        private float basis = AUTO;
        private float width = AUTO;
        private float height = AUTO;
        private float minWidth = AUTO;
        private float minHeight = AUTO;
        private float maxWidth = AUTO;
        private float maxHeight = AUTO;
        private float contentWidth;
        private float contentHeight;
        private float marginLeft;
        private float marginTop;
        private float marginRight;
        private float marginBottom;
        private Align alignSelf = Align.AUTO;
        private DoubleUnaryOperator crossForMain;

        float[] margins() {
            return new float[]{marginLeft, marginTop, marginRight, marginBottom};
        }

        /** Erzeugt einen Stil mit CSS-Initialwerten ({@code flex: 0 1 auto}). */
        public ItemStyle() {
        }

        /**
         * Setzt {@code flex-grow}, {@code flex-shrink} und {@code flex-basis}.
         *
         * @param growFactor   Wachstumsfaktor (≥ 0)
         * @param shrinkFactor Schrumpffaktor (≥ 0)
         * @param flexBasis    Basis oder {@link #AUTO}
         * @return dieser Stil
         */
        public ItemStyle flex(float growFactor, float shrinkFactor, float flexBasis) {
            this.grow = Math.max(0.0f, growFactor);
            this.shrink = Math.max(0.0f, shrinkFactor);
            this.basis = flexBasis;
            return this;
        }

        /**
         * Setzt {@code flex-grow}.
         *
         * @param value Wachstumsfaktor
         * @return dieser Stil
         */
        public ItemStyle grow(float value) {
            this.grow = Math.max(0.0f, value);
            return this;
        }

        /**
         * Setzt {@code flex-shrink}.
         *
         * @param value Schrumpffaktor
         * @return dieser Stil
         */
        public ItemStyle shrink(float value) {
            this.shrink = Math.max(0.0f, value);
            return this;
        }

        /**
         * Setzt {@code flex-basis}.
         *
         * @param value Basis oder {@link #AUTO}
         * @return dieser Stil
         */
        public ItemStyle basis(float value) {
            this.basis = value;
            return this;
        }

        /**
         * Setzt {@code width}/{@code height}.
         *
         * @param w Breite oder {@link #AUTO}
         * @param h Höhe oder {@link #AUTO}
         * @return dieser Stil
         */
        public ItemStyle size(float w, float h) {
            this.width = w;
            this.height = h;
            return this;
        }

        /**
         * Setzt {@code min-width}/{@code min-height}.
         *
         * @param w Mindestbreite oder {@link #AUTO}
         * @param h Mindesthöhe oder {@link #AUTO}
         * @return dieser Stil
         */
        public ItemStyle minSize(float w, float h) {
            this.minWidth = w;
            this.minHeight = h;
            return this;
        }

        /**
         * Setzt {@code max-width}/{@code max-height}.
         *
         * @param w Maximalbreite oder {@link #AUTO} (keine Grenze)
         * @param h Maximalhöhe oder {@link #AUTO} (keine Grenze)
         * @return dieser Stil
         */
        public ItemStyle maxSize(float w, float h) {
            this.maxWidth = w;
            this.maxHeight = h;
            return this;
        }

        /**
         * Setzt die intrinsische Inhaltsgröße (max-content).
         *
         * @param w Inhaltsbreite
         * @param h Inhaltshöhe
         * @return dieser Stil
         */
        public ItemStyle contentSize(float w, float h) {
            this.contentWidth = Math.max(0.0f, w);
            this.contentHeight = Math.max(0.0f, h);
            return this;
        }

        /**
         * Setzt die Margins.
         *
         * @param left   links
         * @param top    oben
         * @param right  rechts
         * @param bottom unten
         * @return dieser Stil
         */
        public ItemStyle margin(float left, float top, float right, float bottom) {
            this.marginLeft = left;
            this.marginTop = top;
            this.marginRight = right;
            this.marginBottom = bottom;
            return this;
        }

        /**
         * Setzt {@code align-self}.
         *
         * @param value Ausrichtung
         * @return dieser Stil
         */
        public ItemStyle alignSelf(Align value) {
            this.alignSelf = Objects.requireNonNull(value, "value");
            return this;
        }

        /**
         * Setzt eine Inhaltsfunktion, die die Quergröße aus der aufgelösten Hauptgröße ableitet (z. B. Textumbruch:
         * Höhe für Breite). Wird im zweiten Pass ausgewertet.
         *
         * @param function Hauptgröße → Quergröße oder {@code null}
         * @return dieser Stil
         */
        public ItemStyle crossSizeForMain(DoubleUnaryOperator function) {
            this.crossForMain = function;
            return this;
        }

        /**
         * Liefert {@code flex-grow}.
         *
         * @return Faktor
         */
        public float grow() {
            return grow;
        }

        /**
         * Liefert {@code flex-shrink}.
         *
         * @return Faktor
         */
        public float shrink() {
            return shrink;
        }

        /**
         * Liefert {@code flex-basis}.
         *
         * @return Basis oder {@link #AUTO}
         */
        public float basis() {
            return basis;
        }

        /**
         * Liefert {@code align-self}.
         *
         * @return Ausrichtung
         */
        public Align alignSelf() {
            return alignSelf;
        }
    }

    /**
     * Ergebnis eines Layout-Laufs.
     *
     * @param width  aufgelöste Containerbreite (Inhaltsbox)
     * @param height aufgelöste Containerhöhe (Inhaltsbox)
     * @param items  Border-Box je Element relativ zur Inhaltsbox, in Eingabereihenfolge
     * @param lines  Anzahl der Flex-Zeilen
     */
    public record Result(float width, float height, List<Rect2f> items, int lines) {
        /** Kopiert die Elementliste defensiv. */
        public Result {
            items = List.copyOf(items);
        }
    }

    private static final float EPSILON = 1.0e-4f;

    /** Erzeugt einen zustandslosen Solver. */
    public FlexLayoutSolver() {
    }

    /**
     * Berechnet das Layout.
     *
     * @param container Container-Stil
     * @param items     Element-Stile in Dokumentreihenfolge
     * @return Containergröße und Element-Rechtecke
     */
    public Result solve(ContainerStyle container, List<ItemStyle> items) {
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(items, "items");
        int n = items.size();
        boolean row = container.direction == Direction.ROW || container.direction == Direction.ROW_REVERSE;
        boolean mainReverse = container.direction == Direction.ROW_REVERSE
                || container.direction == Direction.COLUMN_REVERSE;
        boolean crossReverse = container.wrap == Wrap.WRAP_REVERSE;
        boolean singleLine = container.wrap == Wrap.NOWRAP;
        float mainGap = row ? container.columnGap : container.rowGap;
        float crossGap = row ? container.rowGap : container.columnGap;

        float[] base = new float[n];
        float[] hyp = new float[n];
        float[] minMain = new float[n];
        float[] maxMain = new float[n];
        float[] mms = new float[n];
        float[] mme = new float[n];
        float[] mcs = new float[n];
        float[] mce = new float[n];
        float[] target = new float[n];
        boolean[] frozen = new boolean[n];

        // Pass 1: Flex-Basis, hypothetische Hauptgröße.
        for (int i = 0; i < n; i++) {
            ItemStyle it = items.get(i);
            float specMain = row ? it.width : it.height;
            float contentMain = row ? it.contentWidth : it.contentHeight;
            float b;
            if (!Float.isNaN(it.basis)) {
                b = it.basis;
            } else if (!Float.isNaN(specMain)) {
                b = specMain;
            } else {
                b = contentMain;
            }
            float max = orInfinity(row ? it.maxWidth : it.maxHeight);
            float specMin = row ? it.minWidth : it.minHeight;
            float min;
            if (!Float.isNaN(specMin)) {
                min = specMin;
            } else {
                float suggestion = contentMain;
                if (!Float.isNaN(specMain)) {
                    suggestion = Math.min(suggestion, specMain);
                }
                min = Math.min(suggestion, max);
            }
            base[i] = b;
            minMain[i] = min;
            maxMain[i] = max;
            hyp[i] = clamp(b, min, max);
            if (row) {
                mms[i] = mainReverse ? it.marginRight : it.marginLeft;
                mme[i] = mainReverse ? it.marginLeft : it.marginRight;
                mcs[i] = crossReverse ? it.marginBottom : it.marginTop;
                mce[i] = crossReverse ? it.marginTop : it.marginBottom;
            } else {
                mms[i] = mainReverse ? it.marginBottom : it.marginTop;
                mme[i] = mainReverse ? it.marginTop : it.marginBottom;
                mcs[i] = crossReverse ? it.marginRight : it.marginLeft;
                mce[i] = crossReverse ? it.marginLeft : it.marginRight;
            }
        }

        float containerMain = row ? container.width : container.height;
        float containerCross = row ? container.height : container.width;
        if (Float.isNaN(containerMain)) {
            float sum = 0.0f;
            for (int i = 0; i < n; i++) {
                sum += hyp[i] + mms[i] + mme[i];
            }
            containerMain = sum + (n > 1 ? mainGap * (n - 1) : 0.0f);
        }

        // Zeilen sammeln.
        List<int[]> lines = new ArrayList<>();
        int lineStart = 0;
        float lineSum = 0.0f;
        for (int i = 0; i < n; i++) {
            float outer = hyp[i] + mms[i] + mme[i];
            int count = i - lineStart;
            if (!singleLine && count > 0 && lineSum + mainGap + outer > containerMain + EPSILON) {
                lines.add(new int[] {lineStart, i});
                lineStart = i;
                lineSum = outer;
            } else {
                lineSum += (count > 0 ? mainGap : 0.0f) + outer;
            }
        }
        if (n > 0) {
            lines.add(new int[] {lineStart, n});
        }

        // Pass 2a: flexible Längen je Zeile auflösen.
        for (int[] line : lines) {
            resolveFlexibleLengths(items, line[0], line[1], containerMain, mainGap,
                    base, hyp, minMain, maxMain, mms, mme, target, frozen);
        }

        // Pass 2b: Quergrößen (ggf. aus der aufgelösten Hauptgröße neu gemessen).
        float[] hypCross = new float[n];
        float[] minCross = new float[n];
        float[] maxCross = new float[n];
        for (int i = 0; i < n; i++) {
            ItemStyle it = items.get(i);
            float specCross = row ? it.height : it.width;
            float c;
            if (!Float.isNaN(specCross)) {
                c = specCross;
            } else if (it.crossForMain != null) {
                c = (float) it.crossForMain.applyAsDouble(target[i]);
            } else {
                c = row ? it.contentHeight : it.contentWidth;
            }
            float mn = row ? it.minHeight : it.minWidth;
            minCross[i] = Float.isNaN(mn) ? 0.0f : mn;
            maxCross[i] = orInfinity(row ? it.maxHeight : it.maxWidth);
            hypCross[i] = clamp(c, minCross[i], maxCross[i]);
        }

        int lineCount = lines.size();
        float[] lineCross = new float[lineCount];
        for (int l = 0; l < lineCount; l++) {
            int[] line = lines.get(l);
            float max = 0.0f;
            for (int i = line[0]; i < line[1]; i++) {
                max = Math.max(max, hypCross[i] + mcs[i] + mce[i]);
            }
            lineCross[l] = max;
        }
        if (singleLine && !Float.isNaN(containerCross) && lineCount == 1) {
            lineCross[0] = containerCross;
        }
        float sumLines = 0.0f;
        for (float lc : lineCross) {
            sumLines += lc;
        }
        float crossGaps = lineCount > 1 ? crossGap * (lineCount - 1) : 0.0f;
        if (Float.isNaN(containerCross)) {
            containerCross = sumLines + crossGaps;
        }

        // align-content (nur mehrzeilig).
        float lineOffset = 0.0f;
        float lineBetween = 0.0f;
        if (!singleLine && lineCount > 0) {
            float free = containerCross - sumLines - crossGaps;
            switch (container.alignContent) {
                case FLEX_START -> {
                }
                case FLEX_END -> lineOffset = free;
                case CENTER -> lineOffset = free / 2.0f;
                case SPACE_BETWEEN -> {
                    if (free > 0.0f && lineCount > 1) {
                        lineBetween = free / (lineCount - 1);
                    }
                }
                case SPACE_AROUND -> {
                    if (free > 0.0f) {
                        lineBetween = free / lineCount;
                        lineOffset = lineBetween / 2.0f;
                    } else {
                        lineOffset = free / 2.0f;
                    }
                }
                case SPACE_EVENLY -> {
                    if (free > 0.0f) {
                        lineBetween = free / (lineCount + 1);
                        lineOffset = lineBetween;
                    } else {
                        lineOffset = free / 2.0f;
                    }
                }
                case STRETCH -> {
                    if (free > 0.0f) {
                        float extra = free / lineCount;
                        for (int l = 0; l < lineCount; l++) {
                            lineCross[l] += extra;
                        }
                    }
                }
                default -> throw new IllegalStateException("unbekannt: " + container.alignContent);
            }
        }

        float[] mainPos = new float[n];
        float[] crossPos = new float[n];
        float[] crossSize = new float[n];
        float cursorCross = lineOffset;
        for (int l = 0; l < lineCount; l++) {
            int[] line = lines.get(l);
            alignMain(container.justifyContent, line[0], line[1], containerMain, mainGap, target, mms, mme, mainPos);
            for (int i = line[0]; i < line[1]; i++) {
                ItemStyle it = items.get(i);
                Align align = it.alignSelf == Align.AUTO ? container.alignItems : it.alignSelf;
                boolean autoCross = Float.isNaN(row ? it.height : it.width);
                float used = hypCross[i];
                if (align == Align.STRETCH && autoCross) {
                    used = clamp(lineCross[l] - mcs[i] - mce[i], minCross[i], maxCross[i]);
                }
                float offset = switch (align) {
                    case FLEX_END -> lineCross[l] - used - mce[i];
                    case CENTER -> mcs[i] + (lineCross[l] - used - mcs[i] - mce[i]) / 2.0f;
                    default -> mcs[i];
                };
                crossSize[i] = used;
                crossPos[i] = cursorCross + offset;
            }
            cursorCross += lineCross[l] + crossGap + lineBetween;
        }

        List<Rect2f> rects = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            float m = mainReverse ? containerMain - mainPos[i] - target[i] : mainPos[i];
            float c = crossReverse ? containerCross - crossPos[i] - crossSize[i] : crossPos[i];
            rects.add(row
                    ? new Rect2f(m, c, target[i], crossSize[i])
                    : new Rect2f(c, m, crossSize[i], target[i]));
        }
        return row
                ? new Result(containerMain, containerCross, rects, lineCount)
                : new Result(containerCross, containerMain, rects, lineCount);
    }

    private static void resolveFlexibleLengths(
            List<ItemStyle> items, int from, int to, float containerMain, float mainGap,
            float[] base, float[] hyp, float[] minMain, float[] maxMain,
            float[] mms, float[] mme, float[] target, boolean[] frozen
    ) {
        int count = to - from;
        float available = containerMain - (count > 1 ? mainGap * (count - 1) : 0.0f);
        float sumHyp = 0.0f;
        for (int i = from; i < to; i++) {
            sumHyp += hyp[i] + mms[i] + mme[i];
        }
        boolean growing = sumHyp < available;
        for (int i = from; i < to; i++) {
            ItemStyle it = items.get(i);
            float factor = growing ? it.grow : it.shrink;
            frozen[i] = factor == 0.0f
                    || (growing && base[i] > hyp[i])
                    || (!growing && base[i] < hyp[i]);
            target[i] = hyp[i];
        }
        float initialFree = freeSpace(from, to, available, base, target, frozen, mms, mme);
        for (int guard = 0; guard <= count; guard++) {
            boolean anyUnfrozen = false;
            float sumFactors = 0.0f;
            float sumScaled = 0.0f;
            for (int i = from; i < to; i++) {
                if (!frozen[i]) {
                    anyUnfrozen = true;
                    ItemStyle it = items.get(i);
                    sumFactors += growing ? it.grow : it.shrink;
                    sumScaled += it.shrink * base[i];
                }
            }
            if (!anyUnfrozen) {
                break;
            }
            float free = freeSpace(from, to, available, base, target, frozen, mms, mme);
            if (sumFactors < 1.0f) {
                float scaled = initialFree * sumFactors;
                if (Math.abs(scaled) < Math.abs(free)) {
                    free = scaled;
                }
            }
            for (int i = from; i < to; i++) {
                if (frozen[i]) {
                    continue;
                }
                ItemStyle it = items.get(i);
                if (free == 0.0f) {
                    target[i] = base[i];
                } else if (growing) {
                    target[i] = base[i] + free * (it.grow / sumFactors);
                } else if (sumScaled > 0.0f) {
                    target[i] = base[i] + free * (it.shrink * base[i] / sumScaled);
                } else {
                    target[i] = base[i];
                }
            }
            float totalViolation = 0.0f;
            float[] clamped = new float[count];
            for (int i = from; i < to; i++) {
                if (frozen[i]) {
                    continue;
                }
                float c = Math.max(0.0f, clamp(target[i], minMain[i], maxMain[i]));
                clamped[i - from] = c;
                totalViolation += c - target[i];
            }
            for (int i = from; i < to; i++) {
                if (frozen[i]) {
                    continue;
                }
                float c = clamped[i - from];
                boolean minViolation = c > target[i];
                boolean maxViolation = c < target[i];
                if (Math.abs(totalViolation) < EPSILON
                        || (totalViolation > 0.0f && minViolation)
                        || (totalViolation < 0.0f && maxViolation)) {
                    frozen[i] = true;
                }
                target[i] = c;
            }
        }
    }

    private static float freeSpace(
            int from, int to, float available, float[] base, float[] target, boolean[] frozen,
            float[] mms, float[] mme
    ) {
        float used = 0.0f;
        for (int i = from; i < to; i++) {
            used += (frozen[i] ? target[i] : base[i]) + mms[i] + mme[i];
        }
        return available - used;
    }

    private static void alignMain(
            Justify justify, int from, int to, float containerMain, float mainGap,
            float[] target, float[] mms, float[] mme, float[] mainPos
    ) {
        int count = to - from;
        float used = count > 1 ? mainGap * (count - 1) : 0.0f;
        for (int i = from; i < to; i++) {
            used += target[i] + mms[i] + mme[i];
        }
        float free = containerMain - used;
        float start = 0.0f;
        float between = 0.0f;
        switch (justify) {
            case FLEX_START -> {
            }
            case FLEX_END -> start = free;
            case CENTER -> start = free / 2.0f;
            case SPACE_BETWEEN -> {
                if (free > 0.0f && count > 1) {
                    between = free / (count - 1);
                }
            }
            case SPACE_AROUND -> {
                if (free > 0.0f) {
                    between = free / count;
                    start = between / 2.0f;
                } else {
                    start = free / 2.0f;
                }
            }
            case SPACE_EVENLY -> {
                if (free > 0.0f) {
                    between = free / (count + 1);
                    start = between;
                } else {
                    start = free / 2.0f;
                }
            }
            default -> throw new IllegalStateException("unbekannt: " + justify);
        }
        float cursor = start;
        for (int i = from; i < to; i++) {
            cursor += mms[i];
            mainPos[i] = cursor;
            cursor += target[i] + mme[i] + mainGap + between;
        }
    }

    private static float clamp(float value, float min, float max) {
        float v = Math.min(value, max);
        return Math.max(v, min);
    }

    private static float orInfinity(float value) {
        return Float.isNaN(value) ? Float.POSITIVE_INFINITY : value;
    }
}
