package de.swfdtf.web;

import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.math.Transform2D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Figuren und Bewegungszustand für den {@link WebSaveCodec}. Wie am Desktop fehlen {@code on_interact},
 * {@code attract} und {@code collider}: Der Motion-Snapshot der Engine enthält sie nicht.
 */
final class WebStageCodec {

    private final Map<String, SceneController.StageEntry> sprites = new LinkedHashMap<>();
    private final List<ObjectMotionController.SavedWasdBinding> wasd = new ArrayList<>();
    private final List<ObjectMotionController.SavedPhysicsBody> physics = new ArrayList<>();
    private final List<ObjectMotionController.SavedCollisionTrigger> collisions = new ArrayList<>();
    private final List<ObjectMotionController.SavedOverlapTrigger> overlaps = new ArrayList<>();
    private final List<ObjectMotionController.SavedSolidPlatform> platforms = new ArrayList<>();
    private final List<ObjectMotionController.SavedTriggerZone> zones = new ArrayList<>();
    private final List<ObjectMotionController.SavedCollisionMask> masks = new ArrayList<>();
    private final List<ObjectMotionController.SavedHitbox> hitboxes = new ArrayList<>();
    private final List<ObjectMotionController.SavedFollow> follows = new ArrayList<>();
    private String cameraTag;
    private float cameraSmooth;
    private float cameraX;
    private float cameraY;
    private String backgroundTag;
    private String backgroundPath;
    private Transform2D backgroundTransform = new Transform2D();

    static void write(StringBuilder out, SceneController.StageSnapshot stage) {
        if (stage == null) {
            return;
        }
        if (stage.backgroundTag() != null) {
            Transform2D transform = stage.backgroundTransform();
            WebSaveCodec.line(out, "stage", stage.backgroundTag(), stage.backgroundAssetPath(),
                    String.valueOf(transform.getXpos()), String.valueOf(transform.getYpos()));
        }
        stage.activeSprites().forEach((key, entry) -> {
            Transform2D t = entry.transform();
            List<Object> fields = new ArrayList<>(Arrays.asList(key, entry.tag(), entry.positionName(),
                    entry.assetPath(), String.join(" ", entry.attributes())));
            fields.addAll(List.of(t.getXpos(), t.getYpos(), t.getXanchor(), t.getYanchor(), t.getXalign(),
                    t.getYalign(), t.getZoom(), t.getXzoom(), t.getYzoom(), t.getRotate(), t.getAlpha()));
            row(out, "sprite", fields);
        });
        ObjectMotionController.MotionSnapshot motion = stage.motionSnapshot();
        if (motion == null) {
            return;
        }
        motion.wasdBindings().forEach(w -> row(out, "wasd", List.of(w.tag(), w.speedPxPerSec(), w.minX(), w.minY(),
                w.maxX(), w.maxY(), w.hasBounds(), w.normalizeDiagonal(), w.friction(), w.acceleration())));
        motion.physicsBodies().forEach(p -> row(out, "body", List.of(p.tag(), p.gravityPxPerSec2(),
                p.jumpForcePxPerSec(), p.groundY(), p.velocityY(), p.grounded())));
        motion.collisionTriggers().forEach(c -> row(out, "collide",
                List.of(c.tagA(), c.tagB(), c.targetLabel(), c.wasOverlapping())));
        motion.overlapTriggers().forEach(o -> row(out, "overlap",
                List.of(o.tagA(), o.tagB(), o.phase(), o.targetLabel(), o.wasOverlapping())));
        motion.solidPlatforms().forEach(p -> row(out, "solid", List.of(p.tag(), p.oneWay())));
        motion.triggerZones().forEach(z -> row(out, "zone", List.of(z.zoneId(), z.x(), z.y(), z.width(), z.height(),
                z.callAction(), z.targetLabel(), z.wasInside())));
        motion.collisionMasks().forEach(m -> row(out, "mask",
                List.of(m.tag(), m.layer(), String.join(" ", m.collidesWith()))));
        motion.hitboxes().forEach(h -> row(out, "hitbox", List.of(h.tag(), h.shape(), h.param1(), h.param2())));
        motion.follows().forEach(f -> row(out, "follow", List.of(f.tag(), f.targetTag(), f.speedPxPerSec(),
                f.stopRadius(), f.resumeRadius(), f.moving())));
        if (motion.cameraFollowTag() != null) {
            row(out, "camera", List.of(motion.cameraFollowTag(), motion.cameraSmooth(), motion.cameraOffsetX(),
                    motion.cameraOffsetY()));
        }
    }

