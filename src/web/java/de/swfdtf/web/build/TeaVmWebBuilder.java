package de.swfdtf.web.build;

import de.swfdtf.web.keep.KeepReflectionPolicy;
import org.teavm.diagnostics.Problem;
import org.teavm.tooling.TeaVMProblemRenderer;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.tooling.TeaVMToolException;
import org.teavm.tooling.TeaVMToolLog;
import org.teavm.vm.TeaVMOptimizationLevel;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Übersetzt eine Java-Klasse mit {@code main} per TeaVM nach WebAssembly GC samt JS-Laufzeit-Lader ({@code #5435}).
 * Ergebnis im Zielordner: {@code <name>.wasm} und {@code <name>.wasm-runtime.js}.
 */
public final class TeaVmWebBuilder {

    private TeaVmWebBuilder() {
    }

    /** Sammelt die TeaVM-Diagnosen samt Aufrufketten. */
    private record Collector(StringBuilder out) implements TeaVMToolLog {
        @Override
        public void info(String text) {
        }

        @Override
        public void debug(String text) {
        }

        @Override
        public void warning(String text) {
        }

        @Override
        public void error(String text) {
            out.append(text).append('\n');
        }

        @Override
        public void info(String text, Throwable e) {
        }

        @Override
        public void debug(String text, Throwable e) {
        }

        @Override
        public void warning(String text, Throwable e) {
        }

        @Override
        public void error(String text, Throwable e) {
            out.append(text).append(e).append('\n');
        }
    }

    /**
     * Baut das Modul.
     *
     * @param main Klasse mit {@code public static void main(String[])}
     * @param dir  Zielordner, wird angelegt
     * @param name Basisname der Ausgabedateien
     * @return Pfad des {@code .wasm}-Moduls
     * @throws IllegalStateException bei TeaVM-Fehlern (mit allen Diagnosen in der Meldung)
     */
    public static Path build(Class<?> main, Path dir, String name) {
        return build(main.getName(), main.getClassLoader(), dir, name);
    }

    /**
     * Wie {@link #build(Class, Path, String)} für eine erst zur Build-Zeit erzeugte Klasse.
     *
     * @param mainClass Klassenname
     * @param loader    Klassenlader, der sie findet
     * @param dir       Zielordner, wird angelegt
     * @param name      Basisname der Ausgabedateien
     * @return Pfad des {@code .wasm}-Moduls
     * @throws IllegalStateException bei TeaVM-Fehlern
     */
    public static Path build(String mainClass, ClassLoader loader, Path dir, String name) {
        return build(mainClass, loader, dir, name, Set.of(), Set.of());
    }

    /**
     * Wie {@link #build(Class, Path, String)} mit Keep-Regeln ({@code #5469}, {@code #5547}).
     *
     * @param main     Klasse mit {@code public static void main(String[])}
     * @param dir      Zielordner, wird angelegt
     * @param name     Basisname der Ausgabedateien
     * @param reflect  Klassen, deren Felder und Konstruktoren für die Reflexion erhalten bleiben
     * @param preserve Klassen, die ganz erhalten bleiben
     * @return Pfad des {@code .wasm}-Moduls
     * @throws IllegalStateException bei TeaVM-Fehlern
     */
    public static Path build(Class<?> main, Path dir, String name, Set<String> reflect, Set<String> preserve) {
        return build(main.getName(), main.getClassLoader(), dir, name, reflect, preserve);
    }

    /**
     * Wie {@link #build(Class, Path, String, Set, Set)} für eine erst zur Build-Zeit erzeugte Klasse.
     *
     * @param mainClass Klassenname
     * @param loader    Klassenlader, der sie findet
     * @param dir       Zielordner, wird angelegt
     * @param name      Basisname der Ausgabedateien
     * @param reflect   Klassen für die Reflexion
     * @param preserve  ganz zu erhaltende Klassen
     * @return Pfad des {@code .wasm}-Moduls
     * @throws IllegalStateException bei TeaVM-Fehlern
     */
    public static Path build(String mainClass, ClassLoader loader, Path dir, String name, Set<String> reflect,
                             Set<String> preserve) {
        if (reflect.isEmpty()) {
            return compile(mainClass, loader, dir, name, reflect, preserve);
        }
        try {
            Path generated = dir.resolveSibling(dir.getFileName() + "-keep");
            try (URLClassLoader keeping = new URLClassLoader(
                    new URL[] {KeepMain.write(generated, mainClass, reflect)}, loader)) {
                return compile(KeepMain.NAME, keeping, dir, name, reflect, preserve);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Wie {@link #build(String, ClassLoader, Path, String, Set, Set)} mit dem JavaScript-Backend, für WebViews ohne
     * die WASM-Ausnahmebehandlung {@code exnref} (iOS vor 18.4).
     *
     * @param mainClass Klassenname
     * @param loader    Klassenlader, der sie findet
     * @param dir       Zielordner, wird angelegt
     * @param name      Basisname der Ausgabedatei
     * @param reflect   Klassen für die Reflexion
     * @return Pfad der {@code .js}-Datei
     * @throws IllegalStateException bei TeaVM-Fehlern
     */
    public static Path buildJavaScript(String mainClass, ClassLoader loader, Path dir, String name,
                                       Set<String> reflect) {
        try {
            Path generated = dir.resolveSibling(dir.getFileName() + "-keep");
            try (URLClassLoader keeping = new URLClassLoader(
                    new URL[] {KeepMain.write(generated, mainClass, reflect)}, loader)) {
                return compile(KeepMain.NAME, keeping, dir, name, reflect, Set.of(), TeaVMTargetType.JAVASCRIPT);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static Path compile(String mainClass, ClassLoader loader, Path dir, String name, Set<String> reflect,
                                Set<String> preserve) {
        return compile(mainClass, loader, dir, name, reflect, preserve, TeaVMTargetType.WEBASSEMBLY_GC);
    }

    private static Path compile(String mainClass, ClassLoader loader, Path dir, String name, Set<String> reflect,
                                Set<String> preserve, TeaVMTargetType target) {
        try {
            Files.createDirectories(dir);
            TeaVMTool tool = new TeaVMTool();
            tool.setTargetType(target);
            tool.setMainClass(mainClass);
            tool.setTargetDirectory(dir.toFile());
            boolean wasm = target == TeaVMTargetType.WEBASSEMBLY_GC;
            String file = name + (wasm ? ".wasm" : ".js");
            tool.setTargetFileName(file);
            tool.setClassLoader(loader);
            // Nicht verschleiern: TeaVM benennt dann @JSBody-Parameter in Namen um, die mit Variablen im Skript
            // zusammenstoßen.
            tool.setObfuscated(false);
            tool.setOptimizationLevel(TeaVMOptimizationLevel.ADVANCED);
            tool.setIncremental(false);
            tool.setAsyncEnabled(true);
            tool.getProperties().setProperty(KeepReflectionPolicy.PROPERTY, String.join(",", reflect));
            tool.getClassesToPreserve().addAll(preserve);
            tool.generate();
            List<Problem> severe = tool.getProblemProvider().getSevereProblems();
            if (!severe.isEmpty()) {
                StringBuilder message = new StringBuilder("TeaVM-Fehler (" + severe.size() + "):\n");
                TeaVMProblemRenderer.describeProblems(tool.getDependencyInfo().getCallGraph(),
                        tool.getProblemProvider(), new Collector(message));
                throw new IllegalStateException(message.toString());
            }
            if (!wasm) {
                return dir.resolve(file);
            }
            try (InputStream in = TeaVMTool.class.getClassLoader()
                    .getResourceAsStream("org/teavm/backend/wasm/wasm-gc-runtime.js")) {
                if (in == null) {
                    throw new IllegalStateException("wasm-gc-runtime.js fehlt in teavm-core");
                }
                Files.write(dir.resolve(name + ".wasm-runtime.js"), in.readAllBytes());
            }
            return dir.resolve(name + ".wasm");
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        } catch (TeaVMToolException ex) {
            throw new IllegalStateException("TeaVM-Lauf abgebrochen: " + ex.getMessage(), ex);
        }
    }
}
