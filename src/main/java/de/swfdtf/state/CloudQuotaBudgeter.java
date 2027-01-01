package de.swfdtf.state;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Shrinks the oldest thumbnails before a cloud quota overflows ({@code #2275}). */
public final class CloudQuotaBudgeter {

    /** Share of the quota at which shrinking starts. */
    public static final double THRESHOLD = 0.9;

    private static final int MIN_EDGE = 32;

    private CloudQuotaBudgeter() {
    }

    /**
     * Halves old thumbnails until the total is below the threshold or nothing can shrink further.
     *
     * @param thumbnails PNG bytes, oldest first; the newest one is never touched
     * @param otherBytes bytes used by everything else, including the pending upload
     * @param quotaBytes cloud limit
     * @return thumbnails in the same order
     * @throws IOException if a thumbnail cannot be read or written
     */
    public static List<byte[]> fit(List<byte[]> thumbnails, long otherBytes, long quotaBytes) throws IOException {
        List<byte[]> result = new ArrayList<>(thumbnails);
        long total = otherBytes;
        for (byte[] thumbnail : result) {
            total += thumbnail.length;
        }
        long limit = (long) (quotaBytes * THRESHOLD);
        boolean shrunk = true;
        while (total >= limit && shrunk) {
            shrunk = false;
            for (int i = 0; i < result.size() - 1 && total >= limit; i++) {
                byte[] smaller = halve(result.get(i));
                if (smaller.length < result.get(i).length) {
                    total -= result.get(i).length - smaller.length;
                    result.set(i, smaller);
                    shrunk = true;
                }
            }
        }
        return result;
    }

    private static byte[] halve(byte[] png) throws IOException {
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(png));
        if (source == null) {
            throw new IOException("unreadable thumbnail");
        }
        if (Math.min(source.getWidth(), source.getHeight()) / 2 < MIN_EDGE) {
            return png;
        }
        BufferedImage target = new BufferedImage(source.getWidth() / 2, source.getHeight() / 2,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, 0, 0, target.getWidth(), target.getHeight(), null);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(target, "png", out);
        return out.toByteArray();
    }
}
