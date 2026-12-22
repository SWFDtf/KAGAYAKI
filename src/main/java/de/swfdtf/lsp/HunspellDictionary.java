package de.swfdtf.lsp;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Leser für Hunspell-Wörterbücher ({@code .dic} mit optionaler {@code .aff}) in reinem Java ({@code #5318}).
 * Unterstützt werden {@code SET}, {@code FLAG long|num|UTF-8}, {@code AF}, {@code PFX}/{@code SFX} mit Bedingungen
 * und Kreuzprodukt, {@code NEEDAFFIX}, {@code FORBIDDENWORD} und {@code COMPOUNDFLAG}/{@code COMPOUNDMIN}.
 * Nicht unterstützt: zweistufige Suffixe und positionsgebundene Komposita ({@code COMPOUNDBEGIN} usw.).
 */
final class HunspellDictionary {

    private record Affix(boolean prefix, String flag, boolean cross, String strip, String add, Pattern condition) {
    }

    private final Map<String, Set<String>> words = new HashMap<>();
    private final List<Affix> prefixes = new ArrayList<>();
    private final List<Affix> suffixes = new ArrayList<>();
    private final List<String> aliases = new ArrayList<>();
    private String flagType = "";
    private String needAffix = "";
    private String forbidden = "";
    private String compoundFlag = "";
    private int compoundMin = 3;

    private HunspellDictionary() {
    }

    /**
     * Liest ein Wörterbuch aus den Dateiinhalten.
     *
     * @param aff Inhalt der {@code .aff}-Datei, leer ohne Affixe
     * @param dic Inhalt der {@code .dic}-Datei
     * @return Wörterbuch
     */
    static HunspellDictionary parse(byte[] aff, byte[] dic) {
        Charset charset = charsetOf(aff);
        HunspellDictionary out = new HunspellDictionary();
        out.readAffixes(new String(aff, charset));
        out.readWords(new String(dic, charset));
        return out;
    }

    private static Charset charsetOf(byte[] aff) {
        for (String line : new String(aff, StandardCharsets.ISO_8859_1).split("\n")) {
            if (line.startsWith("SET ")) {
                String name = line.substring(4).trim();
                String java = name.startsWith("ISO8859-") ? "ISO-8859-" + name.substring(8) : name;
                return Charset.isSupported(java) ? Charset.forName(java) : StandardCharsets.UTF_8;
            }
        }
        return StandardCharsets.UTF_8;
    }

    private void readAffixes(String aff) {
        Map<String, Boolean> cross = new HashMap<>();
        boolean aliasHeader = true;
        for (String line : aff.split("\n")) {
            String[] f = line.trim().split("\\s+");
            if (f.length < 2) {
                continue;
            }
            switch (f[0]) {
                case "FLAG" -> flagType = f[1];
                case "NEEDAFFIX" -> needAffix = f[1];
                case "FORBIDDENWORD" -> forbidden = f[1];
                case "COMPOUNDFLAG" -> compoundFlag = f[1];
                case "COMPOUNDMIN" -> compoundMin = Math.max(1, Integer.parseInt(f[1]));
                case "AF" -> {
                    if (aliasHeader) {
                        aliasHeader = false;
                    } else {
                        aliases.add(f[1]);
                    }
                }
                case "PFX", "SFX" -> {
                    boolean prefix = f[0].equals("PFX");
                    String key = f[0] + f[1];
                    if (!cross.containsKey(key)) {
                        cross.put(key, f.length > 2 && f[2].equals("Y"));
                    } else if (f.length >= 4) {
                        readRule(prefix, f, cross.get(key));
                    }
                }
                default -> {
                }
            }
        }
    }

    private void readRule(boolean prefix, String[] f, boolean cross) {
        String strip = f[2].equals("0") ? "" : f[2];
        String add = f[3];
        int slash = add.indexOf('/');
        if (slash >= 0) {
            add = add.substring(0, slash);
        }
        add = add.equals("0") ? "" : add;
        String cond = f.length > 4 ? f[4] : ".";
        try {
            Pattern p = Pattern.compile(prefix ? "^(?:" + cond + ").*" : ".*(?:" + cond + ")$");
            (prefix ? prefixes : suffixes).add(new Affix(prefix, f[1], cross, strip, add, p));
        } catch (PatternSyntaxException e) {
            // Unlesbare Bedingung: Regel entfällt, die übrigen bleiben nutzbar.
        }
    }

    private void readWords(String dic) {
        String[] lines = dic.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String entry = lines[i].trim().split("\\s+")[0];
            if (entry.isEmpty() || i == 0 && entry.chars().allMatch(Character::isDigit)) {
                continue;
            }
            int slash = entry.indexOf('/');
            String word = slash < 0 ? entry : entry.substring(0, slash);
            words.computeIfAbsent(word, k -> new HashSet<>())
                    .addAll(slash < 0 ? Set.of() : flags(entry.substring(slash + 1)));
        }
    }

    private Set<String> flags(String field) {
        String raw = field;
        if (!aliases.isEmpty() && !raw.isEmpty() && raw.chars().allMatch(Character::isDigit)) {
            int n = Integer.parseInt(raw);
            raw = n >= 1 && n <= aliases.size() ? aliases.get(n - 1) : "";
        }
        Set<String> out = new HashSet<>();
        if (flagType.equals("num")) {
            out.addAll(List.of(raw.split(",")));
        } else {
            int width = flagType.equals("long") ? 2 : 1;
            for (int i = 0; i + width <= raw.length(); i += width) {
                out.add(raw.substring(i, i + width));
            }
        }
        return out;
    }

    /**
     * Prüft ein Wort. Ein klein eingetragenes Wort gilt auch groß am Satzanfang und in Versalien.
     *
     * @param word Wort ohne Satzzeichen
     * @return {@code true}, wenn das Wort bekannt ist
     */
    boolean contains(String word) {
        for (String variant : variants(word)) {
            if (words.getOrDefault(variant, Set.of()).contains(forbidden)) {
                return false;
            }
            if (known(variant) || !compoundFlag.isEmpty() && compound(variant, 0)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Liefert die nachzuschlagenden Schreibweisen (Satzanfang, Versalien).
     *
     * @param word Wort
     * @return Wort und erlaubte Kleinschreibungen
     */
    static List<String> variants(String word) {
        List<String> out = new ArrayList<>();
        out.add(word);
        String lower = word.toLowerCase(Locale.ROOT);
        boolean upper = word.length() > 1 && word.equals(word.toUpperCase(Locale.ROOT));
        if (!word.isEmpty() && Character.isUpperCase(word.charAt(0))
                && (upper || word.substring(1).equals(lower.substring(1)))) {
            out.add(lower);
            if (upper) {
                out.add(word.charAt(0) + lower.substring(1));
            }
        }
        return out;
    }

    private boolean known(String word) {
        Set<String> direct = words.get(word);
        if (direct != null && (needAffix.isEmpty() || !direct.contains(needAffix))) {
            return true;
        }
        for (Affix s : suffixes) {
            String stem = strip(word, s);
            if (stem != null && has(stem, s.flag())) {
                return true;
            }
        }
        for (Affix p : prefixes) {
            String stem = strip(word, p);
            if (stem == null) {
                continue;
            }
            if (has(stem, p.flag())) {
                return true;
            }
            for (Affix s : p.cross() ? suffixes : List.<Affix>of()) {
                String inner = s.cross() ? strip(stem, s) : null;
                if (inner != null && has(inner, s.flag()) && has(inner, p.flag())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean has(String stem, String flag) {
        return words.getOrDefault(stem, Set.of()).contains(flag);
    }

    private static String strip(String word, Affix a) {
        if (word.length() <= a.add().length()
                || !(a.prefix() ? word.startsWith(a.add()) : word.endsWith(a.add()))) {
            return null;
        }
        String stem = a.prefix() ? a.strip() + word.substring(a.add().length())
                : word.substring(0, word.length() - a.add().length()) + a.strip();
        return a.condition().matcher(stem).matches() ? stem : null;
    }

    private boolean compound(String word, int parts) {
        if (parts > 0 && compoundPart(word)) {
            return true;
        }
        if (parts > 3) {
            return false;
        }
        for (int i = compoundMin; i <= word.length() - compoundMin; i++) {
            if (compoundPart(word.substring(0, i)) && compound(word.substring(i), parts + 1)) {
                return true;
            }
        }
        return false;
    }

    private boolean compoundPart(String part) {
        return variants(part).stream().anyMatch(v -> has(v, compoundFlag))
                || has(Character.toUpperCase(part.charAt(0)) + part.substring(1), compoundFlag);
    }
}
