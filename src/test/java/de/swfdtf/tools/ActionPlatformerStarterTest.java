package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code ACTION_PLATFORMER_2D} ({@code #3034}): alle Plattform-Passagen sind im
 * Headless-Physik-Replay mit reproduzierbarer Input-Sequenz abschließbar.
 */
class ActionPlatformerStarterTest {

    @Test
    void allePlattformPassagenWerdenImBotLaufUeberquert() {
        ActionPlatformerStarter level = new ActionPlatformerStarter();
        assertEquals(3, level.passageCount());
        assertEquals(4, level.solids().size());

        ActionPlatformerStarter.Run run = level.recordBotRun();

        assertFalse(run.fell(), "der Körper darf nicht stürzen");
        assertEquals(level.passageCount(), run.passagesCleared());
        assertTrue(run.x() >= ActionPlatformerStarter.LEVEL_END - ActionPlatformerStarter.BODY_WIDTH,
                "Level-Ende nicht erreicht: x=" + run.x());
        assertTrue(run.frames() < ActionPlatformerStarter.MAX_FRAMES, "Zeitlimit überschritten");
    }

    @Test
    void replayMitGleicherInputSequenzIstReproduzierbar() {
        ActionPlatformerStarter level = new ActionPlatformerStarter();
        ActionPlatformerStarter.Run recorded = level.recordBotRun();

        ActionPlatformerStarter.Run first = level.replay(recorded.jumps());
        ActionPlatformerStarter.Run second = level.replay(recorded.jumps());

        assertEquals(recorded, first, "Replay weicht vom aufgezeichneten Lauf ab");
        assertEquals(first, second, "zwei Replays mit gleicher Sequenz müssen bitgleich sein");
        assertEquals(level.passageCount(), first.passagesCleared());
        assertFalse(first.fell());
    }

    @Test
    void ohneSprungstuerzeDerKoerperInDieErsteLuecke() {
        ActionPlatformerStarter level = new ActionPlatformerStarter();
        List<Boolean> noJumps = new ArrayList<>(Collections.nCopies(ActionPlatformerStarter.MAX_FRAMES, false));

        ActionPlatformerStarter.Run run = level.replay(noJumps);

        assertTrue(run.fell(), "ohne Sprünge muss der Körper in die erste Lücke fallen");
        assertEquals(0, run.passagesCleared());
    }
}
