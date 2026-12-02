package de.swfdtf.state;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert einen Java-Record als Save-Datentyp ({@code #2249}). {@link SchemaRegistryCompiler} erzeugt dafür zur
 * Compile-Zeit einen reflektionsfreien {@link BinaryCodec}-Adapter {@code <Name>BinaryCodec} im selben Paket;
 * jede Komponente braucht eine {@link FieldId}.
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface SaveRecord {
}
