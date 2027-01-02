package de.swfdtf.core.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert Parameter, Rückgabewerte, Felder oder lokale Variablen, die niemals {@code null} sein dürfen
 * ({@code #3243}).
 *
 * <p>Wird von NullAway über den einfachen Annotationsnamen {@code NonNull} ohne zusätzliche Bibliothek erkannt.</p>
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD, ElementType.PARAMETER, ElementType.FIELD, ElementType.LOCAL_VARIABLE})
public @interface NonNull {
}
