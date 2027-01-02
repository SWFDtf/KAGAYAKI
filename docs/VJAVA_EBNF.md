# vJava-Sprachspezifikation: Formale EBNF-Grammatik

Diese Referenz beschreibt die Syntax der `.vjava`-DSL in erweiterter Backus-Naur-Form (EBNF). Sie ist durchsuchbar
und wird durch den Test `VJavaEbnfCoverageTest` gegen den Parser geprüft:

- Jede erlaubte Statement-Klasse `VJavaAst.Statement` (75 Stück) hat eine gleichnamige Regel.
- Jedes Literal, auf das `VJavaParser` per `case` oder Literalmenge verzweigt (235 Stück), erscheint als Terminal in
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
TopLevel         = SetVarStatement | JavaBlockStatement | DefineDeclaration | DefaultDeclaration
                 | ImageDeclaration | LayeredImageDeclaration | TransformDeclaration | ScreenDeclaration
                 | TranslateDeclaration | LabelDeclaration | IncludeDeclaration | ConfigDeclaration
                 | ThemeDeclaration | TextStyleDeclaration | StartupDeclaration | MacroDeclaration | BehaviorDeclaration
                 | AudioDeclaration | InputDeclaration | BodyDeclaration | TilemapDeclaration ;

(* Deklarationen laut docs/VJAVA_SPEZIFIKATION.md, Kapitel 3. *)
DefineDeclaration       = "define" Ident "=" Expr ;
ImageDeclaration        = "image" Ident "=" Path { Attribute } ;
LayeredImageDeclaration = "layeredimage" Ident ":" Block ;
TransformDeclaration    = "transform" Ident ":" Block ;
ScreenDeclaration       = "screen" Ident [ "(" [ Ident { "," Ident } ] ")" ] ":"
                          INDENT ScreenItemDeclaration { ScreenItemDeclaration } DEDENT ;
TranslateDeclaration    = "translate" Ident ":" Block ;
LabelDeclaration        = "label" Label ":" Block ;
IncludeDeclaration      = "include" Path ;
DefaultDeclaration      = "default" Ident "=" Expr ;
ConfigDeclaration       = "config" ":" INDENT { ConfigEntryDeclaration } DEDENT ;
StartupDeclaration      = "startup" ":" INDENT { ConfigEntryDeclaration } DEDENT ;
ConfigEntryDeclaration  = Ident [ "=" ] ( String | Number | Bool | Ident ) ;
ThemeDeclaration        = "theme" Ident [ "extends" Ident ] ":" INDENT { ThemeTokenDeclaration } DEDENT ;
TextStyleDeclaration    = "textstyle" Ident ":" INDENT { ConfigEntryDeclaration } DEDENT ;
ThemeTokenDeclaration   = "--" Ident [ "=" ] ( String | Number | Ident ) ;

(* Blockmakro: textuelle Ersetzung vor dem Lexen. Der Kopf steht ohne Einrückung, ein Aufruf
   "name(a, b)" steht allein auf einer Zeile. *)
MacroDeclaration        = "macro" Ident "(" [ Ident { "," Ident } ] ")" ":" Block ;

(* Widgets, Eigenschaften und responsive Regeln innerhalb eines Screens. *)
ScreenItemDeclaration   = Ident [ String ] { Ident String } [ ":" INDENT ScreenBodyDeclaration
                          { ScreenBodyDeclaration } DEDENT ] ;
ScreenBodyDeclaration   = ScreenItemDeclaration | ScreenBindingDeclaration | ResponsiveDeclaration ;
ScreenBindingDeclaration = Ident ":" ( "bind" | "twoWay" | "expr" ) "(" Expr ")" ;
ResponsiveDeclaration   = ( "@media" | "@container" ) "(" Ident ":" ( Ident | Number ) ")"
                          { "and" "(" Ident ":" ( Ident | Number ) ")" } ":"
                          INDENT ConfigEntryDeclaration { ConfigEntryDeclaration } DEDENT ;
