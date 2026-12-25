package io.github.swfdtf.androidprobe;

import android.view.MotionEvent;

import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.GameRuntimeCoordinator;

import java.util.HashMap;
import java.util.Map;

/**
 * Verteilt die Finger beim Aufsetzen: auf der begehbaren Buehne gehen sie direkt (mehrere gleichzeitig) an die
 * Engine, sonst ist einer davon die Maus der Oberflaeche. Die Zuordnung bleibt bis zum Abheben.
 */
final class TouchRouter {

    /** Die Maus-Seite des Hosts: action 0 = aufsetzen, 1 = loslassen, 2 = bewegen, 3 = abgebrochen. */
    interface Mouse {
        void touch(int action, float x, float y);
    }

    /** Alle Finger eines Ereignisses, im UI-Thread kopiert. */
    record Sample(int action, int index, int[] ids, float[] x, float[] y) {
        static Sample of(MotionEvent event) {
            int count = event.getPointerCount();
            int[] ids = new int[count];
            float[] x = new float[count];
            float[] y = new float[count];
            for (int i = 0; i < count; i++) {
                ids[i] = event.getPointerId(i);
                x[i] = event.getX(i);
                y[i] = event.getY(i);
            }
            return new Sample(event.getActionMasked(), event.getActionIndex(), ids, x, y);
        }
    }

    private static final class Finger {
        private final float startX;
        private final float startY;
        private boolean moved;

        private Finger(float x, float y) {
            startX = x;
            startY = y;
        }
    }

    private final Map<Integer, Finger> stage = new HashMap<>();
    private final float slop;
    private int mouse = -1;

    /** @param slop Pixel, die ein Finger beim Antippen wackeln darf */
    TouchRouter(float slop) {
        this.slop = slop;
    }

    void handle(Sample sample, GameRuntimeCoordinator game, Rect2f viewport, float width, float height, Mouse ui) {
        int action = sample.action();
        if (action == MotionEvent.ACTION_CANCEL) {
            stage.clear();
            game.releaseStageTouches();
            if (mouse >= 0) {
                mouse = -1;
                ui.touch(3, 0, 0);
            }
            return;
        }
        for (int i = 0; i < sample.ids().length; i++) {
            boolean acts = i == sample.index();
            int id = sample.ids()[i];
            float x = sample.x()[i];
            float y = sample.y()[i];
            float logicalX = (x - viewport.x()) / viewport.width() * width;
            float logicalY = (y - viewport.y()) / viewport.height() * height;
            if (acts && (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN)) {
                if (game.stageTakesTouch(logicalX, logicalY)) {
                    stage.put(id, new Finger(x, y));
                    game.stageTouch(id + 1L, Stage3DInput.Phase.DOWN, logicalX, logicalY);
                } else if (mouse < 0) {
                    mouse = id;
                    ui.touch(0, x, y);
                }
                continue;
            }
            boolean up = acts && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP);
            Finger finger = stage.get(id);
            if (finger != null) {
                // Wackeln unterhalb der Schwelle ist noch ein Antippen.
                finger.moved |= Math.hypot(x - finger.startX, y - finger.startY) > slop;
                if (!finger.moved) {
                    logicalX = (finger.startX - viewport.x()) / viewport.width() * width;
                    logicalY = (finger.startY - viewport.y()) / viewport.height() * height;
                }
                if (up) {
                    stage.remove(id);
                    game.stageTouch(id + 1L, Stage3DInput.Phase.UP, logicalX, logicalY);
                } else if (finger.moved) {
                    game.stageTouch(id + 1L, Stage3DInput.Phase.MOVE, logicalX, logicalY);
                }
            } else if (id == mouse) {
                if (up) {
                    mouse = -1;
                    ui.touch(1, x, y);
                } else if (action == MotionEvent.ACTION_MOVE) {
                    ui.touch(2, x, y);
                }
            }
        }
    }
}
