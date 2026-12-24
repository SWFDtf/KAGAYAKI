// Probe-Host: UIKit-Fenster, GLKView mit OpenGL ES 3, Engine als statisch gelinktes Native Image.
// Tippen = weiter (Menue: erste waehlbare Option, Eingabe: Vorgabe). Startargument "--steps N": N Schritte.
#import <GLKit/GLKit.h>
#import <OpenGLES/ES3/gl.h>
#import <UIKit/UIKit.h>
#include "libkg.h"

#define STAGE_W 1920.0
#define STAGE_H 1080.0
#define BOX_W 1840
#define BOX_H 340

static const char *VERTEX = "#version 300 es\n"
    "layout(location=0) in vec2 p; layout(location=1) in vec2 t; out vec2 uv;\n"
    "void main() { uv = t; gl_Position = vec4(p, 0.0, 1.0); }\n";
static const char *FRAGMENT = "#version 300 es\n"
    "precision mediump float; in vec2 uv; uniform sampler2D s; uniform float a; out vec4 c;\n"
    "void main() { c = texture(s, uv) * a; }\n";

@interface GameController : GLKViewController
@end

@implementation GameController {
    graal_isolatethread_t *_thread;
    GLuint _program;
    GLint _alpha;
    NSMutableDictionary<NSString *, NSNumber *> *_textures;
    NSString *_project;
    NSString *_shownText;
    GLuint _textTexture;
    char _view[65536];
}

- (void)viewDidLoad {
    [super viewDidLoad];
    GLKView *view = (GLKView *)self.view;
    view.context = [[EAGLContext alloc] initWithAPI:kEAGLRenderingAPIOpenGLES3];
    if (!view.context || ![EAGLContext setCurrentContext:view.context]) {
        NSLog(@"KG kein GLES-3-Kontext");
        exit(1);
    }
    self.preferredFramesPerSecond = 30;
    [view addGestureRecognizer:[[UITapGestureRecognizer alloc] initWithTarget:self action:@selector(tap)]];
    _textures = [NSMutableDictionary new];
    [self setUpGl];
    [self startEngine];
}

- (void)setUpGl {
    _program = glCreateProgram();
    const char *sources[] = {VERTEX, FRAGMENT};
    const GLenum types[] = {GL_VERTEX_SHADER, GL_FRAGMENT_SHADER};
    for (int i = 0; i < 2; i++) {
        GLuint shader = glCreateShader(types[i]);
        glShaderSource(shader, 1, &sources[i], NULL);
        glCompileShader(shader);
        glAttachShader(_program, shader);
    }
    glLinkProgram(_program);
    GLint ok = 0;
    glGetProgramiv(_program, GL_LINK_STATUS, &ok);
    printf("KG %s, Shader %s\n", glGetString(GL_VERSION), ok ? "ok" : "FEHLER");
    _alpha = glGetUniformLocation(_program, "a");
}

- (void)startEngine {
    NSFileManager *files = NSFileManager.defaultManager;
    NSString *library = NSSearchPathForDirectoriesInDomains(NSLibraryDirectory, NSUserDomainMask, YES)[0];
    _project = [library stringByAppendingPathComponent:@"project"];
    [files removeItemAtPath:_project error:nil];
    NSString *bundle = NSBundle.mainBundle.resourcePath;
    [files copyItemAtPath:[bundle stringByAppendingPathComponent:@"project"] toPath:_project error:nil];
    graal_isolate_t *isolate;
    int code = graal_create_isolate(NULL, &isolate, &_thread);
    if (code != 0) {
        printf("KG graal_create_isolate fehlgeschlagen: %d\n", code);
        exit(1);
    }
    NSString *blocks = [bundle stringByAppendingPathComponent:@"blocks.bin"];
    kg_start(_thread, (char *)_project.fileSystemRepresentation, (char *)blocks.fileSystemRepresentation);
    [self logLine];
    NSArray<NSString *> *args = NSProcessInfo.processInfo.arguments;
    NSUInteger at = [args indexOfObject:@"--steps"];
    if (at != NSNotFound && at + 1 < args.count) {
        for (int i = args[at + 1].intValue; i > 0 && !strstr(_view, "E\t1"); i--) {
            kg_step(_thread, 0);
            [self logLine];
        }
    }
}

- (void)logLine {
    kg_view(_thread, _view, sizeof _view);
    for (NSString *line in [@(_view) componentsSeparatedByString:@"\n"]) {
        if ([line hasPrefix:@"L\t"] || [line hasPrefix:@"T\tjava."]) {
            printf("LINE %s\n", [line substringFromIndex:2].UTF8String);
        }
    }
}

- (void)tap {
    kg_step(_thread, 1);
    [self logLine];
}

- (void)update {
    kg_update(_thread, self.timeSinceLastUpdate);
    kg_view(_thread, _view, sizeof _view);
}

- (GLuint)upload:(CGImageRef)image {
    size_t w = CGImageGetWidth(image), h = CGImageGetHeight(image);
    NSMutableData *pixels = [NSMutableData dataWithLength:w * h * 4];
    CGColorSpaceRef space = CGColorSpaceCreateDeviceRGB();
    CGContextRef context = CGBitmapContextCreate(pixels.mutableBytes, w, h, 8, w * 4, space,
                                                 (uint32_t)kCGImageAlphaPremultipliedLast);
    CGContextDrawImage(context, CGRectMake(0, 0, w, h), image);
    CGContextRelease(context);
    CGColorSpaceRelease(space);
    GLuint texture;
    glGenTextures(1, &texture);
    glBindTexture(GL_TEXTURE_2D, texture);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, (GLsizei)w, (GLsizei)h, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels.bytes);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    return texture;
}

