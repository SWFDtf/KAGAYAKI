package de.swfdtf.state;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Filer;
import javax.annotation.processing.Messager;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.RecordComponentElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;
import javax.tools.StandardLocation;

/**
 * Annotation-Prozessor ({@code #2249}): erzeugt zur Compile-Zeit für jeden {@link SaveRecord}-Record einen
 * reflektionsfreien {@link BinaryCodec}-Adapter {@code <Name>BinaryCodec} (Singleton {@code INSTANCE}) im selben
 * Paket. Der Adapter ruft Accessoren und den kanonischen Konstruktor direkt auf – kein {@code java.lang.reflect},
 * kein {@code ObjectInputStream}, keine {@code MethodHandle}s; GraalVM Native Image braucht daher keine
 * Reflection-Konfiguration. Zum Abschluss schreibt der Prozessor eine leere {@value #REFLECT_CONFIG_RESOURCE}
 * und den Index {@value #INDEX_RESOURCE} ({@code Record=Codec} je Zeile).
 *
 * <p>Unterstützte Komponententypen: alle Primitive, {@code String}, {@code byte[]} und andere
 * {@code @SaveRecord}-Records. Aktivierung: {@code javac -processor de.swfdtf.state.SchemaRegistryCompiler}.</p>
 */
@SupportedAnnotationTypes(SchemaRegistryCompiler.SAVE_RECORD_ANNOTATION)
public final class SchemaRegistryCompiler extends AbstractProcessor {

    /** Voll qualifizierter Name von {@link SaveRecord}. */
    public static final String SAVE_RECORD_ANNOTATION = "de.swfdtf.state.SaveRecord";

    /** Native-Image-Reflection-Konfiguration (immer leeres Array). */
    public static final String REFLECT_CONFIG_RESOURCE =
            "META-INF/native-image/de.swfdtf/save-records/reflect-config.json";

    /** Index der erzeugten Codecs. */
    public static final String INDEX_RESOURCE = "META-INF/kagayaki/save-records.idx";

    /** Suffix der erzeugten Codec-Klassen. */
    public static final String CODEC_SUFFIX = "BinaryCodec";

    private enum Kind { INT, SHORT, BYTE, CHAR, LONG, BOOLEAN, FLOAT, DOUBLE, STRING, BYTES, RECORD }

    private record Field(String name, int id, Kind kind, String recordType, String recordCodec) {
    }

    private final Map<String, String> generated = new TreeMap<>();

    /** Erzeugt den Prozessor (Aufruf durch {@code javac}). */
    public SchemaRegistryCompiler() {
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        Messager messager = processingEnv.getMessager();
        TypeElement saveRecord = processingEnv.getElementUtils().getTypeElement(SAVE_RECORD_ANNOTATION);
        if (saveRecord != null) {
            for (Element element : roundEnv.getElementsAnnotatedWith(saveRecord)) {
                if (element.getKind() != ElementKind.RECORD) {
                    messager.printMessage(Diagnostic.Kind.ERROR, "@SaveRecord requires a record type", element);
                    continue;
                }
                generate((TypeElement) element, messager);
            }
        }
        if (roundEnv.processingOver() && !generated.isEmpty()) {
            writeResources(messager);
        }
        return true;
    }

    /**
     * Name der Codec-Klasse eines Records ohne Paket (verschachtelte Records: {@code Outer_InnerBinaryCodec}).
     *
     * @param qualifiedRecordName voll qualifizierter Record-Name
     * @param packageName         Paketname ({@code ""} für das Standardpaket)
     * @return einfacher Klassenname des Codecs
     */
    public static String codecSimpleName(String qualifiedRecordName, String packageName) {
        String local = packageName.isEmpty() ? qualifiedRecordName
                : qualifiedRecordName.substring(packageName.length() + 1);
        return local.replace('.', '_') + CODEC_SUFFIX;
    }

