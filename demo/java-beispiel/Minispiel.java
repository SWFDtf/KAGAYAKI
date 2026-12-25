import de.swfdtf.game.*;

/** Minispiel: drei Klicks im Bild. {@code starten()} wartet, bis der Spieler dreimal geklickt hat. */
public class Minispiel {
    @Save int treffer;
    Await<Integer> offen;

    @VJava public Await<Integer> starten() {
        treffer = 0;
        offen = new Await<>();
        return offen;
    }

    @Draw void zeichne(GameCanvas canvas) {
        if (offen == null || offen.isDone()) {
            return;
        }
        canvas.rect(0, 0, canvas.width(), canvas.height(), "#000000aa");
        canvas.text("Klicke dreimal auf das Tor: " + treffer, 40, 60, "#ffffff");
        if (canvas.clicked()) {
            treffer++;
        }
        if (treffer >= 3) {
            offen.complete(treffer);
        }
    }
}
