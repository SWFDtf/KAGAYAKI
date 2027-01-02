package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Text-Batch, der Normaltext <em>und</em> Farb-Emoji im selben Draw-Call zeichnet ({@code #2651}).
 *
 * <p>Alle Glyphen liegen in {@code RGBA8}-Seiten eines {@link GlyphAtlas}: Maskenglyphen (Outline-Text) als
 * Abdeckung im Alpha-Kanal, Farbglyphen ({@link ColorGlyphDecoder}) als vormultiplizierte Pixel – das ist die
 * „eigene Textur-Slice“ der Farbglyphen. Ein Fragment-Shader unterscheidet per Instanzflag zwischen Tönung
 * (Maske) und Direktfarbe. Geblendet wird vormultipliziert ({@code ONE, ONE_MINUS_SRC_ALPHA}); weil die Atlas-Pixel
 * vormultipliziert und die Glyphen mit transparentem Rand gepackt sind, entstehen auch bei bilinearer Filterung
 * keine Alpha-Halos. Je Atlas-Seite wird genau ein instanzierter Draw-Call abgesetzt, ein Dialogfeld braucht also
 * bei einer Seite nur einen.</p>
 *
 * <p>Benötigt einen aktuellen OpenGL-Kontext und einen {@link GlyphAtlas} im Format
 * {@link GlyphAtlas.Format#RGBA8} mit {@link GlyphAtlasGlStorage}.</p>
 */
public final class ColorTextBatch implements AutoCloseable {

    /** Floats je Instanz: Rechteck, UV, Tönung, Parameter. */
    public static final int INSTANCE_FLOATS = 16;

    /** Vertex-Shader (Instanz-Quads aus {@code gl_VertexID}). */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec4 aRect;
            layout(location = 1) in vec4 aUv;
            layout(location = 2) in vec4 aTint;
            layout(location = 3) in vec4 aParam;
            uniform vec2 uViewport;
            out vec2 vUv;
            out vec4 vTint;
            out float vColor;
            void main() {
                vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vec2 p = aRect.xy + corner * aRect.zw;
                vUv = mix(aUv.xy, aUv.zw, corner);
                vTint = aTint;
                vColor = aParam.x;
                gl_Position = vec4(p.x / uViewport.x * 2.0 - 1.0, 1.0 - p.y / uViewport.y * 2.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader: Maske wird getönt, Farbglyphen werden direkt (vormultipliziert) ausgegeben. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec2 vUv;
            in vec4 vTint;
            in float vColor;
            uniform sampler2D uAtlas;
            out vec4 fragColor;
            void main() {
                vec4 t = texture(uAtlas, vUv);
                if (vColor > 0.5) {
                    fragColor = t * vTint.a;
                } else {
                    fragColor = vec4(vTint.rgb * t.a * vTint.a, t.a * vTint.a);
                }
            }
            """;

    private record Meta(float left, float top, float drawWidth, float drawHeight, boolean color) {
    }

    private record Instance(int page, float[] data) {
    }

    private final GlyphAtlas atlas;
    private final int maxGlyphs;
    private final ShaderProgram program;
    private final int vao;
    private final int buffer;
    private final FloatBuffer staging;
    private final List<Instance> pending = new ArrayList<>();
    private final Map<Long, Meta> meta = new HashMap<>();
    private final Map<Integer, ColorGlyphDecoder> decoders = new HashMap<>();
    private int drawCalls;
    private int bufferAllocations;

    /**
     * Erzeugt den Batch samt GL-Objekten.
     *
     * @param atlas     RGBA8-Atlas (GL-Seiten)
     * @param maxGlyphs maximale Glyphenzahl je {@link #flush(int, int)}; der Instanzpuffer wird einmalig in dieser
     *                  Größe angelegt
     */
    public ColorTextBatch(GlyphAtlas atlas, int maxGlyphs) {
        this.atlas = Objects.requireNonNull(atlas, "atlas");
        if (atlas.format() != GlyphAtlas.Format.RGBA8) {
            throw new IllegalArgumentException("ColorTextBatch benötigt einen RGBA8-Atlas");
        }
        if (maxGlyphs < 1) {
            throw new IllegalArgumentException("maxGlyphs < 1");
        }
        this.maxGlyphs = maxGlyphs;
        this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
        this.staging = MemoryUtil.memAllocFloat(maxGlyphs * INSTANCE_FLOATS);
        this.vao = GL30.glGenVertexArrays();
        this.buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) maxGlyphs * INSTANCE_FLOATS * Float.BYTES,
                GL15.GL_DYNAMIC_DRAW);
        bufferAllocations = 1;
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        atlas.setEvictionListener(meta::remove);
    }

    private int paletteNumber;

    /**
     * {@code CPAL}-Palette für folgende {@link #addLayout}-Aufrufe, etwa passend zum UI-Theme ({@code #2778}).
     *
     * @param number Nummer der Palette, 0 = Standard
     */
    public void selectPalette(int number) {
        this.paletteNumber = Math.max(0, number);
    }

    /** Verwirft alle vorgemerkten Glyphen (Beginn eines Frames/Textfelds). */
    public void begin() {
        pending.clear();
    }

    /**
     * Merkt eine Maskenglyphe (Abdeckung im Alpha-Kanal) mit Tönung vor.
     *
     * @param region Atlas-Region
     * @param x      linke Kante in Pixeln (von links)
     * @param y      obere Kante in Pixeln (von oben)
     * @param width  Zielbreite in Pixeln
     * @param height Zielhöhe in Pixeln
     * @param rgba   Tönung (nicht vormultipliziert)
     */
    public void addMask(GlyphAtlas.GlyphRegion region, float x, float y, float width, float height, float[] rgba) {
        add(region, x, y, width, height, rgba[0], rgba[1], rgba[2], rgba[3], 0f);
    }

    /**
     * Merkt eine Farbglyphe (vormultiplizierte Pixel) vor.
     *
     * @param region  Atlas-Region
     * @param x       linke Kante in Pixeln
     * @param y       obere Kante in Pixeln
     * @param width   Zielbreite in Pixeln
     * @param height  Zielhöhe in Pixeln
     * @param opacity Gesamtdeckkraft 0..1
     */
    public void addColor(GlyphAtlas.GlyphRegion region, float x, float y, float width, float height,
                         float opacity) {
        add(region, x, y, width, height, 1f, 1f, 1f, opacity, 1f);
    }

    private void add(GlyphAtlas.GlyphRegion r, float x, float y, float w, float h, float tr, float tg, float tb,
                     float ta, float color) {
        if (pending.size() >= maxGlyphs) {
            throw new IllegalStateException("Mehr als " + maxGlyphs + " Glyphen im Batch");
        }
        float size = atlas.pageSize();
        float u0 = r.x() / size;
        float v0 = r.y() / size;
        float u1 = (r.x() + r.width()) / size;
        float v1 = (r.y() + r.height()) / size;
        float[] data = {x, y, w, h, u0, v0, u1, v1, tr, tg, tb, ta, color, 0f, 0f, 0f};
        pending.add(new Instance(r.page(), data));
    }

    /**
     * Setzt ein Layout aus {@link FontCascadeResolver} in den Batch: Outline-Glyphen als Maske, Farbglyphen
     * (COLR/CBDT/sbix) als Farbbitmap. Fehlende Glyphen werden gerastert und im Atlas abgelegt.
     *
     * @param layout    Layout (Grundlinie {@code y = 0})
     * @param resolver  Kaskade, aus der das Layout stammt
     * @param originX   x der Zeilen-Startposition in Pixeln
     * @param baselineY y der Grundlinie in Pixeln (von oben)
     * @param pixelSize Schriftgröße, mit der das Layout erzeugt wurde
     * @param rgba      Tönung für Maskenglyphen (nicht vormultipliziert)
     */
    public void addLayout(FontCascadeResolver.Layout layout, FontCascadeResolver resolver, float originX,
                          float baselineY, float pixelSize, float[] rgba) {
        for (FontCascadeResolver.PositionedGlyph g : layout.glyphs()) {
            FontCascadeResolver.FontSlot slot = resolver.chain().get(g.slotIndex());
            float size = pixelSize * (float) slot.sizeScale();
            // Die Palette steht über dem Schriftplatz, damit jede ihre eigenen Atlas-Bilder hat.
            long key = key(g.slotIndex(), g.glyphId(), size) | (long) (paletteNumber & 0x7F) << 56;
            GlyphAtlas.GlyphRegion region = atlas.get(key);
            Meta m = region == null ? null : meta.get(key);
            if (m == null) {
                m = rasterize(g, slot, size, key);
                region = m == null ? null : atlas.get(key);
            }
            if (m == null || region == null) {
                continue;
            }
            float x = originX + g.x() + m.left();
            float y = baselineY - g.y() - m.top();
            if (m.color()) {
                addColor(region, x, y, m.drawWidth(), m.drawHeight(), rgba[3]);
            } else {
                addMask(region, x, y, m.drawWidth(), m.drawHeight(), rgba);
            }
        }
    }

    private static long key(int slot, int glyphId, float size) {
        return ((long) slot & 0xFF) << 48 | ((long) glyphId & 0xFFFFFF) << 24 | (Math.round(size * 4) & 0xFFFFFFL);
    }

    private Meta rasterize(FontCascadeResolver.PositionedGlyph g, FontCascadeResolver.FontSlot slot, float size,
                           long key) {
        OpenTypeFontFile font = slot.font();
        ColorGlyphDecoder decoder = decoders.computeIfAbsent(g.slotIndex(), i -> ColorGlyphDecoder.of(font));
        decoder.selectPalette(paletteNumber);
        ColorGlyphDecoder.ColorBitmap color = decoder.render(g.glyphId(), size);
        if (color != null) {
            atlas.put(key, color.width(), color.height(), color.rgba());
            Meta m = new Meta(color.left(), color.top(), color.drawWidth(), color.drawHeight(), true);
            meta.put(key, m);
            return m;
        }
        OpenTypeFontFile.GlyphOutline outline = font.outline(g.glyphId());
        if (outline.isEmpty()) {
            return null;
        }
        double scale = size / font.unitsPerEm();
        int left = (int) Math.floor(outline.xMin() * scale) - 1;
        int top = (int) Math.ceil(outline.yMax() * scale) + 1;
        int w = (int) Math.ceil(outline.xMax() * scale) + 1 - left;
        int h = top - ((int) Math.floor(outline.yMin() * scale) - 1);
        float[] cov = OutlineRasterizer.coverage(outline, scale, w, h, -left, top);
        byte[] rgba = new byte[w * h * 4];
        for (int i = 0; i < cov.length; i++) {
            byte a = (byte) Math.round(cov[i] * 255f);
            rgba[i * 4] = a;
            rgba[i * 4 + 1] = a;
            rgba[i * 4 + 2] = a;
            rgba[i * 4 + 3] = a;
        }
        atlas.put(key, w, h, rgba);
        Meta m = new Meta(left, top, w, h, false);
        meta.put(key, m);
        return m;
    }

    /**
     * Zeichnet alle vorgemerkten Glyphen: ein instanzierter Draw-Call je benutzter Atlas-Seite.
     *
     * @param viewportW Breite des Renderziels in Pixeln
     * @param viewportH Höhe des Renderziels in Pixeln
     * @return Zahl der abgesetzten Draw-Calls
     */
    public int flush(int viewportW, int viewportH) {
        drawCalls = 0;
        if (pending.isEmpty()) {
            return 0;
        }
        List<Instance> sorted = new ArrayList<>(pending);
        sorted.sort((a, b) -> Integer.compare(a.page(), b.page()));
        staging.clear();
        for (Instance instance : sorted) {
            staging.put(instance.data());
        }
        staging.flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, staging);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        program.bind();
        program.setUniformVec2("uViewport", viewportW, viewportH);
        program.setUniformInt("uAtlas", 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL30.glBindVertexArray(vao);
        int stride = INSTANCE_FLOATS * Float.BYTES;
        int first = 0;
        while (first < sorted.size()) {
            int page = sorted.get(first).page();
            int end = first;
            while (end < sorted.size() && sorted.get(end).page() == page) {
                end++;
            }
            long base = (long) first * stride;
            for (int attrib = 0; attrib < 4; attrib++) {
                GL20.glEnableVertexAttribArray(attrib);
                GL20.glVertexAttribPointer(attrib, 4, GL11.GL_FLOAT, false, stride, base + attrib * 16L);
                GL33.glVertexAttribDivisor(attrib, 1);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, page);
            GL31.glDrawArraysInstanced(GL11.GL_TRIANGLE_STRIP, 0, 4, end - first);
            drawCalls++;
            first = end;
        }
        GL30.glBindVertexArray(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        program.unbind();
        if (!blend) {
            GL11.glDisable(GL11.GL_BLEND);
        }
        return drawCalls;
    }

    /**
     * Liefert die Zahl der seit {@link #begin()} vorgemerkten Glyphen.
     *
     * @return vorgemerkte Glyphen
     */
    public int pendingGlyphs() {
        return pending.size();
    }

    /**
     * Liefert die Draw-Calls des letzten {@link #flush(int, int)}.
     *
     * @return Draw-Calls
     */
    public int lastDrawCalls() {
        return drawCalls;
    }

    /**
     * Liefert die Zahl der Instanzpuffer-Allokationen seit Erzeugung (bleibt 1: keine Reallokation je Frame).
     *
     * @return Allokationen
     */
    public int bufferAllocations() {
        return bufferAllocations;
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(buffer);
        MemoryUtil.memFree(staging);
    }
}
