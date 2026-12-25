package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.stage3d.Gl3;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DAssets;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Zeichnet eine {@link Stage3D} in das gebundene Zeichenziel und den gesetzten Ausschnitt. Gerechnet wird in
 * eigenen Zielen mit Tiefenpuffer; danach ist der GL-Zustand wie vorher. Gierwinkel und Drehungen sind
 * rechtsdrehend um die jeweilige Achse (positiver Gierwinkel blickt nach links), Objektdrehung in der Reihenfolge
 * Y, X, Z. Alle Aufrufe gehoeren in den Thread mit dem GL-Kontext.
 */
public final class Stage3DRenderer {

    private static final int DEFAULT_SHADOW_SIZE = 2048;
    /** Groesste halbe Kantenlaenge des Schattenbereichs in Metern. */
    private static final float MAX_SHADOW_RADIUS = 30;
    private static final float NEAR = 0.1f;
    private static final float FAR = 500;
    private static final float BLOOM_STRENGTH = 0.8f;

    /** {@code joints} sind 3 Zeilen je Gelenk oder {@code null}; min und max gelten im Netzraum. */
    private record Draw(StageResources.Mesh mesh, Matrix4f model, float[] joints, Vector3f min, Vector3f max,
                        int texture, float[] color, float uvScale, float cutoff, boolean cull, float handedness) {
    }

    private final Gl3 gl;
    private final StageResources resources;
    private final Map<Integer, Map<String, Integer>> locations = new HashMap<>();
    private final StagePose poses = new StagePose();
    private final Set<String> unknownAnimations = new HashSet<>();
    private List<Stage3D.DebugBox> lineBoxes = List.of();
    private int lineProgram;
    private int lineMesh;

    private int sceneProgram;
    private int depthProgram;
    private int skyProgram;
    private int brightProgram;
    private int blurProgram;
    private int compositeProgram;
    private int screenMesh;
    private int shadowTexture;
    private int shadowTarget;

    private float scale = 1;
    private int shadowSize = DEFAULT_SHADOW_SIZE;
    private int shadowAllocated;
    private int width;
    private int height;
    private int sceneColor;
    private int sceneDepth;
    private int sceneTarget;
    private final int[] bloomColor = new int[2];
    private final int[] bloomTarget = new int[2];

    /**
     * Erzeugt den Renderer; GL-Objekte entstehen erst beim ersten Zeichnen.
     *
     * @param gl       Grafikschnittstelle
     * @param assets   Dateiquelle
     * @param warnings Empfaenger fuer Meldungen zu fehlenden oder kaputten Assets
     */
    public Stage3DRenderer(Gl3 gl, Stage3DAssets assets, Consumer<String> warnings) {
        this.gl = gl;
        this.resources = new StageResources(gl, assets, warnings);
    }

    /**
     * Erzeugt den Renderer ohne Meldungen.
     *
     * @param gl     Grafikschnittstelle
     * @param assets Dateiquelle
     */
    public Stage3DRenderer(Gl3 gl, Stage3DAssets assets) {
        this(gl, assets, message -> { });
    }

    /**
     * Aufloesung der Buehne als Anteil des Ausschnitts und Kantenlaenge der Schattenkarte, wirksam ab dem naechsten
     * Bild.
     *
     * @param renderScale 0,25 bis 1
     * @param shadows     256 bis 4096
     */
    public void setQuality(float renderScale, int shadows) {
        scale = Math.max(0.25f, Math.min(1, renderScale));
        shadowSize = Math.max(256, Math.min(4096, shadows));
    }

