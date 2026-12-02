package de.swfdtf.assets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #5640}: fehlende Referenzen beim Import von glTF, Tiled und Live2D als {@code MISSING_REF}. */
class MissingReferenceScannerTest {

    private static MissingReferenceScanner.FileAccess existing(String... paths) {
        Set<String> present = Set.of(paths);
        return new MissingReferenceScanner.FileAccess() {
            @Override
            public boolean exists(String path) {
                return present.contains(path);
            }

            @Override
            public byte[] read(String path) {
                return null;
            }
        };
    }

    private static final String GLTF = """
            {"asset":{"version":"2.0"},
             "materials":[{"name":"Hull","pbrMetallicRoughness":{"baseColorTexture":{"index":0}}},
                          {"name":"Glass","pbrMetallicRoughness":{"baseColorTexture":{"index":1}},
                           "normalTexture":{"index":2}},
                          {"pbrMetallicRoughness":{"baseColorTexture":{"index":0}}}],
             "textures":[{"source":0},{"source":1},{"source":2}],
             "images":[{"uri":"tex/hull%20diffuse.png"},{"uri":"tex/glass.png"},{"uri":"data:image/png;base64,AAAA"},
                       {"uri":"tex/orphan.png"}],
             "buffers":[{"uri":"mesh.bin","byteLength":4}]}
            """;

    @Test
    void gltfWithMissingTextureYieldsMissingRefWithPathAndMaterialName() {
        List<ImportWarning> warnings = MissingReferenceScanner.scanGltf(GLTF.getBytes(StandardCharsets.UTF_8),
                "models/ship.gltf", existing("models/tex/glass.png", "models/mesh.bin"));

        assertEquals(3, warnings.size(), warnings.toString());
        ImportWarning hull = warnings.get(0);
        assertEquals("MISSING_REF", hull.code());
        assertEquals("models/tex/hull diffuse.png", hull.path());
        assertEquals("material \"Hull\"", hull.location());
        assertEquals("models/ship.gltf", hull.source());
        assertEquals("materials[2]", warnings.get(1).location(), "unbenanntes Material wird per Index benannt");
        assertEquals("models/tex/hull diffuse.png", warnings.get(1).path());
        assertTrue(warnings.stream().anyMatch(w -> w.path().equals("models/tex/orphan.png")
                && w.location().equals("images[3]")));
        assertTrue(hull.toLine().startsWith("MISSING_REF path=models/tex/hull diffuse.png at=material \"Hull\""));
        assertFalse(warnings.stream().anyMatch(w -> w.path().contains("glass.png") && w.location().contains("Glass")),
                "vorhandene Textur darf nicht gemeldet werden");
    }

    @Test
    void gltfAllPresentProducesNoWarningsAndGlbJsonChunkIsRead() {
        byte[] json = GLTF.getBytes(StandardCharsets.UTF_8);
        int padded = (json.length + 3) & ~3;
        ByteBuffer glb = ByteBuffer.allocate(20 + padded).order(ByteOrder.LITTLE_ENDIAN);
        glb.putInt(0x46546C67).putInt(2).putInt(20 + padded).putInt(padded).putInt(0x4E4F534A).put(json);
        for (int i = json.length; i < padded; i++) {
            glb.put((byte) ' ');
        }
        List<ImportWarning> warnings = MissingReferenceScanner.scanGltf(glb.array(), "a/b.glb",
                existing("a/tex/hull diffuse.png", "a/tex/glass.png", "a/tex/orphan.png", "a/mesh.bin"));
        assertTrue(warnings.isEmpty(), warnings.toString());
        assertThrows(IllegalArgumentException.class,
                () -> MissingReferenceScanner.scanGltf("[1]".getBytes(StandardCharsets.UTF_8), "x.gltf", existing()));
    }

    @Test
    void tiledJsonAndTmxReportImagesTilesetsAndTemplates() {
        String tmj = """
                {"tilesets":[{"firstgid":1,"name":"ground","image":"gfx/ground.png"},
                             {"firstgid":9,"source":"sets/walls.tsj"}],
                 "layers":[{"type":"imagelayer","name":"Sky","image":"gfx/sky.png"},
                           {"type":"group","name":"G","layers":[{"type":"objectgroup","name":"O",
                             "objects":[{"id":7,"template":"tpl/door.tx"}]}]}]}
                """;
        List<ImportWarning> json = MissingReferenceScanner.scanTiled(tmj.getBytes(StandardCharsets.UTF_8),
                "maps/level.tmj", existing("maps/gfx/ground.png"));
        assertEquals(List.of("maps/sets/walls.tsj", "maps/gfx/sky.png", "maps/tpl/door.tx"),
                json.stream().map(ImportWarning::path).toList());
        assertEquals("imagelayer \"Sky\"", json.get(1).location());

        String tmx = """
                <map version="1.10"><tileset firstgid="1" name="ground"><image source="gfx/ground.png"/></tileset>
                <imagelayer name="Sky"><image source="gfx/sky.png"/></imagelayer></map>
                """;
        List<ImportWarning> xml = MissingReferenceScanner.scanTiled(tmx.getBytes(StandardCharsets.UTF_8),
                "maps/level.tmx", existing("maps/gfx/sky.png"));
        assertEquals(1, xml.size());
        assertEquals("maps/gfx/ground.png", xml.get(0).path());
        assertEquals("tileset \"ground\"", xml.get(0).location());
    }

