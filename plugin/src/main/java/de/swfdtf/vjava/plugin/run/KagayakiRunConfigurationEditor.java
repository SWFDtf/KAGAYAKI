package de.swfdtf.vjava.plugin.run;

import com.intellij.openapi.options.SettingsEditor;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.NotNull;

import javax.swing.JComponent;

/**
 * Form of a {@link KagayakiRunConfiguration}.
 */
final class KagayakiRunConfigurationEditor extends SettingsEditor<KagayakiRunConfiguration> {

    private final ComboBox<KagayakiRunConfiguration.Mode> mode =
            new ComboBox<>(KagayakiRunConfiguration.Mode.values());
    private final JBTextField gameDirectory = new JBTextField();
    private final JBTextField startLabel = new JBTextField();
    private final JBTextField engineClasspath = new JBTextField();
    private final JBTextField programArguments = new JBTextField();

    @Override
    protected void resetEditorFrom(@NotNull KagayakiRunConfiguration c) {
        mode.setSelectedItem(c.getMode());
        gameDirectory.setText(c.getGameDirectory());
        startLabel.setText(c.getStartLabel());
        engineClasspath.setText(c.getEngineClasspath());
        programArguments.setText(c.getProgramArguments());
    }

    @Override
    protected void applyEditorTo(@NotNull KagayakiRunConfiguration c) {
        c.setMode((KagayakiRunConfiguration.Mode) mode.getSelectedItem());
        c.setGameDirectory(gameDirectory.getText().strip());
        c.setStartLabel(startLabel.getText().strip());
        c.setEngineClasspath(engineClasspath.getText().strip());
        c.setProgramArguments(programArguments.getText().strip());
    }

    @Override
    protected @NotNull JComponent createEditor() {
        return FormBuilder.createFormBuilder()
                .addLabeledComponent("Start:", mode)
                .addLabeledComponent("Game directory:", gameDirectory)
                .addLabeledComponent("Start at label:", startLabel)
                .addLabeledComponent("Engine classpath:", engineClasspath)
                .addLabeledComponent("Program arguments:", programArguments)
                .getPanel();
    }
}
