package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.HeadlessGpuParticleBackend;
import de.swfdtf.vfx.VfxWorld;

import java.util.Arrays;
import java.util.Objects;

/**
 * Deterministische Zeitsteuerung für die VFX-Vorschau im Editor ({@code #4905}).
 *
 * <p>Steuert Abspielen, Pausieren, Einzelschritt, Zeitlupe ({@link #setTimeScale}), Schleife und Partikelzähler
 * über eine dedizierte {@link VfxWorld} mit deaktiviertem Wanduhr-Governor ({@link Float#POSITIVE_INFINITY}), sodass
 * Wiederholungen mit demselben Seed bitidentische Frames liefern.</p>
 */
public final class VfxPreviewTransport {

    /**
     * Momentaufnahme eines Vorschau-Frames für Vergleiche und Inspektion.
     *
     * @param frameIndex laufende Frame-Nummer
     * @param elapsedSeconds simulierte Gesamtzeit in Sekunden
     * @param particleCount Anzahl lebender Partikel
     * @param renderData gepackte Render-Daten ({@code x y z size r g b a} je Partikel)
     */
    public record FrameSnapshot(long frameIndex, float elapsedSeconds, int particleCount, float[] renderData) {
        /**
         * Prüft die exakte Gleichheit der Render-Daten und Zähler zweier Frames.
         *
         * @param other Vergleichs-Snapshot
         * @return {@code true}, wenn Frame-Index, Zeit, Partikelzahl und alle Render-Floats identisch sind
         */
        public boolean isIdenticalTo(FrameSnapshot other) {
            if (other == null) {
                return false;
            }
            return frameIndex == other.frameIndex
                    && Float.floatToRawIntBits(elapsedSeconds) == Float.floatToRawIntBits(other.elapsedSeconds)
                    && particleCount == other.particleCount
                    && Arrays.equals(renderData, other.renderData);
        }
    }

    private final EmitterAsset asset;
    private final long seed;
    private final float baseStepDt;
    private final int particleBudget;
    private final int cpuBudget;

    private VfxWorld world;
    private int handle;
    private boolean playing;
    private boolean looping;
    private float timeScale = 1f;
    private float elapsedSeconds;
    private long frameIndex;

    /**
     * Erzeugt einen Transport-Controller mit fester Basisschrittweite {@code 1/60 s}.
     *
     * @param asset vorzuschauender Emitter
     * @param seed deterministischer Zufalls-Seed
     */
    public VfxPreviewTransport(EmitterAsset asset, long seed) {
        this(asset, seed, 1f / 60f, Math.max(10_000, asset.maxParticles()), Math.max(10_000, asset.maxParticles()));
    }

    /**
     * Erzeugt einen Transport-Controller mit konfigurierbarer Schrittweite und Budgets.
     *
     * @param asset vorzuschauender Emitter
     * @param seed deterministischer Zufalls-Seed
     * @param baseStepDt fester Simulationsschritt in Sekunden (&gt; 0)
     * @param particleBudget globales Budget der Vorschau-Welt
     * @param cpuBudget CPU-Budget der Vorschau-Welt
     * @throws IllegalArgumentException bei ungültiger Schrittweite
     */
    public VfxPreviewTransport(EmitterAsset asset, long seed, float baseStepDt, int particleBudget, int cpuBudget) {
        this.asset = Objects.requireNonNull(asset, "asset");
        if (!(baseStepDt > 0f) || !Float.isFinite(baseStepDt)) {
            throw new IllegalArgumentException("baseStepDt muss > 0 und endlich sein");
        }
        this.seed = seed;
        this.baseStepDt = baseStepDt;
        this.particleBudget = particleBudget;
        this.cpuBudget = cpuBudget;
        this.looping = asset.looping();
        restart();
    }

