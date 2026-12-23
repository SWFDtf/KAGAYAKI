package de.swfdtf.tools;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Prüft vor dem Anwenden eines Patches, ob nahtloser Hot-Swap möglich ist oder ein Soft-Reset nötig wird
 * ({@code #1297}).
 */
public final class HotSwapCompatibilityCheck {

    /**
     * Ergebnis der Prüfung.
     *
     * @param warnings Gründe für einen Soft-Reset; leer = nahtlos
     */
    public record Report(List<String> warnings) {
        /**
         * Ob der Patch nahtlos angewendet werden kann.
         *
         * @return {@code true} ohne Warnungen
         */
        public boolean seamless() {
            return warnings.isEmpty();
        }
    }

    /** Erzeugt die Prüfung. */
    public HotSwapCompatibilityCheck() {
    }

    /**
     * Vergleicht zwei Stände.
     *
     * @param oldProject   laufender AST
     * @param newProject   neuer AST
     * @param activeLabels Labels im Callstack einschließlich des aktuellen
     * @return Bericht
     */
    public Report check(VJavaAst.ProjectAst oldProject, VJavaAst.ProjectAst newProject, Set<String> activeLabels) {
        List<String> warnings = new ArrayList<>();
        for (String label : activeLabels) {
            if (oldProject.labels().containsKey(label) && !newProject.labels().containsKey(label)) {
                warnings.add("Soft-Reset nötig: Label '" + label
                        + "' liegt im Callstack und wurde gelöscht oder umbenannt.");
            }
        }
        Map<String, String> before = types(oldProject);
        types(newProject).forEach((name, type) -> {
            String old = before.get(name);
            if (old != null && !old.equals(type)) {
                warnings.add("Soft-Reset nötig: Variable '" + name + "' wechselt den Typ von " + old
                        + " nach " + type + ".");
            }
        });
        return new Report(List.copyOf(warnings));
    }

    /**
     * Wendet den Patch nur an, wenn er nahtlos möglich ist; sonst bleibt die Sitzung unverändert.
     *
     * @param session    laufende Sitzung
     * @param running    AST, den die Sitzung ausführt
     * @param newProject neuer AST
     * @return Bericht mit Hinweisen
     */
    public Report applyIfSafe(ScriptSession session, VJavaAst.ProjectAst running, VJavaAst.ProjectAst newProject) {
        ScriptRuntime runtime = session.getRuntime();
        Set<String> active = new LinkedHashSet<>();
        if (runtime.getCurrentLabel() != null) {
            active.add(runtime.getCurrentLabel());
        }
        runtime.snapshotExecution().callStack().forEach(frame -> active.add(frame.labelName()));
        Report report = check(running, newProject, active);
        if (report.seamless()) {
            session.hotSwapProject(newProject);
        }
        return report;
    }

    private static Map<String, String> types(VJavaAst.ProjectAst project) {
        Map<String, String> types = new LinkedHashMap<>();
        for (VJavaAst.SetVarStatement var : project.defaultVariables()) {
            String value = var.expression().strip();
            String type = value.startsWith("\"") || value.startsWith("'") ? "Text"
                    : value.matches("(?i)true|false") ? "Wahrheitswert"
                    : value.matches("-?\\d+(\\.\\d+)?") ? "Zahl"
                    : value.startsWith("[") ? "Liste" : value.startsWith("{") ? "Map" : null;
            if (type != null) {
                types.put(var.varName(), type);
            }
        }
        return types;
    }
}
