package de.swfdtf.math;

/**
 * Deterministische, allokationsfreie 2D-Kinematik-, Spline- und Vektor-Mathematik ({@code #1027}).
 *
 * <p>Alle Typen sind veränderliche {@code double}-Container ({@link Vec2}, {@link Mat3x2}, {@link Rotor2D},
 * {@link Kinematic2D}); Operationen schreiben in das Zielobjekt und liefern es zurück, sodass Hot-Loops ohne
 * Heap-Allokation laufen. Reproduzierbarkeit über JVM-Plattformen: ausschließlich IEEE-754-Grundoperationen
 * ({@code + - * /}, seit Java 17 durchgehend {@code strictfp}), das korrekt gerundete {@link Math#sqrt(double)},
 * {@link Math#rint(double)} und eigene fdlibm-Polynomkerne für {@link #sin(double)}, {@link #cos(double)} und
 * {@link #atan2(double, double)}; kein FMA, keine Intrinsics wie {@code Math.sin}, keine Reduktionen mit
 * plattformabhängiger Reihenfolge. Damit sind die Bitmuster unabhängig von CPU (ARM64/x64), JIT-Stufe und
 * Betriebssystem. Die eigenen Trigonometriekerne vermeiden zudem die Hilfsarrays, die {@link StrictMath} in Java 21
 * bei der Argumentreduktion anlegt.</p>
 */
public final class KagayakiMath2D {

    private static final long FNV_OFFSET = 0xcbf29ce484222325L;
    private static final long FNV_PRIME = 0x100000001b3L;

    private KagayakiMath2D() {
    }

    // ---- Vektor ----

    /** Veränderlicher 2D-Vektor. */
    public static final class Vec2 {
        /** X-Komponente. */
        public double x;
        /** Y-Komponente. */
        public double y;

        /** Erzeugt den Nullvektor. */
        public Vec2() {
        }

        /**
         * Erzeugt einen Vektor.
         *
         * @param x X-Komponente
         * @param y Y-Komponente
         */
        public Vec2(double x, double y) {
            this.x = x;
            this.y = y;
        }

        /**
         * Setzt die Komponenten.
         *
         * @param nx X
         * @param ny Y
         * @return {@code this}
         */
        public Vec2 set(double nx, double ny) {
            x = nx;
            y = ny;
            return this;
        }

        /**
         * Kopiert einen Vektor.
         *
         * @param v Quelle
         * @return {@code this}
         */
        public Vec2 set(Vec2 v) {
            x = v.x;
            y = v.y;
            return this;
        }

        /**
         * Addiert einen Vektor.
         *
         * @param v Summand
         * @return {@code this}
         */
        public Vec2 add(Vec2 v) {
            x += v.x;
            y += v.y;
            return this;
        }

        /**
         * Subtrahiert einen Vektor.
         *
         * @param v Subtrahend
         * @return {@code this}
         */
        public Vec2 sub(Vec2 v) {
            x -= v.x;
            y -= v.y;
            return this;
        }

        /**
         * Skaliert den Vektor.
         *
         * @param s Faktor
         * @return {@code this}
         */
        public Vec2 scale(double s) {
            x *= s;
            y *= s;
            return this;
        }

        /**
         * Addiert {@code v * s} (ohne FMA).
         *
         * @param v Vektor
         * @param s Faktor
         * @return {@code this}
         */
        public Vec2 addScaled(Vec2 v, double s) {
            x += v.x * s;
            y += v.y * s;
            return this;
        }

        /**
         * Skalarprodukt.
         *
         * @param v anderer Vektor
         * @return {@code x*v.x + y*v.y}
         */
        public double dot(Vec2 v) {
            return x * v.x + y * v.y;
        }

        /**
         * 2D-Kreuzprodukt (Z-Komponente).
         *
         * @param v anderer Vektor
         * @return {@code x*v.y - y*v.x}
         */
        public double cross(Vec2 v) {
            return x * v.y - y * v.x;
        }

