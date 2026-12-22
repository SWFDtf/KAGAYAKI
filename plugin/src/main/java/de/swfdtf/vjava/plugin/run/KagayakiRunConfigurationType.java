package de.swfdtf.vjava.plugin.run;

import com.intellij.execution.configurations.ConfigurationFactory;
import com.intellij.execution.configurations.ConfigurationType;
import com.intellij.execution.configurations.ConfigurationTypeBase;
import com.intellij.execution.configurations.ConfigurationTypeUtil;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.openapi.project.Project;
import de.swfdtf.vjava.plugin.lang.VJavaIcons;
import org.jetbrains.annotations.NotNull;

/**
 * Run configuration type "KAGAYAKI Game" ({@code #5286}).
 */
public final class KagayakiRunConfigurationType extends ConfigurationTypeBase {

    public KagayakiRunConfigurationType() {
        super("KagayakiGame", "KAGAYAKI Game", "Run Studio or the standalone game", VJavaIcons.FILE);
        addFactory(new ConfigurationFactory(this) {
            @Override
            public @NotNull String getId() {
                return "KagayakiGame";
            }

            @Override
            public @NotNull RunConfiguration createTemplateConfiguration(@NotNull Project project) {
                return new KagayakiRunConfiguration(project, this, "KAGAYAKI Game");
            }
        });
    }

    static @NotNull ConfigurationFactory factory() {
        return ConfigurationTypeUtil.findConfigurationType(KagayakiRunConfigurationType.class)
                .getConfigurationFactories()[0];
    }
}
