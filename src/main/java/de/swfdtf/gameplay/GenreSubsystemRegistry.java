package de.swfdtf.gameplay;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Registry der Genre-Module ({@code #3024}). Fabriken werden unter ihrer Modul-ID registriert; aktivierte Instanzen
 * stehen Skripten über {@link #execute(String, String, String...)} zur Verfügung, z. B. in einem
 * {@code @->{ genre.execute("grid_tactics", "end_turn"); }<<}-Block. Die Registry hat keine Abhängigkeit auf Core,
 * Grafik oder LWJGL und ist damit vollständig headless nutzbar.
 */
public final class GenreSubsystemRegistry {

    private final Map<String, Supplier<? extends GenreSubsystem>> factories = new TreeMap<>();
    private final Map<String, String> moduleToId = new TreeMap<>();
    private final Map<String, GenreSubsystem> active = new LinkedHashMap<>();

    /** Erzeugt eine leere Registry. */
    public GenreSubsystemRegistry() {
    }

    /**
     * Erzeugt eine Registry mit allen sieben Standard-Genre-Modulen (Grid-Taktik, Deckbuilding, Farming,
     * Evidence-Graph, Co-op-Lobby, Platformer, RPG-Party).
     *
     * @return befüllte Registry
     */
    public static GenreSubsystemRegistry withDefaults() {
        GenreSubsystemRegistry registry = new GenreSubsystemRegistry();
        registry.register(GridTacticsSubsystem::new);
        registry.register(DeckbuildingSubsystem::new);
        registry.register(FarmingTickSubsystem::new);
        registry.register(EvidenceGraphSubsystem::new);
        registry.register(CoopLobbySubsystem::new);
        registry.register(PlatformerSubsystem::new);
        registry.register(RpgPartySubsystem::new);
        return registry;
    }

    /**
     * Registriert eine Modul-Fabrik; ID und DSL-Modul werden aus einer Probe-Instanz gelesen.
     *
     * @param factory Fabrik, die bei jedem Aufruf eine neue, unabhängige Instanz liefert
     * @throws IllegalArgumentException bei doppelter ID oder doppeltem DSL-Modul
     */
    public void register(Supplier<? extends GenreSubsystem> factory) {
        Objects.requireNonNull(factory, "factory");
        GenreSubsystem probe = factory.get();
        if (factories.containsKey(probe.id()) || moduleToId.containsKey(probe.dslModule())) {
            throw new IllegalArgumentException("Genre-Modul bereits registriert: " + probe.id());
        }
        factories.put(probe.id(), factory);
        moduleToId.put(probe.dslModule(), probe.id());
    }

    /**
     * Liefert alle registrierten Modul-IDs (sortiert).
     *
     * @return Modul-IDs
     */
    public SortedSet<String> ids() {
        return Collections.unmodifiableSortedSet(new TreeSet<>(factories.keySet()));
    }

    /**
     * Liefert die Zuordnung DSL-Modulname → Modul-ID (sortiert).
     *
     * @return unveränderliche Zuordnung
     */
    public SortedMap<String, String> dslModules() {
        return new TreeMap<>(moduleToId);
    }

    /**
     * Sucht die Modul-ID zu einem DSL-Modulnamen.
     *
     * @param dslModule DSL-Modulname (z. B. {@code "cards"})
     * @return Modul-ID oder leer
     */
    public Optional<String> idForModule(String dslModule) {
        return Optional.ofNullable(moduleToId.get(dslModule));
    }

    /**
     * Erzeugt eine neue, nicht initialisierte Instanz (isoliert von allen anderen).
     *
     * @param id Modul-ID
     * @return neue Instanz im Zustand {@link GenreLifecycle#CREATED}
     * @throws IllegalArgumentException bei unbekannter ID
     */
    public GenreSubsystem create(String id) {
        Supplier<? extends GenreSubsystem> factory = factories.get(id);
        if (factory == null) {
            throw new IllegalArgumentException("Unbekanntes Genre-Modul: " + id);
        }
        return factory.get();
    }

    /**
     * Erzeugt, initialisiert und aktiviert ein Modul (ersetzt eine bestehende aktive Instanz gleicher ID).
     *
     * @param id   Modul-ID
     * @param seed Seed
     * @return aktive Instanz
     */
    public GenreSubsystem activate(String id, long seed) {
        GenreSubsystem subsystem = create(id);
        subsystem.initialize(seed);
        GenreSubsystem previous = active.put(id, subsystem);
        if (previous != null) {
            previous.dispose();
        }
        return subsystem;
    }

    /**
     * Liefert eine aktive Instanz.
     *
     * @param id Modul-ID
     * @return aktive Instanz oder leer
     */
    public Optional<GenreSubsystem> active(String id) {
        return Optional.ofNullable(active.get(id));
    }

    /**
     * Liefert alle aktiven Instanzen in Aktivierungsreihenfolge.
     *
     * @return aktive Instanzen
     */
    public Collection<GenreSubsystem> activeSubsystems() {
        return List.copyOf(active.values());
    }

    /**
     * Skript-Einstiegspunkt: führt einen Befehl auf einem aktiven Modul aus.
     *
     * @param id      Modul-ID
     * @param command Befehl
     * @param args    Argumente
     * @return Ergebnis-Text des Moduls
     * @throws IllegalStateException wenn das Modul nicht aktiv ist
     */
    public String execute(String id, String command, String... args) {
        GenreSubsystem subsystem = active.get(id);
        if (subsystem == null) {
            throw new IllegalStateException("Genre-Modul nicht aktiv: " + id);
        }
        return subsystem.execute(command, args == null ? List.of() : List.of(args));
    }

    /** Tickt alle aktiven Module in Aktivierungsreihenfolge. */
    public void tickAll() {
        for (GenreSubsystem subsystem : active.values()) {
            subsystem.tick();
        }
    }

    /**
     * Liefert einen kanonischen Gesamtschnappschuss aller aktiven Module ({@code id.schlüssel=wert}).
     *
     * @return sortierter Schnappschuss
     */
    public SortedMap<String, String> snapshot() {
        SortedMap<String, String> out = new TreeMap<>();
        for (GenreSubsystem subsystem : active.values()) {
            subsystem.snapshot().forEach((k, v) -> out.put(subsystem.id() + "." + k, v));
        }
        return out;
    }

    /**
     * Liefert die SHA-256-Prüfsumme des Gesamtschnappschusses (hexadezimal).
     *
     * @return Prüfsumme
     */
    public String checksum() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            snapshot().forEach((k, v) -> digest.update((k + "=" + v + "\n").getBytes(StandardCharsets.UTF_8)));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", ex);
        }
    }

    /** Gibt alle aktiven Module frei und leert die Aktivliste. */
    public void disposeAll() {
        List<GenreSubsystem> toDispose = new ArrayList<>(active.values());
        active.clear();
        toDispose.forEach(GenreSubsystem::dispose);
    }
}
