package de.swfdtf.state;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Messager;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.tools.Diagnostic;

/**
 * Annotation-Prozessor ({@code #5035}): erzeugt für jede Klasse mit {@link Replicated}-Feldern einen
 * {@link ReplicaAdapter} {@code <Name>ReplicaAdapter} (Singleton {@code INSTANCE}) im selben Paket. Der Adapter
 * greift direkt auf die Felder zu (kein {@code java.lang.reflect}) und liefert Rohbit-Extraktion, Anwendung und
 * Dirty-Maske; die Besitzer-Bedingung ({@code ownerOnly}) wird als Metadatum eingetragen und vom
 * {@link SnapshotReplicator} durchgesetzt. Aktivierung: {@code javac -processor
 * de.swfdtf.state.ReplicatedFieldCompiler}.
 */
@SupportedAnnotationTypes(ReplicatedFieldCompiler.REPLICATED_ANNOTATION)
public final class ReplicatedFieldCompiler extends AbstractProcessor {

    /** Voll qualifizierter Name von {@link Replicated}. */
    public static final String REPLICATED_ANNOTATION = "de.swfdtf.state.Replicated";

    /** Suffix der erzeugten Adapter-Klassen. */
    public static final String ADAPTER_SUFFIX = "ReplicaAdapter";

    private record Field(String name, String type, boolean ownerOnly) {
    }

    /** Erzeugt den Prozessor (Aufruf durch {@code javac}). */
    public ReplicatedFieldCompiler() {
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        TypeElement replicated = processingEnv.getElementUtils().getTypeElement(REPLICATED_ANNOTATION);
        if (replicated == null) {
            return false;
        }
        List<TypeElement> owners = new ArrayList<>();
        for (Element field : roundEnv.getElementsAnnotatedWith(replicated)) {
            TypeElement owner = (TypeElement) field.getEnclosingElement();
            if (!owners.contains(owner)) {
                owners.add(owner);
            }
        }
        for (TypeElement owner : owners) {
            generate(owner);
        }
        return true;
    }

    /**
     * Name der Adapter-Klasse ohne Paket (verschachtelte Klassen: {@code Outer_InnerReplicaAdapter}).
     *
     * @param qualifiedName voll qualifizierter Klassenname
     * @param packageName   Paketname ({@code ""} für das Standardpaket)
     * @return einfacher Klassenname des Adapters
     */
    public static String adapterSimpleName(String qualifiedName, String packageName) {
        String local = packageName.isEmpty() ? qualifiedName : qualifiedName.substring(packageName.length() + 1);
        return local.replace('.', '_') + ADAPTER_SUFFIX;
    }

