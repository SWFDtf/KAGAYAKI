package de.swfdtf.vjava.plugin.graph;

import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

/**
 * Tool window "vjava Story Graph" ({@code #5355}). The graph is read again whenever the mouse enters it.
 */
public final class StoryGraphToolWindow implements ToolWindowFactory {

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        DumbService.getInstance(project).runWhenSmart(() -> toolWindow.getContentManager().addContent(
                ContentFactory.getInstance().createContent(new JBScrollPane(new StoryGraphPanel(project)), null,
                        false)));
    }
}
