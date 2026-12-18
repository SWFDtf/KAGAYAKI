package de.swfdtf.tools;

import de.swfdtf.parser.VJavaTypeChecker;
import de.swfdtf.tools.IrVerifier.Code;
import de.swfdtf.tools.IrVerifier.Diagnostic;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5250}: absichtlich defektes KIR wird mit präziser Fehlermeldung inklusive Block-ID
 * abgelehnt. Jeder Defekt ist als KIR-Text geschrieben; geprüft werden Regelgruppe, Block-ID, Wertnummer und der
 * Meldungstext. Außerdem muss gültiges KIR (beide Lowerings, alle Testprogramme) fehlerfrei bleiben.
 */
class IrVerifierTest {

    private static KagayakiIr.Module module(String functions) {
        return KagayakiIr.parse("kir 1\nmodule m \"m.vjava\"\n\n" + functions);
    }

    private static List<Diagnostic> verify(String functions) {
        return IrVerifier.verify(module(functions));
    }

    /** Genau ein Verstoß dieser Gruppe in diesem Block; die Meldung nennt die Block-ID. */
    private static Diagnostic single(List<Diagnostic> all, Code code, int block, int value, String... fragments) {
        List<Diagnostic> hits = new ArrayList<>();
        for (Diagnostic d : all) {
            if (d.code() == code && d.block() == block && (value < 0 || d.value() == value)) {
                hits.add(d);
            }
        }
        assertEquals(1, hits.size(), "erwartet genau einen " + code + " in b" + block + ", alle: " + all);
        Diagnostic d = hits.get(0);
        assertTrue(d.message().contains("b" + block), "Meldung nennt Block-ID b" + block + ": " + d.message());
        assertTrue(d.toString().contains(" b" + block), d.toString());
        for (String f : fragments) {
            assertTrue(d.message().contains(f), "Meldung '" + d.message() + "' enthält '" + f + "'");
        }
        return d;
    }

    private static final String VALID = """
            fn f(%0: int, %1: int) -> int @1:1 {
            b0:
              br bool true, b1, b2 @2:1
            b1: preds(b0)
              %2: int = add %0, %1 @3:5
              jump b3 @3:5
            b2: preds(b0)
              %3: int = sub %0, int 1 @5:5
              jump b3 @5:5
            b3: preds(b1, b2)
              %4: int = phi [b1: %2], [b2: %3]
              ret %4 @6:5
            }
            """;

    @Test
    void validKirHasNoDiagnostics() {
        assertEquals(List.of(), verify(VALID));
    }

    @Test
    void typeMismatchNamesBlockValueAndTypes() {
        Diagnostic d = single(verify("""
                fn f(%0: int, %1: float) -> int @1:1 {
                b0:
                  %2: int = add %0, %1 @2:5
                  ret %2 @3:5
                }
                """), Code.TYPE, 0, 2, "add", "int", "float");
        assertEquals("f", d.function());
        assertEquals("[TYPE] f b0 %2: " + d.message(), d.toString());
    }

    @Test
    void branchOnNonBoolAndWrongReturnTypeAreRejected() {
        List<Diagnostic> all = verify("""
                fn f(%0: int) -> int @1:1 {
                b0:
                  br %0, b1, b2 @2:1
                b1: preds(b0)
                  ret float 1.5 @3:1
                b2: preds(b0)
                  ret @4:1
                }
                """);
        single(all, Code.TYPE, 0, -1, "Verzweigung", "int", "bool");
        single(all, Code.TYPE, 1, -1, "ret", "float", "int");
        single(all, Code.TYPE, 2, -1, "ohne Wert");
    }

    @Test
    void useInSiblingBranchViolatesDominance() {
        Diagnostic d = single(verify("""
                fn f(%0: int) -> int @1:1 {
                b0:
                  %1: bool = cmp.lt %0, int 3 @2:1
                  br %1, b1, b2 @2:1
                b1: preds(b0)
                  %2: int = add %0, int 1 @3:1
                  jump b3 @3:1
                b2: preds(b0)
                  %3: int = add %2, int 2 @4:1
                  jump b3 @4:1
                b3: preds(b1, b2)
                  %4: int = phi [b1: %2], [b2: %3]
                  ret %4 @5:1
                }
                """), Code.DOMINANCE, 2, 2, "b1", "b2");
        assertEquals(2, d.value());
    }

