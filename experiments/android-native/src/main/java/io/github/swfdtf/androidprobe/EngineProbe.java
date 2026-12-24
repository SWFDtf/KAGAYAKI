package io.github.swfdtf.androidprobe;

import android.util.Log;

import de.swfdtf.androidprobe.SaveTypes;
import de.swfdtf.parser.AstJsonSerializer;
import de.swfdtf.parser.ConditionEvaluator;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.state.SimpleStateStore;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Laedt und initialisiert jede Engine-Klasse auf ART und protokolliert die Fehlschlaege. */
public final class EngineProbe {

    private static final String TAG = "Probe";

    private EngineProbe() {
    }

    /**
     * @param classes Binaernamen aller Klassen des Engine-JARs
     * @param driver  laufendes Skript fuer die gezielten Aufrufe
     */
    public static void run(List<String> classes, ScriptDriver driver) {
        VJavaAst.ProjectAst ast = driver.ast();
        Map<String, Integer> causes = new TreeMap<>();
        int failed = 0;
        for (String name : classes) {
            try {
                Class<?> type = Class.forName(name, true, EngineProbe.class.getClassLoader());
                type.getDeclaredMethods();
                type.getDeclaredFields();
            } catch (Throwable t) {
                failed++;
                Throwable root = t;
                while (root.getCause() != null) {
                    root = root.getCause();
                }
                causes.merge(root.getClass().getSimpleName() + " " + root.getMessage(), 1, Integer::sum);
                Log.i(TAG, "FAIL " + name + " :: " + root);
            }
        }
        Log.i(TAG, "CLASSES " + classes.size() + " FAILED " + failed);
        causes.forEach((cause, count) -> Log.i(TAG, "CAUSE " + count + "x " + cause));

        sandbox(EngineProbe.class);
        saveTypes();
        check("AstJsonSerializer(Records)", () -> AstJsonSerializer.toJson(ast).length());
        check("JavaBlockCompiler.compile", () -> new JavaBlockCompiler().compile(ast).size());
        check("quickSave+quickLoad", () -> {
            try {
                driver.session().quickSave();
                driver.session().quickLoad();
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            return 1;
        });
    }

    /** Zugriffe, die die Sandbox auf ART abweisen muss. */
    private static void sandbox(Class<?> own) {
        SimpleStateStore state = new SimpleStateStore();
        state.set("thread", Thread.currentThread());
        state.set("loader", own.getClassLoader());
        state.set("file", new java.io.File("/"));
        state.set("text", "geheim");
        state.set("list", new java.util.ArrayList<>(List.of("a")));
        state.set("map", new java.util.HashMap<>(java.util.Map.of("table", "nur-schluessel")));
        state.set("handler", new android.os.Handler(android.os.Looper.getMainLooper()));
        for (String expr : List.of("thread.name", "thread.getName()", "loader.parent", "file.path", "file.list()",
                "text.value", "text.hash", "list.elementData", "list.size", "map.table", "handler.mLooper",
                "handler.getLooper()", "text.getClass()", "Math.class")) {
            try {
                Object value = ConditionEvaluator.evaluate(expr, state, null);
                Log.i(TAG, "SEC " + expr + " -> ERLAUBT " + value);
            } catch (Throwable t) {
                Log.i(TAG, "SEC " + expr + " -> abgewiesen " + t.getClass().getSimpleName());
            }
        }
        for (String name : List.of("java.lang.ProcessBuilder", "android.content.Intent",
                "dalvik.system.DexClassLoader")) {
            com.google.gson.JsonObject save = new com.google.gson.JsonObject();
            save.addProperty("__vjavaClass", name);
            try {
                Log.i(TAG, "SEC save " + name + " -> ERLAUBT " + SaveValueCodec.decode(save, null));
            } catch (Throwable t) {
                Log.i(TAG, "SEC save " + name + " -> abgewiesen " + t.getClass().getSimpleName());
            }
        }
    }

    /** Records und eine unveraenderliche Klasse durch den Speicher-Codec. */
    private static void saveTypes() {
        for (Object value : List.of(new SaveTypes.Plain("z", "a", 7), new SaveTypes.Checked("z", "a"),
                new SaveTypes.Frozen("z", "a"))) {
            try {
                Object copy = SaveValueCodec.decode(SaveValueCodec.encode(value), null);
                Log.i(TAG, "CODEC " + (value.toString().equals(copy.toString()) ? "ok " : "FALSCH ") + copy);
            } catch (Throwable t) {
                Log.i(TAG, "CODEC FAIL " + value + " " + t);
            }
        }
    }

    private static void check(String what, java.util.function.IntSupplier call) {
        try {
            Log.i(TAG, "CHECK " + what + " ok " + call.getAsInt());
        } catch (Throwable t) {
            Log.i(TAG, "CHECK " + what + " FAIL " + t);
        }
    }
}