    /**
     * Zeichnet ein Bild. Die Aktivierung ({@link Stage3D#active()}) prueft der Aufrufer.
     *
     * @param stage Buehne
     */
    public void render(Stage3D stage) {
        Runnable restore = gl.saveState();
        try {
            int target = gl.currentFramebuffer();
            int[] viewport = gl.currentViewport();
            if (viewport[2] <= 0 || viewport[3] <= 0) {
                return;
            }
            ensurePrograms();
            ensureTargets(Math.max(1, Math.round(viewport[2] * scale)),
                    Math.max(1, Math.round(viewport[3] * scale)));
            ensureShadowMap();
            List<Draw> draws = collect(stage);

            gl.setEnabled(Gl3.SCISSOR_TEST, false);
            gl.setEnabled(Gl3.BLEND, false);
            gl.depthMask(true);
            Stage3D.Sun sun = stage.sun();
            Vector3f toSun = new Vector3f(-sun.dirX(), -sun.dirY(), -sun.dirZ());
            boolean sunOn = sun.strength() > 0 && toSun.lengthSquared() > 1e-8f;
            if (sunOn) {
                toSun.normalize();
            }
            Matrix4f light = new Matrix4f();
            float texelWorld = 0;
            boolean shadows = sunOn && sun.shadows() && !draws.isEmpty();
            if (shadows) {
                texelWorld = lightMatrix(stage, draws, toSun, light);
                renderShadows(draws, light);
            }

            gl.bindFramebuffer(sceneTarget);
            gl.viewport(0, 0, width, height);
            gl.clear(Gl3.COLOR_BUFFER_BIT | Gl3.DEPTH_BUFFER_BIT, 0, 0, 0, 1);
            renderSky(stage);
            renderScene(stage, draws, sunOn ? toSun : null, shadows ? light : null, texelWorld);

            gl.setEnabled(Gl3.DEPTH_TEST, false);
            gl.setEnabled(Gl3.CULL_FACE, false);
            if (stage.bloom()) {
                renderBloom();
            }
            composite(stage.bloom(), target, viewport);
            renderDebugBoxes(stage);
        } finally {
            restore.run();
        }
    }

    /** Gibt alle GL-Objekte frei; danach kann wieder gezeichnet werden. */
    public void dispose() {
        resources.dispose();
        deleteTargets();
        if (sceneProgram != 0) {
            for (int program : new int[] {sceneProgram, depthProgram, skyProgram, brightProgram, blurProgram,
                compositeProgram, lineProgram}) {
                gl.deleteProgram(program);
            }
            gl.deleteMesh(screenMesh);
            deleteShadowMap();
            sceneProgram = 0;
        }
        deleteLines();
        locations.clear();
    }

    /** Verwirft alle geladenen Netze, Texturen und Modelle; das naechste Bild laedt sie neu. */
    public void reloadAssets() {
        resources.dispose();
        poses.clear();
        unknownAnimations.clear();
    }

    private void ensurePrograms() {
        if (sceneProgram != 0) {
            return;
        }
        sceneProgram = gl.createProgram(StageShaders.SCENE_VERTEX, StageShaders.SCENE_FRAGMENT);
        depthProgram = gl.createProgram(StageShaders.DEPTH_VERTEX, StageShaders.DEPTH_FRAGMENT);
        skyProgram = gl.createProgram(StageShaders.SCREEN_VERTEX, StageShaders.SKY_FRAGMENT);
        brightProgram = gl.createProgram(StageShaders.SCREEN_VERTEX, StageShaders.BRIGHT_FRAGMENT);
        blurProgram = gl.createProgram(StageShaders.SCREEN_VERTEX, StageShaders.BLUR_FRAGMENT);
        compositeProgram = gl.createProgram(StageShaders.SCREEN_VERTEX, StageShaders.COMPOSITE_FRAGMENT);
        lineProgram = gl.createProgram(StageShaders.LINE_VERTEX, StageShaders.LINE_FRAGMENT);
        screenMesh = gl.createMesh(new float[] {-1, -1, 3, -1, -1, 3}, new int[] {2}, new int[] {0, 1, 2});
    }

    private void ensureShadowMap() {
        if (shadowAllocated == shadowSize) {
            return;
        }
        deleteShadowMap();
        shadowTexture = gl.createTexture(shadowSize, shadowSize, Gl3.TextureFormat.DEPTH24, null, false, false);
        shadowTarget = gl.createFramebuffer(0, shadowTexture);
        shadowAllocated = shadowSize;
    }

