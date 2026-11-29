package de.swfdtf.parser;

import de.swfdtf.parser.VJavaAudioAst.AudioDeclaration;
import de.swfdtf.parser.VJavaAudioAst.AudioZoneDecl;
import de.swfdtf.parser.VJavaAudioAst.DspBusDecl;
import de.swfdtf.parser.VJavaAudioAst.DspNodeDecl;
import de.swfdtf.parser.VJavaAudioAst.MusicGraphDecl;
import de.swfdtf.parser.VJavaAudioAst.SourceSpan;
import de.swfdtf.parser.VJavaAudioAst.TransitionDecl;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die {@code .vjava}-Adaptive-Music- und DSP-Graph-DSL ({@code #2025}).
 */
class VJavaAudioDslParserTest {

    private static final String SOURCE = String.join("\n",
            "// Adaptive Musik für den Wald",
            "music_graph forest:",
            "    tempo 112",
            "    meter 4/4",
            "    initial calm",
            "    state calm:",
            "        stem \"music/forest_pad.ogg\" gain -3.0",
            "        stem \"music/forest_harp.ogg\"",
            "        loop true",
            "    state danger:",
            "        stem \"music/danger_drums.ogg\" gain -1.5",
            "        stem \"music/danger \\\"low\\\" strings.ogg\"",
            "    state victory",
            "    transition calm -> danger on \"enemy_spotted\":",
            "        quantize bar",
            "        fade 2.0",
            "        stinger hit",
            "    transition * -> victory on boss_defeated:",
            "        quantize beat",
            "    stinger hit \"music/stinger_hit.ogg\":",
            "        gain -2",
            "",
            "dsp_bus master",
            "dsp_bus music -> master:",
            "    gain -6.0",
            "    dsp_node lowpass music_lp:",
            "        cutoff 8000",
            "        q 0.707",
            "    dsp_node compressor music_comp:",
            "        threshold -18",
            "        ratio 3",
            "dsp_bus sfx -> master",
            "",
            "dsp_node reverb cave_verb:",
            "    room 0.85",
            "    damping 0.4",
            "",
            "audio_zone cave:",
            "    bounds 0 0 0 12 6 20",
            "    bus sfx",
            "    reverb cave_verb",
            "    snapshot underground",
            "");

    private static String spanText(String source, SourceSpan span) {
        String[] lines = source.split("\n", -1);
        if (span.startLine() == span.endLine()) {
            return lines[span.startLine() - 1].substring(span.startColumn() - 1, span.endColumn() - 1);
        }
        StringBuilder sb = new StringBuilder(lines[span.startLine() - 1].substring(span.startColumn() - 1));
        for (int l = span.startLine() + 1; l < span.endLine(); l++) {
            sb.append('\n').append(lines[l - 1]);
        }
        sb.append('\n').append(lines[span.endLine() - 1], 0, span.endColumn() - 1);
        return sb.toString();
    }

    @Test
    void parsesComplexMusicStateGraphAndDspRouting() {
        List<AudioDeclaration> decls = VJavaAudioDslParser.parse("audio.vjava", SOURCE);
        assertEquals(6, decls.size());
        MusicGraphDecl g = (MusicGraphDecl) decls.get(0);
        assertEquals("forest", g.name());
        assertEquals(List.of("calm", "danger", "victory"), g.states().stream().map(s -> s.name()).toList());
        assertEquals("112", g.properties().get(0).values().get(0));
        assertEquals("4/4", g.properties().get(1).value(0));
        assertEquals(3, g.states().get(0).properties().size());
        assertEquals("music/forest_pad.ogg", g.states().get(0).properties().get(0).value(0));
        assertEquals(-3.0, g.states().get(0).properties().get(0).number(2));
        assertEquals("music/danger \"low\" strings.ogg", g.states().get(1).properties().get(1).value(0));
        TransitionDecl t0 = g.transitions().get(0);
        assertEquals("calm", t0.from());
        assertEquals("danger", t0.to());
        assertEquals("\"enemy_spotted\"", t0.trigger());
        assertEquals("hit", t0.properties().get(2).value(0));
        assertEquals("*", g.transitions().get(1).from());
        assertEquals("boss_defeated", g.transitions().get(1).trigger());
        assertEquals("\"music/stinger_hit.ogg\"", g.stingers().get(0).asset());

        DspBusDecl master = (DspBusDecl) decls.get(1);
        assertNull(master.parent());
        DspBusDecl music = (DspBusDecl) decls.get(2);
        assertEquals("master", music.parent());
        assertEquals(List.of("music_lp", "music_comp"), music.nodes().stream().map(DspNodeDecl::name).toList());
        assertEquals("compressor", music.nodes().get(1).kind());
        assertEquals(8000.0, music.nodes().get(0).properties().get(0).number(0));
        DspNodeDecl verb = (DspNodeDecl) decls.get(4);
        assertEquals("reverb", verb.kind());
        AudioZoneDecl zone = (AudioZoneDecl) decls.get(5);
        assertEquals(6, zone.properties().get(0).values().size());
    }

    /**
     * Akzeptanz {@code #2025}: Round-Trip-AST-Tests – Parsen → Drucken → Parsen ist ein Fixpunkt, das Parsen
     * ist deterministisch, und alle Source-Spans zeigen exakt auf ihren Quelltext.
     */
    @Test
    void roundTripIsDeterministicWithExactSourceSpans() {
        List<AudioDeclaration> first = VJavaAudioDslParser.parse("audio.vjava", SOURCE);
        assertEquals(first, VJavaAudioDslParser.parse("audio.vjava", SOURCE), "parsing must be deterministic");

        String printed = VJavaAudioAst.print(first);
        List<AudioDeclaration> reparsed = VJavaAudioDslParser.parse("audio.vjava", printed);
        assertEquals(printed, VJavaAudioAst.print(reparsed), "print/parse must be a fixpoint");
        assertEquals(VJavaAudioAst.print(reparsed),
                VJavaAudioAst.print(VJavaAudioDslParser.parse("x.vjava", VJavaAudioAst.print(reparsed))));

        MusicGraphDecl g = (MusicGraphDecl) first.get(0);
        assertEquals(new SourceSpan("audio.vjava", 2, 1, 21, 16), g.span());
        assertTrue(spanText(SOURCE, g.span()).startsWith("music_graph forest:"));
        assertTrue(spanText(SOURCE, g.span()).endsWith("        gain -2"));
        assertEquals("state calm:\n        stem \"music/forest_pad.ogg\" gain -3.0\n"
                + "        stem \"music/forest_harp.ogg\"\n        loop true",
                spanText(SOURCE, g.states().get(0).span()));
        assertEquals("state victory", spanText(SOURCE, g.states().get(2).span()));
        assertEquals(new SourceSpan("audio.vjava", 14, 5, 17, 20), g.transitions().get(0).span());
        assertEquals("fade 2.0", spanText(SOURCE, g.transitions().get(0).properties().get(1).span()));
        DspBusDecl music = (DspBusDecl) first.get(2);
        assertEquals("dsp_node compressor music_comp:\n        threshold -18\n        ratio 3",
                spanText(SOURCE, music.nodes().get(1).span()));
        assertEquals(new SourceSpan("audio.vjava", 23, 1, 23, 15), first.get(1).span());
        AudioZoneDecl zone = (AudioZoneDecl) first.get(5);
        assertEquals("snapshot underground", spanText(SOURCE, zone.properties().get(3).span()));

        // Spans des gedruckten Quelltexts sind ebenso exakt.
        for (AudioDeclaration d : reparsed) {
            String text = spanText(printed, d.span());
            assertTrue(text.startsWith(d instanceof MusicGraphDecl ? "music_graph" : d instanceof DspBusDecl
                    ? "dsp_bus" : d instanceof DspNodeDecl ? "dsp_node" : "audio_zone"), text);
        }
    }

    @Test
    void integratesIntoScriptFileAstWithoutBreakingExistingDeclarations() {
        String script = String.join("\n",
                "define e = Character(\"Eileen\")",
                "dsp_bus voice -> master:",
                "    gain -2",
                "label start:",
                "    e \"Hallo\"",
                "music_graph menu:",
                "    state idle",
                "");
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("mixed.vjava"), script);
        assertEquals(1, ast.labels().size());
        assertEquals(1, ast.characters().size());
        assertEquals(2, ast.audioDeclarations().size());
        assertEquals("voice", ast.audioDeclarations().get(0).name());
        assertEquals(new SourceSpan("mixed.vjava", 6, 1, 7, 15), ast.audioDeclarations().get(1).span());

        VJavaAst.ScriptFileAst plain = VJavaParser.parse(Path.of("plain.vjava"), "label start:\n    \"x\"\n");
        assertTrue(plain.audioDeclarations().isEmpty());
    }

    @Test
    void reportsSyntaxAndSemanticErrorsWithLineNumbers() {
        VJavaParseException unknownState = assertThrows(VJavaParseException.class,
                () -> VJavaAudioDslParser.parse("e.vjava", "music_graph g:\n    state a\n    transition a -> b\n"));
        assertEquals(3, unknownState.getLineNumber());
        assertThrows(VJavaParseException.class,
                () -> VJavaAudioDslParser.parse("e.vjava", "music_graph g:\n    state a\n    state a\n"));
        assertThrows(VJavaParseException.class, () -> VJavaAudioDslParser.parse("e.vjava",
                "music_graph g:\n    state a\n    transition a -> a:\n        stinger missing\n"));
        assertThrows(VJavaParseException.class, () -> VJavaAudioDslParser.parse("e.vjava",
                "dsp_bus a\n    gain 1\n"));
        assertThrows(VJavaParseException.class, () -> VJavaAudioDslParser.parse("e.vjava", "dsp_bus a:\n"));
        assertThrows(VJavaParseException.class, () -> VJavaAudioDslParser.parse("e.vjava", "dsp_node lowpass\n"));
        assertThrows(VJavaParseException.class, () -> VJavaAudioDslParser.parse("e.vjava", "dsp_bus a -> a\n"));
        assertThrows(VJavaParseException.class,
                () -> VJavaAudioDslParser.parse("e.vjava", "audio_zone z:\n    bus \"unterminated\n"));
    }

    @Test
    void lexerSplitsDslWordsWithExactOffsets() {
        List<VJavaLexer.DslWord> w = VJavaLexer.splitDslWords("transition a->b on \"x y\":");
        assertEquals(List.of("transition", "a", "->", "b", "on", "\"x y\"", ":"),
                w.stream().map(VJavaLexer.DslWord::text).toList());
        assertEquals(12, w.get(2).startOffset());
        assertEquals(19, w.get(5).startOffset());
        assertEquals(24, w.get(5).endOffset());
        assertTrue(VJavaLexer.AUDIO_DSL_KEYWORDS.containsAll(VJavaLexer.AUDIO_DSL_TOP_LEVEL_KEYWORDS));
    }
}
