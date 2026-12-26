package de.swfdtf.web.build;

import de.swfdtf.game.Draw;
import de.swfdtf.game.EveryFrame;
import de.swfdtf.game.Game;
import de.swfdtf.game.GameCanvas;
import de.swfdtf.game.OnClick;
import de.swfdtf.game.OnLabel;
import de.swfdtf.game.OnLoad;
import de.swfdtf.game.OnSave;
import de.swfdtf.game.OnZone;
import de.swfdtf.game.Save;
import de.swfdtf.game.VJava;
import de.swfdtf.parser.GameBytecode;
import de.swfdtf.parser.GameCode;
import org.teavm.asm.ClassReader;
import org.teavm.asm.ClassVisitor;
import org.teavm.asm.ClassWriter;
import org.teavm.asm.FieldVisitor;
import org.teavm.asm.MethodVisitor;
import org.teavm.asm.Opcodes;
import org.teavm.asm.Type;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Erzeugt für die eigenen {@code .java}-Klassen eines Projekts je eine {@code StaticGameClass}: alle Aufrufe und
 * Feldzugriffe stehen als Java-Code da, im Browser ist dafür keine Reflexion nötig. Damit der erzeugte Code auch
 * private Mitglieder erreicht, werden in der Web-Kopie der Klassendateien die Zugriffsrechte geöffnet.
 */
final class WebGameClassGenerator {

    private static final int HIDDEN = Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED;
    private static final String PREFIX = "KgGameClass";

    /**
     * Ergebnis.
     *
     * @param sources       erzeugte Quelldateien, relativ zum Klassenordner
     * @param registrations Zeilen für die Startklasse
     */
    record Generated(List<Path> sources, List<String> registrations) {
    }

    private WebGameClassGenerator() {
    }

    /**
     * Schreibt die geöffneten Klassendateien und die Quellen nach {@code classes}.
     *
     * @param bytecode   übersetzte Klassen
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob das Projekt freigeschaltet ist
     * @param libraries  {@code lib/*.jar} (nur mit Freischaltung)
     * @param classes    Zielordner
     * @return erzeugte Quellen und Registrierungen
     * @throws IOException bei Dateifehlern
     */
    static Generated generate(GameBytecode bytecode, List<String> imports, boolean fullAccess, List<URL> libraries,
                              Path classes) throws IOException {
        Path originals = Files.createDirectories(classes.resolveSibling("own-classes"));
        for (Map.Entry<String, byte[]> entry : bytecode.classes().entrySet()) {
            write(originals, entry.getKey(), entry.getValue());
        }
        List<URL> urls = new ArrayList<>(libraries);
        urls.add(originals.toUri().toURL());
        List<Path> sources = new ArrayList<>();
        List<String> registrations = new ArrayList<>();
        try (URLClassLoader loader = new URLClassLoader(urls.toArray(URL[]::new), Game.class.getClassLoader())) {
            List<Class<?>> types = new ArrayList<>();
            for (String name : bytecode.classes().keySet()) {
                types.add(Class.forName(name, false, loader));
            }
            // Dieselben Prüfungen und Meldungen wie am Desktop (Annotationen, @Java import).
            GameCode.fromClasses(types, bytecode.sources(), imports, fullAccess);
            int index = 0;
            for (Class<?> type : types) {
                write(classes, type.getName(), open(bytecode.classes().get(type.getName()), annotated(type)));
                if (type.isAnonymousClass() || type.isLocalClass() || type.isSynthetic() || type.isAnnotation()) {
                    continue;
                }
                String adapter = PREFIX + index++;
                String pack = type.getPackageName();
                String source = (pack.isEmpty() ? "" : "package " + pack + ";\n")
                        + adapter(type, adapter, types);
                Path file = classes.resolve(pack.replace('.', '/')).resolve(adapter + ".java");
                Files.createDirectories(file.getParent());
                Files.writeString(file, source, StandardCharsets.UTF_8);
                sources.add(file);
                registrations.add("de.swfdtf.web.WebGameClasses.register(new "
                        + (pack.isEmpty() ? "" : pack + ".") + adapter + "(), "
                        + literal(bytecode.sources().getOrDefault(type.getName(), "")) + ");");
            }
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Eigene Klasse nicht ladbar: " + e.getMessage(), e);
        }
        return new Generated(sources, registrations);
    }

