package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Callstack der {@code call}/{@code return}-Frames samt Variablenstand je Scope ({@code #1265}). */
public final class ScriptStackInspector {

    /**
     * Ein Frame.
     *
     * @param label          Label
     * @param statementIndex aktive Anweisung; bei älteren Frames die Rücksprungstelle
     * @param sourceFile     Skriptdatei für die Editor-Hervorhebung
     * @param line           hervorzuhebende Zeile (bei älteren Frames die {@code call}-Zeile)
     * @param variables      Variablenstand aus Sicht dieses Scopes
     */
    public record Frame(String label, int statementIndex, String sourceFile, int line,
            Map<String, Object> variables) {
    }

    private ScriptStackInspector() {
    }

    /**
     * Baut den Stack, äußerster Frame zuerst.
     *
     * @param runtime angehaltene Laufzeit
     * @return Frames
     */
    public static List<Frame> frames(ScriptRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime");
        List<ScriptRuntime.StackFrame> calls = runtime.snapshotExecution().callStack().stream()
                .filter(ScriptRuntime.StackFrame::isCallBoundary).toList();
        ScriptRuntime.DebugState debug = runtime.captureDebugState();
        Map<String, Object> scope = new LinkedHashMap<>(runtime.getStateStore().snapshotMap());
        List<Frame> frames = new ArrayList<>();
        for (int depth = calls.size(); depth >= 0; depth--) {
            boolean top = depth == calls.size();
            String label = top ? runtime.getCurrentLabel() : calls.get(depth).labelName();
            int index = top ? runtime.getStatementIndex() : calls.get(depth).statementIndex();
            List<VJavaAst.Statement> block = !top ? calls.get(depth).statements()
                    : label != null && runtime.getProjectAst().labels().containsKey(label)
                            ? runtime.getProjectAst().labels().get(label).statements() : List.of();
            int shown = top ? index : index - 1;
            VJavaAst.Statement stmt = shown >= 0 && shown < block.size() ? block.get(shown) : null;
            frames.add(new Frame(label, index, sourceFile(stmt), line(stmt),
                    Collections.unmodifiableMap(new LinkedHashMap<>(scope))));
            // Zum aufrufenden Scope zurück: von diesem Frame überdeckte Variablen wiederherstellen.
            debug.addedLocals().getOrDefault(depth, java.util.Set.of()).forEach(scope::remove);
            scope.putAll(debug.previousLocals().getOrDefault(depth, Map.of()));
        }
        Collections.reverse(frames);
        return frames;
    }

    private static String sourceFile(VJavaAst.Statement stmt) {
        return stmt == null ? "" : stmt.sourceFile();
    }

    private static int line(VJavaAst.Statement stmt) {
        return stmt == null ? 0 : stmt.lineNumber();
    }
}
