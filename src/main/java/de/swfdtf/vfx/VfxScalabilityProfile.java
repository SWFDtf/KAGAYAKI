package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Plattformspezifische Qualitätsskalierung für VFX-Emitter ohne Änderung der Quelldatei ({@code #4961}).
 *
 * <p>Skaliert Spawn-Raten, Burst-Größen und {@code maxParticles} über einen konfigurierbaren Multiplikator und
 * erlaubt das Abschalten optionaler Update-Module sowie das Überschreiben des Simulationsziels (CPU/GPU).</p>
 */
public final class VfxScalabilityProfile {

    /**
     * Vordefinierte Qualitätsstufe.
     */
    public enum Tier {
        /** Niedrig: 50 % Partikelbudget. */
        LOW(0.5f),
        /** Mittel: 75 % Partikelbudget. */
        MEDIUM(0.75f),
        /** Hoch: 100 % Partikelbudget. */
        HIGH(1.0f),
        /** Ultra: 100 % Partikelbudget ohne abgeschaltete Module. */
        ULTRA(1.0f);

        private final float defaultMultiplier;

        Tier(float defaultMultiplier) {
            this.defaultMultiplier = defaultMultiplier;
        }

        /**
         * Liefert den Standard-Spawn-Multiplikator dieser Stufe.
         *
         * @return Multiplikator in {@code (0, 1]}
         */
        public float defaultMultiplier() {
            return defaultMultiplier;
        }
    }

    private final Tier tier;
    private final float spawnMultiplier;
    private final Set<VfxModuleType> disabledModules;
    private final VfxSimTarget targetOverride;

    /**
     * Erzeugt ein Profil mit Standardwerten für die gewählte Qualitätsstufe.
     *
     * @param tier Qualitätsstufe
     */
    public VfxScalabilityProfile(Tier tier) {
        this(tier, Objects.requireNonNull(tier, "tier").defaultMultiplier(), Set.of(), null);
    }

    /**
     * Erzeugt ein benutzerdefiniertes Skalierungsprofil.
     *
     * @param tier Qualitätsstufe
     * @param spawnMultiplier Multiplikator für Spawn-Raten und Partikelobergrenzen (&gt; 0)
     * @param disabledModules optionale Update-Module, die entfernt werden sollen
     * @param targetOverride optionales Ersatz-Simulationsziel (oder {@code null})
     */
    public VfxScalabilityProfile(Tier tier, float spawnMultiplier, Set<VfxModuleType> disabledModules,
                                 VfxSimTarget targetOverride) {
        this.tier = Objects.requireNonNull(tier, "tier");
        if (!(spawnMultiplier > 0f) || !Float.isFinite(spawnMultiplier)) {
            throw new IllegalArgumentException("spawnMultiplier muss > 0 und endlich sein");
        }
        this.spawnMultiplier = spawnMultiplier;
        this.disabledModules = disabledModules == null || disabledModules.isEmpty()
                ? Set.of()
                : CollectionsHelper.immutableEnumSet(disabledModules);
        this.targetOverride = targetOverride;
    }

    /**
     * Erzeugt eine skalierte Laufzeitkopie des Emitters, ohne das Original-Asset zu verändern.
     *
     * @param asset unveränderliches Ausgangs-Asset
     * @return skaliertes Asset
     */
    public EmitterAsset applyTo(EmitterAsset asset) {
        Objects.requireNonNull(asset, "asset");
        int scaledMax = Math.max(1, Math.round(asset.maxParticles() * spawnMultiplier));
        VfxSimTarget sim = targetOverride != null ? targetOverride : asset.simulation();
        List<VfxModule> outModules = new ArrayList<>(asset.modules().size());
        for (VfxModule mod : asset.modules()) {
            if (mod.stage() == VfxStage.UPDATE && disabledModules.contains(mod.type())) {
                continue;
            }
            if (mod.type() == VfxModuleType.SPAWN_RATE) {
                Map<String, VfxParam> params = new LinkedHashMap<>(mod.params());
                params.put("rate", new VfxParam.FloatValue(mod.floatParam("rate") * spawnMultiplier));
                outModules.add(new VfxModule(mod.type(), params));
            } else if (mod.type() == VfxModuleType.SPAWN_BURST) {
                Map<String, VfxParam> params = new LinkedHashMap<>(mod.params());
                params.put("count", new VfxParam.IntValue(Math.round(mod.intParam("count") * spawnMultiplier)));
                outModules.add(new VfxModule(mod.type(), params));
            } else {
                outModules.add(mod);
            }
        }
        return new EmitterAsset(asset.name(), sim, asset.priority(), scaledMax,
                asset.duration(), asset.looping(), outModules);
    }

    /**
     * Liefert die Qualitätsstufe.
     *
     * @return Stufe
     */
    public Tier tier() {
        return tier;
    }

    /**
     * Liefert den Spawn-Multiplikator.
     *
     * @return Multiplikator
     */
    public float spawnMultiplier() {
        return spawnMultiplier;
    }

    private static final class CollectionsHelper {
        private CollectionsHelper() {
        }

        static Set<VfxModuleType> immutableEnumSet(Set<VfxModuleType> input) {
            EnumSet<VfxModuleType> copy = EnumSet.noneOf(VfxModuleType.class);
            copy.addAll(input);
            return Set.copyOf(copy);
        }
    }
}
