package de.swfdtf.state;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Isolierte State-Namespaces pro Modul ({@code #1110}): globale Kampagnenvariablen liegen im Namespace
 * {@link #GLOBAL}, kapitel- oder minispielspezifischer Zustand in eigenen Namespaces. {@link #resetScope(String)}
 * löscht ausschließlich den genannten Namespace.
 */
public final class ModuleStateScopes {

    /** Name des globalen Hauptstory-Namespace; er kann nicht zurückgesetzt werden. */
    public static final String GLOBAL = "main";

    private static final Pattern SCOPE_NAME = Pattern.compile("[a-z][a-z0-9_]*");

    private final Map<String, Map<String, Object>> scopes = new TreeMap<>();

    /** Erstellt einen leeren Speicher ohne Namespaces. */
    public ModuleStateScopes() {
        // Felder sind direkt initialisiert.
    }

    /**
     * Schreibt einen Wert in einen Namespace.
     *
     * @param scope Namespace-Name ({@code [a-z][a-z0-9_]*})
     * @param key Schlüssel
     * @param value Wert (nicht {@code null})
     */
    public void set(String scope, String key, Object value) {
        validateScope(scope);
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        scopes.computeIfAbsent(scope, s -> new HashMap<>()).put(key, value);
    }

    /**
     * Liest einen Wert aus einem Namespace.
     *
     * @param scope Namespace-Name
     * @param key Schlüssel
     * @return Wert oder leer
     */
    public Optional<Object> get(String scope, String key) {
        validateScope(scope);
        Map<String, Object> entries = scopes.get(scope);
        return entries == null ? Optional.empty() : Optional.ofNullable(entries.get(key));
    }

    /**
     * Entfernt einen Schlüssel aus einem Namespace.
     *
     * @param scope Namespace-Name
     * @param key Schlüssel
     */
    public void remove(String scope, String key) {
        validateScope(scope);
        Map<String, Object> entries = scopes.get(scope);
        if (entries != null) {
            entries.remove(key);
        }
    }

    /**
     * Setzt einen Namespace zurück und entfernt alle seine Schlüssel. Andere Namespaces bleiben unverändert.
     *
     * @param scope Namespace-Name
     * @throws IllegalArgumentException wenn der Hauptstory-Namespace ({@link #GLOBAL}) gemeint ist
     */
    public void resetScope(String scope) {
        validateScope(scope);
        if (GLOBAL.equals(scope)) {
            throw new IllegalArgumentException(
                    "Der Hauptstory-Namespace '" + GLOBAL + "' kann nicht zurückgesetzt werden");
        }
        scopes.remove(scope);
    }

    /**
     * Liefert die Schlüssel eines Namespace, sortiert.
     *
     * @param scope Namespace-Name
     * @return Schlüsselmenge (leer, falls unbekannt)
     */
    public Set<String> keys(String scope) {
        validateScope(scope);
        Map<String, Object> entries = scopes.get(scope);
        return entries == null ? Set.of() : new TreeSet<>(entries.keySet());
    }

    /**
     * Liefert alle Namespaces mit mindestens einem Schlüssel, sortiert.
     *
     * @return Namespace-Namen
     */
    public Set<String> scopes() {
        return new TreeSet<>(scopes.keySet());
    }

    private static void validateScope(String scope) {
        Objects.requireNonNull(scope, "scope");
        if (!SCOPE_NAME.matcher(scope).matches()) {
            throw new IllegalArgumentException("Ungültiger Namespace-Name: " + scope);
        }
    }
}
