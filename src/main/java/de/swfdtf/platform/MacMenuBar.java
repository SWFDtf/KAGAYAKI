package de.swfdtf.platform;

import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Einträge des macOS-Anwendungsmenüs und ihre Tastenkürzel ({@code #5455}): Über, Einstellungen
 * (Cmd+Komma) und Beenden (Cmd+Q).
 *
 * <p>GLFW legt unter macOS bereits ein Anwendungsmenü an, dessen Eintrag „Beenden“ ein Schließen-Ereignis für alle
 * Fenster auslöst. Dieses Ereignis behandelt {@link QuitCoordinator} als geordnetes Beenden. Die Klasse bündelt die
 * Aktionen der Einträge und verteilt Tastenereignisse auf sie; das Anlegen zusätzlicher nativer Menüeinträge
 * (Objective-C-Laufzeit) ist nicht Teil dieser Klasse.</p>
 */
public final class MacMenuBar {

    /** Menüeintrag des Anwendungsmenüs. */
    public enum Item {
        /** „Über …“. */
        ABOUT("Über KAGAYAKI", -1),
        /** „Einstellungen …“ mit Cmd+Komma. */
        PREFERENCES("Einstellungen\u2026", GLFW.GLFW_KEY_COMMA),
        /** „Beenden“ mit Cmd+Q. */
        QUIT("KAGAYAKI beenden", GLFW.GLFW_KEY_Q);

        private final String title;
        private final int key;

        Item(String title, int key) {
            this.title = title;
            this.key = key;
        }

        /**
         * Liefert den Menütitel.
         *
         * @return Titel
         */
        public String title() {
            return title;
        }

        /**
         * Liefert die GLFW-Taste des Kürzels mit Cmd.
         *
         * @return Tastencode oder -1 ohne Kürzel
         */
        public int key() {
            return key;
        }
    }

    private final Runnable about;
    private final Runnable preferences;
    private final Runnable quit;

    /**
     * Erzeugt das Menü.
     *
     * @param about       Aktion „Über“
     * @param preferences Aktion „Einstellungen“
     * @param quit        Aktion „Beenden“, üblicherweise {@link QuitCoordinator#requestQuit()}
     */
    public MacMenuBar(Runnable about, Runnable preferences, Runnable quit) {
        this.about = Objects.requireNonNull(about, "about");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.quit = Objects.requireNonNull(quit, "quit");
    }

    /**
     * Liefert die Einträge in Menüreihenfolge.
     *
     * @return Über, Einstellungen, Beenden
     */
    public List<Item> items() {
        return List.of(Item.ABOUT, Item.PREFERENCES, Item.QUIT);
    }

    /**
     * Führt die Aktion eines Eintrags aus.
     *
     * @param item Eintrag
     */
    public void activate(Item item) {
        switch (item) {
            case ABOUT -> about.run();
            case PREFERENCES -> preferences.run();
            case QUIT -> quit.run();
        }
    }

    /**
     * Verarbeitet einen Tastendruck und löst bei Cmd+Komma bzw. Cmd+Q die Aktion aus.
     *
     * @param key  GLFW-Taste
     * @param mods GLFW-Modifikatoren
     * @return {@code true}, wenn das Kürzel einen Eintrag ausgelöst hat
     */
    public boolean handleKey(int key, int mods) {
        if ((mods & GLFW.GLFW_MOD_SUPER) == 0) {
            return false;
        }
        for (Item item : items()) {
            if (item.key() == key) {
                activate(item);
                return true;
            }
        }
        return false;
    }
}
