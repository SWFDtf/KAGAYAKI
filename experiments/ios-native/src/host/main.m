// iOS-Huelle: GLKView (OpenGL ES 3) fuer die Buehne, darueber die Zeichenliste der Desktop-Screens (de.swfdtf.ui
// im Native Image) als UIKit-Ansichten in der Safe-Area; Beruehrungen gehen an den ScreenManager zurueck.
// AVAudioPlayer fuer Ton. Startargument "--steps N": N Autoplay-Schritte ohne Hauptmenue.
#import <AVFoundation/AVFoundation.h>
#import <GLKit/GLKit.h>
#import <OpenGLES/ES3/gl.h>
#import <UIKit/UIKit.h>
#include <TargetConditionals.h>
#include "libkg.h"

static const char *VERTEX = "#version 300 es\n"
    "layout(location=0) in vec2 p; layout(location=1) in vec2 t; out vec2 uv;\n"
    "void main() { uv = t; gl_Position = vec4(p, 0.0, 1.0); }\n";
static const char *FRAGMENT = "#version 300 es\n"
    "precision mediump float; in vec2 uv; uniform sampler2D s; uniform float a; out vec4 c;\n"
    "void main() { c = texture(s, uv) * a; }\n";

#pragma mark Ton

@interface Channel : NSObject {
@public
    AVAudioPlayer *player;
    NSMutableArray<NSString *> *queue;
    BOOL loop;
    float volume, gain, gainPerSecond;
}
@end

@implementation Channel
@end

@interface Audio : NSObject
@property(nonatomic, copy) NSString *project;
@property(nonatomic) BOOL background;
@end

@implementation Audio {
    NSMutableDictionary<NSString *, Channel *> *_channels;
    BOOL _paused;
    float _master, _music, _sound, _voice, _ambient;
}

- (instancetype)init {
    self = [super init];
    _channels = [NSMutableDictionary new];
    _master = _music = _sound = _voice = _ambient = 1;
    return self;
}

// Kanallautstaerke mal Blende mal Regler aus den Einstellungen.
- (float)level:(NSString *)name channel:(Channel *)channel {
    float kind = [name isEqualToString:@"music"] ? _music : [name isEqualToString:@"voice"] ? _voice
        : [name isEqualToString:@"ambient"] ? _ambient : _sound;
    return channel->volume * channel->gain * _master * kind;
}

- (Channel *)channel:(NSString *)name {
    Channel *channel = _channels[name];
    if (!channel) {
        channel = [Channel new];
        channel->queue = [NSMutableArray new];
        channel->volume = channel->gain = 1;
        _channels[name] = channel;
    }
    return channel;
}

// Ein Befehl aus kg_audio: reset | play ch pfad loop fadein vol | queue ch pfad | stop ch fadeout
- (void)command:(NSArray<NSString *> *)f {
    if ([f[0] isEqualToString:@"reset"]) {
        for (Channel *channel in _channels.allValues) {
            [channel->player stop];
        }
        [_channels removeAllObjects];
    } else if ([f[0] isEqualToString:@"mix"] && f.count == 6) {
        _master = f[1].floatValue;
        _music = f[2].floatValue;
        _sound = f[3].floatValue;
        _voice = f[4].floatValue;
        _ambient = f[5].floatValue;
        for (NSString *name in _channels) {
            _channels[name]->player.volume = [self level:name channel:_channels[name]];
        }
    } else if ([f[0] isEqualToString:@"play"] && f.count == 6) {
        Channel *channel = [self channel:f[1]];
        [channel->queue removeAllObjects];
        float fade = f[4].floatValue;
        channel->loop = f[3].intValue != 0;
        channel->volume = MAX(0, MIN(1, f[5].floatValue));
        channel->gain = fade > 0 ? 0 : 1;
        channel->gainPerSecond = fade > 0 ? 1 / fade : 0;
        [self start:f[1] channel:channel path:f[2]];
    } else if ([f[0] isEqualToString:@"queue"] && f.count == 3) {
        [[self channel:f[1]]->queue addObject:f[2]];
    } else if ([f[0] isEqualToString:@"stop"] && f.count == 3) {
        Channel *channel = _channels[f[1]];
        if (!channel) {
            return;
        }
        [channel->queue removeAllObjects];
        float fade = f[2].floatValue;
        if (fade > 0 && channel->player) {
            channel->gainPerSecond = -1 / fade;
        } else {
            [self release:channel];
        }
        NSLog(@"KG AUDIO stop %@ fade=%.1f", f[1], fade);
    }
}

