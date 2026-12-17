package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Wände als Quader mit Material für die Schalldämpfung ({@code #4439}). Jede Wand, die der Schallpfad
 * durchquert, addiert ihren Materialverlust.
 */
public final class AabbSoundOcclusion implements SoundOcclusion {

    private final List<double[]> boxes = new ArrayList<>();
    private final List<SoundMaterial> materials = new ArrayList<>();

    /** Legt eine leere Wandmenge an. */
    public AabbSoundOcclusion() {
    }

    /**
     * Fügt eine Wand hinzu.
     *
     * @param minX Minimum x
     * @param minY Minimum y
     * @param minZ Minimum z
     * @param maxX Maximum x
     * @param maxY Maximum y
     * @param maxZ Maximum z
     * @param material Material der Wand
     * @return diese Instanz zum Verketten
     */
    public AabbSoundOcclusion addWall(double minX, double minY, double minZ,
                                      double maxX, double maxY, double maxZ, SoundMaterial material) {
        boxes.add(new double[] {minX, minY, minZ, maxX, maxY, maxZ});
        materials.add(material);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public double lossDb(double sx, double sy, double sz, double lx, double ly, double lz) {
        double loss = 0.0;
        for (int i = 0; i < boxes.size(); i++) {
            double[] box = boxes.get(i);
            double[] min = {box[0], box[1], box[2]};
            double[] max = {box[3], box[4], box[5]};
            if (SegmentBox.intersects(sx, sy, sz, lx, ly, lz, min, max)) {
                loss += materials.get(i).transmissionLossDb();
            }
        }
        return loss;
    }
}
