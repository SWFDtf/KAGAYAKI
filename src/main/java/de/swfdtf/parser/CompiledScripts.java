package de.swfdtf.parser;

import java.nio.file.Path;
import java.util.List;

/** Wird von der erzeugten Einstiegsklasse eines JAR-Exports implementiert. */
public interface CompiledScripts {

    /**
     * Baut die Skript-ASTs.
     *
     * @param projectRoot Projektwurzel zur Laufzeit
     * @return ASTs aller Skriptdateien in Mischreihenfolge
     */
    List<VJavaAst.ScriptFileAst> scripts(Path projectRoot);
}
