package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxElement;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Change-Signature-Refactoring ({@code #5277}) für {@code def}-Funktionen und Labels mit Parametern: ändert
 * Reihenfolge, Namen und Defaults der Parameter, fügt Parameter hinzu oder entfernt sie und passt alle Aufrufstellen
 * im Arbeitsbereich an.
 *
 * <p>Aufrufstellen sind {@code f(…)} in der Definitionsdatei und in Dateien, die {@code f} per
 * {@code from m import f [as g]} importieren, {@code q.f(…)} bei {@code import m [as q]} sowie {@code call l(…)} bei
 * Labels. Jede Aufrufstelle wird <em>vollständig positional</em> neu geschrieben: nicht angegebene Argumente werden
 * mit dem alten Default ausgefüllt, neue Parameter mit ihrem Default belegt, benannte Argumente aufgelöst. Dadurch
 * bleibt die Semantik auch dort erhalten, wo die Sprache keine Defaults kennt; in der Signatur selbst stehen Defaults
 * nur bei Labels und bei {@code def}s, die bereits Defaults verwenden. Parameterumbenennungen ziehen alle
 * Verwendungen im Rumpf nach. Verweigert wird bei unpassenden Aufrufstellen, entfallenden Argumenten mit
 * Seiteneffekt, Namenskonflikten und wenn das Ergebnis mehr Fehler (Syntax, Typen) hätte als das Original.</p>
 */
public final class ChangeSignatureRefactor {

    /**
     * Wunsch für einen Parameter der neuen Signatur.
     *
     * @param oldName      Name des bisherigen Parameters oder {@code null} bei einem neuen Parameter
     * @param name         neuer Name
     * @param type         neue Typannotation (ohne Doppelpunkt) oder {@code null} für „unverändert“
     * @param defaultValue Default-Ausdruck; {@code null} = unverändert (neu: keiner), leer = Default entfernen
     */
    public record ParamSpec(String oldName, String name, String type, String defaultValue) {

        /**
         * Behält einen Parameter unverändert.
         *
         * @param name Name
         * @return Wunsch
         */
        public static ParamSpec keep(String name) {
            return new ParamSpec(name, name, null, null);
        }

        /**
         * Benennt einen Parameter um.
         *
         * @param oldName bisheriger Name
         * @param newName neuer Name
         * @return Wunsch
         */
        public static ParamSpec rename(String oldName, String newName) {
            return new ParamSpec(oldName, newName, null, null);
        }

        /**
         * Fügt einen neuen Parameter mit Default hinzu.
         *
         * @param name         Name
         * @param defaultValue Default-Ausdruck, der an bestehenden Aufrufstellen eingesetzt wird
         * @return Wunsch
         */
        public static ParamSpec added(String name, String defaultValue) {
            return new ParamSpec(null, name, null, defaultValue);
        }

        /**
         * Ändert den Default eines bestehenden Parameters.
         *
         * @param name         Name
         * @param defaultValue neuer Default-Ausdruck
         * @return Wunsch
         */
        public static ParamSpec withDefault(String name, String defaultValue) {
            return new ParamSpec(name, name, null, defaultValue);
        }
    }

    private record OldParam(String name, String annotation, String defaultText, int offset) {
    }

    private record Op(int offset, int kind, int length, String payload) {
    }

    private static final int OP_SITE = 0;
    private static final int OP_RENAME = 1;
    private static final int OP_SIGNATURE = 2;

    private final AnalysisDatabase db;

    /**
     * Erzeugt das Refactoring.
     *
     * @param db Analyse-Datenbank
     */
    public ChangeSignatureRefactor(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Ändert die Signatur der Funktion oder des Labels am Offset.
     *
     * @param file   Datei
     * @param offset Offset im Namen der Deklaration oder einer Aufrufstelle
     * @param specs  neue Parameterliste
     * @return Ergebnis mit Änderung (mehrere Dateien möglich) oder Verweigerungsgrund
     */
    public RefactoringResult change(String file, int offset, List<ParamSpec> specs) {
        String text = db.fileText(file);
        if (text == null) {
            return RefactoringResult.refused("Unbekanntes Dokument: " + file);
        }
        SyntaxToken token = db.parse(file).syntax().root().tokenAt(offset);
        SyntaxNode ctx = token == null ? null : token.parent();
        if (ctx == null) {
            return RefactoringResult.refused("An dieser Stelle steht kein Name");
        }
        VJavaSyntaxKind declKind;
        if (ctx.parent() != null && ctx.kind() == VJavaSyntaxKind.NAME
                && (ctx.parent().kind() == VJavaSyntaxKind.FN_DECL
                || ctx.parent().kind() == VJavaSyntaxKind.LABEL_DECL)) {
            declKind = ctx.parent().kind();
        } else if (ctx.kind() == VJavaSyntaxKind.NAME && ctx.parent() != null
                && ctx.parent().kind() == VJavaSyntaxKind.CALL_STMT) {
            declKind = VJavaSyntaxKind.LABEL_DECL;
        } else if (ctx.kind() == VJavaSyntaxKind.NAME_REF || ctx.kind() == VJavaSyntaxKind.NAME
                && ctx.parent() != null && ctx.parent().kind() == VJavaSyntaxKind.FIELD_EXPR) {
            declKind = VJavaSyntaxKind.FN_DECL;
        } else {
            return RefactoringResult.refused("Am Cursor steht weder eine Funktion noch ein Label");
        }
        String name = token.text();
        String defFile = null;
        SyntaxNode decl = null;
        int found = 0;
        for (String f : db.files()) {
            for (SyntaxNode n : db.parse(f).syntax().root().descendants()) {
                if (n.kind() == declKind && RefactoringSupport.declaredName(n).equals(name)
                        && n.parent() != null && n.parent().kind() == VJavaSyntaxKind.SOURCE_FILE) {
                    defFile = f;
                    decl = n;
                    found++;
                }
            }
        }
        if (found != 1) {
            return RefactoringResult.refused(found == 0 ? "Keine Definition von '" + name + "' gefunden"
                    : "'" + name + "' ist mehrfach definiert");
        }
        return apply(defFile, decl, declKind == VJavaSyntaxKind.LABEL_DECL, name, specs);
    }

    private RefactoringResult apply(String defFile, SyntaxNode decl, boolean label, String name,
                                    List<ParamSpec> specs) {
        SyntaxNode paramList = null;
        for (SyntaxNode c : decl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.PARAM_LIST) {
                paramList = c;
            }
        }
        if (paramList == null && label) {
            return RefactoringResult.refused("Das Label '" + name + "' hat keine Parameterliste ('label x():')");
        }
        if (paramList == null) {
            return RefactoringResult.refused("Die Funktion '" + name + "' hat keine Parameterliste");
        }
        List<OldParam> old = oldParams(paramList);
        String problem = validate(specs, old);
        if (problem != null) {
            return RefactoringResult.refused(problem);
        }
        boolean writeDefaults = label || old.stream().anyMatch(p -> p.defaultText() != null);
        String defText = db.fileText(defFile);
        String signature = signatureText(specs, old, writeDefaults);
        if (signature.startsWith("!")) {
            return RefactoringResult.refused(signature.substring(1));
        }
        String module = db.parse(defFile).unit() == null ? null : db.parse(defFile).unit().name();

        Map<String, String> before = RefactoringSupport.allTexts(db);
        Map<String, String> after = new LinkedHashMap<>();
        for (Map.Entry<String, String> en : before.entrySet()) {
            String f = en.getKey();
            List<Op> ops = new ArrayList<>();
            problem = collectSites(f, en.getValue(), label, name, defFile, module, ops);
            if (problem == null && f.equals(defFile)) {
                problem = collectDefinition(defFile, decl, paramList, specs, old, signature, defText, ops);
            }
            if (problem != null) {
                return RefactoringResult.refused(problem);
            }
            String result = en.getValue();
            if (!ops.isEmpty()) {
                result = run(result, ops, specs, old);
                if (result.startsWith("\u0000")) {
                    return RefactoringResult.refused(result.substring(1));
                }
            }
            after.put(f, result);
        }
        if (RefactoringSupport.errorCount(after) > RefactoringSupport.errorCount(before)) {
            return RefactoringResult.refused("Das Ergebnis würde Fehler einführen (Syntax oder Typen); "
                    + "Refactoring verworfen");
        }
        return RefactoringResult.applied(RefactoringSupport.editBetween(before, after));
    }

    private static List<OldParam> oldParams(SyntaxNode paramList) {
        List<OldParam> out = new ArrayList<>();
        for (SyntaxNode p : paramList.childNodes()) {
            if (p.kind() != VJavaSyntaxKind.PARAM) {
                continue;
            }
            String annotation = "";
            String def = null;
            boolean afterEq = false;
            for (SyntaxElement e : p.children()) {
                if (e instanceof SyntaxToken t && t.kind() == VJavaSyntaxKind.EQ) {
                    afterEq = true;
                } else if (e instanceof SyntaxNode c) {
                    if (c.kind() == VJavaSyntaxKind.TYPE_ANNOTATION) {
                        annotation = c.text().strip();
                    } else if (afterEq) {
                        def = c.text().strip();
                    }
                }
            }
            out.add(new OldParam(RefactoringSupport.declaredName(p), annotation, def,
                    RefactoringSupport.nameNode(p).offset()));
        }
        return out;
    }

    private static String validate(List<ParamSpec> specs, List<OldParam> old) {
        Set<String> names = new HashSet<>();
        Set<String> olds = new HashSet<>();
        for (ParamSpec sp : specs) {
            if (!RefactoringSupport.isIdentifier(sp.name())) {
                return "Ungültiger Parametername: " + sp.name();
            }
            if (!names.add(sp.name())) {
                return "Doppelter Parametername: " + sp.name();
            }
            if (sp.oldName() != null) {
                if (old.stream().noneMatch(p -> p.name().equals(sp.oldName()))) {
                    return "Der bisherige Parameter '" + sp.oldName() + "' existiert nicht";
                }
                if (!olds.add(sp.oldName())) {
                    return "Der Parameter '" + sp.oldName() + "' wird mehrfach verwendet";
                }
            }
        }
        return null;
    }

    private static String signatureText(List<ParamSpec> specs, List<OldParam> old, boolean writeDefaults) {
        List<String> parts = new ArrayList<>();
        boolean defaulted = false;
        for (ParamSpec sp : specs) {
            OldParam o = sp.oldName() == null ? null : find(old, sp.oldName());
            String annotation = sp.type() != null ? ": " + sp.type() : o != null ? o.annotation() : "";
            String def = effectiveDefault(sp, o);
            StringBuilder sb = new StringBuilder(sp.name()).append(annotation);
            if (writeDefaults && def != null) {
                sb.append(" = ").append(def);
                defaulted = true;
            } else if (defaulted && writeDefaults) {
                return "!Der Parameter '" + sp.name() + "' hat keinen Default, folgt aber auf einen Parameter "
                        + "mit Default";
            }
            parts.add(sb.toString());
        }
        return "(" + String.join(", ", parts) + ")";
    }

    private static String effectiveDefault(ParamSpec sp, OldParam o) {
        if (sp.defaultValue() == null) {
            return o == null ? null : o.defaultText();
        }
        return sp.defaultValue().isBlank() ? null : sp.defaultValue();
    }

    private static OldParam find(List<OldParam> old, String name) {
        for (OldParam p : old) {
            if (p.name().equals(name)) {
                return p;
            }
        }
        return null;
    }

    // =================================================================================================================
    // Definition
    // =================================================================================================================

    private String collectDefinition(String defFile, SyntaxNode decl, SyntaxNode paramList, List<ParamSpec> specs,
                                     List<OldParam> old, String signature, String text, List<Op> ops) {
        RefactoringSupport.Scan scan = RefactoringSupport.scan(decl);
        Set<String> declared = scan.declaredNames();
        for (ParamSpec sp : specs) {
            if (sp.oldName() == null || sp.oldName().equals(sp.name())) {
                continue;
            }
            long redeclared = scan.decls.stream().filter(d -> d.name().equals(sp.oldName())).count();
            if (redeclared > 1) {
                return "Der Name '" + sp.oldName() + "' wird im Rumpf erneut deklariert; Umbenennen ist mehrdeutig";
            }
            boolean swapped = find(old, sp.name()) != null && specs.stream()
                    .anyMatch(o -> sp.name().equals(o.oldName()) && !o.name().equals(o.oldName()));
            boolean clash = !swapped && (scan.uses.stream().anyMatch(u -> u.name().equals(sp.name()))
                    || declared.contains(sp.name()));
            if (clash) {
                return "Der neue Name '" + sp.name() + "' kollidiert mit einem Namen im Rumpf";
            }
            for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(defFile).syntax())) {
                if (o.namespace() == VJavaReferences.Namespace.VALUE && o.name().equals(sp.oldName())
                        && o.scope() == decl.offset() && o.role() != VJavaReferences.Role.NAMED_ARGUMENT
                        && (o.offset() < paramList.offset() || o.offset() >= paramList.endOffset())) {
                    ops.add(new Op(o.offset(), OP_RENAME, o.name().length(), sp.name()));
                }
            }
        }
        ops.add(new Op(paramList.offset(), OP_SIGNATURE, RefactoringSupport.contentEnd(text, paramList)
                - paramList.offset(), signature));
        return null;
    }

    // =================================================================================================================
    // Aufrufstellen
    // =================================================================================================================

    private String collectSites(String file, String text, boolean label, String name, String defFile, String module,
                                List<Op> ops) {
        SyntaxNode root = db.parse(file).syntax().root();
        Set<String> bound = new HashSet<>();
        Set<String> qualifiers = new HashSet<>();
        if (file.equals(defFile)) {
            bound.add(name);
        }
        for (SyntaxNode n : root.childNodes()) {
            if (n.kind() == VJavaSyntaxKind.FROM_IMPORT_DECL && module != null && moduleOf(n).equals(module)) {
                for (SyntaxNode item : n.childNodes()) {
                    if (item.kind() == VJavaSyntaxKind.IMPORT_ITEM) {
                        List<SyntaxNode> names = item.childNodes();
                        if (!names.isEmpty() && names.get(0).text().strip().equals(name)) {
                            bound.add(names.size() > 1 ? names.get(1).text().strip() : name);
                        }
                    }
                }
            } else if (n.kind() == VJavaSyntaxKind.IMPORT_DECL && module != null && moduleOf(n).equals(module)) {
                List<SyntaxNode> names = new ArrayList<>(n.childNodes());
                names.removeIf(c -> c.kind() == VJavaSyntaxKind.PATH);
                qualifiers.add(names.isEmpty() ? module.substring(module.lastIndexOf('.') + 1)
                        : names.get(0).text().strip());
            }
        }
        for (SyntaxNode n : root.descendants()) {
            SyntaxNode argList = siteArgs(n, label, name, bound, qualifiers);
            if (argList != null) {
                if (RefactoringSupport.hasError(argList)) {
                    return "Die Aufrufstelle in " + file + " enthält Syntaxfehler";
                }
                ops.add(new Op(argList.offset(), OP_SITE, 0, ""));
            }
        }
        return null;
    }

    private static String moduleOf(SyntaxNode importDecl) {
        for (SyntaxNode c : importDecl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.PATH) {
                return c.text().replaceAll("\\s+", "");
            }
        }
        return "";
    }

    /** Liefert die Argumentliste, wenn der Knoten eine Aufrufstelle des Ziels ist. */
    private static SyntaxNode siteArgs(SyntaxNode n, boolean label, String name, Set<String> bound,
                                       Set<String> qualifiers) {
        List<SyntaxNode> kids = n.childNodes();
        if (label) {
            if (n.kind() == VJavaSyntaxKind.CALL_STMT && RefactoringSupport.declaredName(n).equals(name)) {
                return kids.stream().filter(c -> c.kind() == VJavaSyntaxKind.ARG_LIST).findFirst().orElse(null);
            }
            return null;
        }
        if (n.kind() != VJavaSyntaxKind.CALL_EXPR || kids.size() < 2
                || kids.get(1).kind() != VJavaSyntaxKind.ARG_LIST) {
            return null;
        }
        SyntaxNode callee = kids.get(0);
        if (callee.kind() == VJavaSyntaxKind.NAME_REF && bound.contains(callee.text().strip())) {
            return kids.get(1);
        }
        if (callee.kind() == VJavaSyntaxKind.FIELD_EXPR) {
            List<SyntaxNode> parts = callee.childNodes();
            if (parts.size() == 2 && parts.get(0).kind() == VJavaSyntaxKind.NAME_REF
                    && qualifiers.contains(parts.get(0).text().strip())
                    && parts.get(1).text().strip().equals(name)) {
                return kids.get(1);
            }
        }
        return null;
    }

    // =================================================================================================================
    // Ausführung (absteigend nach Offset)
    // =================================================================================================================

    private String run(String text, List<Op> ops, List<ParamSpec> specs, List<OldParam> old) {
        List<Op> sorted = new ArrayList<>(ops);
        sorted.sort((a, b) -> Integer.compare(b.offset(), a.offset()));
        String cur = text;
        for (Op op : sorted) {
            switch (op.kind()) {
                case OP_RENAME, OP_SIGNATURE -> {
                    cur = cur.substring(0, op.offset()) + op.payload() + cur.substring(op.offset() + op.length());
                }
                default -> {
                    String rewritten = rewriteSite(cur, op.offset(), specs, old);
                    if (rewritten.startsWith("\u0000")) {
                        return rewritten;
                    }
                    cur = rewritten;
                }
            }
        }
        return cur;
    }

    private String rewriteSite(String cur, int offset, List<ParamSpec> specs, List<OldParam> old) {
        SyntaxNode root = VJavaCstParser.parse(cur).root();
        SyntaxNode argList = null;
        for (SyntaxNode n : root.descendants()) {
            if (n.kind() == VJavaSyntaxKind.ARG_LIST && n.offset() == offset) {
                argList = n;
            }
        }
        if (argList == null) {
            return "\u0000Aufrufstelle bei Offset " + offset + " nicht mehr auffindbar";
        }
        Map<String, String> byOld = new TreeMap<>();
        List<SyntaxNode> args = new ArrayList<>();
        for (SyntaxNode a : argList.childNodes()) {
            if (a.kind() == VJavaSyntaxKind.ARG) {
                args.add(a);
            }
        }
        RefactoringSupport.Purity purity = new RefactoringSupport.Purity(VJavaCstParser.parse(cur));
        int position = 0;
        for (SyntaxNode a : args) {
            List<SyntaxNode> parts = a.childNodes();
            boolean named = parts.size() == 2 && parts.get(0).kind() == VJavaSyntaxKind.NAME;
            SyntaxNode value = parts.get(parts.size() - 1);
            String param;
            if (named) {
                param = parts.get(0).text().strip();
                if (find(old, param) == null) {
                    return "\u0000Das benannte Argument '" + param + "' passt nicht zur alten Signatur";
                }
            } else {
                if (position >= old.size()) {
                    return "\u0000Eine Aufrufstelle übergibt mehr Argumente als die Signatur Parameter hat";
                }
                param = old.get(position++).name();
            }
            if (byOld.put(param, cur.substring(value.offset(), RefactoringSupport.contentEnd(cur, value))) != null) {
                return "\u0000Eine Aufrufstelle übergibt '" + param + "' mehrfach";
            }
            boolean kept = specs.stream().anyMatch(sp -> param.equals(sp.oldName()));
            String effect = kept ? null : purity.reason(value);
            if (effect != null) {
                return "\u0000Das Argument für den entfallenden Parameter '" + param + "' hat einen Seiteneffekt ("
                        + effect + ")";
            }
        }
        List<String> out = new ArrayList<>();
        for (ParamSpec sp : specs) {
            String value;
            if (sp.oldName() != null) {
                value = byOld.get(sp.oldName());
                if (value == null) {
                    value = find(old, sp.oldName()).defaultText();
                    if (value == null) {
                        return "\u0000Einer Aufrufstelle fehlt das Pflichtargument '" + sp.oldName() + "'";
                    }
                }
            } else {
                value = sp.defaultValue();
                if (value == null || value.isBlank()) {
                    return "\u0000Für den neuen Parameter '" + sp.name() + "' fehlt ein Default für die Aufrufstellen";
                }
            }
            out.add(value);
        }
        return cur.substring(0, argList.offset()) + "(" + String.join(", ", out) + ")"
                + cur.substring(RefactoringSupport.contentEnd(cur, argList));
    }
}
