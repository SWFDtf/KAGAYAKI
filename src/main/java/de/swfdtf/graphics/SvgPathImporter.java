package de.swfdtf.graphics;

/**
 * Importer für SVG-Pfaddaten mit den Befehlen {@code M, L, Q, C, A, Z} (absolut und relativ) nach
 * {@link SplinePath2D} ({@code #1178}).
 *
 * <p>Elliptische Bögen werden nach der SVG-Spezifikation (Endpunkt- in Mittelpunktsparametrisierung) berechnet und in
 * kubische Segmente von höchstens 90 Grad zerlegt. Flags der Bogenbefehle dürfen ohne Trennzeichen geschrieben werden.
 * Andere Befehle wie {@code H, V, S, T} werden abgelehnt.
 */
public final class SvgPathImporter {

    private static final double HALF_PI = Math.PI / 2.0;

    private final String data;
    private int pos;
    private double curX;
    private double curY;
    private double subX;
    private double subY;

    private SvgPathImporter(String data) {
        this.data = data;
    }

    /**
     * Parst SVG-Pfaddaten in einen Spline-Pfad.
     *
     * @param d SVG-Attribut {@code d}
     * @return geparster Pfad
     * @throws IllegalArgumentException bei unbekannten Befehlen oder fehlerhaften Argumenten
     */
    public static SplinePath2D parse(String d) {
        SvgPathImporter importer = new SvgPathImporter(d);
        SplinePath2D path = new SplinePath2D();
        importer.run(path);
        return path;
    }

    private void run(SplinePath2D path) {
        char command = 0;
        while (true) {
            skipSeparators();
            if (pos >= data.length()) {
                return;
            }
            char c = data.charAt(pos);
            if (Character.isLetter(c)) {
                command = c;
                pos++;
                if (command != 'Z' && command != 'z') {
                    continue;
                }
                closeSubpath(path);
                continue;
            }
            if (command == 0) {
                throw new IllegalArgumentException("Pfad beginnt nicht mit einem Befehl");
            }
            applyCommand(path, command);
        }
    }

    private void applyCommand(SplinePath2D path, char command) {
        boolean rel = Character.isLowerCase(command);
        double ox = rel ? curX : 0.0;
        double oy = rel ? curY : 0.0;
        switch (Character.toUpperCase(command)) {
            case 'M' -> {
                double x = readNumber() + ox;
                double y = readNumber() + oy;
                path.moveTo(x, y);
                setCurrent(x, y, true);
                // Folgepaare nach M gelten als L
                command = rel ? 'l' : 'L';
                if (hasNumberAhead()) {
                    applyCommand(path, command);
                }
            }
            case 'L' -> {
                double x = readNumber() + ox;
                double y = readNumber() + oy;
                path.lineTo(x, y);
                setCurrent(x, y, false);
            }
            case 'Q' -> {
                double cx = readNumber() + ox;
                double cy = readNumber() + oy;
                double x = readNumber() + ox;
                double y = readNumber() + oy;
                path.quadTo(cx, cy, x, y);
                setCurrent(x, y, false);
            }
            case 'C' -> {
                double c1x = readNumber() + ox;
                double c1y = readNumber() + oy;
                double c2x = readNumber() + ox;
                double c2y = readNumber() + oy;
                double x = readNumber() + ox;
                double y = readNumber() + oy;
                path.cubicTo(c1x, c1y, c2x, c2y, x, y);
                setCurrent(x, y, false);
            }
            case 'A' -> {
                double rx = readNumber();
                double ry = readNumber();
                double rotation = readNumber();
                boolean largeArc = readFlag();
                boolean sweep = readFlag();
                double x = readNumber() + ox;
                double y = readNumber() + oy;
                arcTo(path, rx, ry, rotation, largeArc, sweep, x, y);
                setCurrent(x, y, false);
            }
            default -> throw new IllegalArgumentException("Nicht unterstützter SVG-Befehl: " + command);
        }
        if (hasNumberAhead() && Character.toUpperCase(command) != 'M') {
            applyCommand(path, command);
        }
    }

    private void closeSubpath(SplinePath2D path) {
        path.lineTo(subX, subY);
        curX = subX;
        curY = subY;
    }

    private void setCurrent(double x, double y, boolean startsSubpath) {
        curX = x;
        curY = y;
        if (startsSubpath) {
            subX = x;
            subY = y;
        }
    }

