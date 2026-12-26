package de.swfdtf.game;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * {@link Game} zum Testen eigener Klassen ohne Engine: {@link #inject} setzt das {@code Game}-Feld, danach stehen
 * alle Aufrufe in {@link #events()}, Spruenge in {@link #jumps()}; {@link #advance} laesst {@link #after}-Aufgaben
 * laufen, {@link #returnFrom} beendet einen {@link #call}.
 */
public final class FakeGame implements Game {

    private final Map<String, Object> values = new LinkedHashMap<>();
    private final List<String> events = new ArrayList<>();
    private final List<String> jumps = new ArrayList<>();
    private final Map<String, Consumer<Object>> calls = new LinkedHashMap<>();
    private final List<Task> tasks = new ArrayList<>();
    private final Map<String, double[]> positions = new LinkedHashMap<>();

    private record Task(double[] remaining, Runnable body) {
    }

    /** Leere Engine ohne Variablen. */
    public FakeGame() {
    }

    /**
     * Setzt alle Felder vom Typ {@code Game}.
     *
     * @param target Objekt
     * @param <T>    Typ
     * @return {@code target}
     */
    public <T> T inject(T target) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (field.getType() == Game.class) {
                    try {
                        field.setAccessible(true);
                        field.set(Modifier.isStatic(field.getModifiers()) ? null : target, this);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
        }
        return target;
    }

    /**
     * Protokoll der Aufrufe, etwa {@code music theme.ogg} oder {@code background room}.
     *
     * @return Eintraege in Reihenfolge
     */
    public List<String> events() {
        return events;
    }

    /**
     * Ziele von {@link #jump}.
     *
     * @return Labels
     */
    public List<String> jumps() {
        return jumps;
    }

    /**
     * Laesst Spielzeit vergehen.
     *
     * @param seconds Sekunden
     */
    public void advance(double seconds) {
        List<Runnable> due = new ArrayList<>();
        tasks.removeIf(task -> {
            task.remaining()[0] -= seconds;
            if (task.remaining()[0] <= 0) {
                due.add(task.body());
                return true;
            }
            return false;
        });
        due.forEach(Runnable::run);
    }

    /**
     * Beendet das aufgerufene Label.
     *
     * @param label Ziel eines frueheren {@link #call}
     * @param value Rueckgabewert
     */
    public void returnFrom(String label, Object value) {
        Consumer<Object> callback = calls.remove(label);
        if (callback == null) {
            throw new IllegalStateException("Kein offener Aufruf von " + label);
        }
        callback.accept(value);
    }

    @Override
    public GameVars vars() {
        return new GameVars() {
            @Override
            public Object get(String name) {
                return values.get(name);
            }

            @Override
            public void set(String name, Object value) {
                values.put(name, value);
            }
        };
    }

    @Override
    public GameScene scene() {
        return new GameScene() {
            @Override
            public void background(String image) {
                events.add("background " + image);
            }

            @Override
            public void show(String image, double x, double y) {
                events.add("show " + image);
            }

            @Override
            public void hide(String tag) {
                events.add("hide " + tag);
            }
        };
    }

    @Override
    public GameAudio audio() {
        return new GameAudio() {
            @Override
            public void music(String file) {
                events.add("music " + file);
            }

            @Override
            public void stopMusic() {
                events.add("stopMusic");
            }

            @Override
            public void sound(String file) {
                events.add("sound " + file);
            }
        };
    }

    @Override
    public GameStage stage3d() {
        return new GameStage() {
            @Override
            public void spawn(String model, String id, double x, double y, double z) {
                events.add("spawn " + model + " " + id);
                positions.put(id, new double[] {x, y, z});
            }

            @Override
            public void despawn(String id) {
                events.add("despawn " + id);
                positions.remove(id);
            }

            @Override
            public void move(String id, double x, double y, double z) {
                positions.computeIfPresent(id, (k, v) -> new double[] {x, y, z});
            }

            @Override
            public double[] position(String id) {
                return positions.get(id);
            }
        };
    }

    @Override
    public GameLog log() {
        return new GameLog() {
            @Override
            public void info(String message) {
                events.add("info " + message);
            }

            @Override
            public void warn(String message) {
                events.add("warn " + message);
            }
        };
    }

    @Override
    public void jump(String label) {
        jumps.add(label);
    }

    @Override
    public void call(String label, Consumer<Object> onReturn) {
        events.add("call " + label);
        calls.put(label, onReturn);
    }

    @Override
    public void after(double seconds, Runnable task) {
        tasks.add(new Task(new double[] {seconds}, task));
    }
}
