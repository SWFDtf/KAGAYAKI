package de.swfdtf.platform;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Abstrakter Syntaxbaum eines binären USB-HID-Report-Deskriptors ({@code #2450}) in reinem Java — gedacht für
 * beliebige Spezialcontroller (HOTAS, Lenkräder, Pedale), deren Layout erst zur Laufzeit bekannt ist.
 *
 * <p>Der Parser versteht Short- und Long-Items, Global-Items (Usage Page, Logical/Physical Min/Max, Unit,
 * Unit Exponent, Report Size/Count/ID, Push/Pop), Local-Items (Usage, Usage Min/Max inkl. erweiterter 32-Bit-Usages,
 * Delimiter) sowie Collections und die Main-Items Input/Output/Feature. Aus dem Baum lassen sich
 * {@linkplain #axes() Achsen} (Usage Pages {@code 0x01} Generic Desktop und {@code 0x02} Simulation Controls) und
 * {@linkplain #buttons() Buttons} (Usage Page {@code 0x09}) mit exakten Bit-Offsets ableiten und aus Reports lesen.
 * Bit-Offsets zählen ab dem Ende des Report-ID-Bytes; {@code readAxis}/{@code readButton} erwarten den vollständigen
 * Report (inklusive ID-Byte, falls {@link #usesReportIds()}).</p>
 */
public final class HidDescriptorAst {

    /** Usage Page Generic Desktop. */
    public static final int PAGE_GENERIC_DESKTOP = 0x01;
    /** Usage Page Simulation Controls (Lenkrad, Gas, Bremse, Kupplung, Ruder, Schub …). */
    public static final int PAGE_SIMULATION = 0x02;
    /** Usage Page Button. */
    public static final int PAGE_BUTTON = 0x09;
    /** Usage Hat Switch auf Generic Desktop. */
    public static final int USAGE_HAT_SWITCH = 0x39;

    /** Knoten des Baums: {@link Collection} oder {@link Field}. */
    public sealed interface Node permits Collection, Field {
    }

    /**
     * Eine Usage mit Page.
     *
     * @param page Usage Page
     * @param id   Usage-ID
     */
    public record Usage(int page, int id) {
    }

    /**
     * Eine Collection ({@code 0xA1 … 0xC0}).
     *
     * @param collectionType Typ (0 Physical, 1 Application, 2 Logical …)
     * @param usage          Usage der Collection (Page {@code 0} und ID {@code 0}, falls nicht angegeben)
     * @param children       Kindknoten in Deskriptor-Reihenfolge
     */
    public record Collection(int collectionType, Usage usage, List<Node> children) implements Node {

        /**
         * Kopiert die Kinder unveränderlich.
         *
         * @param collectionType Typ
         * @param usage          Usage
         * @param children       Kinder
         */
        public Collection {
            children = List.copyOf(children);
        }
    }

    /** Typ eines Main-Item-Felds. */
    public enum ReportType {
        /** Input-Report. */
        INPUT,
        /** Output-Report. */
        OUTPUT,
        /** Feature-Report. */
        FEATURE
    }

    /**
     * Ein Input-/Output-/Feature-Item.
     *
     * @param type         Report-Typ
     * @param reportId     Report-ID ({@code 0} ohne IDs)
     * @param usages       Usage je Element (leer bei Konstant-Feldern); kürzer als {@code count} = letzte wiederholt
     * @param bitOffset    Bit-Offset hinter dem Report-ID-Byte
     * @param bitSize      Bits je Element
     * @param count        Anzahl Elemente
     * @param logicalMin   logisches Minimum
     * @param logicalMax   logisches Maximum
     * @param physicalMin  physikalisches Minimum (Standard: logisches Minimum)
     * @param physicalMax  physikalisches Maximum (Standard: logisches Maximum)
     * @param unit         Unit-Code
     * @param unitExponent Unit-Exponent (vorzeichenbehaftet, 4 Bit)
     * @param flags        Main-Item-Flags (Bit 0 Konstant, Bit 1 Variable, Bit 2 Relativ)
     */
    public record Field(ReportType type, int reportId, List<Usage> usages, int bitOffset, int bitSize, int count,
                        int logicalMin, int logicalMax, int physicalMin, int physicalMax, int unit,
                        int unitExponent, int flags) implements Node {

        /**
         * Kopiert die Usages unveränderlich.
         *
         * @param type         Report-Typ
         * @param reportId     Report-ID
         * @param usages       Usages
         * @param bitOffset    Bit-Offset
         * @param bitSize      Bits je Element
         * @param count        Anzahl
         * @param logicalMin   logisches Minimum
         * @param logicalMax   logisches Maximum
         * @param physicalMin  physikalisches Minimum
         * @param physicalMax  physikalisches Maximum
         * @param unit         Unit
         * @param unitExponent Unit-Exponent
         * @param flags        Flags
         */
        public Field {
            usages = List.copyOf(usages);
        }

        /**
         * Ob das Feld konstant (Padding) ist.
         *
         * @return {@code true} bei Konstante
         */
        public boolean isConstant() {
            return (flags & 1) != 0;
        }

        /**
         * Ob das Feld ein Variable-Feld ist (ein Wert je Usage; sonst Array).
         *
         * @return {@code true} bei Variable
         */
        public boolean isVariable() {
            return (flags & 2) != 0;
        }

        /**
         * Usage des Elements {@code index}.
         *
         * @param index Elementindex
         * @return Usage oder {@code null}, wenn das Feld keine Usages hat
         */
        public Usage usage(int index) {
            return usages.isEmpty() ? null : usages.get(Math.min(index, usages.size() - 1));
        }
    }

    /**
     * Eine Achse (analoger Wert oder Hat-Switch) als Bitfeld.
     *
     * @param usage       Usage (Page {@code 0x01} oder {@code 0x02})
     * @param reportId    Report-ID
     * @param bitOffset   Bit-Offset hinter dem Report-ID-Byte
     * @param bitSize     Breite in Bits
     * @param logicalMin  logisches Minimum
     * @param logicalMax  logisches Maximum
     * @param physicalMin physikalisches Minimum
     * @param physicalMax physikalisches Maximum
     * @param relative    ob der Wert relativ ist
     */
    public record Axis(Usage usage, int reportId, int bitOffset, int bitSize, int logicalMin, int logicalMax,
                       int physicalMin, int physicalMax, boolean relative) {

        /**
         * Ob die Achse vorzeichenbehaftet gelesen wird.
         *
         * @return {@code true} bei negativem logischem Minimum
         */
        public boolean signed() {
            return logicalMin < 0;
        }

        /**
         * Ob es der Hat-Switch ist.
         *
         * @return {@code true} bei {@code 0x01:0x39}
         */
        public boolean isHat() {
            return usage.page() == PAGE_GENERIC_DESKTOP && usage.id() == USAGE_HAT_SWITCH;
        }
    }

    /**
     * Ein Button als einzelnes Bit.
     *
     * @param number    Button-Nummer (Usage-ID auf Page {@code 0x09}, ab 1)
     * @param reportId  Report-ID
     * @param bitOffset Bit-Offset hinter dem Report-ID-Byte
     */
    public record Button(int number, int reportId, int bitOffset) {
    }

    private final List<Node> roots;
    private final boolean usesReportIds;
    private final List<Field> fields;

    private HidDescriptorAst(List<Node> roots, boolean usesReportIds, List<Field> fields) {
        this.roots = List.copyOf(roots);
        this.usesReportIds = usesReportIds;
        this.fields = List.copyOf(fields);
    }

    /**
     * Liefert die Wurzelknoten (Top-Level-Collections).
     *
     * @return Knoten
     */
    public List<Node> roots() {
        return roots;
    }

    /**
     * Ob der Deskriptor Report-IDs nutzt.
     *
     * @return {@code true}, wenn Byte 0 eines Reports die ID ist
     */
    public boolean usesReportIds() {
        return usesReportIds;
    }

    /**
     * Liefert alle Felder in Deskriptor-Reihenfolge (flach).
     *
     * @return Felder
     */
    public List<Field> fields() {
        return fields;
    }

    /**
     * Liefert alle Input-Achsen (Variable-Felder auf Usage Page {@code 0x01}/{@code 0x02}).
     *
     * @return Achsen in Deskriptor-Reihenfolge
     */
    public List<Axis> axes() {
        List<Axis> result = new ArrayList<>();
        for (Field f : fields) {
            if (f.type() != ReportType.INPUT || f.isConstant() || !f.isVariable()) {
                continue;
            }
            for (int i = 0; i < f.count(); i++) {
                Usage u = f.usage(i);
                if (u != null && (u.page() == PAGE_GENERIC_DESKTOP || u.page() == PAGE_SIMULATION)) {
                    result.add(new Axis(u, f.reportId(), f.bitOffset() + i * f.bitSize(), f.bitSize(),
                            f.logicalMin(), f.logicalMax(), f.physicalMin(), f.physicalMax(),
                            (f.flags() & 4) != 0));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * Liefert alle Input-Buttons (Variable-Felder auf Usage Page {@code 0x09}, je 1 Bit).
     *
     * @return Buttons in Deskriptor-Reihenfolge
     */
    public List<Button> buttons() {
        List<Button> result = new ArrayList<>();
        for (Field f : fields) {
            if (f.type() != ReportType.INPUT || f.isConstant() || !f.isVariable() || f.bitSize() != 1) {
                continue;
            }
            for (int i = 0; i < f.count(); i++) {
                Usage u = f.usage(i);
                if (u != null && u.page() == PAGE_BUTTON) {
                    result.add(new Button(u.id(), f.reportId(), f.bitOffset() + i));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * Sucht eine Achse.
     *
     * @param page Usage Page
     * @param id   Usage-ID
     * @return Achse oder {@code null}
     */
    public Axis findAxis(int page, int id) {
        for (Axis a : axes()) {
            if (a.usage().page() == page && a.usage().id() == id) {
                return a;
            }
        }
        return null;
    }

    /**
     * Liest den Rohwert einer Achse (vorzeichenerweitert, wenn {@link Axis#signed()}).
     *
     * @param report vollständiger Report
     * @param axis   Achse
     * @return Wert
     * @throws IllegalArgumentException wenn der Report zu kurz ist
     */
    public long readAxis(byte[] report, Axis axis) {
        long raw = bits(report, axis.bitOffset(), axis.bitSize());
        if (axis.signed() && axis.bitSize() < 64 && (raw >>> (axis.bitSize() - 1) & 1L) != 0) {
            raw |= -1L << axis.bitSize();
        }
        return raw;
    }

    /**
     * Liest den Pegel eines Buttons.
     *
     * @param report vollständiger Report
     * @param button Button
     * @return {@code true}, wenn gedrückt
     * @throws IllegalArgumentException wenn der Report zu kurz ist
     */
    public boolean readButton(byte[] report, Button button) {
        return bits(report, button.bitOffset(), 1) != 0;
    }

    private long bits(byte[] report, int bitOffset, int bitSize) {
        int start = bitOffset + (usesReportIds ? 8 : 0);
        if (start + bitSize > report.length * 8) {
            throw new IllegalArgumentException("Report zu kurz: " + report.length + " Bytes");
        }
        long raw = 0;
        for (int i = 0; i < bitSize; i++) {
            int b = start + i;
            if ((report[b >>> 3] >>> (b & 7) & 1) != 0) {
                raw |= 1L << i;
            }
        }
        return raw;
    }

    private static final class Globals {
        int usagePage;
        int logicalMin;
        int logicalMax;
        int physicalMin;
        int physicalMax;
        int unit;
        int unitExponent;
        int reportSize;
        int reportId;
        int reportCount;

        Globals copy() {
            Globals g = new Globals();
            g.usagePage = usagePage;
            g.logicalMin = logicalMin;
            g.logicalMax = logicalMax;
            g.physicalMin = physicalMin;
            g.physicalMax = physicalMax;
            g.unit = unit;
            g.unitExponent = unitExponent;
            g.reportSize = reportSize;
            g.reportId = reportId;
            g.reportCount = reportCount;
            return g;
        }
    }

    /**
     * Parst einen Report-Deskriptor.
     *
     * @param descriptor Roh-Bytes
     * @return Syntaxbaum
     * @throws IllegalArgumentException bei abgeschnittenen Items, Pop ohne Push, unbalancierten Collections oder
     *                                  Delimitern
     */
    public static HidDescriptorAst parse(byte[] descriptor) {
        List<Node> roots = new ArrayList<>();
        List<Field> allFields = new ArrayList<>();
        Deque<List<Node>> openChildren = new ArrayDeque<>();
        Deque<int[]> openTypes = new ArrayDeque<>();
        Deque<Usage> openUsages = new ArrayDeque<>();
        Map<String, Integer> cursor = new HashMap<>();
        Deque<Globals> stack = new ArrayDeque<>();
        Globals g = new Globals();
        boolean usesIds = false;
        List<Usage> usages = new ArrayList<>();
        int usageMin = -1;
        int usageMax = -1;
        boolean inDelimiter = false;
        boolean delimiterTaken = false;
        int pos = 0;
        while (pos < descriptor.length) {
            int prefix = descriptor[pos] & 0xFF;
            if (prefix == 0xFE) {
                if (pos + 2 >= descriptor.length) {
                    throw new IllegalArgumentException("Abgeschnittenes Long-Item bei " + pos);
                }
                pos += 3 + (descriptor[pos + 1] & 0xFF);
                continue;
            }
            int size = (prefix & 3) == 3 ? 4 : prefix & 3;
            if (pos + size >= descriptor.length) {
                throw new IllegalArgumentException("Abgeschnittenes Item bei " + pos);
            }
            long unsignedLong = 0;
            for (int i = 0; i < size; i++) {
                unsignedLong |= (long) (descriptor[pos + 1 + i] & 0xFF) << (8 * i);
            }
            int unsigned = (int) unsignedLong;
            int signed = size == 0 || size == 4 ? unsigned : (unsigned << (32 - 8 * size)) >> (32 - 8 * size);
            int type = (prefix >>> 2) & 3;
            int tag = prefix >>> 4;
            int itemPos = pos;
            pos += 1 + size;
            if (type == 1) {
                switch (tag) {
                    case 0 -> g.usagePage = unsigned;
                    case 1 -> g.logicalMin = signed;
                    case 2 -> g.logicalMax = g.logicalMin < 0 ? signed : unsigned;
                    case 3 -> g.physicalMin = signed;
                    case 4 -> g.physicalMax = g.physicalMin < 0 ? signed : unsigned;
                    case 5 -> g.unitExponent = (unsigned & 0x8) != 0 ? (unsigned & 0xF) - 16 : unsigned & 0xF;
                    case 6 -> g.unit = unsigned;
                    case 7 -> g.reportSize = unsigned;
                    case 8 -> {
                        g.reportId = unsigned;
                        usesIds = true;
                    }
                    case 9 -> g.reportCount = unsigned;
                    case 10 -> stack.push(g.copy());
                    case 11 -> {
                        if (stack.isEmpty()) {
                            throw new IllegalArgumentException("Pop ohne Push bei " + itemPos);
                        }
                        g = stack.pop();
                    }
                    default -> {
                        // reserviert
                    }
                }
            } else if (type == 2) {
                Usage fromItem = size == 4
                        ? new Usage(unsigned >>> 16 != 0 ? unsigned >>> 16 : g.usagePage, unsigned & 0xFFFF)
                        : new Usage(g.usagePage, unsigned);
                switch (tag) {
                    case 0 -> {
                        if (!inDelimiter || !delimiterTaken) {
                            usages.add(fromItem);
                            delimiterTaken = inDelimiter;
                        }
                    }
                    case 1 -> usageMin = fromItem.id();
                    case 2 -> {
                        usageMax = fromItem.id();
                        for (int u = Math.max(0, usageMin); u <= usageMax && usageMin >= 0; u++) {
                            usages.add(new Usage(fromItem.page(), u));
                        }
                        usageMin = -1;
                        usageMax = -1;
                    }
                    case 10 -> {
                        if (unsigned == 1) {
                            if (inDelimiter) {
                                throw new IllegalArgumentException("Verschachtelter Delimiter bei " + itemPos);
                            }
                            inDelimiter = true;
                            delimiterTaken = false;
                        } else {
                            if (!inDelimiter) {
                                throw new IllegalArgumentException("Delimiter-Ende ohne Anfang bei " + itemPos);
                            }
                            inDelimiter = false;
                        }
                    }
                    default -> {
                        // Designator-/String-Indizes sind für das Bit-Layout irrelevant.
                    }
                }
            } else if (type == 0) {
                ReportType rt = switch (tag) {
                    case 8 -> ReportType.INPUT;
                    case 9 -> ReportType.OUTPUT;
                    case 11 -> ReportType.FEATURE;
                    default -> null;
                };
                if (rt != null) {
                    String key = rt + ":" + g.reportId;
                    int offset = cursor.getOrDefault(key, 0);
                    boolean constant = (unsigned & 1) != 0;
                    boolean noPhysical = g.physicalMin == 0 && g.physicalMax == 0;
                    int pMin = noPhysical ? g.logicalMin : g.physicalMin;
                    int pMax = noPhysical ? g.logicalMax : g.physicalMax;
                    Field field = new Field(rt, g.reportId, constant ? List.of() : usages, offset, g.reportSize,
                            g.reportCount, g.logicalMin, g.logicalMax, pMin, pMax, g.unit, g.unitExponent,
                            unsigned);
                    cursor.put(key, offset + g.reportSize * g.reportCount);
                    allFields.add(field);
                    (openChildren.isEmpty() ? roots : openChildren.peek()).add(field);
                } else if (tag == 10) {
                    openUsages.push(usages.isEmpty() ? new Usage(0, 0) : usages.get(0));
                    openTypes.push(new int[] {unsigned});
                    openChildren.push(new ArrayList<>());
                } else if (tag == 12) {
                    if (openChildren.isEmpty()) {
                        throw new IllegalArgumentException("End Collection ohne Collection bei " + itemPos);
                    }
                    Collection collection = new Collection(openTypes.pop()[0], openUsages.pop(),
                            openChildren.pop());
                    (openChildren.isEmpty() ? roots : openChildren.peek()).add(collection);
                }
                usages = new ArrayList<>();
                usageMin = -1;
                usageMax = -1;
                if (inDelimiter) {
                    throw new IllegalArgumentException("Delimiter nicht geschlossen vor Item bei " + itemPos);
                }
            }
        }
        if (!openChildren.isEmpty()) {
            throw new IllegalArgumentException("Unbalancierte Collections: " + openChildren.size());
        }
        return new HidDescriptorAst(roots, usesIds, allFields);
    }
}
