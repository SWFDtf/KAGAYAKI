package de.swfdtf.vjava.plugin.preview;

import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import de.swfdtf.vjava.plugin.assets.VJavaAssets;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The dialogue line under the caret with speaker, sprite and textbox style ({@code #5353}).
 */
public record DialoguePreviewModel(String speaker, String color, String text, @Nullable VirtualFile sprite,
                                   @Nullable VirtualFile textbox) {

    private static final Pattern SAY =
            Pattern.compile("^\\s*(?:(\\w+)((?:\\s+\\w+)*)\\s+)?\"((?:[^\"\\\\]|\\\\.)*)\"[^:]*$");
    private static final Pattern SHOW = Pattern.compile("^\\s*show\\s+([\\w ]+)");
    private static final Set<String> STATEMENTS = Set.of("play", "scene", "show", "hide", "define", "default",
            "image", "menu", "include", "voice", "queue", "stop", "jump", "call", "return", "label", "with", "text",
            "textbutton", "add", "use", "translate", "new", "old", "if", "elif", "while", "for", "extend");

    /** @return the preview of the line containing {@code offset} or {@code null} if it is no dialogue line */
    public static @Nullable DialoguePreviewModel at(@NotNull PsiFile file, @NotNull CharSequence text, int offset) {
        int start = Math.min(offset, text.length());
        while (start > 0 && text.charAt(start - 1) != '\n') {
            start--;
        }
        int end = start;
        while (end < text.length() && text.charAt(end) != '\n') {
            end++;
        }
        Matcher say = SAY.matcher(text.subSequence(start, end));
        if (!say.matches() || say.group(1) != null && STATEMENTS.contains(say.group(1))) {
            return null;
        }
        VJavaAssets.Definitions definitions = VJavaAssets.definitions(file);
        String id = say.group(1);
        VJavaAssets.Character character = id == null ? null : definitions.characters().get(id);
        String speaker = character != null ? character.name() : id == null ? "" : id;
        String tag = character != null && character.imageTag() != null ? character.imageTag() : id;
        String attributes = say.group(2) == null ? "" : say.group(2).strip().replaceAll("\\s+", " ");
        return new DialoguePreviewModel("None".equals(speaker) ? "" : speaker,
                character == null ? null : character.color(), say.group(3).replace("\\\"", "\""),
                VJavaAssets.resolve(file, sprite(definitions.images(), tag, attributes,
                        text.subSequence(0, start))),
                VJavaAssets.resolve(file, character == null ? null : character.textboxSkin()));
    }

    /** Attributes of the say statement, else the last {@code show} of the tag, else the default image. */
    private static String sprite(Map<String, String> images, String tag, String attributes, CharSequence before) {
        if (tag == null) {
            return null;
        }
        if (!attributes.isEmpty() && images.containsKey(tag + " " + attributes)) {
            return images.get(tag + " " + attributes);
        }
        String[] lines = before.toString().split("\n");
        for (int i = lines.length - 1; i >= 0; i--) {
            if (lines[i].startsWith("label ")) {
                break;
            }
            Matcher show = SHOW.matcher(lines[i]);
            if (show.find()) {
                String name = show.group(1).strip().replaceAll("\\s+", " ");
                while (name.startsWith(tag + " ") || name.equals(tag)) {
                    if (images.containsKey(name)) {
                        return images.get(name);
                    }
                    name = name.substring(0, Math.max(0, name.lastIndexOf(' ')));
                }
            }
        }
        String plain = images.get(tag);
        if (plain == null) {
            plain = images.get(tag + " normal");
        }
        return plain != null ? plain : images.entrySet().stream()
                .filter(e -> e.getKey().startsWith(tag + " ")).map(Map.Entry::getValue).findFirst().orElse(null);
    }
}
