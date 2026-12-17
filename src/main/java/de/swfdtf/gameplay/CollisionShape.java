package de.swfdtf.gameplay;

/**
 * Kollisionsform für Hitboxen und Hurtboxen ({@code #4038}): achsenparallele Box oder Kreis. Berührung ohne
 * gemeinsame Fläche zählt nicht als Überlappung.
 */
public sealed interface CollisionShape permits CollisionShape.Box, CollisionShape.Circle {

    /**
     * Achsenparallele Box (AABB).
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite ({@code > 0})
     * @param height Höhe ({@code > 0})
     */
    record Box(double x, double y, double width, double height) implements CollisionShape {

        /**
         * Validiert die Abmessungen.
         *
         * @throws IllegalArgumentException wenn Breite oder Höhe nicht positiv sind
         */
        public Box {
            if (!(width > 0 && height > 0)) {
                throw new IllegalArgumentException("Breite und Höhe müssen > 0 sein");
            }
        }
    }

    /**
     * Kreis.
     *
     * @param cx     Mittelpunkt x
     * @param cy     Mittelpunkt y
     * @param radius Radius ({@code > 0})
     */
    record Circle(double cx, double cy, double radius) implements CollisionShape {

        /**
         * Validiert den Radius.
         *
         * @throws IllegalArgumentException wenn der Radius nicht positiv ist
         */
        public Circle {
            if (!(radius > 0)) {
                throw new IllegalArgumentException("radius muss > 0 sein");
            }
        }
    }

    /**
     * Prüft, ob sich zwei Formen mit gemeinsamer Fläche überlappen.
     *
     * @param a erste Form
     * @param b zweite Form
     * @return {@code true}, wenn sich die Flächen überlappen
     */
    static boolean overlaps(CollisionShape a, CollisionShape b) {
        if (a instanceof Box boxA && b instanceof Box boxB) {
            return boxA.x() < boxB.x() + boxB.width() && boxB.x() < boxA.x() + boxA.width()
                    && boxA.y() < boxB.y() + boxB.height() && boxB.y() < boxA.y() + boxA.height();
        }
        if (a instanceof Circle circleA && b instanceof Circle circleB) {
            double dx = circleA.cx() - circleB.cx();
            double dy = circleA.cy() - circleB.cy();
            double reach = circleA.radius() + circleB.radius();
            return dx * dx + dy * dy < reach * reach;
        }
        Box box = a instanceof Box ? (Box) a : (Box) b;
        Circle circle = a instanceof Circle ? (Circle) a : (Circle) b;
        double nearestX = Math.max(box.x(), Math.min(circle.cx(), box.x() + box.width()));
        double nearestY = Math.max(box.y(), Math.min(circle.cy(), box.y() + box.height()));
        double dx = circle.cx() - nearestX;
        double dy = circle.cy() - nearestY;
        return dx * dx + dy * dy < circle.radius() * circle.radius();
    }
}
