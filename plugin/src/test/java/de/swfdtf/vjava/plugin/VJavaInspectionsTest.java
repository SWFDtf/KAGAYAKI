package de.swfdtf.vjava.plugin;

import com.intellij.analysis.AnalysisScope;
import com.intellij.codeInsight.daemon.HighlightDisplayKey;
import com.intellij.codeInspection.CommonProblemDescriptor;
import com.intellij.codeInspection.InspectionManager;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.QuickFix;
import com.intellij.codeInspection.ex.GlobalInspectionContextImpl;
import com.intellij.codeInspection.ex.InspectionManagerEx;
import com.intellij.codeInspection.ex.InspectionProfileImpl;
import com.intellij.codeInspection.ex.InspectionToolRegistrar;
import com.intellij.codeInspection.ex.InspectionToolWrapper;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.util.ProgressWindow;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.profile.codeInspection.InspectionProjectProfileManager;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.InspectionTestUtil;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.testFramework.fixtures.impl.GlobalInspectionContextForTests;
import de.swfdtf.tools.VJavaLinter;
import de.swfdtf.vjava.plugin.inspections.VJavaUnreachableLabelInspection;
import de.swfdtf.vjava.plugin.inspections.VJavaUnusedVariableInspection;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Acceptance test of #5283: the three inspections are registered separately (each can be switched off in the profile)
 * and run through the batch run of "Inspect Code", whose quick fixes are applied to all findings at once.
 */
public class VJavaInspectionsTest extends BasePlatformTestCase {

    private static final String SCRIPT = """
            define e = Character("Eileen")
            define unbenutzt = 5
            default gold = 10
            default nie = 0
            default name = "x"
            define gui.text = "#fff"
            label alt:  # @deprecated use neu
                return
            label neu:
                return
            label start:
                $ nie = 2
                e "Du hast [gold] Gold, {name, select, other {x}}"
                jump alt
            screen s():
                textbutton "x" action Jump("aktion")
            label aktion:
                menu:
                    "a" -> ziel
            label ziel:
                return
            label tot1:
                jump tot2
            label tot2:
                return
            """;

    /** The tools as registered in plugin.xml: what the settings page lists and "Inspect Code" runs. */
    private static InspectionToolWrapper<?, ?> registered(String shortName) {
        return InspectionToolRegistrar.getInstance().createTools().stream()
                .filter(tool -> tool.getShortName().equals(shortName)).findFirst()
                .orElseThrow(() -> new AssertionError(shortName + " is not registered"));
    }

    public void testInspectionsAreSeparatelyConfigurable() {
        List<String> names = List.of("VJavaUnusedVariable", "VJavaUnreachableLabel", "VJavaDeprecatedUsage");
        for (String shortName : names) {
            InspectionToolWrapper<?, ?> tool = registered(shortName);
            assertEquals("vjava", tool.getGroupDisplayName());
            assertNotNull(shortName, tool.loadDescription());
            assertEquals("vjava", tool.getLanguage());
        }
    }

    public void testBatchRunAndBatchQuickFix() {
        PsiFile file = myFixture.addFileToProject("a.vjava", SCRIPT);
        assertEquals(List.of("Unused variable 'unbenutzt'", "Unused variable 'nie'"),
                messages(run("VJavaUnusedVariable", file)));
        assertEquals(List.of("Label 'tot1' is unreachable", "Label 'tot2' is unreachable",
                        "Label 'neu' is unreachable").stream().sorted().toList(),
                messages(run("VJavaUnreachableLabel", file)).stream().sorted().toList());
        assertEquals(List.of("'alt' is deprecated"), messages(run("VJavaDeprecatedUsage", file)));

        apply(run("VJavaDeprecatedUsage", file));
        assertTrue(file.getText().contains("jump neu\n"));
        apply(run("VJavaUnusedVariable", file));
        assertFalse(file.getText().contains("unbenutzt"));
        assertFalse(file.getText().contains("default nie"));
        assertTrue(file.getText().contains("default gold"));
        apply(run("VJavaUnreachableLabel", file));
        assertFalse(file.getText(), file.getText().contains("label tot"));
        assertFalse(file.getText().contains("label alt"));
        assertTrue(file.getText().contains("label ziel:"));
        assertTrue(run("VJavaUnreachableLabel", file).isEmpty());
    }

    public void testInspectCodeSkipsDisabledInspection() {
        PsiFile file = myFixture.addFileToProject("a.vjava", SCRIPT);
        myFixture.enableInspections(new VJavaUnusedVariableInspection(), new VJavaUnreachableLabelInspection());
        var profile = InspectionProjectProfileManager.getInstance(getProject()).getCurrentProfile();
        profile.setToolEnabled("VJavaUnusedVariable", false, getProject());
        assertFalse(profile.isToolEnabled(HighlightDisplayKey.find("VJavaUnusedVariable")));
        assertTrue(profile.isToolEnabled(HighlightDisplayKey.find("VJavaUnreachableLabel")));
        myFixture.configureFromExistingVirtualFile(file.getVirtualFile());
        List<String> found = myFixture.doHighlighting().stream().map(h -> String.valueOf(h.getDescription()))
                .toList();
        assertFalse(found.toString(), found.contains("Unused variable 'unbenutzt'"));
        assertTrue(found.toString(), found.contains("Label 'tot1' is unreachable"));
    }

