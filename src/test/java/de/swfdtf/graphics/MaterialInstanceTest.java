package de.swfdtf.graphics;

import de.swfdtf.graphics.MaterialInstance.Param;
import de.swfdtf.graphics.MaterialInstance.ParamKind;
import de.swfdtf.graphics.MaterialInstance.Store;
import de.swfdtf.graphics.MaterialInstance.Template;
import de.swfdtf.graphics.ShaderGraphCompiler.Graph;
import de.swfdtf.graphics.ShaderGraphCompiler.Type;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4638}: 10 000 Instanzen eines Templates kosten genau eine Pipeline und einen SSBO-Upload pro
 * geänderter Instanz. Die Uploads laufen über eine zählende {@link MaterialInstance.Sink}; echte Puffer-Uploads
 * prüft {@code de.swfdtf.gpu.MaterialInstanceGpuTest}.
 */
class MaterialInstanceTest {

    private static Template pbrTemplate() {
        return new Template("pbr", ShaderGraphCompiler.compile(ShaderGraphCompiler.pbrStandardGraph()), List.of(
                new Param("metallic", ParamKind.FLOAT, new float[]{0.0f}),
                new Param("roughness", ParamKind.FLOAT, new float[]{0.5f}),
                new Param("tint", ParamKind.COLOR, new float[]{1, 1, 1, 1}),
                new Param("uvScale", ParamKind.VEC2, new float[]{1, 1}),
                new Param("baseColor", ParamKind.TEXTURE, new float[]{0})));
    }

    /** Zählender Sink, der zugleich ein „GPU“-Spiegel des SSBO führt. */
    private static final class Counting implements MaterialInstance.Sink {
        final ByteBuffer gpu = ByteBuffer.allocate(64 * 20_000);
        final List<Long> offsets = new ArrayList<>();

        @Override
        public void upload(long byteOffset, ByteBuffer data) {
            offsets.add(byteOffset);
            gpu.duplicate().position((int) byteOffset).put(data);
        }
    }

    @Test
    void tenThousandInstancesCostOnePipelineAndOneUploadPerChangedInstance() {
        Counting sink = new Counting();
        Store store = new Store(20_000, 64, sink);
        Template pbr = pbrTemplate();
        int pipeline = store.register(pbr);
        List<MaterialInstance> all = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            all.add(store.instantiate(pbr));
        }
        assertEquals(1, store.pipelineCount());
        // Nur der gemeinsame Standard-Datensatz des Templates wird hochgeladen, nicht einer je Instanz.
        assertEquals(1, store.flush());
        assertEquals(1, store.uploadCount());
        Set<Integer> shared = new HashSet<>();
        all.forEach(m -> {
            assertEquals(pipeline, m.pipelineId());
            shared.add(m.recordIndex());
        });
        assertEquals(1, shared.size(), "ungeänderte Instanzen teilen den Standard-Datensatz");

        // 250 Instanzen mit mehreren Overrides (auch mehrfach geändert): genau ein Upload je geänderter Instanz
        for (int i = 0; i < 250; i++) {
            MaterialInstance m = all.get(i * 37);
            m.set("metallic", 1.0f).set("roughness", 0.1f + i / 1000f).set("tint", 1, 0, 0, 1);
            m.setTexture("baseColor", 100 + i);
            m.set("metallic", 0.25f);
        }
        long before = store.uploadCount();
        assertEquals(250, store.flush());
        assertEquals(250, store.uploadCount() - before);
        assertEquals(1, store.pipelineCount(), "Overrides erzeugen keine weitere Pipeline");
        assertEquals(0, store.flush(), "ohne Änderung kein Upload");

