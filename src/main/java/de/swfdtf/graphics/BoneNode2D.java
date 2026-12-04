package de.swfdtf.graphics;

import de.swfdtf.math.KagayakiMath2D;
import de.swfdtf.math.KagayakiMath2D.Mat3x2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Knoten einer 2D-Knochenhierarchie ({@code #1042}): lokale Translation, Rotation (Radiant), Skalierung und Länge
 * sowie die zuletzt von {@link Skeleton2D#update()} berechnete Weltmatrix.
 *
 * <p>Die lokale Matrix ist {@code T · R · S}; die Weltmatrix ist {@code Welt(Eltern) · Lokal}.</p>
 */
public final class BoneNode2D {

    private final String name;
    private BoneNode2D parent;
    private final List<BoneNode2D> children = new ArrayList<>();
    private double x;
    private double y;
    private double rotation;
    private double scaleX = 1.0;
    private double scaleY = 1.0;
    private double length;
    private final Mat3x2 local = new Mat3x2();
    private final Mat3x2 world = new Mat3x2();

    BoneNode2D(String name, double length) {
        this.name = name;
        this.length = length;
    }

    /**
     * Name des Knochens (im Skelett eindeutig).
     *
     * @return Name
     */
    public String name() {
        return name;
    }

    /**
     * Elternknochen.
     *
     * @return Elternknochen oder {@code null} für eine Wurzel
     */
    public BoneNode2D parent() {
        return parent;
    }

    /**
     * Kindknochen.
     *
     * @return unveränderliche Sicht auf die Kinder
     */
    public List<BoneNode2D> children() {
        return Collections.unmodifiableList(children);
    }

    /**
     * Setzt die lokale Transformation.
     *
     * @param x        lokale Translation X
     * @param y        lokale Translation Y
     * @param rotation lokale Rotation in Radiant
     * @param scaleX   lokale Skalierung X
     * @param scaleY   lokale Skalierung Y
     * @return {@code this}
     */
    public BoneNode2D setLocal(double x, double y, double rotation, double scaleX, double scaleY) {
        this.x = x;
        this.y = y;
        this.rotation = rotation;
        this.scaleX = scaleX;
        this.scaleY = scaleY;
        return this;
    }

    /**
     * Setzt nur die lokale Rotation.
     *
     * @param rotation Rotation in Radiant
     * @return {@code this}
     */
    public BoneNode2D setRotation(double rotation) {
        this.rotation = rotation;
        return this;
    }

    /**
     * Lokale Rotation.
     *
     * @return Rotation in Radiant
     */
    public double rotation() {
        return rotation;
    }

    /**
     * Knochenlänge entlang der lokalen X-Achse.
     *
     * @return Länge
     */
    public double length() {
        return length;
    }

    /**
     * Lokale Matrix {@code T · R · S}, aus den aktuellen Werten berechnet.
     *
     * @return interne Matrix (nicht verändern)
     */
    public Mat3x2 localMatrix() {
        double c = KagayakiMath2D.cos(rotation);
        double s = KagayakiMath2D.sin(rotation);
        return local.set(c * scaleX, -s * scaleY, s * scaleX, c * scaleY, x, y);
    }

    /**
     * Zuletzt berechnete Weltmatrix.
     *
     * @return interne Matrix (nicht verändern)
     */
    public Mat3x2 worldMatrix() {
        return world;
    }

    /**
     * Welt-X des Gelenks (Knochenursprung).
     *
     * @return X
     */
    public double worldX() {
        return world.tx;
    }

    /**
     * Welt-Y des Gelenks (Knochenursprung).
     *
     * @return Y
     */
    public double worldY() {
        return world.ty;
    }

    /**
     * Welt-X der Knochenspitze ({@code Weltmatrix · (Länge, 0)}).
     *
     * @return X
     */
    public double tipX() {
        return world.m00 * length + world.tx;
    }

    /**
     * Welt-Y der Knochenspitze ({@code Weltmatrix · (Länge, 0)}).
     *
     * @return Y
     */
    public double tipY() {
        return world.m10 * length + world.ty;
    }

    void setParent(BoneNode2D newParent) {
        if (parent != null) {
            parent.children.remove(this);
        }
        parent = newParent;
        if (newParent != null) {
            newParent.children.add(this);
        }
    }
}
