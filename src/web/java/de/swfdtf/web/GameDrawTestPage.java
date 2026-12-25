package de.swfdtf.web;

import de.swfdtf.game.Game;
import de.swfdtf.game.GameCanvas;
import de.swfdtf.parser.GameClass;
import de.swfdtf.parser.GameCode;
import org.teavm.jso.JSBody;

import java.util.List;
import java.util.Map;

/**
 * Testseite fuer {@code @Draw} und 2D-{@code @OnClick} im Browser: die Klasse {@code Hud} steht hier von Hand, weil
 * der Browser nichts uebersetzen kann. Zaehler landen als {@code data-*} am Body.
 */
public final class GameDrawTestPage {

    private GameDrawTestPage() {
    }

    /**
     * Start.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        DemoVnMain.useGameCode(GameCode.of(List.of(new Hud()), Map.of(), List.of("Hud"), false));
        DemoVnMain.main(args);
    }

    @JSBody(params = {"name", "value"}, script = "document.body.setAttribute('data-' + name, value);")
    private static native void report(String name, String value);

    private static final class Hud implements GameClass {
        private int clicks;
        private int confirms;
        private int doors;

        @Override
        public String name() {
            return "Hud";
        }

        @Override
        public String binaryName() {
            return "Hud";
        }

        @Override
        public Class<?> type() {
            return Hud.class;
        }

        @Override
        public boolean hasEmptyConstructor() {
            return true;
        }

        @Override
        public Object create(List<Object> args, Game game) {
            return this;
        }

        @Override
        public boolean isStatic(String method) {
            return false;
        }

        @Override
        public Object call(Object target, String method, List<Object> args, Game game) {
            throw new IllegalStateException(method);
        }

        @Override
        public Object member(Object target, String member, Game game) {
            throw new IllegalStateException(member);
        }

        @Override
        public List<Hook> hooks() {
            return List.of(new Hook(Kind.DRAW, "", "hud"), new Hook(Kind.DRAW, "brett", "brett"),
                    new Hook(Kind.CLICK, "tuer", "tuer"));
        }

        @Override
        public void fire(Object target, Hook hook, Object argument, Game game) {
            if ("tuer".equals(hook.method())) {
                report("doors", String.valueOf(++doors));
            } else if ("hud".equals(hook.method())) {
                hud((GameCanvas) argument);
            } else {
                board((GameCanvas) argument);
            }
        }

        private void hud(GameCanvas c) {
            c.rect(40, 40, 500, 60, "#222c");
            c.rect(50, 50, 320, 40, "#e33");
            c.line(40, 130, 540, 130, 4, "#fff");
            c.line(40, 140, 540, 320, 6, "#0cf");
            c.text("Leben 64 % [hp] {b}", 40, 130, "#ff0");
            c.image("wappen", 600, 40, 120, 120);
            if (c.mouseX() >= 40 && c.mouseX() < 540 && c.mouseY() >= 40 && c.mouseY() < 100 && c.clicked()) {
                report("clicks", String.valueOf(++clicks));
            }
            // Nach drei Mal gehoert die Taste wieder dem Dialog.
            if (confirms < 3 && c.pressed("confirm")) {
                report("confirms", String.valueOf(++confirms));
            }
        }

        private void board(GameCanvas c) {
            c.rect(0, 0, c.width(), c.height(), "#063");
            c.text("Brett " + (int) c.width() + "x" + (int) c.height(), 10, 40, "#fff");
            if (c.clicked()) {
                report("local", Math.round(c.mouseX()) + "," + Math.round(c.mouseY()));
            }
        }

        @Override
        public boolean hasSaveFields() {
            return false;
        }

        @Override
        public Map<String, Object> state(Object target, boolean allFields) {
            return Map.of();
        }

        @Override
        public void apply(Object target, Map<String, Object> state) {
        }

        @Override
        public Object restore(Map<String, Object> state) {
            return this;
        }
    }
}
