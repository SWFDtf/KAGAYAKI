package de.swfdtf.tools;

import de.swfdtf.graphics.ShaderTranspiler;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.ErrorLineCodeArea;
import de.swfdtf.ui.Slider;
import de.swfdtf.ui.UiNode;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shader-Editor mit Hot-Reload, Fehlerzeile und Slidern aus {@code @uniform}-Metadaten ({@code #1323}).
 *
 * <p>Metadaten: {@code uniform float name; // @uniform min=0 max=1 default=0.5}. Scheitert die Übersetzung,
 * bleibt die vorherige Pipeline aktiv und die gemeldete Zeile der Fragment-Stufe wird unterstrichen. Muss auf dem
 * Thread laufen, auf dem die Fabrik kompilieren darf.</p>
 *
 * @param <P> Pipeline-Typ
 */
public final class ShaderTuningEditor<P> extends UiNode implements AutoCloseable {

    private static final Pattern UNIFORM = Pattern.compile(
            "uniform\\s+float\\s+(\\w+)\\s*;\\s*//\\s*@uniform([^\\r\\n]*)");
    private static final Pattern ATTRIBUTE = Pattern.compile("(min|max|default)\\s*=\\s*(-?[0-9.]+)");
    private static final float SLIDER_HEIGHT = 24.0f;

    private final ShaderHotReloader.PipelineFactory<P> factory;
    private final String vertexSource;
    private final ErrorLineCodeArea code = new ErrorLineCodeArea();
    private final Map<String, Float> values = new LinkedHashMap<>();
    private final Map<String, Slider> sliders = new LinkedHashMap<>();
    private P current;
    private String error = "";

    /**
     * Metadaten eines Uniforms.
     *
     * @param name  Name
     * @param min   Minimum
     * @param max   Maximum
     * @param value Vorgabe
     */
    public record Uniform(String name, float min, float max, float value) {
    }

    /**
     * Erzeugt den Editor.
     *
     * @param factory      Pipeline-Fabrik
     * @param vertexSource feste Vertex-Stufe
     */
    public ShaderTuningEditor(ShaderHotReloader.PipelineFactory<P> factory, String vertexSource) {
        this.factory = Objects.requireNonNull(factory, "factory");
        this.vertexSource = Objects.requireNonNull(vertexSource, "vertexSource");
        addChild(code);
    }

    /**
     * Liest die Slider-Metadaten.
     *
     * @param glsl Quelltext
     * @return Uniforms in Quellreihenfolge
     */
    public static List<Uniform> uniforms(String glsl) {
        List<Uniform> out = new ArrayList<>();
        Matcher matcher = UNIFORM.matcher(glsl);
        while (matcher.find()) {
            Map<String, Float> attributes = new LinkedHashMap<>();
            Matcher a = ATTRIBUTE.matcher(matcher.group(2));
            while (a.find()) {
                attributes.put(a.group(1), Float.parseFloat(a.group(2)));
            }
            float min = attributes.getOrDefault("min", 0.0f);
            float max = attributes.getOrDefault("max", 1.0f);
            out.add(new Uniform(matcher.group(1), min, max, attributes.getOrDefault("default", min)));
        }
        return out;
    }

    /**
     * Übernimmt neuen Fragment-Quelltext und übersetzt ihn sofort.
     *
     * @param fragment Quelltext
     * @return {@code true}, wenn die neue Pipeline aktiv ist
     */
    public boolean apply(String fragment) {
        if (!fragment.equals(code.getText())) {
            code.setText(fragment);
        }
        Map<ShaderTranspiler.Stage, ShaderHotReloader.SourceStage> stages =
                new EnumMap<>(ShaderTranspiler.Stage.class);
        stages.put(ShaderTranspiler.Stage.VERTEX,
                new ShaderHotReloader.SourceStage(Path.of("editor.vert"), 0, vertexSource));
        stages.put(ShaderTranspiler.Stage.FRAGMENT,
                new ShaderHotReloader.SourceStage(Path.of("editor.frag"), 0, fragment));
        P next;
        try {
            next = factory.create(new ShaderHotReloader.Program("editor", stages));
        } catch (ShaderHotReloader.ShaderCompileException ex) {
            error = ex.getMessage();
            code.setErrorLine(ex.stage() == ShaderTranspiler.Stage.VERTEX ? 0 : ex.line());
            return false;
        }
        close();
        current = next;
        error = "";
        code.setErrorLine(0);
        rebuildSliders(uniforms(fragment));
        return true;
    }

    private void rebuildSliders(List<Uniform> uniforms) {
        sliders.values().forEach(this::removeChild);
        sliders.clear();
        Map<String, Float> previous = new LinkedHashMap<>(values);
        values.clear();
        for (Uniform u : uniforms) {
            float value = Math.clamp(previous.getOrDefault(u.name(), u.value()), u.min(), u.max());
            values.put(u.name(), value);
            Slider slider = new Slider(value, u.min(), u.max(), v -> values.put(u.name(), v));
            sliders.put(u.name(), slider);
            addChild(slider);
        }
        layout(getBounds());
    }

    /**
     * Liefert die aktive Pipeline.
     *
     * @return letzte gültige Pipeline oder {@code null}
     */
    public P current() {
        return current;
    }

    /**
     * Liefert den Editor.
     *
     * @return Code-Bereich
     */
    public ErrorLineCodeArea codeArea() {
        return code;
    }

    /**
     * Liefert die letzte Compiler-Meldung.
     *
     * @return Meldung oder leer
     */
    public String error() {
        return error;
    }

    /**
     * Liefert die Slider je Uniform.
     *
     * @return Slider
     */
    public Map<String, Slider> sliders() {
        return Collections.unmodifiableMap(sliders);
    }

    /**
     * Liefert die Werte, die vor dem Zeichnen als Uniform zu setzen sind.
     *
     * @return Werte
     */
    public Map<String, Float> values() {
        return Collections.unmodifiableMap(values);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        float codeHeight = Math.max(0.0f, area.height() - sliders.size() * SLIDER_HEIGHT);
        code.layout(new Rect2f(area.x(), area.y(), area.width(), codeHeight));
        float y = area.y() + codeHeight;
        for (Slider slider : sliders.values()) {
            slider.layout(new Rect2f(area.x(), y, area.width(), SLIDER_HEIGHT));
            y += SLIDER_HEIGHT;
        }
    }

    @Override
    public void close() {
        if (current != null) {
            factory.destroy(current);
            current = null;
        }
    }
}
