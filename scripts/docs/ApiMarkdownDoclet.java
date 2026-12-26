import com.sun.source.doctree.DocCommentTree;
import com.sun.source.doctree.DocTree;
import com.sun.source.doctree.EntityTree;
import com.sun.source.doctree.LinkTree;
import com.sun.source.doctree.LiteralTree;
import com.sun.source.doctree.ParamTree;
import com.sun.source.doctree.ReturnTree;
import com.sun.source.doctree.ThrowsTree;
import com.sun.source.util.DocTrees;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.RecordComponentElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import jdk.javadoc.doclet.Doclet;
import jdk.javadoc.doclet.DocletEnvironment;
import jdk.javadoc.doclet.Reporter;

/**
 * Doclet, das die öffentliche Java-API als Markdown nach {@code docs/reference/api/pakete/} schreibt.
 *
 * <p>Jede Seite umfasst einen Buchstabenbereich eines Pakets. Alle Angaben stammen aus Signatur und Javadoc.
 * Aufruf über {@code ./gradlew generateApiReference}.</p>
 */
public final class ApiMarkdownDoclet implements Doclet {

    private static final int PAGE_LIMIT = 150_000;

    private Path out = Path.of("docs/reference/api/pakete");
    private DocTrees trees;

    @Override
    public void init(Locale locale, Reporter reporter) {
        // nichts vorzubereiten
    }

    @Override
    public String getName() {
        return "ApiMarkdown";
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latest();
    }

    @Override
    public Set<? extends Option> getSupportedOptions() {
        return Set.of(new Option() {
            @Override
            public int getArgumentCount() {
                return 1;
            }

            @Override
            public String getDescription() {
                return "Ausgabeordner";
            }

            @Override
            public Kind getKind() {
                return Kind.STANDARD;
            }

            @Override
            public List<String> getNames() {
                return List.of("-d");
            }

            @Override
            public String getParameters() {
                return "<ordner>";
            }

            @Override
            public boolean process(String option, List<String> arguments) {
                out = Path.of(arguments.get(0));
                return true;
            }
        });
    }

