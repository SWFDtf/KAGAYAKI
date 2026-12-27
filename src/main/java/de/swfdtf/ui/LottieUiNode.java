package de.swfdtf.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.VectorPathUiCanvas;
import de.swfdtf.math.Easing;
import de.swfdtf.math.Rect2f;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Spielt eine Lottie-/Bodymovin-JSON-Animation als Vektorpfade ab ({@code #1936}), eingepasst in die Knotengrenzen
 * und in Schleife.
 *
 * <p>Teilmenge: Shape-Ebenen mit Elternebene, Gruppen, Rechteck, Ellipse, Pfad, einfarbige Füllung und Kontur,
 * Transformationen und Keyframes mit Bézier-Tempo oder Halten. Nicht unterstützt und nur in {@link #ignored}
 * vermerkt: andere Ebenenarten (Bild, Text, Vorkomposition), Verläufe, Trim-Paths, Masken, Mattes, Effekte,
 * Expressions und getrennte X/Y-Positionen. Gruppendeckkraft gilt je Form, nicht für die Gruppe als Bild.</p>
 */
public class LottieUiNode extends UiNode implements AutoCloseable {

    /** Kontrollpunktabstand einer Viertelkreis-Bézierkurve. */
    private static final float KAPPA = 0.5523f;

    /** Eine Form: Punkte {@code x, y, c1x, c1y, c2x, c2y, ...} im Koordinatensystem der Animation. */
    private record Contour(List<Vector2f> points, boolean closed) {
    }

    private final float width;
    private final float height;
    private final float frameRate;
    private final float firstFrame;
    private final float endFrame;
    private final List<JsonObject> layers = new ArrayList<>();
    private final Set<String> ignored = new TreeSet<>();
    private VectorPathUiCanvas canvas;
    private double seconds;
    private Matrix3x2f fit;
    private int targetFbo;
    private int targetWidth;
    private int targetHeight;

    /**
     * Liest eine Animation.
     *
     * @param json Lottie-JSON
     * @throws IllegalArgumentException wenn Größe, Bildrate, Dauer oder Ebenen fehlen
     */
    public LottieUiNode(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        this.width = number(root, "w", 0);
        this.height = number(root, "h", 0);
        this.frameRate = number(root, "fr", 0);
        this.firstFrame = number(root, "ip", 0);
        this.endFrame = number(root, "op", 0);
        if (width <= 0 || height <= 0 || frameRate <= 0 || endFrame <= firstFrame || !root.has("layers")) {
            throw new IllegalArgumentException("Keine Lottie-Animation: w, h, fr, ip, op, layers erwartet");
        }
        root.getAsJsonArray("layers").forEach(l -> layers.add(l.getAsJsonObject()));
    }

    /**
     * Aktuelles Bild der Animation.
     *
     * @return Frame-Nummer
     */
    public float frame() {
        return firstFrame + (float) (seconds * frameRate % (endFrame - firstFrame));
    }

    /**
     * Beim Zeichnen übergangene Bestandteile.
     *
     * @return Kennungen wie {@code layer:5} oder {@code shape:gf}
     */
    public Set<String> ignored() {
        return Set.copyOf(ignored);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        seconds += dt;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        Rect2f b = getBounds();
        if (pipeline == null || !pipeline.isInitialized() || b.width() <= 0.0f || b.height() <= 0.0f) {
            return;
        }
        if (canvas == null) {
            canvas = new VectorPathUiCanvas();
        }
        Framebuffer target = pipeline.getOffscreenFramebuffer();
        targetFbo = target.getFboId();
        targetWidth = target.getWidth();
        targetHeight = target.getHeight();
        float density = targetWidth / (float) pipeline.getLogicalWidth();
        float scale = Math.min(b.width() / width, b.height() / height);
        fit = new Matrix3x2f().scale(density)
                .translate(b.x() + (b.width() - width * scale) / 2.0f, b.y() + (b.height() - height * scale) / 2.0f)
                .scale(scale);
        float frame = frame();
        // Die erste Ebene liegt oben.
        for (int i = layers.size() - 1; i >= 0; i--) {
            JsonObject layer = layers.get(i);
            if ((int) number(layer, "ty", -1) != 4) {
                ignored.add("layer:" + (int) number(layer, "ty", -1));
            } else if (frame >= number(layer, "ip", firstFrame) && frame < number(layer, "op", endFrame)
                    && layer.has("shapes")) {
                Matrix3x2f matrix = new Matrix3x2f(fit).mul(layerMatrix(layer, frame, 0));
                float opacity = getAlpha() * opacity(layer.getAsJsonObject("ks"), frame);
                group(layer.getAsJsonArray("shapes"), matrix, opacity, frame);
            }
        }
    }

    private Matrix3x2f layerMatrix(JsonObject layer, float frame, int depth) {
        Matrix3x2f own = transform(layer.getAsJsonObject("ks"), frame);
        if (layer.has("parent") && depth < layers.size()) {
            for (JsonObject other : layers) {
                if (other.has("ind") && other.get("ind").getAsInt() == layer.get("parent").getAsInt()) {
                    return layerMatrix(other, frame, depth + 1).mul(own);
                }
            }
        }
        return own;
    }

    /** Zeichnet eine Formliste und liefert ihre Konturen; spätere Einträge liegen unten. */
    private List<Contour> group(JsonArray items, Matrix3x2f parent, float parentOpacity, float frame) {
        Matrix3x2f matrix = new Matrix3x2f(parent);
        float opacity = parentOpacity;
        for (JsonElement e : items) {
            JsonObject item = e.getAsJsonObject();
            if ("tr".equals(item.get("ty").getAsString())) {
                matrix.mul(transform(item, frame));
                opacity *= opacity(item, frame);
            }
        }
        List<Contour> contours = new ArrayList<>();
        List<Runnable> paints = new ArrayList<>();
        for (JsonElement e : items) {
            JsonObject item = e.getAsJsonObject();
            String type = item.get("ty").getAsString();
            float alpha = opacity;
            switch (type) {
                case "gr" -> {
                    JsonArray children = item.getAsJsonArray("it");
                    List<Contour> collected = new ArrayList<>();
                    paints.add(() -> collected.addAll(group(children, matrix, alpha, frame)));
                }
                case "rc" -> contours.add(rectangle(item, matrix, frame));
                case "el" -> contours.add(ellipse(item, matrix, frame));
                case "sh" -> contours.add(path(item.getAsJsonObject("ks"), matrix, frame));
                case "fl", "st" -> {
                    List<Contour> painted = List.copyOf(contours);
                    paints.add(() -> paint(item, painted, matrix, alpha, frame));
                }
                case "tr" -> {
                }
                default -> ignored.add("shape:" + type);
            }
        }
        for (int i = paints.size() - 1; i >= 0; i--) {
            paints.get(i).run();
        }
        return contours;
    }

    private void paint(JsonObject item, List<Contour> contours, Matrix3x2f matrix, float opacity, float frame) {
        float[] c = value(item.get("c"), frame);
        float[] o = value(item.get("o"), frame);
        float[] rgba = {c[0], c[1], c[2], opacity * (o.length > 0 ? o[0] / 100.0f : 1.0f)};
        boolean stroke = "st".equals(item.get("ty").getAsString());
        for (Contour contour : contours) {
            List<Vector2f> p = contour.points();
            canvas.moveTo(p.getFirst().x, p.getFirst().y);
            for (int i = 1; i + 2 < p.size(); i += 3) {
                canvas.cubicTo(p.get(i).x, p.get(i).y, p.get(i + 1).x, p.get(i + 1).y, p.get(i + 2).x,
                        p.get(i + 2).y);
            }
            if (stroke && contour.closed()) {
                canvas.closePath();
            }
        }
        if (contours.isEmpty()) {
            return;
        }
        if (stroke) {
            double width = value(item.get("w"), frame)[0] * Math.sqrt(Math.abs(matrix.determinant()));
            canvas.stroke(width, rgba, targetFbo, targetWidth, targetHeight);
        } else {
            canvas.fill(number(item, "r", 1) == 2 ? VectorPathUiCanvas.FillRule.EVEN_ODD
                    : VectorPathUiCanvas.FillRule.NON_ZERO, rgba, targetFbo, targetWidth, targetHeight);
        }
    }

    private static Contour rectangle(JsonObject item, Matrix3x2f matrix, float frame) {
        float[] c = value(item.get("p"), frame);
        float[] s = value(item.get("s"), frame);
        float[] radius = value(item.get("r"), frame);
        float r = radius.length == 0 ? 0.0f : Math.min(radius[0], Math.min(s[0], s[1]) / 2.0f);
        float k = r * (1.0f - KAPPA);
        float l = c[0] - s[0] / 2.0f;
        float t = c[1] - s[1] / 2.0f;
        float rt = l + s[0];
        float bt = t + s[1];
        float[] p = {l + r, t,
            l + r, t, rt - r, t, rt - r, t, rt - k, t, rt, t + k, rt, t + r,
            rt, t + r, rt, bt - r, rt, bt - r, rt, bt - k, rt - k, bt, rt - r, bt,
            rt - r, bt, l + r, bt, l + r, bt, l + k, bt, l, bt - k, l, bt - r,
            l, bt - r, l, t + r, l, t + r, l, t + k, l + k, t, l + r, t};
        return contour(p, matrix);
    }

    private static Contour ellipse(JsonObject item, Matrix3x2f matrix, float frame) {
        float[] c = value(item.get("p"), frame);
        float[] s = value(item.get("s"), frame);
        float x = c[0];
        float y = c[1];
        float a = s[0] / 2.0f;
        float b = s[1] / 2.0f;
        float u = a * KAPPA;
        float v = b * KAPPA;
        float[] p = {x, y - b,
            x + u, y - b, x + a, y - v, x + a, y,
            x + a, y + v, x + u, y + b, x, y + b,
            x - u, y + b, x - a, y + v, x - a, y,
            x - a, y - v, x - u, y - b, x, y - b};
        return contour(p, matrix);
    }

    private static Contour contour(float[] xy, Matrix3x2f matrix) {
        List<Vector2f> points = new ArrayList<>(xy.length / 2);
        for (int i = 0; i < xy.length; i += 2) {
            points.add(matrix.transformPosition(new Vector2f(xy[i], xy[i + 1])));
        }
        return new Contour(points, true);
    }

    /** Bézierpfad {@code {v, i, o, c}}; die Tangenten sind relativ zu ihrem Punkt. */
    private static Contour path(JsonObject property, Matrix3x2f matrix, float frame) {
        JsonElement k = property.get("k");
        JsonObject from;
        JsonObject to;
        float mix = 0.0f;
        if (k.isJsonObject()) {
            from = k.getAsJsonObject();
            to = from;
        } else {
            Segment s = segment(k.getAsJsonArray(), frame);
            from = s.from().getAsJsonArray().get(0).getAsJsonObject();
            to = s.to().getAsJsonArray().get(0).getAsJsonObject();
            mix = s.mix();
        }
        boolean closed = from.has("c") && from.get("c").getAsBoolean();
        int n = from.getAsJsonArray("v").size();
        List<Vector2f> points = new ArrayList<>();
        for (int i = 0; i < (closed ? n : n - 1); i++) {
            int next = (i + 1) % n;
            Vector2f a = vertex(from, to, "v", i, mix);
            Vector2f b = vertex(from, to, "v", next, mix);
            if (i == 0) {
                points.add(a);
            }
            points.add(vertex(from, to, "o", i, mix).add(a));
            points.add(vertex(from, to, "i", next, mix).add(b));
            points.add(b);
        }
        points.forEach(matrix::transformPosition);
        return new Contour(points, closed);
    }

    private static Vector2f vertex(JsonObject from, JsonObject to, String key, int index, float mix) {
        JsonArray a = from.getAsJsonArray(key).get(index).getAsJsonArray();
        JsonArray b = to.getAsJsonArray(key).get(index).getAsJsonArray();
        return new Vector2f(a.get(0).getAsFloat(), a.get(1).getAsFloat())
                .lerp(new Vector2f(b.get(0).getAsFloat(), b.get(1).getAsFloat()), mix);
    }

    private Matrix3x2f transform(JsonObject t, float frame) {
        Matrix3x2f m = new Matrix3x2f();
        if (t == null) {
            return m;
        }
        if (t.has("p") && !t.getAsJsonObject("p").has("k")) {
            ignored.add("transform:split-position");
        }
        float[] p = value(t.get("p"), frame);
        float[] r = value(t.get("r"), frame);
        float[] s = value(t.get("s"), frame);
        float[] a = value(t.get("a"), frame);
        if (p.length > 1) {
            m.translate(p[0], p[1]);
        }
        if (r.length > 0) {
            m.rotate((float) Math.toRadians(r[0]));
        }
        if (s.length > 1) {
            m.scale(s[0] / 100.0f, s[1] / 100.0f);
        }
        if (a.length > 1) {
            m.translate(-a[0], -a[1]);
        }
        return m;
    }

    private static float opacity(JsonObject t, float frame) {
        float[] o = t == null ? new float[0] : value(t.get("o"), frame);
        return o.length == 0 ? 1.0f : o[0] / 100.0f;
    }

    /** Zwei Keyframe-Werte und das Mischverhältnis dazwischen. */
    private record Segment(JsonElement from, JsonElement to, float mix) {
    }

    private static Segment segment(JsonArray keys, float frame) {
        int i = 0;
        while (i + 1 < keys.size() && keys.get(i + 1).getAsJsonObject().get("t").getAsFloat() <= frame) {
            i++;
        }
        JsonObject key = keys.get(i).getAsJsonObject();
        boolean last = i + 1 == keys.size();
        // Ältere Exporte: letzter Keyframe ohne "s", Ziel als "e" am vorigen.
        JsonElement from = key.has("s") ? key.get("s") : keys.get(i - 1).getAsJsonObject().get("e");
        if (last || key.has("h") && key.get("h").getAsInt() == 1) {
            return new Segment(from, from, 0.0f);
        }
        JsonObject next = keys.get(i + 1).getAsJsonObject();
        JsonElement to = next.has("s") ? next.get("s") : key.get("e");
        float start = key.get("t").getAsFloat();
        float mix = Math.clamp((frame - start) / (next.get("t").getAsFloat() - start), 0.0f, 1.0f);
        if (key.has("o") && key.has("i")) {
            JsonObject out = key.getAsJsonObject("o");
            JsonObject in = key.getAsJsonObject("i");
            mix = Easing.cubicBezier(mix, first(out.get("x")), first(out.get("y")), first(in.get("x")),
                    first(in.get("y")));
        }
        return new Segment(from, to, mix);
    }

    private static float first(JsonElement e) {
        return (e.isJsonArray() ? e.getAsJsonArray().get(0) : e).getAsFloat();
    }

    /** Wert einer Eigenschaft {@code {a, k}} zum Frame; leer, wenn sie fehlt. */
    private static float[] value(JsonElement property, float frame) {
        if (property == null || !property.getAsJsonObject().has("k")) {
            return new float[0];
        }
        JsonElement k = property.getAsJsonObject().get("k");
        if (k.isJsonPrimitive()) {
            return new float[] {k.getAsFloat()};
        }
        JsonArray array = k.getAsJsonArray();
        if (!array.isEmpty() && array.get(0).isJsonObject()) {
            Segment s = segment(array, frame);
            float[] from = numbers(s.from());
            float[] to = numbers(s.to());
            for (int i = 0; i < from.length; i++) {
                from[i] += (to[i] - from[i]) * s.mix();
            }
            return from;
        }
        return numbers(array);
    }

    private static float[] numbers(JsonElement e) {
        if (e.isJsonPrimitive()) {
            return new float[] {e.getAsFloat()};
        }
        JsonArray array = e.getAsJsonArray();
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsFloat();
        }
        return out;
    }

    private static float number(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    @Override
    public void close() {
        if (canvas != null) {
            canvas.close();
            canvas = null;
        }
    }
}
