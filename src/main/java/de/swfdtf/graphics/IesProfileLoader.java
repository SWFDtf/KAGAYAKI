package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Parser, Profil-Texturarray und Licht-Modulation für IES-LM-63-Lichtprofile ({@code #4705}).
 *
 * <p>Liest photometrische Dateien im Standardformat {@code IESNA:LM-63-1995} / {@code LM-63-2002}
 * ({@code TILT=NONE}), unterstützt rotations-, quadranten-, spiegel- und vollsymmetrische Horizontalwinkel-Tabellen,
 * packt mehrere Profile in ein GPU-uploadfähiges 2D-{@link ProfileTextureArray} ({@code R32F}-Ebenen) und
 * moduliert Spot- und Punktlichter physikalisch in Candela bzw. Lux.</p>
 */
public final class IesProfileLoader {

    /** Standard-Auflösung entlang der Vertikalwinkel-Achse ({@code 0°..180°}). */
    public static final int DEFAULT_VERTICAL_RESOLUTION = 256;
    /** Standard-Auflösung entlang der Horizontalwinkel-Achse ({@code 0°..360°}). */
    public static final int DEFAULT_HORIZONTAL_RESOLUTION = 64;

    private static final double ANGLE_EPS = 1e-3;

    /**
     * Geparstes photometrisches IES-LM-63-Profil.
     */
    public static final class IesProfile {

        private final String header;
        private final Map<String, String> metadata;
        private final int numLamps;
        private final double lumensPerLamp;
        private final double candelaMultiplier;
        private final double ballastFactor;
        private final int photometricType;
        private final int unitsType;
        private final double inputWatts;
        private final double[] verticalAngles;
        private final double[] horizontalAngles;
        private final double[] candelaValues;
        private final double peakCandela;

        private IesProfile(
                String header,
                Map<String, String> metadata,
                int numLamps,
                double lumensPerLamp,
                double candelaMultiplier,
                double ballastFactor,
                int photometricType,
                int unitsType,
                double inputWatts,
                double[] verticalAngles,
                double[] horizontalAngles,
                double[] candelaValues
        ) {
            this.header = header;
            this.metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
            this.numLamps = numLamps;
            this.lumensPerLamp = lumensPerLamp;
            this.candelaMultiplier = candelaMultiplier;
            this.ballastFactor = ballastFactor;
            this.photometricType = photometricType;
            this.unitsType = unitsType;
            this.inputWatts = inputWatts;
            this.verticalAngles = verticalAngles.clone();
            this.horizontalAngles = horizontalAngles.clone();
            this.candelaValues = candelaValues.clone();

            double peak = 0.0;
            double scale = candelaMultiplier * ballastFactor;
            for (double v : candelaValues) {
                peak = Math.max(peak, v * scale);
            }
            this.peakCandela = peak;
        }

        /**
         * Liefert die IES-Kopfzeile (z. B. {@code IESNA:LM-63-2002}).
         *
         * @return Kopfzeile
         */
        public String header() {
            return header;
        }

        /**
         * Liefert die geparsten Schlüsselwort-Metadaten ({@code [MANUFAC]}, {@code [LUMINAIRE]}, …).
         *
         * @return unveränderliche Metadaten-Map
         */
        public Map<String, String> metadata() {
            return metadata;
        }

        /**
         * Liefert die Lampenanzahl.
         *
         * @return Lampenzahl
         */
        public int numLamps() {
            return numLamps;
        }

        /**
         * Liefert den Lichtstrom pro Lampe in Lumen.
         *
         * @return Lumen je Lampe
         */
        public double lumensPerLamp() {
            return lumensPerLamp;
        }

        /**
         * Liefert den photometrischen Typ (1 = Typ C, 2 = Typ B, 3 = Typ A).
         *
         * @return photometrischer Typ
         */
        public int photometricType() {
            return photometricType;
        }

        /**
         * Liefert die Längeneinheit (1 = Fuß, 2 = Meter).
         *
         * @return Einheitencode
         */
        public int unitsType() {
            return unitsType;
        }

        /**
         * Liefert die elektrische Leistungsaufnahme in Watt.
         *
         * @return Leistung in Watt
         */
        public double inputWatts() {
            return inputWatts;
        }

        /**
         * Liefert die maximale Lichtstärke des Profils in Candela (inklusive Multiplikator und Ballastfaktor).
         *
         * @return Spitzen-Candela
         */
        public double peakCandela() {
            return peakCandela;
        }

        /**
         * Liefert eine Kopie der Vertikalwinkel in Grad.
         *
         * @return Vertikalwinkel
         */
        public double[] verticalAngles() {
            return verticalAngles.clone();
        }

        /**
         * Liefert eine Kopie der Horizontalwinkel in Grad.
         *
         * @return Horizontalwinkel
         */
        public double[] horizontalAngles() {
            return horizontalAngles.clone();
        }

        /**
         * Wertet die Lichtstärke in Candela bei dem angegebenen Vertikalwinkel ({@code 0°..180°}) und
         * Horizontalwinkel ({@code 0°..360°}) per bilinearer Interpolation aus.
         *
         * @param verticalDeg   Vertikalwinkel in Grad ({@code 0°} = Nadir/Abstrahlachse, {@code 180°} = Zenit)
         * @param horizontalDeg Horizontalwinkel (Azimut) in Grad
         * @return Lichtstärke in Candela ({@code >= 0})
         */
        public double sampleCandela(double verticalDeg, double horizontalDeg) {
            double vDeg = clamp(verticalDeg, 0.0, 180.0);
            int numV = verticalAngles.length;
            if (vDeg < verticalAngles[0] - ANGLE_EPS || vDeg > verticalAngles[numV - 1] + ANGLE_EPS) {
                return 0.0;
            }
            vDeg = clamp(vDeg, verticalAngles[0], verticalAngles[numV - 1]);

            int vIdx = findBracket(verticalAngles, vDeg);
            int vNext = Math.min(vIdx + 1, numV - 1);
            double tv = vNext == vIdx ? 0.0
                    : (vDeg - verticalAngles[vIdx]) / (verticalAngles[vNext] - verticalAngles[vIdx]);

            double scale = candelaMultiplier * ballastFactor;
            int numH = horizontalAngles.length;
            if (numH == 1) {
                double c0 = candelaValues[vIdx];
                double c1 = candelaValues[vNext];
                return Math.max(0.0, (c0 + (c1 - c0) * tv) * scale);
            }

            double hFolded = foldHorizontalAngle(horizontalDeg, horizontalAngles[numH - 1]);
            int hIdx = findBracket(horizontalAngles, hFolded);
            int hNext = Math.min(hIdx + 1, numH - 1);
            double th = hNext == hIdx ? 0.0
                    : (hFolded - horizontalAngles[hIdx]) / (horizontalAngles[hNext] - horizontalAngles[hIdx]);

            double c00 = candelaValues[hIdx * numV + vIdx];
            double c01 = candelaValues[hIdx * numV + vNext];
            double c10 = candelaValues[hNext * numV + vIdx];
            double c11 = candelaValues[hNext * numV + vNext];
            double c0 = c00 + (c01 - c00) * tv;
            double c1 = c10 + (c11 - c10) * tv;
            return Math.max(0.0, (c0 + (c1 - c0) * th) * scale);
        }

        /**
         * Wertet die auf {@link #peakCandela()} normierte Intensität in {@code [0, 1]} aus.
         *
         * @param verticalDeg   Vertikalwinkel in Grad
         * @param horizontalDeg Horizontalwinkel in Grad
         * @return normierte Intensität in {@code [0, 1]}
         */
        public double sampleNormalized(double verticalDeg, double horizontalDeg) {
            if (peakCandela <= 0.0) {
                return 0.0;
            }
            return clamp(sampleCandela(verticalDeg, horizontalDeg) / peakCandela, 0.0, 1.0);
        }
    }

    /**
     * Gepacktes 2D-Profil-Texturarray ({@code R32F}) für den GPU-Upload und die Licht-Modulation.
     */
    public static final class ProfileTextureArray {

        private final int verticalResolution;
        private final int horizontalResolution;
        private final int layerCount;
        private final float[] texels;
        private final double[] peakCandelas;

        private ProfileTextureArray(
                int verticalResolution,
                int horizontalResolution,
                int layerCount,
                float[] texels,
                double[] peakCandelas
        ) {
            this.verticalResolution = verticalResolution;
            this.horizontalResolution = horizontalResolution;
            this.layerCount = layerCount;
            this.texels = texels;
            this.peakCandelas = peakCandelas;
        }

        /**
         * Liefert die Texturbreite (Vertikalwinkel {@code 0°..180°}).
         *
         * @return Breite in Texeln
         */
        public int verticalResolution() {
            return verticalResolution;
        }

        /**
         * Liefert die Texturhöhe (Horizontalwinkel {@code 0°..360°}).
         *
         * @return Höhe in Texeln
         */
        public int horizontalResolution() {
            return horizontalResolution;
        }

        /**
         * Liefert die Anzahl der gepackten Profile (Array-Ebenen).
         *
         * @return Ebenenanzahl
         */
        public int layerCount() {
            return layerCount;
        }

        /**
         * Liefert die Spitzen-Lichtstärke in Candela für die angegebene Profil-Ebene.
         *
         * @param layer Ebenenindex in {@code [0, layerCount)}
         * @return Spitzen-Candela
         */
        public double peakCandela(int layer) {
            checkLayer(layer);
            return peakCandelas[layer];
        }

        /**
         * Liefert eine Kopie der eng gepackten {@code R32F}-Texeldaten aller Ebenen für den Textur-Upload.
         *
         * @return Float-Array der Länge {@code layerCount * horizontalResolution * verticalResolution}
         */
        public float[] texelDataCopy() {
            return texels.clone();
        }

        /**
         * Tastet die normierte Profil-Intensität in {@code [0, 1]} bilinear aus der angegebenen Ebene ab.
         *
         * @param layer         Ebenenindex
         * @param verticalDeg   Vertikalwinkel in Grad ({@code 0°..180°})
         * @param horizontalDeg Horizontalwinkel in Grad ({@code 0°..360°})
         * @return normierte Intensität in {@code [0, 1]}
         */
        public double sampleNormalized(int layer, double verticalDeg, double horizontalDeg) {
            checkLayer(layer);
            double u = clamp(verticalDeg, 0.0, 180.0) / 180.0;
            double v = normalize360(horizontalDeg) / 360.0;

            double fx = u * (verticalResolution - 1);
            int x0 = (int) Math.floor(fx);
            int x1 = Math.min(x0 + 1, verticalResolution - 1);
            double tx = fx - x0;

            int y0;
            int y1;
            double ty;
            if (horizontalResolution == 1) {
                y0 = 0;
                y1 = 0;
                ty = 0.0;
            } else {
                double fy = v * horizontalResolution;
                y0 = ((int) Math.floor(fy)) % horizontalResolution;
                y1 = (y0 + 1) % horizontalResolution;
                ty = fy - Math.floor(fy);
            }

            int layerOffset = layer * horizontalResolution * verticalResolution;
            double c00 = texels[layerOffset + y0 * verticalResolution + x0];
            double c10 = texels[layerOffset + y0 * verticalResolution + x1];
            double c01 = texels[layerOffset + y1 * verticalResolution + x0];
            double c11 = texels[layerOffset + y1 * verticalResolution + x1];
            double c0 = c00 + (c10 - c00) * tx;
            double c1 = c01 + (c11 - c01) * tx;
            return clamp(c0 + (c1 - c0) * ty, 0.0, 1.0);
        }

        /**
         * Tastet die Lichtstärke in Candela über die gepackte Profil-Textur ab.
         *
         * @param layer         Ebenenindex
         * @param verticalDeg   Vertikalwinkel in Grad
         * @param horizontalDeg Horizontalwinkel in Grad
         * @return Lichtstärke in Candela
         */
        public double sampleCandela(int layer, double verticalDeg, double horizontalDeg) {
            return sampleNormalized(layer, verticalDeg, horizontalDeg) * peakCandelas[layer];
        }

        /**
         * Moduliert ein Punkt- oder Spotlight anhand des gepackten IES-Profils und liefert die
         * Beleuchtungsstärke in Lux im Abstand {@code distanceMeters}.
         *
         * @param layer          Profil-Ebene
         * @param dirX           normierter Richtungsvektor vom Licht zum Punkt (X)
         * @param dirY           normierter Richtungsvektor vom Licht zum Punkt (Y)
         * @param dirZ           normierter Richtungsvektor vom Licht zum Punkt (Z)
         * @param axisX          Abstrahlachse (Nadir) des Lichts (X)
         * @param axisY          Abstrahlachse (Nadir) des Lichts (Y)
         * @param axisZ          Abstrahlachse (Nadir) des Lichts (Z)
         * @param rightX         lokale 0°-Referenzachse senkrecht zur Abstrahlachse (X)
         * @param rightY         lokale 0°-Referenzachse senkrecht zur Abstrahlachse (Y)
         * @param rightZ         lokale 0°-Referenzachse senkrecht zur Abstrahlachse (Z)
         * @param distanceMeters Abstand zum Licht in Metern ({@code > 0})
         * @return modulierte Beleuchtungsstärke in Lux
         */
        public double modulateIlluminanceLux(
                int layer,
                double dirX, double dirY, double dirZ,
                double axisX, double axisY, double axisZ,
                double rightX, double rightY, double rightZ,
                double distanceMeters
        ) {
            checkLayer(layer);
            if (!Double.isFinite(distanceMeters) || distanceMeters <= 0.0) {
                throw new IllegalArgumentException("distanceMeters muss > 0 sein: " + distanceMeters);
            }
            double dLen = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            double aLen = Math.sqrt(axisX * axisX + axisY * axisY + axisZ * axisZ);
            if (dLen < 1e-12 || aLen < 1e-12) {
                throw new IllegalArgumentException("Richtungs- und Achsenvektor dürfen nicht null sein");
            }
            double dx = dirX / dLen;
            double dy = dirY / dLen;
            double dz = dirZ / dLen;
            double ax = axisX / aLen;
            double ay = axisY / aLen;
            double az = axisZ / aLen;

            double cosV = clamp(dx * ax + dy * ay + dz * az, -1.0, 1.0);
            double verticalDeg = Math.toDegrees(Math.acos(cosV));

            double rx = rightX - (rightX * ax + rightY * ay + rightZ * az) * ax;
            double ry = rightY - (rightX * ax + rightY * ay + rightZ * az) * ay;
            double rz = rightZ - (rightX * ax + rightY * ay + rightZ * az) * az;
            double rLen = Math.sqrt(rx * rx + ry * ry + rz * rz);
            double horizontalDeg = 0.0;
            if (rLen > 1e-12) {
                rx /= rLen;
                ry /= rLen;
                rz /= rLen;
                double bx = ay * rz - az * ry;
                double by = az * rx - ax * rz;
                double bz = ax * ry - ay * rx;
                double px = dx * rx + dy * ry + dz * rz;
                double py = dx * bx + dy * by + dz * bz;
                if (px * px + py * py > 1e-16) {
                    horizontalDeg = normalize360(Math.toDegrees(Math.atan2(py, px)));
                }
            }
            double candela = sampleCandela(layer, verticalDeg, horizontalDeg);
            return candela / (distanceMeters * distanceMeters);
        }

        private void checkLayer(int layer) {
            if (layer < 0 || layer >= layerCount) {
                throw new IndexOutOfBoundsException("Ungültige Profil-Ebene: " + layer);
            }
        }
    }

    private IesProfileLoader() {
    }

    /**
     * Parst eine IES-LM-63-Textdatei mit {@code TILT=NONE}.
     *
     * @param source Inhalt der {@code .ies}-Datei
     * @return geparstes Lichtprofil
     * @throws IllegalArgumentException bei ungültiger Struktur, nicht unterstütztem TILT oder fehlenden Daten
     */
    public static IesProfile parse(String source) {
        Objects.requireNonNull(source, "source");
        String[] lines = source.split("\\r?\\n");
        String header = "";
        Map<String, String> metadata = new LinkedHashMap<>();
        int tiltLineIndex = -1;

        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.startsWith("TILT=")) {
                if (!"TILT=NONE".equalsIgnoreCase(trimmed)) {
                    throw new IllegalArgumentException("Nur TILT=NONE wird unterstützt, gefunden: " + trimmed);
                }
                tiltLineIndex = i;
                break;
            }
            if (header.isEmpty() && !trimmed.startsWith("[")) {
                header = trimmed;
            } else if (trimmed.startsWith("[")) {
                int close = trimmed.indexOf(']');
                if (close > 1) {
                    String key = trimmed.substring(1, close).trim();
                    String value = trimmed.substring(close + 1).trim();
                    metadata.merge(key, value, (a, b) -> a + "\n" + b);
                }
            }
        }
        if (tiltLineIndex < 0) {
            throw new IllegalArgumentException("Fehlende TILT=NONE-Zeile im IES-Profil");
        }

        List<Double> tokens = new ArrayList<>();
        for (int i = tiltLineIndex + 1; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            for (String part : trimmed.split("[\\s,]+")) {
                if (!part.isEmpty()) {
                    try {
                        tokens.add(Double.parseDouble(part));
                    } catch (NumberFormatException ex) {
                        throw new IllegalArgumentException("Ungültiger Zahlenwert im IES-Profil: " + part, ex);
                    }
                }
            }
        }

        if (tokens.size() < 13) {
            throw new IllegalArgumentException("IES-Kopfdaten unvollständig (" + tokens.size() + " Werte)");
        }
        int numLamps = (int) Math.round(tokens.get(0));
        double lumensPerLamp = tokens.get(1);
        double candelaMultiplier = tokens.get(2);
        int numV = (int) Math.round(tokens.get(3));
        int numH = (int) Math.round(tokens.get(4));
        int photometricType = (int) Math.round(tokens.get(5));
        int unitsType = (int) Math.round(tokens.get(6));
        double ballastFactor = tokens.get(10);
        double inputWatts = tokens.get(12);

        if (numV < 2 || numH < 1 || candelaMultiplier <= 0.0 || ballastFactor <= 0.0) {
            throw new IllegalArgumentException("Ungültige photometrische Kopfparameter");
        }
        int expected = 13 + numV + numH + numV * numH;
        if (tokens.size() < expected) {
            throw new IllegalArgumentException(
                    "IES-Datenteil zu kurz: erwartet " + expected + ", vorhanden " + tokens.size());
        }

        int cursor = 13;
        double[] verticalAngles = new double[numV];
        for (int i = 0; i < numV; i++) {
            verticalAngles[i] = tokens.get(cursor++);
            if (i > 0 && verticalAngles[i] < verticalAngles[i - 1]) {
                throw new IllegalArgumentException("Vertikalwinkel müssen monoton steigend sein");
            }
        }
        double[] horizontalAngles = new double[numH];
        for (int i = 0; i < numH; i++) {
            horizontalAngles[i] = tokens.get(cursor++);
            if (i > 0 && horizontalAngles[i] < horizontalAngles[i - 1]) {
                throw new IllegalArgumentException("Horizontalwinkel müssen monoton steigend sein");
            }
        }
        double[] candelas = new double[numH * numV];
        for (int i = 0; i < candelas.length; i++) {
            double val = tokens.get(cursor++);
            if (val < 0.0 || !Double.isFinite(val)) {
                throw new IllegalArgumentException("Ungültiger Candela-Wert: " + val);
            }
            candelas[i] = val;
        }

        return new IesProfile(
                header, metadata, numLamps, lumensPerLamp, candelaMultiplier, ballastFactor,
                photometricType, unitsType, inputWatts, verticalAngles, horizontalAngles, candelas);
    }

    /**
     * Packt eine Liste geparster IES-Profile mit Standardauflösung in ein 2D-Profil-Texturarray.
     *
     * @param profiles zu packende Profile (nicht leer)
     * @return gepacktes Texturarray
     */
    public static ProfileTextureArray buildTextureArray(List<IesProfile> profiles) {
        return buildTextureArray(profiles, DEFAULT_VERTICAL_RESOLUTION, DEFAULT_HORIZONTAL_RESOLUTION);
    }

    /**
     * Packt eine Liste geparster IES-Profile mit konfigurierbarer Auflösung in ein 2D-Profil-Texturarray.
     *
     * @param profiles             zu packende Profile (nicht leer)
     * @param verticalResolution   Texel entlang {@code 0°..180°} ({@code >= 2})
     * @param horizontalResolution Texel entlang {@code 0°..360°} ({@code >= 1})
     * @return gepacktes Texturarray
     */
    public static ProfileTextureArray buildTextureArray(
            List<IesProfile> profiles,
            int verticalResolution,
            int horizontalResolution
    ) {
        Objects.requireNonNull(profiles, "profiles");
        if (profiles.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein IES-Profil erforderlich");
        }
        if (verticalResolution < 2 || horizontalResolution < 1) {
            throw new IllegalArgumentException("Ungültige Texturauflösung");
        }
        int layers = profiles.size();
        float[] texels = new float[layers * horizontalResolution * verticalResolution];
        double[] peaks = new double[layers];

        for (int layer = 0; layer < layers; layer++) {
            IesProfile profile = Objects.requireNonNull(profiles.get(layer), "profile");
            peaks[layer] = profile.peakCandela();
            int layerBase = layer * horizontalResolution * verticalResolution;
            for (int y = 0; y < horizontalResolution; y++) {
                double hDeg = horizontalResolution == 1 ? 0.0 : (360.0 * y) / horizontalResolution;
                int rowBase = layerBase + y * verticalResolution;
                for (int x = 0; x < verticalResolution; x++) {
                    double vDeg = (180.0 * x) / (verticalResolution - 1);
                    texels[rowBase + x] = (float) profile.sampleNormalized(vDeg, hDeg);
                }
            }
        }
        return new ProfileTextureArray(verticalResolution, horizontalResolution, layers, texels, peaks);
    }

    private static double foldHorizontalAngle(double deg, double maxAngle) {
        double a = normalize360(deg);
        if (maxAngle <= 90.0 + ANGLE_EPS) {
            if (a > 180.0) {
                a = 360.0 - a;
            }
            if (a > 90.0) {
                a = 180.0 - a;
            }
            return Math.min(a, maxAngle);
        }
        if (maxAngle <= 180.0 + ANGLE_EPS) {
            if (a > 180.0) {
                a = 360.0 - a;
            }
            return Math.min(a, maxAngle);
        }
        return Math.min(a, maxAngle);
    }

    private static int findBracket(double[] sorted, double value) {
        int idx = Arrays.binarySearch(sorted, value);
        if (idx >= 0) {
            return Math.min(idx, sorted.length - 1);
        }
        int insertion = -idx - 1;
        return Math.max(0, Math.min(insertion - 1, sorted.length - 2));
    }

    private static double normalize360(double deg) {
        double r = deg % 360.0;
        return r < 0.0 ? r + 360.0 : r;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
