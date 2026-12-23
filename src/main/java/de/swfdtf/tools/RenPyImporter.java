package de.swfdtf.tools;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Ren'Py-Konverter ({@code #5372}): übersetzt {@code .rpy}-Skripte in ein vJava-Projekt.
 *
 * <p>Übernommen werden {@code define}/{@code Character}, {@code default}, {@code image}, Labels (inklusive
 * Durchfallen ins nächste Label), Dialog, Menüs, {@code jump}/{@code call}/{@code return}, Bedingungen,
 * {@code while}, {@code scene}/{@code show}/{@code hide}/{@code with}, Audio und einfache
 * {@code $}-Zuweisungen. Python-Blöcke und nicht einfache Python-Zeilen werden Java-Blöcke, die den Quelltext
 * als Hinweis-Kommentar tragen. Alles Übrige steht als Kommentar im Skript und in den Warnungen. Die
 * GUI-Dateien {@code gui.rpy}, {@code screens.rpy}, {@code options.rpy} und {@code testcases.rpy} werden nicht
 * konvertiert.</p>
 */
public final class RenPyImporter {

    private static final Set<String> GUI_FILES = Set.of("gui.rpy", "screens.rpy", "options.rpy", "testcases.rpy");
    private static final String STRING = "(\"(?:[^\"\\\\]|\\\\.)*\"|'(?:[^'\\\\]|\\\\.)*')";
    private static final Pattern SAY = Pattern.compile(
            "^(?:([A-Za-z_]\\w*)((?:\\s+[A-Za-z_]\\w*)*)\\s+)?" + STRING + "(\\s+with\\s+.+)?$");
    private static final Pattern CHOICE = Pattern.compile("^" + STRING + "\\s*(?:\\(.*?\\))?\\s*(?:if\\s+(.+?))?:$");
    private static final Pattern ASSIGN = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*([+\\-*/]?=)(?!=)\\s*([^().\\[\\]{}]+|" + STRING + ")$");
    private static final Pattern LABEL = Pattern.compile("^label\\s+\\.?([\\w.]+)\\s*(\\(.*\\))?.*:$");
    private static final Pattern AUDIO = Pattern.compile("^(play|queue)\\s+(\\w+)\\s+" + STRING + "(.*)$");
    private static final Pattern IMAGE = Pattern.compile("^image\\s+([\\w ]+?)\\s*=\\s*(.+)$");
    private static final Pattern TRANSLATABLE = Pattern.compile("_\\(\\s*" + STRING + "\\s*\\)");

