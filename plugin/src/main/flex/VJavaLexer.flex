package de.swfdtf.vjava.plugin.lang;

import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;

%%

%class _VJavaLexer
%implements FlexLexer
%unicode
%function advance
%type IElementType
%eof{
  return;
%eof}

%{
  // Track whether we are inside a Java block so } alone doesn't end it
  private int javaBlockDepth = 0;
%}

/* ------------------------------------------------------------------ */
/* Character classes                                                   */
/* ------------------------------------------------------------------ */
LineTerminator  = \r|\n|\r\n
WhiteSpace      = [ \t\f]+
Identifier      = [a-zA-Z_\p{L}][a-zA-Z0-9_\p{L}\p{N}]*

/* Integer literals */
HexInt          = 0[xX][0-9a-fA-F][0-9a-fA-F_]*
DecInt          = [0-9][0-9_]*
/* Float literals (require digits after dot so 0..3 stays INT + '..' + INT) */
Float           = ({DecInt}\.{DecInt} | \.{DecInt}) ([eE][+-]?{DecInt})? [fF]?
                | {DecInt} [eE][+-]?{DecInt} [fF]?

/* ------------------------------------------------------------------ */
/* Keywords                                                            */
/* ------------------------------------------------------------------ */
/* Boolean / Null */
BoolNull  = "true" | "false" | "null" | "None"

/* Top-level & structure declarations */
TopLevel  = "define" | "default" | "image" | "layeredimage" | "transform"
          | "screen" | "translate" | "label"
          | "config" | "startup" | "include" | "theme" | "macro"
          | "object3d" | "room3d"
          | "music_graph" | "dsp_bus" | "dsp_node" | "audio_zone"
          | "input_set" | "combo" | "trigger_profile"
          | "tilemap" | "behavior"

/* Typed core language keywords (vJava 1.1+) */
CoreKW    = "module" | "import" | "from" | "export" | "pub"
          | "def" | "fn" | "gen" | "async" | "await" | "yield"
          | "record" | "struct" | "enum" | "sealed" | "trait" | "impl" | "extend"
          | "typealias" | "newtype" | "defmacro" | "quote" | "unquote"
          | "let" | "var" | "match" | "case" | "when" | "then" | "while"
          | "in" | "between" | "task_scope" | "select"
          | "requires" | "ensures" | "invariant"

/* Layeredimage & ATL structural keywords */
Structural = "always" | "group" | "attribute" | "pause" | "repeat"
           | "parallel" | "block" | "choice" | "contains" | "on"
           | "warp" | "infinite" | "forever"

/* Screen UI & Widgets */
Widgets   = "modal" | "zorder" | "key" | "timer" | "vbox" | "hbox"
          | "grid" | "gridbox" | "fixed" | "frame" | "window" | "viewport" | "vpgrid"
          | "imagemap" | "draggroup" | "side" | "text" | "textbutton"
          | "button" | "imagebutton" | "bar" | "vbar" | "slider" | "input"
          | "hotspot" | "hotbar" | "drag" | "mousearea" | "custom" | "add" | "draw"
          | "use" | "for"
          | "flexbox" | "cssgrid" | "selectbox" | "checkbox" | "toggleswitch" | "tabpanel"

/* Control flow */
Control   = "if" | "elif" | "else" | "menu" | "timeout" | "disabled"
          | "jump" | "call" | "expression" | "return" | "pass"
          | "block_rollback" | "with" | "at" | "to" | "as"

/* Stage & Audio */
Stage     = "scene" | "show" | "hide" | "nvl" | "clear" | "auto"
          | "play" | "queue" | "stop" | "voice" | "loop" | "noloop"
          | "fadein" | "fadeout" | "volume" | "all"

/* Motion, Physics & 3D stage */
Motion    = "move" | "move_by" | "move_path" | "wait_move" | "on_tween_end"
          | "wasd_init" | "wasd_stop" | "point_click_init"
          | "physics_init" | "physics_stop" | "on_collide" | "on_overlap" | "on_interact"
          | "on_event" | "spawn_cutscene" | "preload"
          | "duration" | "ease" | "easing" | "speed" | "bounds"
          | "diagonal_norm" | "gravity" | "jump_force" | "ground_y"
          | "scene3d" | "spawn3d" | "despawn3d" | "set3d" | "camera3d"
          | "wasd3d_init" | "fog3d" | "material3d" | "light3d"
          | "sun3d" | "sky3d" | "bloom3d" | "hide3d" | "explore3d" | "zone3d"

/* Localisation */
Localise  = "strings" | "old" | "new" | "allow" | "length"

/* Hard keywords */
HardKW = {BoolNull} | {TopLevel} | {CoreKW} | {Structural} | {Widgets}
       | {Control} | {Stage} | {Motion} | {Localise}

/* ------------------------------------------------------------------ */
/* Built-in types (core language)                                      */
/* ------------------------------------------------------------------ */
BuiltinTypes = "Int" | "Float" | "Bool" | "String" | "Unit"
             | "List" | "NonEmptyList" | "Map" | "Set"
             | "Option" | "Result" | "Async" | "Channel"

