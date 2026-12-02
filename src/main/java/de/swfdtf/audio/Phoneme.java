package de.swfdtf.audio;

/**
 * Phoneminventar der deutschen Grapheme-zu-Phonem-Regeln samt akustischer Artikulationsparameter ({@code #2044}).
 *
 * <p>Die Parameter (Formanten, Rauschgrenze, relativer Pegel zum lautesten Vokal, Mindestdauer) bilden die akustischen
 * Prototypen des {@link ForcedAligner}. Diphthonge werden von {@link GermanG2p} in zwei Phoneme zerlegt.</p>
 */
public enum Phoneme {
    /** a. */
    A("a", Kind.VOWEL, 780, 1300, 2450, 0, 0, 5),
    /** e (lang). */
    E("e", Kind.VOWEL, 330, 2150, 2800, 0, 0, 5),
    /** ɛ. */
    EPS("E", Kind.VOWEL, 520, 1850, 2480, 0, 0, 5),
    /** i (lang). */
    I("i", Kind.VOWEL, 270, 2200, 3000, 0, 0, 5),
    /** ɪ. */
    IKURZ("I", Kind.VOWEL, 380, 2000, 2550, 0, 0, 4),
    /** o (lang). */
    O("o", Kind.VOWEL, 340, 800, 2400, 0, 0, 5),
    /** ɔ. */
    OKURZ("O", Kind.VOWEL, 500, 950, 2400, 0, 0, 4),
    /** u (lang). */
    U("u", Kind.VOWEL, 300, 800, 2250, 0, 0, 5),
    /** ʊ. */
    UKURZ("U", Kind.VOWEL, 400, 1000, 2300, 0, 0, 4),
    /** ø. */
    OE("2", Kind.VOWEL, 330, 1550, 2400, 0, 0, 5),
    /** œ. */
    OEKURZ("9", Kind.VOWEL, 480, 1450, 2400, 0, 0, 4),
    /** y. */
    Y("y", Kind.VOWEL, 280, 1700, 2200, 0, 0, 5),
    /** ʏ. */
    YKURZ("Y", Kind.VOWEL, 380, 1600, 2300, 0, 0, 4),
    /** Schwa. */
    SCHWA("@", Kind.VOWEL, 500, 1500, 2500, 0, -5, 3),
    /** ɐ. */
    VOCALIC_R("6", Kind.VOWEL, 650, 1250, 2500, 0, -5, 3),
    /** m. */
    M("m", Kind.NASAL, 250, 1100, 2200, 0, -14, 4),
    /** n. */
    N("n", Kind.NASAL, 250, 1500, 2600, 0, -14, 4),
    /** ŋ. */
    NG("N", Kind.NASAL, 250, 1300, 2400, 0, -15, 4),
    /** l. */
    L("l", Kind.LIQUID, 360, 1300, 2800, 0, -9, 4),
    /** r. */
    R("R", Kind.LIQUID, 450, 1200, 1900, 0, -12, 3),
    /** j. */
    J("j", Kind.GLIDE, 280, 2200, 3000, 0, -8, 3),
    /** f. */
    F("f", Kind.FRICATIVE, 0, 0, 0, 1500, -24, 5),
    /** v. */
    V("v", Kind.VOICED_FRICATIVE, 0, 0, 0, 1500, -20, 4),
    /** s. */
    S("s", Kind.FRICATIVE, 0, 0, 0, 4500, -9, 6),
    /** z. */
    Z("z", Kind.VOICED_FRICATIVE, 0, 0, 0, 4500, -13, 4),
    /** ʃ. */
    SH("S", Kind.FRICATIVE, 0, 0, 0, 2500, -9, 6),
    /** ç. */
    CH_FRONT("C", Kind.FRICATIVE, 0, 0, 0, 3000, -15, 5),
    /** x. */
    CH_BACK("x", Kind.FRICATIVE, 0, 0, 0, 1200, -14, 5),
    /** h. */
    H("h", Kind.FRICATIVE, 0, 0, 0, 500, -22, 3),
    /** p. */
    P("p", Kind.STOP, 0, 0, 0, 1500, -22, 3),
    /** b. */
    B("b", Kind.VOICED_STOP, 0, 0, 0, 1500, -25, 3),
    /** t. */
    T("t", Kind.STOP, 0, 0, 0, 3500, -16, 3),
    /** d. */
    D("d", Kind.VOICED_STOP, 0, 0, 0, 3500, -20, 3),
    /** k. */
    K("k", Kind.STOP, 0, 0, 0, 2000, -18, 3),
    /** g. */
    G("g", Kind.VOICED_STOP, 0, 0, 0, 2000, -22, 3);

    /** Lautklasse. */
    public enum Kind {
        /** Vokal. */
        VOWEL,
        /** Nasal. */
        NASAL,
        /** Liquid (l, r). */
        LIQUID,
        /** Gleitlaut. */
        GLIDE,
        /** Stimmloser Reibelaut. */
        FRICATIVE,
        /** Stimmhafter Reibelaut. */
        VOICED_FRICATIVE,
        /** Stimmloser Verschlusslaut. */
        STOP,
        /** Stimmhafter Verschlusslaut. */
        VOICED_STOP
    }

    private final String symbol;
    private final Kind kind;
    private final double f1;
    private final double f2;
    private final double f3;
    private final double noiseHz;
    private final double levelDb;
    private final int minFrames;

    Phoneme(String symbol, Kind kind, double f1, double f2, double f3, double noiseHz, double levelDb,
            int minFrames) {
        this.symbol = symbol;
        this.kind = kind;
        this.f1 = f1;
        this.f2 = f2;
        this.f3 = f3;
        this.noiseHz = noiseHz;
        this.levelDb = levelDb;
        this.minFrames = minFrames;
    }

    /**
     * SAMPA-artiges Symbol.
     *
     * @return Symbol
     */
    public String symbol() {
        return symbol;
    }

    /**
     * Lautklasse.
     *
     * @return Klasse
     */
    public Kind kind() {
        return kind;
    }

    /**
     * Erster Formant des Prototyps.
     *
     * @return Hz
     */
    public double f1() {
        return f1;
    }

    /**
     * Zweiter Formant des Prototyps.
     *
     * @return Hz
     */
    public double f2() {
        return f2;
    }

    /**
     * Dritter Formant des Prototyps.
     *
     * @return Hz
     */
    public double f3() {
        return f3;
    }

    /**
     * Untere Rauschgrenze (Frikative, Verschluss-Burst).
     *
     * @return Hz
     */
    public double noiseHz() {
        return noiseHz;
    }

    /**
     * Pegel relativ zum lautesten Vokal.
     *
     * @return dB
     */
    public double levelDb() {
        return levelDb;
    }

    /**
     * Mindestdauer in 10-ms-Frames.
     *
     * @return Frames
     */
    public int minFrames() {
        return minFrames;
    }

    /**
     * Prüft, ob der Laut ein Vokal ist (Silbenkern).
     *
     * @return {@code true} bei Vokal
     */
    public boolean isVowel() {
        return kind == Kind.VOWEL;
    }

    /**
     * Prüft, ob der Laut ein Verschlusslaut ist.
     *
     * @return {@code true} bei Stop
     */
    public boolean isStop() {
        return kind == Kind.STOP || kind == Kind.VOICED_STOP;
    }
}
