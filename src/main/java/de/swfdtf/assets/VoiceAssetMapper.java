package de.swfdtf.assets;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ordnet Voice-Dateien wie {@code ch01_0042_aya.ogg} per konfigurierbarem Namensmuster automatisch Dialogzeilen
 * und Sprechern zu ({@code #5670}).
 *
 * <p>Platzhalter im Muster: {@code {chapter}}, {@code {line}} und {@code {speaker}}. Alle übrigen Zeichen werden
 * als Literale behandelt und sicher für den regulären Ausdruck maskiert. Dateiverzeichnis und Dateiendung werden
 * vor dem Abgleich entfernt.</p>
 */
public final class VoiceAssetMapper {

    /** Standardmuster für {@code ch01_0042_aya.ogg}. */
    public static final String DEFAULT_PATTERN = "{chapter}_{line}_{speaker}";

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(chapter|line|speaker)\\}");

    /**
     * Referenz auf eine Dialogzeile im Skript.
     *
     * @param chapter Kapitelkennung (z. B. {@code ch01})
     * @param lineId Zeilenkennung (z. B. {@code 0042} oder {@code 42})
     * @param speaker Sprecherkennung (z. B. {@code aya})
     * @param lineKey eindeutiger Dialogzeilenschlüssel
     */
    public record DialogueLineRef(String chapter, String lineId, String speaker, String lineKey) {

        /**
         * Prüft Pflichtfelder.
         *
         * @param chapter Kapitel
         * @param lineId Zeilenkennung
         * @param speaker Sprecher
         * @param lineKey Zeilenschlüssel
         */
        public DialogueLineRef {
            Objects.requireNonNull(chapter, "chapter");
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(speaker, "speaker");
            Objects.requireNonNull(lineKey, "lineKey");
        }
    }

    /**
     * Aus einem Dateinamen extrahierte Voice-Information.
     *
     * @param filePath ursprünglicher Dateipfad
     * @param chapter Kapitel
     * @param lineId Zeilenkennung
     * @param speaker Sprecher
     */
    public record ParsedVoiceFile(String filePath, String chapter, String lineId, String speaker) {
    }

    /**
     * Verknüpfung zwischen Voice-Datei und Dialogzeile.
     *
     * @param filePath Voice-Dateipfad
     * @param line zugeordnete Dialogzeile
     * @param speaker extrahierter Sprechername
     */
    public record VoiceAssignment(String filePath, DialogueLineRef line, String speaker) {
    }

    /**
     * Ergebnis eines Zuordnungslaufs.
     *
     * @param assignments erfolgreiche Verknüpfungen
     * @param unmatchedFiles Dateien ohne passende Dialogzeile
     * @param unmatchedLines Dialogzeilen ohne passende Voice-Datei
     */
    public record MappingReport(
            List<VoiceAssignment> assignments,
            List<String> unmatchedFiles,
            List<DialogueLineRef> unmatchedLines
    ) {

        /**
         * Kopiert alle Listen unveränderlich.
         *
         * @param assignments Verknüpfungen
         * @param unmatchedFiles nicht zugeordnete Dateien
         * @param unmatchedLines nicht zugeordnete Zeilen
         */
        public MappingReport {
            assignments = List.copyOf(Objects.requireNonNull(assignments, "assignments"));
            unmatchedFiles = List.copyOf(Objects.requireNonNull(unmatchedFiles, "unmatchedFiles"));
            unmatchedLines = List.copyOf(Objects.requireNonNull(unmatchedLines, "unmatchedLines"));
        }

        /**
         * Liefert die Zuordnung nach Dialogzeilenschlüssel.
         *
         * @return unveränderliche Map (lineKey → Dateipfad)
         */
        public Map<String, String> byLineKey() {
            Map<String, String> map = new LinkedHashMap<>();
            for (VoiceAssignment assignment : assignments) {
                map.put(assignment.line().lineKey(), assignment.filePath());
            }
            return Collections.unmodifiableMap(map);
        }
    }

    private final Pattern compiledPattern;
    private final boolean normalizeLeadingZeros;

    /**
     * Erzeugt einen Mapper mit dem Standardmuster {@value #DEFAULT_PATTERN} und führender-Null-Normalisierung.
     */
    public VoiceAssetMapper() {
        this(DEFAULT_PATTERN, true);
    }

    /**
     * Erzeugt einen Mapper mit konfigurierbarem Muster.
     *
     * @param pattern Muster mit {@code {chapter}}, {@code {line}}, {@code {speaker}}
     * @param normalizeLeadingZeros bei {@code true} entsprechen {@code 0042} und {@code 42} derselben Zeile
     * @throws IllegalArgumentException wenn das Muster keinen gültigen Platzhalter enthält
     */
    public VoiceAssetMapper(String pattern, boolean normalizeLeadingZeros) {
        Objects.requireNonNull(pattern, "pattern");
        this.compiledPattern = compilePattern(pattern);
        this.normalizeLeadingZeros = normalizeLeadingZeros;
    }

    /**
     * Parst einen einzelnen Dateipfad gegen das konfigurierte Muster.
     *
     * @param filePath Pfad (z. B. {@code assets/voice/ch01_0042_aya.ogg})
     * @return extrahierte Felder oder leer, wenn der Name nicht zum Muster passt
     */
    public Optional<ParsedVoiceFile> parseFileName(String filePath) {
        Objects.requireNonNull(filePath, "filePath");
        String baseName = stripDirAndExtension(filePath);
        Matcher matcher = compiledPattern.matcher(baseName);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String chapter = matcher.group("chapter");
        String line = matcher.group("line");
        String speaker = matcher.group("speaker");
        return Optional.of(new ParsedVoiceFile(filePath, chapter, line, speaker));
    }

    /**
     * Verknüpft eine Menge von Voice-Dateipfaden mit Dialogzeilen.
     *
     * @param filePaths Voice-Dateipfade
     * @param lines Dialogzeilen
     * @return Zuordnungsbericht
     */
    public MappingReport map(Collection<String> filePaths, Collection<DialogueLineRef> lines) {
        Objects.requireNonNull(filePaths, "filePaths");
        Objects.requireNonNull(lines, "lines");
        Map<String, DialogueLineRef> index = new HashMap<>();
        for (DialogueLineRef line : lines) {
            index.put(lookupKey(line.chapter(), line.lineId(), line.speaker()), line);
        }
        List<VoiceAssignment> assignments = new ArrayList<>();
        List<String> unmatchedFiles = new ArrayList<>();
        Set<String> matchedKeys = new HashSet<>();
        for (String path : filePaths) {
            Optional<ParsedVoiceFile> parsed = parseFileName(path);
            if (parsed.isEmpty()) {
                unmatchedFiles.add(path);
                continue;
            }
            ParsedVoiceFile p = parsed.get();
            String key = lookupKey(p.chapter(), p.lineId(), p.speaker());
            DialogueLineRef line = index.get(key);
            if (line == null) {
                unmatchedFiles.add(path);
            } else {
                assignments.add(new VoiceAssignment(path, line, p.speaker()));
                matchedKeys.add(key);
            }
        }
        List<DialogueLineRef> unmatchedLines = new ArrayList<>();
        for (DialogueLineRef line : lines) {
            if (!matchedKeys.contains(lookupKey(line.chapter(), line.lineId(), line.speaker()))) {
                unmatchedLines.add(line);
            }
        }
        return new MappingReport(assignments, unmatchedFiles, unmatchedLines);
    }

    private String lookupKey(String chapter, String lineId, String speaker) {
        String normLine = normalizeLeadingZeros ? stripLeadingZeros(lineId) : lineId;
        return chapter.toLowerCase(Locale.ROOT) + "|" + normLine.toLowerCase(Locale.ROOT)
                + "|" + speaker.toLowerCase(Locale.ROOT);
    }

    private static String stripLeadingZeros(String value) {
        String trimmed = value.trim();
        if (trimmed.isEmpty() || !trimmed.chars().allMatch(Character::isDigit)) {
            return trimmed;
        }
        int i = 0;
        while (i < trimmed.length() - 1 && trimmed.charAt(i) == '0') {
            i++;
        }
        return trimmed.substring(i);
    }

    private static String stripDirAndExtension(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String name = slash >= 0 ? path.substring(slash + 1) : path;
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static Pattern compilePattern(String pattern) {
        StringBuilder regex = new StringBuilder("^");
        Matcher matcher = PLACEHOLDER.matcher(pattern);
        int last = 0;
        boolean hasChapter = false;
        boolean hasLine = false;
        boolean hasSpeaker = false;
        while (matcher.find()) {
            regex.append(Pattern.quote(pattern.substring(last, matcher.start())));
            String name = matcher.group(1);
            switch (name) {
                case "chapter" -> {
                    hasChapter = true;
                    regex.append("(?<chapter>[^/\\\\_.-]+)");
                }
                case "line" -> {
                    hasLine = true;
                    regex.append("(?<line>[0-9]+)");
                }
                case "speaker" -> {
                    hasSpeaker = true;
                    regex.append("(?<speaker>[^/\\\\.]+)");
                }
                default -> { }
            }
            last = matcher.end();
        }
        regex.append(Pattern.quote(pattern.substring(last))).append('$');
        if (!hasChapter || !hasLine || !hasSpeaker) {
            throw new IllegalArgumentException(
                    "Muster muss {chapter}, {line} und {speaker} enthalten: " + pattern);
        }
        return Pattern.compile(regex.toString());
    }
}
