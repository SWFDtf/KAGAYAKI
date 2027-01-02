package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.Deflater;

/**
 * Baut ein beschnittenes, startbares JAR: nur Klassen, die vom Einstiegspunkt aus erreichbar sind, plus alle
 * Ressourcen und nativen Bibliotheken (shaderc nur, wenn erreichbar; {@code #5609},
 * Prototyp). Ein JRE ist nicht enthalten.
 *
 * <p>Erreichbarkeit: jede UTF-8-Konstante einer Klasse, die einen vorhandenen Klassennamen oder Deskriptor nennt,
 * zählt als Verweis (auch Zeichenketten für {@code Class.forName}).</p>
 */
public final class MicroRuntimeBundler {

    private static final Pattern DESCRIPTOR = Pattern.compile("L([\\w$/]+)[;<]");
    private static final String VERSIONS = "META-INF/versions/";

    /**
     * Ergebnis.
     *
     * @param classes          enthaltene Klassen
     * @param availableClasses Klassen in den Eingaben
     * @param bytes            Größe des JARs
     */
    public record Report(int classes, int availableClasses, long bytes) {
    }

    private MicroRuntimeBundler() {
    }

    /**
     * Baut das JAR.
     *
     * @param classpath Verzeichnisse und JARs
     * @param mainClass Einstiegspunkt (Punktschreibweise)
     * @param excluded  Klassen, die samt ihrer nur darüber erreichbaren Verweise entfallen
     * @param target    Ausgabedatei
     * @return Ergebnis
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static Report build(List<Path> classpath, String mainClass, Set<String> excluded, Path target)
            throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        for (Path path : classpath) {
            read(path, entries);
        }
        Map<String, List<String>> classFiles = new TreeMap<>();
        for (String name : entries.keySet()) {
            String plain = name.startsWith(VERSIONS)
                    ? name.substring(name.indexOf('/', VERSIONS.length()) + 1) : name;
            if (plain.endsWith(".class") && !plain.endsWith("module-info.class")) {
                classFiles.computeIfAbsent(plain.substring(0, plain.length() - 6), k -> new ArrayList<>()).add(name);
            }
        }
        String main = mainClass.replace('.', '/');
        if (!classFiles.containsKey(main)) {
            throw new IOException("Einstiegspunkt fehlt im Klassenpfad: " + mainClass);
        }
        ArrayDeque<String> queue = new ArrayDeque<>(List.of(main));
        entries.forEach((name, data) -> {
            if (name.startsWith("META-INF/services/")) {
                new String(data, StandardCharsets.UTF_8).lines().map(String::trim)
                        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .forEach(line -> queue.add(line.replace('.', '/')));
            }
        });
        Map<String, byte[]> output = new TreeMap<>();
        int included = 0;
        Set<String> seen = new HashSet<>();
        while (!queue.isEmpty()) {
            String type = queue.removeFirst();
            if (!classFiles.containsKey(type) || excluded.contains(type.replace('/', '.')) || !seen.add(type)) {
                continue;
            }
            included++;
            for (String file : classFiles.get(type)) {
                byte[] data = entries.get(file);
                output.put(file, data);
                references(data, queue);
            }
        }
        // shaderc braucht nur der Vulkan-Pfad: ohne erreichbare Java-Klassen sind seine Natives Ballast.
        boolean shaderc = output.keySet().stream()
                .anyMatch(name -> name.startsWith("org/lwjgl/util/shaderc/"));
        entries.forEach((name, data) -> {
            if (!name.endsWith(".class") && (shaderc || !name.contains("/org/lwjgl/shaderc/"))
                    && !name.equals("META-INF/MANIFEST.MF")
                    && !name.matches("META-INF/[^/]+\\.(SF|RSA|DSA)")) {
                output.put(name, data);
            }
        });
        write(target, mainClass, output);
        return new Report(included, classFiles.size(), Files.size(target));
    }

    private static void read(Path path, Map<String, byte[]> entries) throws IOException {
        if (Files.isDirectory(path)) {
            try (Stream<Path> files = Files.walk(path)) {
                for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                    entries.putIfAbsent(path.relativize(file).toString().replace('\\', '/'),
                            Files.readAllBytes(file));
                }
            }
            return;
        }
        try (JarFile jar = new JarFile(path.toFile())) {
            for (JarEntry entry : jar.stream().filter(e -> !e.isDirectory()).toList()) {
                try (InputStream in = jar.getInputStream(entry)) {
                    entries.putIfAbsent(entry.getName(), in.readAllBytes());
                }
            }
        }
    }

    /** Liest die UTF-8-Einträge des Konstantenpools (JVMS 4.4). */
    private static void references(byte[] classFile, ArrayDeque<String> queue) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classFile));
        in.skipNBytes(8);
        int count = in.readUnsignedShort();
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> {
                    String text = in.readUTF();
                    queue.add(text.replace('.', '/'));
                    Matcher m = DESCRIPTOR.matcher(text);
                    while (m.find()) {
                        queue.add(m.group(1));
                    }
                }
                case 5, 6 -> {
                    in.skipNBytes(8);
                    i++;
                }
                case 7, 8, 16, 19, 20 -> in.skipNBytes(2);
                case 15 -> in.skipNBytes(3);
                default -> in.skipNBytes(4);
            }
        }
    }

    private static void write(Path target, String mainClass, Map<String, byte[]> entries) throws IOException {
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, mainClass);
        manifest.getMainAttributes().put(new Attributes.Name("Multi-Release"), "true");
        try (OutputStream file = Files.newOutputStream(target);
             JarOutputStream jar = new JarOutputStream(file, manifest)) {
            jar.setLevel(Deflater.BEST_COMPRESSION);
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                jar.putNextEntry(new JarEntry(entry.getKey()));
                jar.write(entry.getValue());
                jar.closeEntry();
            }
        }
    }
}
