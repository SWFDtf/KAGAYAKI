package de.swfdtf.core;

import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginSecurityException;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleReader;
import java.lang.module.ModuleReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Statischer Bytecode-Verifier für isolierte Plugins ({@code #2823}).
 *
 * <p>Liest den Konstantenpool jeder {@code .class}-Datei eines Plugin-Moduls (eigener Parser nach JVMS §4.4, ohne
 * ASM) und gleicht alle Klassen-, Methoden-, Feld- und Methoden-Handle-Referenzen mit einer Regeltabelle ab
 * (z. B. {@code java/nio/file/Files} → {@code fs.read}, {@code java/net/Socket} → {@code net.http}). Jede
 * Referenz, deren Capability das Manifest nicht gewährt, führt beim Laden zu einer {@link PluginSecurityException}
 * — bevor eine einzige Plugin-Klasse definiert wird. Reflexive Zugriffe über Zeichenketten (z. B.
 * {@code Class.forName("java.net.Socket")}) erkennt eine reine Konstantenpool-Analyse nicht; sie werden über
 * die Klassenlader-Isolation und die Capability-Proxys der Host-Dienste begrenzt.</p>
 */
public final class PluginBytecodeVerifier {

    /**
     * Eine gefundene, nicht gewährte Referenz.
     *
     * @param className  interne Name der verweisenden Klasse (z. B. {@code plugin/a/Main})
     * @param owner      interner Name der referenzierten Klasse
     * @param member     Name des referenzierten Members oder {@code null} bei reiner Klassenreferenz
     * @param capability benötigte Capability
     */
    public record Violation(String className, String owner, String member, PluginCapability capability) {

        /**
         * Liefert eine lesbare Beschreibung.
         *
         * @return Beschreibung, z. B. {@code plugin/a/Main -> java/net/Socket.<init> erfordert net.http}
         */
        public String describe() {
            return className + " -> " + owner + (member == null ? "" : "." + member)
                    + " erfordert " + capability.id();
        }
    }

    private record Rule(String owner, Set<String> members, PluginCapability capability) {

        boolean matches(String refOwner, String refMember) {
            boolean ownerMatch = owner.endsWith("/") ? refOwner.startsWith(owner) : owner.equals(refOwner);
            if (!ownerMatch) {
                return false;
            }
            return members.isEmpty() || (refMember != null && members.contains(refMember));
        }
    }

    /** Regeltabelle; Member-spezifische Regeln stehen vor Klassenregeln desselben Typs. */
    private static final List<Rule> RULES = List.of(
            new Rule("java/nio/file/Files", Set.of("write", "writeString", "newOutputStream", "newBufferedWriter",
                    "delete", "deleteIfExists", "createFile", "createDirectory", "createDirectories",
                    "createTempFile", "createTempDirectory", "copy", "move", "setAttribute",
                    "setLastModifiedTime", "setPosixFilePermissions", "setOwner", "createLink",
                    "createSymbolicLink"), PluginCapability.FS_WRITE),
            classRule("java/nio/file/Files", PluginCapability.FS_READ),
            classRule("java/io/FileInputStream", PluginCapability.FS_READ),
            classRule("java/io/FileReader", PluginCapability.FS_READ),
            classRule("java/io/RandomAccessFile", PluginCapability.FS_READ),
            classRule("java/nio/channels/FileChannel", PluginCapability.FS_READ),
            classRule("java/nio/channels/AsynchronousFileChannel", PluginCapability.FS_READ),
            classRule("java/nio/file/spi/FileSystemProvider", PluginCapability.FS_READ),
            classRule("java/io/FileOutputStream", PluginCapability.FS_WRITE),
            classRule("java/io/FileWriter", PluginCapability.FS_WRITE),
            new Rule("java/io/File", Set.of("list", "listFiles", "exists", "length", "isFile", "isDirectory",
                    "lastModified", "canRead"), PluginCapability.FS_READ),
            new Rule("java/io/File", Set.of("delete", "deleteOnExit", "mkdir", "mkdirs", "renameTo",
                    "createNewFile", "createTempFile", "setWritable", "setReadable", "setExecutable",
                    "setLastModified"), PluginCapability.FS_WRITE),
            classRule("java/net/Socket", PluginCapability.NET_HTTP),
            classRule("java/net/ServerSocket", PluginCapability.NET_HTTP),
            classRule("java/net/DatagramSocket", PluginCapability.NET_HTTP),
            classRule("java/net/MulticastSocket", PluginCapability.NET_HTTP),
            classRule("java/net/URLConnection", PluginCapability.NET_HTTP),
            classRule("java/net/HttpURLConnection", PluginCapability.NET_HTTP),
            classRule("java/net/http/", PluginCapability.NET_HTTP),
            classRule("javax/net/", PluginCapability.NET_HTTP),
            classRule("java/nio/channels/SocketChannel", PluginCapability.NET_HTTP),
            classRule("java/nio/channels/ServerSocketChannel", PluginCapability.NET_HTTP),
            classRule("java/nio/channels/DatagramChannel", PluginCapability.NET_HTTP),
            classRule("java/nio/channels/AsynchronousSocketChannel", PluginCapability.NET_HTTP),
            classRule("java/nio/channels/AsynchronousServerSocketChannel", PluginCapability.NET_HTTP),
            new Rule("java/net/URL", Set.of("openConnection", "openStream", "getContent"),
                    PluginCapability.NET_HTTP),
            classRule("javax/sound/sampled/TargetDataLine", PluginCapability.AUDIO_CAPTURE),
            new Rule("javax/sound/sampled/AudioSystem", Set.of("getTargetDataLine"),
                    PluginCapability.AUDIO_CAPTURE),
            new Rule("org/lwjgl/openal/ALC11", Set.of("alcCaptureOpenDevice", "alcCaptureStart",
                    "alcCaptureSamples"), PluginCapability.AUDIO_CAPTURE),
            classRule("java/lang/foreign/", PluginCapability.FFI_NATIVE),
            classRule("sun/misc/Unsafe", PluginCapability.FFI_NATIVE),
            classRule("jdk/internal/", PluginCapability.FFI_NATIVE),
            classRule("java/lang/ProcessBuilder", PluginCapability.FFI_NATIVE),
            new Rule("java/lang/System", Set.of("load", "loadLibrary"), PluginCapability.FFI_NATIVE),
            new Rule("java/lang/Runtime", Set.of("load", "loadLibrary", "exec"), PluginCapability.FFI_NATIVE)
    );

    private static final int CLASS_MAGIC = 0xCAFEBABE;

    private PluginBytecodeVerifier() {
    }

    private static Rule classRule(String owner, PluginCapability capability) {
        return new Rule(owner, Set.of(), capability);
    }

    /**
     * Analysiert eine Klassendatei und liefert alle Referenzen, die eine nicht gewährte Capability erfordern.
     *
     * @param classBytes Inhalt der {@code .class}-Datei
     * @param granted    gewährte Capabilities
     * @return Verstöße in Konstantenpool-Reihenfolge (leer, wenn zulässig)
     * @throws IOException wenn die Klassendatei beschädigt ist
     */
    public static List<Violation> scan(byte[] classBytes, Set<PluginCapability> granted) throws IOException {
        Objects.requireNonNull(classBytes, "classBytes");
        Objects.requireNonNull(granted, "granted");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes));
        if (in.readInt() != CLASS_MAGIC) {
            throw new IOException("Keine gültige Klassendatei (Magic fehlt)");
        }
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        String[] utf8 = new String[count];
        int[] tags = new int[count];
        int[] refA = new int[count];
        int[] refB = new int[count];
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            tags[i] = tag;
            switch (tag) {
                case 1 -> utf8[i] = in.readUTF();
                case 3, 4 -> in.readInt();
                case 5, 6 -> {
                    in.readLong();
                    i++;
                }
                case 7, 8, 16, 19, 20 -> refA[i] = in.readUnsignedShort();
                case 9, 10, 11, 12, 17, 18 -> {
                    refA[i] = in.readUnsignedShort();
                    refB[i] = in.readUnsignedShort();
                }
                case 15 -> {
                    in.readUnsignedByte();
                    refA[i] = in.readUnsignedShort();
                }
                default -> throw new IOException("Unbekanntes Konstantenpool-Tag " + tag + " an Index " + i);
            }
        }
        in.readUnsignedShort();
        int thisClass = in.readUnsignedShort();
        String className = classNameAt(utf8, tags, refA, thisClass);

        List<Violation> violations = new ArrayList<>();
        for (int i = 1; i < count; i++) {
            String owner;
            String member;
            if (tags[i] == 7) {
                owner = stripArray(utf8[refA[i]]);
                member = null;
            } else if (tags[i] == 9 || tags[i] == 10 || tags[i] == 11) {
                owner = stripArray(classNameAt(utf8, tags, refA, refA[i]));
                member = utf8[refA[refB[i]]];
            } else {
                continue;
            }
            for (Rule rule : RULES) {
                if (!granted.contains(rule.capability()) && rule.matches(owner, member)) {
                    violations.add(new Violation(className, owner, member, rule.capability()));
                    break;
                }
            }
        }
        return Collections.unmodifiableList(violations);
    }

    /**
     * Prüft eine Klassendatei und wirft beim ersten Verstoß.
     *
     * @param pluginId   Kennung des Plugins (für die Fehlermeldung)
     * @param classBytes Inhalt der {@code .class}-Datei
     * @param granted    gewährte Capabilities
     * @throws IOException             wenn die Klassendatei beschädigt ist
     * @throws PluginSecurityException wenn eine nicht gewährte Capability referenziert wird
     */
    public static void verifyClass(String pluginId, byte[] classBytes, Set<PluginCapability> granted)
            throws IOException {
        List<Violation> violations = scan(classBytes, granted);
        if (!violations.isEmpty()) {
            Violation first = violations.get(0);
            throw new PluginSecurityException(pluginId, first.capability(),
                    "Plugin '" + pluginId + "' blockiert: " + first.describe()
                            + " (nicht im Manifest gewährt)");
        }
    }

    /**
     * Prüft alle Klassendateien eines Moduls (inklusive versionierter Einträge von Multi-Release-JARs).
     *
     * @param pluginId Kennung des Plugins
     * @param module   aufgelöste Modulreferenz
     * @param granted  gewährte Capabilities
     * @return Anzahl geprüfter Klassendateien
     * @throws IOException             wenn das Modul nicht gelesen werden kann
     * @throws PluginSecurityException beim ersten Verstoß
     */
    public static int verifyModule(String pluginId, ModuleReference module, Set<PluginCapability> granted)
            throws IOException {
        int checked = 0;
        try (ModuleReader reader = module.open()) {
            List<String> entries = reader.list().filter(n -> n.endsWith(".class")).sorted().toList();
            for (String entry : entries) {
                byte[] bytes;
                try (InputStream stream = reader.open(entry).orElseThrow()) {
                    bytes = stream.readAllBytes();
                }
                verifyClass(pluginId, bytes, granted);
                checked++;
            }
        }
        return checked;
    }

    private static String classNameAt(String[] utf8, int[] tags, int[] refA, int index) throws IOException {
        if (index <= 0 || index >= tags.length || tags[index] != 7) {
            throw new IOException("Ungültige Klassenreferenz im Konstantenpool: " + index);
        }
        return utf8[refA[index]];
    }

    private static String stripArray(String name) {
        if (name == null || !name.startsWith("[")) {
            return name;
        }
        String element = name.replaceFirst("^\\[+", "");
        if (element.startsWith("L") && element.endsWith(";")) {
            return element.substring(1, element.length() - 1);
        }
        return element;
    }
}
