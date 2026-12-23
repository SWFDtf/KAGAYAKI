package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Erkennt diskontinuierliche Kamerasprünge (Schnitte) und verwirft die Temporal-History ({@code #1744}).
 *
 * <p>Ein Schnitt liegt vor, wenn die Kamera zwischen zwei Frames weiter als {@code maxTranslation} springt oder
 * ihre Blickrichtung um mehr als {@code maxAngleDegrees} dreht. Bei einem Schnitt liefert {@link #resolve} den
 * aktuellen Frame unverändert, ohne Anteile aus dem Verlauf. Der Hinweis gilt für TAA, Froxel-Fog, SSR und HBAO.
 * Die Anbindung der vier Pässe fehlt in diesem Paket.
 */
public final class TemporalHistoryGuard {

    private TemporalHistoryGuard() {
    }

    /**
     * Prüft, ob zwischen zwei Frames ein Kamerasprung liegt.
     *
     * @param prevPos          Kameraposition im vorherigen Frame
     * @param curPos           Kameraposition im aktuellen Frame
     * @param prevForward      Blickrichtung im vorherigen Frame (nicht null-Länge)
     * @param curForward       Blickrichtung im aktuellen Frame (nicht null-Länge)
     * @param maxTranslation   größte erlaubte Verschiebung pro Frame in Metern, größer 0
     * @param maxAngleDegrees  größte erlaubte Blickdrehung pro Frame in Grad, größer 0
     * @return {@code true} bei einem Schnitt
     */
    public static boolean isCut(Vec3 prevPos, Vec3 curPos, Vec3 prevForward, Vec3 curForward,
            double maxTranslation, double maxAngleDegrees) {
        if (distance(prevPos, curPos) > maxTranslation) {
            return true;
        }
        return angleDegrees(prevForward, curForward) > maxAngleDegrees;
    }

    /**
     * Löst einen Pixelpuffer auf: ohne Schnitt als gewichtete Mischung mit der History, mit Schnitt exakt der
     * aktuelle Frame.
     *
     * @param current       aktueller Frame
     * @param history       Verlauf aus den Vorframes, gleiche Länge
     * @param cut           Ergebnis von {@link #isCut}
     * @param historyWeight Gewicht des Verlaufs ohne Schnitt, im Bereich {@code 0..1}
     * @return neuer Puffer mit der Auflösung
     */
    public static float[] resolve(float[] current, float[] history, boolean cut, float historyWeight) {
        float[] out = new float[current.length];
        if (cut) {
            System.arraycopy(current, 0, out, 0, current.length);
            return out;
        }
        for (int i = 0; i < current.length; i++) {
            out[i] = current[i] * (1.0f - historyWeight) + history[i] * historyWeight;
        }
        return out;
    }

    private static double distance(Vec3 a, Vec3 b) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double dz = b.z() - a.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double angleDegrees(Vec3 a, Vec3 b) {
        double dot = a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
        double la = Math.sqrt(a.x() * a.x() + a.y() * a.y() + a.z() * a.z());
        double lb = Math.sqrt(b.x() * b.x() + b.y() * b.y() + b.z() * b.z());
        double cos = Math.max(-1.0, Math.min(1.0, dot / (la * lb)));
        return Math.toDegrees(Math.acos(cos));
    }
}
