package de.swfdtf.ecs;

/**
 * Vorberechnete Übergangskante im Archetype-Graphen ({@code #3429}).
 *
 * <p>Hält Ziel-Archetype sowie die vorberechneten Spalten-Offsets und Größen aller zu kopierenden gemeinsamen
 * Komponenten (plus ggf. die neu hinzugefügte Komponente), damit {@link EcsWorld#addComponent} und
 * {@link EcsWorld#removeComponent} ohne Masken-Prüfung, ohne Spalten-Lookup und ohne Allokation migrieren.</p>
 */
final class ArchetypeEdge {

    final Archetype target;
    final int copyCount;
    final int[] copyTypeIds;
    final boolean[] copyFloat;
    final int[] copySrcOffsets;
    final int[] copyDstOffsets;
    final int[] copySizes;
    final boolean hasAdded;
    final int addedTypeId;
    final boolean addedFloat;
    final int addedDstOffset;
    final int addedSize;

    ArchetypeEdge(Archetype from, Archetype to, ComponentType addedType) {
        this.target = to;
        ComponentType[] toTypes = to.typeArray();
        int common = 0;
        for (ComponentType type : toTypes) {
            if (from.contains(type)) {
                common++;
            }
        }
        this.copyCount = common;
        this.copyTypeIds = new int[common];
        this.copyFloat = new boolean[common];
        this.copySrcOffsets = new int[common];
        this.copyDstOffsets = new int[common];
        this.copySizes = new int[common];
        int idx = 0;
        for (ComponentType type : toTypes) {
            if (from.contains(type)) {
                copyTypeIds[idx] = type.id();
                copyFloat[idx] = type.floatColumn();
                if (type.floatColumn()) {
                    copySrcOffsets[idx] = 0;
                    copyDstOffsets[idx] = 0;
                    copySizes[idx] = type.floatCount();
                } else {
                    copySrcOffsets[idx] = from.columnOffset(type);
                    copyDstOffsets[idx] = to.columnOffset(type);
                    copySizes[idx] = type.sizeBytes();
                }
                idx++;
            }
        }
        if (addedType != null) {
            this.hasAdded = true;
            this.addedTypeId = addedType.id();
            this.addedFloat = addedType.floatColumn();
            this.addedDstOffset = addedType.floatColumn() ? 0 : to.columnOffset(addedType);
            this.addedSize = addedType.floatColumn() ? addedType.floatCount() : addedType.sizeBytes();
        } else {
            this.hasAdded = false;
            this.addedTypeId = -1;
            this.addedFloat = false;
            this.addedDstOffset = 0;
            this.addedSize = 0;
        }
    }
}
