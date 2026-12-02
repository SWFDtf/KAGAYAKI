package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4048}: Interferenz-Matrix gegen den Erzrivalen und {@code ReputationTierChanged}. */
class FactionReputationSystemTest {

    @Test
    void gainAtFactionReducesArchRivalByMatrixAndFiresTierChanged() {
        FactionReputationSystem rep = new FactionReputationSystem();
        rep.registerFaction("guild", 250);
        rep.registerFaction("thieves", -200);
        rep.registerFaction("church", 0);
        rep.setInterference("guild", "thieves", -0.5);
        rep.setInterference("guild", "church", 0.1);
        rep.addThreshold("thieves", -220);
        List<FactionReputationSystem.ReputationEvent> events = new ArrayList<>();
        rep.addListener(events::add);

        rep.change("guild", 100);

        assertEquals(350, rep.reputation("guild"));
        assertEquals(-250, rep.reputation("thieves"));
        assertEquals(10, rep.reputation("church"));
        assertEquals(FactionReputationSystem.Tier.FRIENDLY, rep.tier("guild"));
        assertTrue(events.contains(new FactionReputationSystem.ReputationTierChanged("guild",
                FactionReputationSystem.Tier.NEUTRAL, FactionReputationSystem.Tier.FRIENDLY)));
        assertTrue(events.contains(new FactionReputationSystem.ReputationThresholdCrossed("thieves", -220, false)));
        assertEquals(FactionReputationSystem.Tier.NEUTRAL, rep.tier("thieves"));

        events.clear();
        rep.change("guild", 200);
        assertEquals(-350, rep.reputation("thieves"));
        assertEquals(List.of(
                new FactionReputationSystem.ReputationChanged("guild", 350, 550, "guild"),
                new FactionReputationSystem.ReputationChanged("thieves", -250, -350, "guild"),
                new FactionReputationSystem.ReputationTierChanged("thieves", FactionReputationSystem.Tier.NEUTRAL,
                        FactionReputationSystem.Tier.HOSTILE),
                new FactionReputationSystem.ReputationChanged("church", 10, 30, "guild")), events);
    }

    @Test
    void valuesAreClampedAndTiersCoverRange() {
        FactionReputationSystem rep = new FactionReputationSystem();
        rep.registerFaction("a", 5000);
        assertEquals(FactionReputationSystem.MAX, rep.reputation("a"));
        assertEquals(FactionReputationSystem.Tier.EXALTED, rep.tier("a"));
        rep.change("a", Integer.MIN_VALUE);
        assertEquals(FactionReputationSystem.MIN, rep.reputation("a"));
        assertEquals(FactionReputationSystem.Tier.HOSTILE, rep.tier("a"));
        assertEquals(FactionReputationSystem.Tier.NEUTRAL, FactionReputationSystem.Tier.of(-300));
        assertEquals(FactionReputationSystem.Tier.HOSTILE, FactionReputationSystem.Tier.of(-301));
        assertEquals(FactionReputationSystem.Tier.EXALTED, FactionReputationSystem.Tier.of(800));
        assertThrows(IllegalArgumentException.class, () -> rep.setInterference("a", "a", 1.0));
        assertThrows(IllegalArgumentException.class, () -> rep.change("unknown", 1));
    }
}
