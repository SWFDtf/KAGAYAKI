package de.swfdtf.gameplay;

import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Kachel-Trigger- und Schatztruhen-Persistenz für {@code TOP_DOWN_RPG} ({@code #3053}): speichert geöffnete
 * Truhen, umgelegte Hebel, besiegte Minibosse und Kachel-Auslöser eindeutig je Map-ID und Koordinate direkt im
 * {@link StateStore}. Dadurch überleben sämtliche Zustände sowohl Map-Wechsel als auch Save/Load ({@code .ksav})
 * und Rollback dauerhaft. Nicht thread-sicher.
 */
public final class WorldInteractableMap {

    private static final String PREFIX = "worldinteract.";
    private static final String ACTIVE_MAP_KEY = PREFIX + "active_map";

    /** Art eines interaktiven Welt-Objekts. */
    public enum InteractableKind {
        /** Schatztruhe (einmalig öffnend, bleibt dauerhaft geleert). */
        CHEST,
        /** Hebel (schaltbar zwischen aktiv und inaktiv, Zustand bleibt erhalten). */
        LEVER,
        /** Miniboss (einmalig besiegbar, erscheint nach Sieg nicht erneut). */
        MINIBOSS,
        /** Kachel-Auslöser (einmalig oder wiederholbar). */
        TILE_TRIGGER
    }

    /**
     * Eindeutiger Schlüssel aus Kartenkennung und Rasterkoordinate.
     *
     * @param mapId Kartenkennung (ohne Punkt)
     * @param x     Kachel-Spalte
     * @param y     Kachel-Zeile
     */
    public record TileKey(String mapId, int x, int y) {
        /** Prüft die Kartenkennung. */
        public TileKey {
            requireMapId(mapId);
        }
    }

    /**
     * Definition eines interaktiven Objekts auf einer Karte.
     *
     * @param mapId    Kartenkennung
     * @param x        Kachel-Spalte
     * @param y        Kachel-Zeile
     * @param kind     Objektart
     * @param rewardId Belohnungs- oder Zielkennung
     * @param oneShot  {@code true} für einmalige Auslösung (bei Truhen und Minibossen stets {@code true})
     */
    public record Interactable(
            String mapId,
            int x,
            int y,
            InteractableKind kind,
            String rewardId,
            boolean oneShot
    ) {
        /** Prüft und normalisiert die Angaben. */
        public Interactable {
            requireMapId(mapId);
            Objects.requireNonNull(kind, "kind");
            rewardId = rewardId == null ? "" : rewardId;
            if (kind == InteractableKind.CHEST || kind == InteractableKind.MINIBOSS) {
                oneShot = true;
            }
        }

        /**
         * Liefert den eindeutigen Kachelschlüssel.
         *
         * @return Schlüssel aus Map-ID und Koordinate
         */
        public TileKey key() {
            return new TileKey(mapId, x, y);
        }
    }

    /**
     * Ergebnis einer Interaktion mit einer Kachel.
     *
     * @param triggered       {@code true}, wenn die Aktion ausgelöst wurde
     * @param alreadyConsumed {@code true}, wenn ein einmaliges Objekt bereits verbraucht war
     * @param kind            Objektart (oder {@code null}, wenn an dieser Koordinate kein Objekt registriert ist)
     * @param rewardId        Belohnungs- oder Zielkennung
     * @param activeState     neuer boolescher Zustand (geöffnet/besiegt/umgelegt)
     */
    public record TriggerResult(
            boolean triggered,
            boolean alreadyConsumed,
            InteractableKind kind,
            String rewardId,
            boolean activeState
    ) {
    }

    private final StateStore state;
    private final Map<TileKey, Interactable> interactables = new LinkedHashMap<>();

    /**
     * Erzeugt eine Persistenzkarte auf Basis des gegebenen {@link StateStore}.
     *
     * @param state Spielzustand
     */
    public WorldInteractableMap(StateStore state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    /**
     * Registriert ein interaktives Objekt an {@code (mapId, x, y)}.
     *
     * @param interactable Objektdefinition
     * @throws IllegalArgumentException wenn die Koordinate auf dieser Karte bereits belegt ist
     */
    public void register(Interactable interactable) {
        Objects.requireNonNull(interactable, "interactable");
        if (interactables.putIfAbsent(interactable.key(), interactable) != null) {
            throw new IllegalArgumentException("Doppeltes Objekt an " + interactable.key());
        }
    }

    /**
     * Registriert eine Schatztruhe.
     *
     * @param mapId    Kartenkennung
     * @param x        Spalte
     * @param y        Zeile
     * @param rewardId Inhalt/Belohnung
     */
    public void registerChest(String mapId, int x, int y, String rewardId) {
        register(new Interactable(mapId, x, y, InteractableKind.CHEST, rewardId, true));
    }

    /**
     * Registriert einen umschaltbaren Hebel.
     *
     * @param mapId    Kartenkennung
     * @param x        Spalte
     * @param y        Zeile
     * @param targetId Zielkennung (z. B. Tor)
     */
    public void registerLever(String mapId, int x, int y, String targetId) {
        register(new Interactable(mapId, x, y, InteractableKind.LEVER, targetId, false));
    }

    /**
     * Registriert einen einmalig besiegbaren Miniboss.
     *
     * @param mapId  Kartenkennung
     * @param x      Spalte
     * @param y      Zeile
     * @param bossId Miniboss-Kennung
     */
    public void registerMiniboss(String mapId, int x, int y, String bossId) {
        register(new Interactable(mapId, x, y, InteractableKind.MINIBOSS, bossId, true));
    }

    /**
     * Registriert einen Kachel-Trigger.
     *
     * @param mapId     Kartenkennung
     * @param x         Spalte
     * @param y         Zeile
     * @param triggerId Auslöser-Kennung
     * @param oneShot   {@code true} für einmalige Auslösung
     */
    public void registerTileTrigger(String mapId, int x, int y, String triggerId, boolean oneShot) {
        register(new Interactable(mapId, x, y, InteractableKind.TILE_TRIGGER, triggerId, oneShot));
    }

    /**
     * Wechselt die aktive Karte im {@link StateStore}, ohne gespeicherte Objektzustände zu verändern.
     *
     * @param mapId neue Kartenkennung
     */
    public void enterMap(String mapId) {
        requireMapId(mapId);
        state.set(ACTIVE_MAP_KEY, mapId);
    }

    /**
     * Liefert die zuletzt betretene Kartenkennung.
     *
     * @return Kartenkennung oder leerer String
     */
    public String activeMap() {
        return state.getString(ACTIVE_MAP_KEY, "");
    }

    /**
     * Löst die Interaktion an {@code (mapId, x, y)} aus.
     *
     * @param mapId Kartenkennung
     * @param x     Spalte
     * @param y     Zeile
     * @return Interaktionsergebnis
     */
    public TriggerResult interact(String mapId, int x, int y) {
        TileKey key = new TileKey(mapId, x, y);
        Interactable item = interactables.get(key);
        if (item == null) {
            return new TriggerResult(false, false, null, "", false);
        }
        String stateKey = stateKey(mapId, x, y);
        boolean current = state.getBoolean(stateKey, false);
        if (item.kind() == InteractableKind.LEVER) {
            boolean next = !current;
            state.set(stateKey, next);
            return new TriggerResult(true, false, InteractableKind.LEVER, item.rewardId(), next);
        }
        if (item.oneShot() && current) {
            return new TriggerResult(false, true, item.kind(), item.rewardId(), true);
        }
        state.set(stateKey, true);
        return new TriggerResult(true, false, item.kind(), item.rewardId(), true);
    }

    /**
     * Markiert ein Objekt (z. B. nach einem gewonnenen Miniboss-Kampf) dauerhaft als verbraucht.
     *
     * @param mapId Kartenkennung
     * @param x     Spalte
     * @param y     Zeile
     * @return {@code true}, wenn sich der Zustand von offen auf verbraucht geändert hat
     */
    public boolean markConsumed(String mapId, int x, int y) {
        requireMapId(mapId);
        String stateKey = stateKey(mapId, x, y);
        if (state.getBoolean(stateKey, false)) {
            return false;
        }
        state.set(stateKey, true);
        return true;
    }

    /**
     * Prüft, ob eine Schatztruhe an dieser Koordinate bereits geöffnet wurde.
     *
     * @param mapId Kartenkennung
     * @param x     Spalte
     * @param y     Zeile
     * @return {@code true}, wenn die Truhe geleert ist
     */
    public boolean isChestOpened(String mapId, int x, int y) {
        return isStateActive(mapId, x, y);
    }

    /**
     * Prüft, ob ein Hebel an dieser Koordinate umgelegt (aktiv) ist.
     *
     * @param mapId Kartenkennung
     * @param x     Spalte
     * @param y     Zeile
     * @return {@code true}, wenn aktiv
     */
    public boolean isLeverActive(String mapId, int x, int y) {
        return isStateActive(mapId, x, y);
    }

    /**
     * Prüft, ob ein Miniboss an dieser Koordinate bereits besiegt wurde.
     *
     * @param mapId Kartenkennung
     * @param x     Spalte
     * @param y     Zeile
     * @return {@code true}, wenn besiegt
     */
    public boolean isMinibossDefeated(String mapId, int x, int y) {
        return isStateActive(mapId, x, y);
    }

    /**
     * Prüft den gespeicherten booleschen Zustand einer Koordinate auf {@code mapId}.
     *
     * @param mapId Kartenkennung
     * @param x     Spalte
     * @param y     Zeile
     * @return {@code true}, wenn geöffnet/aktiv/besiegt/ausgelöst
     */
    public boolean isStateActive(String mapId, int x, int y) {
        requireMapId(mapId);
        return state.getBoolean(stateKey(mapId, x, y), false);
    }

    /**
     * Liefert alle registrierten Objekte auf einer Karte in Registrierungsreihenfolge.
     *
     * @param mapId Kartenkennung
     * @return Liste der Objekte
     */
    public List<Interactable> interactablesOnMap(String mapId) {
        requireMapId(mapId);
        List<Interactable> out = new ArrayList<>();
        for (Interactable item : interactables.values()) {
            if (item.mapId().equals(mapId)) {
                out.add(item);
            }
        }
        return List.copyOf(out);
    }

    /**
     * Liefert alle noch nicht verbrauchten (offenen) Objekte auf einer Karte.
     *
     * @param mapId Kartenkennung
     * @return offene Objekte
     */
    public List<Interactable> remainingOnMap(String mapId) {
        requireMapId(mapId);
        List<Interactable> out = new ArrayList<>();
        for (Interactable item : interactables.values()) {
            if (item.mapId().equals(mapId) && (!item.oneShot() || !isStateActive(mapId, item.x(), item.y()))) {
                out.add(item);
            }
        }
        return List.copyOf(out);
    }

    private static String stateKey(String mapId, int x, int y) {
        return PREFIX + "tile." + mapId + "." + x + "." + y;
    }

    private static void requireMapId(String mapId) {
        if (mapId == null || mapId.isBlank() || mapId.indexOf('.') >= 0) {
            throw new IllegalArgumentException("Ungültige Kartenkennung: " + mapId);
        }
    }
}
