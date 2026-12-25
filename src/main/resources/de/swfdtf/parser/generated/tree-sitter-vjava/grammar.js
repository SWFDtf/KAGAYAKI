// GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von Hand bearbeiten (./gradlew generateVJavaGrammar).
// Einrückung (Block), Zeilenenden und Java-Blöcke liefert ein externer Scanner.
module.exports = grammar({
  name: 'vjava',

  extras: $ => [/[ \t\f]/, $.comment, $._newline],

  externals: $ => [$._newline, $._indent, $._dedent, $.java_block],

  word: $ => $.ident,

  rules: {
    source_file: $ => repeat($._item),

    _item: $ => choice($.module_decl, $.import_decl, $.java_import_decl, $.from_import_decl, $.export_decl, $.fn_decl, $.record_decl, $.enum_decl, $.let_stmt, $.assign_stmt, $.define_decl, $.label_decl, $.menu_stmt, $.if_stmt, $.while_stmt, $.jump_stmt, $.call_stmt, $.return_stmt, $.say_stmt, $.java_block_stmt, $.match_arm, $.enum_variant, $.command_stmt),

    block: $ => seq($._indent, repeat($._item), $._dedent),

    name: $ => choice($.ident, $.keyword),

    path: $ => seq($.name, repeat(seq('.', $.name))),

    module_decl: $ => seq('module', $.path),

    import_decl: $ => seq('import', $.path, optional(seq('as', field('alias', $.name)))),

    from_import_decl: $ => seq('from', $.path, 'import', $.import_item, repeat(seq(',', $.import_item))),

    import_item: $ => seq($.name, optional(seq('as', field('alias', $.name)))),

    export_decl: $ => seq('export', $.name, repeat(seq(',', $.name))),

    java_import_decl: $ => seq('@', $.ident, 'import', '{', optional(seq($.path, repeat(seq(',', $.path)))), '}'),

    fn_decl: $ => seq(optional(choice('pub', 'export')), optional('async'), 'def', $.name, optional($.type_param_list), $.param_list, optional($.ret_type), optional(seq('=', $._expr)), optional(seq(':', optional($.block)))),

    record_decl: $ => seq(optional(choice('pub', 'export')), choice('record', 'struct'), $.name, optional($.type_param_list), $.param_list),

    enum_decl: $ => seq(optional(choice('pub', 'export')), optional('sealed'), 'enum', $.name, optional($.type_param_list), ':', optional($.block)),

    enum_variant: $ => seq($.name, optional($.param_list)),

    type_param_list: $ => seq('[', $.name, repeat(seq(',', $.name)), ']'),

    param_list: $ => seq('(', optional(seq($.param, repeat(seq(',', $.param)))), ')'),

    param: $ => seq($.name, optional($.type_annotation), optional(seq('=', field('defaultValue', $._expr)))),

    type_annotation: $ => seq(':', $._type_ref),

    ret_type: $ => seq('->', $._type_ref),

    _type_ref: $ => choice($.path_type, $.fn_type),

    path_type: $ => seq($.path, optional($.type_arg_list)),

    type_arg_list: $ => seq('[', $._type_ref, repeat(seq(',', $._type_ref)), ']'),

    fn_type: $ => seq('(', optional(seq($._type_ref, repeat(seq(',', $._type_ref)))), ')', '->', $._type_ref),

    let_stmt: $ => seq(optional(choice('pub', 'export')), choice('let', 'var'), $.name, optional($.type_annotation), '=', $._expr, optional(seq(':', optional($.block)))),

    assign_stmt: $ => seq(optional('$'), field('target', $._expr), '=', field('value', $._expr), optional(seq(':', optional($.block)))),

    define_decl: $ => seq(choice('define', 'default'), $.path, '=', $._expr),

    label_decl: $ => seq('label', $.name, optional($.param_list), ':', optional($.block)),

    menu_stmt: $ => seq('menu', optional(choice($.name, $.string)), ':', optional($.block)),

    if_stmt: $ => seq('if', $._expr, ':', optional($.block), repeat($.elif_clause), optional($.else_clause)),

    elif_clause: $ => seq('elif', $._expr, ':', optional($.block)),

    else_clause: $ => seq('else', ':', optional($.block)),

    while_stmt: $ => seq('while', $._expr, ':', optional($.block)),

    jump_stmt: $ => seq('jump', $.name),

    call_stmt: $ => seq('call', $.name, optional($.arg_list)),

    return_stmt: $ => seq('return', optional($._expr), optional(seq(':', optional($.block)))),

    say_stmt: $ => seq(optional(field('speaker', $.name)), $.string, repeat($._expr), optional($.menu_condition), optional($.choice_action), optional(seq(':', optional($.block)))),

    choice_action: $ => seq('->', $._item),

    menu_condition: $ => seq('if', $._expr),

    java_block_stmt: $ => seq(optional($.java_description), optional($.java_block)),

    java_description: $ => seq('::', repeat($.ident)),

    match_arm: $ => seq(field('pattern', $._expr), '=>', field('body', $._expr)),

    command_stmt: $ => seq(optional('$'), choice($._expr, $.keyword), repeat(choice($._expr, $.keyword, '=')), optional(seq(':', optional($.block)))),

    keyword: $ => choice('module', 'import', 'from', 'export', 'pub', 'async', 'def', 'record', 'struct', 'enum', 'sealed', 'let', 'var', 'define', 'default', 'label', 'menu', 'elif', 'else', 'while', 'jump', 'call', 'return', 'then', 'as'),

    _expr: $ => choice($.literal, $.name_ref, $.paren_expr, $.list_expr, $.call_expr, $.field_expr, $.index_expr, $.bin_expr, $.prefix_expr, $.if_expr, $.match_expr, $.lambda_expr),

    literal: $ => choice($.int_number, $.float_number, $.string, 'true', 'false'),

    name_ref: $ => $.ident,

    paren_expr: $ => seq('(', optional(seq($._expr, optional($.type_annotation), repeat(seq(',', $._expr, optional($.type_annotation))))), ')'),

    list_expr: $ => seq('[', optional(seq($._expr, repeat(seq(',', $._expr)))), ']'),

    call_expr: $ => prec.left(1, seq($._expr, $.arg_list)),

    arg_list: $ => seq('(', optional(seq($.arg, repeat(seq(',', $.arg)))), ')'),

    arg: $ => seq(optional(seq($.name, '=')), $._expr),

    field_expr: $ => prec.left(1, seq($._expr, '.', $.name)),

    index_expr: $ => prec.left(1, seq(field('base', $._expr), '[', field('index', $._expr), ']')),

    bin_expr: $ => prec.left(1, seq(field('lhs', $._expr), field('op', choice('||', '&&', '==', '!=', '<', '<=', '>', '>=', '+', '-', '*', '/', '%')), field('rhs', $._expr))),

    prefix_expr: $ => seq(field('op', choice('-', '!', 'not', 'await')), $._expr),

    if_expr: $ => seq('if', field('cond', $._expr), 'then', field('then', $._expr), 'else', field('otherwise', $._expr)),

    match_expr: $ => seq('match', $._expr),

    lambda_expr: $ => prec.right(0, seq(field('params', $._expr), '=>', field('body', $._expr))),

    comment: $ => token(choice(seq('#', /[^\r\n]*/), seq('//', /[^\r\n]*/))),

    ident: $ => /[\p{L}_][\p{L}\p{N}_]*/,

    int_number: $ => /[0-9][0-9_]*/,

    float_number: $ => /[0-9][0-9_]*\.[0-9]+([eE][+-]?[0-9]+)?/,

    string: $ => choice(/"([^"\\\r\n]|\\.)*"/, /'([^'\\\r\n]|\\.)*'/),
  },
});
