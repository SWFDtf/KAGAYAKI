package de.swfdtf.state;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert ein Feld als repliziert ({@code #5035}). {@link ReplicatedFieldCompiler} erzeugt zur Compile-Zeit
 * für jede Klasse mit solchen Feldern einen reflektionsfreien {@link ReplicaAdapter} {@code <Name>ReplicaAdapter}
 * (Wert-Extraktion, Anwendung und Dirty-Maske). Das Feld muss nicht-privat, nicht-statisch und nicht-final sein
 * und einen primitiven Typ haben.
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.FIELD)
public @interface Replicated {

    /**
     * Wenn {@code true}, wird das Feld ausschließlich an den besitzenden Client repliziert.
     *
     * @return {@code true} für Besitzer-exklusive Felder
     */
    boolean ownerOnly() default false;
}
