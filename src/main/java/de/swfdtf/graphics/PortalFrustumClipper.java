package de.swfdtf.graphics;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Rekursives Portal-Rendering durch Verengen des Sichtkegels ({@code #3844}).
 *
 * <p>Der Clipper erzeugt aus einem {@link PortalSectorCuller} einen {@link Plan}: je durchquertem Portal einen
 * {@link Pass} mit dem auf das projizierte Portal-Rechteck verengten Sichtkegel, der Stencil-Referenz
 * (= Rekursionstiefe, siehe {@link PortalStencilPass}) und den darin liegenden Meshes. Meshes, die in keinem Kegel
 * liegen — hinter Wänden, außerhalb der Portalöffnungen, hinter geschlossenen Portalen oder hinter der Kamera —,
 * landen in {@link Plan#discarded()} und werden nie gezeichnet.</p>
 */
public final class PortalFrustumClipper {

    /**
     * Ein Zeichendurchgang für einen Sektor.
     *
     * @param sector     Sektor-Index
     * @param viaPortal  durchquertes Portal oder {@code -1} für den Kamera-Sektor
     * @param depth      Rekursionstiefe (Anzahl durchquerter Portale)
     * @param stencilRef Stencil-Wert, auf den dieser Durchgang per {@code EQUAL} testet ({@code == depth})
     * @param meshes     im verengten Kegel liegende Meshes
     */
    public record Pass(int sector, int viaPortal, int depth, int stencilRef, List<String> meshes) {
    }

    /**
     * Ergebnis eines Clip-Durchlaufs.
     *
     * @param passes    Durchgänge in Zeichenreihenfolge (Tiefensuche)
     * @param visible   Meshes, die in mindestens einem Durchgang gezeichnet werden
     * @param discarded Meshes, die der Clipper vollständig verwirft
     */
    public record Plan(List<Pass> passes, Set<String> visible, Set<String> discarded) {

        /**
         * Größte Rekursionstiefe des Plans.
         *
         * @return Tiefe ({@code 0}, wenn nur der Kamera-Sektor gezeichnet wird, {@code -1} ohne Durchgänge)
         */
        public int maxDepth() {
            int max = -1;
            for (Pass p : passes) {
                max = Math.max(max, p.depth());
            }
            return max;
        }
    }

    private final PortalSectorCuller culler;

    /**
     * Erzeugt den Clipper.
     *
     * @param culler Sektoren, Meshes und Portale
     */
    public PortalFrustumClipper(PortalSectorCuller culler) {
        this.culler = Objects.requireNonNull(culler, "culler");
    }

    /**
     * Berechnet den Render-Plan für eine Kameraposition.
     *
     * @param viewProjection View-Projektions-Matrix (OpenGL-Clip-Raum)
     * @param eyeX           Kameraposition X
     * @param eyeY           Kameraposition Y
     * @param eyeZ           Kameraposition Z
     * @return Plan; ohne Kamera-Sektor leer, alle Meshes verworfen
     */
    public Plan clip(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ) {
        List<Pass> passes = new ArrayList<>();
        Set<String> visible = new LinkedHashSet<>();
        culler.walk(viewProjection, eyeX, eyeY, eyeZ, (sector, via, depth, meshes) -> {
            passes.add(new Pass(sector, via, depth, depth, meshes));
            visible.addAll(meshes);
        });
        Set<String> discarded = new LinkedHashSet<>(culler.allMeshIds());
        discarded.removeAll(visible);
        return new Plan(List.copyOf(passes), Set.copyOf(visible), Set.copyOf(discarded));
    }
}
