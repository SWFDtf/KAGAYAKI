package de.swfdtf.core;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert eine Klasse, deren Logik bitgenau reproduzierbar sein muss (Lockstep, Replays, Rollback) ({@code #2247}).
 *
 * <p>{@link DeterministicMathGuard} prüft den Bytecode solcher Klassen und meldet Iterationen über
 * {@link java.util.HashMap}/{@link java.util.HashSet} (Regel {@code KDET001}) als Build-Fehler.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Deterministic {
}
