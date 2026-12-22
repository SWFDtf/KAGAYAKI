package de.swfdtf.vjava.plugin.format;

import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.codeStyle.CustomCodeStyleSettings;
import de.swfdtf.tools.FormatterConfig;

/**
 * Code style settings of vJava ({@code #5284}). They replace {@code .vjavafmt.toml} only if
 * {@link #OVERRIDE_PROJECT_FILE} is set, so that by default "Reformat Code" and {@code vjfmt} agree.
 */
public final class VJavaCodeStyleSettings extends CustomCodeStyleSettings {

    public boolean OVERRIDE_PROJECT_FILE = false;
    public int WIDTH = FormatterConfig.DEFAULTS.width();
    public int INDENT = FormatterConfig.DEFAULTS.indent();
    public boolean BRACE_NEXT_LINE = false;
    public boolean DIALOGUE_WRAP = FormatterConfig.DEFAULTS.dialogueWrap();
    public int MAX_BLANK_LINES = FormatterConfig.DEFAULTS.maxBlankLines();

    VJavaCodeStyleSettings(CodeStyleSettings container) {
        super("VJavaCodeStyleSettings", container);
    }

    /** @return the settings as formatter configuration */
    FormatterConfig toConfig() {
        return new FormatterConfig(WIDTH, INDENT,
                BRACE_NEXT_LINE ? FormatterConfig.BRACE_NEXT_LINE : FormatterConfig.BRACE_SAME_LINE,
                DIALOGUE_WRAP, MAX_BLANK_LINES);
    }
}
