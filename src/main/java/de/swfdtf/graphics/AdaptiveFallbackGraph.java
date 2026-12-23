package de.swfdtf.graphics;

/**
 * Selbstheilender Fallback-Render-Graph ({@code #1621}). Meldet ein Frame eine Fehlerursache (GPU-Timeout,
 * VRAM-Mangel, fehlende Extension oder Shader-Compile-Fehler), wechselt der Graph ab dem nächsten Frame auf den
 * degradierten Pass-Satz. Der Fehler selbst bricht das laufende Frame nicht ab. Der Wechsel geht nur abwärts.
 */
public final class AdaptiveFallbackGraph {

    /** Pass-Satz, geordnet von voller Qualität bis zum 2D-Basic-Pass. */
    public enum Tier {
        /** Voller Pass-Satz. */
        FULL,
        /** Reduzierter Pass-Satz ohne aufwendige Effekte. */
        REDUCED,
        /** Minimaler 2D-Basic-Pass. */
        BASIC_2D
    }

    /** Ursache eines Frame-Fehlers. */
    public enum FailureKind {
        /** GPU-Timeout. */
        GPU_TIMEOUT,
        /** Speicher der GPU reicht nicht aus. */
        OUT_OF_MEMORY,
        /** Benötigte Extension fehlt. */
        MISSING_EXTENSION,
        /** Shader konnte nicht kompiliert werden. */
        SHADER_COMPILE_ERROR
    }

    private Tier active = Tier.FULL;
    private Tier requested = Tier.FULL;
    private long frame;
    private int failures;

    /**
     * Erstellt den Graphen im vollen Pass-Satz.
     */
    public AdaptiveFallbackGraph() {
        // Startzustand ist FULL, siehe Feldinitialisierung.
    }

    /**
     * Beginnt ein Frame und übernimmt einen zuvor gemeldeten Degradierungswunsch.
     *
     * @return der für dieses Frame aktive Pass-Satz
     */
    public Tier beginFrame() {
        frame++;
        active = requested;
        return active;
    }

    /**
     * Meldet einen Frame-Fehler. Die Degradierung wirkt ab dem nächsten {@link #beginFrame()}. Das aktuelle Frame
     * läuft unverändert zu Ende, ohne Ausnahme.
     *
     * @param kind Ursache des Fehlers, darf nicht null sein
     * @throws NullPointerException bei null
     */
    public void reportFailure(FailureKind kind) {
        if (kind == null) {
            throw new NullPointerException("kind");
        }
        failures++;
        Tier target = targetFor(kind);
        if (target.compareTo(requested) > 0) {
            requested = target;
        }
    }

    /**
     * Liefert den aktuell aktiven Pass-Satz.
     *
     * @return aktiver Pass-Satz
     */
    public Tier activeTier() {
        return active;
    }

    /**
     * Liefert die Nummer des zuletzt begonnenen Frames.
     *
     * @return Frame-Index, beginnt bei 1 nach dem ersten {@link #beginFrame()}
     */
    public long frameIndex() {
        return frame;
    }

    /**
     * Anzahl gemeldeter Fehler.
     *
     * @return Fehleranzahl
     */
    public int failureCount() {
        return failures;
    }

    static Tier targetFor(FailureKind kind) {
        return switch (kind) {
            case SHADER_COMPILE_ERROR, OUT_OF_MEMORY -> Tier.BASIC_2D;
            case GPU_TIMEOUT, MISSING_EXTENSION -> Tier.REDUCED;
        };
    }
}
