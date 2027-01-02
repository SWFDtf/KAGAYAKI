package de.swfdtf.gameplay;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Koop-Lobby- und Geräte-Zuweisungs-Screen ({@code #3065}, {@code COOP_LOCAL_ONLINE}): ermöglicht Spieler 1 und
 * Spieler 2 das Beitreten per Tastendruck („Press Start“), unabhängige Charakterwahl und Bereit-Bestätigung vor
 * Levelstart. Unterstützt lokales Keyboard-Split (WASD vs. Pfeiltasten) sowie beliebige Gamepads mit strikter
 * Geräte- und Zonentrennung über {@link CoopSplitScreenDirector} und {@link CoopLobbySubsystem}.
 */
public final class CoopLobbyScreen {

    /** GLFW-kompatible Tastencodes für Keyboard-Split Spieler 1 (WASD + Space/E/Q). */
    public static final int KEY_W = 87;
    /** Taste A (Links, Keyboard-Split Zone 1). */
    public static final int KEY_A = 65;
    /** Taste S (Runter, Keyboard-Split Zone 1). */
    public static final int KEY_S = 83;
    /** Taste D (Rechts, Keyboard-Split Zone 1). */
    public static final int KEY_D = 68;
    /** Taste E (Start/Bestätigen, Keyboard-Split Zone 1). */
    public static final int KEY_E = 69;
    /** Taste Space (Start/Bestätigen, Keyboard-Split Zone 1). */
    public static final int KEY_SPACE = 32;
    /** Taste Q (Zurück/Abbrechen, Keyboard-Split Zone 1). */
    public static final int KEY_Q = 81;

    /** GLFW-kompatible Tastencodes für Keyboard-Split Spieler 2 (Pfeiltasten + Enter/Right-Shift/Backspace). */
    public static final int KEY_RIGHT = 262;
    /** Pfeiltaste Links (Keyboard-Split Zone 2). */
    public static final int KEY_LEFT = 263;
    /** Pfeiltaste Runter (Keyboard-Split Zone 2). */
    public static final int KEY_DOWN = 264;
    /** Pfeiltaste Hoch (Keyboard-Split Zone 2). */
    public static final int KEY_UP = 265;
    /** Taste Enter (Start/Bestätigen, Keyboard-Split Zone 2). */
    public static final int KEY_ENTER = 257;
    /** Taste Rechte Umschalttaste (Start/Bestätigen, Keyboard-Split Zone 2). */
    public static final int KEY_RIGHT_SHIFT = 344;
    /** Taste Backspace (Zurück/Abbrechen, Keyboard-Split Zone 2). */
    public static final int KEY_BACKSPACE = 259;

    /** Gamepad-Button-Codes (GLFW-Gamepad-Layout). */
    public static final int PAD_A = 0;
    /** Gamepad-Button B (Abbrechen). */
    public static final int PAD_B = 1;
    /** Gamepad-Button Start (Beitreten/Bestätigen). */
    public static final int PAD_START = 7;
    /** Gamepad-Steuerkreuz Rechts. */
    public static final int PAD_DPAD_RIGHT = 11;
    /** Gamepad-Steuerkreuz Links. */
    public static final int PAD_DPAD_LEFT = 13;
    /** Gamepad-Steuerkreuz Hoch. */
    public static final int PAD_DPAD_UP = 10;
    /** Gamepad-Steuerkreuz Runter. */
    public static final int PAD_DPAD_DOWN = 12;

    /** Zustand eines Spielerslots in der Lobby. */
    public enum SlotPhase {
        /** Slot wartet auf Beitritt („Press Start“). */
        WAITING_FOR_JOIN,
        /** Spieler ist beigetreten und wählt einen Charakter. */
        SELECTING_CHARACTER,
        /** Spieler hat die Charakterwahl bestätigt und ist bereit. */
        READY
    }

    /**
     * Eindeutige Eingabequelle für einen Spieler (Keyboard-Split-Zone oder physisches Gamepad).
     *
     * @param kind        Geräteart ({@code KEYBOARD} oder {@code GAMEPAD})
     * @param deviceIndex Geräteindex (z. B. {@code 0} für Tastatur oder Gamepad 0/1)
     * @param zoneId      Tastaturzone ({@code 1} = links/WASD, {@code 2} = rechts/Pfeile, {@code 0} bei Gamepad)
     */
    public record InputSource(CoopSplitScreenDirector.DeviceKind kind, int deviceIndex, int zoneId) {
        /** Prüft Geräteart und Indizes. */
        public InputSource {
            Objects.requireNonNull(kind, "kind");
            if (deviceIndex < 0 || zoneId < 0) {
                throw new IllegalArgumentException("Ungültige Geräteindizes");
            }
        }
    }

    /**
     * Wählbarer Koop-Charakter.
     *
     * @param id          eindeutige Charakter-ID
     * @param displayName Anzeigename
     * @param colorHex    Spieler-Akzentfarbe
     */
    public record CharacterOption(String id, String displayName, String colorHex) {
        /** Prüft Pflichtfelder. */
        public CharacterOption {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Charakter-ID darf nicht leer sein");
            }
            displayName = displayName == null || displayName.isBlank() ? id : displayName;
            colorHex = colorHex == null || colorHex.isBlank() ? "#58a6ff" : colorHex;
        }
    }

    /**
     * Unveränderliche Ansicht eines Spielerslots für UI-Renderer und Tests.
     *
     * @param player            Spieler 1 oder 2
     * @param phase             aktuelle Slot-Phase
     * @param inputSource       zugewiesene Eingabequelle oder {@code null} vor Beitritt
     * @param selectedCharacter gewählter Charakter (oder {@code null} vor Beitritt)
     * @param characterIndex    Index in der Charakterliste
     * @param ready             {@code true} bei Bereit-Bestätigung
     * @param promptText        kontextabhängiger Hinweistext (z. B. {@code "Press Start"})
     */
    public record PlayerSlotView(
            CoopSplitScreenDirector.Player player,
            SlotPhase phase,
            InputSource inputSource,
            CharacterOption selectedCharacter,
            int characterIndex,
            boolean ready,
            String promptText
    ) {
    }

    private enum LobbyCommand {
        START_OR_CONFIRM,
        NAV_LEFT,
        NAV_RIGHT,
        CANCEL
    }

    private static final class SlotState {
        private SlotPhase phase = SlotPhase.WAITING_FOR_JOIN;
        private InputSource source;
        private int characterIndex;
    }

    private final List<CharacterOption> roster;
    private final CoopLobbySubsystem lobbySubsystem;
    private final CoopSplitScreenDirector splitScreenDirector;
    private final Map<CoopSplitScreenDirector.Player, SlotState> slots =
            new EnumMap<>(CoopSplitScreenDirector.Player.class);

    /**
     * Erzeugt den Lobby-Screen mit Standard-Charakterauswahl.
     *
     * @param lobbySubsystem      angebundene Lobby-Zustandsmaschine
     * @param splitScreenDirector optionaler Splitscreen-Director für automatische Profilzuweisung (oder {@code null})
     */
    public CoopLobbyScreen(CoopLobbySubsystem lobbySubsystem, CoopSplitScreenDirector splitScreenDirector) {
        this(defaultRoster(), lobbySubsystem, splitScreenDirector);
    }

    /**
     * Erzeugt den Lobby-Screen mit eigener Charakterauswahl.
     *
     * @param roster              verfügbare Charaktere (nicht leer)
     * @param lobbySubsystem      angebundene Lobby-Zustandsmaschine
     * @param splitScreenDirector optionaler Splitscreen-Director (oder {@code null})
     */
    public CoopLobbyScreen(
            List<CharacterOption> roster,
            CoopLobbySubsystem lobbySubsystem,
            CoopSplitScreenDirector splitScreenDirector
    ) {
        Objects.requireNonNull(roster, "roster");
        if (roster.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Charakter erforderlich");
        }
        this.roster = List.copyOf(roster);
        this.lobbySubsystem = Objects.requireNonNull(lobbySubsystem, "lobbySubsystem");
        this.splitScreenDirector = splitScreenDirector;
        if (this.lobbySubsystem.lifecycle() == GenreLifecycle.CREATED) {
            this.lobbySubsystem.initialize(3065L);
        }
        for (CoopSplitScreenDirector.Player player : CoopSplitScreenDirector.Player.values()) {
            SlotState state = new SlotState();
            state.characterIndex = player == CoopSplitScreenDirector.Player.ONE ? 0 : Math.min(1, roster.size() - 1);
            slots.put(player, state);
        }
    }

    /**
     * Standard-Charakterliste für das {@code COOP_LOCAL_ONLINE}-Template.
     *
     * @return unveränderliche Charakterliste
     */
    public static List<CharacterOption> defaultRoster() {
        return List.of(
                new CharacterOption("ava", "Ava", "#58a6ff"),
                new CharacterOption("kai", "Kai", "#f0883e"),
                new CharacterOption("mira", "Mira", "#7ee787"),
                new CharacterOption("ren", "Ren", "#bc8cff"));
    }

    /**
     * Verarbeitet einen Tastendruck oder Gamepad-Button-Druck in der Lobby. Erkennt automatisch Keyboard-Split
     * (Zone 1: WASD/E/Space/Q, Zone 2: Pfeiltasten/Enter/RightShift/Backspace) sowie Gamepads nach Geräteindex.
     *
     * @param kind        Geräteart
     * @param deviceIndex Geräteindex
     * @param code        Tasten- oder Button-Code
     * @return betroffener Spieler oder leer, wenn die Eingabe ignoriert wurde
     */
    public Optional<CoopSplitScreenDirector.Player> handleInput(
            CoopSplitScreenDirector.DeviceKind kind,
            int deviceIndex,
            int code
    ) {
        Objects.requireNonNull(kind, "kind");
        InputSource source = resolveSource(kind, deviceIndex, code);
        LobbyCommand command = resolveCommand(kind, code);
        if (source == null || command == null) {
            return Optional.empty();
        }

        CoopSplitScreenDirector.Player owner = ownerOf(source);
        if (owner == null) {
            if (command != LobbyCommand.START_OR_CONFIRM) {
                return Optional.empty();
            }
            CoopSplitScreenDirector.Player free = firstFreeSlot();
            if (free == null) {
                return Optional.empty();
            }
            joinSlot(free, source);
            return Optional.of(free);
        }

        SlotState slot = slots.get(owner);
        switch (command) {
            case NAV_LEFT -> {
                if (slot.phase == SlotPhase.SELECTING_CHARACTER) {
                    slot.characterIndex = (slot.characterIndex - 1 + roster.size()) % roster.size();
                    return Optional.of(owner);
                }
            }
            case NAV_RIGHT -> {
                if (slot.phase == SlotPhase.SELECTING_CHARACTER) {
                    slot.characterIndex = (slot.characterIndex + 1) % roster.size();
                    return Optional.of(owner);
                }
            }
            case START_OR_CONFIRM -> {
                if (slot.phase == SlotPhase.SELECTING_CHARACTER) {
                    slot.phase = SlotPhase.READY;
                    lobbySubsystem.execute("ready", List.of(playerId(owner), "true"));
                    return Optional.of(owner);
                }
            }
            case CANCEL -> {
                if (slot.phase == SlotPhase.READY) {
                    slot.phase = SlotPhase.SELECTING_CHARACTER;
                    lobbySubsystem.execute("ready", List.of(playerId(owner), "false"));
                    return Optional.of(owner);
                }
                if (slot.phase == SlotPhase.SELECTING_CHARACTER) {
                    slot.phase = SlotPhase.WAITING_FOR_JOIN;
                    slot.source = null;
                    lobbySubsystem.execute("leave", List.of(playerId(owner)));
                    return Optional.of(owner);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Führt einen Simulationstick der angebundenen {@link CoopLobbySubsystem}-Zustandsmaschine aus.
     */
    public void tick() {
        lobbySubsystem.tick();
    }

    /**
     * Gibt an, ob beide Spieler beigetreten und bereit sind, sodass der Levelstart eingeleitet wird.
     *
     * @return {@code true}, wenn beide Slots {@link SlotPhase#READY} sind
     */
    public boolean allPlayersReady() {
        return slots.get(CoopSplitScreenDirector.Player.ONE).phase == SlotPhase.READY
                && slots.get(CoopSplitScreenDirector.Player.TWO).phase == SlotPhase.READY;
    }

    /**
     * Gibt an, ob der Lobby-Countdown abgeschlossen ist und das Level gestartet wurde.
     *
     * @return {@code true} bei {@link CoopLobbySubsystem.State#IN_GAME}
     */
    public boolean isLevelStarted() {
        return lobbySubsystem.state() == CoopLobbySubsystem.State.IN_GAME;
    }

    /**
     * Liefert die aktuelle Ansicht eines Spielerslots.
     *
     * @param player Spieler 1 oder 2
     * @return Slot-Ansicht
     */
    public PlayerSlotView slotView(CoopSplitScreenDirector.Player player) {
        Objects.requireNonNull(player, "player");
        SlotState slot = slots.get(player);
        CharacterOption chosen = slot.phase == SlotPhase.WAITING_FOR_JOIN ? null : roster.get(slot.characterIndex);
        String prompt = switch (slot.phase) {
            case WAITING_FOR_JOIN -> "Press Start";
            case SELECTING_CHARACTER -> "Charakter wählen (" + chosen.displayName() + ")";
            case READY -> "Bereit: " + chosen.displayName();
        };
        return new PlayerSlotView(player, slot.phase, slot.source, chosen, slot.characterIndex,
                slot.phase == SlotPhase.READY, prompt);
    }

    /**
     * Liefert die verfügbare Charakterliste.
     *
     * @return Charakterliste
     */
    public List<CharacterOption> roster() {
        return roster;
    }

    /**
     * Liefert das angebundene {@link CoopLobbySubsystem}.
     *
     * @return Lobby-Subsystem
     */
    public CoopLobbySubsystem lobbySubsystem() {
        return lobbySubsystem;
    }

    private void joinSlot(CoopSplitScreenDirector.Player player, InputSource source) {
        SlotState slot = slots.get(player);
        slot.phase = SlotPhase.SELECTING_CHARACTER;
        slot.source = source;
        lobbySubsystem.execute("join", List.of(playerId(player)));
        if (splitScreenDirector != null) {
            splitScreenDirector.assign(player, profileFor(source));
        }
    }

    private CoopSplitScreenDirector.Player ownerOf(InputSource source) {
        for (Map.Entry<CoopSplitScreenDirector.Player, SlotState> entry : slots.entrySet()) {
            if (source.equals(entry.getValue().source)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private CoopSplitScreenDirector.Player firstFreeSlot() {
        for (CoopSplitScreenDirector.Player player : CoopSplitScreenDirector.Player.values()) {
            if (slots.get(player).phase == SlotPhase.WAITING_FOR_JOIN) {
                return player;
            }
        }
        return null;
    }

    private static String playerId(CoopSplitScreenDirector.Player player) {
        return player == CoopSplitScreenDirector.Player.ONE ? "player1" : "player2";
    }

    private static InputSource resolveSource(CoopSplitScreenDirector.DeviceKind kind, int deviceIndex, int code) {
        if (kind == CoopSplitScreenDirector.DeviceKind.GAMEPAD) {
            return new InputSource(kind, deviceIndex, 0);
        }
        if (isZone1Key(code)) {
            return new InputSource(kind, deviceIndex, 1);
        }
        if (isZone2Key(code)) {
            return new InputSource(kind, deviceIndex, 2);
        }
        return null;
    }

    private static LobbyCommand resolveCommand(CoopSplitScreenDirector.DeviceKind kind, int code) {
        if (kind == CoopSplitScreenDirector.DeviceKind.GAMEPAD) {
            return switch (code) {
                case PAD_START, PAD_A -> LobbyCommand.START_OR_CONFIRM;
                case PAD_DPAD_LEFT -> LobbyCommand.NAV_LEFT;
                case PAD_DPAD_RIGHT -> LobbyCommand.NAV_RIGHT;
                case PAD_B -> LobbyCommand.CANCEL;
                default -> null;
            };
        }
        return switch (code) {
            case KEY_E, KEY_SPACE, KEY_ENTER, KEY_RIGHT_SHIFT -> LobbyCommand.START_OR_CONFIRM;
            case KEY_A, KEY_LEFT -> LobbyCommand.NAV_LEFT;
            case KEY_D, KEY_RIGHT -> LobbyCommand.NAV_RIGHT;
            case KEY_Q, KEY_BACKSPACE -> LobbyCommand.CANCEL;
            default -> null;
        };
    }

    private static boolean isZone1Key(int code) {
        return code == KEY_W || code == KEY_A || code == KEY_S || code == KEY_D
                || code == KEY_E || code == KEY_SPACE || code == KEY_Q;
    }

    private static boolean isZone2Key(int code) {
        return code == KEY_UP || code == KEY_LEFT || code == KEY_DOWN || code == KEY_RIGHT
                || code == KEY_ENTER || code == KEY_RIGHT_SHIFT || code == KEY_BACKSPACE;
    }

    private static CoopSplitScreenDirector.Profile profileFor(InputSource source) {
        if (source.kind() == CoopSplitScreenDirector.DeviceKind.GAMEPAD) {
            return new CoopSplitScreenDirector.Profile(
                    CoopSplitScreenDirector.DeviceKind.GAMEPAD,
                    source.deviceIndex(),
                    Map.of(
                            PAD_DPAD_LEFT, CoopSplitScreenDirector.Action.LEFT,
                            PAD_DPAD_RIGHT, CoopSplitScreenDirector.Action.RIGHT,
                            PAD_DPAD_UP, CoopSplitScreenDirector.Action.UP,
                            PAD_DPAD_DOWN, CoopSplitScreenDirector.Action.DOWN,
                            PAD_A, CoopSplitScreenDirector.Action.PRIMARY));
        }
        if (source.zoneId() == 1) {
            return new CoopSplitScreenDirector.Profile(
                    CoopSplitScreenDirector.DeviceKind.KEYBOARD,
                    source.deviceIndex(),
                    Map.of(
                            KEY_A, CoopSplitScreenDirector.Action.LEFT,
                            KEY_D, CoopSplitScreenDirector.Action.RIGHT,
                            KEY_W, CoopSplitScreenDirector.Action.UP,
                            KEY_S, CoopSplitScreenDirector.Action.DOWN,
                            KEY_E, CoopSplitScreenDirector.Action.PRIMARY));
        }
        return new CoopSplitScreenDirector.Profile(
                CoopSplitScreenDirector.DeviceKind.KEYBOARD,
                source.deviceIndex(),
                Map.of(
                        KEY_LEFT, CoopSplitScreenDirector.Action.LEFT,
                        KEY_RIGHT, CoopSplitScreenDirector.Action.RIGHT,
                        KEY_UP, CoopSplitScreenDirector.Action.UP,
                        KEY_DOWN, CoopSplitScreenDirector.Action.DOWN,
                        KEY_ENTER, CoopSplitScreenDirector.Action.PRIMARY));
    }
}