/* ------------------------------------------------------------------ */
/* Predefined symbols                                                  */
/* ------------------------------------------------------------------ */
/* Characters / UI value types */
PredChars = "Character" | "VariableValue" | "VariableInputValue"

/* Transitions & warpers */
PredTrans = "dissolve" | "fade" | "pixellate" | "pixelate"
          | "wipeleft" | "wiperight" | "wipeup" | "wipedown"
          | "slideleft" | "slideright" | "pushleft" | "pushright"
          | "irisin" | "irisout" | "blinds" | "squares"
          | "imagedissolve" | "multiple" | "vpunch" | "hpunch"
          | "none" | "linear" | "easein" | "ease_in" | "easeout" | "ease_out"
          | "easeinout" | "ease_in_out" | "smoothstep" | "ease_back"
          | "ease_bounce" | "ease_elastic"
          | "easeinleft" | "easeinright" | "easeoutleft" | "easeoutright"
          | "cubic_bezier"

/* Matrixcolor functions */
PredMatrix = "identity" | "brightness" | "contrast" | "saturation"
           | "hue" | "opacity" | "invert" | "tint"

/* Positions */
PredPos = "left" | "center" | "truecenter" | "right"
        | "offscreenleft" | "offscreenright" | "reset"

/* Global objects */
PredGlobal = "state" | "persistent" | "engine" | "scene" | "vfx" | "Math"

PredAll = {PredChars} | {PredTrans} | {PredMatrix} | {PredPos} | {PredGlobal}

/* ------------------------------------------------------------------ */
/* Logical keywords used as operators                                  */
/* ------------------------------------------------------------------ */
LogicKW = "and" | "or" | "not"

/* ------------------------------------------------------------------ */
/* States                                                              */
/* ------------------------------------------------------------------ */
%state IN_STRING_DQ
%state IN_STRING_SQ
%state IN_MULTILINE_STRING
%state IN_JAVA_BLOCK

%%

/* ------------------------------------------------------------------ */
/* INITIAL state                                                       */
/* ------------------------------------------------------------------ */
<YYINITIAL> {

  /* Whitespace */
  {WhiteSpace}         { return VJavaTokenTypes.WHITE_SPACE; }
  {LineTerminator}     { return VJavaTokenTypes.WHITE_SPACE; }

  /* Doc comments (/// ...) MUST precede // line comments */
  "///" [^\r\n]*       { return VJavaTokenTypes.DOC_COMMENT; }

  /* Single-line comments */
  "#" [^\r\n]*         { return VJavaTokenTypes.LINE_COMMENT; }
  "//" [^\r\n]*        { return VJavaTokenTypes.LINE_COMMENT; }

  /* ---- Doc-prefix for java blocks: 1-line and 2-line headers ---- */
  "::" [^\r\n]* / "@->{" {
    return VJavaTokenTypes.DOC_PREFIX;
  }
  "::" [^\r\n]* / (\r|\n|\r\n)[ \t]*"@->{" {
    return VJavaTokenTypes.DOC_PREFIX;
  }

  /* ---- Java block start @->{ ---- */
  "@->{"               {
    yybegin(IN_JAVA_BLOCK);
    javaBlockDepth = 0;
    return VJavaTokenTypes.JAVA_BLOCK_START;
  }

  /* ---- Annotations & @figure (after @->{) ---- */
  "@" [a-zA-Z_][a-zA-Z0-9_]* { return VJavaTokenTypes.ANNOTATION; }

  /* ---- Quasi-quoted / raw string prefixes ---- */
  ( "r" | "path" | "regex" | "color" ) / \" {
    return VJavaTokenTypes.STRING_PREFIX;
  }

  /* ---- Multiline string """...""" (before single ") ---- */
  "\"\"\""             { yybegin(IN_MULTILINE_STRING); return VJavaTokenTypes.STRING; }

  /* ---- Double-quoted strings ---- */
  \"                   { yybegin(IN_STRING_DQ); return VJavaTokenTypes.STRING; }

  /* ---- Single-quoted strings ---- */
  \'                   { yybegin(IN_STRING_SQ); return VJavaTokenTypes.STRING; }

  /* ---- Numbers ---- */
  {HexInt}             { return VJavaTokenTypes.NUMBER; }
  {Float}              { return VJavaTokenTypes.NUMBER; }
  {DecInt}             { return VJavaTokenTypes.NUMBER; }

  /* ---- Dollar prefix ---- */
  "$"                  { return VJavaTokenTypes.DOLLAR; }

  /* ---- Arrows (must precede - and > and |) ---- */
  "->" | "=>" | "|>"   { return VJavaTokenTypes.ARROW; }

  /* ---- Multi-char operators ---- */
  "::" | "..=" | ".." | "?." | "?:" | ">>" { return VJavaTokenTypes.OPERATION_SIGN; }
  "+=" | "-=" | "*=" | "/="                { return VJavaTokenTypes.OPERATION_SIGN; }
  "==" | "!=" | "<=" | ">=" | "&&" | "||"  { return VJavaTokenTypes.OPERATION_SIGN; }

  /* ---- Single-char operators ---- */
  "<" | ">" | "!" | "=" | "+" | "-" | "*" | "/" | "%" | "?" | "|" | "&" | "^" | "~" {
    return VJavaTokenTypes.OPERATION_SIGN;
  }

  /* ---- Colon (block opener / type annotation / ternary else) ---- */
  ":"                  { return VJavaTokenTypes.COLON; }

  /* ---- Punctuation ---- */
  "("                  { return VJavaTokenTypes.LPAREN; }
  ")"                  { return VJavaTokenTypes.RPAREN; }
  "["                  { return VJavaTokenTypes.LBRACKET; }
  "]"                  { return VJavaTokenTypes.RBRACKET; }
  "{"                  { return VJavaTokenTypes.LBRACE; }
  "}"                  { return VJavaTokenTypes.RBRACE; }
  ","                  { return VJavaTokenTypes.COMMA; }
  "."                  { return VJavaTokenTypes.DOT; }
  ";"                  { return VJavaTokenTypes.SEMICOLON; }

  /* ---- Keywords, types, predefined (JFlex longest-match resolves identifiers cleanly) ---- */
  {HardKW}             { return VJavaTokenTypes.KEYWORD; }
  {LogicKW}            { return VJavaTokenTypes.OPERATION_SIGN; }
  {BuiltinTypes}       { return VJavaTokenTypes.BUILTIN_TYPE; }
  {PredAll}            { return VJavaTokenTypes.PREDEFINED; }

  /* ---- Generic identifier ---- */
  {Identifier}         { return VJavaTokenTypes.IDENTIFIER; }

  /* ---- Catch-all ---- */
  .                    { return VJavaTokenTypes.BAD_CHARACTER; }
}

