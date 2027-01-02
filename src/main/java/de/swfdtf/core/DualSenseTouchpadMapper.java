package de.swfdtf.core;

import java.util.Objects;
import java.util.Optional;

/**
 * Dekodiert die zwei Kontaktpunkte des DualSense-Touchpads (1920 × 942) und erkennt Wische ({@code #2455}).
 * Nicht thread-sicher.
 */
public final class DualSenseTouchpadMapper {

    private static final int WIDTH = 1920;
    private static final int SWIPE_DISTANCE = 300;
    private static final long SWIPE_MS = 500L;

    /**
     * Ein Kontaktpunkt.
     *
     * @param active Finger liegt auf
     * @param id     Kontaktnummer
     * @param x      0 bis 1919
     * @param y      0 bis 941
     */
    public record Contact(boolean active, int id, int x, int y) {
    }

    /** Wischrichtung. */
    public enum Swipe {
        /** Nach oben. */
        UP,
        /** Nach unten. */
        DOWN,
        /** Nach links. */
        LEFT,
        /** Nach rechts. */
        RIGHT
    }

    private final java.util.Map<Swipe, String> actions = new java.util.EnumMap<>(Swipe.class);
    private Contact start;
    private Contact last;
    private long startMs;

    /** Erstellt den Treiber ohne Wisch-Belegung. */
    public DualSenseTouchpadMapper() {
    }

    /**
     * Dekodiert einen 4-Byte-Kontaktblock des Input-Reports.
     *
     * @param report Report
     * @param offset Beginn des Blocks
     * @return Kontakt
     */
    public static Contact decode(byte[] report, int offset) {
        int first = report[offset] & 0xFF;
        int x = (report[offset + 1] & 0xFF) | (report[offset + 2] & 0x0F) << 8;
        int y = (report[offset + 2] & 0xF0) >> 4 | (report[offset + 3] & 0xFF) << 4;
        return new Contact((first & 0x80) == 0, first & 0x7F, x, y);
    }

    /**
     * Gibt an, auf welcher Hälfte geklickt wurde.
     *
     * @param contact Kontakt beim Klick
     * @return {@code true} für die linke Hälfte
     */
    public static boolean isLeftZone(Contact contact) {
        return contact.x() < WIDTH / 2;
    }

    /**
     * Belegt einen Wisch.
     *
     * @param swipe  Richtung
     * @param action Aktionsname, z. B. {@code "HistoryLogScreen"}
     */
    public void bind(Swipe swipe, String action) {
        actions.put(Objects.requireNonNull(swipe, "swipe"), Objects.requireNonNull(action, "action"));
    }

    /**
     * Verfolgt den ersten Finger.
     *
     * @param contact Kontakt
     * @param timeMs  monotone Zeit
     * @return die belegte Aktion beim Abheben nach einem Wisch
     */
    public Optional<String> update(Contact contact, long timeMs) {
        if (contact.active()) {
            if (start == null || start.id() != contact.id()) {
                start = contact;
                startMs = timeMs;
            }
            last = contact;
            return Optional.empty();
        }
        Contact from = start;
        start = null;
        if (from == null || timeMs - startMs > SWIPE_MS) {
            return Optional.empty();
        }
        int dx = last.x() - from.x();
        int dy = last.y() - from.y();
        if (Math.max(Math.abs(dx), Math.abs(dy)) < SWIPE_DISTANCE) {
            return Optional.empty();
        }
        Swipe swipe = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Swipe.RIGHT : Swipe.LEFT)
                : (dy > 0 ? Swipe.DOWN : Swipe.UP);
        return Optional.ofNullable(actions.get(swipe));
    }
}
