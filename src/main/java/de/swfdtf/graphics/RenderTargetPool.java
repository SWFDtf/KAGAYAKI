package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transient-FBO-Memory-Aliasing-Allocator ({@code #1446}): teilt Render-Targets für Pässe mit nicht überlappender
 * Lebensdauer denselben Speicher zu und gibt Targets, die {@link #releaseAfterIdleFrames()} Frames lang unbenutzt
 * blieben, vollständig frei.
 *
 * <p>Ablauf je Frame: {@link #beginFrame()}, mehrfach {@link #acquire(Desc, int, int)} (oder
 * {@link #acquire(FrameGraph2D.Compiled, Collection)} für einen kompilierten Render-Graphen), {@link #endFrame()}.
 * Zwei Anforderungen teilen sich dasselbe Backing, wenn Größe und Format übereinstimmen und die geschlossenen
 * Pass-Intervalle {@code [firstUse, lastUse]} disjunkt sind. Backings leben über Frames hinweg (kein
 * Allokations-Churn); ein Backing, das in {@code releaseAfterIdleFrames} aufeinanderfolgenden Frames von keiner
 * Anforderung belegt wurde, wird im {@code endFrame} des letzten dieser Frames zerstört. Speicher kann nur unter
 * identischer Textur-Beschreibung geteilt werden (GL-Texturformate sind unveränderlich).</p>
 *
 * <p>Nicht thread-sicher; gedacht für den Render-Thread. Der Speicher liegt hinter einem {@link Backend}: die
 * Headless-Variante zählt nur Handles, {@link GlBackend} legt echte Texturen und FBOs an.</p>
 */
public final class RenderTargetPool implements AutoCloseable {

    /** Standardanzahl inaktiver Frames bis zur Freigabe. */
    public static final int DEFAULT_RELEASE_AFTER_IDLE_FRAMES = 3;

    /**
     * Beschreibung eines Targets.
     *
     * @param width  Breite in Pixeln ({@code > 0})
     * @param height Höhe in Pixeln ({@code > 0})
     * @param format Textur-/Attachment-Format
     */
    public record Desc(int width, int height, GpuTextureFormat format) {

        /**
         * Validiert die Beschreibung.
         *
         * @param width  Breite
         * @param height Höhe
         * @param format Format
         */
        public Desc {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Ungültige Target-Größe " + width + "x" + height);
            }
            Objects.requireNonNull(format, "format");
        }

        /**
         * Liefert den Speicherbedarf.
         *
         * @return Bytes
         */
        public long bytes() {
            return (long) width * height * format.bytesPerPixel();
        }
    }

    /** Speicher-Backend des Pools. */
    public interface Backend {

        /**
         * Legt ein Target an.
         *
         * @param desc Beschreibung
         * @return Backend-Handle (z. B. GL-Texturname)
         */
        Object create(Desc desc);

        /**
         * Gibt ein Target vollständig frei.
         *
         * @param handle Handle aus {@link #create(Desc)}
         */
        void destroy(Object handle);
    }

    /**
     * Zugeteiltes Target eines Frames.
     *
     * @param backingId Kennung des Backings (gleiche Kennung = aliasierter Speicher)
     * @param desc      Beschreibung
     * @param handle    Backend-Handle
     * @param firstUse  erster Pass der Lebensdauer
     * @param lastUse   letzter Pass der Lebensdauer
     */
    public record Target(int backingId, Desc desc, Object handle, int firstUse, int lastUse) {
    }

    private static final class Backing {
        final int id;
        final Desc desc;
        Object handle;
        final List<int[]> intervals = new ArrayList<>();
        int idleFrames;

        Backing(int id, Desc desc, Object handle) {
            this.id = id;
            this.desc = desc;
            this.handle = handle;
        }

        boolean free(int first, int last) {
            for (int[] iv : intervals) {
                if (first <= iv[1] && iv[0] <= last) {
                    return false;
                }
            }
            return true;
        }
    }

    private final Backend backend;
    private final int releaseAfterIdleFrames;
    private final List<Backing> backings = new ArrayList<>();
    private int nextId;
    private boolean inFrame;
    private long allocatedBytes;
    private long peakBytes;
    private long frameRequestedBytes;
    private long created;
    private long released;

    /**
     * Erzeugt einen Pool mit {@value #DEFAULT_RELEASE_AFTER_IDLE_FRAMES} Frames Schonfrist.
     *
     * @param backend Speicher-Backend
     */
    public RenderTargetPool(Backend backend) {
        this(backend, DEFAULT_RELEASE_AFTER_IDLE_FRAMES);
    }

    /**
     * Erzeugt einen Pool.
     *
     * @param backend                Speicher-Backend
     * @param releaseAfterIdleFrames inaktive Frames bis zur Freigabe ({@code >= 1})
     * @throws IllegalArgumentException bei {@code releaseAfterIdleFrames < 1}
     */
    public RenderTargetPool(Backend backend, int releaseAfterIdleFrames) {
        if (releaseAfterIdleFrames < 1) {
            throw new IllegalArgumentException("releaseAfterIdleFrames muss >= 1 sein");
        }
        this.backend = Objects.requireNonNull(backend, "backend");
        this.releaseAfterIdleFrames = releaseAfterIdleFrames;
    }

    /**
     * Liefert die Schonfrist.
     *
     * @return inaktive Frames bis zur Freigabe
     */
    public int releaseAfterIdleFrames() {
        return releaseAfterIdleFrames;
    }

    /**
     * Beginnt einen Frame.
     *
     * @throws IllegalStateException wenn der vorige Frame nicht beendet wurde
     */
    public void beginFrame() {
        if (inFrame) {
            throw new IllegalStateException("beginFrame ohne endFrame");
        }
        inFrame = true;
        frameRequestedBytes = 0L;
        for (Backing b : backings) {
            b.intervals.clear();
        }
    }

    /**
     * Teilt ein Target für die Lebensdauer {@code [firstUse, lastUse]} zu; ein bestehendes Backing mit gleicher
     * Beschreibung und freiem Intervall wird wiederverwendet (Aliasing bzw. Frame-übergreifende Wiederverwendung).
     *
     * @param desc     Beschreibung
     * @param firstUse erster Pass-Index der Nutzung
     * @param lastUse  letzter Pass-Index der Nutzung ({@code >= firstUse})
     * @return zugeteiltes Target
     * @throws IllegalStateException    außerhalb eines Frames
     * @throws IllegalArgumentException bei ungültigem Intervall
     */
    public Target acquire(Desc desc, int firstUse, int lastUse) {
        if (!inFrame) {
            throw new IllegalStateException("acquire außerhalb von beginFrame/endFrame");
        }
        if (lastUse < firstUse) {
            throw new IllegalArgumentException("lastUse < firstUse");
        }
        Backing chosen = null;
        for (Backing b : backings) {
            if (b.desc.equals(desc) && b.free(firstUse, lastUse)) {
                chosen = b;
                break;
            }
        }
        if (chosen == null) {
            chosen = new Backing(nextId++, desc, backend.create(desc));
            backings.add(chosen);
            allocatedBytes += desc.bytes();
            peakBytes = Math.max(peakBytes, allocatedBytes);
            created++;
        }
        chosen.intervals.add(new int[]{firstUse, lastUse});
        chosen.idleFrames = 0;
        frameRequestedBytes += desc.bytes();
        return new Target(chosen.id, desc, chosen.handle, firstUse, lastUse);
    }

    /**
     * Teilt für transiente Ressourcen eines kompilierten Render-Graphen zu (Beschreibung aus der physischen
     * Textur, Lebensdauer aus {@link FrameGraph2D.Compiled#lifetime}). Ungenutzte und importierte Ressourcen
     * ({@code physicalIndex < 0}) werden übersprungen.
     *
     * @param plan    kompilierter Graph
     * @param handles zuzuteilende virtuelle Ressourcen
     * @return Target je zugeteilter Ressource
     */
    public Map<FrameGraph2D.ResourceHandle, Target> acquire(FrameGraph2D.Compiled plan,
                                                            Collection<FrameGraph2D.ResourceHandle> handles) {
        List<FrameGraph2D.PhysicalTexture> physical = plan.physicalTextures();
        Map<FrameGraph2D.ResourceHandle, Target> out = new LinkedHashMap<>();
        for (FrameGraph2D.ResourceHandle h : handles) {
            int index = plan.physicalIndex(h);
            int[] life = plan.lifetime(h);
            if (index < 0 || life[0] < 0) {
                continue;
            }
            FrameGraph2D.PhysicalTexture t = physical.get(index);
            out.put(h, acquire(new Desc(t.width(), t.height(), t.format()), life[0], life[1]));
        }
        return out;
    }

    /**
     * Beendet den Frame: Backings ohne Nutzung zählen einen inaktiven Frame mehr, ab
     * {@link #releaseAfterIdleFrames()} werden sie freigegeben.
     *
     * @return Anzahl der in diesem Aufruf freigegebenen Backings
     * @throws IllegalStateException wenn kein Frame läuft
     */
    public int endFrame() {
        if (!inFrame) {
            throw new IllegalStateException("endFrame ohne beginFrame");
        }
        inFrame = false;
        int freed = 0;
        Iterator<Backing> it = backings.iterator();
        while (it.hasNext()) {
            Backing b = it.next();
            if (b.intervals.isEmpty()) {
                b.idleFrames++;
                if (b.idleFrames >= releaseAfterIdleFrames) {
                    backend.destroy(b.handle);
                    allocatedBytes -= b.desc.bytes();
                    released++;
                    freed++;
                    it.remove();
                }
            }
        }
        return freed;
    }

    /**
     * Liefert den derzeit gehaltenen Speicher aller Backings.
     *
     * @return Bytes
     */
    public long allocatedBytes() {
        return allocatedBytes;
    }

    /**
     * Liefert den höchsten je gehaltenen Speicher (VRAM-Spitze).
     *
     * @return Bytes
     */
    public long peakBytes() {
        return peakBytes;
    }

    /**
     * Liefert die Summe der im laufenden/letzten Frame angeforderten Targets ohne Aliasing.
     *
     * @return Bytes
     */
    public long frameRequestedBytes() {
        return frameRequestedBytes;
    }

    /**
     * Liefert die Zahl lebender Backings.
     *
     * @return Anzahl
     */
    public int liveBackingCount() {
        return backings.size();
    }

    /**
     * Liefert die Zahl insgesamt angelegter Backings.
     *
     * @return Anzahl
     */
    public long createdCount() {
        return created;
    }

    /**
     * Liefert die Zahl insgesamt freigegebener Backings (inkl. {@link #close()}).
     *
     * @return Anzahl
     */
    public long releasedCount() {
        return released;
    }

    /**
     * Liefert, wie viele inaktive Frames ein lebendes Backing bereits zählt.
     *
     * @param backingId Kennung aus {@link Target#backingId()}
     * @return inaktive Frames oder {@code -1}, wenn das Backing nicht (mehr) lebt
     */
    public int idleFrames(int backingId) {
        for (Backing b : backings) {
            if (b.id == backingId) {
                return b.idleFrames;
            }
        }
        return -1;
    }

    /**
     * Legt nach einem Kontextverlust alle lebenden Backings mit ihrer Beschreibung neu an ({@code #5560}), ohne
     * die verlorenen Handles freizugeben. Zuvor ausgegebene {@link Target}-Werte sind ungültig.
     *
     * @throws IllegalStateException während eines Frames
     */
    public void restoreAfterContextLoss() {
        if (inFrame) {
            throw new IllegalStateException("restoreAfterContextLoss während eines Frames");
        }
        for (Backing b : backings) {
            b.handle = backend.create(b.desc);
        }
    }

    /**
     * Liefert die Handles aller lebenden Backings.
     *
     * @return Backend-Handles in Anlagereihenfolge
     */
    public List<Object> liveHandles() {
        return backings.stream().map(b -> b.handle).toList();
    }

    /** Gibt alle Backings sofort frei. */
    @Override
    public void close() {
        for (Backing b : backings) {
            backend.destroy(b.handle);
            released++;
        }
        backings.clear();
        allocatedBytes = 0L;
        inFrame = false;
    }

    /** Backend mit echten OpenGL-Texturen und je einem Framebuffer-Objekt (verlangt aktuellen GL-Kontext). */
    public static final class GlBackend implements Backend {

        /** Erzeugt ein Backend; ein aktueller GL-Kontext wird erst bei der Benutzung verlangt. */
        public GlBackend() {
        }

        /**
         * GL-Handle eines Targets.
         *
         * @param texture Texturname
         * @param fbo     Framebuffer-Objekt mit der Textur als Attachment
         */
        public record GlTarget(int texture, int fbo) {
        }

        @Override
        public Object create(Desc desc) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GpuTextureFormat f = desc.format();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, f.glInternalFormat(), desc.width(), desc.height(), 0,
                    uploadFormat(f), uploadType(f), (ByteBuffer) null);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, attachment(f), GL11.GL_TEXTURE_2D, tex, 0);
            int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
                GL30.glDeleteFramebuffers(fbo);
                GL11.glDeleteTextures(tex);
                throw new IllegalStateException("Pool-FBO unvollständig: 0x" + Integer.toHexString(status));
            }
            return new GlTarget(tex, fbo);
        }

        @Override
        public void destroy(Object handle) {
            GlTarget t = (GlTarget) handle;
            GL30.glDeleteFramebuffers(t.fbo());
            GL11.glDeleteTextures(t.texture());
        }

        private static int uploadFormat(GpuTextureFormat f) {
            return switch (f) {
                case RGBA8, RGB10_A2, RGBA16, RGBA16F -> GL11.GL_RGBA;
                case RG16F -> GL30.GL_RG;
                case R16F, R32F -> GL11.GL_RED;
                case DEPTH32F -> GL11.GL_DEPTH_COMPONENT;
                case DEPTH24_STENCIL8 -> GL30.GL_DEPTH_STENCIL;
            };
        }

        private static int uploadType(GpuTextureFormat f) {
            return switch (f) {
                case RGBA8, RGB10_A2 -> GL11.GL_UNSIGNED_BYTE;
                case RGBA16 -> GL11.GL_UNSIGNED_SHORT;
                case RGBA16F, RG16F, R16F, R32F, DEPTH32F -> GL11.GL_FLOAT;
                case DEPTH24_STENCIL8 -> GL30.GL_UNSIGNED_INT_24_8;
            };
        }

        private static int attachment(GpuTextureFormat f) {
            return switch (f) {
                case DEPTH32F -> GL30.GL_DEPTH_ATTACHMENT;
                case DEPTH24_STENCIL8 -> GL30.GL_DEPTH_STENCIL_ATTACHMENT;
                default -> GL30.GL_COLOR_ATTACHMENT0;
            };
        }
    }
}
