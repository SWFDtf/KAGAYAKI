package de.swfdtf.state;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Deklariert ein aus einem {@code @SaveRecord} entferntes Feld samt Fallback-Wert ({@code #2250}). Nur mit dieser
 * Annotation darf der {@link SchemaEvolutionValidator} ein im historischen Snapshot vorhandenes Pflichtfeld als
 * entfernt akzeptieren; ältere Leser erhalten den {@link #fallback()}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Repeatable(DeprecatedField.List.class)
public @interface DeprecatedField {

    /**
     * Name des entfernten Feldes.
     *
     * @return Feldname
     */
    String name();

    /**
     * Fallback-Wert in Textform für Leser, die das Feld noch erwarten.
     *
     * @return Fallback
     */
    String fallback();

    /** Container für mehrere {@link DeprecatedField}-Annotationen. */
    @Documented
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @interface List {

        /**
         * Liefert die enthaltenen Annotationen.
         *
         * @return Annotationen
         */
        DeprecatedField[] value();
    }
}
