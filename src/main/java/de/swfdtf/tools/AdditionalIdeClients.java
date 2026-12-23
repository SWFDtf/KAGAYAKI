package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Erzeugt das Eclipse-Plugin-Projekt, das den vJava-Language-Server über LSP4E anbindet ({@code #5394}).
 *
 * <p>Das Projekt wird in Eclipse PDE importiert und gebaut; der Server wird als
 * {@code java -cp <classpath> de.swfdtf.lsp.VJavaLanguageServer --stdio} gestartet. In Eclipse selbst ist das
 * Projekt bisher nicht geprüft. Für JetBrains Fleet wird nichts erzeugt.</p>
 */
public final class AdditionalIdeClients {

    /** Hauptklasse des Language-Servers. */
    public static final String SERVER_MAIN = "de.swfdtf.lsp.VJavaLanguageServer";

    private static final String BUNDLE = "de.swfdtf.eclipse.vjava";

    private AdditionalIdeClients() {
    }

    /**
     * Liefert die Kommandozeile, mit der das Plugin den Server startet.
     *
     * @param javaExecutable Java-21-Programm
     * @param classpath      Klassenpfad der Engine
     * @return Kommando
     */
    public static List<String> serverCommand(String javaExecutable, String classpath) {
        return List.of(javaExecutable, "-cp", classpath, SERVER_MAIN, "--stdio");
    }

    /**
     * Liefert die Dateien des Eclipse-Plugins.
     *
     * @param javaExecutable Java-21-Programm
     * @param classpath      Klassenpfad der Engine
     * @return relativer Pfad zu Inhalt
     */
    public static Map<String, String> eclipsePlugin(String javaExecutable, String classpath) {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("META-INF/MANIFEST.MF", """
                Manifest-Version: 1.0
                Bundle-ManifestVersion: 2
                Bundle-Name: vJava Language Support
                Bundle-SymbolicName: %s;singleton:=true
                Bundle-Version: 1.0.0
                Bundle-RequiredExecutionEnvironment: JavaSE-21
                Require-Bundle: org.eclipse.core.contenttype,
                 org.eclipse.core.runtime,
                 org.eclipse.lsp4e,
                 org.eclipse.ui.genericeditor
                """.formatted(BUNDLE));
        files.put("plugin.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <plugin>
                  <extension point="org.eclipse.core.contenttype.contentTypes">
                    <content-type id="%1$s.content" name="vJava" base-type="org.eclipse.core.runtime.text"
                        file-extensions="vjava"/>
                  </extension>
                  <extension point="org.eclipse.ui.editors">
                    <editorContentTypeBinding editorId="org.eclipse.ui.genericeditor.GenericEditor"
                        contentTypeId="%1$s.content"/>
                  </extension>
                  <extension point="org.eclipse.lsp4e.languageServer">
                    <server id="%1$s.server" label="vJava Language Server" singleton="false"
                        class="%1$s.VJavaConnectionProvider"/>
                    <contentTypeMapping contentType="%1$s.content" id="%1$s.server" languageId="vjava"/>
                  </extension>
                </plugin>
                """.formatted(BUNDLE));
        files.put("src/de/swfdtf/eclipse/vjava/VJavaConnectionProvider.java", """
                package %s;

                import java.util.List;

                import org.eclipse.lsp4e.server.ProcessStreamConnectionProvider;

                public class VJavaConnectionProvider extends ProcessStreamConnectionProvider {
                    public VJavaConnectionProvider() {
                        super(List.of(%s), System.getProperty("user.home"));
                    }
                }
                """.formatted(BUNDLE, serverCommand(javaExecutable, classpath).stream()
                .map(AdditionalIdeClients::javaLiteral).reduce((a, b) -> a + ", " + b).orElse("")));
        files.put("build.properties", "source.. = src/\nbin.includes = META-INF/,plugin.xml,.\n");
        return files;
    }

    private static String javaLiteral(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * Schreibt das Eclipse-Plugin.
     *
     * @param target         Zielverzeichnis
     * @param javaExecutable Java-21-Programm
     * @param classpath      Klassenpfad der Engine
     * @throws IOException bei Schreibfehlern
     */
    public static void writeEclipsePlugin(Path target, String javaExecutable, String classpath) throws IOException {
        for (Map.Entry<String, String> file : eclipsePlugin(javaExecutable, classpath).entrySet()) {
            Path path = target.resolve(file.getKey());
            Files.createDirectories(path.getParent());
            Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Kommandozeile: {@code AdditionalIdeClients <ziel> <classpath>}.
     *
     * @param args Zielverzeichnis und Klassenpfad
     * @throws IOException bei Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("Aufruf: AdditionalIdeClients <zielverzeichnis> <classpath>");
            System.exit(2);
        }
        writeEclipsePlugin(Path.of(args[0]), Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                args[1]);
    }
}
