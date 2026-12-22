package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Rezeptregister für GPU-Ressourcen ({@code #5560}): Zu jeder Ressource werden zwei Schritte hinterlegt, mit denen
 * sie nach einem Kontextverlust neu entsteht. {@code forget} verwirft die alten Handles <em>ohne</em> GL-Aufrufe (der
 * Kontext, der sie besaß, ist zerstört; ihre Namen dürfen im neuen Kontext nicht gelöscht werden), {@code recreate}
 * legt die Ressource im aktuellen Kontext neu an. Die Wiederherstellung läuft deterministisch in
 * Registrierungsreihenfolge. Nicht thread-sicher; gedacht für den Render-Thread.
 */
public final class GpuRecipeRegistry {

    /**
     * Ergebnis einer Wiederherstellung.
     *
     * @param restored      Namen der neu erzeugten Ressourcen in Ausführungsreihenfolge
     * @param failures      fehlgeschlagene Ressourcen mit Fehlermeldung
     * @param durationNanos Gesamtdauer
     */
    public record Report(List<String> restored, Map<String, String> failures, long durationNanos) {
    }

    private record Recipe(Runnable forget, Runnable recreate) {
    }

    private final Map<String, Recipe> recipes = new LinkedHashMap<>();

    /** Erzeugt ein leeres Register. */
    public GpuRecipeRegistry() {
    }

    /**
     * Hinterlegt das Rezept einer Ressource.
     *
     * @param name     eindeutiger Name
     * @param forget   verwirft alte Handles ohne GL-Aufrufe
     * @param recreate legt die Ressource im aktuellen Kontext neu an
     * @throws IllegalArgumentException wenn der Name bereits belegt ist
     */
    public void register(String name, Runnable forget, Runnable recreate) {
        Objects.requireNonNull(name, "name");
        Recipe recipe = new Recipe(Objects.requireNonNull(forget, "forget"),
                Objects.requireNonNull(recreate, "recreate"));
        if (recipes.putIfAbsent(name, recipe) != null) {
            throw new IllegalArgumentException("Rezept bereits registriert: " + name);
        }
    }

    /**
     * Entfernt ein Rezept (Ressource wurde regulär freigegeben).
     *
     * @param name Name
     * @return {@code true}, wenn es das Rezept gab
     */
    public boolean unregister(String name) {
        return recipes.remove(name) != null;
    }

    /**
     * Namen der registrierten Ressourcen.
     *
     * @return Namen in Registrierungsreihenfolge
     */
    public List<String> names() {
        return List.copyOf(recipes.keySet());
    }

    /**
     * Stellt nach einem Kontextverlust alle Ressourcen wieder her: erst verwerfen alle Rezepte ihre Handles, dann
     * entstehen die Ressourcen neu. Ein Fehler bei einer Ressource bricht die übrigen nicht ab.
     *
     * @return Ergebnis
     */
    public Report restoreAfterContextLoss() {
        long start = System.nanoTime();
        Map<String, String> failures = new LinkedHashMap<>();
        recipes.forEach((name, recipe) -> {
            try {
                recipe.forget().run();
            } catch (RuntimeException e) {
                failures.put(name, String.valueOf(e.getMessage()));
            }
        });
        List<String> restored = new ArrayList<>();
        recipes.forEach((name, recipe) -> {
            if (failures.containsKey(name)) {
                return;
            }
            try {
                recipe.recreate().run();
                restored.add(name);
            } catch (RuntimeException e) {
                failures.put(name, String.valueOf(e.getMessage()));
            }
        });
        return new Report(restored, failures, System.nanoTime() - start);
    }
}
