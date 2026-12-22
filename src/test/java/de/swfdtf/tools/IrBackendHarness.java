package de.swfdtf.tools;

import com.google.gson.Gson;
import de.swfdtf.parser.VJavaBytecodeEmitter;
import de.swfdtf.parser.VJavaTypeChecker;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Gemeinsames Gerüst der Backend-Differential-Tests: erzeugt Programme, führt sie als JVM-Bytecode aus und
 * vergleicht mit dem Node.js-Lauf des Backends. Ohne {@code node} werden die Tests übersprungen.
 */
final class IrBackendHarness {

    /** Ein Aufruf mit erwartetem Ergebnis ({@code null} bei void). */
    private record Case(String module, String function, List<String> args, String expected) {
    }

    private static final String RUNNER = """
            const fs = require("fs");
            const view = new DataView(new ArrayBuffer(8));
            const decode = (s) => {
              if (s[0] === "i") return BigInt(s.slice(1));
              if (s[0] === "b") return s === "b1";
              view.setBigUint64(0, BigInt.asUintN(64, BigInt(s.slice(1))));
              return view.getFloat64(0);
            };
            const encode = (v, kind) => {
              if (kind === "i") return "i" + v;
              if (kind === "b") return v ? "b1" : "b0";
              // Java fasst alle NaN zusammen; Node liefert auf manchen Wegen ein anderes Bitmuster.
              if (v !== v) return "f9221120237041090560";
              view.setFloat64(0, v);
              return "f" + view.getBigInt64(0);
            };
            (async () => {
              const cases = JSON.parse(fs.readFileSync(__dirname + "/cases.json", "utf8"));
              const loaded = new Map();
              const out = [];
              for (const c of cases) {
                if (!loaded.has(c.module)) loaded.set(c.module, await load(c.module));
                const args = c.args.map(decode);
                out.push(loaded.get(c.module)(c.function, args, c.expected, encode));
              }
              process.stdout.write(JSON.stringify(out));
            })().catch((e) => { console.error(e); process.exit(1); });
            """;

    static final String JS_LOADER = """
            async function load(module) {
              const createModule = new Function(fs.readFileSync(__dirname + "/" + module + ".js", "utf8")
                  + "return createModule;")();
              return (name, args, expected, encode) => {
                const m = createModule({});
                try {
                  const r = m[name](...args);
                  const value = expected === null ? "void" : encode(r, expected[0]);
                  return value + "|" + m.trace.join(",");
                } catch (e) { return "error|" + m.trace.join(","); }
              };
            }
            """;

    static final String WASM_LOADER = """
            async function load(module) {
              const compiled = new WebAssembly.Module(fs.readFileSync(__dirname + "/" + module + ".wasm"));
              return (name, args, expected, encode) => {
                const m = new WebAssembly.Instance(compiled, { env: { frem: (a, b) => a % b } }).exports;
                const trace = () => Array.from({ length: m.__traceLength() }, (_, i) => m.__traceGet(i)).join(",");
                try {
                  const r = m[name](...args.map((a) => typeof a === "boolean" ? (a ? 1 : 0) : a));
                  const value = expected === null ? "void" : encode(r, expected[0]);
                  return value + "|" + trace();
                } catch (e) { return "error|" + trace(); }
              };
            }
            """;

    private final Path dir;
    private final String extension;
    private final List<Case> cases = new ArrayList<>();

    IrBackendHarness(Path dir, String extension) {
        this.dir = dir;
        this.extension = extension;
    }

    static String encode(Object v) {
        if (v instanceof Long l) {
            return "i" + l;
        }
        if (v instanceof Boolean b) {
            return b ? "b1" : "b0";
        }
        // doubleToLongBits fasst alle NaN zusammen.
        return "f" + Double.doubleToLongBits((Double) v);
    }

    /** Ergebnis eines Aufrufs auf der JVM mit frischem Protokoll. */
    private static String jvm(Object result, List<Long> trace) {
        String value = result == null ? "void" : encode(result);
        return value + "|" + String.join(",", trace.stream().map(String::valueOf).toList());
    }

    /** Fügt {@code programs} erzeugte Programme hinzu; Referenz ist die Bytecode-Ausführung. */
    void addGenerated(int programs, long seed, java.util.function.Function<KagayakiIr.Module, byte[]> backend)
            throws Throwable {
        int accepted = 0;
        for (int i = 0; accepted < programs; i++) {
            KirProgramGenerator.Program p = new KirProgramGenerator(seed + i).generate(i);
            VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(p.module() + ".vjava", p.source());
            VJavaBytecodeEmitter.Emitted emitted;
            try {
                emitted = VJavaBytecodeEmitter.emit(checked, p.module());
            } catch (IllegalArgumentException slotLimit) {
                assertTrue(slotLimit.getMessage().contains("Slot"), slotLimit.getMessage());
                continue;
            }
            accepted++;
            Files.write(dir.resolve(p.module() + extension), backend.apply(IrLowering.lower(checked, p.module())));
            Class<?> type = emitted.define();
            Random rnd = KirProgramGenerator.random(i);
            for (KirProgramGenerator.Fn fn : p.functions()) {
                MethodHandle handle = emitted.handle(type, fn.name());
                for (int round = 0; round < 3; round++) {
                    Object[] args = IrInterpreterDifferentialTest.arguments(fn.params(), rnd);
                    add(p.module(), fn.name(), args, jvm(handle.invokeWithArguments(args), List.of()));
                }
            }
        }
    }

