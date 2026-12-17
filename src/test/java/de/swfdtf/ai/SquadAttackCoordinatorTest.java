package de.swfdtf.ai;

import de.swfdtf.ai.SquadAttackCoordinator.AttackKind;
import de.swfdtf.ai.SquadAttackCoordinator.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Akzeptanzkriterium von {@code #4442}: 12 Gegner, höchstens 2 Nahkampfangriffe, Rest wartet. */
final class SquadAttackCoordinatorTest {

    private static final int ENEMIES = 12;
    private static final int MELEE_TOKENS = 2;
    private static final int ATTACK_TICKS = 3;
    private static final int MAX_TICKS = 300;

    @Test
    void twelveEnemiesNeverExceedTwoMeleeAttackersAndTheRestFlankOrWait() {
        SquadAttackCoordinator squad = new SquadAttackCoordinator(MELEE_TOKENS, 3);
        for (int id = 0; id < ENEMIES; id++) {
            squad.register(id);
        }
        int[] attackTimer = new int[ENEMIES];
        int maxAttackers = 0;
        int ticksAtFullBudget = 0;
        int releases = 0;
        boolean releasedLastTick = false;

        for (int tick = 0; tick < MAX_TICKS; tick++) {
            int releasedThisTick = 0;
            for (int id = 0; id < ENEMIES; id++) {
                Role role = squad.assign(id, AttackKind.MELEE);
                if (role == Role.ATTACK) {
                    if (attackTimer[id] == 0) {
                        attackTimer[id] = ATTACK_TICKS;
                    }
                    attackTimer[id]--;
                    if (attackTimer[id] == 0) {
                        squad.release(id);
                        releasedThisTick++;
                    }
                } else {
                    assertTrue(role == Role.FLANK || role == Role.WAIT, "Rolle " + role);
                    assertNotNull(squad.position(id), "Position für Gegner " + id);
                }
            }
            releases += releasedThisTick;
            int attackers = squad.count(AttackKind.MELEE);
            maxAttackers = Math.max(maxAttackers, attackers);
            assertTrue(attackers <= MELEE_TOKENS, "Tick " + tick + ": " + attackers + " Nahkämpfer");
            if (attackers == MELEE_TOKENS) {
                ticksAtFullBudget++;
            }
            if (releasedLastTick) {
                assertEquals(MELEE_TOKENS, attackers, "freigegebenes Token muss neu vergeben werden");
            }
            releasedLastTick = releasedThisTick > 0;
        }

        assertEquals(MELEE_TOKENS, maxAttackers, "das Budget muss tatsächlich ausgeschöpft werden");
        assertTrue(ticksAtFullBudget > MAX_TICKS / 2, "Budget bleibt über weite Strecken belegt");
        assertTrue(releases > ENEMIES, "Tokens müssen mehrfach weitergegeben werden");
    }

    @Test
    void rangedBudgetIsSeparateFromMelee() {
        SquadAttackCoordinator squad = new SquadAttackCoordinator(MELEE_TOKENS, 2);
        for (int id = 0; id < 5; id++) {
            squad.register(id);
        }
        int rangedAttack = 0;
        for (int id = 0; id < 5; id++) {
            if (squad.assign(id, AttackKind.RANGED) == Role.ATTACK) {
                rangedAttack++;
            }
        }
        assertEquals(2, rangedAttack);
        assertEquals(0, squad.count(AttackKind.MELEE));
    }
}
