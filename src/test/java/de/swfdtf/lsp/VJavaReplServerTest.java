package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5325}: {@code :type expr} und die Auswertung funktionieren im Terminal-Zeilenprotokoll und
 * über einen TCP-Client (Editor-Anbindung). Die Auswertung läuft gegen einen injizierten Zustand.
 */
@Timeout(20)
class VJavaReplServerTest {

    private static VJavaReplServer.Evaluator state() {
        Map<String, Object> vars = Map.of("gold", 42, "name", "Sofie");
        return expr -> {
            if (expr.equals("gold + 8")) {
                return 50;
            }
            if (vars.containsKey(expr)) {
                return vars.get(expr);
            }
            if (expr.equals("nichts")) {
                return null;
            }
            throw new IllegalArgumentException("Unbekannter Ausdruck: " + expr);
        };
    }

    @Test
    void typeCommandReportsTypeOfExpression() {
        VJavaReplServer repl = new VJavaReplServer(state());
        assertEquals("gold : Integer", repl.execute(":type gold"));
        assertEquals("name : String", repl.execute(":type name"));
        assertEquals("gold + 8 : Integer", repl.execute(":type gold + 8"));
        assertEquals("nichts : null", repl.execute(":type nichts"));
    }

    @Test
    void expressionReturnsValueAndErrorsAreReported() {
        VJavaReplServer repl = new VJavaReplServer(state());
        assertEquals("50", repl.execute("gold + 8"));
        assertEquals("\"Sofie\"", repl.execute("name"));
        assertTrue(repl.execute("fehlt").startsWith("Fehler: Unbekannter Ausdruck"));
        assertEquals("", repl.execute("   "));
    }

    @Test
    void terminalSessionRunsUntilQuit() throws IOException {
        VJavaReplServer repl = new VJavaReplServer(state());
        StringWriter out = new StringWriter();
        repl.run(new StringReader(":type gold\ngold\n:quit\nname\n"), out);
        String text = out.toString();
        assertTrue(text.startsWith(VJavaReplServer.PROMPT));
        assertTrue(text.contains("gold : Integer\n"));
        assertTrue(text.contains("42\n"));
        assertFalse(text.contains("\"Sofie\""), "nach :quit darf nichts mehr ausgewertet werden");
    }

    @Test
    void tcpClientSpeaksSameProtocol() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            VJavaReplServer repl = new VJavaReplServer(state());
            Thread serving = new Thread(() -> {
                try {
                    repl.serve(server);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            serving.start();
            try (Socket client = new Socket(InetAddress.getLoopbackAddress(), server.getLocalPort())) {
                OutputStreamWriter w = new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8);
                w.write(":type gold\n:quit\n");
                w.flush();
                BufferedReader r = new BufferedReader(
                        new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder all = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) {
                    all.append(line).append('\n');
                }
                assertTrue(all.toString().contains("gold : Integer"), all.toString());
            }
            serving.join(5000);
        }
    }
}
