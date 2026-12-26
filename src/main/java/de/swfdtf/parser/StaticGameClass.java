package de.swfdtf.parser;

import de.swfdtf.game.Await;
import de.swfdtf.game.Game;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * {@link GameClass} ohne Reflexion, fuer den Web-Build: eine zur Build-Zeit erzeugte Unterklasse meldet im
 * Konstruktor jeden Konstruktor, jede Methode und jedes Feld mit einem direkten Zugriff an. Auswahl der
 * Ueberladung, Umwandlung und Speichern verhalten sich wie beim Weg ueber Reflexion.
 */
public abstract class StaticGameClass implements GameClass {

    /** Erzeugt ein Objekt. */
    @FunctionalInterface
    protected interface Make {
        /**
         * Ruft den Konstruktor.
         *
         * @param args angepasste Argumente
         * @return Objekt
         * @throws Throwable aus dem Konstruktor
         */
        Object make(Object[] args) throws Throwable;
    }

    /** Ruft eine Methode. */
    @FunctionalInterface
    protected interface Invoke {
        /**
         * Ruft die Methode.
         *
         * @param target Objekt oder {@code null}
         * @param args   angepasste Argumente
         * @return Ergebnis
         * @throws Throwable aus der Methode
         */
        Object invoke(Object target, Object[] args) throws Throwable;
    }

    /** Liest ein Feld. */
    @FunctionalInterface
    protected interface Get {
        /**
         * Liest den Wert.
         *
         * @param target Objekt oder {@code null}
         * @return Wert
         */
        Object get(Object target);
    }

    private record Construct(Class<?>[] types, String[] names, boolean varArgs, Make make) {
    }

    private record Exposed(String name, boolean isStatic, Class<?>[] types, boolean varArgs, Invoke invoke) {
    }

    private record Property(String name, Class<?> type, boolean save, boolean isStatic, boolean isPublic,
                            boolean isTransient, Get get, BiConsumer<Object, Object> set) {
    }

    private record Event(boolean withArgument, Invoke invoke) {
    }

    /** Alle Projektklassen, fuer Felder, deren Typ eine davon ist. */
    private static final Set<Class<?>> OWN = new HashSet<>();

    private final Class<?> type;
    private final String name;
    private final String binaryName;
    private final boolean record;
    private final boolean abstractType;
    private final List<Construct> constructors = new ArrayList<>();
    private final List<Exposed> methods = new ArrayList<>();
    private final List<Property> fields = new ArrayList<>();
    private final List<BiConsumer<Object, Game>> gameFields = new ArrayList<>();
    private final Map<String, Object> constants = new LinkedHashMap<>();
    private final List<Hook> hooks = new ArrayList<>();
    private final Map<String, Event> events = new LinkedHashMap<>();

    /**
     * Beschreibt die Klasse.
     *
     * @param type         Klasse
     * @param name         einfacher Name
     * @param binaryName   Binaername
     * @param record       ob ein Record
     * @param abstractType ob nicht erzeugbar (abstrakt, Schnittstelle, Enum)
     */
    protected StaticGameClass(Class<?> type, String name, String binaryName, boolean record, boolean abstractType) {
        this.type = type;
        this.name = name;
        this.binaryName = binaryName;
        this.record = record;
        this.abstractType = abstractType;
        OWN.add(type);
    }

    /**
     * Meldet einen Konstruktor.
     *
     * @param types   Parametertypen
     * @param names   Parameternamen
     * @param varArgs ob variabel
     * @param make    Aufruf
     */
    protected final void constructor(Class<?>[] types, String[] names, boolean varArgs, Make make) {
        constructors.add(new Construct(types, names, varArgs, make));
    }

    /**
     * Meldet eine {@code @VJava}-Methode.
     *
     * @param method   Name
     * @param isStatic ob statisch
     * @param types    Parametertypen
     * @param varArgs  ob variabel
     * @param invoke   Aufruf
     */
    protected final void method(String method, boolean isStatic, Class<?>[] types, boolean varArgs, Invoke invoke) {
        methods.add(new Exposed(method, isStatic, types, varArgs, invoke));
    }

