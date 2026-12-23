package de.swfdtf.tools;

import com.google.gson.JsonParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Twine-Import ({@code #5374}): Twee-3-Quelltext oder veröffentlichtes Twine-2-HTML, Passagen als Labels.
 *
 * <p>Die Links einer Passage ({@code [[Ziel]]}, {@code [[Text|Ziel]]}, {@code [[Text->Ziel]]},
 * {@code [[Ziel<-Text]]}) werden zu einem {@code menu} am Passagenende, je Auswahl ein {@code jump}. Links auf
 * fehlende Passagen erhalten ein Platzhalter-Label. Makros der Story-Formate werden nicht ausgeführt, sondern
 * als Kommentar bewahrt und gemeldet.</p>
 */
public final class TwineImporter {

    private static final Pattern HTML_PASSAGE = Pattern.compile(
            "<tw-passagedata\\b([^>]*)>(.*?)</tw-passagedata>", Pattern.DOTALL);
    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
    private static final Pattern LINK = Pattern.compile("\\[\\[(.*?)(?:\\]\\[[^\\]]*)?\\]\\]");
    private static final Pattern MACRO = Pattern.compile("<<.*?>>|\\([\\w-]+:[^()]*(?:\\([^()]*\\))?[^()]*\\)");
    private static final Pattern ENTITY = Pattern.compile("&(amp|lt|gt|quot|#39|#x27);");

    /**
     * Importergebnis.
     *
     * @param vjava    erzeugtes Skript
     * @param labels   Passagenname auf Labelname
     * @param warnings nicht übernommene Konstrukte
     */
    public record Result(String vjava, Map<String, String> labels, List<String> warnings) {
        /** Kopiert die Sammlungen. */
        public Result {
            labels = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(labels));
            warnings = List.copyOf(warnings);
        }

        /**
         * Schreibt ein lauffähiges Projekt.
         *
         * @param target Projektverzeichnis
         * @param title  Titel
         */
        public void writeTo(Path target, String title) {
            ImportSupport.writeProject(target, title, Map.of("main.vjava", vjava));
        }
    }

    private record Passage(String name, String tags, String body) {
    }

    private record Link(String text, String target) {
    }

    private TwineImporter() {
    }

    /**
     * Importiert Twee oder Twine-HTML (Erkennung an {@code <tw-passagedata}).
     *
     * @param source Dateiinhalt
     * @return Ergebnis
     * @throws IllegalArgumentException wenn keine Passage gefunden wird
     */
    public static Result importStory(String source) {
        String text = Objects.requireNonNull(source, "source").replace("\r\n", "\n").replace("\uFEFF", "");
        List<Passage> all = new ArrayList<>();
        String start = text.contains("<tw-passagedata") ? readHtml(text, all) : readTwee(text, all);
        List<Passage> passages = all.stream().filter(p -> !p.name().equals("StoryTitle")
                && !p.name().equals("StoryData") && !p.tags().matches("(?s).*\\b(script|stylesheet)\\b.*")).toList();
        if (passages.isEmpty()) {
            throw new IllegalArgumentException("Keine Twine-Passagen gefunden");
        }
        String entry = start;
        if (passages.stream().noneMatch(p -> p.name().equals(entry))) {
            start = passages.stream().anyMatch(p -> p.name().equals("Start")) ? "Start" : passages.get(0).name();
        }
        return emit(passages, start);
    }

    private static String readTwee(String text, List<Passage> out) {
        String start = "Start";
        String name = null;
        String tags = "";
        StringBuilder body = new StringBuilder();
        for (String line : (text + "\n:: \n").split("\n", -1)) {
            if (!line.startsWith("::")) {
                body.append(line.startsWith("\\::") ? line.substring(1) : line).append('\n');
                continue;
            }
            if (name != null) {
                out.add(new Passage(name, tags, body.toString()));
                if (name.equals("StoryData")) {
                    var json = JsonParser.parseString(body.toString()).getAsJsonObject();
                    start = json.has("start") ? json.get("start").getAsString() : start;
                }
            }
            body.setLength(0);
            String header = line.substring(2).replaceAll("\\s*\\{.*}\\s*$", "").strip();
            Matcher tagged = Pattern.compile("^(.*?)(?<!\\\\)\\[(.*)]$").matcher(header);
            boolean hasTags = tagged.matches();
            tags = hasTags ? tagged.group(2) : "";
            name = (hasTags ? tagged.group(1) : header).strip().replaceAll("\\\\([\\[\\]{}])", "$1");
            name = name.isEmpty() ? null : name;
        }
        return start;
    }

    private static String readHtml(String html, List<Passage> out) {
        String startPid = attributes(html.replaceAll("(?s)^.*?<tw-storydata\\b([^>]*)>.*$", "$1")).get("startnode");
        String start = "Start";
        Matcher matcher = HTML_PASSAGE.matcher(html);
        while (matcher.find()) {
            Map<String, String> attributes = attributes(matcher.group(1));
            String name = unescape(attributes.getOrDefault("name", "passage"));
            if (Objects.equals(attributes.get("pid"), startPid)) {
                start = name;
            }
            out.add(new Passage(name, attributes.getOrDefault("tags", ""), unescape(matcher.group(2))));
        }
        return start;
    }

    private static Map<String, String> attributes(String tag) {
        Map<String, String> result = new LinkedHashMap<>();
        Matcher matcher = ATTRIBUTE.matcher(tag);
        while (matcher.find()) {
            result.put(matcher.group(1), matcher.group(2));
        }
        return result;
    }

    private static String unescape(String text) {
        return ENTITY.matcher(text).replaceAll(m -> switch (m.group(1)) {
                case "amp" -> "&";
                case "lt" -> "<";
                case "gt" -> ">";
                case "quot" -> "\"";
                default -> "'";
            });
    }

    private static Link link(String inner) {
        int arrow = inner.lastIndexOf("->");
        if (arrow >= 0) {
            return new Link(inner.substring(0, arrow).strip(), inner.substring(arrow + 2).strip());
        }
        arrow = inner.indexOf("<-");
        if (arrow >= 0) {
            return new Link(inner.substring(arrow + 2).strip(), inner.substring(0, arrow).strip());
        }
        int bar = inner.indexOf('|');
        return bar >= 0 ? new Link(inner.substring(0, bar).strip(), inner.substring(bar + 1).strip())
                : new Link(inner.strip(), inner.strip());
    }

    private static Result emit(List<Passage> passages, String start) {
        Set<String> used = new HashSet<>();
        List<String> warnings = new ArrayList<>();
        Map<String, String> labels = new LinkedHashMap<>();
        boolean aliasStart = !"start".equals(start);
        if (aliasStart) {
            used.add("start");
        }
        passages.stream().filter(p -> p.name().equals(start))
                .forEach(p -> labels.put(p.name(), aliasStart ? ImportSupport.identifier(p.name(), used) : "start"));
        used.add("start");
        for (Passage passage : passages) {
            if (!labels.containsKey(passage.name())) {
                labels.put(passage.name(), ImportSupport.identifier(passage.name(), used));
            }
        }
        StringBuilder out = new StringBuilder("// Importiert aus Twine (TwineImporter)\n");
        if (aliasStart) {
            out.append("\nlabel start:\n    jump ").append(labels.get(start)).append('\n');
        }
        Set<String> missing = new java.util.LinkedHashSet<>();
        for (Passage passage : passages) {
            out.append("\n// Passage: ").append(passage.name()).append("\nlabel ")
                    .append(labels.get(passage.name())).append(":\n");
            List<Link> links = new ArrayList<>();
            for (String raw : passage.body().split("\n")) {
                String line = raw.strip();
                Matcher macro = MACRO.matcher(line);
                while (macro.find()) {
                    out.append("    // Makro: ").append(macro.group()).append('\n');
                    warnings.add(passage.name() + ": Makro nicht übernommen: " + macro.group());
                }
                line = MACRO.matcher(line).replaceAll("").strip();
                // Zeilen, die nur aus Links bestehen, erscheinen ausschließlich im Menü.
                boolean onlyLinks = LINK.matcher(line).replaceAll("").replaceAll("[\\s*#\\-|]", "").isEmpty();
                Matcher matcher = LINK.matcher(line);
                StringBuilder prose = new StringBuilder();
                while (matcher.find()) {
                    Link link = link(matcher.group(1));
                    if (link.target().matches("(?i)(https?|mailto):.*")) {
                        warnings.add(passage.name() + ": externer Link nicht übernommen: " + link.target());
                    } else {
                        links.add(link);
                    }
                    matcher.appendReplacement(prose, Matcher.quoteReplacement(link.text()));
                }
                matcher.appendTail(prose);
                String say = prose.toString().replaceAll("''|//|\\^\\^|~~", "").strip();
                if (!onlyLinks && !say.isEmpty() && !line.isEmpty()) {
                    out.append("    ").append(ImportSupport.quote(ImportSupport.literal(say))).append('\n');
                }
            }
            if (links.isEmpty()) {
                out.append("    return\n");
                continue;
            }
            out.append("    menu:\n");
            for (Link link : links) {
                if (!labels.containsKey(link.target())) {
                    missing.add(link.target());
                    labels.put(link.target(), ImportSupport.identifier(link.target(), used));
                }
                out.append("        ").append(ImportSupport.quote(ImportSupport.literal(link.text())))
                        .append(":\n            jump ").append(labels.get(link.target())).append('\n');
            }
            out.append("    return\n");
        }
        for (String target : missing) {
            warnings.add("Passage fehlt: " + target);
            out.append("\nlabel ").append(labels.get(target)).append(":\n    ")
                    .append(ImportSupport.quote(ImportSupport.literal("[Passage fehlt: " + target + "]")))
                    .append("\n    return\n");
        }
        return new Result(out.toString(), labels, warnings);
    }
}