```

## 3. Anweisungen (alle 75 erlaubten Statement-Klassen)

Jede Regel entspricht einem Record aus `VJavaAst.Statement`. Der Name der Regel ist der Name des Records.

```ebnf
Statement = JavaBlockStatement | SceneStatement | ShowStatement | HideStatement | SayStatement
          | JumpStatement | CallStatement | ReturnStatement | PlayStatement | QueueStatement
          | StopStatement | VoiceStatement | ApplySnapshotStatement | NvlStatement | BlockRollbackStatement | InputStatement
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
          | Despawn3DStatement | Set3DStatement | Light3DStatement | Sun3DStatement | Sky3DStatement
          | Bloom3DStatement | Hide3DStatement
          | PreloadStatement | HostCommandStatement ;

JavaBlockStatement       = "@->{" JavaCode "}<<" ;
SceneStatement           = "scene" Tag [ "with" Transition ] ;
ShowStatement            = "show" Tag { Attribute } [ "at" Position ] ;
HideStatement            = "hide" Tag [ "with" Transition ] ;
SayStatement             = [ Ident ] String [ "if" Expr ] [ "->" Statement ] [ ":" Block ] ;
JumpStatement            = "jump" Label ;
CallStatement            = "call" Label ;
ReturnStatement          = "return" [ Expr ] ;
PlayStatement            = "play" Channel String { "loop" | "noloop" | ( "fadein" | "crossfade" ) Seconds | "volume" Number
                           | "loop_start_sec" Seconds | "pitch" "=" Number [ ".." Number ] | "lpf" "=" Number } ;
QueueStatement           = "queue" Channel String { String } ;
StopStatement            = "stop" Channel [ "fadeout" Seconds ] ;
VoiceStatement           = "voice" String ;
ApplySnapshotStatement   = "apply_snapshot" String [ "over" Number "s" ] ;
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
Scene3DStatement         = "scene3d" ( Ident | String ) ;
Spawn3DStatement         = "spawn3d" [ Ident ] ( Ident | String ) "at" Value3D Value3D Value3D ;
Camera3DStatement        = "camera3d" ( "move" | "look_at" ) Value3D Value3D Value3D [ "duration" Value3D ] ;
Wasd3DInitStatement      = "wasd3d_init" [ "speed" Number ] [ "fov" Number ] ;
Fog3DStatement           = "fog3d" Value3D [ "density" Value3D ] [ "falloff" Number ] ;
Material3DStatement      = "material3d" Ident "tint" String [ "roughness" Number ] [ "metallic" Number ] ;
Despawn3DStatement       = "despawn3d" Ident ;
Set3DStatement           = "set3d" Ident Ident Value3D [ Value3D Value3D ] [ "duration" Value3D ] ;
Light3DStatement         = "light3d" Ident ( "off" | "at" Value3D Value3D Value3D { Ident Value3D } ) ;
Sun3DStatement           = "sun3d" { "direction" Value3D Value3D Value3D | Ident Value3D } ;
Sky3DStatement           = "sky3d" [ Value3D ] [ "texture" String ] ;
Bloom3DStatement         = "bloom3d" ( "on" | "off" ) ;
Hide3DStatement          = "hide3d" ;
Explore3DStatement       = "explore3d" [ "first" | "third" | "off" ] ;
Zone3DStatement          = "zone3d" Ident ( "off" | "at" Value3D Value3D Value3D
                           "size" Value3D Value3D Value3D "jump" Ident ) ;
