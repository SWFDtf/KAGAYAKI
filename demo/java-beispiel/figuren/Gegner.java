import de.swfdtf.game.*;

public class Gegner {
    public String name;
    int hp;

    public Gegner(String name, int hp) {
        this.name = name;
        this.hp = hp;
    }

    @VJava public void treffer(int n) {
        hp -= n;
    }

    @VJava public int hp() {
        return hp;
    }
}
