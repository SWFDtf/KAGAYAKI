package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Signaturhilfe ({@code #5236}): findet rückwärts über die CST-Token den innersten offenen Aufruf (auch beim
 * unfertigen Tippen) und zeigt Parameterliste, aktiven Parameter, Default-Werte und Named Arguments.
 */
public final class SignatureHelpProvider {

    /**
     * Signatur des innersten Aufrufs.
     *
     * @param label           z. B. {@code inner(a, b: int = 2)}
     * @param parameters      Parametertexte inklusive Typ und Default
     * @param activeParameter Index des aktiven Parameters, {@code -1} wenn keiner passt
     */
    public record Signature(String label, List<String> parameters, int activeParameter) {
    }

    private final AnalysisDatabase db;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analyse-Datenbank
     */
    public SignatureHelpProvider(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * {@code textDocument/signatureHelp}.
     *
     * @param file   Datei
     * @param offset Cursor-Offset
     * @return Signatur oder leer
     */
    public Optional<Signature> signatureHelp(String file, int offset) {
        if (db.fileText(file) == null) {
            return Optional.empty();
        }
        List<SyntaxToken> tokens = VJavaReferences.significant(db.parse(file).syntax());
        int last = tokens.size() - 1;
        while (last >= 0 && tokens.get(last).offset() >= offset) {
            last--;
        }
        int depth = 0;
        int commas = 0;
        int segmentStart = -1;
        for (int i = last; i >= 0; i--) {
            String t = tokens.get(i).text();
            if (t.equals(")") || t.equals("]")) {
                depth++;
            } else if ((t.equals("(") || t.equals("[")) && depth > 0) {
                depth--;
            } else if (t.equals("[")) {
                commas = 0;
                segmentStart = -1;
            } else if (t.equals("(")) {
                if (i > 0 && tokens.get(i - 1).kind() == VJavaSyntaxKind.IDENT) {
                    int first = segmentStart < 0 ? i + 1 : segmentStart;
                    String named = first + 1 <= last && tokens.get(first + 1).text().equals("=")
                            ? tokens.get(first).text() : null;
                    return signature(file, tokens.get(i - 1).text(), commas, named);
                }
                commas = 0;
                segmentStart = -1;
            } else if (t.equals(",") && depth == 0) {
                if (segmentStart < 0) {
                    segmentStart = i + 1;
                }
                commas++;
            }
        }
        return Optional.empty();
    }

    private Optional<Signature> signature(String file, String name, int commas, String named) {
        List<String> files = new ArrayList<>(db.files());
        files.remove(file);
        files.add(0, file);
        for (String f : files) {
            for (SyntaxNode decl : db.parse(f).syntax().root().descendants()) {
                VJavaSyntaxKind k = decl.kind();
                if (k != VJavaSyntaxKind.FN_DECL && k != VJavaSyntaxKind.LABEL_DECL
                        && k != VJavaSyntaxKind.RECORD_DECL || !name.equals(declaredName(decl))) {
                    continue;
                }
                List<String> params = new ArrayList<>();
                List<String> names = new ArrayList<>();
                for (SyntaxNode list : decl.childNodes()) {
                    if (list.kind() != VJavaSyntaxKind.PARAM_LIST) {
                        continue;
                    }
                    for (SyntaxNode p : list.childNodes()) {
                        if (p.kind() == VJavaSyntaxKind.PARAM) {
                            params.add(p.text().strip());
                            names.add(declaredName(p));
                        }
                    }
                }
                int active = named != null ? names.indexOf(named) : commas < params.size() ? commas : -1;
                return Optional.of(new Signature(name + "(" + String.join(", ", params) + ")", params, active));
            }
        }
        return Optional.empty();
    }

    private static String declaredName(SyntaxNode decl) {
        for (SyntaxNode c : decl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.NAME) {
                return c.text().strip();
            }
        }
        return "";
    }
}
