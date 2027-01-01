package de.swfdtf.web.build;

import org.teavm.extension.spi.substitution.SimpleSubstitutionPolicy;
import org.teavm.extension.spi.substitution.SubstitutionSink;

/**
 * TeaVM-SPI: ersetzt Engine-Klassen durch gleichnamige Web-Fassungen unter {@code de.swfdtf.web.sub.<Originalpaket>};
 * ohne Ersatzklasse bleibt das Original ({@code #5435}).
 */
public final class WebSubstitutionPolicy extends SimpleSubstitutionPolicy {

    /** Systemeigenschaft des Build-Prozesses: Desktop-Oberflaeche statt HTML-Oberflaeche. */
    public static final String DESKTOP = "kagayaki.web.desktop";

    /** Vom SPI aufgerufen. */
    public WebSubstitutionPolicy() {
    }

    @Override
    public void contribute(SubstitutionSink sink) {
        if (Boolean.getBoolean(DESKTOP)) {
            // Die Desktop-Oberflaeche bleibt echt: nur diese Ersatzklassen, dazu der LWJGL-Ersatz.
            sink.selectClasses(named("de.swfdtf.parser.JavaBlockCompiler").or(named("de.swfdtf.parser.MemberAccess"))
                    .or(named("de.swfdtf.parser.GameCodeCompiler")).or(named("de.swfdtf.parser.GameSaveCodec"))
                    .or(named("de.swfdtf.parser.IcuPlatform")).or(named("de.swfdtf.graphics.WordBreaks"))
                    .or(named("de.swfdtf.parser.JavaBlockCompiler$CompiledProjectBlocks"))
                    .or(named("de.swfdtf.core.ProjectDescriptorJson")).or(named("de.swfdtf.core.WideMath"))
                    .or(named("java.util.zip.GZIPOutputStream")).or(named("de.swfdtf.state.AchievementProfileStore")))
                    .packagePrefix("de.swfdtf.web.sub.");
            sink.selectClasses(inPackage("org.lwjgl", true)).packagePrefix("de.swfdtf.web.sub.");
        } else {
            sink.selectClasses(inPackage("de.swfdtf", true)).packagePrefix("de.swfdtf.web.sub.");
        }
        // CRC32C fehlt in der TeaVM-Klassenbibliothek (KStateV2, #2421).
        sink.selectClasses(named("java.util.zip.CRC32C")).packagePrefix("de.swfdtf.web.sub.");
    }
}
