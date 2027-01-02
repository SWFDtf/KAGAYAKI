package de.swfdtf.tools;

import de.swfdtf.state.ContentHash;
import de.swfdtf.state.MerkleTimelineDag;
import de.swfdtf.state.TimelineNode;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;

/**
 * Draws a finished save tree as a vector poster in SVG and PDF, with CG thumbnails where given ({@code #2366}). The
 * PDF uses the built-in Helvetica, so characters outside Windows-1252 appear as {@code ?} there.
 */
public final class TimelinePosterExporter {

    private static final int BOX_WIDTH = 160;
    private static final int BOX_HEIGHT = 48;
    private static final int COLUMN = 200;
    private static final int ROW = 60;
    private static final int THUMB = 40;
    private static final int LABEL = 18;
    private static final Charset PDF_TEXT = Charset.forName("windows-1252");
    /** Largest page side that PDF readers accept. */
    private static final int MAX_PAGE = 14_400;

    private record Box(int x, int y, String label, byte[] thumbnail) {
    }

    private record Layout(List<Box> boxes, List<int[]> edges, int width, int height) {
    }

    private TimelinePosterExporter() {
    }

    private static Layout layout(MerkleTimelineDag dag, Map<ContentHash, byte[]> thumbnails) {
        Map<ContentHash, Box> placed = new HashMap<>();
        List<Box> boxes = new ArrayList<>();
        List<int[]> edges = new ArrayList<>();
        Map<Integer, Integer> rows = new HashMap<>();
        int width = 0;
        int height = 0;
        for (TimelineNode node : dag.nodesInTopologicalOrder()) {
            int column = dag.generation(node.id());
            int row = rows.merge(column, 1, Integer::sum) - 1;
            String label = node.edge().label();
            Box box = new Box(20 + column * COLUMN, 20 + row * ROW,
                    label.length() > LABEL ? label.substring(0, LABEL - 1) + "…" : label,
                    thumbnails.get(node.id()));
            placed.put(node.id(), box);
            boxes.add(box);
            for (ContentHash parent : node.parents()) {
                Box from = placed.get(parent);
                edges.add(new int[] {from.x() + BOX_WIDTH, from.y() + BOX_HEIGHT / 2, box.x(),
                        box.y() + BOX_HEIGHT / 2});
            }
            width = Math.max(width, box.x() + BOX_WIDTH + 20);
            height = Math.max(height, box.y() + BOX_HEIGHT + 20);
        }
        return new Layout(boxes, edges, width, height);
    }

