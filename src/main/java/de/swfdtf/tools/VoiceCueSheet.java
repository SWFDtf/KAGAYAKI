package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Aufnahmebogen für Synchronstudios ({@code #1325}) als CSV und JSON, chronologisch oder nach Sprecher.
 *
 * <p>Die Voice-Datei einer {@code say}-Zeile ist die der unmittelbar vorausgehenden {@code voice}-Anweisung
 * desselben Blocks. Fehlt die Anweisung oder die Datei, trägt die Zeile den Status {@code MISSING}. Das
 * Zielzeitfenster wird aus der Textlänge geschätzt ({@value #CHARS_PER_SECOND} Zeichen je Sekunde).
 * Emotionstags sind die Rich-Text-Tags der Zeile. PDF wird nicht erzeugt.</p>
 */
public final class VoiceCueSheet {

    /** Geschätzte Sprechgeschwindigkeit. */
    public static final int CHARS_PER_SECOND = 14;

    private static final Pattern TAG = Pattern.compile("\\{([a-zA-Z_]+)[^}]*\\}");

    /** Sortierung. */
    public enum Order {
        /** Reihenfolge im Skript. */
        CHRONOLOGICAL,
        /** Nach Sprecher gruppiert, innerhalb chronologisch. */
        BY_SPEAKER
    }

    /**
     * Eine Zeile des Bogens.
     *
     * @param id            stabile Zeilen-ID wie in {@link VoiceScriptExporter}
     * @param speaker       Sprecher
     * @param text          Text ohne Tags
     * @param emotions      Tags der Zeile, mit Leerzeichen getrennt
     * @param context       vorhergehende Zeile oder leer
     * @param targetSeconds geschätztes Zeitfenster
     * @param voiceFile     Pfad der Voice-Datei oder leer
     * @param status        {@code OK} oder {@code MISSING}
     * @param location      Quelldatei:Zeile
     */
    public record Cue(String id, String speaker, String text, String emotions, String context,
                      double targetSeconds, String voiceFile, String status, String location) {
    }

    private VoiceCueSheet() {
    }

    /**
     * Erzeugt die Zeilen des Bogens.
     *
     * @param project Projekt-AST
     * @param order   Sortierung
     * @return Zeilen
     */
    public static List<Cue> cues(VJavaAst.ProjectAst project, Order order) {
        Objects.requireNonNull(project, "project");
        Objects.requireNonNull(order, "order");
        List<String[]> says = new ArrayList<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            String[] pending = {""};
            SayStatements.walk(label.statements(), statement -> {
                if (statement instanceof VJavaAst.VoiceStatement voice) {
                    pending[0] = voice.assetPath();
                } else if (statement instanceof VJavaAst.SayStatement say) {
                    says.add(new String[] {pending[0], say.text()});
                    pending[0] = "";
                }
            });
        }
        List<VoiceScriptExporter.VoiceLine> lines = VoiceScriptExporter.collect(project);
        List<Cue> cues = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            VoiceScriptExporter.VoiceLine line = lines.get(i);
            String file = says.get(i)[0];
            List<String> tags = new ArrayList<>();
            Matcher matcher = TAG.matcher(says.get(i)[1]);
            while (matcher.find()) {
                tags.add(matcher.group(1));
            }
            double seconds = Math.max(1.0, Math.round(line.text().length() * 10.0 / CHARS_PER_SECOND) / 10.0);
            cues.add(new Cue(line.id(), line.speaker(), line.text(), String.join(" ", tags), line.context(),
                    seconds, file, exists(project.projectRoot(), file) ? "OK" : "MISSING", line.location()));
        }
        if (order == Order.BY_SPEAKER) {
            cues.sort(Comparator.comparing(Cue::speaker));
        }
        return List.copyOf(cues);
    }

    private static boolean exists(Path root, String file) {
        return !file.isBlank() && Files.isRegularFile(root.resolve(file));
    }

    /**
     * Rendert CSV (RFC 4180; Formelanfänge werden entschärft).
     *
     * @param cues Zeilen
     * @return CSV-Text
     */
    public static String toCsv(List<Cue> cues) {
        StringBuilder csv = new StringBuilder(
                "id,speaker,text,emotions,context,target_seconds,voice_file,status,location\r\n");
        for (Cue cue : cues) {
            csv.append(String.join(",", quote(cue.id()), quote(cue.speaker()), quote(cue.text()),
                    quote(cue.emotions()), quote(cue.context()),
                    String.format(Locale.ROOT, "%.1f", cue.targetSeconds()), quote(cue.voiceFile()),
                    cue.status(), quote(cue.location()))).append("\r\n");
        }
        return csv.toString();
    }

    private static String quote(String value) {
        String safe = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        return '"' + safe.replace("\"", "\"\"") + '"';
    }

    /**
     * Rendert JSON.
     *
     * @param cues Zeilen
     * @return JSON-Array
     */
    public static String toJson(List<Cue> cues) {
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(cues);
    }

    /**
     * Schreibt {@code voice-cues.csv} und {@code voice-cues.json}.
     *
     * @param project Projekt-AST
     * @param order   Sortierung
     * @param target  Zielordner
     * @throws IOException bei Schreibfehlern
     */
    public static void export(VJavaAst.ProjectAst project, Order order, Path target) throws IOException {
        List<Cue> cues = cues(project, order);
        Files.createDirectories(target);
        Files.writeString(target.resolve("voice-cues.csv"), toCsv(cues), StandardCharsets.UTF_8);
        Files.writeString(target.resolve("voice-cues.json"), toJson(cues), StandardCharsets.UTF_8);
    }
}