Value3D                  = Number | String | Ident | "(" Expr ")" ;
(* Top-Level-Bloecke: "object3d" Ident ":" und "room3d" Ident ":", Zeilen siehe docs/reference/statements/buehne-3d.md *)
PreloadStatement         = "preload" ( "chapter" | "asset" ) String ;
HostCommandStatement     = "vfx" "." Ident "(" [ Expr { "," Expr } ] ")" ;
```

## 4. Weitere Deklarationsblöcke der Story-DSL

`VJavaParser` gibt diese Blöcke an eigene Parser weiter (`VJavaAudioDslParser`, `VJavaInputDslParser`,
`VJavaPhysicsDslParser`, `VJavaTilemapDslParser`). `behavior` und `goap_action` werden nur erfasst; den Inhalt
lesen `de.swfdtf.ai.BehaviorDslCompiler` und `de.swfdtf.ai.GoapDslCompiler`.

```ebnf
(* Adaptive Musik und DSP-Graph. Kommentarzeilen und Leerzeilen sind erlaubt. *)
AudioDeclaration          = MusicGraphDeclaration | DspBusDeclaration | DspNodeDeclaration
                          | AudioZoneDeclaration | AudioSnapshotDeclaration
                          | PolyphonyGroupDeclaration ;
MusicGraphDeclaration     = "music_graph" Ident ":" INDENT MusicEntryDeclaration { MusicEntryDeclaration } DEDENT ;
MusicEntryDeclaration     = AudioPropertyDeclaration | MusicStateDeclaration | MusicTransitionDeclaration
                          | MusicStingerDeclaration ;
MusicStateDeclaration     = "state" Ident [ ":" AudioPropertyBlock ] ;
MusicTransitionDeclaration = "transition" ( Ident | "*" ) "->" Ident [ "on" ( Ident | String ) ]
                             [ ":" AudioPropertyBlock ] ;
MusicStingerDeclaration   = "stinger" Ident [ String ] [ ":" AudioPropertyBlock ] ;
DspBusDeclaration         = "dsp_bus" Ident [ "->" Ident ] [ ":" INDENT DspBusEntryDeclaration
                            { DspBusEntryDeclaration } DEDENT ] ;
DspBusEntryDeclaration    = DspNodeDeclaration | AudioPropertyDeclaration ;
DspNodeDeclaration        = "dsp_node" Ident Ident [ ":" AudioPropertyBlock ] ;
AudioZoneDeclaration      = "audio_zone" Ident [ ":" AudioPropertyBlock ] ;
PolyphonyGroupDeclaration = "polyphony_group" Ident [ ":" AudioPropertyBlock ] ;
AudioMaterialAnnotation   = "@audio_material" Ident Ident ;
AudioPortalAnnotation     = "@audio_portal" Ident Ident [ Number ] ;
AudioSnapshotDeclaration  = "audio_snapshot" Ident [ ":" INDENT BusParameter { BusParameter } DEDENT ] ;
BusParameter              = "bus_parameter" Ident "gain" Number ;
AudioPropertyBlock        = INDENT AudioPropertyDeclaration { AudioPropertyDeclaration } DEDENT ;
AudioPropertyDeclaration  = Ident { Ident | Number | String } ;

(* Eingabe-Aktionen, Kombos und Trigger-Profile. *)
InputDeclaration          = InputSetDeclaration | ComboDeclaration | TriggerProfileDeclaration ;
InputSetDeclaration       = "input_set" Ident [ ( "extends" | "parent" ) Ident ] ":"
                            INDENT InputEntryDeclaration { InputEntryDeclaration } DEDENT ;
InputEntryDeclaration     = ( "parent" | "extends" ) Ident | "priority" Number
                          | ( "consumes" | "consumes_input" | "blocking" ) Bool
                          | ( "action" | "analog" | "digital" ) Ident [ ":" ( "analog" | "digital" ) ] [ "=" ]
                            InputControl { "," InputControl } ;
InputControl              = ( "key" | "mouse" | "pad" | "axis" | "axis+" | "axis-" ) ":" Number ;
ComboDeclaration          = "combo" Ident ":" INDENT ComboEntryDeclaration { ComboEntryDeclaration } DEDENT ;
ComboEntryDeclaration     = ( "sequence" | "steps" ) [ "=" ] Ident { "," Ident }
                          | ( "window_ms" | "window" | "triggers" | "result" ) [ "=" ] ( Number | Ident ) ;
