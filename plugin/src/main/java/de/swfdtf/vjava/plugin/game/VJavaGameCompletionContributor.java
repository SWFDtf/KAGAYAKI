package de.swfdtf.vjava.plugin.game;

import com.intellij.codeInsight.completion.CompletionContributor;
import com.intellij.codeInsight.completion.CompletionParameters;
import com.intellij.codeInsight.completion.CompletionResultSet;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Completes {@code Klasse.} with the class's {@code @VJava} methods, also inside {@code [ ]} in texts. */
public final class VJavaGameCompletionContributor extends CompletionContributor {

    private static final Pattern MEMBER = Pattern.compile("([A-Za-z_]\\w*)\\s*\\.\\s*([A-Za-z_]\\w*)?$");

    @Override
    public void fillCompletionVariants(@NotNull CompletionParameters parameters,
                                       @NotNull CompletionResultSet result) {
        PsiFile file = parameters.getOriginalFile();
        CharSequence text = parameters.getEditor().getDocument().getCharsSequence();
        int offset = parameters.getOffset();
        int lineStart = offset;
        while (lineStart > 0 && text.charAt(lineStart - 1) != '\n') {
            lineStart--;
        }
        Matcher member = MEMBER.matcher(text.subSequence(lineStart, offset));
        if (!member.find()) {
            return;
        }
        String imported = VJavaGameClasses.classOf(file, member.group(1));
        if (imported == null) {
            return;
        }
        CompletionResultSet methods = result.withPrefixMatcher(member.group(2) == null ? "" : member.group(2));
        for (VJavaGameClasses.Method method : VJavaGameClasses.methodsOf(file, imported)) {
            methods.addElement(LookupElementBuilder.create(method.name())
                    .withTailText("(" + method.parameters() + ")", true)
                    .withTypeText(method.returnType())
                    .withInsertHandler((context, item) -> {
                        int end = context.getTailOffset();
                        CharSequence after = context.getDocument().getCharsSequence();
                        if (end >= after.length() || after.charAt(end) != '(') {
                            context.getDocument().insertString(end, "()");
                        }
                        context.getEditor().getCaretModel()
                                .moveToOffset(end + (method.parameters().isEmpty() ? 2 : 1));
                    }));
        }
    }
}
