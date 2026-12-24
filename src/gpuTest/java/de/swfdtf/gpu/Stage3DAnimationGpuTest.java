package de.swfdtf.gpu;

import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.stage3d.LwjglGl3;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import de.swfdtf.graphics.stage3d.render.ProjectStage3DAssets;
import de.swfdtf.graphics.stage3d.render.Stage3DBackdrop;
import de.swfdtf.graphics.stage3d.render.Stage3DRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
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

/** Skelett- und Knotenanimation, eingebaute Figur, Debug-Linien und Hot-Reload auf echtem OpenGL 3.3. */
class Stage3DAnimationGpuTest {

    private static final int W = 640;
    private static final int H = 360;
    private static long window;
    private static int texture;
    private static int framebuffer;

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
        texture = GL11.glGenTextures();
        framebuffer = GL30.glGenFramebuffers();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
    }

    @AfterAll
    static void destroy() {
        if (window != 0) {
            GLFW.glfwDestroyWindow(window);
        }
        GLFW.glfwTerminate();
    }

    private static byte[] capture(Runnable draw) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL11.glViewport(0, 0, W, H);
        draw.run();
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

    private static int[] pixel(byte[] image, int x, int y) {
        int at = (y * W + x) * 4;
        return new int[] {image[at] & 0xff, image[at + 1] & 0xff, image[at + 2] & 0xff};
    }

    private static boolean green(byte[] image, int x, int y) {
        int[] p = pixel(image, x, y);
        return p[1] > 150 && p[0] < 80 && p[2] < 80;
    }

    private static int different(byte[] a, byte[] b) {
        int count = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int[] p = pixel(a, x, y);
                int[] q = pixel(b, x, y);
                if (Math.abs(p[0] - q[0]) + Math.abs(p[1] - q[1]) + Math.abs(p[2] - q[2]) > 30) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Gerade von vorn: 64 Pixel je Meter in der Ebene z=0, der Ursprung liegt bei (320, 244). */
    private static Stage3D front() {
        Stage3D stage = new Stage3D();
        stage.cameraPosition().set(0, 1, 4);
        stage.setSun(new Stage3D.Sun(0, -1, 0, "#ffffff", 0, false));
        stage.setAmbientHex("#ffffff");
        stage.setSky("#000000", "");
        return stage;
    }

    private static Object3D mesh(String path) {
        return Stage3DBuiltins.mesh(path);
    }

    @Test
    void skinnedPoseMovesMeshAndShadow(@TempDir Path project) throws IOException {
        Files.write(project.resolve("arm.glb"), arm());
        List<String> warnings = new ArrayList<>();
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null),
                warnings::add);
        Stage3D stage = front();
        stage.define(mesh("arm.glb"));
        Stage3D.Instance arm = stage.spawn("a", "arm.glb", 0, 0, 0);

        byte[] rest = capture(() -> renderer.render(stage));
        // Knotenlage des Netzes (x=5) zaehlt nicht; 2 m hoch, 0,4 m breit.
        assertTrue(green(rest, 320, 230) && green(rest, 320, 125), "Ruhelage steht aufrecht in der Mitte");
        assertTrue(!green(rest, 320, 105) && !green(rest, 345, 180), "nicht groesser als 2 x 0,4 m");

        arm.setAnimation("bend", 1.2f);
        assertArrayEquals(rest, capture(() -> renderer.render(stage)), "Blende beginnt bei der Ruhelage");
        arm.setAnimation("bend", 1.5f);
        byte[] bent = capture(() -> renderer.render(stage));
        assertTrue(green(bent, 370, 180), "oberer Teil zeigt nach +X");
        assertTrue(!green(bent, 320, 125) && green(bent, 320, 230), "unten bleibt, oben ist weg");

        // Wechsel zurueck: erst die alte Pose, dann ueber die Ruhelage-Animation.
        arm.setAnimation("rest", 0);
        byte[] start = capture(() -> renderer.render(stage));
        assertTrue(green(start, 370, 180), "Blende beginnt bei der alten Pose");
        arm.setAnimation("rest", 0.5f);
        assertTrue(green(capture(() -> renderer.render(stage)), 320, 125), "Blende endet in der neuen");

        // Schatten auf dem Boden: die Sonne faellt schraeg nach hinten rechts.
        Stage3D floor = new Stage3D();
        floor.cameraPosition().set(0, 4, 6);
        floor.setCameraAngles(0, -33);
        floor.setSun(new Stage3D.Sun(1, -1, -1, "#ffffff", 1, true));
        floor.setSky("#000000", "");
        floor.define(new Object3D("boden", Object3D.Shape.PLANE, "", 30, 0, 30, "", "#c0c0c0", 1, 1, true, false, 1,
                "", ""));
        floor.define(mesh("arm.glb"));
        floor.spawn("b", "boden", 0, 0, 0);
        Stage3D.Instance caster = floor.spawn("a", "arm.glb", 0, 0, 0);
        byte[] standing = capture(() -> renderer.render(floor));
        caster.setAnimation("bend", 1.2f);
        capture(() -> renderer.render(floor));
        caster.setAnimation("bend", 1.5f);
        byte[] folded = capture(() -> renderer.render(floor));
        int[] spot = project(floor, new Vector3f(1.7f, 0, -1.7f));
        assertTrue(pixel(folded, spot[0], spot[1])[1] > pixel(standing, spot[0], spot[1])[1] + 40,
                "Schatten der Spitze verschwindet mit der Beuge");
        assertTrue(warnings.isEmpty(), warnings.toString());

        arm.setAnimation("tanzen", 0);
        capture(() -> renderer.render(stage));
        capture(() -> renderer.render(stage));
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("arm.glb") && warnings.get(0).contains("bend"), warnings.get(0));
        renderer.dispose();
    }

    private static int[] project(Stage3D stage, Vector3f world) {
        Vector3f eye = stage.cameraPosition();
        Matrix4f matrix = new Matrix4f().perspective((float) Math.toRadians(stage.fovDegrees()), (float) W / H,
                        0.1f, 500)
                .rotateX((float) Math.toRadians(-stage.cameraPitch()))
                .translate(-eye.x, -eye.y, -eye.z);
        Vector3f ndc = matrix.transformProject(new Vector3f(world));
        return new int[] {Math.round((ndc.x + 1) / 2 * W), Math.round((1 - ndc.y) / 2 * H)};
    }

    @Test
    void rigidNodeAnimationStepsAndGlides(@TempDir Path project) throws IOException {
        Files.write(project.resolve("arm.glb"), arm());
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null));
        Stage3D stage = front();
        stage.define(mesh("arm.glb"));
        Stage3D.Instance arm = stage.spawn("a", "arm.glb", 0, 0, 0);
        // Die Armatur ist ein gewoehnlicher Knoten: "hop" schiebt sie und damit alle Gelenke stufenweise nach +X.
        arm.setAnimation("hop", 0.9f);
        assertTrue(green(capture(() -> renderer.render(stage)), 320, 180), "step haelt den ersten Schluessel");
        arm.setAnimation("hop", 1.5f);
        byte[] moved = capture(() -> renderer.render(stage));
        assertTrue(green(moved, 384, 180) && !green(moved, 320, 180), "um 1 m versetzt");
        renderer.dispose();
    }

    @Test
    void builtinFigureWalksAndDebugBoxesShow(@TempDir Path project) throws IOException {
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null));
        Stage3D stage = front();
        Stage3DBuiltins.define(stage);
        Stage3D.Instance player = stage.spawn("player", Stage3DBuiltins.FIGURE, 0, 0, 0);
        assertEquals("idle", player.animation());
        byte[] empty = capture(() -> renderer.render(front()));
        byte[] idle = capture(() -> renderer.render(stage));
        assertTrue(different(empty, idle) > 1500, "Figur sichtbar");
        assertEquals(new Vector3f(), firstLit(empty, idle, 0, 120), "nicht hoeher als 1,8 m und nicht unter dem Boden");
        player.setAnimation("walk", 0);
        capture(() -> renderer.render(stage));
        player.setAnimation("walk", 1.25f);
        byte[] walk = capture(() -> renderer.render(stage));
        assertTrue(different(idle, walk) > 100, "walk bewegt die Beine");

        // Gesicht nur von vorn (-Z): dunkle Augen auf der Haut.
        Stage3D face = front();
        Stage3DBuiltins.define(face);
        face.spawn("p", Stage3DBuiltins.FIGURE, 0, 0, 0).setAnimation("", 0);
        face.cameraPosition().set(0, 1.66f, -0.8f);
        face.setCameraAngles(180, 0);
        byte[] ahead = capture(() -> renderer.render(face));
        face.cameraPosition().set(0, 1.66f, 0.8f);
        face.setCameraAngles(0, 0);
        byte[] behind = capture(() -> renderer.render(face));
        assertTrue(different(ahead, behind) > 500, "vorn und hinten unterscheiden sich");

        stage.setDebugBoxes(List.of(new Stage3D.DebugBox(-0.3f, 0, -0.2f, 0.3f, 1.8f, 0.2f),
                new Stage3D.DebugBox(1, 0, -0.5f, 2, 1, 0.5f)));
        byte[] debug = capture(() -> renderer.render(stage));
        assertTrue(lines(debug, 340) - lines(walk, 340) > 100, "zweiter Kasten als Linien");
        assertTrue(lines(debug, 0) > lines(walk, 0) + 200);
        stage.setDebugBoxes(List.of());
        assertArrayEquals(walk, capture(() -> renderer.render(stage)));
        renderer.dispose();
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
    }

    /** (0,0,0), wenn oberhalb {@code y} alles wie im leeren Bild ist. */
    private static Vector3f firstLit(byte[] empty, byte[] image, int from, int to) {
        for (int y = from; y < to; y++) {
            for (int x = 0; x < W; x++) {
                if (!java.util.Arrays.equals(pixel(empty, x, y), pixel(image, x, y))) {
                    return new Vector3f(x, y, 1);
                }
            }
        }
        return new Vector3f();
    }

    private static int lines(byte[] image, int fromX) {
        int count = 0;
        for (int y = 0; y < H; y++) {
            for (int x = fromX; x < W; x++) {
                int[] p = pixel(image, x, y);
                if (p[1] > 240 && p[0] < 40 && p[2] > 60 && p[2] < 90) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void hotReloadPicksUpNewTexturesAndModels(@TempDir Path project) throws Exception {
        TextureManager.writePng(project.resolve("farbe.png"), 1, 1, new byte[] {-1, 0, 0, -1});
        List<String> warnings = new ArrayList<>();
        Stage3D stage = front();
        stage.define(new Object3D("tafel", Object3D.Shape.BOX, "", 1, 2, 0.1f, "farbe.png", "#ffffff", 1, 1, true,
                false, 1, "", ""));
        stage.define(mesh("spaeter.glb"));
        stage.spawn("t", "tafel", 0, 0, 0);
        stage.spawn("s", "spaeter.glb", 2, 0, 0);
        Stage3DBackdrop backdrop = new Stage3DBackdrop(() -> stage, LwjglGl3::new,
                new ProjectStage3DAssets(project, null), warnings::add);
        backdrop.setHotReload(true);

        byte[] red = capture(backdrop::draw);
        assertTrue(pixel(red, 320, 180)[0] > 200 && pixel(red, 320, 180)[1] < 40);
        assertTrue(warnings.stream().anyMatch(w -> w.contains("spaeter.glb")), warnings.toString());

        TextureManager.writePng(project.resolve("farbe.png"), 2, 2,
                new byte[] {0, -1, 0, -1, 0, -1, 0, -1, 0, -1, 0, -1, 0, -1, 0, -1});
        Files.write(project.resolve("spaeter.glb"), arm());
        Thread.sleep(600);
        byte[] fresh = capture(backdrop::draw);
        assertTrue(green(fresh, 320, 180), "neue Textur");
        assertTrue(green(fresh, 448, 230), "nachgereichtes Modell");

        warnings.clear();
        Files.writeString(project.resolve("spaeter.glb"), "kaputt");
        Thread.sleep(600);
        byte[] broken = capture(backdrop::draw);
        assertTrue(green(broken, 320, 180), "Rest wird weiter gezeichnet");
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("spaeter.glb"));
        backdrop.dispose();
    }

    @Test
    void writesFigureSheet(@TempDir Path project) throws IOException {
        Files.write(project.resolve("arm.glb"), arm());
        Stage3DRenderer renderer = new Stage3DRenderer(new LwjglGl3(), new ProjectStage3DAssets(project, null));
        Stage3D stage = new Stage3D();
        stage.cameraPosition().set(0, 2.1f, 3.6f);
        stage.setCameraAngles(0, -18);
        stage.setSky("#6080b0", "");
        stage.setAmbientHex("#404450");
        stage.setSun(new Stage3D.Sun(0.6f, -1, -0.5f, "#fff4e0", 1.1f, true));
        Stage3DBuiltins.define(stage);
        stage.define(mesh("arm.glb"));
        stage.spawn("b", "plane", 0, 0, 0).setScale(30);
        // Von links: Ruhe von vorn, Gehen von der Seite, Gehen schraeg, Gehen von hinten, gebeugter Arm.
        float[] yaw = {180, 90, 135, 0};
        float[] at = {0, 0, 0.5f, 0.1f};
        for (int i = 0; i < 4; i++) {
            Stage3D.Instance figure = stage.spawn("f" + i, Stage3DBuiltins.FIGURE, -3 + i * 1.5f, 0, 0);
            figure.rotation().y = yaw[i];
            figure.setAnimation(i == 0 ? "idle" : "walk", at[i]);
        }
        stage.spawn("a", "arm.glb", 3, 0, 0).setAnimation("bend", 1.5f);
        stage.setDebugBoxes(List.of(new Stage3D.DebugBox(-3.3f, 0, -0.2f, -2.7f, 1.8f, 0.2f)));
        byte[] image = capture(() -> renderer.render(stage));
        Path out = Path.of("build", "stage3d", "figur.png");
        Files.createDirectories(out.getParent());
        TextureManager.writePng(out, W, H, image);
        System.out.println(String.format(Locale.ROOT, "Figurenblatt: %s", out.toAbsolutePath()));
        renderer.dispose();
    }

    /**
     * Gruener Arm mit zwei Gelenken, 2 m hoch. Absichtlich nicht trivial: Netzkoordinaten sind vierfach, die
     * Armatur ist mit 0,5 skaliert, der Netzknoten liegt bei x=5 (laut glTF ohne Wirkung) und die Bindematrizen
     * sind keine Einheit. {@code bend} beugt das obere Gelenk (linear), {@code hop} schiebt die Armatur (step),
     * {@code rest} haelt die Ruhelage (cubicspline).
     */
    private static byte[] arm() {
        ByteBuffer bin = ByteBuffer.allocate(4096).order(ByteOrder.LITTLE_ENDIAN);
        List<String> views = new ArrayList<>();
        List<String> accessors = new ArrayList<>();
        float[] positions = new float[24];
        float[] joints = new float[32];
        float[] weights = new float[32];
        for (int part = 0; part < 2; part++) {
            float low = part * 4;
            float[] quad = {-0.8f, low, 0, 0.8f, low, 0, 0.8f, low + 4, 0, -0.8f, low + 4, 0};
            System.arraycopy(quad, 0, positions, part * 12, 12);
            for (int v = 0; v < 4; v++) {
                joints[part * 16 + v * 4] = part;
                weights[part * 16 + v * 4] = 1;
            }
        }
        add(bin, views, accessors, "VEC3", positions);
        add(bin, views, accessors, "VEC4", joints);
        add(bin, views, accessors, "VEC4", weights);
        int indexAt = bin.position();
        for (int index : new int[] {0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7}) {
            bin.putShort((short) index);
        }
        views.add("{\"buffer\":0,\"byteOffset\":" + indexAt + ",\"byteLength\":24}");
        accessors.add("{\"bufferView\":3,\"componentType\":5123,\"count\":12,\"type\":\"SCALAR\"}");
        add(bin, views, accessors, "MAT4", new float[] {
            0.5f, 0, 0, 0, 0, 0.5f, 0, 0, 0, 0, 0.5f, 0, 0, 0, 0, 1,
            0.5f, 0, 0, 0, 0, 0.5f, 0, 0, 0, 0, 0.5f, 0, 0, -2, 0, 1});
        float s = (float) Math.sqrt(0.5);
        add(bin, views, accessors, "SCALAR", new float[] {0, 1, 2});
        add(bin, views, accessors, "VEC4", new float[] {0, 0, 0, 1, 0, 0, -s, s, 0, 0, -s, s});
        add(bin, views, accessors, "VEC3", new float[] {0, 0, 0, 1, 0, 0, 1, 0, 0});
        float[] spline = new float[36];
        for (int key = 0; key < 3; key++) {
            spline[key * 12 + 7] = 1;
        }
        add(bin, views, accessors, "VEC4", spline);
        int length = bin.position();
        String json = "{\"asset\":{\"version\":\"2.0\"},\"scene\":0,\"scenes\":[{\"nodes\":[0,3]}],\"nodes\":["
                + "{\"name\":\"armature\",\"children\":[1],\"scale\":[0.5,0.5,0.5]},"
                + "{\"name\":\"root\",\"children\":[2]},{\"name\":\"upper\",\"translation\":[0,2,0]},"
                + "{\"name\":\"body\",\"mesh\":0,\"skin\":0,\"translation\":[5,0,0]}],"
                + "\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0,\"JOINTS_0\":1,\"WEIGHTS_0\":2},"
                + "\"indices\":3,\"material\":0}]}],"
                + "\"skins\":[{\"joints\":[1,2],\"inverseBindMatrices\":4}],"
                + "\"materials\":[{\"doubleSided\":true,\"pbrMetallicRoughness\":{\"baseColorFactor\":[0,1,0,1]}}],"
                + "\"animations\":[" + animation("bend", 2, "rotation", "LINEAR", 6) + ","
                + animation("hop", 0, "translation", "STEP", 7) + ","
                + animation("rest", 2, "rotation", "CUBICSPLINE", 8) + "],"
                + "\"accessors\":[" + String.join(",", accessors) + "],\"bufferViews\":["
                + String.join(",", views) + "],\"buffers\":[{\"byteLength\":" + length + "}]}";
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int padded = (text.length + 3) / 4 * 4;
        ByteBuffer out = ByteBuffer.allocate(12 + 8 + padded + 8 + length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(0x46546C67).putInt(2).putInt(out.capacity()).putInt(padded).putInt(0x4E4F534A).put(text);
        while (out.position() < 20 + padded) {
            out.put((byte) ' ');
        }
        out.putInt(length).putInt(0x004E4942).put(bin.array(), 0, length);
        return out.array();
    }

    private static void add(ByteBuffer bin, List<String> views, List<String> accessors, String type, float[] data) {
        int at = bin.position();
        for (float v : data) {
            bin.putFloat(v);
        }
        int components = switch (type) {
            case "SCALAR" -> 1;
            case "VEC3" -> 3;
            case "VEC4" -> 4;
            default -> 16;
        };
        views.add("{\"buffer\":0,\"byteOffset\":" + at + ",\"byteLength\":" + data.length * 4 + "}");
        accessors.add("{\"bufferView\":" + (views.size() - 1) + ",\"componentType\":5126,\"count\":"
                + data.length / components + ",\"type\":\"" + type + "\"}");
    }

    private static String animation(String name, int node, String path, String interpolation, int output) {
        return "{\"name\":\"" + name + "\",\"samplers\":[{\"input\":5,\"output\":" + output
                + ",\"interpolation\":\"" + interpolation + "\"}],\"channels\":[{\"sampler\":0,\"target\":{\"node\":"
                + node + ",\"path\":\"" + path + "\"}}]}";
    }
}
