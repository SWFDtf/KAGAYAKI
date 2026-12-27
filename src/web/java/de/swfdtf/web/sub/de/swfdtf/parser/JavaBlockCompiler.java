package de.swfdtf.web.sub.de.swfdtf.parser;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaExecutable;
import de.swfdtf.web.WebBlockRegistry;

import java.util.List;

/**
 * Web-Ersatz für {@code de.swfdtf.parser.JavaBlockCompiler}: im Browser gibt es keinen javac; die Blöcke sind zur
 * Build-Zeit übersetzt und in der {@link WebBlockRegistry} eingetragen.
 */
public final class JavaBlockCompiler {

    /** Entspricht {@code JavaBlockCompiler.CompiledProjectBlocks}. */
    public static final class CompiledProjectBlocks {

        /** Erzeugt die Sicht auf die Registry. */
        public CompiledProjectBlocks() {
        }

        /**
         * Lader der eigenen Typen.
         *
         * @return Lader dieser Klasse
         */
        public ClassLoader getClassLoader() {
            return CompiledProjectBlocks.class.getClassLoader();
        }

        /**
         * Typ aus einem Block; im Browser nicht auffindbar.
         *
         * @param name Typname
         * @return leer
         */
        public java.util.Optional<Class<?>> findUserType(String name) {
            return java.util.Optional.empty();
        }

        /**
         * Übersetzter Block oder {@code null}.
         *
         * @param blockId Block-ID
         * @return Ausführbares oder {@code null}
         */
        public VJavaExecutable getExecutable(String blockId) {
            return WebBlockRegistry.get(blockId);
        }

        /**
         * Übersetzter Block.
         *
         * @param blockId Block-ID
         * @return Ausführbares
         * @throws IllegalArgumentException wenn der Block beim Build fehlte
         */
        public VJavaExecutable requireExecutable(String blockId) {
            VJavaExecutable executable = getExecutable(blockId);
            if (executable == null) {
                throw new IllegalArgumentException("Java-Block fehlt im Web-Build: " + blockId);
            }
            return executable;
        }

        /**
         * Ob der Block vorhanden ist.
         *
         * @param blockId Block-ID
         * @return {@code true}, wenn übersetzt
         */
        public boolean hasExecutable(String blockId) {
            return getExecutable(blockId) != null;
        }
    }

    /** Erzeugt den Ersatz-Compiler. */
    public JavaBlockCompiler() {
    }

    /**
     * Liefert die vorab übersetzten Blöcke.
     *
     * @param project Projekt (ungenutzt)
     * @return Blocksicht
     */
    public CompiledProjectBlocks compile(VJavaAst.ProjectAst project) {
        return new CompiledProjectBlocks();
    }

    /**
     * Nur für Hot-Swap nötig, den es im Browser nicht gibt.
     *
     * @param project Projekt
     * @return leere Liste
     */
    public static List<VJavaAst.JavaBlockNode> collectJavaBlocks(VJavaAst.ProjectAst project) {
        return List.of();
    }
}
