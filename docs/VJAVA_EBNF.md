# vJava-Sprachspezifikation: Formale EBNF-Grammatik

Diese Referenz beschreibt die Syntax der `.vjava`-DSL in erweiterter Backus-Naur-Form (EBNF). Sie ist durchsuchbar
und wird durch den Test `VJavaEbnfCoverageTest` gegen den Parser geprüft:

- Jede erlaubte Statement-Klasse `VJavaAst.Statement` (75 Stück) hat eine gleichnamige Regel.
- Jedes Literal, auf das `VJavaParser` per `case` oder Literalmenge verzweigt (234 Stück), erscheint als Terminal in
  der Regel `Keyword`.
- Jedes Referenzbeispiel aus `VJavaDslReferenceGenerator` wird durch `VJavaParser` geparst.

Notation: `=` Definition, `;` Ende, `|` Alternative, `[ … ]` optional, `{ … }` Wiederholung (0 oder mehr), `( … )`
Gruppe, `"…"` Terminal, `(* … *)` Kommentar. Die Blockstruktur ist einrückungssensitiv (`INDENT` / `DEDENT`).

## 1. Lexikalische Grundregeln

```ebnf
(* Lexikalische Grundregeln. Schlüsselwörter sind an Namensposition erlaubt (z. B. Feld "from"). *)
Ident        = letter { letter | digit | "_" } ;
Number       = [ "-" ] digit { digit } [ "." digit { digit } ] ;
String       = '"' { character - '"' } '"' ;
Bool         = "true" | "false" ;
Path         = String ;
Seconds      = Number ;
Tag          = Ident ;
Label        = Ident ;
Channel      = Ident ;
Transition   = Ident ;
Position     = Ident | Number Number ;
Attribute    = ( Keyword | Ident ) [ Expr ] ;
Block        = INDENT Statement { Statement } DEDENT ;

(* Ausdrücke. *)
Expr         = Number | String | Bool | Ident | "$" Ident
             | "(" Expr ")" | Expr BinOp Expr | "not" Expr ;
BinOp        = "+" | "-" | "*" | "/" | "%" | "==" | "!=" | "<" | "<=" | ">" | ">=" | "&&" | "||" ;
```

## 2. Oberste Ebene

```ebnf
Script           = { TopLevel } ;
TopLevel         = Statement | DefineDeclaration | ImageDeclaration | LayeredImageDeclaration
                 | TransformDeclaration | ScreenDeclaration | TranslateDeclaration
                 | LabelDeclaration | IncludeDeclaration ;

(* Deklarationen laut docs/VJAVA_SPEZIFIKATION.md, Kapitel 3. *)
DefineDeclaration       = "define" Ident "=" Expr ;
ImageDeclaration        = "image" Ident "=" Path { Attribute } ;
LayeredImageDeclaration = "layeredimage" Ident ":" Block ;
TransformDeclaration    = "transform" Ident ":" Block ;
ScreenDeclaration       = "screen" Ident ":" Block ;
TranslateDeclaration    = "translate" Ident ":" Block ;
LabelDeclaration        = "label" Label ":" Block ;
IncludeDeclaration      = "include" Path ;
```

## 3. Anweisungen (alle 75 erlaubten Statement-Klassen)

Jede Regel entspricht einem Record aus `VJavaAst.Statement`. Der Name der Regel ist der Name des Records.

