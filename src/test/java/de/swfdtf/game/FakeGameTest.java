package de.swfdtf.game;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FakeGameTest {

    static class Minispiel {
        private Game game;

        void start() {
            game.audio().music("kampf.ogg");
            game.after(1.0, () -> game.jump("ende"));
            game.call("frage", r -> game.vars().set("antwort", r));
        }
    }

    @Test
    void recordsWhatAClassDoes() {
        FakeGame game = new FakeGame();
        game.inject(new Minispiel()).start();
        game.advance(0.5);
        assertEquals(List.of(), game.jumps());
        game.advance(0.5);
        game.returnFrom("frage", 3);
        assertEquals(List.of("ende"), game.jumps());
        assertEquals(List.of("music kampf.ogg", "call frage"), game.events());
        assertEquals(3, game.vars().getInt("antwort", 0));
    }
}