    /**
     * Setzt die Vorschau auf Frame 0 mit demselben Seed deterministisch zurück.
     */
    public void restart() {
        this.world = new VfxWorld(particleBudget, cpuBudget, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), seed);
        this.handle = world.spawn(asset, 0f, 0f, 0f, seed);
        this.elapsedSeconds = 0f;
        this.frameIndex = 0L;
    }

    /**
     * Startet bzw. setzt die laufende Wiedergabe fort.
     */
    public void play() {
        this.playing = true;
    }

    /**
     * Pausiert die laufende Wiedergabe.
     */
    public void pause() {
        this.playing = false;
    }

    /**
     * Prüft, ob die Wiedergabe gerade läuft.
     *
     * @return {@code true} bei aktiver Wiedergabe
     */
    public boolean isPlaying() {
        return playing;
    }

    /**
     * Setzt die Zeitlupe bzw. Wiedergabegeschwindigkeit.
     *
     * @param timeScale Faktor (&gt; 0, z. B. {@code 0.25f} für Vierteltempo)
     * @throws IllegalArgumentException bei ungültigem Faktor
     */
    public void setTimeScale(float timeScale) {
        if (!(timeScale > 0f) || !Float.isFinite(timeScale)) {
            throw new IllegalArgumentException("timeScale muss > 0 und endlich sein");
        }
        this.timeScale = timeScale;
    }

    /**
     * Liefert die aktuelle Zeitskalierung.
     *
     * @return Zeitfaktor
     */
    public float timeScale() {
        return timeScale;
    }

    /**
     * Aktiviert oder deaktiviert den automatischen Neustart nach Ablauf des Effekts.
     *
     * @param looping Schleifenmodus
     */
    public void setLooping(boolean looping) {
        this.looping = looping;
    }

    /**
     * Prüft, ob der Schleifenmodus aktiv ist.
     *
     * @return {@code true} bei Schleife
     */
    public boolean isLooping() {
        return looping;
    }

    /**
     * Schreitet bei aktiver Wiedergabe um {@code deltaSeconds * timeScale} fort.
     *
     * @param deltaSeconds verstrichene Editor-Zeit in Sekunden (&ge; 0)
     * @return Anzahl simulierter Teilschritte
     */
    public int tick(float deltaSeconds) {
        if (!playing || deltaSeconds <= 0f) {
            return 0;
        }
        advance(deltaSeconds * timeScale);
        return 1;
    }

    /**
     * Führt genau einen deterministischen Einzelschritt aus (pausiert die Wiedergabe).
     *
     * @return Momentaufnahme des erzeugten Frames
     */
    public FrameSnapshot step() {
        this.playing = false;
        advance(baseStepDt * timeScale);
        return captureFrame();
    }

    /**
     * Liefert die aktuelle Partikelzahl der Vorschau-Instanz.
     *
     * @return lebende Partikel
     */
    public int particleCount() {
        return world.particleCount(handle);
    }

    /**
     * Liefert den aktuellen Frame-Index.
     *
     * @return Frame-Zähler
     */
    public long frameIndex() {
        return frameIndex;
    }

    /**
     * Liefert die simulierte Gesamtzeit in Sekunden.
     *
     * @return Sekunden
     */
    public float elapsedSeconds() {
        return elapsedSeconds;
    }

    /**
     * Liefert den konfigurierten deterministischen Seed.
     *
     * @return Seed
     */
    public long seed() {
        return seed;
    }

    /**
     * Erstellt eine Momentaufnahme der aktuellen Partikel-Render-Daten.
     *
     * @return Snapshot des aktuellen Frames
     */
    public FrameSnapshot captureFrame() {
        int count = world.particleCount(handle);
        float[] data = new float[count * 8];
        world.writeRenderData(handle, data);
        return new FrameSnapshot(frameIndex, elapsedSeconds, count, data);
    }

    private void advance(float dt) {
        if (!world.isAlive(handle)) {
            if (looping) {
                restart();
            } else {
                return;
            }
        }
        world.update(dt);
        elapsedSeconds += dt;
        frameIndex++;
        if (!world.isAlive(handle) && looping) {
            this.handle = world.spawn(asset, 0f, 0f, 0f, seed);
        }
    }
}
