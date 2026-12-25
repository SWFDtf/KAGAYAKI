; Tree-sitter highlight queries for KAGAYAKI vJava

(comment) @comment
(doc_comment) @comment.documentation
(java_doc_prefix) @comment.documentation

(annotation) @attribute
(builtin_type) @type.builtin
(keyword) @keyword

[
  "label" "screen" "transform" "layeredimage" "object3d" "room3d"
  "define" "default" "image" "def" "fn" "defmacro" "macro"
  "record" "struct" "enum" "sealed" "trait" "let" "var"
  "pub" "export" "async" "gen" "jump" "call" "return"
  "if" "elif" "while" "menu" "with"
] @keyword

(label_decl name: (ident) @function)
(screen_decl name: (ident) @type)
(transform_decl name: (ident) @type)
(layeredimage_decl name: (ident) @tag)
(object3d_decl name: (ident) @tag)
(room3d_decl name: (ident) @tag)
(fn_decl name: (ident) @function)
(record_decl name: (ident) @type)
(enum_decl name: (ident) @type)
(trait_decl name: (ident) @type)
(param name: (ident) @variable.parameter)
(jump_stmt target: (ident) @function)
(call_stmt target: (ident) @function)
(call_expr callee: (ident) @function.call)
(dialogue_stmt speaker: (ident) @variable.builtin)
(assign_stmt target: (ident) @variable)

(string) @string
(int_number) @number
(float_number) @number.float
["true" "false"] @boolean
["null" "None"] @constant.builtin

["$" "=" "+=" "-=" "*=" "/=" "->"] @operator
[":" "," "."] @punctuation.delimiter
["(" ")" "[" "]" "@->{" "}<<"] @punctuation.bracket
