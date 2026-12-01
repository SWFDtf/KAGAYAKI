package de.swfdtf.ecs;

import java.util.List;

/**
 * ECS-System mit statisch eincompilierten Abhängigkeits-Metadaten ({@code #3445}).
 *
 * <p>Implementierungen werden von {@link VJavaSystemCompiler} aus {@code .vjava}-Deklarationen
 * ({@code @EcsSystem}, {@code @Query}, {@code @Read}, {@code @Write}, {@code @After}, {@code @Before}) erzeugt. Die
 * Metadaten stehen als {@code static final}-Konstanten im generierten Bytecode; {@link SystemScheduler} liest sie
 * über diese Interface-Methoden und benötigt keine Annotationen oder Reflection.</p>
 */
public interface DeclarativeEcsSystem extends EcsSystem {

    /**
     * Liefert den eindeutigen Systemnamen.
     *
     * @return Name
     */
    @Override
    String name();

    /**
     * Liefert die gelesenen Komponenten.
     *
     * @return Komponentennamen
     */
    List<String> reads();

    /**
     * Liefert die geschriebenen Komponenten.
     *
     * @return Komponentennamen
     */
    List<String> writes();

    /**
     * Liefert die Systeme, nach denen dieses System laufen muss ({@code @After}).
     *
     * @return Systemnamen
     */
    List<String> runsAfter();

    /**
     * Liefert die Systeme, vor denen dieses System laufen muss ({@code @Before}).
     *
     * @return Systemnamen
     */
    List<String> runsBefore();

    /**
     * Liefert den {@code all}-Filter der deklarierten Query.
     *
     * @return Komponentennamen
     */
    List<String> queryAll();

    /**
     * Liefert den {@code any}-Filter der deklarierten Query.
     *
     * @return Komponentennamen
     */
    List<String> queryAny();

    /**
     * Liefert den {@code none}-Filter der deklarierten Query.
     *
     * @return Komponentennamen
     */
    List<String> queryNone();

    /**
     * Liefert den {@code changed}-Filter der deklarierten Query.
     *
     * @return Komponentennamen
     */
    List<String> queryChanged();

    /**
     * Prüft, ob eine Query deklariert wurde.
     *
     * @return {@code true}, wenn mindestens ein Query-Filter gesetzt ist
     */
    default boolean hasQuery() {
        return !queryAll().isEmpty() || !queryAny().isEmpty() || !queryNone().isEmpty() || !queryChanged().isEmpty();
    }

    /**
     * Löst die deklarierte Query gegen die Komponenten einer Welt auf.
     *
     * @param world Welt
     * @return Query-Deskriptor
     * @throws IllegalArgumentException wenn eine Komponente nicht registriert ist
     */
    default QueryDescriptor queryDescriptor(EcsWorld world) {
        return QueryDescriptor.builder()
                .all(resolve(world, queryAll()))
                .any(resolve(world, queryAny()))
                .none(resolve(world, queryNone()))
                .changed(resolve(world, queryChanged()))
                .build();
    }

    private static ComponentType[] resolve(EcsWorld world, List<String> names) {
        ComponentType[] types = new ComponentType[names.size()];
        for (int i = 0; i < types.length; i++) {
            types[i] = world.componentType(names.get(i));
            if (types[i] == null) {
                throw new IllegalArgumentException("unknown component in query: " + names.get(i));
            }
        }
        return types;
    }
}
