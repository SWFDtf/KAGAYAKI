package de.swfdtf.audio;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Akustisches Material-Registry für Absorption, Reflexion und Streuung ({@code #2032}).
 *
 * <p>Materialprofile ({@link SurfaceProfile}) tragen Absorptions- und Streugrade je Oktavband
 * (125 Hz–8 kHz, {@link AcousticMaterial#BAND_CENTERS_HZ}); der Reflexionsgrad ist {@code 1 - alpha}. Szenen-Kollider
 * werden per ID einem Profil zugeordnet. Aus Raumvolumen und Flächen berechnet {@link #rt60PerBand} die Nachhallzeit
 * nach Sabine ({@code RT60 = 0,161 · V / A}, {@code A = Σ S_i · alpha_i}); die Berechnung ist rein deterministisch.
 * Die Preset-Werte sind typische Richtwerte gängiger Bauakustik-Tabellen (Größenordnung, keine Messwerte).
 * Von {@link AcousticMaterial} (Transmissionsdämmung für Okklusion) ist diese Registry unabhängig.</p>
 */
public final class AcousticMaterialRegistry {

    /** Sabine-Konstante in s/m. */
    public static final double SABINE_CONSTANT = 0.161;

    /**
     * Akustisches Oberflächenprofil.
     *
     * @param name       Profilname
     * @param absorption Absorptionsgrad je Oktavband (7 Werte in {@code [0, 1]})
     * @param scattering Streugrad je Oktavband (7 Werte in {@code [0, 1]})
     */
    public record SurfaceProfile(String name, double[] absorption, double[] scattering) {

        /**
         * Validiert und kopiert die Kurven.
         */
        public SurfaceProfile {
            Objects.requireNonNull(name, "name must not be null");
            absorption = checked(absorption, "absorption");
            scattering = checked(scattering, "scattering");
        }

        private static double[] checked(double[] values, String what) {
            if (values == null || values.length != AcousticMaterial.bandCount()) {
                throw new IllegalArgumentException(what + " needs " + AcousticMaterial.bandCount() + " octave bands");
            }
            for (double v : values) {
                if (!(v >= 0.0 && v <= 1.0)) {
                    throw new IllegalArgumentException(what + " must be in [0, 1]");
                }
            }
            return values.clone();
        }

        /**
         * Kopie der Absorptionskurve.
         *
         * @return Absorptionsgrade
         */
        @Override
        public double[] absorption() {
            return absorption.clone();
        }

        /**
         * Kopie der Streukurve.
         *
         * @return Streugrade
         */
        @Override
        public double[] scattering() {
            return scattering.clone();
        }

        /**
         * Energetischer Reflexionsgrad eines Bandes ({@code 1 - alpha}).
         *
         * @param band Bandindex
         * @return Reflexionsgrad
         */
        public double reflection(int band) {
            return 1.0 - absorption[band];
        }
    }

    /**
     * Fläche eines Kolliders für die Nachhallberechnung.
     *
     * @param colliderId Kollider-ID
     * @param areaM2     Fläche in Quadratmetern
     */
    public record SurfacePatch(String colliderId, double areaM2) {
    }

    /** Sichtbeton. */
    public static final SurfaceProfile CONCRETE = new SurfaceProfile("concrete",
            new double[] {0.01, 0.01, 0.02, 0.02, 0.02, 0.03, 0.04},
            new double[] {0.05, 0.07, 0.10, 0.12, 0.15, 0.18, 0.20});
    /** Holzvertäfelung/Parkett. */
    public static final SurfaceProfile WOOD = new SurfaceProfile("wood",
            new double[] {0.15, 0.11, 0.10, 0.07, 0.06, 0.07, 0.08},
            new double[] {0.10, 0.12, 0.15, 0.20, 0.25, 0.30, 0.30});
    /** Fensterglas. */
    public static final SurfaceProfile GLASS = new SurfaceProfile("glass",
            new double[] {0.35, 0.25, 0.18, 0.12, 0.07, 0.04, 0.04},
            new double[] {0.02, 0.02, 0.03, 0.03, 0.04, 0.05, 0.05});
    /** Schwerer Vorhangstoff. */
    public static final SurfaceProfile FABRIC = new SurfaceProfile("fabric",
            new double[] {0.14, 0.35, 0.55, 0.72, 0.70, 0.65, 0.60},
            new double[] {0.20, 0.30, 0.40, 0.50, 0.60, 0.70, 0.70});
    /** Wasseroberfläche. */
    public static final SurfaceProfile WATER = new SurfaceProfile("water",
            new double[] {0.01, 0.01, 0.01, 0.015, 0.02, 0.025, 0.03},
            new double[] {0.01, 0.01, 0.01, 0.02, 0.03, 0.04, 0.05});
    /** Teppichboden (schwer, auf Beton). */
    public static final SurfaceProfile CARPET = new SurfaceProfile("carpet",
            new double[] {0.02, 0.06, 0.14, 0.37, 0.60, 0.65, 0.65},
            new double[] {0.10, 0.20, 0.35, 0.50, 0.60, 0.65, 0.70});
    /** Polierter Marmor. */
    public static final SurfaceProfile MARBLE = new SurfaceProfile("marble",
            new double[] {0.01, 0.01, 0.01, 0.01, 0.02, 0.02, 0.03},
            new double[] {0.02, 0.02, 0.02, 0.03, 0.03, 0.04, 0.05});

    private final Map<String, SurfaceProfile> profiles = new LinkedHashMap<>();
    private final Map<String, String> assignments = new LinkedHashMap<>();

    /**
     * Erzeugt eine Registry, die mit den eingebauten Presets vorbelegt ist.
     */
    public AcousticMaterialRegistry() {
        for (SurfaceProfile p : List.of(CONCRETE, WOOD, GLASS, FABRIC, WATER, CARPET, MARBLE)) {
            profiles.put(p.name(), p);
        }
    }

    /**
     * Registriert oder ersetzt ein Profil.
     *
     * @param profile Profil
     */
    public void registerProfile(SurfaceProfile profile) {
        profiles.put(profile.name(), profile);
    }

    /**
     * Sucht ein Profil nach Namen.
     *
     * @param name Profilname
     * @return Profil, falls registriert
     */
    public Optional<SurfaceProfile> profile(String name) {
        return Optional.ofNullable(profiles.get(name));
    }

    /**
     * Ordnet einem Szenen-Kollider ein Profil zu (ersetzt eine frühere Zuordnung).
     *
     * @param colliderId  Kollider-ID
     * @param profileName Profilname
     * @throws IllegalArgumentException wenn das Profil unbekannt ist
     */
    public void assign(String colliderId, String profileName) {
        Objects.requireNonNull(colliderId, "colliderId must not be null");
        if (!profiles.containsKey(profileName)) {
            throw new IllegalArgumentException("unknown acoustic profile " + profileName);
        }
        assignments.put(colliderId, profileName);
    }

    /**
     * Zugeordnetes Profil eines Kolliders.
     *
     * @param colliderId Kollider-ID
     * @return Profil, falls zugeordnet
     */
    public Optional<SurfaceProfile> profileOf(String colliderId) {
        String name = assignments.get(colliderId);
        return name == null ? Optional.empty() : Optional.of(profiles.get(name));
    }

    /**
     * Sabine-Nachhallzeit für ein Absorptionsvermögen.
     *
     * @param volumeM3           Raumvolumen in Kubikmetern ({@code > 0})
     * @param absorptionAreaM2   äquivalente Absorptionsfläche in Quadratmetern ({@code > 0})
     * @return RT60 in Sekunden
     */
    public static double sabineRt60(double volumeM3, double absorptionAreaM2) {
        if (!(volumeM3 > 0.0) || !(absorptionAreaM2 > 0.0)) {
            throw new IllegalArgumentException("volume and absorption area must be > 0");
        }
        return SABINE_CONSTANT * volumeM3 / absorptionAreaM2;
    }

    /**
     * RT60 je Oktavband nach Sabine aus den zugeordneten Materialien der Flächen.
     *
     * @param volumeM3 Raumvolumen in Kubikmetern
     * @param patches  Flächen mit Kollider-ID
     * @return RT60 in Sekunden je Band (125 Hz–8 kHz)
     * @throws IllegalStateException wenn ein Kollider kein Material hat
     */
    public double[] rt60PerBand(double volumeM3, List<SurfacePatch> patches) {
        double[] area = new double[AcousticMaterial.bandCount()];
        for (SurfacePatch patch : patches) {
            SurfaceProfile p = profileOf(patch.colliderId()).orElseThrow(
                    () -> new IllegalStateException("no acoustic material assigned to " + patch.colliderId()));
            double[] alpha = p.absorption;
            for (int b = 0; b < area.length; b++) {
                area[b] += patch.areaM2() * alpha[b];
            }
        }
        double[] rt60 = new double[area.length];
        for (int b = 0; b < area.length; b++) {
            rt60[b] = sabineRt60(volumeM3, area[b]);
        }
        return rt60;
    }

    /**
     * Mittlere Nachhallzeit aus den Bändern 500 Hz und 1 kHz (übliche T_mid-Kenngröße).
     *
     * @param volumeM3 Raumvolumen in Kubikmetern
     * @param patches  Flächen mit Kollider-ID
     * @return RT60 in Sekunden
     */
    public double rt60Mid(double volumeM3, List<SurfacePatch> patches) {
        double[] rt = rt60PerBand(volumeM3, patches);
        return 0.5 * (rt[2] + rt[3]);
    }
}
