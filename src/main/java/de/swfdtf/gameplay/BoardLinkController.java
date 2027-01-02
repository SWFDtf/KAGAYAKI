package de.swfdtf.gameplay;

import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Rote-Fäden-Verknüpfung auf dem Evidence-Board ({@code #3058}, {@code DETECTIVE_BOARD}): verwaltet
 * Indizien-Karten mit Weltkoordinaten und normierten Ankerpunkten, interaktives Ziehen, Färben und
 * Beschriften von Verbindungslinien sowie eine Zoom- und Pan-Kamera ({@link Camera2D}).
 *
 * <p>Jeder verknüpfte Faden löst seine Bildschirmkoordinaten bei jedem Abruf direkt aus den aktuellen
 * Karten-Ankerpunkten über dieselbe Welt-zu-Bildschirm-Projektion auf, sodass Links bei beliebigem Zoom,
 * Pan und Kartenverschieben pixelgenau an den Karten-Ankerpunkten verankert bleiben.</p>
 */
public final class BoardLinkController {

    /** Standardfarbe für rote Verbindungsfäden auf der Pinnwand. */
    public static final String DEFAULT_LINK_COLOR = "#d93838";
    /** Kleinster zulässiger Zoomfaktor. */
    public static final double MIN_ZOOM = 0.25;
    /** Größter zulässiger Zoomfaktor. */
    public static final double MAX_ZOOM = 4.0;

    /**
     * 2D-Punkt in Welt- oder Bildschirmkoordinaten.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     */
    public record Point2D(double x, double y) {
    }

    /**
     * Indizien- oder Aussagenkarte auf der Pinnwand.
     *
     * @param id         eindeutige Karten-ID
     * @param title      Anzeigetitel
     * @param x          linke obere Welt-X-Koordinate
     * @param y          linke obere Welt-Y-Koordinate
     * @param width      Kartenbreite in Weltkoordinaten ({@code > 0})
     * @param height     Kartenhöhe in Weltkoordinaten ({@code > 0})
     * @param anchorRelX normierter Anker-X innerhalb der Karte ({@code 0..1})
     * @param anchorRelY normierter Anker-Y innerhalb der Karte ({@code 0..1})
     */
    public record BoardCard(
            String id,
            String title,
            double x,
            double y,
            double width,
            double height,
            double anchorRelX,
            double anchorRelY
    ) {
        /** Prüft die Kartenwerte. */
        public BoardCard {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Karten-ID darf nicht leer sein");
            }
            title = title == null || title.isBlank() ? id : title;
            if (!(width > 0.0) || !(height > 0.0)) {
                throw new IllegalArgumentException("Kartengröße muss positiv sein: " + width + "x" + height);
            }
            if (!(anchorRelX >= 0.0 && anchorRelX <= 1.0 && anchorRelY >= 0.0 && anchorRelY <= 1.0)) {
                throw new IllegalArgumentException("Anker muss in [0, 1] liegen");
            }
        }

        /**
         * Berechnet den Ankerpunkt der Karte in Weltkoordinaten.
         *
         * @return Welt-Ankerpunkt
         */
        public Point2D worldAnchor() {
            return new Point2D(x + width * anchorRelX, y + height * anchorRelY);
        }

        /**
         * Prüft, ob ein Weltpunkt innerhalb der Kartenfläche liegt.
         *
         * @param wx Welt-X
         * @param wy Welt-Y
         * @return {@code true} bei Treffer
         */
        public boolean containsWorld(double wx, double wy) {
            return wx >= x && wx <= x + width && wy >= y && wy <= y + height;
        }
    }

    /**
     * Verbindungslinie (Faden) zwischen zwei Indizien-Karten.
     *
     * @param id         eindeutige Link-ID
     * @param fromCardId Quellkarte
     * @param toCardId   Zielkarte
     * @param colorHex   Hex-Farbcode (z. B. {@code "#d93838"})
     * @param label      optionale Beschriftung des Fadens
     */
    public record BoardLink(String id, String fromCardId, String toCardId, String colorHex, String label) {
        /** Prüft und normiert die Felder. */
        public BoardLink {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Link-ID darf nicht leer sein");
            }
            if (fromCardId == null || fromCardId.isBlank() || toCardId == null || toCardId.isBlank()) {
                throw new IllegalArgumentException("Quell- und Zielkarte dürfen nicht leer sein");
            }
            if (fromCardId.equals(toCardId)) {
                throw new IllegalArgumentException("Selbstverknüpfung nicht erlaubt: " + fromCardId);
            }
            colorHex = normalizeColor(colorHex);
            label = label == null ? "" : label.trim();
        }
    }

    /**
     * Projizierte Verbindungslinie in Bildschirmkoordinaten.
     *
     * @param link   zugrunde liegender Link
     * @param startX Bildschirm-X des Quellankers
     * @param startY Bildschirm-Y des Quellankers
     * @param endX   Bildschirm-X des Zielankers
     * @param endY   Bildschirm-Y des Zielankers
     */
    public record ResolvedLink(BoardLink link, double startX, double startY, double endX, double endY) {
    }

    /**
     * Aktiver Ziehvorgang eines neuen Fadens.
     *
     * @param fromCardId     Ausgangskarte
     * @param colorHex       Farbe des gezogenen Fadens
     * @param label          Beschriftung des gezogenen Fadens
     * @param cursorWorldX   aktuelle Zeiger-Welt-X-Koordinate
     * @param cursorWorldY   aktuelle Zeiger-Welt-Y-Koordinate
     * @param startScreenX   Bildschirm-X des Quellankers
     * @param startScreenY   Bildschirm-Y des Quellankers
     * @param currentScreenX aktuelle Bildschirm-X des Zeigers
     * @param currentScreenY aktuelle Bildschirm-Y des Zeigers
     */
    public record DragPreview(
            String fromCardId,
            String colorHex,
            String label,
            double cursorWorldX,
            double cursorWorldY,
            double startScreenX,
            double startScreenY,
            double currentScreenX,
            double currentScreenY
    ) {
    }

    private final Camera2D camera = new Camera2D();
    private final Map<String, BoardCard> cards = new LinkedHashMap<>();
    private final Map<String, BoardLink> links = new LinkedHashMap<>();
    private double viewportWidth;
    private double viewportHeight;
    private int nextLinkSeq = 1;

    private String draggingFromCardId;
    private String draggingColorHex;
    private String draggingLabel;
    private double dragWorldX;
    private double dragWorldY;

    /**
     * Erzeugt einen Pinnwand-Link-Controller mit Standard-Viewport {@code 1920×1080}.
     */
    public BoardLinkController() {
        this(1920.0, 1080.0);
    }

    /**
     * Erzeugt einen Pinnwand-Link-Controller für eine gegebene Bildschirmgröße.
     *
     * @param viewportWidth  Viewport-Breite ({@code > 0})
     * @param viewportHeight Viewport-Höhe ({@code > 0})
     */
    public BoardLinkController(double viewportWidth, double viewportHeight) {
        resizeViewport(viewportWidth, viewportHeight);
        camera.lookAt(viewportWidth * 0.5, viewportHeight * 0.5);
        camera.setZoom(1.0);
    }

    /**
     * Ändert die Viewport-Größe.
     *
     * @param newWidth  Breite ({@code > 0})
     * @param newHeight Höhe ({@code > 0})
     */
    public void resizeViewport(double newWidth, double newHeight) {
        if (!(newWidth > 0.0) || !(newHeight > 0.0)) {
            throw new IllegalArgumentException("Viewport muss positiv sein: " + newWidth + "x" + newHeight);
        }
        this.viewportWidth = newWidth;
        this.viewportHeight = newHeight;
    }

    /**
     * Liefert die zugrunde liegende Kamera.
     *
     * @return Pinnwand-Kamera
     */
    public Camera2D camera() {
        return camera;
    }

    /**
     * Verschiebt die Kamera um ein Bildschirm-Delta (z. B. beim Maus-Panning).
     *
     * @param dxScreen horizontale Bildschirmverschiebung in Pixeln
     * @param dyScreen vertikale Bildschirmverschiebung in Pixeln
     */
    public void panByScreenDelta(double dxScreen, double dyScreen) {
        double z = camera.zoom();
        camera.lookAt(camera.x() - dxScreen / z, camera.y() - dyScreen / z);
    }

    /**
     * Verschiebt die Kamera direkt auf eine Weltkoordinate.
     *
     * @param worldX Welt-X
     * @param worldY Welt-Y
     */
    public void panToWorld(double worldX, double worldY) {
        camera.lookAt(worldX, worldY);
    }

    /**
     * Setzt den Zoomfaktor geklemmt auf {@code [MIN_ZOOM, MAX_ZOOM]} um die Viewport-Mitte.
     *
     * @param newZoom gewünschter Zoomfaktor
     */
    public void setZoom(double newZoom) {
        camera.setZoom(clampZoom(newZoom));
    }

    /**
     * Zoomt so auf den Zielwert, dass der Weltpunkt unter {@code (screenX, screenY)} bildschirmfest bleibt.
     *
     * @param newZoom gewünschter Zoomfaktor
     * @param screenX Bildschirm-X des Zoomfokus
     * @param screenY Bildschirm-Y des Zoomfokus
     */
    public void zoomAtScreenPoint(double newZoom, double screenX, double screenY) {
        Point2D before = screenToWorld(screenX, screenY);
        double clamped = clampZoom(newZoom);
        camera.setZoom(clamped);
        double newCamX = before.x() - (screenX - viewportWidth * 0.5) / clamped;
        double newCamY = before.y() - (screenY - viewportHeight * 0.5) / clamped;
        camera.lookAt(newCamX, newCamY);
    }

    /**
     * Projiziert einen Weltpunkt in Bildschirmkoordinaten.
     *
     * @param worldX Welt-X
     * @param worldY Welt-Y
     * @return Bildschirmkoordinaten
     */
    public Point2D worldToScreen(double worldX, double worldY) {
        double z = camera.zoom();
        double sx = (worldX - camera.x()) * z + viewportWidth * 0.5;
        double sy = (worldY - camera.y()) * z + viewportHeight * 0.5;
        return new Point2D(sx, sy);
    }

    /**
     * Projiziert einen Bildschirmpunkt in Weltkoordinaten.
     *
     * @param screenX Bildschirm-X
     * @param screenY Bildschirm-Y
     * @return Weltkoordinaten
     */
    public Point2D screenToWorld(double screenX, double screenY) {
        double z = camera.zoom();
        double wx = (screenX - viewportWidth * 0.5) / z + camera.x();
        double wy = (screenY - viewportHeight * 0.5) / z + camera.y();
        return new Point2D(wx, wy);
    }

    /**
     * Registriert oder ersetzt eine Indizien-Karte auf der Pinnwand.
     *
     * @param card Karten-Definition
     */
    public void addCard(BoardCard card) {
        Objects.requireNonNull(card, "card");
        cards.put(card.id(), card);
    }

    /**
     * Verschiebt eine vorhandene Karte an eine neue Weltposition; verknüpfte Fäden folgen automatisch.
     *
     * @param cardId    Karten-ID
     * @param newWorldX neue linke obere Welt-X
     * @param newWorldY neue linke obere Welt-Y
     * @return aktualisierte Karte
     */
    public BoardCard moveCard(String cardId, double newWorldX, double newWorldY) {
        BoardCard old = requireCard(cardId);
        BoardCard moved = new BoardCard(old.id(), old.title(), newWorldX, newWorldY,
                old.width(), old.height(), old.anchorRelX(), old.anchorRelY());
        cards.put(cardId, moved);
        return moved;
    }

    /**
     * Liefert alle registrierten Karten.
     *
     * @return unveränderliche Karten-Map
     */
    public Map<String, BoardCard> cards() {
        return Collections.unmodifiableMap(cards);
    }

    /**
     * Berechnet den aktuellen Bildschirm-Ankerpunkt einer Karte.
     *
     * @param cardId Karten-ID
     * @return projizierter Bildschirm-Ankerpunkt
     */
    public Point2D cardScreenAnchor(String cardId) {
        Point2D anchor = requireCard(cardId).worldAnchor();
        return worldToScreen(anchor.x(), anchor.y());
    }

    /**
     * Sucht die oberste Karte unter einer Bildschirmkoordinate.
     *
     * @param screenX Bildschirm-X
     * @param screenY Bildschirm-Y
     * @return getroffene Karte oder leer
     */
    public Optional<BoardCard> hitTestCard(double screenX, double screenY) {
        Point2D world = screenToWorld(screenX, screenY);
        BoardCard hit = null;
        for (BoardCard card : cards.values()) {
            if (card.containsWorld(world.x(), world.y())) {
                hit = card;
            }
        }
        return Optional.ofNullable(hit);
    }

    /**
     * Beginnt das Ziehen eines Fadens ab einer bekannten Ausgangskarte.
     *
     * @param fromCardId Ausgangskarte
     * @param colorHex   Farbe (optional, Standard {@link #DEFAULT_LINK_COLOR})
     * @param label      Beschriftung (optional)
     * @return aktive Ziehvorschau
     */
    public DragPreview beginDrag(String fromCardId, String colorHex, String label) {
        BoardCard card = requireCard(fromCardId);
        Point2D anchor = card.worldAnchor();
        this.draggingFromCardId = card.id();
        this.draggingColorHex = normalizeColor(colorHex);
        this.draggingLabel = label == null ? "" : label.trim();
        this.dragWorldX = anchor.x();
        this.dragWorldY = anchor.y();
        return dragPreview().orElseThrow();
    }

    /**
     * Beginnt das Ziehen eines Fadens ab einer Bildschirmkoordinate (trifft die dort liegende Karte).
     *
     * @param screenX  Bildschirm-X
     * @param screenY  Bildschirm-Y
     * @param colorHex Farbe (optional)
     * @param label    Beschriftung (optional)
     * @return aktive Ziehvorschau oder leer, wenn keine Karte getroffen wurde
     */
    public Optional<DragPreview> beginDragAtScreen(double screenX, double screenY, String colorHex, String label) {
        Optional<BoardCard> card = hitTestCard(screenX, screenY);
        if (card.isEmpty()) {
            return Optional.empty();
        }
        beginDrag(card.get().id(), colorHex, label);
        updateDragScreen(screenX, screenY);
        return dragPreview();
    }

    /**
     * Aktualisiert das freie Ende des aktuell gezogenen Fadens anhand von Bildschirmkoordinaten.
     *
     * @param screenX Bildschirm-X des Zeigers
     * @param screenY Bildschirm-Y des Zeigers
     * @return aktualisierte Ziehvorschau oder leer, falls kein Ziehvorgang aktiv ist
     */
    public Optional<DragPreview> updateDragScreen(double screenX, double screenY) {
        if (draggingFromCardId == null) {
            return Optional.empty();
        }
        Point2D world = screenToWorld(screenX, screenY);
        this.dragWorldX = world.x();
        this.dragWorldY = world.y();
        return dragPreview();
    }

    /**
     * Liefert die aktuelle Ziehvorschau in Bildschirmkoordinaten.
     *
     * @return Ziehvorschau oder leer
     */
    public Optional<DragPreview> dragPreview() {
        if (draggingFromCardId == null) {
            return Optional.empty();
        }
        Point2D start = cardScreenAnchor(draggingFromCardId);
        Point2D current = worldToScreen(dragWorldX, dragWorldY);
        return Optional.of(new DragPreview(draggingFromCardId, draggingColorHex, draggingLabel,
                dragWorldX, dragWorldY, start.x(), start.y(), current.x(), current.y()));
    }

    /**
     * Schließt den aktiven Ziehvorgang auf einer Zielkarte ab und erzeugt den Faden.
     *
     * @param toCardId Zielkarte
     * @return erzeugter Link oder leer bei ungültigem Ziel bzw. fehlendem Ziehvorgang
     */
    public Optional<BoardLink> completeDragToCard(String toCardId) {
        if (draggingFromCardId == null) {
            return Optional.empty();
        }
        String from = draggingFromCardId;
        String color = draggingColorHex;
        String label = draggingLabel;
        cancelDrag();
        if (toCardId == null || !cards.containsKey(toCardId) || from.equals(toCardId)) {
            return Optional.empty();
        }
        return Optional.of(addLink(from, toCardId, color, label));
    }

    /**
     * Schließt den aktiven Ziehvorgang an einer Bildschirmkoordinate ab.
     *
     * @param screenX Bildschirm-X
     * @param screenY Bildschirm-Y
     * @return erzeugter Link oder leer, falls keine gültige Zielkarte getroffen wurde
     */
    public Optional<BoardLink> completeDragAtScreen(double screenX, double screenY) {
        Optional<BoardCard> target = hitTestCard(screenX, screenY);
        if (target.isEmpty()) {
            cancelDrag();
            return Optional.empty();
        }
        return completeDragToCard(target.get().id());
    }

    /**
     * Bricht einen aktiven Ziehvorgang ab.
     */
    public void cancelDrag() {
        draggingFromCardId = null;
        draggingColorHex = null;
        draggingLabel = null;
    }

    /**
     * Legt direkt eine Verbindungslinie zwischen zwei vorhandenen Karten an.
     *
     * @param fromCardId Quellkarte
     * @param toCardId   Zielkarte
     * @param colorHex   Farbcode (optional, Standard {@link #DEFAULT_LINK_COLOR})
     * @param label      Beschriftung (optional)
     * @return angelegter Link
     */
    public BoardLink addLink(String fromCardId, String toCardId, String colorHex, String label) {
        requireCard(fromCardId);
        requireCard(toCardId);
        String id = "link_" + (nextLinkSeq++);
        BoardLink link = new BoardLink(id, fromCardId, toCardId, colorHex, label);
        links.put(id, link);
        return link;
    }

    /**
     * Ändert die Farbe einer bestehenden Verbindungslinie.
     *
     * @param linkId   Link-ID
     * @param colorHex neuer Hex-Farbcode
     * @return aktualisierter Link
     */
    public BoardLink recolorLink(String linkId, String colorHex) {
        BoardLink old = requireLink(linkId);
        BoardLink updated = new BoardLink(old.id(), old.fromCardId(), old.toCardId(), colorHex, old.label());
        links.put(linkId, updated);
        return updated;
    }

    /**
     * Ändert die Beschriftung einer bestehenden Verbindungslinie.
     *
     * @param linkId Link-ID
     * @param label  neue Beschriftung
     * @return aktualisierter Link
     */
    public BoardLink relabelLink(String linkId, String label) {
        BoardLink old = requireLink(linkId);
        BoardLink updated = new BoardLink(old.id(), old.fromCardId(), old.toCardId(), old.colorHex(), label);
        links.put(linkId, updated);
        return updated;
    }

    /**
     * Entfernt eine Verbindungslinie.
     *
     * @param linkId Link-ID
     * @return {@code true}, wenn vorhanden und entfernt
     */
    public boolean removeLink(String linkId) {
        return links.remove(linkId) != null;
    }

    /**
     * Liefert alle bestehenden Verbindungslinien.
     *
     * @return unveränderliche Liste der Links
     */
    public List<BoardLink> links() {
        return List.copyOf(links.values());
    }

    /**
     * Berechnet die exakten Bildschirmkoordinaten einer Verbindungslinie anhand der Karten-Ankerpunkte.
     *
     * @param linkId Link-ID
     * @return projizierte Verbindungslinie
     */
    public ResolvedLink resolveLink(String linkId) {
        BoardLink link = requireLink(linkId);
        Point2D start = cardScreenAnchor(link.fromCardId());
        Point2D end = cardScreenAnchor(link.toCardId());
        return new ResolvedLink(link, start.x(), start.y(), end.x(), end.y());
    }

    /**
     * Berechnet die aktuellen Bildschirmkoordinaten aller Verbindungslinien.
     *
     * @return projizierte Verbindungslinien in Einfügereihenfolge
     */
    public List<ResolvedLink> resolveAllLinks() {
        List<ResolvedLink> out = new ArrayList<>(links.size());
        for (BoardLink link : links.values()) {
            Point2D start = cardScreenAnchor(link.fromCardId());
            Point2D end = cardScreenAnchor(link.toCardId());
            out.add(new ResolvedLink(link, start.x(), start.y(), end.x(), end.y()));
        }
        return List.copyOf(out);
    }

    /**
     * Synchronisiert den aktuellen Faden- und Kamerazustand in den {@link StateStore}.
     *
     * @param state  Spielzustand
     * @param prefix Schlüsselpräfix (z. B. {@code "board_"})
     */
    public void syncToState(StateStore state, String prefix) {
        Objects.requireNonNull(state, "state");
        String p = prefix == null ? "" : prefix;
        state.set(p + "links_count", links.size());
        state.set(p + "cam_x", camera.x());
        state.set(p + "cam_y", camera.y());
        state.set(p + "cam_zoom", camera.zoom());
    }

    private BoardCard requireCard(String cardId) {
        BoardCard card = cards.get(Objects.requireNonNull(cardId, "cardId"));
        if (card == null) {
            throw new IllegalArgumentException("Unbekannte Pinnwand-Karte: " + cardId);
        }
        return card;
    }

    private BoardLink requireLink(String linkId) {
        BoardLink link = links.get(Objects.requireNonNull(linkId, "linkId"));
        if (link == null) {
            throw new IllegalArgumentException("Unbekannte Pinnwand-Verbindung: " + linkId);
        }
        return link;
    }

    private static double clampZoom(double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException("Ungültiger Zoomfaktor: " + value);
        }
        return Math.clamp(value, MIN_ZOOM, MAX_ZOOM);
    }

    private static String normalizeColor(String colorHex) {
        if (colorHex == null || colorHex.isBlank()) {
            return DEFAULT_LINK_COLOR;
        }
        String trimmed = colorHex.trim();
        if (!trimmed.startsWith("#") || (trimmed.length() != 7 && trimmed.length() != 9)) {
            throw new IllegalArgumentException("Ungültiger Farbcode (erwartet #RRGGBB oder #RRGGBBAA): " + colorHex);
        }
        return trimmed;
    }
}
