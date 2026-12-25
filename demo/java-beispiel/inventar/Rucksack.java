package inventar;

import de.swfdtf.game.*;
import java.util.*;

public class Rucksack {
    @Save final Map<String, Integer> dinge = new LinkedHashMap<>();

    @VJava public void nimm(String ding) {
        dinge.merge(ding, 1, Integer::sum);
    }

    @VJava public boolean hat(String ding) {
        return dinge.containsKey(ding);
    }

    @VJava public int anzahl() {
        return dinge.size();
    }
}
