package de.swfdtf.parser;

import de.swfdtf.core.DynamicCodegenPolicy;

/**
 * Lädt neu übersetzte vJava-Kern-Module ({@code #1131}) in jeweils einen eigenen, abwerfbaren
 * {@link ClassLoader}. Ein alter Lader wird nicht mehr referenziert, sobald der Aufrufer den Verweis
 * auf das zurückgegebene {@link Reloaded} fallen lässt, und kann dann vom GC eingesammelt werden.
 */
public final class VJavaReloadLoader {

    private VJavaReloadLoader() {
    }

    /**
     * Ergebnis eines Reloads: der isolierte Lader und die geladene Modulklasse.
     *
     * @param loader eigener Klassenlader dieses Reloads
     * @param type   geladene Modulklasse
     */
    public record Reloaded(ClassLoader loader, Class<?> type) {
    }

    /**
     * Übersetzt das geprüfte Modul zu Bytecode und lädt es in einen frischen, isolierten Lader.
     *
     * @param checked geprüftes Modul
     * @param module  Modulname
     * @return geladene Klasse samt eigenem Lader
     * @throws IllegalStateException wenn die Klasse nach dem Übersetzen nicht geladen werden kann
     */
    public static Reloaded reload(VJavaTypeChecker.Result checked, String module) {
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked, module);
        IsolatedLoader loader = new IsolatedLoader(emitted.className(), emitted.bytes());
        try {
            return new Reloaded(loader, loader.loadClass(emitted.className()));
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Neu übersetztes Modul nicht ladbar: " + emitted.className(), e);
        }
    }

    /** Lader, der genau eine Klasse aus In-Memory-Bytes definiert. */
    private static final class IsolatedLoader extends ClassLoader {

        private final String name;
        private final byte[] bytes;

        IsolatedLoader(String name, byte[] bytes) {
            super(VJavaReloadLoader.class.getClassLoader());
            DynamicCodegenPolicy.requireAllowed("VJavaReloadLoader.define");
            this.name = name;
            this.bytes = bytes.clone();
        }

        @Override
        protected Class<?> findClass(String className) throws ClassNotFoundException {
            if (className.equals(name)) {
                return defineClass(className, bytes, 0, bytes.length);
            }
            throw new ClassNotFoundException(className);
        }
    }
}