- (void)start:(NSString *)name channel:(Channel *)channel path:(NSString *)path {
    [self release:channel];
    NSError *error = nil;
    NSURL *url = [NSURL fileURLWithPath:[self.project stringByAppendingPathComponent:path]];
    AVAudioPlayer *player = [[AVAudioPlayer alloc] initWithContentsOfURL:url error:&error];
    if (!player) {
        // Fehlende Datei oder ein Format, das AVAudioPlayer nicht liest.
        NSLog(@"KG AUDIO FEHLER %@: %@", path, error.localizedDescription);
        return;
    }
    player.numberOfLoops = channel->loop ? -1 : 0;
    player.volume = [self level:name channel:channel];
    if (!_paused) {
        [player play];
    }
    channel->player = player;
    NSLog(@"KG AUDIO %@ %@ loop=%d playing=%d", name, path, channel->loop, player.playing);
}

- (void)release:(Channel *)channel {
    [channel->player stop];
    channel->player = nil;
}

- (void)update:(double)dt {
    if (_paused) {
        return;
    }
    for (NSString *name in _channels) {
        Channel *channel = _channels[name];
        if (channel->player && channel->gainPerSecond != 0) {
            channel->gain = MAX(0, MIN(1, channel->gain + channel->gainPerSecond * (float)dt));
            channel->player.volume = [self level:name channel:channel];
            if (channel->gain == 0) {
                [self release:channel];
            } else if (channel->gain == 1) {
                channel->gainPerSecond = 0;
            }
        }
        if (!channel->player.playing && channel->queue.count) {
            NSString *next = channel->queue.firstObject;
            [channel->queue removeObjectAtIndex:0];
            channel->loop = NO;
            channel->gain = 1;
            channel->gainPerSecond = 0;
            [self start:name channel:channel path:next];
        }
    }
}

- (void)setBackground:(BOOL)background {
    _background = background;
    [self apply];
}

// Im Hintergrund steht der Ton.
- (void)apply {
    BOOL paused = _background;
    if (paused == _paused) {
        return;
    }
    _paused = paused;
    if (!paused) {
        [AVAudioSession.sharedInstance setActive:YES error:nil];
    }
    for (NSString *name in _channels) {
        Channel *channel = _channels[name];
        if (!channel->player) {
            continue;
        }
        if (!paused) {
            [channel->player play];
        } else if (channel->player.playing) {
            [channel->player pause];
        } else if (channel->player.currentTime == 0) {
            // Zu Ende gespielt: nicht wieder anstossen. Unterbrochene Spieler stehen mitten im Stueck.
            [self release:channel];
            continue;
        }
        NSLog(@"KG AUDIO %@ %@ playing=%d", paused ? @"pause" : @"weiter", name, channel->player.playing);
    }
}

@end

#pragma mark Oberflaeche

// Die Buehne mit der Zeichenliste; die Ansichten darin sind nur Darstellung und Bedienungshilfe. Die Finger nimmt
// die Wurzelansicht an, auch auf den schwarzen Balken (dort liegen die Daumen).
@interface Stage : UIView
@end

@implementation Stage
- (UIView *)hitTest:(CGPoint)point withEvent:(UIEvent *)event {
    return nil;
}
@end

@interface TouchView : GLKView
@property(nonatomic, copy) void (^touches)(int phase, NSSet<UITouch *> *touches);
@end

@implementation TouchView
- (void)touchesBegan:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    self.touches(0, touches);
}

- (void)touchesMoved:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    self.touches(1, touches);
}

- (void)touchesEnded:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    self.touches(2, touches);
}

- (void)touchesCancelled:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    self.touches(3, touches);
}
@end

// Ein Finger auf der 3D-Buehne (TouchRouter der Android-App).
@interface Finger : NSObject {
@public
    int number;
    CGPoint start;
    BOOL moved;
}
@end

@implementation Finger
@end

static UIColor *color(NSString *hex, float alpha) {
    if (hex.length < 7) {
        return UIColor.clearColor;
    }
    unsigned long long value = 0;
    [[NSScanner scannerWithString:[hex substringFromIndex:1]] scanHexLongLong:&value];
    if (hex.length == 7) {
        value = value << 8 | 0xFF;
    }
    return [UIColor colorWithRed:(value >> 24 & 0xFF) / 255.0 green:(value >> 16 & 0xFF) / 255.0
                            blue:(value >> 8 & 0xFF) / 255.0 alpha:(value & 0xFF) / 255.0 * alpha];
}

#pragma mark Spiel

@interface GameController : GLKViewController
@property(nonatomic) BOOL restore;
@property(nonatomic, readonly) BOOL resumable;
- (void)setInBackground:(BOOL)background;
@end

