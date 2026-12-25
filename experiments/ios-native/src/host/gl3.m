// Grafik- und Bildfunktionen fuer die 3D-Buehne, aufgerufen aus dem Native Image (IosGl3, IosStage3DAssets).
// Entspricht graphics/stage3d/LwjglGl3; die Zahlenwerte der Gl3-Konstanten sind die von OpenGL ES.
#import <UIKit/UIKit.h>
#import <OpenGLES/ES3/gl.h>
#include <TargetConditionals.h>

static GLuint compile(GLenum type, const char *source, char *log, int size) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, NULL);
    glCompileShader(shader);
    GLint ok = 0;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &ok);
    if (!ok) {
        glGetShaderInfoLog(shader, size, NULL, log);
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

int kg_gl_program(const char *vertex, const char *fragment, char *log, int size) {
    GLuint v = compile(GL_VERTEX_SHADER, vertex, log, size);
    GLuint f = v ? compile(GL_FRAGMENT_SHADER, fragment, log, size) : 0;
    if (!f) {
        glDeleteShader(v);
        return 0;
    }
    GLuint program = glCreateProgram();
    glAttachShader(program, v);
    glAttachShader(program, f);
    glLinkProgram(program);
    glDeleteShader(v);
    glDeleteShader(f);
    GLint ok = 0;
    glGetProgramiv(program, GL_LINK_STATUS, &ok);
    if (!ok) {
        glGetProgramInfoLog(program, size, NULL, log);
        glDeleteProgram(program);
        return 0;
    }
    return (int)program;
}

void kg_gl_delete_program(int program) { glDeleteProgram(program); }
void kg_gl_use_program(int program) { glUseProgram(program); }
int kg_gl_uniform_location(int program, const char *name) { return glGetUniformLocation(program, name); }
void kg_gl_uniform1i(int location, int value) { glUniform1i(location, value); }
void kg_gl_uniform1f(int location, float value) { glUniform1f(location, value); }
void kg_gl_uniform3fv(int location, int count, const float *v) { glUniform3fv(location, count, v); }
void kg_gl_uniform4fv(int location, int count, const float *v) { glUniform4fv(location, count, v); }
void kg_gl_uniform_matrix4(int location, int count, const float *v) {
    glUniformMatrix4fv(location, count, GL_FALSE, v);
}

// Ein Netz ist sein Vertex-Array-Objekt; die Puffer werden beim Loeschen aus ihm gelesen.
static int upload(const float *vertices, int vertexCount, const int *sizes, int attributes, const int *indices,
                  int indexCount) {
    GLuint array, buffers[2];
    glGenVertexArrays(1, &array);
    glGenBuffers(2, buffers);
    glBindVertexArray(array);
    glBindBuffer(GL_ARRAY_BUFFER, buffers[0]);
    glBufferData(GL_ARRAY_BUFFER, vertexCount * sizeof(float), vertices, GL_STATIC_DRAW);
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1]);
    glBufferData(GL_ELEMENT_ARRAY_BUFFER, indexCount * sizeof(int), indices, GL_STATIC_DRAW);
    int stride = 0;
    for (int i = 0; i < attributes; i++) {
        stride += sizes[i] * (int)sizeof(float);
    }
    size_t offset = 0;
    for (int i = 0; i < attributes; i++) {
        glEnableVertexAttribArray(i);
        glVertexAttribPointer(i, sizes[i], GL_FLOAT, GL_FALSE, stride, (const void *)offset);
        offset += sizes[i] * sizeof(float);
    }
    glBindVertexArray(0);
    return (int)array;
}

#if TARGET_OS_SIMULATOR
// Der "Apple Software Renderer" des Simulators laesst grosse Dreiecke (Boden 96 x 64 m) ganz oder teilweise aus.
// Dort werden Netze mit wenigen, grossen Dreiecken beim Hochladen in etwa 2 m grosse Stuecke unterteilt; auf dem Geraet unveraendert
// (dort nicht geprueft, ob noetig). Die Anzahl beim Zeichnen ersetzt dann die der Engine.
enum { MAX_SPLIT = 48, MESHES = 4096 };
static int splitCount[MESHES];

