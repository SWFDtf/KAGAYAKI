package de.swfdtf.gameplay;

import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.tools.DetectiveBoardStarter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link BoardLinkController} ({@code #3058}, {@code DETECTIVE_BOARD}):
 * Ziehen, Färben und Beschriften von Verbindungslinien zwischen Indizien-Karten sowie pixelgenaue
 * Verankerung an Karten-Ankerpunkten bei Zoom, Pan, Viewport-Änderungen und Kartenverschiebungen.
 */
class BoardLinkControllerTest {

    @Test
    void dragRecolorRelabelAndRemoveLinksWorkEndToEnd() {
        BoardLinkController board = new BoardLinkController(1920.0, 1080.0);
        board.addCard(new BoardLinkController.BoardCard("butler", "Butler", 200.0, 150.0, 220.0, 120.0, 0.5, 0.0));
        board.addCard(new BoardLinkController.BoardCard("clue2", "Bibliotheksspur", 700.0, 500.0, 200.0, 110.0,
                0.5, 0.0));

        // Ziehvorgang über Bildschirmkoordinaten starten und abschließen
        BoardLinkController.Point2D startScreen = board.worldToScreen(260.0, 200.0);
        Optional<BoardLinkController.DragPreview> preview = board.beginDragAtScreen(
                startScreen.x(), startScreen.y(), "#ff4444", "Widerspruch");
        assertTrue(preview.isPresent());
        assertEquals("butler", preview.get().fromCardId());
        assertEquals("#ff4444", preview.get().colorHex());

        BoardLinkController.Point2D mid = board.worldToScreen(500.0, 350.0);
        Optional<BoardLinkController.DragPreview> moved = board.updateDragScreen(mid.x(), mid.y());
        assertTrue(moved.isPresent());
        assertEquals(mid.x(), moved.get().currentScreenX(), 1e-9);
        assertEquals(mid.y(), moved.get().currentScreenY(), 1e-9);

        BoardLinkController.Point2D targetScreen = board.worldToScreen(760.0, 540.0);
        Optional<BoardLinkController.BoardLink> created = board.completeDragAtScreen(
                targetScreen.x(), targetScreen.y());
        assertTrue(created.isPresent());
        assertEquals("butler", created.get().fromCardId());
        assertEquals("clue2", created.get().toCardId());
        assertEquals("Widerspruch", created.get().label());
        assertTrue(board.dragPreview().isEmpty(), "Ziehvorschau muss nach Abschluss leer sein");

        // Umfärben und Umbenennen
        BoardLinkController.BoardLink recolored = board.recolorLink(created.get().id(), "#58a6ff");
        assertEquals("#58a6ff", recolored.colorHex());
        BoardLinkController.BoardLink relabeled = board.relabelLink(created.get().id(), "Alibi widerlegt");
        assertEquals("Alibi widerlegt", relabeled.label());

        // Selbstverknüpfung wird abgelehnt
        board.beginDrag("butler", null, "Selbst");
        assertTrue(board.completeDragToCard("butler").isEmpty());

        assertTrue(board.removeLink(created.get().id()));
        assertFalse(board.removeLink(created.get().id()));
        assertTrue(board.links().isEmpty());
    }

    @Test
    void linksRemainPixelExactAtCardAnchorsAcrossZoomPanAndCardMoves() {
        BoardLinkController board = DetectiveBoardStarter.createBoardLinkController();
        BoardLinkController.BoardLink linkA = board.addLink("clue2", "butler", "#d93838", "Alibi-Widerspruch");
        BoardLinkController.BoardLink linkB = board.addLink("clue0", "gardener", "#3fb950", "Stützt Alibi");

        double[] zooms = {0.25, 0.5, 0.75, 1.0, 1.5, 2.25, 4.0};
        double[][] pans = {{0.0, 0.0}, {120.0, -85.0}, {-340.5, 210.25}, {64.0, 192.0}};

        for (double zoom : zooms) {
            board.zoomAtScreenPoint(zoom, 640.0, 360.0);
            for (double[] pan : pans) {
                board.panByScreenDelta(pan[0], pan[1]);
                assertAllLinksPinnedToCardAnchors(board, List.of(linkA.id(), linkB.id()));
            }
        }

        // Zoom-Fokuspunkt bleibt bildschirmfest
        BoardLinkController.Point2D worldUnderCursor = board.screenToWorld(1234.0, 512.0);
        board.zoomAtScreenPoint(2.5, 1234.0, 512.0);
        BoardLinkController.Point2D afterZoom = board.worldToScreen(worldUnderCursor.x(), worldUnderCursor.y());
        assertEquals(1234.0, afterZoom.x(), 1e-9);
        assertEquals(512.0, afterZoom.y(), 1e-9);
        assertAllLinksPinnedToCardAnchors(board, List.of(linkA.id(), linkB.id()));

        // Karten verschieben und Viewport ändern: Links bleiben exakt an den neuen Ankern
        board.moveCard("clue2", 1420.0, 815.0);
        board.resizeViewport(1280.0, 720.0);
        board.panToWorld(900.0, 480.0);
        assertAllLinksPinnedToCardAnchors(board, List.of(linkA.id(), linkB.id()));

        SimpleStateStore state = new SimpleStateStore();
        board.syncToState(state, "board_");
        assertEquals(2, state.getInt("board_links_count", 0));
        assertEquals(2.5, state.getDouble("board_cam_zoom", 0.0), 1e-9);
    }

    private static void assertAllLinksPinnedToCardAnchors(BoardLinkController board, List<String> expectedIds) {
        List<BoardLinkController.ResolvedLink> resolved = board.resolveAllLinks();
        assertEquals(expectedIds.size(), resolved.size());
        for (BoardLinkController.ResolvedLink item : resolved) {
            BoardLinkController.Point2D expectedStart = board.cardScreenAnchor(item.link().fromCardId());
            BoardLinkController.Point2D expectedEnd = board.cardScreenAnchor(item.link().toCardId());
            assertEquals(expectedStart.x(), item.startX(), 1e-9, "Start-X weicht vom Kartenanker ab");
            assertEquals(expectedStart.y(), item.startY(), 1e-9, "Start-Y weicht vom Kartenanker ab");
            assertEquals(expectedEnd.x(), item.endX(), 1e-9, "End-X weicht vom Kartenanker ab");
            assertEquals(expectedEnd.y(), item.endY(), 1e-9, "End-Y weicht vom Kartenanker ab");
        }
    }
}
