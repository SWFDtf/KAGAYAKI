package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.state.ObjectiveTrigger;
import de.swfdtf.state.QuestDefinition;
import de.swfdtf.state.QuestEvent;
import de.swfdtf.state.QuestEventBus;
import de.swfdtf.state.QuestJournal;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** HUD-Ziele {@code #1870} bis {@code #1879}. */
class Ch05HudWidgetsTest {

    private static final double FRAME = 1.0 / 60.0;

    private static void run(UiNode node, double seconds) {
        for (int i = 0; i < Math.round(seconds / FRAME); i++) {
            node.update(FRAME);
        }
    }

    @Test
    void completedObjectivePlaysCheckThenSlidesDownAndHudHidesDuringDialogue() {
        QuestEventBus bus = new QuestEventBus();
        QuestJournal journal = new QuestJournal(bus);
        QuestJournalViewModel model = new QuestJournalViewModel(journal, bus);
        QuestDefinition.Builder builder = QuestDefinition.builder("main");
        for (String id : List.of("a", "b", "c")) {
            builder.objective(QuestDefinition.Objective.required(id, new ObjectiveTrigger.LocationObjective(id), 1));
        }
        journal.register(builder.phase(new QuestDefinition.Phase("p", List.of("a", "b", "c"), List.of())).build(),
                false);
        journal.start("main");
        QuestTrackerHud hud = new QuestTrackerHud();
        hud.setDistanceProvider(id -> OptionalDouble.of(12));
        hud.bind(model);
        double start = hud.rowY("main", "a");
        assertTrue(start < hud.rowY("main", "b"));
        bus.publish(new QuestEvent.LocationEntered("a"));
        run(hud, 0.2);
        assertTrue(hud.checkProgress("main", "a") > 0.4 && hud.checkProgress("main", "a") < 1.0);
        assertEquals(start, hud.rowY("main", "a"), 1.0e-6);
        double previous = start;
        for (int i = 0; i < 120; i++) {
            hud.update(FRAME);
            double y = hud.rowY("main", "a");
            assertTrue(y >= previous - 0.01 && y - previous < 12);
            previous = y;
        }
        assertEquals(1.0, hud.checkProgress("main", "a"));
        assertTrue(hud.rowY("main", "a") > hud.rowY("main", "c"));
        hud.setDialogueActive(true);
        run(hud, 0.3);
        assertEquals(0.0, hud.visibility());
        hud.setDialogueActive(false);
        run(hud, 0.3);
        assertEquals(1.0, hud.visibility());
        hud.layout(new Rect2f(0, 0, 300, 300));
        assertTrue(hud.dispatchMouseDown(10, 10, 0));
        assertTrue(hud.isCollapsed());
    }

    @Test
    void rapidHitsAccumulateTrailWithoutJumpingBack() {
        DelayedTrailResourceBar bar = new DelayedTrailResourceBar(100);
        bar.setValue(80);
        run(bar, 0.3);
        bar.setValue(60);
        run(bar, 0.3);
        bar.setValue(40);
        assertEquals(100.0, bar.trail());
        double previous = bar.trail();
        for (int i = 0; i < 120; i++) {
            bar.update(FRAME);
            assertTrue(bar.trail() <= previous && previous - bar.trail() <= 1.01);
            previous = bar.trail();
            if (i == 40) {
                double before = bar.trail();
                bar.setValue(30);
                assertEquals(before, bar.trail());
                bar.setValue(50);
                assertEquals(before, bar.trail());
            }
        }
        assertEquals(50.0, bar.trail());
        bar.setHealPreview(70);
        assertEquals(100.0, bar.previewEnd());
    }

    @Test
    void bossPhaseChangeFlashesNotchAndUpdatesBadgeTogether() {
        BossVitalBarWidget boss = new BossVitalBarWidget("Drache", 1000, 0.66, 0.33);
        AtomicInteger phases = new AtomicInteger();
        boss.setPhaseListener(phases::set);
        boss.setShield(50, 100);
        assertEquals("Phase 1/3", boss.badge());
        boss.setHealth(600);
        assertEquals("Phase 2/3", boss.badge());
        assertEquals(1.0, boss.flash());
        assertEquals(1, boss.flashedNotch());
        assertEquals(2, phases.get());
        run(boss, 1.0);
        assertEquals(0.0, boss.flash());
        boss.setHealth(100);
        assertEquals("Phase 3/3", boss.badge());
        assertEquals(0, boss.flashedNotch());
    }

    @Test
    void pointsBehindCameraAreDiscardedOrPinnedToBottomEdge() {
        WorldProjectedFloatingText text = new WorldProjectedFloatingText();
        text.layout(new Rect2f(0, 0, 800, 600));
        text.setViewProjection(new Matrix4f().perspective((float) Math.toRadians(60), 4f / 3f, 0.1f, 100));
        assertEquals(400.0f, text.project(0, 0, -5, WorldProjectedFloatingText.Behind.DISCARD)
                .orElseThrow().x(), 0.01f);
        for (float z : new float[] {5, 0}) {
            assertTrue(text.project(2, 0, z, WorldProjectedFloatingText.Behind.DISCARD).isEmpty());
            WorldProjectedFloatingText.Projected pinned =
                    text.project(2, 3, z, WorldProjectedFloatingText.Behind.PIN_BOTTOM).orElseThrow();
            assertEquals(576.0f, pinned.y());
            assertTrue(pinned.behind() && pinned.x() > 400);
        }
        WorldProjectedFloatingText.Projected off =
                text.project(100, 0, -5, WorldProjectedFloatingText.Behind.DISCARD).orElseThrow();
        assertEquals(776.0f, off.x());
        assertTrue(off.clamped());
        text.add(0, 0, -5, "-12", ThemePalette.ERROR, 1.0, 30, WorldProjectedFloatingText.Behind.DISCARD);
        run(text, 1.1);
        assertEquals(0, text.size());
    }

    @Test
    void expiringEffectDoesNotMakeNeighbourIconsJump() {
        StatusEffectBarWidget bar = new StatusEffectBarWidget();
        bar.apply("poison", null, "#00ff00", 1.0, 3);
        bar.apply("haste", null, "#0000ff", 5.0, 1);
        bar.apply("burn", null, "#ff0000", 5.0, 1);
        run(bar, 0.5);
        assertEquals(180.0f, bar.sweepDegrees("poison"), 1.0f);
        assertEquals("1s x3", bar.label("poison"));
        double previous = bar.iconX("haste");
        for (int i = 0; i < 180; i++) {
            bar.update(FRAME);
            double x = bar.iconX("haste");
            assertTrue(Math.abs(x - previous) < 8.0, "Sprung: " + (x - previous));
            previous = x;
        }
        assertEquals(List.of("haste", "burn"), bar.activeIds());
        assertEquals(0.0, bar.iconX("haste"), 0.5);
    }

    @Test
    void wheelZoomKeepsWorldPointUnderCursorWithinHalfPixel() {
        WorldMapCanvasWidget map = new WorldMapCanvasWidget();
        map.layout(new Rect2f(100, 50, 800, 600));
        map.setView(1234.5, -987.25, 1.0);
        float mx = 187;
        float my = 601;
        double wx = map.worldX(mx);
        double wy = map.worldY(my);
        for (int i = 0; i < 400; i++) {
            double direction = (i / 40) % 2 == 0 ? 1 : -1.37;
            assertTrue(map.dispatchMouseScroll(mx, my, direction));
            assertTrue(Math.abs(map.screenX(wx) - mx) <= 0.5 && Math.abs(map.screenY(wy) - my) <= 0.5);
        }
        AtomicInteger travels = new AtomicInteger();
        map.setTravelListener(pin -> travels.incrementAndGet());
        map.addFastTravel(new WorldMapCanvasWidget.Pin("town", map.worldX(500), map.worldY(350)));
        map.dispatchMouseDown(500, 350, 0);
        map.dispatchMouseUp(500, 350, 0);
        assertEquals(1, travels.get());
        double before = map.worldX(500);
        map.dispatchMouseDown(500, 350, 0);
        map.dispatchMouseMove(540, 350);
        map.dispatchMouseUp(540, 350, 0);
        assertEquals(before - 40 / map.zoom(), map.worldX(500), 1.0e-6);
        assertEquals(1, travels.get());
        map.dispatchMouseDown(500, 350, 1);
        assertEquals(1, map.markers().size());
        map.setLayerVisible(WorldMapCanvasWidget.Layer.TILES, false);
        assertFalse(map.isLayerVisible(WorldMapCanvasWidget.Layer.TILES));
    }

    @Test
    void wrongItemTypeShowsBlockSymbolAndIsRejected() {
        EquipmentDollWidget doll = new EquipmentDollWidget();
        doll.layout(new Rect2f(0, 0, 420, 300));
        EquipmentDollWidget.Item old = new EquipmentDollWidget.Item("dolch",
                EquipmentDollWidget.Slot.WEAPON, Map.of("ATK", 2, "DEF", 2));
        EquipmentDollWidget.Item sword = new EquipmentDollWidget.Item("schwert",
                EquipmentDollWidget.Slot.WEAPON, Map.of("ATK", 6));
        EquipmentDollWidget.Item helmet = new EquipmentDollWidget.Item("helm",
                EquipmentDollWidget.Slot.HEAD, Map.of("DEF", 3));
        assertTrue(doll.equip(EquipmentDollWidget.Slot.WEAPON, old));
        Rect2f weapon = doll.slotBounds(EquipmentDollWidget.Slot.WEAPON);
        float x = weapon.x() + 5;
        float y = weapon.y() + 5;
        doll.carry(helmet);
        doll.dispatchMouseMove(x, y);
        assertTrue(doll.isBlocked());
        doll.dispatchMouseDown(x, y, 0);
        assertEquals(old, doll.equipped(EquipmentDollWidget.Slot.WEAPON));
        assertTrue(doll.isBlocked());
        doll.carry(sword);
        assertFalse(doll.isBlocked());
        assertEquals(List.of("+4 ATK", "-2 DEF"),
                doll.comparison().stream().map(EquipmentDollWidget.Delta::text).toList());
        assertEquals(ThemePalette.ERROR, doll.comparison().get(1).colorHex());
        doll.dispatchMouseDown(x, y, 0);
        assertEquals(sword, doll.equipped(EquipmentDollWidget.Slot.WEAPON));
    }

    @Test
    void threatsAggregateToHighestLevelWithItsDirection() {
        StealthAwarenessArcWidget arc = new StealthAwarenessArcWidget();
        AtomicInteger beeps = new AtomicInteger();
        arc.setPulse(beeps::incrementAndGet);
        arc.setThreats(List.of(new StealthAwarenessArcWidget.Threat(0.3, -90),
                new StealthAwarenessArcWidget.Threat(0.7, 90), new StealthAwarenessArcWidget.Threat(0.2, 180)));
        assertEquals(StealthAwarenessArcWidget.Level.SEARCHING, arc.level());
        assertEquals(1.0f, arc.direction().x(), 1.0e-5f);
        assertEquals(0.0f, arc.direction().y(), 1.0e-5f);
        run(arc, 2.0);
        assertEquals(3, beeps.get());
        arc.setThreats(List.of(new StealthAwarenessArcWidget.Threat(1.0, 180)));
        assertEquals(StealthAwarenessArcWidget.Level.ALERTED, arc.level());
        assertEquals(1.0f, arc.direction().y(), 1.0e-5f);
        arc.setThreats(List.of());
        assertEquals(StealthAwarenessArcWidget.Level.UNAWARE, arc.level());
    }

    @Test
    void earlyReleaseCancelsAndRingRunsBackFullHoldFiresOnce() {
        AtomicInteger deleted = new AtomicInteger();
        HoldConfirmButton button = new HoldConfirmButton("Löschen", deleted::incrementAndGet);
        button.layout(new Rect2f(0, 0, 96, 96));
        button.dispatchMouseDown(48, 48, 0);
        run(button, 0.75);
        assertEquals(0, deleted.get());
        double ring = button.progress();
        assertTrue(ring > 0.9);
        button.dispatchMouseUp(48, 48, 0);
        button.update(FRAME);
        assertTrue(button.progress() < ring && button.progress() > ring - 0.1);
        // Erneuter Griff: Ring ohne Sprung, aber volle 0,8 s nötig.
        double shown = button.progress();
        button.dispatchMouseDown(48, 48, 0);
        button.update(FRAME);
        assertTrue(Math.abs(button.progress() - shown) < 0.1);
        run(button, 0.5);
        assertEquals(0, deleted.get());
        button.dispatchMouseMove(400, 400);
        run(button, 1.0);
        assertEquals(0, deleted.get());
        assertEquals(0.0, button.progress());
        button.press();
        button.update(5.0);
        assertEquals(0, deleted.get());
        run(button, 2.0);
        assertEquals(1, deleted.get());
    }

    @Test
    void radarBearingFollowsOpenAlSourcePositionWithinFiveDegrees() {
        assertEquals(90.0f, DirectionalAudioRadarHud.bearing(new Vector3f(1, 0, 0), new Vector3f(0, 0, -1),
                new Vector3f(0, 1, 0)), 1.0e-4f);
        long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer) null);
        assumeTrue(device != 0L, "OpenAL ALC_SOFT_loopback nicht verfügbar");
        ALCCapabilities caps = ALC.createCapabilities(device);
        long context;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer attributes = stack.ints(SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT, SOFTLoopback.ALC_STEREO_SOFT,
                    SOFTLoopback.ALC_FORMAT_TYPE_SOFT, SOFTLoopback.ALC_FLOAT_SOFT, ALC10.ALC_FREQUENCY, 48000, 0);
            context = ALC10.alcCreateContext(device, attributes);
        }
        assumeTrue(context != 0L && ALC10.alcMakeContextCurrent(context), "kein Loopback-Kontext");
        AL.createCapabilities(caps);
        int buffer = AL10.alGenBuffers();
        int source = AL10.alGenSources();
        try {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, stack.calloc(9600), 48000);
            }
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcei(source, AL10.AL_LOOPING, AL10.AL_TRUE);
            DirectionalAudioRadarHud radar = new DirectionalAudioRadarHud();
            radar.track(source, DirectionalAudioRadarHud.Category.FOOTSTEPS);
            radar.sampleOpenAl();
            assertTrue(radar.blips().isEmpty(), "stumme Quellen sind nicht relevant");
            AL10.alSourcePlay(source);
            AL10.alListener3f(AL10.AL_POSITION, 3, 1, -2);
            for (int heading = 0; heading < 360; heading += 45) {
                double h = Math.toRadians(heading);
                AL10.alListenerfv(AL10.AL_ORIENTATION,
                        new float[] {(float) Math.sin(h), 0, (float) -Math.cos(h), 0, 1, 0});
                for (int expected = -175; expected <= 180; expected += 5) {
                    double world = Math.toRadians(heading + expected);
                    AL10.alSource3f(source, AL10.AL_POSITION, 3 + (float) (7 * Math.sin(world)), 2,
                            -2 - (float) (7 * Math.cos(world)));
                    radar.sampleOpenAl();
                    float error = Math.abs(radar.blips().get(0).bearingDegrees() - expected) % 360;
                    assertTrue(Math.min(error, 360 - error) <= 5.0f, heading + "/" + expected);
                }
            }
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(source, AL10.AL_POSITION, -1, 0, 0);
            radar.sampleOpenAl();
            assertEquals(-90.0f, radar.blips().get(0).bearingDegrees(), 0.01f);
        } finally {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
            ALC10.alcMakeContextCurrent(0L);
            ALC10.alcDestroyContext(context);
            ALC10.alcCloseDevice(device);
        }
    }
}
