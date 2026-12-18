package de.swfdtf.demo.act2;

import de.swfdtf.demo.features.SnowWhiteActTwoBootstrap;
import de.swfdtf.demo.features.SnowWhiteEpilogueRouter;
import de.swfdtf.demo.features.SnowWhiteEpilogueRouter.Epilogue;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integrationstest {@code #3042}/{@code #3043}/{@code #3044}: Die komplette Akt-2-Kampagne (Zwergenmine, Bosskampf,
 * Epilog) erreicht von {@code akt2_start} aus mit echten Spielentscheidungen alle vier Epiloge, und die
 * tatsächlich entstandenen Flags entsprechen dem {@link SnowWhiteEpilogueRouter}.
 */
class Act2CampaignTest {

    private static Path project() {
        return SnowWhiteActTwoBootstrap.locateActTwoProject(Path.of(""));
    }

    @Test
    void realCampaignDecisionsReachAllFourEpilogues() {
        Set<Epilogue> reached = EnumSet.noneOf(Epilogue.class);
        for (boolean wasserstollen : List.of(true, false)) {
            for (boolean mercy : List.of(true, false)) {
                ActTwoPlayer.Result run = campaign(wasserstollen, wasserstollen, mercy);
                assertTrue(run.ended(), run.labels().toString());
                Epilogue expected = SnowWhiteEpilogueRouter.route(SnowWhiteEpilogueRouter.flagsOf(run.variables()));
                assertEquals(expected.id(), run.variables().get("epilog_ende"));
                assertEquals(3L, ((Number) run.variables().get("ebenen_geschafft")).longValue());
                reached.add(expected);
            }
        }
        assertEquals(EnumSet.allOf(Epilogue.class), reached);
    }

    private static ActTwoPlayer.Result campaign(boolean wasserstollen, boolean secrets, boolean mercy) {
        List<Integer> bossPicks = bossPicks(mercy);
        int[] boss = {0};
        return ActTwoPlayer.play(project(), null, Map.of(), null, (menu, options) -> {
            String caption = menu.caption() == null ? "" : menu.caption();
            if (caption.startsWith("Welchen Stollen")) {
                return wasserstollen ? 1 : 0;
            }
            if (caption.startsWith("Neben der Schiene") || caption.startsWith("Im Wasser")
                    || caption.startsWith("Hinter dem Altar")) {
                return secrets ? 0 : 1;
            }
            if (caption.startsWith("Wie begegnet") || caption.startsWith("Auf welches Ausweichfeld")
                    || caption.startsWith("Welchen Winkel")) {
                return bossPicks.get(boss[0]++);
            }
            if (caption.startsWith("Zwei Kristallspiegel") || caption.startsWith("Das Geröll")
                    || caption.startsWith("Der Lichtstrahl muss") || caption.startsWith("Wer arbeitet")
                    || caption.startsWith("Vier Spiegel")) {
                return 1;
            }
            return 0;
        });
    }

    private static List<Integer> bossPicks(boolean mercy) {
        List<Integer> picks = new ArrayList<>();
        MirrorBossEncounter model = new MirrorBossEncounter();
        while (model.outcome() == null) {
            if (mercy) {
                picks.add(0);
                model.mercy();
            } else {
                int phase = (int) (long) (Long) model.variables().get("mb_phase");
                int round = (int) (long) (Long) model.variables().get("mb_round") + 1;
                int field = (MirrorBossEncounter.hazardField(phase, round) + 1) % MirrorBossEncounter.FIELDS;
                int angle = MirrorBossEncounter.correctAngleIndex(phase);
                picks.addAll(List.of(1, field, angle));
                model.smash(field, angle);
            }
        }
        return picks;
    }
}
