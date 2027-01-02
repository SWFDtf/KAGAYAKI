package de.swfdtf.graphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;

/**
 * Deklarativer Render-Graph für 2D-Render-Pässe ({@code #1422}).
 *
 * <p>Pässe deklarieren, welche Texturen sie lesen und schreiben; die Ausführungsreihenfolge ergibt sich daraus
 * als DAG (Kahn-Sortierung, bei Gleichstand Deklarationsreihenfolge). {@link #compile(Set)} erkennt Zyklen
 * ({@link FrameGraphCycleException} mit Zykluspfad), entfernt Pässe ohne Beitrag zu einem importierten Ziel
 * oder Seiteneffekt, handelt je transienter Textur das Format aus (Präferenz des Schreibers ∩ Akzeptanz aller
 * Leser ∩ Gerätefähigkeit, bevorzugt ein Format, für das bereits eine freie physische Textur existiert),
 * berechnet Lebensdauern und legt transiente Texturen mit disjunkter Lebensdauer und gleichem Deskriptor auf
 * dieselbe physische FBO-Textur (Aliasing). Zwischen Schreib- und Lesezugriffen werden Barrieren eingeplant.</p>
 *
 * <p>Die Planung ist rein CPU-seitig und headless; {@link Compiled#execute()} ruft die Pass-Callbacks in
 * Reihenfolge auf, die dann die physischen Texturindizes auf GL-FBOs abbilden.</p>
 *
 * <p>Regeln: Jede transiente Textur hat genau einen schreibenden Pass (SSA-Form); importierte Texturen (z. B. der
 * Backbuffer) haben höchstens einen Schreiber und werden nie aliasiert.</p>
 */
public final class FrameGraph2D {

    /**
     * Handle einer virtuellen Textur im Graphen.
     *
     * @param id   fortlaufende ID
     * @param name Anzeigename
     */
    public record ResourceHandle(int id, String name) {
    }

    /** Zugriffszustand einer Textur für die Barrierenplanung. */
    public enum Access {
        /** Inhalt undefiniert (frisch allokiert oder durch Aliasing verworfen). */
        UNDEFINED,
        /** Als Render-Target-/Color-Attachment beschrieben. */
        RENDER_TARGET_WRITE,
        /** Als Textur im Shader gelesen. */
        SHADER_READ
    }

    /**
     * Eingeplante Zustandsbarriere vor einem Pass.
     *
     * @param resource virtuelle Textur
     * @param physical physischer Schlüssel ({@code "T<n>"} für transiente, {@code "import:<name>"} für importierte)
     * @param before   Zustand vor der Barriere
     * @param after    Zustand nach der Barriere
     */
    public record Barrier(String resource, String physical, Access before, Access after) {
    }

    /**
     * Physische Textur (ein FBO-Color-Attachment) nach dem Aliasing.
     *
     * @param index  physischer Index
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param format ausgehandeltes Format
     */
    public record PhysicalTexture(int index, int width, int height, GpuTextureFormat format) {

        /**
         * Liefert den Speicherbedarf der Textur.
         *
         * @return Bytes
         */
        public long bytes() {
            return (long) width * height * format.bytesPerPixel();
        }
    }

    /** Ausführungskontext eines Passes. */
    public interface PassContext {

        /**
         * Liefert den Namen des laufenden Passes.
         *
         * @return Pass-Name
         */
        String passName();

        /**
         * Liefert den physischen Texturindex einer transienten Textur ({@code -1} für importierte).
         *
         * @param handle virtuelle Textur
         * @return physischer Index
         */
        int physicalTexture(ResourceHandle handle);

        /**
         * Liefert das ausgehandelte Format einer Textur.
         *
         * @param handle virtuelle Textur
         * @return Format
         */
        GpuTextureFormat format(ResourceHandle handle);
    }

    /** Callback eines Passes. */
    @FunctionalInterface
    public interface PassExecutor {

