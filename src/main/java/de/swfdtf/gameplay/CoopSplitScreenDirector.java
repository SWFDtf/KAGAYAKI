package de.swfdtf.gameplay;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Splitscreen-Kameras und Input-Router für zwei lokale Spieler ({@code #3037}).
 *
 * <p>Viewports sind ganzzahlige, halboffene Rechtecke, die die Zielfläche lückenlos und überlappungsfrei
 * kacheln. Jeder Spieler hat eine eigene {@link Camera2D}, ein eigenes Eingabeprofil und einen eigenen
 * Tastenzustand; ein Gerät bzw. eine Taste kann nur einem Spieler gehören.</p>
 */
public final class CoopSplitScreenDirector {

    private static final double HYSTERESIS = 1.25;

    /** Spieler. */
    public enum Player {
        /** Spieler 1 (links bzw. oben). */
        ONE,
        /** Spieler 2 (rechts bzw. unten). */
        TWO
    }

    /** Teilungsrichtung. */
    public enum Split {
        /** Senkrechte Trennlinie: links/rechts. */
        VERTICAL,
        /** Waagerechte Trennlinie: oben/unten. */
        HORIZONTAL
    }

    /** Logische Aktion. */
    public enum Action {
        /** Links. */
        LEFT,
        /** Rechts. */
        RIGHT,
        /** Hoch. */
        UP,
        /** Runter. */
        DOWN,
        /** Bestätigen/Aktion. */
        PRIMARY
    }

    /** Geräteart. */
    public enum DeviceKind {
        /** Tastatur (Zonen dürfen sich dieselbe Tastatur teilen). */
        KEYBOARD,
        /** Gamepad. */
        GAMEPAD
    }

    /**
     * Eingabeprofil.
     *
     * @param kind     Geräteart
     * @param device   Geräteindex
     * @param bindings Taste/Button-Code auf Aktion
     */
    public record Profile(DeviceKind kind, int device, Map<Integer, Action> bindings) {
        /** Kopiert die Belegung. */
        public Profile {
            Objects.requireNonNull(kind, "kind");
            bindings = Map.copyOf(bindings);
        }

        private boolean conflictsWith(Profile other) {
            if (kind != other.kind || device != other.device) {
                return false;
            }
            return kind == DeviceKind.GAMEPAD || bindings.keySet().stream().anyMatch(other.bindings::containsKey);
        }
    }

    /**
     * Ausschnitt in Pixeln, halboffen {@code [x, x+width) × [y, y+height)}.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record Viewport(int x, int y, int width, int height) {
        /**
         * Prüft, ob sich zwei Ausschnitte Pixel teilen.
         *
         * @param o anderer Ausschnitt
         * @return {@code true} bei Überlappung
         */
        public boolean overlaps(Viewport o) {
            return x < o.x + o.width && o.x < x + width && y < o.y + o.height && o.y < y + height;
        }
    }

    private final Map<Player, Profile> profiles = new EnumMap<>(Player.class);
    private final Map<Player, Set<Integer>> held = new EnumMap<>(Player.class);
    private final Map<Player, Camera2D> cameras = new EnumMap<>(Player.class);
    private Split split = Split.VERTICAL;
    private int width;
    private int height;

    /**
     * Erzeugt den Director.
     *
     * @param width  Zielbreite ({@code >= 2})
     * @param height Zielhöhe ({@code >= 2})
     */
    public CoopSplitScreenDirector(int width, int height) {
        resize(width, height);
        for (Player player : Player.values()) {
            cameras.put(player, new Camera2D());
            held.put(player, new HashSet<>());
        }
    }

    /**
     * Ändert die Zielfläche.
     *
     * @param newWidth  Breite ({@code >= 2})
     * @param newHeight Höhe ({@code >= 2})
     */
    public void resize(int newWidth, int newHeight) {
        if (newWidth < 2 || newHeight < 2) {
            throw new IllegalArgumentException("Zielfläche: " + newWidth + "x" + newHeight);
        }
        width = newWidth;
        height = newHeight;
    }

    /**
     * Erzwingt eine Teilungsrichtung.
     *
     * @param value Richtung
     */
    public void setSplit(Split value) {
        split = Objects.requireNonNull(value, "value");
    }

    /**
     * Aktuelle Teilungsrichtung.
     *
     * @return Richtung
     */
    public Split split() {
        return split;
    }

    /**
     * Führt beide Kameras nach und wählt die Teilung dynamisch: seitlich getrennte Spieler links/rechts,
     * übereinander stehende oben/unten (mit Hysterese gegen Flackern).
     *
     * @param x1 Spieler 1, x
     * @param y1 Spieler 1, y
     * @param x2 Spieler 2, x
     * @param y2 Spieler 2, y
     */
    public void follow(double x1, double y1, double x2, double y2) {
        double dx = Math.abs(x2 - x1);
        double dy = Math.abs(y2 - y1);
        if (dy > dx * HYSTERESIS) {
            split = Split.HORIZONTAL;
        } else if (dx > dy * HYSTERESIS) {
            split = Split.VERTICAL;
        }
        camera(Player.ONE).lookAt(x1, y1);
        camera(Player.TWO).lookAt(x2, y2);
    }

    /**
     * Liefert den Ausschnitt eines Spielers.
     *
     * @param player Spieler
     * @return Ausschnitt
     */
    public Viewport viewport(Player player) {
        boolean first = player == Player.ONE;
        if (split == Split.VERTICAL) {
            int half = width / 2;
            return first ? new Viewport(0, 0, half, height) : new Viewport(half, 0, width - half, height);
        }
        int half = height / 2;
        return first ? new Viewport(0, 0, width, half) : new Viewport(0, half, width, height - half);
    }

    /**
     * Liefert die Kamera eines Spielers.
     *
     * @param player Spieler
     * @return Kamera
     */
    public Camera2D camera(Player player) {
        return cameras.get(player);
    }

    /**
     * Weist einem Spieler ein Profil zu; dessen gehaltene Tasten werden verworfen.
     *
     * @param player  Spieler
     * @param profile Profil
     * @throws IllegalStateException wenn Gerät oder Tasten dem anderen Spieler gehören
     */
    public void assign(Player player, Profile profile) {
        for (Map.Entry<Player, Profile> entry : profiles.entrySet()) {
            if (entry.getKey() != player && entry.getValue().conflictsWith(profile)) {
                throw new IllegalStateException("Eingabe gehört bereits " + entry.getKey());
            }
        }
        profiles.put(player, Objects.requireNonNull(profile, "profile"));
        held.get(player).clear();
    }

    /**
     * Leitet ein Eingabeereignis an höchstens den Besitzer weiter.
     *
     * @param kind    Geräteart
     * @param device  Geräteindex
     * @param code    Taste/Button
     * @param pressed gedrückt oder losgelassen
     * @return Empfänger oder {@code null}, wenn niemand zuständig ist
     */
    public Player dispatch(DeviceKind kind, int device, int code, boolean pressed) {
        for (Map.Entry<Player, Profile> entry : profiles.entrySet()) {
            Profile p = entry.getValue();
            if (p.kind() == kind && p.device() == device && p.bindings().containsKey(code)) {
                if (pressed) {
                    held.get(entry.getKey()).add(code);
                } else {
                    held.get(entry.getKey()).remove(code);
                }
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * Liefert die aktiven Aktionen eines Spielers.
     *
     * @param player Spieler
     * @return Aktionen
     */
    public Set<Action> actions(Player player) {
        Set<Action> result = EnumSet.noneOf(Action.class);
        Profile profile = profiles.get(player);
        for (int code : held.get(player)) {
            result.add(profile.bindings().get(code));
        }
        return result;
    }
}
