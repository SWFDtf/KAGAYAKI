package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.PrecompiledGame;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Teilt ein Projekt in {@code bootstrap.vpak} und {@code episodic_N.vpak} samt {@link VpakStreamManifest}
 * ({@code #2851}). Skripte und übrige Nicht-Asset-Dateien liegen vollständig im Bootstrap (das Projekt wird beim
 * Start komplett geparst). Assets folgen dem ersten Skript, das sie braucht: als Pfad-Literal oder über ein per
 * {@code scene}/{@code show} benutztes Bild. Alles, was kein Episoden-Skript allein braucht, bleibt im Bootstrap;
 * nirgends referenzierte Assets landen in der letzten Episode. Dynamisch zusammengesetzte Pfade werden nicht
 * erkannt.
 */
public final class VpakStreamPackager {

    private static final Pattern LITERAL = Pattern.compile("\"(assets/[^\"\\n]+)\"");
    private static final Pattern IMAGE = Pattern.compile("^image\\s+(\\w+)[^=]*=\\s*\"(assets/[^\"]+)\"");
    private static final Pattern LAYERED = Pattern.compile("^layeredimage\\s+(\\w+)");
    private static final Pattern USE = Pattern.compile("^\\s+(?:scene|show)\\s+(\\w+)");
    private static final Pattern LABEL = Pattern.compile("^label\\s+(\\w+)");

    private VpakStreamPackager() {
    }

    /**
     * Baut die Chunk-Dateien und das Manifest {@code game.vpak.stream.json}.
     *
     * @param projectDir     Projektwurzel
     * @param outputDir      Zielverzeichnis
     * @param cdnBaseUrl     Basis-URL, unter der die {@code .vpak}-Dateien liegen werden
     * @param episodeScripts je Episode die projektrelativen Skripte; alle übrigen Skripte gehören zum Bootstrap
     * @return geschriebenes Manifest
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static VpakStreamManifest build(Path projectDir, Path outputDir, String cdnBaseUrl,
                                           List<List<String>> episodeScripts) throws IOException {
        Path root = projectDir.toAbsolutePath().normalize();
        List<String> files = projectFiles(root);
        Map<String, String> scripts = new LinkedHashMap<>();
        for (String file : files) {
            if (file.endsWith(".vjava")) {
                scripts.put(file, Files.readString(root.resolve(file), StandardCharsets.UTF_8));
            }
        }
        for (List<String> episode : episodeScripts) {
            for (String script : episode) {
                if (!scripts.containsKey(script)) {
                    throw new IllegalArgumentException("Episoden-Skript fehlt: " + script);
                }
            }
        }
        Map<String, Set<String>> images = images(scripts.values());
        Set<String> bootstrapScripts = new LinkedHashSet<>(scripts.keySet());
        episodeScripts.forEach(bootstrapScripts::removeAll);

        Map<String, Integer> groupOfAsset = new LinkedHashMap<>();
        for (String script : bootstrapScripts) {
            references(scripts.get(script), images).forEach(a -> groupOfAsset.put(a, 0));
        }
        String icon = ProjectDescriptor.load(root).getIconPath();
        if (icon != null) {
            groupOfAsset.put(icon, 0);
        }
        for (int i = 0; i < episodeScripts.size(); i++) {
            for (String script : episodeScripts.get(i)) {
                for (String asset : references(scripts.get(script), images)) {
                    groupOfAsset.putIfAbsent(asset, i + 1);
                }
            }
        }

        List<List<String>> members = new ArrayList<>();
        for (int i = 0; i <= episodeScripts.size(); i++) {
            members.add(new ArrayList<>());
        }
        for (String file : files) {
            int group = file.startsWith("assets/") ? groupOfAsset.getOrDefault(file, episodeScripts.size()) : 0;
            members.get(group).add(file);
        }

        Files.createDirectories(outputDir);
        Optional<PrecompiledGame> precompiled = PrecompiledGame.compile(root);
        String base = cdnBaseUrl.endsWith("/") ? cdnBaseUrl : cdnBaseUrl + "/";
        List<VpakStreamManifest.Group> groups = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            String id = i == 0 ? VpakStreamManifest.BOOTSTRAP : "episodic_" + i;
            Path vpak = outputDir.resolve(id + ".vpak");
            long assetBytes = 0;
            try (VpakV3Writer writer = new VpakV3Writer(vpak, new DeflateFrameCodec(),
                    VpakV3Writer.DEFAULT_FRAME_SIZE)) {
                for (String file : members.get(i)) {
                    byte[] data = Files.readAllBytes(root.resolve(file));
                    writer.addEntry(file, data);
                    assetBytes += file.startsWith("assets/") ? data.length : 0;
                }
                if (i == 0 && precompiled.isPresent()) {
                    writer.addEntry(PrecompiledGame.ENTRY, precompiled.get().write());
                    // Der Installer packt ins Spielverzeichnis aus, dort werden sie geladen.
                    for (String library : precompiled.get().libraries()) {
                        writer.addEntry("lib/" + library, Files.readAllBytes(root.resolve("lib").resolve(library)));
                    }
                }
            }
            List<String> labels = new ArrayList<>();
            for (String script : i == 0 ? bootstrapScripts : episodeScripts.get(i - 1)) {
                scripts.get(script).lines().map(LABEL::matcher).filter(Matcher::find)
                        .forEach(m -> labels.add(m.group(1)));
            }
            groups.add(new VpakStreamManifest.Group(id, base + id + ".vpak", Files.size(vpak), sha256(vpak),
                    assetBytes, labels));
        }
        VpakStreamManifest manifest = new VpakStreamManifest(groups);
        Files.writeString(outputDir.resolve("game" + VpakStreamManifest.FILE_SUFFIX), manifest.toJson(),
                StandardCharsets.UTF_8);
        return manifest;
    }

    static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var in = Files.newInputStream(file)) {
                byte[] buffer = new byte[1 << 16];
                for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                    digest.update(buffer, 0, n);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", ex);
        }
    }

    private static List<String> projectFiles(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile)
                    .map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .filter(p -> !p.startsWith("saves/") && !p.startsWith("build/") && !p.startsWith("dist/")
                            && !p.startsWith(".") && !PrecompiledGame.developmentOnly(p)
                            && !(p.startsWith("lib/") && p.endsWith(".jar")))
                    .sorted()
                    .toList();
        }
    }

    private static Map<String, Set<String>> images(Iterable<String> sources) {
        Map<String, Set<String>> images = new LinkedHashMap<>();
        for (String source : sources) {
            String layered = null;
            for (String line : source.split("\\R")) {
                Matcher image = IMAGE.matcher(line);
                Matcher block = LAYERED.matcher(line);
                if (image.find()) {
                    images.computeIfAbsent(image.group(1), k -> new LinkedHashSet<>()).add(image.group(2));
                } else if (block.find()) {
                    layered = block.group(1);
                } else if (layered != null && !line.isBlank() && !Character.isWhitespace(line.charAt(0))) {
                    layered = null;
                } else if (layered != null) {
                    Matcher literal = LITERAL.matcher(line);
                    while (literal.find()) {
                        images.computeIfAbsent(layered, k -> new LinkedHashSet<>()).add(literal.group(1));
                    }
                }
            }
        }
        return images;
    }

    private static Set<String> references(String source, Map<String, Set<String>> images) {
        Set<String> out = new LinkedHashSet<>();
        String layered = null;
        for (String line : source.split("\\R")) {
            if (LAYERED.matcher(line).find()) {
                layered = line;
                continue;
            }
            if (layered != null && !line.isBlank() && !Character.isWhitespace(line.charAt(0))) {
                layered = null;
            }
            if (layered != null || IMAGE.matcher(line).find()) {
                continue;
            }
            Matcher literal = LITERAL.matcher(line);
            while (literal.find()) {
                out.add(literal.group(1));
            }
            Matcher use = USE.matcher(line);
            if (use.find()) {
                out.addAll(images.getOrDefault(use.group(1), Set.of()));
            }
        }
        return out;
    }
}
