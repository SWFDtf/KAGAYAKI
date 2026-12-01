package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.Objects;

/**
 * Deterministische 2D-AABB-Kollisionsauflösung mit Swept-TOI-Verfahren und Impulserhaltung ({@code #3230}).
 *
 * <p>Kombiniert deterministische Minimum-Translation-Vektoren (MTV) für bereits überlappende Boxen mit
 * kontinuierlicher Minkowski-Slab-Swept-Kollisionserkennung (Time of Impact, TOI), sodass schnelle Objekte
 * dünne Wände nicht tunneln und der Gesamtimpuls {@code mA * vA + mB * vB} erhalten bleibt.</p>
 */
@Deterministic
public final class SweptCollision2D {

    private SweptCollision2D() {
    }

    /**
     * Unveränderlicher 2D-Starrkörper mit achsenparalleler Hitbox, Geschwindigkeit, inverser Masse und Restitution.
     *
     * @param bounds      Hitbox ({@code width > 0}, {@code height > 0}, endliche Koordinaten)
     * @param velocity    Geschwindigkeit in Einheiten/Sekunde (endlich)
     * @param inverseMass {@code 1 / Masse} ({@code >= 0}, {@code 0} für statische Körper)
     * @param restitution Stoßzahl in {@code [0, 1]}
     */
    public record Body2D(Rect2f bounds, Vec2f velocity, float inverseMass, float restitution) {

        /**
         * Validiert alle Felder auf Endlichkeit und zulässige Wertebereiche.
         *
         * @param bounds      Hitbox
         * @param velocity    Geschwindigkeit
         * @param inverseMass inverse Masse ({@code >= 0})
         * @param restitution Stoßzahl ({@code 0..1})
         */
        public Body2D {
            Objects.requireNonNull(bounds, "bounds");
            Objects.requireNonNull(velocity, "velocity");
            if (!Float.isFinite(bounds.x()) || !Float.isFinite(bounds.y())
                    || !Float.isFinite(bounds.width()) || !Float.isFinite(bounds.height())
                    || bounds.width() <= 0.0f || bounds.height() <= 0.0f) {
                throw new IllegalArgumentException("Ungültige Hitbox: " + bounds);
            }
            if (!Float.isFinite(velocity.x()) || !Float.isFinite(velocity.y())) {
                throw new IllegalArgumentException("Ungültige Geschwindigkeit: " + velocity);
            }
            if (!Float.isFinite(inverseMass) || inverseMass < 0.0f) {
                throw new IllegalArgumentException("Ungültige inverseMass: " + inverseMass);
            }
            if (!Float.isFinite(restitution) || restitution < 0.0f || restitution > 1.0f) {
                throw new IllegalArgumentException("Ungültige restitution: " + restitution);
            }
        }

        /**
         * Prüft, ob der Körper statisch ist ({@code inverseMass == 0}).
         *
         * @return {@code true} bei unendlicher Masse
         */
        public boolean isStatic() {
            return inverseMass == 0.0f;
        }
    }

    /**
     * Ergebnis einer deterministischen Überlappungs- und MTV-Berechnung.
     *
     * @param overlapping {@code true}, wenn die Innenbereiche beider Rechtecke sich schneiden
     * @param mtvX        Verschiebung von {@code a} in X-Richtung zur Trennung
     * @param mtvY        Verschiebung von {@code a} in Y-Richtung zur Trennung
     * @param normalX     Einheitsnormale von {@code b} nach {@code a} (X)
     * @param normalY     Einheitsnormale von {@code b} nach {@code a} (Y)
     * @param penetration Eindringtiefe entlang der Trennungsachse ({@code >= 0})
     */
    public record SeparationResult(
            boolean overlapping,
            float mtvX,
            float mtvY,
            float normalX,
            float normalY,
            float penetration
    ) {
    }

