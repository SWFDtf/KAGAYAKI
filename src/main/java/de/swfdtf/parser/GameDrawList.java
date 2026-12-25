package de.swfdtf.parser;

import de.swfdtf.game.GameCanvas;
import de.swfdtf.graphics.SceneNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Zeichenflaeche, die ein Bild als Befehlsliste festhaelt und mitschreibt, welche Eingaben die Zeichner genommen
 * haben. Die Zeichner laufen im Spiel-Takt (vor dem Weiterschalten des Dialogs), gezeichnet wird danach aus der
 * Liste; Desktop und Web teilen sich diese Klasse.
 */
public final class GameDrawList implements GameCanvas {

    /**
     * Eingaben eines Bildes in den Koordinaten der Flaeche.
     *
     * @param mouseX  Zeiger x
     * @param mouseY  Zeiger y
     * @param clicked neu geklickt oder getippt
     * @param pressed neu gedrueckte Aktionen wie bei {@link GameCanvas#pressed}
     */
    public record Input(double mouseX, double mouseY, boolean clicked, Set<String> pressed) {
        /** Nichts gedrueckt, Zeiger ausserhalb. */
        public static final Input NONE = new Input(-1, -1, false, Set.of());
    }

    /** Ein Zeichenbefehl. */
    public sealed interface Command {
    }

    /**
     * Rechteck.
     *
     * @param x     links
     * @param y     oben
     * @param w     Breite
     * @param h     Hoehe
     * @param color Farbe
     */
    public record Rect(double x, double y, double w, double h, String color) implements Command {
    }

    /**
     * Linie.
     *
     * @param x1    Anfang
     * @param y1    Anfang
     * @param x2    Ende
     * @param y2    Ende
     * @param width Strichbreite
     * @param color Farbe
     */
    public record Line(double x1, double y1, double x2, double y2, double width, String color) implements Command {
    }

    /**
     * Bild.
     *
     * @param image Datei oder Bildname
     * @param x     links
     * @param y     oben
     * @param w     Breite
     * @param h     Hoehe
     */
    public record Image(String image, double x, double y, double w, double h) implements Command {
    }

    /**
     * Text.
     *
     * @param text  Text ohne Auswertung von Tags
     * @param x     links
     * @param y     Grundlinie
     * @param color Farbe
     */
    public record Text(String text, double x, double y, String color) implements Command {
    }

    /** Schriftgroesse von {@link GameCanvas#text} in logischen Pixeln. */
    public static final double TEXT_SIZE = 28;

    private final double width;
    private final double height;
    private final Input input;
    private final List<Command> commands = new ArrayList<>();
    private final Set<String> used = new LinkedHashSet<>();
    private boolean tookClick;

    /**
     * Leere Flaeche.
     *
     * @param width  Breite
     * @param height Hoehe
     * @param input  Eingaben des Bildes
     */
    public GameDrawList(double width, double height, Input input) {
        this.width = width;
        this.height = height;
        this.input = Objects.requireNonNull(input, "input");
    }

    /**
     * Befehle in Zeichenreihenfolge.
     *
     * @return Befehle
     */
    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    /**
     * Aktionen, die {@link #pressed} mit {@code true} beantwortet hat; sie schalten nicht auch den Dialog weiter.
     *
     * @return Aktionen
     */
    public Set<String> usedActions() {
        return Collections.unmodifiableSet(used);
    }

    /**
     * Ob der Klick an dieser Stelle dem Zeichner gehoert: er hat {@link #clicked} mit {@code true} gelesen und dort
     * etwas gezeichnet.
     *
     * @param x Stelle
     * @param y Stelle
     * @return ob der Klick nicht weitergereicht werden darf
     */
    public boolean consumesClick(double x, double y) {
        return tookClick && covers(x, y);
    }

    private boolean covers(double x, double y) {
        for (Command command : commands) {
            boolean hit = switch (command) {
                case Rect r -> inside(x, y, r.x(), r.y(), r.w(), r.h());
                case Image i -> inside(x, y, i.x(), i.y(), i.w(), i.h());
                // Breite geschaetzt: die Schrift kennt erst die Ausgabe.
                case Text t -> inside(x, y, t.x(), t.y() - TEXT_SIZE, t.text().length() * TEXT_SIZE * 0.5,
                        TEXT_SIZE * 1.25);
                case Line l -> distance(x, y, l) <= Math.max(4, l.width() / 2);
            };
            if (hit) {
                return true;
            }
        }
        return false;
    }

    private static boolean inside(double px, double py, double x, double y, double w, double h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    private static double distance(double px, double py, Line line) {
        double dx = line.x2() - line.x1();
        double dy = line.y2() - line.y1();
        double squared = dx * dx + dy * dy;
        double t = squared == 0 ? 0
                : Math.max(0, Math.min(1, ((px - line.x1()) * dx + (py - line.y1()) * dy) / squared));
        return Math.hypot(px - line.x1() - t * dx, py - line.y1() - t * dy);
    }

    private static String checked(String color) {
        // Schon hier pruefen, damit der Fehler die Zeile im Zeichner nennt.
        SceneNode.parseHexRgba(color);
        return color;
    }

    @Override
    public double width() {
        return width;
    }

    @Override
    public double height() {
        return height;
    }

    @Override
    public void rect(double x, double y, double w, double h, String color) {
        commands.add(new Rect(x, y, w, h, checked(color)));
    }

    @Override
    public void line(double x1, double y1, double x2, double y2, double lineWidth, String color) {
        commands.add(new Line(x1, y1, x2, y2, lineWidth, checked(color)));
    }

    @Override
    public void image(String image, double x, double y, double w, double h) {
        commands.add(new Image(Objects.requireNonNull(image, "image"), x, y, w, h));
    }

    @Override
    public void text(String text, double x, double y, String color) {
        commands.add(new Text(String.valueOf(text), x, y, checked(color)));
    }

    @Override
    public double mouseX() {
        return input.mouseX();
    }

    @Override
    public double mouseY() {
        return input.mouseY();
    }

    @Override
    public boolean clicked() {
        tookClick |= input.clicked();
        return input.clicked();
    }

    @Override
    public boolean pressed(String action) {
        boolean down = input.pressed().contains(action);
        if (down) {
            used.add(action);
        }
        return down;
    }
}