    /**
     * Ergebnis einer Konvertierung.
     *
     * @param title    Projekttitel
     * @param scripts  Dateiname auf vJava-Quelltext
     * @param assets   Projektpfad auf Quelldatei
     * @param warnings nicht oder nur eingeschränkt übernommene Konstrukte
     */
    public record Result(String title, Map<String, String> scripts, Map<String, Path> assets, List<String> warnings) {
        /** Kopiert die Sammlungen. */
        public Result {
            scripts = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(scripts));
            assets = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(assets));
            warnings = List.copyOf(warnings);
        }
    }

    private record Node(String text, int line, List<Node> children) {
    }

    private final Path gameDir;
    private final List<String> warnings = new ArrayList<>();
    private final Map<String, Path> assets = new LinkedHashMap<>();
    private final Map<String, String> images = new LinkedHashMap<>();
    private String title = "Ren'Py-Import";
    private String file = "";
    private boolean usesBlack;

    private RenPyImporter(Path gameDir) {
        this.gameDir = gameDir;
    }

    /**
     * Konvertiert ein {@code game}-Verzeichnis und schreibt das Projekt samt Bildern und Audio.
     *
     * @param gameDir Ren'Py-{@code game}-Verzeichnis
     * @param target  neues Projektverzeichnis
     * @return Ergebnis
     */
    public static Result convertProject(Path gameDir, Path target) {
        Objects.requireNonNull(gameDir, "gameDir");
        Objects.requireNonNull(target, "target");
        RenPyImporter importer = new RenPyImporter(gameDir);
        try {
            Result result = importer.run();
            ImportSupport.writeProject(target, result.title(), result.scripts());
            for (Map.Entry<String, Path> asset : result.assets().entrySet()) {
                Path destination = target.resolve(asset.getKey());
                Files.createDirectories(destination.getParent());
                Files.copy(asset.getValue(), destination, StandardCopyOption.REPLACE_EXISTING);
            }
            if (importer.usesBlack) {
                writeBlack(target.resolve("assets/images/black.png"));
            }
            return result;
        } catch (IOException ex) {
            throw new UncheckedIOException("Ren'Py-Projekt nicht konvertierbar: " + gameDir, ex);
        }
    }

    private Result run() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(gameDir)) {
            files = walk.filter(Files::isRegularFile).sorted().toList();
        }
        collectImages(files);
        Map<String, String> scripts = new LinkedHashMap<>();
        for (Path path : files) {
            String name = path.getFileName().toString();
            if (!name.endsWith(".rpy")) {
                continue;
            }
            file = name;
            if (GUI_FILES.contains(name)) {
                readTitle(path);
                warnings.add(name + ": GUI-/Konfigurationsdatei nicht konvertiert");
                continue;
            }
            StringBuilder out = new StringBuilder("// Importiert aus Ren'Py (" + name + ")\n");
            topLevel(parse(Files.readString(path, StandardCharsets.UTF_8)), out);
            String base = gameDir.relativize(path).toString().replace('\\', '/').replaceAll("\\.rpy$", "");
            scripts.put(base.replace('/', '_') + ".vjava", out.toString());
        }
        if (!images.isEmpty() || usesBlack) {
            StringBuilder declarations = new StringBuilder("// Bilder aus dem Ren'Py-Projekt\n");
            if (usesBlack && !images.containsKey("black")) {
                images.put("black", "assets/images/black.png");
            }
            images.forEach((tag, asset) -> declarations.append("image ").append(tag).append(" = ")
                    .append(ImportSupport.quote(asset)).append('\n'));
            scripts.put("renpy_images.vjava", declarations.toString());
        }
        return new Result(title, scripts, assets, warnings);
    }

    private void collectImages(List<Path> files) {
        Path imageDir = gameDir.resolve("images");
        for (Path path : files) {
            String name = path.getFileName().toString();
            if (path.startsWith(imageDir) && name.matches("(?i).*\\.(png|jpe?g)")) {
                String asset = "assets/images/" + imageDir.relativize(path).toString().replace('\\', '/');
                images.put(name.substring(0, name.lastIndexOf('.')).toLowerCase(Locale.ROOT), asset);
                assets.put(asset, path);
            }
        }
    }

    private void readTitle(Path path) throws IOException {
        Matcher matcher = Pattern.compile("define\\s+config\\.name\\s*=\\s*(?:_\\()?" + STRING)
                .matcher(Files.readString(path, StandardCharsets.UTF_8));
        if (matcher.find()) {
            title = unquote(matcher.group(1));
        }
    }

    /** Baut den Einrückungsbaum; Klammern und Strings dürfen über Zeilen laufen. */
    private static List<Node> parse(String source) {
        List<Node> root = new ArrayList<>();
        List<List<Node>> levels = new ArrayList<>(List.of(root));
        List<Integer> indents = new ArrayList<>(List.of(0));
        String[] lines = source.replace("\uFEFF", "").replace("\r\n", "\n").split("\n");
        StringBuilder logical = new StringBuilder();
        int depth = 0;
        char quote = 0;
        int startLine = 0;
        int indent = 0;
        for (int n = 0; n < lines.length; n++) {
            String line = lines[n];
            if (logical.isEmpty()) {
                if (line.isBlank() || line.strip().startsWith("#")) {
                    continue;
                }
                startLine = n + 1;
                indent = line.length() - line.stripLeading().length();
                line = line.strip();
            } else {
                logical.append(' ');
                line = line.strip();
            }
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (quote != 0) {
                    if (c == '\\' && i + 1 < line.length()) {
                        logical.append(c).append(line.charAt(++i));
                        continue;
                    }
                    quote = c == quote ? 0 : quote;
                } else if (c == '#') {
                    break;
                } else if (c == '"' || c == '\'') {
                    quote = c;
                } else if ("([{".indexOf(c) >= 0) {
                    depth++;
                } else if (")]}".indexOf(c) >= 0) {
                    depth--;
                }
                logical.append(c);
            }
            if (depth > 0 || quote != 0) {
                continue;
            }
            while (indent < indents.get(indents.size() - 1)) {
                indents.remove(indents.size() - 1);
                levels.remove(levels.size() - 1);
            }
            List<Node> level = levels.get(levels.size() - 1);
            if (indent > indents.get(indents.size() - 1) && !level.isEmpty()) {
                level = level.get(level.size() - 1).children();
                levels.add(level);
                indents.add(indent);
            }
            level.add(new Node(logical.toString().strip(), startLine, new ArrayList<>()));
            logical.setLength(0);
            depth = 0;
        }
        return root;
    }

    private void topLevel(List<Node> nodes, StringBuilder out) {
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            String text = TRANSLATABLE.matcher(node.text()).replaceAll(m -> Matcher.quoteReplacement(m.group(1)));
            Matcher label = LABEL.matcher(text);
            Matcher image = IMAGE.matcher(text);
            if (label.matches()) {
                if (label.group(2) != null) {
                    warn(node, "Label-Parameter nicht übernommen");
                }
                out.append("\nlabel ").append(label.group(1)).append(":\n");
                String next = nextLabel(nodes, i);
                block(node.children(), 1, out);
                if (!endsFlow(node.children())) {
                    out.append(next != null ? "    jump " + next + "\n" : "    return\n");
                }
            } else if (image.matches()) {
                imageStatement(node, image.group(1), image.group(2));
            } else if (text.startsWith("define config.name")) {
                title = unquote(text.substring(text.indexOf('=') + 1).strip());
            } else if (text.startsWith("define ") && text.matches("define\\s+\\w+\\s*=\\s*Character\\(.*\\)")) {
                out.append(text).append('\n');
            } else if (text.startsWith("default ") || text.startsWith("define ")) {
                Matcher assign = ASSIGN.matcher(text.substring(text.indexOf(' ') + 1).strip());
                if (assign.matches()) {
                    out.append("default ").append(assign.group(1)).append(" = ")
                            .append(expression(assign.group(3))).append('\n');
                } else {
                    javaHint(node, "", out);
                }
            } else if (text.matches("init(\\s+-?\\d+)?\\s*:")) {
                topLevel(node.children(), out);
            } else if (text.matches("(init(\\s+-?\\d+)?\\s+)?python\\b.*:") || text.startsWith("$")) {
                javaHint(node, "", out);
            } else if (!text.startsWith("init offset")) {
                comment(node, "", out);
            }
        }
    }

    private static String nextLabel(List<Node> nodes, int index) {
        for (int i = index + 1; i < nodes.size(); i++) {
            Matcher label = LABEL.matcher(nodes.get(i).text());
            if (label.matches()) {
                return label.group(1);
            }
        }
        return null;
    }

    private static boolean endsFlow(List<Node> body) {
        String last = body.isEmpty() ? "" : body.get(body.size() - 1).text();
        return last.startsWith("jump ") || last.equals("return") || last.startsWith("return ");
    }

    private void block(List<Node> nodes, int level, StringBuilder out) {
        String pad = "    ".repeat(level);
        boolean empty = true;
        for (Node node : nodes) {
            String text = TRANSLATABLE.matcher(node.text()).replaceAll(m -> Matcher.quoteReplacement(m.group(1)));
            int mark = out.length();
            statement(node, text, pad, level, out);
            empty &= out.substring(mark).strip().lines().allMatch(line -> line.strip().startsWith("//"));
        }
        if (empty) {
            out.append(pad).append("pass\n");
        }
    }

    private void statement(Node node, String text, String pad, int level, StringBuilder out) {
        String word = text.split("[\\s:(]", 2)[0];
        Matcher audio = AUDIO.matcher(text);
        Matcher say = SAY.matcher(text);
        if (word.equals("menu") && text.endsWith(":")) {
            menu(node, level, out);
        } else if (word.equals("if") || word.equals("elif") || word.equals("while")) {
            out.append(pad).append(word).append(' ')
                    .append(expression(text.substring(word.length(), text.length() - 1).strip())).append(":\n");
            block(node.children(), level + 1, out);
        } else if (word.equals("else")) {
            out.append(pad).append("else:\n");
            block(node.children(), level + 1, out);
        } else if (word.equals("python") || text.startsWith("$")) {
            Matcher assign = ASSIGN.matcher(text.startsWith("$") ? text.substring(1).strip() : "");
            if (assign.matches()) {
                out.append(pad).append("$ ").append(assign.group(1)).append(' ').append(assign.group(2)).append(' ')
                        .append(expression(assign.group(3))).append('\n');
            } else {
                javaHint(node, pad, out);
            }
        } else if (audio.matches()) {
            audio(node, audio, pad, out);
        } else if (word.equals("scene") || word.equals("show") && !text.startsWith("show screen")
                || word.equals("hide") && !text.startsWith("hide screen")) {
            usesBlack |= text.matches("scene\\s+black\\b.*");
            String clean = text.replaceAll("\\s+(as|behind|onlayer|zorder)\\s+\\w+", "");
            if (!clean.equals(text) || text.endsWith(":")) {
                warn(node, "Zusatzklauseln oder ATL-Block nicht übernommen");
            }
            out.append(pad).append(clean.replaceAll(":$", "")).append('\n');
        } else if (Set.of("jump", "call").contains(word) && !text.startsWith("call screen")
                && !text.contains(" expression ")) {
            out.append(pad).append(text.replaceAll("\\s+from\\s+\\w+$", "")).append('\n');
        } else if (Set.of("return", "pass", "pause", "with", "window", "nvl", "stop", "voice").contains(word)
                && !say.matches()) {
            out.append(pad).append(text).append('\n');
        } else if (say.matches()) {
            if (say.group(2) != null && !say.group(2).isBlank()) {
                warn(node, "Bildattribute in der Dialogzeile nicht übernommen");
            }
            out.append(pad).append(say.group(1) != null ? say.group(1) + " " : "")
                    .append(ImportSupport.quote(unquote(say.group(3))))
                    .append(say.group(4) != null ? say.group(4) : "").append('\n');
        } else {
            comment(node, pad, out);
        }
    }

    private void menu(Node menu, int level, StringBuilder out) {
        String pad = "    ".repeat(level);
        List<Node> choices = new ArrayList<>();
        for (Node item : menu.children()) {
            String text = TRANSLATABLE.matcher(item.text()).replaceAll(m -> Matcher.quoteReplacement(m.group(1)));
            if (CHOICE.matcher(text).matches()) {
                choices.add(item);
            } else {
                // Menü-Überschrift (auch mit Sprecher) wird als Dialogzeile vor dem Menü ausgegeben.
                statement(item, text, pad, level, out);
            }
        }
        out.append(pad).append("menu:\n");
        for (Node item : choices) {
            Matcher choice = CHOICE.matcher(
                    TRANSLATABLE.matcher(item.text()).replaceAll(m -> Matcher.quoteReplacement(m.group(1))));
            if (choice.matches()) {
                out.append(pad).append("    ").append(ImportSupport.quote(unquote(choice.group(1))));
                if (choice.group(2) != null) {
                    out.append(" if ").append(expression(choice.group(2)));
                }
                out.append(":\n");
                block(item.children(), level + 2, out);
            }
        }
    }

    private void audio(Node node, Matcher audio, String pad, StringBuilder out) {
        String name = unquote(audio.group(3));
        Path source = gameDir.resolve(name);
        if (!name.matches("(?i).*\\.(ogg|oga|wav)")) {
            source = gameDir.resolve(name.replaceAll("\\.[^.]*$", "") + ".ogg");
            name = name.replaceAll("\\.[^.]*$", "") + ".ogg";
        }
        if (!Files.isRegularFile(source)) {
            warn(node, "Audio fehlt oder Format nicht unterstützt (nach .ogg/.wav wandeln): " + audio.group(3));
            out.append(pad).append("// TODO Audio nach Ogg wandeln: ").append(node.text()).append('\n');
            return;
        }
        String asset = "assets/audio/" + name;
        assets.put(asset, source);
        out.append(pad).append(audio.group(1)).append(' ').append(audio.group(2)).append(' ')
                .append(ImportSupport.quote(asset)).append(audio.group(4)).append('\n');
    }

    private void imageStatement(Node node, String tag, String value) {
        if (value.matches(STRING)) {
            String name = unquote(value);
            Path source = gameDir.resolve(name);
            if (!Files.isRegularFile(source)) {
                source = gameDir.resolve("images").resolve(name);
            }
            if (Files.isRegularFile(source)) {
                String asset = "assets/images/" + source.getFileName();
                assets.put(asset, source);
                images.put(tag, asset);
                return;
            }
        }
        warn(node, "image-Deklaration nicht übernommen");
    }

    private void javaHint(Node node, String pad, StringBuilder out) {
        warn(node, "Python als Java-Block mit Hinweis übernommen; bitte nach Java portieren");
        out.append(pad).append("@->{\n").append(pad).append("    // TODO Python aus ").append(file).append(':')
                .append(node.line()).append(" nach Java portieren:\n");
        source(node, pad + "    // ", out);
        out.append(pad).append("}<<\n");
    }

    private void comment(Node node, String pad, StringBuilder out) {
        warn(node, "Nicht übernommen: " + node.text());
        source(node, pad + "// ", out);
    }

    private static void source(Node node, String prefix, StringBuilder out) {
        out.append(prefix).append(node.text().replace("}<<", "} <<")).append('\n');
        node.children().forEach(child -> source(child, prefix + "    ", out));
    }

    private void warn(Node node, String message) {
        warnings.add(file + ":" + node.line() + ": " + message);
    }

    private static String unquote(String literal) {
        return literal.substring(1, literal.length() - 1).replaceAll("\\\\([\"'\\\\ ])", "$1")
                .replace("\\n", "\n");
    }

    private static String expression(String python) {
        Matcher matcher = Pattern.compile(STRING + "|\\b(True|False|None)\\b").matcher(python);
        return matcher.replaceAll(m -> Matcher.quoteReplacement(m.group(2) == null ? m.group()
                : m.group(2).equals("None") ? "null" : m.group(2).toLowerCase(Locale.ROOT)));
    }

    private static void writeBlack(Path file) throws IOException {
        byte[] pixels = new byte[16 * 9 * 4];
        for (int i = 3; i < pixels.length; i += 4) {
            pixels[i] = (byte) 0xFF;
        }
        Files.createDirectories(file.getParent());
        Files.write(file, PngImageCodec.encode(new PngImageCodec.Image(16, 9, pixels)));
    }
}
