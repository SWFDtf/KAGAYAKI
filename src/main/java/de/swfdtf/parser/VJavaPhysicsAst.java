package de.swfdtf.parser;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Unveränderliches AST-Modell der Physik-Annotationen in {@code .vjava}-Skripten ({@code #3644}).
 *
 * <p>Hybride Syntax: Annotationszeilen (ein {@code @Name} bzw. {@code @Name(arg=wert, ...)} je Zeile) stehen direkt
 * vor einer {@code body <Name>}-Zeile auf oberster Ebene:</p>
 * <pre>
 * &#64;Rigidbody(mass=5.0)
 * &#64;BoxCollider(size=[1,2,1])
 * &#64;Trigger
 * body Crate
 * </pre>
 */
public final class VJavaPhysicsAst {

    private VJavaPhysicsAst() {
    }

    /**
     * Eine Annotation mit benannten Argumenten.
     *
     * @param name       Annotationsname ohne {@code @}
     * @param arguments  Argumente in Schreibreihenfolge; Werte sind {@code Double}, {@code Boolean}, {@code String}
     *                   oder {@code List<Double>}
     * @param lineNumber 1-basierte Zeilennummer
     */
    public record Annotation(String name, Map<String, Object> arguments, int lineNumber) {

        /** Validiert und kopiert die Argumente defensiv. */
        public Annotation {
            Objects.requireNonNull(name, "name");
            arguments = arguments == null ? Map.of() : java.util.Collections.unmodifiableMap(
                    new java.util.LinkedHashMap<>(arguments));
        }

        /**
         * Zahlenargument.
         *
         * @param key      Argumentname
         * @param fallback Wert, falls nicht angegeben
         * @return Zahl
         */
        public double number(String key, double fallback) {
            Object value = arguments.get(key);
            return value instanceof Double d ? d : fallback;
        }

        /**
         * Wahrheitswert-Argument.
         *
         * @param key      Argumentname
         * @param fallback Wert, falls nicht angegeben
         * @return Wahrheitswert
         */
        public boolean flag(String key, boolean fallback) {
            Object value = arguments.get(key);
            return value instanceof Boolean b ? b : fallback;
        }

        /**
         * Zahlenlisten-Argument.
         *
         * @param key Argumentname
         * @return Liste oder leer
         */
        @SuppressWarnings("unchecked")
        public Optional<List<Double>> numbers(String key) {
            Object value = arguments.get(key);
            return value instanceof List<?> list ? Optional.of((List<Double>) list) : Optional.empty();
        }
    }

    /**
     * Deklarierter Physik-Körper.
     *
     * @param name        Körpername
     * @param annotations Annotationen in Schreibreihenfolge
     * @param sourceFile  logische Quelldatei
     * @param lineNumber  1-basierte Zeilennummer der ersten Annotation
     */
    public record BodyDecl(String name, List<Annotation> annotations, String sourceFile, int lineNumber) {

        /** Validiert und kopiert die Annotationen defensiv. */
        public BodyDecl {
            Objects.requireNonNull(name, "name");
            annotations = annotations == null ? List.of() : List.copyOf(annotations);
        }

        /**
         * Sucht eine Annotation.
         *
         * @param annotationName Name ohne {@code @}
         * @return Annotation, falls vorhanden
         */
        public Optional<Annotation> find(String annotationName) {
            return annotations.stream().filter(a -> a.name().equals(annotationName)).findFirst();
        }
    }
}
