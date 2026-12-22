package de.swfdtf.vjava.plugin.inspections;

import com.intellij.lang.ASTNode;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.TokenType;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.PsiTreeUtil;
import de.swfdtf.vjava.plugin.lang.VJavaElementTypes;
import de.swfdtf.vjava.plugin.lang.VJavaTokenTypes;
import de.swfdtf.vjava.plugin.psi.VJavaFiles;
import de.swfdtf.vjava.plugin.psi.VJavaNamedDeclaration;
import de.swfdtf.vjava.plugin.psi.VJavaProjectRoot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Names used by the scripts of one game project, shared by the inspections ({@code #5283}).
 */
final class VJavaUsages {

    private static final Pattern INTERPOLATION = Pattern.compile("\\[\\s*([A-Za-z_]\\w*)|\\{\\s*([A-Za-z_]\\w*)\\s*,");
    private static final Pattern WORD = Pattern.compile("[A-Za-z_]\\w*");
    private static final Pattern QUOTED_TARGET =
            Pattern.compile("(?:Jump|Call)\\(\\\\?[\"'](\\w+)|jump:\\s*(\\w+)|^\"(\\w+)\"$");
    private static final Pattern JAVA_QUOTED = Pattern.compile("\"(\\w+)\\\\?\"");

    /** Every name that is read somewhere (declaration names and assignment targets excluded). */
    final Set<String> read = new HashSet<>();
    /** Labels reachable from the entry label, screens or code outside of labels. */
    final Set<String> reachable = new HashSet<>();
    /** Whether the entry label exists (otherwise nothing is reported as unreachable). */
    boolean hasEntry;

    private VJavaUsages() {
    }

    static VJavaUsages of(@NotNull PsiFile file) {
        VirtualFile root = VJavaProjectRoot.of(file);
        Map<String, VJavaUsages> cache = CachedValuesManager.getManager(file.getProject()).getCachedValue(
                file.getProject(), () -> CachedValueProvider.Result.create(
                        new HashMap<String, VJavaUsages>(), PsiModificationTracker.MODIFICATION_COUNT));
        synchronized (cache) {
            return cache.computeIfAbsent(root == null ? "" : root.getPath(), key -> collect(file, root));
        }
    }

    private static VJavaUsages collect(PsiFile origin, @Nullable VirtualFile root) {
        VJavaUsages usages = new VJavaUsages();
        List<PsiFile> files = new ArrayList<>(VJavaFiles.all(origin.getProject()));
        if (root != null) {
            files.removeIf(f -> !VfsUtilCore.isAncestor(root, f.getVirtualFile(), true));
        }
        Set<String> labels = new HashSet<>();
        for (PsiFile file : files) {
            for (VJavaNamedDeclaration declaration
                    : PsiTreeUtil.findChildrenOfType(file, VJavaNamedDeclaration.class)) {
                if (declaration.getKind().equals("label") && declaration.getName() != null) {
                    labels.add(declaration.getName());
                }
            }
        }
        Map<String, Set<String>> edges = new HashMap<>();
        Set<String> roots = new HashSet<>();
        for (PsiFile file : files) {
            for (PsiElement leaf = PsiTreeUtil.getDeepestFirst(file); leaf != null;
                    leaf = PsiTreeUtil.nextLeaf(leaf)) {
                usages.visit(leaf, labels, edges, roots);
            }
        }
        String entry = VJavaProjectRoot.entryLabel(root);
        usages.hasEntry = labels.contains(entry);
        roots.add(entry);
        Deque<String> queue = new ArrayDeque<>(roots);
        usages.reachable.addAll(roots);
        while (!queue.isEmpty()) {
            for (String target : edges.getOrDefault(queue.poll(), Set.of())) {
                if (usages.reachable.add(target)) {
                    queue.add(target);
                }
            }
        }
        return usages;
    }

    private void visit(PsiElement leaf, Set<String> labels, Map<String, Set<String>> edges, Set<String> roots) {
        ASTNode node = leaf.getNode();
        if (node == null || node.getElementType() == TokenType.WHITE_SPACE
                || node.getElementType() == VJavaTokenTypes.LINE_COMMENT) {
            return;
        }
        String text = leaf.getText();
        Set<String> targets = new HashSet<>();
        if (node.getElementType() == VJavaTokenTypes.STRING) {
            // the lexer splits a string into quote and content tokens: look at the whole literal once
            PsiElement literal = leaf.getParent();
            if (literal.getNode().getElementType() == VJavaElementTypes.STRING_LITERAL
                    && leaf.getPrevSibling() != null) {
                return;
            }
            String value = literal.getNode().getElementType() == VJavaElementTypes.STRING_LITERAL
                    ? literal.getText() : text;
            Matcher interpolation = INTERPOLATION.matcher(value);
            while (interpolation.find()) {
                read.add(interpolation.group(1) != null ? interpolation.group(1) : interpolation.group(2));
            }
            Matcher target = QUOTED_TARGET.matcher(value);
            while (target.find()) {
                for (int i = 1; i <= 3; i++) {
                    if (target.group(i) != null) {
                        targets.add(target.group(i));
                    }
                }
            }
        } else if (PsiTreeUtil.findFirstParent(leaf, p -> p.getNode() != null
                && p.getNode().getElementType() == VJavaElementTypes.JAVA_BLOCK) != null) {
            Matcher word = WORD.matcher(text);
            while (word.find()) {
                read.add(word.group());
            }
            Matcher quoted = JAVA_QUOTED.matcher(text);
            while (quoted.find()) {
                targets.add(quoted.group(1));
            }
        } else if (WORD.matcher(text).matches() && !isDeclarationName(leaf) && !isAssignmentTarget(leaf)) {
            read.add(text);
            String previous = previousToken(leaf);
            if (previous.equals("jump") || previous.equals("call") || previous.equals("->")
                    || previous.equals("spawn_cutscene")) {
                targets.add(text);
            }
        }
        targets.retainAll(labels);
        if (targets.isEmpty()) {
            return;
        }
        VJavaNamedDeclaration owner = enclosingLabel(leaf);
        if (owner == null) {
            roots.addAll(targets);
        } else {
            edges.computeIfAbsent(owner.getName(), k -> new HashSet<>()).addAll(targets);
        }
    }

    private static @Nullable VJavaNamedDeclaration enclosingLabel(PsiElement leaf) {
        for (PsiElement e = leaf.getParent(); e != null && !(e instanceof PsiFile); e = e.getParent()) {
            if (e instanceof VJavaNamedDeclaration declaration && declaration.getKind().equals("label")) {
                return declaration;
            }
        }
        return null;
    }

    static boolean isDeclarationName(PsiElement leaf) {
        return leaf.getParent() instanceof VJavaNamedDeclaration declaration
                && declaration.getNameIdentifier() == leaf;
    }

    /** {@code $ name = ...} writes the variable, it does not read it. */
    private static boolean isAssignmentTarget(PsiElement leaf) {
        PsiElement next = PsiTreeUtil.nextVisibleLeaf(leaf);
        return previousToken(leaf).equals("$") && next != null && next.getText().equals("=");
    }

    private static String previousToken(PsiElement leaf) {
        PsiElement previous = PsiTreeUtil.prevVisibleLeaf(leaf);
        if (previous != null && previous.getText().equals(">")) {
            PsiElement minus = PsiTreeUtil.prevVisibleLeaf(previous);
            return minus != null && minus.getText().equals("-") ? "->" : ">";
        }
        return previous == null ? "" : previous.getText();
    }
}
