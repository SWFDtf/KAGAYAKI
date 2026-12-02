package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Fehlerwiederherstellung mit Synchronisationsmengen für {@code .vjava}-Quelltext ({@code #5247}).
 *
 * <p>Die Strategie arbeitet auf dem verlustfreien Token-Strom von {@link VJavaCstParser#tokenize(String)} und liefert
 * je Ursache genau eine {@link Diagnostic} sowie einen reparierten Quelltext, den der {@link VJavaCstParser} ohne
 * Folgefehler parst:</p>
 * <ul>
 *   <li><b>Token-Einfügung:</b> Eine fehlende schließende Klammer ({@code )}, {@code ]}, {@code &#125;}) wird am
 *       Zeilenende eingefügt (vor einem abschließenden Blockdoppelpunkt); ein fehlender Doppelpunkt hinter
 *       {@code label}, {@code menu}, {@code if}, {@code elif}, {@code else} und {@code enum} wird ergänzt.
 *       Schließt eine Klammer eine tiefer liegende Öffnung, werden die dazwischen offenen Klammern zuerst
 *       geschlossen.</li>
 *   <li><b>Panic-Mode:</b> Eine überzählige schließende Klammer wird verworfen. Ein nicht geschlossener String oder
 *       Java-Block macht den Rest seiner Anweisung unzuverlässig; die Strategie überspringt ihn bis zur
 *       Synchronisationsmenge {@link #SYNC_AT_STATEMENT_END} und meldet dafür nur die eine Ursache.</li>
 *   <li><b>Grenzen:</b> Anweisung = logische Zeile, Block = eingerückte Folgezeilen. Der Klammerzustand wird an
 *       jedem Zeilenende zurückgesetzt, ein Fehler kann daher nie in Folgeanweisungen oder in umgebende Blöcke
 *       „durchbluten“.</li>
 * </ul>
 */
public final class RecoveryStrategy {

    /** Synchronisationsmenge der Panic-Mode-Wiederherstellung: das Anweisungsende (Zeilenumbruch). */
    public static final Set<VJavaSyntaxKind> SYNC_AT_STATEMENT_END = Set.of(VJavaSyntaxKind.NEWLINE);

    private static final Set<VJavaSyntaxKind> REQUIRES_COLON = Set.of(
            VJavaSyntaxKind.LABEL_KW, VJavaSyntaxKind.MENU_KW, VJavaSyntaxKind.IF_KW, VJavaSyntaxKind.ELIF_KW,
            VJavaSyntaxKind.ELSE_KW, VJavaSyntaxKind.ENUM_KW);

    private RecoveryStrategy() {
    }

    /** Ursache einer Diagnose. */
    public enum Kind {
        /** Eine geöffnete Klammer wurde nicht geschlossen. */
        MISSING_CLOSING_DELIMITER,
        /** Eine schließende Klammer hat keine passende Öffnung. */
        UNEXPECTED_CLOSING_DELIMITER,
        /** Hinter einem Blockkopf fehlt der Doppelpunkt. */
        MISSING_COLON,
        /** Ein String ist nicht geschlossen. */
        UNTERMINATED_STRING,
        /** Ein Java-Block {@code @->{ … }<<} ist nicht geschlossen. */
        UNTERMINATED_JAVA_BLOCK,
        /** Ein Zeichen gehört nicht zur Sprache. */
        INVALID_CHARACTER
    }

    /**
     * Diagnose mit Position im Originaltext.
     *
     * @param kind    Ursache
     * @param offset  UTF-16-Offset (Einfügestelle bzw. Beginn des betroffenen Tokens)
     * @param length  Länge des betroffenen Tokens (0 bei Einfügungen)
     * @param line    0-basierte Zeile
     * @param column  0-basierte UTF-16-Spalte
     * @param message Meldung
     */
    public record Diagnostic(Kind kind, int offset, int length, int line, int column, String message) {
    }

    /**
     * Textänderung der Reparatur.
     *
     * @param offset       Beginn im Originaltext
     * @param deleteLength Anzahl entfernter Zeichen
     * @param insert       eingefügter Text
     */
    public record Edit(int offset, int deleteLength, String insert) {
    }

    /**
     * Ergebnis der Wiederherstellung.
     *
     * @param repaired    reparierter Quelltext
     * @param diagnostics Diagnosen in Quellreihenfolge, eine je Ursache
     * @param edits       angewendete Änderungen in Quellreihenfolge
     */
    public record Result(String repaired, List<Diagnostic> diagnostics, List<Edit> edits) {
        /** Kopiert die Listen unveränderlich. */
        public Result {
            diagnostics = List.copyOf(diagnostics);
            edits = List.copyOf(edits);
        }

        /**
         * Prüft, ob nichts zu reparieren war.
         *
         * @return {@code true} ohne Diagnosen
         */
        public boolean clean() {
            return diagnostics.isEmpty();
        }
    }

    private record Open(VJavaSyntaxKind kind, int offset) {
    }

    private record Tok(VJavaSyntaxKind kind, String text, int offset) {
        int end() {
            return offset + text.length();
        }
    }

    /**
     * Analysiert und repariert einen Quelltext.
     *
     * @param source {@code .vjava}-Quelltext
     * @return reparierter Text samt Diagnosen
     */
    public static Result recover(String source) {
        Objects.requireNonNull(source, "source");
        LineIndex index = new LineIndex(source);
        List<Diagnostic> diagnostics = new ArrayList<>();
        List<Edit> edits = new ArrayList<>();
        List<Tok> line = new ArrayList<>();
        int offset = 0;
        for (GreenToken t : VJavaCstParser.tokenize(source)) {
            Tok tok = new Tok(t.kind(), t.text(), offset);
            offset += t.text().length();
            if (SYNC_AT_STATEMENT_END.contains(tok.kind())) {
                recoverStatement(line, index, diagnostics, edits);
                line.clear();
            } else if (!tok.kind().isTrivia()) {
                line.add(tok);
            }
        }
        recoverStatement(line, index, diagnostics, edits);
        diagnostics.sort(Comparator.comparingInt(Diagnostic::offset));
        edits.sort(Comparator.comparingInt(Edit::offset));
        return new Result(apply(source, edits), diagnostics, edits);
    }

    private static void recoverStatement(List<Tok> sig, LineIndex index, List<Diagnostic> diags, List<Edit> edits) {
        if (sig.isEmpty()) {
            return;
        }
        Deque<Open> stack = new ArrayDeque<>();
        StringBuilder tail = new StringBuilder();
        boolean panic = false;
        for (Tok t : sig) {
            VJavaSyntaxKind k = t.kind();
            if (k == VJavaSyntaxKind.ERROR_TOKEN) {
                if (t.text().startsWith("@->{")) {
                    diags.add(diag(index, Kind.UNTERMINATED_JAVA_BLOCK, t, "Nicht geschlossener Java-Block"));
                    panic = true;
                } else if (t.text().startsWith("\"") || t.text().startsWith("'")) {
                    diags.add(diag(index, Kind.UNTERMINATED_STRING, t, "Nicht geschlossener String"));
                    panic = true;
                } else {
                    diags.add(diag(index, Kind.INVALID_CHARACTER, t, "Ungültiges Zeichen '" + t.text() + "'"));
                }
            } else if (isOpener(k)) {
                stack.push(new Open(k, t.offset()));
            } else if (isCloser(k)) {
                closeDelimiter(t, stack, index, diags, edits);
            }
            if (panic) {
                break;
            }
        }
        if (panic) {
            return;
        }
        Tok last = sig.get(sig.size() - 1);
        boolean endsWithColon = last.kind() == VJavaSyntaxKind.COLON;
        int closerAt = endsWithColon ? last.offset() : last.end();
        while (!stack.isEmpty()) {
            Open open = stack.pop();
            String closer = closerFor(open.kind());
            tail.append(closer);
            diags.add(positioned(index, Kind.MISSING_CLOSING_DELIMITER, open.offset(), 1,
                    "Fehlende schließende Klammer '" + closer + "' für '" + openerText(open.kind()) + "'"));
        }
        boolean needsColon = REQUIRES_COLON.contains(sig.get(0).kind()) && !endsWithColon;
        if (needsColon && tail.length() == 0) {
            edits.add(new Edit(last.end(), 0, ":"));
            diags.add(positioned(index, Kind.MISSING_COLON, last.end(), 0,
                    "Fehlender Doppelpunkt hinter '" + sig.get(0).text() + "'"));
        } else {
            if (needsColon) {
                tail.append(':');
                diags.add(positioned(index, Kind.MISSING_COLON, last.end(), 0,
                        "Fehlender Doppelpunkt hinter '" + sig.get(0).text() + "'"));
            }
            if (tail.length() > 0) {
                edits.add(new Edit(closerAt, 0, tail.toString()));
            }
        }
    }

    private static void closeDelimiter(Tok t, Deque<Open> stack, LineIndex index, List<Diagnostic> diags,
                                       List<Edit> edits) {
        VJavaSyntaxKind want = openerFor(t.kind());
        boolean present = stack.stream().anyMatch(o -> o.kind() == want);
        if (!present) {
            diags.add(diag(index, Kind.UNEXPECTED_CLOSING_DELIMITER, t,
                    "Überzählige schließende Klammer '" + t.text() + "'"));
            edits.add(new Edit(t.offset(), t.text().length(), ""));
            return;
        }
        while (stack.peek().kind() != want) {
            Open open = stack.pop();
            String closer = closerFor(open.kind());
            edits.add(new Edit(t.offset(), 0, closer));
            diags.add(positioned(index, Kind.MISSING_CLOSING_DELIMITER, open.offset(), 1,
                    "Fehlende schließende Klammer '" + closer + "' für '" + openerText(open.kind()) + "'"));
        }
        stack.pop();
    }

    private static String apply(String source, List<Edit> edits) {
        StringBuilder out = new StringBuilder(source.length() + 8);
        int pos = 0;
        for (Edit e : edits) {
            out.append(source, pos, e.offset()).append(e.insert());
            pos = e.offset() + e.deleteLength();
        }
        return out.append(source, pos, source.length()).toString();
    }

    private static Diagnostic diag(LineIndex index, Kind kind, Tok t, String message) {
        return positioned(index, kind, t.offset(), t.text().length(), message);
    }

    private static Diagnostic positioned(LineIndex index, Kind kind, int offset, int length, String message) {
        LineIndex.Position p = index.positionAtChar(offset);
        return new Diagnostic(kind, offset, length, p.line(), p.column(), message);
    }

    private static boolean isOpener(VJavaSyntaxKind k) {
        return k == VJavaSyntaxKind.L_PAREN || k == VJavaSyntaxKind.L_BRACK || k == VJavaSyntaxKind.L_CURLY;
    }

    private static boolean isCloser(VJavaSyntaxKind k) {
        return k == VJavaSyntaxKind.R_PAREN || k == VJavaSyntaxKind.R_BRACK || k == VJavaSyntaxKind.R_CURLY;
    }

    private static VJavaSyntaxKind openerFor(VJavaSyntaxKind closer) {
        return switch (closer) {
            case R_PAREN -> VJavaSyntaxKind.L_PAREN;
            case R_BRACK -> VJavaSyntaxKind.L_BRACK;
            default -> VJavaSyntaxKind.L_CURLY;
        };
    }

    private static String closerFor(VJavaSyntaxKind opener) {
        return switch (opener) {
            case L_PAREN -> ")";
            case L_BRACK -> "]";
            default -> "}";
        };
    }

    private static String openerText(VJavaSyntaxKind opener) {
        return switch (opener) {
            case L_PAREN -> "(";
            case L_BRACK -> "[";
            default -> "{";
        };
    }
}