TriggerProfileDeclaration = "trigger_profile" Ident ":"
                            INDENT TriggerEntryDeclaration { TriggerEntryDeclaration } DEDENT ;
TriggerEntryDeclaration   = ( "trigger" | "mode" | "start_zone" | "end_zone" | "force" | "end_force"
                            | "amplitude" | "frequency" | "action" ) [ "=" ] ( Ident | Number ) ;

(* Physikkörper: eine Annotation je Zeile, danach "body". *)
BodyDeclaration           = { PhysicsAnnotationDeclaration } "body" Ident ;
PhysicsAnnotationDeclaration = "@" ( "Rigidbody" | "BoxCollider" | "SphereCollider" | "CapsuleCollider"
                            | "Trigger" ) [ "(" [ AnnotationArgument { "," AnnotationArgument } ] ")" ] ;

(* Tilemap: eine Annotation je Zeile, danach "tilemap". *)
TilemapDeclaration        = TilemapAnnotationDeclaration { TilemapAnnotationDeclaration } "tilemap" Ident ;
TilemapAnnotationDeclaration = "@" ( "tilemap" | "layer" | "autotile" )
                            "(" AnnotationArgument { "," AnnotationArgument } ")" ;
AnnotationArgument        = Ident "=" ( Number | Bool | String | "[" Number { "," Number } "]" ) ;

(* Behavior-Tree. Knoten dürfen zusätzlich durch Semikolon getrennt werden. *)
BehaviorDeclaration       = "behavior" Ident [ "(" BehaviorArgument { "," BehaviorArgument } ")" ]
                            "{" BehaviorNode { BehaviorNode } "}" ;
BehaviorNode              = BehaviorKind [ "(" [ BehaviorArgument { "," BehaviorArgument } ] ")" ]
                            [ "{" { BehaviorNode } "}" ] ;
BehaviorKind              = "sequence" | "selector" | "reactive_sequence" | "reactive_selector" | "parallel"
                          | "inverter" | "force_success" | "repeater" | "cooldown" | "timeout" | "blackboard"
                          | "condition" Ident | "action" Ident | "subtree" Ident | "slot" Ident ;
BehaviorArgument          = [ Ident ":" ] ( Number | String | Bool | Ident | "$" Ident ) ;

(* GOAP-Aktion. Anweisungen dürfen zusätzlich durch Semikolon getrennt werden. *)
GoapActionDeclaration     = "goap_action" Ident [ "(" "cost" ":" Number ")" ] "{" { GoapStatement } "}" ;
GoapStatement             = ( "require" | "effect" ) [ "not" ] Ident | ( "check" | "cost" ) Ident ;
```

## 5. Typisierte Kernsprache

Die Kernsprache hat einen eigenen Parser (`VJavaCoreParser`) mit eigenen Ausdrücken. `VJavaParser` nimmt ihre
Deklarationen auf der obersten Ebene einer `.vjava`-Datei an und reicht sie unverändert weiter; in `label`-Blöcken
sind sie nicht erlaubt. Die Regeln hier sind deshalb bewusst nicht mit `Script` verbunden. Startregel ist
`CoreModule`. Kommentare und Einrückung verhalten sich wie in der Story-DSL.

```ebnf
CoreModule                = { CoreTopDeclaration } ;
CoreTopDeclaration        = CoreModuleNameDeclaration | CoreImportDeclaration | CoreExportListDeclaration
                          | CoreReExportDeclaration | CoreLetDeclaration | CoreFunctionDeclaration
                          | CoreGeneratorDeclaration | CoreRecordDeclaration | CoreEnumDeclaration
                          | CoreTraitDeclaration | CoreImplDeclaration | CoreExtendDeclaration
                          | CoreTypeAliasDeclaration | CoreNewtypeDeclaration | CoreMacroDeclaration ;

CoreModuleNameDeclaration = "module" CoreQualifiedName ;
CoreImportDeclaration     = "import" CoreQualifiedName [ "as" Ident ]
                          | "from" CoreQualifiedName "import" CoreImportItem { "," CoreImportItem } ;
