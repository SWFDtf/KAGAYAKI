package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Drehbuch-Export für Sprecher ({@code #5371}): jede Dialogzeile genau einmal, je Charakter, mit Kontext.
 *
 * <p>Die Zeilen-ID hängt nur von Label, Sprecher, Text und der Nummer gleicher Zeilen im Label ab. Das
 * Einfügen oder Verschieben anderer Zeilen ändert sie nicht; eine Textänderung ergibt bewusst eine neue ID
 * (die Aufnahme ist dann veraltet).</p>
 */
public final class VoiceScriptExporter {

    /**
     * Eine zu sprechende Zeile.
     *
     * @param id       stabile Zeilen-ID
     * @param speaker  Anzeigename des Charakters
     * @param text     Dialogtext ohne Tags
     * @param context  vorhergehende Zeile im Label oder leer
     * @param label    Labelname
     * @param location Quelldatei:Zeile
     */
    public record VoiceLine(String id, String speaker, String text, String context, String label, String location) {
    }

    private static final double CHARS_PER_SECOND = 14;
    private static final String HEAD = "<!DOCTYPE html>\n<html lang=\"de\"><head><meta charset=\"utf-8\">"
            + "<title>Sprecher-Drehbuch</title><style>body{font:12pt Georgia,serif;margin:2em}"
            + "section{break-before:page}section:first-of-type{break-before:auto}article{break-inside:avoid;"
            + "margin:0 0 1em}small,.context{color:#666}</style></head><body>\n";

    private VoiceScriptExporter() {
    }

    /**
     * Sammelt alle Dialogzeilen des Projekts in Label- und Quellreihenfolge.
     *
     * @param project Projekt-AST
     * @return Zeilen
     */
    public static List<VoiceLine> collect(VJavaAst.ProjectAst project) {
        Objects.requireNonNull(project, "project");
        List<VoiceLine> lines = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            Map<String, Integer> seen = new HashMap<>();
            String[] previous = {""};
            SayStatements.walk(label.statements(), statement -> {
                if (!(statement instanceof VJavaAst.SayStatement say)) {
                    return;
                }
                boolean narrator = say.speakerId() == null || say.speakerId().isBlank();
                String speakerId = narrator ? ScriptWordCountAnalyzer.NARRATOR_SPEAKER_ID : say.speakerId();
                VJavaAst.CharacterDef character = project.characters().get(speakerId);
                String name = narrator ? "Erzähler" : character != null ? character.displayName() : speakerId;
                String key = label.name() + '\u0000' + speakerId + '\u0000' + say.text();
                int occurrence = seen.merge(key, 1, Integer::sum);
                String text = ScriptWordCountAnalyzer.stripRichTextTags(say.text());
                lines.add(new VoiceLine(speakerId + "_" + hash(key + '\u0000' + occurrence), name, text,
                        previous[0], label.name(), say.sourceFile() + ":" + say.lineNumber()));
                previous[0] = name + ": " + text;
            });
        }
        return List.copyOf(lines);
    }

    /**
     * Rendert das druckbare Drehbuch (HTML, je Charakter eine Seite).
     *
     * @param project Projekt-AST
     * @return HTML
     */
    public static String toHtml(VJavaAst.ProjectAst project) {
        Map<String, List<VoiceLine>> bySpeaker = new TreeMap<>();
        for (VoiceLine line : collect(project)) {
            bySpeaker.computeIfAbsent(line.speaker(), key -> new ArrayList<>()).add(line);
        }
        StringBuilder html = new StringBuilder(HEAD);
        new LinkedHashMap<>(bySpeaker).forEach((speaker, lines) -> {
            html.append("<section><h1>").append(ScriptMetricsReport.escape(speaker)).append("</h1>\n");
            for (VoiceLine line : lines) {
                html.append("<article data-id=\"").append(ScriptMetricsReport.escape(line.id()))
                        .append("\"><small>").append(ScriptMetricsReport.escape(line.id() + " · " + line.label()
                                + " · " + line.location())).append("</small>");
                if (!line.context().isEmpty()) {
                    html.append("<div class=\"context\">").append(ScriptMetricsReport.escape(line.context()))
                            .append("</div>");
                }
                html.append("<div>").append(ScriptMetricsReport.escape(line.text())).append("</div></article>\n");
            }
            html.append("</section>\n");
        });
        return html.append("</body></html>\n").toString();
    }

    /**
     * Druckfertiges Aufnahmeskript für das Tonstudio ({@code #2744}): je Charakter und Aufnahmesitzung eine Seite
     * mit Dateiname, Regieanweisung, Satz davor und danach und Ziel-Dauer.
     *
     * @param project Projekt-AST
     * @param linesPerSession Zeilen je Sitzung
     * @return HTML
     */
    public static String toRecordingHtml(VJavaAst.ProjectAst project, int linesPerSession) {
        if (linesPerSession <= 0) {
            throw new IllegalArgumentException("linesPerSession muss positiv sein");
        }
        List<VoiceLine> lines = collect(project);
        Map<String, List<String>> audio = LocDeltaPackager.audio(project);
        Map<String, String> emotions = emotions(project);
        Map<String, List<Integer>> bySpeaker = new TreeMap<>();
        for (int i = 0; i < lines.size(); i++) {
            bySpeaker.computeIfAbsent(lines.get(i).speaker(), key -> new ArrayList<>()).add(i);
        }
        StringBuilder html = new StringBuilder(HEAD.replace("Sprecher-Drehbuch", "Aufnahmeskript"));
        bySpeaker.forEach((speaker, indices) -> {
            for (int start = 0; start < indices.size(); start += linesPerSession) {
                html.append("<section><h1>").append(ScriptMetricsReport.escape(speaker)).append(" · Sitzung ")
                        .append(start / linesPerSession + 1).append("</h1>\n");
                for (int index : indices.subList(start, Math.min(indices.size(), start + linesPerSession))) {
                    VoiceLine line = lines.get(index);
                    List<String> takes = audio.getOrDefault(line.location(), List.of());
                    String file = takes.isEmpty() ? line.id() + ".ogg" : takes.get(takes.size() - 1);
                    String next = index + 1 < lines.size() && lines.get(index + 1).label().equals(line.label())
                            ? lines.get(index + 1).speaker() + ": " + lines.get(index + 1).text() : "";
                    html.append("<article><small>").append(ScriptMetricsReport.escape(file)).append(" · ")
                            .append(String.format(Locale.ROOT, "%.1f s",
                                    Math.max(1, line.text().length() / CHARS_PER_SECOND)))
                            .append(" · ").append(ScriptMetricsReport.escape(
                                    emotions.getOrDefault(line.location(), "neutral")))
                            .append("</small><div class=\"context\">")
                            .append(ScriptMetricsReport.escape(line.context()))
                            .append("</div><div>").append(ScriptMetricsReport.escape(line.text()))
                            .append("</div><div class=\"context\">").append(ScriptMetricsReport.escape(next))
                            .append("</div></article>\n");
                }
                html.append("</section>\n");
            }
        });
        return html.append("</body></html>\n").toString();
    }

    /** Je Dialogzeile die Attribute des letzten {@code show} ihres Sprechers im selben Label. */
    private static Map<String, String> emotions(VJavaAst.ProjectAst project) {
        Map<String, String> result = new HashMap<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            Map<String, String> shown = new HashMap<>();
            SayStatements.walk(label.statements(), statement -> {
                if (statement instanceof VJavaAst.ShowStatement show && !show.attributes().isEmpty()) {
                    shown.put(show.tag(), String.join(" ", show.attributes()));
                } else if (statement instanceof VJavaAst.SayStatement say && say.speakerId() != null
                        && shown.containsKey(say.speakerId())) {
                    result.put(say.sourceFile() + ":" + say.lineNumber(), shown.get(say.speakerId()));
                }
            });
        }
        return result;
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 6);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 fehlt", ex);
        }
    }
}
