package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * {@code #2729}: meldet Anrede, die nicht zur Höflichkeitsstufe des Sprechers passt. Die Stufe steht in der
 * Konfiguration als {@code register_<sprecher> = "formal"} oder {@code "informal"}.
 */
public final class RegisterQaCheck {

    // "Sie"/"Ihnen" nur mitten im Satz: am Satzanfang kann es auch "sie" (Plural, weiblich) sein.
    private static final Pattern INFORMAL = Pattern.compile(
            "(?iU)\\b(du|dir|dich|dein|deine|deinem|deinen|deiner|deines)\\b");
    private static final Pattern FORMAL = Pattern.compile(
            "(?U)(?<=[\\p{Ll},;] )(Sie|Ihnen|Ihr|Ihre|Ihrem|Ihren|Ihrer|Ihres)\\b");

    private RegisterQaCheck() {
    }

    /**
     * Prüft die deutschen Übersetzungen eines Projekts.
     *
     * @param project  Projekt
     * @param language Name des {@code translate}-Blocks
     * @return Befunde {@code LQA_REGISTER_MISMATCH}
     */
    public static List<QaFinding> check(VJavaAst.ProjectAst project, String language) {
        Map<String, String> speakers = new HashMap<>();
        project.labels().values().forEach(label -> walk(label.statements(), speakers));
        List<QaFinding> findings = new ArrayList<>();
        project.translations().stream().filter(b -> b.language().equals(language))
                .flatMap(b -> b.entries().stream()).forEach(entry -> {
                    String speaker = speakers.get(entry.originalText());
                    String register = speaker == null ? null : project.configValues().get("register_" + speaker);
                    String text = entry.translatedText();
                    if (register == null || text == null) {
                        return;
                    }
                    Pattern wrong = register.contains("informal") ? FORMAL : INFORMAL;
                    var match = wrong.matcher(text);
                    if (match.find()) {
                        findings.add(new QaFinding("LQA_REGISTER_MISMATCH", VJavaLinter.Severity.WARNING,
                                speaker + ": \"" + match.group() + "\" in \"" + text + "\""));
                    }
                });
        return findings;
    }

    private static void walk(List<VJavaAst.Statement> statements, Map<String, String> speakers) {
        for (VJavaAst.Statement stmt : statements) {
            if (stmt instanceof VJavaAst.SayStatement say && say.speakerId() != null) {
                speakers.put(say.text(), say.speakerId());
            }
            VJavaLinter.childStatementLists(stmt).forEach(child -> walk(child, speakers));
        }
    }
}
