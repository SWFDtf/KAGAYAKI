package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Wertet Scharnierzustände faltbarer Geräte aus und ordnet Bühne und Textbox je Haltung an ({@code #5529}).
 *
 * <p>Ein halb geöffnetes Gerät mit horizontalem Scharnier gilt als {@link Posture#TABLETOP}. Im Tabletop-Modus
 * liegt die Textbox immer in der unteren Displayhälfte, die Bühne in der oberen. Die Scharnier-Eingabe
 * entspricht dem Jetpack-WindowManager-{@code FoldingFeature} und wird hier als eigener Record übergeben.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt die Prüfung im Tabletop-Emulator. Ohne Emulator prüft der Test
 * nur die berechnete Anordnung für simulierte Scharniere.</p>
 */
public final class FoldPostureListener {

    /** Ausrichtung des Scharniers. */
    public enum Orientation {
        /** Waagerechtes Scharnier (Tabletop). */
        HORIZONTAL,
        /** Senkrechtes Scharnier (Buch). */
        VERTICAL
    }

    /** Haltung des Geräts. */
    public enum Posture {
        /** Flach oder nicht gefaltet. */
        FLAT,
        /** Halb geöffnet, waagerechtes Scharnier. */
        TABLETOP,
        /** Halb geöffnet, senkrechtes Scharnier. */
        BOOK
    }

    /**
     * Scharnierzustand.
     *
     * @param orientation Ausrichtung des Scharniers
     * @param halfOpened  {@code true} bei halb geöffnetem Gerät
     * @param positionPx  Lage des Scharniers in Pixeln, von oben bzw. links gezählt
     */
    public record Hinge(Orientation orientation, boolean halfOpened, int positionPx) {

        /** Prüft, dass die Ausrichtung gesetzt ist. */
        public Hinge {
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /**
     * Rechteck in Display-Pixeln.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record Bounds(int x, int y, int width, int height) {
    }

    /**
     * Anordnung von Bühne und Textbox.
     *
     * @param stage   Bereich der Bühne
     * @param textBox Bereich der Textbox
     */
    public record Layout(Bounds stage, Bounds textBox) {
    }

    private final List<Consumer<Posture>> listeners = new ArrayList<>();
    private Posture current = Posture.FLAT;

    /** Erzeugt den Listener im Zustand {@link Posture#FLAT}. */
    public FoldPostureListener() {
        // Startzustand siehe Feldinitialisierung
    }

    /**
     * Registriert einen Empfänger für Haltungswechsel.
     *
     * @param listener Empfänger, wird bei jedem Wechsel mit der neuen Haltung aufgerufen
     */
    public void addListener(Consumer<Posture> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Übernimmt einen neuen Scharnierzustand und benachrichtigt bei Änderung die Empfänger.
     *
     * @param hinge neuer Zustand
     * @return ermittelte Haltung
     */
    public Posture update(Hinge hinge) {
        Posture next = postureOf(hinge);
        if (next != current) {
            current = next;
            for (Consumer<Posture> listener : listeners) {
                listener.accept(next);
            }
        }
        return next;
    }

    /**
     * Liefert die zuletzt ermittelte Haltung.
     *
     * @return Haltung
     */
    public Posture current() {
        return current;
    }

    /**
     * Ermittelt die Haltung aus dem Scharnierzustand.
     *
     * @param hinge Scharnierzustand
     * @return Haltung
     */
    public static Posture postureOf(Hinge hinge) {
        Objects.requireNonNull(hinge, "hinge");
        if (!hinge.halfOpened()) {
            return Posture.FLAT;
        }
        return hinge.orientation() == Orientation.HORIZONTAL ? Posture.TABLETOP : Posture.BOOK;
    }

    /**
     * Ordnet Bühne und Textbox für Haltung und Scharnier an.
     *
     * <p>Im Tabletop-Modus beginnt die Textbox bei {@code max(Scharnier, Höhe / 2)}. Sie liegt damit immer in
     * der unteren Displayhälfte, auch bei einem Scharnier nahe am oberen Rand. Im Buch-Modus teilen sich
     * Bühne und Textbox die Breite. Flach liegt die Textbox am unteren Rand auf einem Viertel der Höhe.</p>
     *
     * @param posture Haltung
     * @param hinge   Scharnierzustand (wird nur im Tabletop- und Buch-Modus genutzt)
     * @param width   Displaybreite, positiv
     * @param height  Displayhöhe, positiv
     * @return Anordnung
     * @throws IllegalArgumentException bei nicht positiver Größe
     */
    public static Layout layout(Posture posture, Hinge hinge, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Displaygröße muss positiv sein: " + width + "x" + height);
        }
        return switch (posture) {
            case TABLETOP -> {
                int textTop = Math.max(clamp(hinge.positionPx(), height), height / 2);
                yield new Layout(new Bounds(0, 0, width, textTop),
                        new Bounds(0, textTop, width, height - textTop));
            }
            case BOOK -> {
                int split = clamp(hinge.positionPx(), width);
                yield new Layout(new Bounds(0, 0, split, height),
                        new Bounds(split, 0, width - split, height));
            }
            case FLAT -> {
                int textHeight = height / 4;
                yield new Layout(new Bounds(0, 0, width, height),
                        new Bounds(0, height - textHeight, width, textHeight));
            }
        };
    }

    private static int clamp(int position, int extent) {
        return Math.max(1, Math.min(position, extent - 1));
    }
}
