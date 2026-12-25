import de.swfdtf.game.*;

public class Kampf {
    @Save int hp = 100;

    @VJava public int angriff(int schaden) {
        hp -= schaden;
        return schaden;
    }

    @VJava public int hp() {
        return hp;
    }
}
