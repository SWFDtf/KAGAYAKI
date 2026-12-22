package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@link VJavaGithubAnnotations} ({@code #5349}): Die Annotation trägt Datei und Zeile der
 * Diagnose, damit GitHub sie an der korrekten Stelle eines Pull-Requests anzeigt.
 */
class VJavaGithubAnnotationsTest {

    @Test
    void fehlerTraegtDateiZeileUndSpalte() {
        VJavaDiagnostic diagnostic = new VJavaDiagnostic("E101", "unknown-label", VJavaLinter.Severity.ERROR,
                "Label fehlt", "scripts/akt1.vjava", new VJavaDiagnostic.Span(12, 3, 12, 9), List.of(), List.of());

        assertEquals("::error file=scripts/akt1.vjava,line=12,col=3,title=unknown-label::Label fehlt",
                VJavaGithubAnnotations.annotation(diagnostic));
    }

    @Test
    void warnungUndHinweisWerdenAufGithubStufenAbgebildet() {
        VJavaDiagnostic warning = new VJavaDiagnostic("W1", "rule", VJavaLinter.Severity.WARNING,
                "x", "a.vjava", VJavaDiagnostic.Span.line(2), List.of(), List.of());
        VJavaDiagnostic info = new VJavaDiagnostic("I1", "rule", VJavaLinter.Severity.INFO,
                "x", "a.vjava", VJavaDiagnostic.Span.line(3), List.of(), List.of());

        assertEquals("::warning file=a.vjava,line=2,col=1,title=rule::x",
                VJavaGithubAnnotations.annotation(warning));
        assertEquals("::notice file=a.vjava,line=3,col=1,title=rule::x",
                VJavaGithubAnnotations.annotation(info));
    }

    @Test
    void sonderzeichenWerdenMaskiert() {
        VJavaDiagnostic diagnostic = new VJavaDiagnostic("E2", "r:1", VJavaLinter.Severity.ERROR,
                "100%\nzeile", "a,b:c.vjava", VJavaDiagnostic.Span.line(7), List.of(), List.of());

        assertEquals("::error file=a%2Cb%3Ac.vjava,line=7,col=1,title=r%3A1::100%25%0Azeile",
                VJavaGithubAnnotations.annotation(diagnostic));
    }

    @Test
    void mehrereDiagnosenStehenZeilenweise() {
        VJavaDiagnostic first = new VJavaDiagnostic("E1", "r", VJavaLinter.Severity.ERROR,
                "a", "x.vjava", VJavaDiagnostic.Span.line(1), List.of(), List.of());
        VJavaDiagnostic second = new VJavaDiagnostic("E2", "r", VJavaLinter.Severity.ERROR,
                "b", "x.vjava", VJavaDiagnostic.Span.line(5), List.of(), List.of());

        assertEquals("::error file=x.vjava,line=1,col=1,title=r::a\n::error file=x.vjava,line=5,col=1,title=r::b",
                VJavaGithubAnnotations.annotations(List.of(first, second)));
    }
}
