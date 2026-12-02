package de.swfdtf.assets;

import de.swfdtf.tools.ReachableReleasePacker;
import de.swfdtf.tools.VpakArchiver;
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

/** Tests des erreichbarkeitsbasierten Build-Ausschlusses ({@code #5651}). */
class AssetReachabilityTest {

    @TempDir
    Path project;

    private void write(String relative, String content) throws IOException {
        Path file = project.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private void buildProject() throws IOException {
        write("project.vjava.json", "{\"title\":\"T\",\"entryLabel\":\"start\",\"iconPath\":\"assets/icon.png\"}");
        write("main.vjava", "include \"kapitel/ch2.vjava\"\nlabel start:\n    scene bg_park\n    show lena\n"
                + "    play \"audio/theme.ogg\"\n    jump ch2_intro\n");
        write("kapitel/ch2.vjava", "label ch2_intro:\n    scene bg_hof\n    return\n");
        write("kapitel/orphan.vjava", "label never_called:\n    scene \"assets/images/orphan_only.png\"\n    return\n");
        write("defs.vjava", "image bg_park = \"assets/images/bg/park.png\"\nimage bg_hof = \"images/bg/hof\"\n"
                + "image lena = \"assets/images/char/lena.png\"  # \"assets/images/commented_out.png\"\n");
        write("assets/images/bg/park.png", "park");
        write("assets/images/bg/hof.png", "hof");
        write("assets/images/char/lena.png", "lena");
        write("assets/audio/theme.ogg", "theme");
        write("assets/icon.png", "icon");
        write("assets/images/unused_test.png", "UNUSED");
        write("assets/images/orphan_only.png", "orphan");
        write("assets/images/commented_out.png", "commented");
    }

    /** Akzeptanz: Ein unbenutztes Testbild fehlt im {@code .vpak}; der Bericht listet es als ausgeschlossen. */
    @Test
    void unusedTestImageIsMissingFromVpakAndListedInReport() throws IOException {
        buildProject();
        Path vpak = project.resolve("dist/game.vpak");

        ReachableReleasePacker.Result result = ReachableReleasePacker.pack(project, vpak, null);

        try (VpakArchiver.VpakArchive archive = VpakArchiver.open(vpak)) {
            assertFalse(archive.contains("assets/images/unused_test.png"), "unbenutztes Testbild im vpak");
            assertTrue(archive.contains("assets/images/bg/park.png"));
            assertTrue(archive.contains("assets/images/bg/hof.png"), "Kurzform ohne Endung wird erkannt");
            assertTrue(archive.contains("assets/images/char/lena.png"));
            assertTrue(archive.contains("assets/audio/theme.ogg"), "assets/-bezogene Kurzform");
            assertTrue(archive.contains("assets/icon.png"), "Projektdeskriptor zählt als Referenz");
            assertTrue(archive.contains("main.vjava"));
        }
        assertTrue(result.report().excludedAssets().contains("assets/images/unused_test.png"));
        assertTrue(result.report().toText().contains("excluded assets/images/unused_test.png"));
        assertEquals(List.of("assets/images/commented_out.png", "assets/images/orphan_only.png",
                "assets/images/unused_test.png"), result.report().excludedAssets());
        assertEquals(List.of("kapitel/orphan.vjava"), result.report().unreachableScripts());
    }

    /** Transitive Referenzen (Textassets) und Verzeichnispräfixe werden konservativ behalten. */
    @Test
    void transitiveAndDirectoryReferencesAreKept() throws IOException {
        write("main.vjava", "label start:\n    $ load(\"assets/maps/town.tmj\")\n    play \"audio/voices/\"\n");
        write("assets/maps/town.tmj", "{\"tilesets\":[{\"image\":\"tiles/town.png\"}]}");
        write("assets/maps/tiles/town.png", "tiles");
        write("assets/audio/voices/a.ogg", "a");
        write("assets/audio/voices/b.ogg", "b");
        write("assets/audio/other.ogg", "other");

        AssetReachability.Report report = AssetReachability.analyze(project, List.of("main.vjava"));

        assertEquals(List.of("assets/audio/other.ogg"), report.excludedAssets());
        assertTrue(report.reachableAssets().contains("assets/maps/tiles/town.png"));
        assertTrue(report.reachableAssets().contains("assets/audio/voices/b.ogg"));
    }

    /** {@code guid:}-Referenzen werden über die Sidecars aufgelöst; Sidecars ausgeschlossener Quellen entfallen. */
    @Test
    void guidReferencesKeepAssetAndSidecarsFollowSource() throws IOException {
        write("assets/a.png", "a");
        write("assets/b.png", "b");
        AssetGuidIndex index = new AssetGuidIndex(project, path -> "x");
        index.scan();
        String reference = index.referenceOf(Path.of("assets/a.png"));
        write("main.vjava", "label start:\n    scene \"" + reference + "\"\n");

        AssetReachability.Report report = AssetReachability.analyze(project, List.of("main.vjava"));

        assertEquals(List.of("assets/a.png"), report.reachableAssets());
        assertEquals(List.of("assets/b.png", "assets/b.png.vmeta"), report.excludedPaths());
    }
}
