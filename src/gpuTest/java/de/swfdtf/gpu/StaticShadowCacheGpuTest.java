package de.swfdtf.gpu;

import de.swfdtf.graphics.StaticShadowCache;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1667}: Ruhende Szene ohne Draw-Calls, Teil-Invalidierung bildgleich zum Neuaufbau. */
class StaticShadowCacheGpuTest {

    private int program;

    private StaticShadowCache.Caster quad(int x, int y, int w, int h, float depth) {
        return new StaticShadowCache.Caster(x, y, w, h, () -> {
            GL20.glUseProgram(program);
            GL20.glUniform4f(GL20.glGetUniformLocation(program, "uRect"), x / 128f, y / 128f, w / 128f, h / 128f);
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "uDepth"), depth);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        });
    }

    private static float[] depth(StaticShadowCache cache) {
        float[] out = new float[128 * 128];
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, cache.depthTexture());
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, out);
        return out;
    }

    @Test
    void quietSceneSkipsAllDrawsAndMovementMatchesFullRedraw() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            program = GlPassSupport.program("#version 330 core\nuniform vec4 uRect;\nuniform float uDepth;\n"
                    + "void main(){ vec2 c = vec2(gl_VertexID & 1, gl_VertexID >> 1);\n"
                    + " gl_Position = vec4((uRect.xy + c * uRect.zw) * 2.0 - 1.0, uDepth, 1.0);}",
                    "#version 330 core\nvoid main(){}");
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            List<StaticShadowCache.Caster> walls = List.of(quad(0, 0, 128, 128, 0.5f), quad(10, 10, 20, 20, 0.0f));
            try (StaticShadowCache cache = new StaticShadowCache(32, 4);
                    StaticShadowCache fresh = new StaticShadowCache(32, 4)) {
                var start = Map.<Object, StaticShadowCache.Caster>of("actor", quad(4, 4, 16, 16, -0.5f));
                cache.update(walls, start);
                assertTrue(cache.staticDraws() > 0);
                cache.update(walls, start);
                assertEquals(0, cache.staticDraws());
                assertEquals(0, cache.dynamicDraws());
                var moved = Map.<Object, StaticShadowCache.Caster>of("actor", quad(90, 70, 16, 16, -0.5f));
                cache.update(walls, moved);
                assertEquals(0, cache.staticDraws(), "Bewegung zeichnet nichts Statisches");
                fresh.update(walls, moved);
                assertArrayEquals(depth(fresh), depth(cache));
                cache.invalidate(10, 10, 4, 4);
                cache.update(walls, moved);
                assertEquals(2, cache.staticDraws());
                assertArrayEquals(depth(fresh), depth(cache));
            }
            gl.assertNoGlError();
        }
    }
}
