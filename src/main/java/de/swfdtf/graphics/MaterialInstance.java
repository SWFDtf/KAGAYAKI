package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Material-Instanz-System mit Parameter-Overrides ({@code #4638}): trennt das Material-Template (Shader-Graph)
 * von Instanzen mit überschriebenen Skalaren, Farben und Texturen, die in einem bindless Material-SSBO landen.
 *
 * <p>Ein {@link Template} beschreibt den Shader ({@link ShaderGraphCompiler.Result}) und die Parameter mit
 * Standardwerten. Der {@link Store} registriert ein Template einmal (= genau <em>eine</em> Pipeline, gleich viele
 * Instanzen) und hält den CPU-Spiegel des Material-SSBO. Jede neue Instanz zeigt zunächst auf den gemeinsamen
 * Standard-Datensatz des Templates (kein eigener SSBO-Platz, kein Upload). Der erste Override legt einen eigenen
 * Datensatz an (Copy-on-Write); {@link Store#flush()} lädt <em>genau einen</em> Upload pro geänderter Instanz
 * hoch, unabhängig davon, wie viele Parameter sich geändert haben. Die Shader lesen die Parameter über den
 * {@link MaterialInstance#recordIndex() Datensatz-Index} (bindless: ein Index statt Descriptor-Sets).</p>
 *
 * <p>Layout eines Datensatzes (std430-artig): {@code float}/Textur-Index 4 Byte, {@code vec2} 8 Byte
 * ausgerichtet, {@code vec3}/{@code vec4}/Farbe 16 Byte ausgerichtet; Datensatzgröße auf 16 Byte aufgerundet.
 * Der Upload geht über {@link Sink} (echter Puffer-Upload, im Test ein Zähler).</p>
 */
public final class MaterialInstance {

    /** Art eines Parameters. */
    public enum ParamKind {
        /** Skalar. */
        FLOAT(1, 4),
        /** {@code vec2}. */
        VEC2(2, 8),
        /** {@code vec3}. */
        VEC3(3, 16),
        /** {@code vec4}. */
        VEC4(4, 16),
        /** RGBA-Farbe (wie {@code vec4}). */
        COLOR(4, 16),
        /** Bindless-Texturindex ({@code uint}). */
        TEXTURE(1, 4);

        private final int components;
        private final int alignment;

        ParamKind(int components, int alignment) {
            this.components = components;
            this.alignment = alignment;
        }

        /**
         * Anzahl der Komponenten.
         *
         * @return 1..4
         */
        public int components() {
            return components;
        }
    }

    /**
     * Parameter eines Templates.
     *
     * @param name     Name
     * @param kind     Art
     * @param defaults Standardwerte ({@code kind.components()} Werte; bei {@code TEXTURE} der Standard-Texturindex)
     */
    public record Param(String name, ParamKind kind, float[] defaults) {

        /**
         * Prüft und kopiert die Standardwerte.
         *
         * @param name     Name
         * @param kind     Art
         * @param defaults Standardwerte
         */
        public Param {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(kind, "kind");
            if (defaults.length != kind.components()) {
                throw new IllegalArgumentException(name + ": " + kind + " braucht " + kind.components() + " Werte");
            }
            defaults = defaults.clone();
        }
    }

    /** Material-Template: Shader-Graph, Parameter und Datensatz-Layout. */
    public static final class Template {
        private final String name;
        private final ShaderGraphCompiler.Result shader;
        private final List<Param> params;
        private final Map<String, Integer> offsets = new LinkedHashMap<>();
        private final int recordSize;

        /**
         * Erzeugt ein Template.
         *
         * @param name   Name
         * @param shader kompilierter Shader-Graph
         * @param params Parameter (eindeutige Namen)
         */
        public Template(String name, ShaderGraphCompiler.Result shader, List<Param> params) {
            this.name = Objects.requireNonNull(name, "name");
            this.shader = Objects.requireNonNull(shader, "shader");
            this.params = List.copyOf(params);
            int offset = 0;
            for (Param p : this.params) {
                offset = (offset + p.kind().alignment - 1) & -p.kind().alignment;
                if (offsets.putIfAbsent(p.name(), offset) != null) {
                    throw new IllegalArgumentException("Parameter doppelt: " + p.name());
                }
                offset += p.kind().components * 4;
            }
            this.recordSize = Math.max(16, (offset + 15) & -16);
        }

        /**
         * Name des Templates.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Shader des Templates.
         *
         * @return kompilierter Shader-Graph
         */
        public ShaderGraphCompiler.Result shader() {
            return shader;
        }

        /**
         * Datensatzgröße im SSBO.
         *
         * @return Bytes (Vielfaches von 16)
         */
        public int recordSize() {
            return recordSize;
        }

        /**
         * Byte-Offset eines Parameters im Datensatz.
         *
         * @param param Parametername
         * @return Offset
         * @throws IllegalArgumentException bei unbekanntem Parameter
         */
        public int offsetOf(String param) {
            Integer o = offsets.get(param);
            if (o == null) {
                throw new IllegalArgumentException("Unbekannter Parameter " + param + " in Template " + name);
            }
            return o;
        }

        private Param param(String param) {
            offsetOf(param);
            return params.stream().filter(p -> p.name().equals(param)).findFirst().orElseThrow();
        }

        private void writeDefaults(ByteBuffer record) {
            for (Param p : params) {
                writeValue(record, offsets.get(p.name()), p.kind(), p.defaults());
            }
        }
    }

    /** Ziel der SSBO-Uploads ({@code glBufferSubData}/{@code vkCmdCopyBuffer}). */
    @FunctionalInterface
    public interface Sink {

        /**
         * Lädt Bytes in den Material-SSBO.
         *
         * @param byteOffset Ziel-Offset im SSBO
         * @param data       Daten ({@code remaining()} Bytes)
         */
        void upload(long byteOffset, ByteBuffer data);
    }

    private final Store store;
    private final Template template;
    private int record;
    private boolean ownRecord;
    private boolean dirty;

    private MaterialInstance(Store store, Template template, int defaultRecord) {
        this.store = store;
        this.template = template;
        this.record = defaultRecord;
    }

    /**
     * Template der Instanz.
     *
     * @return Template
     */
    public Template template() {
        return template;
    }

    /**
     * Index des Datensatzes im Material-SSBO (Slot, nicht Byte-Offset).
     *
     * @return Slot-Index
     */
    public int recordIndex() {
        return record;
    }

    /**
     * Pipeline-Id des Templates.
     *
     * @return Pipeline-Id
     */
    public int pipelineId() {
        return store.templatePipeline.get(template);
    }

    /**
     * Überschreibt einen Skalar-, Vektor- oder Farbparameter.
     *
     * @param param  Parametername
     * @param values Werte ({@code kind.components()} Stück)
     * @return diese Instanz
     */
    public MaterialInstance set(String param, float... values) {
        Param p = template.param(param);
        if (p.kind() == ParamKind.TEXTURE) {
            throw new IllegalArgumentException(param + " ist eine Textur, setTexture verwenden");
        }
        if (values.length != p.kind().components()) {
            throw new IllegalArgumentException(param + ": " + p.kind().components() + " Werte erwartet");
        }
        write(p, values);
        return this;
    }

    /**
     * Überschreibt einen Textur-Parameter mit einem Bindless-Index.
     *
     * @param param        Parametername
     * @param bindlessIndex Index im Bindless-Heap
     * @return diese Instanz
     */
    public MaterialInstance setTexture(String param, int bindlessIndex) {
        Param p = template.param(param);
        if (p.kind() != ParamKind.TEXTURE) {
            throw new IllegalArgumentException(param + " ist keine Textur");
        }
        write(p, new float[]{bindlessIndex});
        return this;
    }

    private void write(Param p, float[] values) {
        if (!ownRecord) {
            record = store.allocateRecord();
            ownRecord = true;
            store.copyDefaults(template, record);
        }
        ByteBuffer view = store.mirror.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        view.position(record * store.stride + template.offsetOf(p.name()));
        writeValue(view, 0, p.kind(), values);
        if (!dirty) {
            dirty = true;
            store.dirtyInstances.add(this);
        }
    }

    private static void writeValue(ByteBuffer buffer, int offset, ParamKind kind, float[] values) {
        int base = buffer.position();
        for (int i = 0; i < kind.components(); i++) {
            if (kind == ParamKind.TEXTURE) {
                buffer.putInt(base + offset + i * 4, (int) values[i]);
            } else {
                buffer.putFloat(base + offset + i * 4, values[i]);
            }
        }
    }

    /**
     * Material-SSBO: CPU-Spiegel, Slot-Verwaltung, Pipeline-Registrierung und Upload-Zähler.
     */
    public static final class Store {
        private final Sink sink;
        private final int stride;
        private final int maxSlots;
        private final ByteBuffer mirror;
        private final Map<String, Integer> pipelineByShader = new HashMap<>();
        private final Map<Template, Integer> templatePipeline = new HashMap<>();
        private final Map<Template, Integer> defaultRecord = new HashMap<>();
        private final List<MaterialInstance> dirtyInstances = new ArrayList<>();
        private final List<Template> pendingDefaults = new ArrayList<>();
        private int usedSlots;
        private long uploads;
        private long uploadedBytes;

        /**
         * Erzeugt den Store.
         *
         * @param maxSlots Zahl der Datensätze im Material-SSBO
         * @param stride   Größe eines Datensatzes in Bytes (Vielfaches von 16, mindestens jede Template-Größe)
         * @param sink     Ziel der Uploads
         */
        public Store(int maxSlots, int stride, Sink sink) {
            if (maxSlots < 1 || stride < 16 || stride % 16 != 0) {
                throw new IllegalArgumentException("maxSlots=" + maxSlots + ", stride=" + stride);
            }
            this.maxSlots = maxSlots;
            this.stride = stride;
            this.sink = Objects.requireNonNull(sink, "sink");
            this.mirror = ByteBuffer.allocateDirect(maxSlots * stride).order(ByteOrder.LITTLE_ENDIAN);
        }

        /**
         * Registriert ein Template: legt seine Pipeline (je verschiedenem Shader genau eine) und den
         * Standard-Datensatz an.
         *
         * @param template Template
         * @return Pipeline-Id
         * @throws IllegalArgumentException wenn der Datensatz des Templates größer als der Stride ist
         */
        public int register(Template template) {
            Integer existing = templatePipeline.get(template);
            if (existing != null) {
                return existing;
            }
            if (template.recordSize > stride) {
                throw new IllegalArgumentException("Template " + template.name + " braucht " + template.recordSize
                        + " B > Stride " + stride);
            }
            int pipeline = pipelineByShader.computeIfAbsent(template.shader.glsl(), k -> pipelineByShader.size());
            templatePipeline.put(template, pipeline);
            int slot = allocateRecord();
            ByteBuffer view = mirror.duplicate().order(ByteOrder.LITTLE_ENDIAN);
            view.position(slot * stride);
            template.writeDefaults(view);
            defaultRecord.put(template, slot);
            pendingDefaults.add(template);
            return pipeline;
        }

        /**
         * Erzeugt eine Instanz, die zunächst den Standard-Datensatz des Templates teilt.
         *
         * @param template registriertes Template
         * @return Instanz
         * @throws IllegalStateException wenn das Template nicht registriert ist
         */
        public MaterialInstance instantiate(Template template) {
            Integer slot = defaultRecord.get(template);
            if (slot == null) {
                throw new IllegalStateException("Template nicht registriert: " + template.name());
            }
            return new MaterialInstance(this, template, slot);
        }

        private int allocateRecord() {
            if (usedSlots >= maxSlots) {
                throw new IllegalStateException("Material-SSBO voll (" + maxSlots + " Datensätze)");
            }
            return usedSlots++;
        }

        private void copyDefaults(Template template, int target) {
            int source = defaultRecord.get(template);
            ByteBuffer from = mirror.duplicate().order(ByteOrder.LITTLE_ENDIAN);
            from.position(source * stride).limit((source + 1) * stride);
            ByteBuffer to = mirror.duplicate().order(ByteOrder.LITTLE_ENDIAN);
            to.position(target * stride);
            to.put(from);
        }

        /**
         * Lädt die Standard-Datensätze neu registrierter Templates (je Template ein Upload) und je geänderter
         * Instanz genau einen Datensatz hoch.
         *
         * @return Zahl der Uploads dieses Aufrufs
         */
        public int flush() {
            int count = 0;
            for (Template t : pendingDefaults) {
                upload(defaultRecord.get(t));
                count++;
            }
            pendingDefaults.clear();
            for (MaterialInstance m : dirtyInstances) {
                upload(m.record);
                m.dirty = false;
                count++;
            }
            dirtyInstances.clear();
            return count;
        }

        private void upload(int slot) {
            ByteBuffer data = mirror.duplicate().order(ByteOrder.LITTLE_ENDIAN);
            data.position(slot * stride).limit((slot + 1) * stride);
            sink.upload((long) slot * stride, data.slice().order(ByteOrder.LITTLE_ENDIAN));
            uploads++;
            uploadedBytes += stride;
        }

        /**
         * Anzahl der erzeugten Pipelines (eine je verschiedenem Template-Shader).
         *
         * @return Pipeline-Zahl
         */
        public int pipelineCount() {
            return pipelineByShader.size();
        }

        /**
         * Gesamtzahl der SSBO-Uploads seit Erzeugung.
         *
         * @return Uploads
         */
        public long uploadCount() {
            return uploads;
        }

        /**
         * Gesamtzahl der hochgeladenen Bytes.
         *
         * @return Bytes
         */
        public long uploadedBytes() {
            return uploadedBytes;
        }

        /**
         * Liest den CPU-Spiegel des Datensatzes einer Instanz.
         *
         * @param instance Instanz
         * @return Kopie des Datensatzes ({@code stride} Bytes)
         */
        public ByteBuffer record(MaterialInstance instance) {
            ByteBuffer view = mirror.duplicate().order(ByteOrder.LITTLE_ENDIAN);
            view.position(instance.record * stride).limit((instance.record + 1) * stride);
            ByteBuffer copy = ByteBuffer.allocate(stride).order(ByteOrder.LITTLE_ENDIAN);
            copy.put(view).flip();
            return copy;
        }
    }
}
