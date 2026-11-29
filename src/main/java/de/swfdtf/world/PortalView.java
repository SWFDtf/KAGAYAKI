package de.swfdtf.world;

import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * Ein sichtbarer Raum im Portal-Renderplan ({@code #3826}). Der Wurzel-Eintrag ist der Kameraraum (Tiefe 0, kein
 * Clip-Polygon); jeder weitere Eintrag entsteht durch den Blick durch eine Portalkette und wird per Stencil-Referenz
 * {@link #stencilRef()} auf das Clip-Polygon beschränkt (bzw. in ein eigenes Render-Target gezeichnet).
 *
 * @param space       sichtbarer Raum
 * @param depth       Rekursionstiefe (Anzahl durchquerter Portale)
 * @param stencilRef  eindeutiger Stencil-Referenzwert ({@code 0} = Wurzel)
 * @param eye         Kameraposition in Koordinaten von {@code space}
 * @param frustum     auf die Portalöffnung verengtes Sichtvolumen in Koordinaten von {@code space}
 * @param clipPolygon sichtbarer Teil der letzten Portalöffnung in Koordinaten von {@code space} (leer für die Wurzel)
 * @param portalPath  IDs der durchquerten Portale
 */
public record PortalView(WorldSpace space, int depth, int stencilRef, Vec3 eye, PortalFrustum frustum,
                         List<Vec3> clipPolygon, List<Integer> portalPath) {

    /**
     * Kopiert die Listen unveränderlich.
     *
     * @param space       Raum
     * @param depth       Tiefe
     * @param stencilRef  Stencil-Referenz
     * @param eye         Kamera
     * @param frustum     Sichtvolumen
     * @param clipPolygon Clip-Polygon
     * @param portalPath  Portalpfad
     */
    public PortalView {
        clipPolygon = List.copyOf(clipPolygon);
        portalPath = List.copyOf(portalPath);
    }

    /**
     * Ob eine Kugel in diesem Raum durch die Portalkette sichtbar sein kann (Sichtbarkeits-Clipping).
     *
     * @param center Mittelpunkt in Koordinaten von {@code space}
     * @param radius Radius
     * @return {@code true}, wenn die Kugel das verengte Sichtvolumen schneidet
     */
    public boolean mayShow(Vec3 center, double radius) {
        return frustum.intersectsSphere(center, radius);
    }
}
