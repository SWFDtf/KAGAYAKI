package de.swfdtf.graphics;

/**
 * Studio-Relighting-Optimierer ({@code #1815}): passt die Intensitäten von Studio-Lichtern per Gradientenabstieg so an
 * ein Ziel-Moodboard an, dass der mittlere relative Helligkeitsfehler unter {@link #TARGET_RELATIVE_ERROR} fällt.
 *
 * <p>Das Beleuchtungsmodell ist Lambert mit quadratischem Abstandsabfall: Ein Oberflächenpunkt {@code x} mit Normale
 * {@code n} erhält von einem Licht an Position {@code p} den Beitrag {@code max(0, n · l) / d²} mit
 * {@code l = (p − x) / d} und {@code d = |p − x|}. Die Helligkeit ist die Summe dieser Beiträge, gewichtet mit den
 * Lichtintensitäten. Die Klasse arbeitet auf vorberechneten Basiswerten ({@link #basisFor}) und ist CPU-seitig, nicht
 * an den Shader-Pfad angebunden. Lichtpositionen und Probe-Gewichte werden nicht optimiert.</p>
 */
public final class RelightOptimizer {

    /** Maximale Anzahl Gradientenschritte. */
    public static final int MAX_ITERATIONS = 200;

    /** Zielwert des mittleren absoluten Fehlers, bezogen auf die mittlere Zielhelligkeit. */
    public static final double TARGET_RELATIVE_ERROR = 0.05;

    private final double[][] basis;
    private final double[] target;
    private final double learningRate;
    private final double[] intensities;

    /**
     * Ergebnis der Optimierung.
     *
     * @param intensities gefundene Lichtintensitäten, je Licht ein Eintrag
     * @param relativeError mittlerer absoluter Fehler geteilt durch die mittlere Zielhelligkeit
     * @param iterations benötigte Gradientenschritte
     * @param converged true, wenn {@code relativeError < TARGET_RELATIVE_ERROR} erreicht wurde
     */
    public record Result(double[] intensities, double relativeError, int iterations, boolean converged) {

        /**
         * Erstellt das Ergebnis mit einer Kopie der Intensitäten.
         *
         * @param intensities gefundene Lichtintensitäten
         * @param relativeError relativer Fehler nach der Optimierung
         * @param iterations Anzahl der Schritte
         * @param converged Konvergenzflag
         */
        public Result {
            intensities = intensities.clone();
        }

        /**
         * Liefert eine Kopie der Lichtintensitäten.
         *
         * @return Intensitäten je Licht
         */
        @Override
        public double[] intensities() {
            return intensities.clone();
        }
    }

    /**
     * Erstellt den Optimierer.
     *
     * @param basis Basiswerte {@code [Oberflächenpunkt][Licht]} aus {@link #basisFor}
     * @param target Zielhelligkeit je Oberflächenpunkt, gleiche Länge wie {@code basis}
     * @param initialIntensities Startintensitäten je Licht, gleiche Länge wie die Zeilen von {@code basis}
     * @param learningRate Schrittweite, endlich und positiv; {@link #safeLearningRate} liefert eine stabile Wahl
     * @throws IllegalArgumentException bei inkonsistenten Dimensionen, leerem Ziel mit Nullhelligkeit oder
     *     ungültiger Schrittweite
     */
    public RelightOptimizer(double[][] basis, double[] target, double[] initialIntensities, double learningRate) {
        if (basis == null || target == null || basis.length == 0 || basis.length != target.length) {
            throw new IllegalArgumentException("Basis und Ziel müssen gleich lang und nicht leer sein");
        }
        int lights = basis[0].length;
        if (lights == 0 || initialIntensities == null || initialIntensities.length != lights) {
            throw new IllegalArgumentException("Je Licht genau eine Startintensität nötig");
        }
        for (double[] row : basis) {
            if (row == null || row.length != lights) {
                throw new IllegalArgumentException("Basis muss rechteckig sein");
            }
        }
        if (!(learningRate > 0 && Double.isFinite(learningRate))) {
            throw new IllegalArgumentException("learningRate muss endlich und positiv sein");
        }
        double sum = 0;
        for (double t : target) {
            sum += Math.abs(t);
        }
        if (sum <= 0) {
            throw new IllegalArgumentException("Das Ziel darf nicht durchgehend schwarz sein");
        }
        this.basis = copy(basis);
        this.target = target.clone();
        this.learningRate = learningRate;
        this.intensities = initialIntensities.clone();
    }

