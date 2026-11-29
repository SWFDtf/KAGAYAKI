package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1024}: Module, selektive Importe, Aliasing, Sichtbarkeit und Zyklenerkennung.
 */
class VJavaModuleSystemTest {

    private static final String MATH = """
            module game.math
            pub record Vec(x: Float, y: Float)
            pub def clamp(v: Float, lo: Float, hi: Float) -> Float:
                if v < lo:
                    return lo
                elif v > hi:
                    return hi
                return v
            def secret() = 42
            def helper(v: Vec) = Vec(clamp(v.x, 0.0, 1.0), clamp(v.y, 0.0, 1.0))
            export helper
            """;

    private static VJavaCoreAst.ModuleUnit unit(String file, String src) {
        return VJavaCoreParser.parse(file, src);
    }

    private static String dump(List<VJavaDiagnostic> diags) {
        return diags.stream().map(VJavaDiagnostic::toString).collect(Collectors.joining("\n"));
    }

    @Test
    void cyclicModuleDependenciesReportCyclicModuleImport() {
        VJavaModuleSystem.LinkResult link = VJavaModuleSystem.link(List.of(
                unit("a.vjava", "module a\nimport b\npub def fa() = 1\n"),
                unit("b.vjava", "module b\nfrom c import fc\npub def fb() = fc()\n"),
                unit("c.vjava", "module c\nimport a as alpha\npub def fc() = alpha.fa()\n"),
                unit("d.vjava", "module d\nimport d\n")));
        List<VJavaDiagnostic> cycles = link.diagnostics().stream()
                .filter(d -> d.code() == VJavaDiagnostic.Code.CYCLIC_MODULE_IMPORT).toList();
        assertEquals(2, cycles.size(), dump(link.diagnostics()));
        assertTrue(cycles.get(0).message().contains("a -> b -> c -> a"), cycles.get(0).message());
        assertTrue(cycles.get(1).message().contains("d -> d"), cycles.get(1).message());
        assertEquals("c.vjava", cycles.get(0).sourceFile());
        assertTrue(link.hasErrors());
    }

    @Test
    void nonExportedSymbolsStayInaccessibleFromOutside() {
        VJavaTypeChecker.Result viaFrom = VJavaTypeChecker.checkUnits(List.of(unit("math.vjava", MATH),
                unit("combat.vjava", "module game.combat\nfrom game.math import secret\n")));
        assertTrue(viaFrom.has(VJavaDiagnostic.Code.SYMBOL_NOT_EXPORTED), dump(viaFrom.diagnostics()));

        VJavaTypeChecker.Result viaAlias = VJavaTypeChecker.checkUnits(List.of(unit("math.vjava", MATH),
                unit("combat.vjava", "module game.combat\nimport game.math as gm\ndef f() = gm.secret()\n")));
        assertTrue(viaAlias.has(VJavaDiagnostic.Code.SYMBOL_NOT_EXPORTED), dump(viaAlias.diagnostics()));

        VJavaTypeChecker.Result unqualified = VJavaTypeChecker.checkUnits(List.of(unit("math.vjava", MATH),
                unit("combat.vjava", "module game.combat\nimport game.math\ndef f() = secret()\n")));
        assertTrue(unqualified.has(VJavaDiagnostic.Code.UNKNOWN_SYMBOL), dump(unqualified.diagnostics()));

        VJavaTypeChecker.Result unknownModule = VJavaTypeChecker.checkUnits(List.of(
                unit("combat.vjava", "module game.combat\nimport game.nothing\n")));
        assertTrue(unknownModule.has(VJavaDiagnostic.Code.UNKNOWN_MODULE));

        VJavaModuleSystem.LinkedModule math = VJavaModuleSystem.link(List.of(unit("math.vjava", MATH)))
                .module("game.math");
        assertEquals(java.util.Set.of("Vec", "clamp", "helper"), math.exportedNames());
        assertFalse(math.exports("secret"));
    }

    @Test
    void selectiveImportsAliasesAndQualifiedTypesWorkAcrossModules() {
        String combat = """
                module game.combat
                import game.math as gm
                from game.math import clamp as limit, Vec
                pub def knockback(v: gm.Vec, power: Float) -> Vec:
                    let n = gm.helper(v)
                    return Vec(limit(n.x * power, -2.0, 2.0), n.y * power)
                def internal() = 1
                """;
        String main = """
                module main
                from game.combat import knockback
                import game.math
                def run() = knockback(math.Vec(0.5, 3.0), 3.0)
                """;
        List<VJavaCoreAst.ModuleUnit> units = List.of(unit("main.vjava", main), unit("combat.vjava", combat),
                unit("math.vjava", MATH));
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkUnits(units);
        assertFalse(checked.hasErrors(), dump(checked.diagnostics()));
        assertEquals(List.of("game.math", "game.combat", "main"),
                checked.link().modules().stream().map(VJavaModuleSystem.LinkedModule::name).toList());
        assertEquals("(Vec, Float) -> Vec", checked.typeOf("game.combat", "knockback"));

        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(checked);
        assertEquals("Vec(x=1.5, y=3.0)", in.call("main", "run").toString());

        VJavaTypeChecker.Result privateAccess = VJavaTypeChecker.checkUnits(List.of(unit("math.vjava", MATH),
                unit("combat.vjava", combat),
                unit("main.vjava", "module main\nimport game.combat as gc\ndef f() = gc.internal()\n")));
        assertTrue(privateAccess.has(VJavaDiagnostic.Code.SYMBOL_NOT_EXPORTED));
        assertThrows(VJavaDiagnostic.CompilationFailure.class,
                () -> VJavaCoreInterpreter.fromChecked(privateAccess));
    }

    @Test
    void modulesCanBeDeclaredInsideRegularVjavaScripts() {
        VJavaAst.ScriptFileAst lib = VJavaParser.parse(Path.of("scripts/lib.vjava"), """
                module story.lib
                pub def greet(name: String) = "Hallo " + name
                label lib_label:
                    "Text"
                """);
        VJavaAst.ScriptFileAst app = VJavaParser.parse(Path.of("scripts/app.vjava"), """
                from story.lib import greet
                def welcome() = greet("Schneewittchen")
                label start:
                    "Start"
                """);
        VJavaTypeChecker.Result checked = VJavaTypeChecker.check(
                VJavaModuleSystem.linkScriptFiles(List.of(lib, app)));
        assertFalse(checked.hasErrors(), dump(checked.diagnostics()));
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(checked);
        assertEquals("Hallo Schneewittchen", in.call("app", "welcome"));
    }
}
