package de.swfdtf.parser;

import de.swfdtf.core.PlatformBlockFilter;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.VJavaAst.LabelNode;
import de.swfdtf.parser.VJavaAst.ProjectAst;
import de.swfdtf.parser.VJavaAst.ScriptFileAst;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5461}: Für das Ziel {@code web-wasm32} enthält der kompilierte Skript-Bytecode keine
 * Desktop-only-Anweisungen aus {@code @platform(desktop) { … }}-Blöcken.
 */
class PlatformBlockCompileTest {

    private static final String DESKTOP_MARKER = "DESKTOP_ONLY_MARKER_7f3a";
    private static final String WEB_MARKER = "WEB_MOBILE_MARKER_91bc";
    private static final String COMMON_MARKER = "COMMON_MARKER_c0de";

    private static final String SCRIPT = """
            define lena = Character("Lena")

            label start:
                @->{
                    state.set("common", "%s");
                    @platform(desktop) {
                        state.set("desktop", "%s");
                        java.nio.file.Files.exists(java.nio.file.Path.of("/tmp"));
                    }
                    @platform(web, mobile) {
                        state.set("webmobile", "%s");
                    }
                }<<
                lena "Hallo"
                return
            """.formatted(COMMON_MARKER, DESKTOP_MARKER, WEB_MARKER);

    private static byte[] compile(String targetId) throws Exception {
        Path file = Path.of("main.vjava");
        ScriptFileAst ast = VJavaParser.parse(file, SCRIPT, targetId);
        Map<String, LabelNode> labels = new LinkedHashMap<>();
        for (LabelNode label : ast.labels()) {
            labels.put(label.name(), label);
        }
        ProjectAst project = new ProjectAst(Path.of("."), ProjectDescriptor.createDefault("Test"), List.of(file),
                Map.of(), Map.of(), Map.of(), Map.of(), labels, Map.of(), List.of(), ast.topLevelJavaBlocks(),
                List.of(), List.of(), List.of());
        JavaBlockCompiler.CompiledBytecodePackage pkg = new JavaBlockCompiler().compileToBytecode(project);
        assertFalse(pkg.classBytecode().isEmpty());
        StringBuilder all = new StringBuilder();
        pkg.classBytecode().values().forEach(bytes -> all.append(new String(bytes, StandardCharsets.ISO_8859_1)));
        return all.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static boolean contains(byte[] haystack, String needle) {
        return new String(haystack, StandardCharsets.ISO_8859_1).contains(needle);
    }

    @Test
    void webWasm32BytecodeContainsNoDesktopOnlyInstructions() throws Exception {
        byte[] bytecode = compile("web-wasm32");
        assertFalse(contains(bytecode, DESKTOP_MARKER), "Desktop-Block darf nicht im Bytecode landen");
        assertFalse(contains(bytecode, "java/nio/file/Files"), "Desktop-only-Aufruf darf nicht im Bytecode landen");
        assertTrue(contains(bytecode, WEB_MARKER), "@platform(web, mobile) bleibt für Web erhalten");
        assertTrue(contains(bytecode, COMMON_MARKER), "plattformneutraler Code bleibt erhalten");
    }

    @Test
    void desktopBytecodeKeepsDesktopBlockAndDropsWebBlock() throws Exception {
        byte[] bytecode = compile("macos-aarch64");
        assertTrue(contains(bytecode, DESKTOP_MARKER));
        assertTrue(contains(bytecode, "java/nio/file/Files"));
        assertFalse(contains(bytecode, WEB_MARKER));
        assertTrue(contains(bytecode, COMMON_MARKER));
    }

    @Test
    void mobileTargetKeepsMobileBlockOnly() throws Exception {
        byte[] bytecode = compile("android-arm64");
        assertTrue(contains(bytecode, WEB_MARKER));
        assertFalse(contains(bytecode, DESKTOP_MARKER));
    }

    @Test
    void statementLevelBlockIsRemovedFromParsedScriptForUnmatchedTarget() {
        String script = """
                define lena = Character("Lena")

                label start:
                    lena "Immer"
                    @platform(desktop) {
                        lena "Nur Desktop"
                    }
                    return
                """;
        ScriptFileAst web = VJavaParser.parse(Path.of("a.vjava"), script, "web-wasm32");
        ScriptFileAst desktop = VJavaParser.parse(Path.of("a.vjava"), script, "linux-x86_64");
        int webCount = web.labels().get(0).statements().size();
        int desktopCount = desktop.labels().get(0).statements().size();
        assertEquals(desktopCount - 1, webCount, "Desktop-Dialogzeile fehlt im Web-AST");
    }

    @Test
    void malformedBlockFailsLoudly() {
        assertThrows(IllegalArgumentException.class,
                () -> PlatformBlockFilter.filter("@platform(web) { offen", "web-wasm32"));
    }
}
