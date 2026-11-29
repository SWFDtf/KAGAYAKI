package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Deklarativer Render-Graph für 3D-Render-Pässe ({@code #1622}).
 *
 * <p>Baut auf {@link FrameGraph2D} auf (Sortierung, Zyklenerkennung, Culling, Formataushandlung, Lebensdauer-Analyse
 * und transientes Aliasing werden wiederverwendet) und ergänzt, was 3D-Pässe zusätzlich brauchen:</p>
 * <ul>
 *   <li>Pass-Kategorien ({@link PassKind}: Depth-Prepass, Shadow, Light-Culling, Forward+/G-Buffer, Lighting,
 *       Volumetrics, Post-FX, Present),</li>
 *   <li>getrennte Color- und Depth-Targets ({@link GpuTextureFormat#isDepth()}) mit der Regel „höchstens ein
 *       Depth-Attachment je Pass“,</li>
 *   <li>VRAM-Bilanz: Speicherbedarf mit und ohne Aliasing ({@link Compiled#vramSavings()}).</li>
 * </ul>
 *
 * <p>Transiente Targets mit disjunkter Lebensdauer und gleichem Deskriptor (Größe, Format) erhalten dasselbe
 * physische Textur-Handle ({@link Compiled#physicalHandle(FrameGraph2D.ResourceHandle)}). Die Ausführungsreihenfolge
 * folgt den Datenabhängigkeiten, bei Gleichstand der Deklarationsreihenfolge — wer z. B. Shadow-Kaskaden und deren
 * Auflösung in eine Screen-Space-Schattenmaske verschränkt deklariert, lässt alle Kaskaden auf eine physische
 * Shadow-Map fallen.</p>
 *
 * <p>Die Planung ist headless; das Abbilden der physischen Handles auf GL-FBOs übernehmen die Pass-Callbacks.</p>
 */
public final class FrameGraph3D {

    /** Kategorie eines 3D-Passes. */
    public enum PassKind {
        /** Tiefen-Vorpass (Early-Z, ggf. Bewegungsvektoren). */
        DEPTH_PREPASS,
        /** Shadow-Map-Pass (eine Kaskade bzw. ein Licht). */
        SHADOW,
        /** Clustered-Light-Culling (Froxel-Zuweisung). */
        LIGHT_CULLING,
        /** Clustered-Forward+-Hauptpass. */
        FORWARD_PLUS,
        /** Deferred-G-Buffer-Pass. */
        GBUFFER,
        /** Beleuchtungs-/Auflösungs-Pass (z. B. Deferred-Lighting, Schattenmaske, SSAO). */
        LIGHTING,
        /** Volumetrische Effekte (Nebel, Lichtschächte). */
        VOLUMETRIC,
        /** Nachbearbeitung (Bloom, Tonemapping, AA). */
        POST_FX,
        /** Ausgabe in den Backbuffer. */
        PRESENT
    }

    /** Deklarierter 3D-Pass; Zugriffe werden fluent ergänzt und an {@link FrameGraph2D.Pass} weitergereicht. */
    public final class Pass {
        private final FrameGraph2D.Pass delegate;
        private final PassKind kind;
        private final List<FrameGraph2D.ResourceHandle> colorWrites = new ArrayList<>();
        private FrameGraph2D.ResourceHandle depthWrite;

        private Pass(FrameGraph2D.Pass delegate, PassKind kind) {
            this.delegate = delegate;
            this.kind = kind;
        }

        /**
         * Liefert den Pass-Namen.
         *
         * @return Name
         */
        public String name() {
            return delegate.name();
        }

        /**
         * Liefert die Kategorie.
         *
         * @return Pass-Kategorie
         */
        public PassKind kind() {
            return kind;
        }

        /**
         * Deklariert einen Lesezugriff (Textur-Sampling oder Depth-Test gegen ein fremdes Depth-Target).
         *
         * @param handle   gelesenes Target
         * @param accepted akzeptierte Formate (leer = beliebig)
         * @return dieser Pass
         */
        public Pass reads(FrameGraph2D.ResourceHandle handle, GpuTextureFormat... accepted) {
            delegate.reads(handle, accepted);
            return this;
        }

        /**
         * Deklariert einen Schreibzugriff; Depth-Targets werden zum Depth-Attachment, alle anderen zu
         * Color-Attachments (mehrere = MRT).
         *
         * @param handle geschriebenes Target
         * @return dieser Pass
         * @throws IllegalStateException wenn der Pass bereits ein Depth-Target schreibt
         */
        public Pass writes(FrameGraph2D.ResourceHandle handle) {
            boolean isDepth = targetIsDepth(handle);
            if (isDepth && depthWrite != null) {
                throw new IllegalStateException("Pass " + name() + " schreibt bereits das Depth-Target "
                        + depthWrite.name());
            }
            delegate.writes(handle);
            if (isDepth) {
                depthWrite = handle;
            } else {
                colorWrites.add(handle);
            }
            return this;
        }

        /**
         * Markiert den Pass als Seiteneffekt (wird nie entfernt).
         *
         * @return dieser Pass
         */
        public Pass sideEffect() {
            delegate.sideEffect();
            return this;
        }
    }

    private record TargetDecl(FrameGraph2D.ResourceHandle handle, int width, int height, boolean depth,
                              boolean imported) {
    }

    private final FrameGraph2D graph = new FrameGraph2D();
    private final List<TargetDecl> targets = new ArrayList<>();
    private final Map<String, Pass> passes = new LinkedHashMap<>();

    /**
     * Erzeugt einen leeren 3D-Render-Graphen.
     */
    public FrameGraph3D() {
    }

    /**
     * Deklariert ein transientes Color-Target.
     *
     * @param name      Name
     * @param width     Breite in Pixeln
     * @param height    Höhe in Pixeln
     * @param preferred Formatpräferenzen (keine Tiefenformate)
     * @return Handle
     * @throws IllegalArgumentException bei Tiefenformaten, fehlendem Format oder ungültiger Größe
     */
    public FrameGraph2D.ResourceHandle createColorTarget(String name, int width, int height,
                                                         GpuTextureFormat... preferred) {
        requireFormats(name, preferred, false);
        return register(graph.createTexture(name, width, height, preferred), width, height, false, false);
    }

    /**
     * Deklariert ein transientes Depth-Target (Tiefenpuffer oder Shadow-Map).
     *
     * @param name      Name
     * @param width     Breite in Pixeln
     * @param height    Höhe in Pixeln
     * @param preferred Formatpräferenzen (nur Tiefenformate)
     * @return Handle
     * @throws IllegalArgumentException bei Farbformaten, fehlendem Format oder ungültiger Größe
     */
    public FrameGraph2D.ResourceHandle createDepthTarget(String name, int width, int height,
                                                         GpuTextureFormat... preferred) {
        requireFormats(name, preferred, true);
        return register(graph.createTexture(name, width, height, preferred), width, height, true, false);
    }

    /**
     * Importiert ein extern verwaltetes Target (Backbuffer, History-Puffer); es wird nie aliasiert.
     *
     * @param name   Name
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param format festes Format
     * @return Handle
     */
    public FrameGraph2D.ResourceHandle importTarget(String name, int width, int height, GpuTextureFormat format) {
        Objects.requireNonNull(format, "format");
        return register(graph.importTexture(name, width, height, format), width, height, format.isDepth(), true);
    }

    private static void requireFormats(String name, GpuTextureFormat[] preferred, boolean depth) {
        if (preferred.length == 0) {
            throw new IllegalArgumentException("Target " + name + " braucht mindestens ein Format");
        }
        for (GpuTextureFormat f : preferred) {
            if (f.isDepth() != depth) {
                throw new IllegalArgumentException("Format " + f + " passt nicht zu "
                        + (depth ? "Depth" : "Color") + "-Target " + name);
            }
        }
    }

    private FrameGraph2D.ResourceHandle register(FrameGraph2D.ResourceHandle handle, int width, int height,
                                                 boolean depth, boolean imported) {
        targets.add(new TargetDecl(handle, width, height, depth, imported));
        return handle;
    }

    private boolean targetIsDepth(FrameGraph2D.ResourceHandle handle) {
        if (handle == null || handle.id() < 0 || handle.id() >= targets.size()
                || !targets.get(handle.id()).handle().equals(handle)) {
            throw new IllegalArgumentException("Unbekanntes Ressourcen-Handle: " + handle);
        }
        return targets.get(handle.id()).depth();
    }

    /**
     * Deklariert einen Pass.
     *
     * @param name     eindeutiger Name
     * @param kind     Kategorie
     * @param executor Callback
     * @return Pass zur Deklaration der Zugriffe
     * @throws IllegalArgumentException bei doppeltem Namen
     */
    public Pass addPass(String name, PassKind kind, FrameGraph2D.PassExecutor executor) {
        Objects.requireNonNull(kind, "kind");
        Pass pass = new Pass(graph.addPass(name, executor), kind);
        passes.put(name, pass);
        return pass;
    }

    /**
     * Kompiliert den Graphen (siehe {@link FrameGraph2D#compile(Set)}).
     *
     * @param supportedFormats vom Gerät unterstützte Formate (Color und Depth)
     * @return kompilierter Plan
     * @throws FrameGraph2D.FrameGraphCycleException bei zirkulären Abhängigkeiten
     * @throws IllegalStateException                 bei SSA-Verletzungen oder unlösbarer Formataushandlung
     */
    public Compiled compile(Set<GpuTextureFormat> supportedFormats) {
        return new Compiled(graph.compile(supportedFormats));
    }

    /** Kompilierter 3D-Ausführungsplan. */
    public final class Compiled {
        private final FrameGraph2D.Compiled plan;

        private Compiled(FrameGraph2D.Compiled plan) {
            this.plan = plan;
        }

        /**
         * Liefert den zugrunde liegenden Plan (Lebensdauern, Barrieren, Formate).
         *
         * @return 2D-Plan
         */
        public FrameGraph2D.Compiled plan() {
            return plan;
        }

        /**
         * Liefert die Ausführungsreihenfolge.
         *
         * @return Pass-Namen
         */
        public List<String> passOrder() {
            return plan.passOrder();
        }

        /**
         * Liefert die Kategorie eines Passes.
         *
         * @param passName Pass-Name
         * @return Kategorie
         * @throws IllegalArgumentException bei unbekanntem Pass
         */
        public PassKind passKind(String passName) {
            Pass p = passes.get(passName);
            if (p == null) {
                throw new IllegalArgumentException("Unbekannter Pass: " + passName);
            }
            return p.kind;
        }

        /**
         * Liefert die Color-Attachments eines Passes in Deklarationsreihenfolge.
         *
         * @param passName Pass-Name
         * @return Targets (leer für reine Depth-Pässe)
         */
        public List<FrameGraph2D.ResourceHandle> colorAttachments(String passName) {
            Pass p = passes.get(passName);
            return p == null ? List.of() : List.copyOf(p.colorWrites);
        }

        /**
         * Liefert das Depth-Attachment eines Passes.
         *
         * @param passName Pass-Name
         * @return Target oder {@code null}
         */
        public FrameGraph2D.ResourceHandle depthAttachment(String passName) {
            Pass p = passes.get(passName);
            return p == null ? null : p.depthWrite;
        }

        /**
         * Liefert das physische Textur-Handle eines transienten Targets.
         *
         * @param handle virtuelles Target
         * @return physischer Index, {@code -1} für importierte oder entfernte Targets
         */
        public int physicalHandle(FrameGraph2D.ResourceHandle handle) {
            return plan.physicalIndex(handle);
        }

        /**
         * Liefert den VRAM-Bedarf, wenn jedes genutzte transiente Target eine eigene Textur bekäme.
         *
         * @return Bytes
         */
        public long vramBytesWithoutAliasing() {
            long sum = 0;
            for (TargetDecl t : targets) {
                GpuTextureFormat f = plan.format(t.handle());
                if (!t.imported() && f != null) {
                    sum += (long) t.width() * t.height() * f.bytesPerPixel();
                }
            }
            return sum;
        }

        /**
         * Liefert den VRAM-Bedarf der physischen Texturen nach Aliasing.
         *
         * @return Bytes
         */
        public long vramBytesWithAliasing() {
            long sum = 0;
            for (FrameGraph2D.PhysicalTexture t : plan.physicalTextures()) {
                sum += t.bytes();
            }
            return sum;
        }

        /**
         * Liefert die relative VRAM-Einsparung durch Aliasing.
         *
         * @return Anteil {@code 0..1}
         */
        public double vramSavings() {
            long without = vramBytesWithoutAliasing();
            return without == 0 ? 0.0 : 1.0 - (double) vramBytesWithAliasing() / without;
        }

        /**
         * Führt alle Pässe in Reihenfolge aus.
         */
        public void execute() {
            plan.execute();
        }
    }
}