    /**
     * Meldet ein Feld, auch ein nicht speicherbares.
     *
     * @param field       Name
     * @param fieldType   Typ
     * @param save        ob {@code @Save}
     * @param isStatic    ob statisch
     * @param isPublic    ob im Quelltext {@code public}
     * @param isTransient ob {@code transient}
     * @param get         Lesen
     * @param set         Schreiben; {@code null} bei statischen Feldern
     */
    protected final void field(String field, Class<?> fieldType, boolean save, boolean isStatic, boolean isPublic,
                               boolean isTransient, Get get, BiConsumer<Object, Object> set) {
        fields.add(new Property(field, fieldType, save, isStatic, isPublic, isTransient, get, set));
    }

    /**
     * Meldet ein Feld fuer die Engine.
     *
     * @param set setzt ein Feld vom Typ {@link Game}
     */
    protected final void gameField(BiConsumer<Object, Game> set) {
        gameFields.add(set);
    }

    /**
     * Meldet eine Enum-Konstante.
     *
     * @param constant Name der Enum-Konstante
     * @param value    Konstante
     */
    protected final void constant(String constant, Object value) {
        constants.put(constant, value);
    }

    /**
     * Meldet eine Ereignismethode.
     *
     * @param kind         Art
     * @param value        Wert der Annotation
     * @param method       eindeutiger Schluessel
     * @param withArgument ob die Methode das Argument annimmt
     * @param invoke       Aufruf
     */
    protected final void hook(Kind kind, String value, String method, boolean withArgument, Invoke invoke) {
        String key = kind + " " + method;
        hooks.add(new Hook(kind, value, key));
        events.put(key, new Event(withArgument, invoke));
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(binaryName + ": " + message);
        }
    }

    private static boolean own(Class<?> candidate) {
        return OWN.contains(candidate);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String binaryName() {
        return binaryName;
    }

    @Override
    public Class<?> type() {
        return type;
    }

    @Override
    public boolean hasEmptyConstructor() {
        return !abstractType && !record
                && constructors.stream().anyMatch(c -> c.types().length == 0 || c.varArgs() && c.types().length == 1);
    }

    @Override
    public Object create(List<Object> args, Game game) {
        require(!abstractType, "kann nicht erzeugt werden");
        Construct best = null;
        ConditionEvaluator.InvocationMatch bestMatch = null;
        for (Construct constructor : constructors) {
            ConditionEvaluator.InvocationMatch match =
                    ConditionEvaluator.matchMethodArguments(constructor.types(), constructor.varArgs(), args);
            if (match != null && (bestMatch == null || match.score() < bestMatch.score())) {
                best = constructor;
                bestMatch = match;
            }
        }
        require(best != null, "kein Konstruktor passt zu " + args.size() + " Argument(en)");
        try {
            Object instance = best.make().make(bestMatch.adaptedArgs());
            inject(instance, game);
            return instance;
        } catch (Throwable e) {
            throw ReflectiveGameClass.fault(e);
        }
    }

    private void inject(Object target, Game game) {
        if (target != null) {
            gameFields.forEach(set -> set.accept(target, game));
        }
    }

    @Override
    public boolean isStatic(String method) {
        return methods.stream().anyMatch(m -> m.name().equals(method) && m.isStatic());
    }

    @Override
    public Object call(Object target, String method, List<Object> args, Game game) {
        Exposed best = null;
        ConditionEvaluator.InvocationMatch bestMatch = null;
        for (Exposed candidate : methods) {
            if (!candidate.name().equals(method) || target == null && !candidate.isStatic()) {
                continue;
            }
            ConditionEvaluator.InvocationMatch match = ConditionEvaluator.matchMethodArguments(candidate.types(),
                    candidate.varArgs(), ReflectiveGameClass.labels(candidate.types(), args, game));
            if (match != null && (bestMatch == null || match.score() < bestMatch.score())) {
                best = candidate;
                bestMatch = match;
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("Keine @VJava-Methode '" + method + "' mit " + args.size()
                    + " Argument(en) in " + name);
        }
        inject(target, game);
        return run(best.invoke(), target, bestMatch.adaptedArgs());
    }

    private static Object run(Invoke invoke, Object target, Object[] args) {
        try {
            return invoke.invoke(target, args);
        } catch (Throwable e) {
            throw ReflectiveGameClass.fault(e);
        }
    }

    @Override
    public Object member(Object target, String member, Game game) {
        if (target == null && constants.containsKey(member)) {
            return constants.get(member);
        }
        for (Property field : fields) {
            if (field.name().equals(member) && field.isPublic() && (target != null || field.isStatic())) {
                return field.get().get(target);
            }
        }
        return call(target, member, List.of(), game);
    }

    @Override
    public List<Hook> hooks() {
        return hooks;
    }

    @Override
    public void fire(Object target, Hook hook, Object argument, Game game) {
        Event event = events.get(hook.method());
        inject(target, game);
        run(event.invoke(), target, event.withArgument() ? new Object[] {argument} : new Object[0]);
    }

    private boolean kept(Property field) {
        return !field.isStatic() && !field.isTransient()
                && (field.save() || ReflectiveGameClass.savable(field.type(), StaticGameClass::own));
    }

    private Property property(String field) {
        for (Property candidate : fields) {
            if (candidate.name().equals(field) && kept(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public boolean hasSaveFields() {
        return fields.stream().anyMatch(Property::save);
    }

    @Override
    public Map<String, Object> state(Object target, boolean allFields) {
        Map<String, Object> state = new LinkedHashMap<>();
        for (Property field : fields) {
            if (field.isStatic() || !(field.save() || allFields && kept(field))) {
                continue;
            }
            require(!field.save() || ReflectiveGameClass.savable(field.type(), StaticGameClass::own),
                    "@Save-Feld '" + field.name() + "' hat einen nicht speicherbaren Typ");
            Object value = field.get().get(target);
            if (!(value instanceof Await<?>) && ReflectiveGameClass.storable(value, StaticGameClass::own)) {
                state.putIfAbsent(field.name(), value);
            } else if (field.save()) {
                throw new IllegalStateException(binaryName + ": @Save-Feld '" + field.name()
                        + "' enthaelt einen nicht speicherbaren Wert");
            }
        }
        return state;
    }

    @Override
    public void apply(Object target, Map<String, Object> state) {
        IllegalStateException failure = null;
        for (Map.Entry<String, Object> entry : state.entrySet()) {
            Property field = property(entry.getKey());
            if (field == null) {
                continue;
            }
            try {
                ReflectiveGameClass.assign(field.get().get(target), field.type(), entry.getValue(),
                        value -> field.set().accept(target, value));
            } catch (IllegalAccessException | RuntimeException e) {
                failure = new IllegalStateException("Gespeicherter Wert passt nicht zu " + binaryName + "."
                        + entry.getKey() + ": " + e.getMessage(), e);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    @Override
    public Object restore(Map<String, Object> state) {
        Construct best = null;
        int bestScore = -1;
        for (Construct constructor : constructors) {
            int score = constructor.types().length == 0 ? Integer.MAX_VALUE
                    : (int) java.util.Arrays.stream(constructor.names()).filter(state::containsKey).count();
            if (score > bestScore) {
                best = constructor;
                bestScore = score;
            }
        }
        require(best != null && !abstractType, "kein Konstruktor zum Laden");
        Object[] args = new Object[best.types().length];
        for (int i = 0; i < args.length; i++) {
            Class<?> wanted = best.types()[i];
            args[i] = ReflectiveGameClass.convert(state.get(best.names()[i]), wanted);
            if (args[i] == null && wanted.isPrimitive()) {
                args[i] = Array.get(Array.newInstance(wanted, 1), 0);
            }
        }
        try {
            Object instance = best.make().make(args);
            if (!record) {
                apply(instance, state);
            }
            return instance;
        } catch (Throwable e) {
            throw new IllegalStateException(binaryName
                    + " laesst sich nicht laden; ein Konstruktor ohne Parameter hilft: " + e, e);
        }
    }
}