```ebnf
Statement = JavaBlockStatement | SceneStatement | ShowStatement | HideStatement | SayStatement
          | JumpStatement | CallStatement | ReturnStatement | PlayStatement | QueueStatement
          | StopStatement | VoiceStatement | NvlStatement | BlockRollbackStatement | InputStatement
          | MenuStatement | IfStatement | SetVarStatement | PauseStatement | WithStatement
          | WindowStatement | MoveStatement | MovePathStatement | RotateStatement | ScaleStatement
          | CollisionMaskStatement | HitboxStatement | OnOverlapStatement | SolidPlatformStatement
          | ParallelStatement | WaitMoveStatement | CameraFollowStatement | TriggerZoneStatement
          | WasdInitStatement | WasdStopStatement | PhysicsInitStatement | PhysicsStopStatement
          | OnCollideStatement | MatchStatement | PatrolStatement | FollowStatement
          | AfterTimerStatement | CameraClampStatement | OnInteractStatement | RepeatStatement
          | WhileStatement | AnimStateStatement | ColliderWallStatement | ShakeLayerStatement
          | KnockbackStatement | ClimbZoneStatement | MovingPlatformStatement | AttractStatement
          | SpawnStatement | DespawnStatement | OnTweenEndStatement | OnEventStatement
          | SpawnCutsceneStatement | RandomStatement | SetBlockStatement | LocalVarStatement
          | TimeScaleStatement | AttachStatement | YSortStatement | PointClickInitStatement
          | SurfaceFrictionStatement | ImpulseStatement | Scene3DStatement | Spawn3DStatement
          | Camera3DStatement | Wasd3DInitStatement | Fog3DStatement | Material3DStatement
          | PreloadStatement | HostCommandStatement ;

JavaBlockStatement       = "@->{" JavaCode "}<<" ;
SceneStatement           = "scene" Tag [ "with" Transition ] ;
ShowStatement            = "show" Tag { Attribute } [ "at" Position ] ;
HideStatement            = "hide" Tag [ "with" Transition ] ;
SayStatement             = [ Ident ] String [ "if" Expr ] [ "->" Statement ] [ ":" Block ] ;
JumpStatement            = "jump" Label ;
CallStatement            = "call" Label ;
ReturnStatement          = "return" [ Expr ] ;
PlayStatement            = "play" Channel String [ "loop" ] ;
QueueStatement           = "queue" Channel String { String } ;
StopStatement            = "stop" Channel [ "fadeout" Seconds ] ;
VoiceStatement           = "voice" String ;
NvlStatement             = "nvl" ( "show" | "hide" | "clear" ) ;
BlockRollbackStatement   = "block_rollback" ;
InputStatement           = "input" Ident String ;
MenuStatement            = "menu" ":" Block ;
IfStatement              = "if" Expr ":" Block { "elif" Expr ":" Block } [ "else" ":" Block ] ;
SetVarStatement          = "$" Ident "=" Expr ;
PauseStatement           = "pause" [ Seconds ] ;
WithStatement            = "with" Transition ;
WindowStatement          = "window" ( "show" | "hide" | "auto" ) ;
MoveStatement            = "move" Tag ( "to" | "rel" ) Number Number { Attribute } ;
MovePathStatement        = "move_path" Tag Number Number Number Number Number Number ;
RotateStatement          = "rotate" Tag "to" Number { Attribute } ;
ScaleStatement           = "scale" Tag "to" Number Number { Attribute } ;
CollisionMaskStatement   = "collision_mask" Tag Channel "collides_with" { Ident } ;
HitboxStatement          = "hitbox" Tag ( "circle" Number | "rect" Number Number ) ;
OnOverlapStatement       = "on_overlap" Tag Tag ( "enter" | "stay" | "exit" ) Label ;
SolidPlatformStatement   = "solid_platform" Tag [ "one_way" ] ;
ParallelStatement        = "parallel" ":" Block ;
WaitMoveStatement        = "wait_move" Tag ;
CameraFollowStatement    = "camera" "follow" Tag [ "smooth" Number ] ;
TriggerZoneStatement     = "trigger_zone" Ident "rect" Number Number Number Number ( "call" | "jump" ) Label ;
WasdInitStatement        = "wasd_init" Tag { Attribute } ;
WasdStopStatement        = "wasd_stop" [ Tag ] ;
PhysicsInitStatement     = "physics_init" Tag "gravity" Number "jump_force" Number "ground_y" Number ;
PhysicsStopStatement     = "physics_stop" [ Tag ] ;
OnCollideStatement       = "on_collide" Tag Tag "jump" Label ;
MatchStatement           = "match" Expr ":" { "case" Expr ":" Block } [ "default" ":" Block ] ;
PatrolStatement          = "patrol" Tag "between" Number Number Number Number { Attribute } ;
FollowStatement          = "follow" Tag "target" Tag { Attribute } ;
AfterTimerStatement      = "after" Seconds ( "jump" | "call" ) Label ;
CameraClampStatement     = "camera" "clamp" Number Number Number Number ;
OnInteractStatement      = "on_interact" Tag Number ( "jump" | "call" ) Label ;
RepeatStatement          = "repeat" Expr ":" Block ;
WhileStatement           = "while" Expr ":" Block ;
AnimStateStatement       = "anim_state" Tag "idle" Ident "walk" Ident "jump" Ident ;
ColliderWallStatement    = "collider" "wall" Ident Number Number Number Number ;
ShakeLayerStatement      = "shake" Ident "amp" Number "dur" Seconds ;
KnockbackStatement       = "knockback" Tag "vx" Number "vy" Number { Attribute } ;
ClimbZoneStatement       = "climb_zone" Ident "rect" Number Number Number Number ;
MovingPlatformStatement  = "moving_platform" Tag "between" Number Number Number Number ;
AttractStatement         = "attract" Tag "target" Tag "radius" Number ;
SpawnStatement           = "spawn" Tag Ident [ "at" Number Number ] ;
DespawnStatement         = "despawn" Tag ;
OnTweenEndStatement      = "on_tween_end" Tag ( "jump" | "call" ) Label ;
OnEventStatement         = "on_event" String ( "call" | "jump" ) Label ;
SpawnCutsceneStatement   = "spawn_cutscene" Label ;
RandomStatement          = "random" ":" "weight" Number ":" Block ;
SetBlockStatement        = "set" ":" { Ident "=" Expr } ;
LocalVarStatement        = "local" "$" Ident "=" Expr ;
TimeScaleStatement       = "time_scale" Number ;
AttachStatement          = "attach" Tag "to" Tag [ "offset" Number Number ] ;
YSortStatement           = "ysort" Bool ;
PointClickInitStatement  = "point_click_init" Tag [ "speed" Number ] ;
SurfaceFrictionStatement = "surface_friction" Ident "rect" Number Number Number Number "factor" Number ;
ImpulseStatement         = "impulse" Tag "vx" Number "vy" Number ;
Scene3DStatement         = "scene3d" Ident ;
Spawn3DStatement         = "spawn3d" [ Ident ] Ident "at" Number Number Number ;
Camera3DStatement        = "camera3d" ( "move" | "look_at" ) Number Number Number [ "duration" Seconds ] ;
Wasd3DInitStatement      = "wasd3d_init" [ "speed" Number ] [ "fov" Number ] ;
Fog3DStatement           = "fog3d" String [ "density" Number ] [ "falloff" Number ] ;
Material3DStatement      = "material3d" Ident "tint" String [ "roughness" Number ] [ "metallic" Number ] ;
PreloadStatement         = "preload" ( "chapter" | "asset" ) String ;
HostCommandStatement     = "vfx" "." Ident "(" [ Expr { "," Expr } ] ")" ;
```