    private void generate(TypeElement type) {
        Messager messager = processingEnv.getMessager();
        if (type.getModifiers().contains(Modifier.PRIVATE) || !type.getTypeParameters().isEmpty()) {
            messager.printMessage(Diagnostic.Kind.ERROR, "@Replicated owner must be non-private and non-generic",
                    type);
            return;
        }
        List<Field> fields = new ArrayList<>();
        for (Element member : type.getEnclosedElements()) {
            Replicated annotation = member.getAnnotation(Replicated.class);
            if (annotation == null) {
                continue;
            }
            Set<Modifier> modifiers = member.getModifiers();
            if (modifiers.contains(Modifier.PRIVATE) || modifiers.contains(Modifier.STATIC)
                    || modifiers.contains(Modifier.FINAL)) {
                messager.printMessage(Diagnostic.Kind.ERROR,
                        "@Replicated field must be non-private, non-static and non-final", member);
                return;
            }
            String kind = typeName(member.asType().getKind());
            if (kind == null) {
                messager.printMessage(Diagnostic.Kind.ERROR, "@Replicated supports primitive fields only",
                        member);
                return;
            }
            fields.add(new Field(member.getSimpleName().toString(), kind, annotation.ownerOnly()));
        }
        if (fields.size() > 64) {
            messager.printMessage(Diagnostic.Kind.ERROR, "at most 64 @Replicated fields per class", type);
            return;
        }
        PackageElement pkg = processingEnv.getElementUtils().getPackageOf(type);
        String packageName = pkg.isUnnamed() ? "" : pkg.getQualifiedName().toString();
        String qualifiedType = type.getQualifiedName().toString();
        String simple = adapterSimpleName(qualifiedType, packageName);
        String qualifiedAdapter = packageName.isEmpty() ? simple : packageName + "." + simple;
        try (Writer writer = processingEnv.getFiler().createSourceFile(qualifiedAdapter, type).openWriter()) {
            writer.write(source(packageName, qualifiedType, simple, fields));
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR, "cannot write " + qualifiedAdapter + ": " + e, type);
        }
    }

    private static String typeName(TypeKind kind) {
        return switch (kind) {
            case BOOLEAN, BYTE, SHORT, CHAR, INT, FLOAT, LONG, DOUBLE -> kind.name();
            default -> null;
        };
    }

    private static String raw(String type, String expr) {
        return switch (type) {
            case "BOOLEAN" -> "(" + expr + " ? 1L : 0L)";
            case "BYTE" -> "(((long) " + expr + ") & 0xFFL)";
            case "SHORT" -> "(((long) " + expr + ") & 0xFFFFL)";
            case "CHAR" -> "((long) " + expr + ")";
            case "INT" -> "(((long) " + expr + ") & 0xFFFFFFFFL)";
            case "FLOAT" -> "(((long) Float.floatToRawIntBits(" + expr + ")) & 0xFFFFFFFFL)";
            case "LONG" -> expr;
            default -> "Double.doubleToRawLongBits(" + expr + ")";
        };
    }

    private static String unraw(String type, String expr) {
        return switch (type) {
            case "BOOLEAN" -> "(" + expr + " != 0L)";
            case "BYTE" -> "((byte) " + expr + ")";
            case "SHORT" -> "((short) " + expr + ")";
            case "CHAR" -> "((char) " + expr + ")";
            case "INT" -> "((int) " + expr + ")";
            case "FLOAT" -> "Float.intBitsToFloat((int) " + expr + ")";
            case "LONG" -> expr;
            default -> "Double.longBitsToDouble(" + expr + ")";
        };
    }

    private static String source(String packageName, String typeName, String adapterName, List<Field> fields) {
        StringBuilder s = new StringBuilder();
        if (!packageName.isEmpty()) {
            s.append("package ").append(packageName).append(";\n\n");
        }
        String api = "de.swfdtf.state.ReplicaAdapter";
        s.append("/** Von {@code de.swfdtf.state.ReplicatedFieldCompiler} erzeugt – nicht bearbeiten. */\n");
        s.append("@javax.annotation.processing.Generated(\"de.swfdtf.state.ReplicatedFieldCompiler\")\n");
        s.append("public final class ").append(adapterName).append(" implements ").append(api).append('<')
                .append(typeName).append("> {\n\n");
        s.append("    /** Einzige Instanz. */\n    public static final ").append(adapterName).append(" INSTANCE = new ")
                .append(adapterName).append("();\n\n");
        s.append("    private static final String[] NAMES = {");
        for (int i = 0; i < fields.size(); i++) {
            s.append(i == 0 ? "" : ", ").append('"').append(fields.get(i).name()).append('"');
        }
        s.append("};\n");
        s.append("    private static final ").append(api).append(".FieldType[] TYPES = {");
        for (int i = 0; i < fields.size(); i++) {
            s.append(i == 0 ? "" : ", ").append(api).append(".FieldType.").append(fields.get(i).type());
        }
        s.append("};\n");
        s.append("    private static final boolean[] OWNER_ONLY = {");
        for (int i = 0; i < fields.size(); i++) {
            s.append(i == 0 ? "" : ", ").append(fields.get(i).ownerOnly());
        }
        s.append("};\n\n");
        s.append("    private ").append(adapterName).append("() {\n    }\n\n");
        s.append("    @Override\n    public int fieldCount() {\n        return ").append(fields.size())
                .append(";\n    }\n\n");
        s.append("    @Override\n    public String fieldName(int index) {\n        return NAMES[index];\n    }\n\n");
        s.append("    @Override\n    public ").append(api).append(".FieldType fieldType(int index) {\n")
                .append("        return TYPES[index];\n    }\n\n");
        s.append("    @Override\n    public boolean ownerOnly(int index) {\n")
                .append("        return OWNER_ONLY[index];\n    }\n\n");
        s.append("    @Override\n    public void extract(").append(typeName).append(" source, long[] out) {\n");
        for (int i = 0; i < fields.size(); i++) {
            s.append("        out[").append(i).append("] = ").append(raw(fields.get(i).type(),
                    "source." + fields.get(i).name())).append(";\n");
        }
        s.append("    }\n\n");
        s.append("    @Override\n    public void apply(long[] values, ").append(typeName).append(" target) {\n");
        for (int i = 0; i < fields.size(); i++) {
            s.append("        target.").append(fields.get(i).name()).append(" = ")
                    .append(unraw(fields.get(i).type(), "values[" + i + "]")).append(";\n");
        }
        s.append("    }\n\n");
        s.append("    @Override\n    public long dirtyMask(").append(typeName).append(" previous, ")
                .append(typeName).append(" current) {\n        long mask = 0L;\n");
        for (int i = 0; i < fields.size(); i++) {
            String name = fields.get(i).name();
            s.append("        if (").append(raw(fields.get(i).type(), "previous." + name)).append(" != ")
                    .append(raw(fields.get(i).type(), "current." + name)).append(") {\n            mask |= 1L << ")
                    .append(i).append(";\n        }\n");
        }
        s.append("        return mask;\n    }\n}\n");
        return s.toString();
    }
}
