package de.swfdtf.web.keep;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Erzeugt zur Build-Zeit (JVM) das Schema des {@link JsonBinder} für die Keep-Klassen ({@code #5469}). */
public final class JsonSchema {

    private JsonSchema() {
    }

    /**
     * Beschreibt Felder und Konstruktor je Klasse.
     *
     * @param classes binäre Klassennamen
     * @return Schema
     * @throws ClassNotFoundException wenn eine Klasse fehlt
     * @throws IllegalStateException  wenn kein passender Konstruktor existiert
     */
    public static JsonObject of(Set<String> classes) throws ClassNotFoundException {
        JsonObject schema = new JsonObject();
        for (String name : classes) {
            Class<?> type = Class.forName(name, false, JsonSchema.class.getClassLoader());
            JsonObject entry = new JsonObject();
            if (type.isEnum()) {
                entry.addProperty("enum", true);
            } else {
                JsonObject fields = new JsonObject();
                List<Field> declared = new ArrayList<>();
                for (Field field : type.getDeclaredFields()) {
                    if ((field.getModifiers() & (Modifier.STATIC | Modifier.TRANSIENT)) == 0) {
                        declared.add(field);
                        fields.add(field.getName(), describe(field.getGenericType()));
                    }
                }
                entry.add("fields", fields);
                entry.add("ctor", constructor(type, declared));
            }
            schema.add(name, entry);
        }
        return schema;
    }

    /** Der längste Konstruktor, dessen Parameter den ersten Feldern entsprechen; bei Records alle. */
    private static JsonArray constructor(Class<?> type, List<Field> fields) {
        int best = -1;
        for (Constructor<?> constructor : type.getDeclaredConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            boolean matches = parameters.length <= fields.size();
            for (int i = 0; matches && i < parameters.length; i++) {
                matches = parameters[i] == fields.get(i).getType();
            }
            if (matches && (type.isRecord() ? parameters.length == fields.size()
                    : best < 0 || parameters.length < best)) {
                best = parameters.length;
            }
        }
        if (best < 0) {
            throw new IllegalStateException("Kein passender Konstruktor: " + type.getName());
        }
        JsonArray names = new JsonArray();
        fields.subList(0, best).forEach(field -> names.add(field.getName()));
        return names;
    }

    private static JsonElement describe(Type type) {
        if (type == byte[].class) {
            return new JsonPrimitive("byte[]");
        }
        if (type instanceof Class<?> c && c.isArray()) {
            return array(c.getComponentType());
        }
        if (type instanceof GenericArrayType a) {
            return array(a.getGenericComponentType());
        }
        if (type instanceof ParameterizedType parameterized) {
            JsonObject result = new JsonObject();
            result.addProperty("c", ((Class<?>) parameterized.getRawType()).getName());
            JsonArray arguments = new JsonArray();
            for (Type argument : parameterized.getActualTypeArguments()) {
                arguments.add(describe(argument));
            }
            result.add("a", arguments);
            return result;
        }
        if (type instanceof WildcardType wildcard) {
            return describe(wildcard.getUpperBounds()[0]);
        }
        return new JsonPrimitive(type instanceof Class<?> c ? c.getName() : "java.lang.Object");
    }

    private static JsonObject array(Type component) {
        JsonObject result = new JsonObject();
        result.add("array", describe(component));
        return result;
    }
}