    private void deleteShadowMap() {
        if (shadowAllocated != 0) {
            gl.deleteFramebuffer(shadowTarget);
            gl.deleteTexture(shadowTexture);
            shadowAllocated = 0;
        }
    }

    private Gl3.TextureFormat colorFormat() {
        return gl.supportsFloatTargets() ? Gl3.TextureFormat.RGBA16F : Gl3.TextureFormat.RGBA8;
    }

    /** Ohne Gleitkommaziele speichert die Szene schon sRGB, sonst gaebe es in dunklen Toenen Stufen. */
    private int encoded() {
        return gl.supportsFloatTargets() ? 0 : 1;
    }

    private void ensureTargets(int w, int h) {
        if (w == width && h == height) {
            return;
        }
        deleteTargets();
        sceneColor = gl.createTexture(w, h, colorFormat(), null, false, true);
        sceneDepth = gl.createTexture(w, h, Gl3.TextureFormat.DEPTH24, null, false, false);
        sceneTarget = gl.createFramebuffer(sceneColor, sceneDepth);
        for (int i = 0; i < 2; i++) {
            bloomColor[i] = gl.createTexture(Math.max(1, w / 2), Math.max(1, h / 2), colorFormat(), null, false,
                    true);
            bloomTarget[i] = gl.createFramebuffer(bloomColor[i], 0);
        }
        width = w;
        height = h;
    }

    private void deleteTargets() {
        if (width == 0) {
            return;
        }
        gl.deleteFramebuffer(sceneTarget);
        gl.deleteTexture(sceneColor);
        gl.deleteTexture(sceneDepth);
        for (int i = 0; i < 2; i++) {
            gl.deleteFramebuffer(bloomTarget[i]);
            gl.deleteTexture(bloomColor[i]);
        }
        width = 0;
        height = 0;
    }

    private List<Draw> collect(Stage3D stage) {
        List<Draw> draws = new ArrayList<>();
        List<Stage3D.Instance> instances = stage.instances();
        poses.retain(instances);
        for (Stage3D.Instance instance : instances) {
            Object3D object = stage.object(instance.object());
            if (object == null && Stage3DBuiltins.FIGURE.equals(instance.object())) {
                object = Stage3DBuiltins.figure();
            }
            float scale = object == null ? 0 : object.scale() * instance.scale();
            if (object == null || !instance.visible() || scale == 0) {
                continue;
            }
            Vector3f rotation = instance.rotation();
            boolean billboard = object.shape() == Object3D.Shape.BILLBOARD;
            double facing = billboard ? Math.toDegrees(Math.atan2(stage.cameraPosition().x - instance.position().x,
                    stage.cameraPosition().z - instance.position().z)) : rotation.y;
            Matrix4f world = new Matrix4f().translate(instance.position())
                    .rotateY((float) Math.toRadians(facing))
                    .rotateX((float) Math.toRadians(rotation.x))
                    .rotateZ((float) Math.toRadians(rotation.z))
                    .scale(scale);
            float[] tint = linear(instance.colorHex().isEmpty() ? object.colorHex() : instance.colorHex());
            float repeat = object.textureRepeat() > 0 ? object.textureRepeat() : 1;
            int override = resources.texture(object.texture(), !billboard);
            if (object.shape() == Object3D.Shape.MESH) {
                collectModel(instance, object, world, tint, repeat, override, draws);
            } else {
                StageResources.Mesh mesh = resources.shape(object.shape(), object.sizeX(), object.sizeY(),
                        object.sizeZ());
                // UVs der Grundformen sind Meter; die Skalierung vergroessert die Flaeche, nicht die Kacheln.
                draws.add(new Draw(mesh, world, null, mesh.min(), mesh.max(), override, tint,
                        billboard ? 1 : repeat * Math.abs(scale), 0.5f,
                        !billboard && object.shape() != Object3D.Shape.PLANE && scale > 0,
                        scale < 0 ? -1 : 1));
            }
        }
        return draws;
    }

