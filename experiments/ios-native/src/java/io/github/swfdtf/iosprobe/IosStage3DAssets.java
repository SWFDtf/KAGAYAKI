package io.github.swfdtf.iosprobe;

import de.swfdtf.graphics.stage3d.Stage3DAssets;
import de.swfdtf.graphics.stage3d.render.ProjectStage3DAssets;
import org.graalvm.nativeimage.PinnedObject;
import org.graalvm.nativeimage.c.function.CFunction;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CIntPointer;
import org.graalvm.word.WordFactory;

import java.io.IOException;
import java.nio.file.Path;

/** Dateien wie am Desktop; Bilder dekodiert UIKit ({@code src/host/gl3.m}), weil es kein STB gibt. */
final class IosStage3DAssets implements Stage3DAssets {

    private final ProjectStage3DAssets files;

    IosStage3DAssets(Path project) {
        files = new ProjectStage3DAssets(project, null);
    }

    @Override
    public byte[] bytes(String path) throws IOException {
        return files.bytes(path);
    }

    @Override
    public Image decode(byte[] encoded, String name) {
        int[] size = new int[2];
        try (PinnedObject data = PinnedObject.create(encoded); PinnedObject into = PinnedObject.create(size)) {
            CCharPointer source = data.addressOfArrayElement(0);
            CIntPointer measured = into.addressOfArrayElement(0);
            if (kg_image_decode(source, encoded.length, measured, WordFactory.nullPointer()) == 0) {
                throw new IllegalStateException("Bild nicht dekodierbar: " + name);
            }
            byte[] rgba = new byte[size[0] * size[1] * 4];
            try (PinnedObject pixels = PinnedObject.create(rgba)) {
                kg_image_decode(source, encoded.length, measured, pixels.addressOfArrayElement(0));
            }
            return new Image(size[0], size[1], rgba);
        }
    }

    @CFunction("kg_image_decode")
    private static native int kg_image_decode(CCharPointer data, int length, CIntPointer size, CCharPointer pixels);
}