CoreImportItem            = Ident [ "as" Ident ] ;
CoreExportListDeclaration = "export" Ident { "," Ident } ;
CoreReExportDeclaration   = "pub" "use" CoreQualifiedName ":" ":" Ident [ "as" Ident ] ;
CoreQualifiedName         = Ident { "." Ident } ;
CoreVisibility            = "pub" | "export" ;

CoreLetDeclaration        = [ CoreVisibility ] ( "let" | "var" ) Ident [ ":" CoreType ] "=" CoreExpr ;
CoreFunctionDeclaration   = { CoreAnnotation } [ CoreVisibility ] [ "async" ] ( "def" | "fn" ) Ident
                            [ "." Ident ] [ CoreTypeParams ] "(" [ CoreFunctionParam { "," CoreFunctionParam } ] ")"
                            [ "->" CoreType ] { "!" Ident } ( "=" CoreExpr | ":" CoreBlock ) ;
CoreAnnotation            = "@" ( "tailrec" | "inline" | "pure" | "serializable" | "hot" | "async_iter" | "trace"
                            | "deprecated" [ "(" String ")" ] ) ;
CoreFunctionParam         = [ ".." ] CoreParam [ "=" CoreExpr ] ;
CoreParam                 = ( Ident | CorePattern ) [ ":" CoreType ] ;
CoreGeneratorDeclaration  = [ CoreVisibility ] "gen" ( "fn" | "def" ) Ident [ CoreTypeParams ]
                            "(" [ CoreFunctionParam { "," CoreFunctionParam } ] ")" "->" CoreType ":" CoreBlock ;

CoreRecordDeclaration     = { CoreDerive } [ CoreVisibility ] ( "record" | "struct" ) Ident [ CoreTypeParams ]
                            "(" [ CoreField { "," CoreField } ] ")" [ "invariant" CoreExpr ] ;
CoreEnumDeclaration       = { CoreDerive } [ CoreVisibility ] [ "sealed" ] "enum" Ident [ CoreTypeParams ] ":"
                            INDENT CoreVariantLine { CoreVariantLine } DEDENT ;
CoreDerive                = "@derive" "(" CoreDeriveTrait { "," CoreDeriveTrait } ")" ;
CoreDeriveTrait           = "Eq" | "Hash" | "Json" | "Debug" ;
CoreVariantLine           = CoreVariant { "," CoreVariant } ;
CoreVariant               = Ident [ "(" [ CoreField { "," CoreField } ] ")" ] ;
CoreField                 = Ident ":" CoreType ;
CoreTypeParams            = ( "[" | "<" ) CoreTypeParam { "," CoreTypeParam } ( "]" | ">" ) ;
CoreTypeParam             = [ "+" | "-" ] Ident [ ":" Ident { "+" Ident } ] ;

CoreTraitDeclaration      = [ CoreVisibility ] "trait" Ident ":" CoreMethodBlock ;
CoreImplDeclaration       = "impl" Ident "for" CoreType ":" CoreMethodBlock ;
(* In "extend" braucht jede Methode einen Rumpf. *)
CoreExtendDeclaration     = "extend" CoreType ":" CoreMethodBlock ;
CoreMethodBlock           = INDENT CoreMethod { CoreMethod } DEDENT ;
CoreMethod                = "def" Ident "(" [ CoreParam { "," CoreParam } ] ")" [ "->" CoreType ]
                            [ "=" CoreExpr | ":" CoreBlock ] ;
CoreTypeAliasDeclaration  = [ CoreVisibility ] "typealias" Ident [ "[" Ident { "," Ident } "]" ] "=" CoreType ;
CoreNewtypeDeclaration    = [ CoreVisibility ] "newtype" Ident "=" CoreType ;
CoreMacroDeclaration      = "defmacro" Ident "(" [ Ident { "," Ident } ] ")" ":"
                            INDENT "quote" ":" CoreBlock DEDENT ;

