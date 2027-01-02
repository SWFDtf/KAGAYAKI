package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Lightmap-Texeldichte-Visualisierung mit Schachbrett-Einfärbung und Ausreißer-Erkennung ({@code #4691}).
 *
 * <p>Berechnet für jedes Mesh die Lightmap-Texeldichte in Texel pro Meter ({@code sqrt(uvFlächeInTexeln /
 * weltFlächeInQuadratmetern)}), klassifiziert Ausreißer, die mehr als um den konfigurierbaren Faktor (Standard
 * {@value #DEFAULT_OUTLIER_FACTOR}x) vom Zielwert abweichen ({@code < target / 2} oder {@code > target * 2}),
 * und erzeugt farbkodierte RGBA8-Schachbrett-Overlay-Texturen für den Viewport.</p>
 */
public final class TexelDensityOverlay {

    /** Standard-Ausreißerfaktor (2x über oder 2x unter dem Zielwert). */
    public static final double DEFAULT_OUTLIER_FACTOR = 2.0;

    /** Bewertung der Texeldichte eines Meshes relativ zum Zielwert. */
    public enum DensityStatus {
        /** Deutlich zu grob: Dichte kleiner als {@code target / outlierFactor}. */
        UNDER_DENSE,
        /** Innerhalb des zulässigen Bereichs {@code [target / outlierFactor, target * outlierFactor]}. */
        OPTIMAL,
        /** Deutlich zu fein: Dichte größer als {@code target * outlierFactor}. */
        OVER_DENSE
    }

    /**
     * Eingabe-Mesh für die Lightmap-Texeldichte-Analyse.
     *
     * @param name           Mesh-Name
     * @param positions      Weltpositionen ({@code vertexCount * 3})
     * @param lightmapUvs    Lightmap-UV-Koordinaten ({@code vertexCount * 2})
     * @param indices        Dreiecksindizes (durch 3 teilbar)
     * @param lightmapWidth  Breite des Lightmap-Atlas in Texeln ({@code > 0})
     * @param lightmapHeight Höhe des Lightmap-Atlas in Texeln ({@code > 0})
     */
    public record MeshEntry(
            String name,
            float[] positions,
            float[] lightmapUvs,
            int[] indices,
            int lightmapWidth,
            int lightmapHeight
    ) {
        /** Validiert Längen und kopiert Arrays defensiv. */
        public MeshEntry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(positions, "positions");
            Objects.requireNonNull(lightmapUvs, "lightmapUvs");
            Objects.requireNonNull(indices, "indices");
            if (positions.length % 3 != 0 || lightmapUvs.length % 2 != 0 || indices.length % 3 != 0) {
                throw new IllegalArgumentException("Ungültige Mesh-Array-Längen");
            }
            if (positions.length / 3 != lightmapUvs.length / 2) {
                throw new IllegalArgumentException("Positions- und UV-Anzahl stimmen nicht überein");
            }
            if (lightmapWidth <= 0 || lightmapHeight <= 0) {
                throw new IllegalArgumentException("Lightmap-Abmessungen müssen > 0 sein");
            }
            positions = positions.clone();
            lightmapUvs = lightmapUvs.clone();
            indices = indices.clone();
        }

        /**
         * Liefert eine defensive Kopie der Positionen.
         *
         * @return XYZ-Positionen
         */
        @Override
        public float[] positions() {
            return positions.clone();
        }

        /**
         * Liefert eine defensive Kopie der Lightmap-UVs.
         *
         * @return UV-Koordinaten
         */
        @Override
        public float[] lightmapUvs() {
            return lightmapUvs.clone();
        }

        /**
         * Liefert eine defensive Kopie der Dreiecksindizes.
         *
         * @return Indizes
         */
        @Override
        public int[] indices() {
            return indices.clone();
        }
    }

    /**
     * Analysebericht für ein einzelnes Mesh.
     *
     * @param meshName       Mesh-Name
     * @param texelsPerMeter berechnete mittlere Texeldichte in Texel/Meter
     * @param ratioToTarget  Verhältnis {@code texelsPerMeter / targetTexelsPerMeter}
     * @param worldAreaM2    gesamte Weltoberfläche in Quadratmetern
     * @param uvAreaTexels   gesamte Lightmap-Fläche in Quadrat-Texeln
     * @param status         Klassifikation ({@link DensityStatus})
     * @param overlayRgba    farbkodierte Leitfarbe als gepacktes RGBA ({@code 0xRRGGBBAA})
     */
    public record MeshReport(
            String meshName,
            double texelsPerMeter,
            double ratioToTarget,
            double worldAreaM2,
            double uvAreaTexels,
            DensityStatus status,
            int overlayRgba
    ) {
        /**
         * Meldet, ob das Mesh als Ausreißer markiert ist.
         *
         * @return {@code true} bei Unter- oder Überdichte
         */
        public boolean isOutlier() {
            return status != DensityStatus.OPTIMAL;
        }
    }

    /**
     * Gesamtbericht des Overlays über alle geprüften Meshes einer Szene.
     *
     * @param targetTexelsPerMeter Ziel-Texeldichte in Texel/Meter
     * @param outlierFactor        Schwellfaktor für Ausreißer (Standard {@code 2.0})
     * @param reports              Berichte aller Meshes in Eingabereihenfolge
     * @param outliers             alle als Ausreißer erkannten Meshes
     */
    public record OverlayReport(
            double targetTexelsPerMeter,
            double outlierFactor,
            List<MeshReport> reports,
            List<MeshReport> outliers
    ) {
        /** Kopiert Listen defensiv. */
        public OverlayReport {
            reports = List.copyOf(Objects.requireNonNull(reports, "reports"));
            outliers = List.copyOf(Objects.requireNonNull(outliers, "outliers"));
        }
    }

    private static final int COLOR_UNDER_DENSE = 0x2F81F7FF;
    private static final int COLOR_OPTIMAL = 0x2EA043FF;
    private static final int COLOR_OVER_DENSE = 0xF85149FF;

    private final double outlierFactor;

    /**
     * Erzeugt ein {@code TexelDensityOverlay} mit dem Standard-Ausreißerfaktor {@value #DEFAULT_OUTLIER_FACTOR}.
     */
    public TexelDensityOverlay() {
        this(DEFAULT_OUTLIER_FACTOR);
    }

    /**
     * Erzeugt ein {@code TexelDensityOverlay} mit benutzerdefiniertem Ausreißerfaktor.
     *
     * @param outlierFactor Faktor {@code > 1.0}, ab dem Abweichungen markiert werden
     */
    public TexelDensityOverlay(double outlierFactor) {
        if (!Double.isFinite(outlierFactor) || outlierFactor <= 1.0) {
            throw new IllegalArgumentException("outlierFactor muss > 1.0 sein: " + outlierFactor);
        }
        this.outlierFactor = outlierFactor;
    }

    /**
     * Analysiert alle übergebenen Meshes gegen die Ziel-Texeldichte und sammelt alle Ausreißer.
     *
     * @param meshes               zu prüfende Meshes
     * @param targetTexelsPerMeter Zielwert in Texel/Meter ({@code > 0})
     * @return vollständiger Overlay-Bericht
     */
    public OverlayReport analyze(List<MeshEntry> meshes, double targetTexelsPerMeter) {
        Objects.requireNonNull(meshes, "meshes");
        if (!Double.isFinite(targetTexelsPerMeter) || targetTexelsPerMeter <= 0.0) {
            throw new IllegalArgumentException("targetTexelsPerMeter muss > 0 sein: " + targetTexelsPerMeter);
        }
        List<MeshReport> reports = new ArrayList<>(meshes.size());
        List<MeshReport> outliers = new ArrayList<>();
        for (MeshEntry mesh : meshes) {
            MeshReport report = analyzeMesh(mesh, targetTexelsPerMeter);
            reports.add(report);
            if (report.isOutlier()) {
                outliers.add(report);
            }
        }
        return new OverlayReport(targetTexelsPerMeter, outlierFactor, reports, outliers);
    }

    /**
     * Berechnet die Texeldichte und Klassifikation eines einzelnen Meshes.
     *
     * @param mesh                 Eingabe-Mesh
     * @param targetTexelsPerMeter Ziel-Texeldichte in Texel/Meter ({@code > 0})
     * @return Analysebericht des Meshes
     */
    public MeshReport analyzeMesh(MeshEntry mesh, double targetTexelsPerMeter) {
        Objects.requireNonNull(mesh, "mesh");
        if (!Double.isFinite(targetTexelsPerMeter) || targetTexelsPerMeter <= 0.0) {
            throw new IllegalArgumentException("targetTexelsPerMeter muss > 0 sein: " + targetTexelsPerMeter);
        }
        float[] pos = mesh.positions();
        float[] uvs = mesh.lightmapUvs();
        int[] idx = mesh.indices();
        double w = mesh.lightmapWidth();
        double h = mesh.lightmapHeight();

        double worldArea = 0.0;
        double uvArea = 0.0;
        for (int t = 0; t < idx.length; t += 3) {
            int i0 = idx[t];
            int i1 = idx[t + 1];
            int i2 = idx[t + 2];

            double e1x = pos[i1 * 3] - pos[i0 * 3];
            double e1y = pos[i1 * 3 + 1] - pos[i0 * 3 + 1];
            double e1z = pos[i1 * 3 + 2] - pos[i0 * 3 + 2];
            double e2x = pos[i2 * 3] - pos[i0 * 3];
            double e2y = pos[i2 * 3 + 1] - pos[i0 * 3 + 1];
            double e2z = pos[i2 * 3 + 2] - pos[i0 * 3 + 2];
            double cx = e1y * e2z - e1z * e2y;
            double cy = e1z * e2x - e1x * e2z;
            double cz = e1x * e2y - e1y * e2x;
            worldArea += 0.5 * Math.sqrt(cx * cx + cy * cy + cz * cz);

            double du1 = (uvs[i1 * 2] - uvs[i0 * 2]) * w;
            double dv1 = (uvs[i1 * 2 + 1] - uvs[i0 * 2 + 1]) * h;
            double du2 = (uvs[i2 * 2] - uvs[i0 * 2]) * w;
            double dv2 = (uvs[i2 * 2 + 1] - uvs[i0 * 2 + 1]) * h;
            uvArea += 0.5 * Math.abs(du1 * dv2 - dv1 * du2);
        }

        double density = worldArea > 1e-12 ? Math.sqrt(uvArea / worldArea) : 0.0;
        double ratio = density / targetTexelsPerMeter;
        DensityStatus status;
        int color;
        if (ratio < 1.0 / outlierFactor) {
            status = DensityStatus.UNDER_DENSE;
            color = COLOR_UNDER_DENSE;
        } else if (ratio > outlierFactor) {
            status = DensityStatus.OVER_DENSE;
            color = COLOR_OVER_DENSE;
        } else {
            status = DensityStatus.OPTIMAL;
            color = COLOR_OPTIMAL;
        }
        return new MeshReport(mesh.name(), density, ratio, worldArea, uvArea, status, color);
    }

    /**
     * Erzeugt ein farbkodiertes RGBA8-Schachbrettmuster für die Viewport-Vorschau eines Mesh-Berichts.
     *
     * @param report       Analysebericht des Meshes
     * @param width        Texturbreite in Pixeln ({@code > 0})
     * @param height       Texturhöhe in Pixeln ({@code > 0})
     * @param checkerCells Anzahl der Schachbrettfelder je Achse ({@code >= 2})
     * @return RGBA8-Bytearray ({@code width * height * 4})
     */
    public static byte[] renderCheckerboardRgba(MeshReport report, int width, int height, int checkerCells) {
        Objects.requireNonNull(report, "report");
        if (width <= 0 || height <= 0 || checkerCells < 2) {
            throw new IllegalArgumentException("Ungültige Schachbrett-Abmessungen");
        }
        int baseR = (report.overlayRgba() >>> 24) & 0xFF;
        int baseG = (report.overlayRgba() >>> 16) & 0xFF;
        int baseB = (report.overlayRgba() >>> 8) & 0xFF;
        byte[] rgba = new byte[width * height * 4];

        for (int y = 0; y < height; y++) {
            int cy = (y * checkerCells) / height;
            for (int x = 0; x < width; x++) {
                int cx = (x * checkerCells) / width;
                boolean bright = ((cx + cy) & 1) == 0;
                double scale = bright ? 1.0 : 0.45;
                int offset = (y * width + x) * 4;
                rgba[offset] = (byte) Math.round(baseR * scale);
                rgba[offset + 1] = (byte) Math.round(baseG * scale);
                rgba[offset + 2] = (byte) Math.round(baseB * scale);
                rgba[offset + 3] = (byte) 0xFF;
            }
        }
        return rgba;
    }
}
