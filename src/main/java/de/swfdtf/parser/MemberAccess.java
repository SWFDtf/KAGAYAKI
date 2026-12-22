package de.swfdtf.parser;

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
        return field.trySetAccessible();
    }

    static void ensureAccessible(Method method, Object receiver) {
        if (!method.canAccess(receiver)) {
            method.trySetAccessible();
        }
    }

    static boolean sharesEngineModule(Class<?> type) {
        return type.getModule().equals(ConditionEvaluator.class.getModule());
    }
}
