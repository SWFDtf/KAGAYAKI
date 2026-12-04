package de.swfdtf.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WFC-D4-Symmetrie- und Adjazenz-Validator ({@code #4444}).
 */
class WfcSocketRulesTest {

    @Test
    void d4DerivationYieldsRotationsAndMirrorsAndPreservesTotalWeight() {
        WfcTile corner = new WfcTile("corner", "a", "b", "c", "d", 8.0, WfcTile.Symmetry.D4);
        List<WfcTile> v = WfcSocketRules.deriveD4(List.of(corner));
        assertEquals(8, v.size(), "vier Drehungen x Spiegelung");
        assertEquals(8.0, v.stream().mapToDouble(WfcTile::weight).sum(), 1e-12);
        assertTrue(v.stream().anyMatch(t -> t.north().equals("d") && t.east().equals("a")),
                "90 Grad im Uhrzeigersinn: Nord=alt West, Ost=alt Nord");
        assertTrue(v.stream().anyMatch(t -> t.north().equals("a") && t.east().equals("d") && t.west().equals("b")),
                "Spiegelung an der Nord-Süd-Achse tauscht Ost und West");
        WfcTile full = new WfcTile("grass", "g", "g", "g", "g", 4.0, WfcTile.Symmetry.D4);
        assertEquals(1, WfcSocketRules.deriveD4(List.of(full)).size(), "symmetrische Kachel kollabiert zu einer");
        WfcTile road = new WfcTile("road", "r", "x", "r", "x", 2.0, WfcTile.Symmetry.D4);
        assertEquals(2, WfcSocketRules.deriveD4(List.of(road)).size());
        WfcTile fixed = new WfcTile("fixed", "a", "b", "c", "d", 1.0, WfcTile.Symmetry.NONE);
        assertEquals(1, WfcSocketRules.deriveD4(List.of(fixed)).size());
    }

    @Test
    void chiralSocketsMatchOnlyTheirCounterpartAndMirroringFlipsThem() {
        assertTrue(WfcSocketRules.matches("a+", "a-"));
        assertFalse(WfcSocketRules.matches("a+", "a+"));
        assertFalse(WfcSocketRules.matches("a+", "a"));
        assertTrue(WfcSocketRules.matches("a", "a"));
        WfcTile t = new WfcTile("t", "p+", "q", "r", "s", 1.0, WfcTile.Symmetry.D4);
        assertTrue(WfcSocketRules.deriveD4(List.of(t)).stream().anyMatch(v -> v.north().equals("p-")));
    }

    @Test
    void validatorReportsDeadSocketWithCodeKagWfc004() {
        List<WfcTile> tiles = List.of(
                new WfcTile("ok", "g", "g", "g", "g", 1.0, WfcTile.Symmetry.NONE),
                new WfcTile("dead", "g", "lava", "g", "g", 1.0, WfcTile.Symmetry.NONE));
        List<WfcSocketRules.Diagnostic> d = WfcSocketRules.validate(tiles);
        assertEquals(1, d.size(), d.toString());
        assertEquals("KAG-WFC-004", d.get(0).code());
        assertEquals("dead", d.get(0).tile());
        assertTrue(d.get(0).message().contains("lava"));
    }

    @Test
    void validatorDetectsUnsatisfiableRuleCyclesAndEmptySets() {
        // a braucht im Osten b-Partner, b im Osten c, c im Osten nichts -> Kette bricht Runde für Runde weg.
        List<WfcTile> chain = List.of(
                new WfcTile("a", "n", "x1", "n", "n", 1.0, WfcTile.Symmetry.NONE),
                new WfcTile("b", "n", "x2", "n", "x1", 1.0, WfcTile.Symmetry.NONE),
                new WfcTile("c", "n", "x3", "n", "x2", 1.0, WfcTile.Symmetry.NONE),
                new WfcTile("d", "n", "n", "n", "n", 1.0, WfcTile.Symmetry.NONE));
        List<WfcSocketRules.Diagnostic> d = WfcSocketRules.validate(chain);
        assertTrue(d.stream().anyMatch(x -> x.code().equals("KAG-WFC-004") && x.tile().equals("c")), d.toString());
        assertTrue(d.stream().anyMatch(x -> x.code().equals("KAG-WFC-005") && x.tile().equals("b")), d.toString());
        assertTrue(d.stream().anyMatch(x -> x.code().equals("KAG-WFC-005") && x.tile().equals("a")), d.toString());
        assertFalse(d.stream().anyMatch(x -> x.code().equals("KAG-WFC-006")), "d bleibt platzierbar");
        List<WfcTile> none = List.of(new WfcTile("z", "q", "q", "q", "r", 1.0, WfcTile.Symmetry.NONE));
        assertTrue(WfcSocketRules.validate(none).stream().anyMatch(x -> x.code().equals("KAG-WFC-006")));
        assertTrue(WfcSocketRules.validate(List.of(new WfcTile("", "a", "a", "a", "a", 1.0,
                WfcTile.Symmetry.NONE))).get(0).code().equals("KAG-WFC-001"));
    }

    @Test
    void validD4SetBuildsASolvableTileSet() {
        List<WfcTile> base = List.of(
                new WfcTile("grass", "g", "g", "g", "g", 6.0, WfcTile.Symmetry.D4),
                new WfcTile("road", "g", "r", "g", "r", 2.0, WfcTile.Symmetry.D4),
                new WfcTile("bend", "r", "r", "g", "g", 1.0, WfcTile.Symmetry.D4));
        assertTrue(WfcSocketRules.validate(base).isEmpty());
        List<WfcTile> derived = WfcSocketRules.deriveD4(base);
        WfcSolver.Result r = new WfcSolver(WfcSocketRules.buildTileSet(derived)).solve(20, 20, 7L);
        assertTrue(r.solved());
    }

    /** Build-Schritt: jede {@code *.wfc.json} im Repository muss frei von Diagnosen sein (Teil von {@code check}). */
    @Test
    void repositoryTilesetsAreFreeOfDiagnostics() throws IOException {
        List<WfcSocketRules.Diagnostic> d = WfcSocketRules.validateTree(Path.of("src/main/resources"));
        d.addAll(WfcSocketRules.validateTree(Path.of("demo/project")));
        assertTrue(d.isEmpty(), "WFC-Tileset-Fehler: " + d);
    }

    @Test
    void buildStepFlagsDeadSocketFileWithCode004(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("broken.wfc.json"), "{\"tiles\":[{\"name\":\"a\",\"n\":\"g\",\"e\":\"g\","
                + "\"s\":\"g\",\"w\":\"g\"},{\"name\":\"b\",\"n\":\"g\",\"e\":\"void\",\"s\":\"g\",\"w\":\"g\"}]}",
                StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("good.wfc.json"), "{\"tiles\":[{\"name\":\"a\",\"n\":\"g\",\"e\":\"g\","
                + "\"s\":\"g\",\"w\":\"g\",\"symmetry\":\"D4\"}]}", StandardCharsets.UTF_8);
        List<WfcSocketRules.Diagnostic> d = WfcSocketRules.validateTree(dir);
        assertEquals(1, d.size(), d.toString());
        assertEquals("KAG-WFC-004", d.get(0).code());
        assertTrue(d.get(0).tile().startsWith("broken.wfc.json"));
    }
}
