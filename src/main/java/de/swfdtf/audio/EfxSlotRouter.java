package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Multi-Slot-EFX-Auxiliary-Send-Router ({@code #2040}).
 *
 * <p>Verteilt die Hall-Zonen, in denen sich eine 3D-Quelle gerade befindet, auf bis zu {@value #MAX_SLOTS} parallele
 * {@code AL_EFFECTSLOT}-Instanzen (Auxiliary Sends). Die Zonengewichte werden auf Summe 1 normiert und als
 * Gleichleistungs-Sendepegel {@code sqrt(w)} multipliziert mit dem Zonen-Hallpegel angelegt. Dadurch bleibt die
 * summierte Hallleistung beim Überblenden zweier Zonen (z. B. beim Durchschreiten einer Tür) konstant, ohne dass ein
 * Pegeleinbruch (lineare Blende) oder -buckel (Addition korrelierter Pegel) entsteht. Jede Zone behält, solange sie
 * aktiv ist, ihren Slot, damit der Treiber keine Effektparameter umschalten muss. Sind mehr als
 * {@value #MAX_SLOTS} Zonen aktiv, bleiben nur die {@value #MAX_SLOTS} stärksten erhalten (Renormierung).</p>
 *
 * <p>Die Klasse ist treiberunabhängig: Sendepegel werden über {@link SendSink} ausgegeben; ein OpenAL-Backend
 * übersetzt sie in {@code alSource3i(AL_AUXILIARY_SEND_FILTER)} bzw. {@code AL_EFFECTSLOT_GAIN}.</p>
 */
public final class EfxSlotRouter {

    /** Maximale Zahl paralleler Effekt-Slots je Quelle. */
    public static final int MAX_SLOTS = 4;

    /** Gewichte unterhalb dieser Schwelle gelten als inaktiv und geben ihren Slot frei. */
    private static final float ACTIVE_EPSILON = 1.0e-6f;

    /**
     * Ausgabe-SPI für berechnete Sendepegel.
     */
    @FunctionalInterface
    public interface SendSink {

        /**
         * Setzt den Sendepegel eines Slots.
         *
         * @param slot   Slot-Index {@code 0 .. MAX_SLOTS - 1}
         * @param zoneId Zone, deren Hall der Slot trägt, oder {@code null} bei freiem Slot
         * @param gain   linearer Sendepegel {@code >= 0}
         */
        void setSend(int slot, String zoneId, float gain);
    }

    /**
     * Berechneter Sendepegel eines Slots.
     *
     * @param slot   Slot-Index
     * @param zoneId Zone des Slots
     * @param gain   linearer Sendepegel
     */
    public record SlotSend(int slot, String zoneId, float gain) { }

    private final Map<String, Float> zoneLevels = new LinkedHashMap<>();
    private final String[] slotZones = new String[MAX_SLOTS];
    private final float[] slotGains = new float[MAX_SLOTS];

    /**
     * Erzeugt einen Router ohne registrierte Zonen.
     */
    public EfxSlotRouter() {
        // keine Initialisierung nötig
    }

    /**
     * Registriert eine Hall-Zone.
     *
     * @param zoneId      Zonenname
     * @param reverbLevel Hallpegel der Zone (linear, {@code >= 0})
     * @return dieser Router
     */
    public EfxSlotRouter registerZone(String zoneId, float reverbLevel) {
        Objects.requireNonNull(zoneId, "zoneId must not be null");
        if (reverbLevel < 0.0f) {
            throw new IllegalArgumentException("reverbLevel must be >= 0");
        }
        zoneLevels.put(zoneId, reverbLevel);
        return this;
    }

    /**
     * Berechnet die Slot-Pegel für die aktuellen Zonengewichte und gibt sie an die Senke aus.
     *
     * @param weights Gewichte je Zone (beliebige Skala, werden normiert); unbekannte Zonen sind ein Fehler
     * @param sink    Senke, die für alle {@value #MAX_SLOTS} Slots aufgerufen wird (freie Slots mit Pegel 0)
     * @return die belegten Slots
     */
    public List<SlotSend> route(Map<String, Float> weights, SendSink sink) {
        Objects.requireNonNull(weights, "weights must not be null");
        List<Map.Entry<String, Float>> active = new ArrayList<>();
        for (Map.Entry<String, Float> e : weights.entrySet()) {
            if (!zoneLevels.containsKey(e.getKey())) {
                throw new IllegalArgumentException("unknown zone: " + e.getKey());
            }
            if (e.getValue() > ACTIVE_EPSILON) {
                active.add(e);
            }
        }
        active.sort(Comparator.comparing((Map.Entry<String, Float> e) -> e.getValue()).reversed());
        if (active.size() > MAX_SLOTS) {
            active = new ArrayList<>(active.subList(0, MAX_SLOTS));
        }
        double sum = 0.0;
        for (Map.Entry<String, Float> e : active) {
            sum += e.getValue();
        }
        // Slots inaktiver Zonen freigeben, aktive Zonen behalten ihren Slot.
        for (int i = 0; i < MAX_SLOTS; i++) {
            final int slot = i;
            if (slotZones[slot] != null && active.stream().noneMatch(e -> e.getKey().equals(slotZones[slot]))) {
                slotZones[slot] = null;
            }
        }
        Arrays.fill(slotGains, 0.0f);
        for (Map.Entry<String, Float> e : active) {
            int slot = slotOf(e.getKey());
            double w = e.getValue() / sum;
            slotGains[slot] = (float) (Math.sqrt(w) * zoneLevels.get(e.getKey()));
        }
        List<SlotSend> result = new ArrayList<>();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (sink != null) {
                sink.setSend(i, slotZones[i], slotGains[i]);
            }
            if (slotZones[i] != null) {
                result.add(new SlotSend(i, slotZones[i], slotGains[i]));
            }
        }
        return result;
    }

    /**
     * Gewichte für das Durchschreiten einer Tür zwischen zwei Zonen (glatte Hermite-Blende).
     *
     * @param zoneA  Zone vor der Tür
     * @param zoneB  Zone hinter der Tür
     * @param pos    aktuelle Position entlang der Gehachse
     * @param start  Beginn der Blendstrecke (Position, ab der {@code zoneB} hörbar wird)
     * @param end    Ende der Blendstrecke (ab hier nur noch {@code zoneB})
     * @return Gewichte {@code zoneA -> 1 - s}, {@code zoneB -> s}
     */
    public static Map<String, Float> doorBlend(String zoneA, String zoneB, double pos, double start, double end) {
        double t = Math.max(0.0, Math.min(1.0, (pos - start) / (end - start)));
        float s = (float) (t * t * (3.0 - 2.0 * t));
        Map<String, Float> w = new LinkedHashMap<>();
        w.put(zoneA, 1.0f - s);
        w.put(zoneB, s);
        return w;
    }

    private int slotOf(String zoneId) {
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (zoneId.equals(slotZones[i])) {
                return i;
            }
        }
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (slotZones[i] == null) {
                slotZones[i] = zoneId;
                return i;
            }
        }
        throw new IllegalStateException("no free slot");
    }
}
