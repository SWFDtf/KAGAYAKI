// iOS-Huelle: GLKView (OpenGL ES 3) fuer die Buehne, UIKit-Overlays in der Safe-Area fuer Text, Menue,
// Eingabe und Pause, AVAudioPlayer fuer Ton, Engine als statisch gelinktes Native Image.
// Startargument "--steps N": N Autoplay-Schritte ohne Tippen.
#import <AVFoundation/AVFoundation.h>
#import <GLKit/GLKit.h>
#import <OpenGLES/ES3/gl.h>
#import <UIKit/UIKit.h>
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
@property(nonatomic) BOOL menu;
@end

@implementation Audio {
    NSMutableDictionary<NSString *, Channel *> *_channels;
    BOOL _paused;
}

- (instancetype)init {
    self = [super init];
    _channels = [NSMutableDictionary new];
    return self;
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
    player.volume = channel->volume * channel->gain;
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
            channel->player.volume = channel->volume * channel->gain;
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

- (void)setMenu:(BOOL)menu {
    _menu = menu;
    [self apply];
}

// Ton laeuft nur, wenn weder Hintergrund noch Pausenmenue ihn anhalten.
- (void)apply {
    BOOL paused = _background || _menu;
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

#pragma mark Spiel

@interface GameController : GLKViewController <UIGestureRecognizerDelegate>
- (void)setInBackground:(BOOL)background;
@end

@implementation GameController {
    graal_isolatethread_t *_thread;
    GLuint _program;
    GLint _alpha;
    NSMutableDictionary<NSString *, NSNumber *> *_textures;
    NSString *_project;
    Audio *_audio;
    UIButton *_pauseButton;
    UIStackView *_choices;
    UIView *_box;
    UILabel *_speaker;
    UILabel *_text;
    UILabel *_message;
    NSString *_shownUi;
    NSArray<NSString *> *_input;
    BOOL _menuOpen;
    float _stageWidth, _stageHeight;
    char _view[65536];
    char _buffer[65536];
}

// GLKViewController braucht eine GLKView als Wurzelansicht.
- (void)loadView {
    self.view = [[GLKView alloc] initWithFrame:CGRectZero];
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
    _textures = [NSMutableDictionary new];
    [self setUpGl];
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
    NSLog(@"KG APP %@", background ? @"Hintergrund" : @"aktiv");
}

- (UILabel *)label:(UIFontTextStyle)style color:(UIColor *)color in:(UIView *)parent {
    UILabel *label = [UILabel new];
    label.font = [UIFont preferredFontForTextStyle:style];
    label.textColor = color;
    label.numberOfLines = 0;
    label.translatesAutoresizingMaskIntoConstraints = NO;
    [parent addSubview:label];
    return label;
}

- (UIButton *)button:(NSString *)title action:(void (^)(void))action {
    UIButtonConfiguration *configuration = UIButtonConfiguration.filledButtonConfiguration;
    configuration.baseBackgroundColor = [UIColor colorWithWhite:0.15 alpha:0.9];
    configuration.title = title;
    return [UIButton buttonWithConfiguration:configuration
                               primaryAction:[UIAction actionWithHandler:^(UIAction *a) { action(); }]];
}

- (void)setUpUi {
    UITapGestureRecognizer *tap = [[UITapGestureRecognizer alloc] initWithTarget:self action:@selector(tap)];
    tap.delegate = self;
    [self.view addGestureRecognizer:tap];
    UILayoutGuide *safe = self.view.safeAreaLayoutGuide;
    _box = [UIView new];
    _box.backgroundColor = [UIColor colorWithWhite:0 alpha:0.8];
    _box.userInteractionEnabled = NO;
    _box.translatesAutoresizingMaskIntoConstraints = NO;
    [self.view addSubview:_box];
    _speaker = [self label:UIFontTextStyleHeadline color:UIColor.yellowColor in:_box];
    _speaker.accessibilityIdentifier = @"speaker";
    _text = [self label:UIFontTextStyleBody color:UIColor.whiteColor in:_box];
    _text.accessibilityIdentifier = @"text";
    _message = [self label:UIFontTextStyleSubheadline color:UIColor.greenColor in:self.view];
    _message.accessibilityIdentifier = @"message";

    __weak GameController *weak = self;
    _pauseButton = [self button:@"Pause" action:^{ [weak togglePause]; }];
    _pauseButton.translatesAutoresizingMaskIntoConstraints = NO;
    [self.view addSubview:_pauseButton];

    UIScrollView *scroll = [UIScrollView new];
    scroll.translatesAutoresizingMaskIntoConstraints = NO;
    [self.view addSubview:scroll];
    _choices = [UIStackView new];
    _choices.axis = UILayoutConstraintAxisVertical;
    _choices.spacing = 6;
    _choices.translatesAutoresizingMaskIntoConstraints = NO;
    [scroll addSubview:_choices];

    // So hoch wie die Optionen, aber nie ueber die freie Flaeche hinaus (dann wird gescrollt).
    NSLayoutConstraint *fit = [scroll.heightAnchor constraintEqualToAnchor:_choices.heightAnchor];
    fit.priority = UILayoutPriorityDefaultHigh;
    [NSLayoutConstraint activateConstraints:@[
        [_box.leadingAnchor constraintEqualToAnchor:safe.leadingAnchor constant:8],
        [_box.trailingAnchor constraintEqualToAnchor:safe.trailingAnchor constant:-8],
        [_box.bottomAnchor constraintEqualToAnchor:safe.bottomAnchor constant:-4],
        [_speaker.leadingAnchor constraintEqualToAnchor:_box.leadingAnchor constant:12],
        [_speaker.trailingAnchor constraintEqualToAnchor:_box.trailingAnchor constant:-12],
        [_speaker.topAnchor constraintEqualToAnchor:_box.topAnchor constant:6],
        [_text.leadingAnchor constraintEqualToAnchor:_speaker.leadingAnchor],
        [_text.trailingAnchor constraintEqualToAnchor:_speaker.trailingAnchor],
        [_text.topAnchor constraintEqualToAnchor:_speaker.bottomAnchor constant:2],
        [_text.bottomAnchor constraintEqualToAnchor:_box.bottomAnchor constant:-8],
        [_pauseButton.topAnchor constraintEqualToAnchor:safe.topAnchor constant:4],
        [_pauseButton.trailingAnchor constraintEqualToAnchor:safe.trailingAnchor constant:-4],
        [_message.topAnchor constraintEqualToAnchor:safe.topAnchor constant:8],
        [_message.leadingAnchor constraintEqualToAnchor:safe.leadingAnchor constant:8],
        [_message.trailingAnchor constraintLessThanOrEqualToAnchor:_pauseButton.leadingAnchor constant:-8],
        [scroll.topAnchor constraintGreaterThanOrEqualToAnchor:_pauseButton.bottomAnchor constant:4],
        [scroll.bottomAnchor constraintLessThanOrEqualToAnchor:_box.topAnchor constant:-4],
        [scroll.bottomAnchor constraintLessThanOrEqualToAnchor:safe.bottomAnchor],
        [scroll.centerXAnchor constraintEqualToAnchor:safe.centerXAnchor],
        [scroll.widthAnchor constraintEqualToAnchor:safe.widthAnchor multiplier:0.75],
        [_choices.topAnchor constraintEqualToAnchor:scroll.contentLayoutGuide.topAnchor],
        [_choices.bottomAnchor constraintEqualToAnchor:scroll.contentLayoutGuide.bottomAnchor],
        [_choices.leadingAnchor constraintEqualToAnchor:scroll.contentLayoutGuide.leadingAnchor],
        [_choices.trailingAnchor constraintEqualToAnchor:scroll.contentLayoutGuide.trailingAnchor],
        [_choices.widthAnchor constraintEqualToAnchor:scroll.frameLayoutGuide.widthAnchor],
        fit]];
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
    int code = graal_create_isolate(NULL, &isolate, &_thread);
    if (code != 0) {
        NSLog(@"KG graal_create_isolate fehlgeschlagen: %d", code);
        exit(1);
    }
    NSString *blocks = [NSBundle.mainBundle.resourcePath stringByAppendingPathComponent:@"blocks.bin"];
    kg_start(_thread, (char *)_project.fileSystemRepresentation, (char *)blocks.fileSystemRepresentation,
             (char *)NSHomeDirectory().fileSystemRepresentation,
             (char *)NSTemporaryDirectory().fileSystemRepresentation);
    [self refresh];
    NSArray<NSString *> *args = NSProcessInfo.processInfo.arguments;
    NSUInteger at = [args indexOfObject:@"--steps"];
    if (at != NSNotFound && at + 1 < args.count) {
        for (int i = args[at + 1].intValue; i > 0 && !strstr(_view, "E\t1"); i--) {
            kg_step(_thread, 0);
            [self refresh];
        }
    }
}

// Ansicht holen, neue Protokollzeilen schreiben, Ton und Oberflaeche nachziehen.
- (void)refresh {
    kg_view(_thread, _view, sizeof _view);
    [self playAudio];
    [self updateUi];
}

- (void)playAudio {
    kg_audio(_thread, _buffer, sizeof _buffer);
    for (NSString *line in [@(_buffer) componentsSeparatedByString:@"\n"]) {
        if (line.length) {
            [_audio command:[line componentsSeparatedByString:@"\t"]];
        }
    }
}

// Baut die Oberflaeche nur neu, wenn sich Text, Menue oder Eingabe geaendert haben.
- (void)updateUi {
    NSString *speaker = @"", *text = @"", *logged = nil;
    NSMutableArray<NSArray<NSString *> *> *options = [NSMutableArray new];
    NSMutableString *key = [NSMutableString stringWithFormat:@"%d", _menuOpen];
    _input = nil;
    for (NSString *line in [@(_view) componentsSeparatedByString:@"\n"]) {
        NSArray<NSString *> *f = [line componentsSeparatedByString:@"\t"];
        if (f.count < 2 || [f[0] isEqualToString:@"S"] || [f[0] isEqualToString:@"B"]) {
            continue;
        }
        [key appendFormat:@"\n%@", line];
        if ([f[0] isEqualToString:@"V"] && f.count == 3) {
            _stageWidth = f[1].floatValue;
            _stageHeight = f[2].floatValue;
        } else if ([f[0] isEqualToString:@"N"]) {
            speaker = f[1];
        } else if ([f[0] isEqualToString:@"T"]) {
            text = f[1];
        } else if ([f[0] isEqualToString:@"O"] && f.count == 4) {
            [options addObject:f];
        } else if ([f[0] isEqualToString:@"I"] && f.count == 4) {
            _input = f;
        } else if ([f[0] isEqualToString:@"L"]) {
            logged = f[1];
        }
    }
    if ([key isEqualToString:_shownUi]) {
        return;
    }
    _shownUi = key;
    NSLog(@"KG LINE %@", logged ?: text);
    for (UIView *view in _choices.arrangedSubviews) {
        [view removeFromSuperview];
    }
    __weak GameController *weak = self;
    if (_menuOpen) {
        NSArray<NSString *> *titles = @[@"Weiter", @"Speichern", @"Laden", @"Neustart"];
        for (NSUInteger i = 0; i < titles.count; i++) {
            [_choices addArrangedSubview:[self button:titles[i] action:^{ [weak pauseEntry:i]; }]];
        }
    } else {
        for (NSArray<NSString *> *option in options) {
            int index = option[1].intValue;
            UIButton *button = [self button:option[3] action:^{ [weak choose:index]; }];
            button.enabled = option[2].intValue != 0;
            [_choices addArrangedSubview:button];
        }
        if (_input) {
            [_choices addArrangedSubview:[self button:@"Text eingeben" action:^{ [weak askText]; }]];
        }
    }
    _speaker.text = speaker;
    _text.text = text;
    _box.hidden = text.length == 0;
}

// Ein Tipp auf einen Knopf darf nicht zusaetzlich die Buehne weiterschalten.
- (BOOL)gestureRecognizer:(UIGestureRecognizer *)recognizer shouldReceiveTouch:(UITouch *)touch {
    for (UIView *view = touch.view; view; view = view.superview) {
        if ([view isKindOfClass:UIControl.class] || view == _choices) {
            return NO;
        }
    }
    return YES;
}

- (void)tap {
    if (_menuOpen) {
        return;
    }
    if (_input) {
        [self askText];
        return;
    }
    _message.text = nil;
    kg_step(_thread, 1);
    [self refresh];
}

- (void)choose:(int)index {
    _message.text = nil;
    kg_choose(_thread, index);
    [self refresh];
}

- (void)askText {
    if (!_input || self.presentedViewController) {
        return;
    }
    int maxLength = _input[1].intValue;
    NSString *value = _input[2];
    UIAlertController *alert = [UIAlertController alertControllerWithTitle:nil message:_input[3]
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
        self->_message.text = nil;
        kg_submit(self->_thread, (char *)text.UTF8String);
        [self refresh];
    }]];
    [self presentViewController:alert animated:YES completion:nil];
}