// Teile je Kante nach der laengsten Kante des Netzes (alle Dreiecke gleich, sonst entstehen Fugen).
static int splitFor(const float *vertices, const int *indices, int indexCount) {
    float longest = 0;
    for (int i = 0; i < indexCount; i++) {
        const float *a = vertices + indices[i] * 8;
        const float *b = vertices + indices[i % 3 == 2 ? i - 2 : i + 1] * 8;
        float x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        longest = MAX(longest, sqrtf(x * x + y * y + z * z));
    }
    return MIN(MAX_SPLIT, (int)ceilf(longest / 2));
}
#endif

int kg_gl_mesh(const float *vertices, int vertexCount, const int *sizes, int attributes, const int *indices,
               int indexCount) {
#if TARGET_OS_SIMULATOR
    // Nur unbewegte Netze (Ort, Normale, UV = 8 Werte): Knochengewichte lassen sich nicht mitteln.
    int split = attributes == 3 && indexCount % 3 == 0 && indexCount <= 36
        ? splitFor(vertices, indices, indexCount) : 1;
    if (split > 1) {
        const int stride = 8, corners = (split + 1) * (split + 2) / 2, triangles = indexCount / 3;
        NSMutableData *v = [NSMutableData dataWithLength:triangles * corners * stride * sizeof(float)];
        NSMutableData *i = [NSMutableData dataWithLength:triangles * split * split * 3 * sizeof(int)];
        float *out = v.mutableBytes;
        int *index = i.mutableBytes;
        int vertex = 0, n = 0;
        for (int t = 0; t < triangles; t++) {
            const float *a = vertices + indices[t * 3] * stride;
            const float *b = vertices + indices[t * 3 + 1] * stride;
            const float *c = vertices + indices[t * 3 + 2] * stride;
            int rows[MAX_SPLIT + 1];
            for (int r = 0; r <= split; r++) {
                rows[r] = vertex;
                for (int k = 0; k <= r; k++, vertex++) {
                    for (int e = 0; e < stride; e++) {
                        *out++ = a[e] + (b[e] - a[e]) * (r - k) / split + (c[e] - a[e]) * k / split;
                    }
                }
            }
            for (int r = 0; r < split; r++) {
                for (int k = 0; k <= r; k++) {
                    index[n++] = rows[r] + k;
                    index[n++] = rows[r + 1] + k;
                    index[n++] = rows[r + 1] + k + 1;
                    if (k < r) {
                        index[n++] = rows[r] + k;
                        index[n++] = rows[r + 1] + k + 1;
                        index[n++] = rows[r] + k + 1;
                    }
                }
            }
        }
        int mesh = upload(v.bytes, vertex * stride, sizes, attributes, i.bytes, n);
        if (mesh < MESHES) {
            splitCount[mesh] = n;
        }
        return mesh;
    }
#endif
    int mesh = upload(vertices, vertexCount, sizes, attributes, indices, indexCount);
#if TARGET_OS_SIMULATOR
    if (mesh < MESHES) {
        splitCount[mesh] = 0;
    }
#endif
    return mesh;
}

void kg_gl_draw_mesh(int mesh, int mode, int count) {
#if TARGET_OS_SIMULATOR
    if (mode == GL_TRIANGLES && mesh < MESHES && splitCount[mesh]) {
        count = splitCount[mesh];
    }
#endif
    glBindVertexArray(mesh);
    glDrawElements(mode, count, GL_UNSIGNED_INT, 0);
}

void kg_gl_delete_mesh(int mesh) {
    GLint vertices = 0, indices = 0;
    glBindVertexArray(mesh);
    glGetVertexAttribiv(0, GL_VERTEX_ATTRIB_ARRAY_BUFFER_BINDING, &vertices);
    glGetIntegerv(GL_ELEMENT_ARRAY_BUFFER_BINDING, &indices);
    glBindVertexArray(0);
    GLuint names[2] = {(GLuint)vertices, (GLuint)indices};
    glDeleteBuffers(2, names);
    GLuint array = mesh;
    glDeleteVertexArrays(1, &array);
}