    private void collectModel(Stage3D.Instance instance, Object3D object, Matrix4f world, float[] tint, float repeat,
                              int override, List<Draw> draws) {
        StageModel model = resources.model(object.meshPath());
        Matrix4f[] nodes = null;
        if (!model.nodes().isEmpty()) {
            String name = instance.animation();
            if (!name.isEmpty() && !model.animations().containsKey(name)
                    && unknownAnimations.add(object.meshPath() + '\n' + name)) {
                resources.warn("Modell '" + object.meshPath() + "': keine Animation '" + name + "', vorhanden "
                        + new TreeSet<>(model.animations().keySet()));
            }
            nodes = StagePose.world(model.nodes(),
                    poses.pose(instance, model, name, instance.animationSeconds()));
        }
        for (StageModel.Part part : model.parts()) {
            Matrix4f matrix = new Matrix4f(world);
            float[] joints = null;
            Vector3f min = part.mesh().min();
            Vector3f max = part.mesh().max();
            if (part.joints() != null) {
                // Gehaeutete Netze: die Lage ihres Knotens zaehlt laut glTF nicht, nur die der Gelenke.
                joints = new float[part.joints().length * 12];
                min = new Vector3f(Float.MAX_VALUE);
                max = new Vector3f(-Float.MAX_VALUE);
                Matrix4f joint = new Matrix4f();
                Vector3f low = new Vector3f();
                Vector3f high = new Vector3f();
                for (int j = 0; j < part.joints().length; j++) {
                    nodes[part.joints()[j]].mul(part.inverseBind()[j], joint);
                    rows(joint, joints, j * 12);
                    float[] box = part.jointBounds()[j];
                    joint.transformAab(box[0], box[1], box[2], box[3], box[4], box[5], low, high);
                    min.min(low);
                    max.max(high);
                }
            } else if (part.node() >= 0) {
                matrix.mul(nodes[part.node()]);
            }
            float[] color = {tint[0] * part.color()[0], tint[1] * part.color()[1], tint[2] * part.color()[2]};
            draws.add(new Draw(part.mesh(), matrix, joints, min, max, override != 0 ? override : part.texture(),
                    color, repeat, part.cutoff(), !part.doubleSided() && matrix.determinant3x3() > 0,
                    matrix.determinant3x3() < 0 ? -1 : 1));
        }
    }

