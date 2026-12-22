package de.swfdtf.web.sub.de.swfdtf.parser;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Web-Ersatz für {@code de.swfdtf.parser.MemberAccess}: im Browser gibt es keine Module und Zugriffsrechte. */
public final class MemberAccess {

    private MemberAccess() {
    }

    /**
     * Alle Felder mit Reflexionsdaten sind lesbar.
     *
     * @param field Feld
     * @return immer {@code true}
     */
    public static boolean open(Field field) {
        return true;
    }

    /**
     * Ohne Wirkung.
     *
     * @param method   Methode
     * @param receiver Empfänger
     */
    public static void ensureAccessible(Method method, Object receiver) {
    }

    /**
     * Ohne Module gehört jede Klasse zur Anwendung.
     *
     * @param type Klasse
     * @return immer {@code true}
     */
    public static boolean sharesEngineModule(Class<?> type) {
        return true;
    }
}
