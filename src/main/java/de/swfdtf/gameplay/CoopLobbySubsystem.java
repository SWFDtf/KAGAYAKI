package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Co-op-Lobby-Modul ({@code #3024}, DSL-Modul {@code netcode}): transportunabhängige Lobby-Zustandsmaschine
 * {@code OPEN → COUNTDOWN → IN_GAME}. Sobald mindestens {@link #MIN_PLAYERS} Spieler beigetreten und alle bereit
 * sind, läuft ein Countdown über {@link #COUNTDOWN_TICKS} Ticks; ein Austritt oder „nicht bereit“ bricht ihn ab.
 * Befehle: {@code join <spieler>}, {@code leave <spieler>}, {@code ready <spieler> <true|false>},
 * {@code finish} (Partie beenden, zurück zu {@code OPEN}).
 */
public final class CoopLobbySubsystem extends AbstractGenreSubsystem {

    /** Mindestspielerzahl. */
    public static final int MIN_PLAYERS = 2;
    /** Höchstspielerzahl. */
    public static final int MAX_PLAYERS = 4;
    /** Countdown-Länge in Ticks. */
    public static final int COUNTDOWN_TICKS = 30;

    /** Lobby-Zustand. */
    public enum State {
        /** Lobby offen. */
        OPEN,
        /** Countdown läuft. */
        COUNTDOWN,
        /** Partie läuft. */
        IN_GAME
    }

    private final Map<String, Boolean> players = new TreeMap<>();
    private State state;
    private int countdown;
    private int matchesStarted;

    /** Erzeugt das Modul. */
    public CoopLobbySubsystem() {
        super("coop_lobby", "netcode");
    }

    @Override
    protected void onInitialize() {
        players.clear();
        state = State.OPEN;
        countdown = 0;
    }

    @Override
    protected void onTick() {
        if (state == State.COUNTDOWN && --countdown <= 0) {
            state = State.IN_GAME;
            matchesStarted++;
        }
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        if ("finish".equals(command)) {
            if (state != State.IN_GAME) {
                return "rejected:not_in_game";
            }
            state = State.OPEN;
            players.replaceAll((k, v) -> false);
            return "ok";
        }
        String player = stringArg(args, 0);
        switch (command) {
            case "join" -> {
                if (state == State.IN_GAME || players.size() >= MAX_PLAYERS || players.containsKey(player)) {
                    return "rejected:cannot_join";
                }
                players.put(player, false);
            }
            case "leave" -> {
                if (players.remove(player) == null) {
                    return "rejected:not_in_lobby";
                }
            }
            case "ready" -> {
                if (!players.containsKey(player) || state == State.IN_GAME) {
                    return "rejected:not_in_lobby";
                }
                players.put(player, Boolean.parseBoolean(stringArg(args, 1)));
            }
            default -> throw new IllegalArgumentException("Unbekannter netcode-Befehl: " + command);
        }
        reevaluate();
        return "ok";
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        if (state == State.IN_GAME) {
            out.add(List.of("finish"));
            return out;
        }
        for (int i = 1; i <= MAX_PLAYERS; i++) {
            String p = "player" + i;
            if (!players.containsKey(p)) {
                out.add(List.of("join", p));
            } else if (!players.get(p)) {
                out.add(List.of("ready", p, "true"));
            }
        }
        if (!players.isEmpty()) {
            out.add(List.of("leave", players.keySet().iterator().next()));
        }
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("state", state.name());
        out.put("countdown", Integer.toString(countdown));
        out.put("players", players.toString());
        out.put("matches", Integer.toString(matchesStarted));
    }

    /**
     * Liefert den Lobby-Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    private void reevaluate() {
        boolean allReady = players.size() >= MIN_PLAYERS && players.values().stream().allMatch(Boolean::booleanValue);
        if (allReady && state == State.OPEN) {
            state = State.COUNTDOWN;
            countdown = COUNTDOWN_TICKS;
        } else if (!allReady && state == State.COUNTDOWN) {
            state = State.OPEN;
            countdown = 0;
        }
    }
}
