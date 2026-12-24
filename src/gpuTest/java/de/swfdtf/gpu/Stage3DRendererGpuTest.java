package de.swfdtf.gpu;

import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.stage3d.Gl3;
import de.swfdtf.graphics.stage3d.LwjglGl3;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import de.swfdtf.graphics.stage3d.render.ProjectStage3DAssets;
import de.swfdtf.graphics.stage3d.render.Stage3DRenderer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Pixelpruefungen der 3D-Buehne auf echtem OpenGL 3.3; schreibt eine Beispielszene nach build/stage3d/. */
class Stage3DRendererGpuTest {

    private static final int W = 640;
    private static final int H = 360;
    private static long window;

    @BeforeAll
    static void context() {
        assumeTrue(GLFW.glfwInit(), "GLFW nicht verfuegbar");
        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT, GLFW.GLFW_TRUE);
        window = GLFW.glfwCreateWindow(64, 64, "stage3d", MemoryUtil.NULL, MemoryUtil.NULL);
        assumeTrue(window != MemoryUtil.NULL, "Kein GL-Kontext");
        GLFW.glfwMakeContextCurrent(window);
        GL.createCapabilities();
    }

    @AfterAll
    static void destroy() {
        if (window != 0) {
            GLFW.glfwDestroyWindow(window);
        }
        GLFW.glfwTerminate();
    }

    /** Ziel ohne Tiefenpuffer wie in der 2D-Pipeline. */
    private static final class Target {
        final int texture = GL11.glGenTextures();
        final int framebuffer = GL30.glGenFramebuffers();

        Target() {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                    (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    texture, 0);
        }

        byte[] render(Stage3DRenderer renderer, Stage3D stage) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
            GL11.glViewport(0, 0, W, H);
            renderer.render(stage);
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
            ByteBuffer buffer = MemoryUtil.memAlloc(W * H * 4);
            GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
            byte[] flipped = new byte[W * H * 4];
            for (int y = 0; y < H; y++) {
                buffer.get((H - 1 - y) * W * 4, flipped, y * W * 4, W * 4);
            }
            MemoryUtil.memFree(buffer);
            return flipped;
        }
    }

    private static int[] pixel(byte[] image, int x, int y) {
        int at = (y * W + x) * 4;
        return new int[] {image[at] & 0xff, image[at + 1] & 0xff, image[at + 2] & 0xff};
    }

    private static int brightness(int[] rgb) {
        return rgb[0] + rgb[1] + rgb[2];
    }

    private static Object3D object(String name, Object3D.Shape shape, float x, float y, float z, String color,
                                   String texture) {
        return new Object3D(name, shape, "", x, y, z, texture, color, 1, 1, true, false, 1, "", "");
    }

    /** Kamera von schraeg oben, Sonne von links oben. */
    private static Stage3D base() {
        Stage3D stage = new Stage3D();
        stage.cameraPosition().set(0, 4, 6);
        stage.setCameraAngles(0, -33);
        stage.setSun(new Stage3D.Sun(1, -1, -0.4f, "#ffffff", 1, true));
        stage.setSky("#2040c0", "");
        stage.define(object("boden", Object3D.Shape.PLANE, 30, 0, 30, "#c0c0c0", ""));
        stage.spawn("b", "boden", 0, 0, 0);
        return stage;
    }

    @Test
    void drawsColourDepthShadowFogAndRestoresState(@TempDir Path project) throws IOException {
        Target target = new Target();
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null));
        Stage3D stage = base();
        stage.define(object("rot", Object3D.Shape.BOX, 1.5f, 1.5f, 1.5f, "#e02020", ""));
        stage.spawn("r", "rot", 0, 0, 0);

        // Fremder Zustand, der unveraendert bleiben muss.
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(0, 0, W, H);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glClearColor(0.25f, 0.5f, 0.75f, 1);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        int before1 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        byte[] image = target.render(renderer, stage);
        assertEquals(GL13.GL_TEXTURE1, GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE));
        assertEquals(before1, GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D));
        assertTrue(GL11.glIsEnabled(GL11.GL_BLEND));
        assertTrue(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST));
        assertTrue(!GL11.glIsEnabled(GL11.GL_DEPTH_TEST) && !GL11.glIsEnabled(GL11.GL_CULL_FACE));
        assertEquals(GL11.GL_ONE, GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_SRC_RGB));
        assertEquals(GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_DST_ALPHA));
        assertEquals(0, GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM));
        assertEquals(0, GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING));
        assertEquals(target.framebuffer, GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING));
        float[] clear = new float[4];
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clear);
        assertArrayEquals(new float[] {0.25f, 0.5f, 0.75f, 1}, clear, 0.01f);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);

        int[] sky = pixel(image, W / 2, 5);
        assertArrayEquals(new int[] {32, 64, 192}, sky, "Himmel in der angegebenen Farbe");
        int[] box = pixel(image, W / 2, H / 2);
        assertTrue(box[0] > 100 && box[1] < 80 && box[2] < 80, "Quader sichtbar und rot");
        // Schatten liegt rechts vom Quader (Licht faellt nach +X): Bodenpunkte (-1,5 0 0) und (1,5 0 0).
        int[] lit = pixel(image, W / 2 - 53, H / 2 + 3);
        int[] shaded = pixel(image, W / 2 + 53, H / 2 + 3);
        assertTrue(brightness(lit) > brightness(shaded) + 150, "Schatten dunkler: " + brightness(lit) + " / "
                + brightness(shaded));

        stage.setSun(new Stage3D.Sun(1, -1, -0.4f, "#ffffff", 1, false));
        byte[] noShadow = target.render(renderer, stage);
        assertEquals(brightness(lit), brightness(pixel(noShadow, W / 2 + 53, H / 2 + 3)), 6);
        stage.setSun(new Stage3D.Sun(1, -1, -0.4f, "#ffffff", 1, true));

        // Verdeckung nach Tiefe: die gruene Wand hinter dem Quader wird zuletzt gezeichnet.
        stage.define(object("gruen", Object3D.Shape.BOX, 5, 3, 0.5f, "#20c020", ""));
        stage.spawn("g", "gruen", 0, 0, -3);
        byte[] behind = target.render(renderer, stage);
        assertTrue(pixel(behind, W / 2, H / 2)[0] > 100, "Quader bleibt vor der Wand");
        stage.instance("g").position().set(0, 0, 2);
        byte[] front = target.render(renderer, stage);
        assertTrue(pixel(front, W / 2, H / 2)[1] > pixel(front, W / 2, H / 2)[0] + 50, "Wand verdeckt den Quader");
        stage.remove("g");

        // Nebel zieht die Farbe zur Nebelfarbe, fern staerker als nah.
        stage.setFog("#ffff00", 0.15f);
        byte[] fog = target.render(renderer, stage);
        int[] near = pixel(fog, W / 2 - 110, H - 5);
        int[] far = pixel(fog, W / 2 - 110, 100);
        int[] clearFar = pixel(image, W / 2 - 110, 100);
        assertTrue(far[2] < clearFar[2] - 40, "Nebel nimmt Blau weg");
        assertTrue(far[2] < near[2], "Fern mehr Nebel als nah");
        stage.setFog("#ffff00", 0);

        // Punktlicht faerbt seine Umgebung.
        stage.setLight(new Stage3D.PointLight("l", -2.5f, 0.6f, 1, "#0000ff", 3, 3));
        byte[] point = target.render(renderer, stage);
        assertTrue(pixel(point, W / 2 - 110, H / 2 + 20)[2] > pixel(image, W / 2 - 110, H / 2 + 20)[2] + 20);

        renderer.dispose();
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
    }

    @Test
    void texturesKeepOrientationAndSizeAndGltfAndPanoramaLoad(@TempDir Path project) throws IOException {
        Files.createDirectories(project.resolve("assets/images"));
        // 2x2 je Meter: oben rot/gruen, unten blau/weiss.
        TextureManager.writePng(project.resolve("assets/images/vier.png"), 2, 2, rgba(
                0xff0000, 0x00ff00, 0x0000ff, 0xffffff));
        TextureManager.writePng(project.resolve("assets/images/himmel.png"), 4, 2, rgba(
                0xff00ff, 0xff00ff, 0xff00ff, 0xff00ff, 0x000000, 0x000000, 0x000000, 0x000000));
        Files.createDirectories(project.resolve("modelle"));
        Files.write(project.resolve("modelle/dreieck.glb"), triangleGlb());
        List<String> warnings = new ArrayList<>();
        Target target = new Target();
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null),
                warnings::add);
        Stage3D stage = new Stage3D();
        stage.cameraPosition().set(0, 1, 2.5f);
        stage.setSun(new Stage3D.Sun(0, 0, -1, "#ffffff", 1, false));
        stage.setAmbientHex("#000000");
        stage.setSky("#000000", "himmel.png");
        stage.define(object("tafel", Object3D.Shape.BOX, 2, 2, 0.1f, "#ffffff", "vier.png"));
        stage.spawn("t", "tafel", 0, 0, 0);
        byte[] image = target.render(renderer, stage);
        // Zwei Kacheln je Richtung (2 m): oben links beginnt jede Kachel mit Rot.
        int[] topLeft = pixel(image, 250, 110);
        int[] topRight = pixel(image, 300, 110);
        int[] bottomLeft = pixel(image, 250, 150);
        assertTrue(topLeft[0] > 180 && topLeft[1] < 80, "oben links rot");
        assertTrue(topRight[1] > 180 && topRight[0] < 80, "oben rechts gruen");
        assertTrue(bottomLeft[2] > 180 && bottomLeft[0] < 80, "unten links blau");
        int[] repeated = pixel(image, 340, 110);
        assertTrue(repeated[0] > 180 && repeated[1] < 80, "zweite Kachel beginnt wieder rot");
        int[] sky = pixel(image, 20, 20);
        assertTrue(sky[0] > 180 && sky[2] > 180 && sky[1] < 60, "Panorama oben magenta");

        stage.clear();
        stage.define(new Object3D("d", Object3D.Shape.MESH, "modelle/dreieck.glb", 1, 1, 1, "", "#ffffff", 1, 1,
                true, false, 1, "", ""));
        stage.spawn("d1", "d", 0, 0, 0);
        byte[] model = target.render(renderer, stage);
        // Knoten verschiebt das Dreieck um 1 m nach oben, Materialfarbe ist gruen.
        int[] inside = pixel(model, W / 2, H / 2 - 50);
        assertTrue(inside[1] > 150 && inside[0] < 80, "glTF-Dreieck mit Knotenlage und Farbe");
        assertTrue(warnings.isEmpty(), warnings.toString());

        stage.define(new Object3D("weg", Object3D.Shape.MESH, "fehlt.glb", 1, 1, 1, "", "#ffffff", 1, 1, true,
                false, 1, "", ""));
        stage.spawn("w", "weg", 1.5f, 0, 0);
        target.render(renderer, stage);
        target.render(renderer, stage);
        assertEquals(1, warnings.size(), "fehlendes Modell wird genau einmal gemeldet");
        renderer.dispose();
    }

    /** Ohne Gleitkommaziele (GLES 3.0 ohne Erweiterung) speichert die Szene sRGB in RGBA8. */
    @Test
    void floatAndByteTargetsShadeAlikeAndBloomGlows(@TempDir Path project) {
        for (boolean floats : new boolean[] {true, false}) {
            Gl3 real = new LwjglGl3();
            assertTrue(real.supportsFloatTargets(), "Desktop kann RGBA16F");
            Gl3 gl = floats ? real : (Gl3) Proxy.newProxyInstance(Gl3.class.getClassLoader(),
                    new Class<?>[] {Gl3.class}, (proxy, method, args) ->
                            "supportsFloatTargets".equals(method.getName()) ? Boolean.FALSE : method.invoke(real, args));
            Target target = new Target();
            Stage3DRenderer renderer = new Stage3DRenderer(gl, new ProjectStage3DAssets(project, null));
            Stage3D stage = base();
            stage.define(object("rot", Object3D.Shape.BOX, 1.5f, 1.5f, 1.5f, "#e02020", ""));
            stage.spawn("r", "rot", 0, 0, 0);
            byte[] image = target.render(renderer, stage);
            assertArrayEquals(new int[] {32, 64, 192}, pixel(image, W / 2, 5), "Himmel, floats=" + floats);
            assertTrue(brightness(pixel(image, W / 2 - 53, H / 2 + 3))
                    > brightness(pixel(image, W / 2 + 53, H / 2 + 3)) + 150, "Schatten, floats=" + floats);

            stage.clear();
            stage.setSky("#000000", "");
            stage.setSun(new Stage3D.Sun(0, -0.5f, -1, "#ffffff", 3, false));
            stage.define(object("weiss", Object3D.Shape.BOX, 1.5f, 1.5f, 1.5f, "#ffffff", ""));
            stage.spawn("w", "weiss", 0, 0, 0);
            byte[] plain = target.render(renderer, stage);
            int top = 0;
            while (brightness(pixel(plain, W / 2, top)) == 0) {
                top++;
            }
            stage.setBloom(true);
            byte[] glow = target.render(renderer, stage);
            assertEquals(0, brightness(pixel(plain, W / 2, top - 4)));
            assertTrue(brightness(pixel(glow, W / 2, top - 4)) > 30, "Schein um die helle Kante, floats=" + floats);
            renderer.dispose();
        }
    }

    /** OBJ wie in den Projektvorlagen: Vieleck, verdrehte Wicklung, mit und ohne vn, Farbe aus der MTL. */
    @Test
    void objMeshesLoadWithPolygonsAndWithoutNormals(@TempDir Path project) throws IOException {
        Files.createDirectories(project.resolve("assets/models"));
        Files.writeString(project.resolve("assets/models/farben.mtl"), "newmtl gruen\nKd 0 1 0\n");
        // Boden: von oben gesehen im Uhrzeigersinn, vn zeigt nach oben.
        Files.writeString(project.resolve("assets/models/boden.obj"), """
                v -8 0 -8
                v 8 0 -8
                v 8 0 8
                v -8 0 8
                vn 0 1 0
                f 1//1 2//1 3//1 4//1
                """);
        // Tafel: Viereck ohne Normalen und ohne Texturkoordinaten.
        Files.writeString(project.resolve("assets/models/tafel.obj"), """
                mtllib farben.mtl
                usemtl gruen
                v -1 0 0
                v 1 0 0
                v 1 2 0
                v -1 2 0
                f 1 2 3 4
                """);
        List<String> warnings = new ArrayList<>();
        Target target = new Target();
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null),
                warnings::add);
        Stage3D stage = new Stage3D();
        stage.cameraPosition().set(0, 1.5f, 4);
        stage.setSun(new Stage3D.Sun(0, -1, -1, "#ffffff", 1, false));
        stage.setAmbientHex("#000000");
        stage.setSky("#000000", "");
        stage.define(Stage3DBuiltins.mesh("boden.obj"));
        stage.define(Stage3DBuiltins.mesh("assets/models/tafel.obj"));
        stage.spawn("b", "boden.obj", 0, 0, 0);
        stage.spawn("t", "assets/models/tafel.obj", 0, 0, 0);
        byte[] image = target.render(renderer, stage);
        assertTrue(warnings.isEmpty(), warnings.toString());
        int[] floor = pixel(image, 60, H - 10);
        assertTrue(floor[0] > 100 && floor[0] == floor[1], "Boden von oben beleuchtet: " + floor[0]);
        int[] board = pixel(image, W / 2, H / 2);
        assertTrue(board[1] > 100 && board[0] < 40, "Tafel gruen und beleuchtet");
        renderer.dispose();
    }

    @Test
    void writesExampleScene(@TempDir Path project) throws IOException {
        Files.createDirectories(project.resolve("assets/images"));
        TextureManager.writePng(project.resolve("assets/images/dielen.png"), 64, 64, planks());
        TextureManager.writePng(project.resolve("assets/images/himmel.png"), 16, 64, sunset());
        Target target = new Target();
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null));
        Stage3D stage = new Stage3D();
        stage.cameraPosition().set(2.5f, 2.6f, 5.5f);
        stage.setCameraAngles(22, -16);
        stage.setSun(new Stage3D.Sun(0.7f, -0.8f, -0.3f, "#ffe8c0", 1.1f, true));
        stage.setAmbientHex("#606878");
        stage.setSky("#87a8d0", "himmel.png");
        stage.setFog("#d8b8a0", 0.02f);
        stage.setBloom(true);
        stage.define(object("boden", Object3D.Shape.PLANE, 40, 0, 40, "#ffffff", "dielen.png"));
        stage.define(object("kiste", Object3D.Shape.BOX, 1.2f, 1.2f, 1.2f, "#d0a060", "dielen.png"));
        stage.define(object("kugel", Object3D.Shape.SPHERE, 1.2f, 1.2f, 1.2f, "#c03030", ""));
        stage.define(object("saeule", Object3D.Shape.CYLINDER, 0.6f, 3, 0.6f, "#d8d8d8", ""));
        stage.define(object("lampe", Object3D.Shape.SPHERE, 0.25f, 0.25f, 0.25f, "#ffffff", ""));
        stage.spawn("b", "boden", 0, 0, 0);
        stage.spawn("k1", "kiste", -1.2f, 0, 0).rotation().set(0, 25, 0);
        stage.spawn("k2", "kugel", 1.1f, 0, 0.8f);
        stage.spawn("s1", "saeule", -2.6f, 0, -2);
        stage.spawn("s2", "saeule", 2.2f, 0, -2);
        stage.spawn("l", "lampe", 0.4f, 1.6f, -1);
        stage.setLight(new Stage3D.PointLight("warm", 0.4f, 1.6f, -0.6f, "#ffb040", 2.5f, 4));
        byte[] image = target.render(renderer, stage);
        Path out = Path.of("build", "stage3d", "beispiel.png");
        Files.createDirectories(out.getParent());
        TextureManager.writePng(out, W, H, image);
        System.out.println(String.format(Locale.ROOT, "Beispielszene: %s", out.toAbsolutePath()));
        renderer.dispose();
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
    }

    private static byte[] rgba(int... colors) {
        byte[] out = new byte[colors.length * 4];
        for (int i = 0; i < colors.length; i++) {
            out[i * 4] = (byte) (colors[i] >> 16);
            out[i * 4 + 1] = (byte) (colors[i] >> 8);
            out[i * 4 + 2] = (byte) colors[i];
            out[i * 4 + 3] = -1;
        }
        return out;
    }

    private static byte[] planks() {
        int[] colors = new int[64 * 64];
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                boolean joint = x % 16 == 0 || (y + x / 16 * 23) % 48 == 0;
                colors[y * 64 + x] = joint ? 0x503820 : (x / 16 % 2 == 0 ? 0x9a7048 : 0x8a6440);
            }
        }
        return rgba(colors);
    }

    private static byte[] sunset() {
        int[] colors = new int[16 * 64];
        for (int y = 0; y < 64; y++) {
            float t = Math.min(1, y / 32f);
            int color = (int) (40 + t * 200) << 16 | (int) (70 + t * 100) << 8 | (int) (140 + t * 10);
            for (int x = 0; x < 16; x++) {
                colors[y * 16 + x] = color;
            }
        }
        return rgba(colors);
    }

    /** Ein gruenes Dreieck (2 m breit, 1 m hoch) in einem Knoten, der es um 1 m anhebt. */
    private static byte[] triangleGlb() {
        ByteBuffer bin = ByteBuffer.allocate(36).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : new float[] {-1, 0, 0, 1, 0, 0, 0, 1, 0}) {
            bin.putFloat(v);
        }
        String json = "{\"asset\":{\"version\":\"2.0\"},\"scene\":0,\"scenes\":[{\"nodes\":[0]}],"
                + "\"nodes\":[{\"mesh\":0,\"translation\":[0,1,0]}],"
                + "\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0},\"material\":0}]}],"
                + "\"materials\":[{\"pbrMetallicRoughness\":{\"baseColorFactor\":[0,1,0,1]}}],"
                + "\"accessors\":[{\"bufferView\":0,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\"}],"
                + "\"bufferViews\":[{\"buffer\":0,\"byteLength\":36}],\"buffers\":[{\"byteLength\":36}]}";
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int padded = (text.length + 3) / 4 * 4;
        ByteBuffer out = ByteBuffer.allocate(12 + 8 + padded + 8 + 36).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(0x46546C67).putInt(2).putInt(out.capacity()).putInt(padded).putInt(0x4E4F534A).put(text);
        while (out.position() < 20 + padded) {
            out.put((byte) ' ');
        }
        out.putInt(36).putInt(0x004E4942).put(bin.array());
        return out.array();
    }
}