// format: 0 = RGBA8, 1 = RGBA16F, 2 = DEPTH24
int kg_gl_texture(int width, int height, int format, const void *pixels, int repeat, int smooth) {
    GLuint texture;
    glGenTextures(1, &texture);
    glBindTexture(GL_TEXTURE_2D, texture);
    GLint internal = format == 1 ? GL_RGBA16F : format == 2 ? GL_DEPTH_COMPONENT24 : GL_RGBA8;
    GLenum layout = format == 2 ? GL_DEPTH_COMPONENT : GL_RGBA;
    GLenum type = format == 1 ? GL_HALF_FLOAT : format == 2 ? GL_UNSIGNED_INT : GL_UNSIGNED_BYTE;
    glTexImage2D(GL_TEXTURE_2D, 0, internal, width, height, 0, layout, type, pixels);
    int mipmaps = smooth && pixels;
    GLint filter = smooth ? GL_LINEAR : GL_NEAREST;
    GLint wrap = repeat ? GL_REPEAT : GL_CLAMP_TO_EDGE;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, mipmaps ? GL_LINEAR_MIPMAP_LINEAR : filter);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap);
    if (mipmaps) {
        glGenerateMipmap(GL_TEXTURE_2D);
    }
    return (int)texture;
}

void kg_gl_bind_texture(int unit, int texture) {
    glActiveTexture(GL_TEXTURE0 + unit);
    glBindTexture(GL_TEXTURE_2D, texture);
}

void kg_gl_delete_texture(int texture) {
    GLuint name = texture;
    glDeleteTextures(1, &name);
}

// Liefert das Ziel oder, wenn es unvollstaendig ist, den negierten Status.
int kg_gl_framebuffer(int color, int depth) {
    GLuint framebuffer;
    glGenFramebuffers(1, &framebuffer);
    glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
    if (color) {
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0);
    } else {
        GLenum none = GL_NONE;
        glDrawBuffers(1, &none);
        glReadBuffer(GL_NONE);
    }
    if (depth) {
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depth, 0);
    }
    GLenum status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
    if (status != GL_FRAMEBUFFER_COMPLETE) {
        glDeleteFramebuffers(1, &framebuffer);
        return -(int)status;
    }
    return (int)framebuffer;
}

void kg_gl_bind_framebuffer(int framebuffer) { glBindFramebuffer(GL_FRAMEBUFFER, framebuffer); }

int kg_gl_current_framebuffer(void) {
    GLint value = 0;
    glGetIntegerv(GL_FRAMEBUFFER_BINDING, &value);
    return value;
}

void kg_gl_delete_framebuffer(int framebuffer) {
    GLuint name = framebuffer;
    glDeleteFramebuffers(1, &name);
}

void kg_gl_viewport(int x, int y, int width, int height) { glViewport(x, y, width, height); }
void kg_gl_current_viewport(int *box) { glGetIntegerv(GL_VIEWPORT, box); }

void kg_gl_clear(int mask, float r, float g, float b, float a) {
    glClearColor(r, g, b, a);
    glClear(mask);
}

void kg_gl_enable(int capability, int enabled) {
    if (enabled) {
        glEnable(capability);
    } else {
        glDisable(capability);
    }
}

void kg_gl_blend_func(int source, int destination) { glBlendFunc(source, destination); }
void kg_gl_depth_mask(int write) { glDepthMask(write ? GL_TRUE : GL_FALSE); }

typedef struct {
    GLint values[10];
    GLboolean enabled[4];
    GLint viewport[4];
    GLfloat clear[4];
    GLint textures[2];
    int used;
} State;

