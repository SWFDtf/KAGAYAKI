package de.swfdtf.tools;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

/**
 * Berechnet aus einem 2D-Raumgrundriss die Nachhallzeit nach Sabine und synthetisiert daraus eine mono
 * Impulsantwort als WAV-Datei ({@code #1416}).
 *
 * <p>RT60 = 0,161 · V / A mit Raumvolumen V = Grundfläche · Höhe und Absorptionsfläche
 * A = α · (2 · Grundfläche + Umfang · Höhe). Die Impulsantwort ist weißes Rauschen mit exponentieller Abklingkurve
 * (60 dB in RT60 Sekunden) nach einem Direktschallimpuls. Die Ausgabe ist 16-Bit-Mono-PCM mit 48 kHz.
 * Eine interaktive Grundrisseingabe im Studio und die Live-Vorschau über OpenAL gehören nicht zu dieser Klasse.</p>
 */
public final class RoomImpulseResponseDesigner {

    /** Abtastrate der exportierten Impulsantwort in Hertz. */
    public static final int SAMPLE_RATE = 48_000;

    private static final double SABINE_CONSTANT = 0.161;
    private static final double PEAK_LEVEL = 0.5;

    private RoomImpulseResponseDesigner() {
    }

    /**
     * Raum mit Grundriss, Deckenhöhe und mittlerem Absorptionsgrad.
     *
     * @param floor          Eckpunkte des Grundrisses in Metern, mindestens drei, Reihenfolge entlang des Umrisses
     * @param ceilingHeight  Deckenhöhe in Metern, größer als 0
     * @param absorption     mittlerer Absorptionsgrad der Oberflächen, größer als 0 und höchstens 1
     */
    public record Room(List<Point> floor, double ceilingHeight, double absorption) {

        /**
         * Eckpunkt des Grundrisses in Metern.
         *
         * @param x horizontale Koordinate
         * @param y vertikale Koordinate des Grundrisses
         */
        public record Point(double x, double y) {
        }

        /**
         * Prüft die Raumdaten.
         *
         * @throws IllegalArgumentException bei zu wenigen Punkten, nicht positiver Höhe oder ungültigem Absorptionsgrad
         */
        public Room {
            if (floor == null || floor.size() < 3) {
                throw new IllegalArgumentException("Grundriss braucht mindestens drei Eckpunkte");
            }
            floor = List.copyOf(floor);
            if (!(ceilingHeight > 0.0)) {
                throw new IllegalArgumentException("Deckenhöhe muss größer als 0 sein");
            }
            if (!(absorption > 0.0 && absorption <= 1.0)) {
                throw new IllegalArgumentException("Absorptionsgrad muss in (0, 1] liegen");
            }
        }

        /**
         * Grundfläche nach der Schuhbandformel.
         *
         * @return Fläche in Quadratmetern
         */
        public double floorArea() {
            double twiceArea = 0.0;
            for (int i = 0; i < floor.size(); i++) {
                Point a = floor.get(i);
                Point b = floor.get((i + 1) % floor.size());
                twiceArea += a.x() * b.y() - b.x() * a.y();
            }
            return Math.abs(twiceArea) / 2.0;
        }

        /**
         * Umfang des Grundrisses.
         *
         * @return Umfang in Metern
         */
        public double perimeter() {
            double length = 0.0;
            for (int i = 0; i < floor.size(); i++) {
                Point a = floor.get(i);
                Point b = floor.get((i + 1) % floor.size());
                length += Math.hypot(b.x() - a.x(), b.y() - a.y());
            }
            return length;
        }

        /**
         * Nachhallzeit nach Sabine.
         *
         * @return RT60 in Sekunden
         */
        public double sabineRt60() {
            double volume = floorArea() * ceilingHeight;
            double surface = 2.0 * floorArea() + perimeter() * ceilingHeight;
            return SABINE_CONSTANT * volume / (absorption * surface);
        }
    }

    /**
     * Synthetisiert die Impulsantwort des Raums als 16-Bit-Mono-Samples.
     *
     * @param room Raumbeschreibung
     * @param seed Startwert des Rauschgenerators, gleicher Wert liefert identische Samples
     * @return Samples der Impulsantwort, Länge entspricht RT60 bei {@link #SAMPLE_RATE}
     */
    public static short[] impulseResponse(Room room, long seed) {
        double rt60 = room.sabineRt60();
        int length = Math.max(1, (int) Math.round(rt60 * SAMPLE_RATE));
        Random random = new Random(seed);
        short[] samples = new short[length];
        samples[0] = (short) Math.round(PEAK_LEVEL * Short.MAX_VALUE);
        for (int n = 1; n < length; n++) {
            double t = (double) n / SAMPLE_RATE;
            double decay = Math.pow(10.0, -3.0 * t / rt60);
            double noise = 2.0 * random.nextDouble() - 1.0;
            samples[n] = (short) Math.round(PEAK_LEVEL * decay * noise * Short.MAX_VALUE);
        }
        return samples;
    }

    /**
     * Kodiert eine Impulsantwort als RIFF/WAVE-Datei.
     *
     * @param samples 16-Bit-Mono-Samples bei {@link #SAMPLE_RATE}
     * @return vollständige WAV-Datei
     */
    public static byte[] toWav(short[] samples) {
        int data = samples.length * 2;
        ByteBuffer wav = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data);
        wav.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(SAMPLE_RATE);
        wav.putInt(SAMPLE_RATE * 2);
        wav.putShort((short) 2).putShort((short) 16);
        wav.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data);
        for (short sample : samples) {
            wav.putShort(sample);
        }
        return wav.array();
    }
}
