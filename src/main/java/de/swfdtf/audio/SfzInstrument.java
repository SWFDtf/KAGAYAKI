package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SFZ-Instrument mit {@code <global>}, {@code <group>}, {@code <region>}, Tasten- und
 * Anschlagsbereichen und Round-Robin ({@code #2072}).
 */
public final class SfzInstrument {

    /**
     * Ein Bereich.
     *
     * @param sample      Pfad der Sample-Datei
     * @param loKey       unterste Note
     * @param hiKey       oberste Note
     * @param keyCenter   Note, in der das Sample aufgenommen ist
     * @param loVel       kleinster Anschlag (1–127)
     * @param hiVel       größter Anschlag
     * @param seqLength   Länge der Round-Robin-Folge
     * @param seqPosition Platz in der Folge ab 1
     */
    public record Region(String sample, int loKey, int hiKey, int keyCenter, int loVel, int hiVel,
                         int seqLength, int seqPosition) {
        /**
         * Wiedergabegeschwindigkeit für eine Note.
         *
         * @param note MIDI-Note
         * @return Faktor
         */
        public double pitchRatio(int note) {
            return Math.pow(2, (note - keyCenter) / 12.0);
        }
    }

    private static final Pattern TOKEN = Pattern.compile("<(\\w+)>|(\\w+)=");

    private final List<Region> regions;
    private final Map<Integer, Integer> strikes = new HashMap<>();

    private SfzInstrument(List<Region> regions) {
        this.regions = regions;
    }

    /**
     * Liest eine SFZ-Beschreibung.
     *
     * @param text Inhalt der Datei
     * @return Instrument
     * @throws IllegalArgumentException bei Regionen ohne Sample oder ungültigen Zahlen
     */
    public static SfzInstrument parse(String text) {
        String clean = text.replaceAll("//[^\\n]*", "");
        Map<String, String> global = new HashMap<>();
        Map<String, String> group = new HashMap<>();
        Map<String, String> region = null;
        Map<String, String> target = global;
        List<Region> regions = new ArrayList<>();
        Matcher m = TOKEN.matcher(clean);
        boolean found = m.find();
        while (found) {
            String header = m.group(1);
            String opcode = m.group(2);
            int valueStart = m.end();
            found = m.find();
            if (header != null) {
                if (region != null) {
                    regions.add(region(region));
                    region = null;
                }
                switch (header) {
                    case "global" -> target = global;
                    case "group" -> {
                        group = new HashMap<>();
                        target = group;
                    }
                    case "region" -> {
                        region = new HashMap<>(global);
                        region.putAll(group);
                        target = region;
                    }
                    default -> target = new HashMap<>();
                }
            } else {
                // Werte reichen bis zum nächsten Opcode, damit Dateinamen Leerzeichen enthalten dürfen.
                int end = found ? m.start() : clean.length();
                target.put(opcode, clean.substring(valueStart, end).strip());
            }
        }
        if (region != null) {
            regions.add(region(region));
        }
        return new SfzInstrument(List.copyOf(regions));
    }

    private static Region region(Map<String, String> v) {
        String sample = v.get("sample");
        if (sample == null || sample.isEmpty()) {
            throw new IllegalArgumentException("SFZ region without sample");
        }
        int key = v.containsKey("key") ? note(v.get("key")) : -1;
        return new Region(sample.replace('\\', '/'),
                v.containsKey("lokey") ? note(v.get("lokey")) : Math.max(key, 0),
                v.containsKey("hikey") ? note(v.get("hikey")) : (key < 0 ? 127 : key),
                v.containsKey("pitch_keycenter") ? note(v.get("pitch_keycenter")) : (key < 0 ? 60 : key),
                Integer.parseInt(v.getOrDefault("lovel", "1")), Integer.parseInt(v.getOrDefault("hivel", "127")),
                Integer.parseInt(v.getOrDefault("seq_length", "1")),
                Integer.parseInt(v.getOrDefault("seq_position", "1")));
    }

    private static int note(String value) {
        if (value.matches("-?\\d+")) {
            return Integer.parseInt(value);
        }
        Matcher m = Pattern.compile("([a-gA-G])(#|b)?(-?\\d)").matcher(value);
        if (!m.matches()) {
            throw new IllegalArgumentException("Invalid SFZ note: " + value);
        }
        int[] semitones = {9, 11, 0, 2, 4, 5, 7};
        int n = semitones[Character.toLowerCase(m.group(1).charAt(0)) - 'a'];
        n += "#".equals(m.group(2)) ? 1 : "b".equals(m.group(2)) ? -1 : 0;
        return n + (Integer.parseInt(m.group(3)) + 1) * 12;
    }

    /**
     * Alle Bereiche in Dateireihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Region> regions() {
        return regions;
    }

    /**
     * Wählt die Bereiche eines Anschlags und schaltet die Round-Robin-Folge der Taste weiter.
     *
     * @param note     MIDI-Note
     * @param velocity Anschlag 1–127
     * @return zu spielende Bereiche
     */
    public List<Region> noteOn(int note, int velocity) {
        int strike = strikes.merge(note, 1, Integer::sum) - 1;
        return regions.stream()
                .filter(r -> note >= r.loKey() && note <= r.hiKey())
                .filter(r -> velocity >= r.loVel() && velocity <= r.hiVel())
                .filter(r -> strike % r.seqLength() == r.seqPosition() - 1)
                .toList();
    }
}
