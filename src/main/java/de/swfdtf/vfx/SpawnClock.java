package de.swfdtf.vfx;

/** Zählt aus Rate, Burst, Zyklusdauer und Schleife die je Schritt fälligen Partikel ({@code #4842}, {@code #4843}). */
final class SpawnClock {

    private final float rate;
    private final int burstCount;
    private final float burstTime;
    private final float duration;
    private final boolean looping;
    private float time;
    private float carry;
    private boolean burstDone;

    /**
     * Erstellt die Uhr.
     *
     * @param asset Emitter
     * @param program Simulationswerte
     */
    SpawnClock(EmitterAsset asset, EmitterProgram program) {
        rate = program.rate();
        burstCount = program.burstCount();
        burstTime = program.burstTime();
        duration = asset.duration();
        looping = asset.looping();
    }

    /**
     * Schreitet fort.
     *
     * @param dt Sekunden
     * @return neu zu erzeugende Partikel
     */
    int advance(float dt) {
        if (!looping && time >= duration) {
            return 0;
        }
        carry += rate * dt;
        int n = (int) carry;
        carry -= n;
        if (!burstDone && time >= burstTime) {
            n += burstCount;
            burstDone = true;
        }
        time += dt;
        if (looping && time >= duration) {
            time -= duration;
            burstDone = false;
        }
        return n;
    }
}