- (void)togglePause {
    _menuOpen = !_menuOpen;
    _audio.menu = _menuOpen;
    _message.text = nil;
    [self refresh];
}

- (void)logState:(NSString *)tag {
    kg_state(_thread, _buffer, sizeof _buffer);
    for (NSString *line in [@(_buffer) componentsSeparatedByString:@"\n"]) {
        NSLog(@"KG %@ %@", tag, line);
    }
}

- (void)pauseEntry:(NSUInteger)entry {
    if (entry == 1 || entry == 2) {
        (entry == 1 ? kg_save : kg_load)(_thread, _buffer, sizeof _buffer);
        NSString *message = @(_buffer);
        NSLog(@"KG %@", message);
        [self logState:entry == 1 ? @"SAVED" : @"LOADED"];
        // Nach erfolgreichem Laden zurueck ins Spiel.
        if ([message isEqualToString:@"Geladen."]) {
            [self togglePause];
        } else {
            [self refresh];
        }
        _message.text = message;
    } else {
        if (entry == 3) {
            kg_restart(_thread);
        }
        [self togglePause];
    }
}

- (void)update {
    // Zeit im Hintergrund zaehlt nicht.
    double dt = MIN(self.timeSinceLastUpdate, 0.1);
    [_audio update:dt];
    if (_menuOpen) {
        return;
    }
    kg_update(_thread, dt);
    [self refresh];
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
    float scale = MIN(width / _stageWidth, height / _stageHeight);
    float left = (width - _stageWidth * scale) / 2, top = (height - _stageHeight * scale) / 2;
    float x0 = (left + x * scale) / width * 2 - 1, x1 = (left + (x + w) * scale) / width * 2 - 1;
    float y0 = 1 - (top + y * scale) / height * 2, y1 = 1 - (top + (y + h) * scale) / height * 2;
    const float quad[] = {x0, y0, 0, 0, x0, y1, 0, 1, x1, y0, 1, 0, x1, y1, 1, 1};
    glBindTexture(GL_TEXTURE_2D, texture);
    glUniform1f(_alpha, alpha);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 16, quad);
    glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 16, quad + 2);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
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
    for (NSString *line in [@(_view) componentsSeparatedByString:@"\n"]) {
        NSArray<NSString *> *f = [line componentsSeparatedByString:@"\t"];
        if ([f[0] isEqualToString:@"B"] && f.count == 2) {
            [self draw:[self texture:f[1]] x:0 y:0 w:_stageWidth h:_stageHeight alpha:1];
        } else if ([f[0] isEqualToString:@"S"] && f.count == 7) {
            [self draw:[self texture:f[1]] x:f[2].floatValue y:f[3].floatValue w:f[4].floatValue
                     h:f[5].floatValue alpha:f[6].floatValue];
        }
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
