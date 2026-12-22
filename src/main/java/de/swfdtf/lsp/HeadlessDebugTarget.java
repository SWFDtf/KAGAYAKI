package de.swfdtf.lsp;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * {@link DebugTarget} mit eigener Laufzeit auf einem Einzel-Thread, ohne Fenster und GPU ({@code #5279}).
 *
 * <p>Das Ziel liest ein vJava-Projekt, legt eine {@link ScriptRuntime} an und treibt sie so, wie es ein Spieler
 * täte: Dialoge werden weitergeschaltet, Menüs wählen die erste mögliche Option, Eingaben liefern „Player“.</p>
 */
public final class HeadlessDebugTarget implements DebugTarget {

    private final ScriptRuntime runtime;
    private final ScriptDebugger debugger = new ScriptDebugger();
    private final VJavaAst.ProjectAst project;
    private final ExecutorService thread = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "vjava-debug-runtime");
        t.setDaemon(true);
        return t;
    });

    /**
     * Öffnet das Projekt im Verzeichnis.
     *
     * @param projectRoot Projektverzeichnis mit den {@code .vjava}-Dateien
     */
    public HeadlessDebugTarget(Path projectRoot) {
        this.project = ProjectScanner.scan(projectRoot);
        this.runtime = new ScriptRuntime(project);
        this.debugger.attach(runtime);
    }

    @Override
    public ScriptRuntime runtime() {
        return runtime;
    }

    @Override
    public ScriptDebugger debugger() {
        return debugger;
    }

    /**
     * Liefert den Projektbaum.
     *
     * @return gelesenes Projekt
     */
    VJavaAst.ProjectAst project() {
        return project;
    }

    @Override
    public void execute(Runnable task) {
        try {
            thread.submit(task).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(e.getCause());
        }
    }

    @Override
    public boolean autoAdvance() {
        return true;
    }

    @Override
    public void startScript(String entryLabel) {
        execute(() -> {
            if (entryLabel == null || entryLabel.isBlank()) {
                runtime.start();
            } else {
                runtime.start(entryLabel);
            }
        });
    }

    @Override
    public void close() {
        thread.shutdownNow();
    }
}