CoreType                  = CoreTypeAtom { "|" CoreTypeAtom } ;
CoreTypeAtom              = "(" [ CoreType { "," CoreType } ] ")" "->" CoreType
                          | "(" CoreType { "," CoreType } ")" { "?" }
                          | "Int" "<" CoreBound "." "." [ "=" ] CoreBound ">"
                          | Ident [ "." Ident ] [ "[" CoreType { "," CoreType } "]"
                                                | "<" CoreType { "," CoreType } ">" ] { "?" } ;
CoreBound                 = [ "-" ] digit { digit } ;

CoreBlock                 = INDENT CoreStmt { CoreStmt } DEDENT ;
CoreStmt                  = "pass"
                          | ( "let" | "var" ) Ident [ ":" CoreType ] "=" CoreExpr
                          | ( "let" | "var" ) CorePattern "=" CoreExpr
                          | "return" [ CoreExpr ]
                          | "if" CoreExpr ":" CoreBlock { "elif" CoreExpr ":" CoreBlock } [ "else" ":" CoreBlock ]
                          | "while" CoreExpr ":" CoreBlock
                          | "yield" CoreExpr
                          | ( "requires" | "ensures" ) CoreExpr
                          | CoreFunctionDeclaration
                          | "select" ":" INDENT CoreSelectArm { CoreSelectArm } DEDENT
                          | "task_scope" Ident ":" CoreBlock
                          | CoreExpr [ "=" CoreExpr ] ;
CoreSelectArm             = "recv" "(" CoreExpr ")" [ "as" Ident ] ":" CoreBlock
                          | "send" "(" CoreExpr "," CoreExpr ")" ":" CoreBlock
                          | "else" ":" CoreBlock ;

(* Vorrang von schwach nach stark. ">>" sind zwei direkt benachbarte ">". *)
CoreExpr                  = CoreComposition { "|>" CoreOr { ">" ">" CoreOr } } ;
CoreComposition           = CoreOr { ">" ">" CoreOr } ;
CoreOr                    = CoreAnd { "||" CoreAnd } ;
CoreAnd                   = CoreEquality { "&&" CoreEquality } ;
CoreEquality              = CoreRelational { ( "==" | "!=" ) CoreRelational } ;
CoreRelational            = CoreElvis { ( "<" | "<=" | ">" | ">=" ) CoreElvis } ;
CoreElvis                 = CoreAdditive [ "?:" CoreElvis ] ;
CoreAdditive              = CoreTerm { ( "+" | "-" ) CoreTerm } ;
CoreTerm                  = CoreUnary { ( "*" | "/" | "%" ) CoreUnary } ;
CoreUnary                 = ( "-" | "!" | "await" ) CoreUnary | CorePostfix ;
CorePostfix               = CorePrimary { "(" [ CoreArgument { "," CoreArgument } ] ")" | "?"
                                        | "." Ident | "?." Ident } ;
CoreArgument              = ".." CoreExpr | [ Ident ":" ] CoreExpr ;
CorePrimary               = CoreLiteral | Ident | "(" ")"
                          | "(" CoreExpr { "," CoreExpr } ")"
                          | "[" [ CoreExpr { "," CoreExpr } ] "]"
                          | "[" CoreExpr "for" Ident "in" CoreExpr [ "if" CoreExpr ] "]"
                          | Ident "=>" CoreExpr
                          | "(" [ CoreParam { "," CoreParam } ] ")" "=>" CoreExpr
                          | "if" CoreExpr "then" CoreExpr "else" CoreExpr
                          | "match" CoreExpr ":" INDENT CoreMatchArm { CoreMatchArm } DEDENT ;
CoreLiteral               = digit { digit } [ "." digit { digit } ] [ ( "e" | "E" ) [ "+" | "-" ] digit { digit } ]
                          | String | "true" | "false" | "null"
                          | ( "r" | "path" | "regex" | "color" ) String ;
