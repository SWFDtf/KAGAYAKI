package de.swfdtf.platform;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Geparster HID-Report-Deskriptor ({@code #2424}) nach USB HID 1.11 §6.2.2 in reinem Java: Short-Items (Main,
 * Global inkl. Push/Pop, Local), Long-Items werden übersprungen. Liefert je Report-Typ und Report-ID die Felder
 * mit Bit-Offset, Bitbreite, Anzahl, Usages und logischem Wertebereich sowie die Report-Längen.
 *
 * @param fields          alle Felder in Deskriptor-Reihenfolge
 * @param usesReportIds   ob der Deskriptor Report-IDs nutzt (dann ist Byte 0 eines Reports die ID)
 * @param topLevelUsagePage Usage-Page der ersten Application-Collection
 * @param topLevelUsage   Usage der ersten Application-Collection
 */
public record HidReportDescriptor(List<Field> fields, boolean usesReportIds, int topLevelUsagePage,
                                  int topLevelUsage) {

    /** Report-Typ eines Felds. */
    public enum ReportType {
        /** Input-Report (Gerät → Host). */
        INPUT,
        /** Output-Report (Host → Gerät). */
        OUTPUT,
        /** Feature-Report (bidirektional). */
        FEATURE
    }

    /**
     * Ein Main-Item-Feld.
     *
     * @param type        Report-Typ
     * @param reportId    Report-ID (0 ohne IDs)
     * @param usagePage   Usage-Page
     * @param usages      Usages je Element (leer bei Konstant-/Padding-Feldern)
     * @param bitOffset   Bit-Offset hinter dem Report-ID-Byte
     * @param bitSize     Bits je Element
     * @param count       Anzahl Elemente
     * @param logicalMin  logisches Minimum
     * @param logicalMax  logisches Maximum
     * @param flags       Main-Item-Flags (Bit 0 = Konstant, Bit 1 = Variable, Bit 2 = Relativ)
     */
    public record Field(ReportType type, int reportId, int usagePage, List<Integer> usages, int bitOffset,
                        int bitSize, int count, int logicalMin, int logicalMax, int flags) {

        /**
         * Kopiert die Usages unveränderlich.
         *
         * @param type       Report-Typ
         * @param reportId   Report-ID
         * @param usagePage  Usage-Page
         * @param usages     Usages
         * @param bitOffset  Bit-Offset
         * @param bitSize    Bits je Element
         * @param count      Anzahl
         * @param logicalMin logisches Minimum
         * @param logicalMax logisches Maximum
         * @param flags      Flags
         */
        public Field {
            usages = List.copyOf(usages);
        }

        /**
         * Ob es ein Konstant-/Padding-Feld ist.
         *
         * @return {@code true} bei Konstante
         */
        public boolean isConstant() {
            return (flags & 1) != 0;
        }

        /**
         * Usage des Elements {@code index} (letzte Usage wird wiederholt, wie in der HID-Spezifikation).
         *
         * @param index Elementindex
         * @return Usage oder {@code -1}
         */
        public int usage(int index) {
            if (usages.isEmpty()) {
                return -1;
            }
            return usages.get(Math.min(index, usages.size() - 1));
        }

        /**
         * Liest Element {@code index} aus einem Report (inkl. Report-ID-Byte, falls genutzt).
         * Vorzeichenbehaftet, wenn {@link #logicalMin()} negativ ist.
         *
         * @param report        Report-Bytes
         * @param index         Elementindex
         * @param usesReportIds ob Byte 0 die Report-ID ist
         * @return Wert
         */
        public long value(byte[] report, int index, boolean usesReportIds) {
            if (index < 0 || index >= count) {
                throw new IndexOutOfBoundsException(index);
            }
            int bit = bitOffset + index * bitSize + (usesReportIds ? 8 : 0);
            long raw = 0;
            for (int i = 0; i < bitSize; i++) {
                int b = bit + i;
                if ((report[b >>> 3] >>> (b & 7) & 1) != 0) {
                    raw |= 1L << i;
                }
            }
            if (logicalMin < 0 && bitSize < 64 && (raw >>> (bitSize - 1) & 1L) != 0) {
                raw |= -1L << bitSize;
            }
            return raw;
        }
    }

    /**
     * Kopiert die Felder unveränderlich.
     *
     * @param fields            Felder
     * @param usesReportIds     Report-IDs genutzt
     * @param topLevelUsagePage Usage-Page
     * @param topLevelUsage     Usage
     */
    public HidReportDescriptor {
        fields = List.copyOf(fields);
    }

    private static final class Globals {
        int usagePage;
        int logicalMin;
        int logicalMax;
        int reportSize;
        int reportId;
        int reportCount;

        Globals copy() {
            Globals g = new Globals();
            g.usagePage = usagePage;
            g.logicalMin = logicalMin;
            g.logicalMax = logicalMax;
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
     * @return geparster Deskriptor
     * @throws IllegalArgumentException bei abgeschnittenen Items, Pop ohne Push oder unbalancierten Collections
     */
    public static HidReportDescriptor parse(byte[] descriptor) {
        List<Field> fields = new ArrayList<>();
        Map<String, Integer> bitCursor = new TreeMap<>();
        Deque<Globals> globalStack = new ArrayDeque<>();
        Globals g = new Globals();
        List<Integer> usages = new ArrayList<>();
        int usageMin = -1;
        boolean usesIds = false;
        int depth = 0;
        int topPage = 0;
        int topUsage = 0;
        boolean topSet = false;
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
            int unsigned = 0;
            for (int i = 0; i < size; i++) {
                unsigned |= (descriptor[pos + 1 + i] & 0xFF) << (8 * i);
            }
            int signed = size == 0 || size == 4 ? unsigned : (unsigned << (32 - 8 * size)) >> (32 - 8 * size);
            int type = (prefix >>> 2) & 3;
            int tag = prefix >>> 4;
            pos += 1 + size;
            if (type == 1) {
                switch (tag) {
                    case 0 -> g.usagePage = unsigned;
                    case 1 -> g.logicalMin = signed;
                    case 2 -> g.logicalMax = g.logicalMin < 0 ? signed : unsigned;
                    case 7 -> g.reportSize = unsigned;
                    case 8 -> {
                        g.reportId = unsigned;
                        usesIds = true;
                    }
                    case 9 -> g.reportCount = unsigned;
                    case 10 -> globalStack.push(g.copy());
                    case 11 -> {
                        if (globalStack.isEmpty()) {
                            throw new IllegalArgumentException("Pop ohne Push bei " + (pos - 1 - size));
                        }
                        g = globalStack.pop();
                    }
                    default -> {
                        // Physical Min/Max, Unit, Unit Exponent: für das Bit-Layout irrelevant.
                    }
                }
            } else if (type == 2) {
                int usage = size == 4 ? unsigned & 0xFFFF : unsigned;
                switch (tag) {
                    case 0 -> usages.add(usage);
                    case 1 -> usageMin = usage;
                    case 2 -> {
                        for (int u = Math.max(0, usageMin); u <= usage; u++) {
                            usages.add(u);
                        }
                        usageMin = -1;
                    }
                    default -> {
                        // Designator/String-Indizes werden nicht benötigt.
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
                    String key = rt.name() + ":" + g.reportId;
                    int offset = bitCursor.getOrDefault(key, 0);
                    boolean constant = (unsigned & 1) != 0;
                    fields.add(new Field(rt, g.reportId, g.usagePage, constant ? List.of() : usages, offset,
                            g.reportSize, g.reportCount, g.logicalMin, g.logicalMax, unsigned));
                    bitCursor.put(key, offset + g.reportSize * g.reportCount);
                } else if (tag == 10) {
                    if (depth == 0 && !topSet && unsigned == 1) {
                        topPage = g.usagePage;
                        topUsage = usages.isEmpty() ? 0 : usages.get(0);
                        topSet = true;
                    }
                    depth++;
                } else if (tag == 12) {
                    if (--depth < 0) {
                        throw new IllegalArgumentException("End Collection ohne Collection");
                    }
                }
                usages = new ArrayList<>();
                usageMin = -1;
            }
        }
        if (depth != 0) {
            throw new IllegalArgumentException("Unbalancierte Collections: " + depth);
        }
        return new HidReportDescriptor(fields, usesIds, topPage, topUsage);
    }

    /**
     * Felder eines Reports.
     *
     * @param type     Report-Typ
     * @param reportId Report-ID
     * @return Felder in Deskriptor-Reihenfolge
     */
    public List<Field> fields(ReportType type, int reportId) {
        return fields.stream().filter(f -> f.type() == type && f.reportId() == reportId).toList();
    }

    /**
     * Länge eines Reports in Bytes inkl. Report-ID-Byte (falls genutzt).
     *
     * @param type     Report-Typ
     * @param reportId Report-ID
     * @return Bytes ({@code 0}, wenn es den Report nicht gibt)
     */
    public int reportLength(ReportType type, int reportId) {
        int bits = 0;
        boolean any = false;
        for (Field f : fields(type, reportId)) {
            bits = Math.max(bits, f.bitOffset() + f.bitSize() * f.count());
            any = true;
        }
        return any ? (bits + 7) / 8 + (usesReportIds ? 1 : 0) : 0;
    }

    /**
     * Größte Report-Länge über alle Typen und IDs.
     *
     * @return Bytes
     */
    public int maxReportLength() {
        int max = 0;
        for (Field f : fields) {
            max = Math.max(max, reportLength(f.type(), f.reportId()));
        }
        return max;
    }

    /**
     * Sucht das erste Feld mit der Usage.
     *
     * @param type      Report-Typ
     * @param usagePage Usage-Page
     * @param usage     Usage
     * @return Feld oder {@code null}
     */
    public Field findField(ReportType type, int usagePage, int usage) {
        for (Field f : fields) {
            if (f.type() == type && f.usagePage() == usagePage && f.usages().contains(usage)) {
                return f;
            }
        }
        return null;
    }

    /**
     * Liest den Wert einer Usage aus einem Report.
     *
     * @param report    Report-Bytes
     * @param type      Report-Typ
     * @param usagePage Usage-Page
     * @param usage     Usage
     * @return Wert
     * @throws IllegalArgumentException wenn die Usage nicht im Report liegt
     */
    public long read(byte[] report, ReportType type, int usagePage, int usage) {
        int id = usesReportIds ? Byte.toUnsignedInt(report[0]) : 0;
        for (Field f : fields(type, id)) {
            if (f.usagePage() == usagePage) {
                int idx = f.usages().indexOf(usage);
                if (idx >= 0 && idx < f.count()) {
                    return f.value(report, idx, usesReportIds);
                }
            }
        }
        throw new IllegalArgumentException("Usage 0x" + Integer.toHexString(usagePage) + ":0x"
                + Integer.toHexString(usage) + " nicht in Report " + id);
    }
}