    /**
     * Berechnet die Basiswerte {@code n · l / d²} je Oberflächenpunkt und Licht.
     *
     * @param points Oberflächenpunkte {@code [Punkt][x, y, z]}
     * @param normals Normalen {@code [Punkt][x, y, z]}, Länge wie {@code points}, Vektoren nicht null
     * @param lights Lichtpositionen {@code [Licht][x, y, z]}
     * @return Basiswerte {@code [Punkt][Licht]}
     * @throws IllegalArgumentException bei ungleichen Längen oder Punkten am Licht selbst
     */
    public static double[][] basisFor(double[][] points, double[][] normals, double[][] lights) {
        if (points == null || normals == null || lights == null || points.length != normals.length) {
            throw new IllegalArgumentException("Punkte und Normalen müssen gleich lang sein");
        }
        double[][] result = new double[points.length][lights.length];
        for (int i = 0; i < points.length; i++) {
            for (int k = 0; k < lights.length; k++) {
                double dx = lights[k][0] - points[i][0];
                double dy = lights[k][1] - points[i][1];
                double dz = lights[k][2] - points[i][2];
                double d2 = dx * dx + dy * dy + dz * dz;
                if (d2 <= 0) {
                    throw new IllegalArgumentException("Ein Punkt liegt genau auf einem Licht");
                }
                double d = Math.sqrt(d2);
                double cos = (normals[i][0] * dx + normals[i][1] * dy + normals[i][2] * dz) / d;
                result[i][k] = Math.max(0, cos) / d2;
            }
        }
        return result;
    }

    /**
     * Stabile Schrittweite für den Gradientenabstieg. Der größte Eigenwert der Hesse-Matrix {@code (2 / N) · BᵀB}
     * ist höchstens ihre Spur {@code (2 / N) · ||B||²_F}; daher ist {@code 0.5 · N / ||B||²_F} stets unterhalb der
     * Stabilitätsgrenze. Die Schrittweite wird nicht nach oben begrenzt, da flache Richtungen sonst zu langsam
     * konvergieren.
     *
     * @param basis Basiswerte aus {@link #basisFor}
     * @return positive Schrittweite
     * @throws IllegalArgumentException bei Basis ohne Beitrag
     */
    public static double safeLearningRate(double[][] basis) {
        double frob = 0;
        for (double[] row : basis) {
            for (double v : row) {
                frob += v * v;
            }
        }
        if (frob <= 0) {
            throw new IllegalArgumentException("Basis ohne Beitrag");
        }
        return 0.5 * basis.length / frob;
    }

    /**
     * Mittlerer absoluter Fehler geteilt durch die mittlere Zielhelligkeit für die aktuellen Intensitäten.
     *
     * @return relativer Fehler
     */
    public double relativeError() {
        double err = 0;
        double ref = 0;
        for (int i = 0; i < basis.length; i++) {
            err += Math.abs(predict(i) - target[i]);
            ref += Math.abs(target[i]);
        }
        return err / ref;
    }

    /**
     * Führt den Gradientenabstieg aus, bis der relative Fehler das Ziel erreicht oder {@link #MAX_ITERATIONS}
     * erschöpft ist.
     *
     * @return Ergebnis mit Intensitäten, Fehler und Iterationszahl
     */
    public Result optimize() {
        int iterations = 0;
        double error = relativeError();
        double scale = 2.0 / basis.length;
        while (iterations < MAX_ITERATIONS && error >= TARGET_RELATIVE_ERROR) {
            double[] grad = new double[intensities.length];
            for (int i = 0; i < basis.length; i++) {
                double residual = predict(i) - target[i];
                for (int k = 0; k < grad.length; k++) {
                    grad[k] += residual * basis[i][k];
                }
            }
            for (int k = 0; k < intensities.length; k++) {
                intensities[k] -= learningRate * scale * grad[k];
            }
            iterations++;
            error = relativeError();
        }
        return new Result(intensities, error, iterations, error < TARGET_RELATIVE_ERROR);
    }

    private double predict(int sample) {
        double value = 0;
        for (int k = 0; k < intensities.length; k++) {
            value += intensities[k] * basis[sample][k];
        }
        return value;
    }

    private static double[][] copy(double[][] source) {
        double[][] copy = new double[source.length][];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i].clone();
        }
        return copy;
    }
}