@implementation GameController {
    graal_isolatethread_t *_thread;
    GLuint _program;
    GLint _alpha;
    NSMutableDictionary<NSString *, NSNumber *> *_textures;
    NSString *_project;
    Audio *_audio;
    Stage *_stage;
    UIView *_canvas;
    UIButton *_menuButton;
    NSString *_shownUi;
    NSString *_logged;
    NSMutableArray<NSArray<NSString *> *> *_fields;
    CGPoint _down, _last;
    BOOL _dragging, _pressed;
    float _stageWidth, _stageHeight;
    UITouch *_mouse;
    NSMapTable<UITouch *, Finger *> *_fingers;
    int _fingerCount;
    float _stick[4];
    BOOL _hasStick, _stageMenuKey, _stageDrawn;
    GLuint _white;
    CFTimeInterval _perfStart, _perfWork;
    int _perfFrames;
    size_t _size;
    char *_view;
    char _buffer[65536];
}

// GLKViewController braucht eine GLKView als Wurzelansicht.
- (void)loadView {
    TouchView *view = [[TouchView alloc] initWithFrame:CGRectZero];
    view.multipleTouchEnabled = YES;
    __weak GameController *weak = self;
    view.touches = ^(int phase, NSSet<UITouch *> *touches) { [weak touches:touches phase:phase]; };
    self.view = view;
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
    _stageWidth = 1920;
    _stageHeight = 1080;
    _size = 65536;
    _view = calloc(1, _size);
    _fields = [NSMutableArray new];
    _textures = [NSMutableDictionary new];
    _fingers = [NSMapTable strongToStrongObjectsMapTable];
    [self setUpGl];
    const unsigned char white[] = {255, 255, 255, 255};
    glGenTextures(1, &_white);
    glBindTexture(GL_TEXTURE_2D, _white);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, white);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
    [self setUpAudioSession];
    [self setUpUi];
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
    NSLog(@"KG %s, Shader %s", glGetString(GL_VERSION), ok ? "ok" : "FEHLER");
    _alpha = glGetUniformLocation(_program, "a");
}

- (void)setUpAudioSession {
    _audio = [Audio new];
    NSString *category = [[NSBundle.mainBundle objectForInfoDictionaryKey:@"KGAudioSession"]
        isEqual:@"ambient"] ? AVAudioSessionCategoryAmbient : AVAudioSessionCategoryPlayback;
    [AVAudioSession.sharedInstance setCategory:category error:nil];
    [AVAudioSession.sharedInstance setActive:YES error:nil];
    [NSNotificationCenter.defaultCenter addObserver:self selector:@selector(interrupted:)
        name:AVAudioSessionInterruptionNotification object:nil];
}

- (void)interrupted:(NSNotification *)note {
    BOOL began = [note.userInfo[AVAudioSessionInterruptionTypeKey] unsignedIntegerValue]
        == AVAudioSessionInterruptionTypeBegan;
    dispatch_async(dispatch_get_main_queue(), ^{ self->_audio.background = began; });
}

- (void)setInBackground:(BOOL)background {
    _audio.background = background;
    if (background && _thread) {
        [self releaseFingers];
        [self logStage:@"PAUSED"];
        // Stand fuer das Protokoll (Vergleich nach dem Laden), Meta-Daten und Platz "resume" sichern.
        kg_state(_thread, _buffer, sizeof _buffer);
        for (NSString *line in [@(_buffer) componentsSeparatedByString:@"\n"]) {
            NSLog(@"KG STATE %@", line);
        }
        _resumable = kg_background(_thread) != 0;
    }
    NSLog(@"KG APP %@", background ? @"Hintergrund" : @"aktiv");
}

- (void)setUpUi {
    _stage = [Stage new];
    _stage.clipsToBounds = YES;
    __weak GameController *weak = self;
    [self.view addSubview:_stage];
    _canvas = [UIView new];
    [_stage addSubview:_canvas];
    // Ersatz fuer die Escape-Taste des Desktops: Fenster schliessen bzw. ins Hauptmenue.
    UIButtonConfiguration *configuration = UIButtonConfiguration.grayButtonConfiguration;
    configuration.title = @"Menü";
    _menuButton = [UIButton buttonWithConfiguration:configuration primaryAction:[UIAction
        actionWithHandler:^(UIAction *a) { [weak escape]; }]];
    _menuButton.translatesAutoresizingMaskIntoConstraints = NO;
    _menuButton.accessibilityIdentifier = @"escape";
    [self.view addSubview:_menuButton];
    UILayoutGuide *safe = self.view.safeAreaLayoutGuide;
    [NSLayoutConstraint activateConstraints:@[
        [_menuButton.topAnchor constraintEqualToAnchor:safe.topAnchor constant:4],
        [_menuButton.trailingAnchor constraintEqualToAnchor:safe.trailingAnchor constant:-4]]];
}