        // dieselbe Instanz erneut ändern: wieder genau ein Upload
        all.get(0).set("roughness", 0.9f);
        all.get(0).set("uvScale", 2, 2);
        assertEquals(1, store.flush());
        System.out.printf("[#4638] 10000 Instanzen: %d Pipeline, %d Uploads (1 Template-Standard + 251 Änderungen)%n",
                store.pipelineCount(), store.uploadCount());
        assertEquals(1 + 250 + 1, store.uploadCount());
    }

    @Test
    void changingEveryInstanceUploadsExactlyTenThousandRecords() {
        Counting sink = new Counting();
        Store store = new Store(10_001, 64, sink);
        Template pbr = pbrTemplate();
        store.register(pbr);
        List<MaterialInstance> all = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            all.add(store.instantiate(pbr).set("roughness", i / 10_000f));
        }
        store.flush();
        assertEquals(10_001, store.uploadCount());
        assertEquals(1, store.pipelineCount());
        assertEquals(10_001L * 64, store.uploadedBytes());
    }

    @Test
    void recordHoldsTheOverridesAtTheirStd430LikeOffsetsAndKeepsTheDefaultsOtherwise() {
        Counting sink = new Counting();
        Store store = new Store(8, 64, sink);
        Template pbr = pbrTemplate();
        store.register(pbr);
        // metallic 0, roughness 4, tint 16..32 (vec4, 16-ausgerichtet), uvScale 32..40, baseColor 40
        assertEquals(0, pbr.offsetOf("metallic"));
        assertEquals(4, pbr.offsetOf("roughness"));
        assertEquals(16, pbr.offsetOf("tint"));
        assertEquals(32, pbr.offsetOf("uvScale"));
        assertEquals(40, pbr.offsetOf("baseColor"));
        assertEquals(48, pbr.recordSize());
        MaterialInstance m = store.instantiate(pbr).set("tint", 0.1f, 0.2f, 0.3f, 0.4f).setTexture("baseColor", 77);
        store.flush();
        ByteBuffer r = store.record(m);
        assertEquals(0.0f, r.getFloat(0));
        assertEquals(0.5f, r.getFloat(4), "Standardwert bleibt erhalten");
        assertEquals(0.3f, r.getFloat(24));
        assertEquals(1.0f, r.getFloat(32));
        assertEquals(77, r.getInt(40));
        assertNotEquals(store.instantiate(pbr).recordIndex(), m.recordIndex());
        // „GPU“-Spiegel stimmt nach dem Flush mit dem CPU-Spiegel überein
        for (int i = 0; i < 64; i++) {
            assertEquals(r.get(i), sink.gpu.get(m.recordIndex() * 64 + i));
        }
    }

    @Test
    void templatesWithTheSameShaderSharePipelineAndDifferentShadersGetTheirOwn() {
        Store store = new Store(16, 64, new Counting());
        Template a = pbrTemplate();
        Template b = pbrTemplate();
        assertEquals(store.register(a), store.register(b));
        Graph g = new Graph();
        g.output("o", g.compose(g.uniform("tint", Type.VEC3), g.constant(1.0f)));
        Template unlit = new Template("unlit", ShaderGraphCompiler.compile(g),
                List.of(new Param("tint", ParamKind.VEC3, new float[]{1, 1, 1})));
        assertNotEquals(store.register(a), store.register(unlit));
        assertEquals(2, store.pipelineCount());
    }

    @Test
    void invalidOverridesAndUsageAreRejected() {
        Store store = new Store(4, 64, new Counting());
        Template pbr = pbrTemplate();
        assertThrows(IllegalStateException.class, () -> store.instantiate(pbr));
        store.register(pbr);
        MaterialInstance m = store.instantiate(pbr);
        assertThrows(IllegalArgumentException.class, () -> m.set("nope", 1.0f));
        assertThrows(IllegalArgumentException.class, () -> m.set("tint", 1.0f));
        assertThrows(IllegalArgumentException.class, () -> m.set("baseColor", 1.0f));
        assertThrows(IllegalArgumentException.class, () -> m.setTexture("metallic", 3));
        assertThrows(IllegalArgumentException.class, () -> new Param("x", ParamKind.VEC3, new float[]{1}));
        assertThrows(IllegalArgumentException.class, () -> new Store(4, 16, new Counting()).register(pbr));
        // SSBO voll: 1 Standard-Datensatz + 3 eigene
        for (int i = 0; i < 3; i++) {
            store.instantiate(pbr).set("metallic", 1.0f);
        }
        assertThrows(IllegalStateException.class, () -> store.instantiate(pbr).set("metallic", 1.0f));
        assertTrue(store.uploadCount() == 0);
    }
}
