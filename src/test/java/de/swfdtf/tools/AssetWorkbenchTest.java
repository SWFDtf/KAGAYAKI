package de.swfdtf.tools;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.graphics.Texture;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.ui.ThemePalette;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

/** Akzeptanztests für {@code #1278} bis {@code #1285}. */
class AssetWorkbenchTest {

    private static AssetCatalogIndex.AssetRecord record(String path, long size, Set<String> tags) {
        return new AssetCatalogIndex.AssetRecord(path, size, 0, "", AssetMetadataInspector.MediaType.IMAGE, tags,
                1, 1, 0, Set.of());
    }

    /** Transparentes Bild mit deckendem Rechteck. */
    private static PngImageCodec.Image image(int w, int h, int x0, int y0, int x1, int y1) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                rgba[(y * w + x) * 4] = (byte) 200;
                rgba[(y * w + x) * 4 + 3] = (byte) 255;
            }
        }
        return new PngImageCodec.Image(w, h, rgba);
    }

    @Test
    void taggingUpdatesSmartCollectionsQuickly(@TempDir Path dir) throws IOException {
        SmartCollections collections = new SmartCollections();
        collections.define(new SmartCollections.Query("Ungetaggt", null, null, true, 0, null, null));
        collections.define(new SmartCollections.Query("Helden", null, "held", false, 0, null, null));
        collections.define(new SmartCollections.Query("Groß", null, null, false, 5_000_000, null, null));
        List<AssetCatalogIndex.AssetRecord> all = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            all.add(record("a/" + i + ".png", i, Set.of()));
        }
        collections.update(all);
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 50; i++) {
            collections.update(List.of(record("a/7.png", 7, Set.of())));
            long t0 = System.nanoTime();
            collections.update(List.of(record("a/7.png", 7, Set.of("held"))));
            best = Math.min(best, System.nanoTime() - t0);
        }
        assertEquals(List.of("a/7.png"), collections.members("Helden"));
        assertEquals(4999, collections.members("Ungetaggt").size());
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75) {
            assertTrue(best < 5_000_000, "best ns=" + best);
        }
        Path file = dir.resolve("collections.json");
        collections.save(file);
        SmartCollections loaded = new SmartCollections();
        loaded.load(file);
        loaded.update(all);
        assertEquals(5000, loaded.members("Ungetaggt").size());
    }

    @Test
    void usedByClickReportsReferencingLine(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("s.vjava"), "image bg = \"bg.png\"\nlabel start:\n    if True:\n"
                + "        scene bg\n    play music \"m.ogg\"\n");
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        AssetUsageIndex index = new AssetUsageIndex(project);
        List<AssetUsageIndex.Usage> jumps = new ArrayList<>();
        AssetUsageView view = new AssetUsageView(jumps::add);
        view.layout(new Rect2f(0, 0, 400, 200));
        view.show(index.usedBy("bg.png"));
        view.dispatchMouseDown(10, 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals("start", jumps.get(0).owner());
        assertEquals(4, jumps.get(0).match(dir).lineNumber());
        assertEquals("s.vjava", jumps.get(0).match(dir).file().getFileName().toString());
        assertTrue(index.dependsOn("start").contains("bg.png"));
    }

    @Test
    void exportedSlicesAreValidVjava() {
        byte[] pixels = image(20, 8, 0, 0, 8, 8).rgba();
        byte[] right = image(20, 8, 12, 0, 20, 8).rgba();
        for (int y = 0; y < 8; y++) {
            System.arraycopy(right, (y * 20 + 12) * 4, pixels, (y * 20 + 12) * 4, 8 * 4);
        }
        PngImageCodec.Image atlas = new PngImageCodec.Image(20, 8, pixels);
        List<AtlasSlicer.Frame> frames = AtlasSlicer.detectGrid(atlas);
        assertEquals(List.of(new AtlasSlicer.Frame(0, 0, 8, 8), new AtlasSlicer.Frame(12, 0, 8, 8)), frames);
        assertEquals(frames, AtlasSlicer.parseJson("{\"frames\":{\"a\":{\"frame\":{\"x\":0,\"y\":0,\"w\":8,"
                + "\"h\":8}},\"b\":{\"frame\":{\"x\":12,\"y\":0,\"w\":8,\"h\":8}}}}"));
        assertEquals(frames.get(1), AtlasSlicer.frameAt(frames, 10, 0.15));
        for (List<AtlasSlicer.Frame> selection : List.of(frames, frames.subList(0, 1))) {
            String source = AtlasSlicer.exportVjava("lauf", selection, 12, 4, 8);
            VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("a.vjava"), source);
            assertEquals("lauf", ast.transforms().get(0).name());
            assertTrue(source.contains("crop (0, 0, 8, 8)"), source);
        }
    }

    @Test
    void missingUmlautsAndCjkAreRedGaps(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("tl/de"));
        Files.createDirectories(dir.resolve("tl/ja"));
        Files.writeString(dir.resolve("tl/ja/a.vjava"), "A 漢");
        OpenTypeFontBuilder builder = new OpenTypeFontBuilder("Test", 1000, 800, -200);
        int glyph = builder.addGlyph("a", 500, List.of(OpenTypeFontBuilder.rectangle(0, 0, 400, 400)));
        "AäöüÄÖÜ".codePoints().forEach(c -> builder.mapCodepoint(c, glyph));
        OpenTypeFontFile font = OpenTypeFontFile.parse(builder.build());
        Map<String, java.util.SortedSet<Integer>> required = FontCoverage.requiredByLanguage(dir);
        assertTrue(required.get("de").contains((int) 'ä'));
        assertEquals(List.of((int) 'ß'), FontCoverage.missing(font, required.get("de")));
        assertEquals(List.of((int) '漢'), FontCoverage.missing(font, required.get("ja")));
        FontPreviewView view = new FontPreviewView(font, required);
        assertTrue(view.getChildren().stream().anyMatch(c -> ("ja:" + (int) '漢').equals(c.getId())
                && ThemePalette.ERROR.equalsIgnoreCase(c.getBackgroundColorHex())));
    }

    @Test
    void alphaTrimOfFortySpritesUpdatesOffsetsAndUndoes(@TempDir Path dir) throws IOException {
        List<String> paths = new ArrayList<>();
        Map<String, int[]> offsets = new HashMap<>();
        byte[] original = PngImageCodec.encode(image(16, 16, 3, 5, 10, 12));
        for (int i = 0; i < 40; i++) {
            paths.add("c" + i + ".png");
            Files.write(dir.resolve(paths.get(i)), original);
            offsets.put(paths.get(i), new int[] {100, 200});
        }
        AssetBatchProcessor batch = new AssetBatchProcessor(dir);
        List<AssetBatchProcessor.Change> changes =
                batch.apply(paths, AssetBatchProcessor.Operation.ALPHA_TRIM, offsets);
        assertEquals(40, changes.size());
        assertArrayEquals(new int[] {103, 205}, offsets.get("c39.png"));
        assertEquals(7, PngImageCodec.decode(Files.readAllBytes(dir.resolve("c0.png"))).width());
        batch.undo();
        assertArrayEquals(original, Files.readAllBytes(dir.resolve("c0.png")));
    }

    @Test
    void paletteExportWritesValidCharacter(@TempDir Path dir) throws IOException {
        byte[] pixels = image(10, 10, 0, 0, 10, 10).rgba();
        for (int i = 0; i < 30; i++) {
            pixels[i * 4] = 10;
            pixels[i * 4 + 2] = (byte) 240;
        }
        PngImageCodec.Image picture = new PngImageCodec.Image(10, 10, pixels);
        List<String> palette = PaletteExtractor.extract(picture);
        assertEquals(List.of("#c80000", "#0a00f0"), palette);
        Path file = dir.resolve("c.vjava");
        PaletteExtractor.exportCharacter(file, "mira", "Mira", palette);
        VJavaAst.CharacterDef def = VJavaParser.parse(file).characters().get(0);
        assertEquals("#c80000", def.colorHex());
        Map<String, List<String>> others = new LinkedHashMap<>();
        others.put("gruen", List.of("#00ff00"));
        others.put("rot", List.of("#cc1100"));
        assertEquals(List.of("rot", "gruen"), PaletteExtractor.rank(List.of("#c80000"), others));
    }

    @Test
    void clickOnTreemapBlockSelectsAssetAndOffersDownscale() {
        AssetBrowserView browser = new AssetBrowserView(new AssetSearchIndex(List.of(
                record("gross.png", 1, Set.of()), record("klein.png", 1, Set.of()))));
        browser.layout(new Rect2f(0, 0, 320, 80));
        List<String> downscaled = new ArrayList<>();
        VramTreemap map = new VramTreemap(browser, downscaled::add);
        map.layout(new Rect2f(0, 0, 400, 124));
        map.show(List.of(VramTreemap.Entry.of(new Texture(0, 100, 100, "klein.png", true)),
                VramTreemap.Entry.of(new Texture(0, 300, 100, "gross.png", true))));
        Rect2f big = map.blocks().get(0).area();
        Rect2f small = map.blocks().get(1).area();
        assertEquals(3.0, big.width() * big.height() / (small.width() * small.height()), 0.01);
        map.dispatchMouseDown(big.x() + 2, big.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals("gross.png", browser.selected());
        map.dispatchMouseDown(5, 110, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(List.of("gross.png"), downscaled);
    }
}
