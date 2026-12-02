package de.swfdtf.audio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Beat-Grid- und Cue-Marker-Importer aus Produktionsdateien ({@code #2051}): Standard-MIDI-Dateien (Tempo-Meta
 * {@code 0x51}, Taktart-Meta {@code 0x58}, Marker/Cue-Text {@code 0x06}/{@code 0x07}), WAV-{@code cue }-Chunks mit
 * {@code LIST/adtl} ({@code labl}, {@code ltxt}-Regionen) und Reaper-Projekte ({@code .RPP}: {@code TEMPO},
 * {@code TEMPOENVEX}-Punkte, {@code MARKER}-Zeilen inklusive Regionen).
 *
 * <p>Das Ergebnis {@link BeatGrid} lässt sich als JSON serialisieren ({@link BeatGrid#toJson()}) und in eine
 * {@link MusicTransitionScheduler.MusicSegment} überführen ({@link BeatGrid#toMusicSegment(String)}). Bei MIDI wird
 * Tick→Frame mit exakter Ganzzahl-Rationalrechnung (Rundung halb nach oben) bestimmt, WAV-Cues liefern die Frames
 * unverändert aus {@code dwSampleOffset}; beides ist daher sample-genau. Ein Schlag entspricht dem Nenner der
 * Taktart ({@code 4/denominator} Viertel); Tempi sind Viertelnoten pro Minute. Reaper-Tempohüllkurven mit linearen
 * Rampen werden als Stufen behandelt (Hinweis in {@link BeatGrid#warnings()}).</p>
 */
public final class BeatGridImporter {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private BeatGridImporter() {
    }

    /**
     * Ein Schlag des Rasters.
     *
     * @param index      globaler Schlagindex (0-basiert)
     * @param bar        Taktindex (0-basiert)
     * @param beatInBar  Schlag im Takt (0-basiert)
     * @param frame      Sample-Position
     */
    public record Beat(long index, long bar, int beatInBar, long frame) { }

    /**
     * Tempo ab einer Position.
     *
     * @param frame Sample-Position
     * @param bpm   Viertelnoten pro Minute
     */
    public record TempoPoint(long frame, double bpm) { }

    /**
     * Taktart ab einer Position.
     *
     * @param frame       Sample-Position
     * @param numerator   Zähler
     * @param denominator Nenner
     */
    public record SignaturePoint(long frame, int numerator, int denominator) { }

    /**
     * Benannter Marker (Cue).
     *
     * @param name  Name
     * @param frame Sample-Position
     */
    public record Marker(String name, long frame) { }

    /**
     * Benannte Region.
     *
     * @param name       Name
     * @param startFrame erster Frame
     * @param endFrame   letzter Frame (exklusiv)
     */
    public record Region(String name, long startFrame, long endFrame) { }

    /**
     * Importiertes Raster samt Cues.
     *
     * @param sampleRate Abtastrate in Hz
     * @param tempos     Tempowechsel
     * @param signatures Taktartwechsel
     * @param beats      Schläge
     * @param markers    benannte Marker
     * @param regions    benannte Regionen
     * @param warnings   Hinweise zu Näherungen
     */
    public record BeatGrid(int sampleRate, List<TempoPoint> tempos, List<SignaturePoint> signatures,
                           List<Beat> beats, List<Marker> markers, List<Region> regions, List<String> warnings) {

        /**
         * Kopiert die Listen.
         */
        public BeatGrid {
            tempos = List.copyOf(tempos);
            signatures = List.copyOf(signatures);
            beats = List.copyOf(beats);
            markers = List.copyOf(markers);
            regions = List.copyOf(regions);
            warnings = List.copyOf(warnings);
        }

        /**
         * Serialisiert das Raster als JSON.
         *
         * @return JSON-Text
         */
        public String toJson() {
            return GSON.toJson(this);
        }

        /**
         * Übernimmt Marker und Regionen einer anderen Quelle (z. B. WAV-Cues) in dieses Raster.
         *
         * @param cues Raster mit Markern/Regionen
         * @return Raster mit zusammengeführten Cues
         * @throws IllegalArgumentException bei abweichender Abtastrate
         */
        public BeatGrid withCues(BeatGrid cues) {
            if (cues.sampleRate != sampleRate) {
                throw new IllegalArgumentException("Abtastraten verschieden: " + sampleRate + " / " + cues.sampleRate);
            }
            List<Marker> m = new ArrayList<>(markers);
            m.addAll(cues.markers);
            m.sort(Comparator.comparingLong(Marker::frame));
            List<Region> r = new ArrayList<>(regions);
            r.addAll(cues.regions);
            r.sort(Comparator.comparingLong(Region::startFrame));
            List<String> w = new ArrayList<>(warnings);
            w.addAll(cues.warnings);
            return new BeatGrid(sampleRate, tempos, signatures, beats, m, r, w);
        }

        /**
         * Überführt das Raster in {@code MusicSegment}-Metadaten: Takt- und Tempo-Segmente als {@link TempoMap},
         * Marker als {@code markerFrames}, Regionen als Ausstiegsfenster. Tempowechsel mitten im Takt lassen sich in
         * der taktweisen {@link TempoMap} nicht abbilden; sie gelten ab dem nächsten Takt (Warnung).
         *
         * @param id Segmentname
         * @return Segment mit Raster-Ursprung bei Frame 0
         */
        public MusicTransitionScheduler.MusicSegment toMusicSegment(String id) {
            if (beats.isEmpty()) {
                throw new IllegalStateException("kein Raster vorhanden");
            }
            TempoMap.Builder b = TempoMap.builder();
            long lastBar = beats.get(beats.size() - 1).bar();
            int runBars = 0;
            TempoMap.TimeSignature runSig = null;
            double runBpm = 0;
            for (long bar = 0; bar <= lastBar; bar++) {
                long start = -1;
                for (Beat beat : beats) {
                    if (beat.bar() == bar && beat.beatInBar() == 0) {
                        start = beat.frame();
                        break;
                    }
                }
                SignaturePoint sp = signatureAt(start);
                TempoMap.TimeSignature sig = new TempoMap.TimeSignature(sp.numerator(), sp.denominator());
                double bpm = tempoAt(start);
                if (runSig != null && runSig.equals(sig) && runBpm == bpm) {
                    runBars++;
                } else {
                    if (runSig != null) {
                        b.segment(runBars, runSig, runBpm);
                    }
                    runSig = sig;
                    runBpm = bpm;
                    runBars = 1;
                }
            }
            b.segment(runBars, runSig, runBpm);
            List<Long> marks = markers.stream().map(Marker::frame).toList();
            List<MusicTransitionScheduler.ExitWindow> exits = regions.stream()
                    .map(r -> new MusicTransitionScheduler.ExitWindow(r.startFrame(), r.endFrame() - 1)).toList();
            return new MusicTransitionScheduler.MusicSegment(id, b.build(), 0, marks, exits);
        }

        private double tempoAt(long frame) {
            double bpm = tempos.isEmpty() ? 120.0 : tempos.get(0).bpm();
            for (TempoPoint t : tempos) {
                if (t.frame() <= frame) {
                    bpm = t.bpm();
                }
            }
            return bpm;
        }

        private SignaturePoint signatureAt(long frame) {
            SignaturePoint s = signatures.isEmpty() ? new SignaturePoint(0, 4, 4) : signatures.get(0);
            for (SignaturePoint p : signatures) {
                if (p.frame() <= frame) {
                    s = p;
                }
            }
            return s;
        }
    }

    // ---------------------------------------------------------------------------------------------- MIDI

    private record Tempo(long tick, long micros) { }

    private record Sig(long tick, int num, int den) { }

    private record Mark(long tick, String name) { }

    private static final class MidiScan {
        final List<Tempo> tempos = new ArrayList<>();
        final List<Sig> sigs = new ArrayList<>();
        final List<Mark> marks = new ArrayList<>();
        long endTick;
    }

    /**
     * Importiert Tempo, Taktart und Marker aus einer Standard-MIDI-Datei (Typ 0/1, PPQ-Division).
     *
     * @param smf        Dateiinhalt
     * @param sampleRate Abtastrate, auf die das Raster berechnet wird
     * @return Raster mit Beats, Tempo-/Taktartwechseln und Markern
     * @throws IOException bei ungültigen oder nicht unterstützten Dateien
     */
    public static BeatGrid fromMidi(byte[] smf, int sampleRate) throws IOException {
        if (sampleRate <= 0) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        ByteBuffer bb = ByteBuffer.wrap(smf);
        if (smf.length < 14 || bb.getInt(0) != 0x4D546864 || bb.getInt(4) != 6) {
            throw new IOException("kein SMF-Header");
        }
        int tracks = bb.getShort(10) & 0xFFFF;
        int division = bb.getShort(12) & 0xFFFF;
        if ((division & 0x8000) != 0 || division == 0) {
            throw new IOException("SMPTE-Division wird nicht unterstützt");
        }
        MidiScan scan = new MidiScan();
        int pos = 14;
        int found = 0;
        while (pos + 8 <= smf.length && found < tracks) {
            int id = bb.getInt(pos);
            int len = bb.getInt(pos + 4);
            pos += 8;
            if (len < 0 || pos + len > smf.length) {
                throw new IOException("Chunk ragt über Dateiende");
            }
            if (id == 0x4D54726B) {
                scanTrack(smf, pos, pos + len, scan);
                found++;
            }
            pos += len;
        }
        if (found != tracks) {
            throw new IOException("Spuren fehlen");
        }
        return buildFromMidi(scan, division, sampleRate);
    }

    private static void scanTrack(byte[] d, int start, int end, MidiScan scan) throws IOException {
        int p = start;
        long tick = 0;
        int running = 0;
        while (p < end) {
            long delta = 0;
            int b;
            int guard = 0;
            do {
                if (p >= end || guard++ > 4) {
                    throw new IOException("ungültige Delta-Zeit");
                }
                b = d[p++] & 0xFF;
                delta = (delta << 7) | (b & 0x7F);
            } while ((b & 0x80) != 0);
            tick += delta;
            if (p >= end) {
                throw new IOException("Track endet abrupt");
            }
            int status = d[p] & 0xFF;
            if (status < 0x80) {
                if (running == 0) {
                    throw new IOException("Running Status ohne Vorgänger");
                }
                status = running;
            } else {
                p++;
            }
            if (status == 0xFF) {
                int type = d[p++] & 0xFF;
                long len = 0;
                do {
                    b = d[p++] & 0xFF;
                    len = (len << 7) | (b & 0x7F);
                } while ((b & 0x80) != 0 && p < end);
                if (p + len > end) {
                    throw new IOException("Meta-Event ragt über Track");
                }
                int n = (int) len;
                if (type == 0x51 && n == 3) {
                    long us = ((d[p] & 0xFFL) << 16) | ((d[p + 1] & 0xFFL) << 8) | (d[p + 2] & 0xFFL);
                    scan.tempos.add(new Tempo(tick, us));
                } else if (type == 0x58 && n >= 2) {
                    scan.sigs.add(new Sig(tick, d[p] & 0xFF, 1 << (d[p + 1] & 0xFF)));
                } else if (type == 0x06 || type == 0x07) {
                    scan.marks.add(new Mark(tick, new String(d, p, n, StandardCharsets.UTF_8)));
                }
                scan.endTick = Math.max(scan.endTick, tick);
                p += n;
                running = 0;
            } else if (status == 0xF0 || status == 0xF7) {
                long len = 0;
                do {
                    b = d[p++] & 0xFF;
                    len = (len << 7) | (b & 0x7F);
                } while ((b & 0x80) != 0 && p < end);
                p += (int) len;
                running = 0;
            } else {
                running = status;
                p += (status & 0xF0) == 0xC0 || (status & 0xF0) == 0xD0 ? 1 : 2;
                scan.endTick = Math.max(scan.endTick, tick);
            }
            if (p > end) {
                throw new IOException("Ereignis ragt über Track");
            }
        }
    }

    private static BeatGrid buildFromMidi(MidiScan scan, int ppq, int sr) throws IOException {
        TreeMap<Long, Long> tempoByTick = new TreeMap<>();
        tempoByTick.put(0L, 500_000L);
        for (Tempo t : scan.tempos) {
            tempoByTick.put(t.tick(), t.micros());
        }
        TreeMap<Long, int[]> sigByTick = new TreeMap<>();
        sigByTick.put(0L, new int[] {4, 4});
        for (Sig s : scan.sigs) {
            sigByTick.put(s.tick(), new int[] {s.num(), s.den()});
        }
        long[] ticks = tempoByTick.keySet().stream().mapToLong(Long::longValue).toArray();
        long[] micros = tempoByTick.values().stream().mapToLong(Long::longValue).toArray();
        long[] cum = new long[ticks.length];
        for (int i = 1; i < ticks.length; i++) {
            cum[i] = Math.addExact(cum[i - 1], Math.multiplyExact(ticks[i] - ticks[i - 1], micros[i - 1]));
        }
        List<TempoPoint> tempos = new ArrayList<>();
        for (int i = 0; i < ticks.length; i++) {
            tempos.add(new TempoPoint(midiFrame(ticks[i], ticks, micros, cum, ppq, sr), 60_000_000.0 / micros[i]));
        }
        List<SignaturePoint> sigs = new ArrayList<>();
        List<Beat> beats = new ArrayList<>();
        List<Map.Entry<Long, int[]>> sigList = new ArrayList<>(sigByTick.entrySet());
        long beatIndex = 0;
        long bar = 0;
        for (int i = 0; i < sigList.size(); i++) {
            long segStart = sigList.get(i).getKey();
            int num = sigList.get(i).getValue()[0];
            int den = sigList.get(i).getValue()[1];
            if (num < 1 || (4L * ppq) % den != 0) {
                throw new IOException("Taktart " + num + "/" + den + " passt nicht zu PPQ " + ppq);
            }
            long beatTicks = 4L * ppq / den;
            long segEnd = i + 1 < sigList.size() ? sigList.get(i + 1).getKey() : Math.max(scan.endTick, segStart + 1);
            sigs.add(new SignaturePoint(midiFrame(segStart, ticks, micros, cum, ppq, sr), num, den));
            int k = 0;
            for (long t = segStart; t < segEnd; t += beatTicks, k++) {
                beats.add(new Beat(beatIndex++, bar + k / num, k % num, midiFrame(t, ticks, micros, cum, ppq, sr)));
            }
            bar += (k + num - 1) / num;
        }
        List<Marker> marks = new ArrayList<>();
        for (Mark m : scan.marks) {
            marks.add(new Marker(m.name(), midiFrame(m.tick(), ticks, micros, cum, ppq, sr)));
        }
        marks.sort(Comparator.comparingLong(Marker::frame));
        return new BeatGrid(sr, tempos, sigs, beats, marks, List.of(), List.of());
    }

    /** Exakte Tick→Frame-Abbildung: {@code round(µs * sr / (ppq * 10^6))} in Ganzzahlarithmetik. */
    private static long midiFrame(long tick, long[] ticks, long[] micros, long[] cum, int ppq, int sr) {
        int seg = 0;
        while (seg + 1 < ticks.length && ticks[seg + 1] <= tick) {
            seg++;
        }
        long microTicks = Math.addExact(cum[seg], Math.multiplyExact(tick - ticks[seg], micros[seg]));
        long num = Math.multiplyExact(microTicks, (long) sr);
        long den = Math.multiplyExact((long) ppq, 1_000_000L);
        return (2 * num + den) / (2 * den);
    }

    // ----------------------------------------------------------------------------------------------- WAV

    /**
     * Importiert {@code cue }-Punkte, {@code labl}-Namen und {@code ltxt}-Regionen aus einer WAV-Datei.
     *
     * @param wav Dateiinhalt (RIFF/WAVE)
     * @return Raster ohne Beats, mit Markern und Regionen in Frames ({@code dwSampleOffset})
     * @throws IOException bei ungültiger Datei
     */
    public static BeatGrid fromWav(byte[] wav) throws IOException {
        ByteBuffer bb = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        if (wav.length < 12 || bb.getInt(0) != 0x46464952 || bb.getInt(8) != 0x45564157) {
            throw new IOException("keine RIFF/WAVE-Datei");
        }
        int sampleRate = 0;
        Map<Long, Long> cueFrame = new TreeMap<>();
        Map<Long, String> names = new TreeMap<>();
        Map<Long, Long> regionLength = new TreeMap<>();
        int pos = 12;
        while (pos + 8 <= wav.length) {
            int id = bb.getInt(pos);
            long size = bb.getInt(pos + 4) & 0xFFFFFFFFL;
            int body = pos + 8;
            if (body + size > wav.length) {
                throw new IOException("Chunk ragt über Dateiende");
            }
            if (id == 0x20746D66 && size >= 8) {
                sampleRate = bb.getInt(body + 4);
            } else if (id == 0x20657563 && size >= 4) {
                long count = bb.getInt(body) & 0xFFFFFFFFL;
                if (4 + count * 24 > size) {
                    throw new IOException("cue-Chunk zu kurz");
                }
                for (long i = 0; i < count; i++) {
                    int o = (int) (body + 4 + i * 24);
                    cueFrame.put(bb.getInt(o) & 0xFFFFFFFFL, bb.getInt(o + 20) & 0xFFFFFFFFL);
                }
            } else if (id == 0x5453494C && size >= 4 && bb.getInt(body) == 0x6C746461) {
                readAdtl(wav, bb, body + 4, (int) (body + size), names, regionLength);
            }
            pos = (int) (body + size + (size & 1));
        }
        if (sampleRate <= 0) {
            throw new IOException("fmt-Chunk fehlt");
        }
        List<Marker> markers = new ArrayList<>();
        List<Region> regions = new ArrayList<>();
        for (Map.Entry<Long, Long> e : cueFrame.entrySet()) {
            String name = names.getOrDefault(e.getKey(), "cue " + e.getKey());
            Long len = regionLength.get(e.getKey());
            if (len != null && len > 0) {
                regions.add(new Region(name, e.getValue(), e.getValue() + len));
            } else {
                markers.add(new Marker(name, e.getValue()));
            }
        }
        markers.sort(Comparator.comparingLong(Marker::frame));
        regions.sort(Comparator.comparingLong(Region::startFrame));
        return new BeatGrid(sampleRate, List.of(), List.of(), List.of(), markers, regions, List.of());
    }

    private static void readAdtl(byte[] d, ByteBuffer bb, int from, int end, Map<Long, String> names,
                                 Map<Long, Long> regionLength) {
        int p = from;
        while (p + 8 <= end) {
            int id = bb.getInt(p);
            int size = bb.getInt(p + 4);
            int body = p + 8;
            if (size < 0 || body + size > end) {
                return;
            }
            if (id == 0x6C62616C && size >= 4) {
                names.put(bb.getInt(body) & 0xFFFFFFFFL, cString(d, body + 4, body + size));
            } else if (id == 0x7478746C && size >= 20) {
                long cue = bb.getInt(body) & 0xFFFFFFFFL;
                regionLength.put(cue, bb.getInt(body + 4) & 0xFFFFFFFFL);
                if (size > 20 && !names.containsKey(cue)) {
                    names.put(cue, cString(d, body + 20, body + size));
                }
            }
            p = body + size + (size & 1);
        }
    }

    private static String cString(byte[] d, int from, int to) {
        int e = from;
        while (e < to && d[e] != 0) {
            e++;
        }
        return new String(d, from, e - from, StandardCharsets.UTF_8);
    }

    // ----------------------------------------------------------------------------------------------- RPP

    /**
     * Importiert Tempo, Taktart, Marker und Regionen aus einem Reaper-Projekt ({@code .RPP}).
     *
     * @param rpp           Projekttext
     * @param sampleRate    Abtastrate des Rasters
     * @param lengthSeconds Länge, bis zu der Schläge erzeugt werden
     * @return Raster
     * @throws IOException bei ungültigem Projekt
     */
    public static BeatGrid fromReaper(String rpp, int sampleRate, double lengthSeconds) throws IOException {
        if (!rpp.stripLeading().startsWith("<REAPER_PROJECT")) {
            throw new IOException("kein Reaper-Projekt");
        }
        double baseBpm = 120.0;
        int baseNum = 4;
        int baseDen = 4;
        List<double[]> points = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<Long, String[]> openRegions = new TreeMap<>();
        List<Marker> markers = new ArrayList<>();
        List<Region> regions = new ArrayList<>();
        boolean inEnv = false;
        boolean tempoSeen = false;
        for (String raw : rpp.split("\\R")) {
            String line = raw.strip();
            if (line.startsWith("<TEMPOENVEX")) {
                inEnv = true;
            } else if (inEnv && line.equals(">")) {
                inEnv = false;
            } else if (inEnv && line.startsWith("PT ")) {
                String[] f = line.split("\\s+");
                int tsCode = f.length > 4 ? (int) Double.parseDouble(f[4]) : 0;
                if (f.length > 3 && Integer.parseInt(f[3]) == 0) {
                    warnings.add("lineare Tempo-Rampe bei " + f[1] + " s als Stufe behandelt");
                }
                double time = Double.parseDouble(f[1]);
                double bpm = Double.parseDouble(f[2]);
                points.add(new double[] {time, bpm, tsCode & 0xFFFF, tsCode >>> 16});
            } else if (!tempoSeen && line.startsWith("TEMPO ")) {
                String[] f = line.split("\\s+");
                baseBpm = Double.parseDouble(f[1]);
                baseNum = Integer.parseInt(f[2]);
                baseDen = Integer.parseInt(f[3]);
                tempoSeen = true;
            } else if (line.startsWith("MARKER ")) {
                List<String> f = tokenize(line);
                long idx = Long.parseLong(f.get(1));
                double sec = Double.parseDouble(f.get(2));
                String name = f.get(3);
                boolean region = Integer.parseInt(f.get(4)) == 1;
                long frame = Math.round(sec * sampleRate);
                if (!region) {
                    markers.add(new Marker(name, frame));
                } else if (openRegions.containsKey(idx)) {
                    String[] start = openRegions.remove(idx);
                    regions.add(new Region(start[0], Long.parseLong(start[1]), frame));
                } else {
                    openRegions.put(idx, new String[] {name, Long.toString(frame)});
                }
            }
        }
        points.sort(Comparator.comparingDouble(p -> p[0]));
        TreeMap<Long, TempoPoint> tempoMap = new TreeMap<>();
        TreeMap<Long, SignaturePoint> sigMap = new TreeMap<>();
        tempoMap.put(0L, new TempoPoint(0, baseBpm));
        sigMap.put(0L, new SignaturePoint(0, baseNum, baseDen));
        for (double[] p : points) {
            long frame = Math.round(p[0] * sampleRate);
            tempoMap.put(frame, new TempoPoint(frame, p[1]));
            if (p[2] > 0 && p[3] > 0) {
                sigMap.put(frame, new SignaturePoint(frame, (int) p[2], (int) p[3]));
            }
        }
        List<TempoPoint> tempos = new ArrayList<>(tempoMap.values());
        List<SignaturePoint> sigs = new ArrayList<>(sigMap.values());
        List<Beat> beats = new ArrayList<>();
        double t = 0;
        long idx = 0;
        long bar = 0;
        int inBar = 0;
        SignaturePoint lastSig = null;
        while (t < lengthSeconds - 1e-9) {
            long frame = Math.round(t * sampleRate);
            SignaturePoint sig = sigs.get(0);
            for (SignaturePoint s : sigs) {
                if (s.frame() <= frame) {
                    sig = s;
                }
            }
            double bpm = tempos.get(0).bpm();
            for (TempoPoint tp : tempos) {
                if (tp.frame() <= frame) {
                    bpm = tp.bpm();
                }
            }
            if (lastSig != null && !lastSig.equals(sig)) {
                bar++;
                inBar = 0;
            }
            lastSig = sig;
            beats.add(new Beat(idx++, bar, inBar, frame));
            t += 60.0 / bpm * 4.0 / sig.denominator();
            if (++inBar >= sig.numerator()) {
                inBar = 0;
                bar++;
            }
        }
        markers.sort(Comparator.comparingLong(Marker::frame));
        regions.sort(Comparator.comparingLong(Region::startFrame));
        return new BeatGrid(sampleRate, tempos, sigs, beats, markers, regions, warnings);
    }

    private static List<String> tokenize(String line) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '"' || c == '\'' || c == '`') {
                int e = line.indexOf(c, i + 1);
                if (e < 0) {
                    e = line.length();
                }
                out.add(line.substring(i + 1, e));
                i = e + 1;
            } else {
                int e = i;
                while (e < line.length() && !Character.isWhitespace(line.charAt(e))) {
                    e++;
                }
                out.add(line.substring(i, e));
                i = e;
            }
        }
        return out;
    }
}