// Buehne eingepasst und zentriert in der Safe-Area (in Punkten).
- (CGRect)stageRect {
    CGRect safe = UIEdgeInsetsInsetRect(self.view.bounds, self.view.safeAreaInsets);
    CGFloat scale = MIN(safe.size.width / _stageWidth, safe.size.height / _stageHeight);
    CGSize size = CGSizeMake(_stageWidth * scale, _stageHeight * scale);
    return CGRectMake(CGRectGetMidX(safe) - size.width / 2, CGRectGetMidY(safe) - size.height / 2,
                      size.width, size.height);
}

- (void)viewDidLayoutSubviews {
    [super viewDidLayoutSubviews];
    _stage.frame = [self stageRect];
    _shownUi = nil;
}

// Spielinhalt frisch aus dem Bundle, Spielstaende (saves/) bleiben erhalten.
- (NSString *)installProject {
    NSFileManager *files = NSFileManager.defaultManager;
    NSString *library = NSSearchPathForDirectoriesInDomains(NSLibraryDirectory, NSUserDomainMask, YES)[0];
    NSString *target = [library stringByAppendingPathComponent:@"project"];
    NSString *source = [NSBundle.mainBundle.resourcePath stringByAppendingPathComponent:@"project"];
    [files createDirectoryAtPath:target withIntermediateDirectories:YES attributes:nil error:nil];
    for (NSString *name in [files contentsOfDirectoryAtPath:target error:nil]) {
        if (![name isEqualToString:@"saves"]) {
            [files removeItemAtPath:[target stringByAppendingPathComponent:name] error:nil];
        }
    }
    for (NSString *name in [files contentsOfDirectoryAtPath:source error:nil]) {
        NSError *error = nil;
        if (![files copyItemAtPath:[source stringByAppendingPathComponent:name]
                            toPath:[target stringByAppendingPathComponent:name] error:&error]) {
            NSLog(@"KG Kopieren fehlgeschlagen: %@", error.localizedDescription);
        }
    }
    return target;
}

- (void)startEngine {
    _project = [self installProject];
    _audio.project = _project;
    graal_isolate_t *isolate;
    // Ohne Vorgabe reserviert die Laufzeit mehr Adressraum, als iPadOS einer App gibt (Fehler 801).
    graal_create_isolate_params_t params;
    memset(&params, 0, sizeof params);
    params.version = 1;
    params.reserved_address_space_size = 1UL << 30;
    int code = graal_create_isolate(&params, &isolate, &_thread);
    if (code != 0) {
        NSLog(@"KG graal_create_isolate fehlgeschlagen: %d", code);
        exit(1);
    }
    NSString *blocks = [NSBundle.mainBundle.resourcePath stringByAppendingPathComponent:@"blocks.bin"];
    kg_start(_thread, (char *)_project.fileSystemRepresentation, (char *)blocks.fileSystemRepresentation,
             (char *)NSHomeDirectory().fileSystemRepresentation,
             (char *)NSTemporaryDirectory().fileSystemRepresentation);
    // Ein Autoplay-Lauf (--steps) beginnt immer am Anfang, damit er mit der Referenz vergleichbar bleibt.
    if (self.restore && ![NSProcessInfo.processInfo.arguments containsObject:@"--steps"]) {
        // Das System hat die App im Hintergrund beendet: weiter, wo das Spiel war.
        kg_resume(_thread);
        [self logStage:@"RESUMED"];
    }
    [self refresh:NO];
    NSArray<NSString *> *args = NSProcessInfo.processInfo.arguments;
    NSUInteger at = [args indexOfObject:@"--steps"];
    if (at != NSNotFound && at + 1 < args.count) {
        for (int i = args[at + 1].intValue; i > 0 && ![_logged isEqualToString:@"[ENDED]"]; i--) {
            kg_step(_thread);
            [self refresh:YES];
        }
    }
}

// Ansicht holen (Puffer waechst mit), Protokollzeile schreiben, Ton und Oberflaeche nachziehen.
- (void)refresh:(BOOL)logAlways {
    int length = kg_view(_thread, _view, _size);
    if ((size_t)length >= _size) {
        _size = (size_t)length * 2;
        _view = realloc(_view, _size);
        kg_view(_thread, _view, _size);
    }
    [self playAudio];
    [self updateUi:logAlways];
}

- (void)playAudio {
    kg_audio(_thread, _buffer, sizeof _buffer);
    for (NSString *line in [@(_buffer) componentsSeparatedByString:@"\n"]) {
        if (line.length) {
            [_audio command:[line componentsSeparatedByString:@"\t"]];
        }
    }
}

