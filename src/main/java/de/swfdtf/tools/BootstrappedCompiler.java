package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAdtValue;
import de.swfdtf.parser.VJavaCoreInterpreter;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

/**
 * Selbst-gehostete Stufe des vJava-Kern-Compilers mit Bootstrap ({@code #5415}).
 *
 * <p><b>Umfang:</b> In vJava geschrieben ist nur die lexikalische Stufe (Kommentare, Leerraum, Zeichenketten);
 * Parser, Typprüfung und Ausführung bleiben Java. Stage&nbsp;1 ist der vom bestehenden Java-Compiler übersetzte
 * Originalquelltext. Stage&nbsp;n+1 entsteht, indem Stage&nbsp;n den Originalquelltext verarbeitet und der
 * bestehende Compiler das Ergebnis übersetzt. Stage&nbsp;2 und Stage&nbsp;3 müssen bitidentisch ausgeben.</p>
 */
public final class BootstrappedCompiler {

    private static final String RESOURCE = "bootstrap_scanner.vjava";

    private final VJavaCoreInterpreter interpreter;

    /**
     * Übersetzt einen Compiler-Quelltext mit dem bestehenden Compiler.
     *
     * @param compilerSource vJava-Quelltext mit Modul {@code boot} und Funktion {@code compile}
     */
    public BootstrappedCompiler(String compilerSource) {
        this.interpreter = VJavaCoreInterpreter.fromSource(RESOURCE, Objects.requireNonNull(compilerSource, "source"));
    }

    /**
     * Liefert den ausgelieferten vJava-Quelltext der Compilerstufe.
     *
     * @return Quelltext
     */
    public static String source() {
        try (InputStream in = BootstrappedCompiler.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Ressource fehlt: " + RESOURCE);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Verarbeitet Quelltext mit dieser Stufe.
     *
     * @param input vJava-Quelltext
     * @return kanonischer Quelltext
     */
    public String compile(String input) {
        Object out = interpreter.call("boot", "compile", input.codePoints().mapToObj(c -> (long) c).toList());
        StringBuilder reversed = new StringBuilder();
        while (out instanceof VJavaAdtValue node && node.arity() == 2) {
            reversed.appendCodePoint((int) (long) (Long) node.get(0));
            out = node.get(1);
        }
        int[] points = reversed.codePoints().toArray();
        StringBuilder result = new StringBuilder(reversed.length());
        for (int i = points.length - 1; i >= 0; i--) {
            result.appendCodePoint(points[i]);
        }
        return result.toString();
    }

    /**
     * Ergebnis eines Bootstraps.
     *
     * @param stage1 Ausgabe von Stage 1 (Eingabe: Originalquelltext)
     * @param stage2 Ausgabe von Stage 2
     * @param stage3 Ausgabe von Stage 3
     */
    public record Bootstrap(String stage1, String stage2, String stage3) {
        /**
         * Prüft den Fixpunkt.
         *
         * @return ob Stage 2 und Stage 3 bitidentisch ausgeben
         */
        public boolean reproducible() {
            return Arrays.equals(stage2.getBytes(StandardCharsets.UTF_8),
                    stage3.getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Führt den dreistufigen Bootstrap aus.
     *
     * @param compilerSource vJava-Quelltext der Compilerstufe
     * @return Ausgaben aller Stufen
     */
    public static Bootstrap bootstrap(String compilerSource) {
        String stage1 = new BootstrappedCompiler(compilerSource).compile(compilerSource);
        String stage2 = new BootstrappedCompiler(stage1).compile(compilerSource);
        String stage3 = new BootstrappedCompiler(stage2).compile(compilerSource);
        return new Bootstrap(stage1, stage2, stage3);
    }
}
