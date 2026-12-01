package de.swfdtf.ecs;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Value-Struct-Layout für Java-Records zur direkten Off-Heap-Speicherung ({@code #3432}).
 *
 * <p>Bildet einen Record nach den Regeln von {@code MemoryLayout.structLayout(...)} mit expliziten
 * Padding-Layouts (C-ABI) ab: jedes Feld liegt auf einem Vielfachen seiner natürlichen Ausrichtung, die
 * Struct-Ausrichtung ist das Maximum der Feldausrichtungen und die Struct-Größe wird auf diese aufgerundet
 * (Array-Stride = {@link #byteSize()}). Unterstützt alle acht primitiven Typen ({@code boolean} als 1 Byte),
 * primitive Vektoren fester Länge ({@link StructArray}) und verschachtelte Records als eingebettete Structs.</p>
 *
 * <p>{@code java.lang.foreign} ist in Java 21 noch Preview; das Layout arbeitet deshalb auf direkten
 * {@link ByteBuffer}s in nativer Byte-Order (Umstellung auf {@code MemorySegment}/{@code VarHandle} ab Java 22 ohne
 * Layout-Änderung möglich). Feldzugriffe ohne Boxing erfolgen über {@link #offsetOf(String)} und absolute
 * Puffer-Zugriffe; {@link #write}/{@link #read} konvertieren ganze Records per Reflection.</p>
 *
 * @param <R> Record-Typ
 */
public final class ValueStructLayout<R extends Record> {

    /**
     * Feldart.
     */
    public enum Kind {
        /** {@code boolean} (1 Byte, 0/1). */
        BOOLEAN(1),
        /** {@code byte}. */
        BYTE(1),
        /** {@code char}. */
        CHAR(2),
        /** {@code short}. */
        SHORT(2),
        /** {@code int}. */
        INT(4),
        /** {@code float}. */
        FLOAT(4),
        /** {@code long}. */
        LONG(8),
        /** {@code double}. */
        DOUBLE(8),
        /** Verschachtelter Struct. */
        STRUCT(0);

        private final int primitiveSize;

        Kind(int primitiveSize) {
            this.primitiveSize = primitiveSize;
        }

        /**
         * Liefert die Größe eines Elements (0 für {@link #STRUCT}).
         *
         * @return Bytes
         */
        public int primitiveSize() {
            return primitiveSize;
        }
    }

    /**
     * Feld des Layouts.
     *
     * @param name          Komponentenname
     * @param kind          Feldart (bei Vektoren: Elementart)
     * @param offset        Byte-Offset relativ zum Struct-Anfang
     * @param byteSize      Größe in Bytes
     * @param byteAlignment Ausrichtung in Bytes
     * @param length        Elementanzahl ({@code 0} = Skalar bzw. Struct, sonst Vektorlänge)
     * @param struct        Layout des verschachtelten Structs oder {@code null}
     */
    public record Field(String name, Kind kind, int offset, int byteSize, int byteAlignment, int length,
                        ValueStructLayout<?> struct) {
    }

    private final Class<R> carrier;
    private final List<Field> fields;
    private final Method[] accessors;
    private final Constructor<R> constructor;
    private final int byteSize;
    private final int byteAlignment;

    private ValueStructLayout(Class<R> carrier) {
        this.carrier = carrier;
        RecordComponent[] components = carrier.getRecordComponents();
        List<Field> built = new ArrayList<>();
        accessors = new Method[components.length];
        Class<?>[] parameterTypes = new Class<?>[components.length];
        int offset = 0;
        int alignment = 1;
        for (int i = 0; i < components.length; i++) {
            RecordComponent component = components[i];
            Field field = describe(component, offset);
            built.add(field);
            offset = field.offset() + field.byteSize();
            alignment = Math.max(alignment, field.byteAlignment());
            accessors[i] = component.getAccessor();
            accessors[i].setAccessible(true);
            parameterTypes[i] = component.getType();
        }
        this.fields = List.copyOf(built);
        this.byteAlignment = alignment;
        this.byteSize = Math.max(alignment, align(offset, alignment));
        try {
            this.constructor = carrier.getDeclaredConstructor(parameterTypes);
            this.constructor.setAccessible(true);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("no canonical constructor: " + carrier.getName(), e);
        }
    }

    /**
     * Erzeugt das Layout eines Records.
     *
     * @param carrier Record-Klasse
     * @param <R>     Record-Typ
     * @return Layout
     * @throws IllegalArgumentException bei nicht unterstützten Komponententypen oder fehlender {@link StructArray}
     */
    public static <R extends Record> ValueStructLayout<R> of(Class<R> carrier) {
        Objects.requireNonNull(carrier, "carrier must not be null");
        if (!carrier.isRecord()) {
            throw new IllegalArgumentException("not a record: " + carrier.getName());
        }
        return new ValueStructLayout<>(carrier);
    }

    private static Field describe(RecordComponent component, int offset) {
        Class<?> type = component.getType();
        String name = component.getName();
        if (type.isRecord()) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            ValueStructLayout<?> nested = new ValueStructLayout(type);
            int at = align(offset, nested.byteAlignment);
            return new Field(name, Kind.STRUCT, at, nested.byteSize, nested.byteAlignment, 0, nested);
        }
        if (type.isArray()) {
            Kind element = kindOf(type.getComponentType(), name);
            StructArray length = component.getAnnotation(StructArray.class);
            if (length == null || length.value() < 1) {
                throw new IllegalArgumentException("array component " + name + " needs @StructArray(length >= 1)");
            }
            int size = element.primitiveSize();
            int at = align(offset, size);
            return new Field(name, element, at, size * length.value(), size, length.value(), null);
        }
        Kind kind = kindOf(type, name);
        int size = kind.primitiveSize();
        return new Field(name, kind, align(offset, size), size, size, 0, null);
    }

    private static Kind kindOf(Class<?> type, String name) {
        if (type == boolean.class) {
            return Kind.BOOLEAN;
        } else if (type == byte.class) {
            return Kind.BYTE;
        } else if (type == char.class) {
            return Kind.CHAR;
        } else if (type == short.class) {
            return Kind.SHORT;
        } else if (type == int.class) {
            return Kind.INT;
        } else if (type == float.class) {
            return Kind.FLOAT;
        } else if (type == long.class) {
            return Kind.LONG;
        } else if (type == double.class) {
            return Kind.DOUBLE;
        }
        throw new IllegalArgumentException("unsupported component type " + type.getName() + " for " + name);
    }

    private static int align(int value, int alignment) {
        return (value + alignment - 1) / alignment * alignment;
    }

    /**
     * Liefert die Record-Klasse.
     *
     * @return Record-Klasse
     */
    public Class<R> carrier() {
        return carrier;
    }

    /**
     * Liefert die Felder in Deklarationsreihenfolge.
     *
     * @return unveränderliche Feldliste
     */
    public List<Field> fields() {
        return fields;
    }

    /**
     * Liefert die Struct-Größe inklusive Tail-Padding (= Array-Stride).
     *
     * @return Bytes
     */
    public int byteSize() {
        return byteSize;
    }

    /**
     * Liefert die Struct-Ausrichtung (Maximum der Feldausrichtungen).
     *
     * @return Bytes
     */
    public int byteAlignment() {
        return byteAlignment;
    }

    /**
     * Liefert den Byte-Offset eines (verschachtelten) Felds, z. B. {@code "transform.position"}.
     *
     * @param path durch Punkte getrennter Feldpfad
     * @return Offset relativ zum Struct-Anfang
     * @throws IllegalArgumentException bei unbekanntem Pfad
     */
    public int offsetOf(String path) {
        ValueStructLayout<?> layout = this;
        int offset = 0;
        for (String part : path.split("\\.")) {
            Field field = layout == null ? null : layout.field(part);
            if (field == null) {
                throw new IllegalArgumentException("unknown field path " + path + " in " + carrier.getName());
            }
            offset += field.offset();
            layout = field.struct();
        }
        return offset;
    }

    /**
     * Sucht ein direktes Feld per Name.
     *
     * @param name Feldname
     * @return Feld oder {@code null}
     */
    public Field field(String name) {
        for (Field field : fields) {
            if (field.name().equals(name)) {
                return field;
            }
        }
        return null;
    }

    /**
     * Allokiert einen Off-Heap-Puffer (native Byte-Order) für {@code count} Structs, dessen Basis auf
     * {@link #byteAlignment()} ausgerichtet ist.
     *
     * @param count Anzahl Structs
     * @return direkter Puffer der Größe {@code count * byteSize()}
     * @throws IllegalArgumentException wenn {@code count < 1}
     */
    public ByteBuffer allocate(int count) {
        if (count < 1) {
            throw new IllegalArgumentException("count must be >= 1");
        }
        int bytes = Math.multiplyExact(count, byteSize);
        ByteBuffer raw = ByteBuffer.allocateDirect(bytes + byteAlignment);
        int shift = (byteAlignment - raw.alignmentOffset(0, byteAlignment)) % byteAlignment;
        return raw.slice(shift, bytes).order(ByteOrder.nativeOrder());
    }

    /**
     * Schreibt einen Record an {@code offset} in {@code buffer}.
     *
     * @param buffer Zielpuffer
     * @param offset Struct-Anfang (muss auf {@link #byteAlignment()} ausgerichtet sein)
     * @param value  Record
     * @throws IllegalArgumentException bei falscher Ausrichtung, zu kleinem Puffer oder falscher Vektorlänge
     */
    public void write(ByteBuffer buffer, int offset, R value) {
        checkTarget(buffer, offset);
        writeStruct(this, buffer, offset, value);
    }

    /**
     * Liest einen Record ab {@code offset} aus {@code buffer}.
     *
     * @param buffer Quellpuffer
     * @param offset Struct-Anfang (muss auf {@link #byteAlignment()} ausgerichtet sein)
     * @return Record
     * @throws IllegalArgumentException bei falscher Ausrichtung oder zu kleinem Puffer
     */
    public R read(ByteBuffer buffer, int offset) {
        checkTarget(buffer, offset);
        return readStruct(this, buffer, offset);
    }

    private void checkTarget(ByteBuffer buffer, int offset) {
        if (offset < 0 || offset + byteSize > buffer.capacity()) {
            throw new IllegalArgumentException("struct at " + offset + " exceeds buffer capacity "
                    + buffer.capacity());
        }
        if (buffer.alignmentOffset(offset, byteAlignment) != 0) {
            throw new IllegalArgumentException("offset " + offset + " not aligned to " + byteAlignment + " bytes");
        }
    }

    private static <T extends Record> void writeStruct(ValueStructLayout<T> layout, ByteBuffer buffer, int base,
                                                       Object value) {
        for (int i = 0; i < layout.fields.size(); i++) {
            Field field = layout.fields.get(i);
            Object component = invoke(layout.accessors[i], value);
            int at = base + field.offset();
            if (field.kind() == Kind.STRUCT) {
                writeStruct(field.struct(), buffer, at, component);
            } else if (field.length() > 0) {
                if (Array.getLength(component) != field.length()) {
                    throw new IllegalArgumentException("vector " + field.name() + " must have length "
                            + field.length());
                }
                for (int e = 0; e < field.length(); e++) {
                    putScalar(buffer, at + e * field.kind().primitiveSize(), field.kind(), Array.get(component, e));
                }
            } else {
                putScalar(buffer, at, field.kind(), component);
            }
        }
    }

    private static <T extends Record> T readStruct(ValueStructLayout<T> layout, ByteBuffer buffer, int base) {
        Object[] args = new Object[layout.fields.size()];
        for (int i = 0; i < args.length; i++) {
            Field field = layout.fields.get(i);
            int at = base + field.offset();
            if (field.kind() == Kind.STRUCT) {
                args[i] = readStruct(field.struct(), buffer, at);
            } else if (field.length() > 0) {
                Object array = Array.newInstance(layout.accessors[i].getReturnType().getComponentType(),
                        field.length());
                for (int e = 0; e < field.length(); e++) {
                    Array.set(array, e, getScalar(buffer, at + e * field.kind().primitiveSize(), field.kind()));
                }
                args[i] = array;
            } else {
                args[i] = getScalar(buffer, at, field.kind());
            }
        }
        try {
            return layout.constructor.newInstance(args);
        } catch (InstantiationException | IllegalAccessException e) {
            throw new IllegalStateException("cannot instantiate " + layout.carrier.getName(), e);
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException("constructor of " + layout.carrier.getName() + " rejected values",
                    e.getCause());
        }
    }

    private static void putScalar(ByteBuffer buffer, int at, Kind kind, Object value) {
        switch (kind) {
            case BOOLEAN -> buffer.put(at, (byte) ((Boolean) value ? 1 : 0));
            case BYTE -> buffer.put(at, (Byte) value);
            case CHAR -> buffer.putChar(at, (Character) value);
            case SHORT -> buffer.putShort(at, (Short) value);
            case INT -> buffer.putInt(at, (Integer) value);
            case FLOAT -> buffer.putFloat(at, (Float) value);
            case LONG -> buffer.putLong(at, (Long) value);
            case DOUBLE -> buffer.putDouble(at, (Double) value);
            default -> throw new IllegalStateException("not a scalar: " + kind);
        }
    }

    private static Object getScalar(ByteBuffer buffer, int at, Kind kind) {
        return switch (kind) {
            case BOOLEAN -> buffer.get(at) != 0;
            case BYTE -> buffer.get(at);
            case CHAR -> buffer.getChar(at);
            case SHORT -> buffer.getShort(at);
            case INT -> buffer.getInt(at);
            case FLOAT -> buffer.getFloat(at);
            case LONG -> buffer.getLong(at);
            case DOUBLE -> buffer.getDouble(at);
            default -> throw new IllegalStateException("not a scalar: " + kind);
        };
    }

    private static Object invoke(Method accessor, Object target) {
        try {
            return accessor.invoke(target);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("cannot read component " + accessor.getName(), e);
        }
    }
}
