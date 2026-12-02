package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #2249}: zur Compile-Zeit erzeugte, reflektionsfreie {@link BinaryCodec}-Adapter – 0 Reflection-Config-
 * Einträge, 1.000 Objekte in &lt; 0,5 ms.
 */
class SchemaRegistryCompilerTest {

    @SaveRecord
    record Item(@FieldId(1) String id, @FieldId(2) int count, @FieldId(3) boolean equipped) {
    }

    @SaveRecord
    record Hero(@FieldId(1) String name, @FieldId(2) long xp, @FieldId(3) float hp, @FieldId(4) double gold,
                @FieldId(5) Item mainItem, @FieldId(6) byte[] portraitHash, @FieldId(7) short level,
                @FieldId(8) char rank, @FieldId(9) byte flags) {
    }

    @SaveRecord
    record SettingsV1(@FieldId(1) int volume, @FieldId(3) double gamma) {
    }

    @SaveRecord
    record SettingsV2(@FieldId(1) int volume, @FieldId(2) String language, @FieldId(3) double gamma,
                      @FieldId(4) Item bonus) {
    }

    /**
     * Verweise, die Native Image eine Reflection-/Serialisierungs-Konfiguration abverlangen würden. Erlaubt bleibt
     * {@code invokedynamic} der String-Verkettung ({@code StringConcatFactory}), das Native Image selbst auflöst.
     */
    private static final List<String> REFLECTIVE_REFERENCES = List.of(
            "java/lang/reflect", "forName", "getDeclared", "newInstance", "getMethod", "getField",
            "Ljava/lang/invoke/MethodHandle;", "findVirtual", "findStatic", "findConstructor", "unreflect",
            "ObjectInputStream", "ObjectOutputStream", "sun/misc/Unsafe", "jdk/internal/misc/Unsafe",
            "java/lang/ClassLoader", "getRecordComponents", "ServiceLoader");

    private static Hero hero(int i) {
        return new Hero("Held-" + i, 1_000_000L * i, 0.5f * i, i * 1.25, new Item("apfel-" + (i % 17), i % 99,
                (i & 1) == 0), new byte[] {(byte) i, 2, 3, 4, 5, 6, 7, 8}, (short) (i % 300), (char) ('A' + i % 26),
                (byte) (i * 31));
    }

    private static void assertHeroEquals(Hero expected, Hero actual) {
        assertEquals(expected.name(), actual.name());
        assertEquals(expected.xp(), actual.xp());
        assertEquals(expected.hp(), actual.hp());
        assertEquals(expected.gold(), actual.gold());
        assertEquals(expected.mainItem(), actual.mainItem());
        assertArrayEquals(expected.portraitHash(), actual.portraitHash());
        assertEquals(expected.level(), actual.level());
        assertEquals(expected.rank(), actual.rank());
        assertEquals(expected.flags(), actual.flags());
    }

    @Test
    void generatedCodecsRoundTripAllSupportedTypes() {
        Hero hero = hero(42);
        Hero decoded = SchemaRegistryCompilerTest_HeroBinaryCodec.INSTANCE.fromBytes(
                SchemaRegistryCompilerTest_HeroBinaryCodec.INSTANCE.toBytes(hero));
        assertHeroEquals(hero, decoded);

        Hero sparse = new Hero(null, -5, -0.0f, Double.NaN, null, null, Short.MIN_VALUE, '￿', Byte.MIN_VALUE);
        Hero sparseBack = SchemaRegistryCompilerTest_HeroBinaryCodec.INSTANCE.fromBytes(
                SchemaRegistryCompilerTest_HeroBinaryCodec.INSTANCE.toBytes(sparse));
        assertNull(sparseBack.name());
        assertNull(sparseBack.mainItem());
        assertHeroEquals(sparse, sparseBack);
    }

    @Test
    void schemaEvolutionSkipsUnknownFieldsAndDefaultsMissingOnes() {
        SettingsV2 v2 = new SettingsV2(80, "de", 2.2, new Item("bonus", 1, true));
        SettingsV1 v1 = SchemaRegistryCompilerTest_SettingsV1BinaryCodec.INSTANCE.fromBytes(
                SchemaRegistryCompilerTest_SettingsV2BinaryCodec.INSTANCE.toBytes(v2));
        assertEquals(new SettingsV1(80, 2.2), v1);
        SettingsV2 upgraded = SchemaRegistryCompilerTest_SettingsV2BinaryCodec.INSTANCE.fromBytes(
                SchemaRegistryCompilerTest_SettingsV1BinaryCodec.INSTANCE.toBytes(v1));
        assertEquals(new SettingsV2(80, null, 2.2, null), upgraded);
    }

