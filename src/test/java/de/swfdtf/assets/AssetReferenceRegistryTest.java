package de.swfdtf.assets;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AssetReferenceRegistry} ({@code #5689}). */
class AssetReferenceRegistryTest {

    /** Akzeptanz: Weiche Referenz auf ein Bonus-Video lädt dieses nicht beim Szenenstart. */
    @Test
    void softReferenceToBonusVideoIsNotLoadedAtSceneStart() {
        AssetGuid scene = AssetGuid.newGuid();
        AssetGuid bg = AssetGuid.newGuid();
        AssetGuid bgm = AssetGuid.newGuid();
        AssetGuid bonusVideo = AssetGuid.newGuid();
        AssetGuid bonusThumb = AssetGuid.newGuid();

        AssetReferenceRegistry registry = new AssetReferenceRegistry();
        registry.addHard(scene, bg);
        registry.addHard(bg, bgm);
        registry.addSoft(scene, bonusVideo);
        registry.addHard(bonusVideo, bonusThumb);

        List<AssetGuid> loadedAtStart = new ArrayList<>();
        Set<AssetGuid> eager = registry.loadScene(scene, loadedAtStart::add);

        assertEquals(Set.of(scene, bg, bgm), eager);
        assertEquals(List.of(scene, bg, bgm), loadedAtStart);
        assertFalse(loadedAtStart.contains(bonusVideo));
        assertFalse(loadedAtStart.contains(bonusThumb));

        List<AssetGuid> loadedOnDemand = new ArrayList<>();
        registry.loadSoft(bonusVideo, loadedOnDemand::add);
        assertTrue(loadedOnDemand.contains(bonusVideo));
        assertTrue(loadedOnDemand.contains(bonusThumb));
    }
}
