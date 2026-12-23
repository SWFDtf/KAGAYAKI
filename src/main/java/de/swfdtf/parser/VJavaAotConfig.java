package de.swfdtf.parser;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/**
 * Erzeugt eine {@code reflect-config.json} für GraalVM Native Image aus dem emittierten Bytecode ({@code #1125}):
 * die Klassen selbst, alle in ihrem Konstantenpool referenzierten Klassen und die Fassaden der Java-Bridges.
 */
public final class VJavaAotConfig {

    private static final Set<String> BRIDGES = Set.of("de.swfdtf.state.StateStore",
            "de.swfdtf.state.PersistentAccess", "de.swfdtf.core.EngineAPI", "de.swfdtf.graphics.SceneController",
            "de.swfdtf.parser.VJavaExecutable");

    private VJavaAotConfig() {
    }

    /**
     * Baut die Konfiguration.
     *
     * @param classFiles Class-File-Bytes aller emittierten Klassen
     * @return JSON-Array nach dem Format der {@code reflect-config.json}
     */
    public static String reflectConfig(Collection<byte[]> classFiles) {
        Set<String> names = new TreeSet<>(BRIDGES);
        classFiles.forEach(bytes -> names.addAll(classReferences(bytes)));
        JsonArray array = new JsonArray();
        for (String name : names) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", name);
            entry.addProperty("allPublicMethods", true);
            entry.addProperty("allDeclaredConstructors", true);
            array.add(entry);
        }
        return new GsonBuilder().setPrettyPrinting().create().toJson(array);
    }

    /** Klassennamen aus den {@code CONSTANT_Class}-Einträgen (JVMS 4.4). */
    static Set<String> classReferences(byte[] classFile) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(classFile))) {
            in.skipNBytes(8);
            int count = in.readUnsignedShort();
            String[] utf = new String[count];
            int[] classes = new int[count];
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> utf[i] = in.readUTF();
                    case 7 -> classes[i] = in.readUnsignedShort();
                    case 8, 16, 19, 20 -> in.skipNBytes(2);
                    case 15 -> in.skipNBytes(3);
                    case 5, 6 -> {
                        in.skipNBytes(8);
                        i++;
                    }
                    default -> in.skipNBytes(4);
                }
            }
            Set<String> out = new TreeSet<>();
            for (int index : classes) {
                if (index > 0 && !utf[index].startsWith("[")) {
                    out.add(utf[index].replace('/', '.'));
                }
            }
            return out;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
