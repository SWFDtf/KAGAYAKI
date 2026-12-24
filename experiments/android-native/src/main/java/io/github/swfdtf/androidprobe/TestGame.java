package io.github.swfdtf.androidprobe;

import android.graphics.Color;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/** Feste Szene ohne Engine: prueft Darstellung, Menue und Lebenszyklus ({@code --ez testszene true}). */
public final class TestGame implements Game {

    private static final String CHARS = "assets/images/char/";

    private static final String BACKGROUND = "assets/images/bg/bg_wald.png";

    private int step;
    private int chosen = -1;

    @Override
    public void update(double dt) {
    }

    @Override
    public void advance() {
        step = step == 0 ? 1 : 0;
        Log.i("Probe", "TEST weiter, Schritt " + step);
    }

    @Override
    public void choose(int index) {
        chosen = index;
        step = 2;
        Log.i("Probe", "TEST gewaehlt " + index);
    }

    @Override
    public View view() {
        List<Sprite> sprites = new ArrayList<>();
        sprites.add(sprite(CHARS + "koenigin_mutter.png", 0.15f));
        for (String layer : new String[] {"sw_base", "sw_kleid_alltag", "sw_zustand_gesund", "sw_mouth_closed"}) {
            sprites.add(sprite(CHARS + layer + ".png", 0.85f));
        }
        // Zuschnitt (linke obere Haelfte des Bilds) und daneben dasselbe gespiegelt.
        sprites.add(new Sprite(BACKGROUND, 60f, 40f, 400f, 225f, 1f, 0f, 0f, 0f, 0f, 0f, 0.5f, 0.5f));
        sprites.add(new Sprite(BACKGROUND, 480f, 40f, 400f, 225f, 1f, 0f, 0f, 0f, 0.5f, 0f, -0.5f, 0.5f));
        List<Option> options = new ArrayList<>();
        String text = "Es war einmal mitten im Winter, und die Schneeflocken fielen wie Federn vom Himmel herab. "
                + "Da saß eine Königin an einem Fenster, das einen Rahmen von schwarzem Ebenholz hatte, und nähte. "
                + "Umbruchprobe: Donaudampfschifffahrtsgesellschaftskapitänsmützenabzeichen. (Tippen: Menü)";
        if (step == 1) {
            text = "Was soll Schneewittchen tun?";
            options.add(new Option(0, "In den Wald laufen", true));
            options.add(new Option(1, "Bei den sieben Zwergen anklopfen", true));
            options.add(new Option(2, "Den Apfel essen (gesperrt)", false));
        } else if (step == 2) {
            text = "Gewählt wurde Option " + (chosen + 1) + ". (Tippen: zurück)";
        }
        return new View(BACKGROUND, sprites, "Erzählerin", Color.rgb(210, 168, 255), text,
                false, options, null, false);
    }

    private static Sprite sprite(String asset, float xalign) {
        // Wie die Engine: 600x960 in der Flaeche 1920x1080, unten buendig.
        float x = xalign * (1920f - 600f);
        float y = 1080f - 960f;
        return new Sprite(asset, x, y, 600f, 960f, 1f, 0f, x, y, 0f, 0f, 1f, 1f);
    }
}
