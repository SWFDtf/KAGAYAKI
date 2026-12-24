package de.swfdtf.state;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Member;
import java.lang.reflect.Modifier;
import java.util.List;

/**
 * Reflexionszugriff auf JDK und Android (ART). ART kennt weder Module noch {@code trySetAccessible}; dort ersetzt eine
 * eigene Regel die Modulkapselung: nicht öffentliche Mitglieder von Plattformklassen bleiben gesperrt.
 */
public final class ReflectionAccess {

    private static final boolean ART = "Dalvik".equals(System.getProperty("java.vm.name"));

    private static final List<String> PLATFORM_PREFIXES = List.of(
            "java.", "javax.", "android.", "dalvik.", "libcore.", "sun.", "jdk.", "com.android.");

    private ReflectionAccess() {
    }

    /** {@return {@code true} auf der Android-Laufzeit} */
    public static boolean isAndroidRuntime() {
        return ART;
    }

    /**
     * Versucht, ein Mitglied für Reflexion zu öffnen. Auf dem JDK ist das {@code trySetAccessible()}.
     *
     * @param <T>    Feld, Methode oder Konstruktor
     * @param member zu öffnendes Mitglied
     * @return {@code true}, wenn der Zugriff erlaubt ist
     */
    public static <T extends AccessibleObject & Member> boolean tryOpen(T member) {
        if (!ART) {
            return member.trySetAccessible();
        }
        if (!mayOpenWithoutModules(member.getDeclaringClass(), member.getModifiers())) {
            return false;
        }
        try {
            member.setAccessible(true);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    /**
     * Record-Prüfung. D8 ersetzt {@code java.lang.Record} durch eine eigene Basisklasse, und {@code Class.isRecord()}
     * fehlt vor Android 14.
     *
     * @param type Klasse
     * @return {@code true} für Records
     */
    public static boolean isRecord(Class<?> type) {
        if (!ART) {
            return type.isRecord();
        }
        Class<?> parent = type.getSuperclass();
        return parent != null && ("com.android.tools.r8.RecordTag".equals(parent.getName())
                || "java.lang.Record".equals(parent.getName()));
    }

    static boolean mayOpenWithoutModules(Class<?> declaring, int modifiers) {
        ClassLoader loader = declaring.getClassLoader();
        // Android liefert für Plattformklassen ein BootClassLoader-Objekt statt null.
        boolean platform = loader == null || loader == Object.class.getClassLoader()
                || PLATFORM_PREFIXES.stream().anyMatch(declaring.getName()::startsWith);
        return !platform || Modifier.isPublic(modifiers) && Modifier.isPublic(declaring.getModifiers());
    }
}
