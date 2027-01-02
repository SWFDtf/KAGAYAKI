package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Gameplay-Tag-basierte Auswahl von Animations-Varianten ohne Duplikation des Anim-Graphen ({@code #4911}).
 *
 * <p>Je Slot (z. B. {@code "walk"}, {@code "idle"}) können Varianten mit benötigten Gameplay-Tags
 * (z. B. {@code weapon_sword}, {@code injured}, {@code mood_sad}) und Priorität registriert werden. Beim Wechsel
 * eines Tags überblendet der Selektor weich von der vorherigen auf die neue Variante.</p>
 */
public final class AnimSetSelector {

    /**
     * Einzelne Clip-Variante für einen Animations-Slot.
     *
     * @param variantId eindeutige Varianten-ID innerhalb des Slots
     * @param source zugehörige {@link PoseSource}
     * @param requiredTags Tags, die alle gesetzt sein müssen
     * @param priority Priorität (höher gewinnt; bei Gleichstand gewinnt die spezifischere Regel)
     */
    public record Variant(String variantId, PoseSource source, Set<String> requiredTags, int priority) {
        /**
         * Validiert Felder und kopiert Tags unveränderlich.
         *
         * @param variantId Varianten-ID
         * @param source Animationsquelle
         * @param requiredTags benötigte Tags
         * @param priority Priorität
         */
        public Variant {
            Objects.requireNonNull(variantId, "variantId");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(requiredTags, "requiredTags");
            if (variantId.isBlank()) {
                throw new IllegalArgumentException("variantId darf nicht leer sein");
            }
            requiredTags = Set.copyOf(requiredTags);
        }

        /**
         * Prüft, ob alle benötigten Tags im aktiven Tag-Satz enthalten sind.
         *
         * @param activeTags aktive Gameplay-Tags
         * @return {@code true} bei Treffer
         */
        public boolean matches(Set<String> activeTags) {
            return activeTags.containsAll(requiredTags);
        }
    }

    private static final class SlotState {
        final List<Variant> variants = new ArrayList<>();
        Variant active;
        Variant previous;
        float blendElapsed = 1f;
        float blendDuration;

        SlotState(float blendDuration) {
            this.blendDuration = blendDuration;
        }
    }

    private final float defaultBlendDuration;
    private final Map<String, SlotState> slots = new HashMap<>();

    /**
     * Erzeugt einen Selektor mit Standard-Überblenddauer von {@code 0.15 s}.
     */
    public AnimSetSelector() {
        this(0.15f);
    }

    /**
     * Erzeugt einen Selektor mit konfigurierbarer Überblenddauer.
     *
     * @param defaultBlendDuration Dauer des Clip-Übergangs in Sekunden (&ge; 0)
     * @throws IllegalArgumentException bei negativer Dauer
     */
    public AnimSetSelector(float defaultBlendDuration) {
        if (!(defaultBlendDuration >= 0f) || !Float.isFinite(defaultBlendDuration)) {
            throw new IllegalArgumentException("defaultBlendDuration muss >= 0 sein");
        }
        this.defaultBlendDuration = defaultBlendDuration;
    }

    /**
     * Registriert eine Variante für einen Slot.
     *
     * @param slot Slot-Name (z. B. {@code "walk"})
     * @param variantId eindeutige ID der Variante
     * @param source Animationsquelle
     * @param requiredTags benötigte Tags (leer = Fallback-Default)
     * @param priority Priorität
     * @return {@code this}
     */
    public AnimSetSelector register(String slot, String variantId, PoseSource source,
                                    Set<String> requiredTags, int priority) {
        Objects.requireNonNull(slot, "slot");
        if (slot.isBlank()) {
            throw new IllegalArgumentException("slot darf nicht leer sein");
        }
        SlotState state = slots.computeIfAbsent(slot, k -> new SlotState(defaultBlendDuration));
        state.variants.add(new Variant(variantId, source, requiredTags, priority));
        return this;
    }

    /**
     * Wählt die beste passende Variante anhand der aktiven Tags ohne Zustandsänderung.
     *
     * @param slot Slot-Name
     * @param activeTags aktive Gameplay-Tags
     * @return ausgewählte Variante
     * @throws IllegalArgumentException wenn der Slot unbekannt ist oder keine Variante passt
     */
    public Variant resolve(String slot, Set<String> activeTags) {
        Objects.requireNonNull(activeTags, "activeTags");
        SlotState state = slots.get(slot);
        if (state == null) {
            throw new IllegalArgumentException("Unbekannter Anim-Set-Slot: " + slot);
        }
        Variant best = null;
        for (Variant candidate : state.variants) {
            if (!candidate.matches(activeTags)) {
                continue;
            }
            if (best == null || isBetter(candidate, best)) {
                best = candidate;
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("Keine passende Variante im Slot '" + slot + "' für " + activeTags);
        }
        return best;
    }

    /**
     * Aktualisiert die aktive Variante eines Slots und startet bei Wechsel einen weichen Übergang.
     *
     * @param slot Slot-Name
     * @param activeTags aktive Gameplay-Tags
     * @return nun aktive Variante
     */
    public Variant select(String slot, Set<String> activeTags) {
        Variant target = resolve(slot, activeTags);
        SlotState state = slots.get(slot);
        if (state.active == null) {
            state.active = target;
            state.previous = null;
            state.blendElapsed = state.blendDuration;
        } else if (!state.active.variantId().equals(target.variantId())) {
            state.previous = state.active;
            state.active = target;
            state.blendElapsed = 0f;
        }
        return state.active;
    }

    /**
     * Schreibt die Überblend-Timer aller Slots um {@code dt} fort.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void update(float dt) {
        if (!(dt > 0f)) {
            return;
        }
        for (SlotState state : slots.values()) {
            if (state.previous != null) {
                state.blendElapsed = Math.min(state.blendDuration, state.blendElapsed + dt);
                if (state.blendElapsed >= state.blendDuration) {
                    state.previous = null;
                }
            }
        }
    }

    /**
     * Liefert den aktuellen Blend-Fortschritt {@code [0, 1]} eines Slots ({@code 1} = Übergang abgeschlossen).
     *
     * @param slot Slot-Name
     * @return Blend-Fortschritt
     */
    public float blendProgress(String slot) {
        SlotState state = slots.get(slot);
        if (state == null || state.previous == null || state.blendDuration <= 0f) {
            return 1f;
        }
        return Math.max(0f, Math.min(1f, state.blendElapsed / state.blendDuration));
    }

    /**
     * Prüft, ob ein Slot sich gerade im Übergang befindet.
     *
     * @param slot Slot-Name
     * @return {@code true} während des Überblendens
     */
    public boolean isBlending(String slot) {
        SlotState state = slots.get(slot);
        return state != null && state.previous != null;
    }

    /**
     * Liefert die aktuell aktive Variante eines Slots oder {@code null}, wenn noch keine gewählt wurde.
     *
     * @param slot Slot-Name
     * @return aktive Variante oder {@code null}
     */
    public Variant activeVariant(String slot) {
        SlotState state = slots.get(slot);
        return state == null ? null : state.active;
    }

    /**
     * Tastet die aktive Variante eines Slots ab und blendet bei laufendem Wechsel nahtlos mit der vorherigen.
     *
     * @param slot Slot-Name
     * @param time Clip-Zeit in Sekunden
     * @param out Ziel-Pose-Puffer
     * @param poseIndex Ziel-Pose-Index
     * @param scratch Hilfs-Pose-Puffer für den vorherigen Clip (gleiche Bone-Anzahl)
     */
    public void sample(String slot, float time, PoseBuffer out, int poseIndex, PoseBuffer scratch) {
        SlotState state = slots.get(slot);
        if (state == null || state.active == null) {
            throw new IllegalStateException("Slot nicht initialisiert: " + slot);
        }
        state.active.source().sample(time, out, poseIndex);
        if (state.previous != null && state.blendDuration > 0f) {
            float alpha = blendProgress(slot);
            if (alpha < 1f) {
                state.previous.source().sample(time, scratch, 0);
                out.blend(scratch, 0, out, poseIndex, alpha, poseIndex);
            }
        }
    }

    private static boolean isBetter(Variant candidate, Variant current) {
        if (candidate.priority() != current.priority()) {
            return candidate.priority() > current.priority();
        }
        return candidate.requiredTags().size() > current.requiredTags().size();
    }
}
