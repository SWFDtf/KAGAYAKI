package de.swfdtf.web.stage2d;

import de.swfdtf.core.EngineVersion;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

/** Start-, Pausen- und Speichermenü im Browser (Aufbau wie am Desktop: Neues Spiel, Fortsetzen, Laden, Slots). */
public final class GameMenu {

    /** Schnellspeicher und die nummerierten Slots, in Anzeigereihenfolge. */
    private static final String[] SLOTS = {"quick", "slot_1", "slot_2", "slot_3", "slot_4", "slot_5", "slot_6"};

    /** Was das Menü vom Spiel braucht. */
    public interface Host {
        /** Neues Spiel. */
        void newGame();

        /**
         * Speichert.
         *
         * @param slot Slotname
         */
        void save(String slot);

        /**
         * Lädt; startet das Spiel, falls nötig.
         *
         * @param slot Slotname
         */
        void load(String slot);

        /**
         * Kopfzeile eines Stands. Blockiert, nur aus einem TeaVM-Thread.
         *
         * @param slot Slotname
         * @return Beschreibung oder {@code null} für einen leeren Slot
         */
        String describe(String slot);

        /** Öffnet die Erfolge. */
        void achievements();
    }

    private final Host host;
    private final String title;
    private HTMLElement panel;
    private boolean started;

    /**
     * Legt das Menü an.
     *
     * @param title Spieltitel
     * @param host  Spielfunktionen
     */
    public GameMenu(String title, Host host) {
        this.title = title;
        this.host = host;
    }

    /**
     * Ob ein Menü offen ist.
     *
     * @return {@code true}, solange das Spiel ruhen soll
     */
    public boolean open() {
        return panel != null;
    }

    /** Schließt das Menü. */
    public void close() {
        if (panel != null) {
            panel.delete();
            panel = null;
        }
    }

    /** Startmenü. */
    public void start() {
        started = false;
        show("start", title);
        button("Neues Spiel", () -> {
            enter();
            host.newGame();
        });
        HTMLElement resume = button("Fortsetzen", () -> {
        });
        resume.setAttribute("disabled", "disabled");
        button("Laden", () -> slots(false));
        button("Über", this::about);
        HTMLElement current = panel;
        // Zuletzt gespeicherter Stand: Die Beschreibungen beginnen mit dem ISO-Zeitpunkt.
        new Thread(() -> {
            String newest = null;
            String slot = null;
            for (String candidate : SLOTS) {
                String text = host.describe(candidate);
                if (text != null && (newest == null || text.compareTo(newest) > 0)) {
                    newest = text;
                    slot = candidate;
                }
            }
            if (slot != null && panel == current) {
                String found = slot;
                resume.removeAttribute("disabled");
                resume.addEventListener("click", event -> {
                    enter();
                    host.load(found);
                });
            }
        }).start();
    }

    /** Menü im laufenden Spiel. */
    public void pause() {
        show("pause", "Menü");
        button("Weiterspielen", this::close).setAttribute("data-close", "true");
        button("Speichern", () -> slots(true));
        button("Laden", () -> slots(false));
        button("Erfolge", () -> {
            close();
            host.achievements();
        });
        button("Hauptmenü", GameMenu::reload);
    }

    private void enter() {
        started = true;
        close();
    }

    private void back() {
        if (started) {
            pause();
        } else {
            start();
        }
    }

    private void about() {
        show("about", title);
        add("p", EngineVersion.formatBanner());
        button("Zurück", this::back).setAttribute("data-close", "true");
    }

    private void slots(boolean saving) {
        show(saving ? "save" : "load", saving ? "Speichern" : "Laden");
        HTMLElement current = panel;
        new Thread(() -> {
            String[] texts = new String[SLOTS.length];
            for (int i = 0; i < SLOTS.length; i++) {
                texts[i] = host.describe(SLOTS[i]);
            }
            if (panel != current) {
                return;
            }
            for (int i = 0; i < SLOTS.length; i++) {
                String slot = SLOTS[i];
                String name = i == 0 ? "Schnellspeicher" : "Slot " + i;
                HTMLElement button = button(name + ": " + (texts[i] == null ? "leer" : readable(texts[i])), () -> {
                    enter();
                    if (saving) {
                        host.save(slot);
                    } else {
                        host.load(slot);
                    }
                });
                button.setAttribute("data-slot", slot);
                if (!saving && texts[i] == null) {
                    button.setAttribute("disabled", "disabled");
                }
            }
            button("Zurück", this::back).setAttribute("data-close", "true");
        }).start();
    }

    private void show(String name, String heading) {
        close();
        HTMLDocument document = Window.current().getDocument();
        panel = document.createElement("div");
        panel.setClassName("kg-overlay kg-modal");
        panel.setAttribute("data-overlay", name);
        panel.setAttribute("role", "dialog");
        panel.setAttribute("aria-label", heading);
        document.getBody().appendChild(panel);
        add("h1", heading).setAttribute("style", "font-size:24px;margin:0;text-align:center");
    }

    private HTMLElement add(String tag, String text) {
        HTMLElement element = panel.getOwnerDocument().createElement(tag);
        element.setTextContent(text);
        panel.appendChild(element);
        return element;
    }

    private HTMLElement button(String text, Runnable action) {
        HTMLElement button = add("button", text);
        button.addEventListener("click", event -> action.run());
        return button;
    }

    @JSBody(params = "text", script = """
            const at = text.indexOf(' ');
            const date = new Date(text.slice(0, at));
            return (isNaN(date) ? '' : date.toLocaleString('de-DE', { dateStyle: 'short', timeStyle: 'short' }) + ' ')
              + text.slice(at + 1);""")
    private static native String readable(String text);

    @JSBody(script = "location.reload();")
    private static native void reload();
}
