package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5832}: 1.000 Berichte desselben Fehlers mit verschiedenen Zeilen aus Bibliotheken landen in
 * einer Gruppe.
 */
class CrashGroupingTest {

    private static CrashReport report(int libraryLine, String engineMethod, String detail) {
        String stack = detail + "\n"
                + "\tat de.swfdtf.gameplay.Combat." + engineMethod + "(Combat.java:" + (40 + libraryLine % 3) + ")\n"
                + "\tat org.lwjgl.glfw.GLFW.glfwPollEvents(GLFW.java:" + libraryLine + ")\n"
                + "\tat java.base/java.util.ArrayList.get(ArrayList.java:" + (libraryLine * 7) + ")\n";
        return new CrashReport(1L, CrashReport.Kind.UNCAUGHT_EXCEPTION, "", 1000L + libraryLine, "1.0.0", "21",
                "Mac OS X", "aarch64", "main", detail, stack);
    }

    @Test
    void thousandReportsWithDifferentLibraryLinesShareOneGroup() {
        List<CrashReport> reports = new ArrayList<>();
        for (int i = 1; i <= 1000; i++) {
            reports.add(report(i, "attack", "java.lang.IllegalStateException: Waffe " + i + " fehlt"));
        }
        Map<String, List<CrashReport>> groups = CrashGrouping.group(reports);
        assertEquals(1, groups.size(), "alle 1.000 Berichte in genau einer Gruppe: " + groups.keySet());
        assertEquals(1000, groups.values().iterator().next().size());
    }

    @Test
    void differentEngineFrameStartsNewGroup() {
        String detail = "java.lang.IllegalStateException: fehlt";
        assertNotEquals(CrashGrouping.fingerprint(report(1, "attack", detail)),
                CrashGrouping.fingerprint(report(1, "heal", detail)));
    }

    @Test
    void differentExceptionTypeStartsNewGroup() {
        assertNotEquals(CrashGrouping.fingerprint(report(1, "attack", "java.lang.IllegalStateException: x")),
                CrashGrouping.fingerprint(report(1, "attack", "java.lang.NullPointerException: x")));
    }

    @Test
    void fingerprintHasSixteenHexDigits() {
        String fp = CrashGrouping.fingerprint(report(1, "attack", "java.lang.IllegalStateException: x"));
        assertTrue(fp.matches("[0-9a-f]{16}"), "16 Hexzeichen erwartet: " + fp);
    }
}