        /**
         * Quadrierte Länge.
         *
         * @return Länge²
         */
        public double lengthSquared() {
            return x * x + y * y;
        }

        /**
         * Länge (korrekt gerundetes {@code sqrt}).
         *
         * @return Länge
         */
        public double length() {
            return Math.sqrt(lengthSquared());
        }

        /**
         * Normiert den Vektor; der Nullvektor bleibt unverändert.
         *
         * @return {@code this}
         */
        public Vec2 normalize() {
            double len = length();
            if (len > 0.0) {
                x /= len;
                y /= len;
            }
            return this;
        }

        /**
         * Dreht um 90° gegen den Uhrzeigersinn.
         *
         * @return {@code this}
         */
        public Vec2 perp() {
            double ox = x;
            x = -y;
            y = ox;
            return this;
        }

        /**
         * Lineare Interpolation {@code a + (b - a) * t} in dieses Objekt.
         *
         * @param a Start
         * @param b Ende
         * @param t Parameter
         * @return {@code this}
         */
        public Vec2 lerp(Vec2 a, Vec2 b, double t) {
            double nx = a.x + (b.x - a.x) * t;
            double ny = a.y + (b.y - a.y) * t;
            x = nx;
            y = ny;
            return this;
        }

        @Override
        public String toString() {
            return "Vec2(" + x + ", " + y + ")";
        }
    }

    // ---- Rotor ----

    /** Normierter 2D-Rotor {@code s + b·e12} (Drehung um {@code 2·atan2(b, s)}). */
    public static final class Rotor2D {
        /** Skalarteil. */
        public double s = 1.0;
        /** Bivektorteil (e12). */
        public double b;

        /** Erzeugt die Identität. */
        public Rotor2D() {
        }

        /**
         * Setzt den Rotor auf eine Drehung um {@code angle} Radiant.
         *
         * @param angle Winkel
         * @return {@code this}
         */
        public Rotor2D setAngle(double angle) {
            double half = angle * 0.5;
            s = cos(half);
            b = sin(half);
            return this;
        }

        /**
         * Setzt die Identität.
         *
         * @return {@code this}
         */
        public Rotor2D identity() {
            s = 1.0;
            b = 0.0;
            return this;
        }

        /**
         * Kopiert einen Rotor.
         *
         * @param r Quelle
         * @return {@code this}
         */
        public Rotor2D set(Rotor2D r) {
            s = r.s;
            b = r.b;
            return this;
        }

        /**
         * Komposition {@code this = p * q} (erst {@code q}, dann {@code p}; aliasing-sicher).
         *
         * @param p linker Rotor
         * @param q rechter Rotor
         * @return {@code this}
         */
        public Rotor2D mul(Rotor2D p, Rotor2D q) {
            double ns = p.s * q.s - p.b * q.b;
            double nb = p.s * q.b + p.b * q.s;
            s = ns;
            b = nb;
            return this;
        }

        /**
         * Normiert den Rotor.
         *
         * @return {@code this}
         */
        public Rotor2D normalize() {
            double len = Math.sqrt(s * s + b * b);
            if (len > 0.0) {
                s /= len;
                b /= len;
            }
            return this;
        }

        /**
         * Liefert den Drehwinkel in {@code (-2π, 2π]}.
         *
         * @return Winkel in Radiant
         */
        public double angle() {
            return 2.0 * atan2(b, s);
        }

        /**
         * Dreht einen Vektor: {@code out = R v R~}.
         *
         * @param in  Eingabe
         * @param out Ausgabe (darf {@code in} sein)
         * @return {@code out}
         */
        public Vec2 rotate(Vec2 in, Vec2 out) {
            double c = s * s - b * b;
            double sn = 2.0 * s * b;
            double nx = c * in.x - sn * in.y;
            double ny = sn * in.x + c * in.y;
            return out.set(nx, ny);
        }

