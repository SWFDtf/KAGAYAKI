package de.swfdtf.world;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * NavMesh-Off-Mesh-Links ({@code #4436}).
 */
class NavMeshOffMeshLinkTest {

    /** Zwei 20×100-m-Plattformen, getrennt durch einen 4 m breiten Graben, verbunden über einen Steg im Norden. */
    private static PolyMesh ditchLevel() {
        List<Float> v = new ArrayList<>();
        List<Integer> t = new ArrayList<>();
        quad(v, t, 0, 0, 20, 106);
        quad(v, t, 24, 0, 44, 106);
        quad(v, t, 20, 100, 24, 106);
        float[] va = new float[v.size()];
        for (int i = 0; i < va.length; i++) {
            va[i] = v.get(i);
        }
        return NavMeshBuilder.build(va, t.stream().mapToInt(Integer::intValue).toArray(), NavMeshConfig.humanoid());
    }

    private static void quad(List<Float> v, List<Integer> t, float x0, float z0, float x1, float z1) {
        int base = v.size() / 3;
        for (float[] p : new float[][] {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}}) {
            v.add(p[0]);
            v.add(0.0f);
            v.add(p[1]);
        }
        t.addAll(List.of(base, base + 1, base + 2, base, base + 2, base + 3));
    }

    private static final Vec3 START = new Vec3(10, 0, 10);
    private static final Vec3 GOAL = new Vec3(34, 0, 10);

    @Test
    void jumperTakesShortcutAcrossDitchWhileWalkerTakesDetour() {
        PolyMesh mesh = ditchLevel();
        OffMeshLink jump = new OffMeshLink(OffMeshLink.Kind.JUMP, new Vec3(17, 0, 10), new Vec3(27, 0, 10), true,
                OffMeshLink.CAN_JUMP, 2.0);
        NavMeshLinkRouter q = new NavMeshLinkRouter(mesh, List.of(jump));
        NavMeshLinkRouter.Path walker = q.findPath(START, GOAL, OffMeshLink.WALK);
        NavMeshLinkRouter.Path jumper = q.findPath(START, GOAL, OffMeshLink.WALK | OffMeshLink.CAN_JUMP);
        assertNotNull(walker);
        assertNotNull(jumper);
        System.out.println("Detour=" + walker.cost() + " Sprung=" + jumper.cost());
        assertTrue(walker.links().isEmpty(), "Nicht-Springer nutzt keinen Link");
        assertEquals(List.of(jump), jumper.links(), "Springer nutzt den Sprung-Link");
        assertTrue(jumper.cost() < walker.cost() / 2, "Abkürzung deutlich kürzer");
        assertTrue(walker.cost() > 180, "Umweg über den Steg");
    }

    @Test
    void directedLinkIsOnlyUsableInItsDirectionAndMaskRequiresAllBits() {
        PolyMesh mesh = ditchLevel();
        OffMeshLink oneWay = new OffMeshLink(OffMeshLink.Kind.ZIPLINE, new Vec3(17, 0, 10), new Vec3(27, 0, 10),
                false, OffMeshLink.CAN_ZIPLINE | OffMeshLink.CAN_CLIMB, 0.0);
        NavMeshLinkRouter q = new NavMeshLinkRouter(mesh, List.of(oneWay));
        int both = OffMeshLink.CAN_ZIPLINE | OffMeshLink.CAN_CLIMB;
        assertEquals(1, q.findPath(START, GOAL, both).links().size(), "hin: Link nutzbar");
        assertTrue(q.findPath(GOAL, START, both).links().isEmpty(), "zurück: gerichteter Link gesperrt");
        assertTrue(q.findPath(START, GOAL, OffMeshLink.CAN_ZIPLINE).links().isEmpty(), "Maske verlangt alle Bits");
    }

    @Test
    void withoutAnyLinkAndWithBlockedBridgeThereIsNoPath() {
        List<Float> v = new ArrayList<>();
        List<Integer> t = new ArrayList<>();
        quad(v, t, 0, 0, 20, 40);
        quad(v, t, 24, 0, 44, 40);
        float[] va = new float[v.size()];
        for (int i = 0; i < va.length; i++) {
            va[i] = v.get(i);
        }
        PolyMesh mesh = NavMeshBuilder.build(va, t.stream().mapToInt(Integer::intValue).toArray(),
                NavMeshConfig.humanoid());
        OffMeshLink door = new OffMeshLink(OffMeshLink.Kind.DOOR, new Vec3(17, 0, 10), new Vec3(27, 0, 10), true,
                OffMeshLink.CAN_OPEN_DOORS, 1.0);
        NavMeshLinkRouter q = new NavMeshLinkRouter(mesh, List.of(door));
        assertNull(q.findPath(START, GOAL, OffMeshLink.WALK));
        assertNotNull(q.findPath(START, GOAL, OffMeshLink.CAN_OPEN_DOORS));
    }
}
