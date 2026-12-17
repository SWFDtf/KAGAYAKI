package de.swfdtf.xr;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Weltverankerte Textbox mit Lesbarkeitsregeln ({@code #6030}).
 *
 * <p>Die Box bleibt an ihrem Ankerpunkt in der Welt stehen. Verlässt der Kopf den Abstandsbereich der
 * {@link XrReadingRules}, wandert der Anker entlang der Blickachse Kopf–Box mit. Die Box wendet sich dem Kopf zu
 * (keine perspektivische Verkürzung) und ihre Schrift wird so bemessen, dass die Versalhöhe von beiden Augen aus
 * auch in den Ecken der Box mindestens den konfigurierten Winkel einnimmt.</p>
 */
public final class XrWorldTextbox {

    /** Versalhöhe als Anteil der Schriftgröße (Geviert). */
    public static final float CAP_HEIGHT = 0.7f;

    private static final float HALF_IPD = 0.032f;
    private static final int MAX_ITERATIONS = 60;

    private final XrReadingRules rules;
    private final float widthEm;
    private final float heightEm;
    private final Vector3f anchor;

    /**
     * Erzeugt die Box an einem Weltpunkt.
     *
     * @param rules Leseregeln
     * @param anchor Ankerpunkt der Boxmitte (Orientierung wird ignoriert)
     * @param widthEm Breite in Gevierten (≤ 24)
     * @param heightEm Höhe in Gevierten (≥ 1, ≤ 8)
     */
    public XrWorldTextbox(XrReadingRules rules, XrPose anchor, float widthEm, float heightEm) {
        this.rules = Objects.requireNonNull(rules, "rules");
        if (!(widthEm > 0 && widthEm <= 24) || !(heightEm >= 1 && heightEm <= 8)) {
            throw new IllegalArgumentException("Boxgröße außerhalb 24 × 8 Gevierte");
        }
        this.widthEm = widthEm;
        this.heightEm = heightEm;
        this.anchor = new Vector3f(anchor.px(), anchor.py(), anchor.pz());
    }

    /**
     * Platziert die Box für die aktuelle Kopfpose.
     *
     * @param head Kopfpose im selben Raum wie der Anker
     * @return Platzierung mit Schriftgröße
     */
    public XrTextboxLayout layout(XrPose head) {
        Quaternionf headRotation = new Quaternionf(head.qx(), head.qy(), head.qz(), head.qw());
        Vector3f eye = new Vector3f(head.px(), head.py(), head.pz());
        Vector3f toBox = anchor.sub(eye, new Vector3f());
        float distance = toBox.length();
        float clamped = Math.clamp(distance, rules.minDistance(), rules.maxDistance());
        if (distance < 1e-3f) {
            headRotation.transform(toBox.set(0, 0, -1));
        }
        toBox.normalize();
        if (clamped != distance) {
            anchor.set(toBox).mul(clamped).add(eye);
        }
        Vector3f normal = toBox.negate(new Vector3f());
        Vector3f worldUp = Math.abs(normal.y) > 0.99f ? new Vector3f(0, 0, -1) : new Vector3f(0, 1, 0);
        Vector3f right = worldUp.cross(normal, new Vector3f()).normalize();
        Vector3f up = normal.cross(right, new Vector3f());
        Quaternionf q = new Matrix3f(right, up, normal).getNormalizedRotation(new Quaternionf());
        Vector3f eyeAxis = headRotation.transform(new Vector3f(HALF_IPD, 0, 0));
        Vector3f[] eyes = {eye.add(eyeAxis, new Vector3f()), eye.sub(eyeAxis, new Vector3f())};
        float fontSize = fitFontSize(eyes, right, up, clamped);
        XrPose pose = new XrPose(anchor.x, anchor.y, anchor.z, q.x, q.y, q.z, q.w);
        return new XrTextboxLayout(pose, widthEm * fontSize, heightEm * fontSize, fontSize, clamped);
    }

    private float fitFontSize(Vector3f[] eyes, Vector3f right, Vector3f up, float distance) {
        float target = (float) Math.toRadians(rules.minAngleDegrees());
        float fontSize = target * distance / CAP_HEIGHT;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            float worst = worstCapAngle(eyes, right, up, fontSize);
            if (worst >= target) {
                return fontSize;
            }
            fontSize *= target / worst * 1.001f;
        }
        throw new IllegalStateException("Mindestwinkel für diese Boxgröße nicht erreichbar");
    }

    private float worstCapAngle(Vector3f[] eyes, Vector3f right, Vector3f up, float fontSize) {
        float cap = CAP_HEIGHT * fontSize;
        float halfWidth = widthEm * fontSize / 2;
        float halfHeight = heightEm * fontSize / 2;
        float worst = Float.MAX_VALUE;
        for (Vector3f eye : eyes) {
            for (float x : new float[] {-halfWidth, halfWidth}) {
                for (float bottom : new float[] {-halfHeight, halfHeight - cap}) {
                    Vector3f low = new Vector3f(anchor).fma(x, right).fma(bottom, up).sub(eye);
                    Vector3f high = new Vector3f(anchor).fma(x, right).fma(bottom + cap, up).sub(eye);
                    worst = Math.min(worst, low.angle(high));
                }
            }
        }
        return worst;
    }
}
