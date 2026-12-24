package de.swfdtf.ui;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Erzeugt aus einer Record-Struktur ein validiertes Formular ({@code #1932}). Jede Änderung baut über den kanonischen
 * Konstruktor eine neue unveränderliche Kopie; lehnt er ab oder passt die Eingabe nicht zum Typ, bleibt der alte Wert
 * und der Fehler wird angezeigt.
 *
 * @param <T> Record-Typ
 */
public final class RecordSchemaFormBuilder<T extends Record> {

    private final VBox root = new VBox();
    private final TextWidget errorLabel = new TextWidget("");
    private final Map<String, UiNode> fields = new LinkedHashMap<>();
    private final Consumer<T> onChange;
    private final Class<T> type;
    private T value;

    /**
     * Baut das Formular.
     *
     * @param initial  Ausgangswert
     * @param onChange erhält jede neue Kopie
     */
    @SuppressWarnings("unchecked")
    public RecordSchemaFormBuilder(T initial, Consumer<T> onChange) {
        this.value = initial;
        this.type = (Class<T>) initial.getClass();
        this.onChange = onChange;
        root.setSpacing(6.0f);
        build(initial, "");
        errorLabel.setColorHex(ThemePalette.ERROR);
        root.addChild(errorLabel);
    }

    /**
     * Wurzelknoten.
     *
     * @return Formular
     */
    public UiNode root() {
        return root;
    }

    /**
     * Aktuelle Kopie.
     *
     * @return Wert
     */
    public T value() {
        return value;
    }

    /**
     * Letzter Fehler.
     *
     * @return Text oder leer
     */
    public String error() {
        return errorLabel.getText();
    }

    /**
     * Bedienelement eines Felds.
     *
     * @param path Feldpfad, verschachtelt mit Punkt
     * @return Widget oder {@code null}
     */
    public UiNode field(String path) {
        return fields.get(path);
    }

    private void build(Record record, String prefix) {
        for (RecordComponent c : record.getClass().getRecordComponents()) {
            String path = prefix + c.getName();
            UiLabel label = c.getAnnotation(UiLabel.class);
            String title = label != null ? label.value() : c.getName();
            Object current = read(record, c);
            Class<?> t = c.getType();
            if (t.isRecord() && current != null) {
                root.addChild(new TextWidget(title));
                build((Record) current, path + ".");
                continue;
            }
            UiNode widget = widget(c, path, title, current);
            if (widget == null) {
                root.addChild(new TextWidget(title + ": " + current));
                continue;
            }
            fields.put(path, widget);
            if (!(widget instanceof ToggleSwitch)) {
                root.addChild(new TextWidget(title));
            }
            root.addChild(widget);
        }
    }

    private UiNode widget(RecordComponent c, String path, String title, Object current) {
        Class<?> t = c.getType();
        if (t == boolean.class || t == Boolean.class) {
            ToggleSwitch toggle = new ToggleSwitch(title);
            toggle.setToggled(Boolean.TRUE.equals(current));
            toggle.setOnChanged(on -> set(path, on));
            return toggle;
        }
        if (t.isEnum()) {
            List<String> names = Arrays.stream(t.getEnumConstants()).map(e -> ((Enum<?>) e).name()).toList();
            SegmentedControl control = new SegmentedControl(names,
                    (index, name) -> set(path, t.getEnumConstants()[index]));
            control.setSelectedIndex(current == null ? 0 : ((Enum<?>) current).ordinal());
            return control;
        }
        boolean number = t == int.class || t == long.class || t == float.class || t == double.class
                || t == Integer.class || t == Long.class || t == Float.class || t == Double.class;
        UiRange range = c.getAnnotation(UiRange.class);
        if (number && range != null) {
            return new Slider(((Number) current).floatValue(), (float) range.min(), (float) range.max(),
                    v -> set(path, v));
        }
        if (number || t == String.class) {
            TextInput input = new TextInput(String.valueOf(current), null);
            input.setOnChanged(text -> set(path, text));
            return input;
        }
        return null;
    }

    /**
     * Schreibt einen Wert (Zahl, Text, Boolean oder Enum) typsicher in eine neue Kopie.
     *
     * @param path Feldpfad
     * @param raw  neuer Wert
     * @return {@code true} bei Erfolg
     */
    public boolean set(String path, Object raw) {
        try {
            T next = type.cast(copy(value, path.split("\\."), 0, raw));
            value = next;
            errorLabel.setText("");
            onChange.accept(next);
            return true;
        } catch (IllegalArgumentException ex) {
            errorLabel.setText(path + ": " + ex.getMessage());
            return false;
        }
    }

    private static Object read(Record record, RecordComponent c) {
        try {
            c.getAccessor().setAccessible(true);
            return c.getAccessor().invoke(record);
        } catch (IllegalAccessException | InvocationTargetException ex) {
            throw new IllegalStateException("Record-Zugriff auf " + c.getName(), ex);
        }
    }

    private static Object copy(Record record, String[] path, int depth, Object raw) {
        RecordComponent[] components = record.getClass().getRecordComponents();
        Object[] args = new Object[components.length];
        Class<?>[] types = new Class<?>[components.length];
        boolean found = false;
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            args[i] = read(record, components[i]);
            if (components[i].getName().equals(path[depth])) {
                found = true;
                args[i] = depth + 1 < path.length ? copy((Record) args[i], path, depth + 1, raw)
                        : convert(components[i], raw);
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Unbekanntes Feld " + path[depth]);
        }
        try {
            Constructor<?> constructor = record.getClass().getDeclaredConstructor(types);
            constructor.setAccessible(true);
            return constructor.newInstance(args);
        } catch (InvocationTargetException ex) {
            throw new IllegalArgumentException(ex.getCause().getMessage(), ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Record-Konstruktor", ex);
        }
    }

    private static Object convert(RecordComponent c, Object raw) {
        Class<?> t = c.getType();
        if (t == String.class) {
            return String.valueOf(raw);
        }
        if (t == boolean.class || t == Boolean.class) {
            if (raw instanceof Boolean b) {
                return b;
            }
            throw new IllegalArgumentException("Wahrheitswert erwartet");
        }
        if (t.isEnum()) {
            if (t.isInstance(raw)) {
                return raw;
            }
            throw new IllegalArgumentException("Unbekannte Auswahl " + raw);
        }
        double d;
        try {
            d = raw instanceof Number n ? n.doubleValue() : Double.parseDouble(String.valueOf(raw).strip());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Zahl erwartet", ex);
        }
        UiRange range = c.getAnnotation(UiRange.class);
        if (!Double.isFinite(d) || range != null && (d < range.min() || d > range.max())) {
            throw new IllegalArgumentException("Außerhalb des Bereichs: " + raw);
        }
        if (t == int.class || t == Integer.class) {
            if (Math.abs(d) > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Zahl zu groß");
            }
            return (int) Math.round(d);
        }
        if (t == long.class || t == Long.class) {
            return Math.round(d);
        }
        if (t == float.class || t == Float.class) {
            return (float) d;
        }
        if (t == double.class || t == Double.class) {
            return d;
        }
        throw new IllegalArgumentException("Nicht unterstützter Typ " + t.getSimpleName());
    }
}