        /**
         * Normierte lineare Interpolation auf dem kürzeren Weg.
         *
         * @param p Start
         * @param q Ende
         * @param t Parameter
         * @return {@code this}
         */
        public Rotor2D nlerp(Rotor2D p, Rotor2D q, double t) {
            double sign = p.s * q.s + p.b * q.b < 0.0 ? -1.0 : 1.0;
            double ns = p.s + (q.s * sign - p.s) * t;
            double nb = p.b + (q.b * sign - p.b) * t;
            s = ns;
            b = nb;
            return normalize();
        }

        /**
         * Sphärische lineare Interpolation (SLERP) auf dem Einheitskreis, Kürzestweg ({@code #1099}).
         *
         * @param p Start
         * @param q Ende
         * @param t Parameter
         * @return {@code this}
         */
        public Rotor2D slerp(Rotor2D p, Rotor2D q, double t) {
            double sign = p.s * q.s + p.b * q.b < 0.0 ? -1.0 : 1.0;
            double qs = q.s * sign;
            double qb = q.b * sign;
            double cosTheta = Math.min(1.0, Math.abs(p.s * qs + p.b * qb));
            double theta = Math.acos(cosTheta);
            if (theta < 1e-6) {
                return nlerp(p, q, t);
            }
            double sinTheta = Math.sin(theta);
            double w0 = Math.sin((1.0 - t) * theta) / sinTheta;
            double w1 = Math.sin(t * theta) / sinTheta;
            s = w0 * p.s + w1 * qs;
            b = w0 * p.b + w1 * qb;
            return this;
        }

        /**
         * Integriert eine Winkelgeschwindigkeit: {@code this = rot(omega·dt) * this}, danach renormiert.
         *
         * @param omega Winkelgeschwindigkeit (rad/s)
         * @param dt    Zeitschritt
         * @return {@code this}
         */
        public Rotor2D integrate(double omega, double dt) {
            double half = omega * dt * 0.5;
            double ds = cos(half);
            double db = sin(half);
            double ns = ds * s - db * b;
            double nb = ds * b + db * s;
            s = ns;
            b = nb;
            return normalize();
        }
    }

    // ---- Affine Matrix ----

    /** Affine 2D-Matrix {@code [m00 m01 tx; m10 m11 ty]} (implizite Zeile {@code [0 0 1]}). */
    public static final class Mat3x2 {
        /** Element (0,0). */
        public double m00 = 1.0;
        /** Element (0,1). */
        public double m01;
        /** Element (1,0). */
        public double m10;
        /** Element (1,1). */
        public double m11 = 1.0;
        /** Translation X. */
        public double tx;
        /** Translation Y. */
        public double ty;

        /** Erzeugt die Identität. */
        public Mat3x2() {
        }

        /**
         * Setzt die Identität.
         *
         * @return {@code this}
         */
        public Mat3x2 identity() {
            return set(1.0, 0.0, 0.0, 1.0, 0.0, 0.0);
        }

        /**
         * Setzt alle Elemente.
         *
         * @param a00 m00
         * @param a01 m01
         * @param a10 m10
         * @param a11 m11
         * @param x   tx
         * @param y   ty
         * @return {@code this}
         */
        public Mat3x2 set(double a00, double a01, double a10, double a11, double x, double y) {
            m00 = a00;
            m01 = a01;
            m10 = a10;
            m11 = a11;
            tx = x;
            ty = y;
            return this;
        }

        /**
         * Setzt {@code T · R · S} aus Translation, Rotor und Skalierung.
         *
         * @param translation Translation
         * @param rotation    Rotation
         * @param scale       Skalierung
         * @return {@code this}
         */
        public Mat3x2 setTrs(Vec2 translation, Rotor2D rotation, Vec2 scale) {
            double c = rotation.s * rotation.s - rotation.b * rotation.b;
            double sn = 2.0 * rotation.s * rotation.b;
            return set(c * scale.x, -sn * scale.y, sn * scale.x, c * scale.y, translation.x, translation.y);
        }