## 4. Schlüsselwörter und Attributnamen

Die Regel `Keyword` enthält alle Literale, auf die `VJavaParser` verzweigt. Sie sind alphabetisch sortiert.
Attributnamen wie `duration`, `ease` oder `tint` stehen hier, weil sie in den Regeln mit `Attribute` erlaubt sind.

```ebnf
Keyword =
        "accel" | "acceleration" | "add" | "after" | "allow" | "always" | "ambient" | "amp" | "anim_state"
        | "asset" | "at" | "attach" | "attract" | "attribute" | "auto" | "auto_flip" | "bar" | "behavior"
        | "between" | "block" | "block_rollback" | "bounds" | "box" | "button" | "call" | "camera"
        | "camera3d" | "case" | "chapter" | "checkbox" | "choice" | "circle" | "clamp" | "clear"
        | "climb_zone" | "code" | "collider" | "collides_with" | "collision_mask" | "color" | "cols"
        | "config" | "contains" | "count" | "crossfade" | "custom" | "dash_key" | "declarations" | "default"
        | "define" | "density" | "despawn" | "diagonal_norm" | "disabled" | "drag" | "draggroup" | "dur"
        | "duration" | "ease" | "ease_back" | "ease_bounce" | "ease_elastic" | "ease_in" | "ease_in_out"
        | "ease_out" | "easein" | "easeinout" | "easeout" | "easing" | "elif" | "else" | "enter" | "event"
        | "exit" | "expression" | "extends" | "factor" | "fadein" | "fadeout" | "falloff" | "false" | "fixed"
        | "fog3d" | "follow" | "for" | "fov" | "frame" | "friction" | "gravity" | "grid" | "gridbox"
        | "ground_y" | "group" | "hard" | "hbox" | "hide" | "hitbox" | "hotbar" | "hotspot" | "idle" | "if"
        | "image" | "imagebutton" | "imagemap" | "impulse" | "include" | "input" | "interpolate" | "invuln"
        | "java_block" | "jb_" | "jump" | "jump_force" | "key" | "knockback" | "label" | "layeredimage"
        | "length" | "linear" | "local" | "look_at" | "loop" | "loop_start_sec" | "match" | "material3d"
        | "menu" | "metallic" | "modal" | "mousearea" | "move" | "move_by" | "move_path" | "moving_platform"
        | "music" | "name" | "noloop" | "null" | "nvl" | "offset" | "on" | "on_collide" | "on_event"
        | "on_interact" | "on_overlap" | "on_tween_end" | "one_way" | "outline_color" | "parallel" | "pass"
        | "patrol" | "pause" | "physics_init" | "physics_stop" | "play" | "point_click_init" | "preload"
        | "queue" | "radius" | "random" | "rect" | "rel" | "repeat" | "resume_radius" | "return" | "rotate"
        | "roughness" | "rows" | "scale" | "scene" | "scene3d" | "screen" | "script" | "selectbox" | "set"
        | "shake" | "show" | "side" | "slider" | "smooth" | "smoothstep" | "solid_platform" | "spawn"
        | "spawn3d" | "spawn_cutscene" | "speed" | "startup" | "statement" | "stay" | "stop"
        | "stop_radius"
        | "surface_friction" | "tab" | "tabpanel" | "target" | "text" | "textbox" | "textbutton" | "theme"
        | "time_scale" | "timeout" | "timer" | "tint" | "to" | "toggleswitch" | "transform" | "translate"
        | "trigger_zone" | "true" | "use" | "vbar" | "vbox" | "viewport" | "voice" | "voice_bleep"
        | "voice_tag" | "volume" | "vpgrid" | "vx" | "vy" | "wait_move" | "walk" | "wall" | "warp"
        | "wasd3d_init" | "wasd_init" | "wasd_stop" | "weight" | "while" | "who_color" | "who_outline_color"
        | "window" | "with" | "x" | "ysort" | "zorder" ;
```

## 5. Hinweise zur Präzision

- Die Regeln der Abschnitte 3 und 2 entsprechen den Referenzsyntax-Zeilen in `VJavaDslReferenceGenerator`. Die
  Regeln für Ausdrücke und Attribute sind bewusst allgemein gehalten, weil der Parser sie gemeinsam verarbeitet.
- Die Deklarationen aus Abschnitt 2 sind aus `docs/VJAVA_SPEZIFIKATION.md` übernommen. Sie werden durch den Test nur
  über ihre Terminale geprüft, nicht über eigene Statement-Klassen.
- `JavaCode` steht für den Inhalt eines `@->{ … }<<`-Blocks, der von `JavaBlockCompiler` übersetzt wird.
