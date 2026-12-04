package de.swfdtf.graphics;

import de.swfdtf.math.KagayakiMath2D.Mat3x2;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Vorwärtskinematik-Skelett ({@code #1042}): verwaltet beliebig tiefe Knochenbäume und propagiert lokale
 * Translation, Rotation und Skalierung in topologischer Reihenfolge (Eltern vor Kindern) zu Weltmatrizen.
 *
 * <p>Die Auswertung ist iterativ (keine Rekursion), daher sind auch sehr tiefe Ketten stapelsicher. Mehrere
 * Wurzeln (Wald) sind erlaubt. Die Reihenfolge wird nur nach Strukturänderungen neu berechnet.</p>
 */
public final class Skeleton2D {

    /** Erzeugt ein leeres Skelett. */
    public Skeleton2D() {
    }

    private final Map<String, BoneNode2D> byName = new HashMap<>();
    private final List<BoneNode2D> bones = new ArrayList<>();
    private List<BoneNode2D> order = new ArrayList<>();
    private boolean orderDirty = true;

    /**
     * Fügt einen Knochen hinzu.
     *
     * @param name     eindeutiger Name
     * @param parent   Elternknochen dieses Skeletts oder {@code null} für eine Wurzel
     * @param length   Knochenlänge entlang der lokalen X-Achse
     * @return der neue Knochen (Lokaltransformation anschließend per {@link BoneNode2D#setLocal} setzen)
     * @throws IllegalArgumentException wenn der Name vergeben ist oder der Elternknochen nicht zu diesem Skelett gehört
     */
    public BoneNode2D addBone(String name, BoneNode2D parent, double length) {
        if (byName.containsKey(name)) {
            throw new IllegalArgumentException("Knochenname bereits vergeben: " + name);
        }
        if (parent != null && byName.get(parent.name()) != parent) {
            throw new IllegalArgumentException("Elternknochen gehört nicht zu diesem Skelett: " + parent.name());
        }
        BoneNode2D bone = new BoneNode2D(name, length);
        bone.setParent(parent);
        byName.put(name, bone);
        bones.add(bone);
        orderDirty = true;
        return bone;
    }

    /**
     * Hängt einen Knochen um.
     *
     * @param bone      umzuhängender Knochen dieses Skeletts
     * @param newParent neuer Elternknochen oder {@code null} für eine Wurzel
     * @throws IllegalArgumentException wenn dadurch ein Zyklus entstünde oder ein Knochen fremd ist
     */
    public void reparent(BoneNode2D bone, BoneNode2D newParent) {
        if (byName.get(bone.name()) != bone || newParent != null && byName.get(newParent.name()) != newParent) {
            throw new IllegalArgumentException("Knochen gehört nicht zu diesem Skelett");
        }
        for (BoneNode2D p = newParent; p != null; p = p.parent()) {
            if (p == bone) {
                throw new IllegalArgumentException("Zyklus: " + bone.name() + " wäre sein eigener Vorfahre");
            }
        }
        bone.setParent(newParent);
        orderDirty = true;
    }

    /**
     * Sucht einen Knochen.
     *
     * @param name Name
     * @return Knochen oder {@code null}
     */
    public BoneNode2D bone(String name) {
        return byName.get(name);
    }

    /**
     * Alle Knochen in Einfügereihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<BoneNode2D> bones() {
        return Collections.unmodifiableList(bones);
    }

    /**
     * Topologische Reihenfolge (jeder Knochen steht nach seinem Elternknochen).
     *
     * @return unveränderliche Sicht
     */
    public List<BoneNode2D> topologicalOrder() {
        if (orderDirty) {
            List<BoneNode2D> result = new ArrayList<>(bones.size());
            Deque<BoneNode2D> queue = new ArrayDeque<>();
            for (BoneNode2D b : bones) {
                if (b.parent() == null) {
                    queue.add(b);
                }
            }
            while (!queue.isEmpty()) {
                BoneNode2D b = queue.poll();
                result.add(b);
                queue.addAll(b.children());
            }
            order = result;
            orderDirty = false;
        }
        return Collections.unmodifiableList(order);
    }

    /** Berechnet alle Weltmatrizen: {@code Welt = Welt(Eltern) · Lokal} in topologischer Reihenfolge. */
    public void update() {
        for (BoneNode2D b : topologicalOrder()) {
            Mat3x2 local = b.localMatrix();
            BoneNode2D p = b.parent();
            if (p == null) {
                b.worldMatrix().set(local.m00, local.m01, local.m10, local.m11, local.tx, local.ty);
            } else {
                b.worldMatrix().mul(p.worldMatrix(), local);
            }
        }
    }
}
