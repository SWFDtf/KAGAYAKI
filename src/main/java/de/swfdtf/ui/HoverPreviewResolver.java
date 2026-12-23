package de.swfdtf.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Ordnet Bezeichner und Pfade unter dem Mauszeiger einem Vorschauziel zu ({@code #1258}).
 */
public final class HoverPreviewResolver {

    /** Art eines Ziels. */
    public enum Kind {
        /** Bild. */
        IMAGE,
        /** Audiodatei. */
        AUDIO,
        /** Charakterkarte. */
        CHARACTER,
        /** Label-Zusammenfassung. */
        LABEL
    }

    /**
     * Ein Vorschauziel.
     *
     * @param kind  Art
     * @param name  Bezeichner oder Pfad wie im Skript
     * @param file  Asset-Datei oder {@code null}
     * @param lines Textzeilen der Karte
     */
    public record Target(Kind kind, String name, Path file, List<String> lines) {
    }

    private static final Pattern IMAGE_DECL = Pattern.compile("(?m)^\\s*image\\s+([\\w ]+?)\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern CHARACTER_DECL = Pattern.compile(
            "(?m)^\\s*(?:define\\s+(\\w+)\\s*=\\s*Character\\(\\s*\"([^\"]*)\"|character\\s+(\\w+)\\s+\"([^\"]*)\")"
                    + "([^\\n]*)");

    private final Path root;
    private final Map<String, Path> assets = new HashMap<>();
    private final Map<String, Target> declared = new HashMap<>();

    /**
     * Indiziert Projektdateien und Deklarationen.
     *
     * @param root    Projektverzeichnis
     * @param sources Skriptquellen
     */
    public HoverPreviewResolver(Path root, List<String> sources) {
        this.root = root;
        Path assetDir = root.resolve("assets");
        if (Files.isDirectory(assetDir)) {
            try (Stream<Path> files = Files.walk(assetDir)) {
                files.filter(Files::isRegularFile).forEach(f -> {
                    String file = f.getFileName().toString();
                    int dot = file.lastIndexOf('.');
                    if (dot > 0) {
                        assets.putIfAbsent(file.substring(0, dot), f);
                    }
                });
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        for (String source : sources) {
            Matcher image = IMAGE_DECL.matcher(source);
            while (image.find()) {
                Path file = root.resolve(image.group(2));
                String name = image.group(1).replace(' ', '_');
                declared.put(name, new Target(Kind.IMAGE, name, file, List.of(image.group(2))));
            }
            Matcher character = CHARACTER_DECL.matcher(source);
            while (character.find()) {
                String id = character.group(1) != null ? character.group(1) : character.group(3);
                String display = character.group(2) != null ? character.group(2) : character.group(4);
                String rest = character.group(5).replace(")", "").replaceFirst("^\\s*,", "").strip();
                declared.put(id, new Target(Kind.CHARACTER, id, null,
                        rest.isEmpty() ? List.of(display) : List.of(display, rest)));
            }
            List<String> lines = source.lines().toList();
            for (ScriptOutline.Block block : ScriptOutline.of(source).blocksOfKind("label")) {
                String name = block.name().substring("label".length()).strip().split("\\W", 2)[0];
                List<String> summary = lines.subList(block.line() + 1, block.end() + 1).stream()
                        .map(String::strip).filter(l -> l.contains("\"")).limit(3).toList();
                declared.putIfAbsent(name, new Target(Kind.LABEL, name, null, summary));
            }
        }
    }

    /**
     * Liefert das Ziel an einem Zeichenindex.
     *
     * @param text   Quelltext
     * @param offset Zeichenindex
     * @return Ziel oder leer
     */
    public Optional<Target> resolve(String text, int offset) {
        if (offset < 0 || offset >= text.length()) {
            return Optional.empty();
        }
        int from = offset;
        int to = offset;
        while (from > 0 && isTokenChar(text.charAt(from - 1))) {
            from--;
        }
        while (to < text.length() && isTokenChar(text.charAt(to))) {
            to++;
        }
        String token = text.substring(from, to);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        int dot = token.lastIndexOf('.');
        if (dot > 0) {
            String ext = token.substring(dot + 1).toLowerCase(Locale.ROOT);
            Kind kind = List.of("png", "jpg", "jpeg").contains(ext) ? Kind.IMAGE
                    : List.of("ogg", "wav").contains(ext) ? Kind.AUDIO : null;
            Path file = root.resolve(token);
            return kind != null && Files.isRegularFile(file)
                    ? Optional.of(new Target(kind, token, file, List.of(token))) : Optional.empty();
        }
        Target target = declared.get(token);
        if (target != null) {
            return Optional.of(target);
        }
        Path file = assets.get(token);
        if (file == null) {
            return Optional.empty();
        }
        String lower = file.toString().toLowerCase(Locale.ROOT);
        Kind kind = lower.endsWith(".ogg") || lower.endsWith(".wav") ? Kind.AUDIO : Kind.IMAGE;
        return Optional.of(new Target(kind, token, file, List.of(token)));
    }

    private static boolean isTokenChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '.' || c == '/' || c == '-';
    }
}
