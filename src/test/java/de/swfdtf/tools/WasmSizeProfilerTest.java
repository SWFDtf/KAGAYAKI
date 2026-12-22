package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Zerlegung eines handgebauten Moduls nach Klassen und Paketen ({@code #5546}). */
class WasmSizeProfilerTest {

    @Test
    void attributesCodeBytesToClassesAndPackages() {
        ByteArrayOutputStream wasm = new ByteArrayOutputStream();
        wasm.writeBytes(new byte[] {0, 'a', 's', 'm', 1, 0, 0, 0});
        // Importsektion: eine Funktion, damit die Namensindizes versetzt sind.
        section(wasm, 2, new byte[] {1, 1, 'm', 1, 'f', 0, 0});
        // Codesektion: drei Rümpfe mit 3, 2 und 1 Bytes.
        section(wasm, 10, new byte[] {3, 3, 0, 1, 11, 2, 0, 11, 1, 0});
        ByteArrayOutputStream names = new ByteArrayOutputStream();
        names.write(3);
        name(names, 1, "a.Big::run");
        name(names, 2, "a.Small@caller");
        name(names, 3, "teavm@helper");
        ByteArrayOutputStream custom = new ByteArrayOutputStream();
        custom.writeBytes(new byte[] {4, 'n', 'a', 'm', 'e'});
        section(custom, 1, names.toByteArray());
        section(wasm, 0, custom.toByteArray());

        WasmSizeProfiler.Report report = WasmSizeProfiler.analyze(wasm.toByteArray());

        assertEquals(6, report.codeBytes());
        assertEquals(List.of("a.Big", "a.Small"),
                report.largestClasses(10).stream().map(WasmSizeProfiler.Entry::name).toList());
        assertEquals(50.0, report.largestClasses(1).get(0).share(), 1e-9);
        assertEquals("a", report.packages().get(0).name());
        assertEquals(5, report.packages().get(0).bytes());
        assertTrue(report.toHtml().contains("a.Big"));
        assertThrows(IllegalArgumentException.class, () -> WasmSizeProfiler.analyze(new byte[8]));
    }

    private static void section(ByteArrayOutputStream out, int id, byte[] body) {
        out.write(id);
        out.write(body.length);
        out.writeBytes(body);
    }

    private static void name(ByteArrayOutputStream out, int index, String text) {
        out.write(index);
        out.write(text.length());
        out.writeBytes(text.getBytes(StandardCharsets.US_ASCII));
    }
}
