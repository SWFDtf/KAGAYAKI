package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Obfuskator an gewöhnlichen Klassen: Verhalten, Keep-Regeln, stabile Namen. */
class ClassObfuscatorTest {

    private static final Map<String, String> SOURCES = Map.of(
            "Start", """
                    package probe;

                    import java.util.ArrayList;
                    import java.util.List;
                    import java.util.function.Function;

                    public class Start {
                        interface Sprecher<T> { String sage(T wort); }
                        abstract static class Tier {
                            protected int zaehler = 1;
                            abstract String laut();
                            String ruf() { zaehler++; return laut() + zaehler; }
                        }
                        static class Hund extends Tier implements Sprecher<String>, Comparable<Hund> {
                            private final List<String> woerter = new ArrayList<>();
                            String laut() { return "wau"; }
                            public String sage(String wort) { woerter.add(wort); return wort + woerter.size(); }
                            public int compareTo(Hund other) { return 0; }
                            @Override public String toString() { return "Hund"; }
                        }
                        enum Farbe { ROT, BLAU }
                        record Paar<A>(A erstes, int zweites) { }
                        private int geheim = 41;

                        @de.swfdtf.game.Keep
                        public String lauf() {
                            Hund hund = new Hund();
                            Sprecher<String> direkt = hund;
                            Sprecher<Integer> lambda = zahl -> "n" + zahl;
                            Function<String, Integer> laenge = String::length;
                            Tier anonym = new Tier() {
                                String laut() { return "x" + geheim++; }
                            };
                            String farbe = switch (Farbe.valueOf("BLAU")) {
                                case ROT -> "r";
                                case BLAU -> "b";
                            };
                            Object wert = new Paar<>(farbe, 2);
                            String muster = wert instanceof Paar<?>(Object a, int b) ? a + "" + b : "";
                            return hund.ruf() + direkt.sage("hi") + lambda.sage(5) + laenge.apply("abc")
                                    + anonym.ruf() + geheim + farbe + muster + hund
                                    + Farbe.values().length + hund.compareTo(hund) + new Gegner().treffer();
                        }
                    }
                    """,
            "Basis", """
                    package probe;

                    public class Basis {
                        @de.swfdtf.game.Save public int leben = 3;
                        public int ungespeichert = 4;

                        @de.swfdtf.game.VJava public int treffer() { return --leben + ungespeichert; }
                    }
                    """,
            "Gegner", "package probe;\npublic class Gegner extends Basis { }\n",
            "Held", """
                    package probe;

                    @de.swfdtf.game.Keep public class Held { public int gold = 1; public void nimm() { gold++; } }
                    """,
            "Prinz", "package probe;\npublic class Prinz extends Held { public int krone = 1; }\n",
            "Takt", """
                    package probe;

                    public class Takt { @de.swfdtf.game.EveryFrame void tick() { } }
                    """);

    @Test
    void obfuscatedClassesBehaveTheSameAndKeepWhatIsNeeded(@TempDir Path temp) throws Exception {
        Map<String, byte[]> classes = compile(temp.resolve("a"), SOURCES);
        ClassObfuscator.Result result = obfuscate(classes);
        ClassLoader before = loader(classes);
        ClassLoader after = loader(result.classes());

        assertEquals(run(before), run(after));
        for (String name : result.classes().keySet()) {
            Class.forName(name, true, after).getDeclaredMethods();
        }
        assertNotNull(after.loadClass("probe.Basis").getField("leben"));
        after.loadClass("probe.Basis").getMethod("treffer");
        after.loadClass("probe.Gegner");
        after.loadClass("probe.Takt");
        after.loadClass("probe.Held").getMethod("nimm");
        assertNotNull(after.loadClass("probe.Prinz").getField("krone"));
        assertFalse(result.classes().containsKey("probe.Start$Hund"));
        assertEquals(List.of(), result.classes().keySet().stream().filter(n -> n.contains("Hund")).toList());
        String start = new String(result.classes().get("probe.Start"), StandardCharsets.ISO_8859_1);
        assertFalse(start.contains("geheim") || start.contains("Sprecher") || start.contains("LineNumberTable"));
    }

    @Test
    void namesStayStableWhenAClassIsAdded(@TempDir Path temp) throws Exception {
        Map<String, String> more = new LinkedHashMap<>(SOURCES);
        more.put("Neu", "package probe;\npublic class Neu { int neu; void machNeu() { } }\n");
        Map<String, String> first = obfuscate(compile(temp.resolve("a"), SOURCES)).classMapping();
        Map<String, String> second = obfuscate(compile(temp.resolve("b"), more)).classMapping();
        first.forEach((old, mapped) -> assertEquals(mapped, second.get(old), old));
    }

    private static ClassObfuscator.Result obfuscate(Map<String, byte[]> classes) {
        return ClassObfuscator.obfuscate(classes, Set.of(), ClassObfuscatorTest.class.getClassLoader());
    }

    private static String run(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> start = loader.loadClass("probe.Start");
        return (String) start.getMethod("lauf").invoke(start.getConstructor().newInstance());
    }

    private static ClassLoader loader(Map<String, byte[]> classes) {
        return new ClassLoader(ClassObfuscatorTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] bytes = classes.get(name);
                if (bytes == null) {
                    throw new ClassNotFoundException(name);
                }
                return defineClass(name, bytes, 0, bytes.length);
            }
        };
    }

    private static Map<String, byte[]> compile(Path work, Map<String, String> sources) throws IOException {
        Path out = Files.createDirectories(work.resolve("classes"));
        List<String> arguments = new ArrayList<>(List.of("-d", out.toString(), "-classpath",
                System.getProperty("java.class.path"), "-proc:none"));
        for (Map.Entry<String, String> source : sources.entrySet()) {
            Path file = work.resolve(source.getKey() + ".java");
            Files.writeString(file, source.getValue());
            arguments.add(file.toString());
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                arguments.toArray(String[]::new)));
        Map<String, byte[]> classes = new LinkedHashMap<>();
        try (Stream<Path> files = Files.walk(out)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String name = out.relativize(file).toString().replace('/', '.').replace('\\', '.');
                classes.put(name.substring(0, name.length() - ".class".length()), Files.readAllBytes(file));
            }
        }
        return classes;
    }
}
