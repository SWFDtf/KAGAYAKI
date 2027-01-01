package de.swfdtf.parser;

import de.swfdtf.parser.VJavaAudioAst.AudioDeclaration;
import de.swfdtf.parser.VJavaAudioAst.AudioMaterialDecl;
import de.swfdtf.parser.VJavaAudioAst.AudioPortalDecl;
import de.swfdtf.parser.VJavaAudioAst.AudioZoneDecl;
import de.swfdtf.parser.VJavaAudioAst.DspBusDecl;
import de.swfdtf.parser.VJavaAudioAst.DspNodeDecl;
import de.swfdtf.parser.VJavaAudioAst.MusicGraphDecl;
import de.swfdtf.parser.VJavaAudioAst.MusicStateDecl;
import de.swfdtf.parser.VJavaAudioAst.PolyphonyGroupDecl;
import de.swfdtf.parser.VJavaAudioAst.Property;
import de.swfdtf.parser.VJavaAudioAst.SnapshotDecl;
import de.swfdtf.parser.VJavaAudioAst.SourceSpan;
import de.swfdtf.parser.VJavaAudioAst.StingerDecl;
import de.swfdtf.parser.VJavaAudioAst.TransitionDecl;
import de.swfdtf.parser.VJavaLexer.DslWord;
import de.swfdtf.parser.VJavaLexer.Token;
import de.swfdtf.parser.VJavaLexer.TokenType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Parser der Adaptive-Music- und DSP-Graph-DSL ({@code #2025}).
 *
 * <p>Arbeitet auf den einrückungsbewussten Tokens von {@link VJavaLexer} und zerlegt jede Zeile mit
 * {@link VJavaLexer#splitDslWords(String)}. Grammatik (Blöcke per Einrückung, {@code :} am Kopf genau
 * dann, wenn ein Block folgt):</p>
 * <pre>
 * music_graph NAME[:]      { property | state NAME[:] {property}
 *                            | transition (NAME|*) -&gt; NAME [on TRIGGER][:] {property}
 *                            | stinger NAME [ASSET][:] {property} }
 * dsp_bus NAME [-&gt; PARENT][:]  { property | dsp_node KIND NAME[:] {property} }
 * dsp_node KIND NAME[:]    { property }
 * audio_zone NAME[:]       { property }
 * polyphony_group NAME[:]  { max_voices N | stealing_policy oldest|quietest|furthest }
 * property := KEY {VALUE}
 * </pre>
 * <p>Semantische Prüfungen: eindeutige Zustands-/Stinger-Namen je Graph, Übergänge referenzieren
 * deklarierte Zustände, {@code stinger}-Eigenschaften in Übergängen referenzieren deklarierte Stinger,
 * eindeutige Knotennamen je Bus.</p>
 */
public final class VJavaAudioDslParser {

    private static final class Line {
        final Token token;
        final List<DslWord> words;
        final List<Line> children = new ArrayList<>();

        Line(Token token, List<DslWord> words) {
            this.token = token;
            this.words = words;
        }
    }

    private VJavaAudioDslParser() {
    }

    /**
     * Parst eine Quelle, die ausschließlich Audio-DSL-Deklarationen enthält.
     *
     * @param sourceFile logischer Dateiname für Spans und Fehler
     * @param source     Quelltext
     * @return Deklarationen in Quellreihenfolge
     * @throws VJavaParseException bei Syntax- oder Semantikfehlern
     */
    public static List<AudioDeclaration> parse(String sourceFile, String source) {
        Objects.requireNonNull(source, "source must not be null");
        List<Token> tokens = VJavaLexer.tokenize(source, sourceFile);
        List<AudioDeclaration> out = new ArrayList<>();
        int i = 0;
        while (i < tokens.size()) {
            Token t = tokens.get(i);
            if (t.type() == TokenType.EOF) {
                break;
            }
            if (t.type() != TokenType.LINE) {
                throw new VJavaParseException(t.sourceFile(), t.lineNumber(), "Unexpected token " + t.type());
            }
            int end = blockEnd(tokens, i);
            out.add(parseDeclaration(tokens.subList(i, end)));
            i = end;
        }
        return List.copyOf(out);
    }

    /**
     * Ob ein Top-Level-Schlüsselwort eine Audio-DSL-Deklaration einleitet.
     *
     * @param keyword erstes Wort einer Zeile
     * @return {@code true} für {@code music_graph}, {@code dsp_bus}, {@code dsp_node}, {@code audio_zone}
     */
    public static boolean isTopLevelKeyword(String keyword) {
        return VJavaLexer.AUDIO_DSL_TOP_LEVEL_KEYWORDS.contains(keyword);
    }

    // Index hinter dem Block, der bei start (einer LINE) beginnt.
    static int blockEnd(List<Token> tokens, int start) {
        int i = start + 1;
        if (i < tokens.size() && tokens.get(i).type() == TokenType.INDENT) {
            int depth = 0;
            do {
                Token t = tokens.get(i++);
                if (t.type() == TokenType.INDENT) {
                    depth++;
                } else if (t.type() == TokenType.DEDENT) {
                    depth--;
                } else if (t.type() == TokenType.EOF) {
                    throw new VJavaParseException(t.sourceFile(), t.lineNumber(), "Unterminated audio DSL block");
                }
            } while (depth > 0 && i < tokens.size());
        }
        return i;
    }

    /**
     * Parst eine einzelne Top-Level-Deklaration aus Kopfzeile plus Block-Tokens.
     *
     * @param tokens Kopf-LINE gefolgt von optionalem INDENT…DEDENT-Block
     * @return Deklaration
     * @throws VJavaParseException bei Fehlern
     */
    public static AudioDeclaration parseDeclaration(List<Token> tokens) {
        int[] cursor = {0};
        Line root = buildTree(tokens, cursor);
        String kw = root.words.get(0).text();
        return switch (kw) {
            case "music_graph" -> musicGraph(root);
            case "dsp_bus" -> dspBus(root);
            case "dsp_node" -> dspNode(root);
            case "audio_zone" -> audioZone(root);
            case "polyphony_group" -> polyphonyGroup(root);
            case "audio_snapshot" -> snapshot(root);
            case "@audio_material" -> material(root);
            case "@audio_portal" -> portal(root);
            default -> throw error(root, "Unknown audio DSL declaration '" + kw + "'");
        };
    }

    private static Line buildTree(List<Token> tokens, int[] cursor) {
        Token t = tokens.get(cursor[0]++);
        if (t.type() != TokenType.LINE) {
            throw new VJavaParseException(t.sourceFile(), t.lineNumber(), "Expected audio DSL line, got " + t.type());
        }
        List<DslWord> words;
        try {
            words = VJavaLexer.splitDslWords(t.text());
        } catch (IllegalArgumentException ex) {
            throw new VJavaParseException(t.sourceFile(), t.lineNumber(), ex.getMessage());
        }
        Line line = new Line(t, words);
        if (cursor[0] < tokens.size() && tokens.get(cursor[0]).type() == TokenType.INDENT) {
            cursor[0]++;
            while (cursor[0] < tokens.size() && tokens.get(cursor[0]).type() != TokenType.DEDENT) {
                Token next = tokens.get(cursor[0]);
                if (next.type() == TokenType.JAVA_BLOCK) {
                    throw new VJavaParseException(next.sourceFile(), next.lineNumber(),
                            "Native Java blocks are not allowed inside audio DSL declarations");
                }
                if (next.type() == TokenType.EOF) {
                    throw new VJavaParseException(next.sourceFile(), next.lineNumber(),
                            "Unterminated audio DSL block");
                }
                line.children.add(buildTree(tokens, cursor));
            }
            cursor[0]++;
        }
        boolean colon = !words.isEmpty() && ":".equals(words.get(words.size() - 1).text());
        if (!line.children.isEmpty() && !colon) {
            throw error(line, "Expected ':' at end of block header");
        }
        if (line.children.isEmpty() && colon) {
            throw error(line, "Block header ends with ':' but has no indented body");
        }
        return line;
    }

    // ----------------------------------------------------------------- Deklarationen

    private static MusicGraphDecl musicGraph(Line root) {
        List<String> h = header(root, "music_graph");
        expectCount(root, h, 1, "music_graph NAME");
        List<Property> props = new ArrayList<>();
        List<MusicStateDecl> states = new ArrayList<>();
        List<TransitionDecl> transitions = new ArrayList<>();
        List<StingerDecl> stingers = new ArrayList<>();
        Set<String> stateNames = new HashSet<>();
        Set<String> stingerNames = new HashSet<>();
        for (Line c : root.children) {
            switch (c.words.get(0).text()) {
                case "state" -> {
                    List<String> sh = header(c, "state");
                    expectCount(c, sh, 1, "state NAME");
                    if (!stateNames.add(sh.get(0))) {
                        throw error(c, "Duplicate music state '" + sh.get(0) + "'");
                    }
                    states.add(new MusicStateDecl(sh.get(0), properties(c), span(c)));
                }
                case "stinger" -> {
                    List<String> sh = header(c, "stinger");
                    if (sh.isEmpty() || sh.size() > 2) {
                        throw error(c, "Expected 'stinger NAME [ASSET]'");
                    }
                    if (!stingerNames.add(sh.get(0))) {
                        throw error(c, "Duplicate stinger '" + sh.get(0) + "'");
                    }
                    stingers.add(new StingerDecl(sh.get(0), sh.size() == 2 ? sh.get(1) : null, properties(c),
                            span(c)));
                }
                case "transition" -> transitions.add(transition(c));
                default -> props.add(property(c));
            }
        }
        for (TransitionDecl t : transitions) {
            if (!"*".equals(t.from()) && !stateNames.contains(t.from())) {
                throw new VJavaParseException(t.span().sourceFile(), t.span().startLine(),
                        "Transition references unknown state '" + t.from() + "'");
            }
            if (!stateNames.contains(t.to())) {
                throw new VJavaParseException(t.span().sourceFile(), t.span().startLine(),
                        "Transition references unknown state '" + t.to() + "'");
            }
            for (Property p : t.properties()) {
                if ("stinger".equals(p.key()) && (p.values().size() != 1 || !stingerNames.contains(p.value(0)))) {
                    throw new VJavaParseException(p.span().sourceFile(), p.span().startLine(),
                            "Transition references unknown stinger " + p.values());
                }
            }
        }
        return new MusicGraphDecl(h.get(0), props, states, transitions, stingers, span(root));
    }

    private static TransitionDecl transition(Line c) {
        List<String> w = header(c, "transition");
        if (!(w.size() == 3 || w.size() == 5) || !"->".equals(w.get(1))
                || (w.size() == 5 && !"on".equals(w.get(3)))) {
            throw error(c, "Expected 'transition FROM -> TO [on TRIGGER]'");
        }
        return new TransitionDecl(w.get(0), w.get(2), w.size() == 5 ? w.get(4) : null, properties(c), span(c));
    }

    private static DspBusDecl dspBus(Line root) {
        List<String> h = header(root, "dsp_bus");
        if (!(h.size() == 1 || (h.size() == 3 && "->".equals(h.get(1))))) {
            throw error(root, "Expected 'dsp_bus NAME [-> PARENT]'");
        }
        if (h.size() == 3 && h.get(0).equals(h.get(2))) {
            throw error(root, "dsp_bus '" + h.get(0) + "' cannot route into itself");
        }
        List<Property> props = new ArrayList<>();
        List<DspNodeDecl> nodes = new ArrayList<>();
        Set<String> nodeNames = new HashSet<>();
        for (Line c : root.children) {
            if ("dsp_node".equals(c.words.get(0).text())) {
                DspNodeDecl n = dspNode(c);
                if (!nodeNames.add(n.name())) {
                    throw error(c, "Duplicate dsp_node '" + n.name() + "' in bus '" + h.get(0) + "'");
                }
                nodes.add(n);
            } else {
                props.add(property(c));
            }
        }
        return new DspBusDecl(h.get(0), h.size() == 3 ? h.get(2) : null, props, nodes, span(root));
    }

    private static DspNodeDecl dspNode(Line line) {
        List<String> h = header(line, "dsp_node");
        expectCount(line, h, 2, "dsp_node KIND NAME");
        return new DspNodeDecl(h.get(0), h.get(1), properties(line), span(line));
    }

    private static AudioZoneDecl audioZone(Line line) {
        List<String> h = header(line, "audio_zone");
        expectCount(line, h, 1, "audio_zone NAME");
        return new AudioZoneDecl(h.get(0), properties(line), span(line));
    }

    private static AudioMaterialDecl material(Line line) {
        List<String> h = header(line, "@audio_material");
        expectCount(line, h, 2, "@audio_material SURFACE MATERIAL");
        return new AudioMaterialDecl(h.get(0), h.get(1), span(line));
    }

    private static AudioPortalDecl portal(Line line) {
        List<String> h = header(line, "@audio_portal");
        double width = 1.0;
        if (h.size() == 3) {
            width = h.get(2).matches("[0-9]+(\\.[0-9]+)?") ? Double.parseDouble(h.get(2)) : 0.0;
        }
        if (h.size() < 2 || h.size() > 3 || width <= 0.0) {
            throw error(line, "Expected '@audio_portal FROM TO [WIDTH]' with a positive width");
        }
        return new AudioPortalDecl(h.get(0), h.get(1), width, span(line));
    }

    private static PolyphonyGroupDecl polyphonyGroup(Line line) {
        List<String> h = header(line, "polyphony_group");
        expectCount(line, h, 1, "polyphony_group NAME");
        List<Property> entries = properties(line);
        int maxVoices = 0;
        String policy = "oldest";
        for (int i = 0; i < entries.size(); i++) {
            Property p = entries.get(i);
            Line child = line.children.get(i);
            String value = p.values().size() == 1 ? p.values().get(0) : "";
            if ("max_voices".equals(p.key()) && value.matches("[1-9][0-9]{0,3}")) {
                maxVoices = Integer.parseInt(value);
            } else if ("stealing_policy".equals(p.key()) && value.matches("oldest|quietest|furthest")) {
                policy = value;
            } else {
                throw error(child, "Expected 'max_voices N' or 'stealing_policy oldest|quietest|furthest'");
            }
        }
        if (maxVoices == 0) {
            throw error(line, "polyphony_group needs max_voices");
        }
        return new PolyphonyGroupDecl(h.get(0), maxVoices, policy, span(line));
    }

    private static SnapshotDecl snapshot(Line line) {
        List<String> h = header(line, "audio_snapshot");
        expectCount(line, h, 1, "audio_snapshot NAME");
        List<Property> parameters = properties(line);
        for (int i = 0; i < parameters.size(); i++) {
            Property p = parameters.get(i);
            Line child = line.children.get(i);
            if (!"bus_parameter".equals(p.key()) || p.values().size() != 3 || !"gain".equals(p.values().get(1))) {
                throw error(child, "Expected 'bus_parameter BUS gain DB'");
            }
            double db;
            try {
                db = Double.parseDouble(p.values().get(2));
            } catch (NumberFormatException e) {
                throw error(child, "Not a number: " + p.values().get(2));
            }
            if (!(db <= 0.0)) {
                throw error(child, "bus_parameter gain must be 0 dB or lower");
            }
        }
        return new SnapshotDecl(h.get(0), parameters, span(line));
    }

    // ----------------------------------------------------------------- Hilfsfunktionen

    // Liefert die Kopfwörter nach dem Schlüsselwort ohne abschließenden Doppelpunkt.
    private static List<String> header(Line line, String keyword) {
        if (!keyword.equals(line.words.get(0).text())) {
            throw error(line, "Expected '" + keyword + "'");
        }
        int end = line.words.size();
        if (":".equals(line.words.get(end - 1).text())) {
            end--;
        }
        List<String> out = new ArrayList<>(end - 1);
        for (int i = 1; i < end; i++) {
            String w = line.words.get(i).text();
            if (":".equals(w)) {
                throw error(line, "Unexpected ':' inside header");
            }
            out.add(w);
        }
        return out;
    }

    private static void expectCount(Line line, List<String> words, int count, String form) {
        if (words.size() != count) {
            throw error(line, "Expected '" + form + "'");
        }
    }

    private static List<Property> properties(Line line) {
        List<Property> props = new ArrayList<>(line.children.size());
        for (Line c : line.children) {
            props.add(property(c));
        }
        return props;
    }

    private static Property property(Line line) {
        if (!line.children.isEmpty()) {
            throw error(line, "Property '" + line.words.get(0).text() + "' must not have an indented body");
        }
        String key = line.words.get(0).text();
        // 'stinger' ist als Referenz-Eigenschaft (z. B. in transition) erlaubt.
        if (VJavaLexer.AUDIO_DSL_KEYWORDS.contains(key) && !"stinger".equals(key)) {
            throw error(line, "'" + key + "' is not allowed here");
        }
        if (key.startsWith("\"") || "->".equals(key) || ":".equals(key)) {
            throw error(line, "Expected property key, got '" + key + "'");
        }
        List<String> values = new ArrayList<>();
        for (int i = 1; i < line.words.size(); i++) {
            String w = line.words.get(i).text();
            if (":".equals(w)) {
                throw error(line, "Unexpected ':' in property '" + key + "'");
            }
            values.add(w);
        }
        return new Property(key, values, lineSpan(line));
    }

    private static SourceSpan lineSpan(Line line) {
        Token t = line.token;
        int col = t.indentColumns() + 1;
        return new SourceSpan(t.sourceFile(), t.lineNumber(), col, t.lineNumber(), col + t.text().length());
    }

    private static SourceSpan span(Line line) {
        Line last = line;
        while (!last.children.isEmpty()) {
            last = last.children.get(last.children.size() - 1);
        }
        Token s = line.token;
        Token e = last.token;
        return new SourceSpan(s.sourceFile(), s.lineNumber(), s.indentColumns() + 1, e.lineNumber(),
                e.indentColumns() + 1 + e.text().length());
    }

    private static VJavaParseException error(Line line, String message) {
        return new VJavaParseException(line.token.sourceFile(), line.token.lineNumber(), message);
    }
}