    @Test
    void useBeforeDefinitionInTheSameBlockViolatesDominance() {
        single(verify("""
                fn f(%0: int) -> int @1:1 {
                b0:
                  %2: int = add %1, int 1 @2:1
                  %1: int = add %0, int 1 @3:1
                  ret %2 @4:1
                }
                """), Code.DOMINANCE, 0, 1, "b0");
    }

    @Test
    void phiInputMustDominateItsPredecessor() {
        single(verify("""
                fn f(%0: int) -> int @1:1 {
                b0:
                  %1: bool = cmp.lt %0, int 3 @2:1
                  br %1, b1, b2 @2:1
                b1: preds(b0)
                  jump b3 @3:1
                b2: preds(b0)
                  %2: int = add %0, int 2 @4:1
                  jump b3 @4:1
                b3: preds(b1, b2)
                  %3: int = phi [b1: %2], [b2: %2]
                  ret %3 @5:1
                }
                """), Code.DOMINANCE, 3, 2, "b2", "b1");
    }

    @Test
    void loopCarriedValuesThroughPhiAreAccepted() {
        assertEquals(List.of(), verify("""
                fn f(%0: int) -> int @1:1 {
                b0:
                  jump b1 @1:1
                b1: preds(b0, b2)
                  %1: int = phi [b0: int 0], [b2: %3]
                  %2: bool = cmp.lt %1, %0 @2:1
                  br %2, b2, b3 @2:1
                b2: preds(b1)
                  %3: int = add %1, int 1 @3:1
                  jump b1 @3:1
                b3: preds(b1)
                  ret %1 @4:1
                }
                """));
    }

    @Test
    void missingTerminatorUnknownTargetAndSameTargetBranchAreRejected() {
        KagayakiIr.Function good = module(VALID).function("f");
        List<KagayakiIr.Block> blocks = new ArrayList<>(good.blocks());
        KagayakiIr.Block b3 = blocks.get(3);
        blocks.set(3, new KagayakiIr.Block(3, b3.predecessors(), b3.instructions(), null));
        List<Diagnostic> noTerm = IrVerifier.verify(new KagayakiIr.Module("m", "m.vjava",
                List.of(new KagayakiIr.Function("f", good.params(), good.returnType(), good.anchor(), blocks))));
        single(noTerm, Code.TERMINATOR, 3, -1, "keinen Terminator");

        List<Diagnostic> all = verify("""
                fn g(%0: bool) -> int @1:1 {
                b0:
                  br %0, b1, b1 @2:1
                b1: preds(b0, b0)
                  jump b9 @3:1
                }
                """);
        single(all, Code.TERMINATOR, 0, -1, "zweimal", "b1");
        single(all, Code.TERMINATOR, 1, -1, "unbekanntem Block b9");
    }

    @Test
    void missingOrInvalidAnchorsAreReportedUnlessDisabled() {
        String text = """
                fn f(%0: int) -> int {
                b0:
                  %1: int = add %0, int 1
                  %2: int = mul %1, int 2 @0:3
                  ret %2
                }
                """;
        List<Diagnostic> all = verify(text);
        assertTrue(all.stream().anyMatch(d -> d.code() == Code.ANCHOR && d.block() == -1), all.toString());
        single(all, Code.ANCHOR, 0, 1, "%1", "Positionsanker");
        single(all, Code.ANCHOR, 0, 2, "%2");
        long terminators = all.stream().filter(d -> d.code() == Code.ANCHOR && d.value() < 0 && d.block() == 0)
                .count();
        assertEquals(1, terminators, all.toString());
        assertEquals(List.of(), IrVerifier.verify(module(text), new IrVerifier.Options(false)));
    }

    @Test
    void callAndBuiltinSignaturesAreChecked() {
        List<Diagnostic> all = verify("""
                fn h(%0: int, %1: float) -> float @1:1 {
                b0:
                  ret %1 @1:1
                }
                fn f(%0: int) -> int @2:1 {
                b0:
                  %1: float = call h(%0) @3:1
                  %2: float = call h(%0, %0) @4:1
                  %3: int = call h(%0, float 1.0) @5:1
                  %4: int = call nirgendwo(%0) @6:1
                  %5: int = builtin toInt(int 3) @7:1
                  %6: float = builtin sqrt(float 4.0) @8:1
                  ret %0 @9:1
                }
                """);
        single(all, Code.TYPE, 0, 1, "erwartet 2 Argumente");
        single(all, Code.TYPE, 0, 2, "Argument 2", "float", "int");
        single(all, Code.TYPE, 0, 3, "liefert float");
        single(all, Code.TYPE, 0, 4, "unbekannter Funktion");
        single(all, Code.TYPE, 0, 5, "toInt", "float");
        assertEquals(5, all.stream().filter(d -> d.code() == Code.TYPE).count(), all.toString());
    }

