package de.swfdtf.web.stream;

import de.swfdtf.platform.ChapterStreamLoader;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Testseite zu {@code #5520}: Spielt vier Kapitel mit fester Verweildauer durch und misst je Wechsel die Wartezeit;
 * danach als Gegenprobe ein Sprung in ein nicht vorgeladenes Kapitel.
 */
public final class ChapterStreamPage {

    static final int CHAPTERS = 4;
    static final int FILES = 4;
    static final int FILE_BYTES = 1_500_000;
    private static final int DWELL_MILLIS = 8_000;

    private final StringBuilder out = new StringBuilder();
    private final List<List<String>> chapters = new ArrayList<>();
    private ChapterStreamLoader loader;

    private ChapterStreamPage() {
        for (int c = 0; c < CHAPTERS; c++) {
            List<String> files = new ArrayList<>();
            for (int f = 0; f < FILES; f++) {
                files.add("chapters/" + c + "/" + f + ".bin");
            }
            chapters.add(files);
        }
        loader = new ChapterStreamLoader(chapters, new WebAssetSource());
    }

    /**
     * Startet den Durchlauf.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        new ChapterStreamPage().play(0);
    }

    private void play(int chapter) {
        double before = now();
        loader.enter(chapter, () -> {
            line("wait" + chapter, now() - before);
            line("resident" + chapter, loader.residentBytes());
            after(DWELL_MILLIS, () -> {
                if (chapter + 1 < CHAPTERS) {
                    play(chapter + 1);
                } else {
                    control();
                }
            });
        }, this::fail);
    }

    // Gegenprobe: Kapitel 0 betreten und sofort in Kapitel 2 springen, das nie vorgeladen wurde.
    private void control() {
        loader = new ChapterStreamLoader(chapters, new WebAssetSource());
        loader.enter(0, () -> {
        }, this::fail);
        double before = now();
        loader.enter(2, () -> {
            line("jump", now() - before);
            publish(out.toString());
        }, this::fail);
    }

    private void fail(String message) {
        out.append("error=").append(message).append('\n');
        publish(out.toString());
    }

    private void line(String key, double value) {
        out.append(key).append('=').append(value).append('\n');
    }

    @JSFunctor
    private interface Timer extends JSObject {
        void fire();
    }

    @JSBody(params = {"millis", "timer"}, script = "setTimeout(timer, millis);")
    private static native void after(int millis, Timer timer);

    @JSBody(script = "return performance.now();")
    private static native double now();

    @JSBody(params = "text", script = "document.body.dataset.result = text;")
    private static native void publish(String text);
}
