package de.swfdtf.core;

import de.swfdtf.parser.ScriptProfiler;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Locale-neutrales Parsen und Formatieren ({@code #5502}): Quellcode-Wächter gegen locale-abhängige Aufrufe und
 * Verhaltenstests unter türkischer, deutscher und arabischer Standard-Locale. Die vollständige Testsuite lässt sich
 * zusätzlich mit {@code ./gradlew test -PtestLocale=tr} bzw. {@code -PtestLocale=de} ausführen.
 */
class LocaleNeutralityTest {

    /** Aufrufe ohne explizite Locale, die vom Standard-Locale abhängen. */
    private static final Pattern LOCALE_SENSITIVE = Pattern.compile(
            "String\\.format\\((?!\\s*(?:java\\.util\\.)?Locale)"
                    + "|\\.printf\\((?!\\s*(?:java\\.util\\.)?Locale)"
                    + "|\\.toLowerCase\\(\\)|\\.toUpperCase\\(\\)|::toLowerCase|::toUpperCase"
                    + "|\\bnew Scanner\\("
                    + "|NumberFormat\\.get\\w+\\((?!\\s*\\w*[lL]ocale)"
                    + "|Locale\\.getDefault\\(");

    @Test
    void mainSourcesContainNoLocaleSensitiveCalls() throws IOException {
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                Matcher m = LOCALE_SENSITIVE.matcher(text);
                while (m.find()) {
                    int line = (int) text.substring(0, m.start()).chars().filter(c -> c == '\n').count() + 1;
                    offenders.add(file + ":" + line + " " + m.group());
                }
            }
        }
        assertTrue(offenders.isEmpty(), "Locale-abhängige Aufrufe (Locale.ROOT erzwingen): " + offenders);
    }

    @Test
    void commandPrefixesAreCaseFoldedWithRootLocaleUnderTurkish() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr"));
            PluginAndRuntimeLifecycleServices.PluginCommandRouter router =
                    new PluginAndRuntimeLifecycleServices.PluginCommandRouter();
            router.register(new FixedHandler("INFO"));
            // Türkisch würde "INFO".toLowerCase() zu "ınfo" machen (punktloses i).
            assertEquals(Optional.of("ok"), router.tryDispatch("info arg"));
            assertEquals(Optional.of("ok"), router.tryDispatch("INFO arg"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void numberFormattingUsesDotDecimalUnderGermanAndArabicDefaults() {
        Locale previous = Locale.getDefault();
        try {
            for (String tag : List.of("de", "tr", "ar", "fr")) {
                Locale.setDefault(Locale.forLanguageTag(tag));
                ScriptProfiler profiler = new ScriptProfiler();
                profiler.recordExecution("intro", 0, 1_500_000L);
                String report = profiler.formatReport();
                assertTrue(report.contains("total=1.500 ms"), tag + ": " + report);
            }
        } finally {
            Locale.setDefault(previous);
        }
    }

    private record FixedHandler(String prefix) implements PluginAndRuntimeLifecycleServices.PluginCommandHandler {
        @Override
        public Optional<String> execute(String rawArgs) {
            return Optional.of("ok");
        }
    }
}
