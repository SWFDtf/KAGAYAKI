package de.swfdtf.gpu;

import de.swfdtf.graphics.SamplerCache;
import de.swfdtf.graphics.SamplerCache.AddressMode;
import de.swfdtf.graphics.SamplerCache.CompareOp;
import de.swfdtf.graphics.SamplerCache.Description;
import de.swfdtf.graphics.SamplerCache.Filter;
import de.swfdtf.graphics.SamplerCache.MipmapMode;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL33;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4647} (echte GPU): 5000 Materialien erzeugen im {@link SamplerCache} mit echten OpenGL-Sampler-Objekten
 * ({@code glGenSamplers}) weniger als 64 Objekte; {@code close()} zerstört sie.
 */
class SamplerCacheGpuTest {

    private static int glFilter(Filter min, MipmapMode mip) {
        if (min == Filter.NEAREST) {
            return mip == MipmapMode.NEAREST ? GL11.GL_NEAREST_MIPMAP_NEAREST : GL11.GL_NEAREST_MIPMAP_LINEAR;
        }
        return mip == MipmapMode.NEAREST ? GL11.GL_LINEAR_MIPMAP_NEAREST : GL11.GL_LINEAR_MIPMAP_LINEAR;
    }

    private static int glAddress(AddressMode m) {
        return switch (m) {
            case REPEAT -> GL11.GL_REPEAT;
            case MIRRORED_REPEAT -> 0x8370;
            case CLAMP_TO_EDGE -> GL12.GL_CLAMP_TO_EDGE;
            case CLAMP_TO_BORDER -> 0x812D;
        };
    }

    private static final class GlSamplerBackend implements SamplerCache.Backend {
        int created;

        @Override
        public long create(Description d) {
            int s = GL33.glGenSamplers();
            created++;
            GL33.glSamplerParameteri(s, GL11.GL_TEXTURE_MIN_FILTER, glFilter(d.minFilter(), d.mipmapMode()));
            GL33.glSamplerParameteri(s, GL11.GL_TEXTURE_MAG_FILTER,
                    d.magFilter() == Filter.NEAREST ? GL11.GL_NEAREST : GL11.GL_LINEAR);
            GL33.glSamplerParameteri(s, GL11.GL_TEXTURE_WRAP_S, glAddress(d.addressU()));
            GL33.glSamplerParameteri(s, GL12.GL_TEXTURE_WRAP_R, glAddress(d.addressW()));
            GL33.glSamplerParameteri(s, GL11.GL_TEXTURE_WRAP_T, glAddress(d.addressV()));
            if (d.compareOp() != CompareOp.NONE) {
                GL33.glSamplerParameteri(s, GL14.GL_TEXTURE_COMPARE_MODE, GL14.GL_COMPARE_R_TO_TEXTURE);
            }
            return s;
        }

        @Override
        public void destroy(long handle) {
            GL33.glDeleteSamplers((int) handle);
        }
    }

    @Test
    void fiveThousandMaterialsCreateFewerThan64RealGlSamplers() {
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            GlSamplerBackend backend = new GlSamplerBackend();
            Random rnd = new Random(4647);
            long[] handles;
            SamplerCache cache = new SamplerCache(backend, 4000);
            for (int i = 0; i < 5000; i++) {
                int preset = rnd.nextInt(6);
                Filter f = preset % 2 == 0 ? Filter.LINEAR : (rnd.nextBoolean() ? Filter.NEAREST : Filter.LINEAR);
                AddressMode m = AddressMode.values()[preset % 3];
                cache.acquire(new Description(f, f, MipmapMode.LINEAR, m, m, m, 1f + rnd.nextFloat() * 15.99f,
                        preset == 5 ? CompareOp.LESS_OR_EQUAL : CompareOp.NONE));
            }
            int unique = cache.uniqueCount();
            handles = new long[unique];
            for (int i = 0; i < unique; i++) {
                handles[i] = cache.handle(i);
                assertTrue(GL33.glIsSampler((int) handles[i]), "echtes GL-Sampler-Objekt " + i);
            }
            System.out.println("5000 Materialien -> " + unique + " GL-Sampler");
            assertTrue(unique < 64, "eindeutige Sampler: " + unique);
            assertEquals(unique, backend.created);
            cache.close();
            for (long h : handles) {
                assertFalse(GL33.glIsSampler((int) h));
            }
            gl.assertNoGlError();
        }
    }
}
