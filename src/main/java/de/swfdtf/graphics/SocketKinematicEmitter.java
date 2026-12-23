package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Partikel-Emitter, der an einen bewegten Socket (Knochen-Endpunkt oder Bahnpunkt) gebunden ist (Ziel {@code #1192}).
 *
 * <p>Die Weltgeschwindigkeit des Ursprungs wird aus der Verschiebung zwischen zwei Frames abgeleitet
 * ({@code v = Δp / dt}, Rückwärtsdifferenz). Im ersten Frame gibt es noch keine Verschiebung, daher ist die
 * Geschwindigkeit dort 0. Neue Partikel erben diese Geschwindigkeit und erhalten zusätzlich die Ausstoßgeschwindigkeit.
 * Die Ausstoßrichtung kann entlang einer Bahntangente als Normale gewählt werden.
 */
public final class SocketKinematicEmitter {

    /**
     * Ein emittiertes Partikel.
     *
     * @param x Position x
     * @param y Position y
     * @param vx Geschwindigkeit x, inklusive Socket-Geschwindigkeit
     * @param vy Geschwindigkeit y
     */
    public record Particle(double x, double y, double vx, double vy) {
    }

    private final int capacity;
    private final List<Particle> particles = new ArrayList<>();
    private double originX;
    private double originY;
    private double velocityX;
    private double velocityY;
    private boolean hasPrevious;

    /**
     * Erzeugt einen Emitter mit fester Partikelobergrenze.
     *
     * @param capacity maximale Partikelanzahl, muss größer als 0 sein
     * @throws IllegalArgumentException wenn {@code capacity} nicht positiv ist
     */
    public SocketKinematicEmitter(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity muss größer als 0 sein");
        }
        this.capacity = capacity;
    }

    /**
     * Aktualisiert die Socket-Position für den aktuellen Frame und leitet die Weltgeschwindigkeit ab.
     *
     * @param dt Frame-Zeit in Sekunden, muss größer als 0 sein
     * @param x Socket-Position x in Weltkoordinaten
     * @param y Socket-Position y in Weltkoordinaten
     * @throws IllegalArgumentException wenn {@code dt} nicht positiv ist
     */
    public void update(double dt, double x, double y) {
        if (!(dt > 0)) {
            throw new IllegalArgumentException("dt muss größer als 0 sein");
        }
        if (hasPrevious) {
            velocityX = (x - originX) / dt;
            velocityY = (y - originY) / dt;
        } else {
            velocityX = 0.0;
            velocityY = 0.0;
        }
        originX = x;
        originY = y;
        hasPrevious = true;
    }

    /**
     * Emittiert Partikel in eine feste Richtung; die Richtung wird normiert.
     *
     * @param count Anzahl neuer Partikel
     * @param dirX Richtung x, nicht normiert
     * @param dirY Richtung y
     * @param speed Ausstoßgeschwindigkeit relativ zum Socket
     */
    public void emit(int count, double dirX, double dirY, double speed) {
        double length = Math.hypot(dirX, dirY);
        if (!(length > 0)) {
            throw new IllegalArgumentException("Ausstoßrichtung darf kein Nullvektor sein");
        }
        double ux = dirX / length * speed;
        double uy = dirY / length * speed;
        for (int i = 0; i < count && particles.size() < capacity; i++) {
            particles.add(new Particle(originX, originY, velocityX + ux, velocityY + uy));
        }
    }

    /**
     * Emittiert Partikel senkrecht zur Bahntangente (Normale nach links, also {@code (-ty, tx)}).
     *
     * @param count Anzahl neuer Partikel
     * @param tangentX Tangente der Bahn, x-Komponente
     * @param tangentY Tangente der Bahn, y-Komponente
     * @param speed Ausstoßgeschwindigkeit relativ zum Socket
     */
    public void emitAlongTangent(int count, double tangentX, double tangentY, double speed) {
        emit(count, -tangentY, tangentX, speed);
    }

    /**
     * Liefert die emittierten Partikel als unveränderliche Sicht.
     *
     * @return Partikelliste
     */
    public List<Particle> particles() {
        return Collections.unmodifiableList(particles);
    }

    /** Entfernt alle Partikel, behält aber den Socket-Zustand. */
    public void clear() {
        particles.clear();
    }
}
