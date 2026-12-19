package de.swfdtf.lsp;

import de.swfdtf.parser.GreenToken;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Token-basierter Symbolindex einer vJava-Datei. Erfasst Deklarationen (Labels, Charaktere, Bilder, Definitionen,
 * Funktionen, Variablen, Screens) und Verweise (jump, call, show, hide). Die Narrative-Syntax liegt nicht im
 * Kern-AST, daher arbeitet der Index auf dem verlustfreien Token-Strom des CST-Parsers.
 */
final class FileTokenIndex {

    /**
     * Token mit Position.
     *
     * @param kind   Token-Art
     * @param text   Token-Text
     * @param start  UTF-16-Offset im Dokument
     * @param line   0-basierte Zeile
     * @param column 0-basierte UTF-16-Spalte
     */
    record Tok(VJavaSyntaxKind kind, String text, int start, int line, int column) {
    }

    /**
     * Deklaration eines Namens.
     *
     * @param name   Name
     * @param kind   {@code label}, {@code character}, {@code define}, {@code image}, {@code function},
     *               {@code variable}, {@code mutable} oder {@code screen}
     * @param detail Asset-Pfad bei Bildern, sonst der Wert der Definition (leer, wenn keiner)
     * @param start  Offset des Namens
     * @param line   0-basierte Zeile
     * @param column 0-basierte Spalte
     * @param length Länge des Namens
     */
    record Decl(String name, String kind, String detail, int start, int line, int column, int length) {
    }

    /**
     * Verweis auf einen Namen.
     *
     * @param name   Name
     * @param role   {@code jump}, {@code call}, {@code show} oder {@code hide}
     * @param start  Offset des Namens
     * @param line   0-basierte Zeile
     * @param column 0-basierte Spalte
     * @param length Länge des Namens
     */
    record Ref(String name, String role, int start, int line, int column, int length) {
    }

    /** Zähler aller Tokenisierungen (Beleg, dass ein warmer Start keine Datei neu tokenisiert). */
    private static final AtomicLong TOKENIZATIONS = new AtomicLong();

    private final String text;
    private String[] lines;
    private final List<Tok> tokens = new ArrayList<>();
    private final List<Tok> significant = new ArrayList<>();
    private boolean tokenized;
    private final List<Decl> decls = new ArrayList<>();
    private final List<Ref> refs = new ArrayList<>();
    private final Map<Integer, Decl> declByStart = new HashMap<>();
    private final Map<Integer, Ref> refByStart = new HashMap<>();
    private final Map<String, Integer> identCounts = new HashMap<>();

    /**
     * Indiziert einen Dokumenttext.
     *
     * @param text Dokumenttext
     */
    FileTokenIndex(String text) {
        this.text = text;
        ensureTokens();
        collect();
        buildLookups();
    }

    private FileTokenIndex(String text, List<Decl> restoredDecls, List<Ref> restoredRefs,
                           Map<String, Integer> restoredCounts) {
        this.text = text;
        decls.addAll(restoredDecls);
        refs.addAll(restoredRefs);
        identCounts.putAll(restoredCounts);
        buildLookups();
    }

    /**
     * Stellt einen Index aus gespeicherten Ergebnissen her, ohne den Text zu tokenisieren. Die Tokenliste wird erst
     * bei Bedarf ({@link #tokens()}, {@link #tokenAt(int)}) nachgeladen.
     *
     * @param text   Dokumenttext, zu dem die Ergebnisse gehören
     * @param decls  gespeicherte Deklarationen
     * @param refs   gespeicherte Verweise
     * @param counts gespeicherte Bezeichner-Häufigkeiten
     * @return wiederhergestellter Index
     */
    static FileTokenIndex restored(String text, List<Decl> decls, List<Ref> refs, Map<String, Integer> counts) {
        return new FileTokenIndex(text, decls, refs, counts);
    }

    /**
     * Liefert, wie oft seit Programmstart ein Dokumenttext tokenisiert wurde.
     *
     * @return Anzahl der Tokenisierungen
     */
    static long tokenizations() {
        return TOKENIZATIONS.get();
    }

    private void buildLookups() {
        for (Decl d : decls) {
            declByStart.putIfAbsent(d.start(), d);
        }
        for (Ref r : refs) {
            refByStart.put(r.start(), r);
        }
    }

    private synchronized void ensureTokens() {
        if (tokenized) {
            return;
        }
        TOKENIZATIONS.incrementAndGet();
        this.lines = text.split("\n", -1);
        int off = 0;
        int line = 0;
        int col = 0;
        for (GreenToken t : VJavaCstParser.tokenize(text)) {
            String s = t.text();
            Tok tok = new Tok(t.kind(), s, off, line, col);
            tokens.add(tok);
            if (t.kind().category() != VJavaSyntaxKind.Category.TRIVIA) {
                significant.add(tok);
            }
            int nl = s.lastIndexOf('\n');
            if (nl >= 0) {
                for (int i = 0; i < s.length(); i++) {
                    if (s.charAt(i) == '\n') {
                        line++;
                    }
                }
                col = s.length() - nl - 1;
            } else {
                col += s.length();
            }
            off += s.length();
        }
        tokenized = true;
    }

    /**
     * Liefert den indizierten Text.
     *
     * @return Dokumenttext
     */
    String text() {
        return text;
    }

