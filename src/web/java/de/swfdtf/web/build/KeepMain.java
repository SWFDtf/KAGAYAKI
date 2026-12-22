package de.swfdtf.web.build;

import de.swfdtf.web.keep.KeepReflectionPolicy;
import org.teavm.asm.ClassWriter;
import org.teavm.asm.MethodVisitor;
import org.teavm.asm.Opcodes;
import org.teavm.asm.Type;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

/**
 * Erzeugt die Startklasse der Keep-Regeln ({@code #5469}): TeaVM vergibt Namen für {@code Class.forName} und
 * Reflexionsmetadaten nur an Klassen, die sichtbar in diese Aufrufe einfließen; darum ruft sie sie auf den
 * Klassenliteralen auf und startet dann die eigentliche {@code main}.
 */
final class KeepMain {

    static final String NAME = "de.swfdtf.web.gen.KeepMain";

    private KeepMain() {
    }

    private static void call(MethodVisitor main, Type type, String method, String descriptor) {
        main.visitLdcInsn(type);
        main.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Class", method, descriptor, false);
        main.visitInsn(Opcodes.POP);
    }

    /** Schreibt die Klasse nach {@code dir} und gibt dessen URL zurück. */
    static URL write(Path dir, String mainClass, Set<String> keep) throws IOException {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, NAME.replace('.', '/'), null, "java/lang/Object", null);
        MethodVisitor main = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "main",
                "([Ljava/lang/String;)V", null, null);
        main.visitCode();
        for (String name : new TreeSet<>(keep)) {
            Type type = Type.getObjectType(name.replace('.', '/'));
            call(main, type, "getName", "()Ljava/lang/String;");
            call(main, type, "getDeclaredFields", "()[Ljava/lang/reflect/Field;");
            call(main, type, "getDeclaredConstructors", "()[Ljava/lang/reflect/Constructor;");
            if (name.startsWith(KeepReflectionPolicy.SCRIPT_PREFIX)) {
                call(main, type, "getDeclaredMethods", "()[Ljava/lang/reflect/Method;");
            }
        }
        main.visitVarInsn(Opcodes.ALOAD, 0);
        main.visitMethodInsn(Opcodes.INVOKESTATIC, mainClass.replace('.', '/'), "main", "([Ljava/lang/String;)V",
                false);
        main.visitInsn(Opcodes.RETURN);
        main.visitMaxs(0, 0);
        main.visitEnd();
        writer.visitEnd();
        Path file = dir.resolve(NAME.replace('.', '/') + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, writer.toByteArray());
        return dir.toUri().toURL();
    }
}
