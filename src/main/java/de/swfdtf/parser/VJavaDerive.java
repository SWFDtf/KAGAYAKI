package de.swfdtf.parser;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.EnumDecl;
import de.swfdtf.parser.VJavaCoreAst.FieldDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.NullableTypeRef;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.TupleTypeRef;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;
import de.swfdtf.parser.VJavaCoreAst.VariantDecl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Elaboriert {@code @derive(Eq, Hash, Json, Debug)} an Records und Enums aus dem AST ({@code #1116}), ohne
 * Java-Reflexion: Aus den Felddeklarationen entsteht je Typ eine {@link Trait}-Implementierung. Unterstützte
 * Feldtypen für JSON: {@code Int}, {@code Float}, {@code Bool}, {@code String}, {@code Unit}, {@code List},
 * Tupel, {@code T?}, Typparameter und weitere {@code Json}-abgeleitete Typen desselben Moduls.
 */
public final class VJavaDerive {

    /** Erlaubte Trait-Namen. */
    public static final Set<String> TRAITS = Set.of("Eq", "Hash", "Json", "Debug");

    private VJavaDerive() {
    }

    private interface Codec {
        JsonElement encode(Object value);

        Object decode(JsonElement json);
    }

    private static Codec codec(java.util.function.Function<Object, JsonElement> enc,
                               java.util.function.Function<JsonElement, Object> dec) {
        return new Codec() {
            @Override
            public JsonElement encode(Object value) {
                return enc.apply(value);
            }

            @Override
            public Object decode(JsonElement json) {
                return dec.apply(json);
            }
        };
    }

    /** Abgeleitete Implementierung eines Typs. */
    public static final class Trait {
        private final String type;
        private final Set<String> traits;
        private Codec codec;

        private Trait(String type, Set<String> traits) {
            this.type = type;
            this.traits = traits;
        }

        /**
         * Strukturelle Gleichheit ({@code Eq}).
         *
         * @param a erster Wert
         * @param b zweiter Wert
         * @return {@code true} bei Gleichheit
         */
        public boolean eq(Object a, Object b) {
            require("Eq");
            return a.equals(b);
        }

        /**
         * Zu {@link #eq} passender Hashwert ({@code Hash}).
         *
         * @param value Wert
         * @return Hash
         */
        public int hash(Object value) {
            require("Hash");
            return value.hashCode();
        }

        /**
         * Lesbare Darstellung ({@code Debug}).
         *
         * @param value Wert
         * @return Text
         */
        public String debug(Object value) {
            require("Debug");
            return String.valueOf(value);
        }

        /**
         * Serialisiert einen Wert ({@code Json}).
         *
         * @param value Wert
         * @return JSON-Text
         */
        public String toJson(Object value) {
            require("Json");
            return codec.encode(value).toString();
        }

        /**
         * Deserialisiert einen Wert ({@code Json}).
         *
         * @param json JSON-Text
         * @return Wert
         */
        public Object fromJson(String json) {
            require("Json");
            return codec.decode(JsonParser.parseString(json));
        }

        private void require(String trait) {
            if (!traits.contains(trait)) {
                throw new UnsupportedOperationException(type + " leitet " + trait + " nicht ab");
            }
        }
    }

    /**
     * Erzeugt die Implementierungen aller annotierten Typen eines Moduls.
     *
     * @param unit Moduleinheit
     * @return Typname → Implementierung
     * @throws IllegalArgumentException bei nicht serialisierbaren Feldtypen in einem {@code Json}-Typ
     */
    public static Map<String, Trait> elaborate(ModuleUnit unit) {
        Map<String, Decl> types = new HashMap<>();
        Map<String, Trait> out = new LinkedHashMap<>();
        for (Decl d : unit.decls()) {
            if (d instanceof RecordDecl r && !r.derives().isEmpty()) {
                types.put(r.name(), r);
                out.put(r.name(), new Trait(r.name(), Set.copyOf(r.derives())));
            } else if (d instanceof EnumDecl e && !e.derives().isEmpty()) {
                types.put(e.name(), e);
                out.put(e.name(), new Trait(e.name(), Set.copyOf(e.derives())));
            }
        }
        for (Map.Entry<String, Trait> t : out.entrySet()) {
            if (t.getValue().traits.contains("Json")) {
                Decl d = types.get(t.getKey());
                List<String> params = d instanceof RecordDecl r ? r.typeParams() : ((EnumDecl) d).typeParams();
                if (!params.isEmpty()) {
                    throw new IllegalArgumentException("@derive(Json) braucht einen Typ ohne Typparameter: "
                            + t.getKey());
                }
                t.getValue().codec = adt(unit.name(), d, Map.of(), types, out, new HashMap<>());
            }
        }
        return out;
    }

    private static Codec adt(String module, Decl decl, Map<String, Codec> bound, Map<String, Decl> types,
                             Map<String, Trait> traits, Map<String, Codec> building) {
        String name = decl instanceof RecordDecl r ? r.name() : ((EnumDecl) decl).name();
        if (!traits.get(name).traits.contains("Json")) {
            throw new IllegalArgumentException(name + " braucht @derive(Json)");
        }
        String key = name + bound.values();
        Codec known = building.get(key);
        if (known != null) {
            return known;
        }
        Map<String, Codec> variants = new LinkedHashMap<>();
        boolean isEnum = decl instanceof EnumDecl;
        Codec result = codec(value -> {
            String ctor = ((VJavaAdtValue) value).ctorName();
            JsonElement fields = variants.get(ctor).encode(value);
            if (!isEnum) {
                return fields;
            }
            JsonObject o = new JsonObject();
            o.add(ctor, fields);
            return o;
        }, json -> {
            if (!isEnum) {
                return variants.get(name).decode(json);
            }
            var e = json.getAsJsonObject().entrySet().iterator().next();
            return variants.get(e.getKey()).decode(e.getValue());
        });
        building.put(key, result);
        if (decl instanceof RecordDecl r) {
            VJavaAdtValue.Kind kind = r.kind() == VJavaCoreAst.RecordKind.STRUCT ? VJavaAdtValue.Kind.STRUCT
                    : VJavaAdtValue.Kind.RECORD;
            variants.put(name, ctor(kind, module, name, name, r.fields(), bound, types, traits, building));
        } else {
            for (VariantDecl v : ((EnumDecl) decl).variants()) {
                variants.put(v.name(), ctor(VJavaAdtValue.Kind.ENUM_VARIANT, module, name, v.name(), v.fields(),
                        bound, types, traits, building));
            }
        }
        return result;
    }

    private static Codec ctor(VJavaAdtValue.Kind kind, String module, String type, String ctor,
                              List<FieldDecl> fields, Map<String, Codec> bound, Map<String, Decl> types,
                              Map<String, Trait> traits, Map<String, Codec> building) {
        List<String> names = fields.stream().map(FieldDecl::name)
                .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
        List<Codec> codecs = fields.stream().map(f -> of(module, f.type(), bound, types, traits, building))
                .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
        VJavaAdtValue.Descriptor descriptor = new VJavaAdtValue.Descriptor(kind, module + "." + type, ctor, names);
        return codec(value -> {
            JsonObject o = new JsonObject();
            for (int i = 0; i < names.size(); i++) {
                o.add(names.get(i), codecs.get(i).encode(((VJavaAdtValue) value).get(i)));
            }
            return o;
        }, json -> {
            Object[] values = new Object[names.size()];
            for (int i = 0; i < values.length; i++) {
                JsonElement e = json.getAsJsonObject().get(names.get(i));
                if (e == null) {
                    throw new IllegalArgumentException("Feld fehlt: " + names.get(i));
                }
                values[i] = codecs.get(i).decode(e);
            }
            return new VJavaAdtValue(descriptor, values);
        });
    }

    private static Codec of(String module, TypeRef ref, Map<String, Codec> bound, Map<String, Decl> types,
                            Map<String, Trait> traits, Map<String, Codec> building) {
        if (ref instanceof NullableTypeRef n) {
            Codec inner = of(module, n.inner(), bound, types, traits, building);
            return codec(v -> v == null ? JsonNull.INSTANCE : inner.encode(v),
                    j -> j.isJsonNull() ? null : inner.decode(j));
        }
        if (ref instanceof TupleTypeRef t) {
            List<Codec> items = t.items().stream().map(i -> of(module, i, bound, types, traits, building))
                    .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
            return codec(v -> {
                JsonArray a = new JsonArray();
                List<Object> values = ((VJavaCoreInterpreter.TupleValue) v).items();
                for (int i = 0; i < items.size(); i++) {
                    a.add(items.get(i).encode(values.get(i)));
                }
                return a;
            }, j -> {
                List<Object> values = new ArrayList<>();
                for (int i = 0; i < items.size(); i++) {
                    values.add(items.get(i).decode(j.getAsJsonArray().get(i)));
                }
                return new VJavaCoreInterpreter.TupleValue(Collections.unmodifiableList(values));
            });
        }
        if (!(ref instanceof NamedTypeRef n)) {
            throw new IllegalArgumentException("Feldtyp ist nicht serialisierbar: " + ref);
        }
        switch (n.name()) {
            case "Int":
                return codec(v -> new JsonPrimitive((Long) v), j -> j.getAsBigDecimal().longValueExact());
            case "Float":
                return codec(v -> Double.isFinite((Double) v) ? new JsonPrimitive((Double) v)
                        : new JsonPrimitive(v.toString()), j -> Double.parseDouble(j.getAsString()));
            case "Bool":
                return codec(v -> new JsonPrimitive((Boolean) v), JsonElement::getAsBoolean);
            case "String":
                return codec(v -> new JsonPrimitive((String) v), JsonElement::getAsString);
            case "Unit":
                return codec(v -> JsonNull.INSTANCE, j -> VJavaCoreInterpreter.UNIT);
            case "List":
                Codec item = of(module, n.args().get(0), bound, types, traits, building);
                return codec(v -> {
                    JsonArray a = new JsonArray();
                    for (Object x : (List<?>) v) {
                        a.add(item.encode(x));
                    }
                    return a;
                }, j -> {
                    List<Object> values = new ArrayList<>();
                    for (JsonElement e : j.getAsJsonArray()) {
                        values.add(item.decode(e));
                    }
                    return Collections.unmodifiableList(values);
                });
            default:
                Decl d = types.get(n.name());
                if (d == null) {
                    throw new IllegalArgumentException("Feldtyp ohne @derive(Json): " + n.name());
                }
                return adt(module, d, Map.of(), types, traits, building);
        }
    }
}
