package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Posen- und Blocking-Solver des Stage-Directors ({@code #4239}): stellt bis zu sechs Charaktere auf benannte Slots,
 * leitet Z-Order und Blickrichtungs-Spiegelung ab und hält die Figuren überlappungsfrei.
 *
 * <p>Koordinaten sind normiert: {@code x ∈ [0, 1]} über die Bühnenbreite. Jeder Slot trägt höchstens eine Figur; ein
 * Wechsel auf einen belegten Slot tauscht beide. Näher an der Mitte liegt weiter vorn. Figuren blicken zur Mitte; in
 * der Mitte zur Seite mit mehr Figuren, bei Gleichstand in ihre Originalrichtung. Reichen die Slot-Abstände für die
 * Breiten nicht, werden Figuren seitlich verschoben und nötigenfalls gemeinsam verkleinert.</p>
 */
public final class BlockingSolver {

    /** Höchstzahl gleichzeitiger Figuren. */
    public static final int MAX_CHARACTERS = 6;

    /** Benannter Bühnenplatz (Deklaration von links nach rechts). */
    public enum Slot {
        /** Ganz links. */
        LEFT_FAR(0.10f, 1),
        /** Links. */
        LEFT(0.23f, 3),
        /** Links nahe der Mitte. */
        LEFT_NEAR(0.36f, 5),
        /** Mitte. */
        CENTER(0.50f, 7),
        /** Rechts nahe der Mitte. */
        RIGHT_NEAR(0.64f, 6),
        /** Rechts. */
        RIGHT(0.77f, 4),
        /** Ganz rechts. */
        RIGHT_FAR(0.90f, 2);

        private final float x;
        private final int zOrder;

        Slot(float x, int zOrder) {
            this.x = x;
            this.zOrder = zOrder;
        }

        /**
         * Liefert den Skriptnamen, z. B. {@code left_far}.
         *
         * @return Name in Kleinbuchstaben
         */
        public String scriptName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /**
         * Sucht einen Slot per Skriptname.
         *
         * @param name Name wie {@code right_near}
         * @return Slot
         * @throws IllegalArgumentException bei unbekanntem Namen
         */
        public static Slot of(String name) {
            for (Slot s : values()) {
                if (s.scriptName().equals(name)) {
                    return s;
                }
            }
            throw new IllegalArgumentException("unbekannter Slot: " + name);
        }
    }

    /** Blickrichtung. */
    public enum Facing {
        /** Nach links. */
        LEFT,
        /** Nach rechts. */
        RIGHT
    }

    /**
     * Gelöste Aufstellung einer Figur.
     *
     * @param id       Charakter
     * @param slot     belegter Slot
     * @param x        Mittelpunkt {@code [0, 1]}
     * @param width    Breite nach Skalierung
     * @param scale    gemeinsamer Verkleinerungsfaktor {@code (0, 1]}
     * @param zOrder   Zeichenreihenfolge (größer = weiter vorn)
     * @param mirrored {@code true}, falls das Sprite horizontal gespiegelt werden muss
     */
    public record Placement(CharacterId id, Slot slot, float x, float width, float scale, int zOrder,
                            boolean mirrored) {
    }

    private record Actor(Slot slot, Facing artFacing, float width) {
        private Actor at(Slot target) {
            return new Actor(target, artFacing, width);
        }
    }

    private final Map<CharacterId, Actor> actors = new LinkedHashMap<>();

    /** Erzeugt eine leere Bühne. */
    public BlockingSolver() {
    }

    /**
     * Stellt eine neue Figur auf einen freien Slot.
     *
     * @param id        Charakter
     * @param slot      freier Slot
     * @param artFacing Blickrichtung des unveränderten Sprites
     * @param width     Breite als Anteil der Bühne {@code (0, 1]}
     * @throws IllegalArgumentException falls Figur vorhanden, Slot belegt, Bühne voll oder Breite ungültig
     */
    public void place(CharacterId id, Slot slot, Facing artFacing, float width) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(artFacing, "artFacing");
        if (!(width > 0f && width <= 1f)) {
            throw new IllegalArgumentException("Breite außerhalb (0, 1]: " + width);
        }
        if (actors.containsKey(id) || occupant(slot) != null || actors.size() >= MAX_CHARACTERS) {
            throw new IllegalArgumentException("Figur kann nicht gestellt werden: " + id.value() + " -> " + slot);
        }
        actors.put(id, new Actor(slot, artFacing, width));
    }

    /**
     * Bewegt eine Figur; ist der Zielslot belegt, tauschen beide die Plätze.
     *
     * @param id     Charakter auf der Bühne
     * @param target Zielslot
     */
    public void move(CharacterId id, Slot target) {
        Objects.requireNonNull(target, "target");
        Actor actor = require(id);
        CharacterId other = occupant(target);
        if (other != null && !other.equals(id)) {
            actors.put(other, actors.get(other).at(actor.slot()));
        }
        actors.put(id, actor.at(target));
    }

    /**
     * Entfernt eine Figur.
     *
     * @param id Charakter auf der Bühne
     */
    public void remove(CharacterId id) {
        require(id);
        actors.remove(id);
    }

    /**
     * Löst die aktuelle Aufstellung.
     *
     * @return Platzierungen in Zeichenreihenfolge (hinten zuerst)
     */
    public List<Placement> solve() {
        List<Map.Entry<CharacterId, Actor>> row = new ArrayList<>(actors.entrySet());
        row.sort(Comparator.comparing(e -> e.getValue().slot()));
        int n = row.size();
        float total = 0f;
        for (Map.Entry<CharacterId, Actor> e : row) {
            total += e.getValue().width();
        }
        float scale = total > 1f ? 1f / total : 1f;
        float[] w = new float[n];
        float[] x = new float[n];
        for (int i = 0; i < n; i++) {
            w[i] = row.get(i).getValue().width() * scale;
            float min = i == 0 ? w[0] / 2f : x[i - 1] + (w[i - 1] + w[i]) / 2f;
            x[i] = Math.max(row.get(i).getValue().slot().x, min);
        }
        for (int i = n - 1; i >= 0; i--) {
            float max = i == n - 1 ? 1f - w[i] / 2f : x[i + 1] - (w[i + 1] + w[i]) / 2f;
            x[i] = Math.min(x[i], max);
        }
        int balance = 0;
        for (Actor a : actors.values()) {
            balance += Integer.signum(a.slot().compareTo(Slot.CENTER));
        }
        List<Placement> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Actor a = row.get(i).getValue();
            int side = a.slot().compareTo(Slot.CENTER);
            Facing facing;
            if (side != 0) {
                facing = side < 0 ? Facing.RIGHT : Facing.LEFT;
            } else if (balance != 0) {
                facing = balance < 0 ? Facing.LEFT : Facing.RIGHT;
            } else {
                facing = a.artFacing();
            }
            result.add(new Placement(row.get(i).getKey(), a.slot(), x[i], w[i], scale, a.slot().zOrder,
                    facing != a.artFacing()));
        }
        result.sort(Comparator.comparingInt(Placement::zOrder));
        return List.copyOf(result);
    }

    private Actor require(CharacterId id) {
        Actor actor = actors.get(Objects.requireNonNull(id, "id"));
        if (actor == null) {
            throw new IllegalArgumentException("Figur nicht auf der Bühne: " + id.value());
        }
        return actor;
    }

    private CharacterId occupant(Slot slot) {
        for (Map.Entry<CharacterId, Actor> e : actors.entrySet()) {
            if (e.getValue().slot() == slot) {
                return e.getKey();
            }
        }
        return null;
    }
}
