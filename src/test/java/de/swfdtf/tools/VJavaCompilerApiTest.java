package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link VJavaCompilerApi} ({@code #5345}).
 *
 * <p>Die Kompatibilitätsprüfung ersetzt japicmp, das hier nicht als Abhängigkeit eingebunden ist: Jede Zeile der
 * eingecheckten Basislinie {@code api/vjava-compiler-api-1.0.0.txt} muss in der aktuellen Klasse weiterhin existieren.
 * Neue Methoden sind in Minor-Versionen erlaubt, entfernte oder geänderte Signaturen nicht.</p>
 */
class VJavaCompilerApiTest {

    private static final String VALID =
            "define lena = Character(\"Lena\")\nlabel start:\n    lena \"Hallo\"\n    return\n";

    @Test
    void formatIstIdempotentUndEntferntLeerraum() {
        String messy = "label start:\r\n\tsay \"Hallo\"   \r\n\r\n\r\n\r\n\tend  \r\n";
        String once = VJavaCompilerApi.format(messy);
        assertFalse(once.contains("\r"));
        assertFalse(once.contains("\t"));
        assertEquals(once, VJavaCompilerApi.format(once));
        assertEquals(once, VJavaCompilerApi.format(once, FormatterConfig.DEFAULTS));
    }

    @Test
    void gueltigerQuelltextHatKeineSyntaxfehler() {
        assertTrue(VJavaCompilerApi.syntaxErrors(Path.of("start.vjava"), VALID).isEmpty());
        assertNotNull(VJavaCompilerApi.parse(Path.of("start.vjava"), VALID));
    }

    @Test
    void ungueltigerQuelltextLiefertFehlermeldungStattAusnahme() {
        List<String> errors = VJavaCompilerApi.syntaxErrors(Path.of("kaputt.vjava"), "label start\n    say\n");
        assertFalse(errors.isEmpty());
        assertFalse(errors.get(0).isBlank());
    }

    @Test
    void nullArgumenteWerdenAbgelehnt() {
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class,
                () -> VJavaCompilerApi.format(null));
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class,
                () -> VJavaCompilerApi.parse(null, VALID));
    }

    @Test
    void apiVersionFolgtSemanticVersioningMitMajorEins() {
        assertEquals(1, VJavaCompilerApi.API_VERSION.major());
        assertEquals(0, VJavaCompilerApi.API_VERSION.minor());
    }

    @Test
    void keineBreakingChangesGegenDieBasislinie() throws IOException {
        Set<String> current = currentSignatures();
        List<String> baseline = readBaseline();
        assertFalse(baseline.isEmpty(), "Basislinie leer");
        List<String> removed = baseline.stream().filter(line -> !current.contains(line)).toList();
        assertTrue(removed.isEmpty(), "Breaking-Change: entfernt oder geändert: " + removed);
    }

    private static Set<String> currentSignatures() {
        return Arrays.stream(VJavaCompilerApi.class.getDeclaredMethods())
                .filter(m -> Modifier.isPublic(m.getModifiers()))
                .map(VJavaCompilerApiTest::signature)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String signature(Method method) {
        String params = Arrays.stream(method.getParameterTypes())
                .map(Class::getName)
                .collect(Collectors.joining(","));
        return Modifier.toString(method.getModifiers()) + " " + method.getReturnType().getName()
                + " " + method.getName() + "(" + params + ")";
    }

    private static List<String> readBaseline() throws IOException {
        try (InputStream in = VJavaCompilerApiTest.class.getResourceAsStream("/api/vjava-compiler-api-1.0.0.txt")) {
            assertNotNull(in, "Basislinie fehlt im Klassenpfad");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
            }
        }
    }
}