        /**
         * Matrixprodukt {@code this = a · b} (aliasing-sicher).
         *
         * @param a links
         * @param b rechts
         * @return {@code this}
         */
        public Mat3x2 mul(Mat3x2 a, Mat3x2 b) {
            double n00 = a.m00 * b.m00 + a.m01 * b.m10;
            double n01 = a.m00 * b.m01 + a.m01 * b.m11;
            double n10 = a.m10 * b.m00 + a.m11 * b.m10;
            double n11 = a.m10 * b.m01 + a.m11 * b.m11;
            double nx = a.m00 * b.tx + a.m01 * b.ty + a.tx;
            double ny = a.m10 * b.tx + a.m11 * b.ty + a.ty;
            return set(n00, n01, n10, n11, nx, ny);
        }

        /**
         * Determinante des linearen Teils.
         *
         * @return Determinante
         */
        public double determinant() {
            return m00 * m11 - m01 * m10;
        }

        /**
         * Invertiert {@code src} in dieses Objekt.
         *
         * @param src Quelle (darf {@code this} sein)
         * @return {@code false}, wenn singulär (dann unverändert)
         */
        public boolean invert(Mat3x2 src) {
            double det = src.determinant();
            if (det == 0.0) {
                return false;
            }
            double inv = 1.0 / det;
            double n00 = src.m11 * inv;
            double n01 = -src.m01 * inv;
            double n10 = -src.m10 * inv;
            double n11 = src.m00 * inv;
            double nx = -(n00 * src.tx + n01 * src.ty);
            double ny = -(n10 * src.tx + n11 * src.ty);
            set(n00, n01, n10, n11, nx, ny);
            return true;
        }

        /**
         * Transformiert einen Punkt (mit Translation).
         *
         * @param in  Eingabe
         * @param out Ausgabe (darf {@code in} sein)
         * @return {@code out}
         */
        public Vec2 transformPoint(Vec2 in, Vec2 out) {
            double nx = m00 * in.x + m01 * in.y + tx;
            double ny = m10 * in.x + m11 * in.y + ty;
            return out.set(nx, ny);
        }

        /**
         * Transformiert einen Richtungsvektor (ohne Translation).
         *
         * @param in  Eingabe
         * @param out Ausgabe (darf {@code in} sein)
         * @return {@code out}
         */
        public Vec2 transformVector(Vec2 in, Vec2 out) {
            double nx = m00 * in.x + m01 * in.y;
            double ny = m10 * in.x + m11 * in.y;
            return out.set(nx, ny);
        }
    }

    // ---- Kinematik ----

    /** Kinematischer Starrkörperzustand mit semi-implizitem Euler-Integrator. */
    public static final class Kinematic2D {
        /** Position. */
        public final Vec2 position = new Vec2();
        /** Lineare Geschwindigkeit. */
        public final Vec2 velocity = new Vec2();
        /** Orientierung. */
        public final Rotor2D rotation = new Rotor2D();
        /** Winkelgeschwindigkeit (rad/s). */
        public double angularVelocity;
        /** Lineare Dämpfung pro Sekunde ({@code 0} = keine). */
        public double linearDamping;

        /** Erzeugt einen ruhenden Körper im Ursprung. */
        public Kinematic2D() {
        }

        /**
         * Integriert einen Schritt: {@code v += a·dt}, Dämpfung, {@code x += v·dt}, {@code ω += α·dt},
         * Orientierung per Rotor.
         *
         * @param acceleration        Beschleunigung
         * @param angularAcceleration Winkelbeschleunigung
         * @param dt                  Zeitschritt
         */
        public void step(Vec2 acceleration, double angularAcceleration, double dt) {
            velocity.addScaled(acceleration, dt);
            if (linearDamping != 0.0) {
                velocity.scale(1.0 / (1.0 + linearDamping * dt));
            }
            position.addScaled(velocity, dt);
            angularVelocity += angularAcceleration * dt;
            rotation.integrate(angularVelocity, dt);
        }
    }

    // ---- Kurvenkerne ----

