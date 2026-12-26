package de.swfdtf.parser;

import de.swfdtf.game.Await;
import de.swfdtf.game.Draw;
import de.swfdtf.game.EveryFrame;
import de.swfdtf.game.Game;
import de.swfdtf.game.GameCanvas;
import de.swfdtf.game.OnClick;
import de.swfdtf.game.OnLabel;
import de.swfdtf.game.OnLoad;
import de.swfdtf.game.OnSave;
import de.swfdtf.game.OnZone;
import de.swfdtf.game.Save;
import de.swfdtf.game.VJava;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** {@link GameClass} ueber Reflexion (Desktop und Android). */
final class ReflectiveGameClass implements GameClass {

    private final Class<?> type;
    private final Predicate<Class<?>> ownType;
    private final List<Method> exposed = new ArrayList<>();
    private final List<Hook> hooks = new ArrayList<>();
    private final Map<String, Method> hookMethods = new LinkedHashMap<>();
    private final Map<String, Field> fields = new LinkedHashMap<>();
    private final List<Field> saveFields = new ArrayList<>();
    private final List<Field> gameFields = new ArrayList<>();

    /**
     * @param type    Klasse aus dem Projekt
     * @param ownType ob eine Klasse ebenfalls zum Projekt gehoert
     * @throws IllegalArgumentException bei falsch angebrachten Annotationen
     */
    ReflectiveGameClass(Class<?> type, Predicate<Class<?>> ownType) {
        this.type = type;
        this.ownType = ownType;
        for (Class<?> c = type; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                register(field);
            }
            for (Method method : c.getDeclaredMethods()) {
                register(method);
            }
        }
        for (Method method : type.getMethods()) {
            if (method.isAnnotationPresent(VJava.class)) {
                method.setAccessible(true);
                exposed.add(method);
            }
        }
    }

    private void register(Field field) {
        boolean save = field.isAnnotationPresent(Save.class);
        if (field.getType() == Game.class) {
            field.setAccessible(true);
            gameFields.add(field);
            return;
        }
        if (Modifier.isStatic(field.getModifiers())) {
            require(!save, "@Save auf statischem Feld '" + field.getName() + "'");
            return;
        }
        if (field.isSynthetic()) {
            return;
        }
        if (save) {
            require(savable(field.getType(), ownType),
                    "@Save-Feld '" + field.getName() + "' hat den nicht speicherbaren Typ "
                    + field.getType().getTypeName());
            field.setAccessible(true);
            saveFields.add(field);
        }
        if (!Modifier.isTransient(field.getModifiers()) && (save || savable(field.getType(), ownType))) {
            field.setAccessible(true);
            fields.putIfAbsent(field.getName(), field);
        }
    }

    private void register(Method method) {
        if (method.isBridge() || method.isSynthetic()) {
            return;
        }
        require(!method.isAnnotationPresent(VJava.class) || Modifier.isPublic(method.getModifiers()),
                "@VJava-Methode '" + method.getName() + "' muss public sein");
        hook(method, method.isAnnotationPresent(EveryFrame.class), Kind.FRAME, "", double.class);
        OnLabel label = method.getAnnotation(OnLabel.class);
        hook(method, label != null, Kind.LABEL, label != null ? label.value() : "", String.class);
        OnClick click = method.getAnnotation(OnClick.class);
        hook(method, click != null, Kind.CLICK, click != null ? click.value() : "", null);
        OnZone zone = method.getAnnotation(OnZone.class);
        hook(method, zone != null, Kind.ZONE, zone != null ? zone.value() : "", null);
        hook(method, method.isAnnotationPresent(OnSave.class), Kind.SAVE, "", null);
        hook(method, method.isAnnotationPresent(OnLoad.class), Kind.LOAD, "", null);
        Draw draw = method.getAnnotation(Draw.class);
        hook(method, draw != null, Kind.DRAW, draw != null ? draw.value() : "", GameCanvas.class);
    }

    private void hook(Method method, boolean present, Kind kind, String value, Class<?> parameter) {
        if (!present) {
            return;
        }
        Class<?>[] types = method.getParameterTypes();
        boolean fits = types.length == 0 || types.length == 1 && types[0] == parameter;
        require(fits, "Methode '" + method.getName() + "' darf "
                + (parameter == null ? "keine Parameter" : "nur den Parameter " + parameter.getSimpleName())
                + " haben");
        String key = kind + " " + method.toGenericString();
        method.setAccessible(true);
        hookMethods.put(key, method);
        hooks.add(new Hook(kind, value, key));
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(type.getName() + ": " + message);
        }
    }

    static boolean savable(Class<?> t, Predicate<Class<?>> ownType) {
        if (t.isArray()) {
            Class<?> c = t.getComponentType();
            return c.isPrimitive() || c == String.class || Number.class.isAssignableFrom(c) || c == Boolean.class
                    || c == Object.class;
        }
        return t.isPrimitive() || t == String.class || t == Boolean.class || t == Character.class
                || t == Integer.class || t == Long.class || t == Double.class || t == Float.class
                || t == Short.class || t == Byte.class || t == BigInteger.class || t == BigDecimal.class
                || t == Number.class || t == Object.class || t.isEnum()
                || Collection.class.isAssignableFrom(t) || Map.class.isAssignableFrom(t) || ownType.test(t);
    }

    @Override
    public String name() {
        return type.getSimpleName();
    }

    @Override
    public String binaryName() {
        return type.getName();
    }

    @Override
    public Class<?> type() {
        return type;
    }

    @Override
    public boolean hasEmptyConstructor() {
        return !type.isInterface() && !type.isEnum() && !type.isRecord() && !Modifier.isAbstract(type.getModifiers())
                && java.util.Arrays.stream(type.getDeclaredConstructors()).anyMatch(c -> c.getParameterCount() == 0
                        || c.isVarArgs() && c.getParameterCount() == 1);
    }

    @Override
    public Object create(List<Object> args, Game game) {
        require(!type.isInterface() && !type.isEnum() && !Modifier.isAbstract(type.getModifiers()),
                "kann nicht erzeugt werden");
        Constructor<?> best = null;
        ConditionEvaluator.InvocationMatch bestMatch = null;
        for (Constructor<?> constructor : type.getDeclaredConstructors()) {
            ConditionEvaluator.InvocationMatch match =
                    ConditionEvaluator.matchMethodArguments(constructor, args);
            if (match != null && (bestMatch == null || match.score() < bestMatch.score())) {
                best = constructor;
                bestMatch = match;
            }
        }
        require(best != null, "kein Konstruktor passt zu " + args.size() + " Argument(en)");
        best.setAccessible(true);
        try {
            Object instance = best.newInstance(bestMatch.adaptedArgs());
            inject(instance, game);
            return instance;
        } catch (InvocationTargetException e) {
            throw fault(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(type.getName() + " kann nicht erzeugt werden: " + e.getMessage(), e);
        } catch (ExceptionInInitializerError e) {
            throw fault(e.getCause() != null ? e.getCause() : e);
        }
    }

    private void inject(Object target, Game game) {
        for (Field field : gameFields) {
            if (target == null && !Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            try {
                field.set(Modifier.isStatic(field.getModifiers()) ? null : target, game);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Game-Feld '" + field.getName() + "' ist nicht setzbar", e);
            }
        }
    }

    @Override
    public boolean isStatic(String method) {
        return exposed.stream().anyMatch(m -> m.getName().equals(method) && Modifier.isStatic(m.getModifiers()));
    }

    @Override
    public Object call(Object target, String method, List<Object> args, Game game) {
        Method best = null;
        ConditionEvaluator.InvocationMatch bestMatch = null;
        for (Method candidate : exposed) {
            if (!candidate.getName().equals(method) || target == null && !Modifier.isStatic(candidate.getModifiers())) {
                continue;
            }
            ConditionEvaluator.InvocationMatch match =
                    ConditionEvaluator.matchMethodArguments(candidate, labels(candidate.getParameterTypes(), args,
                            game));
            if (match != null && (bestMatch == null || match.score() < bestMatch.score())) {
                best = candidate;
                bestMatch = match;
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("Keine @VJava-Methode '" + method + "' mit " + args.size()
                    + " Argument(en) in " + name());
        }
        inject(target, game);
        return invoke(best, target, bestMatch.adaptedArgs());
    }

    /** Ein Labelname passt auch auf einen {@code Runnable}-Parameter: er springt dorthin. */
    static List<Object> labels(Class<?>[] types, List<Object> args, Game game) {
        List<Object> out = new ArrayList<>(args);
        for (int i = 0; i < Math.min(types.length, out.size()); i++) {
            if (types[i] == Runnable.class && out.get(i) instanceof String label) {
                out.set(i, (Runnable) () -> game.jump(label));
            }
        }
        return out;
    }

    private Object invoke(Method method, Object target, Object[] args) {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw fault(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Methode '" + method.getName() + "' ist nicht zugaenglich", e);
        } catch (ExceptionInInitializerError e) {
            throw fault(e.getCause() != null ? e.getCause() : e);
        }
    }

    static RuntimeException fault(Throwable cause) {
        if (cause instanceof VirtualMachineError error && !(cause instanceof StackOverflowError)) {
            throw error;
        }
        if (cause instanceof GameFault nested) {
            return nested;
        }
        return new GameFault(cause.toString(), cause);
    }

    @Override
    public Object member(Object target, String member, Game game) {
        if (target == null && type.isEnum()) {
            for (Object constant : type.getEnumConstants()) {
                if (((Enum<?>) constant).name().equals(member)) {
                    return constant;
                }
            }
        }
        for (Field field : type.getFields()) {
            if (field.getName().equals(member) && (target != null || Modifier.isStatic(field.getModifiers()))
                    && field.getType() != Game.class) {
                try {
                    field.setAccessible(true);
                    return field.get(target);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException("Feld '" + member + "' ist nicht zugaenglich", e);
                }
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
        Method method = hookMethods.get(hook.method());
        inject(target, game);
        invoke(method, target, method.getParameterCount() == 0 ? new Object[0] : new Object[] {argument});
    }

    @Override
    public boolean hasSaveFields() {
        return !saveFields.isEmpty();
    }

    @Override
    public Map<String, Object> state(Object target, boolean allFields) {
        require(!type.isMemberClass() || Modifier.isStatic(type.getModifiers()),
                "innere Klassen muessen zum Speichern static sein");
        Map<String, Object> state = new LinkedHashMap<>();
        for (Field field : allFields ? fields.values() : saveFields) {
            try {
                Object value = field.get(target);
                if (!(value instanceof Await<?>) && storable(value, ownType)) {
                    state.put(field.getName(), value);
                } else if (saveFields.contains(field)) {
                    throw new IllegalStateException(type.getName() + ": @Save-Feld '" + field.getName()
                            + "' enthaelt einen nicht speicherbaren Wert (" + value.getClass().getName() + ")");
                }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Feld '" + field.getName() + "' ist nicht lesbar", e);
            }
        }
        return state;
    }

    @Override
    public void apply(Object target, Map<String, Object> state) {
        IllegalStateException failure = null;
        for (Map.Entry<String, Object> entry : state.entrySet()) {
            Field field = fields.get(entry.getKey());
            if (field == null) {
                continue;
            }
            try {
                assign(field.get(target), field.getType(), entry.getValue(), v -> field.set(target, v));
            } catch (IllegalAccessException | IllegalArgumentException | UnsupportedOperationException
                     | ClassCastException e) {
                // Ein geaenderter Feldtyp darf die uebrigen Werte nicht mitreissen.
                failure = new IllegalStateException("Gespeicherter Wert passt nicht zu " + type.getName() + "."
                        + entry.getKey() + ": " + e.getMessage(), e);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    /** Schreibt ein Feld; {@code IllegalAccessException} kommt nur beim Weg ueber Reflexion vor. */
    @FunctionalInterface
    interface Setter {
        void set(Object value) throws IllegalAccessException;
    }

    @SuppressWarnings("unchecked")
    static void assign(Object current, Class<?> type, Object value, Setter field) throws IllegalAccessException {
        // Behaelt den konkreten Typ (TreeMap, ArrayDeque ...), den der Konstruktor angelegt hat.
        if (current instanceof Collection<?> collection && value instanceof Collection<?> saved) {
            try {
                Collection<Object> mutable = (Collection<Object>) collection;
                mutable.clear();
                mutable.addAll(saved);
                return;
            } catch (UnsupportedOperationException ignored) {
                // Unveraenderliche Liste: ersetzen.
                field.set(value);
                return;
            }
        }
        if (current instanceof Map<?, ?> map && value instanceof Map<?, ?> saved) {
            try {
                Map<Object, Object> mutable = (Map<Object, Object>) map;
                mutable.clear();
                mutable.putAll(saved);
                return;
            } catch (UnsupportedOperationException ignored) {
                field.set(value);
                return;
            }
        }
        Object converted = convert(value, type);
        if (converted != null || !type.isPrimitive()) {
            field.set(converted);
        }
    }

    static Object convert(Object value, Class<?> target) {
        if (value instanceof Number n) {
            if (target == int.class || target == Integer.class) {
                return n.intValue();
            }
            if (target == long.class || target == Long.class) {
                return n.longValue();
            }
            if (target == double.class || target == Double.class) {
                return n.doubleValue();
            }
            if (target == float.class || target == Float.class) {
                return n.floatValue();
            }
            if (target == short.class || target == Short.class) {
                return n.shortValue();
            }
            if (target == byte.class || target == Byte.class) {
                return n.byteValue();
            }
        }
        if (value instanceof List<?> list && target.isArray()) {
            Object array = Array.newInstance(target.getComponentType(), list.size());
            for (int i = 0; i < list.size(); i++) {
                Array.set(array, i, convert(list.get(i), target.getComponentType()));
            }
            return array;
        }
        return value;
    }

    static boolean storable(Object value, Predicate<Class<?>> ownType) {
        if (value instanceof Collection<?> collection) {
            return collection.stream().allMatch(v -> storable(v, ownType));
        }
        if (value instanceof Map<?, ?> map) {
            return map.keySet().stream().allMatch(v -> storable(v, ownType))
                    && map.values().stream().allMatch(v -> storable(v, ownType));
        }
        if (value instanceof Object[] array) {
            for (Object element : array) {
                if (!storable(element, ownType)) {
                    return false;
                }
            }
            return savable(value.getClass(), ownType);
        }
        return value == null || savable(value.getClass(), ownType) && !(value.getClass() == Object.class);
    }

    /**
     * Ohne Konstruktor ohne Parameter wird der genommen, dessen Parameternamen am besten zu den gespeicherten
     * Feldern passen; fehlende Werte sind 0, {@code false} oder {@code null}. Danach werden alle Felder gesetzt.
     */
    @Override
    public Object restore(Map<String, Object> state) {
        Constructor<?> best = null;
        int bestScore = -1;
        for (Constructor<?> constructor : type.getDeclaredConstructors()) {
            int score = constructor.getParameterCount() == 0 ? Integer.MAX_VALUE : (int) java.util.Arrays
                    .stream(constructor.getParameters()).filter(p -> state.containsKey(p.getName())).count();
            if (score > bestScore) {
                best = constructor;
                bestScore = score;
            }
        }
        require(best != null, "kein Konstruktor zum Laden");
        Parameter[] parameters = best.getParameters();
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < args.length; i++) {
            Class<?> wanted = parameters[i].getType();
            args[i] = convert(state.get(parameters[i].getName()), wanted);
            if (args[i] == null && wanted.isPrimitive()) {
                args[i] = Array.get(Array.newInstance(wanted, 1), 0);
            }
        }
        try {
            best.setAccessible(true);
            Object instance = best.newInstance(args);
            if (!type.isRecord()) {
                apply(instance, state);
            }
            return instance;
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new IllegalStateException(type.getName()
                    + " laesst sich nicht laden; ein Konstruktor ohne Parameter hilft: " + e, e);
        }
    }
}
