package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpineJsonImporterTest {

    private static final String ATLAS = """
            hero.png
            size: 128,64
            format: RGBA8888
            filter: Linear,Linear
            repeat: none
            head
              rotate: false
              xy: 2, 2
              size: 40, 40
              orig: 40, 40
              offset: 0, 0
              index: -1
            body
              rotate: false
              xy: 44, 2
              size: 30, 60
            """;

    private static final String SKELETON = """
            {"bones":[
              {"name":"root","x":10,"y":20,"rotation":90},
              {"name":"arm","parent":"root","x":5,"y":0,"rotation":0}
            ]}
            """;

    @Test
    void atlasRegionsKeepPageAndBounds() {
        SpineJsonImporter.Atlas atlas = SpineJsonImporter.parseAtlas(ATLAS);
        assertEquals(2, atlas.regions().size());
        SpineJsonImporter.Region head = atlas.regions().get(0);
        assertEquals("head", head.name());
        assertEquals("hero.png", head.page());
        assertEquals(new SpineJsonImporter.Region("head", "hero.png", 2, 2, 40, 40), head);
        assertEquals(new SpineJsonImporter.Region("body", "hero.png", 44, 2, 30, 60), atlas.regions().get(1));
    }

    @Test
    void childBoneWorldTransformComposesParentRotationAndOffset() {
        SpineJsonImporter.Skeleton skeleton = SpineJsonImporter.parseSkeleton(SKELETON);
        assertEquals(2, skeleton.bones().size());
        SkinnedMesh2D.Rigid2D root = skeleton.bones().get(0).world();
        assertEquals(Math.PI / 2, root.angle(), 1e-9);
        assertEquals(10.0, root.tx(), 1e-9);
        assertEquals(20.0, root.ty(), 1e-9);
        SkinnedMesh2D.Rigid2D arm = skeleton.bones().get(1).world();
        assertEquals(Math.PI / 2, arm.angle(), 1e-9);
        assertEquals(10.0, arm.tx(), 1e-9);
        assertEquals(25.0, arm.ty(), 1e-9);
        assertEquals(2, skeleton.bindPose().length);
    }

    @Test
    void unknownParentAndMissingBonesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> SpineJsonImporter.parseSkeleton(
                "{\"bones\":[{\"name\":\"a\",\"parent\":\"nope\"}]}"));
        assertThrows(IllegalArgumentException.class, () -> SpineJsonImporter.parseSkeleton("{}"));
    }
}
