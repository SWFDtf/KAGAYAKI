package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Prozeduraler Magiekreis: konzentrische Ringe mit Runen aus einem Atlas, alle in einem Instanz-Batch ({@code #1599}).
 *
 * <p>Jeder {@link Ring} dreht sich mit eigener Winkelgeschwindigkeit und trägt eine feste Anzahl Runen. Die
 * Runen werden als Instanzen in einen Puffer geschrieben (Position, Drehwinkel, HDR-Emission, Atlas-Index). Der
 * Puls der Emission ist {@code emission · (1 + 0,5 · sin(2π · f · t))}. Alle Ringe ergeben zusammen genau einen
 * Instanz-Aufruf; {@link #drawCalls()} ist dafür immer {@code 1}. Dies ist die CPU-Referenz der Instanz-Daten;
 * der Shader mit Atlas-Sampling ist nicht enthalten.</p>
 */
public final class ArcaneCircleShader {

    /** Werte je Instanz: X, Y, Winkel, Emission, Atlas-Index. */
    public static final int FLOATS_PER_INSTANCE = 5;

    private static final float PULSE_FREQUENCY = 0.5f;

    private final List<Ring> rings = new ArrayList<>();
    private final float centerX;
    private final float centerY;

    /**
     * Ein Ring mit Runen.
     *
     * @param radius Radius in Pixeln ({@code > 0})
     * @param angularSpeed Winkelgeschwindigkeit in Radiant je Sekunde
     * @param runeCount Runen je Ring ({@code >= 1})
     * @param emission HDR-Grundemission ({@code >= 0})
     * @param atlasIndex Index der Rune im Atlas ({@code >= 0})
     */
    public record Ring(float radius, float angularSpeed, int runeCount, float emission, int atlasIndex) {

        /**
         * Prüft die Wertebereiche.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Ring {
            if (!(radius > 0f) || !Float.isFinite(angularSpeed) || runeCount < 1 || !(emission >= 0f)
                    || atlasIndex < 0) {
                throw new IllegalArgumentException("ungültiger Ring");
            }
        }
    }

    /**
     * Erstellt einen Magiekreis um einen Mittelpunkt.
     *
     * @param centerX X-Mittelpunkt
     * @param centerY Y-Mittelpunkt
     */
    public ArcaneCircleShader(float centerX, float centerY) {
        this.centerX = centerX;
        this.centerY = centerY;
    }

    /**
     * Fügt einen Ring hinzu.
     *
     * @param ring Ring
     * @throws NullPointerException bei {@code ring == null}
     */
    public void addRing(Ring ring) {
        rings.add(Objects.requireNonNull(ring, "ring"));
    }

    /**
     * Gesamtzahl der Instanzen aller Ringe.
     *
     * @return Instanzanzahl
     */
    public int instanceCount() {
        int total = 0;
        for (Ring ring : rings) {
            total += ring.runeCount();
        }
        return total;
    }

    /**
     * Anzahl der GPU-Aufrufe für den gesamten Kreis.
     *
     * @return immer {@code 1}: alle Ringe teilen einen Instanz-Batch
     */
    public int drawCalls() {
        return 1;
    }

    /**
     * Schreibt die Instanzdaten aller Runen zu einer Zeit.
     *
     * @param time Zeit in Sekunden ({@code >= 0})
     * @param out Ziel mit mindestens {@code instanceCount() · FLOATS_PER_INSTANCE} Werten
     * @return Anzahl der geschriebenen Instanzen
     * @throws IllegalArgumentException bei negativer Zeit oder zu kleinem Ziel
     */
    public int writeInstances(float time, float[] out) {
        if (!(time >= 0f)) {
            throw new IllegalArgumentException("Zeit muss >= 0 sein");
        }
        int needed = instanceCount() * FLOATS_PER_INSTANCE;
        if (out.length < needed) {
            throw new IllegalArgumentException("Ziel zu klein");
        }
        int index = 0;
        float pulse = (float) (1.0 + 0.5 * Math.sin(2 * Math.PI * PULSE_FREQUENCY * time));
        for (Ring ring : rings) {
            float ringAngle = ring.angularSpeed() * time;
            for (int r = 0; r < ring.runeCount(); r++) {
                float angle = ringAngle + (float) (2 * Math.PI * r / ring.runeCount());
                out[index] = centerX + ring.radius() * (float) Math.cos(angle);
                out[index + 1] = centerY + ring.radius() * (float) Math.sin(angle);
                out[index + 2] = angle;
                out[index + 3] = ring.emission() * pulse;
                out[index + 4] = ring.atlasIndex();
                index += FLOATS_PER_INSTANCE;
            }
        }
        return instanceCount();
    }
}