/* ------------------------------------------------------------------ */
/* IN_JAVA_BLOCK – consume Java code until }<<                        */
/* { increments depth, } alone decrements, }<< ends the block         */
/* ------------------------------------------------------------------ */
<IN_JAVA_BLOCK> {
  "}<<"                {
    yybegin(YYINITIAL);
    return VJavaTokenTypes.JAVA_BLOCK_END;
  }

  "{"                  {
    javaBlockDepth++;
    return VJavaTokenTypes.JAVA_BLOCK_CONTENT;
  }

  "}"                  {
    if (javaBlockDepth > 0) javaBlockDepth--;
    return VJavaTokenTypes.JAVA_BLOCK_CONTENT;
  }

  "\"\"\"" ~"\"\"\""   { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
  \"([^\\\"\r\n]|\\.)*\"   { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
  \'([^\\\'\r\n]|\\.)*\'   { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
  "//" [^\r\n]*            { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
  "/*" ~"*/"               { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
  [^{}\"\'/]+              { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
  [^]                      { return VJavaTokenTypes.JAVA_BLOCK_CONTENT; }
}

/* ------------------------------------------------------------------ */
/* IN_MULTILINE_STRING – triple-quoted heredoc """..."""              */
/* ------------------------------------------------------------------ */
<IN_MULTILINE_STRING> {
  "\"\"\""             { yybegin(YYINITIAL); return VJavaTokenTypes.STRING; }
  \\[^]                { return VJavaTokenTypes.STRING; }
  [^\"\\]+             { return VJavaTokenTypes.STRING; }
  \"                   { return VJavaTokenTypes.STRING; }
  <<EOF>>              { yybegin(YYINITIAL); return VJavaTokenTypes.STRING; }
}

/* ------------------------------------------------------------------ */
/* IN_STRING_DQ – error-tolerant line-bounded double-quoted string    */
/* ------------------------------------------------------------------ */
<IN_STRING_DQ> {
  \"                   { yybegin(YYINITIAL); return VJavaTokenTypes.STRING; }
  \\[ntrb\\\"\'0]      { return VJavaTokenTypes.STRING; }
  [^\\\"\r\n]+         { return VJavaTokenTypes.STRING; }
  \\.                  { return VJavaTokenTypes.STRING; }
  {LineTerminator}     { yypushback(yylength()); yybegin(YYINITIAL); }
  <<EOF>>              { yybegin(YYINITIAL); return VJavaTokenTypes.STRING; }
}

/* ------------------------------------------------------------------ */
/* IN_STRING_SQ – error-tolerant line-bounded single-quoted string    */
/* ------------------------------------------------------------------ */
<IN_STRING_SQ> {
  \'                   { yybegin(YYINITIAL); return VJavaTokenTypes.STRING; }
  \\[ntrb\\\"\'0]      { return VJavaTokenTypes.STRING; }
  [^\\\'\r\n]+         { return VJavaTokenTypes.STRING; }
  \\.                  { return VJavaTokenTypes.STRING; }
  {LineTerminator}     { yypushback(yylength()); yybegin(YYINITIAL); }
  <<EOF>>              { yybegin(YYINITIAL); return VJavaTokenTypes.STRING; }
}
