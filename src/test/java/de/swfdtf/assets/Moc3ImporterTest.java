package de.swfdtf.assets;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests des {@link Moc3Importer} ({@code #5636}) mit synthetischen moc3-Dateien nach dem dokumentierten Layout. */
class Moc3ImporterTest {

    private static final List<String> PARAMS = List.of("ParamAngleX", "ParamAngleY", "ParamAngleZ", "ParamEyeLOpen",
            "ParamEyeROpen", "ParamMouthOpenY", "ParamBreath", "ParamBodyAngleX");
    private static final List<String> PARTS = List.of("PartCore", "PartHair", "PartArmL", "PartArmR");
    private static final List<String> MESHES = List.of("ArtMesh1", "ArtMesh2", "ArtMesh3", "ArtMesh4", "ArtMesh5");

    /** Baut eine moc3-Datei mit Section-Offset-Tabelle ab 0x40; {@code layout} 0 = mit Runtime-Slots, 1 = ohne. */
    private static byte[] moc3(int version, int layout, boolean bigEndian) {
        ByteBuffer buf = ByteBuffer.allocate(0x1000).order(bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
        buf.put(0, (byte) 'M').put(1, (byte) 'O').put(2, (byte) 'C').put(3, (byte) '3');
        buf.put(4, (byte) version).put(5, (byte) (bigEndian ? 1 : 0));
        int pos = 0x740;
        int countInfo = pos;
        buf.putInt(pos, PARTS.size()).putInt(pos + 4, 0).putInt(pos + 8, 0).putInt(pos + 12, 0)
                .putInt(pos + 16, MESHES.size()).putInt(pos + 20, PARAMS.size());
        pos += 256;
        int[] slots = layout == 0 ? new int[] {3, 33, 50} : new int[] {2, 27, 43};
        buf.putInt(0x40, countInfo);
        pos = writeIds(buf, 0x40 + 4 * slots[0], pos, PARTS);
        pos = writeIds(buf, 0x40 + 4 * slots[1], pos, MESHES);
        pos = writeIds(buf, 0x40 + 4 * slots[2], pos, PARAMS);
        float[] max = new float[PARAMS.size()];
        float[] min = new float[PARAMS.size()];
        float[] def = new float[PARAMS.size()];
        for (int i = 0; i < max.length; i++) {
            max[i] = 30f + i;
            min[i] = -30f - i;
            def[i] = i % 2;
        }
        pos = writeFloats(buf, 0x40 + 4 * (slots[2] + 1), pos, max);
        pos = writeFloats(buf, 0x40 + 4 * (slots[2] + 2), pos, min);
        writeFloats(buf, 0x40 + 4 * (slots[2] + 3), pos, def);
        return buf.array();
    }

    private static int writeIds(ByteBuffer buf, int slotPosition, int pos, List<String> ids) {
        buf.putInt(slotPosition, pos);
        for (String id : ids) {
            byte[] bytes = id.getBytes(StandardCharsets.US_ASCII);
            for (int i = 0; i < bytes.length; i++) {
                buf.put(pos + i, bytes[i]);
            }
            pos += 64;
        }
        return pos;
    }

    private static int writeFloats(ByteBuffer buf, int slotPosition, int pos, float[] values) {
        buf.putInt(slotPosition, pos);
        for (float value : values) {
            buf.putFloat(pos, value);
            pos += 4;
        }
        return pos;
    }

    private static final String MODEL3 = """
            {"Version":3,"FileReferences":{"Moc":"hiyori.moc3","Textures":["hiyori.2048/texture_00.png"],
            "Physics":"hiyori.physics3.json"},"Groups":[{"Target":"Parameter","Name":"EyeBlink",
            "Ids":["ParamEyeLOpen","ParamEyeROpen"]}]}
            """;

    /** Akzeptanz: Cubism-4-Modell importiert mit vollständiger Parameterliste. */
    @Test
    void cubism4ModelImportsWithCompleteParameterList() {
        byte[] moc = moc3(3, 0, false);
        Moc3Model model = Moc3Importer.extract(MODEL3.getBytes(StandardCharsets.UTF_8),
                name -> name.equals("hiyori.moc3") ? moc : null);
        assertEquals("4.0", model.cubismVersion());
        assertEquals(PARAMS, model.parameters().stream().map(Moc3Model.Parameter::id).toList());
        assertEquals(-33f, model.parameters().get(3).min());
        assertEquals(33f, model.parameters().get(3).max());
        assertEquals(1f, model.parameters().get(3).defaultValue());
        assertEquals(PARTS, model.parts());
        assertEquals(MESHES, model.drawables());
        assertEquals("hiyori.moc3", model.mocFile());
        assertEquals(List.of("hiyori.2048/texture_00.png"), model.textures());

        // Über den Importer-Vertrag: Artefakt und .vmeta-Übernahme.
        Moc3Importer importer = new Moc3Importer(name -> moc);
        ImportResult result = AssetImporter.execute(importer, AssetGuid.newGuid(),
                MODEL3.getBytes(StandardCharsets.UTF_8), ImportSettings.EMPTY);
        String meta = new String(result.artifact(Moc3Importer.ARTIFACT), StandardCharsets.UTF_8);
        for (int i = 0; i < PARAMS.size(); i++) {
            assertTrue(meta.contains("parameter." + i + ".id=" + PARAMS.get(i) + "\n"), meta);
        }
        assertTrue(meta.contains("parameters.count=8\n"));
        assertTrue(meta.contains("cubism.version=4.0\n"));
        AssetMeta vmeta = model.applyTo(new AssetMeta(AssetGuid.newGuid(), Moc3Importer.ID,
                ImportSettings.of(Map.of("keep", "1", "parameter.99.id", "stale"))));
        assertEquals("1", vmeta.settings().get("keep", ""));
        assertEquals("ParamBodyAngleX", vmeta.settings().get("parameter.7.id", ""));
        assertEquals("", vmeta.settings().get("parameter.99.id", ""));
        assertEquals(vmeta, AssetMeta.parse(vmeta.toText()));
    }

    @Test
    void allKnownVersionsLayoutsAndByteOrdersAreRecognised() {
        String[] expected = {null, "3.0", "3.3", "4.0", "4.2", "5.0"};
        for (int version = 1; version <= 5; version++) {
            for (int layout = 0; layout < 2; layout++) {
                for (boolean big : new boolean[] {false, true}) {
                    Moc3Model model = Moc3Importer.extract(moc3(version, layout, big), null);
                    assertEquals(expected[version], model.cubismVersion());
                    assertEquals(PARAMS.size(), model.parameters().size());
                    assertEquals(PARTS, model.parts());
                }
            }
        }
    }

    /** Akzeptanz: unbekannte Version wird klar abgewiesen. */
    @Test
    void unknownVersionIsRejectedClearly() {
        for (int version : new int[] {0, 6, 9, 127, -1}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> Moc3Importer.extract(moc3(version, 0, false), null));
            assertTrue(e.getMessage().contains("Unbekannte moc3-Version"), e.getMessage());
        }
        assertThrows(IllegalArgumentException.class,
                () -> AssetImporter.execute(new Moc3Importer(), AssetGuid.newGuid(), moc3(7, 0, false),
                        ImportSettings.EMPTY));
        IllegalArgumentException json = assertThrows(IllegalArgumentException.class,
                () -> Moc3Importer.extract("{\"Version\":2,\"FileReferences\":{\"Moc\":\"a.moc3\"}}"
                        .getBytes(StandardCharsets.UTF_8), n -> moc3(3, 0, false)));
        assertTrue(json.getMessage().contains("Version 2"));
    }

    @Test
    void corruptedAndForeignFilesAreRejected() {
        byte[] moc = moc3(3, 0, false);
        byte[] truncated = new byte[0x800];
        System.arraycopy(moc, 0, truncated, 0, truncated.length);
        assertThrows(IllegalArgumentException.class, () -> Moc3Importer.extract(truncated, null));
        byte[] badMagic = moc.clone();
        badMagic[0] = 'X';
        assertThrows(IllegalArgumentException.class, () -> Moc3Importer.extract(badMagic, null));
        assertThrows(IllegalArgumentException.class, () -> Moc3Importer.extract(new byte[10], null));
        assertThrows(IllegalArgumentException.class, () -> Moc3Importer.extract(
                "{\"Version\":3,\"FileReferences\":{}}".getBytes(StandardCharsets.UTF_8), null));
        assertThrows(IllegalArgumentException.class, () -> Moc3Importer.extract(
                MODEL3.getBytes(StandardCharsets.UTF_8), n -> null));
    }

    @Test
    void importIsDeterministic() {
        byte[] moc = moc3(4, 0, false);
        List<byte[]> runs = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            runs.add(AssetImporter.execute(new Moc3Importer(), AssetGuid.newGuid(), moc, ImportSettings.EMPTY)
                    .artifact(Moc3Importer.ARTIFACT));
        }
        assertArrayEquals(runs.get(0), runs.get(1));
    }
}
