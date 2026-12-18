package de.swfdtf.tools;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.Objects;

/**
 * Liest Attachments eines OpenGL-Framebuffer-Objekts für den {@link FrameCaptureRecorder} zurück ({@code #4645}) per
 * {@code glReadPixels} in ihrem eigenen Format (kein Umweg über RGBA8). Das Ergebnis hat Zeile 0 oben (OpenGL
 * liefert unten zuerst; die Zeilen werden umgedreht). Der aufrufende Thread braucht den GL-Kontext.
 */
public final class GlFramebufferReader implements FrameCaptureRecorder.AttachmentReader {

    private final int framebuffer;
    private final Map<String, Integer> colorIndex;
    private final String depthName;

    /**
     * Erzeugt einen Leser.
     *
     * @param framebuffer FBO-Name
     * @param colorIndex Attachmentname → Index des Farb-Attachments ({@code GL_COLOR_ATTACHMENT0 + index})
     * @param depthName Name des Tiefen-Attachments oder {@code null}
     */
    public GlFramebufferReader(int framebuffer, Map<String, Integer> colorIndex, String depthName) {
        this.framebuffer = framebuffer;
        this.colorIndex = Map.copyOf(colorIndex);
        this.depthName = depthName;
    }

    @Override
    public byte[] read(FrameCapture.AttachmentDesc desc) {
        Objects.requireNonNull(desc, "desc");
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousReadBuffer = GL11.glGetInteger(GL11.GL_READ_BUFFER);
        int previousAlignment = GL11.glGetInteger(GL11.GL_PACK_ALIGNMENT);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, framebuffer);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        try {
            int glFormat;
            int glType;
            if (desc.format().isDepth()) {
                if (!desc.name().equals(depthName)) {
                    throw new IllegalArgumentException("Kein Tiefen-Attachment " + desc.name());
                }
                glFormat = GL11.GL_DEPTH_COMPONENT;
                glType = GL11.GL_FLOAT;
            } else {
                Integer index = colorIndex.get(desc.name());
                if (index == null) {
                    throw new IllegalArgumentException("Unbekanntes Farb-Attachment " + desc.name());
                }
                GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0 + index);
                glFormat = switch (desc.format()) {
                    case RGBA8_UNORM, RGBA8_SRGB, RGBA16F, RGBA32F -> GL11.GL_RGBA;
                    case BGRA8_UNORM -> GL12.GL_BGRA;
                    case R8_UNORM, R16F, R32F -> GL11.GL_RED;
                    case RG8_UNORM -> GL30.GL_RG;
                    default -> throw new IllegalArgumentException("Format " + desc.format());
                };
                glType = switch (desc.format()) {
                    case RGBA8_UNORM, RGBA8_SRGB, BGRA8_UNORM, R8_UNORM, RG8_UNORM -> GL11.GL_UNSIGNED_BYTE;
                    case RGBA16F, R16F -> GL30.GL_HALF_FLOAT;
                    default -> GL11.GL_FLOAT;
                };
            }
            ByteBuffer buffer = BufferUtils.createByteBuffer(desc.byteSize());
            GL11.glReadPixels(0, 0, desc.width(), desc.height(), glFormat, glType, buffer);
            byte[] bottomUp = new byte[desc.byteSize()];
            buffer.get(bottomUp);
            int row = desc.width() * desc.format().bytesPerPixel();
            byte[] topDown = new byte[bottomUp.length];
            for (int y = 0; y < desc.height(); y++) {
                System.arraycopy(bottomUp, (desc.height() - 1 - y) * row, topDown, y * row, row);
            }
            return topDown;
        } finally {
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, previousAlignment);
            GL11.glReadBuffer(previousReadBuffer);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
        }
    }
}
