package de.swfdtf.gameplay;

import java.util.List;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Basisklasse der Genre-Module ({@code #3024}): erzwingt den Lebenszyklus, verwaltet Tick-Zähler und den
 * modul-eigenen {@link SeededRandom}-Teilstrom. Unterklassen implementieren nur die Spielregeln.
 */
public abstract class AbstractGenreSubsystem implements GenreSubsystem {

    private final String id;
    private final String dslModule;
    private GenreLifecycle lifecycle = GenreLifecycle.CREATED;
    private SeededRandom random;
    private long ticks;

    /**
     * Erzeugt ein Modul.
     *
     * @param id        Modul-ID
     * @param dslModule DSL-Modulname
     */
    protected AbstractGenreSubsystem(String id, String dslModule) {
        this.id = Objects.requireNonNull(id, "id");
        this.dslModule = Objects.requireNonNull(dslModule, "dslModule");
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final String dslModule() {
        return dslModule;
    }

    @Override
    public final GenreLifecycle lifecycle() {
        return lifecycle;
    }

    @Override
    public final void initialize(long seed) {
        if (lifecycle != GenreLifecycle.CREATED) {
            throw new IllegalStateException(id + ": initialize nur im Zustand CREATED, aktuell " + lifecycle);
        }
        random = SeededRandom.derive(seed, id);
        ticks = 0;
        onInitialize();
        lifecycle = GenreLifecycle.RUNNING;
    }

    @Override
    public final void tick() {
        requireRunning();
        ticks++;
        onTick();
    }

    @Override
    public final String execute(String command, List<String> args) {
        requireRunning();
        Objects.requireNonNull(command, "command");
        return onExecute(command, args == null ? List.of() : List.copyOf(args));
    }

    @Override
    public final List<List<String>> suggestedCommands() {
        requireRunning();
        return onSuggest();
    }

    @Override
    public final SortedMap<String, String> snapshot() {
        SortedMap<String, String> out = new TreeMap<>();
        out.put("lifecycle", lifecycle.name());
        out.put("ticks", Long.toString(ticks));
        if (lifecycle == GenreLifecycle.RUNNING) {
            writeSnapshot(out);
        }
        return out;
    }

    @Override
    public final void dispose() {
        if (lifecycle == GenreLifecycle.DISPOSED) {
            return;
        }
        onDispose();
        lifecycle = GenreLifecycle.DISPOSED;
    }

    /**
     * Liefert die Anzahl ausgeführter Ticks.
     *
     * @return Ticks seit Initialisierung
     */
    protected final long ticks() {
        return ticks;
    }

    /**
     * Liefert den modul-eigenen deterministischen Zufallsgenerator.
     *
     * @return Zufallsgenerator
     */
    protected final SeededRandom random() {
        return random;
    }

    /**
     * Liest ein ganzzahliges Argument.
     *
     * @param args  Argumente
     * @param index Position
     * @return Ganzzahl
     * @throws IllegalArgumentException wenn das Argument fehlt oder keine Zahl ist
     */
    protected static int intArg(List<String> args, int index) {
        return Integer.parseInt(stringArg(args, index).trim());
    }

    /**
     * Liest ein Text-Argument.
     *
     * @param args  Argumente
     * @param index Position
     * @return Text
     * @throws IllegalArgumentException wenn das Argument fehlt
     */
    protected static String stringArg(List<String> args, int index) {
        if (index >= args.size() || args.get(index) == null) {
            throw new IllegalArgumentException("Argument " + index + " fehlt");
        }
        return args.get(index);
    }

    /**
     * Wird genau einmal bei {@link #initialize(long)} aufgerufen; {@link #random()} ist bereits gesetzt.
     */
    protected abstract void onInitialize();

    /** Ein Simulationsschritt. */
    protected abstract void onTick();

    /**
     * Führt einen Befehl aus.
     *
     * @param command Befehl
     * @param args    unveränderliche Argumente
     * @return Ergebnis-Text
     */
    protected abstract String onExecute(String command, List<String> args);

    /**
     * Liefert sinnvolle Befehlszeilen für den aktuellen Zustand.
     *
     * @return Befehlszeilen
     */
    protected abstract List<List<String>> onSuggest();

    /**
     * Schreibt den modulspezifischen Zustand.
     *
     * @param out Ziel (sortiert)
     */
    protected abstract void writeSnapshot(SortedMap<String, String> out);

    /** Gibt modulspezifische Ressourcen frei (Standard: nichts). */
    protected void onDispose() {
    }

    private void requireRunning() {
        if (lifecycle != GenreLifecycle.RUNNING) {
            throw new IllegalStateException(id + " ist nicht aktiv (" + lifecycle + ")");
        }
    }
}
