package de.swfdtf.graphics;

import de.swfdtf.graphics.MaterialDomain.BlendMode;
import de.swfdtf.graphics.MaterialDomain.MaterialDescriptor;
import de.swfdtf.graphics.MaterialDomain.QueueRouter;
import de.swfdtf.graphics.MaterialDomain.RenderQueue;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4676}: {@link MaterialDomain} ordnet Post-Process-Materialien automatisch dem
 * Post-Stack und Decal-Materialien dem Decal-Pass zu, validiert Blend-Modi und liefert je Domäne den Master-Knoten.
 */
class MaterialDomainTest {

    @Test
    void postProcessMaterialRoutesToPostStackAndDecalMaterialRoutesToDecalPass() {
        MaterialDescriptor postMat = new MaterialDescriptor(
                "vignette_bloom", MaterialDomain.POST_PROCESS, BlendMode.OPAQUE);
        MaterialDescriptor decalMat = new MaterialDescriptor(
                "wall_scorch_decal", MaterialDomain.DECAL, BlendMode.TRANSLUCENT);
        MaterialDescriptor surfaceOpaque = new MaterialDescriptor(
                "brick_wall", MaterialDomain.SURFACE, BlendMode.OPAQUE);
        MaterialDescriptor surfaceMasked = new MaterialDescriptor(
                "foliage_leaf", MaterialDomain.SURFACE, BlendMode.MASKED);
        MaterialDescriptor surfaceGlass = new MaterialDescriptor(
                "window_glass", MaterialDomain.SURFACE, BlendMode.TRANSLUCENT);
        MaterialDescriptor unlitAdditive = new MaterialDescriptor(
                "magic_glow", MaterialDomain.UNLIT, BlendMode.ADDITIVE);
        MaterialDescriptor spriteMat = new MaterialDescriptor(
                "hero_sprite", MaterialDomain.SPRITE, BlendMode.PREMULTIPLIED_ALPHA);
        MaterialDescriptor uiMat = new MaterialDescriptor(
                "dialog_box", MaterialDomain.UI, BlendMode.PREMULTIPLIED_ALPHA);

        QueueRouter router = new QueueRouter(List.of(
                postMat, decalMat, surfaceOpaque, surfaceMasked, surfaceGlass, unlitAdditive, spriteMat, uiMat));

        assertEquals(RenderQueue.POST_STACK, router.queueOf("vignette_bloom"));
        assertEquals(List.of(postMat), router.materialsIn(RenderQueue.POST_STACK));

        assertEquals(RenderQueue.DECAL_PASS, router.queueOf("wall_scorch_decal"));
        assertEquals(List.of(decalMat), router.materialsIn(RenderQueue.DECAL_PASS));

        assertEquals(RenderQueue.OPAQUE_GEOMETRY, router.queueOf("brick_wall"));
        assertEquals(RenderQueue.ALPHA_TEST, router.queueOf("foliage_leaf"));
        assertEquals(RenderQueue.TRANSPARENT_GEOMETRY, router.queueOf("window_glass"));
        assertEquals(RenderQueue.TRANSPARENT_GEOMETRY, router.queueOf("magic_glow"));
        assertEquals(RenderQueue.SPRITE_LAYER, router.queueOf("hero_sprite"));
        assertEquals(RenderQueue.UI_OVERLAY, router.queueOf("dialog_box"));

        List<RenderQueue> order = router.activeQueuesInOrder();
        assertTrue(order.indexOf(RenderQueue.OPAQUE_GEOMETRY) < order.indexOf(RenderQueue.DECAL_PASS));
        assertTrue(order.indexOf(RenderQueue.DECAL_PASS) < order.indexOf(RenderQueue.TRANSPARENT_GEOMETRY));
        assertTrue(order.indexOf(RenderQueue.TRANSPARENT_GEOMETRY) < order.indexOf(RenderQueue.POST_STACK));
        assertTrue(order.indexOf(RenderQueue.POST_STACK) < order.indexOf(RenderQueue.UI_OVERLAY));
    }

    @Test
    void everyDomainDefinesMasterNodeAndRejectsUnsupportedBlendModes() {
        for (MaterialDomain domain : MaterialDomain.values()) {
            MaterialDomain.MasterNodeSpec master = domain.masterNode();
            assertEquals(domain, master.domain());
            assertTrue(master.nodeKind().startsWith("master_"));
            assertFalse(master.inputs().isEmpty());
            assertFalse(domain.supportedBlendModes().isEmpty());
        }

        // Decals schreiben keinen Tiefenpuffer und erlauben kein OPAQUE.
        assertFalse(MaterialDomain.DECAL.supportsBlendMode(BlendMode.OPAQUE));
        assertThrows(IllegalArgumentException.class,
                () -> new MaterialDescriptor("bad_decal", MaterialDomain.DECAL, BlendMode.OPAQUE));
        assertFalse(MaterialDomain.DECAL.writesDepth(BlendMode.TRANSLUCENT));
        assertFalse(MaterialDomain.POST_PROCESS.writesDepth(BlendMode.OPAQUE));
        assertTrue(MaterialDomain.SURFACE.writesDepth(BlendMode.OPAQUE));
        assertFalse(MaterialDomain.SURFACE.writesDepth(BlendMode.TRANSLUCENT));
    }
}
