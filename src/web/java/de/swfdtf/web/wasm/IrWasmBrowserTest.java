package de.swfdtf.web.wasm;

import de.swfdtf.tools.IrInterpreter;
import de.swfdtf.tools.IrLowering;
import de.swfdtf.tools.IrToWasmEmitter;
import de.swfdtf.tools.KagayakiIr;
import de.swfdtf.web.harness.BrowserHarness;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code #1204}: Ein typgeprüftes vJava-2.0-Modul als WasmGC validiert in Chromium, Firefox und WebKit und liefert
 * dieselben Ausgaben wie der {@link IrInterpreter}. {@code wasm-validate} läuft zusätzlich, falls im {@code PATH}.
 */
class IrWasmBrowserTest {

    private static final String SOURCE = """
            module demo
            def fib(n: Int) -> Int = if n < 2 then n else fib(n - 1) + fib(n - 2)
            def div(a: Int, b: Int) -> Int = a / b
            def mul(a: Int, b: Int) -> Int = a * b
            def cut(x: Float) -> Int = toInt(x)
            def mix(x: Float, y: Float) -> Float = sqrt(x * x + y * y) % 3.5
            def less(a: Int, b: Int) -> Bool = a < b
            def squares(n: Int) -> Int:
                var sum = 0
                var i = 0
                while i < n:
                    trace(i * i)
                    sum = sum + i * i
                    i = i + 1
                return sum
            """;

    private static final Object[][] CALLS = {
        {"fib", 20L}, {"div", 7L, -2L}, {"div", Long.MIN_VALUE, -1L}, {"div", 1L, 0L},
        {"mul", Long.MAX_VALUE, 3L}, {"cut", 2.9}, {"cut", -1e30}, {"mix", 3.0, 4.0}, {"mix", -1.5, 0.25},
        {"less", 1L, 2L}, {"less", 2L, 1L}, {"squares", 100L}};

    // Ganzzahlen "i…", Gleitkommazahlen als Bitmuster "f…", Wahrheitswerte "b0"/"b1".
    private static final String RUN = """
            async ([wasm, calls]) => {
              const bytes = Uint8Array.from(atob(wasm), c => c.charCodeAt(0));
              if (!WebAssembly.validate(bytes)) return ['invalid'];
              const module = await WebAssembly.compile(bytes);
              const view = new DataView(new ArrayBuffer(8));
              const decode = s => s[0] === 'i' ? BigInt(s.slice(1)) : s[0] === 'b' ? (s === 'b1' ? 1 : 0)
                : (view.setBigInt64(0, BigInt(s.slice(1))), view.getFloat64(0));
              return calls.map(([name, kind, ...args]) => {
                const m = new WebAssembly.Instance(module, { env: { frem: (a, b) => a % b } }).exports;
                let value;
                try {
                  const r = m[name](...args.map(decode));
                  value = kind === 'i' ? 'i' + r : kind === 'b' ? 'b' + r
                    : (view.setFloat64(0, r), 'f' + view.getBigInt64(0));
                } catch (e) { value = 'error'; }
                return value + '|' + Array.from({ length: m.__traceLength() }, (_, i) => m.__traceGet(i)).join(',');
              });
            }
            """;

    private static String encode(Object value) {
        if (value instanceof Double d) {
            return "f" + Double.doubleToLongBits(d);
        }
        if (value instanceof Boolean b) {
            return b ? "b1" : "b0";
        }
        return "i" + value;
    }

    @Test
    void wasmModuleValidatesAndMatchesTheInterpreterInAllEngines() throws IOException, InterruptedException {
        KagayakiIr.Module module = IrLowering.lowerSource("demo.vjava", SOURCE);
        byte[] wasm = IrToWasmEmitter.emit(module);
        validateWithWabt(wasm);
        List<String> expected = new ArrayList<>();
        List<List<String>> calls = new ArrayList<>();
        for (Object[] call : CALLS) {
            Object[] args = Arrays.copyOfRange(call, 1, call.length);
            IrInterpreter interpreter = new IrInterpreter(module);
            String value;
            String kind;
            try {
                value = encode(interpreter.call((String) call[0], args));
                kind = value.substring(0, 1);
            } catch (IrInterpreter.IrExecutionException ex) {
                value = "error";
                kind = "i";
            }
            expected.add(value + "|" + interpreter.trace().stream().map(String::valueOf)
                    .collect(Collectors.joining(",")));
            List<String> encoded = new ArrayList<>(List.of((String) call[0], kind));
            Arrays.stream(args).map(IrWasmBrowserTest::encode).forEach(encoded::add);
            calls.add(encoded);
        }
        String base64 = Base64.getEncoder().encodeToString(wasm);
        BrowserHarness.forEachEngine((engine, page) -> {
            assertEquals(expected, page.evaluate(RUN, List.of(base64, calls)), engine);
            System.out.println("[#1204 " + engine + "] validate ok, " + expected.size() + " Aufrufe identisch, "
                    + wasm.length + " Byte");
        });
    }

    private static void validateWithWabt(byte[] wasm) throws IOException, InterruptedException {
        boolean present = Arrays.stream(System.getenv().getOrDefault("PATH", "").split(File.pathSeparator))
                .anyMatch(dir -> Files.isExecutable(Path.of(dir, "wasm-validate")));
        if (!present) {
            System.out.println("[#1204] wasm-validate fehlt im PATH (nicht geprüft)");
            return;
        }
        Path file = Files.write(Files.createTempFile("kir", ".wasm"), wasm);
        assertEquals(0, new ProcessBuilder("wasm-validate", "--enable-gc", file.toString()).inheritIO().start()
                .waitFor());
        Files.delete(file);
    }
}
