package de.swfdtf.vjava.plugin;

import com.intellij.codeInsight.daemon.GutterMark;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.editor.markup.GutterIconRenderer;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.TestActionEvent;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.assets.AudioPreviewPlayer;

import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Acceptance test of #5354: clicking the audio icon plays the referenced file on the real sound device.
 */
public class AssetGutterIconProviderTest extends BasePlatformTestCase {

    private static final int FRAMES = 12_345;

    @Override
    protected String getTestDataPath() {
        return System.getProperty("kagayaki.root");
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            AudioPreviewPlayer.stop();
        } finally {
            super.tearDown();
        }
    }

    public void testClickOnAudioIconPlaysTheReferencedFile() throws Exception {
        add("project.vjava.json", "{}".getBytes());
        add("assets/audio/still.wav", silentWav(FRAMES));
        myFixture.copyFileToProject("demo/project/assets/images/char/jaeger.png", "assets/jaeger.png");
        myFixture.configureByText("main.vjava", """
                image jaeger = "assets/jaeger.png"
                label start:
                    show jaeger
                    play music "assets/audio/still.wav"
                    play music "assets/audio/fehlt.wav"
                    "kein/pfad.wavx"
                    return
                """);
        List<GutterMark> gutters = myFixture.findAllGutters().stream()
                .filter(g -> g.getTooltipText() != null && g.getTooltipText().contains(".")
                        && !g.getTooltipText().startsWith("Start")).toList();
        assertEquals(List.of("Play still.wav"), gutters.stream().map(GutterMark::getTooltipText)
                .filter(t -> t.startsWith("Play")).toList());
        // image definition path and 'show jaeger'
        assertEquals(2, gutters.stream().filter(g -> g.getTooltipText().equals("jaeger.png")).count());

        GutterIconRenderer play = (GutterIconRenderer) gutters.stream()
                .filter(g -> g.getTooltipText().startsWith("Play")).findFirst().orElseThrow();
        Clip clip = click(play);
        assertEquals(FRAMES * 4L, clip.getFrameLength() * 4L);
        long end = System.currentTimeMillis() + 5_000;
        while (clip.getLongFramePosition() == 0 && System.currentTimeMillis() < end) {
            Thread.sleep(5);
        }
        assertTrue("sound device did not consume frames", clip.getLongFramePosition() > 0);
    }

    public void testOggIsDecodedByTheEngine() throws Exception {
        Path ogg = Path.of(getTestDataPath(), "src/e2eTest/resources/e2e/f04/shared_ogg/theme_440hz.ogg");
        add("assets/theme.ogg", Files.readAllBytes(ogg));
        add("project.vjava.json", "{}".getBytes());
        var file = myFixture.getTempDirFixture().getFile("assets/theme.ogg");
        // the engine build is found from the IDE project, which in the test is not inside the engine
        System.setProperty("vjava.engine.dir", getTestDataPath());
        var started = AudioPreviewPlayer.play(getProject(), file);
        PlatformTestUtil.waitWithEventsDispatching("ogg did not start", started::isDone, 60);
        Clip clip = started.get();
        if (clip.isControlSupported(BooleanControl.Type.MUTE)) {
            ((BooleanControl) clip.getControl(BooleanControl.Type.MUTE)).setValue(true);
        }
        assertTrue(clip.getFrameLength() > 0);
    }

    private Clip click(GutterIconRenderer renderer) throws Exception {
        AnAction action = renderer.getClickAction();
        assertNotNull(action);
        AnActionEvent event = TestActionEvent.createTestEvent(action);
        action.actionPerformed(event);
        PlatformTestUtil.waitWithEventsDispatching("nothing is played",
                () -> AudioPreviewPlayer.current() != null, 20);
        return AudioPreviewPlayer.current();
    }

    private void add(String path, byte[] bytes) throws IOException {
        var file = myFixture.getTempDirFixture().createFile(path);
        com.intellij.openapi.application.WriteAction.runAndWait(() -> file.setBinaryContent(bytes));
    }

    private static byte[] silentWav(int frames) {
        ByteBuffer wav = ByteBuffer.allocate(44 + frames * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes()).putInt(36 + frames * 2).put("WAVEfmt ".getBytes()).putInt(16);
        wav.putShort((short) 1).putShort((short) 1).putInt(44_100).putInt(88_200);
        wav.putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(frames * 2);
        return wav.array();
    }
}