- (GLuint)texture:(NSString *)asset {
    NSNumber *cached = _textures[asset];
    if (!cached) {
        UIImage *image = [UIImage imageWithContentsOfFile:[_project stringByAppendingPathComponent:asset]];
        if (!image) {
            printf("KG Bild fehlt: %s\n", asset.UTF8String);
        }
        cached = @(image ? [self upload:image.CGImage] : 0);
        _textures[asset] = cached;
    }
    return cached.unsignedIntValue;
}

// Rechteck in Buehnenkoordinaten (Ursprung oben links), Buehne eingepasst und zentriert.
- (void)draw:(GLuint)texture x:(float)x y:(float)y w:(float)w h:(float)h alpha:(float)alpha {
    GLKView *view = (GLKView *)self.view;
    float width = view.drawableWidth, height = view.drawableHeight;
    float scale = MIN(width / STAGE_W, height / STAGE_H);
    float left = (width - STAGE_W * scale) / 2, top = (height - STAGE_H * scale) / 2;
    float x0 = (left + x * scale) / width * 2 - 1, x1 = (left + (x + w) * scale) / width * 2 - 1;
    float y0 = 1 - (top + y * scale) / height * 2, y1 = 1 - (top + (y + h) * scale) / height * 2;
    const float quad[] = {x0, y0, 0, 0, x0, y1, 0, 1, x1, y0, 1, 0, x1, y1, 1, 1};
    glBindTexture(GL_TEXTURE_2D, texture);
    glUniform1f(_alpha, alpha);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 16, quad);
    glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 16, quad + 2);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
}

- (GLuint)textBox:(NSString *)text speaker:(NSString *)speaker {
    NSString *key = [NSString stringWithFormat:@"%@\n%@", speaker, text];
    if (![key isEqualToString:_shownText]) {
        _shownText = key;
        UIGraphicsImageRendererFormat *format = [UIGraphicsImageRendererFormat new];
        format.scale = 1;
        UIImage *image = [[[UIGraphicsImageRenderer alloc] initWithSize:CGSizeMake(BOX_W, BOX_H) format:format]
            imageWithActions:^(UIGraphicsImageRendererContext *context) {
                [[UIColor colorWithWhite:0 alpha:0.8] setFill];
                [context fillRect:CGRectMake(0, 0, BOX_W, BOX_H)];
                [speaker drawAtPoint:CGPointMake(32, 20) withAttributes:@{
                    NSFontAttributeName: [UIFont boldSystemFontOfSize:44],
                    NSForegroundColorAttributeName: UIColor.yellowColor}];
                [text drawInRect:CGRectMake(32, 84, BOX_W - 64, BOX_H - 100) withAttributes:@{
                    NSFontAttributeName: [UIFont systemFontOfSize:44],
                    NSForegroundColorAttributeName: UIColor.whiteColor}];
            }];
        glDeleteTextures(1, &_textTexture);
        _textTexture = [self upload:image.CGImage];
    }
    return _textTexture;
}

- (void)glkView:(GLKView *)view drawInRect:(CGRect)rect {
    glClearColor(0, 0, 0, 1);
    glClear(GL_COLOR_BUFFER_BIT);
    glUseProgram(_program);
    glEnable(GL_BLEND);
    glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
    glBindBuffer(GL_ARRAY_BUFFER, 0);
    glEnableVertexAttribArray(0);
    glEnableVertexAttribArray(1);
    NSString *speaker = @"", *text = nil;
    for (NSString *line in [@(_view) componentsSeparatedByString:@"\n"]) {
        NSArray<NSString *> *f = [line componentsSeparatedByString:@"\t"];
        if (f.count < 2) {
            continue;
        }
        if ([f[0] isEqualToString:@"B"]) {
            [self draw:[self texture:f[1]] x:0 y:0 w:STAGE_W h:STAGE_H alpha:1];
        } else if ([f[0] isEqualToString:@"S"] && f.count == 7) {
            [self draw:[self texture:f[1]] x:f[2].floatValue y:f[3].floatValue w:f[4].floatValue
                     h:f[5].floatValue alpha:f[6].floatValue];
        } else if ([f[0] isEqualToString:@"N"]) {
            speaker = f[1];
        } else if ([f[0] isEqualToString:@"T"]) {
            text = f[1];
        }
    }
    if (text) {
        [self draw:[self textBox:text speaker:speaker] x:40 y:STAGE_H - BOX_H - 30 w:BOX_W h:BOX_H alpha:1];
    }
}

- (BOOL)prefersStatusBarHidden {
    return YES;
}

@end

@interface SceneDelegate : UIResponder <UIWindowSceneDelegate>
@property(nonatomic) UIWindow *window;
@end

@implementation SceneDelegate
- (void)scene:(UIScene *)scene willConnectToSession:(UISceneSession *)session
      options:(UISceneConnectionOptions *)options {
    self.window = [[UIWindow alloc] initWithWindowScene:(UIWindowScene *)scene];
    self.window.rootViewController = [GameController new];
    [self.window makeKeyAndVisible];
}
@end

@interface AppDelegate : UIResponder <UIApplicationDelegate>
@end

@implementation AppDelegate
@end

// GLKViewController braucht eine GLKView als Wurzelansicht.
@implementation GameController (View)
- (void)loadView {
    self.view = [[GLKView alloc] initWithFrame:CGRectZero];
}
@end

int main(int argc, char *argv[]) {
    setvbuf(stdout, NULL, _IONBF, 0);
    @autoreleasepool {
        return UIApplicationMain(argc, argv, nil, NSStringFromClass(AppDelegate.class));
    }
}
