package de.swfdtf.web;

import de.swfdtf.parser.GameCode;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Werte mit eigenen Java-Objekten als Text, ohne Reflexion: Grundtypen, Listen, Mengen, Abbildungen, Felder sowie
 * Objekte und Aufzählungen des Projekts. Jeder Wert beginnt mit seiner Art; Texte tragen ihre Länge.
 */
public final class WebValueCodec {

    private final GameCode code;
    private final String text;
    private int at;

    private WebValueCodec(GameCode code, String text) {
        this.code = code;
        this.text = text;
    }

    /**
     * Schreibt einen Wert.
     *
     * @param code  Projektklassen
     * @param value Wert
     * @return Text
     * @throws IllegalStateException bei nicht speicherbaren oder sich selbst enthaltenden Werten
     */
    public static String encode(GameCode code, Object value) {
        StringBuilder out = new StringBuilder();
        write(code, value, out, 0);
        return out.toString();
    }

    /**
     * Liest einen Wert.
     *
     * @param code Projektklassen
     * @param text Text aus {@link #encode}
     * @return Wert
     */
    public static Object decode(GameCode code, String text) {
        return new WebValueCodec(code, text).read();
    }

    private static void write(GameCode code, Object value, StringBuilder out, int depth) {
        if (depth > 64) {
            throw new IllegalStateException("Werte sind zu tief oder verweisen auf sich selbst");
        }
        if (value == null) {
            out.append('n');
        } else if (value instanceof Boolean b) {
            out.append(b ? 'T' : 'F');
        } else if (value instanceof Character c) {
            out.append('c').append((int) c.charValue()).append(';');
        } else if (value instanceof String s) {
            out.append('s');
            string(out, s);
        } else if (value instanceof Number n) {
            out.append(kind(n)).append(n).append(';');
        } else if (value instanceof List<?> list) {
            items(code, 'L', list, out, depth);
        } else if (value instanceof Set<?> set) {
            items(code, 'S', set, out, depth);
        } else if (value instanceof Map<?, ?> map) {
            out.append('M').append(map.size()).append(';');
            map.forEach((key, item) -> {
                write(code, key, out, depth + 1);
                write(code, item, out, depth + 1);
            });
        } else if (value instanceof Object[] array) {
            items(code, 'L', java.util.Arrays.asList(array), out, depth);
        } else if (value instanceof int[] array) {
            items(code, 'L', java.util.Arrays.stream(array).boxed().toList(), out, depth);
        } else if (value instanceof double[] array) {
            items(code, 'L', java.util.Arrays.stream(array).boxed().toList(), out, depth);
        } else if (value instanceof long[] array) {
            items(code, 'L', java.util.Arrays.stream(array).boxed().toList(), out, depth);
        } else if (value instanceof boolean[] array) {
            List<Boolean> items = new ArrayList<>(array.length);
            for (boolean item : array) {
                items.add(item);
            }
            items(code, 'L', items, out, depth);
        } else if (value instanceof Enum<?> constant) {
            out.append('E');
            string(out, name(code, constant.getDeclaringClass()));
            string(out, constant.name());
        } else {
            String type = name(code, value.getClass());
            Map<String, Object> state = code.saveState(value);
            out.append('P');
            string(out, type);
            out.append(state.size()).append(';');
            state.forEach((field, item) -> {
                string(out, field);
                write(code, item, out, depth + 1);
            });
        }
    }

    private static String name(GameCode code, Class<?> type) {
        String name = code != null ? code.typeName(type) : null;
        if (name == null) {
            throw new IllegalStateException("Nicht speicherbar im Web-Build: " + type.getName());
        }
        return name;
    }

    private static char kind(Number number) {
        if (number instanceof Integer) {
            return 'i';
        }
        if (number instanceof Long) {
            return 'l';
        }
        if (number instanceof Double) {
            return 'd';
        }
        if (number instanceof Float) {
            return 'f';
        }
        if (number instanceof Short) {
            return 'h';
        }
        if (number instanceof Byte) {
            return 'b';
        }
        if (number instanceof BigInteger) {
            return 'G';
        }
        if (number instanceof BigDecimal) {
            return 'D';
        }
        throw new IllegalStateException("Zahlentyp nicht speicherbar: " + number.getClass().getName());
    }

    private static void items(GameCode code, char kind, java.util.Collection<?> items, StringBuilder out,
                              int depth) {
        out.append(kind).append(items.size()).append(';');
        items.forEach(item -> write(code, item, out, depth + 1));
    }

    private static void string(StringBuilder out, String value) {
        out.append(value.length()).append(':').append(value);
    }

    private Object read() {
        char kind = text.charAt(at++);
        return switch (kind) {
            case 'n' -> null;
            case 'T' -> Boolean.TRUE;
            case 'F' -> Boolean.FALSE;
            case 'c' -> (char) Integer.parseInt(until(';'));
            case 's' -> string();
            case 'i' -> Integer.valueOf(until(';'));
            case 'l' -> Long.valueOf(until(';'));
            case 'd' -> Double.valueOf(until(';'));
            case 'f' -> Float.valueOf(until(';'));
            case 'h' -> Short.valueOf(until(';'));
            case 'b' -> Byte.valueOf(until(';'));
            case 'G' -> new BigInteger(until(';'));
            case 'D' -> new BigDecimal(until(';'));
            case 'L' -> {
                List<Object> list = new ArrayList<>();
                for (int i = count(); i > 0; i--) {
                    list.add(read());
                }
                yield list;
            }
            case 'S' -> {
                Set<Object> set = new LinkedHashSet<>();
                for (int i = count(); i > 0; i--) {
                    set.add(read());
                }
                yield set;
            }
            case 'M' -> {
                Map<Object, Object> map = new LinkedHashMap<>();
                for (int i = count(); i > 0; i--) {
                    Object key = read();
                    map.put(key, read());
                }
                yield map;
            }
            case 'E' -> {
                String type = string();
                yield code.restoreEnum(type, string());
            }
            case 'P' -> {
                String type = string();
                Map<String, Object> state = new LinkedHashMap<>();
                for (int i = count(); i > 0; i--) {
                    String field = string();
                    state.put(field, read());
                }
                yield code.restore(type, state);
            }
            default -> throw new IllegalStateException("Unbekannte Art: " + kind);
        };
    }

    private int count() {
        return Integer.parseInt(until(';'));
    }

    private String until(char end) {
        int stop = text.indexOf(end, at);
        String part = text.substring(at, stop);
        at = stop + 1;
        return part;
    }

    private String string() {
        int length = Integer.parseInt(until(':'));
        String value = text.substring(at, at + length);
        at += length;
        return value;
    }
}