- (void)updateUi:(BOOL)logAlways {
    NSMutableArray<NSArray<NSString *> *> *items = [NSMutableArray new];
    NSMutableString *key = [NSMutableString new];
    _hasStick = _stageMenuKey = NO;
    for (NSString *line in [@(_view) componentsSeparatedByString:@"\n"]) {
        NSArray<NSString *> *f = [line componentsSeparatedByString:@"\t"];
        NSString *kind = f[0];
        if ([kind isEqualToString:@"V"] && f.count == 3) {
            _stageWidth = f[1].floatValue;
            _stageHeight = f[2].floatValue;
        } else if ([kind isEqualToString:@"L"] && f.count == 2) {
            if (logAlways || ![f[1] isEqualToString:_logged]) {
                _logged = f[1];
                NSLog(@"KG LINE %@", _logged);
            }
        } else if ([kind isEqualToString:@"K"] && f.count == 5) {
            // Nicht Teil der Ansichten: der Stick bewegt sich je Bild und wird mit GL gezeichnet.
            for (int i = 0; i < 4; i++) {
                _stick[i] = f[i + 1].floatValue;
            }
            _hasStick = YES;
        } else if ([kind isEqualToString:@"Q"]) {
            NSLog(@"KG ENDE");
            exit(0);
        } else if (![kind isEqualToString:@"S"] && ![kind isEqualToString:@"G"] && line.length) {
            [key appendFormat:@"%@\n", line];
            [items addObject:f];
        }
    }
    self.preferredFramesPerSecond = _stageDrawn ? 60 : 30;
#if TARGET_OS_SIMULATOR
    // Der Software-Renderer schafft die Buehne in voller Aufloesung nur mit etwa 2 Bildern/s; UIKit bleibt scharf.
    CGFloat density = _stageDrawn ? 1 : self.view.window.screen.scale;
    if (density > 0 && self.view.contentScaleFactor != density) {
        self.view.contentScaleFactor = density;
    }
#endif
    if ([key isEqualToString:_shownUi]) {
        return;
    }
    _shownUi = key;
    [self build:items];
}

