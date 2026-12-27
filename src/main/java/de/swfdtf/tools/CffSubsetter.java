package de.swfdtf.tools;

import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntUnaryOperator;

/**
 * Kürzt eine {@code CFF }-Tabelle ({@code #1997}), auch CID-keyed wie bei CJK-OTF. Die Glyph-IDs bleiben erhalten:
 * Nicht benötigte CharStrings werden zu {@code endchar}, nicht erreichte Unterprogramme zu {@code return}; danach
 * werden die Offsets in Top-, Font- und Private-DICTs angepasst. Charset, Encoding und FDSelect bleiben unverändert.
 */
final class CffSubsetter {

    private static final int CHARSET = 15;
    private static final int ENCODING = 16;
    private static final int CHAR_STRINGS = 17;
    private static final int PRIVATE = 18;
    private static final int SUBRS = 19;
    private static final int FD_ARRAY = 0x0C24;
    private static final int FD_SELECT = 0x0C25;
    private static final byte[] ENDCHAR = {14};
    private static final byte[] RETURN = {11};

    private record Entry(int operator, byte[] operands, int[] values) {
    }

    private record Index(List<byte[]> items, int start, int end) {
    }

    /** Ersetzt den Bereich {@code [start, end)}; die Länge des Ergebnisses hängt nicht von den Offsets ab. */
    private interface Writer {
        byte[] write(IntUnaryOperator map);
    }

    private record Region(int start, int end, int length, Writer writer) {
    }

    private final byte[] cff;
    private Index globalSubrs;
    private final List<Index> localSubrs = new ArrayList<>();
    private final Set<Integer> usedGlobal = new HashSet<>();
    private final List<Set<Integer>> usedLocal = new ArrayList<>();
    private final Deque<Integer> stack = new ArrayDeque<>();
    private int stems;

    private CffSubsetter(byte[] cff) {
        this.cff = cff;
    }

    /**
     * @param cff  Inhalt der {@code CFF }-Tabelle
     * @param keep zu erhaltende Glyph-IDs (inklusive 0)
     * @return gekürzte Tabelle
     * @throws IllegalArgumentException bei beschädigten oder nicht unterstützten Daten
     */
    static byte[] subset(byte[] cff, Set<Integer> keep) {
        try {
            return new CffSubsetter(cff).run(keep);
        } catch (IndexOutOfBoundsException | java.util.NoSuchElementException e) {
            throw new IllegalArgumentException("Beschädigte CFF-Daten: " + e, e);
        }
    }

