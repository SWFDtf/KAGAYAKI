package de.swfdtf.tools;

import de.swfdtf.core.api.NonNull;
import de.swfdtf.core.api.Nullable;
import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginSecurityException;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die ErrorProne-/NullAway-Konfiguration im Gradle-Build und die {@code @Nullable}/{@code @NonNull}-Verträge
 * ({@code #3243}).
 */
class NullAwayErrorProneConfigTest {

    @Test
    void buildGradleEnablesErrorProneAndNullAwayAsCompileError() throws IOException {
        String gradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("id 'net.ltgt.errorprone'"), "ErrorProne-Gradle-Plugin fehlt");
        assertTrue(gradle.contains("com.google.errorprone:error_prone_core:"), "error_prone_core fehlt");
        assertTrue(gradle.contains("com.uber.nullaway:nullaway:"), "NullAway-Abhängigkeit fehlt");
        assertTrue(gradle.contains("check('NullAway', CheckSeverity.ERROR)"), "NullAway muss ERROR sein");
        assertTrue(gradle.contains("NullAway:AnnotatedPackages"), "AnnotatedPackages-Option fehlt");
        assertTrue(gradle.contains("de.swfdtf.core.api"), "de.swfdtf.core.api muss geprüft werden");
    }

    @Test
    void nullableAndNonNullAnnotationsUseSimpleNamesRecognizedByNullAway() {
        assertEquals("Nullable", Nullable.class.getSimpleName());
        assertEquals("NonNull", NonNull.class.getSimpleName());
        Retention nullableRetention = Nullable.class.getAnnotation(Retention.class);
        Retention nonNullRetention = NonNull.class.getAnnotation(Retention.class);
        assertNotNull(nullableRetention);
        assertNotNull(nonNullRetention);
        assertEquals(RetentionPolicy.CLASS, nullableRetention.value());
        assertEquals(RetentionPolicy.CLASS, nonNullRetention.value());
    }

    @Test
    void pluginSecurityExceptionAcceptsNullableMissingCapability() throws NoSuchMethodException {
        PluginSecurityException ex = new PluginSecurityException("mod.a", null, "blocked");
        assertEquals("mod.a", ex.pluginId());
        assertNull(ex.missingCapability());

        PluginSecurityException withCap = new PluginSecurityException(
                "mod.b", PluginCapability.FS_READ, "fs denied");
        assertEquals(PluginCapability.FS_READ, withCap.missingCapability());

        Method getter = PluginSecurityException.class.getMethod("missingCapability");
        assertNotNull(getter);
    }
}
