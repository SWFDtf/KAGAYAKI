package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reflexions-Scanner ({@code #5469}); ein TeaVM-Build ist hier nicht möglich. */
class TeaVmReflectionScannerTest {

    record Inner(String value) {
    }

    record Direct(List<Inner> items) {
    }

    record Generic(int id) {
    }

    record Helped(int id) {
    }

    record Reflected(int id) {
    }

    static final class Uses {

        Object direct(String json) {
            return new Gson().fromJson(json, Direct.class);
        }

        Object generic(String json) {
            return new Gson().fromJson(json, new TypeToken<List<Generic>>() { }.getType());
        }

        <T> T helper(String json, Class<T> type) {
            return new Gson().fromJson(json, type);
        }

        Object helped(String json) {
            return helper(json, Helped.class);
        }

        Object reflected() throws ClassNotFoundException {
            return Class.forName("de.swfdtf.tools.TeaVmReflectionScannerTest$Reflected");
        }
    }

    @Test
    void findsDirectGenericHelperReflectiveAndNestedTypes() throws IOException {
        Map<String, byte[]> code = new LinkedHashMap<>();
        for (String name : new String[] {"Uses", "Uses$1"}) {
            try (InputStream in = getClass().getResourceAsStream("TeaVmReflectionScannerTest$" + name + ".class")) {
                code.put(name, in.readAllBytes());
            }
        }
        TeaVmReflectionScanner.Report report = TeaVmReflectionScanner.scan(code, getClass().getClassLoader());
        String prefix = getClass().getName() + "$";
        for (String name : new String[] {"Direct", "Inner", "Generic", "Helped", "Reflected"}) {
            assertTrue(report.classes().contains(prefix + name), name + " in " + report.classes());
        }
        assertTrue(report.unresolved().isEmpty(), report.unresolved().toString());
        assertTrue(report.toKeepConfig().contains("preservedClasses"));
    }

    @Test
    void engineScanFindsProjectDescriptorAndReportsOpenSites() throws IOException {
        TeaVmReflectionScanner.Report report = TeaVmReflectionScanner.scanEngine(Map.of());
        assertTrue(report.classes().contains(ProjectDescriptor.class.getName()), report.classes().toString());
        System.out.println("TeaVM-Keep: " + report.classes().size() + " Klassen, offen " + report.unresolved());
    }
}