    private byte[] run(Set<Integer> keep) {
        Index names = index(cff[2] & 0xFF);
        Index tops = index(names.end());
        Index strings = index(tops.end());
        globalSubrs = index(strings.end());
        if (tops.items().size() != 1) {
            throw new IllegalArgumentException("CFF mit mehreren Schriften wird nicht unterstützt");
        }
        List<Entry> top = dict(tops.items().get(0));
        Index charStrings = index(value(top, CHAR_STRINGS, 0));

        // Je Font-DICT (bei namensbasierten Schriften genau das Top-DICT) ein Private-DICT samt Unterprogrammen.
        Index fdArray = find(top, FD_ARRAY) == null ? null : index(value(top, FD_ARRAY, 0));
        List<List<Entry>> fontDicts = new ArrayList<>();
        if (fdArray == null) {
            fontDicts.add(top);
        } else {
            fdArray.items().forEach(item -> fontDicts.add(dict(item)));
        }
        Map<Integer, Region> regions = new TreeMap<>();
        for (List<Entry> fontDict : fontDicts) {
            Index subrs = null;
            Entry privateEntry = find(fontDict, PRIVATE);
            if (privateEntry != null && privateEntry.values()[0] > 0) {
                int size = privateEntry.values()[0];
                int offset = privateEntry.values()[1];
                List<Entry> entries = dict(Arrays.copyOfRange(cff, offset, offset + size));
                if (find(entries, SUBRS) != null) {
                    subrs = index(offset + value(entries, SUBRS, 0));
                }
                Index local = subrs;
                Writer writer = map -> write(entries, (op, values) -> op == SUBRS
                        ? new int[] {map.applyAsInt(local.start()) - map.applyAsInt(offset)} : null);
                regions.put(offset, new Region(offset, offset + size, writer.write(p -> p).length, writer));
            }
            localSubrs.add(subrs);
            usedLocal.add(new HashSet<>());
        }

        byte[] fdSelect = fdArray == null ? null : fdSelect(value(top, FD_SELECT, 0), charStrings.items().size());
        List<byte[]> glyphs = new ArrayList<>(charStrings.items().size());
        for (int gid = 0; gid < charStrings.items().size(); gid++) {
            if (keep.contains(gid)) {
                stack.clear();
                stems = 0;
                walk(charStrings.items().get(gid), fdSelect == null ? 0 : fdSelect[gid] & 0xFF, 0);
                glyphs.add(charStrings.items().get(gid));
            } else {
                glyphs.add(ENDCHAR);
            }
        }

        add(regions, charStrings.start(), charStrings.end(), map -> index(glyphs));
        addSubrs(regions, globalSubrs, usedGlobal);
        for (int fd = 0; fd < localSubrs.size(); fd++) {
            if (localSubrs.get(fd) != null) {
                // Mehrere Font-DICTs dürfen sich Unterprogramme teilen.
                Set<Integer> used = new HashSet<>();
                for (int other = 0; other < localSubrs.size(); other++) {
                    if (localSubrs.get(other) != null && localSubrs.get(other).start() == localSubrs.get(fd).start()) {
                        used.addAll(usedLocal.get(other));
                    }
                }
                addSubrs(regions, localSubrs.get(fd), used);
            }
        }
        add(regions, tops.start(), tops.end(), map -> index(List.of(writeFontDict(top, map))));
        if (fdArray != null) {
            add(regions, fdArray.start(), fdArray.end(),
                    map -> index(fontDicts.stream().map(d -> writeFontDict(d, map)).toList()));
        }
        return assemble(regions.values().stream().sorted(Comparator.comparingInt(Region::start)).toList());
    }

    private byte[] assemble(List<Region> regions) {
        IntUnaryOperator map = position -> {
            int moved = position;
            for (Region region : regions) {
                if (region.end() <= position) {
                    moved += region.length() - (region.end() - region.start());
                }
            }
            return moved;
        };
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int copied = 0;
        for (Region region : regions) {
            if (region.start() < copied) {
                throw new IllegalArgumentException("CFF-Bereiche überlappen");
            }
            out.write(cff, copied, region.start() - copied);
            out.writeBytes(region.writer().write(map));
            copied = region.end();
        }
        out.write(cff, copied, cff.length - copied);
        return out.toByteArray();
    }

    private static void add(Map<Integer, Region> regions, int start, int end, Writer writer) {
        regions.put(start, new Region(start, end, writer.write(p -> p).length, writer));
    }

    private static void addSubrs(Map<Integer, Region> regions, Index subrs, Set<Integer> used) {
        if (subrs.items().isEmpty()) {
            return;
        }
        List<byte[]> items = new ArrayList<>(subrs.items().size());
        for (int i = 0; i < subrs.items().size(); i++) {
            items.add(used.contains(i) ? subrs.items().get(i) : RETURN);
        }
        add(regions, subrs.start(), subrs.end(), map -> index(items));
    }