// Zeichenliste in Ansichten uebersetzen; C/E oeffnet und schliesst einen Ausschnitt.
- (void)build:(NSArray<NSArray<NSString *> *> *)items {
    CGRect stage = [self stageRect];
    _stage.frame = stage;
    _canvas.frame = _stage.bounds;
    for (UIView *view in _canvas.subviews) {
        [view removeFromSuperview];
    }
    [_fields removeAllObjects];
    CGFloat scale = stage.size.width / _stageWidth;
    UIView *parent = _canvas;
    BOOL mainMenu = NO;
    for (NSArray<NSString *> *f in items) {
        NSString *kind = f[0];
        if ([kind isEqualToString:@"E"]) {
            parent = parent.superview ?: _canvas;
            continue;
        }
        if ([kind isEqualToString:@"M"]) {
            mainMenu = YES;
            continue;
        }
        if ([kind isEqualToString:@"W"]) {
            _stageMenuKey = YES;
            continue;
        }
        if ([kind isEqualToString:@"X"]) {
            UILabel *label = [[UILabel alloc] initWithFrame:_canvas.bounds];
            label.numberOfLines = 0;
            label.textColor = UIColor.redColor;
            label.text = f[1];
            NSLog(@"KG FEHLER %@", f[1]);
            [_canvas addSubview:label];
            continue;
        }
        if (f.count < 5) {
            continue;
        }
        CGPoint origin = [parent convertPoint:CGPointMake(f[1].floatValue * scale, f[2].floatValue * scale)
                                     fromView:_canvas];
        CGRect frame = CGRectMake(origin.x, origin.y, f[3].floatValue * scale, f[4].floatValue * scale);
        UIView *view = nil;
        if ([kind isEqualToString:@"C"]) {
            view = [[UIView alloc] initWithFrame:frame];
            view.clipsToBounds = YES;
            [parent addSubview:view];
            parent = view;
            continue;
        } else if ([kind isEqualToString:@"R"] && f.count == 10) {
            float alpha = f[9].floatValue;
            view = [[UIView alloc] initWithFrame:frame];
            view.layer.cornerRadius = f[5].floatValue * scale;
            view.backgroundColor = color(f[6], alpha);
            view.layer.borderColor = color(f[7], alpha).CGColor;
            view.layer.borderWidth = f[8].floatValue * scale;
        } else if ([kind isEqualToString:@"T"] && f.count == 10) {
            UILabel *label = [UILabel new];
            label.font = [UIFont systemFontOfSize:f[5].floatValue * scale];
            label.textColor = color(f[6], f[8].floatValue);
            label.text = f[9];
            label.textAlignment = f[7].intValue ? NSTextAlignmentCenter : NSTextAlignmentLeft;
            // Die Systemschrift laeuft etwas anders als die des Desktops: etwas Luft, sonst verkleinern.
            label.numberOfLines = 0;  // sonst misst sizeThatFits immer nur eine Zeile
            CGFloat fit = [label sizeThatFits:CGSizeMake(frame.size.width + 2, CGFLOAT_MAX)].height;
            // Umbrechen nur, wenn jedes Wort in die Breite passt: sonst trennt UIKit mitten im Wort.
            BOOL wordsFit = YES;
            for (NSString *word in [f[9] componentsSeparatedByString:@" "]) {
                wordsFit &= [word sizeWithAttributes:@{NSFontAttributeName: label.font}].width <= frame.size.width + 2;
            }
            label.numberOfLines = wordsFit && fit > label.font.lineHeight * 1.5
                && frame.size.height > label.font.lineHeight * 1.5 ? 0 : 1;
            label.adjustsFontSizeToFitWidth = label.numberOfLines == 1;
            label.minimumScaleFactor = 0.4;
            CGFloat height = label.numberOfLines == 1 ? label.font.lineHeight : fit;
            CGFloat top = f[7].intValue ? CGRectGetMidY(frame) - height / 2 : frame.origin.y;
            label.frame = CGRectMake(frame.origin.x, top, frame.size.width + 2, height);
            view = label;
        } else if ([kind isEqualToString:@"I"] && f.count == 7) {
            UIImageView *image = [[UIImageView alloc] initWithFrame:frame];
            image.image = [UIImage imageWithContentsOfFile:[_project stringByAppendingPathComponent:f[5]]];
            image.contentMode = UIViewContentModeScaleAspectFit;
            image.alpha = f[6].floatValue;
            view = image;
        } else if ([kind isEqualToString:@"J"] && f.count == 7) {
            UIImageView *image = [[UIImageView alloc] initWithFrame:frame];
            image.image = [UIImage imageWithContentsOfFile:[_project stringByAppendingPathComponent:f[5]]];
            image.alpha = f[6].floatValue;
            view = image;
        } else if ([kind isEqualToString:@"D"] && f.count == 8) {
            view = [[UIView alloc] initWithFrame:frame];
            view.backgroundColor = color(f[6], f[7].floatValue);
            view.transform = CGAffineTransformMakeRotation(f[5].floatValue);
        } else if (([kind isEqualToString:@"B"] || [kind isEqualToString:@"F"]) && f.count == 7) {
            view = [[UIView alloc] initWithFrame:frame];
            view.isAccessibilityElement = YES;
            if ([kind isEqualToString:@"B"]) {
                view.accessibilityLabel = f[6];
                view.accessibilityTraits = f[5].intValue ? UIAccessibilityTraitButton
                    : UIAccessibilityTraitButton | UIAccessibilityTraitNotEnabled;
            } else {
                view.accessibilityIdentifier = @"textfield";
                view.accessibilityLabel = @"Textfeld";
                view.accessibilityValue = f[6];
                view.accessibilityTraits = UIAccessibilityTraitButton;
                [_fields addObject:f];
            }
        }
        if (view) {
            [parent addSubview:view];
        }
    }
    // Im Hauptmenue hat "zurueck" kein Ziel; in der 3D-Welt steht ein eigener Knopf.
    _menuButton.hidden = mainMenu || _stageMenuKey;
}

// Punkt der Wurzelansicht in logische Koordinaten, in den schwarzen Balken auch ausserhalb.
- (CGPoint)logical:(CGPoint)point {
    CGRect stage = [self stageRect];
    CGFloat scale = stage.size.width / _stageWidth;
    return CGPointMake((point.x - stage.origin.x) / scale, (point.y - stage.origin.y) / scale);
}

// Je Finger beim Aufsetzen: Buehne (mehrere gleichzeitig) oder Maus der Oberflaeche, bis zum Abheben.
- (void)touches:(NSSet<UITouch *> *)touches phase:(int)phase {
    for (UITouch *touch in touches) {
        CGPoint point = [touch locationInView:self.view];
        CGPoint at = [self logical:point];
        if (phase == 0) {
            if (kg_stage_takes(_thread, at.x, at.y)) {
                Finger *finger = [Finger new];
                finger->number = ++_fingerCount;
                finger->start = point;
                [_fingers setObject:finger forKey:touch];
                kg_stage_touch(_thread, finger->number, 0, at.x, at.y);
            } else if (!_mouse) {
                _mouse = touch;
                [self touch:0 at:[touch locationInView:_stage]];
            }
            continue;
        }
        Finger *finger = [_fingers objectForKey:touch];
        if (finger) {
            // Wackeln unterhalb der Schwelle ist noch ein Antippen.
            finger->moved |= hypot(point.x - finger->start.x, point.y - finger->start.y) > 10;
            if (!finger->moved) {
                at = [self logical:finger->start];
            }
            if (phase == 3) {
                [self releaseFingers];
            } else if (phase == 2) {
                [_fingers removeObjectForKey:touch];
                kg_stage_touch(_thread, finger->number, 2, at.x, at.y);
            } else if (finger->moved) {
                kg_stage_touch(_thread, finger->number, 1, at.x, at.y);
            }
        } else if (touch == _mouse) {
            if (phase >= 2) {
                _mouse = nil;
            }
            [self touch:phase at:[touch locationInView:_stage]];
        }
    }
}

