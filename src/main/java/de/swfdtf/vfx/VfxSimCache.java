package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Deterministisches Simulations-Caching für VFX-Sequenzen inklusive Random-Access-Scrubbing ({@code #4951}).
 *
 * <p>Zeichnet exakte Frame-Snapshots einer CPU-Effekt-Instanz aus {@link VfxWorld} auf (Partikelanzahl,
 * Render-Daten und normierte Lebenszeiten) und erlaubt bitidentische Wiedergabe sowie direktes Springen zu
 * beliebigen Zeitpunkten in Zwischensequenzen.</p>
 */
public final class VfxSimCache {

    /**
     * Einzelner aufgezeichneter Simulations-Frame.
     *
     * @param frameIndex Frame-Index
     * @param timeSeconds Simulationszeit in Sekunden
     * @param particleCount Anzahl lebender Partikel
     * @param renderData gepackte Render-Daten ({@code 8 * particleCount} Floats)
     * @param ages normierte Partikelalter ({@code particleCount} Floats)
     */
    public record CachedFrame(int frameIndex, float timeSeconds, int particleCount,
                              float[] renderData, float[] ages) {
        /**
         * Prüft bitgenaue Gleichheit sämtlicher Werte gegen einen zweiten Frame.
         *
         * @param other Vergleichs-Frame
         * @return {@code true} bei bitidentischen Daten
         */
        public boolean isBitIdenticalTo(CachedFrame other) {
            if (other == null) {
                return false;
            }
            return frameIndex == other.frameIndex
                    && Float.floatToRawIntBits(timeSeconds) == Float.floatToRawIntBits(other.timeSeconds)
                    && particleCount == other.particleCount
                    && Arrays.equals(renderData, other.renderData)
                    && Arrays.equals(ages, other.ages);
        }
    }

    private final float stepDt;
    private final List<CachedFrame> frames = new ArrayList<>();

    /**
     * Erzeugt einen neuen Simulations-Cache mit fester Schrittweite.
     *
     * @param stepDt Schrittweite zwischen aufgezeichneten Frames in Sekunden (&gt; 0)
     */
    public VfxSimCache(float stepDt) {
        if (!(stepDt > 0f) || !Float.isFinite(stepDt)) {
            throw new IllegalArgumentException("stepDt muss > 0 und endlich sein");
        }
        this.stepDt = stepDt;
    }

    /**
     * Zeichnet {@code frameCount} Simulationsschritte einer CPU-Effekt-Instanz auf.
     *
     * @param world VFX-Welt
     * @param handle Handle der aktiven CPU-Instanz
     * @param maxParticles Puffergröße der Instanz
     * @param frameCount Anzahl aufzuzeichnender Frames (&ge; 1)
     */
    public void record(VfxWorld world, int handle, int maxParticles, int frameCount) {
        Objects.requireNonNull(world, "world");
        if (maxParticles < 1 || frameCount < 1) {
            throw new IllegalArgumentException("maxParticles und frameCount müssen >= 1 sein");
        }
        frames.clear();
        float[] tmpRender = new float[maxParticles * 8];
        float[] tmpAges = new float[maxParticles];
        for (int f = 0; f < frameCount; f++) {
            world.update(stepDt);
            int count = world.isAlive(handle) ? world.writeRenderData(handle, tmpRender) : 0;
            if (count > 0) {
                world.writeAges(handle, tmpAges);
            }
            float[] renderCopy = Arrays.copyOf(tmpRender, count * 8);
            float[] agesCopy = Arrays.copyOf(tmpAges, count);
            frames.add(new CachedFrame(f, (f + 1) * stepDt, count, renderCopy, agesCopy));
        }
    }

    /**
     * Liefert den gecachten Frame an einem exakten Frame-Index.
     *
     * @param frameIndex Index in {@code [0, frameCount())}
     * @return gecachter Frame
     */
    public CachedFrame frame(int frameIndex) {
        return frames.get(frameIndex);
    }

    /**
     * Scrubbing: liefert den nächstgelegenen gecachten Frame zur angegebenen Zeit.
     *
     * @param timeSeconds Zielzeit in Sekunden
     * @return nächstgelegener Frame
     */
    public CachedFrame sampleAtTime(float timeSeconds) {
        if (frames.isEmpty()) {
            throw new IllegalStateException("Cache ist leer");
        }
        int idx = Math.round(timeSeconds / stepDt) - 1;
        idx = Math.max(0, Math.min(frames.size() - 1, idx));
        return frames.get(idx);
    }

    /**
     * Vergleicht einen gecachten Frame bitgenau gegen den aktuellen Zustand einer Live-Instanz.
     *
     * @param frameIndex Index im Cache
     * @param world Live-VFX-Welt
     * @param handle Live-Instanz-Handle
     * @param maxParticles Puffergröße
     * @return {@code true} bei bitidentischen Render- und Alterswerten
     */
    public boolean matchesLiveBitwise(int frameIndex, VfxWorld world, int handle, int maxParticles) {
        CachedFrame expected = frames.get(frameIndex);
        float[] liveRender = new float[maxParticles * 8];
        float[] liveAges = new float[maxParticles];
        int count = world.isAlive(handle) ? world.writeRenderData(handle, liveRender) : 0;
        if (count != expected.particleCount()) {
            return false;
        }
        if (count > 0) {
            world.writeAges(handle, liveAges);
        }
        return Arrays.equals(expected.renderData(), Arrays.copyOf(liveRender, count * 8))
                && Arrays.equals(expected.ages(), Arrays.copyOf(liveAges, count));
    }

    /**
     * Liefert die Anzahl der gecachten Frames.
     *
     * @return Frame-Anzahl
     */
    public int frameCount() {
        return frames.size();
    }

    /**
     * Liefert die feste Schrittweite in Sekunden.
     *
     * @return Sekunden
     */
    public float stepDt() {
        return stepDt;
    }
}
