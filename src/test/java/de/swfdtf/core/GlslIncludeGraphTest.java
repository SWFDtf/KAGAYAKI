package de.swfdtf.core;

import de.swfdtf.core.GlslIncludeGraph.IncludeDirective;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests für {@link GlslIncludeGraph} ({@code #1790}). */
class GlslIncludeGraphTest {

    @Test
    void parseIncludesReportsTargetsWithLineNumbers() {
        String source = "#version 330 core\n#include \"common/math.glsl\"\nvoid main() {}\n"
                + "  #  include \"lights.glsl\"\n// #include \"commented.glsl\"\n";
        List<IncludeDirective> directives = GlslIncludeGraph.parseIncludes(source);
        assertEquals(List.of(new IncludeDirective("common/math.glsl", 2), new IncludeDirective("lights.glsl", 4)),
                directives);
    }

    @Test
    void changedIncludeRecompilesAllTransitiveDependents() {
        Map<String, String> sources = Map.of(
                "main.frag", "#include \"common.glsl\"\nvoid main() {}",
                "common.glsl", "#include \"math.glsl\"\n",
                "math.glsl", "float square(float x) { return x * x; }",
                "other.frag", "#include \"math.glsl\"\n");

        assertEquals(Set.of("math.glsl", "common.glsl", "main.frag", "other.frag"),
                GlslIncludeGraph.affectedBy(sources, "math.glsl"));
        assertEquals(Set.of("common.glsl", "main.frag"), GlslIncludeGraph.affectedBy(sources, "common.glsl"));
        assertEquals(Set.of("main.frag"), GlslIncludeGraph.affectedBy(sources, "main.frag"));
    }

    @Test
    void unknownFileAffectsNothingAndIncludeCyclesTerminate() {
        Map<String, String> cyclic = Map.of(
                "a.glsl", "#include \"b.glsl\"\n",
                "b.glsl", "#include \"a.glsl\"\n");

        assertEquals(Set.of(), GlslIncludeGraph.affectedBy(cyclic, "unknown.glsl"));
        assertEquals(Set.of("a.glsl", "b.glsl"), GlslIncludeGraph.affectedBy(cyclic, "a.glsl"));
    }

    @Test
    void invalidDirectiveIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new IncludeDirective("x.glsl", 0));
        assertThrows(IllegalArgumentException.class, () -> new IncludeDirective(" ", 1));
    }
}
