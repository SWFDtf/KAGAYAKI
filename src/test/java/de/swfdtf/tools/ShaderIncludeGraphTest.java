package de.swfdtf.tools;

import de.swfdtf.tools.ShaderIncludeGraph.IncludeCycleException;
import de.swfdtf.tools.ShaderIncludeGraph.RecompileResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4782}: {@link ShaderIncludeGraph} analysiert direkte und transitive
 * {@code #include}-Abhängigkeiten und rekompiliert bei Änderung einer Utility-Include-Datei exakt die
 * 7 abhängigen Shader.
 */
class ShaderIncludeGraphTest {

    @Test
    void changingUtilityIncludeRecompilesExactlyTheSevenDependentShaders(@TempDir Path root) throws Exception {
        // Gemeinsame Include-Header.
        write(root, "common/math_utils.glsl", "float sq(float x) { return x * x; }\n");
        write(root, "common/pbr.glsl", "#include \"math_utils.glsl\"\nvec3 brdf() { return vec3(sq(0.5)); }\n");
        write(root, "common/lighting.glsl", "#include \"pbr.glsl\"\nvec3 shade() { return brdf(); }\n");
        write(root, "common/ui_utils.glsl", "vec4 tint(vec4 c) { return c; }\n");

        // 4 Shader mit direktem #include auf common/math_utils.glsl.
        write(root, "shaders/direct_1.frag", "#version 450\n#include \"../common/math_utils.glsl\"\nvoid main(){}\n");
        write(root, "shaders/direct_2.vert", "#version 450\n#include \"common/math_utils.glsl\"\nvoid main(){}\n");
        write(root, "shaders/direct_3.comp", "#version 450\n#include <common/math_utils.glsl>\nvoid main(){}\n");
        write(root, "shaders/direct_4.frag", "#version 450\n#include \"common/math_utils.glsl\"\nvoid main(){}\n");

        // 3 Shader mit transitivem #include über pbr.glsl bzw. lighting.glsl -> insgesamt exakt 7 abhängige Shader.
        write(root, "shaders/trans_1.frag", "#version 450\n#include \"common/pbr.glsl\"\nvoid main(){}\n");
        write(root, "shaders/trans_2.frag", "#version 450\n#include \"common/lighting.glsl\"\nvoid main(){}\n");
        write(root, "shaders/trans_3.comp", "#version 450\n#include \"common/lighting.glsl\"\nvoid main(){}\n");

        // 8 unabhängige Shader (inkl. auskommentiertem #include, das ignoriert werden muss).
        write(root, "shaders/indep_1.frag", "#version 450\n#include \"common/ui_utils.glsl\"\nvoid main(){}\n");
        write(root, "shaders/indep_2.vert", "#version 450\nvoid main(){}\n");
        write(root, "shaders/indep_3.frag",
                "#version 450\n// #include \"common/math_utils.glsl\"\nvoid main(){}\n");
        write(root, "shaders/indep_4.frag",
                "#version 450\n/* #include \"common/math_utils.glsl\" */\nvoid main(){}\n");
        write(root, "shaders/indep_5.comp", "#version 450\n#include \"common/ui_utils.glsl\"\nvoid main(){}\n");
        write(root, "shaders/indep_6.vert", "#version 450\nvoid main(){}\n");
        write(root, "shaders/indep_7.frag", "#version 450\nvoid main(){}\n");
        write(root, "shaders/indep_8.frag", "#version 450\nvoid main(){}\n");

        ShaderIncludeGraph graph = ShaderIncludeGraph.scanDirectory(root);
        assertEquals(15, graph.shaderEntrypoints().size());
        assertTrue(graph.missingIncludes().isEmpty());

        List<String> compiledLog = new ArrayList<>();
        RecompileResult result = graph.recompileAffected(
                List.of("common/math_utils.glsl"),
                (shaderPath, source) -> compiledLog.add(shaderPath));

        List<String> expectedSeven = List.of(
                "shaders/direct_1.frag",
                "shaders/direct_2.vert",
                "shaders/direct_3.comp",
                "shaders/direct_4.frag",
                "shaders/trans_1.frag",
                "shaders/trans_2.frag",
                "shaders/trans_3.comp");

        assertEquals(7, result.recompiledShaders().size(), "Exakt 7 abhängige Shader müssen rekompiliert werden");
        assertEquals(expectedSeven, result.recompiledShaders());
        assertEquals(expectedSeven, compiledLog);
        assertEquals(8, result.skippedShaders().size());
    }

    @Test
    void detectsCyclicIncludes() {
        Map<String, String> cyclic = Map.of(
                "a.glsl", "#include \"b.glsl\"\n",
                "b.glsl", "#include \"a.glsl\"\n",
                "main.frag", "#include \"a.glsl\"\nvoid main(){}\n");

        IncludeCycleException ex = assertThrows(
                IncludeCycleException.class, () -> ShaderIncludeGraph.fromSources(cyclic));
        assertTrue(ex.cycle().size() >= 3);
    }

    private static void write(Path root, String relative, String content) throws Exception {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
