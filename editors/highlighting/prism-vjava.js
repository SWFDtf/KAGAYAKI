/* Erzeugt von ShikiVJavaTheme: Prism-Definition für vJava. */
Prism.languages.vjava = {
  'java-block': { pattern: /@->\{[\s\S]*?\}<</, greedy: true },
  'comment': { pattern: /(^|[^\\:])(?:\/\/|#).*/, lookbehind: true, greedy: true },
  'string': { pattern: /"""[\s\S]*?"""|(["'])(?:\\.|(?!\1)[^\\\r\n])*\1/, greedy: true },
  'variable': /\$\s*[A-Za-z_]\w*/,
  'story-keyword': { pattern: /(^[ \t]*|->[ \t]*)(?:scene|show|hide|jump|call|return|play|queue|stop|voice|nvl|block_rollback|input|menu|if|elif|else|pause|with|window|move|move_path|rotate|scale|collision_mask|hitbox|on_overlap|solid_platform|parallel|wait_move|camera|trigger_zone|wasd_init|wasd_stop|physics_init|physics_stop|on_collide|match|case|patrol|follow|after|on_interact|repeat|while|anim_state|collider|shake|knockback|climb_zone|moving_platform|attract|spawn|despawn|on_tween_end|on_event|spawn_cutscene|random|set|local|time_scale|attach|ysort|point_click_init|surface_friction|impulse|scene3d|spawn3d|camera3d|wasd3d_init|fog3d|material3d|despawn3d|set3d|light3d|sun3d|sky3d|bloom3d|hide3d|explore3d|zone3d|object3d|room3d|preload|define|default|image|layeredimage|transform|screen|translate|label|include|style|group|attribute|always|vbox|hbox|frame|text|textbutton|bar)\b/m, lookbehind: true, alias: 'keyword' },
  'keyword': /\b(?:module|import|as|from|export|pub|async|def|record|struct|sealed|enum|let|var|define|default|label|menu|if|elif|else|while|jump|call|return|then|true|false|not|await|match|at|with|to|rel|loop|fadeout|behind|onlayer|zorder|collides_with|between|target|radius|rect|duration|offset|one_way|None|True|False)\b/,
  'boolean': /\b(?:true|false)\b/,
  'number': /\b\d+(?:\.\d+)?\b/
};
Prism.languages.kagayaki = Prism.languages.vjava;
