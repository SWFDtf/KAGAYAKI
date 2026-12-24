package de.swfdtf.parser;

import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sandbox der Ausdrücke: Schranken bleiben nach der Android-Anpassung bestehen. */
class MemberAccessTest {

    @Test
    void restrictedObjectsStayBlocked() {
        SimpleStateStore state = new SimpleStateStore();
        state.set("thread", Thread.currentThread());
        state.set("loader", getClass().getClassLoader());
        state.set("module", Object.class.getModule());
        state.set("file", new File("."));
        for (String expr : List.of("thread.name", "loader.parent", "module.name", "module.getName()", "file.path")) {
            assertThrows(SecurityException.class, () -> ConditionEvaluator.evaluate(expr, state, null), expr);
        }
    }

    @Test
    void privatePlatformFieldsStayHidden() {
        SimpleStateStore state = new SimpleStateStore();
        state.set("text", "geheim");
        state.set("list", new ArrayList<>(List.of("a")));
        for (String expr : List.of("text.value", "list.elementData")) {
            assertThrows(RuntimeException.class, () -> ConditionEvaluator.evaluate(expr, state, null), expr);
        }
    }

    @Test
    void mapMemberIsAKeyLookupNotThePrivateField() {
        SimpleStateStore state = new SimpleStateStore();
        state.set("map", new HashMap<>(Map.of("table", "nur-schluessel")));
        assertEquals("nur-schluessel", ConditionEvaluator.evaluate("map.table", state, null));
    }

    @Test
    void withoutModulesOnlyEngineClassesCountAsEngine() {
        assertTrue(MemberAccess.isApplicationClass("de.swfdtf.state.SimpleStateStore"));
        assertFalse(MemberAccess.isApplicationClass("de.swfdtf.vjava.gen.VJavaUserTypes$X"));
        assertFalse(MemberAccess.isApplicationClass("java.util.ArrayList"));
        assertFalse(MemberAccess.isApplicationClass("android.os.Handler"));
    }
}
