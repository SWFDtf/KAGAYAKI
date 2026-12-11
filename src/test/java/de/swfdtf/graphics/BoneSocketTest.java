package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4850}: das angehängte Objekt folgt der Hand ohne Frame-Verzögerung. */
class BoneSocketTest {

    private final SkeletonAsset skeleton = HumanoidFixture.skeleton();

    @Test
    void attachedObjectFollowsHandInTheSameFrame() {
        ClipAsset swing = HumanoidFixture.clip(skeleton, 60, 60f, (t, pose) -> HumanoidFixture.rotate(skeleton, pose,
                "upperArmR", new Quaternionf().rotationX(-2f * t)));
        BoneSocket weapon = new BoneSocket("weapon", "handR", new Matrix4f().translation(0f, -0.05f, 0.02f));
        BoneSocket muzzle = weapon.child("muzzle", new Matrix4f().translation(0f, 0f, 0.6f));
        BoneSocket.Rig rig = new BoneSocket.Rig(skeleton);
        rig.add(weapon);
        rig.add(muzzle);
        Matrix4f object = new Matrix4f();
        Matrix4f vfx = new Matrix4f();
        rig.attach("weapon", object::set);
        rig.attach("muzzle", vfx::set);

        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        float[] model = new float[skeleton.boneCount() * 16];
        Matrix4f previous = null;
        for (int frame = 0; frame < 60; frame++) {
            Matrix4f character = new Matrix4f().translation(frame * 0.02f, 0f, 0f);
            swing.sample(frame / 60f, pose, 0);
            rig.update(pose, 0, character);

            skeleton.computeModelMatrices(pose, 0, model);
            Matrix4f hand = new Matrix4f(character)
                    .mul(new Matrix4f().set(model, skeleton.indexOf("handR") * 16));
            Matrix4f expected = new Matrix4f(hand).translate(0f, -0.05f, 0.02f);
            assertTrue(object.equals(expected, 1e-5f), "Frame " + frame);
            assertTrue(vfx.equals(new Matrix4f(expected).translate(0f, 0f, 0.6f), 1e-5f), "VFX Frame " + frame);
            if (previous != null) {
                assertFalse(object.equals(previous, 1e-3f), "Objekt zeigt den Vorframe " + frame);
            }
            previous = expected;
        }
    }

    @Test
    void detachStopsUpdatesAndInvalidInputIsRejected() {
        BoneSocket.Rig rig = new BoneSocket.Rig(skeleton);
        rig.add(new BoneSocket("hat", "head", new Matrix4f().translation(0f, 0.1f, 0f)));
        Vector3f hat = new Vector3f();
        Consumer<Matrix4f> target = m -> m.getTranslation(hat);
        rig.attach("hat", target);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        rig.update(pose, 0, new Matrix4f());
        assertEquals(HumanoidFixture.position(skeleton, pose, "head").y + 0.1f, hat.y, 1e-6f);
        assertTrue(rig.detach("hat", target));
        rig.update(pose, 0, new Matrix4f().translation(5f, 0f, 0f));
        assertEquals(0f, hat.x, 1e-6f);
        assertEquals(5f, rig.worldMatrix("hat").getTranslation(new Vector3f()).x, 1e-6f);
        assertThrows(IllegalArgumentException.class, () -> rig.worldMatrix("nix"));
        assertThrows(IllegalArgumentException.class,
                () -> rig.add(new BoneSocket("hat", "head", new Matrix4f())));
        assertThrows(IllegalArgumentException.class,
                () -> rig.add(new BoneSocket("x", "tail", new Matrix4f())));
    }
}