    @Test
    void nativeImageNeedsZeroReflectionConfigEntries() throws IOException {
        String config = resource(SchemaRegistryCompiler.REFLECT_CONFIG_RESOURCE);
        assertEquals("[]", config.strip(), "reflect-config.json muss leer sein");
        String index = resource(SchemaRegistryCompiler.INDEX_RESOURCE);
        assertTrue(index.contains("de.swfdtf.state.SchemaRegistryCompilerTest.Hero="
                + "de.swfdtf.state.SchemaRegistryCompilerTest_HeroBinaryCodec"));
        // Jeder erzeugte Codec im Index (auch fremder Testtypen) muss reflektionsfrei sein.
        List<String> codecs = index.strip().lines().map(line -> line.substring(line.indexOf('=') + 1)).toList();
        assertTrue(codecs.size() >= 4);
        for (String codec : codecs) {
            String constants = classFileText(codec);
            for (String forbidden : REFLECTIVE_REFERENCES) {
                assertFalse(constants.contains(forbidden), codec + " referenziert " + forbidden);
            }
        }

        List<Class<?>> runtimePath = List.of(SchemaRegistryCompilerTest_HeroBinaryCodec.class,
                SchemaRegistryCompilerTest_ItemBinaryCodec.class,
                SchemaRegistryCompilerTest_SettingsV1BinaryCodec.class,
                SchemaRegistryCompilerTest_SettingsV2BinaryCodec.class,
                BinaryCodec.class, BinaryCodec.Writer.class, BinaryCodec.Reader.class);
        for (Class<?> type : runtimePath) {
            String constants = classFileText(type);
            for (String forbidden : REFLECTIVE_REFERENCES) {
                assertFalse(constants.contains(forbidden), type.getName() + " referenziert " + forbidden);
            }
        }
        // Der Codec konstruiert den Record direkt über den kanonischen Konstruktor.
        assertTrue(classFileText(SchemaRegistryCompilerTest_HeroBinaryCodec.class).contains(
                "de/swfdtf/state/SchemaRegistryCompilerTest$Hero"));
        assertEquals("SchemaRegistryCompilerTest_HeroBinaryCodec", SchemaRegistryCompiler.codecSimpleName(
                "de.swfdtf.state.SchemaRegistryCompilerTest.Hero", "de.swfdtf.state"));
    }

    @Test
    void loadsThousandObjectsInUnderHalfAMillisecond() {
        BinaryCodec<Hero> codec = SchemaRegistryCompilerTest_HeroBinaryCodec.INSTANCE;
        BinaryCodec.Writer out = new BinaryCodec.Writer(128 * 1024);
        List<Hero> heroes = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) {
            Hero hero = hero(i);
            heroes.add(hero);
            codec.encode(hero, out);
        }
        byte[] blob = out.toByteArray();
        Hero[] loaded = new Hero[1_000];
        Runnable load = () -> {
            BinaryCodec.Reader in = new BinaryCodec.Reader(blob, 0, blob.length);
            for (int i = 0; i < loaded.length; i++) {
                loaded[i] = codec.decode(in);
            }
        };
        for (int i = 0; i < 3_000; i++) {
            load.run();
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 500; i++) {
            long t0 = System.nanoTime();
            load.run();
            best = Math.min(best, System.nanoTime() - t0);
        }
        for (int i = 0; i < loaded.length; i++) {
            assertHeroEquals(heroes.get(i), loaded[i]);
        }
        System.out.printf("SchemaRegistryCompiler: 1.000 Hero-Objekte (%d B) best-of-500 = %.1f µs "
                + "(harte Grenze aktiv: %b)%n", blob.length, best / 1_000.0, quietMachine());
        if (quietMachine()) {
            assertTrue(best < 500_000L, "Laden von 1.000 Objekten " + best + " ns ≥ 0,5 ms");
        }
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = SchemaRegistryCompilerTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in, "Ressource fehlt: " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String classFileText(Class<?> type) throws IOException {
        return classFileText(type.getName());
    }

    private static String classFileText(String binaryName) throws IOException {
        String path = binaryName.replace('.', '/') + ".class";
        try (InputStream in = SchemaRegistryCompilerTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}
