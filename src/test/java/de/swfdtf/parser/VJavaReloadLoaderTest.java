package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1131}: 20 aufeinanderfolgende Hot-Reloads laden jede Version in einen eigenen
 * Klassenlader; keiner der alten Lader wird im GC-Test festgehalten.
 */
class VJavaReloadLoaderTest {

    private static final int RELOADS = 20;

    private static String source(int version) {
        return "module hot\ndef value() -> Int:\n    return " + version + "\n";
    }

    @Test
    void twentyConsecutiveReloadsLeakNoOldClassLoader() throws Exception {
        List<WeakReference<ClassLoader>> previous = new ArrayList<>();
        VJavaReloadLoader.Reloaded current = null;

        for (int version = 1; version <= RELOADS; version++) {
            VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("hot.vjava", source(version));
            assertFalse(checked.hasErrors(), checked.diagnostics().toString());
            VJavaReloadLoader.Reloaded next = VJavaReloadLoader.reload(checked, "hot");
            if (current != null) {
                assertNotSame(current.loader(), next.loader());
                previous.add(new WeakReference<>(current.loader()));
            }
            Method value = next.type().getMethod("value");
            assertEquals((long) version, value.invoke(null));
            current = next;
        }
        assertTrue(current != null);

        // Die laufende Version bleibt erreichbar, alle älteren Lader müssen eingesammelt werden.
        int cleared = 0;
        for (int round = 0; round < 100 && cleared < previous.size(); round++) {
            System.gc();
            cleared = 0;
            for (WeakReference<ClassLoader> ref : previous) {
                if (ref.get() == null) {
                    cleared++;
                }
            }
        }
        assertEquals(RELOADS - 1, cleared, "alte Klassenlader werden nicht eingesammelt");
    }
}
