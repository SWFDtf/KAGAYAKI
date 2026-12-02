package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Systemsprachen-Erkennung: ermittelt die bevorzugten Sprachen aus den OS-Einstellungen, {@code navigator.languages}
 * bzw. der Android-{@code LocaleList} und mappt sie auf vorhandene Spielübersetzungen ({@code #5449}).
 *
 * <p>Die Quelle ist über {@link Supplier} austauschbar; die Fabriken {@link #desktop(Map, Locale)},
 * {@link #browser(List)} und {@link #android(List)} liefern Quellen je Plattform. Das Mapping
 * {@link #match(List, Set)} bevorzugt je Wunschsprache (in Rangfolge) den exakten Tag, dann dieselbe Sprache mit
 * anderer Region und löst damit {@code de-AT} auf {@code de} auf. Zustandslos, thread-sicher.</p>
 */
public final class SystemLocaleProbe {

    private final Supplier<List<String>> source;

    /**
     * Erzeugt eine Erkennung.
     *
     * @param source liefert die bevorzugten Sprachen als BCP-47-Tags (wichtigste zuerst)
     */
    public SystemLocaleProbe(Supplier<List<String>> source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /**
     * Desktop-Quelle: POSIX-Variablen ({@code LANGUAGE}, {@code LC_ALL}, {@code LC_MESSAGES}, {@code LANG}), danach
     * die JVM-Standardsprache (unter Windows/macOS aus den OS-Einstellungen gespeist).
     *
     * @param env           Umgebungsvariablen
     * @param defaultLocale JVM-Standardsprache
     * @return Quelle
     */
    public static Supplier<List<String>> desktop(Map<String, String> env, Locale defaultLocale) {
        return () -> {
            Set<String> tags = new LinkedHashSet<>();
            addPosix(tags, env.get("LANGUAGE"), ':');
            addPosix(tags, env.get("LC_ALL"), ':');
            addPosix(tags, env.get("LC_MESSAGES"), ':');
            addPosix(tags, env.get("LANG"), ':');
            String javaTag = defaultLocale.toLanguageTag();
            if (!"und".equals(javaTag)) {
                tags.add(javaTag);
            }
            return List.copyOf(tags);
        };
    }

    /**
     * Browser-Quelle ({@code navigator.languages}).
     *
     * @param navigatorLanguages Wert von {@code navigator.languages}
     * @return Quelle
     */
    public static Supplier<List<String>> browser(List<String> navigatorLanguages) {
        List<String> copy = normalizeAll(navigatorLanguages);
        return () -> copy;
    }

    /**
     * Android-Quelle ({@code LocaleList.toLanguageTags()}, durch Komma getrennt).
     *
     * @param localeList Einträge der {@code LocaleList}
     * @return Quelle
     */
    public static Supplier<List<String>> android(List<String> localeList) {
        return browser(localeList);
    }

    /**
     * Bevorzugte Sprachen der Quelle.
     *
     * @return normalisierte BCP-47-Tags, wichtigste zuerst
     */
    public List<String> preferredLanguages() {
        return normalizeAll(source.get());
    }

    /**
     * Wählt die Übersetzung für die bevorzugten Sprachen.
     *
     * @param available vorhandene Spielübersetzungen (Sprach-Tags, z. B. {@code de}, {@code en-GB})
     * @return gewählte Übersetzung oder leer, wenn keine passt
     */
    public Optional<String> select(Set<String> available) {
        return match(preferredLanguages(), available);
    }

    /**
     * Mappt eine Rangfolge von Wunschsprachen auf vorhandene Übersetzungen.
     *
     * @param preferred Wunschsprachen, wichtigste zuerst
     * @param available vorhandene Übersetzungen
     * @return erste passende Übersetzung (Groß-/Kleinschreibung der Quelle bleibt erhalten) oder leer
     */
    public static Optional<String> match(List<String> preferred, Set<String> available) {
        for (String wish : normalizeAll(preferred)) {
            Optional<String> exact = find(available, wish, true);
            if (exact.isPresent()) {
                return exact;
            }
            Optional<String> sameLanguage = find(available, wish, false);
            if (sameLanguage.isPresent()) {
                return sameLanguage;
            }
        }
        return Optional.empty();
    }

    private static Optional<String> find(Set<String> available, String wish, boolean exact) {
        String wishLanguage = language(wish);
        // Deterministisch: kürzester Tag (reine Sprache) zuerst, dann alphabetisch.
        return available.stream().sorted((a, b) -> a.length() != b.length()
                        ? Integer.compare(a.length(), b.length()) : a.compareToIgnoreCase(b))
                .filter(candidate -> exact
                        ? normalize(candidate).equalsIgnoreCase(wish)
                        : language(normalize(candidate)).equalsIgnoreCase(wishLanguage))
                .findFirst();
    }

    private static String language(String tag) {
        int dash = tag.indexOf('-');
        return dash < 0 ? tag : tag.substring(0, dash);
    }

    private static void addPosix(Set<String> tags, String value, char separator) {
        if (value == null || value.isBlank()) {
            return;
        }
        for (String part : value.split(String.valueOf(separator))) {
            String tag = normalize(part);
            if (!tag.isEmpty() && !"c".equalsIgnoreCase(tag) && !"posix".equalsIgnoreCase(tag)) {
                tags.add(tag);
            }
        }
    }

    private static List<String> normalizeAll(List<String> raw) {
        List<String> out = new ArrayList<>();
        for (String item : raw) {
            String tag = normalize(item);
            if (!tag.isEmpty() && !out.contains(tag)) {
                out.add(tag);
            }
        }
        return List.copyOf(out);
    }

    // POSIX "de_AT.UTF-8@euro" und BCP 47 "de-AT" werden auf "de-AT" vereinheitlicht.
    private static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.strip();
        int cut = value.indexOf('.');
        if (cut >= 0) {
            value = value.substring(0, cut);
        }
        cut = value.indexOf('@');
        if (cut >= 0) {
            value = value.substring(0, cut);
        }
        return value.replace('_', '-');
    }
}
