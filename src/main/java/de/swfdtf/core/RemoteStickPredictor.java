package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Überbrückt fehlende Stick-Pakete eines Mitspielers ({@code #2531}) durch Fortschreiben von Tempo und Krümmung der
 * letzten drei Proben. Vorhandene Pakete werden unverändert übernommen, es entsteht also keine Verzögerung.
 */
public final class RemoteStickPredictor {

    private final Vector2f[] last = {new Vector2f(), new Vector2f(), new Vector2f()};
    private final long[] ticks = new long[3];
    private int count;

    /** Erzeugt einen leeren Vorhersager. */
    public RemoteStickPredictor() {
    }

    /**
     * Nimmt ein empfangenes Paket auf; veraltete Pakete werden ignoriert.
     *
     * @param tick Spiel-Tick
     * @param x    Stick X
     * @param y    Stick Y
     */
    public void receive(long tick, float x, float y) {
        if (count > 0 && tick <= ticks[2]) {
            return;
        }
        Vector2f recycled = last[0];
        last[0] = last[1];
        last[1] = last[2];
        last[2] = recycled.set(x, y);
        ticks[0] = ticks[1];
        ticks[1] = ticks[2];
        ticks[2] = tick;
        count = Math.min(3, count + 1);
    }

    /**
     * Liefert: geschätzte Stellung, auf den Einheitskreis begrenzt.
     *
     * @param tick gewünschter Tick nach dem letzten Paket
     * @return geschätzte Stellung, auf den Einheitskreis begrenzt
     */
    public Vector2f predict(long tick) {
        if (count == 0) {
            return new Vector2f();
        }
        Vector2f result = new Vector2f(last[2]);
        double k = tick - ticks[2];
        if (count >= 2 && k > 0) {
            double h1 = ticks[2] - ticks[1];
            double vx = (last[2].x - last[1].x) / h1;
            double vy = (last[2].y - last[1].y) / h1;
            double ax = 0.0;
            double ay = 0.0;
            if (count == 3) {
                double h0 = ticks[1] - ticks[0];
                ax = (vx - (last[1].x - last[0].x) / h0) / ((h0 + h1) * 0.5);
                ay = (vy - (last[1].y - last[0].y) / h0) / ((h0 + h1) * 0.5);
            }
            result.add((float) (vx * k + ax * k * (k + h1) * 0.5), (float) (vy * k + ay * k * (k + h1) * 0.5));
        }
        if (result.lengthSquared() > 1.0f) {
            result.normalize();
        }
        return result;
    }
}