CoreMatchArm              = CorePattern [ "when" CoreExpr ] "=>" CoreExpr ;
CorePattern               = [ "-" ] CoreLiteral
                          | "_"
                          | Ident [ "(" [ CorePattern { "," CorePattern } ] ")" ]
                          | Ident ":" CoreTypeAtom
                          | "(" CorePattern { "," CorePattern } [ "," ".." Ident ] ")"
                          | "[" [ CorePattern { "," CorePattern } ] [ [ "," ] ".." [ Ident ] ] "]" ;
```

Ergänzungen, die die Regeln nicht ausdrücken: Ein String darf in der Kernsprache auch als `"""…"""` über mehrere
Zeilen gehen (roher Inhalt, gemeinsame Einrückung entfällt). Ein Muster mit großem Anfangsbuchstaben ist eine
Variante bzw. ein Konstruktor, mit kleinem eine Bindung. Standardwerte von Parametern müssen Konstanten sein. Benannte und
gespreizte Argumente (`CoreArgument`) nimmt nur `VJavaCoreParser` bei direktem Aufruf an; `VJavaParser` prüft jede
Deklaration einzeln und lehnt sie ab.

## 6. Schlüsselwörter und Attributnamen

Die Regel `Keyword` enthält alle Literale, auf die `VJavaParser` verzweigt. Sie sind alphabetisch sortiert.
Attributnamen wie `duration`, `ease` oder `tint` stehen hier, weil sie in den Regeln mit `Attribute` erlaubt sind.

```ebnf
Keyword =
        "apply_snapshot"
        | "audio_snapshot"
        | "@audio_material"
        | "@audio_portal"
        | "lpf"
        | "pitch"
        | "polyphony_group"
        | "bus_parameter"
        | "sun3d"
        | "sky3d"
        | "set3d"
        | "room3d"
        | "object3d"
        | "light3d"
        | "hide3d"
        | "explore3d"
        | "zone3d"
        | "floor"
        | "despawn3d"
        | "bloom3d"
        | "reading" | "accel" | "acceleration" | "add" | "after" | "allow" | "always" | "ambient" | "amp" | "anim_state"
        | "asset" | "at" | "attach" | "attract" | "attribute" | "auto" | "auto_flip" | "bar" | "behavior" | "goap_action"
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
        | "surface_friction" | "tab" | "tabpanel" | "target" | "text" | "textbox" | "textbutton" | "textstyle" | "theme"
        | "time_scale" | "timeout" | "timer" | "tint" | "to" | "toggleswitch" | "transform" | "translate"
        | "trigger_zone" | "true" | "use" | "vbar" | "vbox" | "viewport" | "voice" | "voice_bleep"
        | "voice_tag" | "volume" | "vpgrid" | "vx" | "vy" | "wait_move" | "walk" | "wall" | "warp"
        | "wasd3d_init" | "wasd_init" | "wasd_stop" | "weight" | "while" | "who_color" | "who_outline_color"
        | "window" | "with" | "x" | "ysort" | "zorder" | "draw" ;
```

## 7. Hinweise zur Präzision

- Die Regeln aus Abschnitt 3 entsprechen den Referenzsyntax-Zeilen in `VJavaDslReferenceGenerator`. Die
  Regeln für Ausdrücke, Attribute und Screen-Widgets sind bewusst allgemein gehalten, weil der Parser sie gemeinsam
  verarbeitet. Bereiche, Slicing und `get?` in Story-Ausdrücken beschreibt die
  [Sprachreferenz](reference/functions/ausdruecke-und-methoden.md).
- Die Deklarationen aus Abschnitt 2 sind aus `docs/VJAVA_SPEZIFIKATION.md` übernommen. Sie werden durch den Test nur
  über ihre Terminale geprüft, nicht über eigene Statement-Klassen.
- `JavaCode` steht für den Inhalt eines `@->{ … }<<`-Blocks, der von `JavaBlockCompiler` übersetzt wird.
