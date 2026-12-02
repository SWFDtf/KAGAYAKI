package de.swfdtf.audio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Standard-MIDI-File-Parser für Typ 0 und Typ 1 ({@code #2041}).
 *
 * <p>Dekodiert {@code MThd}/{@code MTrk}-Chunks inklusive Running Status, variabler Längen, Tempo-Meta-Events,
 * Pitch-Bend, Control-Change-Automationen, RPN (CC 101/100 mit Data Entry CC 6/38 werden zu einem synthetischen
 * {@link Kind#RPN}-Event verdichtet) und Loop-Regionen (Marker-Texte {@code loopStart}/{@code loopEnd} sowie
 * CC 111 als Loop-Beginn). Alle Spuren werden in eine nach Tick sortierte Ereignisliste zusammengeführt.</p>
 */
public final class SmfParser {

    /** Ereignisart. */
    public enum Kind {
        /** Note an ({@code d1 = Note}, {@code d2 = Velocity}). */
        NOTE_ON,
        /** Note aus ({@code d1 = Note}, {@code d2 = Velocity}). */
        NOTE_OFF,
        /** Control Change ({@code d1 = Controller}, {@code d2 = Wert}). */
        CONTROL_CHANGE,
        /** Programmwechsel ({@code d1 = Programm}). */
        PROGRAM_CHANGE,
        /** Pitch Bend ({@code d1 = 14-Bit-Wert 0..16383}). */
        PITCH_BEND,
        /** Registered Parameter ({@code d1 = Parameternummer 14 Bit}, {@code d2 = Wert 14 Bit}). */
        RPN,
        /** Tempo-Meta ({@code d1 = Mikrosekunden je Viertelnote}). */
        TEMPO,
        /** Loop-Beginn. */
        LOOP_START,
        /** Loop-Ende. */
        LOOP_END
    }

    /**
     * Ein dekodiertes Ereignis.
     *
     * @param tick    absoluter Tick
     * @param kind    Ereignisart
     * @param channel MIDI-Kanal {@code 0..15} (bei Meta-Events 0)
     * @param d1      erster Datenwert
     * @param d2      zweiter Datenwert
     */
    public record MidiEvent(long tick, Kind kind, int channel, int d1, int d2) { }

    /**
     * Dekodierte Datei.
     *
     * @param format      SMF-Format (0 oder 1)
     * @param trackCount  Zahl der Spuren
     * @param ticksPerQuarter Ticks je Viertelnote ({@code > 0}) oder {@code 0} bei SMPTE-Division
     * @param ticksPerSecond  Ticks je Sekunde bei SMPTE-Division, sonst {@code 0}
     * @param events      nach Tick sortierte Ereignisse aller Spuren
     */
    public record SmfData(int format, int trackCount, int ticksPerQuarter, int ticksPerSecond,
                          List<MidiEvent> events) { }

    private final byte[] data;
    private int pos;

    private SmfParser(byte[] data) {
        this.data = data;
    }

    /**
     * Parst eine SMF-Datei.
     *
     * @param bytes Dateiinhalt
     * @return dekodierte Daten
     * @throws IOException bei ungültigem oder nicht unterstütztem (Typ 2) Format
     */
    public static SmfData parse(byte[] bytes) throws IOException {
        return new SmfParser(bytes).parseFile();
    }

    private SmfData parseFile() throws IOException {
        if (data.length < 14 || !"MThd".equals(ascii(0, 4)) || readInt(4) != 6) {
            throw new IOException("kein SMF-Header");
        }
        int format = readShort(8);
        int tracks = readShort(10);
        int division = readShort(12);
        if (format > 1) {
            throw new IOException("SMF-Typ " + format + " wird nicht unterstützt");
        }
        int tpq = 0;
        int tps = 0;
        if ((division & 0x8000) != 0) {
            int fps = 256 - (division >> 8);
            tps = fps * (division & 0xFF);
            if (tps <= 0) {
                throw new IOException("ungültige SMPTE-Division");
            }
        } else {
            tpq = division;
            if (tpq <= 0) {
                throw new IOException("ungültige Division");
            }
        }
        pos = 14;
        List<MidiEvent> all = new ArrayList<>();
        int found = 0;
        while (pos + 8 <= data.length && found < tracks) {
            String id = ascii(pos, 4);
            int len = readInt(pos + 4);
            pos += 8;
            if (len < 0 || pos + len > data.length) {
                throw new IOException("Chunk ragt über Dateiende");
            }
            if ("MTrk".equals(id)) {
                parseTrack(pos, pos + len, all);
                found++;
            }
            pos += len;
        }
        if (found != tracks) {
            throw new IOException("Spuren fehlen: erwartet " + tracks + ", gefunden " + found);
        }
        all.sort((a, b) -> Long.compare(a.tick(), b.tick()));
        return new SmfData(format, tracks, tpq, tps, List.copyOf(all));
    }

    private void parseTrack(int start, int end, List<MidiEvent> out) throws IOException {
        int p = start;
        long tick = 0;
        int running = 0;
        int[] rpnMsb = new int[16];
        int[] rpnLsb = new int[16];
        int[] dataMsb = new int[16];
        java.util.Arrays.fill(rpnMsb, 127);
        java.util.Arrays.fill(rpnLsb, 127);
        while (p < end) {
            long[] v = readVlq(p, end);
            tick += v[0];
            p = (int) v[1];
            int status = data[p] & 0xFF;
            if (status < 0x80) {
                if (running == 0) {
                    throw new IOException("Running Status ohne Vorgänger");
                }
                status = running;
            } else {
                p++;
                if (status < 0xF0) {
                    running = status;
                }
            }
            if (status == 0xFF) {
                int type = data[p++] & 0xFF;
                long[] l = readVlq(p, end);
                int len = (int) l[0];
                p = (int) l[1];
                if (p + len > end) {
                    throw new IOException("Meta-Event ragt über Spurende");
                }
                if (type == 0x51 && len == 3) {
                    int tempo = ((data[p] & 0xFF) << 16) | ((data[p + 1] & 0xFF) << 8) | (data[p + 2] & 0xFF);
                    out.add(new MidiEvent(tick, Kind.TEMPO, 0, tempo, 0));
                } else if (type == 0x06 || type == 0x01) {
                    String text = new String(data, p, len, StandardCharsets.ISO_8859_1).trim();
                    if ("loopStart".equalsIgnoreCase(text)) {
                        out.add(new MidiEvent(tick, Kind.LOOP_START, 0, 0, 0));
                    } else if ("loopEnd".equalsIgnoreCase(text)) {
                        out.add(new MidiEvent(tick, Kind.LOOP_END, 0, 0, 0));
                    }
                }
                p += len;
                if (type == 0x2F) {
                    break;
                }
            } else if (status == 0xF0 || status == 0xF7) {
                long[] l = readVlq(p, end);
                p = (int) l[1] + (int) l[0];
            } else {
                int ch = status & 0x0F;
                int hi = status & 0xF0;
                int need = (hi == 0xC0 || hi == 0xD0) ? 1 : 2;
                if (p + need > end) {
                    throw new IOException("Kanal-Event ragt über Spurende");
                }
                int a = data[p] & 0x7F;
                int b = need == 2 ? data[p + 1] & 0x7F : 0;
                p += need;
                switch (hi) {
                    case 0x80 -> out.add(new MidiEvent(tick, Kind.NOTE_OFF, ch, a, b));
                    case 0x90 -> out.add(new MidiEvent(tick, b == 0 ? Kind.NOTE_OFF : Kind.NOTE_ON, ch, a, b));
                    case 0xB0 -> {
                        out.add(new MidiEvent(tick, Kind.CONTROL_CHANGE, ch, a, b));
                        if (a == 111) {
                            out.add(new MidiEvent(tick, Kind.LOOP_START, 0, 0, 0));
                        } else if (a == 101) {
                            rpnMsb[ch] = b;
                        } else if (a == 100) {
                            rpnLsb[ch] = b;
                        } else if ((a == 6 || a == 38) && !(rpnMsb[ch] == 127 && rpnLsb[ch] == 127)) {
                            if (a == 6) {
                                dataMsb[ch] = b;
                            }
                            int value = a == 6 ? b << 7 : (dataMsb[ch] << 7) | b;
                            out.add(new MidiEvent(tick, Kind.RPN, ch, (rpnMsb[ch] << 7) | rpnLsb[ch], value));
                        }
                    }
                    case 0xC0 -> out.add(new MidiEvent(tick, Kind.PROGRAM_CHANGE, ch, a, 0));
                    case 0xE0 -> out.add(new MidiEvent(tick, Kind.PITCH_BEND, ch, (b << 7) | a, 0));
                    default -> { }
                }
            }
        }
    }

    private long[] readVlq(int p, int end) throws IOException {
        long value = 0;
        for (int i = 0; i < 4; i++) {
            if (p >= end) {
                throw new IOException("VLQ ragt über Spurende");
            }
            int b = data[p++] & 0xFF;
            value = (value << 7) | (b & 0x7F);
            if ((b & 0x80) == 0) {
                return new long[] {value, p};
            }
        }
        throw new IOException("VLQ zu lang");
    }

    private String ascii(int off, int len) {
        return new String(data, off, len, StandardCharsets.ISO_8859_1);
    }

    private int readInt(int off) {
        return ((data[off] & 0xFF) << 24) | ((data[off + 1] & 0xFF) << 16)
                | ((data[off + 2] & 0xFF) << 8) | (data[off + 3] & 0xFF);
    }

    private int readShort(int off) {
        return ((data[off] & 0xFF) << 8) | (data[off + 1] & 0xFF);
    }
}
