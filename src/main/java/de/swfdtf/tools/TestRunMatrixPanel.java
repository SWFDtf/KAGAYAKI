package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Test-Run-Matrix für Playthrough-Fixtures und JUnit-Suites mit Ergebnisbaum und Sprung zum Fehlschlag
 * ({@code #1309}).
 */
public final class TestRunMatrixPanel {

    private static final int MAX_STEPS = 10_000;

    /**
     * Playthrough-Fixture: an jedem Menü wird der nächste erwartete Choice-Text gewählt (Choice-Assert).
     *
     * @param name    Testname
     * @param label   Startlabel
     * @param choices erwartete Optionstexte in Reihenfolge
     */
    public record Fixture(String name, String label, List<String> choices) {
    }

    /**
     * Ein Testknoten.
     *
     * @param suite   Suite
     * @param name    Testname
     * @param passed  Ergebnis
     * @param message Fehlermeldung oder {@code ""}
     * @param label   zugehöriges Label oder {@code ""}
     * @param file    Sprungziel oder {@code null}
     * @param line    Sprungzeile
     */
    public record TestNode(String suite, String name, boolean passed, String message, String label, Path file,
            int line) {
        /**
         * Knotenfarbe.
         *
         * @return {@code green} oder {@code red}
         */
        public String color() {
            return passed ? "green" : "red";
        }
    }

    private final BiConsumer<Path, Integer> editor;
    private final List<TestNode> nodes = new ArrayList<>();

    /**
     * Erzeugt das Panel.
     *
     * @param editor öffnet eine Datei an einer Zeile
     */
    public TestRunMatrixPanel(BiConsumer<Path, Integer> editor) {
        this.editor = java.util.Objects.requireNonNull(editor, "editor");
    }

    /**
     * Führt Fixtures asynchron aus.
     *
     * @param projectRoot Projektwurzel
     * @param fixtures    Fixtures
     * @param executor    Hintergrund-Executor
     * @return Ergebnisknoten
     */
    public CompletableFuture<List<TestNode>> runPlaythroughs(Path projectRoot, List<Fixture> fixtures,
            Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            VJavaAst.ProjectAst project = ProjectScanner.scan(projectRoot);
            return publish(fixtures.stream().map(f -> play(project, f)).toList());
        }, executor);
    }

    /**
     * Startet einen Testbefehl (z. B. {@code ./gradlew test}) und liest die JUnit-XML-Berichte.
     *
     * @param projectRoot Arbeitsverzeichnis
     * @param command     Befehl
     * @param reports     Verzeichnis der XML-Berichte
     * @param timeoutSecs Zeitlimit
     * @param executor    Hintergrund-Executor
     * @return Ergebnisknoten
     */
    public CompletableFuture<List<TestNode>> runJUnit(Path projectRoot, List<String> command, Path reports,
            long timeoutSecs, Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Process process = new ProcessBuilder(command).directory(projectRoot.toFile())
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD).start();
                if (!process.waitFor(timeoutSecs, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    return publish(List.of(new TestNode("JUnit", "Testlauf", false, "Zeitlimit", "", null, 0)));
                }
                return publish(readReports(reports));
            } catch (IOException ex) {
                return publish(List.of(new TestNode("JUnit", "Testlauf", false, ex.getMessage(), "", null, 0)));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return List.of();
            }
        }, executor);
    }

    /**
     * Liest JUnit-XML-Berichte.
     *
     * @param reports Berichtsverzeichnis
     * @return ein Knoten je Testfall
     * @throws IOException bei Lese- oder Formatfehlern
     */
    public static List<TestNode> readReports(Path reports) throws IOException {
        List<Path> files;
        try (Stream<Path> list = Files.list(reports)) {
            files = list.filter(p -> p.toString().endsWith(".xml")).sorted().toList();
        }
        List<TestNode> out = new ArrayList<>();
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            for (Path file : files) {
                NodeList cases = factory.newDocumentBuilder().parse(file.toFile()).getElementsByTagName("testcase");
                for (int i = 0; i < cases.getLength(); i++) {
                    Element test = (Element) cases.item(i);
                    NodeList failures = test.getElementsByTagName("failure");
                    if (failures.getLength() == 0) {
                        failures = test.getElementsByTagName("error");
                    }
                    String message = failures.getLength() == 0 ? ""
                            : ((Element) failures.item(0)).getAttribute("message");
                    out.add(new TestNode(test.getAttribute("classname"), test.getAttribute("name"),
                            failures.getLength() == 0, message, "", null, 0));
                }
            }
        } catch (ParserConfigurationException | SAXException ex) {
            throw new IOException("Ungültiger JUnit-Bericht: " + ex.getMessage(), ex);
        }
        return out;
    }

    /**
     * Ergebnisbaum als Text, gruppiert nach Suite.
     *
     * @return Baum
     */
    public synchronized String render() {
        StringBuilder out = new StringBuilder();
        String suite = null;
        for (TestNode node : nodes) {
            if (!node.suite().equals(suite)) {
                suite = node.suite();
                out.append(suite).append('\n');
            }
            out.append("  [").append(node.color()).append("] ").append(node.name())
                    .append(node.message().isEmpty() ? "" : ": " + node.message()).append('\n');
        }
        return out.toString();
    }

    /**
     * Springt zum zugehörigen Label eines Knotens.
     *
     * @param node Testknoten
     * @return {@code true}, wenn ein Sprungziel existierte
     */
    public boolean open(TestNode node) {
        if (node.file() == null) {
            return false;
        }
        editor.accept(node.file(), node.line());
        return true;
    }

    private synchronized List<TestNode> publish(List<TestNode> results) {
        nodes.addAll(results);
        return results;
    }

    private static TestNode play(VJavaAst.ProjectAst project, Fixture fixture) {
        String label = fixture.label();
        String error = "";
        try {
            EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(project.projectRoot())
                    .headless(true).build());
            engine.getLogger().setConsoleOutputEnabled(false);
            ScriptRuntime runtime = new ScriptRuntime(project, engine);
            runtime.start(fixture.label());
            int next = 0;
            for (int step = 0; step < MAX_STEPS && runtime.getStatus() != ScriptRuntime.Status.ENDED; step++) {
                label = runtime.getCurrentLabel() != null ? runtime.getCurrentLabel() : label;
                if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                    String expected = next < fixture.choices().size() ? fixture.choices().get(next++) : null;
                    int index = runtime.getActiveMenu().options().stream()
                            .filter(o -> o.visible() && o.enabled() && o.text().equals(expected))
                            .mapToInt(ScriptRuntime.ChoiceOption::index).findFirst().orElse(-1);
                    if (index < 0) {
                        error = "Choice-Assert: '" + expected + "' nicht wählbar in Label '" + label + "'";
                        break;
                    }
                    runtime.choose(index);
                } else if (runtime.getStatus() == ScriptRuntime.Status.PAUSING) {
                    runtime.update(60.0);
                    runtime.advance();
                } else {
                    runtime.advance();
                }
            }
            if (error.isEmpty() && runtime.getStatus() != ScriptRuntime.Status.ENDED) {
                error = "Nicht beendet (Status " + runtime.getStatus() + ")";
            } else if (error.isEmpty() && next < fixture.choices().size()) {
                error = "Choice-Assert: '" + fixture.choices().get(next) + "' wurde nie angeboten";
            }
        } catch (RuntimeException ex) {
            error = String.valueOf(ex.getMessage());
        }
        VJavaAst.LabelNode node = project.labels().get(label);
        Path file = node == null ? null : project.projectRoot().resolve(node.sourceFile()).normalize();
        return new TestNode("Playthrough", fixture.name(), error.isEmpty(), error, label, file,
                node == null ? 0 : node.lineNumber());
    }
}
