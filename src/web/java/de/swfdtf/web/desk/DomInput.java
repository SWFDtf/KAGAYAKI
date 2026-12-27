package de.swfdtf.web.desk;

import de.swfdtf.core.InputManager;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.util.ArrayDeque;
import java.util.Queue;

/** Maus, Finger und Tastatur der Leinwand als Ereignisse des {@link InputManager}, je Bild eines. */
final class DomInput {

    @JSFunctor
    private interface Listener extends JSObject {
        void event(int type, double x, double y, int code);
    }

    private static final int MOVE = 0;
    private static final int DOWN = 1;
    private static final int UP = 2;
    private static final int WHEEL = 3;
    private static final int KEY_DOWN = 4;
    private static final int KEY_UP = 5;
    private static final int CHAR = 6;

    private final boolean[] buttons = new boolean[15];
    private final float[] axes = new float[6];
    private final Queue<double[]> events = new ArrayDeque<>();

    DomInput(String canvasId) {
        listen(canvasId, (type, x, y, code) -> events.add(new double[] {type, x, y, code}));
    }

    /** Vor {@code completeFrameInput}: Bewegungen bis zum nächsten Druck oder Loslassen, dann dieses. */
    void apply(InputManager input) {
        double[] event;
        while ((event = events.poll()) != null) {
            int type = (int) event[0];
            int code = (int) event[3];
            switch (type) {
                case MOVE -> input.onCursorPos(event[1], event[2]);
                case WHEEL -> input.onScroll(0, event[2]);
                case CHAR -> input.onChar(code);
                case DOWN, UP -> {
                    input.onCursorPos(event[1], event[2]);
                    input.onMouseButton(code, type == DOWN ? 1 : 0, 0);
                    return;
                }
                default -> {
                    input.onKey(code, 0, type == KEY_DOWN ? 1 : 0, 0);
                    return;
                }
            }
        }
    }

    /** Meldet das erste Gamepad mit Standardbelegung in der Tasten- und Achsenfolge von GLFW. */
    void pollGamepad(InputManager input) {
        int pressed = gamepad(axes);
        boolean connected = pressed >= 0;
        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = connected && (pressed & (1 << i)) != 0;
        }
        input.updateGamepadState(0, connected, connected ? buttons : null, connected ? axes : null);
    }

    // Liefert die gedrückten Tasten als Bits oder -1. Die Trigger sind im Browser Tasten (0..1), in GLFW Achsen (-1..1).
    @JSBody(params = "axes", script = """
            var pads = navigator.getGamepads ? navigator.getGamepads() : [];
            var pad = Array.prototype.find.call(pads, function (p) { return p && p.mapping === 'standard'; });
            if (!pad) { return -1; }
            var order = [0, 1, 2, 3, 4, 5, 8, 9, 16, 10, 11, 12, 15, 13, 14];
            var pressed = 0;
            for (var i = 0; i < order.length; i++) {
                if (pad.buttons[order[i]] && pad.buttons[order[i]].pressed) { pressed |= 1 << i; }
            }
            for (var a = 0; a < 4; a++) { axes[a] = pad.axes[a] || 0; }
            axes[4] = pad.buttons[6] ? pad.buttons[6].value * 2 - 1 : -1;
            axes[5] = pad.buttons[7] ? pad.buttons[7].value * 2 - 1 : -1;
            return pressed;
            """)
    private static native int gamepad(@JSByRef float[] axes);

    // Tasten als GLFW-Codes; die Seite ist die Leinwand, Zeiger in Leinwandpixeln.
    @JSBody(params = {"id", "listener"}, script = """
            var c = document.getElementById(id);
            var named = {Space: 32, Enter: 257, Escape: 256, Tab: 258, Backspace: 259, Delete: 261, Insert: 260,
                ArrowRight: 262, ArrowLeft: 263, ArrowDown: 264, ArrowUp: 265, PageUp: 266, PageDown: 267,
                Home: 268, End: 269, ShiftLeft: 340, ControlLeft: 341, AltLeft: 342, ShiftRight: 344,
                ControlRight: 345, AltRight: 346, Comma: 44, Minus: 45, Period: 46, Slash: 47};
            function key(e) {
                if (e.code in named) return named[e.code];
                if (/^Key[A-Z]$/.test(e.code)) return e.code.charCodeAt(3);
                if (/^Digit[0-9]$/.test(e.code)) return e.code.charCodeAt(5);
                if (/^F[0-9]+$/.test(e.code)) return 289 + Number(e.code.substring(1));
                return -1;
            }
            function pointer(type, e) {
                var r = c.getBoundingClientRect();
                listener(type, (e.clientX - r.left) * c.width / r.width, (e.clientY - r.top) * c.height / r.height,
                    e.button === 2 ? 1 : e.button === 1 ? 2 : 0);
            }
            c.style.touchAction = 'none';
            c.addEventListener('pointermove', function (e) { pointer(0, e); });
            c.addEventListener('pointerdown', function (e) { c.setPointerCapture(e.pointerId); pointer(1, e); });
            c.addEventListener('pointerup', function (e) { pointer(2, e); });
            c.addEventListener('contextmenu', function (e) { e.preventDefault(); });
            c.addEventListener('wheel', function (e) { e.preventDefault(); listener(3, 0, -e.deltaY / 100, 0); },
                {passive: false});
            window.addEventListener('keydown', function (e) {
                var k = key(e);
                if (k >= 0) { e.preventDefault(); listener(4, 0, 0, k); }
                if (e.key.length === 1 && !e.ctrlKey && !e.metaKey) listener(6, 0, 0, e.key.codePointAt(0));
            });
            window.addEventListener('keyup', function (e) { var k = key(e); if (k >= 0) listener(5, 0, 0, k); });
            """)
    private static native void listen(String id, Listener listener);
}
