package de.swfdtf.tools;

import de.swfdtf.graphics.ShaderTranspiler;
import de.swfdtf.graphics.VkDebugMessenger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Shader-Hot-Reload ({@code #4650}): beobachtet GLSL-Dateien ({@code .vert}, {@code .frag}, {@code .comp}) und
 * Abschnittsdateien ({@code .kagshader}, {@code .glsl}) in einem Verzeichnis, kompiliert geänderte Programme im
 * Hintergrund über eine {@link PipelineFactory} und tauscht die Pipeline erst aus, wenn ein Frame des
 * Render-Threads abgeschlossen ist.
 *
 * <p><b>Dateiformate.</b> {@code name.vert}/{@code name.frag}/{@code name.comp} bilden zusammen das Programm
 * {@code name}. Eine {@code .kagshader}- bzw. {@code .glsl}-Datei enthält ein ganzes Programm; Abschnitte beginnen
 * mit {@code #stage vertex}, {@code #stage fragment} oder {@code #stage compute}.</p>
 *
 * <p><b>Beobachtung.</b> Ein eigener Daemon-Thread fragt alle {@code pollMillis} Millisekunden Änderungszeit und
 * Größe ab (der {@code WatchService} des JDK ist auf macOS ein Polling mit Sekundenlatenz). Eine Änderung wird erst
 * übernommen, wenn sie einen weiteren Durchlauf unverändert blieb (halb geschriebene Dateien); kürzlich geänderte
 * Dateien werden zusätzlich per Inhalts-Hash verglichen.</p>
 *
 * <p><b>Austausch.</b> {@link #current(String)} liefert die Pipeline für den Frame, der gerade aufgezeichnet wird.
 * Das Fertigstellen eines Frames meldet der Render-Thread mit {@link #frameRetired(long)}; erst dort wird eine neue
 * Pipeline sichtbar, die alte zerstört {@link PipelineFactory#destroy(Object)} nach dem Abschluss des letzten
 * Frames, der sie noch verwenden konnte. Schlägt eine Kompilierung fehl, bleibt die alte Pipeline aktiv, der Fehler
 * steht in {@link #problems()} und wird an die {@link VkDebugMessenger.ProblemsSink} gemeldet; ein späterer
 * erfolgreicher Build entfernt ihn.</p>
 *
 * <p>Die Vulkan-Anbindung läuft über {@link VulkanBackendPipelineFactory} und den {@code PipelineBackend}-SPI
 * (kein echtes Vulkan im Build). Nicht in das Studio-Fenster verdrahtet.</p>
 *
 * @param <P> Pipeline-Typ (z. B. {@code ShaderProgram} oder ein Vulkan-Handle)
 */
public final class ShaderHotReloader<P> implements AutoCloseable {

    /** Fehler beim Kompilieren oder Linken einer Pipeline. */
    public static final class ShaderCompileException extends Exception {
        private static final long serialVersionUID = 1L;
        /** Stufe, in der der Fehler auftrat. */
        private final ShaderTranspiler.Stage stage;
        /** Fehlerzeile (1-basiert, 0 = unbekannt). */
        private final int line;

        /**
         * Erzeugt den Fehler.
         *
         * @param message Meldung des Compilers
         * @param stage betroffene Stufe oder {@code null}
         * @param line Zeile innerhalb der Stufe (1-basiert) oder {@code 0}, wenn unbekannt
         */
        public ShaderCompileException(String message, ShaderTranspiler.Stage stage, int line) {
            super(message);
            this.stage = stage;
            this.line = line;
        }

        /**
         * Liefert die betroffene Stufe.
         *
         * @return Stufe oder {@code null}
         */
        public ShaderTranspiler.Stage stage() {
            return stage;
        }

        /**
         * Liefert die Zeile innerhalb der Stufe.
         *
         * @return Zeile oder {@code 0}
         */
        public int line() {
            return line;
        }
    }

    /**
     * Eine Stufe eines Programms mit Herkunft.
     *
     * @param file Quelldatei
     * @param lineOffset Zeilen der Datei vor dem ersten GLSL-Zeichen der Stufe
     * @param glsl GLSL-Text
     */
    public record SourceStage(Path file, int lineOffset, String glsl) {
    }

    /**
     * Ein Shader-Programm aus Dateien.
     *
     * @param name Programmname
     * @param stages Stufen in Reihenfolge Vertex, Fragment, Compute
     */
    public record Program(String name, Map<ShaderTranspiler.Stage, SourceStage> stages) {

        /** Kopiert die Stufen. */
        public Program {
            stages = Collections.unmodifiableMap(new EnumMap<>(stages));
        }

        /**
         * Liefert den GLSL-Text einer Stufe.
         *
         * @param stage Stufe
         * @return Quelltext oder {@code null}
         */
        public String glsl(ShaderTranspiler.Stage stage) {
            SourceStage s = stages.get(stage);
            return s == null ? null : s.glsl();
        }
    }

    /**
     * Erzeugt und zerstört Pipelines.
     *
     * @param <P> Pipeline-Typ
     */
    public interface PipelineFactory<P> {

        /**
         * Kompiliert ein Programm (läuft auf dem Hintergrund-Thread).
         *
         * @param program Programm
         * @return neue Pipeline
         * @throws ShaderCompileException bei Fehlern im Shadertext
         */
        P create(Program program) throws ShaderCompileException;

        /**
         * Zerstört eine nicht mehr benutzte Pipeline (läuft auf dem Render-Thread, aus {@code frameRetired}).
         *
         * @param pipeline Pipeline
         */
        void destroy(P pipeline);
    }

    /**
     * Ein sichtbarer Fehler für das Problems-Panel.
     *
     * @param program Programmname
     * @param file Datei
     * @param line Zeile (1-basiert) oder {@code 0}
     * @param message Meldung
     */
    public record Problem(String program, String file, int line, String message) {
    }

    private static final Pattern GL_LOG_LINE = Pattern.compile("(?:ERROR|WARNING):\\s*\\d+:(\\d+):");
    private static final long HOT_WINDOW_MILLIS = 2_000;

    private record FileState(long modified, long size, String hash) {

        /** Gleich, wenn Zeit und Größe passen und (soweit beide berechnet) auch der Hash. */
        boolean sameAs(FileState other) {
            return modified == other.modified && size == other.size
                    && (hash.isEmpty() || other.hash.isEmpty() || hash.equals(other.hash));
        }
    }

    /** Pipeline-Platz je Programm. */
    private static final class Slot<P> {
        volatile P current;
        final AtomicReference<P> staged = new AtomicReference<>();
        final ConcurrentLinkedQueue<P> discard = new ConcurrentLinkedQueue<>();
        final List<Object[]> graveyard = new ArrayList<>();
        volatile int swaps;
        volatile long lastSwapNanos;
    }

    private final Path root;
    private final PipelineFactory<P> factory;
    private final VkDebugMessenger.ProblemsSink sink;
    private final long pollMillis;
    private final Map<String, Slot<P>> slots = new ConcurrentHashMap<>();
    private final Map<String, List<Problem>> problems = new ConcurrentHashMap<>();
    private final Map<Path, FileState> seen = new HashMap<>();
    private final Map<Path, FileState> pending = new HashMap<>();
    private volatile long lastBegun;
    private volatile boolean running;
    private volatile long lastDetectNanos;
    private volatile long lastStagedNanos;
    private Thread thread;

    /**
     * Erzeugt den Reloader (noch ohne Thread; zuerst {@link #loadAll()}, dann {@link #start()}).
     *
     * @param root Verzeichnis mit den Shaderdateien (rekursiv)
     * @param factory erzeugt die Pipelines
     * @param sink Problems-Panel (darf {@code null} sein)
     * @param pollMillis Abfrageintervall in Millisekunden
     */
    public ShaderHotReloader(Path root, PipelineFactory<P> factory, VkDebugMessenger.ProblemsSink sink,
                             long pollMillis) {
        this.root = Objects.requireNonNull(root, "root");
        this.factory = Objects.requireNonNull(factory, "factory");
        this.sink = sink;
        if (pollMillis <= 0) {
            throw new IllegalArgumentException("pollMillis muss > 0 sein");
        }
        this.pollMillis = pollMillis;
    }

    /**
     * Kompiliert alle Programme des Verzeichnisses synchron auf dem aufrufenden Thread und macht sie sofort
     * aktuell; Fehler landen in {@link #problems()}.
     *
     * @throws IOException wenn das Verzeichnis nicht gelesen werden kann
     */
    public void loadAll() throws IOException {
        Map<String, Set<Path>> groups = group(scan());
        for (Map.Entry<String, Set<Path>> e : groups.entrySet()) {
            Slot<P> slot = slots.computeIfAbsent(e.getKey(), k -> new Slot<>());
            P pipeline = build(e.getKey(), e.getValue());
            if (pipeline != null) {
                slot.current = pipeline;
            }
        }
        for (Path p : scan()) {
            seen.put(p, state(p, true));
        }
    }

    /**
     * Übernimmt eine bereits auf dem Render-Thread erzeugte Pipeline als aktuelle (für OpenGL, wo die Fabrik nur im
     * geteilten Hintergrund-Kontext arbeiten darf). Danach {@link #snapshot()} aufrufen.
     *
     * @param program Programmname
     * @param pipeline aktuelle Pipeline
     */
    public void adopt(String program, P pipeline) {
        slots.computeIfAbsent(program, k -> new Slot<>()).current = Objects.requireNonNull(pipeline, "pipeline");
    }

    /**
     * Merkt den Stand aller Dateien als Ausgangszustand; nur spätere Änderungen lösen eine Neukompilierung aus.
     *
     * @throws IOException wenn das Verzeichnis nicht gelesen werden kann
     */
    public void snapshot() throws IOException {
        for (Path p : scan()) {
            seen.put(p, state(p, true));
        }
    }

    /** Startet den Beobachtungs-Thread. */
    public synchronized void start() {
        if (thread != null) {
            throw new IllegalStateException("läuft bereits");
        }
        running = true;
        thread = new Thread(this::watch, "shader-hot-reload");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Liefert die Pipeline für den Frame, der gerade aufgezeichnet wird.
     *
     * @param program Programmname
     * @return Pipeline oder {@code null}, wenn es noch nie erfolgreich kompiliert wurde
     */
    public P current(String program) {
        Slot<P> slot = slots.get(program);
        return slot == null ? null : slot.current;
    }

    /**
     * Meldet den Beginn der Aufzeichnung eines Frames (Render-Thread).
     *
     * @param frame laufende Frame-Nummer
     */
    public void beginFrame(long frame) {
        lastBegun = frame;
    }

    /**
     * Meldet, dass der Frame {@code frame} abgeschlossen ist (Render-Thread): neue Pipelines werden aktuell, alte
     * zerstört, sobald kein Frame sie mehr verwenden kann.
     *
     * @param frame abgeschlossene Frame-Nummer
     */
    public void frameRetired(long frame) {
        for (Slot<P> slot : slots.values()) {
            P staged = slot.staged.getAndSet(null);
            if (staged != null) {
                P old = slot.current;
                slot.current = staged;
                slot.swaps++;
                slot.lastSwapNanos = System.nanoTime();
                if (old != null) {
                    slot.graveyard.add(new Object[] {old, lastBegun});
                }
            }
            P dropped;
            while ((dropped = slot.discard.poll()) != null) {
                factory.destroy(dropped);
            }
            for (int i = slot.graveyard.size() - 1; i >= 0; i--) {
                Object[] grave = slot.graveyard.get(i);
                if ((Long) grave[1] <= frame) {
                    @SuppressWarnings("unchecked")
                    P old = (P) grave[0];
                    factory.destroy(old);
                    slot.graveyard.remove(i);
                }
            }
        }
    }

    /**
     * Zählt die Austausche eines Programms.
     *
     * @param program Programmname
     * @return Anzahl
     */
    public int swapCount(String program) {
        Slot<P> slot = slots.get(program);
        return slot == null ? 0 : slot.swaps;
    }

    /**
     * Liefert den Zeitpunkt ({@link System#nanoTime()}) des letzten Austauschs.
     *
     * @param program Programmname
     * @return Nanosekunden oder {@code 0}
     */
    public long lastSwapNanos(String program) {
        Slot<P> slot = slots.get(program);
        return slot == null ? 0 : slot.lastSwapNanos;
    }

    /**
     * Liefert den Zeitpunkt, an dem die letzte Änderung erkannt wurde.
     *
     * @return {@link System#nanoTime()} oder {@code 0}
     */
    public long lastDetectNanos() {
        return lastDetectNanos;
    }

    /**
     * Liefert den Zeitpunkt, an dem die letzte neue Pipeline fertig bereitstand.
     *
     * @return {@link System#nanoTime()} oder {@code 0}
     */
    public long lastStagedNanos() {
        return lastStagedNanos;
    }

    /**
     * Liefert die aktuell sichtbaren Fehler (alle Programme).
     *
     * @return Fehler
     */
    public List<Problem> problems() {
        List<Problem> all = new ArrayList<>();
        for (List<Problem> list : new TreeMap<>(problems).values()) {
            all.addAll(list);
        }
        return all;
    }

    /**
     * Wandelt einen Fehler in einen Eintrag des Problems-Panels.
     *
     * @param problem Fehler
     * @return Eintrag mit Dateiname und Zeile im Text
     */
    public static VkDebugMessenger.ProblemEntry toEntry(Problem problem) {
        String text = problem.file() + (problem.line() > 0 ? ":" + problem.line() : "") + ": " + problem.message();
        return new VkDebugMessenger.ProblemEntry(VkDebugMessenger.Severity.ERROR, "KGY-SHD-HOTRELOAD", text,
                List.of(problem.program()), (problem.file() + problem.line() + problem.message()).hashCode(), 1);
    }

    @Override
    public void close() {
        running = false;
        Thread t = thread;
        if (t != null) {
            t.interrupt();
            try {
                t.join(2_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        for (Slot<P> slot : slots.values()) {
            P staged = slot.staged.getAndSet(null);
            if (staged != null) {
                factory.destroy(staged);
            }
            P dropped;
            while ((dropped = slot.discard.poll()) != null) {
                factory.destroy(dropped);
            }
            for (Object[] grave : slot.graveyard) {
                @SuppressWarnings("unchecked")
                P old = (P) grave[0];
                factory.destroy(old);
            }
            slot.graveyard.clear();
            if (slot.current != null) {
                factory.destroy(slot.current);
                slot.current = null;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Hintergrund-Thread
    // ------------------------------------------------------------------------------------------------

    private void watch() {
        while (running) {
            try {
                poll();
                Thread.sleep(pollMillis);
            } catch (InterruptedException e) {
                return;
            } catch (IOException | RuntimeException e) {
                // ein fehlgeschlagener Durchlauf darf den Beobachter nicht beenden
                continue;
            }
        }
    }

    private void poll() throws IOException {
        List<Path> files = scan();
        Set<Path> dirty = new HashSet<>();
        Set<Path> present = new HashSet<>(files);
        for (Path file : files) {
            FileState now = state(file, true);
            FileState before = seen.get(file);
            if (before != null && before.sameAs(now)) {
                pending.remove(file);
                continue;
            }
            FileState waiting = pending.get(file);
            if (waiting != null && waiting.sameAs(now)) {
                // über einen weiteren Durchlauf unverändert: Schreibvorgang abgeschlossen
                seen.put(file, now);
                pending.remove(file);
                dirty.add(file);
            } else {
                pending.put(file, now);
                if (waiting == null) {
                    lastDetectNanos = System.nanoTime();
                }
            }
        }
        seen.keySet().retainAll(present);
        pending.keySet().retainAll(present);
        if (dirty.isEmpty()) {
            return;
        }
        Map<String, Set<Path>> groups = group(files);
        for (Map.Entry<String, Set<Path>> e : groups.entrySet()) {
            boolean affected = false;
            for (Path p : e.getValue()) {
                affected |= dirty.contains(p);
            }
            if (!affected) {
                continue;
            }
            Slot<P> slot = slots.computeIfAbsent(e.getKey(), k -> new Slot<>());
            P pipeline = build(e.getKey(), e.getValue());
            if (pipeline != null) {
                lastStagedNanos = System.nanoTime();
                P replaced = slot.staged.getAndSet(pipeline);
                if (replaced != null) {
                    slot.discard.add(replaced);
                }
            }
        }
    }

    /** Baut ein Programm; bei Fehlern bleibt die alte Pipeline aktiv und das Problem wird gemeldet. */
    private P build(String name, Set<Path> files) {
        List<Problem> found = new ArrayList<>();
        P result = null;
        try {
            Program program = parse(name, files);
            result = factory.create(program);
        } catch (ShaderCompileException e) {
            found.add(locate(name, files, e));
        } catch (IOException | RuntimeException e) {
            String file = files.isEmpty() ? name : files.iterator().next().getFileName().toString();
            found.add(new Problem(name, file, 0, String.valueOf(e.getMessage())));
        }
        List<Problem> old = problems.get(name);
        if (sink != null) {
            for (Problem p : found) {
                if (old == null || !old.contains(p)) {
                    sink.report(toEntry(p));
                }
            }
        }
        if (found.isEmpty()) {
            problems.remove(name);
        } else {
            problems.put(name, found);
        }
        return result;
    }

    private Problem locate(String name, Set<Path> files, ShaderCompileException e) {
        String file = files.isEmpty() ? name : files.iterator().next().getFileName().toString();
        int line = e.line();
        try {
            Program program = parse(name, files);
            SourceStage stage = e.stage() == null ? null : program.stages().get(e.stage());
            if (stage != null) {
                file = stage.file().getFileName().toString();
                line = e.line() > 0 ? e.line() + stage.lineOffset() : 0;
            }
        } catch (IOException | RuntimeException ignored) {
            // Position bleibt grob
        }
        return new Problem(name, file, line, e.getMessage());
    }

    // ------------------------------------------------------------------------------------------------
    // Dateien und Programme
    // ------------------------------------------------------------------------------------------------

    private List<Path> scan() throws IOException {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(root)) {
            return out;
        }
        try (Stream<Path> walk = Files.walk(root, 8)) {
            walk.filter(Files::isRegularFile).filter(ShaderHotReloader::isShaderFile).sorted().forEach(out::add);
        }
        return out;
    }

    private static boolean isShaderFile(Path p) {
        String n = p.getFileName().toString();
        return n.endsWith(".vert") || n.endsWith(".frag") || n.endsWith(".comp") || n.endsWith(".glsl")
                || n.endsWith(".kagshader");
    }

    private static String baseName(Path p) {
        String n = p.getFileName().toString();
        return n.substring(0, n.lastIndexOf('.'));
    }

    private Map<String, Set<Path>> group(List<Path> files) {
        Map<String, Set<Path>> groups = new LinkedHashMap<>();
        for (Path p : files) {
            Path dir = root.relativize(p).getParent();
            String prefix = dir == null ? "" : dir.toString().replace('\\', '/') + "/";
            groups.computeIfAbsent(prefix + baseName(p), k -> new java.util.TreeSet<>()).add(p);
        }
        return groups;
    }

    private FileState state(Path file, boolean hotHash) {
        try {
            long modified = Files.getLastModifiedTime(file).to(java.util.concurrent.TimeUnit.NANOSECONDS);
            long size = Files.size(file);
            String hash = "";
            boolean recent = System.currentTimeMillis() - modified / 1_000_000L < HOT_WINDOW_MILLIS;
            if (!hotHash || recent) {
                hash = sha(Files.readAllBytes(file));
            }
            return new FileState(modified, size, hash);
        } catch (IOException e) {
            return new FileState(-1, -1, "");
        }
    }

    private static String sha(byte[] data) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Program parse(String name, Set<Path> files) throws IOException {
        Map<ShaderTranspiler.Stage, SourceStage> stages = new EnumMap<>(ShaderTranspiler.Stage.class);
        for (Path file : files) {
            String fileName = file.getFileName().toString();
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (fileName.endsWith(".vert")) {
                stages.put(ShaderTranspiler.Stage.VERTEX, new SourceStage(file, 0, text));
            } else if (fileName.endsWith(".frag")) {
                stages.put(ShaderTranspiler.Stage.FRAGMENT, new SourceStage(file, 0, text));
            } else if (fileName.endsWith(".comp")) {
                stages.put(ShaderTranspiler.Stage.COMPUTE, new SourceStage(file, 0, text));
            } else {
                parseSections(file, text, stages);
            }
        }
        if (stages.isEmpty()) {
            throw new IOException("Programm " + name + " enthält keine Shaderstufe");
        }
        return new Program(name, stages);
    }

    private static void parseSections(Path file, String text, Map<ShaderTranspiler.Stage, SourceStage> out)
            throws IOException {
        String[] lines = text.split("\n", -1);
        ShaderTranspiler.Stage current = null;
        int startLine = 0;
        StringBuilder body = new StringBuilder();
        for (int i = 0; i <= lines.length; i++) {
            String line = i < lines.length ? lines[i] : null;
            String marker = line == null ? null : line.strip();
            boolean isMarker = marker != null && marker.startsWith("#stage");
            if (line == null || isMarker) {
                if (current != null) {
                    out.put(current, new SourceStage(file, startLine, body.toString()));
                }
                body.setLength(0);
                if (isMarker) {
                    String kind = marker.substring("#stage".length()).strip();
                    current = switch (kind) {
                        case "vertex" -> ShaderTranspiler.Stage.VERTEX;
                        case "fragment" -> ShaderTranspiler.Stage.FRAGMENT;
                        case "compute" -> ShaderTranspiler.Stage.COMPUTE;
                        default -> throw new IOException(file.getFileName() + ":" + (i + 1)
                                + ": unbekannte Stufe '" + kind + "'");
                    };
                    startLine = i + 1;
                }
            } else if (current != null) {
                body.append(line).append('\n');
            } else if (!marker.isEmpty() && !marker.startsWith("//")) {
                throw new IOException(file.getFileName() + ":" + (i + 1) + ": Text vor der ersten #stage-Zeile");
            }
        }
    }

    /**
     * Liest die Zeilennummer aus einem GLSL-Compilerlog ({@code ERROR: 0:12: ...}).
     *
     * @param log Log des Treibers
     * @return Zeile oder {@code 0}
     */
    public static int lineFromLog(String log) {
        Matcher m = GL_LOG_LINE.matcher(log == null ? "" : log);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }
}
