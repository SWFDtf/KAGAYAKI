package de.swfdtf.ui;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Typprüfung für Drag-and-Drop-Nutzlasten ({@code #1943}), z. B. {@code item/weapon} oder {@code save/slot}.
 *
 * <p>Ein typisiertes Ziel nimmt denselben Typ und ausdrücklich freigegebene Typen an; untypisierte Ziele
 * nehmen alles an (bisheriges Verhalten).</p>
 */
public final class DragPayloadMimeRegistry {

    private final Map<String, Set<String>> accepted = new HashMap<>();

    /** Erzeugt eine leere Regelmenge. */
    public DragPayloadMimeRegistry() {
    }

    /**
     * Erlaubt zusätzlich einen Nutzlast-Typ auf einem Zieltyp; {@code item/*} passt auf alle Untertypen.
     *
     * @param targetType Typ des Ziels
     * @param dragType   erlaubter Typ oder Muster
     * @return diese Registry
     */
    public DragPayloadMimeRegistry allow(String targetType, String dragType) {
        accepted.computeIfAbsent(Objects.requireNonNull(targetType, "targetType"), k -> new HashSet<>())
                .add(Objects.requireNonNull(dragType, "dragType"));
        return this;
    }

    /**
     * Prüft eine Ablage.
     *
     * @param dragType   Typ der gezogenen Nutzlast oder {@code null}
     * @param targetType Typ des Ziels oder {@code null}
     * @return {@code true}, wenn abgelegt werden darf
     */
    public boolean accepts(String dragType, String targetType) {
        if (targetType == null) {
            return true;
        }
        if (dragType == null) {
            return false;
        }
        Set<String> extra = accepted.getOrDefault(targetType, Set.of());
        int slash = dragType.indexOf('/');
        return dragType.equals(targetType) || extra.contains(dragType)
                || slash > 0 && extra.contains(dragType.substring(0, slash) + "/*");
    }
}
