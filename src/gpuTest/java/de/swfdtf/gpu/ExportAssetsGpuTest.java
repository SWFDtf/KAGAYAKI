package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.tools.StandaloneBuilder;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Exportiert ein Projekt mit eigener Schrift, Bildern, Ton, glTF und OBJ und vergleicht jedes Paket (vpak,
 * verschlüsselt, JAR) mit dem Lauf aus dem Projektordner; Bilder nach {@code build/export-assets/}.
 */
class ExportAssetsGpuTest {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final String KEY = "geheim-fuer-den-test";
    // Eine auffällige Systemschrift, nur zur Laufzeit kopiert (nicht im Repository).
    private static final Path FONT = Path.of("/System/Library/Fonts/Supplemental/Chalkduster.ttf");

    private static final String SCRIPT = """
            image wappen = "assets/images/wappen.png"

            object3d pyramide:
                mesh "pyramide.gltf"

            object3d platte:
                mesh "platte.obj"

            room3d raum:
                floor 8 8 texture "boden.png"
                spawn3d a pyramide at -1.2 0 0
                spawn3d b platte at 1.2 0 0
                camera3d move 0 1.2 4

            label start:
                scene bg_hof
                show eva at left
                show wappen at right
                play music thema
                play sound klick
                "{font=Titel.ttf}Eigene Schrift aus dem Paket 0123{/font}"
                hide eva
                hide wappen
                hide bg_hof
                scene3d raum
                "3D aus dem Paket."
            """;

    @Test
    void everyPackageLooksAndSoundsLikeTheProjectFolder(@TempDir Path temp) throws IOException {
        assumeTrue(Files.isRegularFile(FONT), "keine Testschrift");
        Path project = project(temp.resolve("projekt"), "");
        Path secret = project(temp.resolve("geheim"), ", \"vpakEncryptionKey\": \"" + KEY + "\"");
        StandaloneBuilder.build(project, temp.resolve("vpak"), null);
        StandaloneBuilder.build(secret, temp.resolve("crypt"), null);
        StandaloneBuilder.build(project, temp.resolve("jar"), null, StandaloneBuilder.ExportProfile.RELEASE, 0,
                new StandaloneBuilder.JarOptions(true, false));

        Shot loose = run(project, "", "ordner");
        for (String format : List.of("vpak", "crypt", "jar")) {
            Path out = temp.resolve(format);
            assertFalse(Files.exists(out.resolve("assets")), "Assets liegen lose im Export");
            Shot packed = run(out, format.equals("crypt") ? KEY : "", format);
            assertEquals(List.of(), packed.problems(), format);
            assertSame(loose.flat(), packed.flat(), format + " 2D");
            assertSame(loose.room(), packed.room(), format + " 3D");
        }
    }

    private record Shot(byte[] flat, byte[] room, List<String> problems) {
    }

