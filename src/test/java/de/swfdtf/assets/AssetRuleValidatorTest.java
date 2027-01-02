package de.swfdtf.assets;

import de.swfdtf.assets.AssetRuleValidator.AssetDescriptor;
import de.swfdtf.assets.AssetRuleValidator.AssetRule;
import de.swfdtf.assets.AssetRuleValidator.ValidationReport;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AssetRuleValidator} ({@code #5705}). */
class AssetRuleValidatorTest {

    /** Akzeptanz: Hintergrund über 8K löst die Regel {@code max-size} als Fehler aus. */
    @Test
    void backgroundAboveEightKTriggersMaxSizeError() {
        AssetRuleValidator validator = new AssetRuleValidator()
                .addRule(AssetRule.maxSize("assets/bg/**", 7680, 4320))
                .addRule(AssetRule.aspectRatio("assets/bg/**", 16.0 / 9.0, 0.05))
                .addRule(AssetRule.naming("assets/bg/**", Pattern.compile("[a-z0-9_]+\\.png")));

        ValidationReport ok = validator.validate(new AssetDescriptor("assets/bg/park_day.png", 3840, 2160));
        assertFalse(ok.hasErrors());

        ValidationReport tooLarge = validator.validateAll(List.of(
                new AssetDescriptor("assets/bg/city_night.png", 8192, 4608),
                new AssetDescriptor("assets/sprites/hero.png", 10000, 10000)
        ));
        assertTrue(tooLarge.hasErrors());
        assertEquals(1, tooLarge.violations().size());
        assertEquals("max-size", tooLarge.violations().get(0).ruleId());
        assertEquals("assets/bg/city_night.png", tooLarge.violations().get(0).assetPath());
    }

    @Test
    void aspectRatioAndNamingRulesReportViolations() {
        AssetRuleValidator validator = new AssetRuleValidator()
                .addRule(AssetRule.aspectRatio("assets/bg/**", 16.0 / 9.0, 0.02))
                .addRule(AssetRule.naming("assets/bg/**", Pattern.compile("[a-z0-9_]+\\.png")));

        ValidationReport report = validator.validate(new AssetDescriptor("assets/bg/BadName.png", 1000, 1000));
        assertEquals(2, report.violations().size());
        assertEquals(List.of("aspect-ratio", "naming"),
                report.violations().stream().map(AssetRuleValidator.Violation::ruleId).toList());
    }
}
