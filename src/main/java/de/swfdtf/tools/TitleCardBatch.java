package de.swfdtf.tools;

import de.swfdtf.graphics.BiDiRtlTextEngine;
import de.swfdtf.graphics.FontAtlas;
import de.swfdtf.graphics.UnicodeBidiAlgorithm;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaLocalizationBridge;
import de.swfdtf.state.LocalizationManager;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Titelkarten je Sprache aus einer SVG-Vorlage ({@code #2761}). Gelesen werden {@code viewBox}, {@code rect} und
 * {@code text}; Texte kommen aus den {@code translate}-Blöcken und werden auf {@code textLength} eingepasst.
 * {@code font-family} nennt eine Datei unter {@code assets/fonts}, {@code {lang}} darin steht für die Sprache.
 */
public final class TitleCardBatch {

    private TitleCardBatch() {
    }

    /**
     * Einstieg: {@code <Projekt> <Vorlage.svg> <Zielordner> <Sprache>...}.
     *
     * @param args Argumente
     * @throws IOException wie {@link #build}
     */
    public static void main(String[] args) throws IOException {
        build(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]), List.of(args).subList(3, args.length))
                .forEach(System.out::println);
    }

    /**
     * Baut {@code <vorlage>_<sprache>.jpg} für jede Sprache.
     *
     * @param projectRoot Projektverzeichnis
     * @param template    SVG-Vorlage
     * @param target      Zielordner
     * @param languages   Sprachen
     * @return geschriebene Dateien
     * @throws IOException wenn Lesen, Schreiben oder die Vorlage scheitert oder einer Schrift Zeichen fehlen
     */
    public static List<Path> build(Path projectRoot, Path template, Path target, List<String> languages)
            throws IOException {
        LocalizationManager localization = new LocalizationManager();
        VJavaLocalizationBridge.indexProject(localization, ProjectScanner.scan(projectRoot));
        Element svg = parse(Files.readAllBytes(template));
        String[] box = svg.getAttribute("viewBox").trim().split("[ ,]+");
        int width = Math.round(Float.parseFloat(box[2]));
        int height = Math.round(Float.parseFloat(box[3]));
        String name = template.getFileName().toString().replaceFirst("(?i)\\.svg$", "");
        List<Path> written = new ArrayList<>();
        for (String language : languages) {
            SoftCanvas canvas = new SoftCanvas(width, height);
            for (Node node = svg.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (node instanceof Element element) {
                    if ("rect".equals(element.getTagName())) {
                        canvas.fill(px(element, "x"), px(element, "y"), px(element, "width"), px(element, "height"),
                                element.getAttribute("fill"));
                    } else if ("text".equals(element.getTagName())) {
                        String source = element.getTextContent().trim();
                        draw(canvas, projectRoot, element, language,
                                localization.translateDialogueTo(language, null, source));
                    }
                }
            }
            Path file = target.resolve(name + "_" + language + ".jpg");
            canvas.writeJpeg(file);
            written.add(file);
        }
        return written;
    }

    private static void draw(SoftCanvas canvas, Path root, Element element, String language, String text)
            throws IOException {
        byte[] font = Files.readAllBytes(root.resolve("assets/fonts")
                .resolve(element.getAttribute("font-family").replace("{lang}", language)));
        String shaped = UnicodeBidiAlgorithm.toVisual(BiDiRtlTextEngine.shape(text), -1);
        float size = Float.parseFloat(element.getAttribute("font-size"));
        float available = element.hasAttribute("textLength")
                ? Float.parseFloat(element.getAttribute("textLength")) : canvas.width * 0.9f;
        float width;
        try (FontAtlas probe = FontAtlas.fromTrueTypeBytes(font, size, false)) {
            var missing = shaped.codePoints().filter(cp -> !probe.supportsCodepoint(cp)).findFirst();
            if (missing.isPresent()) {
                throw new IOException(String.format(java.util.Locale.ROOT,
                        "%s: der Schrift %s fehlt U+%04X", language, element.getAttribute("font-family"),
                        missing.getAsInt()));
            }
            width = probe.measureTextWidth(shaped, size, 0.0f);
        }
        float fitted = width > available ? size * available / width : size;
        try (FontAtlas atlas = FontAtlas.fromTrueTypeBytes(font, fitted, false)) {
            float drawn = atlas.measureTextWidth(shaped, fitted, 0.0f);
            float x = Float.parseFloat(element.getAttribute("x"));
            x -= switch (element.getAttribute("text-anchor")) {
                case "middle" -> drawn / 2.0f;
                case "end" -> drawn;
                default -> 0.0f;
            };
            canvas.text(atlas, shaped, x, Float.parseFloat(element.getAttribute("y")), element.getAttribute("fill"));
        }
    }

    private static int px(Element element, String attribute) {
        String value = element.getAttribute(attribute);
        return value.isEmpty() ? 0 : Math.round(Float.parseFloat(value));
    }

    private static Element parse(byte[] svg) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(svg)).getDocumentElement();
        } catch (ParserConfigurationException | org.xml.sax.SAXException e) {
            throw new IOException("Vorlage ist kein lesbares SVG: " + e.getMessage(), e);
        }
    }
}