static const GLenum QUERIES[10] = {GL_CURRENT_PROGRAM, GL_VERTEX_ARRAY_BINDING, GL_ARRAY_BUFFER_BINDING,
    GL_FRAMEBUFFER_BINDING, GL_ACTIVE_TEXTURE, GL_BLEND_SRC_RGB, GL_BLEND_DST_RGB, GL_BLEND_SRC_ALPHA,
    GL_BLEND_DST_ALPHA, GL_DEPTH_WRITEMASK};
static const GLenum CAPABILITIES[4] = {GL_DEPTH_TEST, GL_CULL_FACE, GL_BLEND, GL_SCISSOR_TEST};
static State states[4];

// Liefert die Nummer des gemerkten Stands (1 bis 4), 0 wenn alle belegt sind.
int kg_gl_save(void) {
    for (int slot = 0; slot < 4; slot++) {
        State *s = &states[slot];
        if (s->used) {
            continue;
        }
        s->used = 1;
        for (int i = 0; i < 10; i++) {
            glGetIntegerv(QUERIES[i], &s->values[i]);
        }
        for (int i = 0; i < 4; i++) {
            s->enabled[i] = glIsEnabled(CAPABILITIES[i]);
        }
        glGetIntegerv(GL_VIEWPORT, s->viewport);
        glGetFloatv(GL_COLOR_CLEAR_VALUE, s->clear);
        for (int unit = 0; unit < 2; unit++) {
            glActiveTexture(GL_TEXTURE0 + unit);
            glGetIntegerv(GL_TEXTURE_BINDING_2D, &s->textures[unit]);
        }
        glActiveTexture(s->values[4]);
        return slot + 1;
    }
    return 0;
}

void kg_gl_restore(int handle) {
    if (handle < 1 || handle > 4 || !states[handle - 1].used) {
        return;
    }
    State *s = &states[handle - 1];
    s->used = 0;
    glUseProgram(s->values[0]);
    glBindVertexArray(s->values[1]);
    glBindBuffer(GL_ARRAY_BUFFER, s->values[2]);
    glBindFramebuffer(GL_FRAMEBUFFER, s->values[3]);
    for (int unit = 0; unit < 2; unit++) {
        kg_gl_bind_texture(unit, s->textures[unit]);
    }
    glActiveTexture(s->values[4]);
    glBlendFuncSeparate(s->values[5], s->values[6], s->values[7], s->values[8]);
    glDepthMask(s->values[9] != 0);
    for (int i = 0; i < 4; i++) {
        kg_gl_enable(CAPABILITIES[i], s->enabled[i]);
    }
    glViewport(s->viewport[0], s->viewport[1], s->viewport[2], s->viewport[3]);
    glClearColor(s->clear[0], s->clear[1], s->clear[2], s->clear[3]);
}

// PNG/JPEG ueber UIKit. Ohne pixels nur die Groesse; sonst RGBA ohne Vormultiplikation, erste Zeile oben.
int kg_image_decode(const void *data, int length, int *size, unsigned char *pixels) {
    @autoreleasepool {
        CGImageRef image = [UIImage imageWithData:[NSData dataWithBytes:data length:length]].CGImage;
        if (!image) {
            return 0;
        }
        size_t w = CGImageGetWidth(image), h = CGImageGetHeight(image);
        size[0] = (int)w;
        size[1] = (int)h;
        if (!pixels) {
            return 1;
        }
        memset(pixels, 0, w * h * 4);
        CGColorSpaceRef space = CGColorSpaceCreateDeviceRGB();
        CGContextRef context = CGBitmapContextCreate(pixels, w, h, 8, w * 4, space,
                                                     (uint32_t)kCGImageAlphaPremultipliedLast);
        CGContextDrawImage(context, CGRectMake(0, 0, w, h), image);
        CGContextRelease(context);
        CGColorSpaceRelease(space);
        for (size_t i = 0; i < w * h * 4; i += 4) {
            unsigned a = pixels[i + 3];
            if (a != 0 && a != 255) {
                for (int c = 0; c < 3; c++) {
                    unsigned v = (pixels[i + c] * 255u + a / 2) / a;
                    pixels[i + c] = v > 255 ? 255 : v;
                }
            }
        }
        return 1;
    }
}
