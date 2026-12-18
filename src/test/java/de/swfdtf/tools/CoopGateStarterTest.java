package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code COOP_LOCAL_ONLINE} ({@code #3036}): zwei virtuelle Spieler-Clients lösen das
 * Koop-Tor-Rätsel synchron innerhalb von 600 Ticks.
 */
class CoopGateStarterTest {

    @Test
    void zweiVirtuelleClientsLoesenDasTorSynchronInnerhalb600Ticks() {
        CoopGateStarter.Result result = new CoopGateStarter().run();

        assertEquals("IN_GAME", result.lobbyState(), "Lobby muss mit zwei bereiten Spielern starten");
        assertTrue(result.gateOpenTick() > 0, "Tor öffnet nie");
        assertTrue(result.gateOpenTick() <= CoopGateStarter.MAX_TICKS,
                "Tor öffnet erst bei Tick " + result.gateOpenTick());
        assertTrue(result.clientsAgree(), "beide Clients müssen denselben Zustand wie der Server sehen");
    }
}