- (void)releaseFingers {
    [_fingers removeAllObjects];
    kg_stage_release(_thread);
}

- (void)logStage:(NSString *)tag {
    char info[1024];
    if (kg_stage_info(_thread, info, sizeof info) > 0) {
        NSLog(@"KG STAGE %@ %s", tag, info);
    }
}

// Punkt der Buehnenansicht in logische Koordinaten. Gedrueckt wird erst beim Loslassen oder beim waagerechten
// Ziehen (Schieberegler): senkrechtes Wischen blaettert nur und schaltet nie weiter.
- (void)touch:(int)phase at:(CGPoint)point {
    CGFloat scale = _stage.bounds.size.width / _stageWidth;
    float x = point.x / scale, y = point.y / scale;
    float downX = _down.x / scale, downY = _down.y / scale;
    if (phase == 0) {
        _down = _last = point;
        _dragging = _pressed = NO;
        return;
    }
    if (phase == 1) {
        if (!_dragging && hypot(point.x - _down.x, point.y - _down.y) > 10) {
            _dragging = YES;
            if (fabs(point.x - _down.x) > fabs(point.y - _down.y)) {
                _pressed = YES;
                kg_pointer(_thread, 0, downX, downY);
            }
        }
        if (_pressed) {
            kg_pointer(_thread, 1, x, y);
        } else if (_dragging) {
            kg_scroll(_thread, downX, downY, (point.y - _last.y) / scale / 40);
        }
        _last = point;
    } else if (phase == 2 && _pressed) {
        kg_pointer(_thread, 2, x, y);
    } else if (phase == 2 && !_dragging) {
        for (NSUInteger i = 0; i < _fields.count; i++) {
            NSArray<NSString *> *f = _fields[i];
            CGRect field = CGRectMake(f[1].floatValue, f[2].floatValue, f[3].floatValue, f[4].floatValue);
            if (CGRectContainsPoint(field, CGPointMake(x, y))) {
                [self askText:(int)i value:f[6] maxLength:f[5].intValue];
                return;
            }
        }
        kg_pointer(_thread, 0, x, y);
        kg_pointer(_thread, 2, x, y);
    } else if (phase == 3 && _pressed) {
        kg_pointer(_thread, 3, x, y);
    }
    [self refresh:NO];
}

- (void)escape {
    kg_escape(_thread);
    [self refresh:NO];
}

- (void)askText:(int)index value:(NSString *)value maxLength:(int)maxLength {
    if (self.presentedViewController) {
        return;
    }
    UIAlertController *alert = [UIAlertController alertControllerWithTitle:nil message:nil
        preferredStyle:UIAlertControllerStyleAlert];
    [alert addTextFieldWithConfigurationHandler:^(UITextField *field) {
        field.text = value;
        field.clearButtonMode = UITextFieldViewModeAlways;
    }];
    __weak UIAlertController *weakAlert = alert;
    [alert addAction:[UIAlertAction actionWithTitle:@"Abbrechen" style:UIAlertActionStyleCancel handler:nil]];
    [alert addAction:[UIAlertAction actionWithTitle:@"OK" style:UIAlertActionStyleDefault handler:^(UIAlertAction *a) {
        NSString *text = weakAlert.textFields[0].text;
        if (maxLength > 0 && text.length > (NSUInteger)maxLength) {
            // Nicht mitten in einem Zeichen (Emoji) abschneiden.
            text = [text substringToIndex:[text rangeOfComposedCharacterSequenceAtIndex:maxLength].location];
        }
        kg_text(self->_thread, index, (char *)text.UTF8String);
        [self refresh:NO];
    }]];
    [self presentViewController:alert animated:YES completion:nil];
}

- (void)update {
    // Zeit im Hintergrund zaehlt nicht.
    double dt = MIN(self.timeSinceLastUpdate, 0.1);
    CFTimeInterval start = CACurrentMediaTime();
    [_audio update:dt];
    kg_tick(_thread, dt);
    [self refresh:NO];
    _perfWork += CACurrentMediaTime() - start;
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
            NSLog(@"KG Bild fehlt: %@", asset);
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
    CGRect stage = [self stageRect];
    float pixels = view.contentScaleFactor;
    float scale = stage.size.width * pixels / _stageWidth;
    float left = stage.origin.x * pixels, top = stage.origin.y * pixels;
    float x0 = (left + x * scale) / width * 2 - 1, x1 = (left + (x + w) * scale) / width * 2 - 1;
    float y0 = 1 - (top + y * scale) / height * 2, y1 = 1 - (top + (y + h) * scale) / height * 2;
    const float quad[] = {x0, y0, 0, 0, x0, y1, 0, 1, x1, y0, 1, 0, x1, y1, 1, 1};
    glBindTexture(GL_TEXTURE_2D, texture);
    glUniform1f(_alpha, alpha);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 16, quad);
    glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 16, quad + 2);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
}

