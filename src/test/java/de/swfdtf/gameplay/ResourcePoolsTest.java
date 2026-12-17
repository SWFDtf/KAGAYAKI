package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4034}: Schild vor HP, Overflow-Routing und bedingte Regeneration. */
class ResourcePoolsTest {

    @Test
    void fiftyDamageOnThirtyShieldAndHundredHpLeavesZeroShieldAndEightyHp() {
        ResourcePools pools = new ResourcePools();
        pools.define(ResourcePools.HP, 100, 100);
        pools.define(ResourcePools.SHIELD, 30, 30);

        long unabsorbed = pools.damage(50);

        assertEquals(0, pools.current(ResourcePools.SHIELD), "Schild vollständig verbraucht");
        assertEquals(80, pools.current(ResourcePools.HP), "HP exakt 80");
        assertEquals(0, unabsorbed);
    }

    @Test
    void overflowOfOnePoolIsRoutedToItsConfiguredTargetAndLeftoverIsReported() {
        ResourcePools pools = new ResourcePools();
        pools.define(ResourcePools.MP, 50, 40);
        pools.define(ResourcePools.STAMINA, 20, 10);
        pools.setOverflowTarget(ResourcePools.MP, ResourcePools.STAMINA);

        long leftover = pools.restore(ResourcePools.MP, 25);

        assertEquals(50, pools.current(ResourcePools.MP), "MP bis Maximum gefüllt");
        assertEquals(20, pools.current(ResourcePools.STAMINA), "Überlauf in Ausdauer, bis Maximum");
        assertEquals(5, leftover, "25 - 10 (MP) - 10 (Ausdauer) bleibt ungebracht und wird gemeldet");
    }

    @Test
    void conditionalRegenerationAppliesOnlyWhileConditionHolds() {
        ResourcePools pools = new ResourcePools();
        pools.define(ResourcePools.HP, 100, 60);
        pools.addRegenRule(new ResourcePools.RegenRule(ResourcePools.HP, 5,
                p -> !p.damagedSinceLastTick()));

        pools.tick();
        assertEquals(65, pools.current(ResourcePools.HP), "ohne Schaden regeneriert");

        pools.damage(10);
        assertTrue(pools.damagedSinceLastTick());
        pools.tick();
        assertEquals(55, pools.current(ResourcePools.HP), "nach Schaden im Tick keine Regeneration");
        assertFalse(pools.damagedSinceLastTick(), "Schadensflag wird je Tick zurückgesetzt");

        pools.tick();
        assertEquals(60, pools.current(ResourcePools.HP));
    }

    @Test
    void regenerationNeverExceedsMaximum() {
        ResourcePools pools = new ResourcePools();
        pools.define(ResourcePools.HP, 100, 98);
        pools.addRegenRule(new ResourcePools.RegenRule(ResourcePools.HP, 10, p -> true));

        pools.tick();

        assertEquals(100, pools.current(ResourcePools.HP));
    }
}