    /**
     * Ergebnis eines kontinuierlichen Swept-AABB-Tests.
     *
     * @param hit     {@code true} bei Kollision innerhalb {@code t in [0, 1]}
     * @param toi     normierter Kollisionszeitpunkt in {@code [0, 1]} ({@code 1} bei Trefferlosigkeit)
     * @param normalX Kollisionsnormale auf {@code moving} (zeigt aus {@code target} heraus, X)
     * @param normalY Kollisionsnormale auf {@code moving} (zeigt aus {@code target} heraus, Y)
     */
    public record SweepResult(boolean hit, float toi, float normalX, float normalY) {
    }

    /**
     * Ergebnis der Kollisionsauflösung eines Körperpaares über einen Zeitschritt {@code dt}.
     *
     * @param bodyA    aktualisierter Körper A
     * @param bodyB    aktualisierter Körper B
     * @param collided {@code true}, wenn eine Überlappung oder ein Swept-Kontakt aufgelöst wurde
     * @param toi      normierter Kontaktzeitpunkt ({@code 0} bei anfänglicher Überlappung, {@code 1} ohne Kontakt)
     */
    public record PairResolution(Body2D bodyA, Body2D bodyB, boolean collided, float toi) {
    }

    /**
     * Berechnet den deterministischen Minimum Translation Vector (MTV) zum Trennen von {@code a} aus {@code b}.
     *
     * <p>Bei exakt gleicher Eindringtiefe auf beiden Achsen wird X bevorzugt; bei identischen Mittelpunkten wird
     * deterministisch in positive Richtung ({@code +1}) getrennt.</p>
     *
     * @param a erstes Rechteck
     * @param b zweites Rechteck
     * @return Trennungsvektor und Normale (zeigt von {@code b} nach {@code a})
     */
    public static SeparationResult minimumTranslationVector(Rect2f a, Rect2f b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (!a.intersects(b)) {
            return new SeparationResult(false, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        }
        double aLeft = a.x();
        double aRight = aLeft + a.width();
        double aTop = a.y();
        double aBottom = aTop + a.height();

        double bLeft = b.x();
        double bRight = bLeft + b.width();
        double bTop = b.y();
        double bBottom = bTop + b.height();

        double pushLeftX = aRight - bLeft;
        double pushRightX = bRight - aLeft;
        double pushUpY = aBottom - bTop;
        double pushDownY = bBottom - aTop;
        if (pushLeftX <= 0.0 || pushRightX <= 0.0 || pushUpY <= 0.0 || pushDownY <= 0.0) {
            return new SeparationResult(false, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        }

        double sepX = Math.min(pushLeftX, pushRightX);
        double sepY = Math.min(pushUpY, pushDownY);

        if (sepX <= sepY) {
            float dir = pushLeftX < pushRightX ? -1.0f : (pushRightX < pushLeftX ? 1.0f : 1.0f);
            float pen = (float) sepX;
            return new SeparationResult(true, dir * pen, 0.0f, dir, 0.0f, pen);
        }
        float dir = pushUpY < pushDownY ? -1.0f : (pushDownY < pushUpY ? 1.0f : 1.0f);
        float pen = (float) sepY;
        return new SeparationResult(true, 0.0f, dir * pen, 0.0f, dir, pen);
    }

    /**
     * Kontinuierlicher Swept-AABB-Test eines um {@code (dx, dy)} verschobenen Rechtecks gegen ein ruhendes Ziel.
     *
     * @param moving bewegtes Rechteck
     * @param dx     Verschiebung in X-Richtung über das Zeitintervall
     * @param dy     Verschiebung in Y-Richtung über das Zeitintervall
     * @param target ruhendes Zielrechteck
     * @return Trefferstatus, normierter Zeitpunkt {@code toi in [0, 1]} und Kollisionsnormale
     */
    public static SweepResult sweepAabb(Rect2f moving, float dx, float dy, Rect2f target) {
        Objects.requireNonNull(moving, "moving");
        Objects.requireNonNull(target, "target");
        if (!Float.isFinite(dx) || !Float.isFinite(dy)) {
            throw new IllegalArgumentException("Verschiebung muss endlich sein");
        }
        if (moving.intersects(target)) {
            SeparationResult sep = minimumTranslationVector(moving, target);
            return new SweepResult(true, 0.0f, sep.normalX(), sep.normalY());
        }

        double ax0 = moving.x();
        double ax1 = ax0 + moving.width();
        double ay0 = moving.y();
        double ay1 = ay0 + moving.height();

        double bx0 = target.x();
        double bx1 = bx0 + target.width();
        double by0 = target.y();
        double by1 = by0 + target.height();

        double entryX;
        double exitX;
        if (dx == 0.0f) {
            if (ax1 <= bx0 || ax0 >= bx1) {
                return new SweepResult(false, 1.0f, 0.0f, 0.0f);
            }
            entryX = Double.NEGATIVE_INFINITY;
            exitX = Double.POSITIVE_INFINITY;
        } else {
            double invEntryX = dx > 0.0f ? (bx0 - ax1) : (bx1 - ax0);
            double invExitX = dx > 0.0f ? (bx1 - ax0) : (bx0 - ax1);
            entryX = invEntryX / dx;
            exitX = invExitX / dx;
        }

        double entryY;
        double exitY;
        if (dy == 0.0f) {
            if (ay1 <= by0 || ay0 >= by1) {
                return new SweepResult(false, 1.0f, 0.0f, 0.0f);
            }
            entryY = Double.NEGATIVE_INFINITY;
            exitY = Double.POSITIVE_INFINITY;
        } else {
            double invEntryY = dy > 0.0f ? (by0 - ay1) : (by1 - ay0);
            double invExitY = dy > 0.0f ? (by1 - ay0) : (by0 - ay1);
            entryY = invEntryY / dy;
            exitY = invExitY / dy;
        }

        double entryTime = Math.max(entryX, entryY);
        double exitTime = Math.min(exitX, exitY);
        if (entryTime > exitTime || (entryX < 0.0 && entryY < 0.0) || entryTime < 0.0 || entryTime > 1.0) {
            return new SweepResult(false, 1.0f, 0.0f, 0.0f);
        }

        float nx;
        float ny;
        if (entryX > entryY) {
            nx = dx > 0.0f ? -1.0f : 1.0f;
            ny = 0.0f;
        } else if (entryY > entryX) {
            nx = 0.0f;
            ny = dy > 0.0f ? -1.0f : 1.0f;
        } else {
            // Exakter Ecktreffer: Normale entgegengesetzt zur größeren Geschwindigkeitskomponente
            if (Math.abs(dx) >= Math.abs(dy)) {
                nx = dx >= 0.0f ? -1.0f : 1.0f;
                ny = 0.0f;
            } else {
                nx = 0.0f;
                ny = dy >= 0.0f ? -1.0f : 1.0f;
            }
        }
        return new SweepResult(true, (float) entryTime, nx, ny);
    }

    /**
     * Simuliert und löst ein Körperpaar über einen Zeitschritt {@code dt} (Trennung überlappender Boxen,
     * Swept-TOI-Kollision gegen Tunneling und exakter Normalimpuls mit Impulserhaltung).
     *
     * @param a  Körper A
     * @param b  Körper B
     * @param dt Zeitschritt in Sekunden ({@code > 0}, endlich)
     * @return aktualisierte Körper samt Kollisionsstatus
     */
    public static PairResolution resolvePair(Body2D a, Body2D b, float dt) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (!Float.isFinite(dt) || dt <= 0.0f) {
            throw new IllegalArgumentException("dt muss positiv und endlich sein: " + dt);
        }

        double totalInvMass = (double) a.inverseMass() + b.inverseMass();
        if (totalInvMass == 0.0) {
            return new PairResolution(a, b, false, 1.0f);
        }

        if (a.bounds().intersects(b.bounds())) {
            return resolveOverlappingPair(a, b, dt, totalInvMass);
        }

        float relDx = (a.velocity().x() - b.velocity().x()) * dt;
        float relDy = (a.velocity().y() - b.velocity().y()) * dt;
        SweepResult sweep = sweepAabb(a.bounds(), relDx, relDy, b.bounds());
        if (!sweep.hit()) {
            Rect2f nextA = a.bounds().translate(a.velocity().x() * dt, a.velocity().y() * dt);
            Rect2f nextB = b.bounds().translate(b.velocity().x() * dt, b.velocity().y() * dt);
            if (!nextA.intersects(nextB)) {
                return new PairResolution(
                        new Body2D(nextA, a.velocity(), a.inverseMass(), a.restitution()),
                        new Body2D(nextB, b.velocity(), b.inverseMass(), b.restitution()),
                        false,
                        1.0f
                );
            }
            // Float-Rundungsfallback bei streifendem Kontakt
            Body2D movedA = new Body2D(nextA, a.velocity(), a.inverseMass(), a.restitution());
            Body2D movedB = new Body2D(nextB, b.velocity(), b.inverseMass(), b.restitution());
            return separateAndImpulse(movedA, movedB, totalInvMass, 1.0f);
        }

        double tHit = sweep.toi();
        double tRemain = 1.0 - tHit;
        double dtHit = tHit * dt;
        double dtRemain = tRemain * dt;

        Rect2f posAtHitA = translateExact(a.bounds(), a.velocity().x() * dtHit, a.velocity().y() * dtHit);
        Rect2f posAtHitB = translateExact(b.bounds(), b.velocity().x() * dtHit, b.velocity().y() * dtHit);

        ImpulsePair imp = applyNormalImpulse(a, b, sweep.normalX(), sweep.normalY(), totalInvMass);

        Rect2f finalA = translateExact(posAtHitA, imp.velA().x() * dtRemain, imp.velA().y() * dtRemain);
        Rect2f finalB = translateExact(posAtHitB, imp.velB().x() * dtRemain, imp.velB().y() * dtRemain);

        if (finalA.intersects(finalB)) {
            SeparationResult sep = minimumTranslationVector(finalA, finalB);
            Rect2f[] separated = separatePositions(
                    finalA, finalB, sep.normalX(), sep.normalY(),
                    sep.penetration(), a.inverseMass(), b.inverseMass(), totalInvMass
            );
            finalA = separated[0];
            finalB = separated[1];
        }

        return new PairResolution(
                new Body2D(finalA, imp.velA(), a.inverseMass(), a.restitution()),
                new Body2D(finalB, imp.velB(), b.inverseMass(), b.restitution()),
                true,
                sweep.toi()
        );
    }

    private static PairResolution resolveOverlappingPair(Body2D a, Body2D b, float dt, double totalInvMass) {
        SeparationResult sep = minimumTranslationVector(a.bounds(), b.bounds());
        Rect2f[] separated = separatePositions(
                a.bounds(), b.bounds(), sep.normalX(), sep.normalY(),
                sep.penetration(), a.inverseMass(), b.inverseMass(), totalInvMass
        );
        ImpulsePair imp = applyNormalImpulse(a, b, sep.normalX(), sep.normalY(), totalInvMass);
        Rect2f nextA = translateExact(separated[0], imp.velA().x() * dt, imp.velA().y() * dt);
        Rect2f nextB = translateExact(separated[1], imp.velB().x() * dt, imp.velB().y() * dt);
        if (nextA.intersects(nextB)) {
            SeparationResult postSep = minimumTranslationVector(nextA, nextB);
            Rect2f[] post = separatePositions(
                    nextA, nextB, postSep.normalX(), postSep.normalY(),
                    postSep.penetration(), a.inverseMass(), b.inverseMass(), totalInvMass
            );
            nextA = post[0];
            nextB = post[1];
        }
        return new PairResolution(
                new Body2D(nextA, imp.velA(), a.inverseMass(), a.restitution()),
                new Body2D(nextB, imp.velB(), b.inverseMass(), b.restitution()),
                true,
                0.0f
        );
    }

    private static PairResolution separateAndImpulse(Body2D a, Body2D b, double totalInvMass, float toi) {
        SeparationResult sep = minimumTranslationVector(a.bounds(), b.bounds());
        Rect2f[] separated = separatePositions(
                a.bounds(), b.bounds(), sep.normalX(), sep.normalY(),
                sep.penetration(), a.inverseMass(), b.inverseMass(), totalInvMass
        );
        ImpulsePair imp = applyNormalImpulse(a, b, sep.normalX(), sep.normalY(), totalInvMass);
        return new PairResolution(
                new Body2D(separated[0], imp.velA(), a.inverseMass(), a.restitution()),
                new Body2D(separated[1], imp.velB(), b.inverseMass(), b.restitution()),
                true,
                toi
        );
    }

    private record ImpulsePair(Vec2f velA, Vec2f velB) {
    }

    private static ImpulsePair applyNormalImpulse(
            Body2D a,
            Body2D b,
            float nx,
            float ny,
            double totalInvMass
    ) {
        double rvx = (double) a.velocity().x() - b.velocity().x();
        double rvy = (double) a.velocity().y() - b.velocity().y();
        double velAlongNormal = rvx * nx + rvy * ny;
        if (velAlongNormal >= 0.0) {
            return new ImpulsePair(a.velocity(), b.velocity());
        }
        double e = Math.min(a.restitution(), b.restitution());
        double j = -(1.0 + e) * velAlongNormal / totalInvMass;
        double impX = j * nx;
        double impY = j * ny;

        Vec2f newVelA = new Vec2f(
                (float) (a.velocity().x() + impX * a.inverseMass()),
                (float) (a.velocity().y() + impY * a.inverseMass())
        );
        Vec2f newVelB = new Vec2f(
                (float) (b.velocity().x() - impX * b.inverseMass()),
                (float) (b.velocity().y() - impY * b.inverseMass())
        );
        return new ImpulsePair(newVelA, newVelB);
    }

    private static Rect2f[] separatePositions(
            Rect2f a,
            Rect2f b,
            float nx,
            float ny,
            float penetration,
            float invMassA,
            float invMassB,
            double totalInvMass
    ) {
        double ratioA = invMassA / totalInvMass;
        double ratioB = invMassB / totalInvMass;
        double dist = penetration;

        Rect2f movedA = translateExact(a, nx * dist * ratioA, ny * dist * ratioA);
        Rect2f movedB = translateExact(b, -nx * dist * ratioB, -ny * dist * ratioB);

        // Float-ULP-Schutz: garantiere !movedA.intersects(movedB) ohne Steckenbleiben
        float scale = Math.max(1.0f, Math.max(Math.abs(a.x()), Math.max(Math.abs(a.y()),
                Math.max(Math.abs(b.x()), Math.abs(b.y())))));
        float step = Math.max(1e-5f, Math.ulp(scale) * 2.0f);
        for (int attempt = 0; attempt < 8 && movedA.intersects(movedB); attempt++) {
            float push = step * (1 << attempt);
            if (invMassA > 0.0f && invMassB > 0.0f) {
                movedA = translateExact(movedA, nx * push * 0.5, ny * push * 0.5);
                movedB = translateExact(movedB, -nx * push * 0.5, -ny * push * 0.5);
            } else if (invMassA > 0.0f) {
                movedA = translateExact(movedA, nx * push, ny * push);
            } else {
                movedB = translateExact(movedB, -nx * push, -ny * push);
            }
        }
        return new Rect2f[]{movedA, movedB};
    }

    private static Rect2f translateExact(Rect2f rect, double dx, double dy) {
        return new Rect2f((float) (rect.x() + dx), (float) (rect.y() + dy), rect.width(), rect.height());
    }
}
