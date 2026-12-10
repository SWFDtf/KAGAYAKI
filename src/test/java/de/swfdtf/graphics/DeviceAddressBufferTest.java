package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4649} (headless Teil): Vertex-, Instanz- und Materialdaten werden ausschließlich über 64-Bit-Zeiger
 * gelesen; die Pulling-Pipeline hat 0 Vertex-Input-Bindings; die gelesenen Daten sind bitgleich zum Attributpfad. Der
 * pixelgleiche Vergleich der Zeichnung läuft auf echter GPU in {@code GlVertexPullingGpuTest}.
 */
class DeviceAddressBufferTest {

    private static Set<VulkanFeature> features() {
        Set<VulkanFeature> f = EnumSet.copyOf(VulkanDevice.DEFAULT_FEATURES);
        f.add(VulkanFeature.BUFFER_DEVICE_ADDRESS);
        return f;
    }

    private static float[] cubeVertices() {
        float[] v = new float[24 * VertexPulling.VERTEX_FLOATS];
        for (int i = 0; i < v.length; i++) {
            v[i] = (float) Math.sin(i * 0.37) * (1 + i % 5);
        }
        return v;
    }

    @Test
    void shaderStyleFetchOverSixtyFourBitPointersMatchesSourceData() {
        try (VulkanDevice device = VulkanDevice.create(HeadlessVulkanDriver.lavapipe(), "bda", features(), false)) {
            DeviceAddressSpace space = new DeviceAddressSpace(device);
            float[] vertices = cubeVertices();
            float[] materials = {1f, 0.5f, 0.25f, 1f, 0.1f, 0.2f, 0.3f, 1f};
            int instances = 3;
            DeviceAddressBuffer vb = space.allocate(vertices.length * 4);
            DeviceAddressBuffer ib = space.allocate(instances * VertexPulling.INSTANCE_FLOATS * 4);
            DeviceAddressBuffer mb = space.allocate(materials.length * 4);
            vb.putFloats(0, vertices);
            mb.putFloats(0, materials);
            for (int i = 0; i < instances; i++) {
                float[] inst = new float[VertexPulling.INSTANCE_FLOATS];
                inst[16] = i % 2;
                ib.putFloats(i * VertexPulling.INSTANCE_FLOATS * 4, inst);
            }
            assertTrue(vb.address() > 0xFFFF_FFFFL, "Adressen sind echte 64-Bit-Werte");
            assertNotEquals(vb.address(), ib.address());

            VertexPulling.PointerBlock block = new VertexPulling.PointerBlock(vb.address(), ib.address(),
                    mb.address());
            byte[] pushConstants = block.toBytes();
            assertEquals(VertexPulling.POINTER_BLOCK_BYTES, pushConstants.length);
            VertexPulling.PointerBlock decoded = VertexPulling.PointerBlock.fromBytes(pushConstants);
            assertEquals(block, decoded);

            for (int v = 0; v < 24; v++) {
                float[] fetched = VertexPulling.fetchVertex(space, decoded, v);
                float[] expected = new float[VertexPulling.VERTEX_FLOATS];
                System.arraycopy(vertices, v * VertexPulling.VERTEX_FLOATS, expected, 0, expected.length);
                assertArrayEquals(expected, fetched, 0f, "Vertex " + v);
            }
            for (int i = 0; i < instances; i++) {
                float[] expected = i % 2 == 0 ? new float[] {1f, 0.5f, 0.25f, 1f} : new float[] {0.1f, 0.2f, 0.3f, 1f};
                assertArrayEquals(expected, VertexPulling.fetchMaterial(space, decoded, i), 0f);
            }
            assertEquals(0, VertexPulling.VERTEX_INPUT_BINDING_COUNT, "kein Vertex-Input-Binding");
            assertTrue(VertexPulling.VULKAN_GLSL.contains("buffer_reference"));
            assertEquals(3, space.liveBufferCount());
        }
    }

    @Test
    void invalidAddressesAreRejectedAndFreedBuffersVanish() {
        try (VulkanDevice device = VulkanDevice.create(HeadlessVulkanDriver.lavapipe(), "bda", features(), false)) {
            DeviceAddressSpace space = new DeviceAddressSpace(device);
            DeviceAddressBuffer b = space.allocate(64);
            assertEquals(0f, space.loadFloat(b.address() + 60));
            assertThrows(IllegalArgumentException.class, () -> space.loadFloat(b.address() + 64));
            assertThrows(IllegalArgumentException.class, () -> space.loadInt(DeviceAddressSpace.BASE_ADDRESS - 4));
            space.free(b);
            assertThrows(IllegalArgumentException.class, () -> space.loadFloat(b.address()));
        }
    }

    @Test
    void requiresTheBufferDeviceAddressFeature() {
        try (VulkanDevice device = VulkanDevice.create(HeadlessVulkanDriver.lavapipe(), "bda",
                VulkanDevice.DEFAULT_FEATURES, false)) {
            assertThrows(IllegalStateException.class, () -> new DeviceAddressSpace(device));
        }
    }
}
