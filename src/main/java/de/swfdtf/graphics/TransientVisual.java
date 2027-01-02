package de.swfdtf.graphics;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field that only holds looks, such as particle or shader buffers ({@code #2317}). Such fields of classes are
 * neither saved nor part of state checksums; after loading they have their initial value. Record components cannot be
 * marked.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface TransientVisual {
}
