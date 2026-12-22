package de.swfdtf.vjava.plugin.format;

import com.intellij.application.options.CodeStyleAbstractConfigurable;
import com.intellij.application.options.CodeStyleAbstractPanel;
import com.intellij.application.options.TabbedLanguageCodeStylePanel;
import com.intellij.lang.Language;
import com.intellij.psi.codeStyle.CodeStyleConfigurable;
import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.codeStyle.CodeStyleSettingsCustomizable;
import com.intellij.psi.codeStyle.CustomCodeStyleSettings;
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider;
import de.swfdtf.vjava.plugin.lang.VJavaLanguage;
import org.jetbrains.annotations.NotNull;

/**
 * Settings page <i>Editor &gt; Code Style &gt; vjava</i> ({@code #5284}).
 */
public final class VJavaCodeStyleSettingsProvider extends LanguageCodeStyleSettingsProvider {

    @Override
    public @NotNull Language getLanguage() {
        return VJavaLanguage.INSTANCE;
    }

    @Override
    public @NotNull CustomCodeStyleSettings createCustomSettings(@NotNull CodeStyleSettings settings) {
        return new VJavaCodeStyleSettings(settings);
    }

    @Override
    public @NotNull CodeStyleConfigurable createConfigurable(@NotNull CodeStyleSettings settings,
                                                             @NotNull CodeStyleSettings modelSettings) {
        return new CodeStyleAbstractConfigurable(settings, modelSettings, "vjava") {
            @Override
            protected @NotNull CodeStyleAbstractPanel createPanel(@NotNull CodeStyleSettings base) {
                return new TabbedLanguageCodeStylePanel(VJavaLanguage.INSTANCE, getCurrentSettings(), base) {
                    @Override
                    protected void initTabs(CodeStyleSettings tabSettings) {
                        addWrappingAndBracesTab(tabSettings);
                    }
                };
            }
        };
    }

    @Override
    public void customizeSettings(@NotNull CodeStyleSettingsCustomizable consumer, @NotNull SettingsType type) {
        if (type != SettingsType.WRAPPING_AND_BRACES_SETTINGS) {
            return;
        }
        String group = "vjfmt";
        consumer.showCustomOption(VJavaCodeStyleSettings.class, "OVERRIDE_PROJECT_FILE",
                "Use these settings instead of .vjavafmt.toml", group);
        consumer.showCustomOption(VJavaCodeStyleSettings.class, "WIDTH", "Line width", group);
        consumer.showCustomOption(VJavaCodeStyleSettings.class, "INDENT", "Indent", group);
        consumer.showCustomOption(VJavaCodeStyleSettings.class, "BRACE_NEXT_LINE", "Brace on next line", group);
        consumer.showCustomOption(VJavaCodeStyleSettings.class, "DIALOGUE_WRAP", "Wrap dialogue lines", group);
        consumer.showCustomOption(VJavaCodeStyleSettings.class, "MAX_BLANK_LINES", "Maximum blank lines", group);
    }

    @Override
    public @NotNull String getCodeSample(@NotNull SettingsType settingsType) {
        return "label start:\n    e \"Hallo\"\n    jump start\n";
    }
}
