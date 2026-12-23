package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Übersetzer für Ink-Quelltext ({@code .ink}, Teilmenge) nach vJava ({@code #5373}); kompiliertes
 * {@code .ink.json} übernimmt {@code InkJsonTranspiler}.
 *
 * <p>Unterstützt: Knots, Stitches, verschachtelte {@code *}/{@code +}-Auswahlen mit Bedingung und
 * {@code [..]}-Text, Gathers (auch benannt), Diverts, Tunnel, {@code VAR}/{@code CONST}, {@code ~},
 * {@code {var}}, mehrzeilige Bedingungsblöcke und ein einzelnes {@code {bed: a|b}} je Zeile. Alles Weitere
 * (Sequenzen, Fallback-Auswahlen, Funktionen, Threads, Listen) wird gemeldet.</p>
 */
final class InkSourceTranslator {

    /** Autorennotiz der Ink-Syntax (zusammengesetzt, damit die Code-Prüfung auf offene Vermerke nicht anschlägt). */
    private static final String INK_AUTHOR_NOTE = "TODO" + ":";
    private static final Pattern KNOT = Pattern.compile("^={2,}\\s*(\\w+)\\s*(\\(.*\\))?\\s*=*$");
    private static final Pattern STITCH = Pattern.compile("^=\\s*(\\w+)\\s*(\\(.*\\))?$");
    private static final Pattern BULLET = Pattern.compile("^((?:[*+]\\s*)+|(?:-(?!>)\\s*)+)(?:\\((\\w+)\\)\\s*)?(.*)$");
    private static final Pattern DIVERT = Pattern.compile("->\\s*([\\w.]*)");
    private static final Pattern INLINE_IF = Pattern.compile("\\{([^{}:|]+):([^{}|]*)(?:\\|([^{}|]*))?}");

    private record Line(int number, String text) {
    }

    private record Section(String knot, String stitch, List<Line> lines) {
    }

    private final List<String> warnings;
    private final Map<String, String> labels = new LinkedHashMap<>();
    private final List<String> defaults = new ArrayList<>();
    private final StringBuilder out = new StringBuilder();
    private final List<Map.Entry<String, List<Line>>> pending = new ArrayList<>();
    private final Set<String> used = new HashSet<>(Set.of("start"));
    private Section section;
    private List<Line> lines;
    private int pos;
    private int onceCount;
    private int lineNumber;

    private InkSourceTranslator(List<String> warnings) {
        this.warnings = warnings;
    }

    static String translate(String source, List<String> warnings) {
        return new InkSourceTranslator(warnings).run(source);
    }

    private String run(String source) {
        String[] raw = source.replace("\uFEFF", "").replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").split("\n");
        List<Section> sections = new ArrayList<>();
        sections.add(new Section("", "", new ArrayList<>()));
        for (int i = 0; i < raw.length; i++) {
            lineNumber = i + 1;
            String line = raw[i].replaceAll("(?<!:)//.*$", "").strip();
            Section current = sections.get(sections.size() - 1);
            Matcher knot = KNOT.matcher(line);
            Matcher stitch = STITCH.matcher(line);
            if (knot.matches()) {
                sections.add(new Section(knot.group(1), "", new ArrayList<>()));
            } else if (stitch.matches()) {
                sections.add(new Section(current.knot(), stitch.group(1), new ArrayList<>()));
            } else if (line.startsWith("VAR ") || line.startsWith("CONST ")) {
                defaults.add("default " + expression(line.substring(line.indexOf(' ') + 1)));
            } else if (line.startsWith("INCLUDE ") || line.startsWith("EXTERNAL ") || line.startsWith("LIST ")
                    || line.startsWith("<-")) {
                warn("nicht unterstützt: " + line);
            } else if (!line.isEmpty() && !line.startsWith(INK_AUTHOR_NOTE)) {
                current.lines().add(new Line(lineNumber, line));
            }
        }
        boolean hasRoot = !sections.get(0).lines().isEmpty();
        for (Section s : sections.subList(1, sections.size())) {
            String name = s.stitch().isEmpty() ? s.knot() : s.knot() + "." + s.stitch();
            labels.put(name, s.stitch().isEmpty() ? ImportSupport.identifier(s.knot(), used)
                    : labels.get(s.knot()) + "." + s.stitch());
        }
        // Benannte Gathers sind Sprungziele und müssen vor der Übersetzung bekannt sein.
        for (Section s : sections) {
            for (Line line : s.lines()) {
                Matcher bullet = BULLET.matcher(line.text());
                if (bullet.matches() && bullet.group(1).startsWith("-") && bullet.group(2) != null) {
                    String name = (s.knot().isEmpty() ? "" : s.knot() + ".") + bullet.group(2);
                    labels.put(name, ImportSupport.identifier(name.replace('.', '_'), used));
                }
            }
        }
        for (int i = 0; i < sections.size(); i++) {
            section = sections.get(i);
            String label = i == 0 ? "start" : labels.get(section.stitch().isEmpty()
                    ? section.knot() : section.knot() + "." + section.stitch());
            if (i == 0 && !hasRoot && sections.size() > 1) {
                out.append("\nlabel start:\n    jump ").append(labels.get(sections.get(1).knot())).append('\n');
                continue;
            }
            List<Line> body = section.lines();
            if (body.isEmpty() && i + 1 < sections.size() && sections.get(i + 1).knot().equals(section.knot())) {
                body = List.of(new Line(0, "-> " + section.knot() + "." + sections.get(i + 1).stitch()));
            }
            label(label, body);
            while (!pending.isEmpty()) {
                Map.Entry<String, List<Line>> next = pending.remove(0);
                label(next.getKey(), next.getValue());
            }
        }
        StringBuilder head = new StringBuilder("// Importiert aus Ink (InkSourceTranslator)\n");
        defaults.forEach(d -> head.append(d).append('\n'));
        return head.append(out).toString();
    }

    private void label(String name, List<Line> body) {
        lines = body;
        pos = 0;
        out.append("\nlabel ").append(name).append(":\n");
        StringBuilder statements = new StringBuilder();
        boolean diverted = weave(1, 1, statements);
        out.append(statements);
        if (!diverted) {
            out.append("    return\n");
        }
    }

    /** Übersetzt ab {@code pos} bis zu einem Bullet, das zu einer äußeren Ebene gehört; true = Fluss endet. */
    private boolean weave(int depth, int indent, StringBuilder sb) {
        String pad = "    ".repeat(indent);
        boolean diverted = false;
        while (pos < lines.size()) {
            Line line = lines.get(pos);
            lineNumber = line.number();
            Matcher bullet = BULLET.matcher(line.text());
            if (bullet.matches()) {
                int level = (int) bullet.group(1).chars().filter(c -> !Character.isWhitespace(c)).count();
                boolean gather = bullet.group(1).startsWith("-");
                if (level < depth) {
                    return diverted;
                }
                if (!gather) {
                    choices(level, indent, sb);
                    diverted = false;
                    continue;
                }
                pos++;
                String rest = bullet.group(3);
                if (bullet.group(2) != null) {
                    String key = (section.knot().isEmpty() ? "" : section.knot() + ".") + bullet.group(2);
                    if (indent > 1) {
                        warn("benannter Gather in verschachtelter Ebene: " + key);
                    } else {
                        List<Line> tail = new ArrayList<>();
                        if (!rest.isEmpty()) {
                            tail.add(new Line(line.number(), rest));
                        }
                        tail.addAll(lines.subList(pos, lines.size()));
                        pos = lines.size();
                        pending.add(Map.entry(labels.get(key), tail));
                        sb.append(pad).append("jump ").append(labels.get(key)).append('\n');
                        return true;
                    }
                }
                diverted = !rest.isEmpty() && content(rest, pad, sb);
                continue;
            }
            pos++;
            diverted = line.text().startsWith("{") && !line.text().contains("}")
                    ? conditional(line.text(), indent, sb) : content(line.text(), pad, sb);
        }
        return diverted;
    }

    private void choices(int level, int indent, StringBuilder sb) {
        String pad = "    ".repeat(indent);
        StringBuilder menu = new StringBuilder(pad).append("menu:\n");
        while (pos < lines.size()) {
            Matcher bullet = BULLET.matcher(lines.get(pos).text());
            if (!bullet.matches() || bullet.group(1).startsWith("-")
                    || bullet.group(1).replaceAll("\\s", "").length() != level) {
                break;
            }
            lineNumber = lines.get(pos).number();
            pos++;
            if (bullet.group(2) != null) {
                warn("Sprungziel auf benannter Auswahl nicht unterstützt: " + bullet.group(2));
            }
            String rest = bullet.group(3);
            List<String> conditions = new ArrayList<>();
            while (rest.startsWith("{") && rest.contains("}")) {
                conditions.add(expression(rest.substring(1, rest.indexOf('}'))));
                rest = rest.substring(rest.indexOf('}') + 1).strip();
            }
            String divert = "";
            int arrow = rest.indexOf("->");
            if (arrow >= 0) {
                divert = rest.substring(arrow);
                rest = rest.substring(0, arrow).strip();
            }
            int open = rest.indexOf('[');
            int close = rest.indexOf(']');
            String shown = rest;
            String echoed = rest;
            if (open >= 0 && close > open) {
                shown = (rest.substring(0, open) + rest.substring(open + 1, close)).strip();
                echoed = (rest.substring(0, open) + rest.substring(close + 1)).strip();
            }
            if (shown.isEmpty()) {
                warn("Fallback-Auswahl nicht unterstützt");
            }
            StringBuilder body = new StringBuilder();
            String inner = pad + "        ";
            if (bullet.group(1).startsWith("*")) {
                String flag = "ink_seen_" + ++onceCount;
                defaults.add("default " + flag + " = false");
                conditions.add("not " + flag);
                body.append(inner).append("$ ").append(flag).append(" = true\n");
            }
            boolean diverted = !echoed.isEmpty() && content(echoed, inner, body);
            if (!divert.isEmpty()) {
                diverted = content(divert, inner, body);
            }
            if (!diverted) {
                diverted = weave(level + 1, indent + 2, body);
            }
            if (body.isEmpty()) {
                body.append(inner).append("pass\n");
            }
            menu.append(pad).append("    ").append(ImportSupport.quote(shown));
            if (!conditions.isEmpty()) {
                menu.append(" if ").append(conditions.size() == 1 ? conditions.get(0)
                        : "(" + String.join(") and (", conditions) + ")");
            }
            menu.append(":\n").append(body);
        }
        sb.append(menu);
    }

    private boolean conditional(String head, int indent, StringBuilder sb) {
        String pad = "    ".repeat(indent);
        String first = head.substring(1).strip().replaceAll(":$", "").strip();
        String keyword = "if";
        boolean open = false;
        boolean diverted = true;
        boolean hasElse = false;
        List<String> branch = new ArrayList<>();
        if (!first.isEmpty()) {
            branch.add("- " + first + ":");
        }
        List<String> all = new ArrayList<>(branch);
        while (pos < lines.size() && !lines.get(pos).text().equals("}")) {
            all.add(lines.get(pos++).text());
        }
        pos++;
        for (String text : all) {
            if (text.startsWith("-") && !text.startsWith("->") && text.contains(":")) {
                if (open) {
                    sb.append(pad).append("    pass\n");
                }
                String condition = text.substring(1, text.indexOf(':')).strip();
                hasElse |= condition.equals("else");
                sb.append(pad).append(condition.equals("else") ? "else:" : keyword + " " + expression(condition) + ":")
                        .append('\n');
                keyword = "elif";
                String rest = text.substring(text.indexOf(':') + 1).strip();
                open = rest.isEmpty();
                if (!open) {
                    diverted &= content(rest, pad + "    ", sb);
                }
            } else if (keyword.equals("elif")) {
                open = false;
                diverted &= content(text, pad + "    ", sb);
            } else {
                warn("Bedingungsblock nicht unterstützt: " + text);
            }
        }
        if (open) {
            sb.append(pad).append("    pass\n");
        }
        return diverted && hasElse;
    }

    /** Text-, Zuweisungs- oder Divert-Zeile; true, wenn der Fluss danach nicht weiterläuft. */
    private boolean content(String text, String pad, StringBuilder sb) {
        if (text.startsWith("~")) {
            String code = text.substring(1).strip().replaceAll("^temp\\s+", "")
                    .replaceAll("^(\\w+)\\s*\\+\\+$", "$1 += 1").replaceAll("^(\\w+)\\s*--$", "$1 -= 1");
            sb.append(pad).append("$ ").append(expression(code)).append('\n');
            return false;
        }
        Matcher inline = INLINE_IF.matcher(text);
        if (inline.find()) {
            String before = text.substring(0, inline.start());
            String after = text.substring(inline.end());
            sb.append(pad).append("if ").append(expression(inline.group(1).strip())).append(":\n");
            boolean yes = content((before + inline.group(2).strip() + after).strip(), pad + "    ", sb);
            sb.append(pad).append("else:\n");
            String other = (before + (inline.group(3) == null ? "" : inline.group(3).strip()) + after).strip();
            boolean no = false;
            if (other.isEmpty()) {
                sb.append(pad).append("    pass\n");
            } else {
                no = content(other, pad + "    ", sb);
            }
            return yes && no;
        }
        if (text.contains("<>")) {
            warn("Glue <> nicht unterstützt");
        }
        int arrow = text.indexOf("->");
        String prose = (arrow < 0 ? text : text.substring(0, arrow)).replace("<>", "").strip();
        int tag = prose.indexOf('#');
        if (tag >= 0) {
            sb.append(pad).append("// ").append(prose.substring(tag)).append('\n');
            prose = prose.substring(0, tag).strip();
        }
        if (!prose.isEmpty()) {
            if (prose.matches(".*\\{[^}]*[|&~!].*}.*")) {
                warn("Sequenz/Alternative nicht unterstützt: " + prose);
            }
            String escaped = prose.replace("[", "[[").replaceAll("\\{\\s*(\\w+)\\s*}", "[$1]");
            sb.append(pad).append(ImportSupport.quote(escaped.replace("{", "{{").replace("}", "}}"))).append('\n');
        }
        return arrow >= 0 && divert(text.substring(arrow), pad, sb);
    }

    private boolean divert(String chain, String pad, StringBuilder sb) {
        if (chain.startsWith("->->")) {
            sb.append(pad).append("return\n");
            return true;
        }
        Matcher matcher = DIVERT.matcher(chain);
        List<String> targets = new ArrayList<>();
        while (matcher.find()) {
            targets.add(matcher.group(1));
        }
        boolean tunnel = chain.strip().endsWith("->") || targets.size() > 1;
        for (String target : targets) {
            if (target.isEmpty()) {
                continue;
            }
            if (target.equals("END") || target.equals("DONE")) {
                sb.append(pad).append("return\n");
                return true;
            }
            sb.append(pad).append(tunnel ? "call " : "jump ").append(resolve(target)).append('\n');
        }
        return !tunnel;
    }

    private String resolve(String target) {
        String local = labels.get(section.knot() + "." + target);
        String label = local != null ? local : labels.get(target);
        if (label == null) {
            warn("unbekanntes Divert-Ziel: " + target);
            return target;
        }
        return label;
    }

    private String expression(String ink) {
        String code = ink.replace("&&", " and ").replace("||", " or ").replaceAll("!(?!=)\\s*", "not ");
        for (String name : labels.keySet()) {
            if (code.matches(".*(?<![\\w\"])" + Pattern.quote(name) + "(?![\\w\"]).*")) {
                warn("Besuchszähler nicht unterstützt: " + name);
            }
        }
        return code.replaceAll("\\s{2,}", " ").strip();
    }

    private void warn(String message) {
        warnings.add("Zeile " + lineNumber + ": " + message);
    }
}
