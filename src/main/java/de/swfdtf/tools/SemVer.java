package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SemVer-2.0.0-Versionen und -Bereiche für den Mod-/Plugin-Resolver ({@code #2825}).
 *
 * <p>Bereichssyntax (npm-kompatible Teilmenge): {@code *}/{@code x}, exakte Versionen ({@code 1.2.3},
 * {@code =1.2.3}), Vergleiche ({@code >}, {@code >=}, {@code <}, {@code <=}), {@code ^1.2.3}, {@code ~1.2.3},
 * Teilversionen ({@code 1}, {@code 1.2}, {@code 1.x}), Bindestrich-Bereiche ({@code 1.0.0 - 2.0.0}),
 * Leerzeichen = UND, {@code ||} = ODER. Vorabversionen ({@code 1.0.0-beta}) erfüllen einen Bereich nur, wenn ein
 * Vergleich desselben UND-Blocks eine Vorabversion mit gleichem {@code major.minor.patch} nennt (npm-Regel).</p>
 */
public final class SemVer {

    private static final String PRE_ID = "(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)";
    private static final Pattern VERSION = Pattern.compile(
            "^v?(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)"
                    + "(?:-(" + PRE_ID + "(?:\\." + PRE_ID + ")*))?"
                    + "(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?$");
    private static final Pattern PARTIAL = Pattern.compile(
            "^v?(\\d+|[xX*])(?:\\.(\\d+|[xX*]))?(?:\\.(\\d+|[xX*]))?(?:-([0-9A-Za-z.-]+))?(?:\\+[0-9A-Za-z.-]+)?$");

    private SemVer() {
    }

    /**
     * Eine SemVer-2.0.0-Version. Die Ordnung folgt der SemVer-Präzedenz (§11); Build-Metadaten haben dort keine
     * Präzedenz und dienen hier nur als letzter, deterministischer Gleichstandsbrecher.
     *
     * @param major      Hauptversion
     * @param minor      Nebenversion
     * @param patch      Patch-Version
     * @param prerelease Vorabkennungen (leer = Release)
     * @param build      Build-Metadaten (leer = keine)
     */
    public record Version(int major, int minor, int patch, List<String> prerelease, String build)
            implements Comparable<Version> {

        /**
         * Validiert und kopiert die Felder.
         *
         * @param major      Hauptversion
         * @param minor      Nebenversion
         * @param patch      Patch-Version
         * @param prerelease Vorabkennungen
         * @param build      Build-Metadaten
         */
        public Version {
            if (major < 0 || minor < 0 || patch < 0) {
                throw new IllegalArgumentException("Negative Versionsnummer");
            }
            prerelease = List.copyOf(prerelease);
            build = Objects.requireNonNullElse(build, "");
        }

        /**
         * Parst eine vollständige SemVer-Version (optional mit führendem {@code v}).
         *
         * @param text Versionstext, z. B. {@code 1.4.0-rc.1+build.7}
         * @return Version
         * @throws IllegalArgumentException wenn der Text keine gültige SemVer-Version ist
         */
        public static Version parse(String text) {
            Matcher m = VERSION.matcher(text.trim());
            if (!m.matches()) {
                throw new IllegalArgumentException("Keine gültige SemVer-2.0.0-Version: " + text);
            }
            List<String> pre = m.group(4) == null ? List.of() : List.of(m.group(4).split("\\."));
            return new Version(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)), pre, m.group(5) == null ? "" : m.group(5));
        }

        /**
         * Liefert, ob es sich um eine Vorabversion handelt.
         *
         * @return {@code true} bei Vorabkennungen
         */
        public boolean isPrerelease() {
            return !prerelease.isEmpty();
        }

        @Override
        public int compareTo(Version o) {
            int c = Integer.compare(major, o.major);
            if (c == 0) {
                c = Integer.compare(minor, o.minor);
            }
            if (c == 0) {
                c = Integer.compare(patch, o.patch);
            }
            if (c == 0) {
                c = comparePrerelease(prerelease, o.prerelease);
            }
            return c != 0 ? c : build.compareTo(o.build);
        }

        /**
         * Vergleicht nach SemVer-Präzedenz ohne Build-Metadaten.
         *
         * @param o andere Version
         * @return Vergleichsergebnis
         */
        public int comparePrecedence(Version o) {
            return new Version(major, minor, patch, prerelease, "").compareTo(
                    new Version(o.major, o.minor, o.patch, o.prerelease, ""));
        }

        @Override
        public String toString() {
            return major + "." + minor + "." + patch + (prerelease.isEmpty() ? "" : "-" + String.join(".", prerelease))
                    + (build.isEmpty() ? "" : "+" + build);
        }

        private static int comparePrerelease(List<String> a, List<String> b) {
            if (a.isEmpty() || b.isEmpty()) {
                return Boolean.compare(a.isEmpty(), b.isEmpty());
            }
            for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
                String x = a.get(i);
                String y = b.get(i);
                boolean xn = x.chars().allMatch(Character::isDigit);
                boolean yn = y.chars().allMatch(Character::isDigit);
                int c;
                if (xn && yn) {
                    c = new java.math.BigInteger(x).compareTo(new java.math.BigInteger(y));
                } else if (xn != yn) {
                    c = xn ? -1 : 1;
                } else {
                    c = x.compareTo(y);
                }
                if (c != 0) {
                    return c;
                }
            }
            return Integer.compare(a.size(), b.size());
        }
    }

    private record Comparator(String op, Version version) {

        boolean test(Version v) {
            int c = v.comparePrecedence(version);
            return switch (op) {
                case ">" -> c > 0;
                case ">=" -> c >= 0;
                case "<" -> c < 0;
                case "<=" -> c <= 0;
                default -> c == 0;
            };
        }
    }

    /**
     * Ein SemVer-Bereich (ODER über UND-Blöcke von Vergleichen); unveränderlich, Gleichheit über den Quelltext.
     */
    public static final class Range {

        private final String source;
        private final List<List<Comparator>> blocks;

        private Range(String source, List<List<Comparator>> blocks) {
            this.source = source;
            this.blocks = blocks.stream().map(List::copyOf).toList();
        }

        /**
         * Parst einen Bereich.
         *
         * @param text Bereichstext, z. B. {@code ^1.2.0 || >=2.1.0 <3.0.0}
         * @return Bereich
         * @throws IllegalArgumentException bei ungültiger Syntax
         */
        public static Range parse(String text) {
            String trimmed = text.trim();
            List<List<Comparator>> blocks = new ArrayList<>();
            for (String alternative : trimmed.split("\\|\\|", -1)) {
                blocks.add(parseBlock(alternative.trim(), text));
            }
            return new Range(trimmed.isEmpty() ? "*" : trimmed, blocks);
        }

        /**
         * Prüft, ob eine Version im Bereich liegt.
         *
         * @param version Version
         * @return {@code true}, wenn mindestens ein UND-Block erfüllt ist
         */
        public boolean contains(Version version) {
            for (List<Comparator> block : blocks) {
                boolean all = true;
                boolean prereleaseAllowed = !version.isPrerelease();
                for (Comparator comparator : block) {
                    all &= comparator.test(version);
                    Version cv = comparator.version();
                    if (cv.isPrerelease() && cv.major() == version.major() && cv.minor() == version.minor()
                            && cv.patch() == version.patch()) {
                        prereleaseAllowed = true;
                    }
                }
                if (all && prereleaseAllowed) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Liefert den Originaltext.
         *
         * @return Bereichstext
         */
        public String source() {
            return source;
        }

        @Override
        public String toString() {
            return source;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Range r && r.source.equals(source);
        }

        @Override
        public int hashCode() {
            return source.hashCode();
        }

        private static List<Comparator> parseBlock(String block, String full) {
            List<Comparator> out = new ArrayList<>();
            if (block.isEmpty() || block.equals("*") || block.equalsIgnoreCase("x")) {
                return out;
            }
            Matcher hyphen = Pattern.compile("^(\\S+)\\s+-\\s+(\\S+)$").matcher(block);
            if (hyphen.matches()) {
                out.addAll(expand(">=", hyphen.group(1), full));
                out.addAll(expand("<=", hyphen.group(2), full));
                return out;
            }
            Matcher tokens = Pattern.compile("(\\^|~|>=|<=|>|<|=)?\\s*([^\\s<>=^~]+)").matcher(block);
            int consumed = 0;
            while (tokens.find()) {
                if (!block.substring(consumed, tokens.start()).isBlank()) {
                    throw new IllegalArgumentException("Ungültiger SemVer-Bereich: " + full);
                }
                consumed = tokens.end();
                out.addAll(expand(tokens.group(1) == null ? "" : tokens.group(1), tokens.group(2), full));
            }
            if (!block.substring(consumed).isBlank()) {
                throw new IllegalArgumentException("Ungültiger SemVer-Bereich: " + full);
            }
            return out;
        }

        private static List<Comparator> expand(String op, String partialText, String full) {
            Matcher m = PARTIAL.matcher(partialText);
            if (!m.matches()) {
                throw new IllegalArgumentException("Ungültige Version in SemVer-Bereich: " + full);
            }
            Integer major = number(m.group(1));
            Integer minor = number(m.group(2));
            Integer patch = number(m.group(3));
            List<String> pre = m.group(4) == null ? List.of() : List.of(m.group(4).split("\\."));
            if (major == null) {
                return op.equals("<") || op.equals(">") ? List.of(new Comparator("<", v(0, 0, 0)))
                        : List.of();
            }
            int mi = minor == null ? 0 : minor;
            int pa = patch == null ? 0 : patch;
            Version base = new Version(major, mi, pa, patch == null ? List.of() : pre, "");
            Version nextPartial = minor == null ? v(major + 1, 0, 0) : patch == null ? v(major, mi + 1, 0) : null;
            return switch (op) {
                case "^" -> {
                    Version upper = major > 0 ? v(major + 1, 0, 0)
                            : minor == null ? v(1, 0, 0)
                            : mi > 0 ? v(0, mi + 1, 0)
                            : patch == null ? v(0, 1, 0) : v(0, 0, pa + 1);
                    yield List.of(new Comparator(">=", base), new Comparator("<", zeroPre(upper)));
                }
                case "~" -> List.of(new Comparator(">=", base),
                        new Comparator("<", zeroPre(minor == null ? v(major + 1, 0, 0) : v(major, mi + 1, 0))));
                case ">" -> List.of(new Comparator(nextPartial == null ? ">" : ">=",
                        nextPartial == null ? base : nextPartial));
                case ">=" -> List.of(new Comparator(">=", base));
                case "<" -> List.of(new Comparator("<", nextPartial == null ? base : zeroPre(base)));
                case "<=" -> nextPartial == null ? List.of(new Comparator("<=", base))
                        : List.of(new Comparator("<", zeroPre(nextPartial)));
                default -> nextPartial == null ? List.of(new Comparator("=", base))
                        : List.of(new Comparator(">=", base), new Comparator("<", zeroPre(nextPartial)));
            };
        }

        private static Integer number(String s) {
            return s == null || s.equalsIgnoreCase("x") || s.equals("*") ? null : Integer.valueOf(s);
        }

        private static Version v(int major, int minor, int patch) {
            return new Version(major, minor, patch, List.of(), "");
        }

        private static Version zeroPre(Version v) {
            // Obergrenzen schließen Vorabversionen der nächsten Hauptlinie aus (npm-Semantik "<2.0.0-0").
            return new Version(v.major(), v.minor(), v.patch(), v.isPrerelease() ? v.prerelease() : List.of("0"),
                    "");
        }
    }
}
