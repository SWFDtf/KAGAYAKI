package de.swfdtf.parser;

import de.swfdtf.game.Game;
import de.swfdtf.state.RevertableMap;
import de.swfdtf.state.SaveValueCodec;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Die eigenen Klassen eines Projekts, fertig zum Aufrufen. Entsteht aus Quelltext ({@link GameCodeCompiler}), aus
 * {@link GameBytecode} oder aus bereits geladenen Klassen und wird mit {@link ScriptRuntime#setGameCode} gesetzt.
 */
public final class GameCode implements SaveValueCodec.ProjectTypes {

    private final Map<String, GameClass> byBinaryName = new LinkedHashMap<>();
    private final Map<String, GameClass> imported = new LinkedHashMap<>();
    private final Map<Class<?>, GameClass> byType = new LinkedHashMap<>();
    private final Map<String, String> sources;
    private final boolean fullAccess;
    private final String fingerprint;
    private final Map<Object, Boolean> copying = new IdentityHashMap<>();
    private final Map<Object, Object> comparing = new IdentityHashMap<>();
    private Consumer<RuntimeException> problems = e -> { };

    private GameCode(Collection<GameClass> classes, Map<String, String> sources, List<String> imports,
                     boolean fullAccess, String fingerprint) {
        this.sources = Map.copyOf(sources);
        this.fullAccess = fullAccess;
        this.fingerprint = fingerprint;
        for (GameClass gameClass : classes) {
            byBinaryName.put(gameClass.binaryName(), gameClass);
            byType.put(gameClass.type(), gameClass);
            SaveValueCodec.registerProjectType(gameClass.type(), this);
        }
        for (String name : imports) {
            imported.put(name.substring(name.lastIndexOf('.') + 1), find(name));
        }
    }

    private GameClass find(String name) {
        String simple = name.substring(name.lastIndexOf('.') + 1);
        for (GameClass candidate : byBinaryName.values()) {
            if (!candidate.name().equals(simple) || candidate.binaryName().indexOf('$') >= 0) {
                continue;
            }
            String source = sources.getOrDefault(candidate.binaryName(), "");
            String folder = source.substring(0, source.lastIndexOf('/') + 1).replace('/', '.');
            if (name.equals(simple) || name.equals(candidate.binaryName()) || (folder + simple).endsWith(name)) {
                return candidate;
            }
        }
        throw new VJavaCompileException("'@Java import': keine Klasse '" + name + "'. Vorhanden: "
                + byBinaryName.values().stream().map(GameClass::binaryName).filter(n -> n.indexOf('$') < 0).sorted()
                        .collect(Collectors.joining(", ")));
    }

    /**
     * Aus eigenen {@link GameClass}-Implementierungen (Plattformen ohne Reflexion).
     *
     * @param classes    Klassen
     * @param sources    Binaername und Quelldatei fuer Fehlermeldungen; darf leer sein
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob das Projekt freigeschaltet ist
     * @return Projektklassen
     */
    public static GameCode of(Collection<GameClass> classes, Map<String, String> sources, List<String> imports,
                              boolean fullAccess) {
        return new GameCode(classes, sources, imports, fullAccess, "");
    }

    /**
     * Aus bereits geladenen (vorkompilierten) Klassen.
     *
     * @param types      alle Klassen des Projekts
     * @param sources    Binaername und Quelldatei; darf leer sein
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob das Projekt freigeschaltet ist
     * @return Projektklassen
     */
    public static GameCode fromClasses(Collection<Class<?>> types, Map<String, String> sources, List<String> imports,
                                       boolean fullAccess) {
        return reflective(types, sources, imports, fullAccess, "");
    }

    private static GameCode reflective(Collection<Class<?>> types, Map<String, String> sources, List<String> imports,
                                       boolean fullAccess, String fingerprint) {
        List<GameClass> classes = new ArrayList<>(types.size());
        for (Class<?> type : types) {
            try {
                classes.add(new ReflectiveGameClass(type, types::contains));
            } catch (IllegalArgumentException e) {
                throw new VJavaCompileException(e.getMessage());
            }
        }
        return new GameCode(classes, sources, imports, fullAccess, fingerprint);
    }

    /**
     * Aus vorkompilierten Klassendateien ({@link GameCodeCompiler#compileToBytecode}), ohne {@code javac}. Ohne
     * Freischaltung wird jede vorher gegen die Sperrliste geprueft.
     *
     * @param bytecode   Klassendateien
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob das Projekt freigeschaltet ist
     * @param parent     Klassenlader der Engine
     * @return Projektklassen
     * @throws VJavaCompileException bei verbotenen oder unladbaren Klassen
     */
    public static GameCode load(GameBytecode bytecode, List<String> imports, boolean fullAccess, ClassLoader parent) {
        return load(bytecode, imports, fullAccess, parent, "");
    }

    /**
     * Aus Klassendateien. Ohne Freischaltung wird jede vorher gegen die Sperrliste geprueft.
     *
     * @param bytecode    Klassendateien
     * @param imports     Namen aus {@code @Java import}
     * @param fullAccess  ob das Projekt freigeschaltet ist
     * @param parent      Klassenlader der Engine (mit {@code lib/*.jar}, falls freigeschaltet)
     * @param fingerprint Kennung des Quellstands, damit unveraenderter Code nicht ersetzt wird
     * @return Projektklassen
     */
    static GameCode load(GameBytecode bytecode, List<String> imports, boolean fullAccess, ClassLoader parent,
                         String fingerprint) {
        if (!fullAccess) {
            GameBytecodeCheck.check(bytecode);
        }
        Map<String, byte[]> files = bytecode.classes();
        ClassLoader loader = new ClassLoader(parent) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] file = files.get(name);
                if (file == null) {
                    throw new ClassNotFoundException(name);
                }
                return defineClass(name, file, 0, file.length);
            }
        };
        List<Class<?>> types = new ArrayList<>();
        for (String name : files.keySet()) {
            try {
                types.add(loader.loadClass(name));
            } catch (ClassNotFoundException | LinkageError e) {
                throw new VJavaCompileException("Klasse " + name + " laesst sich nicht laden: " + e);
            }
        }
        return reflective(types, bytecode.sources(), imports, fullAccess, fingerprint);
    }

    GameClass imported(String name) {
        return imported.get(name);
    }

    GameClass classOf(Class<?> type) {
        return byType.get(type);
    }

    Collection<GameClass> classes() {
        return byBinaryName.values();
    }

    GameClass byName(String binaryName) {
        return byBinaryName.get(binaryName);
    }

    String sourceOf(String className) {
        int inner = className.indexOf('$');
        return sources.get(inner < 0 ? className : className.substring(0, inner));
    }

    boolean fullAccess() {
        return fullAccess;
    }

    String fingerprint() {
        return fingerprint;
    }

    @Override
    public String typeName(Class<?> type) {
        GameClass gameClass = byType.get(type);
        return gameClass != null ? gameClass.binaryName() : null;
    }

    @Override
    public Map<String, Object> saveState(Object value) {
        return byType.get(value.getClass()).state(value, true);
    }

    @Override
    public Object restore(String typeName, Map<String, Object> state) {
        return required(typeName).restore(state);
    }

    @Override
    public Object restoreEnum(String typeName, String constant) {
        return required(typeName).member(null, constant, (Game) null);
    }

    /** Wohin Fehler beim Kopieren gemeldet werden. */
    void onProblem(Consumer<RuntimeException> listener) {
        problems = listener;
    }

    @Override
    public Object copy(Object value) {
        // Gegenseitige Verweise lassen sich nicht speichern; beim zweiten Besuch bleibt das Original stehen.
        if (copying.put(value, Boolean.TRUE) != null) {
            return value;
        }
        try {
            GameClass type = byType.get(value.getClass());
            Map<String, Object> state = new LinkedHashMap<>(type.state(value, true));
            state.replaceAll((name, field) -> RevertableMap.cloneValue(field));
            return type.restore(state);
        } catch (RuntimeException e) {
            problems.accept(new IllegalStateException(value.getClass().getName()
                    + " laesst sich fuer das Zurueckrollen nicht kopieren (ein Konstruktor ohne Parameter hilft): "
                    + e.getMessage(), e));
            return value;
        } finally {
            copying.remove(value);
        }
    }

    @Override
    public boolean sameState(Object a, Object b) {
        if (a == b || a.getClass() != b.getClass() || a instanceof Enum<?>) {
            return a == b;
        }
        if (comparing.containsKey(a)) {
            return comparing.get(a) == b;
        }
        comparing.put(a, b);
        try {
            return RevertableMap.deepEquals(saveState(a), saveState(b));
        } catch (RuntimeException e) {
            return false;
        } finally {
            comparing.remove(a);
        }
    }

    private GameClass required(String typeName) {
        GameClass gameClass = byBinaryName.get(typeName);
        if (gameClass == null) {
            throw new IllegalStateException("Cannot resolve saved class '" + typeName + "'");
        }
        return gameClass;
    }
}
