package de.swfdtf.ai;

/**
 * Bearbeitungsart eines KI-Assets mit C2PA-Abbildung ({@code #6025}).
 */
public enum AiEditKind {
    /** Vollständig von einem Modell erzeugt. */
    GENERATED("c2pa.created", "http://cv.iptc.org/newscodes/digitalsourcetype/trainedAlgorithmicMedia"),
    /** Bestehendes Asset durch ein Modell verändert. */
    MODIFIED("c2pa.edited",
            "http://cv.iptc.org/newscodes/digitalsourcetype/compositeWithTrainedAlgorithmicMedia");

    private final String c2paAction;
    private final String digitalSourceType;

    AiEditKind(String c2paAction, String digitalSourceType) {
        this.c2paAction = c2paAction;
        this.digitalSourceType = digitalSourceType;
    }

    /**
     * C2PA-Aktionsbezeichner.
     *
     * @return z. B. {@code c2pa.created}
     */
    public String c2paAction() {
        return c2paAction;
    }

    /**
     * IPTC-{@code digitalSourceType} für C2PA.
     *
     * @return IPTC-URI
     */
    public String digitalSourceType() {
        return digitalSourceType;
    }
}
