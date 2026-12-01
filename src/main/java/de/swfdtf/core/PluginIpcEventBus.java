package de.swfdtf.core;

import de.swfdtf.core.api.PluginEventBus;
import de.swfdtf.core.api.PluginEventListener;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Core-vermittelter IPC-Ereignisbus zwischen Plugins in getrennten {@code ModuleLayer}s ({@code #2848}).
 *
 * <p>Ablauf: {@link #publish(Record)} kodiert das Ereignis in einen neutralen Wertbaum ({@link #encode(Object)}:
 * {@code Map}/{@code List}/{@code String}/Wrapper, keine Plugin-Klassen) und rekonstruiert es für jeden
 * registrierten Empfänger mit dessen eigener Record-Klasse ({@link #decode(Object, Class, Type)}). Thema ist der
 * einfache Record-Name. Fehler einzelner Empfänger werden protokolliert und unterbrechen die Zustellung an die
 * übrigen nicht. Die Zustellung erfolgt synchron im Thread des Senders.</p>
 *
 * <p>Voraussetzung für Plugins: Listener-Klasse und Ereignis-Record sind öffentlich und liegen in einem dem Host
 * exportierten Paket (der {@link PluginModuleLayerLoader} exportiert das Einstiegspaket).</p>
 */
public final class PluginIpcEventBus implements PluginEventBus {

    private static final String LOG_CATEGORY = "PluginIpc";
    private static final String TYPE_KEY = "@type";

    private record Registration(Object target, Method method, Class<? extends Record> eventType, String topic) {
    }

    private final EngineLogger logger;
    private final List<Registration> registrations = new CopyOnWriteArrayList<>();

    /**
     * Erzeugt einen Bus.
     *
     * @param logger Log für Zustellfehler
     */
    public PluginIpcEventBus(EngineLogger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public int subscribe(Object listener) {
        Objects.requireNonNull(listener, "listener");
        List<Registration> found = new ArrayList<>();
        for (Method method : listener.getClass().getMethods()) {
            if (!method.isAnnotationPresent(PluginEventListener.class)) {
                continue;
            }
            Class<?>[] params = method.getParameterTypes();
            if (params.length != 1 || !params[0].isRecord() || Modifier.isStatic(method.getModifiers())) {
                throw new IllegalArgumentException("@PluginEventListener erfordert eine Instanzmethode mit genau "
                        + "einem Record-Parameter: " + method);
            }
            @SuppressWarnings("unchecked")
            Class<? extends Record> eventType = (Class<? extends Record>) params[0];
            found.add(new Registration(listener, method, eventType, eventType.getSimpleName()));
        }
        registrations.addAll(found);
        return found.size();
    }

    @Override
    public int unsubscribe(Object listener) {
        List<Registration> remove = registrations.stream().filter(r -> r.target() == listener).toList();
        registrations.removeAll(remove);
        return remove.size();
    }

    @Override
    public int publish(Record event) {
        Objects.requireNonNull(event, "event");
        String topic = event.getClass().getSimpleName();
        Object wire = encode(event);
        Map<Class<?>, Object> decoded = new IdentityHashMap<>();
        int delivered = 0;
        for (Registration registration : registrations) {
            if (!registration.topic().equals(topic)) {
                continue;
            }
            try {
                Object local = decoded.computeIfAbsent(registration.eventType(),
                        type -> decode(wire, type, type));
                registration.method().invoke(registration.target(), local);
                delivered++;
            } catch (InvocationTargetException ex) {
                logger.warn(LOG_CATEGORY, "Listener " + registration.method() + " für '" + topic
                        + "' fehlgeschlagen: " + ex.getCause());
            } catch (ReflectiveOperationException | RuntimeException ex) {
                logger.warn(LOG_CATEGORY, "Zustellung von '" + topic + "' an " + registration.method()
                        + " nicht möglich: " + ex);
            }
        }
        return delivered;
    }

    /**
     * Anzahl registrierter Listener-Methoden.
     *
     * @return Anzahl
     */
    public int listenerCount() {
        return registrations.size();
    }

    /**
     * Kodiert einen Wert in den neutralen Wertbaum: Records → {@code Map} (Komponentenname → Wert, plus
     * {@code @type} = einfacher Name), Enums → Name, Listen → {@code List}, Wrapper und {@code String}
     * unverändert.
     *
     * @param value zu kodierender Wert
     * @return Wertbaum aus ausschließlich {@code java.lang}/{@code java.util}-Typen
     * @throws IllegalArgumentException bei nicht serialisierbaren Typen
     */
    public static Object encode(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Character
                || value instanceof Byte || value instanceof Short || value instanceof Integer
                || value instanceof Long || value instanceof Float || value instanceof Double) {
            return value;
        }
        if (value instanceof Enum<?> e) {
            return e.name();
        }
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            for (Object element : list) {
                out.add(encode(element));
            }
            return Collections.unmodifiableList(out);
        }
        if (value instanceof Record record) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put(TYPE_KEY, record.getClass().getSimpleName());
            for (RecordComponent component : record.getClass().getRecordComponents()) {
                try {
                    out.put(component.getName(), encode(component.getAccessor().invoke(record)));
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalArgumentException("Komponente nicht lesbar: " + component, ex);
                }
            }
            return Collections.unmodifiableMap(out);
        }
        throw new IllegalArgumentException("Nicht serialisierbarer Ereignis-Typ: " + value.getClass().getName());
    }

    /**
     * Rekonstruiert einen Wert aus dem Wertbaum im Zieltyp des Empfängers.
     *
     * @param wire        Wertbaum aus {@link #encode(Object)}
     * @param target      Zielklasse
     * @param genericType generischer Zieltyp (für Listen-Elemente)
     * @return rekonstruierter Wert
     * @throws IllegalArgumentException wenn Wertbaum und Zieltyp nicht zusammenpassen
     */
    public static Object decode(Object wire, Class<?> target, Type genericType) {
        if (wire == null) {
            if (target.isPrimitive()) {
                throw new IllegalArgumentException("null für primitiven Typ " + target);
            }
            return null;
        }
        if (target.isRecord()) {
            if (!(wire instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("Record erwartet für " + target.getName());
            }
            RecordComponent[] components = target.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = decode(map.get(components[i].getName()), types[i], components[i].getGenericType());
            }
            try {
                Constructor<?> constructor = target.getDeclaredConstructor(types);
                return constructor.newInstance(args);
            } catch (InvocationTargetException ex) {
                throw new IllegalArgumentException("Record-Konstruktor lehnt Ereignis ab: " + ex.getCause(), ex);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalArgumentException("Record nicht konstruierbar: " + target.getName(), ex);
            }
        }
        if (target.isEnum()) {
            return enumValue(target, wire.toString());
        }
        if (List.class.isAssignableFrom(target)) {
            Type elementType = genericType instanceof ParameterizedType p ? p.getActualTypeArguments()[0]
                    : Object.class;
            Class<?> elementClass = rawClass(elementType);
            List<Object> out = new ArrayList<>();
            for (Object element : (List<?>) wire) {
                out.add(decode(element, elementClass, elementType));
            }
            return List.copyOf(out);
        }
        return decodeScalar(wire, target);
    }

    private static Object decodeScalar(Object wire, Class<?> target) {
        if (target == int.class || target == Integer.class) {
            return ((Number) wire).intValue();
        } else if (target == long.class || target == Long.class) {
            return ((Number) wire).longValue();
        } else if (target == double.class || target == Double.class) {
            return ((Number) wire).doubleValue();
        } else if (target == float.class || target == Float.class) {
            return ((Number) wire).floatValue();
        } else if (target == short.class || target == Short.class) {
            return ((Number) wire).shortValue();
        } else if (target == byte.class || target == Byte.class) {
            return ((Number) wire).byteValue();
        } else if (target == boolean.class || target == Boolean.class) {
            return (Boolean) wire;
        } else if (target == char.class || target == Character.class) {
            return (Character) wire;
        } else if (target == String.class || target == Object.class) {
            return wire;
        }
        throw new IllegalArgumentException("Nicht unterstützter Zieltyp: " + target.getName());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumValue(Class<?> type, String name) {
        return Enum.valueOf((Class) type, name);
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> c) {
            return c;
        }
        if (type instanceof ParameterizedType p) {
            return (Class<?>) p.getRawType();
        }
        return Object.class;
    }
}
