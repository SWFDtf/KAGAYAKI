package de.swfdtf.web.build;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.platform.PrecacheManifest;
import de.swfdtf.tools.WasmSizeProfiler;
import de.swfdtf.tools.WebManifestGenerator;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.keep.KeepReflectionPolicy;
import de.swfdtf.web.stage3d.Stage3DWebFiles;

import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * Einstieg der Gradle-Task {@code webBuild}: übersetzt die Java-Blöcke der demo-vn mit dem Desktop-Compiler,
 * erzeugt daraus die Startklasse und baut mit TeaVM {@code build/web/demo-vn/}.
 */
public final class WebBuild {

    private static final String MAIN = "de.swfdtf.web.gen.WebGameMain";

    private WebBuild() {
    }

    /**
     * Baut die Browser-Anwendung.
     *
     * @param args {@code [0]} Ausgabeordner, {@code [1]} Projektordner der demo-vn, optional {@code [2]} Modus:
     *             ohne Angabe WASM-GC als installierbare Web-App (Manifest, Icons, Service Worker);
     *             {@code wasm} WASM-GC als reine Hülle (Android); {@code js} JavaScript (iOS, Android)
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        String mode = args.length > 2 ? args[2] : "web";
        boolean javaScript = mode.equals("js");
        Path out = Path.of(args[0], "demo-vn");
        Path work = Path.of(args[0], "demo-vn-work");
        delete(out);
        delete(work);
        ForbiddenApiGate.require(Path.of(args[1])); // #5509
        Path game = copyScripts(Path.of(args[1]), work.resolve("project"));
        Path classes = Files.createDirectories(work.resolve("classes"));
        compileMain(classes, compileBlocks(game, classes));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                WebBuild.class.getClassLoader())) {
            // Skriptanalyse (#5547): eigene Typen der Blöcke sind über Reflexion in [ … ] erreichbar.
            if (javaScript) {
                TeaVmWebBuilder.buildJavaScript(MAIN, loader, out, "demo-vn", scriptTypes(classes));
            } else {
                TeaVmWebBuilder.build(MAIN, loader, out, "demo-vn", scriptTypes(classes), Set.of());
            }
        }
        if (!javaScript) {
            WasmSizeProfiler.main(new String[] {out.resolve("demo-vn.wasm").toString(),
                work.resolve("size-report.html").toString()}); // #5546
        }
        publishScripts(game, out);
        publishAudio(Path.of(args[1]), out);
        publishAssets(Path.of(args[1]), out);
        String title = escapeHtml(ProjectDescriptor.load(Path.of(args[1])).getTitle());
        if (javaScript) {
            WebPages.writeScriptIndex(out, "demo-vn", title);
        } else {
            WebPages.writeIndex(out, "demo-vn", title);
        }
        publishInput(out);
        Stage3DWebFiles.publish(Path.of(args[1]), out);
        if (mode.equals("web")) {
            publishWebApp(Path.of(args[1]), out);
        }
    }

    /**
     * Macht den Web-Build installierbar: Manifest und Icons, iOS-Meta-Tags und der Service Worker. Der
     * Precache-Katalog kommt zuletzt, damit er alle ausgelieferten Dateien kennt (Versionswechsel bei neuem Build).
     */
    private static void publishWebApp(Path project, Path out) throws IOException {
        ProjectDescriptor descriptor = ProjectDescriptor.load(project);
        WebManifestGenerator.generate(descriptor, project, out);
        try (InputStream script = WebBuild.class.getResourceAsStream("/de/swfdtf/web/pwa/pwa.js")) {
            Files.copy(Objects.requireNonNull(script, "pwa.js"), out.resolve("pwa.js"));
        }
        String head = """
                <link rel="manifest" href="manifest.webmanifest">
                <link rel="apple-touch-icon" href="%s">
                <meta name="theme-color" content="%s">
                <meta name="apple-mobile-web-app-capable" content="yes">
                <meta name="apple-mobile-web-app-title" content="%s">
                """.formatted(WebManifestGenerator.APPLE_ICON, WebManifestGenerator.themeColor(descriptor),
                escapeHtml(descriptor.getTitle()));
        // pwa.js vor dem WASM-Start: die Spiellaufzeit wartet auf window.kagayakiReady (Vorladen der Textdateien).
        Path index = out.resolve("index.html");
        Files.writeString(index, Files.readString(index, StandardCharsets.UTF_8)
                .replace("</head>", head + "</head>")
                .replace("<script src=\"demo-vn.wasm-runtime.js\"></script>",
                        "<script src=\"pwa.js\"></script>\n<script src=\"demo-vn.wasm-runtime.js\"></script>")
                .replace("teavm.exports.main([]);",
                        "window.kagayakiReady.then(function () { teavm.exports.main([]); });"),
                StandardCharsets.UTF_8);
        PrecacheManifest.scan(out).writeTo(out);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static Set<String> scriptTypes(Path classes) throws IOException {
        try (Stream<Path> walk = Files.walk(classes)) {
            return walk.map(f -> classes.relativize(f).toString().replace('\\', '/'))
                    .filter(f -> f.startsWith(KeepReflectionPolicy.SCRIPT_PREFIX.replace('.', '/'))
                            && f.endsWith(".class"))
                    .map(f -> f.substring(0, f.length() - 6).replace('/', '.'))
                    .collect(Collectors.toSet());
        }
    }

    private static Path copyScripts(Path source, Path target) throws IOException {
        try (Stream<Path> walk = Files.walk(source)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                String relative = source.relativize(file).toString().replace('\\', '/');
                boolean script = relative.endsWith(".vjava") || relative.equals("project.vjava.json");
                if (script && !relative.startsWith("dist/") && !relative.startsWith("saves/")
                        && !relative.startsWith("build/")) {
                    Path copy = target.resolve(relative);
                    Files.createDirectories(copy.getParent());
                    Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        return target;
    }

    /** Übersetzt alle Blöcke und gibt die Registrierungszeilen für die Startklasse zurück. */
    private static List<String> compileBlocks(Path game, Path classes) throws IOException {
        VJavaAst.ProjectAst project = ProjectScanner.scan(game);
        new JavaBlockCompiler().compile(project);
        Path cache = game.resolve("build/.vjava-cache");
        List<String> registrations = new ArrayList<>();
        if (!Files.isDirectory(cache)) {
            return registrations;
        }
        Path artifact;
        try (Stream<Path> files = Files.list(cache)) {
            artifact = files.filter(f -> f.toString().endsWith(".vjc")).findFirst().orElseThrow();
        }
        // Format: siehe JavaBlockCompiler#storeCachedArtifact (Magic, Flag, Bytecode, Blockklassen, leere Blöcke).
        try (DataInputStream in = new DataInputStream(Files.newInputStream(artifact))) {
            in.readInt();
            in.readBoolean();
            for (int i = in.readInt(); i > 0; i--) {
                Path file = classes.resolve(in.readUTF().replace('.', '/') + ".class");
                Files.createDirectories(file.getParent());
                Files.write(file, in.readNBytes(in.readInt()));
            }
            for (int i = in.readInt(); i > 0; i--) {
                String id = in.readUTF();
                registrations.add("register(\"" + id + "\", new " + in.readUTF() + "());");
            }
            for (int i = in.readInt(); i > 0; i--) {
                registrations.add("register(\"" + in.readUTF() + "\", (s, p, e, c) -> { });");
            }
        }
        return registrations;
    }

    private static void compileMain(Path classes, List<String> registrations) throws IOException {
        StringBuilder source = new StringBuilder("package de.swfdtf.web.gen;\n"
                + "import static de.swfdtf.web.WebBlockRegistry.register;\n"
                + "public final class WebGameMain {\n"
                + "    public static void main(String[] args) {\n");
        registrations.forEach(line -> source.append("        ").append(line).append('\n'));
        source.append("        de.swfdtf.web.DemoVnMain.main(args);\n    }\n}\n");
        Path file = classes.resolve("WebGameMain.java");
        Files.writeString(file, source, StandardCharsets.UTF_8);
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        String classpath = classes + System.getProperty("path.separator") + System.getProperty("java.class.path");
        if (javac.run(null, null, null, "-d", classes.toString(), "-cp", classpath, file.toString()) != 0) {
            throw new IllegalStateException("javac: " + file);
        }
    }

    /** Legt die Skripte unter {@code game/} ab, dazu {@code game/files.txt} mit allen Pfaden. */
    private static void publishScripts(Path game, Path out) throws IOException {
        List<String> names = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(game)) {
            for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                String relative = game.relativize(file).toString().replace('\\', '/');
                if (!relative.startsWith("build/")) {
                    Path copy = out.resolve("game").resolve(relative);
                    Files.createDirectories(copy.getParent());
                    Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
                    names.add(relative);
                }
            }
        }
        Files.write(out.resolve("game/files.txt"), names, StandardCharsets.UTF_8);
    }

    /**
     * Legt {@code input.js} (Gamepad, Touch, Zurück-Taste) und {@code stage2d.js} (Bühne, Laufen) ab und bindet
     * beide in {@code index.html} ein.
     */
    private static void publishInput(Path out) throws IOException {
        for (String name : List.of("input/input.js", "stage2d/stage2d.js")) {
            try (InputStream script = WebBuild.class.getResourceAsStream("/de/swfdtf/web/" + name)) {
                Files.copy(Objects.requireNonNull(script, name), out.resolve(name.substring(name.indexOf('/') + 1)));
            }
        }
        Path index = out.resolve("index.html");
        // stage2d.js vor dem Spielstart (Skalierung, Eingaben), input.js nach ihm.
        Files.writeString(index, Files.readString(index, StandardCharsets.UTF_8)
                .replace("</main>", "</main>\n<script src=\"stage2d.js\"></script>")
                .replace("</body>", "<script src=\"input.js\"></script>\n</body>"), StandardCharsets.UTF_8);
    }

    /**
     * Kopiert alle Assets außer Audio (siehe {@link #publishAudio}) und schreibt die Bildgrößen nach
     * {@code game/images.txt} ({@code Pfad<TAB>Breite<TAB>Höhe}): Ohne Texturen kennt die Laufzeit sie sonst nicht.
     */
    private static void publishAssets(Path project, Path out) throws IOException {
        List<String> sizes = new ArrayList<>();
        Path assets = project.resolve("assets");
        try (Stream<Path> walk = Files.isDirectory(assets) ? Files.walk(assets) : Stream.<Path>empty()) {
            for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                String relative = project.relativize(file).toString().replace('\\', '/');
                if (relative.startsWith("assets/audio/")) {
                    continue;
                }
                Path copy = out.resolve("game").resolve(relative);
                Files.createDirectories(copy.getParent());
                Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
                String lower = relative.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                    BufferedImage image = ImageIO.read(file.toFile());
                    if (image != null) {
                        sizes.add(relative + "\t" + image.getWidth() + "\t" + image.getHeight());
                    }
                }
            }
        }
        Files.createDirectories(out.resolve("game"));
        Files.write(out.resolve("game/images.txt"), sizes, StandardCharsets.UTF_8);
    }

    /** Kopiert Mixer-Worklet und Audio-Assets und listet letztere in {@code game/audio.txt}. */
    private static void publishAudio(Path project, Path out) throws IOException {
        try (InputStream worklet = WebBuild.class.getResourceAsStream("/de/swfdtf/web/audio/mixer.worklet.js")) {
            Files.copy(Objects.requireNonNull(worklet, "mixer.worklet.js"), out.resolve("mixer.worklet.js"));
        }
        List<String> names = new ArrayList<>();
        Path audio = project.resolve("assets/audio");
        try (Stream<Path> walk = Files.isDirectory(audio) ? Files.walk(audio) : Stream.<Path>empty()) {
            for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                String relative = project.relativize(file).toString().replace('\\', '/');
                Path copy = out.resolve("game").resolve(relative);
                Files.createDirectories(copy.getParent());
                Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
                names.add(relative);
            }
        }
        Files.write(out.resolve("game/audio.txt"), names, StandardCharsets.UTF_8);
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