    private void generate(TypeElement type, Messager messager) {
        if (!type.getTypeParameters().isEmpty() || type.getModifiers().contains(Modifier.PRIVATE)) {
            messager.printMessage(Diagnostic.Kind.ERROR, "@SaveRecord must be non-private and non-generic", type);
            return;
        }
        List<Field> fields = new ArrayList<>();
        Map<Integer, String> ids = new HashMap<>();
        for (RecordComponentElement component : type.getRecordComponents()) {
            FieldId fieldId = component.getAnnotation(FieldId.class);
            if (fieldId == null) {
                messager.printMessage(Diagnostic.Kind.ERROR, "record component needs @FieldId", component);
                return;
            }
            int id = fieldId.value();
            String name = component.getSimpleName().toString();
            if (id <= 0 || id >= 1 << 28 || ids.putIfAbsent(id, name) != null) {
                messager.printMessage(Diagnostic.Kind.ERROR, "invalid or duplicate @FieldId " + id, component);
                return;
            }
            Field field = field(name, id, component.asType());
            if (field == null) {
                messager.printMessage(Diagnostic.Kind.ERROR, "unsupported @SaveRecord component type "
                        + component.asType(), component);
                return;
            }
            fields.add(field);
        }
        String packageName = packageOf(type);
        String recordName = type.getQualifiedName().toString();
        String codecName = codecSimpleName(recordName, packageName);
        String qualifiedCodec = packageName.isEmpty() ? codecName : packageName + "." + codecName;
        try (Writer writer = processingEnv.getFiler().createSourceFile(qualifiedCodec, type).openWriter()) {
            writer.write(source(packageName, recordName, codecName, fields));
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR, "cannot write " + qualifiedCodec + ": " + e, type);
            return;
        }
        generated.put(recordName, qualifiedCodec);
    }

    private Field field(String name, int id, TypeMirror type) {
        Kind kind = switch (type.getKind()) {
            case INT -> Kind.INT;
            case SHORT -> Kind.SHORT;
            case BYTE -> Kind.BYTE;
            case CHAR -> Kind.CHAR;
            case LONG -> Kind.LONG;
            case BOOLEAN -> Kind.BOOLEAN;
            case FLOAT -> Kind.FLOAT;
            case DOUBLE -> Kind.DOUBLE;
            case ARRAY -> ((ArrayType) type).getComponentType().getKind() == TypeKind.BYTE ? Kind.BYTES : null;
            case DECLARED -> declaredKind((DeclaredType) type);
            default -> null;
        };
        if (kind == null) {
            return null;
        }
        String recordType = null;
        String codec = null;
        if (kind == Kind.RECORD) {
            TypeElement element = (TypeElement) ((DeclaredType) type).asElement();
            String pkg = packageOf(element);
            recordType = element.getQualifiedName().toString();
            String simple = codecSimpleName(recordType, pkg);
            codec = pkg.isEmpty() ? simple : pkg + "." + simple;
        }
        return new Field(name, id, kind, recordType, codec);
    }

    private Kind declaredKind(DeclaredType type) {
        TypeElement element = (TypeElement) type.asElement();
        if (element.getQualifiedName().contentEquals("java.lang.String")) {
            return Kind.STRING;
        }
        boolean saveRecord = element.getKind() == ElementKind.RECORD && element.getAnnotationMirrors().stream()
                .anyMatch(m -> ((TypeElement) m.getAnnotationType().asElement()).getQualifiedName()
                        .contentEquals(SAVE_RECORD_ANNOTATION));
        return saveRecord ? Kind.RECORD : null;
    }

    private String packageOf(Element element) {
        PackageElement pkg = processingEnv.getElementUtils().getPackageOf(element);
        return pkg.isUnnamed() ? "" : pkg.getQualifiedName().toString();
    }

    private static String source(String packageName, String recordName, String codecName, List<Field> fields) {
        StringBuilder s = new StringBuilder();
        if (!packageName.isEmpty()) {
            s.append("package ").append(packageName).append(";\n\n");
        }
        s.append("/** Von {@code de.swfdtf.state.SchemaRegistryCompiler} erzeugt – nicht bearbeiten. */\n");
        s.append("@javax.annotation.processing.Generated(\"de.swfdtf.state.SchemaRegistryCompiler\")\n");
        s.append("public final class ").append(codecName).append(" implements de.swfdtf.state.BinaryCodec<")
                .append(recordName).append("> {\n\n");
        s.append("    /** Einzige Instanz. */\n");
        s.append("    public static final ").append(codecName).append(" INSTANCE = new ").append(codecName)
                .append("();\n\n");
        s.append("    private ").append(codecName).append("() {\n    }\n\n");
        s.append("    @Override\n    public void encode(").append(recordName)
                .append(" value, de.swfdtf.state.BinaryCodec.Writer out) {\n");
        for (Field f : fields) {
            String get = "value." + f.name() + "()";
            String call = switch (f.kind()) {
                case INT, SHORT, BYTE, CHAR -> "out.writeInt(" + f.id() + ", " + get + ")";
                case LONG -> "out.writeLong(" + f.id() + ", " + get + ")";
                case BOOLEAN -> "out.writeBoolean(" + f.id() + ", " + get + ")";
                case FLOAT -> "out.writeFloat(" + f.id() + ", " + get + ")";
                case DOUBLE -> "out.writeDouble(" + f.id() + ", " + get + ")";
                case STRING -> "out.writeString(" + f.id() + ", " + get + ")";
                case BYTES -> "out.writeBytes(" + f.id() + ", " + get + ")";
                case RECORD -> "out.writeRecord(" + f.id() + ", " + f.recordCodec() + ".INSTANCE, " + get + ")";
            };
            s.append("        ").append(call).append(";\n");
        }
        s.append("        out.end();\n    }\n\n");
        s.append("    @Override\n    public ").append(recordName)
                .append(" decode(de.swfdtf.state.BinaryCodec.Reader in) {\n");
        for (Field f : fields) {
            s.append("        ").append(javaType(f)).append(" f").append(f.id()).append(" = ")
                    .append(defaultValue(f.kind())).append(";\n");
        }
        s.append("        for (int id = in.nextField(); id != 0; id = in.nextField()) {\n");
        s.append("            switch (id) {\n");
        for (Field f : fields) {
            String read = switch (f.kind()) {
                case INT -> "in.readInt()";
                case SHORT -> "(short) in.readInt()";
                case BYTE -> "(byte) in.readInt()";
                case CHAR -> "(char) in.readInt()";
                case LONG -> "in.readLong()";
                case BOOLEAN -> "in.readBoolean()";
                case FLOAT -> "in.readFloat()";
                case DOUBLE -> "in.readDouble()";
                case STRING -> "in.readString()";
                case BYTES -> "in.readBytes()";
                case RECORD -> "in.readRecord(" + f.recordCodec() + ".INSTANCE)";
            };
            s.append("                case ").append(f.id()).append(" -> f").append(f.id()).append(" = ")
                    .append(read).append(";\n");
        }
        s.append("                default -> in.skipField();\n            }\n        }\n");
        s.append("        return new ").append(recordName).append("(");
        for (int i = 0; i < fields.size(); i++) {
            s.append(i == 0 ? "" : ", ").append('f').append(fields.get(i).id());
        }
        s.append(");\n    }\n}\n");
        return s.toString();
    }

    private static String javaType(Field f) {
        return switch (f.kind()) {
            case INT -> "int";
            case SHORT -> "short";
            case BYTE -> "byte";
            case CHAR -> "char";
            case LONG -> "long";
            case BOOLEAN -> "boolean";
            case FLOAT -> "float";
            case DOUBLE -> "double";
            case STRING -> "java.lang.String";
            case BYTES -> "byte[]";
            case RECORD -> f.recordType();
        };
    }

    private static String defaultValue(Kind kind) {
        return switch (kind) {
            case INT -> "0";
            case SHORT -> "(short) 0";
            case BYTE -> "(byte) 0";
            case CHAR -> "'\\0'";
            case LONG -> "0L";
            case BOOLEAN -> "false";
            case FLOAT -> "0f";
            case DOUBLE -> "0d";
            default -> "null";
        };
    }

    private void writeResources(Messager messager) {
        Filer filer = processingEnv.getFiler();
        try (Writer config = filer.createResource(StandardLocation.CLASS_OUTPUT, "", REFLECT_CONFIG_RESOURCE)
                .openWriter()) {
            config.write("[]\n");
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR, "cannot write " + REFLECT_CONFIG_RESOURCE + ": " + e);
        }
        try (Writer index = filer.createResource(StandardLocation.CLASS_OUTPUT, "", INDEX_RESOURCE).openWriter()) {
            for (Map.Entry<String, String> e : generated.entrySet()) {
                index.write(e.getKey() + "=" + e.getValue() + "\n");
            }
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR, "cannot write " + INDEX_RESOURCE + ": " + e);
        }
    }
}
