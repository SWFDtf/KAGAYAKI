package de.swfdtf.core;

import de.swfdtf.core.AccessibilityInputBus.Phase;
import de.swfdtf.core.AccessibilityInputBus.VirtualAction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Referenz-Implementierungen von {@link VirtualActionSource} für den {@link AccessibilityInputBus} ({@code #2427}).
 * Die physische Anbindung (Switch-Interface, Eye-Tracker-SDK, Spracherkennung, zweites Gerät) speist ihre
 * Rohsignale über die jeweiligen Methoden ein; die Quellen übersetzen sie deterministisch in virtuelle Aktionen.
 */
public final class VirtualActionSources {

    private VirtualActionSources() {
    }

    /**
     * Warteschlangen-Quelle für Copilot-Geräte und Skript-/CI-Einspeisung: jede eingereihte Aktion wird beim
     * nächsten Poll ausgegeben.
     */
    public static final class Queued implements VirtualActionSource {

        private record Item(VirtualAction action, Phase phase) {
        }

        private final String id;
        private final Kind kind;
        private final ArrayDeque<Item> items = new ArrayDeque<>();

        /**
         * Erzeugt die Quelle.
         *
         * @param id   eindeutige ID
         * @param kind Art (typisch {@link Kind#COPILOT} oder {@link Kind#SCRIPTED})
         */
        public Queued(String id, Kind kind) {
            this.id = Objects.requireNonNull(id, "id");
            this.kind = Objects.requireNonNull(kind, "kind");
        }

        /**
         * Reiht eine Aktion ein.
         *
         * @param action Aktion
         * @param phase  Phase
         */
        public synchronized void enqueue(VirtualAction action, Phase phase) {
            items.add(new Item(Objects.requireNonNull(action), Objects.requireNonNull(phase)));
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public Kind kind() {
            return kind;
        }

        @Override
        public synchronized void poll(long frame, Sink sink) {
            while (!items.isEmpty()) {
                Item it = items.poll();
                sink.emit(it.action(), it.phase());
            }
        }
    }

    /**
     * Switch-Scanning: eine Hervorhebung läuft (automatisch alle {@code dwellFrames} Frames oder per
     * „Weiter“-Taster) über ein Aktionsset; der „Auswahl“-Taster löst die hervorgehobene Aktion als Tap aus und
     * setzt die Hervorhebung auf den Anfang zurück. Ein-Tasten-Betrieb: Auto-Scan + {@link #pressSelect()};
     * Zwei-Tasten-Betrieb: {@link #pressNext()} + {@link #pressSelect()} mit {@code dwellFrames = 0}.
     */
    public static final class SwitchScanning implements VirtualActionSource {

        private final String id;
        private final List<VirtualAction> scanSet;
        private final int dwellFrames;
        private int index;
        private int dwell;
        private boolean nextPressed;
        private boolean selectPressed;

        /**
         * Erzeugt die Quelle.
         *
         * @param id          eindeutige ID
         * @param scanSet     Aktionen in Scan-Reihenfolge (nicht leer)
         * @param dwellFrames Frames je Hervorhebung beim Auto-Scan ({@code 0} = kein Auto-Scan)
         */
        public SwitchScanning(String id, List<VirtualAction> scanSet, int dwellFrames) {
            this.id = Objects.requireNonNull(id, "id");
            if (scanSet.isEmpty() || dwellFrames < 0) {
                throw new IllegalArgumentException("scanSet leer oder dwellFrames negativ");
            }
            this.scanSet = List.copyOf(scanSet);
            this.dwellFrames = dwellFrames;
        }

        /** Betätigt den „Weiter“-Taster (wirksam beim nächsten Poll). */
        public synchronized void pressNext() {
            nextPressed = true;
        }

        /** Betätigt den „Auswahl“-Taster (wirksam beim nächsten Poll). */
        public synchronized void pressSelect() {
            selectPressed = true;
        }

        /**
         * Aktuell hervorgehobene Aktion.
         *
         * @return Aktion
         */
        public synchronized VirtualAction highlighted() {
            return scanSet.get(index);
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public Kind kind() {
            return Kind.SWITCH;
        }

        @Override
        public synchronized void poll(long frame, Sink sink) {
            if (selectPressed) {
                selectPressed = false;
                nextPressed = false;
                sink.emit(scanSet.get(index), Phase.TAP);
                index = 0;
                dwell = 0;
                return;
            }
            if (nextPressed) {
                nextPressed = false;
                advance();
                return;
            }
            if (dwellFrames > 0 && ++dwell >= dwellFrames) {
                advance();
            }
        }

        private void advance() {
            index = (index + 1) % scanSet.size();
            dwell = 0;
        }
    }

    /**
     * Eye-Gaze mit Verweilzeit: Blickregionen in logischen Koordinaten lösen nach {@code dwellFrames} Frames
     * ununterbrochenen Verweilens aus. Tap-Regionen feuern erneut nach jeder weiteren vollen Verweilzeit,
     * Halte-Regionen drücken nach der Verweilzeit und lassen beim Verlassen der Region (oder Blickverlust) los.
     */
    public static final class EyeGazeDwell implements VirtualActionSource {

        private record Region(String name, float x, float y, float w, float h, VirtualAction action, boolean hold) {
            boolean contains(float px, float py) {
                return px >= x && py >= y && px < x + w && py < y + h;
            }
        }

        private final String id;
        private final int dwellFrames;
        private final List<Region> regions = new ArrayList<>();
        private Region current;
        private Region held;
        private int dwell;
        private boolean gazeValid;
        private float gazeX;
        private float gazeY;

        /**
         * Erzeugt die Quelle.
         *
         * @param id          eindeutige ID
         * @param dwellFrames Verweil-Frames bis zur Auslösung ({@code >= 1})
         */
        public EyeGazeDwell(String id, int dwellFrames) {
            this.id = Objects.requireNonNull(id, "id");
            if (dwellFrames < 1) {
                throw new IllegalArgumentException("dwellFrames >= 1 erwartet");
            }
            this.dwellFrames = dwellFrames;
        }

        /**
         * Fügt eine Blickregion hinzu (frühere Regionen haben Vorrang).
         *
         * @param name   Name
         * @param x      linke Kante
         * @param y      obere Kante
         * @param w      Breite
         * @param h      Höhe
         * @param action Aktion
         * @param hold   {@code true} für Halte-Region (z. B. Bewegung), sonst Tap-Region
         * @return diese Quelle
         */
        public synchronized EyeGazeDwell addRegion(String name, float x, float y, float w, float h,
                                                   VirtualAction action, boolean hold) {
            regions.add(new Region(name, x, y, w, h, Objects.requireNonNull(action), hold));
            return this;
        }

        /**
         * Meldet den aktuellen Blickpunkt.
         *
         * @param x logisches X
         * @param y logisches Y
         */
        public synchronized void gaze(float x, float y) {
            gazeX = x;
            gazeY = y;
            gazeValid = true;
        }

        /** Meldet Blickverlust (Augen geschlossen, Tracker verloren). */
        public synchronized void gazeLost() {
            gazeValid = false;
        }

        /**
         * Name der Region, die gerade gehalten wird, oder {@code null}.
         *
         * @return Regionsname
         */
        public synchronized String heldRegion() {
            return held == null ? null : held.name();
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public Kind kind() {
            return Kind.EYE_GAZE;
        }

        @Override
        public synchronized void poll(long frame, Sink sink) {
            Region hit = null;
            if (gazeValid) {
                for (Region r : regions) {
                    if (r.contains(gazeX, gazeY)) {
                        hit = r;
                        break;
                    }
                }
            }
            if (held != null && held != hit) {
                sink.emit(held.action(), Phase.RELEASE);
                held = null;
            }
            if (hit != current) {
                current = hit;
                dwell = 0;
            }
            if (hit == null || held == hit) {
                return;
            }
            if (++dwell >= dwellFrames) {
                dwell = 0;
                if (hit.hold()) {
                    held = hit;
                    sink.emit(hit.action(), Phase.PRESS);
                } else {
                    sink.emit(hit.action(), Phase.TAP);
                }
            }
        }
    }

    /**
     * Sprachbefehle: normalisierte Phrasen (Kleinschreibung, ohne Satzzeichen, Mehrfach-Leerzeichen reduziert)
     * werden auf Aktionen abgebildet. Stopp-Phrasen lassen alle von dieser Quelle gehaltenen Aktionen los.
     * {@link #withDefaults(String)} liefert deutsch-/englischsprachige Standardbefehle.
     */
    public static final class VoiceCommands implements VirtualActionSource {

        private record Command(VirtualAction action, Phase phase) {
        }

        private final String id;
        private final Map<String, Command> commands = new LinkedHashMap<>();
        private final Set<String> stopPhrases = new HashSet<>();
        private final ArrayDeque<Command> pending = new ArrayDeque<>();
        private final Set<VirtualAction> held = EnumSet.noneOf(VirtualAction.class);
        private boolean stopRequested;
        private int unrecognized;

        /**
         * Erzeugt eine leere Quelle.
         *
         * @param id eindeutige ID
         */
        public VoiceCommands(String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        /**
         * Quelle mit Standardbefehlen (Deutsch/Englisch).
         *
         * @param id eindeutige ID
         * @return Quelle
         */
        public static VoiceCommands withDefaults(String id) {
            VoiceCommands v = new VoiceCommands(id);
            v.register(VirtualAction.NAV_UP, Phase.TAP, "hoch", "nach oben", "up");
            v.register(VirtualAction.NAV_DOWN, Phase.TAP, "runter", "nach unten", "down");
            v.register(VirtualAction.NAV_LEFT, Phase.TAP, "links", "left");
            v.register(VirtualAction.NAV_RIGHT, Phase.TAP, "rechts", "right");
            v.register(VirtualAction.CONFIRM, Phase.TAP, "bestätigen", "auswählen", "ok", "select");
            v.register(VirtualAction.CANCEL, Phase.TAP, "zurück", "abbrechen", "back", "cancel");
            v.register(VirtualAction.ADVANCE, Phase.TAP, "weiter", "next", "continue");
            v.register(VirtualAction.MENU, Phase.TAP, "menü", "menu");
            v.register(VirtualAction.INTERACT, Phase.TAP, "untersuchen", "interagieren", "interact");
            v.register(VirtualAction.MOVE_UP, Phase.PRESS, "geh hoch", "go up");
            v.register(VirtualAction.MOVE_DOWN, Phase.PRESS, "geh runter", "go down");
            v.register(VirtualAction.MOVE_LEFT, Phase.PRESS, "geh links", "go left");
            v.register(VirtualAction.MOVE_RIGHT, Phase.PRESS, "geh rechts", "go right");
            v.registerStop("stopp", "halt", "stop");
            return v;
        }

        /**
         * Registriert Phrasen für eine Aktion.
         *
         * @param action  Aktion
         * @param phase   Phase ({@link Phase#PRESS} hält bis zur Stopp-Phrase)
         * @param phrases Phrasen
         * @return diese Quelle
         */
        public synchronized VoiceCommands register(VirtualAction action, Phase phase, String... phrases) {
            for (String p : phrases) {
                commands.put(normalize(p), new Command(action, phase));
            }
            return this;
        }

        /**
         * Registriert Stopp-Phrasen.
         *
         * @param phrases Phrasen
         * @return diese Quelle
         */
        public synchronized VoiceCommands registerStop(String... phrases) {
            for (String p : phrases) {
                stopPhrases.add(normalize(p));
            }
            return this;
        }

        /**
         * Verarbeitet eine erkannte Äußerung.
         *
         * @param utterance Text der Spracherkennung
         * @return {@code true}, wenn ein Befehl erkannt wurde
         */
        public synchronized boolean hear(String utterance) {
            String n = normalize(utterance);
            if (stopPhrases.contains(n)) {
                stopRequested = true;
                return true;
            }
            Command c = commands.get(n);
            if (c == null) {
                unrecognized++;
                return false;
            }
            pending.add(c);
            return true;
        }

        /**
         * Anzahl nicht erkannter Äußerungen.
         *
         * @return Anzahl
         */
        public synchronized int unrecognized() {
            return unrecognized;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public Kind kind() {
            return Kind.VOICE;
        }

        @Override
        public synchronized void poll(long frame, Sink sink) {
            if (stopRequested) {
                stopRequested = false;
                for (VirtualAction a : held) {
                    sink.emit(a, Phase.RELEASE);
                }
                held.clear();
            }
            while (!pending.isEmpty()) {
                Command c = pending.poll();
                if (c.phase() == Phase.PRESS) {
                    if (held.add(c.action())) {
                        sink.emit(c.action(), Phase.PRESS);
                    }
                } else {
                    sink.emit(c.action(), c.phase());
                }
            }
        }

        static String normalize(String text) {
            String lower = text.toLowerCase(Locale.ROOT).replaceAll("[\\p{Punct}¡¿„“”«»]", " ");
            return lower.trim().replaceAll("\\s+", " ");
        }
    }
}
