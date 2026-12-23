package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sticky-Scroll, Breadcrumb, Inlay-Hints, Hover-Vorschau und Code-Lens ({@code #1255}–{@code #1258}, #1260). */
class EditorAnnotationsTest {

    private static SmartCodeTextArea editor(String text) {
        SmartCodeTextArea editor = new SmartCodeTextArea();
        editor.layout(new Rect2f(0, 0, 800, 360));
        editor.setFocused(true);
        editor.setText(text);
        return editor;
    }

    private static void click(UiNode node, Rect2f r) {
        node.dispatchMouseDown(r.x() + 2, r.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        node.dispatchMouseUp(r.x() + 2, r.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    private static String deepScript() {
        StringBuilder s = new StringBuilder("label kapitel:\n    if mut:\n        menu:\n            \"Weiter\":\n");
        for (int i = 0; i < 600; i++) {
            s.append("                \"Zeile ").append(i).append("\"\n");
        }
        return s.append("label ende:\n    return\n").toString();
    }

    @Test
    void stickyHeadersKeepLabelIfAndMenuClickableAtLine480() {
        SmartCodeTextArea editor = editor(deepScript());
        editor.revealLine(479);
        List<ScriptOutline.Block> headers = editor.stickyHeader().headers();
        assertEquals(List.of("label kapitel", "if mut", "menu", "\"Weiter\""),
                headers.stream().map(ScriptOutline.Block::name).toList());
        for (int i = 0; i < headers.size(); i++) {
            assertEquals(i * 18.0f, editor.stickyHeader().headerBounds(i).y(), "oben fixiert");
        }
        click(editor, editor.stickyHeader().headerBounds(2));
        assertEquals(2, editor.caretLine(), "Klick auf menu springt dorthin");
    }

    @Test
    void breadcrumbShowsPathAndSwitchingSiblingLabelCentersEditor() {
        StringBuilder s = new StringBuilder("label a:\n    \"A\"\n");
        for (int i = 0; i < 100; i++) {
            s.append("    \"x\"\n");
        }
        s.append("label b:\n    \"B\"\n");
        for (int i = 0; i < 100; i++) {
            s.append("    \"y\"\n");
        }
        SmartCodeTextArea editor = editor(s.toString());
        editor.revealLine(1);
        BreadcrumbBar bar = new BreadcrumbBar(editor, "story.vjava");
        bar.layout(new Rect2f(0, -22, 800, 22));
        assertEquals(List.of("story.vjava", "label a", "\"A\""), bar.segments());

        click(bar, bar.segmentBounds(1));
        assertTrue(bar.isOpen());
        click(bar, bar.entryBounds(1));

        assertEquals(102, editor.caretLine());
        assertEquals(102 - 10, editor.topRow(), "Label steht in der Mitte");
        assertEquals("label b", bar.segments().get(1));
    }

    private static long checksum(String text) {
        CRC32 crc = new CRC32();
        crc.update(text.getBytes(StandardCharsets.UTF_8));
        return crc.getValue();
    }

    static void writeAssets(Path root) throws IOException {
        Path images = Files.createDirectories(root.resolve("assets/images"));
        Files.write(images.resolve("bg_cafe_rain.png"), png(1920, 1080));
        Path voice = Files.createDirectories(root.resolve("assets/voice"));
        ByteBuffer wav = ByteBuffer.allocate(44 + 22400 * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + 44800)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(44800);
        Files.write(voice.resolve("hallo.wav"), wav.array());
    }

    private static byte[] png(int w, int h) throws IOException {
        java.io.ByteArrayOutputStream raw = new java.io.ByteArrayOutputStream();
        try (java.util.zip.DeflaterOutputStream z = new java.util.zip.DeflaterOutputStream(raw)) {
            byte[] row = new byte[1 + w * 4];
            for (int y = 0; y < h; y++) {
                z.write(row);
            }
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 26, '\n'});
        chunk(out, "IHDR", ByteBuffer.allocate(13).putInt(w).putInt(h).put((byte) 8).put((byte) 6).array());
        chunk(out, "IDAT", raw.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(java.io.ByteArrayOutputStream out, String type, byte[] data) throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        out.write(ByteBuffer.allocate(4).putInt(data.length).array());
        out.write(name);
        out.write(data);
        out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }

    @Test
    void inlayHintsAreVirtualAndTogglingKeepsCountAndChecksum(@TempDir Path root) throws IOException {
        writeAssets(root);
        String source = "define score = 3\nimage bg cafe = \"assets/images/bg_cafe_rain.png\"\n"
                + "label a:\n    voice \"assets/voice/hallo.wav\"\n";
        SmartCodeTextArea editor = editor(source);
        int length = editor.length();
        long sum = checksum(editor.getText());
        EditorInlayHints.AssetProbe probe = EditorInlayHints.AssetProbe.files(root);
        editor.setInlayHints(text -> EditorInlayHints.compute(text, probe));
        assertEquals(List.of("$score: int", "[1920x1080]", "[2.8s]"),
                editor.inlayHints().stream().map(EditorInlayHints.Hint::label).toList());
        assertEquals(length, editor.length());
        assertEquals(sum, checksum(editor.getText()));
        float shifted = editor.caretRect(source.indexOf('\n')).x();

        editor.setInlayHintsEnabled(false);

        assertTrue(editor.inlayHints().isEmpty());
        assertEquals(length, editor.length());
        assertEquals(sum, checksum(editor.getText()));
        float plain = editor.caretRect(source.indexOf('\n')).x();
        assertEquals(("$score: int".length() + 1) * 8.0f, shifted - plain, "Hinweis verschiebt nur die Anzeige");
    }

    @Test
    void codeLensShowsCountsAndClickStartsAtThatLabel() {
        String source = "label start:\n    \"eins zwei drei\"\n    jump ziel\nlabel ziel:\n    \"Hallo Welt\"\n"
                + "    jump ziel\n";
        SmartCodeTextArea editor = editor(source);
        AtomicReference<String> started = new AtomicReference<>();
        editor.setCodeLenses(text -> EditorCodeLens.compute(text, List.of()), started::set);
        assertEquals("2 Referenzen | Ab hier testen | 2 Wörter", editor.codeLenses().get(1).title());

        click(editor, editor.testActionBounds("ziel"));

        assertEquals("ziel", started.get());
        assertEquals(source, editor.getText(), "Metazeile ist nicht Teil des Texts");
        assertEquals(0, editor.caret());
        float y = editor.caretRect(source.indexOf("label ziel")).y();
        assertEquals(y - 18.0f, editor.testActionBounds("ziel").y(), "Metazeile direkt über der Deklaration");
    }

    /** Sink ohne GPU: Upload gilt sofort als erledigt. */
    private static AsyncImageStreamer headlessStreamer() {
        return new AsyncImageStreamer(new AsyncImageStreamer.TextureSink() {
            @Override
            public CompletableFuture<AsyncImageStreamer.GpuImage> upload(String n, int w, int h, byte[] rgba) {
                return CompletableFuture.completedFuture(uploadNow(n, w, h, rgba));
            }

            @Override
            public AsyncImageStreamer.GpuImage uploadNow(String n, int w, int h, byte[] rgba) {
                return new AsyncImageStreamer.GpuImage() {
                    @Override
                    public int textureId() {
                        return 1;
                    }

                    @Override
                    public int width() {
                        return w;
                    }

                    @Override
                    public int height() {
                        return h;
                    }

                    @Override
                    public void dispose() {
                    }
                };
            }

            @Override
            public void processFrame() {
            }
        }, 2, 64L << 20, 240);
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }

    @Test
    void hoverLoadsCachedThumbnailAsynchronouslyWithin15Millis(@TempDir Path root) throws Exception {
        writeAssets(root);
        String source = "scene bg_cafe_rain\ndefine e = Character(\"Eve\", color=\"#ff0\")\n"
                + "play sound \"assets/voice/hallo.wav\"\nlabel a:\n    e \"Hallo\"\n";
        AtomicReference<Long> now = new AtomicReference<>(0L);
        try (AsyncImageStreamer streamer = headlessStreamer()) {
            HoverPreviewPopover popover = new HoverPreviewPopover(streamer,
                    new HoverPreviewResolver(root, List.of(source)), Runnable::run, now::get);
            int at = source.indexOf("bg_cafe_rain") + 3;
            popover.pointAt(source, at, 10, 10);
            AsyncImageStreamer.Entry entry = popover.thumbnail().orElseThrow();
            for (int i = 0; i < 500 && entry.state() == AsyncImageStreamer.State.LOADING; i++) {
                streamer.beginFrame();
                popover.pointAt(source, at, 10, 10);
                Thread.sleep(10);
            }
            assertEquals(AsyncImageStreamer.State.READY, entry.state());
            assertTrue(popover.shown().isEmpty(), "erst nach Verweildauer");
            now.set(HoverPreviewPopover.DWELL_NANOS);
            assertTrue(popover.shown().isPresent());

            popover.pointAt(source, 0, 10, 10);
            long start = System.nanoTime();
            popover.pointAt(source, at, 10, 10);
            AsyncImageStreamer.State state = popover.thumbnail().orElseThrow().state();
            long nanos = System.nanoTime() - start;
            assertEquals(AsyncImageStreamer.State.READY, state);
            if (quietMachine()) {
                assertTrue(nanos < 15_000_000L, "gecachte Miniatur in " + nanos + " ns");
            }

            popover.pointAt(source, source.indexOf("hallo.wav"), 10, 10);
            assertEquals(2.8, popover.waveform().orElseThrow().join().seconds(), 0.001);
            HoverPreviewResolver resolver = new HoverPreviewResolver(root, List.of(source));
            assertEquals(HoverPreviewResolver.Kind.CHARACTER,
                    resolver.resolve(source, source.indexOf("e \"Hallo")).orElseThrow().kind());
            List<String> card = new ArrayList<>(resolver.resolve(source, source.indexOf("a:")).orElseThrow().lines());
            assertEquals(List.of("e \"Hallo\""), card);
        }
    }
}
