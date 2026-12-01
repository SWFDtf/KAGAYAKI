package de.swfdtf.state;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert einen Migrations-Hook für ein versioniertes Struct/Enum ({@code #1039}), Gegenstück zu
 * {@code @migrate(from=1, to=2)}.
 *
 * <p>Die annotierte Methode hat die Signatur {@code Map<String, Object> name(Map<String, Object> fields)}: Sie
 * erhält die Felder einer Instanz im Schema {@link #from()} (veränderbare Kopie) und liefert die Felder im Schema
 * {@link #to()}. Registrierung über {@link StructSchemaRegistry#registerMigrations(Object)}.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Migrate {

    /**
     * Name des Structs/Enums.
     *
     * @return Typname
     */
    String type();

    /**
     * Quellversion.
     *
     * @return Version, aus der migriert wird
     */
    int from();

    /**
     * Zielversion.
     *
     * @return Version, in die migriert wird ({@code > from})
     */
    int to();
}