        /**
         * Führt den Pass aus.
         *
         * @param context Ausführungskontext
         */
        void execute(PassContext context);
    }

    /** Ausnahme für zirkuläre Pass-Abhängigkeiten. */
    public static final class FrameGraphCycleException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        /** Zykluspfad (erster und letzter Eintrag gleich). */
        private final transient List<String> cycle;

        FrameGraphCycleException(List<String> cycle) {
            super("Zirkuläre Pass-Abhängigkeit: " + String.join(" -> ", cycle));
            this.cycle = List.copyOf(cycle);
        }

        /**
         * Liefert den gefundenen Zyklus als Pass-Namen.
         *
         * @return Zykluspfad, erster und letzter Eintrag identisch
         */
        public List<String> cycle() {
            return cycle;
        }
    }

    /** Deklarierter Pass; Zugriffe werden fluent ergänzt. */
    public final class Pass {
        private final int index;
        private final String name;
        private final PassExecutor executor;
        private final List<Integer> reads = new ArrayList<>();
        private final Map<Integer, Set<GpuTextureFormat>> readConstraints = new LinkedHashMap<>();
        private final List<Integer> writes = new ArrayList<>();
        private boolean sideEffect;

        private Pass(int index, String name, PassExecutor executor) {
            this.index = index;
            this.name = name;
            this.executor = executor;
        }

        /**
         * Liefert den Pass-Namen.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Deklariert einen Lesezugriff.
         *
         * @param handle   gelesene Textur
         * @param accepted akzeptierte Formate (leer = beliebig)
         * @return dieser Pass
         */
        public Pass reads(ResourceHandle handle, GpuTextureFormat... accepted) {
            checkHandle(handle);
            reads.add(handle.id());
            if (accepted.length > 0) {
                readConstraints.computeIfAbsent(handle.id(), k -> EnumSet.noneOf(GpuTextureFormat.class))
                        .addAll(Arrays.asList(accepted));
            }
            return this;
        }

        /**
         * Deklariert einen Schreibzugriff (Color-Attachment; mehrere Schreibziele = MRT).
         *
         * @param handle geschriebene Textur
         * @return dieser Pass
         */
        public Pass writes(ResourceHandle handle) {
            checkHandle(handle);
            writes.add(handle.id());
            return this;
        }

        /**
         * Markiert den Pass als Seiteneffekt (wird nie entfernt, z. B. Readback oder Screenshot).
         *
         * @return dieser Pass
         */
        public Pass sideEffect() {
            this.sideEffect = true;
            return this;
        }
    }

    private record ResourceDecl(int id, String name, int width, int height, List<GpuTextureFormat> preferred,
                                boolean imported) {
    }

    private final List<ResourceDecl> resources = new ArrayList<>();
    private final List<Pass> passes = new ArrayList<>();
    private boolean aliasAwareFormatNegotiation = true;

    /**
     * Erzeugt einen leeren Render-Graphen.
     */
    public FrameGraph2D() {
    }

    /**
     * Schaltet die aliasing-bewusste Formataushandlung um (Standard: an). Aus = stets das erste passende Format.
     *
     * @param enabled {@code true} für aliasing-bewusste Wahl
     * @return dieser Graph
     */
    public FrameGraph2D aliasAwareFormatNegotiation(boolean enabled) {
        this.aliasAwareFormatNegotiation = enabled;
        return this;
    }

    /**
     * Deklariert eine transiente Textur, deren Speicher der Graph verwaltet.
     *
     * @param name      Name
     * @param width     Breite in Pixeln
     * @param height    Höhe in Pixeln
     * @param preferred Formatpräferenzen des Schreibers, absteigend (mindestens eine)
     * @return Handle
     * @throws IllegalArgumentException bei ungültigen Abmessungen oder ohne Format
     */
    public ResourceHandle createTexture(String name, int width, int height, GpuTextureFormat... preferred) {
        if (preferred.length == 0) {
            throw new IllegalArgumentException("Textur " + name + " braucht mindestens ein Format");
        }
        return declare(name, width, height, List.of(preferred), false);
    }

    /**
     * Importiert eine extern verwaltete Textur (z. B. Backbuffer); sie wird nie aliasiert.
     *
     * @param name   Name
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param format festes Format
     * @return Handle
     */
    public ResourceHandle importTexture(String name, int width, int height, GpuTextureFormat format) {
        return declare(name, width, height, List.of(format), true);
    }

    private ResourceHandle declare(String name, int width, int height, List<GpuTextureFormat> formats,
                                   boolean imported) {
        Objects.requireNonNull(name, "name");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ungültige Größe für " + name + ": " + width + "x" + height);
        }
        int id = resources.size();
        resources.add(new ResourceDecl(id, name, width, height, formats, imported));
        return new ResourceHandle(id, name);
    }

    /**
     * Deklariert einen Pass.
     *
     * @param name     eindeutiger Name
     * @param executor Callback
     * @return Pass zur Deklaration der Zugriffe
     * @throws IllegalArgumentException bei doppeltem Namen
     */
    public Pass addPass(String name, PassExecutor executor) {
        for (Pass p : passes) {
            if (p.name.equals(name)) {
                throw new IllegalArgumentException("Pass-Name bereits vergeben: " + name);
            }
        }
        Pass pass = new Pass(passes.size(), name, Objects.requireNonNull(executor, "executor"));
        passes.add(pass);
        return pass;
    }

    private void checkHandle(ResourceHandle handle) {
        if (handle == null || handle.id() < 0 || handle.id() >= resources.size()
                || !resources.get(handle.id()).name().equals(handle.name())) {
            throw new IllegalArgumentException("Unbekanntes Ressourcen-Handle: " + handle);
        }
    }

    /**
     * Kompiliert den Graphen: Validierung, Zyklenerkennung, Culling, Sortierung, Formataushandlung, Aliasing und
     * Barrierenplanung.
     *
     * @param supportedFormats vom Gerät unterstützte Render-Target-Formate
     * @return kompilierter Ausführungsplan
     * @throws FrameGraphCycleException bei zirkulären Abhängigkeiten
     * @throws IllegalStateException    bei mehrfach/nie geschriebenen Texturen oder unlösbarer Formataushandlung
     */
    public Compiled compile(Set<GpuTextureFormat> supportedFormats) {
        int passCount = passes.size();
        int[] writer = new int[resources.size()];
        Arrays.fill(writer, -1);
        for (Pass p : passes) {
            for (int r : p.writes) {
                if (writer[r] >= 0 && writer[r] != p.index) {
                    throw new IllegalStateException("Textur " + resources.get(r).name() + " wird von "
                            + passes.get(writer[r]).name + " und " + p.name + " geschrieben");
                }
                writer[r] = p.index;
            }
        }
        List<Set<Integer>> successors = new ArrayList<>();
        for (int i = 0; i < passCount; i++) {
            successors.add(new TreeSet<>());
        }
        for (Pass p : passes) {
            for (int r : p.reads) {
                if (writer[r] < 0) {
                    if (!resources.get(r).imported()) {
                        throw new IllegalStateException("Transiente Textur " + resources.get(r).name()
                                + " wird gelesen, aber nie geschrieben");
                    }
                    continue;
                }
                successors.get(writer[r]).add(p.index);
            }
        }
        List<Integer> order = topologicalOrder(successors);

        boolean[] live = new boolean[passCount];
        Deque<Integer> work = new ArrayDeque<>();
        for (Pass p : passes) {
            boolean root = p.sideEffect;
            for (int r : p.writes) {
                root |= resources.get(r).imported();
            }
            if (root) {
                live[p.index] = true;
                work.add(p.index);
            }
        }
        while (!work.isEmpty()) {
            Pass p = passes.get(work.poll());
            for (int r : p.reads) {
                int w = writer[r];
                if (w >= 0 && !live[w]) {
                    live[w] = true;
                    work.add(w);
                }
            }
        }
        List<Pass> ordered = new ArrayList<>();
        List<String> culled = new ArrayList<>();
        for (int idx : order) {
            if (live[idx]) {
                ordered.add(passes.get(idx));
            } else {
                culled.add(passes.get(idx).name);
            }
        }
        return new Compiled(ordered, culled, writer, supportedFormats);
    }

    private List<Integer> topologicalOrder(List<Set<Integer>> successors) {
        int n = successors.size();
        int[] indegree = new int[n];
        for (Set<Integer> s : successors) {
            for (int t : s) {
                indegree[t]++;
            }
        }
        PriorityQueue<Integer> ready = new PriorityQueue<>();
        for (int i = 0; i < n; i++) {
            if (indegree[i] == 0) {
                ready.add(i);
            }
        }
        List<Integer> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            int p = ready.poll();
            order.add(p);
            for (int t : successors.get(p)) {
                if (--indegree[t] == 0) {
                    ready.add(t);
                }
            }
        }
        if (order.size() != n) {
            throw new FrameGraphCycleException(findCycle(successors, indegree));
        }
        return order;
    }

    private List<String> findCycle(List<Set<Integer>> successors, int[] remainingIndegree) {
        int n = successors.size();
        int[] state = new int[n];
        int[] parent = new int[n];
        for (int start = 0; start < n; start++) {
            if (remainingIndegree[start] == 0 || state[start] != 0) {
                continue;
            }
            Deque<int[]> stack = new ArrayDeque<>();
            stack.push(new int[]{start, 0});
            state[start] = 1;
            parent[start] = -1;
            while (!stack.isEmpty()) {
                int[] frame = stack.peek();
                int node = frame[0];
                List<Integer> next = new ArrayList<>(successors.get(node));
                if (frame[1] < next.size()) {
                    int t = next.get(frame[1]++);
                    if (remainingIndegree[t] == 0) {
                        continue;
                    }
                    if (state[t] == 1) {
                        List<String> cycle = new ArrayList<>();
                        cycle.add(passes.get(t).name);
                        for (int c = node; c != t; c = parent[c]) {
                            cycle.add(passes.get(c).name);
                        }
                        cycle.add(passes.get(t).name);
                        Collections.reverse(cycle);
                        return cycle;
                    }
                    if (state[t] == 0) {
                        state[t] = 1;
                        parent[t] = node;
                        stack.push(new int[]{t, 0});
                    }
                } else {
                    state[node] = 2;
                    stack.pop();
                }
            }
        }
        return List.of("?");
    }

    /** Kompilierter, ausführbarer Plan. */
    public final class Compiled {
        private final List<Pass> order;
        private final List<String> culled;
        private final int[] first;
        private final int[] last;
        private final int[] physicalOf;
        private final GpuTextureFormat[] formatOf;
        private final List<PhysicalTexture> physical = new ArrayList<>();
        private final Map<String, List<Barrier>> barriers = new LinkedHashMap<>();
        private final int transientCount;

        private Compiled(List<Pass> order, List<String> culled, int[] writer, Set<GpuTextureFormat> supported) {
            this.order = List.copyOf(order);
            this.culled = List.copyOf(culled);
            int rc = resources.size();
            first = new int[rc];
            last = new int[rc];
            Arrays.fill(first, -1);
            Arrays.fill(last, -1);
            for (int i = 0; i < order.size(); i++) {
                Pass p = order.get(i);
                for (int r : p.writes) {
                    touch(r, i);
                }
                for (int r : p.reads) {
                    touch(r, i);
                }
            }
            physicalOf = new int[rc];
            formatOf = new GpuTextureFormat[rc];
            Arrays.fill(physicalOf, -1);
            negotiateAndAlias(supported);
            int count = 0;
            for (ResourceDecl d : resources) {
                if (!d.imported() && first[d.id()] >= 0) {
                    count++;
                }
            }
            transientCount = count;
            planBarriers();
        }

        private void touch(int r, int passIndex) {
            if (first[r] < 0) {
                first[r] = passIndex;
            }
            last[r] = Math.max(last[r], passIndex);
        }

        private void negotiateAndAlias(Set<GpuTextureFormat> supported) {
            List<ResourceDecl> byFirstUse = new ArrayList<>();
            for (ResourceDecl d : resources) {
                if (first[d.id()] < 0) {
                    continue;
                }
                if (d.imported()) {
                    formatOf[d.id()] = d.preferred().get(0);
                } else {
                    byFirstUse.add(d);
                }
            }
            byFirstUse.sort((a, b) -> first[a.id()] != first[b.id()]
                    ? Integer.compare(first[a.id()], first[b.id()]) : Integer.compare(a.id(), b.id()));
            List<Integer> physicalLastUse = new ArrayList<>();
            for (ResourceDecl d : byFirstUse) {
                List<GpuTextureFormat> candidates = new ArrayList<>();
                for (GpuTextureFormat f : d.preferred()) {
                    if (supported.contains(f) && acceptedByAllReaders(d.id(), f)) {
                        candidates.add(f);
                    }
                }
                if (candidates.isEmpty()) {
                    throw new IllegalStateException("Kein gemeinsames Format für " + d.name() + ": Präferenz "
                            + d.preferred() + ", Gerät " + supported);
                }
                int chosen = -1;
                GpuTextureFormat chosenFormat = candidates.get(0);
                List<GpuTextureFormat> searchOrder = aliasAwareFormatNegotiation ? candidates : List.of(chosenFormat);
                outer:
                for (GpuTextureFormat f : searchOrder) {
                    for (PhysicalTexture t : physical) {
                        if (t.width() == d.width() && t.height() == d.height() && t.format() == f
                                && physicalLastUse.get(t.index()) < first[d.id()]) {
                            chosen = t.index();
                            chosenFormat = f;
                            break outer;
                        }
                    }
                }
                if (chosen < 0) {
                    chosen = physical.size();
                    physical.add(new PhysicalTexture(chosen, d.width(), d.height(), chosenFormat));
                    physicalLastUse.add(-1);
                }
                physicalOf[d.id()] = chosen;
                formatOf[d.id()] = chosenFormat;
                physicalLastUse.set(chosen, last[d.id()]);
            }
        }

        private boolean acceptedByAllReaders(int resource, GpuTextureFormat format) {
            for (Pass p : order) {
                Set<GpuTextureFormat> accepted = p.readConstraints.get(resource);
                if (accepted != null && !accepted.contains(format)) {
                    return false;
                }
            }
            return true;
        }

        private void planBarriers() {
            Map<String, Access> state = new LinkedHashMap<>();
            Map<String, Integer> owner = new LinkedHashMap<>();
            for (int i = 0; i < order.size(); i++) {
                Pass p = order.get(i);
                List<Barrier> list = new ArrayList<>();
                for (int r : p.reads) {
                    String key = physicalKey(r);
                    Access before = state.getOrDefault(key, Access.UNDEFINED);
                    if (before != Access.SHADER_READ) {
                        list.add(new Barrier(resources.get(r).name(), key, before, Access.SHADER_READ));
                        state.put(key, Access.SHADER_READ);
                    }
                }
                for (int r : p.writes) {
                    String key = physicalKey(r);
                    Integer prev = owner.put(key, r);
                    Access before = prev != null && prev == r
                            ? state.getOrDefault(key, Access.UNDEFINED) : Access.UNDEFINED;
                    if (before != Access.RENDER_TARGET_WRITE) {
                        list.add(new Barrier(resources.get(r).name(), key, before, Access.RENDER_TARGET_WRITE));
                    }
                    state.put(key, Access.RENDER_TARGET_WRITE);
                }
                barriers.put(p.name, List.copyOf(list));
            }
        }

        private String physicalKey(int r) {
            return resources.get(r).imported() ? "import:" + resources.get(r).name() : "T" + physicalOf[r];
        }

        /**
         * Liefert die Ausführungsreihenfolge der verbliebenen Pässe.
         *
         * @return Pass-Namen in Reihenfolge
         */
        public List<String> passOrder() {
            List<String> names = new ArrayList<>();
            for (Pass p : order) {
                names.add(p.name);
            }
            return names;
        }

        /**
         * Liefert die entfernten Pässe (ohne Beitrag zu einem Ziel oder Seiteneffekt).
         *
         * @return Pass-Namen
         */
        public List<String> culledPasses() {
            return culled;
        }

        /**
         * Liefert die Anzahl der genutzten transienten (virtuellen) Texturen = FBO-Allokationen ohne Aliasing.
         *
         * @return Anzahl
         */
        public int transientResourceCount() {
            return transientCount;
        }

        /**
         * Liefert die Anzahl der physischen Texturen nach Aliasing = tatsächliche FBO-Allokationen.
         *
         * @return Anzahl
         */
        public int physicalTextureCount() {
            return physical.size();
        }

        /**
         * Liefert die physischen Texturen.
         *
         * @return unveränderliche Liste
         */
        public List<PhysicalTexture> physicalTextures() {
            return List.copyOf(physical);
        }

        /**
         * Liefert die relative Einsparung an FBO-Allokationen gegenüber einer Allokation je transienter Textur.
         *
         * @return Anteil {@code 0..1}
         */
        public double allocationReduction() {
            return transientCount == 0 ? 0.0 : 1.0 - (double) physical.size() / transientCount;
        }

        /**
         * Liefert den physischen Index einer Textur.
         *
         * @param handle virtuelle Textur
         * @return Index, {@code -1} für importierte oder entfernte
         */
        public int physicalIndex(ResourceHandle handle) {
            checkHandle(handle);
            return physicalOf[handle.id()];
        }

        /**
         * Liefert das ausgehandelte Format.
         *
         * @param handle virtuelle Textur
         * @return Format oder {@code null}, wenn ungenutzt
         */
        public GpuTextureFormat format(ResourceHandle handle) {
            checkHandle(handle);
            return formatOf[handle.id()];
        }

        /**
         * Liefert die Lebensdauer als Pass-Indizes der Ausführungsreihenfolge.
         *
         * @param handle virtuelle Textur
         * @return {@code {erster, letzter}}, {@code {-1, -1}} wenn ungenutzt
         */
        public int[] lifetime(ResourceHandle handle) {
            checkHandle(handle);
            return new int[]{first[handle.id()], last[handle.id()]};
        }

        /**
         * Liefert die vor einem Pass einzuplanenden Barrieren.
         *
         * @param passName Pass-Name
         * @return Barrieren (leer bei unbekanntem/entferntem Pass)
         */
        public List<Barrier> barriersBefore(String passName) {
            return barriers.getOrDefault(passName, List.of());
        }

        List<ResourceHandle> activeTransientHandles() {
            List<ResourceHandle> handles = new ArrayList<>();
            for (ResourceDecl d : resources) {
                if (!d.imported() && first[d.id()] >= 0) {
                    handles.add(new ResourceHandle(d.id(), d.name()));
                }
            }
            return List.copyOf(handles);
        }

        int resourceWidth(ResourceHandle handle) {
            checkHandle(handle);
            return resources.get(handle.id()).width();
        }

        int resourceHeight(ResourceHandle handle) {
            checkHandle(handle);
            return resources.get(handle.id()).height();
        }

        /**
         * Führt alle Pässe in Reihenfolge aus.
         */
        public void execute() {
            for (Pass p : order) {
                p.executor.execute(new PassContext() {
                    @Override
                    public String passName() {
                        return p.name;
                    }

                    @Override
                    public int physicalTexture(ResourceHandle handle) {
                        return physicalIndex(handle);
                    }

                    @Override
                    public GpuTextureFormat format(ResourceHandle handle) {
                        return Compiled.this.format(handle);
                    }
                });
            }
        }
    }
}