    private static void write(Path dir, String name, byte[] bytes) throws IOException {
        Path file = dir.resolve(name.replace('.', '/') + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
    }

    /** Name und Deskriptor der Methoden mit Annotationen der Engine. */
    private static Set<String> annotated(Class<?> type) {
        Set<String> methods = new HashSet<>();
        for (Method method : type.getDeclaredMethods()) {
            for (Annotation annotation : method.getDeclaredAnnotations()) {
                if (annotation.annotationType().getPackageName().equals(Game.class.getPackageName())) {
                    methods.add(method.getName() + Type.getMethodDescriptor(method));
                }
            }
        }
        return methods;
    }

    private static int opened(int access) {
        return access & ~HIDDEN | Opcodes.ACC_PUBLIC;
    }

    private static byte[] open(byte[] file, Set<String> methods) {
        ClassReader reader = new ClassReader(file);
        ClassWriter writer = new ClassWriter(0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private boolean isEnum;

            @Override
            public void visit(int version, int access, String name, String signature, String superName,
                              String[] interfaces) {
                isEnum = (access & Opcodes.ACC_ENUM) != 0;
                super.visit(version, opened(access), name, signature, superName, interfaces);
            }

            @Override
            public void visitInnerClass(String name, String outer, String inner, int access) {
                super.visitInnerClass(name, outer, inner, opened(access));
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature,
                                           Object value) {
                // Objektfelder werden beim Laden geschrieben, auch die als final deklarierten.
                int fieldAccess = (access & Opcodes.ACC_STATIC) != 0 ? opened(access)
                        : opened(access) & ~Opcodes.ACC_FINAL;
                return super.visitField(fieldAccess, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                             String[] exceptions) {
                boolean reached = name.equals("<init>") && !isEnum || methods.contains(name + descriptor);
                return super.visitMethod(reached ? opened(access) : access, name, descriptor, signature, exceptions);
            }
        }, 0);
        return writer.toByteArray();
    }

    private static String adapter(Class<?> type, String adapter, List<Class<?>> own) {
        String self = type.getCanonicalName();
        boolean abstractType = type.isInterface() || type.isEnum() || Modifier.isAbstract(type.getModifiers());
        boolean inner = type.isMemberClass() && !Modifier.isStatic(type.getModifiers());
        StringBuilder out = new StringBuilder("@SuppressWarnings({\"unchecked\", \"rawtypes\"})\npublic final class ")
                .append(adapter).append(" extends de.swfdtf.parser.StaticGameClass {\n    public ").append(adapter)
                .append("() {\n        super(").append(self).append(".class, ").append(literal(type.getSimpleName()))
                .append(", ").append(literal(type.getName())).append(", ").append(type.isRecord()).append(", ")
                .append(abstractType).append(");\n");
        if (!abstractType && !inner) {
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                if (!constructor.isSynthetic()) {
                    out.append("        constructor(").append(classes(constructor.getParameterTypes()))
                            .append(", new String[] {").append(Arrays.stream(constructor.getParameters())
                                    .map(Parameter::getName).map(WebGameClassGenerator::literal)
                                    .collect(Collectors.joining(", ")))
                            .append("}, ").append(constructor.isVarArgs()).append(", a -> new ").append(self)
                            .append('(').append(arguments(constructor.getParameterTypes())).append("));\n");
                }
            }
        }
        // Nur die Namen: getEnumConstants würde die Klasse initialisieren und Projektcode beim Bauen ausführen.
        for (Field field : type.getDeclaredFields()) {
            if (field.isEnumConstant()) {
                out.append("        constant(").append(literal(field.getName())).append(", ").append(self)
                        .append('.').append(field.getName()).append(");\n");
            }
        }
        for (Class<?> c = type; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (!field.isSynthetic() && !field.isEnumConstant()
                        && (own.contains(c) || Modifier.isPublic(field.getModifiers()))) {
                    field(out, field);
                }
            }
            for (Method method : c.getDeclaredMethods()) {
                if (!method.isBridge() && !method.isSynthetic()) {
                    hooks(out, method);
                }
            }
        }
        for (Method method : type.getMethods()) {
            if (method.isAnnotationPresent(VJava.class) && !method.isBridge()) {
                boolean isStatic = Modifier.isStatic(method.getModifiers());
                String target = isStatic ? method.getDeclaringClass().getCanonicalName() : "((" + self + ") t)";
                out.append("        method(").append(literal(method.getName())).append(", ").append(isStatic)
                        .append(", ").append(classes(method.getParameterTypes())).append(", ")
                        .append(method.isVarArgs()).append(", (t, a) -> ")
                        .append(body(method, target + "." + method.getName() + "("
                                + arguments(method.getParameterTypes()) + ")"))
                        .append(");\n");
            }
        }
        return out.append("    }\n}\n").toString();
    }

    private static void field(StringBuilder out, Field field) {
        String declaring = field.getDeclaringClass().getCanonicalName();
        String type = field.getType().getCanonicalName();
        boolean isStatic = Modifier.isStatic(field.getModifiers());
        String access = (isStatic ? declaring : "((" + declaring + ") t)") + "." + field.getName();
        if (field.getType() == Game.class) {
            out.append("        gameField((t, game) -> ").append(access).append(" = game);\n");
            return;
        }
        out.append("        field(").append(literal(field.getName())).append(", ").append(type).append(".class, ")
                .append(field.isAnnotationPresent(Save.class)).append(", ").append(isStatic).append(", ")
                .append(Modifier.isPublic(field.getModifiers())).append(", ")
                .append(Modifier.isTransient(field.getModifiers())).append(", t -> ").append(access).append(", ")
                .append(isStatic ? "null" : "(t, v) -> " + access + " = (" + type + ") v").append(");\n");
    }

    private static void hooks(StringBuilder out, Method method) {
        hook(out, method, method.isAnnotationPresent(EveryFrame.class), "FRAME", "", double.class);
        OnLabel label = method.getAnnotation(OnLabel.class);
        hook(out, method, label != null, "LABEL", label != null ? label.value() : "", String.class);
        OnClick click = method.getAnnotation(OnClick.class);
        hook(out, method, click != null, "CLICK", click != null ? click.value() : "", null);
        OnZone zone = method.getAnnotation(OnZone.class);
        hook(out, method, zone != null, "ZONE", zone != null ? zone.value() : "", null);
        hook(out, method, method.isAnnotationPresent(OnSave.class), "SAVE", "", null);
        hook(out, method, method.isAnnotationPresent(OnLoad.class), "LOAD", "", null);
        Draw draw = method.getAnnotation(Draw.class);
        hook(out, method, draw != null, "DRAW", draw != null ? draw.value() : "", GameCanvas.class);
    }

    private static void hook(StringBuilder out, Method method, boolean present, String kind, String value,
                             Class<?> parameter) {
        if (!present) {
            return;
        }
        boolean withArgument = method.getParameterCount() == 1;
        String declaring = method.getDeclaringClass().getCanonicalName();
        String target = Modifier.isStatic(method.getModifiers()) ? declaring : "((" + declaring + ") t)";
        String argument = withArgument ? arguments(new Class<?>[] {parameter}) : "";
        out.append("        hook(Kind.").append(kind).append(", ").append(literal(value)).append(", ")
                .append(literal(method.toGenericString())).append(", ").append(withArgument).append(", (t, a) -> ")
                .append(body(method, target + "." + method.getName() + "(" + argument + ")")).append(");\n");
    }

    private static String body(Method method, String call) {
        return method.getReturnType() == void.class ? "{ " + call + "; return null; }" : call;
    }

    private static String classes(Class<?>[] types) {
        return Arrays.stream(types).map(t -> t.getCanonicalName() + ".class")
                .collect(Collectors.joining(", ", "new Class<?>[] {", "}"));
    }

    private static String arguments(Class<?>[] types) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            out.append(i == 0 ? "" : ", ").append('(').append(types[i].getCanonicalName()).append(") a[").append(i)
                    .append(']');
        }
        return out.toString();
    }

    private static String literal(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c < ' ') {
                out.append(String.format(java.util.Locale.ROOT, "\\%03o", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.append('"').toString();
    }
}