    /**
     * Kubische Bézier-Kurve (Bernstein-Form, feste Auswertungsreihenfolge).
     *
     * @param p0 Start
     * @param p1 Kontrollpunkt 1
     * @param p2 Kontrollpunkt 2
     * @param p3 Ende
     * @param t  Parameter in {@code [0, 1]}
     * @return Kurvenwert
     */
    public static double cubicBezier(double p0, double p1, double p2, double p3, double t) {
        double u = 1.0 - t;
        double uu = u * u;
        double tt = t * t;
        return uu * u * p0 + 3.0 * uu * t * p1 + 3.0 * u * tt * p2 + tt * t * p3;
    }

    /**
     * Kubische Bézier-Kurve für Vektoren.
     *
     * @param p0  Start
     * @param p1  Kontrollpunkt 1
     * @param p2  Kontrollpunkt 2
     * @param p3  Ende
     * @param t   Parameter
     * @param out Ausgabe
     * @return {@code out}
     */
    public static Vec2 cubicBezier(Vec2 p0, Vec2 p1, Vec2 p2, Vec2 p3, double t, Vec2 out) {
        return out.set(cubicBezier(p0.x, p1.x, p2.x, p3.x, t), cubicBezier(p0.y, p1.y, p2.y, p3.y, t));
    }

    /**
     * Ableitung der kubischen Bézier-Kurve (Tangente).
     *
     * @param p0 Start
     * @param p1 Kontrollpunkt 1
     * @param p2 Kontrollpunkt 2
     * @param p3 Ende
     * @param t  Parameter
     * @return Ableitung
     */
    public static double cubicBezierDerivative(double p0, double p1, double p2, double p3, double t) {
        double u = 1.0 - t;
        return 3.0 * u * u * (p1 - p0) + 6.0 * u * t * (p2 - p1) + 3.0 * t * t * (p3 - p2);
    }

    /**
     * Quadratische Bézier-Kurve für Vektoren.
     *
     * @param p0  Start
     * @param p1  Kontrollpunkt
     * @param p2  Ende
     * @param t   Parameter
     * @param out Ausgabe
     * @return {@code out}
     */
    public static Vec2 quadraticBezier(Vec2 p0, Vec2 p1, Vec2 p2, double t, Vec2 out) {
        double u = 1.0 - t;
        double a = u * u;
        double b = 2.0 * u * t;
        double c = t * t;
        return out.set(a * p0.x + b * p1.x + c * p2.x, a * p0.y + b * p1.y + c * p2.y);
    }

    /**
     * Uniforme Catmull-Rom-Spline zwischen {@code p1} und {@code p2}.
     *
     * @param p0 vorheriger Punkt
     * @param p1 Segmentstart
     * @param p2 Segmentende
     * @param p3 nächster Punkt
     * @param t  Parameter
     * @return Kurvenwert
     */
    public static double catmullRom(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * ((2.0 * p1) + (-p0 + p2) * t + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2
                + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3);
    }

    /**
     * Uniforme Catmull-Rom-Spline für Vektoren.
     *
     * @param p0  vorheriger Punkt
     * @param p1  Segmentstart
     * @param p2  Segmentende
     * @param p3  nächster Punkt
     * @param t   Parameter
     * @param out Ausgabe
     * @return {@code out}
     */
    public static Vec2 catmullRom(Vec2 p0, Vec2 p1, Vec2 p2, Vec2 p3, double t, Vec2 out) {
        return out.set(catmullRom(p0.x, p1.x, p2.x, p3.x, t), catmullRom(p0.y, p1.y, p2.y, p3.y, t));
    }

    /**
     * Kubische Hermite-Interpolation.
     *
     * @param p0 Start
     * @param m0 Starttangente
     * @param p1 Ende
     * @param m1 Endtangente
     * @param t  Parameter
     * @return Kurvenwert
     */
    public static double hermite(double p0, double m0, double p1, double m1, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return (2.0 * t3 - 3.0 * t2 + 1.0) * p0 + (t3 - 2.0 * t2 + t) * m0 + (-2.0 * t3 + 3.0 * t2) * p1
                + (t3 - t2) * m1;
    }

