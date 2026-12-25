package de.swfdtf.game;

/** Skriptvariablen ({@code $ name = ...}). */
public interface GameVars {

    /**
     * Methode {@code get}.
     *
     * @param name Variable
     * @return Wert oder {@code null}
     */
    Object get(String name);

    /**
     * Methode {@code set}.
     *
     * @param name  Variable
     * @param value Wert
     */
    void set(String name, Object value);

    /**
     * Methode {@code getInt}.
     *
     * @param name     Variable
     * @param fallback Wert, wenn die Variable fehlt oder keine Zahl ist
     * @return ganzzahliger Wert
     */
    default int getInt(String name, int fallback) {
        return get(name) instanceof Number n ? n.intValue() : fallback;
    }
}
