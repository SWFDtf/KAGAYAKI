package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.VideoPlayer;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gebärdensprach-Bild-in-Bild ({@code #1933}): verschieb-, skalier- und spiegelbar, folgt den Dialogzeilen über
 * Zeitmarken je Zeilenkennung. Skip und Sprachwechsel berechnen das Bild direkt aus Zeile und Zeit, ohne Drift.
 */
public final class SignLanguagePipWidget extends UiNode {

    private static final float GRIP = 24.0f;
    private static final float MIN_WIDTH = 160.0f;
    private static final float MAX_WIDTH = 960.0f;

    /**
     * Zeitmarke einer Dialogzeile im Clip.
     *
     * @param start Sekunden
     * @param end   Sekunden
     */
    public record Cue(double start, double end) {
    }

    /**
     * Frei anspringbarer Clip einer Sprache.
     *
     * @param width  Breite
     * @param height Höhe
     * @param fps    Bildrate
     * @param frames RGBA-Bilder
     * @param cues   Zeilenkennung zu Zeitmarke
     */
    public record Clip(int width, int height, double fps, List<byte[]> frames, Map<String, Cue> cues) {

        /**
         * Dekodiert eine kurze Bildquelle vollständig (wahlfreier Zugriff).
         *
         * @param source    Quelle, z. B. {@link VideoPlayer.FfmpegProcessFrameSource}
         * @param maxFrames Obergrenze
         * @param cues      Zeitmarken
         * @return Clip
         */
        public static Clip decode(VideoPlayer.FrameSource source, int maxFrames, Map<String, Cue> cues) {
            List<byte[]> frames = new ArrayList<>();
            byte[] frame = source.nextRgbaFrame();
            while (frame != null && frames.size() < maxFrames) {
                frames.add(frame.clone());
                frame = source.nextRgbaFrame();
            }
            return new Clip(source.getWidth(), source.getHeight(), source.getFps(), frames, cues);
        }
    }

    private final Map<String, Clip> clips = new HashMap<>();
    private final UiSpring posX;
    private final UiSpring posY;
    private final Rect2f screen;
    private String language;
    private String line;
    private double elapsed;
    private float width = 320.0f;
    private boolean mirrored;
    private boolean reducedMotion;
    private int drag;
    private float grabX;
    private float grabY;
    private int texture;
    private int textureWidth;
    private int textureHeight;
    private byte[] uploaded;

    /**
     * Erzeugt das Overlay unten rechts.
     *
     * @param screen Bildschirmfläche
     */
    public SignLanguagePipWidget(Rect2f screen) {
        this.screen = screen;
        this.posX = new UiSpring(0.8, 0.3, screen.x() + screen.width() - 340.0f);
        this.posY = new UiSpring(0.8, 0.3, screen.y() + screen.height() - 440.0f);
        apply();
    }

    /**
     * Legt den Clip einer Sprache ab; die erste Sprache wird aktiv.
     *
     * @param code Sprache
     * @param clip Clip
     */
    public void addClip(String code, Clip clip) {
        clips.put(code, clip);
        if (language == null) {
            language = code;
        }
        apply();
    }

    /**
     * Neue Dialogzeile (auch beim Text-Skip): springt an deren Startmarke.
     *
     * @param lineId Zeilenkennung
     */
    public void showLine(String lineId) {
        line = lineId;
        elapsed = 0.0;
    }

    /**
     * Sprachwechsel: dieselbe Zeile im anderen Clip, an gleicher relativer Stelle.
     *
     * @param code Sprache
     */
    public void setLanguage(String code) {
        Cue before = cue();
        double fraction = before == null || before.end() <= before.start() ? 0.0
                : Math.min(1.0, elapsed / (before.end() - before.start()));
        language = code;
        Cue after = cue();
        elapsed = after == null ? 0.0 : fraction * (after.end() - after.start());
        apply();
    }

    private Clip clip() {
        return clips.get(language);
    }

    private Cue cue() {
        Clip clip = clip();
        return clip == null || line == null ? null : clip.cues().get(line);
    }

    /**
     * Anzuzeigendes Bild.
     *
     * @return Index oder -1 ohne Zeile; nach Zeilenende bleibt das letzte Bild der Zeile
     */
    public int frameIndex() {
        Cue cue = cue();
        if (cue == null || clip().frames().isEmpty()) {
            return -1;
        }
        double time = Math.min(cue.start() + elapsed, cue.end());
        int index = (int) Math.floor(time * clip().fps() + 1.0e-6);
        int last = (int) Math.ceil(cue.end() * clip().fps() - 1.0e-6) - 1;
        return Math.clamp(index, 0, Math.min(Math.max(0, last), clip().frames().size() - 1));
    }

    /**
     * Spiegelt horizontal.
     *
     * @param value gespiegelt
     */
    public void setFlipped(boolean value) {
        this.mirrored = value;
    }

    /**
     * Reduzierte Bewegung: kein Nachfedern am Rand.
     *
     * @param reduced an oder aus
     */
    public void setReducedMotion(boolean reduced) {
        this.reducedMotion = reduced;
    }

    /**
     * Setzt die Breite (Seitenverhältnis folgt dem Clip).
     *
     * @param value Pixel
     */
    public void setPipWidth(float value) {
        width = Math.clamp(value, MIN_WIDTH, MAX_WIDTH);
        apply();
    }

    private void apply() {
        Clip clip = clip();
        float height = clip == null ? width * 1.25f : width * clip.height() / clip.width();
        layout(new Rect2f((float) posX.value(), (float) posY.value(), width, height));
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        // Das Overlay bestimmt seine Lage selbst; ein Elternlayout überschreibt sie nicht.
        float height = clips == null || clip() == null ? width * 1.25f : width * clip().height() / clip().width();
        super.layout(new Rect2f(posX == null ? resolvedBounds.x() : (float) posX.value(),
                posY == null ? resolvedBounds.y() : (float) posY.value(), width, height));
    }

    @Override
    public void update(double dt) {
        elapsed += dt;
        posX.advance(dt);
        posY.advance(dt);
        apply();
        super.update(dt);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f b = getBounds();
        if (!b.contains(lx, ly)) {
            return false;
        }
        drag = lx >= b.x() + b.width() - GRIP && ly >= b.y() + b.height() - GRIP ? 2 : 1;
        grabX = lx - b.x();
        grabY = ly - b.y();
        posX.snap(posX.value());
        posY.snap(posY.value());
        return true;
    }

    private float rubber(float value, float min, float max) {
        float over = value < min ? value - min : value > max ? value - max : 0.0f;
        return over == 0.0f ? value : value - over + over * 0.35f;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        Rect2f b = getBounds();
        if (drag == 1) {
            posX.snap(rubber(lx - grabX, screen.x(), screen.x() + screen.width() - b.width()));
            posY.snap(rubber(ly - grabY, screen.y(), screen.y() + screen.height() - b.height()));
            apply();
        } else if (drag == 2) {
            setPipWidth(lx - b.x() + (b.width() - grabX));
            grabX = lx - b.x();
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (drag == 0) {
            return false;
        }
        drag = 0;
        Rect2f b = getBounds();
        float x = Math.clamp(b.x(), screen.x(), Math.max(screen.x(), screen.x() + screen.width() - b.width()));
        float y = Math.clamp(b.y(), screen.y(), Math.max(screen.y(), screen.y() + screen.height() - b.height()));
        if (reducedMotion) {
            posX.snap(x);
            posY.snap(y);
            apply();
        } else {
            posX.retarget(x);
            posY.retarget(y);
        }
        return true;
    }

    /** Gibt die Textur frei. */
    public void dispose() {
        RenderPipeline2D.flushPendingQuads();
        if (texture != 0) {
            GL11.glDeleteTextures(texture);
            texture = 0;
        }
    }

    private void upload(byte[] frame) {
        RenderPipeline2D.flushPendingQuads();
        Clip clip = clip();
        ByteBuffer data = MemoryUtil.memAlloc(frame.length);
        try {
            data.put(frame).flip();
            if (texture == 0 || textureWidth != clip.width() || textureHeight != clip.height()) {
                dispose();
                texture = GL11.glGenTextures();
                textureWidth = clip.width();
                textureHeight = clip.height();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA8, textureWidth, textureHeight, 0,
                        GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
            } else {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, textureWidth, textureHeight, GL11.GL_RGBA,
                        GL11.GL_UNSIGNED_BYTE, data);
            }
            uploaded = frame;
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        int index = frameIndex();
        if (index < 0 || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        byte[] frame = clip().frames().get(index);
        if (frame != uploaded || texture == 0) {
            upload(frame);
        }
        Rect2f b = getBounds();
        pipeline.drawTexturedQuad(texture, b.x(), b.y(), b.width(), b.height(),
                mirrored ? new Rect2f(1.0f, 0.0f, -1.0f, 1.0f) : new Rect2f(0.0f, 0.0f, 1.0f, 1.0f),
                new float[] {1.0f, 1.0f, 1.0f, getAlpha()}, ColorMatrix4f.identity());
    }
}
