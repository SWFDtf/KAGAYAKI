package de.swfdtf.web.stage3d;

import de.swfdtf.graphics.GltfImporter;
import de.swfdtf.graphics.GltfModel;
import de.swfdtf.graphics.stage3d.Stage3DAssets;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 3D-Assets im Browser. Renderer und Kollision lesen synchron, deshalb wird alles aus {@code game/stage3d.txt} (siehe
 * {@link Stage3DWebFiles}) vor dem Spielstart geladen und jedes Bild, auch die in Modellen eingebetteten, dekodiert.
 */
final class WebStage3DAssets implements Stage3DAssets {

    private final Map<String, byte[]> files = new HashMap<>();
    /** Dekodierte Bilder unter dem Namen, den der Renderer nennt: Dateipfad oder {@code modell#nummer}. */
    private final Map<String, Image> images = new HashMap<>();

    /**
     * Laedt die Liste und alle Dateien; blockiert den TeaVM-Thread.
     *
     * @param warnings Empfaenger fuer Meldungen
     * @return Assets oder {@code null}, wenn das Projekt ohne 3D gebaut wurde
     */
    static WebStage3DAssets load(Consumer<String> warnings) {
        byte[] list = fetch("game/stage3d.txt");
        if (list == null || new String(list, StandardCharsets.UTF_8).isBlank()) {
            return null;
        }
        WebStage3DAssets assets = new WebStage3DAssets();
        for (String name : new String(list, StandardCharsets.UTF_8).split("\n")) {
            String path = name.trim();
            if (path.isEmpty()) {
                continue;
            }
            byte[] content = fetch("game/" + path);
            if (content == null) {
                warnings.accept("3D-Asset fehlt: " + path);
            } else {
                assets.files.put(path, content);
            }
        }
        assets.decodeAll(warnings);
        return assets;
    }

    private void decodeAll(Consumer<String> warnings) {
        for (String path : List.copyOf(files.keySet())) {
            String lower = path.toLowerCase(Locale.ROOT);
            try {
                if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                    images.put(path, decodeNow(files.get(path), path));
                } else if (lower.endsWith(".glb") || lower.endsWith(".gltf")) {
                    String folder = path.substring(0, path.lastIndexOf('/') + 1);
                    GltfModel model = GltfImporter.load(files.get(path),
                            relative -> bytes(folder + relative));
                    for (int i = 0; i < model.images().size(); i++) {
                        ByteBuffer data = model.images().get(i).data().duplicate();
                        byte[] encoded = new byte[data.remaining()];
                        data.get(encoded);
                        images.put(path + "#" + i, decodeNow(encoded, path + "#" + i));
                    }
                }
            } catch (IOException | RuntimeException ex) {
                warnings.accept("3D-Asset " + path + ": " + ex.getMessage());
            }
        }
    }

    /** Dateipfad zu einem Asset-Pfad wie in {@code ProjectStage3DAssets}, sonst {@code null}. */
    private String resolve(String path) {
        for (String folder : Stage3DBuiltins.ASSET_FOLDERS) {
            if (files.containsKey(folder + path)) {
                return folder + path;
            }
        }
        return null;
    }

    @Override
    public byte[] bytes(String path) throws IOException {
        String found = resolve(path);
        if (found == null) {
            throw new IOException("Asset nicht gefunden: " + path);
        }
        return files.get(found);
    }

    @Override
    public Image decode(byte[] encoded, String name) {
        int hash = name.lastIndexOf('#');
        String file = resolve(hash < 0 ? name : name.substring(0, hash));
        Image image = file == null ? null : images.get(hash < 0 ? file : file + name.substring(hash));
        if (image == null) {
            throw new IllegalStateException("Bild nicht vorab geladen: " + name);
        }
        return image;
    }

    private static Image decodeNow(byte[] encoded, String name) {
        Pixels pixels = pixels(Int8Array.copyFromJavaArray(encoded));
        if (pixels.data() == null) {
            throw new IllegalStateException("Bild nicht lesbar: " + name);
        }
        return new Image(pixels.width(), pixels.height(), pixels.data().copyToJavaArray());
    }

    static byte[] fetch(String url) {
        Int8Array data = fetchArray(url);
        return data == null ? null : data.copyToJavaArray();
    }

    private record Pixels(int width, int height, Int8Array data) {
    }

    @JSFunctor
    private interface Fetched extends JSObject {
        void accept(Int8Array data);
    }

    @JSFunctor
    private interface Decoded extends JSObject {
        void accept(int width, int height, Int8Array data);
    }

    @Async
    private static native Int8Array fetchArray(String url);

    private static void fetchArray(String url, AsyncCallback<Int8Array> callback) {
        get(url, callback::complete);
    }

    @JSBody(params = {"url", "done"}, script = """
            fetch(url).then(r => r.ok ? r.arrayBuffer() : Promise.reject(new Error(r.status)))
              .then(b => done(new Int8Array(b)), () => done(null));""")
    private static native void get(String url, Fetched done);

    @Async
    private static native Pixels pixels(Int8Array encoded);

    private static void pixels(Int8Array encoded, AsyncCallback<Pixels> callback) {
        decodeImage(encoded, (width, height, data) -> callback.complete(new Pixels(width, height, data)));
    }

    // Ueber WebGL statt 2D-Canvas: getImageData wuerde Farben unter kleinem Alpha verfaelschen.
    @JSBody(params = {"encoded", "done"}, script = """
            createImageBitmap(new Blob([encoded]), { premultiplyAlpha: 'none', colorSpaceConversion: 'none' })
              .then(bitmap => {
                const state = window.kagayakiDecoder
                  || (window.kagayakiDecoder = document.createElement('canvas').getContext('webgl2'));
                const gl = state;
                const texture = gl.createTexture();
                const target = gl.createFramebuffer();
                gl.bindTexture(gl.TEXTURE_2D, texture);
                gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, bitmap);
                gl.bindFramebuffer(gl.FRAMEBUFFER, target);
                gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, texture, 0);
                const data = new Uint8Array(bitmap.width * bitmap.height * 4);
                gl.readPixels(0, 0, bitmap.width, bitmap.height, gl.RGBA, gl.UNSIGNED_BYTE, data);
                gl.deleteFramebuffer(target);
                gl.deleteTexture(texture);
                done(bitmap.width, bitmap.height, new Int8Array(data.buffer));
              }).catch(() => done(0, 0, null));""")
    private static native void decodeImage(Int8Array encoded, Decoded done);
}