    // ---- Deterministische Trigonometrie (fdlibm-Kerne) ----

    private static final double INV_PIO2 = 6.36619772367581382433e-01;
    private static final double PIO2_1 = 1.57079632673412561417e+00;
    private static final double PIO2_2 = 6.07710050630396597660e-11;
    private static final double PIO2_3 = 2.02226624871116645580e-21;
    private static final double REDUCTION_LIMIT = 823_549.6;
    private static final double S1 = -1.66666666666666324348e-01;
    private static final double S2 = 8.33333333332248946124e-03;
    private static final double S3 = -1.98412698298579493134e-04;
    private static final double S4 = 2.75573137070700676789e-06;
    private static final double S5 = -2.50507602534068634195e-08;
    private static final double S6 = 1.58969099521155010221e-10;
    private static final double C1 = 4.16666666666666019037e-02;
    private static final double C2 = -1.38888888888741095749e-03;
    private static final double C3 = 2.48015872894767294178e-05;
    private static final double C4 = -2.75573143513906633035e-07;
    private static final double C5 = 2.08757232129817482790e-09;
    private static final double C6 = -1.13596475577881948265e-11;
    private static final double[] ATAN_HI = {
        4.63647609000806093515e-01, 7.85398163397448278999e-01, 9.82793723247329054082e-01,
        1.57079632679489655800e+00};
    private static final double[] ATAN_LO = {
        2.26987774529616870924e-17, 3.06161699786838301793e-17, 1.39033110312309984516e-17,
        6.12323399573676603587e-17};
    private static final double[] AT = {
        3.33333333333329318027e-01, -1.99999999998764832476e-01, 1.42857142725034663711e-01,
        -1.11111104054623557880e-01, 9.09088713343650656196e-02, -7.69187620504482999495e-02,
        6.66107313738753120669e-02, -5.83357013379057348645e-02, 4.97687799461593236017e-02,
        -3.65315727442169155270e-02, 1.62858201153657823623e-02};
    private static final double PI = 3.1415926535897931160e+00;
    private static final double PI_LO = 1.2246467991473531772e-16;

    /**
     * Deterministischer Sinus (fdlibm-Polynom, Cody-Waite-Reduktion für {@code |x| < 823549}; darüber
     * {@link StrictMath#sin(double)}).
     *
     * @param x Winkel in Radiant
     * @return {@code sin(x)} (Fehler wenige ULP)
     */
    public static double sin(double x) {
        return sinCos(x, 0);
    }

    /**
     * Deterministischer Kosinus (siehe {@link #sin(double)}).
     *
     * @param x Winkel in Radiant
     * @return {@code cos(x)}
     */
    public static double cos(double x) {
        return sinCos(x, 1);
    }

    private static double sinCos(double x, int quadrantShift) {
        if (!(Math.abs(x) < REDUCTION_LIMIT)) {
            return quadrantShift == 0 ? StrictMath.sin(x) : StrictMath.cos(x);
        }
        double k = Math.rint(x * INV_PIO2);
        double r = x - k * PIO2_1;
        r = r - k * PIO2_2;
        r = r - k * PIO2_3;
        int q = (int) (((long) k + quadrantShift) & 3L);
        return switch (q) {
            case 0 -> kernelSin(r);
            case 1 -> kernelCos(r);
            case 2 -> -kernelSin(r);
            default -> -kernelCos(r);
        };
    }

    private static double kernelSin(double x) {
        double z = x * x;
        double v = z * x;
        double r = S2 + z * (S3 + z * (S4 + z * (S5 + z * S6)));
        return x + v * (S1 + z * r);
    }

    private static double kernelCos(double x) {
        double z = x * x;
        double r = z * (C1 + z * (C2 + z * (C3 + z * (C4 + z * (C5 + z * C6)))));
        return 1.0 - (0.5 * z - z * r);
    }

