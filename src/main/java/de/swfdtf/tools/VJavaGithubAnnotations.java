package de.swfdtf.tools;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Wandelt {@link VJavaDiagnostic}-Einträge in GitHub-Actions-Workflow-Befehle um ({@code #5349}).
 *
 * <p>Jede Diagnose wird als Zeile {@code ::error|warning|notice file=…,line=…,col=…,title=…::Nachricht} ausgegeben.
 * GitHub zeigt sie als Inline-Annotation an der angegebenen Zeile eines Pull-Requests an. Die Escape-Regeln folgen
 * der Dokumentation der Workflow-Befehle (Nachricht: {@code %}, CR, LF; Eigenschaften zusätzlich {@code :} und
 * {@code ,}).</p>
 */
public final class VJavaGithubAnnotations {

    private VJavaGithubAnnotations() {
    }

    /**
     * Formatiert eine Diagnose als Workflow-Befehl.
     *
     * @param diagnostic Diagnose mit Datei und Startposition
     * @return eine Zeile ohne Zeilenumbruch
     * @throws NullPointerException wenn {@code diagnostic} {@code null} ist
     */
    public static String annotation(VJavaDiagnostic diagnostic) {
        Objects.requireNonNull(diagnostic, "diagnostic");
        VJavaDiagnostic.Span span = diagnostic.span();
        return "::" + level(diagnostic.severity()) + " file=" + escapeProperty(diagnostic.file())
                + ",line=" + span.startLine()
                + ",col=" + span.startColumn()
                + ",title=" + escapeProperty(diagnostic.ruleId())
                + "::" + escapeData(diagnostic.message());
    }

    /**
     * Formatiert mehrere Diagnosen zeilenweise.
     *
     * @param diagnostics Diagnosen in Ausgabereihenfolge
     * @return Befehle, durch {@code \n} getrennt, ohne abschließenden Zeilenumbruch
     * @throws NullPointerException wenn die Liste oder ein Eintrag {@code null} ist
     */
    public static String annotations(List<VJavaDiagnostic> diagnostics) {
        Objects.requireNonNull(diagnostics, "diagnostics");
        return diagnostics.stream()
                .map(VJavaGithubAnnotations::annotation)
                .collect(Collectors.joining("\n"));
    }

    private static String level(VJavaLinter.Severity severity) {
        return switch (severity) {
            case ERROR -> "error";
            case WARNING -> "warning";
            case INFO -> "notice";
        };
    }

    private static String escapeData(String value) {
        return value.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A");
    }

    private static String escapeProperty(String value) {
        return escapeData(value).replace(":", "%3A").replace(",", "%2C");
    }
}
