package io.github.swfdtf.androidprobe;

import android.util.Log;

import de.swfdtf.parser.AstJsonSerializer;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.VJavaAst;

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

    private static void check(String what, java.util.function.IntSupplier call) {
        try {
            Log.i(TAG, "CHECK " + what + " ok " + call.getAsInt());
        } catch (Throwable t) {
            Log.i(TAG, "CHECK " + what + " FAIL " + t);
        }
    }
}