    private void arcTo(SplinePath2D path, double rxIn, double ryIn, double phiDeg, boolean fA, boolean fS,
                       double x2, double y2) {
        double x1 = curX;
        double y1 = curY;
        if (x1 == x2 && y1 == y2) {
            return;
        }
        double rx = Math.abs(rxIn);
        double ry = Math.abs(ryIn);
        if (rx == 0.0 || ry == 0.0) {
            path.lineTo(x2, y2);
            return;
        }
        double phi = Math.toRadians(phiDeg);
        double cosPhi = Math.cos(phi);
        double sinPhi = Math.sin(phi);
        double dx2 = (x1 - x2) / 2.0;
        double dy2 = (y1 - y2) / 2.0;
        double x1p = cosPhi * dx2 + sinPhi * dy2;
        double y1p = -sinPhi * dx2 + cosPhi * dy2;
        double lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry);
        if (lambda > 1.0) {
            double scale = Math.sqrt(lambda);
            rx *= scale;
            ry *= scale;
        }
        double rx2 = rx * rx;
        double ry2 = ry * ry;
        double num = rx2 * ry2 - rx2 * y1p * y1p - ry2 * x1p * x1p;
        double den = rx2 * y1p * y1p + ry2 * x1p * x1p;
        double coef = Math.sqrt(Math.max(0.0, num / den));
        if (fA == fS) {
            coef = -coef;
        }
        double cxp = coef * rx * y1p / ry;
        double cyp = -coef * ry * x1p / rx;
        double cx = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2.0;
        double cy = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2.0;
        double ux = (x1p - cxp) / rx;
        double uy = (y1p - cyp) / ry;
        double vx = (-x1p - cxp) / rx;
        double vy = (-y1p - cyp) / ry;
        double theta1 = angle(1.0, 0.0, ux, uy);
        double dTheta = angle(ux, uy, vx, vy);
        if (!fS && dTheta > 0.0) {
            dTheta -= 2.0 * Math.PI;
        } else if (fS && dTheta < 0.0) {
            dTheta += 2.0 * Math.PI;
        }
        int segments = (int) Math.ceil(Math.abs(dTheta) / HALF_PI);
        double delta = dTheta / segments;
        double alpha = 4.0 / 3.0 * Math.tan(delta / 4.0);
        double theta = theta1;
        for (int i = 1; i <= segments; i++) {
            double next = theta + delta;
            double[] p1 = ellipsePoint(cx, cy, rx, ry, cosPhi, sinPhi, theta);
            double[] d1 = ellipseDerivative(rx, ry, cosPhi, sinPhi, theta);
            double[] p2 = ellipsePoint(cx, cy, rx, ry, cosPhi, sinPhi, next);
            double[] d2 = ellipseDerivative(rx, ry, cosPhi, sinPhi, next);
            double ex = i == segments ? x2 : p2[0];
            double ey = i == segments ? y2 : p2[1];
            path.cubicTo(p1[0] + alpha * d1[0], p1[1] + alpha * d1[1],
                    p2[0] - alpha * d2[0], p2[1] - alpha * d2[1], ex, ey);
            theta = next;
        }
    }

    private static double[] ellipsePoint(double cx, double cy, double rx, double ry, double cosPhi, double sinPhi,
                                         double theta) {
        double c = Math.cos(theta);
        double s = Math.sin(theta);
        return new double[] {
            cx + rx * c * cosPhi - ry * s * sinPhi,
            cy + rx * c * sinPhi + ry * s * cosPhi
        };
    }

    private static double[] ellipseDerivative(double rx, double ry, double cosPhi, double sinPhi, double theta) {
        double c = Math.cos(theta);
        double s = Math.sin(theta);
        return new double[] {
            -rx * s * cosPhi - ry * c * sinPhi,
            -rx * s * sinPhi + ry * c * cosPhi
        };
    }

    private static double angle(double ux, double uy, double vx, double vy) {
        double dot = ux * vx + uy * vy;
        double len = Math.hypot(ux, uy) * Math.hypot(vx, vy);
        double value = Math.acos(Math.max(-1.0, Math.min(1.0, dot / len)));
        return ux * vy - uy * vx < 0.0 ? -value : value;
    }

    private void skipSeparators() {
        while (pos < data.length()) {
            char c = data.charAt(pos);
            if (c == ' ' || c == ',' || c == '\t' || c == '\n' || c == '\r') {
                pos++;
            } else {
                return;
            }
        }
    }

    private boolean hasNumberAhead() {
        skipSeparators();
        if (pos >= data.length()) {
            return false;
        }
        char c = data.charAt(pos);
        return c == '-' || c == '+' || c == '.' || Character.isDigit(c);
    }

    private boolean readFlag() {
        skipSeparators();
        if (pos >= data.length()) {
            throw new IllegalArgumentException("Bogenflag fehlt");
        }
        char c = data.charAt(pos);
        if (c != '0' && c != '1') {
            throw new IllegalArgumentException("Bogenflag muss 0 oder 1 sein");
        }
        pos++;
        return c == '1';
    }

    private double readNumber() {
        skipSeparators();
        int start = pos;
        if (pos < data.length() && (data.charAt(pos) == '-' || data.charAt(pos) == '+')) {
            pos++;
        }
        boolean digits = false;
        while (pos < data.length() && Character.isDigit(data.charAt(pos))) {
            pos++;
            digits = true;
        }
        if (pos < data.length() && data.charAt(pos) == '.') {
            pos++;
            while (pos < data.length() && Character.isDigit(data.charAt(pos))) {
                pos++;
                digits = true;
            }
        }
        if (!digits) {
            throw new IllegalArgumentException("Zahl erwartet an Position " + start);
        }
        if (pos < data.length() && (data.charAt(pos) == 'e' || data.charAt(pos) == 'E')) {
            int save = pos;
            pos++;
            if (pos < data.length() && (data.charAt(pos) == '-' || data.charAt(pos) == '+')) {
                pos++;
            }
            if (pos < data.length() && Character.isDigit(data.charAt(pos))) {
                while (pos < data.length() && Character.isDigit(data.charAt(pos))) {
                    pos++;
                }
            } else {
                pos = save;
            }
        }
        return Double.parseDouble(data.substring(start, pos));
    }
}
