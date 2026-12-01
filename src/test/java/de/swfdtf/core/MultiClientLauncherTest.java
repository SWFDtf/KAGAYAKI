package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link MultiClientLauncher} ({@code #5050}).
 */
class MultiClientLauncherTest {

    @Test
    void oneClickStartsServerAndThreeClientsThatConnectAutomatically() throws Exception {
        try (MultiClientLauncher launcher = new MultiClientLauncher(Duration.ofSeconds(60))) {
            // Ein Klick: genau ein Aufruf startet Server und drei Clients.
            MultiClientLauncher.SharedLogView view = launcher.launchLocalSession(3);

            boolean allDone = view.await(l -> l.text().equals("alle verbunden: 4"), 4, Duration.ofSeconds(90));
            List<String> formatted = view.lines().stream().map(MultiClientLauncher.LogLine::format).toList();
            assertTrue(allDone, String.join("\n", formatted));
            assertTrue(launcher.awaitAll(Duration.ofSeconds(60)), "alle Prozesse beenden sich");

            assertEquals(4, launcher.processes().size(), "1 Server + 3 Clients als eigene Prozesse");
            for (Process p : launcher.processes()) {
                assertEquals(0, p.exitValue());
            }
            List<String> server = view.linesFrom(MultiClientLauncher.SERVER_SOURCE);
            assertTrue(server.stream().anyMatch(l -> l.startsWith(NetScriptBindings.HOSTED_PREFIX)), server::toString);
            for (int i = 1; i <= 3; i++) {
                List<String> client = view.linesFrom("client-" + i);
                assertTrue(client.stream().anyMatch(l -> l.startsWith("verbunden mit 127.0.0.1:")),
                        client::toString);
                assertTrue(client.contains("alle verbunden: 4"), client::toString);
            }
            assertEquals(3L, server.stream().filter(l -> l.matches("Spieler [1-3] verbunden \\(\\d in der Lobby\\)"))
                    .count(), server::toString);
            assertEquals(3L, server.stream().filter(l -> l.matches("Spieler [1-3] hat sich gemeldet")).count(),
                    server::toString);
            // Gemeinsame Ansicht: alle vier Quellen in einer zeitlich geordneten Liste.
            List<MultiClientLauncher.LogLine> lines = view.lines();
            for (int i = 1; i < lines.size(); i++) {
                assertTrue(lines.get(i - 1).nanos() <= lines.get(i).nanos());
            }
            assertEquals(4L, lines.stream().map(MultiClientLauncher.LogLine::source).distinct().count());
        }
    }
}
