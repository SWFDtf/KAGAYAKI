package de.swfdtf.androidprobe;

/**
 * Speicher-Testtypen. Unter {@code de.swfdtf}, weil der Spielstand nur solche Klassen laedt; die alphabetische
 * Reihenfolge der Felder weicht absichtlich von der Deklaration ab.
 */
public final class SaveTypes {

    private SaveTypes() {
    }

    /** Record mit implizitem Konstruktor. */
    public record Plain(String zeta, String alpha, int mitte) {
    }

    /** Record mit pruefendem Konstruktor. */
    public record Checked(String zeta, String alpha) {
        /** Schlaegt fehl, wenn die Werte vertauscht ankommen. */
        public Checked {
            if (!"z".equals(zeta)) {
                throw new IllegalArgumentException("vertauscht: " + zeta);
            }
        }
    }

    /** Unveraenderliche Klasse ohne Parameternamen. */
    public static final class Frozen {
        private final String zeta;
        private final String alpha;

        /**
         * @param zeta  erster Wert
         * @param alpha zweiter Wert
         */
        public Frozen(String zeta, String alpha) {
            this.zeta = zeta;
            this.alpha = alpha;
        }

        @Override
        public String toString() {
            return "Frozen[zeta=" + zeta + ", alpha=" + alpha + "]";
        }
    }
}
