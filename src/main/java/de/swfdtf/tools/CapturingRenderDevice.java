package de.swfdtf.tools;

import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.ShaderDialect;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Objects;

/**
 * {@link RenderDevice}-Dekorierer, der Einreichungen eines Frames als {@link FrameCapture} aufzeichnet
 * ({@code #4645}): jede {@link #submit} wird zu einem Pass mit dem Render-Target als Attachment {@code color}, jedes
 * {@link RenderCommandBuffer.DrawTriangles} zu einem Draw. Außerhalb von {@link #beginCapture}/{@link #endCapture}
 * reicht er nur an das Backend weiter.
 */
public final class CapturingRenderDevice implements RenderDevice {

    private final RenderDevice delegate;
    private final FrameCaptureRecorder recorder = new FrameCaptureRecorder(0);
    private boolean capturing;
    private int submits;

    /**
     * Erzeugt den Dekorierer.
     *
     * @param delegate das eigentliche Backend
     */
    public CapturingRenderDevice(RenderDevice delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * Beginnt die Aufzeichnung eines Frames.
     *
     * @param label Name
     */
    public void beginCapture(String label) {
        recorder.beginFrame(label);
        capturing = true;
        submits = 0;
    }

    /**
     * Beendet die Aufzeichnung.
     *
     * @return das Capture
     */
    public FrameCapture endCapture() {
        capturing = false;
        return recorder.endFrame();
    }

    @Override
    public String backendName() {
        return delegate.backendName();
    }

    @Override
    public ShaderDialect shaderDialect() {
        return delegate.shaderDialect();
    }

    @Override
    public int maxTextureSize() {
        return delegate.maxTextureSize();
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return delegate.supportsRenderTargetFormat(format);
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        if (!capturing) {
            delegate.submit(commands, target);
            return;
        }
        AttachmentFormat format = target.format() == RenderTargetFormat.RGBA8 ? AttachmentFormat.RGBA8_UNORM
                : AttachmentFormat.RGBA16F;
        FrameCapture.AttachmentDesc desc = new FrameCapture.AttachmentDesc("color", format, target.width(),
                target.height());
        recorder.beginPass("submit " + submits++, List.of(desc), d -> encode(target, d.format()));
        delegate.submit(commands, target);
        int draw = 0;
        for (RenderCommandBuffer.Command c : commands.commands()) {
            if (c instanceof RenderCommandBuffer.DrawTriangles t) {
                recorder.recordDraw("triangles " + draw++, t.triangleCount() * 3L, 1, List.of("color"));
            }
        }
        recorder.endPass();
    }

    private static byte[] encode(RenderTarget target, AttachmentFormat format) {
        float[] pixels = target.pixels();
        ByteBuffer out = ByteBuffer.allocate(pixels.length * (format == AttachmentFormat.RGBA8_UNORM ? 1 : 2))
                .order(ByteOrder.LITTLE_ENDIAN);
        for (float v : pixels) {
            if (format == AttachmentFormat.RGBA8_UNORM) {
                out.put((byte) Math.round(Math.max(0f, Math.min(1f, v)) * 255f));
            } else {
                out.putShort(Float.floatToFloat16(v));
            }
        }
        return out.array();
    }
}