    @Test
    void tiledExternalTilesetImagesAreCheckedToo() {
        byte[] tsx = "<tileset name=\"walls\"><image source=\"../gfx/walls.png\"/></tileset>"
                .getBytes(StandardCharsets.UTF_8);
        MissingReferenceScanner.FileAccess files = new MissingReferenceScanner.FileAccess() {
            @Override
            public boolean exists(String path) {
                return path.equals("maps/sets/walls.tsx");
            }

            @Override
            public byte[] read(String path) {
                return exists(path) ? tsx : null;
            }
        };
        String tmx = "<map><tileset firstgid=\"1\" source=\"sets/walls.tsx\"/></map>";
        List<ImportWarning> warnings = MissingReferenceScanner.scanTiled(tmx.getBytes(StandardCharsets.UTF_8),
                "maps/level.tmx", files);
        assertEquals(1, warnings.size(), warnings.toString());
        assertEquals("maps/gfx/walls.png", warnings.get(0).path());
    }

    @Test
    void live2dReportsMocTexturesExpressionsAndMotionSounds() {
        String model = """
                {"Version":3,"FileReferences":{"Moc":"hiyori.moc3","Textures":["t/0.png","t/1.png"],
                 "Physics":"hiyori.physics3.json",
                 "Expressions":[{"Name":"smile","File":"exp/smile.json"}],
                 "Motions":{"Idle":[{"File":"mot/idle.json","Sound":"snd/idle.ogg"}]}}}
                """;
        List<ImportWarning> warnings = MissingReferenceScanner.scanLive2d(model.getBytes(StandardCharsets.UTF_8),
                "live2d/hiyori.model3.json", existing("live2d/hiyori.moc3", "live2d/t/0.png"));
        Map<String, String> byPath = new LinkedHashMap<>();
        warnings.forEach(w -> byPath.put(w.path(), w.location()));
        assertEquals("FileReferences.Textures[1]", byPath.get("live2d/t/1.png"));
        assertEquals("FileReferences.Physics", byPath.get("live2d/hiyori.physics3.json"));
        assertEquals("FileReferences.Expressions[0]", byPath.get("live2d/exp/smile.json"));
        assertEquals("FileReferences.Motions.Idle[0]", byPath.get("live2d/mot/idle.json"));
        assertEquals("FileReferences.Motions.Idle[0].Sound", byPath.get("live2d/snd/idle.ogg"));
        assertEquals(5, warnings.size());
    }

    @Test
    void decoratorWritesWarningArtifactDuringImportAndResolvesRealDirectory(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("maps/gfx"));
        Files.write(dir.resolve("maps/gfx/ground.png"), new byte[] {1});
        String tmj = """
                {"type":"map","version":"1.10","orientation":"orthogonal","renderorder":"right-down","width":1,
                 "height":1,"tilewidth":16,"tileheight":16,"infinite":false,
                 "tilesets":[{"firstgid":1,"name":"ground","image":"gfx/ground.png","imagewidth":16,
                              "imageheight":16,"tilewidth":16,"tileheight":16,"tilecount":1,"columns":1}],
                 "layers":[{"type":"imagelayer","name":"Sky","image":"gfx/sky.png"},
                           {"type":"tilelayer","name":"T","width":1,"height":1,"data":[1]}]}
                """;
        ReferenceCheckedImporter importer = new ReferenceCheckedImporter(new TiledMapImporter(),
                ReferenceCheckedImporter.Kind.TILED, MissingReferenceScanner.FileAccess.of(dir));
        ImportResult result = AssetImporter.execute(importer, AssetGuid.newGuid(),
                tmj.getBytes(StandardCharsets.UTF_8),
                ImportSettings.of(Map.of(ReferenceCheckedImporter.KEY_SOURCE, "maps/level.tmj")));
        assertTrue(result.artifacts().containsKey(TiledMapImporter.ARTIFACT));
        String warnings = new String(result.artifacts().get(ReferenceCheckedImporter.ARTIFACT),
                StandardCharsets.UTF_8);
        assertEquals("MISSING_REF path=maps/gfx/sky.png at=imagelayer \"Sky\" in=maps/level.tmj\n", warnings);

        assertTrue(MissingReferenceScanner.FileAccess.of(dir).exists("maps/gfx/ground.png"));
        assertFalse(MissingReferenceScanner.FileAccess.of(dir).exists("../outside.png"));
    }
}
