package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4646}: 100 % der Images, Buffer und Pipelines tragen einen Debugnamen und die Pass-Hierarchie ist
 * korrekt verschachtelt. Belegt gegen die headless {@link SimulatedDebugUtils} (kein echter RenderDoc-Capture).
 */
class VkObjectNamerTest {

    private static final VulkanObjectType[] RESOURCES = {
        VulkanObjectType.IMAGE, VulkanObjectType.BUFFER, VulkanObjectType.PIPELINE};

    @Test
    void allImagesBuffersAndPipelinesAreNamed() {
        HeadlessVulkanDriver driver = HeadlessVulkanDriver.lavapipe();
        try (VulkanDevice device = VulkanDevice.create(driver, "namer", VulkanDevice.DEFAULT_FEATURES, false)) {
            SimulatedDebugUtils utils = new SimulatedDebugUtils();
            VkObjectNamer namer = new VkObjectNamer(device, utils);
            long albedo = namer.create(VulkanObjectType.IMAGE, "gbuffer_albedo");
            long anonymous = namer.create(VulkanObjectType.IMAGE, null);
            long vertices = namer.create(VulkanObjectType.BUFFER, "mesh_vertices");
            long pipeline = namer.create(VulkanObjectType.PIPELINE, "pbr_opaque");
            for (int i = 0; i < 50; i++) {
                namer.create(VulkanObjectType.BUFFER, "staging_" + i);
                namer.create(VulkanObjectType.IMAGE, "");
            }
            assertEquals("IMAGE:gbuffer_albedo", utils.nameOf(albedo));
            assertEquals("IMAGE:image_1", utils.nameOf(anonymous));
            assertEquals("BUFFER:mesh_vertices", utils.nameOf(vertices));
            assertEquals("PIPELINE:pbr_opaque", utils.nameOf(pipeline));
            assertEquals(1.0, namer.coverage(driver::liveCount, RESOURCES), 0.0, "100 % benannt");
            assertEquals(driver.liveCount(VulkanObjectType.IMAGE), namer.namedCount(VulkanObjectType.IMAGE));
            assertEquals(driver.liveCount(VulkanObjectType.BUFFER), namer.namedCount(VulkanObjectType.BUFFER));
            assertEquals(driver.liveCount(VulkanObjectType.PIPELINE), namer.namedCount(VulkanObjectType.PIPELINE));
            assertEquals(104, utils.namedObjectCount());

            namer.destroy(albedo);
            assertEquals(1.0, namer.coverage(driver::liveCount, RESOURCES), 0.0);

            // Negativkontrolle: ein am Namer vorbei erzeugtes Objekt senkt die Abdeckung
            device.createObject(VulkanObjectType.BUFFER);
            assertTrue(namer.coverage(driver::liveCount, RESOURCES) < 1.0);
        }
    }

    @Test
    void renderGraphPassesProduceNestedBalancedLabels() {
        HeadlessVulkanDriver driver = HeadlessVulkanDriver.lavapipe();
        try (VulkanDevice device = VulkanDevice.create(driver, "namer", VulkanDevice.DEFAULT_FEATURES, false)) {
            SimulatedDebugUtils utils = new SimulatedDebugUtils();
            VkObjectNamer namer = new VkObjectNamer(device, utils);
            FrameGraph3D graph = new FrameGraph3D();
            FrameGraph2D.ResourceHandle depth = graph.createDepthTarget("depth", 64, 64, GpuTextureFormat.DEPTH32F);
            FrameGraph2D.ResourceHandle color = graph.createColorTarget("color", 64, 64, GpuTextureFormat.RGBA8);
            graph.addPass("Shadow", FrameGraph3D.PassKind.SHADOW, namer.labeled(ctx -> {
                try (VkObjectNamer.Scope c0 = namer.scope("Cascade0")) {
                    assertNotNull(c0);
                    assertEquals(3, namer.openDepth(), "Frame, Shadow und Cascade0 sind offen");
                }
                try (VkObjectNamer.Scope c1 = namer.scope("Cascade1")) {
                    assertNotNull(c1);
                }
            })).writes(depth);
            graph.addPass("Lighting", FrameGraph3D.PassKind.LIGHTING, namer.labeled(ctx -> {
                try (VkObjectNamer.Scope s = namer.scope("Clustered")) {
                    assertNotNull(s);
                }
            })).reads(depth).writes(color).sideEffect();
            try (VkObjectNamer.Scope frame = namer.scope("Frame")) {
                assertNotNull(frame);
                graph.compile(Set.of(GpuTextureFormat.DEPTH32F, GpuTextureFormat.RGBA8)).execute();
            }
            assertTrue(utils.isBalanced());
            assertEquals(0, namer.openDepth());
            List<SimulatedDebugUtils.LabelNode> roots = utils.roots();
            assertEquals(1, roots.size());
            assertEquals("Frame(Shadow(Cascade0,Cascade1),Lighting(Clustered))", roots.get(0).shape());
        }
    }
}
