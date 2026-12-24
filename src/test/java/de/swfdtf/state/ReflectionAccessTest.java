package de.swfdtf.state;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regeln, die auf Android die Modulkapselung des JDK ersetzen, und der Record-Weg ohne {@code getRecordComponents}. */
class ReflectionAccessTest {

    private static boolean mayOpenField(Class<?> type, String name) throws NoSuchFieldException {
        return ReflectionAccess.mayOpenWithoutModules(type, type.getDeclaredField(name).getModifiers());
    }

    @Test
    void withoutModulesPrivatePlatformMembersStayClosed() throws Exception {
        assertFalse(mayOpenField(String.class, "value"));
        assertFalse(mayOpenField(ArrayList.class, "elementData"));
        assertFalse(mayOpenField(Thread.class, "name"));
        assertTrue(mayOpenField(Integer.class, "MAX_VALUE"));
        assertTrue(mayOpenField(Pair.class, "zeta"));
    }

    @Test
    void jdkBehaviourIsUnchanged() throws Exception {
        assertFalse(ReflectionAccess.isAndroidRuntime());
        assertFalse(ReflectionAccess.tryOpen(String.class.getDeclaredField("value")));
        assertTrue(ReflectionAccess.tryOpen(Pair.class.getDeclaredField("zeta")));
        assertTrue(ReflectionAccess.isRecord(Pair.class));
        assertFalse(ReflectionAccess.isRecord(String.class));
    }

    @Test
    void recordsAreRebuiltByParameterNameNotByFieldOrder() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("alpha", "a");
        fields.put("zeta", "z");
        assertEquals(new Pair("z", "a"), SaveValueCodec.instantiateByParameterNames(Pair.class, fields));
        fields.put("zeta", "a");
        assertThrows(IllegalStateException.class,
                () -> SaveValueCodec.instantiateByParameterNames(Pair.class, fields));
    }

    @Test
    void saveDataCannotNamePlatformClasses() {
        for (String name : List.of("java.lang.ProcessBuilder", "android.content.Intent",
                "dalvik.system.DexClassLoader")) {
            JsonObject save = new JsonObject();
            save.addProperty("__vjavaClass", name);
            assertThrows(SecurityException.class, () -> SaveValueCodec.decode(save, null), name);
        }
    }

    record Pair(String zeta, String alpha) {
        Pair {
            if (!"z".equals(zeta)) {
                throw new IllegalArgumentException("vertauscht: " + zeta);
            }
        }
    }
}
