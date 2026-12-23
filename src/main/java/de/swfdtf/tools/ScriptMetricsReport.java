package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Code-Metriken eines Skriptprojekts ({@code #5370}): Wörter je Charakter, zyklomatische Komplexität,
 * Label-Größe und Verzweigungsgrad, ausgebbar als HTML.
 *
 * <p>Zählregeln: Ein Wort ist eine durch Leerraum getrennte Zeichenfolge mit mindestens einem Buchstaben oder
 * einer Ziffer, nach Entfernen der <code>{…}</code>-Tags. Gezählt werden Dialog- und Erzählzeilen, nicht
 * Menütexte. Komplexität: {@code 1} plus je {@code if}/{@code elif}, {@code while}, {@code repeat},
 * bedingte Menüauswahl und jede zusätzliche Alternative eines {@code menu}, {@code match} oder {@code random}.
 * Label-Größe: Zahl aller (auch verschachtelter) Anweisungen. Verzweigungsgrad: Zahl verschiedener
 * {@code jump}-/{@code call}-Ziele.</p>
 *
 * @param wordsPerSpeaker Sprecher-ID (Erzähler: {@code narrator}) auf Wortzahl
 * @param labels          Metriken je Label, nach Name sortiert
 */
public record ScriptMetricsReport(Map<String, Integer> wordsPerSpeaker, List<LabelMetrics> labels) {

    /**
     * Metriken eines Labels.
     *
     * @param name       Labelname
     * @param statements Label-Größe in Anweisungen
     * @param words      Dialogwörter im Label
     * @param complexity zyklomatische Komplexität
     * @param outDegree  verschiedene Sprung- und Aufrufziele
     */
    public record LabelMetrics(String name, int statements, int words, int complexity, int outDegree) {
    }

    /** Macht die Sammlungen unveränderlich (Sortierung bleibt erhalten). */
    public ScriptMetricsReport {
        wordsPerSpeaker = Collections.unmodifiableMap(new TreeMap<>(wordsPerSpeaker));
        labels = List.copyOf(labels);
    }

    /**
     * Analysiert ein Projekt.
     *
     * @param project Projekt-AST
     * @return Bericht
     */
    public static ScriptMetricsReport analyze(VJavaAst.ProjectAst project) {
        Objects.requireNonNull(project, "project");
        Map<String, Integer> speakers = new TreeMap<>();
        List<LabelMetrics> result = new ArrayList<>();
        for (VJavaAst.LabelNode label : new TreeMap<>(project.labels()).values()) {
            int[] counts = {0, 0, 1};
            Set<String> targets = new LinkedHashSet<>();
            SayStatements.walk(label.statements(), statement -> {
                counts[0]++;
                if (statement instanceof VJavaAst.SayStatement say) {
                    int words = countWords(say.text());
                    counts[1] += words;
                    String speaker = say.speakerId() == null || say.speakerId().isBlank()
                            ? ScriptWordCountAnalyzer.NARRATOR_SPEAKER_ID : say.speakerId();
                    speakers.merge(speaker, words, Integer::sum);
                } else if (statement instanceof VJavaAst.JumpStatement jump) {
                    targets.add(jump.targetLabel());
                } else if (statement instanceof VJavaAst.CallStatement call) {
                    targets.add(call.targetLabel());
                } else if (statement instanceof VJavaAst.IfStatement branch) {
                    counts[2] += (int) branch.branches().stream().filter(b -> b.conditionExpr() != null).count();
                } else if (statement instanceof VJavaAst.MenuStatement menu) {
                    counts[2] += Math.max(0, menu.choices().size() - 1);
                    for (VJavaAst.MenuChoice choice : menu.choices()) {
                        counts[2] += choice.conditionExpr() != null ? 1 : 0;
                        if (choice.inlineJumpTarget() != null) {
                            targets.add(choice.inlineJumpTarget());
                        }
                    }
                } else if (statement instanceof VJavaAst.MatchStatement match) {
                    counts[2] += Math.max(0, match.cases().size() - 1);
                } else if (statement instanceof VJavaAst.RandomStatement random) {
                    counts[2] += Math.max(0, random.branches().size() - 1);
                } else if (statement instanceof VJavaAst.WhileStatement
                        || statement instanceof VJavaAst.RepeatStatement) {
                    counts[2]++;
                }
            });
            result.add(new LabelMetrics(label.name(), counts[0], counts[1], counts[2], targets.size()));
        }
        return new ScriptMetricsReport(speakers, result);
    }

    private static int countWords(String text) {
        int words = 0;
        for (String token : ScriptWordCountAnalyzer.stripRichTextTags(text == null ? "" : text).split("\\s+")) {
            if (token.codePoints().anyMatch(Character::isLetterOrDigit)) {
                words++;
            }
        }
        return words;
    }

    /**
     * Rendert den Bericht als eigenständige HTML-Seite.
     *
     * @return HTML
     */
    public String toHtml() {
        StringBuilder html = new StringBuilder("<!DOCTYPE html>\n<html lang=\"de\"><head><meta charset=\"utf-8\">"
                + "<title>Skript-Metriken</title><style>body{font:14px -apple-system,sans-serif;margin:2em}"
                + "table{border-collapse:collapse;margin-bottom:2em}td,th{border:1px solid #ccc;padding:4px 10px;"
                + "text-align:left}</style></head><body>\n<h1>Skript-Metriken</h1>\n<h2>Wörter je Charakter</h2>\n"
                + "<table><tr><th>Charakter</th><th>Wörter</th></tr>\n");
        wordsPerSpeaker.forEach((speaker, words) -> html.append("<tr><td>").append(escape(speaker))
                .append("</td><td>").append(words).append("</td></tr>\n"));
        html.append("</table>\n<h2>Labels</h2>\n<table><tr><th>Label</th><th>Anweisungen</th><th>Wörter</th>"
                + "<th>Komplexität</th><th>Verzweigungsgrad</th></tr>\n");
        for (LabelMetrics m : labels) {
            html.append(String.format(Locale.ROOT, "<tr><td>%s</td><td>%d</td><td>%d</td><td>%d</td><td>%d</td></tr>%n",
                    escape(m.name()), m.statements(), m.words(), m.complexity(), m.outDegree()));
        }
        return html.append("</table>\n</body></html>\n").toString();
    }

    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
