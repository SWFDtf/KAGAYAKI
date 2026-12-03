package de.swfdtf.physics;

/**
 * Coulomb-Reibungskegel- und Restitutions-Materialmodell ({@code #3651}).
 *
 * <p>Die Haftreibung {@code staticFriction} gilt, solange der Kontakt haftet: Die tangentiale Kontaktkraft darf den
 * Kegel {@code |Ft| ≤ μs · Fn} nicht verlassen. Wird er überschritten, gleitet der Kontakt, und die Gleitreibung
 * {@code dynamicFriction} begrenzt die Tangentialkraft ({@code |Ft| = μd · Fn}). Eine Fläche beginnt daher auf einer
 * schiefen Ebene exakt bei {@code atan(μs)} zu rutschen. Die Restitution wirkt nur, wenn die Annäherungs-
 * geschwindigkeit größer als {@code restitutionThreshold} ist (kein Jitter im Ruhekontakt).</p>
 *
 * <p>Zwei Materialien werden über {@link #combine(PhysicsMaterial, PhysicsMaterial)} zu den Kontaktwerten verschmolzen;
 * Reibung und Restitution haben je einen eigenen {@link CombineMode}.</p>
 *
 * @param staticFriction      Haftreibungskoeffizient μs (nicht negativ)
 * @param dynamicFriction     Gleitreibungskoeffizient μd (nicht negativ, üblicherweise ≤ μs)
 * @param restitution         Rückprallzahl {@code 0..1}
 * @param restitutionThreshold Mindest-Annäherungsgeschwindigkeit in m/s, ab der Restitution wirkt (nicht negativ)
 * @param frictionCombine     Combine-Modus für Haft- und Gleitreibung
 * @param restitutionCombine  Combine-Modus für Restitution und Schwelle
 */
public record PhysicsMaterial(double staticFriction, double dynamicFriction, double restitution,
        double restitutionThreshold, CombineMode frictionCombine, CombineMode restitutionCombine) {

    /** Standard-Restitutionsschwelle in m/s. */
    public static final double DEFAULT_RESTITUTION_THRESHOLD = 1.0;

    /**
     * Kontaktwerte zweier verschmolzener Materialien.
     *
     * @param staticFriction       μs des Kontakts
     * @param dynamicFriction      μd des Kontakts
     * @param restitution          Rückprallzahl des Kontakts
     * @param restitutionThreshold Schwelle des Kontakts in m/s
     */
    public record Combined(double staticFriction, double dynamicFriction, double restitution,
            double restitutionThreshold) {
    }

    /**
     * Prüft die Wertebereiche.
     */
    public PhysicsMaterial {
        if (!(staticFriction >= 0.0) || !(dynamicFriction >= 0.0)
                || Double.isInfinite(staticFriction) || Double.isInfinite(dynamicFriction)) {
            throw new IllegalArgumentException("friction must be finite and >= 0");
        }
        if (!(restitution >= 0.0 && restitution <= 1.0)) {
            throw new IllegalArgumentException("restitution must be in [0, 1]");
        }
        if (!(restitutionThreshold >= 0.0) || Double.isInfinite(restitutionThreshold)) {
            throw new IllegalArgumentException("restitutionThreshold must be finite and >= 0");
        }
        if (frictionCombine == null || restitutionCombine == null) {
            throw new IllegalArgumentException("combine modes must not be null");
        }
    }

    /**
     * Material mit Standard-Schwelle und {@link CombineMode#AVERAGE} für Reibung und Restitution.
     *
     * @param staticFriction  Haftreibung μs
     * @param dynamicFriction Gleitreibung μd
     * @param restitution     Rückprallzahl {@code 0..1}
     */
    public PhysicsMaterial(double staticFriction, double dynamicFriction, double restitution) {
        this(staticFriction, dynamicFriction, restitution, DEFAULT_RESTITUTION_THRESHOLD, CombineMode.AVERAGE,
                CombineMode.AVERAGE);
    }

    /**
     * Neues Material mit anderen Combine-Modi.
     *
     * @param friction    Modus für Reibung
     * @param restitution Modus für Restitution
     * @return Kopie mit geänderten Modi
     */
    public PhysicsMaterial withCombine(CombineMode friction, CombineMode restitution) {
        return new PhysicsMaterial(staticFriction, dynamicFriction, this.restitution, restitutionThreshold, friction,
                restitution);
    }

    /**
     * Neigungswinkel der schiefen Ebene, ab dem ein ruhender Körper zu rutschen beginnt: {@code atan(μs)} gegen die
     * Horizontale.
     *
     * @param staticFriction Haftreibung μs des Kontakts
     * @return kritischer Winkel in Radiant
     */
    public static double criticalSlideAngle(double staticFriction) {
        return Math.atan(staticFriction);
    }

    /**
     * Verschmilzt zwei Materialien zu den Kontaktwerten; je Größe gilt der Modus mit der höheren Priorität.
     *
     * @param a erstes Material
     * @param b zweites Material
     * @return Kontaktwerte
     */
    public static Combined combine(PhysicsMaterial a, PhysicsMaterial b) {
        CombineMode friction = CombineMode.resolve(a.frictionCombine, b.frictionCombine);
        CombineMode bounce = CombineMode.resolve(a.restitutionCombine, b.restitutionCombine);
        return new Combined(friction.combine(a.staticFriction, b.staticFriction),
                friction.combine(a.dynamicFriction, b.dynamicFriction),
                bounce.combine(a.restitution, b.restitution),
                bounce.combine(a.restitutionThreshold, b.restitutionThreshold));
    }
}
