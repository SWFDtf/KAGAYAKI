package de.swfdtf.world;

import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaTilemapAst;
import de.swfdtf.parser.VJavaTilemapDslParser;
import de.swfdtf.tools.ProjectTemplateGenerator;
import de.swfdtf.tools.StudioCliRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code .vjava}-DSL {@code @tilemap} und {@code @layer} mit Compile-Time-Validierung ({@code #3833}):
 * fehlende Atlas-Referenzen und zyklische Ebenenabhängigkeiten liefern {@code WLD-104} und Exit-Code != 0.
 */
class TilemapDslLintTest {

    private static final String VALID = """
            @tilemap(width=64, height=48, tileSize=16, atlas="tiles/world.png")
            @layer(name="ground", parallax=1.0)
            @layer(name="props", parallax=1.0, after="ground")
            @layer(name="clouds", parallax=0.5, after="props", atlas="tiles/sky.png")
            @autotile(layer="ground", rule="blob47")
            tilemap Overworld
            """;

    private record CliResult(int exit, String out, String err) {
    }

    private static Path project(Path dir, String world, boolean withAtlases) throws Exception {
        Path root = ProjectTemplateGenerator.generate(dir.resolve("p"), "Tiles", null, "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        Files.writeString(root.resolve("world.vjava"), world, StandardCharsets.UTF_8);
        if (withAtlases) {
            Files.createDirectories(root.resolve("assets/tiles"));
            Files.write(root.resolve("assets/tiles/world.png"), new byte[] {1});
            Files.write(root.resolve("assets/tiles/sky.png"), new byte[] {1});
        }
        return root;
    }

    private static CliResult lint(Path root) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int code = StudioCliRunner.run(new String[] {"lint", root.toString()}, new PrintStream(out),
                new PrintStream(err));
        return new CliResult(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    @Test
    void validTilemapDeclarationLintsCleanWithExitCodeZero(@TempDir Path dir) throws Exception {
        CliResult r = lint(project(dir, VALID, true));
        assertEquals(0, r.exit(), r.err());
        assertFalse(r.err().contains("WLD-"));
    }

    @Test
    void missingAtlasFileIsReportedAsWld104WithNonZeroExit(@TempDir Path dir) throws Exception {
        CliResult r = lint(project(dir, VALID, false));
        assertNotEquals(0, r.exit());
        assertTrue(r.err().contains("WLD-104"), r.err());
        assertTrue(r.err().contains("tiles/world.png"), r.err());
    }

    @Test
    void layerWithoutAnyAtlasReferenceIsReportedAsWld104(@TempDir Path dir) throws Exception {
        String src = """
                @tilemap(width=8, height=8, tileSize=16)
                @layer(name="ground")
                tilemap NoAtlas
                """;
        CliResult r = lint(project(dir, src, true));
        assertNotEquals(0, r.exit());
        assertTrue(r.err().contains("WLD-104") && r.err().contains("Missing atlas reference"), r.err());
    }

    @Test
    void cyclicLayerDependenciesAreReportedAsWld104WithNonZeroExit(@TempDir Path dir) throws Exception {
        String src = """
                @tilemap(width=8, height=8, tileSize=16, atlas="tiles/world.png")
                @layer(name="a", after="c")
                @layer(name="b", after="a")
                @layer(name="c", after="b")
                tilemap Loop
                """;
        CliResult r = lint(project(dir, src, true));
        assertNotEquals(0, r.exit());
        assertTrue(r.err().contains("WLD-104") && r.err().contains("Cyclic layer dependency"), r.err());
        assertTrue(r.err().contains("world.vjava"), r.err());
    }

    @Test
    void selfDependencyIsACycle(@TempDir Path dir) throws Exception {
        String src = """
                @tilemap(width=8, height=8, tileSize=16, atlas="tiles/world.png")
                @layer(name="a", after="a")
                tilemap Self
                """;
        CliResult r = lint(project(dir, src, true));
        assertNotEquals(0, r.exit());
        assertTrue(r.err().contains("WLD-104"), r.err());
    }

    @Test
    void unknownLayerReferenceIsReportedAsWld105(@TempDir Path dir) throws Exception {
        String src = """
                @tilemap(width=8, height=8, tileSize=16, atlas="tiles/world.png")
                @layer(name="a", after="ghost")
                @autotile(layer="nope", rule="blob47")
                tilemap Unknown
                """;
        CliResult r = lint(project(dir, src, true));
        assertNotEquals(0, r.exit());
        assertTrue(r.err().contains("WLD-105"), r.err());
    }

    @Test
    void parsesDeclarationAndDerivesDrawOrder() {
        List<VJavaTilemapAst.TilemapDecl> decls = VJavaTilemapDslParser.parse("world.vjava", VALID);
        assertEquals(1, decls.size());
        VJavaTilemapAst.TilemapDecl d = decls.get(0);
        assertEquals("Overworld", d.name());
        assertEquals(64, d.width());
        assertEquals(48, d.height());
        assertEquals(16, d.tileSize());
        assertEquals(3, d.layers().size());
        assertEquals(0.5, d.layers().get(2).parallax(), 0.0);
        assertEquals("blob47", d.autoTiles().get(0).rule());
        assertEquals(List.of("ground", "props", "clouds"), VJavaTilemapDslParser.drawOrder(d));
        assertTrue(VJavaTilemapDslParser.validate(decls, a -> true).isEmpty());
    }

    @Test
    void syntaxErrorsCarryTheLineNumber() {
        String bad = "@tilemap(width=8, height=8, tileSize=16, atlas=\"a.png\")\n"
                + "@layer(name=\"x\", bogus=1)\ntilemap T\n";
        VJavaParseException ex = assertThrows(VJavaParseException.class,
                () -> VJavaTilemapDslParser.parse("w.vjava", bad));
        assertEquals(2, ex.getLineNumber());
        assertThrows(VJavaParseException.class, () -> VJavaTilemapDslParser.parse("w.vjava",
                "@tilemap(width=8, height=8, tileSize=16, atlas=\"a.png\")\ntilemap T\n"));
    }
}
