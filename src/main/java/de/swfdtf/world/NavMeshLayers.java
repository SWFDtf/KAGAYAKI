package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registry mehrerer NavMesh-Lagen, eine je {@link NavAgentProfile} ({@code #4462}).
 */
public final class NavMeshLayers {

    private final Map<NavAgentProfile, NavMeshQuery> layers = new EnumMap<>(NavAgentProfile.class);

    /**
     * Baut alle Lagen aus derselben Geometrie.
     *
     * @param verts      Vertices
     * @param tris       Dreiecke
     * @param cellSize   horizontale Zellgröße
     * @param cellHeight vertikale Zellgröße
     */
    public NavMeshLayers(float[] verts, int[] tris, float cellSize, float cellHeight) {
        for (NavAgentProfile profile : NavAgentProfile.values()) {
            layers.put(profile, NavMeshQuery.of(NavMeshBuilder.build(verts, tris,
                    profile.config(cellSize, cellHeight))));
        }
    }

    /**
     * NavMesh eines Profils.
     *
     * @param profile Profil
     * @return Abfrage
     */
    public NavMeshQuery layer(NavAgentProfile profile) {
        return layers.get(profile);
    }

    /**
     * Pfad im NavMesh des Profils; der Radius steckt schon im Mesh.
     *
     * @param profile Profil
     * @param start   Start
     * @param end     Ziel
     * @return Pfad
     */
    public NavMeshQuery.PathResult findPath(NavAgentProfile profile, Vec3 start, Vec3 end) {
        return layer(profile).findPath(start, end, 0);
    }
}
