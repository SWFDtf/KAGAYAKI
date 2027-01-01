package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Wendet {@code GSUB} und {@code GPOS} vollständig an ({@code #2631}), wie es arabische Schriften brauchen:
 * Einzel-, Mehrfach- und Ligatur-Ersetzung, kontextuelle und verkettete Lookups, Einzel- und Paarpositionierung,
 * kursive Verbindung sowie Verankerung von Marks an Basis, Ligatur und Mark. Liest die Tabellen direkt.
 */
final class OpenTypeLayoutEngine {

    /** Ein Glyph im Puffer. */
    static final class Glyph {
        int id;
        int cluster;
        /** Verbindungsform ({@code isol}, {@code fina}, {@code medi}, {@code init}) oder {@code null}. */
        String form;
        int xAdvance;
        int xOffset;
        int yOffset;
        /** Nummer der Ligatur, zu der der Glyph gehört, 0 = keine. */
        int ligature;
        /** Bestandteil der Ligatur, an dem eine Mark hängt. */
        int component;
        /** Index des Glyphs, an dem dieser verankert ist, -1 = frei. */
        int attachedTo = -1;
        /** Index des Glyphs, dessen Höhe dieser durch kursive Verbindung erbt, -1 = keiner. */
        int cursiveParent = -1;
        int anchorDx;
        int anchorDy;

        Glyph(int id, int cluster, String form) {
            this.id = id;
            this.cluster = cluster;
            this.form = form;
        }
    }

    private static final int MAX_DEPTH = 6;
    private static final int RIGHT_TO_LEFT = 0x0001;
    private static final int USE_MARK_FILTERING_SET = 0x0010;

    private final OpenTypeFontFile font;
    private final ByteBuffer gdef;
    private int nextLigature = 1;

    /** Lookup in Bearbeitung. */
    private record Context(ByteBuffer table, boolean substitute, int lookupList, int flag, int markSet,
                           List<Glyph> glyphs, int depth) {
    }

    OpenTypeLayoutEngine(OpenTypeFontFile font) {
        this.font = font;
        this.gdef = font.hasTable("GDEF") ? wrap(font.tableBytes("GDEF")) : null;
    }

    private static ByteBuffer wrap(byte[] bytes) {
        return ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN);
    }

    private static int u16(ByteBuffer t, int at) {
        return t.getShort(at) & 0xFFFF;
    }

    /**
     * Wendet alle Lookups der Merkmale in Reihenfolge der Lookup-Liste an.
     *
     * @param substitute {@code true} für {@code GSUB}, sonst {@code GPOS}
     * @param scripts    Skript-Tags
     * @param features   Merkmale dieser Stufe
     * @param glyphs     Puffer in logischer Reihenfolge
     */
    void apply(boolean substitute, List<String> scripts, List<String> features, List<Glyph> glyphs) {
        String tag = substitute ? "GSUB" : "GPOS";
        if (!font.hasTable(tag)) {
            return;
        }
        ByteBuffer table = wrap(font.tableBytes(tag));
        TreeSet<Integer> indices = new TreeSet<>();
        for (String feature : features) {
            for (int index : font.lookupIndices(substitute, scripts, feature)) {
                indices.add(index);
            }
        }
        boolean forms = features.stream().anyMatch(f -> f.equals("isol") || f.equals("fina")
                || f.equals("medi") || f.equals("init"));
        int lookupList = u16(table, 8);
        for (int index : indices) {
            Context context = context(table, substitute, lookupList, index, glyphs, 0);
            for (int i = 0; i < glyphs.size(); i++) {
                Glyph glyph = glyphs.get(i);
                if (skipped(context, glyph.id) || forms && !features.contains(glyph.form)) {
                    continue;
                }
                int before = glyphs.size();
                int end;
                try {
                    end = applyAt(context, index, i);
                } catch (IndexOutOfBoundsException | NegativeArraySizeException damaged) {
                    // Beschädigte Schrift: diesen Lookup auslassen.
                    break;
                }
                if (end > i) {
                    i = end - 1;
                } else if (glyphs.size() < before) {
                    i--;
                }
            }
        }
    }

    private Context context(ByteBuffer table, boolean substitute, int lookupList, int index, List<Glyph> glyphs,
                            int depth) {
        int lookup = lookupList + u16(table, lookupList + 2 + index * 2);
        int flag = u16(table, lookup + 2);
        int markSet = (flag & USE_MARK_FILTERING_SET) != 0 ? u16(table, lookup + 6 + u16(table, lookup + 4) * 2) : -1;
        return new Context(table, substitute, lookupList, flag, markSet, glyphs, depth);
    }

    /** Wendet den ersten passenden Untertabellen-Eintrag an; liefert das Ende des Treffers oder -1. */
    private int applyAt(Context c, int lookupIndex, int at) {
        ByteBuffer t = c.table;
        int lookup = c.lookupList + u16(t, c.lookupList + 2 + lookupIndex * 2);
        int type = u16(t, lookup);
        int count = u16(t, lookup + 4);
        for (int s = 0; s < count; s++) {
            int sub = lookup + u16(t, lookup + 6 + s * 2);
            int effective = type;
            if (type == (c.substitute ? 7 : 9)) {
                effective = u16(t, sub + 2);
                sub += t.getInt(sub + 4);
            }
            int end = c.substitute ? substitute(c, effective, sub, at) : position(c, effective, sub, at);
            if (end >= 0) {
                return end;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ Hilfen

    private int glyphClass(int id) {
        return font.glyphClass(id);
    }

    private boolean skipped(Context c, int id) {
        int cls = glyphClass(id);
        if ((c.flag & 0x0002) != 0 && cls == OpenTypeFontFile.GLYPH_CLASS_BASE
                || (c.flag & 0x0004) != 0 && cls == OpenTypeFontFile.GLYPH_CLASS_LIGATURE
                || (c.flag & OpenTypeFontFile.LOOKUP_FLAG_IGNORE_MARKS) != 0
                && cls == OpenTypeFontFile.GLYPH_CLASS_MARK) {
            return true;
        }
        if (cls != OpenTypeFontFile.GLYPH_CLASS_MARK || gdef == null) {
            return false;
        }
        if (c.markSet >= 0) {
            int sets = u16(gdef, 2) >= 2 ? u16(gdef, 12) : 0;
            return sets == 0 || coverage(gdef, sets + gdef.getInt(sets + 4 + c.markSet * 4), id) < 0;
        }
        int type = c.flag >> 8;
        int classes = u16(gdef, 10);
        return type != 0 && classes != 0 && classOf(gdef, classes, id) != type;
    }

    private int next(Context c, int at) {
        for (int i = at + 1; i < c.glyphs.size(); i++) {
            if (!skipped(c, c.glyphs.get(i).id)) {
                return i;
            }
        }
        return -1;
    }

    private int previous(Context c, int at) {
        for (int i = at - 1; i >= 0; i--) {
            if (!skipped(c, c.glyphs.get(i).id)) {
                return i;
            }
        }
        return -1;
    }

    private static int coverage(ByteBuffer t, int table, int glyph) {
        int format = u16(t, table);
        int count = u16(t, table + 2);
        int low = 0;
        int high = count - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (format == 1) {
                int value = u16(t, table + 4 + mid * 2);
                if (value == glyph) {
                    return mid;
                }
                low = value < glyph ? mid + 1 : low;
                high = value < glyph ? high : mid - 1;
            } else {
                int record = table + 4 + mid * 6;
                if (glyph < u16(t, record)) {
                    high = mid - 1;
                } else if (glyph > u16(t, record + 2)) {
                    low = mid + 1;
                } else {
                    return u16(t, record + 4) + glyph - u16(t, record);
                }
            }
        }
        return -1;
    }

    private static int classOf(ByteBuffer t, int table, int glyph) {
        if (u16(t, table) == 1) {
            int index = glyph - u16(t, table + 2);
            return index >= 0 && index < u16(t, table + 4) ? u16(t, table + 6 + index * 2) : 0;
        }
        for (int i = 0; i < u16(t, table + 2); i++) {
            int record = table + 4 + i * 6;
            if (glyph >= u16(t, record) && glyph <= u16(t, record + 2)) {
                return u16(t, record + 4);
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ GSUB

    private int substitute(Context c, int type, int sub, int at) {
        ByteBuffer t = c.table;
        if (type == 5 || type == 6) {
            return contextual(c, type == 6, sub, at);
        }
        Glyph glyph = c.glyphs.get(at);
        int index = coverage(t, sub + u16(t, sub + 2), glyph.id);
        if (index < 0) {
            return -1;
        }
        switch (type) {
            case 1 -> {
                glyph.id = u16(t, sub) == 1 ? (glyph.id + t.getShort(sub + 4)) & 0xFFFF
                        : u16(t, sub + 6 + index * 2);
                return at + 1;
            }
            case 2 -> {
                int sequence = sub + u16(t, sub + 6 + index * 2);
                int count = u16(t, sequence);
                c.glyphs.remove(at);
                for (int i = 0; i < count; i++) {
                    Glyph part = new Glyph(u16(t, sequence + 2 + i * 2), glyph.cluster, glyph.form);
                    part.ligature = glyph.ligature;
                    part.component = glyph.component;
                    c.glyphs.add(at + i, part);
                }
                return at + count;
            }
            case 4 -> {
                return ligature(c, sub + u16(t, sub + 6 + index * 2), at);
            }
            default -> {
                return -1;
            }
        }
    }

    private int ligature(Context c, int set, int at) {
        ByteBuffer t = c.table;
        for (int l = 0; l < u16(t, set); l++) {
            int lig = set + u16(t, set + 2 + l * 2);
            int count = u16(t, lig + 2);
            int[] matched = new int[count];
            matched[0] = at;
            boolean ok = true;
            for (int k = 1; k < count && ok; k++) {
                matched[k] = next(c, matched[k - 1]);
                ok = matched[k] >= 0 && c.glyphs.get(matched[k]).id == u16(t, lig + 4 + (k - 1) * 2);
            }
            if (!ok) {
                continue;
            }
            Glyph first = c.glyphs.get(at);
            first.id = u16(t, lig);
            int id = nextLigature++;
            first.ligature = id;
            // Marks zwischen und hinter den Bestandteilen merken, an welchem sie hingen.
            int part = 0;
            for (int i = at + 1; i < c.glyphs.size(); i++) {
                Glyph glyph = c.glyphs.get(i);
                if (part + 1 < count && i == matched[part + 1]) {
                    part++;
                    first.cluster = Math.min(first.cluster, glyph.cluster);
                } else if (glyphClass(glyph.id) == OpenTypeFontFile.GLYPH_CLASS_MARK) {
                    glyph.ligature = id;
                    glyph.component = part;
                } else if (part == count - 1) {
                    break;
                }
            }
            for (int k = count - 1; k >= 1; k--) {
                c.glyphs.remove(matched[k]);
            }
            return at + 1;
        }
        return -1;
    }

    // ------------------------------------------------------------------ Kontext (GSUB 5/6, GPOS 7/8)

    /** Prüft einen Glyph gegen den Wert {@code value} einer Kontextregel. */
    private interface Test {
        boolean matches(int value, int glyph);
    }

    private int contextual(Context c, boolean chained, int sub, int at) {
        ByteBuffer t = c.table;
        int format = u16(t, sub);
        int id = c.glyphs.get(at).id;
        if (format == 3) {
            int p = sub + 2;
            int[] back = new int[0];
            if (chained) {
                back = array(t, p + 2, u16(t, p));
                p += 2 + back.length * 2;
            }
            int inputCount = u16(t, p);
            int recordCount = chained ? 0 : u16(t, p + 2);
            int[] input = array(t, p + (chained ? 2 : 4), inputCount);
            p += (chained ? 2 : 4) + inputCount * 2;
            int[] ahead = new int[0];
            if (chained) {
                ahead = array(t, p + 2, u16(t, p));
                p += 2 + ahead.length * 2;
                recordCount = u16(t, p);
                p += 2;
            }
            Test test = (offset, glyph) -> coverage(t, sub + offset, glyph) >= 0;
            if (inputCount == 0 || !test.matches(input[0], id)) {
                return -1;
            }
            int[] rest = new int[inputCount - 1];
            System.arraycopy(input, 1, rest, 0, rest.length);
            return rule(c, at, back, test, rest, test, ahead, test, p, recordCount);
        }
        int index = coverage(t, sub + u16(t, sub + 2), id);
        if (index < 0) {
            return -1;
        }
        Test back = (value, glyph) -> value == glyph;
        Test input = back;
        Test ahead = back;
        int sets = sub + 4;
        if (format == 2) {
            if (chained) {
                int backClasses = sub + u16(t, sub + 4);
                int inputClasses = sub + u16(t, sub + 6);
                int aheadClasses = sub + u16(t, sub + 8);
                back = (value, glyph) -> classOf(t, backClasses, glyph) == value;
                input = (value, glyph) -> classOf(t, inputClasses, glyph) == value;
                ahead = (value, glyph) -> classOf(t, aheadClasses, glyph) == value;
                index = classOf(t, inputClasses, id);
                sets = sub + 10;
            } else {
                int classes = sub + u16(t, sub + 4);
                back = (value, glyph) -> classOf(t, classes, glyph) == value;
                input = back;
                ahead = back;
                index = classOf(t, classes, id);
                sets = sub + 6;
            }
        }
        if (index >= u16(t, sets) || u16(t, sets + 2 + index * 2) == 0) {
            return -1;
        }
        int set = sub + u16(t, sets + 2 + index * 2);
        for (int r = 0; r < u16(t, set); r++) {
            int p = set + u16(t, set + 2 + r * 2);
            int[] before = new int[0];
            if (chained) {
                before = array(t, p + 2, u16(t, p));
                p += 2 + before.length * 2;
            }
            int inputCount = u16(t, p);
            int recordCount = chained ? 0 : u16(t, p + 2);
            int[] rest = array(t, p + (chained ? 2 : 4), inputCount - 1);
            p += (chained ? 2 : 4) + rest.length * 2;
            int[] after = new int[0];
            if (chained) {
                after = array(t, p + 2, u16(t, p));
                p += 2 + after.length * 2;
                recordCount = u16(t, p);
                p += 2;
            }
            int end = rule(c, at, before, back, rest, input, after, ahead, p, recordCount);
            if (end >= 0) {
                return end;
            }
        }
        return -1;
    }

    private static int[] array(ByteBuffer t, int at, int count) {
        int[] values = new int[count];
        for (int i = 0; i < count; i++) {
            values[i] = u16(t, at + i * 2);
        }
        return values;
    }

    private int rule(Context c, int at, int[] back, Test backTest, int[] input, Test inputTest, int[] ahead,
                     Test aheadTest, int records, int recordCount) {
        List<Integer> positions = new ArrayList<>();
        positions.add(at);
        int p = at;
        for (int value : input) {
            p = next(c, p);
            if (p < 0 || !inputTest.matches(value, c.glyphs.get(p).id)) {
                return -1;
            }
            positions.add(p);
        }
        int last = p;
        for (int value : ahead) {
            p = next(c, p);
            if (p < 0 || !aheadTest.matches(value, c.glyphs.get(p).id)) {
                return -1;
            }
        }
        p = at;
        for (int value : back) {
            p = previous(c, p);
            if (p < 0 || !backTest.matches(value, c.glyphs.get(p).id)) {
                return -1;
            }
        }
        int end = last + 1;
        for (int r = 0; r < recordCount; r++) {
            int sequence = u16(c.table, records + r * 4);
            int lookup = u16(c.table, records + r * 4 + 2);
            if (sequence >= positions.size() || c.depth >= MAX_DEPTH) {
                continue;
            }
            int position = positions.get(sequence);
            if (position < 0 || position >= c.glyphs.size()) {
                continue;
            }
            int before = c.glyphs.size();
            applyAt(context(c.table, c.substitute, c.lookupList, lookup, c.glyphs, c.depth + 1), lookup, position);
            int delta = c.glyphs.size() - before;
            if (delta != 0) {
                for (int i = sequence + 1; i < positions.size(); i++) {
                    positions.set(i, positions.get(i) + delta);
                }
                // Neu eingefügte Glyphen zählen zur Eingabefolge, entfernte fallen heraus.
                for (int i = 0; i < delta; i++) {
                    positions.add(sequence + 1 + i, position + 1 + i);
                }
                for (int i = 0; i > delta && sequence + 1 < positions.size(); i--) {
                    positions.remove(sequence + 1);
                }
                end += delta;
            }
        }
        return Math.max(end, at + 1);
    }

    // ------------------------------------------------------------------ GPOS

    private static int valueSize(int format) {
        return Integer.bitCount(format & 0xFF) * 2;
    }

    private static void value(ByteBuffer t, int at, int format, Glyph glyph) {
        int p = at;
        if ((format & 1) != 0) {
            glyph.xOffset += t.getShort(p);
            p += 2;
        }
        if ((format & 2) != 0) {
            glyph.yOffset += t.getShort(p);
            p += 2;
        }
        if ((format & 4) != 0) {
            glyph.xAdvance += t.getShort(p);
        }
    }

    private int position(Context c, int type, int sub, int at) {
        ByteBuffer t = c.table;
        if (type == 7 || type == 8) {
            return contextual(c, type == 8, sub, at);
        }
        Glyph glyph = c.glyphs.get(at);
        int format = u16(t, sub);
        int index = coverage(t, sub + u16(t, sub + 2), glyph.id);
        if (index < 0) {
            return -1;
        }
        switch (type) {
            case 1 -> {
                int valueFormat = u16(t, sub + 4);
                value(t, format == 1 ? sub + 6 : sub + 8 + index * valueSize(valueFormat), valueFormat, glyph);
                return at + 1;
            }
            case 2 -> {
                return pair(c, sub, index, at);
            }
            case 3 -> {
                return cursive(c, sub, index, at);
            }
            case 4, 5, 6 -> {
                return attach(c, type, sub, index, at);
            }
            default -> {
                return -1;
            }
        }
    }

    private int pair(Context c, int sub, int index, int at) {
        ByteBuffer t = c.table;
        int second = next(c, at);
        if (second < 0) {
            return -1;
        }
        Glyph left = c.glyphs.get(at);
        Glyph right = c.glyphs.get(second);
        int first = u16(t, sub + 4);
        int other = u16(t, sub + 6);
        int record = -1;
        if (u16(t, sub) == 1) {
            int set = sub + u16(t, sub + 10 + index * 2);
            int size = 2 + valueSize(first) + valueSize(other);
            for (int i = 0; i < u16(t, set) && record < 0; i++) {
                if (u16(t, set + 2 + i * size) == right.id) {
                    record = set + 4 + i * size;
                }
            }
        } else {
            int class1 = classOf(t, sub + u16(t, sub + 8), left.id);
            int class2 = classOf(t, sub + u16(t, sub + 10), right.id);
            if (class1 < u16(t, sub + 12) && class2 < u16(t, sub + 14)) {
                record = sub + 16 + (class1 * u16(t, sub + 14) + class2) * (valueSize(first) + valueSize(other));
            }
        }
        if (record < 0) {
            return -1;
        }
        value(t, record, first, left);
        value(t, record + valueSize(first), other, right);
        return other != 0 ? second + 1 : second;
    }

    private static int[] anchor(ByteBuffer t, int table) {
        return new int[] {t.getShort(table + 2), t.getShort(table + 4)};
    }

    /** Kursive Verbindung für die Leserichtung von rechts nach links. */
    private int cursive(Context c, int sub, int index, int at) {
        ByteBuffer t = c.table;
        int before = previous(c, at);
        if (before < 0 || u16(t, sub + 6 + index * 4) == 0) {
            return -1;
        }
        Glyph left = c.glyphs.get(before);
        int leftIndex = coverage(t, sub + u16(t, sub + 2), left.id);
        if (leftIndex < 0 || u16(t, sub + 8 + leftIndex * 4) == 0) {
            return -1;
        }
        Glyph right = c.glyphs.get(at);
        int[] entry = anchor(t, sub + u16(t, sub + 6 + index * 4));
        int[] exit = anchor(t, sub + u16(t, sub + 8 + leftIndex * 4));
        int shift = exit[0] + left.xOffset;
        left.xAdvance -= shift;
        left.xOffset -= shift;
        right.xAdvance = entry[0] + right.xOffset;
        if ((c.flag & RIGHT_TO_LEFT) != 0) {
            left.cursiveParent = at;
            left.yOffset = entry[1] - exit[1];
        } else {
            right.cursiveParent = before;
            right.yOffset = exit[1] - entry[1];
        }
        return at + 1;
    }

    private int attach(Context c, int type, int sub, int index, int at) {
        ByteBuffer t = c.table;
        Glyph mark = c.glyphs.get(at);
        int base = at - 1;
        if (type == 6) {
            base = previous(c, at);
            if (base < 0 || glyphClass(c.glyphs.get(base).id) != OpenTypeFontFile.GLYPH_CLASS_MARK
                    || c.glyphs.get(base).ligature == mark.ligature && mark.ligature != 0
                    && c.glyphs.get(base).component != mark.component) {
                return -1;
            }
        } else {
            while (base >= 0 && glyphClass(c.glyphs.get(base).id) == OpenTypeFontFile.GLYPH_CLASS_MARK) {
                base--;
            }
        }
        if (base < 0) {
            return -1;
        }
        Glyph target = c.glyphs.get(base);
        int baseIndex = coverage(t, sub + u16(t, sub + 4), target.id);
        if (baseIndex < 0) {
            return -1;
        }
        int classes = u16(t, sub + 6);
        int marks = sub + u16(t, sub + 8);
        int bases = sub + u16(t, sub + 10);
        int markClass = u16(t, marks + 2 + index * 4);
        int anchorTable;
        if (type == 5) {
            int attach = bases + u16(t, bases + 2 + baseIndex * 2);
            int components = u16(t, attach);
            int component = mark.ligature == target.ligature && mark.ligature != 0
                    ? Math.min(mark.component, components - 1) : components - 1;
            int offset = u16(t, attach + 2 + (component * classes + markClass) * 2);
            anchorTable = offset == 0 ? -1 : attach + offset;
        } else {
            int offset = u16(t, bases + 2 + (baseIndex * classes + markClass) * 2);
            anchorTable = offset == 0 ? -1 : bases + offset;
        }
        if (anchorTable < 0) {
            return -1;
        }
        int[] baseAnchor = anchor(t, anchorTable);
        int[] markAnchor = anchor(t, marks + u16(t, marks + 4 + index * 4));
        mark.attachedTo = base;
        mark.anchorDx = baseAnchor[0] - markAnchor[0];
        mark.anchorDy = baseAnchor[1] - markAnchor[1];
        return at + 1;
    }
}
