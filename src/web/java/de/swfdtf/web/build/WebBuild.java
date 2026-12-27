package de.swfdtf.web.build;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.GameBytecode;
import de.swfdtf.parser.GameCodeCompiler;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.platform.PrecacheManifest;
import de.swfdtf.state.HistoryLog;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.tools.StandaloneBuilder;
import de.swfdtf.tools.WasmSizeProfiler;
import de.swfdtf.tools.WebManifestGenerator;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.keep.JsonSchema;
import de.swfdtf.web.keep.KeepReflectionPolicy;
import de.swfdtf.web.stage3d.Stage3DWebFiles;

import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
     *             {@code desktop} die Desktop-Oberfläche als JavaScript (Standard der Task {@code webBuild});
     *             ohne Angabe die HTML-Oberfläche als WASM-GC, beides als installierbare Web-App (Manifest, Icons,
     *             Service Worker);
     *             {@code wasm} WASM-GC als reine Hülle (Android); {@code js} JavaScript (iOS, Android)
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        String mode = args.length > 2 ? args[2] : "web";
        boolean desktop = mode.equals("desktop");
        // Die Desktop-Oberfläche läuft mit dem JavaScript-Backend: das WASM-Modul stürzt damit ab.
        boolean javaScript = desktop || mode.equals("js");
        System.setProperty(WebSubstitutionPolicy.DESKTOP, String.valueOf(desktop));
        Path out = Path.of(args[0], "demo-vn");
        Path work = Path.of(args[0], "demo-vn-work");
        delete(out);
        delete(work);
        ForbiddenApiGate.require(Path.of(args[1])); // #5509
        Path game = copyScripts(Path.of(args[1]), work.resolve("project"));
        Path classes = Files.createDirectories(work.resolve("classes"));
        List<String> registrations = compileBlocks(game, classes);
        OwnJava own = compileOwnJava(game, Path.of(args[1]), classes);
        Set<String> saveTypes = desktop ? saveTypes() : Set.of();
        String main = compileMain(classes, registrations, own,
                desktop ? "de.swfdtf.web.desk.DesktopWebMain" : "de.swfdtf.web.DemoVnMain");
        List<URL> urls = new ArrayList<>(own.libraries());
        urls.add(classes.toUri().toURL());
        try (URLClassLoader loader = new URLClassLoader(urls.toArray(URL[]::new), WebBuild.class.getClassLoader())) {
            // Skriptanalyse (#5547): eigene Typen der Blöcke sind über Reflexion in [ … ] erreichbar.
            if (javaScript) {
                Set<String> reflect = new LinkedHashSet<>(scriptTypes(classes));
                reflect.addAll(saveTypes);
                if (desktop) {
                    Files.writeString(work.resolve("save-types.json"),
                            userTypes(loader, scriptTypes(classes)).toString());
                }
                TeaVmWebBuilder.buildJavaScript(main, loader, out, "demo-vn", reflect);
            } else {
                TeaVmWebBuilder.build(main, loader, out, "demo-vn", scriptTypes(classes), Set.of());
            }
        } catch (IllegalStateException e) {
            throw own.explain(e);
        }
        if (!javaScript) {
            WasmSizeProfiler.main(new String[] {out.resolve("demo-vn.wasm").toString(),
                work.resolve("size-report.html").toString()}); // #5546
        }
        publishScripts(game, out);
        if (desktop) {
            try {
                Files.writeString(out.resolve("game/save-schema.json"), JsonSchema.of(saveTypes).toString());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
            Files.copy(work.resolve("save-types.json"), out.resolve("game/save-types.json"));
            publishDesktop(Path.of(args[1]), out);
            publishWebApp(Path.of(args[1]), out);
            return;
        }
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
                .replace("<script src=\"demo-vn.js\"></script>",
                        "<script src=\"pwa.js\"></script>\n<script src=\"demo-vn.js\"></script>")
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

    /**
     * Eigene Klassen des Web-Builds.
     *
     * @param generated erzeugte Adapter
     * @param libraries {@code lib/*.jar} (nur mit Freischaltung)
     * @param files     Binärname der Klasse und Projektpfad ihrer Datei
     */
    private record OwnJava(WebGameClassGenerator.Generated generated, List<URL> libraries, Map<String, String> files) {

        /** Ergänzt TeaVM-Meldungen um die Projektdateien, in denen die genannten Klassen stehen. */
        IllegalStateException explain(IllegalStateException failure) {
            StringBuilder where = new StringBuilder();
            String message = String.valueOf(failure.getMessage());
            files.forEach((type, path) -> {
                Matcher matcher = Pattern.compile("(?<![\\w.])" + Pattern.quote(type)
                        + "(?:\\$\\w+)*\\.[\\w$<>]+\\([^\\n]*?" + Pattern.quote(path.substring(
                        path.lastIndexOf('/') + 1)) + ":(\\d+)").matcher(message);
                Set<String> lines = new LinkedHashSet<>();
                while (matcher.find()) {
                    lines.add(path + ":" + matcher.group(1));
                }
                lines.forEach(line -> where.append('\n').append(line));
            });
            if (where.isEmpty()) {
                return failure;
            }
            return new IllegalStateException("Diese eigenen Java-Dateien lassen sich nicht fuer das Web uebersetzen:"
                    + where + "\n\n" + message, failure);
        }
    }

    /** Übersetzt die {@code .java}-Dateien des Projekts, falls ein Skript sie importiert. */
    private static OwnJava compileOwnJava(Path game, Path project, Path classes) throws IOException {
        VJavaAst.ProjectAst ast = ProjectScanner.scan(game);
        if (ast.javaImports().isEmpty()) {
            return new OwnJava(new WebGameClassGenerator.Generated(List.of(), List.of()), List.of(), Map.of());
        }
        boolean fullAccess = ast.descriptor() != null && ast.descriptor().isJavaFullAccess();
        GameBytecode bytecode = GameCodeCompiler.compileToBytecode(project, fullAccess);
        // Ohne .java-Dateien meldet die Startseite die Klassen selbst an (DemoVnMain#useGameCode).
        if (bytecode.classes().isEmpty()) {
            return new OwnJava(new WebGameClassGenerator.Generated(List.of(), List.of()), List.of(), Map.of());
        }
        List<URL> libraries = new ArrayList<>();
        Path lib = project.resolve("lib");
        if (fullAccess && Files.isDirectory(lib)) {
            try (Stream<Path> jars = Files.list(lib)) {
                for (Path jar : jars.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                    libraries.add(jar.toUri().toURL());
                }
            }
        }
        return new OwnJava(WebGameClassGenerator.generate(bytecode, ast.javaImports(), fullAccess, libraries, classes),
                libraries, bytecode.sources());
    }

    /** Schreibt und übersetzt die Startklasse; ihr Name wird zurückgegeben. */
    private static String compileMain(Path classes, List<String> registrations, OwnJava own, String start)
            throws IOException {
        // Klassen ohne Paket lassen sich nur aus dem Standardpaket ansprechen.
        boolean ownClasses = !own.generated().registrations().isEmpty();
        StringBuilder source = new StringBuilder((ownClasses ? "" : "package de.swfdtf.web.gen;\n")
                + "import static de.swfdtf.web.WebBlockRegistry.register;\n"
                + "public final class WebGameMain {\n"
                + "    public static void main(String[] args) {\n");
        registrations.forEach(line -> source.append("        ").append(line).append('\n'));
        own.generated().registrations().forEach(line -> source.append("        ").append(line).append('\n'));
        source.append("        ").append(start).append(".main(args);\n    }\n}\n");
        Path file = classes.resolve("WebGameMain.java");
        Files.writeString(file, source, StandardCharsets.UTF_8);
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        StringBuilder classpath = new StringBuilder(classes.toString());
        for (URL library : own.libraries()) {
            classpath.append(File.pathSeparator).append(new File(library.getPath()));
        }
        classpath.append(File.pathSeparator).append(System.getProperty("java.class.path"));
        // -g: Zeilennummern der Adapter; die eigenen Klassen liegen schon mit ihren vor.
        List<String> arguments = new ArrayList<>(List.of("-g", "-d", classes.toString(), "-cp", classpath.toString(),
                file.toString()));
        own.generated().sources().forEach(path -> arguments.add(path.toString()));
        if (javac.run(null, null, null, arguments.toArray(String[]::new)) != 0) {
            throw new IllegalStateException("javac: " + file);
        }
        return ownClasses ? "WebGameMain" : MAIN;
    }

    /**
     * Konstruktorparameter und Felder (samt geerbten) der eigenen Typen: daraus stellt der Browser Objekte aus
     * Spielständen wieder her; er kennt keine Parameternamen.
     */
    private static JsonObject userTypes(ClassLoader loader, Set<String> names) {
        JsonObject types = new JsonObject();
        for (String name : names) {
            try {
                Class<?> type = Class.forName(name, false, loader);
                JsonObject fields = new JsonObject();
                for (Class<?> c = type; c != null && c != Object.class && !c.isEnum(); c = c.getSuperclass()) {
                    for (Field field : c.getDeclaredFields()) {
                        if ((field.getModifiers() & (Modifier.STATIC | Modifier.TRANSIENT)) == 0) {
                            fields.addProperty(field.getName(), c.getName());
                        }
                    }
                }
                // Der Konstruktor mit den meisten Parametern, die alle wie Felder heißen.
                JsonArray parameters = new JsonArray();
                for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                    Parameter[] candidate = constructor.getParameters();
                    if (candidate.length > parameters.size()
                            && Arrays.stream(candidate).allMatch(p -> fields.has(p.getName()))) {
                        parameters = new JsonArray();
                        for (Parameter parameter : candidate) {
                            parameters.add(parameter.getName());
                        }
                    }
                }
                JsonObject entry = new JsonObject();
                entry.add("params", parameters);
                entry.add("fields", fields);
                types.add(name, entry);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return types;
    }

    /** Die Klassen, die Spielstände und Einstellungen als JSON ablegen, samt ihren Feldtypen. */
    private static Set<String> saveTypes() {
        Set<String> types = new LinkedHashSet<>();
        for (Class<?> root : List.of(SaveSlotData.SaveMetadata.class, SaveSlotData.SavedScriptPosition.class,
                SaveSlotData.SavedVoiceBookmark.class, SaveSlotData.SavedMod.class, HistoryLog.HistoryEntry.class,
                PreferencesState.class)) {
            collectTypes(root, types);
        }
        return types;
    }

    private static void collectTypes(Type type, Set<String> types) {
        if (type instanceof ParameterizedType generic) {
            for (Type argument : generic.getActualTypeArguments()) {
                collectTypes(argument, types);
            }
        } else if (type instanceof WildcardType wildcard) {
            collectTypes(wildcard.getUpperBounds()[0], types);
        } else if (type instanceof Class<?> c && c.isArray()) {
            collectTypes(c.getComponentType(), types);
        } else if (type instanceof Class<?> c && c.getName().startsWith("de.swfdtf.") && types.add(c.getName())
                && !c.isEnum()) {
            for (Field field : c.getDeclaredFields()) {
                if ((field.getModifiers() & (Modifier.STATIC | Modifier.TRANSIENT)) == 0) {
                    collectTypes(field.getGenericType(), types);
                }
            }
        }
    }

    /**
     * Seite der Desktop-Oberfläche: alle Projektdateien samt Liste ({@code game/all.txt}), die der Start ins
     * Dateisystem des Browsers legt, und eine Leinwand.
     */
    private static void publishDesktop(Path project, Path out) throws IOException {
        publishAudio(project, out);
        publishAssets(project, out);
        List<String> names;
        try (Stream<Path> walk = Files.walk(out.resolve("game"))) {
            names = walk.filter(Files::isRegularFile)
                    .map(file -> out.resolve("game").relativize(file).toString().replace('\\', '/'))
                    .sorted().toList();
        }
        Files.write(out.resolve("game/all.txt"), names, StandardCharsets.UTF_8);
        String title = escapeHtml(ProjectDescriptor.load(project).getTitle());
        Files.writeString(out.resolve("index.html"), """
                <!DOCTYPE html>
                <html lang="de">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <style>html,body{margin:0;height:100%%;background:#000}body{display:flex;align-items:center}
                canvas{display:block}</style>
                </head>
                <body>
                <canvas id="game" tabindex="0"></canvas>
                <script src="demo-vn.js"></script>
                <script>main([]);</script>
                </body>
                </html>
                """.formatted(title), StandardCharsets.UTF_8);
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
                if (relative.startsWith("assets/audio/") || relative.endsWith(".java")) {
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
        for (Map.Entry<String, byte[]> font : StandaloneBuilder.subsetLargeFonts(project).entrySet()) {
            Files.write(out.resolve("game").resolve(font.getKey()), font.getValue());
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
                if (relative.endsWith(".java")) {
                    continue;
                }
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
