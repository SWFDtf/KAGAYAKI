package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code DeterministicMath}, Collections und Bytecode-Check {@code KDET001} ({@code #2247}). */
class DeterministicMathGuardTest {

    /** Verstößt mehrfach: Feld-HashMap, lokales HashSet, forEach-Lambda, Stream, HashMap-Rückgabewert. */
    @Deterministic
    static final class UnsortedIterations {
        private final Map<String, Integer> scores = new HashMap<>();
        private HashSet<String> typedField = new HashSet<>();

        int sumFieldMap() {
            int sum = 0;
            for (Map.Entry<String, Integer> entry : scores.entrySet()) {
                sum += entry.getValue();
            }
            return sum;
        }

        List<String> localSet(List<String> input) {
            Set<String> seen = new HashSet<>(input);
            List<String> out = new ArrayList<>();
            for (String s : seen) {
                out.add(s);
            }
            return out;
        }

        void lambda(List<String> sink) {
            scores.forEach((k, v) -> sink.add(k));
        }

        long stream() {
            return typedField.stream().count();
        }

        int returned() {
            return build().values().size();
        }

        static HashMap<String, Integer> build() {
            return new HashMap<>();
        }
    }

    /** Erlaubt: Lookups auf HashMap, Iteration über LinkedHashMap und sortierte Schlüssel. */
    @Deterministic
    static final class OrderedIterations {
        private final Map<String, Integer> lookup = new HashMap<>();
        private final Map<String, Integer> ordered = new LinkedHashMap<>();

        int sum() {
            int sum = lookup.getOrDefault("x", 0) + lookup.size();
            for (Map.Entry<String, Integer> entry : ordered.entrySet()) {
                sum += entry.getValue();
            }
            for (String key : DeterministicCollections.sortedKeys(lookup)) {
                sum += key.length();
            }
            return sum;
        }
    }

    /** Ohne {@code @Deterministic} wird nicht geprüft. */
    static final class NotAnnotated {
        private final Set<String> set = new HashSet<>();

        int count() {
            int n = 0;
            for (String s : set) {
                n += s.length();
            }
            return n;
        }
    }

    @Test
    void kdet001ReportsEveryUnsortedHashIterationInDeterministicClass() throws IOException {
        List<DeterministicMathGuard.Violation> violations =
                DeterministicMathGuard.scan(bytes(UnsortedIterations.class));
        List<String> methods = violations.stream().map(DeterministicMathGuard.Violation::method).toList();
        violations.forEach(v -> System.out.println(v.describe()));
        assertTrue(violations.stream().allMatch(v -> v.rule().equals(DeterministicMathGuard.KDET001)));
        assertTrue(methods.contains("sumFieldMap"), methods.toString());
        assertTrue(methods.contains("localSet"), methods.toString());
        assertTrue(methods.contains("lambda"), methods.toString());
        assertTrue(methods.contains("stream"), methods.toString());
        assertTrue(methods.contains("returned"), methods.toString());
        assertEquals(5, violations.size(), violations.toString());
    }

    @Test
    void orderedIterationsAndUnannotatedClassesPass() throws IOException {
        assertEquals(List.of(), DeterministicMathGuard.scan(bytes(OrderedIterations.class)));
        assertEquals(List.of(), DeterministicMathGuard.scan(bytes(NotAnnotated.class)));
    }

    @Test
    void requireCleanFailsTheBuildWithKdet001(@TempDir Path dir) throws IOException {
        Files.write(dir.resolve("Bad.class"), bytes(UnsortedIterations.class));
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> DeterministicMathGuard.requireClean(dir));
        assertTrue(failure.getMessage().contains("KDET001"), failure.getMessage());
    }

    /** Build-Gate: Alle {@code @Deterministic}-Produktionsklassen sind frei von KDET001 (Teil von {@code check}). */
    @Test
    void productionDeterministicClassesAreClean() throws IOException, URISyntaxException {
        Path mainClasses = Path.of(DeterministicMath.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertTrue(Files.isDirectory(mainClasses), mainClasses.toString());
        DeterministicMathGuard.requireClean(mainClasses);
        assertTrue(DeterministicMathGuard.scan(bytes(RollingStateHasher.class)).isEmpty());
    }

    @Test
    void deterministicMathMatchesStrictMathAndCollectionsKeepOrder() {
        for (double x = -10; x <= 10; x += 0.37) {
            assertEquals(Double.doubleToRawLongBits(StrictMath.sin(x)),
                    Double.doubleToRawLongBits(DeterministicMath.sin(x)));
            assertEquals(Double.doubleToRawLongBits(StrictMath.atan2(x, 1.5)),
                    Double.doubleToRawLongBits(DeterministicMath.atan2(x, 1.5)));
        }
        assertEquals(-90.0, DeterministicMath.wrapDegrees(270.0));
        assertEquals(180.0, DeterministicMath.wrapDegrees(-180.0));
        Map<String, Integer> map = DeterministicCollections.newMap();
        for (String key : List.of("zeta", "alpha", "mid", "beta")) {
            map.put(key, key.length());
        }
        assertEquals(List.of("zeta", "alpha", "mid", "beta"), new ArrayList<>(map.keySet()));
        assertEquals(List.of("alpha", "beta", "mid", "zeta"), DeterministicCollections.sortedKeys(map));
        assertEquals(List.of("c", "a", "b"),
                new ArrayList<>(DeterministicCollections.linkedCopy(List.of("c", "a", "b"))));
    }

    @Test
    void instructionDecoderHandlesArgumentDescriptors() {
        assertEquals(0, DeterministicMathGuard.argumentCount("()V"));
        assertEquals(4, DeterministicMathGuard.argumentCount("(J[[Ljava/lang/String;ID)Ljava/util/HashMap;"));
    }

    private static byte[] bytes(Class<?> type) throws IOException {
        String resource = type.getName().substring(type.getPackageName().length() + 1) + ".class";
        try (InputStream in = type.getResourceAsStream(resource)) {
            return in.readAllBytes();
        }
    }
}