    /** Fügt einen Aufruf mit Erwartung {@code wert|trace} hinzu. */
    void add(String module, String function, Object[] args, String expected) {
        List<String> encoded = new ArrayList<>();
        for (Object a : args) {
            encoded.add(encode(a));
        }
        cases.add(new Case(module, function, encoded, expected));
    }

    int size() {
        return cases.size();
    }

    /** Führt alle Fälle in einem Node-Prozess aus und vergleicht. */
    void run(String loader) throws IOException, InterruptedException {
        assumeTrue(nodeAvailable(), "node fehlt");
        List<java.util.Map<String, Object>> json = new ArrayList<>();
        for (Case c : cases) {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("module", c.module());
            map.put("function", c.function());
            map.put("args", c.args());
            // Nur die Art des Ergebnisses geht an Node, nicht der erwartete Wert.
            map.put("expected", c.expected().startsWith("void") ? null : c.expected().substring(0, 1));
            json.add(map);
        }
        Files.writeString(dir.resolve("cases.json"), new com.google.gson.GsonBuilder().serializeNulls().create()
                .toJson(json), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("run.js"), RUNNER + loader, StandardCharsets.UTF_8);
        Path out = dir.resolve("out.json");
        Path err = dir.resolve("err.txt");
        Process p = new ProcessBuilder("node", dir.resolve("run.js").toString())
                .redirectOutput(out.toFile()).redirectError(err.toFile()).start();
        boolean done = p.waitFor(300, TimeUnit.SECONDS);
        if (!done) {
            p.destroyForcibly();
        }
        assertTrue(done, "node antwortet nicht");
        assertEquals(0, p.exitValue(), Files.readString(err));
        String[] actual = new Gson().fromJson(Files.readString(out), String[].class);
        assertEquals(cases.size(), actual.length);
        List<String> mismatches = new ArrayList<>();
        for (int i = 0; i < actual.length && mismatches.size() < 5; i++) {
            Case c = cases.get(i);
            if (!c.expected().equals(actual[i])) {
                mismatches.add(c.module() + "." + c.function() + c.args() + ": JVM " + c.expected() + " != node "
                        + actual[i]);
            }
        }
        assertEquals(List.of(), mismatches);
    }

    private static boolean nodeAvailable() {
        try {
            Process p = new ProcessBuilder("node", "--version").redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            return p.waitFor(30, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException ex) {
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Handgeschriebene Randfälle: Überlauf, MIN/-1, Division durch null, toInt-Sättigung, Gleitkommarest,
     * Rekursion, Phi-Tausch in Schleifen und das Protokoll (Wachstum über die Anfangsgröße hinaus).
     */
    static final String EDGE_SOURCE = """
            module edge
            def div(a: Int, b: Int) -> Int = a / b
            def rem(a: Int, b: Int) -> Int = a % b
            def neg(a: Int) -> Int = -a
            def mul(a: Int, b: Int) -> Int = a * b
            def cut(x: Float) -> Int = toInt(x)
            def fmod(a: Float, b: Float) -> Float = a % b
            def root(x: Float) -> Float = sqrt(x)
            def fib(n: Int) -> Int = if n < 2 then n else fib(n - 1) + fib(n - 2)
            def swap(n: Int) -> Int:
                var a = 1
                var b = 2
                var i = 0
                while i < n:
                    let t = a
                    a = b
                    b = t
                    i = i + 1
                return a * 10 + b
            def log(n: Int):
                var i = 0
                while i < n:
                    trace(i * i)
                    i = i + 1
            def logThenFail(a: Int) -> Int:
                trace(a)
                return a / (a - a)
            """;

    /** Fügt die Randfälle hinzu; Referenz ist der {@link IrInterpreter}, der gegen Bytecode geprüft ist. */
    void addEdgeCases(java.util.function.Function<KagayakiIr.Module, byte[]> backend) throws IOException {
        KagayakiIr.Module kir = IrLowering.lowerSource("edge.vjava", EDGE_SOURCE);
        Files.write(dir.resolve("edge" + extension), backend.apply(kir));
        Object[][] calls = {
            {"div", 7L, -2L}, {"div", Long.MIN_VALUE, -1L}, {"div", 5L, -1L}, {"div", 1L, 0L},
            {"rem", -7L, 2L}, {"rem", Long.MIN_VALUE, -1L}, {"rem", 1L, 0L},
            {"neg", Long.MIN_VALUE}, {"mul", Long.MAX_VALUE, 3L},
            {"cut", Double.NaN}, {"cut", 1e30}, {"cut", -1e30}, {"cut", -0.5}, {"cut", 2.9},
            {"fmod", 5.5, -2.0}, {"fmod", -5.5, 0.0}, {"fmod", -0.0, 3.0},
            {"root", -1.0}, {"root", -0.0}, {"fib", 15L}, {"swap", 3L}, {"swap", 4L},
            {"log", 100L}, {"log", 0L}, {"logThenFail", 4L}};
        for (Object[] call : calls) {
            Object[] args = java.util.Arrays.copyOfRange(call, 1, call.length);
            IrInterpreter interpreter = new IrInterpreter(kir);
            String expected;
            try {
                expected = jvm(interpreter.call((String) call[0], args), interpreter.trace());
            } catch (IrInterpreter.IrExecutionException ex) {
                expected = "error|" + String.join(",", interpreter.trace().stream().map(String::valueOf).toList());
            }
            add("edge", (String) call[0], args, expected);
        }
    }
}
