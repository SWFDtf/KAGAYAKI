package de.swfdtf.physics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gruppiert dynamische Körper über ihre Kontakt-Constraints per Union-Find in unabhängige Islands ({@code #3630}).
 *
 * <p>Zwei Körper gehören zum selben Island, wenn ein {@link ContactManifold} mit mindestens einem Punkt sie
 * verbindet. Statische Körper verbinden nie (sie haben keine Dynamik, die sich überträgt), Manifolds zu statischen
 * Körpern hängen aber am Island des dynamischen Partners. Union-Find mit Pfadkompression und Union-by-Size; die
 * Island-Reihenfolge ist deterministisch (nach kleinster Position in der Eingabeliste). Nicht thread-sicher.</p>
 */
public final class IslandBuilder {

    /**
     * Ein unabhängiger Island.
     *
     * @param bodies    Körper in Eingabereihenfolge
     * @param manifolds Manifolds, an denen mindestens ein Körper des Islands beteiligt ist
     */
    public record Island(List<RigidBody> bodies, List<ContactManifold> manifolds) {
    }

    /**
     * Erzeugt einen Builder (die internen Arrays wachsen bei Bedarf und werden wiederverwendet).
     */
    public IslandBuilder() {
    }

    private int[] parent = new int[0];
    private int[] size = new int[0];

    /**
     * Baut die Islands.
     *
     * @param bodies    Körper, die gruppiert werden sollen (statische werden ignoriert)
     * @param manifolds Kontakt-Constraints
     * @return Islands in deterministischer Reihenfolge
     */
    public List<Island> build(List<RigidBody> bodies, List<ContactManifold> manifolds) {
        int n = bodies.size();
        if (parent.length < n) {
            parent = new int[n];
            size = new int[n];
        }
        Map<RigidBody, Integer> index = new IdentityHashMap<>(n * 2);
        for (int i = 0; i < n; i++) {
            parent[i] = i;
            size[i] = 1;
            index.put(bodies.get(i), i);
        }
        for (ContactManifold m : manifolds) {
            if (m.pointCount() == 0 || m.bodyA().isStatic() || m.bodyB().isStatic()) {
                continue;
            }
            Integer a = index.get(m.bodyA());
            Integer b = index.get(m.bodyB());
            if (a != null && b != null) {
                union(a, b);
            }
        }
        int[] islandOf = new int[n];
        Arrays.fill(islandOf, -1);
        List<Island> islands = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (bodies.get(i).isStatic()) {
                continue;
            }
            int root = find(i);
            if (islandOf[root] < 0) {
                islandOf[root] = islands.size();
                islands.add(new Island(new ArrayList<>(size[root]), new ArrayList<>()));
            }
            islands.get(islandOf[root]).bodies().add(bodies.get(i));
        }
        for (ContactManifold m : manifolds) {
            Integer a = index.get(m.bodyA());
            Integer b = index.get(m.bodyB());
            Integer owner = a != null && !m.bodyA().isStatic() ? a : b != null && !m.bodyB().isStatic() ? b : null;
            if (owner != null) {
                islands.get(islandOf[find(owner)]).manifolds().add(m);
            }
        }
        return islands;
    }

    private int find(int x) {
        int root = x;
        while (parent[root] != root) {
            root = parent[root];
        }
        while (parent[x] != root) {
            int next = parent[x];
            parent[x] = root;
            x = next;
        }
        return root;
    }

    private void union(int a, int b) {
        int ra = find(a);
        int rb = find(b);
        if (ra == rb) {
            return;
        }
        if (size[ra] < size[rb]) {
            int t = ra;
            ra = rb;
            rb = t;
        }
        parent[rb] = ra;
        size[ra] += size[rb];
    }
}
