package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.SortedMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lebenszyklus-Tests der sieben Genre-Module ohne LWJGL-Kontext ({@code #3024}).
 */
class GenreSubsystemLifecycleTest {

    static Stream<String> moduleIds() {
        return GenreSubsystemRegistry.withDefaults().ids().stream();
    }

    @Test
    void registryProvidesAllSevenModulesWithDistinctDslNames() {
        GenreSubsystemRegistry registry = GenreSubsystemRegistry.withDefaults();
        assertEquals(List.of("coop_lobby", "deckbuilding", "evidence_graph", "farming", "grid_tactics",
                "platformer", "rpg_party"), List.copyOf(registry.ids()));
        assertEquals(List.of("cards", "evidence", "farming", "grid", "netcode", "party", "physics"),
                List.copyOf(registry.dslModules().keySet()));
        assertEquals("grid_tactics", registry.idForModule("grid").orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> registry.register(GridTacticsSubsystem::new));
    }

    @ParameterizedTest
    @MethodSource("moduleIds")
    void moduleRunsFullLifecycleInIsolationWithoutLwjgl(String id) {
        GenreSubsystemRegistry registry = GenreSubsystemRegistry.withDefaults();
        GenreSubsystem a = registry.create(id);
        GenreSubsystem b = registry.create(id);
        assertNotSame(a, b);
        assertEquals(GenreLifecycle.CREATED, a.lifecycle());
        assertThrows(IllegalStateException.class, a::tick);

        a.initialize(3024L);
        b.initialize(3024L);
        assertEquals(GenreLifecycle.RUNNING, a.lifecycle());
        assertThrows(IllegalStateException.class, () -> a.initialize(1L));

        SortedMap<String, String> initial = a.snapshot();
        for (int i = 0; i < 600; i++) {
            drive(a, i);
            drive(b, i);
        }
        assertEquals(a.snapshot(), b.snapshot(), "gleicher Seed muss gleichen Zustand liefern");
        assertNotEquals(initial, a.snapshot(), "Modul muss Zustand verändern");
        assertEquals("600", a.snapshot().get("ticks"));
        assertThrows(IllegalArgumentException.class, () -> a.execute("does_not_exist", List.of("0")));

        a.dispose();
        a.dispose();
        assertEquals(GenreLifecycle.DISPOSED, a.lifecycle());
        assertThrows(IllegalStateException.class, a::tick);
        assertThrows(IllegalStateException.class, () -> a.execute("noop", List.of()));
    }

    @Test
    void registryExecuteIsScriptEntryPointAndChecksumIsDeterministic() {
        GenreSubsystemRegistry first = GenreSubsystemRegistry.withDefaults();
        GenreSubsystemRegistry second = GenreSubsystemRegistry.withDefaults();
        for (GenreSubsystemRegistry r : List.of(first, second)) {
            r.activate("coop_lobby", 7L);
            r.activate("grid_tactics", 7L);
            assertEquals("ok", r.execute("coop_lobby", "join", "anna"));
            assertEquals("ok", r.execute("coop_lobby", "join", "ben"));
            r.execute("coop_lobby", "ready", "anna", "true");
            r.execute("coop_lobby", "ready", "ben", "true");
            r.execute("grid_tactics", "end_turn");
            for (int i = 0; i < CoopLobbySubsystem.COUNTDOWN_TICKS; i++) {
                r.tickAll();
            }
        }
        CoopLobbySubsystem lobby = (CoopLobbySubsystem) first.active("coop_lobby").orElseThrow();
        assertEquals(CoopLobbySubsystem.State.IN_GAME, lobby.state());
        assertEquals(first.checksum(), second.checksum());
        assertEquals(64, first.checksum().length());
        assertThrows(IllegalStateException.class, () -> first.execute("farming", "plant", "0", "turnip"));
        first.disposeAll();
        assertEquals(GenreLifecycle.DISPOSED, lobby.lifecycle());
        assertTrue(first.activeSubsystems().isEmpty());
    }

    @Test
    void genreRulesBehaveAsSpecified() {
        EvidenceGraphSubsystem evidence = new EvidenceGraphSubsystem();
        evidence.initialize(1L);
        for (String clue : List.of("crime_scene", "footprint", "boots", "gardener", "letter", "debt", "butler")) {
            evidence.execute("collect", List.of(clue));
        }
        assertEquals("rejected:invalid_link", evidence.execute("link", List.of("crime_scene", "butler")));
        evidence.execute("link", List.of("crime_scene", "footprint"));
        evidence.execute("link", List.of("footprint", "boots"));
        evidence.execute("link", List.of("boots", "gardener"));
        evidence.execute("link", List.of("crime_scene", "letter"));
        evidence.execute("link", List.of("letter", "debt"));
        evidence.execute("link", List.of("debt", "butler"));
        assertTrue(evidence.connected("crime_scene", "gardener"));
        assertEquals(EvidenceGraphSubsystem.Verdict.INVESTIGATING, evidence.verdict());
        String first = evidence.execute("accuse", List.of("gardener"));
        assertTrue(first.equals("solved") || first.equals("wrong"));
        assertEquals("rejected:invalid_accusation", evidence.execute("accuse", List.of("butler")));

        FarmingTickSubsystem farm = new FarmingTickSubsystem();
        farm.initialize(2L);
        farm.execute("plant", List.of("0", "turnip"));
        for (int day = 0; day < 3; day++) {
            farm.execute("water", List.of("0"));
            for (int t = 0; t < FarmingTickSubsystem.TICKS_PER_DAY; t++) {
                farm.tick();
            }
        }
        assertEquals(4, farm.day());
        assertEquals("ok", farm.execute("harvest", List.of("0")));
        assertEquals(1, farm.harvested());

        PlatformerSubsystem platformer = new PlatformerSubsystem();
        platformer.initialize(3L);
        platformer.execute("move", List.of("1"));
        platformer.execute("jump", List.of());
        platformer.tick();
        assertEquals("rejected:airborne", platformer.execute("jump", List.of()));
        for (int i = 1; i < 120; i++) {
            platformer.tick();
        }
        assertEquals(0, platformer.y(), "Spieler muss wieder landen");
        assertEquals(1_000 + 120 * 120, platformer.x());

        DeckbuildingSubsystem deck = new DeckbuildingSubsystem();
        deck.initialize(4L);
        assertEquals(5, deck.hand().size());
        assertEquals(10, deck.deckSize());
        deck.execute("add", List.of("bash"));
        deck.execute("end_turn", List.of());
        assertEquals(11, deck.deckSize());
    }

    @Test
    void gameplaySourcesDoNotReferenceLwjglOrCore() throws IOException {
        Path dir = Path.of("src/main/java/de/swfdtf/gameplay");
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                assertFalse(text.contains("org.lwjgl"), file + " referenziert LWJGL");
                assertFalse(text.contains("import de.swfdtf.core"), file + " koppelt an Core");
            }
        }
    }

    private static void drive(GenreSubsystem subsystem, int step) {
        List<List<String>> suggestions = subsystem.suggestedCommands();
        if (!suggestions.isEmpty() && step % 3 == 0) {
            List<String> line = suggestions.get(step % suggestions.size());
            subsystem.execute(line.get(0), line.subList(1, line.size()));
        }
        subsystem.tick();
    }
}
