package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Budgetbegrenzte Auswahl der hellsten Partikel-Punktlichter für den Renderer ({@code #4890}).
 *
 * <p>Aus beliebig vielen eingereichten Lichtpartikeln eines Frames werden deterministisch höchstens
 * {@link #maxLights()} Einträge mit der höchsten wahrgenommenen Helligkeit
 * ({@code intensity * (0.2126*r + 0.7152*g + 0.0722*b)}) behalten. Reines Java ohne GPU-Abhängigkeit.</p>
 */
public final class ParticleLightModule {

    /**
     * Registriertes Partikel-Punktlicht.
     *
     * @param x Welt-X
     * @param y Welt-Y
     * @param z Welt-Z
     * @param r Rotanteil (&ge; 0)
     * @param g Grünanteil (&ge; 0)
     * @param b Blauanteil (&ge; 0)
     * @param intensity Lichtstärke (&ge; 0)
     * @param radius Wirkungsradius (&gt; 0)
     */
    public record ParticleLight(float x, float y, float z, float r, float g, float b,
                                float intensity, float radius) {
        /**
         * Berechnet die wahrgenommene Helligkeit (Rec.709-Luminanz mal Intensität).
         *
         * @return Helligkeitswert (&ge; 0)
         */
        public float brightness() {
            return Math.max(0f, intensity) * Math.max(0f, 0.2126f * r + 0.7152f * g + 0.0722f * b);
        }
    }

    private final int maxLights;
    private final ParticleLight[] heap;
    private final float[] heapBrightness;
    private int count;
    private int submittedCount;

    /**
     * Erzeugt ein Lichtbudget-Modul mit Standardlimit ({@code 64} Lichter).
     */
    public ParticleLightModule() {
        this(64);
    }

    /**
     * Erzeugt ein Lichtbudget-Modul mit konfigurierbarer Obergrenze.
     *
     * @param maxLights maximale gleichzeitige Lichter (&ge; 1)
     * @throws IllegalArgumentException bei {@code maxLights < 1}
     */
    public ParticleLightModule(int maxLights) {
        if (maxLights < 1) {
            throw new IllegalArgumentException("maxLights muss >= 1 sein");
        }
        this.maxLights = maxLights;
        this.heap = new ParticleLight[maxLights];
        this.heapBrightness = new float[maxLights];
    }

    /**
     * Leert die Auswahl für einen neuen Frame.
     */
    public void beginFrame() {
        count = 0;
        submittedCount = 0;
    }

    /**
     * Reicht ein Lichtpartikel ein. Ist das Budget voll, verdrängt ein helleres Licht das dunkelste.
     *
     * @param light Lichtpartikel
     * @return {@code true}, wenn das Licht aktuell in der Auswahl enthalten ist
     */
    public boolean submit(ParticleLight light) {
        submittedCount++;
        float b = light.brightness();
        if (b <= 0f || !(light.radius() > 0f)) {
            return false;
        }
        if (count < maxLights) {
            heap[count] = light;
            heapBrightness[count] = b;
            siftUp(count);
            count++;
            return true;
        }
        if (b <= heapBrightness[0]) {
            return false;
        }
        heap[0] = light;
        heapBrightness[0] = b;
        siftDown(0);
        return true;
    }

    /**
     * Liefert die ausgewählten Lichter absteigend nach Helligkeit sortiert.
     *
     * @return unveränderliche Liste mit höchstens {@link #maxLights()} Einträgen
     */
    public List<ParticleLight> selectedLights() {
        List<ParticleLight> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            out.add(heap[i]);
        }
        out.sort((a, b) -> Float.compare(b.brightness(), a.brightness()));
        return Collections.unmodifiableList(out);
    }

    /**
     * Liefert das konfigurierte Lichtlimit.
     *
     * @return maximale Lichteranzahl
     */
    public int maxLights() {
        return maxLights;
    }

    /**
     * Liefert die Anzahl der im aktuellen Frame ausgewählten Lichter.
     *
     * @return ausgewählte Lichter
     */
    public int selectedCount() {
        return count;
    }

    /**
     * Liefert die Gesamtzahl der im aktuellen Frame eingereichten Lichter.
     *
     * @return eingereichte Lichter
     */
    public int submittedCount() {
        return submittedCount;
    }

    private void siftUp(int idx) {
        int i = idx;
        while (i > 0) {
            int parent = (i - 1) >>> 1;
            if (heapBrightness[i] >= heapBrightness[parent]) {
                break;
            }
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int idx) {
        int i = idx;
        while (true) {
            int left = (i << 1) + 1;
            int right = left + 1;
            int smallest = i;
            if (left < count && heapBrightness[left] < heapBrightness[smallest]) {
                smallest = left;
            }
            if (right < count && heapBrightness[right] < heapBrightness[smallest]) {
                smallest = right;
            }
            if (smallest == i) {
                break;
            }
            swap(i, smallest);
            i = smallest;
        }
    }

    private void swap(int a, int b) {
        ParticleLight tl = heap[a];
        heap[a] = heap[b];
        heap[b] = tl;
        float tb = heapBrightness[a];
        heapBrightness[a] = heapBrightness[b];
        heapBrightness[b] = tb;
    }
}
