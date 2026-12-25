package de.swfdtf.vjava.plugin.injection;

import com.intellij.lang.Language;
import com.intellij.lang.injection.MultiHostInjector;
import com.intellij.lang.injection.MultiHostRegistrar;
import com.intellij.lang.java.JavaLanguage;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.JavaPsiFacade;
import com.intellij.psi.PsiElement;
import com.intellij.psi.search.GlobalSearchScope;
import de.swfdtf.vjava.plugin.psi.VJavaJavaBlockElement;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Injects Java 21 into {@link VJavaJavaBlockElement} ({@code @->{ … }<<}) blocks in {@code .vjava} files.
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Single coherent injection across the entire block body (not fragmented per-token)</li>
 *   <li>Supports leading {@code import ...;} statements inside {@code @->{ ... }<<}</li>
 *   <li>Distinguishes class/method/type declaration blocks from imperative statement blocks</li>
 *   <li>Automatically supplies KAGAYAKI bindings ({@code state}, {@code persistent}, {@code engine}, {@code scene})
 *       from the project classpath, or lightweight fallback stubs when opened outside a Gradle Java project</li>
 * </ul>
 */
public final class VJavaJavaInjector implements MultiHostInjector {

    private static final String ENGINE_IMPORTS =
            "import de.swfdtf.state.*; "
            + "import de.swfdtf.core.*; "
            + "import de.swfdtf.graphics.*; "
            + "import de.swfdtf.math.*; "
            + "import java.util.*; ";

    private static final String FALLBACK_IMPORTS = "import java.util.*; ";

    private static final String ENGINE_BINDINGS =
            "StateStore state; PersistentAccess persistent; EngineAPI engine; SceneController scene; ";

    private static final String FALLBACK_STUBS =
            "interface StateStore { "
            + "void set(String k, Object v); Object get(String k); Object getOrDefault(String k, Object d); "
            + "String getString(String k); int getInt(String k); double getDouble(String k); "
            + "boolean getBoolean(String k); boolean has(String k); void remove(String k); "
            + "java.util.Set<String> keys(); void blockRollback(); void clear(); } "
            + "interface PersistentAccess { "
            + "void set(String k, Object v); Object get(String k); boolean has(String k); "
            + "void markLineRead(String id); boolean isLineRead(String id); "
            + "void unlockCg(String id); void unlockTrack(String id); "
            + "void unlockEnding(String id); void unlockAchievement(String id); } "
            + "interface EngineAPI { "
            + "void logInfo(String m); void logWarn(String m); void logError(String m); void logDebug(String m); "
            + "<T> T getService(Class<T> type); String getEngineVersion(); "
            + "void requestQuit(); void requestLiveReload(); } "
            + "interface SceneController { "
            + "void setScene(String tag, String trans); void showSprite(String tag, String pos); "
            + "void hideSprite(String tag); void clearMasterSprites(); } "
            + "StateStore state; PersistentAccess persistent; EngineAPI engine; SceneController scene; ";

    private static final Pattern DECL_START = Pattern.compile(
            "^(?:@[A-Za-z_][A-Za-z0-9_]*(?:\\([^)]*\\))?\\s*)*"
            + "(?:(?:public|private|protected|static|final|abstract|sealed|non-sealed)\\s+)*"
            + "(?:class|interface|enum|record)\\b");

    private static final Pattern PUBLIC_OR_STATIC_MEMBER = Pattern.compile(
            "^(?:@[A-Za-z_][A-Za-z0-9_]*(?:\\([^)]*\\))?\\s*)*"
            + "(?:public|private|protected|static)\\s+");

    private static Language getJavaLanguage() {
        try {
            return JavaLanguage.INSTANCE;
        } catch (NoClassDefFoundError | ExceptionInInitializerError e) {
            return null;
        }
    }

    @Override
    public void getLanguagesToInject(@NotNull MultiHostRegistrar registrar, @NotNull PsiElement context) {
        if (!(context instanceof VJavaJavaBlockElement host) || !host.isValidHost()) {
            return;
        }
        TextRange inner = host.getInnerRange();
        if (inner == null || inner.isEmpty()) {
            return;
        }
        String raw = inner.substring(host.getText());
        if (raw.isBlank()) {
            return;
        }
        Language java = getJavaLanguage();
        if (java == null) {
            return;
        }

        boolean hasEngine = hasEngineOnClasspath(host);
        String baseImports = hasEngine ? ENGINE_IMPORTS : FALLBACK_IMPORTS;
        String bindings = hasEngine ? ENGINE_BINDINGS : FALLBACK_STUBS;

        int importSplit = findEndOfImports(raw);
        String body = raw.substring(importSplit);
        boolean isDeclBlock = isDeclarationBlock(body);

        String classHeader = "@SuppressWarnings(\"all\") class _VJavaInjected { " + bindings
                + (isDeclBlock ? "" : "void __vjavaRun() throws Exception { ");
        String classFooter = isDeclBlock ? " }" : " } }";

        registrar.startInjecting(java);
        if (importSplit > 0) {
            TextRange importRange = TextRange.create(inner.getStartOffset(), inner.getStartOffset() + importSplit);
            TextRange bodyRange = TextRange.create(inner.getStartOffset() + importSplit, inner.getEndOffset());
            registrar.addPlace(baseImports, "\n" + classHeader, host, importRange);
            registrar.addPlace("", classFooter, host, bodyRange);
        } else {
            registrar.addPlace(baseImports + classHeader, classFooter, host, inner);
        }
        registrar.doneInjecting();
    }

    @Override
    public @NotNull List<? extends Class<? extends PsiElement>> elementsToInjectIn() {
        return List.of(VJavaJavaBlockElement.class);
    }

    private static boolean hasEngineOnClasspath(@NotNull PsiElement element) {
        try {
            return JavaPsiFacade.getInstance(element.getProject())
                    .findPackage("de.swfdtf.state") != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Returns the offset right after any leading {@code import ...;} statements (skipping comments/whitespace). */
    private static int findEndOfImports(String raw) {
        int i = 0;
        int len = raw.length();
        int lastImportEnd = 0;
        while (i < len) {
            i = skipWhitespaceAndComments(raw, i);
            if (i >= len) {
                break;
            }
            if (raw.startsWith("import", i)
                    && (i + 6 < len && Character.isWhitespace(raw.charAt(i + 6)))) {
                int semi = raw.indexOf(';', i);
                if (semi < 0) {
                    break;
                }
                i = semi + 1;
                lastImportEnd = i;
            } else {
                break;
            }
        }
        return lastImportEnd;
    }

    private static int skipWhitespaceAndComments(String s, int i) {
        int len = s.length();
        while (i < len) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (s.startsWith("//", i)) {
                int nl = s.indexOf('\n', i);
                i = nl < 0 ? len : nl + 1;
            } else if (s.startsWith("/*", i)) {
                int end = s.indexOf("*/", i + 2);
                i = end < 0 ? len : end + 2;
            } else {
                break;
            }
        }
        return i;
    }

    private static boolean isDeclarationBlock(String body) {
        int start = skipWhitespaceAndComments(body, 0);
        if (start >= body.length()) {
            return false;
        }
        String trimmed = body.substring(start);
        Matcher decl = DECL_START.matcher(trimmed);
        if (decl.find()) {
            return true;
        }
        return PUBLIC_OR_STATIC_MEMBER.matcher(trimmed).find();
    }
}
