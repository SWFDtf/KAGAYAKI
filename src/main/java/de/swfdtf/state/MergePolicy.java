package de.swfdtf.state;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Deklariert die Konfliktregel eines Zustandsfelds ({@code #2236}), Java-Gegenstück zur vJava-Zeile
 * {@code @MergePolicy(SET_UNION) default entdeckte_cgs = ...}. Registrierung über
 * {@link FieldMergePolicyRegistry#registerAnnotated(Class)}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface MergePolicy {

    /**
     * Konfliktregel.
     *
     * @return Regel
     */
    FieldMergePolicy value();

    /**
     * Variablenname; leer bedeutet Feldname.
     *
     * @return Variablenname (mit oder ohne {@code $})
     */
    String variable() default "";
}