    @Override
    public boolean run(DocletEnvironment env) {
        trees = env.getDocTrees();
        Map<String, List<TypeElement>> packages = new TreeMap<>();
        for (TypeElement type : ElementFilter.typesIn(env.getIncludedElements())) {
            if (isPublic(type)) {
                PackageElement pkg = env.getElementUtils().getPackageOf(type);
                packages.computeIfAbsent(pkg.getQualifiedName().toString(), k -> new ArrayList<>()).add(type);
            }
        }
        try {
            Files.createDirectories(out);
            try (var old = Files.list(out)) {
                for (Path file : old.filter(p -> p.toString().endsWith(".md")).toList()) {
                    Files.delete(file);
                }
            }
            StringBuilder index = new StringBuilder("# Java-API nach Paketen\n\n"
                    + "<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->\n\n"
                    + "Alle öffentlichen Typen der Engine mit Konstruktoren, Methoden, Argumenten, Rückgabewerten und "
                    + "Exceptions,\nerzeugt aus Signatur und Javadoc. Für eigene Spiele ist zuerst\n"
                    + "[`de.swfdtf.game`](de.swfdtf.game.md) gedacht; die übrigen Pakete sind die Bausteine der "
                    + "Engine und des Studios.\n\n| Paket | Öffentliche Typen | Seiten |\n| :--- | ---: | :--- |\n");
            for (Map.Entry<String, List<TypeElement>> entry : packages.entrySet()) {
                List<TypeElement> types = entry.getValue();
                types.sort(Comparator.comparing(t -> name(t).toLowerCase(Locale.ROOT)));
                index.append("| `").append(entry.getKey()).append("` | ").append(types.size()).append(" | ")
                        .append(writePackage(entry.getKey(), types)).append(" |\n");
            }
            write(out.resolve("index.md"), index.append("\n[Alle Enums mit ihren Werten](enums.md) · "
                    + "[Alle Exceptions](exceptions.md)\n").toString());
            List<TypeElement> all = packages.values().stream().flatMap(List::stream).toList();
            writeList("enums", "Alle Enums", all.stream().filter(t -> t.getKind() == ElementKind.ENUM).toList());
            writeList("exceptions", "Alle Exceptions", all.stream().filter(t -> env.getTypeUtils().isSubtype(
                    t.asType(), env.getElementUtils().getTypeElement("java.lang.Throwable").asType())).toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return true;
    }

    /** Schreibt eine paketübergreifende Übersicht mit Beschreibung und, bei Enums, allen Werten. */
    private void writeList(String file, String title, List<TypeElement> types) throws IOException {
        StringBuilder sb = new StringBuilder("# " + title + "\n\n"
                + "<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->\n\n"
                + "[Alle Pakete](index.md)\n\n");
        for (TypeElement type : types) {
            sb.append("## `").append(name(type)).append("`\n\nPaket `")
                    .append(type.getEnclosingElement() instanceof PackageElement p ? p.getQualifiedName()
                            : type.getQualifiedName().toString().replaceAll("\\.[A-Z].*", "")).append("`. ")
                    .append(body(type)).append("\n\n");
            List<String[]> values = new ArrayList<>();
            for (VariableElement f : ElementFilter.fieldsIn(type.getEnclosedElements())) {
                if (f.getKind() == ElementKind.ENUM_CONSTANT) {
                    values.add(new String[] {code(f.getSimpleName()), body(f)});
                }
            }
            table(sb, "Werte", new String[] {"Wert", "Bedeutung"}, values);
        }
        write(out.resolve(file + ".md"), sb.toString().stripTrailing() + "\n");
    }

    /** Schreibt die Seiten eines Pakets und liefert die Verweise darauf. */
    private String writePackage(String pkg, List<TypeElement> types) throws IOException {
        List<List<TypeElement>> pages = new ArrayList<>();
        List<StringBuilder> bodies = new ArrayList<>();
        for (TypeElement type : types) {
            String section = section(type);
            boolean fresh = bodies.isEmpty()
                    || bodies.get(bodies.size() - 1).length() + section.length() > PAGE_LIMIT;
            if (fresh) {
                bodies.add(new StringBuilder());
                pages.add(new ArrayList<>());
            }
            bodies.get(bodies.size() - 1).append(section);
            pages.get(pages.size() - 1).add(type);
        }
        List<String> links = new ArrayList<>();
        for (int i = 0; i < pages.size(); i++) {
            String file = pkg + (pages.size() == 1 ? "" : "-" + (i + 1)) + ".md";
            List<TypeElement> page = pages.get(i);
            String range = pages.size() == 1 ? "alle Typen"
                    : name(page.get(0)) + " bis " + name(page.get(page.size() - 1));
            links.add("[" + range + "](" + file + ")");
            write(out.resolve(file), "# `" + pkg + "`" + (pages.size() == 1 ? "" : ": " + range) + "\n\n"
                    + "<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->\n\n"
                    + "[Alle Pakete](index.md)\n\n" + bodies.get(i).toString().stripTrailing() + "\n");
        }
        return String.join("<br>", links);
    }

    private String section(TypeElement type) {
        StringBuilder sb = new StringBuilder("## `" + name(type) + "`\n\n");
        sb.append("```text\n").append(declaration(type)).append("\n```\n\n");
        String text = body(type);
        if (!text.isEmpty()) {
            sb.append(text).append("\n\n");
        }
        Map<String, String> params = params(type);
        if (type.getKind() == ElementKind.RECORD) {
            List<String[]> rows = new ArrayList<>();
            for (RecordComponentElement c : type.getRecordComponents()) {
                rows.add(new String[] {code(c.getSimpleName()), code(type(c.asType())),
                    params.getOrDefault(c.getSimpleName().toString(), "")});
            }
            table(sb, "Komponenten", new String[] {"Name", "Typ", "Beschreibung"}, rows);
        }
        List<String[]> constants = new ArrayList<>();
        List<String[]> fields = new ArrayList<>();
        for (VariableElement f : ElementFilter.fieldsIn(type.getEnclosedElements())) {
            if (f.getKind() == ElementKind.ENUM_CONSTANT) {
                constants.add(new String[] {code(f.getSimpleName()), body(f)});
            } else if (isPublic(f)) {
                Object value = f.getConstantValue();
                String shown = value == null ? "" : code(value instanceof String s ? "\"" + s + "\"" : value);
                fields.add(new String[] {code(f.getSimpleName()), code(type(f.asType())), shown, body(f)});
            }
        }
        table(sb, "Werte", new String[] {"Wert", "Bedeutung"}, constants);
        table(sb, "Felder und Konstanten", new String[] {"Name", "Typ", "Wert", "Beschreibung"}, fields);
        table(sb, "Konstruktoren", new String[] {"Signatur", "Beschreibung", "Argumente", "Exceptions"},
                ElementFilter.constructorsIn(type.getEnclosedElements()).stream().filter(this::isPublic)
                        .map(c -> new String[] {signature(c, type), body(c), arguments(c), exceptions(c)})
                        .toList());
        table(sb, "Methoden", new String[] {"Signatur", "Beschreibung", "Argumente", "Rückgabe", "Exceptions"},
                ElementFilter.methodsIn(type.getEnclosedElements()).stream().filter(this::isPublic)
                        .map(m -> new String[] {signature(m, type), body(m), arguments(m), returned(m),
                            exceptions(m)})
                        .toList());
        return sb.toString();
    }

    private static void table(StringBuilder sb, String title, String[] head, List<String[]> rows) {
        if (rows.isEmpty()) {
            return;
        }
        sb.append("**").append(title).append("**\n\n| ").append(String.join(" | ", head)).append(" |\n|");
        sb.append(" :--- |".repeat(head.length)).append('\n');
        for (String[] row : rows) {
            sb.append("| ");
            for (int i = 0; i < row.length; i++) {
                sb.append(i == 0 ? "" : " | ").append(row[i].isBlank() ? "–" : row[i].replace("|", "\\|"));
            }
            sb.append(" |\n");
        }
        sb.append('\n');
    }

    private static String declaration(TypeElement type) {
        StringBuilder sb = new StringBuilder(modifiers(type));
        sb.append(switch (type.getKind()) {
            case INTERFACE -> "interface ";
            case ENUM -> "enum ";
            case RECORD -> "record ";
            case ANNOTATION_TYPE -> "@interface ";
            default -> "class ";
        });
        sb.append(name(type)).append(typeParameters(type.getTypeParameters()));
        if (type.getKind() == ElementKind.CLASS && !type.getSuperclass().toString().equals("java.lang.Object")
                && !type.getSuperclass().toString().equals("none")) {
            sb.append(" extends ").append(type(type.getSuperclass()));
        }
        List<String> interfaces = type.getInterfaces().stream().map(ApiMarkdownDoclet::type).toList();
        if (!interfaces.isEmpty() && type.getKind() != ElementKind.ANNOTATION_TYPE) {
            sb.append(type.getKind() == ElementKind.INTERFACE ? " extends " : " implements ")
                    .append(String.join(", ", interfaces));
        }
        return sb.toString();
    }

    private static String modifiers(Element e) {
        return e.getModifiers().stream()
                .filter(m -> m == Modifier.STATIC || m == Modifier.FINAL || m == Modifier.SEALED
                        || m == Modifier.ABSTRACT && !e.getKind().isInterface()
                        && !e.getEnclosingElement().getKind().isInterface())
                .map(m -> m + " ").collect(Collectors.joining());
    }

    private String signature(ExecutableElement e, TypeElement owner) {
        boolean ctor = e.getKind() == ElementKind.CONSTRUCTOR;
        List<String> args = new ArrayList<>();
        for (int i = 0; i < e.getParameters().size(); i++) {
            VariableElement p = e.getParameters().get(i);
            String t = type(p.asType());
            if (e.isVarArgs() && i == e.getParameters().size() - 1) {
                t = t.replaceAll("\\[]$", "...");
            }
            args.add(t + " " + p.getSimpleName());
        }
        String generics = typeParameters(e.getTypeParameters());
        String value = e.getDefaultValue() == null ? "" : " default " + e.getDefaultValue();
        return code((ctor ? "" : modifiers(e)) + (generics.isEmpty() ? "" : generics + " ")
                + (ctor ? owner.getSimpleName() : type(e.getReturnType()) + " " + e.getSimpleName())
                + "(" + String.join(", ", args) + ")" + value);
    }

    private String arguments(ExecutableElement e) {
        Map<String, String> docs = params(e);
        return e.getParameters().stream().map(p -> {
            String text = docs.getOrDefault(p.getSimpleName().toString(), "");
            return code(p.getSimpleName()) + (text.isEmpty() ? "" : ": " + text);
        }).collect(Collectors.joining("<br>"));
    }

    private String returned(ExecutableElement e) {
        DocCommentTree doc = trees.getDocCommentTree(e);
        if (doc != null) {
            for (DocTree tag : doc.getBlockTags()) {
                if (tag instanceof ReturnTree r) {
                    return text(r.getDescription());
                }
            }
        }
        return "";
    }

    private String exceptions(ExecutableElement e) {
        Map<String, String> found = new LinkedHashMap<>();
        e.getThrownTypes().forEach(t -> found.put(simple(t.toString()), ""));
        DocCommentTree doc = trees.getDocCommentTree(e);
        if (doc != null) {
            for (DocTree tag : doc.getBlockTags()) {
                if (tag instanceof ThrowsTree t) {
                    found.put(simple(t.getExceptionName().getSignature()), text(t.getDescription()));
                }
            }
        }
        return found.entrySet().stream()
                .map(x -> code(x.getKey()) + (x.getValue().isEmpty() ? "" : ": " + x.getValue()))
                .collect(Collectors.joining("<br>"));
    }

    private Map<String, String> params(Element e) {
        Map<String, String> found = new LinkedHashMap<>();
        DocCommentTree doc = trees.getDocCommentTree(e);
        if (doc != null) {
            for (DocTree tag : doc.getBlockTags()) {
                if (tag instanceof ParamTree p && !p.isTypeParameter()) {
                    found.put(p.getName().toString(), text(p.getDescription()));
                }
            }
        }
        return found;
    }

    private String body(Element e) {
        DocCommentTree doc = trees.getDocCommentTree(e);
        return doc == null ? "" : text(doc.getFullBody());
    }

    /** Wandelt Javadoc-Inhalt in einzeiliges Markdown um. */
    private static String text(List<? extends DocTree> parts) {
        StringBuilder sb = new StringBuilder();
        for (DocTree part : parts) {
            if (part instanceof LiteralTree l) {
                String body = l.getBody().getBody();
                sb.append(part.getKind() == DocTree.Kind.CODE ? code(body) : escape(body));
            } else if (part instanceof LinkTree l) {
                sb.append(l.getLabel().isEmpty() ? code(l.getReference().getSignature().replaceAll("^#", ""))
                        : text(l.getLabel()));
            } else if (part instanceof EntityTree) {
                sb.append(part);
            } else if (part.getKind() == DocTree.Kind.START_ELEMENT || part.getKind() == DocTree.Kind.END_ELEMENT) {
                sb.append(part.toString().startsWith("<li") ? " • " : " ");
            } else if (part.getKind() == DocTree.Kind.TEXT) {
                sb.append(escape(part.toString()));
            } else if (part.getKind() != DocTree.Kind.COMMENT) {
                sb.append(code(part.toString()));
            }
        }
        return sb.toString().replaceAll("\\s+", " ").strip();
    }

    /** Löst Unicode-Escapes auf, die im Kommentar als Text stehen. */
    private static String unicode(String text) {
        return Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(text)
                .replaceAll(m -> Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(m.group(1), 16))));
    }

