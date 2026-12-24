package de.swfdtf.graphics;

import de.swfdtf.testutil.GlbModels;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft, dass die von {@link GlbModels} erzeugten GLB-Dateien mit {@link GltfImporter} geladen werden.
 */
class GlbModelsImportTest {

    private static final float EPSILON = 1e-6f;

    @TempDir
    Path dir;

    private GltfModel load(String name, byte[] glb) throws IOException {
        Path file = dir.resolve(name);
        Files.write(file, glb);
        return GltfImporter.load(file);
    }

    @Test
    void texturedCubeImportsGeometryMaterialAndImage() throws IOException {
        GltfModel model = load("cube.glb", GlbModels.texturedCube());

        assertEquals(1, model.meshes().size());
        GltfModel.Primitive primitive = model.meshes().get(0).primitives().get(0);
        assertEquals(24, primitive.attributes().get("POSITION").count());
        assertEquals(24, primitive.attributes().get("NORMAL").count());
        assertEquals(24, primitive.attributes().get("TEXCOORD_0").count());
        assertEquals(36, primitive.indices().count());

        assertEquals(1, model.materials().size());
        GltfModel.Material material = model.materials().get(0);
        assertArrayEquals(new float[] {0.8f, 0.4f, 0.2f, 1f}, material.baseColor(), EPSILON);
        assertEquals(0, material.baseColorImage());

        assertEquals(1, model.images().size());
        assertTrue(model.images().get(0).data().remaining() > 0);
        assertEquals(1, model.nodes().size());
    }

    @Test
    void tableImportsPlateAndLegsAsTranslatedNodes() throws IOException {
        GltfModel model = load("table.glb", GlbModels.table());

        assertEquals(1, model.meshes().size());
        GltfModel.Primitive primitive = model.meshes().get(0).primitives().get(0);
        assertEquals(24, primitive.attributes().get("POSITION").count());
        assertEquals(36, primitive.indices().count());

        assertEquals(1, model.materials().size());
        assertEquals(0, model.images().size());

        assertEquals(6, model.nodes().size());
        assertArrayEquals(new int[] {0}, model.rootNodes());
        assertArrayEquals(new int[] {1, 2, 3, 4, 5}, model.nodes().get(0).children());

        float[] top = model.nodes().get(1).trs();
        assertArrayEquals(new float[] {0f, 0.75f, 0f}, slice(top, 0), EPSILON);

        float[][] legs = {
            {-0.55f, 0.375f, -0.35f},
            {0.55f, 0.375f, -0.35f},
            {-0.55f, 0.375f, 0.35f},
            {0.55f, 0.375f, 0.35f},
        };
        for (int i = 0; i < legs.length; i++) {
            float[] leg = model.nodes().get(i + 2).trs();
            assertArrayEquals(legs[i], slice(leg, 0), EPSILON, "leg " + i);
            assertEquals(0, model.nodes().get(i + 2).mesh());
        }
    }

    private static float[] slice(float[] trs, int from) {
        return new float[] {trs[from], trs[from + 1], trs[from + 2]};
    }
}
