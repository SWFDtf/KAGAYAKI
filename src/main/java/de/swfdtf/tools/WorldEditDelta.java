package de.swfdtf.tools;

import de.swfdtf.world.TileLayer;

/**
 * Minimale, umkehrbare Änderung an einer {@link WorldEditorScene} ({@code #3827}). Gespeichert wird nur der
 * betroffene Ausschnitt: eine Tile-Region, ein Heightmap-Rechteck oder der Vorher-/Nachher-Zustand einer Entity.
 */
public sealed interface WorldEditDelta {

    /**
     * Wendet den Nachher-Zustand an.
     *
     * @param scene Szene
     */
    void apply(WorldEditorScene scene);

    /**
     * Stellt den Vorher-Zustand wieder her.
     *
     * @param scene Szene
     */
    void revert(WorldEditorScene scene);

    /**
     * Geschätzter Heap-Bedarf dieses Deltas in der History.
     *
     * @return Bytes
     */
    long historyBytes();

    /**
     * Rechteckiger Tile-Ausschnitt einer Ebene (zeilenweise Vorher-/Nachher-IDs und -Flags).
     *
     * @param layer       Ebenenindex
     * @param x           Start X
     * @param y           Start Y
     * @param w           Breite
     * @param h           Höhe
     * @param beforeIds   IDs vorher
     * @param beforeFlags Flags vorher
     * @param afterIds    IDs nachher
     * @param afterFlags  Flags nachher
     */
    record TileRegion(int layer, int x, int y, int w, int h, short[] beforeIds, byte[] beforeFlags,
                      short[] afterIds, byte[] afterFlags) implements WorldEditDelta {

        /**
         * Prüft die Puffergrößen.
         *
         * @param layer       Ebenenindex
         * @param x           Start X
         * @param y           Start Y
         * @param w           Breite
         * @param h           Höhe
         * @param beforeIds   IDs vorher
         * @param beforeFlags Flags vorher
         * @param afterIds    IDs nachher
         * @param afterFlags  Flags nachher
         */
        public TileRegion {
            int n = w * h;
            if (beforeIds.length != n || beforeFlags.length != n || afterIds.length != n || afterFlags.length != n) {
                throw new IllegalArgumentException("Puffergrößen passen nicht zur Region");
            }
        }

        @Override
        public void apply(WorldEditorScene scene) {
            TileLayer l = scene.tiles().layer(layer);
            l.writeRegion(x, y, w, h, afterIds, afterFlags);
        }

        @Override
        public void revert(WorldEditorScene scene) {
            TileLayer l = scene.tiles().layer(layer);
            l.writeRegion(x, y, w, h, beforeIds, beforeFlags);
        }

        @Override
        public long historyBytes() {
            long n = (long) w * h;
            return 48 + 2 * (16 + 2 * n) + 2 * (16 + n);
        }
    }

    /**
     * Rechteck der Höhenkarte (zeilenweise Vorher-/Nachher-Höhen).
     *
     * @param x      Start-Sample X
     * @param z      Start-Sample Z
     * @param w      Breite in Samples
     * @param h      Höhe in Samples
     * @param before Höhen vorher
     * @param after  Höhen nachher
     */
    record HeightRect(int x, int z, int w, int h, float[] before, float[] after) implements WorldEditDelta {

        /**
         * Prüft die Puffergrößen.
         *
         * @param x      Start X
         * @param z      Start Z
         * @param w      Breite
         * @param h      Höhe
         * @param before vorher
         * @param after  nachher
         */
        public HeightRect {
            if (before.length != w * h || after.length != w * h) {
                throw new IllegalArgumentException("Puffergrößen passen nicht zum Rechteck");
            }
        }

        @Override
        public void apply(WorldEditorScene scene) {
            scene.heightmap().writeRect(x, z, w, h, after);
        }

        @Override
        public void revert(WorldEditorScene scene) {
            scene.heightmap().writeRect(x, z, w, h, before);
        }

        @Override
        public long historyBytes() {
            return 40 + 2 * (16 + 4L * w * h);
        }
    }

    /**
     * Vorher-/Nachher-Zustand einer Entity ({@code null} = existiert nicht; Anlegen bzw. Löschen).
     *
     * @param id     Entity-ID
     * @param before Zustand vorher oder {@code null}
     * @param after  Zustand nachher oder {@code null}
     */
    record EntityChange(long id, WorldEditorScene.EditorEntity before, WorldEditorScene.EditorEntity after)
            implements WorldEditDelta {

        /**
         * Prüft die Konsistenz.
         *
         * @param id     ID
         * @param before vorher
         * @param after  nachher
         */
        public EntityChange {
            if (before == null && after == null) {
                throw new IllegalArgumentException("before und after dürfen nicht beide null sein");
            }
            if ((before != null && before.id() != id) || (after != null && after.id() != id)) {
                throw new IllegalArgumentException("Entity-ID passt nicht");
            }
        }

        @Override
        public void apply(WorldEditorScene scene) {
            set(scene, after);
        }

        @Override
        public void revert(WorldEditorScene scene) {
            set(scene, before);
        }

        private void set(WorldEditorScene scene, WorldEditorScene.EditorEntity state) {
            if (state == null) {
                scene.removeEntity(id);
            } else {
                scene.putEntity(state);
            }
        }

        @Override
        public long historyBytes() {
            return 32 + entityBytes(before) + entityBytes(after);
        }

        private static long entityBytes(WorldEditorScene.EditorEntity e) {
            return e == null ? 0 : 56 + 40 + 2L * e.name().length();
        }
    }
}
