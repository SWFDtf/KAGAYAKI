package de.swfdtf.graphics;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Blendet die Uniform-Parameter zweier Post-FX-Composer-Graphen stufenlos über eine Zielzeit ({@code #1498}).
 *
 * <p>Uniforms heißen {@code pass.uniform}. Fehlt ein Uniform in einem Profil (Pass nicht vorhanden oder
 * deaktiviert), wird von bzw. zu seinem Neutralwert geblendet (ohne Angabe {@code 0}). LUTs werden über Gewichte
 * gemischt, nie über Indizes. Ein Zonenwechsel während einer laufenden Blende startet beim aktuellen Zustand.</p>
 */
public final class PostFxProfileBlender {

    /**
     * Zustand einer Zone bzw. eines Frames.
     *
     * @param uniforms Uniform-Werte nach {@code pass.uniform}
     * @param lutWeights LUT-Name auf Gewicht; die Gewichte summieren sich auf {@code 1} (leer = keine LUT)
     */
    public record Profile(Map<String, float[]> uniforms, Map<String, Float> lutWeights) {

        /** Kopiert die Karten. */
        public Profile {
            uniforms = copy(uniforms);
            lutWeights = Map.copyOf(lutWeights);
        }

        /**
         * Erzeugt ein Profil aus einem Composer-Graphen; Uniforms deaktivierter oder fehlender Passes entfallen.
         *
         * @param graph    Graph der Zone
         * @param uniforms Werte nach {@code pass.uniform}
         * @param lut      LUT der Zone oder {@code null}
         * @return Profil
         */
        public static Profile of(PostFxComposer graph, Map<String, float[]> uniforms, String lut) {
            Set<String> active = new LinkedHashSet<>();
            for (PostFxComposer.PassSpec pass : graph.passes()) {
                if (pass.enabled()) {
                    active.add(pass.name());
                }
            }
            Map<String, float[]> used = new LinkedHashMap<>();
            uniforms.forEach((key, value) -> {
                int dot = key.indexOf('.');
                if (dot > 0 && active.contains(key.substring(0, dot))) {
                    used.put(key, value);
                }
            });
            return new Profile(used, lut == null ? Map.of() : Map.of(lut, 1f));
        }
    }

    private final Map<String, float[]> neutral;
    private Profile from;
    private Profile to;
    private Profile current;
    private double duration;
    private double elapsed;

    /**
     * Erzeugt den Blender.
     *
     * @param initial Startzone
     * @param neutral Neutralwerte für einseitig vorhandene Uniforms
     */
    public PostFxProfileBlender(Profile initial, Map<String, float[]> neutral) {
        this.current = Objects.requireNonNull(initial, "initial");
        this.from = initial;
        this.to = initial;
        this.neutral = copy(neutral);
    }

    /**
     * Beginnt den Übergang in eine neue Zone.
     *
     * @param target  Zielzone
     * @param seconds Zielzeit; {@code 0} schaltet beim nächsten {@link #update(double)} um
     */
    public void transitionTo(Profile target, double seconds) {
        if (!(seconds >= 0.0)) {
            throw new IllegalArgumentException("Zielzeit darf nicht negativ sein: " + seconds);
        }
        this.from = current;
        this.to = Objects.requireNonNull(target, "target");
        this.duration = seconds;
        this.elapsed = 0.0;
    }

    /**
     * Schreitet die Blende fort.
     *
     * @param dt Frame-Dauer in Sekunden
     * @return Zustand dieses Frames; nach Ablauf der Zielzeit exakt das Zielprofil
     */
    public Profile update(double dt) {
        elapsed = Math.min(duration, elapsed + Math.max(0.0, dt));
        if (elapsed >= duration - 1e-9) {
            current = to;
            return current;
        }
        double x = elapsed / duration;
        float w = (float) (x * x * (3.0 - 2.0 * x));
        Set<String> keys = new LinkedHashSet<>(from.uniforms().keySet());
        keys.addAll(to.uniforms().keySet());
        Map<String, float[]> mixed = new LinkedHashMap<>();
        for (String key : keys) {
            float[] a = from.uniforms().get(key);
            float[] b = to.uniforms().get(key);
            int size = a != null ? a.length : b.length;
            float[] out = new float[size];
            for (int i = 0; i < size; i++) {
                float start = a != null ? a[i] : neutralValue(key, i);
                float end = b != null ? b[i] : neutralValue(key, i);
                out[i] = start + (end - start) * w;
            }
            mixed.put(key, out);
        }
        Map<String, Float> luts = new HashMap<>();
        from.lutWeights().forEach((name, weight) -> luts.merge(name, weight * (1f - w), Float::sum));
        to.lutWeights().forEach((name, weight) -> luts.merge(name, weight * w, Float::sum));
        current = new Profile(mixed, luts);
        return current;
    }

    /**
     * Prüft, ob eine Blende läuft.
     *
     * @return {@code true} bis zum Erreichen des Ziels
     */
    public boolean isBlending() {
        return current != to;
    }

    private float neutralValue(String key, int index) {
        float[] value = neutral.get(key);
        return value == null ? 0f : value[index];
    }

    private static Map<String, float[]> copy(Map<String, float[]> source) {
        Map<String, float[]> out = new LinkedHashMap<>();
        source.forEach((key, value) -> out.put(key, value.clone()));
        return java.util.Collections.unmodifiableMap(out);
    }
}