    /**
     * Deterministischer Arkustangens (fdlibm-Kern).
     *
     * @param x Argument
     * @return {@code atan(x)} in {@code [-π/2, π/2]}
     */
    public static double atan(double x) {
        if (Double.isNaN(x)) {
            return x;
        }
        double ax = Math.abs(x);
        if (ax >= 7.378697629483821e19) {
            return Math.copySign(ATAN_HI[3] + ATAN_LO[3], x);
        }
        int id;
        if (ax < 0.4375) {
            if (ax < 1.862645149230957e-9) {
                return x;
            }
            id = -1;
        } else if (ax < 1.1875) {
            if (ax < 0.6875) {
                id = 0;
                ax = (2.0 * ax - 1.0) / (2.0 + ax);
            } else {
                id = 1;
                ax = (ax - 1.0) / (ax + 1.0);
            }
        } else if (ax < 2.4375) {
            id = 2;
            ax = (ax - 1.5) / (1.0 + 1.5 * ax);
        } else {
            id = 3;
            ax = -1.0 / ax;
        }
        double z = ax * ax;
        double w = z * z;
        double s1 = z * (AT[0] + w * (AT[2] + w * (AT[4] + w * (AT[6] + w * (AT[8] + w * AT[10])))));
        double s2 = w * (AT[1] + w * (AT[3] + w * (AT[5] + w * (AT[7] + w * AT[9]))));
        if (id < 0) {
            return x - x * (s1 + s2);
        }
        double res = ATAN_HI[id] - ((ax * (s1 + s2) - ATAN_LO[id]) - ax);
        return x < 0.0 ? -res : res;
    }

    /**
     * Deterministischer {@code atan2} mit IEEE-Sonderfällen (Nullen mit Vorzeichen, Unendlich, NaN).
     *
     * @param y Ordinate
     * @param x Abszisse
     * @return Winkel in {@code [-π, π]}
     */
    public static double atan2(double y, double x) {
        if (Double.isNaN(x) || Double.isNaN(y)) {
            return Double.NaN;
        }
        if (Double.isInfinite(x)) {
            if (Double.isInfinite(y)) {
                return Math.copySign(x > 0.0 ? PI / 4.0 : 3.0 * PI / 4.0, y);
            }
            return x > 0.0 ? Math.copySign(0.0, y) : Math.copySign(PI, y);
        }
        if (Double.isInfinite(y) || x == 0.0 && y != 0.0) {
            return Math.copySign(PI / 2.0, y);
        }
        if (y == 0.0) {
            boolean negativeX = x < 0.0 || (x == 0.0 && Double.doubleToRawLongBits(x) != 0L);
            return negativeX ? Math.copySign(PI, y) : y;
        }
        double z = atan(Math.abs(y / x));
        if (x > 0.0) {
            return Math.copySign(z, y);
        }
        return Math.copySign(PI - (z - PI_LO), y);
    }

    // ---- Hashing ----

    /**
     * Startwert für {@link #hash(long, double)}.
     *
     * @return FNV-1a-Offset
     */
    public static long hashSeed() {
        return FNV_OFFSET;
    }

    /**
     * Mischt die exakten IEEE-754-Bits eines Werts in einen 64-Bit-FNV-1a-Hash (byteweise).
     *
     * @param h bisheriger Hash
     * @param v Wert
     * @return neuer Hash
     */
    public static long hash(long h, double v) {
        long bits = Double.doubleToRawLongBits(v);
        long r = h;
        for (int i = 0; i < 8; i++) {
            r ^= (bits >>> (i * 8)) & 0xffL;
            r *= FNV_PRIME;
        }
        return r;
    }

    /**
     * Mischt einen Vektor in den Hash.
     *
     * @param h bisheriger Hash
     * @param v Vektor
     * @return neuer Hash
     */
    public static long hash(long h, Vec2 v) {
        return hash(hash(h, v.x), v.y);
    }
}