    private static String escape(String text) {
        return unicode(text).replace("<", "&lt;").replace(">", "&gt;").replaceAll("([*_\\[\\]`{}])", "\\\\$1");
    }

    private static String code(Object value) {
        String text = value.toString().replaceAll("\\s+", " ").strip();
        if (text.isEmpty()) {
            return "";
        }
        return text.contains("`") ? "`` " + text + " ``" : "`" + text + "`";
    }

    private static String typeParameters(List<? extends TypeParameterElement> params) {
        return params.isEmpty() ? "" : params.stream().map(p -> {
            String bounds = p.getBounds().stream().map(ApiMarkdownDoclet::type).filter(b -> !b.equals("Object"))
                    .collect(Collectors.joining(" & "));
            return p.getSimpleName() + (bounds.isEmpty() ? "" : " extends " + bounds);
        }).collect(Collectors.joining(", ", "<", ">"));
    }

    private static String type(TypeMirror t) {
        return simple(t.toString());
    }

    private static String simple(String qualified) {
        return qualified.replaceAll("@[\\w.]+(\\([^)]*\\))? ?", "").replaceAll("\\b(?:[a-z][\\w]*\\.)+(?=[A-Z])", "")
                .replace(",", ", ").replaceAll(",\\s+", ", ");
    }

    /** Name samt äußeren Klassen, etwa {@code VJavaAst.ShowStatement}. */
    private static String name(TypeElement type) {
        String name = type.getSimpleName().toString();
        for (Element e = type.getEnclosingElement(); e instanceof TypeElement outer; e = e.getEnclosingElement()) {
            name = outer.getSimpleName() + "." + name;
        }
        return name;
    }

    private boolean isPublic(Element e) {
        for (Element x = e; x != null && x.getKind() != ElementKind.PACKAGE; x = x.getEnclosingElement()) {
            boolean inInterface = x.getEnclosingElement() instanceof TypeElement o && o.getKind().isInterface();
            if (!x.getModifiers().contains(Modifier.PUBLIC) && !inInterface) {
                return false;
            }
        }
        return true;
    }

    private static void write(Path file, String text) throws IOException {
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }
}
