package de.swfdtf.assets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der stabilen Asset-GUIDs über {@code .vmeta}-Sidecars ({@code #5623}).
 */
class AssetGuidSidecarTest {

    private static final Pattern GUID_REF = Pattern.compile("guid:[0-9a-f-]{36}");

    @TempDir
    Path project;

    private void write(String relative, String content) throws IOException {
        Path file = project.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private AssetGuidIndex newIndex() {
        return new AssetGuidIndex(project, rel -> "importer." + extension(rel));
    }

    private static String extension(Path rel) {
        String name = rel.getFileName().toString();
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static List<String> references(String script) {
        List<String> refs = new ArrayList<>();
        Matcher m = GUID_REF.matcher(script);
        while (m.find()) {
            refs.add(m.group());
        }
        return refs;
    }

    @Test
    void generatesMonotonicUuidV7() {
        long now = System.currentTimeMillis();
        AssetGuid previous = AssetGuid.newGuid();
        for (int i = 0; i < 10_000; i++) {
            AssetGuid next = AssetGuid.newGuid();
            assertEquals(7, next.version());
            assertEquals(2, next.uuid().variant());
            assertTrue(next.compareTo(previous) > 0, "UUIDv7 muss monoton steigen");
            previous = next;
        }
        assertTrue(Math.abs(previous.timestampMillis() - now) < 60_000);
        assertEquals(previous, AssetGuid.parse(previous.toString()));
    }

    @Test
    void metaRoundTripsDeterministically() {
        AssetMeta meta = new AssetMeta(AssetGuid.newGuid(), "kagayaki.texture.netpbm",
                ImportSettings.of(Map.of("mipmaps", "false", "filter", "linear")));
        String text = meta.toText();
        assertTrue(text.startsWith(AssetMeta.FORMAT_HEADER));
        assertTrue(text.indexOf("setting.filter") < text.indexOf("setting.mipmaps"));
        assertEquals(meta, AssetMeta.parse(text + "future.key=ignored\n"));
        assertEquals(Path.of("bg/park.png.vmeta"), AssetMeta.sidecarOf(Path.of("bg/park.png")));
    }

    /**
     * Akzeptanz {@code #5623}: Verschieben von {@code bg/park.png} nach {@code bg/day/park.png} lässt alle
     * Skriptreferenzen gültig — sowohl beim Verschieben über das Studio (Sidecar wandert mit) als auch beim
     * Verschieben nur der Quelldatei im Dateimanager (verwaiste Sidecar wird per Inhalts-Hash neu zugeordnet).
     */
    @Test
    void movingParkKeepsAllScriptReferencesValid() throws IOException {
        write("bg/park.png", "PARK-PIXELS");
        write("bg/street.png", "STREET-PIXELS");
        write("chars/eileen.png", "EILEEN-PIXELS");
        AssetGuidIndex index = newIndex();
        AssetGuidIndex.ScanReport first = index.scan();
        assertEquals(3, first.created().size());
        assertTrue(Files.isRegularFile(project.resolve("bg/park.png.vmeta")));
        AssetMeta parkMeta = AssetMeta.read(project.resolve("bg/park.png.vmeta"));
        assertEquals("importer.png", parkMeta.importerId());
        assertEquals(7, parkMeta.guid().version());

        String script = "label start:\n"
                + "    scene " + index.referenceOf(Path.of("bg/park.png")) + "\n"
                + "    show " + index.referenceOf(Path.of("chars/eileen.png")) + "\n"
                + "    scene " + index.referenceOf(Path.of("bg/street.png")) + "\n"
                + "    scene " + index.referenceOf(Path.of("bg/park.png")) + " with dissolve\n";
        write("script/start.vjava", script);
        List<String> refs = references(script);
        assertEquals(4, refs.size());

        // 1) Verschieben über das Studio: Quelle + Sidecar.
        index.moveAsset(Path.of("bg/park.png"), Path.of("bg/day/park.png"));
        assertAllValid(index, refs, "bg/day/park.png");

        // 2) Neuer Index (Neustart) findet die GUID über die mitgewanderte Sidecar.
        AssetGuidIndex restarted = newIndex();
        AssetGuidIndex.ScanReport afterRestart = restarted.scan();
        assertTrue(afterRestart.created().stream().allMatch(p -> p.startsWith("script")),
                "Nur das Skript selbst ist neu: " + afterRestart.created());
        assertAllValid(restarted, refs, "bg/day/park.png");

        // 3) Verschieben im Dateimanager ohne Sidecar: verwaiste .vmeta wird per Inhalts-Hash neu zugeordnet.
        Files.createDirectories(project.resolve("bg/night"));
        Files.move(project.resolve("bg/day/park.png"), project.resolve("bg/night/park.png"),
                StandardCopyOption.ATOMIC_MOVE);
        AssetGuidIndex.ScanReport relinkScan = restarted.scan();
        assertEquals(List.of(Path.of("bg/night/park.png")), relinkScan.relinked());
        assertTrue(relinkScan.orphaned().isEmpty());
        assertFalse(Files.exists(project.resolve("bg/day/park.png.vmeta")));
        assertEquals(parkMeta, AssetMeta.read(project.resolve("bg/night/park.png.vmeta")));
        assertAllValid(restarted, refs, "bg/night/park.png");
    }

    private void assertAllValid(AssetGuidIndex index, List<String> refs, String expectedParkPath) throws IOException {
        for (String ref : refs) {
            Path resolved = index.resolve(ref).orElseThrow(() -> new AssertionError("Ungültige Referenz " + ref));
            assertTrue(Files.isRegularFile(project.resolve(resolved)), "Datei fehlt: " + resolved);
        }
        Path park = index.resolve(refs.get(0)).orElseThrow();
        assertEquals(Path.of(expectedParkPath), park);
        assertArrayEquals("PARK-PIXELS".getBytes(StandardCharsets.UTF_8), Files.readAllBytes(project.resolve(park)));
        assertEquals(refs.get(0), refs.get(3));
    }

    @Test
    void copiedSidecarGetsFreshGuidAndHiddenFoldersAreIgnored() throws IOException {
        write("bg/park.png", "PARK");
        write(".kagayaki/import.db", "intern");
        AssetGuidIndex index = newIndex();
        index.scan();
        assertEquals(1, index.size());
        AssetGuid original = index.guidOf(Path.of("bg/park.png")).orElseThrow();

        Files.copy(project.resolve("bg/park.png"), project.resolve("bg/park-copy.png"));
        Files.copy(project.resolve("bg/park.png.vmeta"), project.resolve("bg/park-copy.png.vmeta"));
        AssetGuidIndex.ScanReport report = index.scan();
        assertEquals(List.of(Path.of("bg/park-copy.png")), report.duplicated());
        assertEquals(original, index.guidOf(Path.of("bg/park.png")).orElseThrow());
        assertNotEquals(original, index.guidOf(Path.of("bg/park-copy.png")).orElseThrow());

        Files.delete(project.resolve("bg/park-copy.png"));
        AssetGuidIndex.ScanReport orphanScan = index.scan();
        assertEquals(List.of(Path.of("bg/park-copy.png.vmeta")), orphanScan.orphaned());
        assertTrue(index.resolve("guid:not-a-guid").isEmpty());
        assertTrue(index.resolve("bg/park.png").isEmpty());
    }
}
