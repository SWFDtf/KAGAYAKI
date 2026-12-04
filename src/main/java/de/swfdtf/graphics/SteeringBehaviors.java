package de.swfdtf.graphics;

import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Steering-Behavior-Framework nach Reynolds ({@code #1050}): {@link Seek}, {@link Arrive}, {@link Flee},
 * {@link Pursuit}, {@link Evade} und {@link Avoid} liefern je eine Steuerkraft, {@link Blender} akkumuliert sie
 * gewichtet und abgeschnitten auf {@link Agent#maxForce()}; {@link Agent#integrate(Vec2f, float)} bewegt den Agenten
 * (semi-implizites Euler).
 *
 * <p>Alle Verhalten berechnen die Kraft als {@code (Wunschgeschwindigkeit - Geschwindigkeit) * Masse / Reaktionszeit}.
 * {@link Arrive} wählt die Reaktionszeit aus dem Bremsradius so, dass die Annäherung überdämpft ist
 * ({@code k * tau <= 0,2} mit {@code k = maxSpeed / slowingRadius}): der Agent bremst innerhalb des Radius glatt
 * bis zum Ziel, ohne zu überschwingen oder zu oszillieren (vorausgesetzt, {@code maxForce} reicht für die
 * geforderte Beschleunigung).</p>
 */
public final class SteeringBehaviors {

    private static final float EPS = 1.0e-6f;

    private SteeringBehaviors() {
    }

    /** Beweglicher Agent mit Geschwindigkeits- und Kraftlimit. */
    public static final class Agent {

        private Vec2f position;
        private Vec2f velocity = Vec2f.ZERO;
        private final float maxSpeed;
        private final float maxForce;
        private final float mass;
        private final float radius;

        /**
         * Erzeugt einen ruhenden Agenten.
         *
         * @param position Startposition
         * @param maxSpeed größte Geschwindigkeit (positiv)
         * @param maxForce größte Steuerkraft (positiv)
         * @param mass Masse (positiv)
         * @param radius Körperradius für {@link Avoid} (nicht negativ)
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Agent(Vec2f position, float maxSpeed, float maxForce, float mass, float radius) {
            if (maxSpeed <= 0.0f || maxForce <= 0.0f || mass <= 0.0f || radius < 0.0f) {
                throw new IllegalArgumentException("maxSpeed, maxForce und mass müssen positiv sein");
            }
            this.position = Objects.requireNonNull(position, "position");
            this.maxSpeed = maxSpeed;
            this.maxForce = maxForce;
            this.mass = mass;
            this.radius = radius;
        }

        /**
         * Liefert die Position.
         *
         * @return aktuelle Position
         */
        public Vec2f position() {
            return position;
        }

        /**
         * Liefert die Geschwindigkeit.
         *
         * @return aktuelle Geschwindigkeit
         */
        public Vec2f velocity() {
            return velocity;
        }

        /**
         * Setzt die Geschwindigkeit (z. B. für Ziel-Agenten, die von außen bewegt werden).
         *
         * @param velocity neue Geschwindigkeit
         */
        public void setVelocity(Vec2f velocity) {
            this.velocity = Objects.requireNonNull(velocity, "velocity");
        }

        /**
         * Liefert die Höchstgeschwindigkeit.
         *
         * @return maxSpeed
         */
        public float maxSpeed() {
            return maxSpeed;
        }

        /**
         * Liefert die größte Steuerkraft.
         *
         * @return maxForce
         */
        public float maxForce() {
            return maxForce;
        }

        /**
         * Liefert die Masse.
         *
         * @return Masse
         */
        public float mass() {
            return mass;
        }

        /**
         * Liefert den Körperradius.
         *
         * @return Radius
         */
        public float radius() {
            return radius;
        }

        /**
         * Integriert eine Kraft über {@code dt}: {@code v += F/m * dt} (auf {@code maxSpeed} begrenzt), danach
         * {@code p += v * dt}.
         *
         * @param force Steuerkraft (wird auf {@code maxForce} begrenzt)
         * @param dt Zeitschritt in Sekunden
         */
        public void integrate(Vec2f force, float dt) {
            Vec2f f = truncate(force, maxForce);
            velocity = truncate(velocity.add(f.scale(dt / mass)), maxSpeed);
            position = position.add(velocity.scale(dt));
        }
    }

    /** Einzelnes Steuerverhalten. */
    @FunctionalInterface
    public interface Behavior {

        /**
         * Berechnet die Steuerkraft.
         *
         * @param self steuernder Agent
         * @param dt Zeitschritt in Sekunden (positiv)
         * @return Kraft (noch nicht auf {@code maxForce} begrenzt)
         */
        Vec2f steer(Agent self, float dt);
    }

    /**
     * Kreisförmiges Hindernis für {@link Avoid}.
     *
     * @param center Mittelpunkt
     * @param radius Radius
     */
    public record Obstacle(Vec2f center, float radius) {
    }

    /** Läuft mit voller Geschwindigkeit auf das Ziel zu. */
    public static final class Seek implements Behavior {

        private final Supplier<Vec2f> target;
        private final float responseTime;

        /**
         * Erzeugt das Verhalten.
         *
         * @param target liefert die aktuelle Zielposition
         * @param responseTime Zeitkonstante der Geschwindigkeitsangleichung in Sekunden (positiv)
         */
        public Seek(Supplier<Vec2f> target, float responseTime) {
            this.target = Objects.requireNonNull(target, "target");
            this.responseTime = positive(responseTime);
        }

        @Override
        public Vec2f steer(Agent self, float dt) {
            return towards(self, target.get().sub(self.position()), self.maxSpeed(), responseTime, dt);
        }
    }

    /** Läuft auf das Ziel zu und bremst innerhalb des Bremsradius glatt bis zum Stillstand. */
    public static final class Arrive implements Behavior {

        private final Supplier<Vec2f> target;
        private final float slowingRadius;
        private final float responseTime;

        /**
         * Erzeugt das Verhalten.
         *
         * @param target liefert die Zielposition
         * @param slowingRadius Bremsradius (positiv); innerhalb sinkt die Wunschgeschwindigkeit linear auf 0
         * @param responseTime größte Zeitkonstante in Sekunden; wird für Überdämpfung zusätzlich durch den
         *                     Bremsradius begrenzt
         */
        public Arrive(Supplier<Vec2f> target, float slowingRadius, float responseTime) {
            this.target = Objects.requireNonNull(target, "target");
            this.slowingRadius = positive(slowingRadius);
            this.responseTime = positive(responseTime);
        }

        @Override
        public Vec2f steer(Agent self, float dt) {
            Vec2f to = target.get().sub(self.position());
            float dist = to.length();
            float speed = self.maxSpeed() * Math.min(1.0f, dist / slowingRadius);
            speed = Math.min(speed, dist / dt);
            float tau = Math.max(dt, Math.min(responseTime, 0.2f * slowingRadius / self.maxSpeed()));
            Vec2f desired = dist < EPS ? Vec2f.ZERO : to.scale(speed / dist);
            return desired.sub(self.velocity()).scale(self.mass() / tau);
        }
    }

    /** Läuft vom Ziel weg (optional nur innerhalb eines Panikradius). */
    public static final class Flee implements Behavior {

        private final Supplier<Vec2f> threat;
        private final float panicRadius;
        private final float responseTime;

        /**
         * Erzeugt das Verhalten.
         *
         * @param threat liefert die Position der Bedrohung
         * @param panicRadius Wirkradius (positiv; {@link Float#POSITIVE_INFINITY} = immer)
         * @param responseTime Zeitkonstante in Sekunden (positiv)
         */
        public Flee(Supplier<Vec2f> threat, float panicRadius, float responseTime) {
            this.threat = Objects.requireNonNull(threat, "threat");
            this.panicRadius = positive(panicRadius);
            this.responseTime = positive(responseTime);
        }

        @Override
        public Vec2f steer(Agent self, float dt) {
            Vec2f away = self.position().sub(threat.get());
            if (away.length() > panicRadius) {
                return Vec2f.ZERO;
            }
            return towards(self, away, self.maxSpeed(), responseTime, dt);
        }
    }

    /** Fängt ein bewegtes Ziel durch Seek auf dessen vorhergesagte Position ab. */
    public static final class Pursuit implements Behavior {

        private final Agent quarry;
        private final float responseTime;

        /**
         * Erzeugt das Verhalten.
         *
         * @param quarry verfolgter Agent
         * @param responseTime Zeitkonstante in Sekunden (positiv)
         */
        public Pursuit(Agent quarry, float responseTime) {
            this.quarry = Objects.requireNonNull(quarry, "quarry");
            this.responseTime = positive(responseTime);
        }

        @Override
        public Vec2f steer(Agent self, float dt) {
            Vec2f future = predict(self, quarry);
            return towards(self, future.sub(self.position()), self.maxSpeed(), responseTime, dt);
        }
    }

    /** Weicht einem Verfolger durch Flee von dessen vorhergesagter Position aus. */
    public static final class Evade implements Behavior {

        private final Agent pursuer;
        private final float responseTime;

        /**
         * Erzeugt das Verhalten.
         *
         * @param pursuer Verfolger
         * @param responseTime Zeitkonstante in Sekunden (positiv)
         */
        public Evade(Agent pursuer, float responseTime) {
            this.pursuer = Objects.requireNonNull(pursuer, "pursuer");
            this.responseTime = positive(responseTime);
        }

        @Override
        public Vec2f steer(Agent self, float dt) {
            Vec2f future = predict(self, pursuer);
            return towards(self, self.position().sub(future), self.maxSpeed(), responseTime, dt);
        }
    }

    /** Weicht kreisförmigen Hindernissen seitlich aus (Ahead-Vektor-Verfahren). */
    public static final class Avoid implements Behavior {

        private final List<Obstacle> obstacles;
        private final float lookAhead;

        /**
         * Erzeugt das Verhalten.
         *
         * @param obstacles Hindernisse (wird kopiert)
         * @param lookAhead Vorausschau-Länge bei Höchstgeschwindigkeit (positiv)
         */
        public Avoid(List<Obstacle> obstacles, float lookAhead) {
            this.obstacles = List.copyOf(obstacles);
            this.lookAhead = positive(lookAhead);
        }

        @Override
        public Vec2f steer(Agent self, float dt) {
            float speed = self.velocity().length();
            if (speed < EPS) {
                return Vec2f.ZERO;
            }
            Vec2f dir = self.velocity().scale(1.0f / speed);
            float reach = lookAhead * speed / self.maxSpeed();
            Vec2f ahead = self.position().add(dir.scale(reach));
            Vec2f half = self.position().add(dir.scale(reach * 0.5f));
            Obstacle worst = null;
            float worstDist = Float.MAX_VALUE;
            for (Obstacle o : obstacles) {
                float limit = o.radius() + self.radius();
                boolean hit = ahead.distance(o.center()) < limit || half.distance(o.center()) < limit
                        || self.position().distance(o.center()) < limit;
                float d = self.position().distance(o.center());
                if (hit && d < worstDist) {
                    worst = o;
                    worstDist = d;
                }
            }
            if (worst == null) {
                return Vec2f.ZERO;
            }
            // nur die Seitenkomponente: eine Kraft entgegen der Fahrtrichtung würde den Agenten vor dem Hindernis
            // festsetzen
            Vec2f push = ahead.sub(worst.center());
            float along = push.x() * dir.x() + push.y() * dir.y();
            push = push.sub(dir.scale(along));
            float len = push.length();
            if (len < 1.0e-3f) {
                push = new Vec2f(-dir.y(), dir.x());
                len = 1.0f;
            }
            return push.scale(self.maxForce() / len);
        }
    }

    /** Gewichtete Kraft-Akkumulation (gewichtete, abgeschnittene Summe). */
    public static final class Blender {

        private final List<Behavior> behaviors = new ArrayList<>();
        private final List<Float> weights = new ArrayList<>();

        /** Erzeugt einen leeren Blender. */
        public Blender() {
        }

        /**
         * Fügt ein Verhalten hinzu.
         *
         * @param behavior Verhalten
         * @param weight Gewicht (nicht negativ)
         * @return dieses Objekt
         * @throws IllegalArgumentException bei negativem Gewicht
         */
        public Blender add(Behavior behavior, float weight) {
            if (weight < 0.0f) {
                throw new IllegalArgumentException("weight < 0");
            }
            behaviors.add(Objects.requireNonNull(behavior, "behavior"));
            weights.add(weight);
            return this;
        }

        /**
         * Summiert die gewichteten Kräfte und begrenzt sie auf {@code maxForce} des Agenten.
         *
         * @param self steuernder Agent
         * @param dt Zeitschritt in Sekunden (positiv)
         * @return resultierende Kraft
         */
        public Vec2f steer(Agent self, float dt) {
            Vec2f sum = Vec2f.ZERO;
            for (int i = 0; i < behaviors.size(); i++) {
                sum = sum.add(behaviors.get(i).steer(self, dt).scale(weights.get(i)));
            }
            return truncate(sum, self.maxForce());
        }

        /**
         * Berechnet die Kraft und bewegt den Agenten.
         *
         * @param self steuernder Agent
         * @param dt Zeitschritt in Sekunden (positiv)
         */
        public void update(Agent self, float dt) {
            self.integrate(steer(self, dt), dt);
        }
    }

    private static Vec2f towards(Agent self, Vec2f direction, float speed, float responseTime, float dt) {
        float len = direction.length();
        Vec2f desired = len < EPS ? Vec2f.ZERO : direction.scale(speed / len);
        return desired.sub(self.velocity()).scale(self.mass() / Math.max(dt, responseTime));
    }

    private static Vec2f predict(Agent self, Agent other) {
        float dist = other.position().distance(self.position());
        float lookahead = dist / self.maxSpeed();
        return other.position().add(other.velocity().scale(lookahead));
    }

    private static Vec2f truncate(Vec2f v, float max) {
        float len = v.length();
        return len > max ? v.scale(max / len) : v;
    }

    private static float positive(float value) {
        if (!(value > 0.0f)) {
            throw new IllegalArgumentException("Wert muss positiv sein: " + value);
        }
        return value;
    }
}
