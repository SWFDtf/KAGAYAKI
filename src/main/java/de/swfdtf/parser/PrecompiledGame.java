package de.swfdtf.parser;

import de.swfdtf.core.ResourceProvider;
import de.swfdtf.game.Game;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Die beim Export uebersetzten eigenen Klassen samt {@code @->{ ... }<<}-Bloecken eines Projekts, so wie sie in
 * {@code game.vpak} und {@code game.jar} liegen. Damit laeuft ein exportiertes Spiel ohne JDK und ohne Quelltext.
 *
 * @param code      eigene Klassen
 * @param libraries Dateinamen aus {@code lib/}, die neben dem Spiel liegen (nur mit {@code fullAccess})
 * @param blocks    Java-Bloecke oder {@code null}, wenn das Archiv sie selbst mitbringt
 */
public record PrecompiledGame(GameBytecode code, List<String> libraries,
                              JavaBlockCompiler.CompiledBytecodePackage blocks) {

    /** Eintrag im Archiv. */
    public static final String ENTRY = "bytecode/kagayaki-java.bin";

    private static final int MAGIC = 0x4B474A31;

    /** Kopiert die Liste. */
    public PrecompiledGame {
        libraries = List.copyOf(libraries);
    }

    /**
     * Uebersetzt ein Projekt fuer den Export.
     *
     * @param project Projektordner
     * @return leer, wenn kein Skript {@code @Java import} benutzt
     * @throws VJavaCompileException bei Fehlern in den Dateien oder verbotenen Aufrufen
     */
    public static Optional<PrecompiledGame> compile(Path project) {
        // Ohne die Zeile irgendwo im Projekt bleibt alles wie bisher, ohne dass die Skripte gelesen werden.
        if (!mentionsImport(project)) {
            return Optional.empty();
        }
        VJavaAst.ProjectAst ast = ProjectScanner.scan(project);
        if (ast.javaImports().isEmpty()) {
            return Optional.empty();
        }
        boolean fullAccess = ast.descriptor() != null && ast.descriptor().isJavaFullAccess();
        GameBytecode code = GameCodeCompiler.compileToBytecode(project, fullAccess);
        List<String> libraries = fullAccess
                ? GameCodeCompiler.libraries(project).stream().map(p -> p.getFileName().toString()).toList()
                : List.of();
        PrecompiledGame game =
                new PrecompiledGame(code, libraries, new JavaBlockCompiler().compileToBytecode(ast));
        // Ein falscher Import faellt so beim Bauen auf, nicht erst beim Spieler.
        game.load(ast, project);
        return Optional.of(game);
    }

    private static boolean mentionsImport(Path project) {
        boolean[] found = {false};
        try {
            Files.walkFileTree(project, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    if (file.getFileName().toString().endsWith(".vjava") && new String(Files.readAllBytes(file),
                            StandardCharsets.UTF_8).contains("@Java")) {
                        found[0] = true;
                        return FileVisitResult.TERMINATE;
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return found[0];
    }

    /**
     * Ob eine Datei des Projektordners nur dem Entwickeln dient und in kein exportiertes Spiel gehoert: Quelltext
     * und das, was {@code setupIde} und die IDE anlegen (Gradle-Dateien, {@code test/}).
     *
     * @param path Pfad relativ zum Projektordner, mit {@code /}
     * @return ob ausschliessen
     */
    public static boolean developmentOnly(String path) {
        return path.endsWith(".java") || path.matches("(build|settings)\\.gradle(\\.kts)?|gradle\\.properties|gradlew(\\.bat)?")
                || path.matches("(test|tests|gradle|out)/.*");
    }

    /**
     * Legt die Bibliotheken neben das exportierte Spiel.
     *
     * @param project Projektordner
     * @param output  Exportordner
     * @throws IOException bei Kopierfehlern
     */
    public void copyLibraries(Path project, Path output) throws IOException {
        for (String name : libraries) {
            Path target = output.resolve("lib").resolve(name);
            Path source = project.resolve("lib").resolve(name);
            if (!target.toAbsolutePath().normalize().equals(source.toAbsolutePath().normalize())) {
                Files.createDirectories(target.getParent());
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /**
     * Setzt Klassen und Bloecke aus dem Archiv, falls es welche enthaelt. Ohne Archiv (vom Streaming-Installer
     * ausgepackter Ordner) zaehlt die Datei {@link #ENTRY} im Spielordner.
     *
     * @param runtime Laufzeit
     * @param archive Archiv des exportierten Spiels oder {@code null}
     * @throws VJavaCompileException bei verbotenen oder unladbaren Klassen
     */
    public static void install(ScriptRuntime runtime, ResourceProvider archive) {
        VJavaAst.ProjectAst project = runtime.getProjectAst();
        Path installed = project.projectRoot() != null ? project.projectRoot().resolve(ENTRY) : null;
        boolean packed = archive != null && archive.contains(ENTRY);
        if (!packed && (installed == null || !Files.isRegularFile(installed))) {
            return;
        }
        PrecompiledGame game;
        try {
            game = read(packed ? archive.readBytes(ENTRY) : Files.readAllBytes(installed));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (game.blocks() != null) {
            runtime.setPrecompiledBlocks(JavaBlockCompiler.loadFromBytecode(game.blocks()));
        }
        runtime.setGameCode(game.load(project, project.projectRoot()));
    }

    /**
     * Laedt die eigenen Klassen.
     *
     * @param project Projekt ({@code @Java import} und Freischaltung)
     * @param root    Ordner, unter dem {@code lib/} liegt
     * @return Klassen fuer {@link ScriptRuntime#setGameCode}
     * @throws VJavaCompileException bei verbotenen oder unladbaren Klassen
     */
    public GameCode load(VJavaAst.ProjectAst project, Path root) {
        boolean fullAccess = project.descriptor() != null && project.descriptor().isJavaFullAccess();
        ClassLoader parent = Game.class.getClassLoader();
        if (fullAccess && !libraries.isEmpty()) {
            URL[] urls = libraries.stream().map(name -> url(root.resolve("lib").resolve(name))).toArray(URL[]::new);
            parent = new URLClassLoader(urls, parent);
        }
        return GameCode.load(code, project.javaImports(), fullAccess, parent);
    }

    private static URL url(Path jar) {
        try {
            return jar.toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Zum Speichern im Archiv.
     *
     * @return Bytes
     */
    public byte[] write() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            writeClasses(out, code.classes());
            writeStrings(out, code.sources());
            out.writeInt(libraries.size());
            for (String library : libraries) {
                out.writeUTF(library);
            }
            out.writeBoolean(blocks != null);
            if (blocks != null) {
                out.writeBoolean(blocks.hasUserTypes());
                writeClasses(out, blocks.classBytecode());
                writeStrings(out, blocks.snippetClassByBlockId());
                out.writeInt(blocks.emptyBlockIds().size());
                for (String id : blocks.emptyBlockIds()) {
                    out.writeUTF(id);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Gegenstueck zu {@link #write}.
     *
     * @param data Bytes
     * @return gelesener Stand
     * @throws IOException bei beschaedigten Daten
     */
    public static PrecompiledGame read(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Keine KAGAYAKI-Klassendaten");
            }
            GameBytecode code = new GameBytecode(readClasses(in), readStrings(in));
            List<String> libraries = new ArrayList<>();
            for (int i = in.readInt(); i > 0; i--) {
                String name = in.readUTF();
                if (name.contains("/") || name.contains("\\")) {
                    throw new IOException("Ungueltiger Bibliotheksname: " + name);
                }
                libraries.add(name);
            }
            JavaBlockCompiler.CompiledBytecodePackage blocks = null;
            if (in.readBoolean()) {
                boolean userTypes = in.readBoolean();
                Map<String, byte[]> classes = readClasses(in);
                Map<String, String> snippets = readStrings(in);
                Set<String> empty = new LinkedHashSet<>();
                for (int i = in.readInt(); i > 0; i--) {
                    empty.add(in.readUTF());
                }
                blocks = new JavaBlockCompiler.CompiledBytecodePackage(userTypes, classes, snippets, empty);
            }
            return new PrecompiledGame(code, libraries, blocks);
        }
    }

    private static void writeClasses(DataOutputStream out, Map<String, byte[]> classes) throws IOException {
        out.writeInt(classes.size());
        for (Map.Entry<String, byte[]> entry : classes.entrySet()) {
            out.writeUTF(entry.getKey());
            out.writeInt(entry.getValue().length);
            out.write(entry.getValue());
        }
    }

    private static Map<String, byte[]> readClasses(DataInputStream in) throws IOException {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            String name = in.readUTF();
            classes.put(name, in.readNBytes(in.readInt()));
        }
        return classes;
    }

    private static void writeStrings(DataOutputStream out, Map<String, String> values) throws IOException {
        out.writeInt(values.size());
        for (Map.Entry<String, String> entry : values.entrySet()) {
            out.writeUTF(entry.getKey());
            out.writeUTF(entry.getValue());
        }
    }

    private static Map<String, String> readStrings(DataInputStream in) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            values.put(in.readUTF(), in.readUTF());
        }
        return values;
    }
}
