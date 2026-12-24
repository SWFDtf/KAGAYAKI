package de.swfdtf.ui;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Zulässiger Zahlenbereich einer Record-Komponente für {@link RecordSchemaFormBuilder} ({@code #1932}). */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.RECORD_COMPONENT)
public @interface UiRange {

    /**
     * Untergrenze.
     *
     * @return Minimum
     */
    double min();

    /**
     * Obergrenze.
     *
     * @return Maximum
     */
    double max();
}