    /**
     * Liefert eine Zeile ohne Zeilenende.
     *
     * @param line 0-basierte Zeile
     * @return Zeilentext oder leer, wenn außerhalb
     */
    String line(int line) {
        ensureTokens();
        if (line < 0 || line >= lines.length) {
            return "";
        }
        return lines[line].replace("\r", "");
    }

    /**
     * Liefert alle Tokens inklusive Trivia.
     *
     * @return Tokens in Dokumentreihenfolge
     */
    List<Tok> tokens() {
        ensureTokens();
        return tokens;
    }

    /**
     * Liefert das Token, das einen Offset enthält.
     *
     * @param offset Zeichen-Offset
     * @return Token oder {@code null}
     */
    Tok tokenAt(int offset) {
        ensureTokens();
        int lo = 0;
        int hi = tokens.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            Tok t = tokens.get(mid);
            if (offset < t.start()) {
                hi = mid - 1;
            } else if (offset >= t.start() + t.text().length()) {
                lo = mid + 1;
            } else {
                return t;
            }
        }
        return null;
    }

    /**
     * Liefert alle Deklarationen.
     *
     * @return Deklarationen in Dokumentreihenfolge
     */
    List<Decl> decls() {
        return decls;
    }

    /**
     * Liefert alle Verweise.
     *
     * @return Verweise in Dokumentreihenfolge
     */
    List<Ref> refs() {
        return refs;
    }

    /**
     * Liefert die Deklaration an einem Token-Start.
     *
     * @param start Token-Offset
     * @return Deklaration oder {@code null}
     */
    Decl declAt(int start) {
        return declByStart.get(start);
    }

    /**
     * Liefert den Verweis an einem Token-Start.
     *
     * @param start Token-Offset
     * @return Verweis oder {@code null}
     */
    Ref refAt(int start) {
        return refByStart.get(start);
    }

    /**
     * Zählt Vorkommen jedes Bezeichners (Häufigkeit für das Ranking).
     *
     * @return Zähler je Bezeichner
     */
    Map<String, Integer> identCounts() {
        return identCounts;
    }

    private void collect() {
        for (int i = 0; i < significant.size(); i++) {
            Tok t = significant.get(i);
            if (t.kind() == VJavaSyntaxKind.IDENT) {
                identCounts.merge(t.text(), 1, Integer::sum);
            }
            boolean lineStart = i == 0 || significant.get(i - 1).line() != t.line();
            Tok next = at(i + 1);
            switch (t.kind()) {
                case LABEL_KW -> declareNext(next, "label", "");
                case DEF_KW -> declareNext(next, "function", "");
                case LET_KW -> declareNext(next, "variable", "");
                case VAR_KW -> declareNext(next, "mutable", "");
                case JUMP_KW -> referenceNext(next, "jump");
                case CALL_KW -> referenceNext(next, "call");
                case DEFINE_KW -> defineAt(i, next);
                case IDENT -> {
                    if (lineStart && "image".equals(t.text())) {
                        imageAt(i);
                    } else if (lineStart && "screen".equals(t.text())) {
                        declareNext(next, "screen", "");
                    } else if (lineStart && ("show".equals(t.text()) || "hide".equals(t.text()))) {
                        referenceNext(next, t.text());
                    }
                }
                default -> {
                }
            }
        }
    }

    private Tok at(int i) {
        return i < significant.size() ? significant.get(i) : null;
    }

    private void declareNext(Tok name, String kind, String detail) {
        if (name != null && name.kind() == VJavaSyntaxKind.IDENT) {
            decls.add(new Decl(name.text(), kind, detail, name.start(), name.line(), name.column(),
                    name.text().length()));
        }
    }

    private void referenceNext(Tok name, String role) {
        if (name != null && name.kind() == VJavaSyntaxKind.IDENT) {
            refs.add(new Ref(name.text(), role, name.start(), name.line(), name.column(), name.text().length()));
        }
    }

    private void defineAt(int i, Tok name) {
        if (name == null || name.kind() != VJavaSyntaxKind.IDENT) {
            return;
        }
        Tok eq = at(i + 2);
        Tok rhs = at(i + 3);
        if (eq != null && eq.kind() == VJavaSyntaxKind.EQ && rhs != null) {
            boolean character = rhs.kind() == VJavaSyntaxKind.IDENT && "Character".equals(rhs.text());
            declareNext(name, character ? "character" : "define", character ? "" : rhs.text());
        } else {
            declareNext(name, "define", "");
        }
    }

    /** {@code image <tag> [attribute ...] = "<pfad>"}: Tag ist das erste Wort, der Pfad steht nach dem {@code =}. */
    private void imageAt(int i) {
        Tok tag = at(i + 1);
        if (tag == null || tag.kind() != VJavaSyntaxKind.IDENT) {
            return;
        }
        int j = i + 2;
        while (at(j) != null && at(j).kind() == VJavaSyntaxKind.IDENT && at(j).line() == tag.line()) {
            j++;
        }
        String path = "";
        if (at(j) != null && at(j).kind() == VJavaSyntaxKind.EQ && at(j + 1) != null
                && at(j + 1).kind() == VJavaSyntaxKind.STRING) {
            String raw = at(j + 1).text();
            path = raw.length() >= 2 ? raw.substring(1, raw.length() - 1) : raw;
        }
        declareNext(tag, "image", path);
    }
}
