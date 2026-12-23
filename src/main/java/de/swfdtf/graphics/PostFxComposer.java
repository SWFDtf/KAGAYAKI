package de.swfdtf.graphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Ketten- und Verzweigungs-Engine für benutzerdefinierte Post-Processing-Effekte ({@code #1431}).
 *
 * <p>Der Composer hält eine geordnete Liste von {@link PassSpec}s. Ein Pass ohne explizite Eingänge liest das
 * Ergebnis seines Vorgängers (Kette; der erste liest {@link #SCENE}); mit expliziten Eingängen kann er beliebige
 * frühere Puffer lesen (Verzweigung/Zusammenführung, z. B. Bloom-Zweig). Aktivieren, Umordnen und Entfernen
 * kompilieren einen frischen {@link FrameGraph2D}; die physischen Texturen werden über einen internen Pool
 * wiederverwendet, sodass nach jedem Umbau genau die vom Plan benötigten Texturen beim
 * {@link TextureAllocator} belegt sind (kein Leck). Schlägt ein Umbau fehl (Zyklus, unbekannter Eingang), bleibt
 * der bisherige Zustand unverändert.</p>
 *
 * <p>Die Deklaration ist als {@code .vjava}-nahe Textform möglich ({@link #parse}):</p>
 * <pre>
 * # Kommentar
 * pass bright in=scene out=bright format=RGBA16F
 * pass blur in=bright
 * pass combine in=scene,blur enabled=true
 * present combine
 * </pre>
 */
public final class PostFxComposer implements AutoCloseable {

    /** Name des importierten HDR-Szenenpuffers (Eingang der Kette). */
    public static final String SCENE = "scene";

    /** Name des importierten Ausgabepuffers. */
    public static final String BACKBUFFER = "backbuffer";

    private static final String PRESENT_PASS = "__present";
    private static final Pattern NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /** Allokator physischer Texturen (GL-Anbindung oder Zähler im Headless-Betrieb). */
    public interface TextureAllocator {

        /**
         * Belegt eine physische Textur.
         *
         * @param width  Breite in Pixeln
         * @param height Höhe in Pixeln
         * @param format Format
         * @return eindeutige Kennung
         */
        int acquire(int width, int height, GpuTextureFormat format);

        /**
         * Gibt eine Textur frei.
         *
         * @param id Kennung aus {@link #acquire}
         */
        void release(int id);
    }

    /** Zählender Headless-Allokator, der Lecks sichtbar macht. */
    public static final class CountingAllocator implements TextureAllocator {
        private int next;
        private final Set<Integer> live = new HashSet<>();
        private int created;

        /** Erzeugt einen leeren Allokator. */
        public CountingAllocator() {
        }

        @Override
        public int acquire(int width, int height, GpuTextureFormat format) {
            int id = next++;
            live.add(id);
            created++;
            return id;
        }

        @Override
        public void release(int id) {
            if (!live.remove(id)) {
                throw new IllegalStateException("Doppelt freigegebene Textur " + id);
            }
        }

        /**
         * Liefert die Anzahl derzeit belegter Texturen.
         *
         * @return belegte Texturen
         */
        public int liveCount() {
            return live.size();
        }

        /**
         * Liefert die Gesamtzahl je belegter Texturen.
         *
         * @return Anzahl der {@code acquire}-Aufrufe
         */
        public int createdCount() {
            return created;
        }
    }

    /**
     * Deklaration eines Post-FX-Passes.
     *
     * @param name    eindeutiger Pass-Name
     * @param inputs  explizite Eingangspuffer; leer = Ausgang des Vorgängers
     * @param output  Name des geschriebenen Puffers
     * @param format  Format des Ausgangspuffers
     * @param enabled {@code false} blendet den Pass aus der Kompilierung aus
     */
    public record PassSpec(String name, List<String> inputs, String output, GpuTextureFormat format,
                           boolean enabled) {

        /**
         * Prüft die Namen und kopiert die Eingänge.
         *
         * @param name    Pass-Name
         * @param inputs  explizite Eingänge
         * @param output  Ausgangspuffer
         * @param format  Format
         * @param enabled aktiv
         */
        public PassSpec {
            if (name == null || !NAME.matcher(name).matches()) {
                throw new IllegalArgumentException("Ungültiger Pass-Name: " + name);
            }
            if (output == null || !NAME.matcher(output).matches() || output.equals(SCENE)
                    || output.equals(BACKBUFFER)) {
                throw new IllegalArgumentException("Ungültiger Ausgangspuffer: " + output);
            }
            inputs = List.copyOf(inputs);
            Objects.requireNonNull(format, "format");
        }

        /**
         * Erzeugt eine Kettenstufe ({@code RGBA16F}, aktiv, Ausgang = Pass-Name).
         *
         * @param name Pass-Name
         * @return Deklaration
         */
        public static PassSpec chain(String name) {
            return new PassSpec(name, List.of(), name, GpuTextureFormat.RGBA16F, true);
        }

        /**
         * Erzeugt eine Stufe mit expliziten Eingängen ({@code RGBA16F}, aktiv, Ausgang = Pass-Name).
         *
         * @param name   Pass-Name
         * @param inputs Eingangspuffer
         * @return Deklaration
         */
        public static PassSpec of(String name, String... inputs) {
            return new PassSpec(name, List.of(inputs), name, GpuTextureFormat.RGBA16F, true);
        }
    }

    private record Descriptor(int width, int height, GpuTextureFormat format) {
    }

    private final int width;
    private final int height;
    private final TextureAllocator allocator;
    private final Set<GpuTextureFormat> device;
    private final Map<String, FrameGraph2D.PassExecutor> executors = new HashMap<>();
    private List<PassSpec> passes = new ArrayList<>();
    private final Set<String> bypass = new HashSet<>();
    private String presentBuffer;
    private FrameGraph2D.Compiled compiled;
    private final List<Integer> heldIds = new ArrayList<>();
    private final List<Descriptor> heldDescriptors = new ArrayList<>();
    private int recompiles;
    private long lastRecompileNanos;

    /**
     * Erzeugt einen Composer mit Zähl-Allokator und allen Farbformaten.
     *
     * @param width  Breite der Puffer
     * @param height Höhe der Puffer
     */
    public PostFxComposer(int width, int height) {
        this(width, height, new CountingAllocator(), colorFormats());
    }

    /**
     * Erzeugt einen Composer.
     *
     * @param width     Breite der Puffer
     * @param height    Höhe der Puffer
     * @param allocator Allokator der physischen Texturen
     * @param device    vom Gerät unterstützte Render-Target-Formate
     */
    public PostFxComposer(int width, int height, TextureAllocator allocator, Set<GpuTextureFormat> device) {
        this.width = width;
        this.height = height;
        this.allocator = Objects.requireNonNull(allocator, "allocator");
        this.device = EnumSet.copyOf(device);
        rebuild(passes, null);
    }

    private static Set<GpuTextureFormat> colorFormats() {
        Set<GpuTextureFormat> s = EnumSet.noneOf(GpuTextureFormat.class);
        for (GpuTextureFormat f : GpuTextureFormat.values()) {
            if (!f.isDepth()) {
                s.add(f);
            }
        }
        return s;
    }

    /**
     * Liest eine Textdeklaration (siehe Klassenbeschreibung).
     *
     * @param dsl       Quelltext
     * @param width     Breite der Puffer
     * @param height    Höhe der Puffer
     * @param allocator Allokator
     * @param device    unterstützte Formate
     * @return Composer mit kompiliertem Graphen
     * @throws IllegalArgumentException bei Syntaxfehlern (mit Zeilennummer) oder unlösbarem Graphen
     */
    public static PostFxComposer parse(String dsl, int width, int height, TextureAllocator allocator,
                                       Set<GpuTextureFormat> device) {
        List<PassSpec> specs = new ArrayList<>();
        String present = null;
        int lineNo = 0;
        for (String raw : dsl.split("\n", -1)) {
            lineNo++;
            String line = raw;
            int hash = line.indexOf('#');
            if (hash >= 0) {
                line = line.substring(0, hash);
            }
            line = line.strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] tok = line.split("\\s+");
            try {
                if (tok[0].equals("present") && tok.length == 2) {
                    present = tok[1];
                } else if (tok[0].equals("pass") && tok.length >= 2) {
                    specs.add(parsePass(tok));
                } else {
                    throw new IllegalArgumentException("Unbekannte Anweisung '" + tok[0] + "'");
                }
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": " + e.getMessage(), e);
            }
        }
        if (present != null && !SCENE.equals(present)) {
            boolean known = false;
            for (PassSpec p : specs) {
                known |= p.output().equals(present);
            }
            if (!known) {
                throw new IllegalArgumentException("present: unbekannter Puffer '" + present + "'");
            }
        }
        PostFxComposer c = new PostFxComposer(width, height, allocator, device);
        try {
            c.rebuild(specs, present);
        } catch (IllegalStateException e) {
            c.close();
            throw new IllegalArgumentException("Graph nicht kompilierbar: " + e.getMessage(), e);
        }
        return c;
    }

    private static PassSpec parsePass(String[] tok) {
        String name = tok[1];
        List<String> inputs = List.of();
        String out = name;
        GpuTextureFormat format = GpuTextureFormat.RGBA16F;
        boolean enabled = true;
        for (int i = 2; i < tok.length; i++) {
            int eq = tok[i].indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("Erwartet schlüssel=wert, gefunden '" + tok[i] + "'");
            }
            String key = tok[i].substring(0, eq);
            String val = tok[i].substring(eq + 1);
            switch (key) {
                case "in" -> inputs = List.of(val.split(","));
                case "out" -> out = val;
                case "format" -> format = GpuTextureFormat.valueOf(val);
                case "enabled" -> enabled = Boolean.parseBoolean(val);
                default -> throw new IllegalArgumentException("Unbekannter Schlüssel '" + key + "'");
            }
        }
        return new PassSpec(name, inputs, out, format, enabled);
    }

    /**
     * Serialisiert den aktuellen Zustand als Textdeklaration (Rundreise mit {@link #parse}).
     *
     * @return Quelltext
     */
    public String toDsl() {
        StringBuilder sb = new StringBuilder();
        for (PassSpec p : passes) {
            sb.append("pass ").append(p.name());
            if (!p.inputs().isEmpty()) {
                sb.append(" in=").append(String.join(",", p.inputs()));
            }
            sb.append(" out=").append(p.output()).append(" format=").append(p.format());
            if (!p.enabled()) {
                sb.append(" enabled=false");
            }
            sb.append('\n');
        }
        if (presentBuffer != null) {
            sb.append("present ").append(presentBuffer).append('\n');
        }
        return sb.toString();
    }

    /**
     * Ordnet die Ausführung eines Passes einem Callback zu.
     *
     * @param passName Pass-Name
     * @param executor Callback (bleibt über Umbauten erhalten)
     */
    public void bind(String passName, FrameGraph2D.PassExecutor executor) {
        executors.put(passName, executor);
    }

    /**
     * Lässt Leser eines abgeschalteten Passes direkt dessen ersten Eingang lesen, statt an einem unbekannten
     * Eingang zu scheitern ({@code #1538}).
     *
     * @param passName Pass-Name
     */
    public void bypassWhenDisabled(String passName) {
        bypass.add(passName);
    }

    /**
     * Hängt einen Pass an.
     *
     * @param spec Deklaration
     * @throws IllegalArgumentException bei doppeltem Namen/Ausgang
     * @throws IllegalStateException    bei unlösbarem Graphen (Zustand bleibt unverändert)
     */
    public void addPass(PassSpec spec) {
        addPass(spec, passes.size());
    }

    /**
     * Fügt einen Pass an einer Position ein.
     *
     * @param spec  Deklaration
     * @param index Zielposition
     * @throws IllegalArgumentException bei doppeltem Namen/Ausgang
     * @throws IllegalStateException    bei unlösbarem Graphen (Zustand bleibt unverändert)
     */
    public void addPass(PassSpec spec, int index) {
        mutate(list -> list.add(index, spec));
    }

    /**
     * Entfernt einen Pass.
     *
     * @param name Pass-Name
     * @throws IllegalArgumentException wenn der Pass unbekannt ist
     * @throws IllegalStateException    bei unlösbarem Graphen (Zustand bleibt unverändert)
     */
    public void removePass(String name) {
        mutate(list -> list.remove(indexOf(list, name)));
    }

    /**
     * Verschiebt einen Pass an eine neue Position.
     *
     * @param name     Pass-Name
     * @param newIndex Zielposition in der Liste ohne den Pass
     * @throws IllegalArgumentException wenn der Pass unbekannt ist
     * @throws IllegalStateException    bei Zyklus/unlösbarem Graphen (Zustand bleibt unverändert)
     */
    public void movePass(String name, int newIndex) {
        mutate(list -> list.add(newIndex, list.remove(indexOf(list, name))));
    }

    /**
     * Schaltet einen Pass ein oder aus.
     *
     * @param name    Pass-Name
     * @param enabled neuer Zustand
     * @throws IllegalArgumentException wenn der Pass unbekannt ist
     * @throws IllegalStateException    bei unlösbarem Graphen (Zustand bleibt unverändert)
     */
    public void setEnabled(String name, boolean enabled) {
        mutate(list -> {
            int i = indexOf(list, name);
            PassSpec p = list.get(i);
            list.set(i, new PassSpec(p.name(), p.inputs(), p.output(), p.format(), enabled));
        });
    }

    private static int indexOf(List<PassSpec> list, String name) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name().equals(name)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unbekannter Pass: " + name);
    }

    private void mutate(Consumer<List<PassSpec>> change) {
        List<PassSpec> copy = new ArrayList<>(passes);
        change.accept(copy);
        rebuild(copy, presentBuffer);
    }

    /** Baut den Graphen aus {@code specs}; bei Fehlern bleibt der bisherige Zustand erhalten. */
    private void rebuild(List<PassSpec> specs, String present) {
        long t0 = System.nanoTime();
        Set<String> names = new HashSet<>();
        Set<String> outputs = new HashSet<>();
        for (PassSpec p : specs) {
            if (!names.add(p.name()) || !outputs.add(p.output())) {
                throw new IllegalArgumentException("Doppelter Pass-Name oder Ausgang: " + p.name());
            }
        }
        List<PassSpec> active = new ArrayList<>();
        for (PassSpec p : specs) {
            if (p.enabled()) {
                active.add(p);
            }
        }
        FrameGraph2D g = new FrameGraph2D();
        FrameGraph2D.ResourceHandle scene = g.importTexture(SCENE, width, height, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle back = g.importTexture(BACKBUFFER, width, height, GpuTextureFormat.RGBA8);
        Map<String, FrameGraph2D.ResourceHandle> buffers = new LinkedHashMap<>();
        buffers.put(SCENE, scene);
        String chainEnd = SCENE;
        for (PassSpec p : specs) {
            if (p.enabled()) {
                buffers.put(p.output(), g.createTexture(p.output(), width, height, p.format()));
                chainEnd = p.output();
            } else if (bypass.contains(p.name())) {
                FrameGraph2D.ResourceHandle in = buffers.get(p.inputs().isEmpty() ? chainEnd : p.inputs().get(0));
                if (in != null) {
                    buffers.put(p.output(), in);
                }
            }
        }
        String previous = SCENE;
        for (PassSpec p : active) {
            FrameGraph2D.Pass pass = g.addPass(p.name(), ctx -> {
                FrameGraph2D.PassExecutor e = executors.get(p.name());
                if (e != null) {
                    e.execute(ctx);
                }
            });
            List<String> in = p.inputs().isEmpty() ? List.of(previous) : p.inputs();
            for (String s : in) {
                FrameGraph2D.ResourceHandle h = buffers.get(s);
                if (h == null) {
                    throw new IllegalStateException("Pass " + p.name() + ": unbekannter Eingang '" + s + "'");
                }
                pass.reads(h);
            }
            pass.writes(buffers.get(p.output()));
            previous = p.output();
        }
        // Ist der gewünschte Present-Puffer entfernt oder deaktiviert, zeigt der Composer das Kettenende.
        FrameGraph2D.ResourceHandle shownHandle = present != null && buffers.containsKey(present)
                ? buffers.get(present) : buffers.get(previous);
        g.addPass(PRESENT_PASS, ctx -> {
            FrameGraph2D.PassExecutor e = executors.get(PRESENT_PASS);
            if (e != null) {
                e.execute(ctx);
            }
        }).reads(shownHandle).writes(back);
        FrameGraph2D.Compiled plan = g.compile(device);
        reconcile(plan);
        this.compiled = plan;
        this.passes = new ArrayList<>(specs);
        this.presentBuffer = present;
        recompiles++;
        lastRecompileNanos = System.nanoTime() - t0;
    }

    /** Bildet den Plan auf wiederverwendete bzw. neu belegte Texturen ab und gibt Überzähliges frei. */
    private void reconcile(FrameGraph2D.Compiled plan) {
        Map<Descriptor, Deque<Integer>> idle = new HashMap<>();
        for (int i = 0; i < heldIds.size(); i++) {
            idle.computeIfAbsent(heldDescriptors.get(i), k -> new ArrayDeque<>()).add(heldIds.get(i));
        }
        List<Integer> ids = new ArrayList<>();
        List<Descriptor> descs = new ArrayList<>();
        for (FrameGraph2D.PhysicalTexture t : plan.physicalTextures()) {
            Descriptor d = new Descriptor(t.width(), t.height(), t.format());
            Deque<Integer> free = idle.get(d);
            int id = free != null && !free.isEmpty() ? free.poll() : allocator.acquire(t.width(), t.height(),
                    t.format());
            ids.add(id);
            descs.add(d);
        }
        for (Deque<Integer> rest : idle.values()) {
            for (int id : rest) {
                allocator.release(id);
            }
        }
        heldIds.clear();
        heldIds.addAll(ids);
        heldDescriptors.clear();
        heldDescriptors.addAll(descs);
    }

    /**
     * Führt die kompilierte Kette aus.
     */
    public void execute() {
        compiled.execute();
    }

    /**
     * Liefert den aktuellen kompilierten Plan.
     *
     * @return Plan
     */
    public FrameGraph2D.Compiled compiled() {
        return compiled;
    }

    /**
     * Liefert die ausgeführten Passes ohne den internen Present-Pass.
     *
     * @return Pass-Namen in Ausführungsreihenfolge
     */
    public List<String> passOrder() {
        List<String> order = new ArrayList<>(compiled.passOrder());
        order.remove(PRESENT_PASS);
        return order;
    }

    /**
     * Liefert die deklarierten Passes (inklusive deaktivierter).
     *
     * @return Kopie der Liste
     */
    public List<PassSpec> passes() {
        return List.copyOf(passes);
    }

    /**
     * Liefert die Kennungen der belegten physischen Texturen.
     *
     * @return Kennungen in Plan-Reihenfolge
     */
    public List<Integer> heldTextureIds() {
        return List.copyOf(heldIds);
    }

    /**
     * Liefert die Anzahl der Neukompilierungen.
     *
     * @return Zähler
     */
    public int recompileCount() {
        return recompiles;
    }

    /**
     * Liefert die Dauer des letzten Umbaus.
     *
     * @return Nanosekunden
     */
    public long lastRecompileNanos() {
        return lastRecompileNanos;
    }

    @Override
    public void close() {
        for (int id : heldIds) {
            allocator.release(id);
        }
        heldIds.clear();
        heldDescriptors.clear();
    }
}