    /** The command line form of "Inspect Code": the tools come from the profile, the results are written per tool. */
    public void testInspectCodeRunsTheEnabledToolsOfTheProfile() throws Exception {
        myFixture.addFileToProject("a.vjava", SCRIPT);
        InspectionProfileImpl.INIT_INSPECTIONS = true;
        Path out = Files.createTempDirectory("inspect");
        try {
            InspectionProfileImpl profile =
                    new InspectionProfileImpl("k10", InspectionToolRegistrar.getInstance(), (InspectionProfileImpl) null);
            profile.initInspectionTools(getProject());
            profile.setToolEnabled("VJavaUnusedVariable", false, getProject());
            profile.setToolEnabled("VJavaUnreachableLabel", true, getProject());
            profile.setToolEnabled("VJavaDeprecatedUsage", true, getProject());
            GlobalInspectionContextImpl context = ((InspectionManagerEx) InspectionManager.getInstance(getProject()))
                    .createNewGlobalContext();
            context.setExternalProfile(profile);
            List<Path> results = new ArrayList<>();
            AnalysisScope scope = new AnalysisScope(getProject());
            ProgressWindow progress = new ProgressWindow(false, getProject()); // the platform requires this type
            PlatformTestUtil.waitForFuture(ApplicationManager.getApplication().executeOnPooledThread(
                    () -> ProgressManager.getInstance().runProcess(
                            () -> context.launchInspectionsOffline(scope, out, false, results),
                            progress)), 60_000);
            List<String> written;
            try (Stream<Path> files = Files.list(out)) {
                written = files.map(p -> p.getFileName().toString()).filter(n -> n.startsWith("VJava")).sorted()
                        .toList();
            }
            assertEquals(List.of("VJavaDeprecatedUsage.xml", "VJavaUnreachableLabel.xml"), written);
            assertTrue(Files.readString(out.resolve("VJavaUnreachableLabel.xml")).contains("tot1"));
        } finally {
            InspectionProfileImpl.INIT_INSPECTIONS = false;
            FileUtil.delete(out.toFile());
        }
    }

    public void testUnreachableLabelsAgreeWithEngineLinterOnDemoProject() throws IOException {
        compareWithLinter("demo/project");
    }

    public void testUnreachableLabelsAgreeWithEngineLinterOnSecondAct() throws IOException {
        compareWithLinter("demo/akt2");
    }

    private void compareWithLinter(String directory) throws IOException {
        Path root = Path.of(System.getProperty("kagayaki.root"), directory);
        List<PsiFile> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : walk.filter(p -> (p.toString().endsWith(".vjava") || p.endsWith("project.vjava.json"))
                    && !root.relativize(p).startsWith("build")).sorted().toList()) {
                PsiFile file = myFixture.addFileToProject("game/" + root.relativize(path), Files.readString(path));
                if (path.toString().endsWith(".vjava")) {
                    files.add(file);
                }
            }
        }
        Set<String> linter = new TreeSet<>();
        for (VJavaLinter.LintIssue issue : VJavaLinter.lint(root).issues()) {
            if (issue.code().equals("UNREACHABLE_LABEL")) {
                linter.add(issue.message().split("'")[1]);
            }
        }
        Set<String> ide = new TreeSet<>();
        for (PsiFile file : files) {
            for (ProblemDescriptor problem : run("VJavaUnreachableLabel", file)) {
                ide.add(problem.getPsiElement().getText());
            }
        }
        System.out.println("#5283 " + directory + " unreachable: linter " + linter + ", ide " + ide);
        assertTrue("IDE reports labels the linter reaches: " + ide + " vs " + linter, linter.containsAll(ide));
    }

    /** The batch run behind "Inspect Code": a global inspection context over the file. */
    private List<ProblemDescriptor> run(String shortName, PsiFile file) {
        InspectionToolWrapper<?, ?> wrapper = registered(shortName);
        AnalysisScope scope = new AnalysisScope(file);
        scope.invalidate();
        GlobalInspectionContextForTests context =
                com.intellij.testFramework.InspectionsKt.createGlobalContextForTool(scope, getProject(), List.of(wrapper));
        InspectionTestUtil.runTool(wrapper, scope, context);
        List<ProblemDescriptor> result = new ArrayList<>();
        for (CommonProblemDescriptor descriptor : context.getPresentation(wrapper).getProblemDescriptors()) {
            result.add((ProblemDescriptor) descriptor);
        }
        result.sort(java.util.Comparator.comparingInt(d -> d.getPsiElement().getTextOffset()));
        return result;
    }

    private static List<String> messages(List<ProblemDescriptor> problems) {
        return problems.stream().map(ProblemDescriptor::getDescriptionTemplate).toList();
    }

    private void apply(List<ProblemDescriptor> problems) {
        WriteCommandAction.runWriteCommandAction(getProject(), () -> {
            for (ProblemDescriptor problem : problems) {
                QuickFix<?>[] fixes = problem.getFixes();
                assertNotNull(fixes);
                ((LocalQuickFix) fixes[0]).applyFix(getProject(), problem);
            }
        });
    }
}