    /** Die oberen drei Zeilen, wie sie der Shader erwartet. */
    private static void rows(Matrix4f m, float[] out, int at) {
        float[] c = m.get(new float[16]);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                out[at + row * 4 + column] = c[column * 4 + row];
            }
        }
    }

    private void skin(int program, Draw draw) {
        integer(program, "uSkinned", draw.joints() == null ? 0 : 1);
        if (draw.joints() != null) {
            gl.uniform4fv(location(program, "uJoints[0]"), draw.joints());
        }
    }

    /** Liegt ueber allem, damit auch verdeckte Kaesten zu sehen sind. */
    private void renderDebugBoxes(Stage3D stage) {
        List<Stage3D.DebugBox> boxes = stage.debugBoxes();
        if (!boxes.equals(lineBoxes)) {
            deleteLines();
            lineBoxes = boxes;
            if (!boxes.isEmpty()) {
                lineMesh = boxLines(boxes);
            }
        }
        if (lineMesh == 0) {
            return;
        }
        gl.useProgram(lineProgram);
        matrix(lineProgram, "uViewProjection", viewProjection(stage));
        vector(lineProgram, "uColor", new float[] {0.1f, 1, 0.3f});
        gl.drawMesh(lineMesh, Gl3.LINES, lineBoxes.size() * 24);
    }

    private int boxLines(List<Stage3D.DebugBox> boxes) {
        float[] vertices = new float[boxes.size() * 8 * 3];
        int[] indices = new int[boxes.size() * 24];
        int at = 0;
        for (int b = 0; b < boxes.size(); b++) {
            Stage3D.DebugBox box = boxes.get(b);
            for (int i = 0; i < 8; i++) {
                vertices[(b * 8 + i) * 3] = (i & 1) == 0 ? box.minX() : box.maxX();
                vertices[(b * 8 + i) * 3 + 1] = (i & 2) == 0 ? box.minY() : box.maxY();
                vertices[(b * 8 + i) * 3 + 2] = (i & 4) == 0 ? box.minZ() : box.maxZ();
                // Von jeder Ecke mit geloeschtem Bit die Kante entlang dieser Achse.
                for (int bit = 1; bit <= 4; bit <<= 1) {
                    if ((i & bit) == 0) {
                        indices[at++] = b * 8 + i;
                        indices[at++] = b * 8 + (i | bit);
                    }
                }
            }
        }
        return gl.createMesh(vertices, new int[] {3}, indices);
    }

    private void deleteLines() {
        if (lineMesh != 0) {
            gl.deleteMesh(lineMesh);
            lineMesh = 0;
        }
        lineBoxes = List.of();
    }

    /**
     * Legt die Sonnenkamera um die Szene, hoechstens {@link #MAX_SHADOW_RADIUS} um den Betrachter, und rastet sie
     * auf ganze Texel ein, damit Schattenraender beim Gehen nicht flimmern.
     *
     * @return Groesse eines Texels in Metern
     */
    private float lightMatrix(Stage3D stage, List<Draw> draws, Vector3f toSun, Matrix4f out) {
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        Vector3f corner = new Vector3f();
        for (Draw draw : draws) {
            for (int i = 0; i < 8; i++) {
                corner.set((i & 1) == 0 ? draw.min().x : draw.max().x,
                        (i & 2) == 0 ? draw.min().y : draw.max().y,
                        (i & 4) == 0 ? draw.min().z : draw.max().z);
                draw.model().transformPosition(corner);
                min.min(corner);
                max.max(corner);
            }
        }
        Vector3f centre = new Vector3f(min).add(max).mul(0.5f);
        float radius = Math.max(1, min.distance(max) / 2);
        if (radius > MAX_SHADOW_RADIUS) {
            radius = MAX_SHADOW_RADIUS;
            centre.set(stage.cameraPosition());
        }
        Vector3f up = Math.abs(toSun.y) > 0.99f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        float texel = 2 * radius / shadowSize;
        Matrix4f view = new Matrix4f().lookAt(toSun, new Vector3f(), up).setTranslation(0, 0, 0);
        Vector3f snapped = view.transformPosition(new Vector3f(centre));
        out.setOrtho(-radius, radius, -radius, radius, -2 * radius, 2 * radius)
                .translate((float) -Math.floor(snapped.x / texel) * texel,
                        (float) -Math.floor(snapped.y / texel) * texel, -snapped.z)
                .mul(view);
        return texel;
    }

    private void renderShadows(List<Draw> draws, Matrix4f light) {
        gl.bindFramebuffer(shadowTarget);
        gl.viewport(0, 0, shadowSize, shadowSize);
        gl.setEnabled(Gl3.DEPTH_TEST, true);
        gl.setEnabled(Gl3.CULL_FACE, false);
        gl.clear(Gl3.DEPTH_BUFFER_BIT, 0, 0, 0, 1);
        gl.useProgram(depthProgram);
        matrix(depthProgram, "uViewProjection", light);
        integer(depthProgram, "uTexture", 0);
        for (Draw draw : draws) {
            matrix(depthProgram, "uModel", draw.model());
            number(depthProgram, "uUvScale", draw.uvScale());
            number(depthProgram, "uCutoff", draw.cutoff());
            skin(depthProgram, draw);
            gl.bindTexture(0, draw.texture() != 0 ? draw.texture() : resources.white());
            gl.drawMesh(draw.mesh().id(), Gl3.TRIANGLES, draw.mesh().indexCount());
        }
    }

    private void renderSky(Stage3D stage) {
        gl.setEnabled(Gl3.DEPTH_TEST, false);
        gl.setEnabled(Gl3.CULL_FACE, false);
        int panorama = resources.texture(stage.skyTexture(), false);
        gl.useProgram(skyProgram);
        integer(skyProgram, "uTexture", 0);
        integer(skyProgram, "uPanorama", panorama == 0 ? 0 : 1);
        integer(skyProgram, "uEncode", encoded());
        vector(skyProgram, "uColor", linear(stage.skyHex()));
        float tanHalf = (float) Math.tan(Math.toRadians(stage.fovDegrees()) / 2);
        Matrix4f turn = turn(stage);
        vector(skyProgram, "uForward", array(turn.transformDirection(new Vector3f(0, 0, -1))));
        vector(skyProgram, "uRight",
                array(turn.transformDirection(new Vector3f(tanHalf * width / height, 0, 0))));
        vector(skyProgram, "uUp", array(turn.transformDirection(new Vector3f(0, tanHalf, 0))));
        gl.bindTexture(0, panorama != 0 ? panorama : resources.white());
        gl.drawMesh(screenMesh, Gl3.TRIANGLES, 3);
    }

    private static Matrix4f turn(Stage3D stage) {
        return new Matrix4f().rotateY((float) Math.toRadians(stage.cameraYaw()))
                .rotateX((float) Math.toRadians(stage.cameraPitch()));
    }

    private Matrix4f viewProjection(Stage3D stage) {
        Vector3f camera = stage.cameraPosition();
        return new Matrix4f()
                .perspective((float) Math.toRadians(stage.fovDegrees()), (float) width / height, NEAR, FAR)
                .mul(turn(stage).invert())
                .translate(-camera.x, -camera.y, -camera.z);
    }

    private void renderScene(Stage3D stage, List<Draw> draws, Vector3f toSun, Matrix4f light, float texelWorld) {
        Vector3f camera = stage.cameraPosition();
        Matrix4f viewProjection = viewProjection(stage);
        gl.setEnabled(Gl3.DEPTH_TEST, true);
        gl.useProgram(sceneProgram);
        int program = sceneProgram;
        matrix(program, "uViewProjection", viewProjection);
        matrix(program, "uLightViewProjection", light != null ? light : new Matrix4f());
        integer(program, "uTexture", 0);
        integer(program, "uShadowMap", 1);
        integer(program, "uShadows", light != null ? 1 : 0);
        number(program, "uShadowTexel", 1f / shadowSize);
        number(program, "uNormalOffset", 1.5f * texelWorld);
        integer(program, "uEncode", encoded());
        vector(program, "uCameraPosition", array(camera));
        vector(program, "uAmbient", linear(stage.ambientHex()));
        vector(program, "uToSun", toSun != null ? array(toSun) : new float[] {0, 1, 0});
        float[] sun = linear(stage.sun().colorHex());
        float strength = toSun != null ? stage.sun().strength() : 0;
        vector(program, "uSunColor", new float[] {sun[0] * strength, sun[1] * strength, sun[2] * strength});
        vector(program, "uFogColor", linear(stage.fogHex()));
        number(program, "uFogDensity", Math.max(0, stage.fogDensity()));
        setLights(stage);
        gl.bindTexture(1, shadowTexture);
        for (Draw draw : draws) {
            gl.setEnabled(Gl3.CULL_FACE, draw.cull());
            matrix(program, "uModel", draw.model());
            matrix(program, "uNormalMatrix", draw.model().normal(new Matrix4f()));
            number(program, "uUvScale", draw.uvScale());
            number(program, "uCutoff", draw.cutoff());
            skin(program, draw);
            number(program, "uHandedness", draw.handedness());
            vector(program, "uColor", draw.color());
            gl.bindTexture(0, draw.texture() != 0 ? draw.texture() : resources.white());
            gl.drawMesh(draw.mesh().id(), Gl3.TRIANGLES, draw.mesh().indexCount());
        }
    }

    /** Bei mehr als {@link Stage3D#MAX_POINT_LIGHTS} wirken die dem Betrachter naechsten. */
    private void setLights(Stage3D stage) {
        Vector3f camera = stage.cameraPosition();
        List<Stage3D.PointLight> lights = stage.lights().stream()
                .filter(l -> l.range() > 0 && l.strength() > 0)
                .sorted(Comparator.comparingDouble(l -> camera.distanceSquared(l.x(), l.y(), l.z())))
                .limit(Stage3D.MAX_POINT_LIGHTS)
                .toList();
        integer(sceneProgram, "uLightCount", lights.size());
        if (lights.isEmpty()) {
            return;
        }
        float[] positions = new float[lights.size() * 4];
        float[] colors = new float[lights.size() * 3];
        for (int i = 0; i < lights.size(); i++) {
            Stage3D.PointLight light = lights.get(i);
            System.arraycopy(new float[] {light.x(), light.y(), light.z(), light.range()}, 0, positions, i * 4, 4);
            float[] color = linear(light.colorHex());
            for (int c = 0; c < 3; c++) {
                colors[i * 3 + c] = color[c] * light.strength();
            }
        }
        gl.uniform4fv(location(sceneProgram, "uLightPosition[0]"), positions);
        gl.uniform3fv(location(sceneProgram, "uLightColor[0]"), colors);
    }

    private void renderBloom() {
        int w = Math.max(1, width / 2);
        int h = Math.max(1, height / 2);
        gl.viewport(0, 0, w, h);
        gl.bindFramebuffer(bloomTarget[0]);
        gl.useProgram(brightProgram);
        integer(brightProgram, "uTexture", 0);
        integer(brightProgram, "uDecode", encoded());
        gl.bindTexture(0, sceneColor);
        gl.drawMesh(screenMesh, Gl3.TRIANGLES, 3);
        gl.useProgram(blurProgram);
        integer(blurProgram, "uTexture", 0);
        for (int pass = 0; pass < 4; pass++) {
            int from = pass % 2;
            gl.bindFramebuffer(bloomTarget[1 - from]);
            vector(blurProgram, "uStep", new float[] {from == 0 ? 1f / w : 0, from == 0 ? 0 : 1f / h, 0});
            gl.bindTexture(0, bloomColor[from]);
            gl.drawMesh(screenMesh, Gl3.TRIANGLES, 3);
        }
    }

    private void composite(boolean bloom, int target, int[] viewport) {
        gl.bindFramebuffer(target);
        gl.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        gl.useProgram(compositeProgram);
        integer(compositeProgram, "uTexture", 0);
        integer(compositeProgram, "uBloom", 1);
        integer(compositeProgram, "uDecode", encoded());
        number(compositeProgram, "uBloomStrength", bloom ? BLOOM_STRENGTH : 0);
        gl.bindTexture(0, sceneColor);
        gl.bindTexture(1, bloomColor[0]);
        gl.drawMesh(screenMesh, Gl3.TRIANGLES, 3);
    }

    private int location(int program, String name) {
        return locations.computeIfAbsent(program, p -> new HashMap<>())
                .computeIfAbsent(name, n -> gl.uniformLocation(program, n));
    }

    private void matrix(int program, String name, Matrix4f value) {
        gl.uniformMatrix4fv(location(program, name), value.get(new float[16]));
    }

    private void vector(int program, String name, float[] value) {
        gl.uniform3fv(location(program, name), value);
    }

    private void number(int program, String name, float value) {
        gl.uniform1f(location(program, name), value);
    }

    private void integer(int program, String name, int value) {
        gl.uniform1i(location(program, name), value);
    }

    private static float[] array(Vector3f v) {
        return new float[] {v.x, v.y, v.z};
    }

    /** {@code #rrggbb} als lineares RGB; Unlesbares wird weiss. */
    private static float[] linear(String hex) {
        int rgb = 0xffffff;
        if (hex.length() == 7 && hex.charAt(0) == '#') {
            try {
                rgb = Integer.parseInt(hex.substring(1), 16);
            } catch (NumberFormatException e) {
                rgb = 0xffffff;
            }
        }
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            out[i] = (float) Math.pow((rgb >> (16 - 8 * i) & 0xff) / 255.0, 2.2);
        }
        return out;
    }
}
