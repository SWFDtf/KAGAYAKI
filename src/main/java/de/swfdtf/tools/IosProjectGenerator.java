package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.PlatformConfigMerger;
import de.swfdtf.platform.AudioSessionPolicy;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Erzeugt aus dem Web-Build ein Xcode-Projekt, das das Spiel in einer {@code WKWebView} zeigt (Task
 * {@code buildIos}). Name und Version stammen aus {@code project.vjava.json}; {@code kagayaki.toml} kann
 * {@code orientation} ({@code landscape}, Standard, oder {@code portrait}), {@code audio_session}
 * ({@code playback}, Standard, oder {@code ambient}; {@code #5475}) und {@code [ios] application_id} setzen.
 */
public final class IosProjectGenerator {

    private IosProjectGenerator() {
    }

    /**
     * Befehlszeile: {@code <web-build> <vjava-projekt> <ausgabeordner>} oder
     * {@code --plist <vorlage> <vjava-projekt> <Info.plist>} (nativer Bau, Task {@code buildIosNative}).
     *
     * @param args die Argumente
     * @throws IOException bei Dateifehlern oder ungültiger Konfiguration
     */
    public static void main(String[] args) throws IOException {
        if (args[0].equals("--plist")) {
            App app = app(Path.of(args[2]));
            Files.writeString(Path.of(args[3]), app.fill(Files.readString(Path.of(args[1]))));
        } else {
            generate(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]));
        }
    }

    /**
     * Schreibt {@code KagayakiGame.xcodeproj}, Swift-Quelle, {@code Info.plist} und den Ordner {@code web}.
     *
     * @param web     Ergebnisordner des Web-Builds (mit {@code index.html})
     * @param project vJava-Projektordner
     * @param out     Zielordner; der Unterordner {@code web} wird ersetzt
     * @throws IOException bei Dateifehlern oder ungültiger Konfiguration
     */
    public static void generate(Path web, Path project, Path out) throws IOException {
        if (!Files.isRegularFile(web.resolve("index.html"))) {
            throw new IOException("Kein Web-Build: " + web);
        }
        App app = app(project);

        Path target = out.resolve("web");
        delete(target);
        try (Stream<Path> walk = Files.walk(web)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                Path copy = target.resolve(web.relativize(file).toString());
                Files.createDirectories(copy.getParent());
                Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.writeString(out.resolve("KagayakiApp.swift"), app.fill(template("KagayakiApp.swift")));
        Files.writeString(out.resolve("Info.plist"), app.fill(template("Info.plist")));
        Path xcodeproj = Files.createDirectories(out.resolve("KagayakiGame.xcodeproj"));
        Files.writeString(xcodeproj.resolve("project.pbxproj"), app.fill(template("project.pbxproj")));
    }

    private static App app(Path project) throws IOException {
        Path manifest = project.resolve("project.vjava.json");
        JsonObject json = Files.isRegularFile(manifest)
                ? JsonParser.parseString(Files.readString(manifest, StandardCharsets.UTF_8)).getAsJsonObject()
                : new JsonObject();
        String folder = project.toAbsolutePath().normalize().getFileName().toString();
        String title = json.has("title") ? json.get("title").getAsString() : folder;
        String version = json.has("version") ? json.get("version").getAsString() : "";
        if (!version.matches("\\d+(\\.\\d+){0,2}")) {
            version = "1.0.0";
        }
        Map<String, String> config = config(project.resolve("kagayaki.toml"));
        String bundleId = config.getOrDefault("application_id", AndroidWrapperGenerator.defaultApplicationId(project));
        if (!bundleId.matches("[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+")) {
            throw new IOException("kagayaki.toml: ungültige [ios] application_id " + bundleId);
        }
        String orientation = config.getOrDefault("orientation", "landscape");
        String orientations = switch (orientation) {
            case "landscape" -> orientationKeys("LandscapeLeft", "LandscapeRight");
            case "portrait" -> orientationKeys("Portrait");
            default -> throw new IOException("kagayaki.toml: orientation muss landscape oder portrait sein");
        };

        String audioSession;
        try {
            audioSession = AudioSessionPolicy.fromConfig(config).name().toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException ex) {
            throw new IOException("kagayaki.toml: " + ex.getMessage(), ex);
        }

        return new App(title, version, bundleId, orientations, audioSession);
    }

    /** Aus dem Projekt gelesene Angaben zur App. */
    private record App(String title, String version, String bundleId, String orientations, String audioSession) {
        String fill(String text) {
            return text.replace("@APP_NAME@", xml(title))
                    .replace("@VERSION@", version)
                    .replace("@ORIENTATIONS@", orientations)
                    .replace("@BUNDLE_ID@", bundleId)
                    .replace("@AUDIO_SESSION@", audioSession);
        }
    }

    // Nur einfache "schlüssel = wert"-Zeilen; [ios] und [platform.ios] überschreiben die Basiswerte.
    private static Map<String, String> config(Path toml) throws IOException {
        Map<String, String> base = new LinkedHashMap<>();
        Map<String, Map<String, String>> sections = new HashMap<>();
        Map<String, String> current = base;
        if (Files.isRegularFile(toml)) {
            for (String raw : Files.readAllLines(toml, StandardCharsets.UTF_8)) {
                String line = raw.strip();
                if (line.startsWith("[")) {
                    String name = line.replaceAll("[\\[\\]]|\\s|#.*", "");
                    name = name.equals("platform.ios") ? "ios" : name;
                    current = sections.computeIfAbsent(name, key -> new LinkedHashMap<>());
                } else if (!line.startsWith("#") && line.contains("=")) {
                    int split = line.indexOf('=');
                    String value = line.substring(split + 1).replaceAll("\\s+#.*", "").strip().replace("\"", "");
                    current.put(line.substring(0, split).strip(), value);
                }
            }
        }
        return PlatformConfigMerger.effective(base, sections, "ios");
    }

    private static String orientationKeys(String... names) {
        StringBuilder keys = new StringBuilder();
        for (String name : names) {
            keys.append("        <string>UIInterfaceOrientation").append(name).append("</string>\n");
        }
        return keys.toString().stripTrailing();
    }

    private static String xml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String template(String name) throws IOException {
        try (InputStream in = IosProjectGenerator.class.getResourceAsStream("ios/" + name)) {
            if (in == null) {
                throw new IOException("Vorlage fehlt: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void delete(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(directory)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            });
        }
    }
}
