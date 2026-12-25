// Tree-sitter grammar for KAGAYAKI vJava (vJava 1.1 + Typed Core + 3D Stage)
// Indentation (block), newlines, and @->{ ... }<< Java blocks can be paired with an external scanner.

module.exports = grammar({
  name: 'vjava',

  extras: $ => [/[ \t\f]/, $.doc_comment, $.comment],

  word: $ => $.ident,

  rules: {
    source_file: $ => repeat($._line_or_item),

    _line_or_item: $ => choice(
      $.java_block_stmt,
      $.label_decl,
      $.screen_decl,
      $.transform_decl,
      $.layeredimage_decl,
      $.object3d_decl,
      $.room3d_decl,
      $.define_decl,
      $.image_decl,
      $.fn_decl,
      $.record_decl,
      $.enum_decl,
      $.trait_decl,
      $.let_stmt,
      $.jump_stmt,
      $.call_stmt,
      $.return_stmt,
      $.if_stmt,
      $.while_stmt,
      $.menu_stmt,
      $.dialogue_stmt,
      $.assign_stmt,
      $.statement,
      /\r?\n/
    ),

    name: $ => $.ident,
    path: $ => seq($.name, repeat(seq('.', $.name))),

    annotation: $ => seq('@', $.ident, optional($.arg_list)),

    label_decl: $ => seq('label', field('name', $.ident), optional($.param_list), ':'),
    screen_decl: $ => seq('screen', field('name', $.ident), optional($.param_list), ':'),
    transform_decl: $ => seq('transform', field('name', $.ident), ':'),
    layeredimage_decl: $ => seq('layeredimage', field('name', $.ident), ':'),
    object3d_decl: $ => seq('object3d', field('name', $.ident), ':'),
    room3d_decl: $ => seq('room3d', field('name', $.ident), ':'),

    define_decl: $ => seq(choice('define', 'default'), field('name', $.path), '=', $._expr),
    image_decl: $ => seq('image', field('name', $.ident), repeat($.ident), '=', $._expr),

    fn_decl: $ => seq(
      repeat($.annotation),
      optional(choice('pub', 'export')),
      optional(choice('async', 'gen')),
      choice('def', 'fn', 'defmacro', 'macro'),
      field('name', $.ident),
      optional($.param_list),
      optional(seq('->', $._type_ref)),
      optional(choice(seq('=', $._expr), ':'))
    ),

    record_decl: $ => seq(
      repeat($.annotation),
      optional(choice('pub', 'export')),
      choice('record', 'struct'),
      field('name', $.ident),
      optional($.param_list)
    ),

    enum_decl: $ => seq(
      repeat($.annotation),
      optional(choice('pub', 'export')),
      optional('sealed'),
      'enum',
      field('name', $.ident),
      ':'
    ),

    trait_decl: $ => seq(optional(choice('pub', 'export')), 'trait', field('name', $.ident), ':'),

    let_stmt: $ => seq(
      optional(choice('pub', 'export')),
      choice('let', 'var'),
      field('name', $.ident),
      optional(seq(':', $._type_ref)),
      '=',
      $._expr
    ),

    param_list: $ => seq('(', optional(seq($.param, repeat(seq(',', $.param)))), ')'),
    param: $ => seq(field('name', $.ident), optional(seq(':', $._type_ref)), optional(seq('=', $._expr))),

    _type_ref: $ => choice($.builtin_type, $.path_type),
    builtin_type: $ => choice('Int', 'Float', 'Bool', 'String', 'Unit', 'List', 'NonEmptyList', 'Map', 'Set', 'Option', 'Result', 'Async', 'Channel'),
    path_type: $ => prec.right(seq($.path, optional(seq('[', $._type_ref, repeat(seq(',', $._type_ref)), ']')))),

    jump_stmt: $ => seq('jump', field('target', $.ident)),
    call_stmt: $ => seq('call', field('target', $.ident), optional($.arg_list)),
    return_stmt: $ => prec.right(seq('return', optional($._expr))),

    if_stmt: $ => seq(choice('if', 'elif'), $._expr, ':'),
    while_stmt: $ => seq('while', $._expr, ':'),
    menu_stmt: $ => seq('menu', optional(choice($.ident, $.string)), ':'),

    dialogue_stmt: $ => prec.right(seq(
      optional(field('speaker', $.ident)),
      $.string,
      optional(seq('with', $._expr))
    )),

    assign_stmt: $ => seq('$', field('target', $.ident), choice('=', '+=', '-=', '*=', '/='), $._expr),

    java_block_stmt: $ => seq(
      optional(field('doc', $.java_doc_prefix)),
      '@->{',
      optional(field('body', $.java_code)),
      '}<<'
    ),

    java_doc_prefix: $ => token(/::[^\r\n]*/),
    java_code: $ => token(repeat1(choice(/[^}]+/, /\}(?!<<)/))),

    statement: $ => prec.right(-1, seq(
      choice($.ident, $.keyword, $.annotation),
      repeat(choice($._expr, $.keyword, '=', ':'))
    )),

    keyword: $ => choice(
      'config', 'startup', 'include', 'theme', 'module', 'import', 'from', 'export', 'pub',
      'else', 'match', 'case', 'when', 'then', 'pass', 'block_rollback', 'with', 'at', 'to', 'as',
      'scene', 'show', 'hide', 'nvl', 'clear', 'auto', 'play', 'queue', 'stop', 'voice',
      'loop', 'noloop', 'fadein', 'fadeout', 'volume', 'all', 'pause', 'repeat', 'parallel',
      'scene3d', 'spawn3d', 'despawn3d', 'set3d', 'camera3d', 'wasd3d_init', 'fog3d',
      'material3d', 'light3d', 'sun3d', 'sky3d', 'bloom3d', 'hide3d', 'explore3d', 'zone3d',
      'move', 'move_by', 'wasd_init', 'wasd_stop', 'physics_init', 'physics_stop', 'on_collide'
    ),

    _expr: $ => choice($.literal, $.ident, $.call_expr, $.field_expr, $.list_expr, $.paren_expr),
    literal: $ => choice($.int_number, $.float_number, $.string, 'true', 'false', 'null', 'None'),
    call_expr: $ => prec.left(2, seq(field('callee', $.ident), $.arg_list)),
    arg_list: $ => seq('(', optional(seq($._expr, repeat(seq(',', $._expr)))), ')'),
    field_expr: $ => prec.left(1, seq($._expr, '.', $.ident)),
    list_expr: $ => seq('[', optional(seq($._expr, repeat(seq(',', $._expr)))), ']'),
    paren_expr: $ => seq('(', optional($._expr), ')'),

    doc_comment: $ => token(seq('///', /[^\r\n]*/)),
    comment: $ => token(choice(seq('#', /[^\r\n]*/), seq('//', /[^\r\n]*/))),
    ident: $ => /[\p{L}_][\p{L}\p{N}_]*/,
    int_number: $ => /0[xX][0-9a-fA-F_]+|[0-9][0-9_]*/,
    float_number: $ => /[0-9][0-9_]*\.[0-9]+([eE][+-]?[0-9]+)?[fF]?/,
    string: $ => choice(
      seq(optional(choice('r', 'path', 'regex', 'color')), /"([^"\\\r\n]|\\.)*"/),
      /'([^'\\\r\n]|\\.)*'/
    ),
  },
});
