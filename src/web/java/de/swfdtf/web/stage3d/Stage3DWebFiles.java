package de.swfdtf.web.stage3d;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Build-Schritt: legt {@code stage3d.js} daneben und die Dateien der 3D-Buehne unter {@code game/} ab und listet sie
 * in {@code game/stage3d.txt} (bei Projekten ohne 3D leer). Modelle samt Nebendateien kommen ganz mit, Bilder nur,
 * wenn {@code texture "..."}, {@code map_Kd} oder ein {@code .gltf} sie nennt; die 2D-Bilder bleiben so ausserhalb des
 * Speichers der Buehne.
 */
public final class Stage3DWebFiles {

    private static final Pattern USES_3D = Pattern.compile("\\b(object3d|room3d|scene3d|spawn3d|explore3d)\\b");
    private static final Pattern NAMED = Pattern.compile("(?:\\btexture\\s+\"([^\"]+)\"|\\bmap_Kd\\s+(\\S+)"
            + "|\"uri\"\\s*:\\s*\"([^\":]+)\")");
    private static final Set<String> MODELS = Set.of("glb", "gltf", "obj", "mtl", "bin");

    private Stage3DWebFiles() {
    }

    /**
     * Kopiert die 3D-Dateien.
     *
     * @param project Projektordner
     * @param out     Ausgabeordner der Web-Anwendung
     * @throws IOException bei Dateifehlern
     */
    public static void publish(Path project, Path out) throws IOException {
        List<String> all;
        try (Stream<Path> walk = Files.walk(project)) {
            all = walk.filter(Files::isRegularFile)
                    .map(file -> project.relativize(file).toString().replace('\\', '/'))
                    .filter(name -> !name.startsWith("dist/") && !name.startsWith("saves/")
                            && !name.startsWith("build/"))
                    .sorted().toList();
        }
        boolean uses3d = false;
        Set<String> named = new TreeSet<>();
        Set<String> wanted = new TreeSet<>();
        for (String name : all) {
            String type = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            if (MODELS.contains(type)) {
                wanted.add(name);
            }
            if (type.equals("vjava") || type.equals("mtl") || type.equals("gltf")) {
                String text = new String(Files.readAllBytes(project.resolve(name)), StandardCharsets.UTF_8);
                uses3d |= type.equals("vjava") && USES_3D.matcher(text).find();
                Matcher matcher = NAMED.matcher(text);
                while (matcher.find()) {
                    for (int group = 1; group <= 3; group++) {
                        if (matcher.group(group) != null) {
                            named.add(matcher.group(group));
                        }
                    }
                }
            }
        }
        // Die Liste gibt es immer (bei 2D leer), damit der Start keine fehlende Datei anfragt.
        Files.createDirectories(out.resolve("game"));
        if (!uses3d) {
            Files.write(out.resolve("game/stage3d.txt"), List.of(), StandardCharsets.UTF_8);
            return;
        }
        for (String name : all) {
            if (named.stream().anyMatch(n -> name.equals(n) || name.endsWith("/" + n))) {
                wanted.add(name);
            }
        }
        for (String name : wanted) {
            Path copy = out.resolve("game").resolve(name);
            Files.createDirectories(copy.getParent());
            Files.copy(project.resolve(name), copy, StandardCopyOption.REPLACE_EXISTING);
        }
        try (InputStream script = Stage3DWebFiles.class.getResourceAsStream("/de/swfdtf/web/stage3d/stage3d.js")) {
            Files.copy(Objects.requireNonNull(script, "stage3d.js"), out.resolve("stage3d.js"),
                    StandardCopyOption.REPLACE_EXISTING);
        }
        Files.write(out.resolve("game/stage3d.txt"), new ArrayList<>(wanted), StandardCharsets.UTF_8);
    }
}