    private static Shot run(Path directory, String key, String name) throws IOException {
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(directory)
                .headless(false).smokeTest(false).vpakKey(key).build();
        List<String> problems = new ArrayList<>();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.getApi().getLogger().addListener(entry -> {
                String text = entry.toString();
                if (text.matches("(?is).*(missing|fallback|not found|nicht gefunden|failed).*")) {
                    problems.add(text);
                }
            });
            app.initialize();
            GameRuntimeCoordinator host = (GameRuntimeCoordinator) app.getGameHost();
            ScriptSession session = GameplayDriver.start(app);
            session.getPreferencesState().setMasterVolume(0.0f);
            byte[] flat = shot(app, name + "-2d");
            for (String channel : new String[] {"music", "sound"}) {
                if (host.getAudioEngine().getChannel(channel).getAssetPath() == null) {
                    problems.add("kein Ton auf " + channel);
                }
            }
            session.getRuntime().advance();
            byte[] room = shot(app, name + "-3d");
            return new Shot(flat, room, problems);
        }
    }

    private static byte[] shot(EngineApplication app, String name) throws IOException {
        for (int frame = 0; frame < 240; frame++) {
            app.stepOnce(1.0 / 60.0);
        }
        byte[] rgba = ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();
        Path out = Path.of("build", "export-assets", name + ".png");
        Files.createDirectories(out.getParent());
        TextureManager.writePng(out, W, H, rgba);
        return rgba;
    }

    private static void assertSame(byte[] expected, byte[] actual, String what) {
        int different = 0;
        for (int i = 0; i < expected.length; i += 4) {
            if (Math.abs((expected[i] & 255) - (actual[i] & 255)) > 8
                    || Math.abs((expected[i + 1] & 255) - (actual[i + 1] & 255)) > 8
                    || Math.abs((expected[i + 2] & 255) - (actual[i + 2] & 255)) > 8) {
                different++;
            }
        }
        assertTrue(different < W * H / 2000, what + ": " + different + " abweichende Pixel");
    }

    private static Path project(Path root, String extra) throws IOException {
        for (String folder : new String[] {"fonts", "images/bg", "images/char", "audio/music", "audio/sfx", "models"}) {
            Files.createDirectories(root.resolve("assets/" + folder));
        }
        Files.writeString(root.resolve("project.vjava.json"),
                "{\"title\": \"Paket\", \"entryLabel\": \"start\"" + extra + "}");
        Files.writeString(root.resolve("main.vjava"), SCRIPT);
        Files.copy(FONT, root.resolve("assets/fonts/Titel.ttf"));
        image(root.resolve("assets/images/bg/bg_hof.png"), W, H, 0x205060);
        image(root.resolve("assets/images/char/eva.png"), 300, 600, 0xE0A040);
        image(root.resolve("assets/images/wappen.png"), 300, 300, 0xC02060);
        Files.write(root.resolve("assets/audio/music/thema.wav"), wav(30.0));
        Files.write(root.resolve("assets/audio/sfx/klick.wav"), wav(30.0));
        pyramid(root.resolve("assets/models"));
        Files.writeString(root.resolve("assets/models/platte.obj"), """
                mtllib platte.mtl
                v -0.5 0 0
                v 0.5 0 0
                v 0.5 1 0
                v -0.5 1 0
                vt 0 0
                vt 1 0
                vt 1 1
                vt 0 1
                usemtl bild
                f 1/1 2/2 3/3 4/4
                """);
        Files.writeString(root.resolve("assets/models/platte.mtl"), "newmtl bild\nKd 1 1 1\nmap_Kd platte.png\n");
        image(root.resolve("assets/models/platte.png"), 64, 64, 0x30C040);
        image(root.resolve("assets/images/boden.png"), 64, 64, 0x8090A0);
        return root;
    }

    /** glTF mit ausgelagertem {@code .bin} und ausgelagerter Textur. */
    private static void pyramid(Path models) throws IOException {
        ByteBuffer data = ByteBuffer.allocate(3 * 12 + 3 * 8).order(ByteOrder.LITTLE_ENDIAN);
        for (float value : new float[] {-0.6f, 0, 0, 0.6f, 0, 0, 0, 1.2f, 0, 0, 1, 1, 1, 0.5f, 0}) {
            data.putFloat(value);
        }
        Files.write(models.resolve("pyramide.bin"), data.array());
        image(models.resolve("pyramide.png"), 64, 64, 0xD0D030);
        Files.writeString(models.resolve("pyramide.gltf"), """
                {"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],
                 "meshes":[{"primitives":[{"attributes":{"POSITION":0,"TEXCOORD_0":1},"material":0}]}],
                 "materials":[{"pbrMetallicRoughness":{"baseColorTexture":{"index":0},"metallicFactor":0}}],
                 "textures":[{"source":0}],"images":[{"uri":"pyramide.png"}],
                 "buffers":[{"uri":"pyramide.bin","byteLength":60}],
                 "bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":36},
                                {"buffer":0,"byteOffset":36,"byteLength":24}],
                 "accessors":[{"bufferView":0,"componentType":5126,"count":3,"type":"VEC3",
                               "min":[-0.6,0,0],"max":[0.6,1.2,0]},
                              {"bufferView":1,"componentType":5126,"count":3,"type":"VEC2"}]}
                """);
    }

    private static void image(Path file, int width, int height, int rgb) throws IOException {
        byte[] rgba = new byte[width * height * 4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Schachbrett, damit ein Platzhalter oder ein falsches Bild auffällt.
                int color = (x / 50 + y / 50) % 2 == 0 ? rgb : (rgb >> 1) & 0x7F7F7F;
                int at = (y * width + x) * 4;
                rgba[at] = (byte) (color >> 16);
                rgba[at + 1] = (byte) (color >> 8);
                rgba[at + 2] = (byte) color;
                rgba[at + 3] = (byte) 255;
            }
        }
        TextureManager.writePng(file, width, height, rgba);
    }

    private static byte[] wav(double seconds) {
        int samples = (int) (8000 * seconds);
        ByteBuffer wav = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples * 2)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) 1).putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples * 2);
        return wav.array();
    }
}
