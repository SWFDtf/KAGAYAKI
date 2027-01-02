package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Abbildung der 52 Apple-ARKit-Gesichtsblendshapes auf ein Engine-Gesichts-Rig ({@code #4868}).
 *
 * <p>Stellt die kanonische Liste aller 52 ARKit-Kanäle bereit, bietet ein vollständiges Standard-Mapping
 * (1:1-Identitätsnamen, überschreibbar) und liest einfache Live-Link-CSV-Aufnahmen zum direkten Abspielen ein.</p>
 */
public final class ArkitFaceMapper {

    /** Kanonische Namen aller 52 Apple-ARKit-Gesichtskanäle. */
    public static final List<String> ARKIT_52_CHANNELS = List.of(
            "eyeBlinkLeft", "eyeLookDownLeft", "eyeLookInLeft", "eyeLookOutLeft", "eyeLookUpLeft",
            "eyeSquintLeft", "eyeWideLeft",
            "eyeBlinkRight", "eyeLookDownRight", "eyeLookInRight", "eyeLookOutRight", "eyeLookUpRight",
            "eyeSquintRight", "eyeWideRight",
            "jawForward", "jawLeft", "jawRight", "jawOpen",
            "mouthClose", "mouthFunnel", "mouthPucker", "mouthLeft", "mouthRight",
            "mouthSmileLeft", "mouthSmileRight", "mouthFrownLeft", "mouthFrownRight",
            "mouthDimpleLeft", "mouthDimpleRight", "mouthStretchLeft", "mouthStretchRight",
            "mouthRollLower", "mouthRollUpper", "mouthShrugLower", "mouthShrugUpper",
            "mouthPressLeft", "mouthPressRight", "mouthLowerDownLeft", "mouthLowerDownRight",
            "mouthUpperUpLeft", "mouthUpperUpRight",
            "browDownLeft", "browDownRight", "browInnerUp", "browOuterUpLeft", "browOuterUpRight",
            "cheekPuff", "cheekSquintLeft", "cheekSquintRight",
            "noseSneerLeft", "noseSneerRight",
            "tongueOut");

    /**
     * Ein einzelner Live-Link-Aufnahme-Frame.
     *
     * @param timeSeconds Zeitstempel in Sekunden
     * @param values Werte aller Kanäle (Länge {@code 52}, in Reihenfolge {@link #ARKIT_52_CHANNELS})
     */
    public record LiveLinkFrame(float timeSeconds, float[] values) {
        /**
         * Kopiert das Werte-Array defensiv.
         *
         * @param timeSeconds Zeitstempel
         * @param values 52 Kanalwerte
         */
        public LiveLinkFrame {
            Objects.requireNonNull(values, "values");
            if (values.length != ARKIT_52_CHANNELS.size()) {
                throw new IllegalArgumentException("LiveLinkFrame benötigt genau 52 Kanäle");
            }
            values = values.clone();
        }
    }

    private final Map<String, String> channelToTarget = new LinkedHashMap<>();

    /**
     * Erzeugt einen Mapper mit vollständiger 1:1-Standardzuordnung aller 52 ARKit-Kanäle.
     */
    public ArkitFaceMapper() {
        for (String channel : ARKIT_52_CHANNELS) {
            channelToTarget.put(channel, channel);
        }
    }

    /**
     * Überschreibt den Ziel-Blendshape-Namen eines ARKit-Kanals.
     *
     * @param arkitChannel Name eines der 52 ARKit-Kanäle
     * @param targetBlendshape Zielname im Engine-Rig
     * @throws IllegalArgumentException bei unbekanntem ARKit-Kanal
     */
    public void setMapping(String arkitChannel, String targetBlendshape) {
        if (!channelToTarget.containsKey(arkitChannel)) {
            throw new IllegalArgumentException("Unbekannter ARKit-Kanal: " + arkitChannel);
        }
        channelToTarget.put(arkitChannel, Objects.requireNonNull(targetBlendshape, "targetBlendshape"));
    }

    /**
     * Liefert die aktuelle unveränderliche Zuordnungstabelle.
     *
     * @return Map von ARKit-Kanal auf Ziel-Blendshape
     */
    public Map<String, String> mappings() {
        return Collections.unmodifiableMap(channelToTarget);
    }

    /**
     * Liefert alle ARKit-Kanäle, die noch keinem gültigen Ziel zugeordnet sind.
     *
     * @return Liste fehlender Kanäle (leer bei vollständigem Mapping)
     */
    public List<String> unmappedChannels() {
        List<String> missing = new ArrayList<>();
        for (String channel : ARKIT_52_CHANNELS) {
            String target = channelToTarget.get(channel);
            if (target == null || target.isBlank()) {
                missing.add(channel);
            }
        }
        return missing;
    }

    /**
     * Überträgt ein Kanal-Werte-Array (52 Einträge) auf Ziel-Blendshape-Namen (geklemmt auf {@code [0, 1]}).
     *
     * @param arkitValues Werte in Reihenfolge {@link #ARKIT_52_CHANNELS}
     * @return Map aus Ziel-Blendshape-Namen und Gewicht
     */
    public Map<String, Float> mapFrame(float[] arkitValues) {
        if (arkitValues.length != ARKIT_52_CHANNELS.size()) {
            throw new IllegalArgumentException("Erwartet genau 52 ARKit-Werte");
        }
        Map<String, Float> out = new LinkedHashMap<>();
        for (int i = 0; i < ARKIT_52_CHANNELS.size(); i++) {
            String target = channelToTarget.get(ARKIT_52_CHANNELS.get(i));
            float v = Math.max(0f, Math.min(1f, arkitValues[i]));
            out.put(target, v);
        }
        return out;
    }

    /**
     * Parst eine Live-Link-CSV-Aufnahme mit Kopfzeile ({@code Time,eyeBlinkLeft,...}) und Datenzeilen.
     *
     * @param csv CSV-Inhalt
     * @return geladene Frames in Dateireihenfolge
     * @throws IllegalArgumentException bei fehlenden ARKit-Spalten oder ungültigen Zahlen
     */
    public static List<LiveLinkFrame> parseLiveLinkCsv(String csv) {
        Objects.requireNonNull(csv, "csv");
        String[] lines = csv.split("\\R");
        if (lines.length < 2) {
            throw new IllegalArgumentException("Live-Link-CSV benötigt Kopfzeile und mindestens eine Datenzeile");
        }
        String[] header = lines[0].split(",", -1);
        Map<String, Integer> colIndex = new LinkedHashMap<>();
        for (int c = 0; c < header.length; c++) {
            colIndex.put(header[c].trim(), c);
        }
        Integer timeCol = colIndex.get("Time");
        int[] channelCols = new int[ARKIT_52_CHANNELS.size()];
        for (int i = 0; i < ARKIT_52_CHANNELS.size(); i++) {
            String name = ARKIT_52_CHANNELS.get(i);
            Integer col = colIndex.get(name);
            if (col == null) {
                throw new IllegalArgumentException("Fehlende ARKit-Spalte in CSV: " + name);
            }
            channelCols[i] = col;
        }

        List<LiveLinkFrame> frames = new ArrayList<>(lines.length - 1);
        for (int r = 1; r < lines.length; r++) {
            String line = lines[r].trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] cells = line.split(",", -1);
            float time = timeCol != null && timeCol < cells.length
                    ? Float.parseFloat(cells[timeCol].trim())
                    : (r - 1) / 60f;
            float[] vals = new float[ARKIT_52_CHANNELS.size()];
            for (int i = 0; i < channelCols.length; i++) {
                int col = channelCols[i];
                if (col >= cells.length) {
                    throw new IllegalArgumentException("Zu wenige Spalten in Zeile " + (r + 1));
                }
                vals[i] = Float.parseFloat(cells[col].trim());
            }
            frames.add(new LiveLinkFrame(time, vals));
        }
        return frames;
    }
}
