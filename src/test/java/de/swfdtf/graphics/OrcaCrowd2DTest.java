package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OrcaCrowd2DTest {

    @Test
    void thirtyTwoAgentsSwapAcrossCircleWithoutCollision() {
        double radius = 0.5;
        OrcaCrowd2D crowd = new OrcaCrowd2D(radius, 1.5, 3.0);
        List<OrcaCrowd2D.Agent> agents = new ArrayList<>();
        List<double[]> goals = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            double a = 2 * Math.PI * i / 32;
            double x = 20 * Math.cos(a);
            double y = 20 * Math.sin(a);
            agents.add(crowd.add(x, y, -x, -y));
            goals.add(new double[] {-x, -y});
        }
        double min = Double.MAX_VALUE;
        double worst = Double.MAX_VALUE;
        for (int tick = 0; tick < 6000 && worst > 0.1; tick++) {
            crowd.step(0.05);
            worst = 0;
            for (int i = 0; i < 32; i++) {
                OrcaCrowd2D.Agent a = agents.get(i);
                worst = Math.max(worst, Math.hypot(a.x() - goals.get(i)[0], a.y() - goals.get(i)[1]));
                for (int j = i + 1; j < 32; j++) {
                    min = Math.min(min, Math.hypot(a.x() - agents.get(j).x(), a.y() - agents.get(j).y()));
                }
            }
        }
        assertTrue(min >= 2 * radius, "Kollision, kleinster Abstand " + min);
        assertTrue(worst <= 0.1, "nicht angekommen, Rest " + worst);
    }
}
