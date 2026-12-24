package de.swfdtf.parser;

import de.swfdtf.state.ReflectionAccess;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Plattformabhängige Zugriffsprüfungen der Reflexion für {@link ConditionEvaluator} ({@code #5435}). Der Web-Build
 * ersetzt diese Klasse, da TeaVM weder Module noch Zugriffsrechte kennt.
 */
final class MemberAccess {

    private MemberAccess() {
    }

    static boolean open(Field field) {
        return ReflectionAccess.tryOpen(field);
    }

    static void ensureAccessible(Method method, Object receiver) {
        // ART kennt canAccess nicht.
        if (ReflectionAccess.isAndroidRuntime() || !method.canAccess(receiver)) {
            ReflectionAccess.tryOpen(method);
        }
    }

    static boolean sharesEngineModule(Class<?> type) {
        return ReflectionAccess.isAndroidRuntime()
                ? isApplicationClass(type.getName())
                : type.getModule().equals(ConditionEvaluator.class.getModule());
    }

    /**
     * Ersatz für den Modulvergleich auf ART: nur Engine-Klassen. Skript-Typen liegen auf dem JDK in einem eigenen
     * Loader (anderes Modul), in der App dagegen im selben Dex.
     */
    static boolean isApplicationClass(String name) {
        return name.startsWith("de.swfdtf.") && !name.startsWith(JavaBlockCompiler.GENERATED_PACKAGE + ".");
    }
}
