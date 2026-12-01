package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link NetScriptBindings} ({@code #5049}).
 */
class NetScriptBindingsTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private static String resource(String name) throws IOException {
        try (InputStream in = NetScriptBindings.class.getResourceAsStream("/de/swfdtf/core/netscript/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private record Pair(NetScriptBindings.RunResult host, NetScriptBindings.RunResult client,
                        List<String> hostLog, List<String> clientLog, int port) {
    }

    private static Pair runVote(boolean hostVote, boolean clientVote) throws Exception {
        NetScriptBindings.Script script = NetScriptBindings.compile("zwei_spieler_abstimmung.vjava",
                resource("zwei_spieler_abstimmung.vjava"));
        CompletableFuture<Integer> port = new CompletableFuture<>();
        List<String> hostLog = new CopyOnWriteArrayList<>();
        List<String> clientLog = new CopyOnWriteArrayList<>();
        CompletableFuture<NetScriptBindings.RunResult> host = CompletableFuture.supplyAsync(() -> script.run(
                Map.of("role", "host", "port", "0", "stimme", Boolean.toString(hostVote)),
                new NetScriptBindings.Options(TIMEOUT, hostLog::add, port::complete)));
        int bound = port.get(10, TimeUnit.SECONDS);
        CompletableFuture<NetScriptBindings.RunResult> client = CompletableFuture.supplyAsync(() -> script.run(
                Map.of("role", "client", "port", Integer.toString(bound), "stimme", Boolean.toString(clientVote)),
                new NetScriptBindings.Options(TIMEOUT, clientLog::add, null)));
        return new Pair(host.get(30, TimeUnit.SECONDS), client.get(30, TimeUnit.SECONDS), hostLog, clientLog, bound);
    }

    @Test
    void twoPlayerVoteScriptRunsOverTcpWithoutJavaCode() throws Exception {
        Pair run = runVote(true, true);

        assertTrue(run.port() > 0, "echter TCP-Port");
        assertTrue(run.host().host());
        assertFalse(run.client().host());
        assertEquals(0, run.host().playerId());
        assertEquals(1, run.client().playerId());
        for (NetScriptBindings.RunResult r : List.of(run.host(), run.client())) {
            assertEquals("angenommen", r.replicated().get("ergebnis"));
            assertEquals(2L, r.replicated().get("ja"));
            assertEquals(0L, r.replicated().get("nein"));
            assertEquals(2L, r.replicated().get("abgegeben"));
        }
        assertTrue(run.hostLog().contains("Stimme von Spieler 0 erhalten"));
        assertTrue(run.hostLog().contains("Stimme von Spieler 1 erhalten"), run.hostLog().toString());
        assertTrue(run.clientLog().contains("Ergebnis: angenommen (2 ja / 0 nein)"), run.clientLog().toString());
    }

    @Test
    void splitVoteIsReplicatedIdenticallyToBothPlayers() throws Exception {
        Pair run = runVote(true, false);

        assertEquals("unentschieden", run.host().replicated().get("ergebnis"));
        assertEquals(run.host().replicated(), run.client().replicated());
        assertTrue(run.clientLog().contains("Ergebnis: unentschieden (1 ja / 1 nein)"));
    }

    @Test
    void compileReportsSignaturesOfTheVoteScript() throws IOException {
        NetScriptBindings.Script script = NetScriptBindings.compile("vote", resource("zwei_spieler_abstimmung.vjava"));

        assertEquals(Map.of("abstimmen", List.of(NetScriptBindings.ValueType.BOOL)), script.rpcSignatures());
        assertEquals(NetScriptBindings.ValueType.INT, script.parameterTypes().get("port"));
    }

    @Test
    void staticTypeCheckRejectsWrongTypesWithLineNumbers() {
        assertTypeError("@replicated int x = \"a\"", 1);
        assertTypeError("@replicated int x = 0\n$ x = true", 2);
        assertTypeError("rpc r(int a):\n    log a\nrpc r(true)", 3);
        assertTypeError("rpc r(int a):\n    log a\nrpc r(1, 2)", 3);
        assertTypeError("rpc r():\n    log 1\nrpc s()", 3);
        assertTypeError("await 1 + 1", 1);
        assertTypeError("log unbekannt", 1);
        assertTypeError("param int port\n$ port = 2", 2);
        assertTypeError("$ lobby.players = 2", 1);
        assertTypeError("host \"1234\"", 1);
        assertTypeError("join 1, 2", 1);
        assertTypeError("if 1:\n    log 1", 1);
    }

    private static void assertTypeError(String source, int line) {
        NetScriptBindings.NetScriptException ex = assertThrows(NetScriptBindings.NetScriptException.class,
                () -> NetScriptBindings.compile("t", source), source);
        assertEquals(line, ex.line(), ex.getMessage());
    }

    @Test
    void parameterValuesAreTypeChecked() {
        NetScriptBindings.Script script = NetScriptBindings.compile("t", "param int port\nlog port");

        assertThrows(NetScriptBindings.NetScriptException.class,
                () -> script.run(Map.of("port", "abc"), NetScriptBindings.Options.defaults()));
        assertThrows(NetScriptBindings.NetScriptException.class,
                () -> script.run(Map.of(), NetScriptBindings.Options.defaults()));
        assertEquals(List.of("42"), script.run(Map.of("port", "42"), NetScriptBindings.Options.defaults()).log());
    }

    @Test
    void offlineScriptEvaluatesExpressionsControlFlowAndLocalRpcs() {
        String src = """
                @replicated int summe = 0
                rpc add(int n):
                    $ summe = summe + n
                default i = 3
                rpc add(i * 2)
                rpc add(10 % 4)
                if summe > 100 or not lobby.connected and summe == 8:
                    log "ok " + summe + " " + (summe >= 8)
                elif summe == 8:
                    log "elif"
                else:
                    log "else"
                """;
        NetScriptBindings.RunResult r = NetScriptBindings.compile("t", src)
                .run(Map.of(), NetScriptBindings.Options.defaults());

        assertEquals(8L, r.replicated().get("summe"));
        assertEquals(List.of("ok 8 true"), r.log());
    }

    @Test
    void clientMayNotWriteReplicatedStateDirectly() throws Exception {
        String src = """
                param string role
                param int port
                @replicated int x = 0
                @replicated bool fertig = false
                rpc ende():
                    $ fertig = true
                if role == "host":
                    host port
                    await fertig
                else:
                    join "127.0.0.1", port
                    rpc ende()
                    $ x = 1
                """;
        NetScriptBindings.Script script = NetScriptBindings.compile("t", src);
        CompletableFuture<Integer> port = new CompletableFuture<>();
        CompletableFuture<NetScriptBindings.RunResult> host = CompletableFuture.supplyAsync(() -> script.run(
                Map.of("role", "host", "port", "0"), new NetScriptBindings.Options(TIMEOUT, null, port::complete)));
        int bound = port.get(10, TimeUnit.SECONDS);

        NetScriptBindings.NetScriptException ex = assertThrows(NetScriptBindings.NetScriptException.class,
                () -> script.run(Map.of("role", "client", "port", Integer.toString(bound)),
                        new NetScriptBindings.Options(TIMEOUT, null, null)));
        assertEquals(13, ex.line());
        assertTrue(ex.getMessage().contains("Nur der Host"));
        assertEquals(0L, host.get(30, TimeUnit.SECONDS).replicated().get("x"));
    }
}
