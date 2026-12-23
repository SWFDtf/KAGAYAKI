package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Transaktionale Änderung über mehrere {@link ModuleStateScopes}-Namespaces ({@code #1159}). Alle Schreibzugriffe
 * werden journalisiert. {@link #commit()} übernimmt sie endgültig, {@link #rollback()} stellt jeden berührten Schlüssel
 * in seinen Ausgangszustand zurück, auch wenn er vorher nicht existierte. Ohne Commit wird beim Schließen automatisch
 * zurückgerollt, sodass eine Ausnahme im Skript-Schritt keinen halben Zustand hinterlässt.
 */
public final class StateTransaction implements AutoCloseable {

    private record Undo(String scope, String key, Optional<Object> previous) {
    }

    private final ModuleStateScopes scopes;
    private final List<Undo> journal = new ArrayList<>();
    private boolean open = true;

    /**
     * Startet eine Transaktion über den angegebenen Speicher.
     *
     * @param scopes Ziel-Speicher
     */
    public StateTransaction(ModuleStateScopes scopes) {
        this.scopes = Objects.requireNonNull(scopes, "scopes");
    }

    /**
     * Schreibt einen Wert innerhalb der Transaktion.
     *
     * @param scope Namespace
     * @param key Schlüssel
     * @param value Wert (nicht {@code null})
     * @throws IllegalStateException wenn die Transaktion bereits abgeschlossen ist
     */
    public void set(String scope, String key, Object value) {
        requireOpen();
        journal.add(new Undo(scope, key, scopes.get(scope, key)));
        scopes.set(scope, key, value);
    }

    /**
     * Übernimmt alle Änderungen endgültig.
     *
     * @throws IllegalStateException wenn die Transaktion bereits abgeschlossen ist
     */
    public void commit() {
        requireOpen();
        journal.clear();
        open = false;
    }

    /**
     * Stellt alle berührten Schlüssel in umgekehrter Reihenfolge wieder her. Ohne Wirkung nach Abschluss.
     */
    public void rollback() {
        if (!open) {
            return;
        }
        for (int i = journal.size() - 1; i >= 0; i--) {
            Undo u = journal.get(i);
            if (u.previous().isPresent()) {
                scopes.set(u.scope(), u.key(), u.previous().get());
            } else {
                scopes.remove(u.scope(), u.key());
            }
        }
        journal.clear();
        open = false;
    }

    /** Macht eine nicht committete Transaktion rückgängig. */
    @Override
    public void close() {
        rollback();
    }

    /**
     * Liefert, ob die Transaktion noch offen ist.
     *
     * @return {@code true} vor Commit oder Rollback
     */
    public boolean isOpen() {
        return open;
    }

    private void requireOpen() {
        if (!open) {
            throw new IllegalStateException("Transaktion ist bereits abgeschlossen");
        }
    }
}
