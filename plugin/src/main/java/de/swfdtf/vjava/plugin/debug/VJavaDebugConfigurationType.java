package de.swfdtf.vjava.plugin.debug;

import com.intellij.execution.configurations.ConfigurationFactory;
import com.intellij.execution.configurations.ConfigurationTypeBase;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.openapi.project.Project;
import de.swfdtf.vjava.plugin.lang.VJavaIcons;
import org.jetbrains.annotations.NotNull;

/**
 * Run configuration type "vjava Script Debug" ({@code #5356}).
 */
public final class VJavaDebugConfigurationType extends ConfigurationTypeBase {

    public VJavaDebugConfigurationType() {
        super("VJavaScriptDebug", "vjava Script Debug", "Debug vjava scripts with breakpoints", VJavaIcons.FILE);
        addFactory(new ConfigurationFactory(this) {
            @Override
            public @NotNull String getId() {
                return "VJavaScriptDebug";
            }

            @Override
            public @NotNull RunConfiguration createTemplateConfiguration(@NotNull Project project) {
                return new VJavaDebugConfiguration(project, this, "vjava Script Debug");
            }
        });
    }
}