    @Test
    void structuralDefectsAreLocatedInTheirBlock() {
        List<Diagnostic> all = verify("""
                fn f(%0: int) -> int @1:1 {
                b0: preds(b1)
                  jump b1 @1:1
                b1: preds(b0)
                  jump b0 @2:1
                b2:
                  ret int 1 @3:1
                }
                """);
        single(all, Code.STRUCTURE, 0, -1, "Eintrittsblock", "Vorgänger");
        single(all, Code.STRUCTURE, 2, -1, "nicht erreichbar");
        List<Diagnostic> preds = verify("""
                fn g(%0: bool) -> int @1:1 {
                b0:
                  br %0, b1, b2 @1:1
                b1: preds(b0, b2)
                  ret int 1 @2:1
                b2: preds(b0)
                  ret int 2 @3:1
                }
                """);
        single(preds, Code.STRUCTURE, 1, -1, "Vorgängerliste");
        List<Diagnostic> phi = verify("""
                fn p(%0: bool) -> int @1:1 {
                b0:
                  br %0, b1, b2 @1:1
                b1: preds(b0)
                  jump b3 @2:1
                b2: preds(b0)
                  jump b3 @3:1
                b3: preds(b1, b2)
                  %1: int = phi [b1: int 1], [b0: int 2]
                  ret %1 @4:1
                }
                """);
        single(phi, Code.STRUCTURE, 3, 1, "Phi %1", "Eingänge");
        List<Diagnostic> late = verify("""
                fn q(%0: bool) -> int @1:1 {
                b0:
                  br %0, b1, b2 @1:1
                b1: preds(b0)
                  jump b3 @2:1
                b2: preds(b0)
                  jump b3 @3:1
                b3: preds(b1, b2)
                  %1: int = neg int 1 @4:1
                  %2: int = phi [b1: int 1], [b2: int 2]
                  ret %2 @4:1
                }
                """);
        single(late, Code.STRUCTURE, 3, 2, "Blockanfang");
    }

    @Test
    void definitionsMustBeUniqueAndOperandsDefined() {
        List<Diagnostic> all = verify("""
                fn f(%0: int) -> int @1:1 {
                b0:
                  %1: int = add %0, int 1 @2:1
                  %1: int = add %0, int 2 @3:1
                  %2: int = add %9, int 1 @4:1
                  ret %2 @5:1
                }
                """);
        single(all, Code.DEFINITION, 0, 1, "mehrfach definiert");
        single(all, Code.DEFINITION, 0, 9, "%9", "nicht definiert");
    }

    @Test
    void verifyOrThrowReportsTheFirstDiagnosticWithItsBlock() {
        KagayakiIr.Module bad = module("""
                fn f(%0: int) -> bool @1:1 {
                b0:
                  ret %0 @2:1
                }
                """);
        IrVerifier.IrVerificationException ex = assertThrows(IrVerifier.IrVerificationException.class,
                () -> IrVerifier.verifyOrThrow(bad));
        assertTrue(ex.getMessage().contains("b0"), ex.getMessage());
        assertTrue(ex.getMessage().contains("ret"), ex.getMessage());
        assertEquals(1, ex.diagnostics().size());
        IrVerifier.verifyOrThrow(module(VALID));
    }

    @Test
    void everyLoweredTestProgramVerifiesCleanWithBothLowerings() {
        int functions = 0;
        for (var e : KagayakiIrTest.PROGRAMS.entrySet()) {
            VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource(e.getKey() + ".vjava", e.getValue());
            assertFalse(r.hasErrors(), r.diagnostics().toString());
            KagayakiIr.Module viaSsa = KagayakiIr.lower(r, e.getKey());
            assertEquals(List.of(), IrVerifier.verify(viaSsa), "SSA-Lowering " + e.getKey());
            KagayakiIr.Module viaAst = IrLowering.lower(r, e.getKey());
            assertEquals(List.of(), IrVerifier.verify(viaAst), "AST-Lowering " + e.getKey());
            assertNotNull(viaAst.function(viaSsa.functions().get(0).name()));
            functions += viaAst.functions().size();
        }
        assertTrue(functions >= 12, "Funktionen: " + functions);
        for (var e : IrLoweringTest.PROGRAMS.entrySet()) {
            assertEquals(List.of(), IrVerifier.verify(IrLowering.lowerSource(e.getKey() + ".vjava", e.getValue())));
        }
    }
}
