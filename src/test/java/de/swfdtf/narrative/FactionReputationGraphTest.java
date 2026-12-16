package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanztest für {@code #4248}: exakte Propagation gemäß konfiguriertem Faktor. */
class FactionReputationGraphTest {

    private static final CharacterId LEADER = CharacterId.of("mara");
    private static final CharacterId PLAYER = CharacterId.of("spieler");
    private static final long POINT = RelationshipGraph.UNITS_PER_POINT;

    private final RelationshipGraph graph = new RelationshipGraph();
    private final FactionReputationGraph factions = new FactionReputationGraph(graph, 800_000);

    private long trust(String faction) {
        return factions.value(faction, PLAYER, RelationAxis.TRUST);
    }

    private void addTrust(long tick, CharacterId from, double points) {
        graph.apply(tick, List.of(RelationDelta.ofPoints(from, PLAYER, RelationAxis.TRUST, points)));
    }

    @Test
    void plusTenTrustAtLeaderPropagatesExactlyByConfiguredFactor() {
        factions.addMember("gilde", LEADER, 500_000);
        factions.link("gilde", "hafen", 500_000);
        factions.link("hafen", "krone", -1_000_000);
        factions.link("krone", "gilde", 1_000_000);
        addTrust(1, LEADER, 10);
        assertEquals(5 * POINT, trust("gilde"), "10 * 0,5; der Zyklus zählt nicht doppelt");
        assertEquals(2 * POINT, trust("hafen"), "5 * 0,5 * Dämpfung 0,8");
        assertEquals(-POINT * 16 / 10, trust("krone"), "2 * -1 * 0,8");
        addTrust(2, CharacterId.of("fremd"), 10);
        assertEquals(5 * POINT, trust("gilde"));
        assertEquals(0, factions.value("gilde", PLAYER, RelationAxis.FEAR));
        CharacterId member = CharacterId.of("lehrling");
        factions.addMember("gilde", member, 100_000);
        addTrust(3, member, 10);
        assertEquals(6 * POINT, trust("gilde"), "einfaches Mitglied wirkt schwächer als der Führer");
    }

    @Test
    void clampedDeltaIsPropagatedAndRollbackIsExact() {
        factions.addMember("gilde", LEADER, 333_333);
        addTrust(1, LEADER, 95);
        long first = trust("gilde");
        addTrust(2, LEADER, 10);
        assertEquals(first + 5 * POINT * 333_333 / 1_000_000, trust("gilde"), "nur die angewandten 5 Punkte");
        graph.rollbackTo(1);
        assertEquals(first, trust("gilde"));
        graph.rollbackTo(0);
        assertEquals(0, trust("gilde"));
    }
}