// Alle fuenf Sekunden auf der Buehne: Bildrate, Rechenzeit je Bild, Aufloesungsstufe, Figur und Kamera.
- (void)measure:(CFTimeInterval)start {
    CFTimeInterval now = CACurrentMediaTime();
    _perfWork += now - start;
    _perfFrames++;
    if (_perfStart == 0 || now - _perfStart > 6) {
        _perfStart = now;
        _perfWork = 0;
        _perfFrames = 0;
    } else if (now - _perfStart >= 5) {
        if (_stageDrawn) {
            [self logStage:[NSString stringWithFormat:@"PERF fps=%.1f cpu=%.1fms", _perfFrames / (now - _perfStart),
                            _perfWork * 1000 / _perfFrames]];
        }
        _perfStart = now;
        _perfWork = 0;
        _perfFrames = 0;
    }
}

// Die 3D-Buehne zeichnet die Engine selbst, eingepasst wie die 2D-Ebenen, die danach darueber liegen.
- (void)drawStage:(GLKView *)view {
    CGRect stage = [self stageRect];
    CGFloat pixels = view.contentScaleFactor;
    glViewport(stage.origin.x * pixels, view.drawableHeight - (stage.origin.y + stage.size.height) * pixels,
               stage.size.width * pixels, stage.size.height * pixels);
    _stageDrawn = kg_draw_stage(_thread) != 0;
    glViewport(0, 0, (GLsizei)view.drawableWidth, (GLsizei)view.drawableHeight);
    glBindVertexArray(0);
    glActiveTexture(GL_TEXTURE0);
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_CULL_FACE);
}

- (void)glkView:(GLKView *)view drawInRect:(CGRect)rect {
    CFTimeInterval start = CACurrentMediaTime();
    glDisable(GL_SCISSOR_TEST);
    glClearColor(0, 0, 0, 1);
    glClear(GL_COLOR_BUFFER_BIT);
    [self drawStage:view];
    glUseProgram(_program);
    glEnable(GL_BLEND);
    glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
    glBindBuffer(GL_ARRAY_BUFFER, 0);
    glEnableVertexAttribArray(0);
    glEnableVertexAttribArray(1);
    for (NSString *line in [@(_view) componentsSeparatedByString:@"\n"]) {
        NSArray<NSString *> *f = [line componentsSeparatedByString:@"\t"];
        if ([f[0] isEqualToString:@"G"] && f.count == 2) {
            [self draw:[self texture:f[1]] x:0 y:0 w:_stageWidth h:_stageHeight alpha:1];
        } else if ([f[0] isEqualToString:@"S"] && f.count == 7) {
            [self draw:[self texture:f[1]] x:f[2].floatValue y:f[3].floatValue w:f[4].floatValue
                     h:f[5].floatValue alpha:f[6].floatValue];
        }
    }
    if (_hasStick) {
        [self draw:_white x:_stick[0] - 48 y:_stick[1] - 48 w:96 h:96 alpha:0.25f];
        [self draw:_white x:_stick[2] - 20 y:_stick[3] - 20 w:40 h:40 alpha:0.6f];
    }
    [self measure:start];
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
    GameController *game = [GameController new];
    // iOS verwirft diesen Stand, wenn der Nutzer die App selbst wegwischt.
    game.restore = session.stateRestorationActivity != nil;
    self.window.rootViewController = game;
    [self.window makeKeyAndVisible];
}

- (NSUserActivity *)stateRestorationActivityForScene:(UIScene *)scene {
    return ((GameController *)self.window.rootViewController).resumable
        ? [[NSUserActivity alloc] initWithActivityType:@"kagayaki.resume"] : nil;
}

- (void)sceneWillResignActive:(UIScene *)scene {
    [(GameController *)self.window.rootViewController setInBackground:YES];
}

- (void)sceneDidBecomeActive:(UIScene *)scene {
    [(GameController *)self.window.rootViewController setInBackground:NO];
}
@end

@interface AppDelegate : UIResponder <UIApplicationDelegate>
@end

@implementation AppDelegate
@end

int main(int argc, char *argv[]) {
    @autoreleasepool {
        return UIApplicationMain(argc, argv, nil, NSStringFromClass(AppDelegate.class));
    }
}
