package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link CoopLobbyScreen} ({@code #3065}, {@code COOP_LOCAL_ONLINE}):
 * Beitritt per Tastendruck („Press Start“), unabhängige Charakterwahl und Bereit-Bestätigung für Spieler 1
 * und Spieler 2 per lokalem Keyboard-Split oder Gamepad.
 */
class CoopLobbyScreenTest {

    @Test
    void twoPlayersNavigateIndependentlyViaLocalKeyboardSplitAndStartLevel() {
        CoopLobbySubsystem lobby = new CoopLobbySubsystem();
        CoopSplitScreenDirector director = new CoopSplitScreenDirector(1920, 1080);
        CoopLobbyScreen screen = new CoopLobbyScreen(lobby, director);

        assertEquals("Press Start", screen.slotView(CoopSplitScreenDirector.Player.ONE).promptText());
        assertEquals("Press Start", screen.slotView(CoopSplitScreenDirector.Player.TWO).promptText());

        // Spieler 1 tritt über Keyboard-Zone 1 (E) bei; Spieler 2 über Zone 2 (Enter)
        assertEquals(CoopSplitScreenDirector.Player.ONE,
                screen.handleInput(
                        CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_E).orElseThrow());
        assertEquals(CoopSplitScreenDirector.Player.TWO,
                screen.handleInput(
                        CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_ENTER).orElseThrow());

        int p1Initial = screen.slotView(CoopSplitScreenDirector.Player.ONE).characterIndex();
        int p2Initial = screen.slotView(CoopSplitScreenDirector.Player.TWO).characterIndex();

        // Spieler 1 navigiert mit D nach rechts -> Spieler 2 bleibt völlig unverändert
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_D);
        assertEquals((p1Initial + 1) % screen.roster().size(),
                screen.slotView(CoopSplitScreenDirector.Player.ONE).characterIndex());
        assertEquals(p2Initial, screen.slotView(CoopSplitScreenDirector.Player.TWO).characterIndex());

        // Spieler 2 navigiert mit Pfeil-Links -> Spieler 1 bleibt unverändert
        int p1AfterMove = screen.slotView(CoopSplitScreenDirector.Player.ONE).characterIndex();
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_LEFT);
        assertEquals(p1AfterMove, screen.slotView(CoopSplitScreenDirector.Player.ONE).characterIndex());
        assertEquals((p2Initial - 1 + screen.roster().size()) % screen.roster().size(),
                screen.slotView(CoopSplitScreenDirector.Player.TWO).characterIndex());

        // Beide bestätigen Bereit -> Countdown startet -> nach COUNTDOWN_TICKS startet das Level
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_SPACE);
        assertFalse(screen.allPlayersReady());
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_RIGHT_SHIFT);
        assertTrue(screen.allPlayersReady());
        assertEquals(CoopLobbySubsystem.State.COUNTDOWN, lobby.state());

        // Abbruch bei Spieler 2 (Backspace) hebt nur dessen Bereit-Status auf
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_BACKSPACE);
        assertTrue(screen.slotView(CoopSplitScreenDirector.Player.ONE).ready());
        assertFalse(screen.slotView(CoopSplitScreenDirector.Player.TWO).ready());
        assertEquals(CoopLobbySubsystem.State.OPEN, lobby.state());

        // Erneutes Bestätigen startet Level nach Countdown
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_ENTER);
        for (int i = 0; i < CoopLobbySubsystem.COUNTDOWN_TICKS; i++) {
            screen.tick();
        }
        assertTrue(screen.isLevelStarted());
    }

    @Test
    void twoGamepadsAndMixedKeyboardGamepadNavigateIndependently() {
        CoopLobbySubsystem lobby = new CoopLobbySubsystem();
        CoopSplitScreenDirector director = new CoopSplitScreenDirector(1920, 1080);
        CoopLobbyScreen screen = new CoopLobbyScreen(lobby, director);

        // Gamepad 0 = Spieler 1, Gamepad 1 = Spieler 2
        assertEquals(CoopSplitScreenDirector.Player.ONE,
                screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 0, CoopLobbyScreen.PAD_START)
                        .orElseThrow());
        assertEquals(CoopSplitScreenDirector.Player.TWO,
                screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 1, CoopLobbyScreen.PAD_START)
                        .orElseThrow());

        screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 0, CoopLobbyScreen.PAD_DPAD_RIGHT);
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 0, CoopLobbyScreen.PAD_DPAD_RIGHT);
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 1, CoopLobbyScreen.PAD_DPAD_RIGHT);

        assertEquals(2, screen.slotView(CoopSplitScreenDirector.Player.ONE).characterIndex());
        assertEquals(2, screen.slotView(CoopSplitScreenDirector.Player.TWO).characterIndex());

        // Gamepad 1 verlässt per B und Spieler 2 tritt stattdessen über Keyboard Zone 2 bei
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 1, CoopLobbyScreen.PAD_B);
        assertEquals(CoopLobbyScreen.SlotPhase.WAITING_FOR_JOIN,
                screen.slotView(CoopSplitScreenDirector.Player.TWO).phase());

        assertEquals(CoopSplitScreenDirector.Player.TWO,
                screen.handleInput(
                        CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_ENTER).orElseThrow());
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_RIGHT);
        assertNotEquals(
                screen.slotView(CoopSplitScreenDirector.Player.ONE).inputSource(),
                screen.slotView(CoopSplitScreenDirector.Player.TWO).inputSource());

        // Beide bestätigen Bereit und Splitscreen-Profile bleiben konfliktfrei nutzbar
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 0, CoopLobbyScreen.PAD_A);
        screen.handleInput(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_ENTER);
        assertTrue(screen.allPlayersReady());

        assertEquals(CoopSplitScreenDirector.Player.ONE,
                director.dispatch(CoopSplitScreenDirector.DeviceKind.GAMEPAD, 0, CoopLobbyScreen.PAD_DPAD_RIGHT, true));
        assertEquals(CoopSplitScreenDirector.Player.TWO,
                director.dispatch(CoopSplitScreenDirector.DeviceKind.KEYBOARD, 0, CoopLobbyScreen.KEY_LEFT, true));
        assertTrue(director.actions(CoopSplitScreenDirector.Player.ONE)
                .contains(CoopSplitScreenDirector.Action.RIGHT));
        assertFalse(director.actions(CoopSplitScreenDirector.Player.ONE)
                .contains(CoopSplitScreenDirector.Action.LEFT));
        assertTrue(director.actions(CoopSplitScreenDirector.Player.TWO)
                .contains(CoopSplitScreenDirector.Action.LEFT));
    }
}