    private static byte[] writeFontDict(List<Entry> dict, IntUnaryOperator map) {
        return write(dict, (op, values) -> switch (op) {
                case CHAR_STRINGS, FD_ARRAY, FD_SELECT -> new int[] {map.applyAsInt(values[0])};
                // 0..2 bzw. 0..1 sind vordefinierte Zeichensätze, keine Offsets.
                case CHARSET -> values[0] > 2 ? new int[] {map.applyAsInt(values[0])} : null;
                case ENCODING -> values[0] > 1 ? new int[] {map.applyAsInt(values[0])} : null;
                case PRIVATE -> {
                    // Größe des neu geschriebenen Private-DICT: die Differenz der Positionen um seinen Bereich.
                    int size = values[0];
                    int offset = values[1];
                    int newSize = size == 0 ? 0 : map.applyAsInt(offset + size) - map.applyAsInt(offset);
                    yield new int[] {newSize, map.applyAsInt(offset)};
                }
                default -> null;
            });
    }

    private interface Rewrite {
        int[] apply(int operator, int[] values);
    }

    /** Geänderte Operanden werden immer 5 Byte lang kodiert, damit die DICT-Länge von den Werten unabhängig ist. */
    private static byte[] write(List<Entry> dict, Rewrite rewrite) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Entry entry : dict) {
            int[] values = rewrite.apply(entry.operator(), entry.values());
            if (values == null) {
                out.writeBytes(entry.operands());
            } else {
                for (int v : values) {
                    out.write(29);
                    number(out, v, 4);
                }
            }
            number(out, entry.operator(), entry.operator() > 0xFF ? 2 : 1);
        }
        return out.toByteArray();
    }

    private static List<Entry> dict(byte[] data) {
        List<Entry> entries = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        int operandStart = 0;
        int i = 0;
        while (i < data.length) {
            int b = data[i] & 0xFF;
            if (b <= 21) {
                int operator = b == 12 ? 0x0C00 | data[i + 1] & 0xFF : b;
                entries.add(new Entry(operator, Arrays.copyOfRange(data, operandStart, i),
                        values.stream().mapToInt(Integer::intValue).toArray()));
                i += b == 12 ? 2 : 1;
                operandStart = i;
                values.clear();
            } else if (b == 30) {
                // Reelle Zahl: bis zum Halbbyte 0xF, als Offset kommt sie nicht vor.
                do {
                    i++;
                } while ((data[i] & 0x0F) != 0x0F && (data[i] & 0xF0) != 0xF0);
                i++;
                values.add(0);
            } else if (b == 29) {
                values.add((data[i + 1] & 0xFF) << 24 | (data[i + 2] & 0xFF) << 16 | (data[i + 3] & 0xFF) << 8
                        | data[i + 4] & 0xFF);
                i += 5;
            } else {
                i += operand(data, i, values::add);
            }
        }
        return entries;
    }

    private static int operand(byte[] data, int i, java.util.function.IntConsumer push) {
        int b = data[i] & 0xFF;
        if (b == 28) {
            push.accept((short) ((data[i + 1] & 0xFF) << 8 | data[i + 2] & 0xFF));
            return 3;
        }
        if (b >= 32 && b <= 246) {
            push.accept(b - 139);
            return 1;
        }
        if (b >= 247 && b <= 254) {
            int next = data[i + 1] & 0xFF;
            push.accept(b <= 250 ? (b - 247) * 256 + next + 108 : -(b - 251) * 256 - next - 108);
            return 2;
        }
        throw new IllegalArgumentException("Unbekannter CFF-Operand " + b);
    }

    private static Entry find(List<Entry> dict, int operator) {
        return dict.stream().filter(e -> e.operator() == operator).findFirst().orElse(null);
    }

    private static int value(List<Entry> dict, int operator, int position) {
        Entry entry = find(dict, operator);
        if (entry == null) {
            throw new IllegalArgumentException("CFF-Operator fehlt: " + operator);
        }
        return entry.values()[position];
    }

    private byte[] fdSelect(int offset, int glyphs) {
        byte[] fds = new byte[glyphs];
        int format = cff[offset] & 0xFF;
        if (format == 0) {
            System.arraycopy(cff, offset + 1, fds, 0, glyphs);
        } else if (format == 3) {
            int ranges = read(offset + 1, 2);
            for (int i = 0; i < ranges; i++) {
                int range = offset + 3 + i * 3;
                Arrays.fill(fds, read(range, 2), read(range + 3, 2), cff[range + 2]);
            }
        } else {
            throw new IllegalArgumentException("FDSelect-Format " + format);
        }
        return fds;
    }

    /** Folgt einem Type-2-CharString und merkt die erreichten Unterprogramme; {@code true} nach {@code endchar}. */
    private boolean walk(byte[] code, int fd, int depth) {
        if (depth > 10) {
            throw new IllegalArgumentException("CFF-Unterprogramme zu tief verschachtelt");
        }
        int i = 0;
        while (i < code.length) {
            int b = code[i] & 0xFF;
            if (b == 255) {
                stack.addLast((int) (short) ((code[i + 1] & 0xFF) << 8 | code[i + 2] & 0xFF));
                i += 5;
            } else if (b == 28 || b >= 32) {
                i += operand(code, i, stack::addLast);
            } else if (b == 10 || b == 29) {
                Index subrs = b == 10 ? localSubrs.get(fd) : globalSubrs;
                int count = subrs == null ? 0 : subrs.items().size();
                int subr = stack.removeLast() + (count < 1240 ? 107 : count < 33900 ? 1131 : 32768);
                (b == 10 ? usedLocal.get(fd) : usedGlobal).add(subr);
                i++;
                if (walk(subrs.items().get(subr), fd, depth + 1)) {
                    return true;
                }
            } else if (b == 11) {
                return false;
            } else if (b == 14) {
                return true;
            } else {
                i++;
                if (b == 12) {
                    int escaped = code[i++] & 0xFF;
                    // Nur Flex (34..37) und dotsection; Rechenoperatoren könnten Unterprogramm-Nummern erzeugen.
                    if (escaped != 0 && (escaped < 34 || escaped > 37)) {
                        throw new IllegalArgumentException("CharString-Operator 12 " + escaped);
                    }
                }
                if (b == 1 || b == 3 || b == 18 || b == 23 || b == 19 || b == 20) {
                    stems += stack.size() / 2;
                    if (b == 19 || b == 20) {
                        i += (stems + 7) / 8;
                    }
                }
                stack.clear();
            }
        }
        return false;
    }

    private int read(int position, int length) {
        int v = 0;
        for (int i = 0; i < length; i++) {
            v = v << 8 | cff[position + i] & 0xFF;
        }
        return v;
    }

    private Index index(int start) {
        int count = read(start, 2);
        List<byte[]> items = new ArrayList<>(count);
        if (count == 0) {
            return new Index(items, start, start + 2);
        }
        int offSize = cff[start + 2] & 0xFF;
        int base = start + 3 + (count + 1) * offSize - 1;
        int previous = read(start + 3, offSize);
        for (int i = 1; i <= count; i++) {
            int next = read(start + 3 + i * offSize, offSize);
            items.add(Arrays.copyOfRange(cff, base + previous, base + next));
            previous = next;
        }
        return new Index(items, start, base + previous);
    }

    private static byte[] index(List<byte[]> items) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        number(out, items.size(), 2);
        if (items.isEmpty()) {
            return out.toByteArray();
        }
        int last = 1 + items.stream().mapToInt(item -> item.length).sum();
        int offSize = last < 0x100 ? 1 : last < 0x10000 ? 2 : last < 0x1000000 ? 3 : 4;
        out.write(offSize);
        int offset = 1;
        number(out, offset, offSize);
        for (byte[] item : items) {
            offset += item.length;
            number(out, offset, offSize);
        }
        items.forEach(out::writeBytes);
        return out.toByteArray();
    }

    private static void number(ByteArrayOutputStream out, int value, int length) {
        for (int shift = (length - 1) * 8; shift >= 0; shift -= 8) {
            out.write(value >>> shift);
        }
    }
}
