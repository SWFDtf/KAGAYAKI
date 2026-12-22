package de.swfdtf.web.build;

import org.teavm.extension.spi.substitution.SimpleSubstitutionPolicy;
import org.teavm.extension.spi.substitution.SubstitutionSink;

/**
 * TeaVM-SPI: ersetzt Engine-Klassen durch gleichnamige Web-Fassungen unter {@code de.swfdtf.web.sub.<Originalpaket>};
 * ohne Ersatzklasse bleibt das Original ({@code #5435}).
 */
public final class WebSubstitutionPolicy extends SimpleSubstitutionPolicy {

    /** Vom SPI aufgerufen. */
    public WebSubstitutionPolicy() {
    }

    @Override
    public void contribute(SubstitutionSink sink) {
        sink.selectClasses(inPackage("de.swfdtf", true)).packagePrefix("de.swfdtf.web.sub.");
    }
}
