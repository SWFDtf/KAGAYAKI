package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link QuitCoordinator} und {@link MacMenuBar} ({@code #5455}): Cmd+Q mit ungespeicherten Änderungen zeigt
 * den Speichern-Dialog statt sofort zu beenden.
 */
class QuitCoordinatorTest {

    private static final class Fixture {
        boolean dirty;
        boolean saveSucceeds = true;
        final AtomicInteger saves = new AtomicInteger();
        final AtomicInteger quits = new AtomicInteger();
        final AtomicInteger prompts = new AtomicInteger();
        Consumer<QuitCoordinator.Answer> pending;

        QuitCoordinator coordinator() {
            return new QuitCoordinator(new QuitCoordinator.UnsavedChanges() {
                @Override
                public boolean hasUnsavedChanges() {
                    return dirty;
                }

                @Override
                public boolean saveAll() {
                    saves.incrementAndGet();
                    return saveSucceeds;
                }
            }, answer -> {
                prompts.incrementAndGet();
                pending = answer;
            }, quits::incrementAndGet);
        }
    }

    @Test
    void cmdQWithUnsavedChangesShowsSaveDialogInsteadOfQuitting() {
        Fixture f = new Fixture();
        f.dirty = true;
        QuitCoordinator c = f.coordinator();
        MacMenuBar menu = new MacMenuBar(() -> { }, () -> { }, c::requestQuit);

        assertTrue(menu.handleKey(GLFW.GLFW_KEY_Q, GLFW.GLFW_MOD_SUPER));

        assertEquals(1, f.prompts.get(), "Speichern-Dialog erscheint");
        assertEquals(0, f.quits.get(), "kein sofortiges Beenden");
        assertTrue(c.isPromptOpen());
    }

    @Test
    void cleanDocumentsQuitImmediately() {
        Fixture f = new Fixture();
        QuitCoordinator c = f.coordinator();
        assertTrue(c.requestQuit());
        assertEquals(0, f.prompts.get());
        assertEquals(1, f.quits.get());
    }

    @Test
    void saveAnswerSavesThenQuits() {
        Fixture f = new Fixture();
        f.dirty = true;
        QuitCoordinator c = f.coordinator();
        c.requestQuit();
        f.pending.accept(QuitCoordinator.Answer.SAVE);
        assertEquals(1, f.saves.get());
        assertEquals(1, f.quits.get());
        assertFalse(c.isPromptOpen());
    }

    @Test
    void failedSaveKeepsTheApplicationRunning() {
        Fixture f = new Fixture();
        f.dirty = true;
        f.saveSucceeds = false;
        QuitCoordinator c = f.coordinator();
        c.requestQuit();
        f.pending.accept(QuitCoordinator.Answer.SAVE);
        assertEquals(0, f.quits.get());
    }

    @Test
    void discardQuitsAndCancelStays() {
        Fixture f = new Fixture();
        f.dirty = true;
        QuitCoordinator c = f.coordinator();
        c.requestQuit();
        f.pending.accept(QuitCoordinator.Answer.CANCEL);
        assertEquals(0, f.quits.get());
        assertEquals(0, f.saves.get());
        c.requestQuit();
        f.pending.accept(QuitCoordinator.Answer.DISCARD);
        assertEquals(1, f.quits.get());
        assertEquals(0, f.saves.get());
    }

    @Test
    void secondQuitRequestWhilePromptIsOpenIsIgnored() {
        Fixture f = new Fixture();
        f.dirty = true;
        QuitCoordinator c = f.coordinator();
        c.requestQuit();
        assertFalse(c.requestQuit());
        assertEquals(1, f.prompts.get());
    }

    @Test
    void menuRoutesAboutPreferencesAndQuitShortcuts() {
        List<String> calls = new ArrayList<>();
        MacMenuBar menu = new MacMenuBar(() -> calls.add("about"), () -> calls.add("prefs"), () -> calls.add("quit"));
        assertEquals(List.of(MacMenuBar.Item.ABOUT, MacMenuBar.Item.PREFERENCES, MacMenuBar.Item.QUIT), menu.items());
        assertTrue(menu.handleKey(GLFW.GLFW_KEY_COMMA, GLFW.GLFW_MOD_SUPER));
        assertFalse(menu.handleKey(GLFW.GLFW_KEY_Q, GLFW.GLFW_MOD_CONTROL), "ohne Cmd kein Kürzel");
        assertFalse(menu.handleKey(GLFW.GLFW_KEY_A, GLFW.GLFW_MOD_SUPER));
        menu.activate(MacMenuBar.Item.ABOUT);
        menu.activate(MacMenuBar.Item.QUIT);
        assertEquals(List.of("prefs", "about", "quit"), calls);
    }
}