    private static void row(StringBuilder out, String kind, List<?> fields) {
        WebSaveCodec.line(out, kind, fields.stream().map(v -> v == null ? "" : String.valueOf(v))
                .toArray(String[]::new));
    }

    /** Liest eine Zeile; {@code false}, wenn sie nicht zur Bühne gehört. */
    boolean read(String[] f) {
        switch (f[0]) {
            case "stage" -> {
                backgroundTag = f[1];
                backgroundPath = f[2].isEmpty() ? null : f[2];
                if (f.length > 4) {
                    backgroundTransform = new Transform2D().setXpos(num(f[3])).setYpos(num(f[4]));
                }
            }
            case "sprite" -> {
                Transform2D t = new Transform2D().setXpos(num(f[6])).setYpos(num(f[7])).setXanchor(num(f[8]))
                        .setYanchor(num(f[9])).setXalign(num(f[10])).setYalign(num(f[11])).setZoom(num(f[12]))
                        .setXzoom(num(f[13])).setYzoom(num(f[14])).setRotate(num(f[15])).setAlpha(num(f[16]));
                sprites.put(f[1], new SceneController.StageEntry(f[2], words(f[5]), f[3].isEmpty() ? null : f[3],
                        f[4].isEmpty() ? null : f[4], t));
            }
            case "wasd" -> wasd.add(new ObjectMotionController.SavedWasdBinding(f[1], num(f[2]), num(f[3]),
                    num(f[4]), num(f[5]), num(f[6]), flag(f[7]), flag(f[8]), num(f[9]), num(f[10]), 0, 0));
            case "body" -> physics.add(new ObjectMotionController.SavedPhysicsBody(f[1], num(f[2]), num(f[3]),
                    num(f[4]), num(f[5]), flag(f[6]), 0, 0));
            case "collide" -> collisions.add(new ObjectMotionController.SavedCollisionTrigger(f[1], f[2], f[3],
                    flag(f[4])));
            case "overlap" -> overlaps.add(new ObjectMotionController.SavedOverlapTrigger(f[1], f[2], f[3], f[4],
                    flag(f[5])));
            case "solid" -> platforms.add(new ObjectMotionController.SavedSolidPlatform(f[1], flag(f[2])));
            case "zone" -> zones.add(new ObjectMotionController.SavedTriggerZone(f[1], num(f[2]), num(f[3]),
                    num(f[4]), num(f[5]), flag(f[6]), f[7], flag(f[8])));
            case "mask" -> masks.add(new ObjectMotionController.SavedCollisionMask(f[1], f[2], words(f[3])));
            case "hitbox" -> hitboxes.add(new ObjectMotionController.SavedHitbox(f[1], f[2], num(f[3]), num(f[4])));
            case "follow" -> follows.add(new ObjectMotionController.SavedFollow(f[1], f[2], num(f[3]), num(f[4]),
                    num(f[5]), flag(f[6])));
            case "camera" -> {
                cameraTag = f[1];
                cameraSmooth = num(f[2]);
                cameraX = num(f[3]);
                cameraY = num(f[4]);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    SceneController.StageSnapshot snapshot() {
        if (backgroundTag == null && sprites.isEmpty()) {
            return null;
        }
        return new SceneController.StageSnapshot(backgroundTag, backgroundPath, backgroundTransform, sprites,
                new ObjectMotionController.MotionSnapshot(wasd, physics, collisions, overlaps, platforms, zones,
                        masks, hitboxes, follows, cameraTag, cameraSmooth, cameraX, cameraY));
    }

    private static float num(String text) {
        return Float.parseFloat(text);
    }

    private static boolean flag(String text) {
        return Boolean.parseBoolean(text);
    }

    private static List<String> words(String text) {
        return text.isEmpty() ? List.of() : List.of(text.split(" "));
    }
}
