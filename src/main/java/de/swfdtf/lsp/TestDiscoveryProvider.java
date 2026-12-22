package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Test-Explorer-Anbindung ({@code #5280}): erkennt Tests in {@code .vjava}-Dateien, meldet sie an die
 * VSCode-Testing-API und IntelliJ-Run-Configs und führt einzelne Tests aus.
 *
 * <p>Ein Test ist ein Label, dessen Name mit {@value #TEST_PREFIX} beginnt (wie bei den Code-Lenses, {@code #5253}),
 * ein Playthrough-Test ein Label mit dem Präfix {@value #PLAYTHROUGH_PREFIX}. Beide laufen headless ab dem Label:
 * Dialoge werden weitergeschaltet, Menüs wählen die erste mögliche Option, Eingaben liefern „Player“. Der Test
 * besteht, wenn die Ausführung ohne Fehler endet; Fehler und das Überschreiten der Schrittgrenze lassen ihn
 * scheitern. vJava kennt keine eigene {@code test}-Blocksyntax; die Präfix-Konvention ersetzt sie.</p>
 */
final class TestDiscoveryProvider {

    /** Präfix der Test-Labels. */
    static final String TEST_PREFIX = "test_";
    /** Präfix der Playthrough-Test-Labels. */
    static final String PLAYTHROUGH_PREFIX = "playthrough_";
    /** Höchstzahl der Interaktionsschritte je Test. */
    static final int MAX_STEPS = 100_000;

    /** Art eines Tests. */
    enum Kind {
        /** Einzeltest ({@code test_…}). */
        TEST,
        /** Durchspiel-Test ({@code playthrough_…}). */
        PLAYTHROUGH
    }

    /** Ergebnis eines Testlaufs. */
    enum Status {
        /** Test lief fehlerfrei bis zum Ende. */
        PASSED,
        /** Test scheiterte. */
        FAILED
    }

    /**
     * Ein erkannter Test.
     *
     * @param id     stabile Kennung {@code uri#label}
     * @param name   Anzeigename ohne Präfix
     * @param label  Labelname
     * @param kind   Art
     * @param uri    Dokument-URI
     * @param line   0-basierte Zeile der Labeldeklaration
     * @param column 0-basierte Spalte
     * @param length Länge des Labelnamens
     */
    record TestItem(String id, String name, String label, Kind kind, String uri, int line, int column, int length) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param id            Kennung des Tests
     * @param status        Bestanden oder gescheitert
     * @param message       Fehlertext oder Zusammenfassung
     * @param durationNanos Laufzeit in Nanosekunden
     * @param steps         Anzahl der Interaktionsschritte
     */
    record TestResult(String id, Status status, String message, long durationNanos, int steps) {
    }

    private final ProjectIndex index;

    /**
     * Erzeugt den Provider.
     *
     * @param index Projektindex
     */
    TestDiscoveryProvider(ProjectIndex index) {
        this.index = index;
    }

    /**
     * Erkennt alle Tests des Projekts.
     *
     * @return Tests, nach URI und Zeile sortiert
     */
    List<TestItem> discover() {
        List<TestItem> all = new ArrayList<>();
        for (String uri : index.uris()) {
            all.addAll(discover(uri));
        }
        return all;
    }

    /**
     * Erkennt die Tests einer Datei.
     *
     * @param uri Dokument-URI
     * @return Tests der Datei in Dokumentreihenfolge
     */
    List<TestItem> discover(String uri) {
        List<TestItem> out = new ArrayList<>();
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return out;
        }
        for (FileTokenIndex.Decl d : idx.decls()) {
            if (!"label".equals(d.kind())) {
                continue;
            }
            Kind kind = d.name().startsWith(TEST_PREFIX) ? Kind.TEST
                    : d.name().startsWith(PLAYTHROUGH_PREFIX) ? Kind.PLAYTHROUGH : null;
            if (kind == null) {
                continue;
            }
            String prefix = kind == Kind.TEST ? TEST_PREFIX : PLAYTHROUGH_PREFIX;
            out.add(new TestItem(uri + "#" + d.name(), d.name().substring(prefix.length()), d.name(), kind, uri,
                    d.line(), d.column(), d.length()));
        }
        return out;
    }

    /**
     * Liefert die Tests als Baum für die VSCode-Testing-API ({@code TestController}): je Datei ein Knoten mit den
     * Tests als Kindern.
     *
     * @param tests erkannte Tests
     * @return Baum mit {@code id}, {@code label}, {@code uri}, {@code range}, {@code tags}, {@code children}
     */
    JsonArray testTree(List<TestItem> tests) {
        JsonArray roots = new JsonArray();
        Set<String> uris = new LinkedHashSet<>();
        tests.forEach(t -> uris.add(t.uri()));
        for (String uri : uris) {
            JsonObject file = new JsonObject();
            file.addProperty("id", uri);
            file.addProperty("label", fileName(uri));
            file.addProperty("uri", uri);
            file.addProperty("canResolveChildren", false);
            JsonArray children = new JsonArray();
            for (TestItem t : tests) {
                if (!t.uri().equals(uri)) {
                    continue;
                }
                JsonObject node = new JsonObject();
                node.addProperty("id", t.id());
                node.addProperty("label", (t.kind() == Kind.TEST ? "Test " : "Playthrough ") + t.name());
                node.addProperty("uri", uri);
                node.add("range", range(t));
                JsonArray tags = new JsonArray();
                tags.add(t.kind() == Kind.TEST ? "test" : "playthrough");
                node.add("tags", tags);
                node.addProperty("canResolveChildren", false);
                children.add(node);
            }
            file.add("children", children);
            roots.add(file);
        }
        return roots;
    }

    /**
     * Liefert die Tests als Startbeschreibungen für IntelliJ-Run-Configs.
     *
     * @param tests erkannte Tests
     * @return Liste mit {@code name}, {@code type}, {@code command}, {@code arguments}
     */
    JsonArray runConfigurations(List<TestItem> tests) {
        JsonArray out = new JsonArray();
        for (TestItem t : tests) {
            JsonObject cfg = new JsonObject();
            cfg.addProperty("name", (t.kind() == Kind.TEST ? "vJava Test: " : "vJava Playthrough: ") + t.name());
            cfg.addProperty("type", "kagayaki-test");
            cfg.addProperty("command", CodeLensProvider.RUN_TEST);
            JsonArray args = new JsonArray();
            args.add(t.uri());
            args.add(t.label());
            cfg.add("arguments", args);
            cfg.addProperty("testId", t.id());
            out.add(cfg);
        }
        return out;
    }

    /**
     * Führt einen einzelnen Test aus.
     *
     * @param id Kennung {@code uri#label}
     * @return Ergebnis
     */
    TestResult run(String id) {
        long start = System.nanoTime();
        TestItem item = discover().stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
        if (item == null) {
            return new TestResult(id, Status.FAILED, "Unbekannter Test: " + id, 0L, 0);
        }
        Path dir = null;
        try {
            dir = materialize();
            ScriptRuntime rt = new ScriptRuntime(ProjectScanner.scan(dir));
            Set<String> visited = new LinkedHashSet<>();
            rt.setCheckpointListener(() -> visited.add(rt.getCurrentLabel()));
            rt.start(item.label());
            visited.add(item.label());
            int steps = drive(rt);
            if (rt.getStatus() != ScriptRuntime.Status.ENDED) {
                return new TestResult(id, Status.FAILED, "Schrittgrenze überschritten (" + MAX_STEPS + ")",
                        System.nanoTime() - start, steps);
            }
            String summary = item.kind() == Kind.PLAYTHROUGH ? visited.size() + " Labels besucht" : "bestanden";
            return new TestResult(id, Status.PASSED, summary, System.nanoTime() - start, steps);
        } catch (RuntimeException | IOException e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return new TestResult(id, Status.FAILED, message, System.nanoTime() - start, 0);
        } finally {
            if (dir != null) {
                delete(dir);
            }
        }
    }

    /**
     * Beantwortet {@code kagayaki/test/discover}.
     *
     * @param params optional {@code uri}, um nur eine Datei zu durchsuchen
     * @return Objekt mit {@code tests} (flach), {@code tree} (VSCode-Testing-API) und
     *         {@code runConfigurations} (IntelliJ)
     */
    JsonObject discoverRequest(JsonObject params) {
        List<TestItem> tests = params != null && params.has("uri") ? discover(params.get("uri").getAsString())
                : discover();
        JsonArray flat = new JsonArray();
        tests.forEach(t -> flat.add(toJson(t)));
        JsonObject out = new JsonObject();
        out.add("tests", flat);
        out.add("tree", testTree(tests));
        out.add("runConfigurations", runConfigurations(tests));
        return out;
    }

    /**
     * Beantwortet {@code kagayaki/test/run}: führt die genannten Tests einzeln der Reihe nach aus.
     *
     * @param params Objekt mit {@code ids} (Liste von Kennungen)
     * @return Objekt mit {@code results}
     * @throws IllegalArgumentException wenn {@code ids} fehlt
     */
    JsonObject runRequest(JsonObject params) {
        if (params == null || !params.has("ids") || !params.get("ids").isJsonArray()) {
            throw new IllegalArgumentException("kagayaki/test/run erwartet 'ids'");
        }
        JsonArray results = new JsonArray();
        for (var id : params.getAsJsonArray("ids")) {
            results.add(toJson(run(id.getAsString())));
        }
        JsonObject out = new JsonObject();
        out.add("results", results);
        return out;
    }

    /**
     * Führt den Befehl {@code kagayaki.runTest} aus (Argumente: Dokument-URI, Labelname).
     *
     * @param arguments Befehlsargumente
     * @return Ergebnis des Tests
     * @throws IllegalArgumentException bei fehlenden Argumenten
     */
    JsonObject runCommand(JsonArray arguments) {
        if (arguments.size() < 2) {
            throw new IllegalArgumentException(CodeLensProvider.RUN_TEST + " erwartet URI und Labelname");
        }
        return toJson(run(arguments.get(0).getAsString() + "#" + arguments.get(1).getAsString()));
    }

    /**
     * Wandelt ein Ergebnis in JSON.
     *
     * @param r Ergebnis
     * @return JSON mit {@code id}, {@code status}, {@code message}, {@code durationNanos}, {@code steps}
     */
    static JsonObject toJson(TestResult r) {
        JsonObject o = new JsonObject();
        o.addProperty("id", r.id());
        o.addProperty("status", r.status().name().toLowerCase(Locale.ROOT));
        o.addProperty("message", r.message());
        o.addProperty("durationNanos", r.durationNanos());
        o.addProperty("steps", r.steps());
        return o;
    }

    /**
     * Wandelt einen Test in JSON.
     *
     * @param t Test
     * @return JSON mit {@code id}, {@code name}, {@code label}, {@code kind}, {@code uri}, {@code range}
     */
    static JsonObject toJson(TestItem t) {
        JsonObject o = new JsonObject();
        o.addProperty("id", t.id());
        o.addProperty("name", t.name());
        o.addProperty("label", t.label());
        o.addProperty("kind", t.kind().name().toLowerCase(Locale.ROOT));
        o.addProperty("uri", t.uri());
        o.add("range", range(t));
        return o;
    }

    private static int drive(ScriptRuntime rt) {
        int steps = 0;
        while (rt.getStatus() != ScriptRuntime.Status.ENDED && steps < MAX_STEPS) {
            steps++;
            switch (rt.getStatus()) {
                case WAITING_MENU -> chooseFirst(rt);
                case WAITING_INPUT -> rt.submitInput("Player");
                default -> rt.advance();
            }
        }
        return steps;
    }

    private static void chooseFirst(ScriptRuntime rt) {
        ScriptRuntime.MenuPrompt menu = rt.getActiveMenu();
        if (menu != null) {
            for (ScriptRuntime.ChoiceOption o : menu.options()) {
                if (o.visible() && o.enabled()) {
                    rt.choose(o.index());
                    return;
                }
            }
        }
        throw new IllegalStateException("Menü ohne wählbare Option");
    }

    /** Schreibt die Texte aller Dokumente in ein Wegwerf-Projekt, damit der echte Scanner sie lesen kann. */
    private Path materialize() throws IOException {
        Path dir = Files.createTempDirectory("kagayaki-test-run");
        int n = 0;
        for (String uri : index.uris()) {
            Files.writeString(dir.resolve("f" + n++ + ".vjava"), index.of(uri).text(), StandardCharsets.UTF_8);
        }
        return dir;
    }

    private static void delete(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static JsonObject range(TestItem t) {
        JsonObject range = new JsonObject();
        range.add("start", NavigationService.position(t.line(), t.column()));
        range.add("end", NavigationService.position(t.line(), t.column() + t.length()));
        return range;
    }

    private static String fileName(String uri) {
        try {
            Path p = Path.of(URI.create(uri));
            return p.getFileName() == null ? uri : p.getFileName().toString();
        } catch (RuntimeException e) {
            int slash = uri.lastIndexOf('/');
            return slash >= 0 ? uri.substring(slash + 1) : uri;
        }
    }
}