    /**
     * SVG poster.
     *
     * @param dag        save tree
     * @param thumbnails PNG per node, may be empty
     * @return SVG document
     */
    public static String svg(MerkleTimelineDag dag, Map<ContentHash, byte[]> thumbnails) {
        Layout layout = layout(dag, thumbnails);
        StringBuilder out = new StringBuilder(String.format(Locale.ROOT,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" font-family=\"Helvetica\" "
                        + "font-size=\"12\">%n", layout.width(), layout.height()));
        for (int[] e : layout.edges()) {
            out.append(String.format(Locale.ROOT, "<line x1=\"%d\" y1=\"%d\" x2=\"%d\" y2=\"%d\" stroke=\"#777\"/>%n",
                    e[0], e[1], e[2], e[3]));
        }
        for (Box box : layout.boxes()) {
            out.append(String.format(Locale.ROOT,
                    "<rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\" fill=\"none\" stroke=\"#000\"/>%n",
                    box.x(), box.y(), BOX_WIDTH, BOX_HEIGHT));
            int textX = box.x() + 6;
            if (box.thumbnail() != null) {
                out.append(String.format(Locale.ROOT,
                        "<image x=\"%d\" y=\"%d\" width=\"%d\" height=\"%d\" href=\"data:image/png;base64,%s\"/>%n",
                        box.x() + 4, box.y() + 4, THUMB, THUMB,
                        Base64.getEncoder().encodeToString(box.thumbnail())));
                textX += THUMB;
            }
            out.append(String.format(Locale.ROOT, "<text x=\"%d\" y=\"%d\">%s</text>%n", textX, box.y() + 28,
                    box.label().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")));
        }
        return out.append("</svg>\n").toString();
    }

    /**
     * One-page PDF poster.
     *
     * @param dag        save tree
     * @param thumbnails PNG per node, may be empty
     * @return PDF file
     * @throws IllegalArgumentException if a thumbnail is not a readable image
     */
    public static byte[] pdf(MerkleTimelineDag dag, Map<ContentHash, byte[]> thumbnails) {
        Layout layout = layout(dag, thumbnails);
        double scale = Math.min(1.0, (double) MAX_PAGE / Math.max(1, Math.max(layout.width(), layout.height())));
        int height = layout.height();
        StringBuilder page = new StringBuilder(String.format(Locale.ROOT, "%.5f 0 0 %.5f 0 0 cm 0.5 w%n",
                scale, scale));
        for (int[] e : layout.edges()) {
            page.append(String.format(Locale.ROOT, "%d %d m %d %d l S%n", e[0], height - e[1], e[2], height - e[3]));
        }
        List<byte[]> images = new ArrayList<>();
        for (Box box : layout.boxes()) {
            page.append(String.format(Locale.ROOT, "%d %d %d %d re S%n", box.x(), height - box.y() - BOX_HEIGHT,
                    BOX_WIDTH, BOX_HEIGHT));
            int textX = box.x() + 6;
            if (box.thumbnail() != null) {
                page.append(String.format(Locale.ROOT, "q %d 0 0 %d %d %d cm /I%d Do Q%n", THUMB, THUMB,
                        box.x() + 4, height - box.y() - 4 - THUMB, images.size()));
                images.add(image(box.thumbnail()));
                textX += THUMB;
            }
            page.append(String.format(Locale.ROOT, "BT /F1 12 Tf %d %d Td <", textX, height - box.y() - 28));
            for (byte b : box.label().getBytes(PDF_TEXT)) {
                page.append(String.format(Locale.ROOT, "%02X", b & 0xFF));
            }
            page.append("> Tj ET\n");
        }

        StringBuilder names = new StringBuilder();
        for (int i = 0; i < images.size(); i++) {
            names.append("/I").append(i).append(' ').append(6 + i).append(" 0 R ");
        }
        List<byte[]> objects = new ArrayList<>();
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        objects.add(ascii("<< /Type /Pages /Kids [3 0 R] /Count 1 >>"));
        objects.add(ascii(String.format(Locale.ROOT,
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %.2f %.2f] /Contents 4 0 R /Resources "
                        + "<< /Font << /F1 5 0 R >> /XObject << %s>> >> >>",
                layout.width() * scale, height * scale, names)));
        byte[] content = ascii(page.toString());
        objects.add(stream("", content));
        objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objects.addAll(images);
        return document(objects);
    }

    private static byte[] document(List<byte[]> objects) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(ascii("%PDF-1.4\n"));
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(out.size());
            out.writeBytes(ascii((i + 1) + " 0 obj\n"));
            out.writeBytes(objects.get(i));
            out.writeBytes(ascii("\nendobj\n"));
        }
        int xref = out.size();
        out.writeBytes(ascii("xref\n0 " + (objects.size() + 1) + "\n0000000000 65535 f \n"));
        for (int offset : offsets) {
            out.writeBytes(ascii(String.format(Locale.ROOT, "%010d 00000 n %n", offset).replace("\r", "")));
        }
        out.writeBytes(ascii("trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref
                + "\n%%EOF\n"));
        return out.toByteArray();
    }

    private static byte[] stream(String entries, byte[] data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(ascii("<< " + entries + "/Length " + data.length + " >>\nstream\n"));
        out.writeBytes(data);
        out.writeBytes(ascii("\nendstream"));
        return out.toByteArray();
    }

    private static byte[] image(byte[] png) {
        ByteBuffer source = MemoryUtil.memAlloc(png.length).put(png).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var width = stack.mallocInt(1);
            var height = stack.mallocInt(1);
            var channels = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(source, width, height, channels, 3);
            if (pixels == null) {
                throw new IllegalArgumentException("unreadable thumbnail: " + STBImage.stbi_failure_reason());
            }
            byte[] rgb = new byte[pixels.remaining()];
            pixels.get(rgb);
            STBImage.stbi_image_free(pixels.flip());
            ByteArrayOutputStream packed = new ByteArrayOutputStream();
            try (DeflaterOutputStream deflate = new DeflaterOutputStream(packed)) {
                deflate.write(rgb);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return stream("/Type /XObject /Subtype /Image /Width " + width.get(0) + " /Height " + height.get(0)
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode ", packed.toByteArray());
        } finally {
            MemoryUtil.memFree(source);
        }
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }
}
