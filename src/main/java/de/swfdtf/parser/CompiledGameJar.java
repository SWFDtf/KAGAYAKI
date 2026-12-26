package de.swfdtf.parser;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.core.ResourceProvider;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Liest ein mit {@code -Pexport=jar} erzeugtes {@code game.jar}: Projektdateien wie ein {@code .vpak},
 * Skripte und {@code @->{ ... }<<}-Blöcke als fertige Klassen (kein JDK beim Spieler nötig).
 */
public final class CompiledGameJar implements ResourceProvider {

    /** Verzeichnis der Klassen. */
    public static final String INDEX_ENTRY = "META-INF/kagayaki/game.idx";

    /** Endung verschlüsselter Textdateien im JAR. */
    public static final String ENCRYPTED_SUFFIX = ".kenc";

    /** Schlüssel für verschlüsselte Textdateien. */
    public static final long FILE_SEED = 0x6B616761L;

    private static final int MAGIC = 0x4B47414D;

    private final ZipFile zip;
    private final URLClassLoader loader;
    private final String entryClass;
    private final boolean hasUserTypes;
    private final List<String> blockClasses;
    private final Map<String, String> snippets = new LinkedHashMap<>();
    private final Set<String> emptyBlocks = new LinkedHashSet<>();
    private final Map<String, String> paths = new LinkedHashMap<>();

    private CompiledGameJar(Path jar) throws IOException {
        this.zip = new ZipFile(jar.toFile());
        this.loader = new URLClassLoader(new URL[] {jar.toUri().toURL()}, CompiledGameJar.class.getClassLoader());
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(entry(INDEX_ENTRY)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Kein KAGAYAKI-Spielarchiv: " + jar);
            }
            entryClass = in.readUTF();
            hasUserTypes = in.readBoolean();
            blockClasses = readStrings(in);
            for (int i = in.readInt(); i > 0; i--) {
                snippets.put(in.readUTF(), in.readUTF());
            }
            emptyBlocks.addAll(readStrings(in));
        }
        zip.stream()
                .map(ZipEntry::getName)
                .filter(n -> !n.endsWith("/") && !n.endsWith(".class") && !n.startsWith("META-INF/"))
                .sorted()
                .forEach(n -> paths.put(n.endsWith(ENCRYPTED_SUFFIX)
                        ? n.substring(0, n.length() - ENCRYPTED_SUFFIX.length()) : n, n));
    }

    /**
     * Öffnet ein Spielarchiv.
     *
     * @param jar {@code game.jar}
     * @return geöffnetes Archiv
     * @throws IOException wenn es nicht lesbar ist
     */
    public static CompiledGameJar open(Path jar) throws IOException {
        return new CompiledGameJar(Objects.requireNonNull(jar, "jar").toAbsolutePath().normalize());
    }

    /**
     * Erzeugt den Inhalt von {@link #INDEX_ENTRY}.
     *
     * @param entryClass   Klasse, die {@link CompiledScripts} implementiert
     * @param userTypes    ob Blöcke eigene Typen deklarieren
     * @param blockClasses Klassen der Blöcke
     * @param snippets     Block-ID zu Klasse
     * @param emptyBlocks  Blöcke ohne Anweisungen
     * @return Bytes des Verzeichnisses
     */
    public static byte[] index(String entryClass, boolean userTypes, List<String> blockClasses,
                               Map<String, String> snippets, Set<String> emptyBlocks) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeUTF(entryClass);
            out.writeBoolean(userTypes);
            writeStrings(out, blockClasses);
            out.writeInt(snippets.size());
            for (Map.Entry<String, String> e : snippets.entrySet()) {
                out.writeUTF(e.getKey());
                out.writeUTF(e.getValue());
            }
            writeStrings(out, emptyBlocks.stream().toList());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    /**
     * Baut das Projekt-AST.
     *
     * @param projectRoot Installationsverzeichnis
     * @return dasselbe AST, das {@link ProjectScanner} aus den Skripten baut
     */
    public VJavaAst.ProjectAst project(Path projectRoot) {
        Path root = projectRoot.toAbsolutePath().normalize();
        ProjectDescriptor descriptor;
        try {
            descriptor = contains(ProjectDescriptor.FILE_NAME)
                    ? ProjectDescriptor.parseJson(
                            new String(readBytes(ProjectDescriptor.FILE_NAME), StandardCharsets.UTF_8))
                    : ProjectDescriptor.createDefault(String.valueOf(root.getFileName()));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        List<String> assets = listPaths().stream().filter(p -> p.startsWith("assets/")).sorted().toList();
        return ProjectScanner.assemble(root, descriptor, scripts(root), assets);
    }

    /**
     * Baut die Skript-ASTs.
     *
     * @param projectRoot Installationsverzeichnis
     * @return ASTs der einzelnen Skriptdateien
     */
    public List<VJavaAst.ScriptFileAst> scripts(Path projectRoot) {
        try {
            Class<?> type = Class.forName(entryClass, true, loader);
            return ((CompiledScripts) type.getDeclaredConstructor().newInstance()).scripts(projectRoot);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Skriptklassen nicht ladbar: " + entryClass, ex);
        }
    }

    /**
     * Lädt die Blöcke ohne Compiler.
     *
     * @return vorkompilierte Java-Blöcke
     */
    public JavaBlockCompiler.CompiledProjectBlocks blocks() {
        Map<String, byte[]> bytecode = new LinkedHashMap<>();
        try {
            for (String name : blockClasses) {
                bytecode.put(name, entry(name.replace('.', '/') + ".class"));
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return JavaBlockCompiler.loadFromBytecode(
                new JavaBlockCompiler.CompiledBytecodePackage(hasUserTypes, bytecode, snippets, emptyBlocks));
    }

    @Override
    public boolean contains(String relativePath) {
        return paths.containsKey(relativePath);
    }

    @Override
    public byte[] readBytes(String relativePath) throws IOException {
        String name = paths.get(relativePath);
        if (name == null) {
            throw new IOException("Nicht im Spielarchiv: " + relativePath);
        }
        byte[] data = entry(name);
        return name.endsWith(ENCRYPTED_SUFFIX) ? AotSupport.xor(data, FILE_SEED) : data;
    }

    @Override
    public List<String> listPaths() {
        return List.copyOf(paths.keySet());
    }

    @Override
    public String getSourceDescription() {
        return "game.jar";
    }

    @Override
    public void verifyIntegrity() throws IOException {
        for (String path : paths.keySet()) {
            readBytes(path);
        }
    }

    @Override
    public void close() throws IOException {
        loader.close();
        zip.close();
    }

    private byte[] entry(String name) throws IOException {
        ZipEntry found = zip.getEntry(name);
        if (found == null) {
            throw new IOException("Fehlender Eintrag: " + name);
        }
        try (InputStream in = zip.getInputStream(found)) {
            return in.readAllBytes();
        }
    }

    private static List<String> readStrings(DataInputStream in) throws IOException {
        String[] values = new String[in.readInt()];
        for (int i = 0; i < values.length; i++) {
            values[i] = in.readUTF();
        }
        return List.of(values);
    }

    private static void writeStrings(DataOutputStream out, List<String> values) throws IOException {
        out.writeInt(values.size());
        for (String value : values) {
            out.writeUTF(value);
        }
    }
}
