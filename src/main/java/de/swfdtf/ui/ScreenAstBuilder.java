package de.swfdtf.ui;

import de.swfdtf.core.EngineVersion;
import de.swfdtf.graphics.CustomDisplayable;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ConditionEvaluator;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.BindingRateLimiter;
import de.swfdtf.state.FieldValidatorChain;
import de.swfdtf.state.PersistentAccess;
import de.swfdtf.state.StateStore;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Instantiates a live {@link Screen} and its full {@link UiNode} container/widget tree directly
 * from a parsed {@link VJavaAst.ScreenDef} AST node.
 */
public final class ScreenAstBuilder {

    private static final Pattern VARIABLE_VALUE_PATTERN = Pattern.compile(
            "^VariableValue\\s*\\(\\s*[\"']([^\"']+)[\"']\\s*(?:,\\s*([^)]+))?\\)$"
    );
    private static final Pattern VARIABLE_INPUT_PATTERN = Pattern.compile(
            "^VariableInputValue\\s*\\(\\s*[\"']([^\"']+)[\"']\\s*(?:,\\s*([^)]+))?\\)$"
    );

    private ScreenAstBuilder() {
    }

    /**
     * Builds a runnable {@link Screen} from {@code def}, wiring text interpolation, conditional
     * branches, {@link StateStore} variable bindings for sliders/inputs/bars, and UI actions.
     *
     * @param def              parsed screen AST definition
     * @param runtimeOrNull    optional active {@link ScriptRuntime} for variable lookup/mutation
     * @param actionDispatcher callback receiving action expressions (e.g. {@code "Return()"}, {@code "Jump(\"town\")"})
     * @return constructed {@link Screen}
     */
    public static Screen build(
            VJavaAst.ScreenDef def,
            ScriptRuntime runtimeOrNull,
            Consumer<String> actionDispatcher
    ) {
        return build(def, runtimeOrNull, actionDispatcher, new UiThemeTokenSheet());
    }

    /**
     * Wie {@link #build(VJavaAst.ScreenDef, ScriptRuntime, Consumer)}, meldet den Widget-Baum aber am Theme-Sheet an,
     * sodass {@code var(--token)}-Bindungen einem Theme-Wechsel ohne Neubau folgen ({@code #1842}).
     *
     * @param def              parsed screen AST definition
     * @param runtimeOrNull    optional active {@link ScriptRuntime}
     * @param actionDispatcher callback receiving action expressions
     * @param themes           Token-Sheet
     * @return constructed {@link Screen}
     */
    public static Screen build(
            VJavaAst.ScreenDef def,
            ScriptRuntime runtimeOrNull,
            Consumer<String> actionDispatcher,
            UiThemeTokenSheet themes
    ) {
        Objects.requireNonNull(def, "def must not be null");
        int zOrder = def.zOrder() != 0 ? def.zOrder() : SceneLayer.Z_SCREENS;
        Screen screen = new Screen(def.name(), zOrder, def.modal());

        Fixed root = new Fixed();
        root.setId("screen:" + def.name());
        buildChildrenInto(root, def.items(), screen, runtimeOrNull, actionDispatcher);
        screen.setRoot(root);
        themes.attach(root);
        return screen;
    }

    private static void buildChildrenInto(
            UiNode parent,
            List<VJavaAst.ScreenItem> items,
            Screen screen,
            ScriptRuntime runtime,
            Consumer<String> actionDispatcher
    ) {
        StateStore state = runtime != null ? runtime.getStateStore() : null;
        PersistentAccess persistent = runtime != null ? runtime.getPersistentAccess() : null;

        boolean ifChainMatched = false;
        boolean inIfChain = false;

        for (VJavaAst.ScreenItem item : items) {
            String kw = item.keyword().toLowerCase(Locale.ROOT);
            if ("if".equals(kw)) {
                inIfChain = true;
                ifChainMatched = evaluateConditionSafe(item.primaryArg(), state, persistent);
                if (ifChainMatched) {
                    buildChildrenInto(parent, item.children(), screen, runtime, actionDispatcher);
                }
                continue;
            }
            if ("elif".equals(kw)) {
                if (inIfChain && !ifChainMatched) {
                    ifChainMatched = evaluateConditionSafe(item.primaryArg(), state, persistent);
                    if (ifChainMatched) {
                        buildChildrenInto(parent, item.children(), screen, runtime, actionDispatcher);
                    }
                }
                continue;
            }
            if ("else".equals(kw)) {
                if (inIfChain && !ifChainMatched) {
                    ifChainMatched = true;
                    buildChildrenInto(parent, item.children(), screen, runtime, actionDispatcher);
                }
                inIfChain = false;
                continue;
            }

            inIfChain = false;
            ifChainMatched = false;

            if ("key".equals(kw)) {
                int glfwKey = parseGlfwKey(item.primaryArg());
                Runnable action = toActionRunnable(item.properties().get("action"), actionDispatcher);
                if (glfwKey > 0 && action != null) {
                    screen.addKeyBinding(glfwKey, action);
                }
                continue;
            }
            if ("timer".equals(kw)) {
                double interval = parseDouble(item.primaryArg(), 1.0);
                boolean repeat = parseBoolean(item.properties().get("repeat"), false);
                Runnable action = toActionRunnable(item.properties().get("action"), actionDispatcher);
                if (action != null) {
                    screen.addTimer(interval, repeat, action);
                }
                continue;
            }
            if ("java_block".equals(kw)) {
                continue;
            }
            if ("transition".equals(kw)) {
                screen.getSpringTransitions().bind(parent, buildTransitionSpec(item));
                continue;
            }

            if ("keyframes".equals(kw)) {
                bindKeyframes(screen, parent, item);
                continue;
            }

            UiNode child = buildItem(item, screen, runtime, actionDispatcher);
            if (child != null) {
                attachChild(parent, child, item.properties());
                if (item.properties().containsKey("stagger")) {
                    StaggeredChoreography choreography = new StaggeredChoreography(
                            child, StaggeredChoreography.Timing.parse(item.properties()));
                    screen.addAnimator(choreography::update);
                }
            }
        }
    }

    private static UiNode buildItem(
            VJavaAst.ScreenItem item,
            Screen screen,
            ScriptRuntime runtime,
            Consumer<String> actionDispatcher
    ) {
        String kw = item.keyword().toLowerCase(Locale.ROOT);
        StateStore state = runtime != null ? runtime.getStateStore() : null;
        Map<String, String> props = UiDirectiveBinder.rewriteTwoWay(kw,
                UiThemeTokenSheet.plainProperties(UiStateStyles.plainProperties(
                        UiResponsive.plainProperties(item.properties()))));

        UiNode node = switch (kw) {
            case "vbox" -> buildVBox(props);
            case "hbox" -> buildHBox(props);
            case "grid" -> buildGrid(item.primaryArg(), props);
            case "gridbox" -> buildGridBox(props);
            case "fixed" -> new Fixed();
            case "frame" -> new Frame();
            case "window" -> buildWindowBox(item.primaryArg(), props, runtime);
            case "viewport" -> buildViewport(props);
            case "vpgrid" -> buildVpGrid(props);
            case "flexbox" -> buildFlexBox(props);
            case "cssgrid" -> buildCssGridBox(props);
            case "text", "label" -> props.containsKey("path")
                    ? buildCurvedText(item.primaryArg(), props, runtime)
                    : buildTextWidget(item.primaryArg(), props, runtime);
            case "textbutton", "button" -> buildTextButton(item.primaryArg(), props, runtime,
                    submitDispatcher(props, screen, actionDispatcher));
            case "imagebutton" -> buildImageButton(props, actionDispatcher);
            case "bar" -> buildBar(props, state);
            case "vbar" -> buildVBar(props, state);
            case "slider" -> buildSlider(props, screen, state);
            case "input" -> buildTextInput(props, screen, state, actionDispatcher);
            case "selectbox" -> buildSelectBox(props, state);
            case "checkbox" -> buildCheckbox(item.primaryArg(), props, state);
            case "toggleswitch" -> buildToggleSwitch(item.primaryArg(), props, state);
            case "tabpanel" -> buildTabPanel(item, screen, runtime, actionDispatcher);
            case "hotspot" -> buildHotspot(item.primaryArg(), props, actionDispatcher);
            case "hotbar" -> buildHotbar(item.primaryArg(), props, state);
            case "imagemap" -> buildImagemap(props);
            case "draggroup" -> new DragGroup();
            case "drag" -> buildDragItem(item.primaryArg(), props);
            case "custom" -> buildCustomWidget(item.primaryArg(), runtime);
            case "draw" -> new GameDrawWidget(item.primaryArg());
            default -> new Fixed();
        };

        applyCommonProperties(node, props);
        node.setResponsiveRules(UiResponsive.rulesOf(item.properties()));
        node.setStateStyles(UiStateStyles.of(item.properties()));
        UiDirectiveBinder.attach(node, item, screen, state);
        if (node instanceof TextInput input) {
            attachValidation(input, props, screen, state);
        }
        node.setThemeStyle(UiThemeTokenSheet.themedProperties(item.properties()));

        if (!item.children().isEmpty() && !(node instanceof TextWidget) && !(node instanceof TabPanel)) {
            buildChildrenInto(node, item.children(), screen, runtime, actionDispatcher);
        }
        return node;
    }

    private static void attachChild(UiNode parent, UiNode child, Map<String, String> props) {
        if (parent instanceof DragGroup group && child instanceof DragItem dragItem) {
            float x = parseFloat(props.get("xpos"), 0.0f);
            float y = parseFloat(props.get("ypos"), 0.0f);
            float w = dragItem.getPreferredWidth() > 0.0f ? dragItem.getPreferredWidth() : DragItem.DEFAULT_SIZE;
            float h = dragItem.getPreferredHeight() > 0.0f ? dragItem.getPreferredHeight() : DragItem.DEFAULT_SIZE;
            if (props.containsKey("xpos") || props.containsKey("ypos")) {
                dragItem.setBounds(new Rect2f(x, y, w, h));
            }
            group.addDragItem(dragItem);
            return;
        }
        if (parent instanceof Imagemap imagemap) {
            imagemap.addChild(child);
            return;
        }
        if (parent instanceof FlexBox flex) {
            flex.addChild(child);
            applyFlexItemProperties(flex.itemStyle(child), props);
            return;
        }
        if (parent instanceof CssGridBox grid) {
            grid.addChild(child);
            GridLayoutSolver.Item placement = grid.placement(child);
            if (props.containsKey("grid_area")) {
                placement.area(props.get("grid_area").trim());
            }
            if (props.containsKey("grid_column")) {
                placement.column(props.get("grid_column"));
            }
            if (props.containsKey("grid_row")) {
                placement.row(props.get("grid_row"));
            }
            return;
        }
        if (parent instanceof Fixed fixed) {
            boolean hasXPos = props.containsKey("xpos");
            boolean hasYPos = props.containsKey("ypos");
            boolean hasXAlign = props.containsKey("xalign");
            boolean hasYAlign = props.containsKey("yalign");
            if (hasXPos && hasYPos && !hasXAlign && !hasYAlign) {
                fixed.addChildAt(
                        child,
                        parseFloat(props.get("xpos"), 0.0f),
                        parseFloat(props.get("ypos"), 0.0f),
                        child.getPreferredWidth(),
                        child.getPreferredHeight()
                );
            } else {
                fixed.addChild(child);
                if (hasXPos || hasYPos || hasXAlign || hasYAlign) {
                    fixed.setChildAlignment(child, new Fixed.AlignmentSpec(
                            parseFloat(props.get("xpos"), 0.0f),
                            parseFloat(props.get("ypos"), 0.0f),
                            parseFloat(props.get("xalign"), 0.0f),
                            parseFloat(props.get("yalign"), 0.0f),
                            hasXPos, hasYPos, hasXAlign, hasYAlign
                    ));
                }
            }
            return;
        }
        parent.addChild(child);
    }

    private static FlexBox buildFlexBox(Map<String, String> props) {
        FlexBox box = new FlexBox();
        FlexLayoutSolver.ContainerStyle style = box.getStyle();
        if (props.containsKey("direction")) {
            style.direction(FlexLayoutSolver.Direction.valueOf(cssEnum(props.get("direction"))));
        }
        if (props.containsKey("wrap")) {
            style.wrap(FlexLayoutSolver.Wrap.valueOf(cssEnum(props.get("wrap"))));
        }
        if (props.containsKey("justify")) {
            style.justifyContent(FlexLayoutSolver.Justify.valueOf(cssEnum(props.get("justify"))));
        }
        if (props.containsKey("align_items")) {
            style.alignItems(FlexLayoutSolver.Align.valueOf(cssEnum(props.get("align_items"))));
        }
        if (props.containsKey("align_content")) {
            style.alignContent(FlexLayoutSolver.AlignContent.valueOf(cssEnum(props.get("align_content"))));
        }
        float gap = parseFloat(props.get("gap"), 0.0f);
        style.gap(parseFloat(props.get("row_gap"), gap), parseFloat(props.get("column_gap"), gap));
        return box;
    }

    private static void applyFlexItemProperties(FlexLayoutSolver.ItemStyle style, Map<String, String> props) {
        if (props.containsKey("flex")) {
            String[] parts = props.get("flex").trim().split("\\s+");
            float grow = parseFloat(parts[0], 0.0f);
            float shrink = parts.length > 1 ? parseFloat(parts[1], 1.0f) : 1.0f;
            float basis = parts.length > 2 ? parseFlexBasis(parts[2]) : 0.0f;
            style.flex(grow, shrink, basis);
        }
        if (props.containsKey("flex_grow")) {
            style.grow(parseFloat(props.get("flex_grow"), 0.0f));
        }
        if (props.containsKey("flex_shrink")) {
            style.shrink(parseFloat(props.get("flex_shrink"), 1.0f));
        }
        if (props.containsKey("flex_basis")) {
            style.basis(parseFlexBasis(props.get("flex_basis")));
        }
        if (props.containsKey("align_self")) {
            style.alignSelf(FlexLayoutSolver.Align.valueOf(cssEnum(props.get("align_self"))));
        }
    }

    private static float parseFlexBasis(String raw) {
        String v = raw.trim().toLowerCase(Locale.ROOT);
        if ("auto".equals(v)) {
            return FlexLayoutSolver.AUTO;
        }
        return parseFloat(v.endsWith("px") ? v.substring(0, v.length() - 2) : v, 0.0f);
    }

    private static String cssEnum(String raw) {
        String v = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        return switch (v) {
            case "START" -> "FLEX_START";
            case "END" -> "FLEX_END";
            case "NORMAL" -> "STRETCH";
            default -> v;
        };
    }

    private static CssGridBox buildCssGridBox(Map<String, String> props) {
        CssGridBox box = new CssGridBox();
        GridLayoutSolver.Template template = box.getTemplate();
        if (props.containsKey("columns")) {
            template.columns(props.get("columns"));
        }
        if (props.containsKey("rows")) {
            template.rows(props.get("rows"));
        }
        if (props.containsKey("areas")) {
            template.areas(splitTemplateAreas(props.get("areas")));
        }
        if (props.containsKey("auto_columns") || props.containsKey("auto_rows")) {
            template.autoTracks(props.getOrDefault("auto_columns", "auto"), props.getOrDefault("auto_rows", "auto"));
        }
        float gap = parseFloat(props.get("gap"), 0.0f);
        template.gap(parseFloat(props.get("row_gap"), gap), parseFloat(props.get("column_gap"), gap));
        return box;
    }

    private static String[] splitTemplateAreas(String raw) {
        List<String> rows = new ArrayList<>();
        if (raw.indexOf('\'') >= 0 || raw.indexOf('"') >= 0) {
            Matcher m = Pattern.compile("['\"]([^'\"]*)['\"]").matcher(raw);
            while (m.find()) {
                rows.add(m.group(1));
            }
        } else {
            for (String row : raw.split("\\|")) {
                rows.add(row);
            }
        }
        return rows.toArray(new String[0]);
    }

    /** Bindet {@code keyframes "name":} an den umgebenden Knoten ({@code #1868}); Deckkraft wird direkt gesetzt. */
    private static void bindKeyframes(Screen screen, UiNode node, VJavaAst.ScreenItem item) {
        Map<String, String> props = item.properties();
        AnimationTrack track = new AnimationTrack(parseDouble(props.get("duration"), 1.0),
                AnimationTrack.LoopMode.valueOf(props.getOrDefault("loop", "none").toUpperCase(java.util.Locale.ROOT)),
                props.getOrDefault("easing", "linear"));
        for (VJavaAst.ScreenItem stop : item.children()) {
            double offset = parseDouble(stop.keyword().replace("%", ""), 0.0) / 100.0;
            stop.properties().forEach((name, value) -> track.key(offset, name, value));
        }
        AnimationTrack.Player player = new AnimationTrack.Player(track, AnimationTrack.Clock.valueOf(
                props.getOrDefault("clock", "game").toUpperCase(java.util.Locale.ROOT)));
        String name = item.primaryArg() != null ? item.primaryArg() : "default";
        screen.addKeyframePlayer(name, player);
        screen.addAnimator(dt -> {
            player.advance(dt);
            node.setAlpha((float) player.value(AnimationTrack.Property.OPACITY, node.getAlpha()));
        });
    }

    private static SpringTransitionEngine.TransitionSpec buildTransitionSpec(VJavaAst.ScreenItem item) {
        Map<String, String> props = item.properties();
        SpringTransitionEngine.SpringParams defaults = SpringTransitionEngine.SpringParams.DEFAULT;
        SpringTransitionEngine.TransitionSpec spec = new SpringTransitionEngine.TransitionSpec(
                new SpringTransitionEngine.SpringParams(
                        parseDouble(props.get("stiffness"), defaults.stiffness()),
                        parseDouble(props.get("damping"), defaults.damping()),
                        parseDouble(props.get("mass"), defaults.mass())
                )
        );
        for (VJavaAst.ScreenItem stateItem : item.children()) {
            SpringTransitionEngine.VisualState state = SpringTransitionEngine.VisualState.parse(stateItem.keyword());
            for (Map.Entry<String, String> e : stateItem.properties().entrySet()) {
                spec.set(state, e.getKey(), parseDouble(e.getValue(), 0.0));
            }
        }
        return spec;
    }

    private static VBox buildVBox(Map<String, String> props) {
        VBox box = new VBox();
        if (props.containsKey("spacing")) {
            box.setSpacing(parseFloat(props.get("spacing"), 0.0f));
        }
        if (props.containsKey("fill_width")) {
            box.setFillWidth(parseBoolean(props.get("fill_width"), false));
        }
        if (props.containsKey("xalign") && Math.abs(parseFloat(props.get("xalign"), 0.0f) - 0.5f) < 0.01f) {
            box.setAlignCenterX(true);
        }
        return box;
    }

    private static HBox buildHBox(Map<String, String> props) {
        HBox box = new HBox();
        if (props.containsKey("spacing")) {
            box.setSpacing(parseFloat(props.get("spacing"), 0.0f));
        }
        if (props.containsKey("yalign") && Math.abs(parseFloat(props.get("yalign"), 0.0f) - 0.5f) < 0.01f) {
            box.setAlignCenterY(true);
        }
        return box;
    }

    private static Grid buildGrid(String primaryArg, Map<String, String> props) {
        int cols = parseInt(props.get("cols"), 0);
        int rows = parseInt(props.get("rows"), 0);
        if (cols <= 0 && primaryArg != null && !primaryArg.isBlank()) {
            String[] parts = primaryArg.trim().split("\\s+");
            if (parts.length >= 1) {
                cols = parseInt(parts[0], 1);
            }
            if (parts.length >= 2) {
                rows = parseInt(parts[1], 0);
            }
        }
        Grid grid = new Grid(Math.max(1, cols), Math.max(0, rows));
        float spacing = parseFloat(props.get("spacing"), 0.0f);
        float hSpacing = parseFloat(props.get("xspacing"), spacing);
        float vSpacing = parseFloat(props.get("yspacing"), spacing);
        grid.setSpacing(hSpacing, vSpacing);
        return grid;
    }

    private static WindowBox buildWindowBox(String primaryArg, Map<String, String> props, ScriptRuntime runtime) {
        String rawTitle = props.getOrDefault("title", primaryArg != null ? primaryArg : "");
        return new WindowBox(interpolateText(rawTitle, runtime));
    }

    private static Viewport buildViewport(Map<String, String> props) {
        Viewport vp = new Viewport();
        String scrollbars = props.get("scrollbars");
        if (scrollbars != null && ("none".equalsIgnoreCase(scrollbars) || "false".equalsIgnoreCase(scrollbars))) {
            vp.setScrollbarVisible(false);
        }
        if (props.containsKey("yinitial")) {
            vp.setScrollY(parseFloat(props.get("yinitial"), 0.0f));
        }
        return vp;
    }

    private static VpGrid buildVpGrid(Map<String, String> props) {
        int cols = Math.max(1, parseInt(props.get("cols"), 2));
        float cellW = parseFloat(props.get("cell_width"), parseFloat(props.get("xsize"), 240.0f));
        float cellH = parseFloat(props.get("cell_height"), parseFloat(props.get("ysize"), 160.0f));
        VpGrid vpGrid = new VpGrid(cols, cellW, cellH);
        float spacing = parseFloat(props.get("spacing"), 0.0f);
        float hSpacing = parseFloat(props.get("xspacing"), spacing);
        float vSpacing = parseFloat(props.get("yspacing"), spacing);
        vpGrid.setSpacing(hSpacing, vSpacing);
        return vpGrid;
    }

    private static CurvedTextWidget buildCurvedText(String primaryArg, Map<String, String> props,
            ScriptRuntime runtime) {
        String raw = primaryArg != null ? primaryArg : props.getOrDefault("text", "");
        return new CurvedTextWidget(interpolateText(raw, runtime), props.get("path"))
                .setStyle(parseFloat(props.get("size"), TextWidget.DEFAULT_FONT_SIZE), props.get("color"));
    }

    private static TextWidget buildTextWidget(String primaryArg, Map<String, String> props, ScriptRuntime runtime) {
        String raw = primaryArg != null ? primaryArg : props.getOrDefault("text", "");
        TextWidget widget = new TextWidget(interpolateText(raw, runtime));
        if (props.containsKey("size")) {
            widget.setFontSize(parseFloat(props.get("size"), TextWidget.DEFAULT_FONT_SIZE));
        }
        if (props.containsKey("color")) {
            widget.setColorHex(props.get("color"));
        }
        if (props.containsKey("drop_shadow")) {
            widget.setDropShadow(parseBoolean(props.get("drop_shadow"), false));
        }
        if (props.containsKey("fade_overflow")) {
            widget.setOverflowFade(parseBoolean(props.get("fade_overflow"), false));
        }
        if (props.containsKey("cps")) {
            widget.setTypewriterCps(parseFloat(props.get("cps"), 0.0f));
        }
        return widget;
    }

    private static TextButton buildTextButton(
            String primaryArg,
            Map<String, String> props,
            ScriptRuntime runtime,
            Consumer<String> actionDispatcher
    ) {
        String label = interpolateText(primaryArg != null ? primaryArg : props.getOrDefault("text", ""), runtime);
        Runnable action = toActionRunnable(props.get("action"), actionDispatcher);
        TextButton btn = new TextButton(label, action);
        if (props.containsKey("selected")) {
            btn.setSelected(parseBoolean(props.get("selected"), false));
        }
        if (props.containsKey("size")) {
            btn.setFontSize(parseFloat(props.get("size"), TextButton.DEFAULT_FONT_SIZE));
        }
        return btn;
    }

    private static ImageButton buildImageButton(Map<String, String> props, Consumer<String> actionDispatcher) {
        String auto = props.get("auto");
        String idle = props.get("idle");
        String hover = props.get("hover");
        String disabled = props.getOrDefault("disabled", props.get("insensitive"));
        if (auto != null && !auto.isBlank()) {
            if (idle == null) {
                idle = auto.replace("%s", "idle");
            }
            if (hover == null) {
                hover = auto.replace("%s", "hover");
            }
            if (disabled == null) {
                disabled = auto.replace("%s", "insensitive");
            }
        }
        Runnable action = toActionRunnable(props.get("action"), actionDispatcher);
        ImageButton btn = new ImageButton(idle, hover, action);
        if (disabled != null) {
            btn.setDisabledPath(disabled);
        }
        btn.setMirrorOnRtl(Boolean.parseBoolean(props.get("mirrorOnRtl")));
        return btn;
    }

    private static Bar buildBar(Map<String, String> props, StateStore state) {
        ValueBinding binding = parseValueBinding(props.get("value"), props.get("range"), state);
        Bar bar = new Bar(binding.initialValue(), binding.max());
        if (props.containsKey("color")) {
            bar.setFillColorHex(props.get("color"));
        }
        return bar;
    }

    private static VBar buildVBar(Map<String, String> props, StateStore state) {
        ValueBinding binding = parseValueBinding(props.get("value"), props.get("range"), state);
        VBar vbar = new VBar(binding.initialValue(), binding.max());
        if (props.containsKey("color")) {
            vbar.setFillColorHex(props.get("color"));
        }
        return vbar;
    }

    private static Slider buildSlider(Map<String, String> props, Screen screen, StateStore state) {
        ValueBinding binding = parseValueBinding(props.get("value"), props.get("range"), state);
        float min = parseFloat(props.get("min"), 0.0f);
        Consumer<Float> onChanged = (state != null && binding.varName() != null)
                ? val -> state.set(binding.varName(), val)
                : null;
        BindingRateLimiter<Float> limiter = onChanged != null ? rateLimiter(props, screen, onChanged) : null;
        if (limiter != null) {
            onChanged = limiter::push;
        }
        Slider slider = new Slider(binding.initialValue(), min, binding.max(), onChanged);
        if (props.containsKey("step")) {
            slider.setStep(parseFloat(props.get("step"), 0.0f));
        }
        return slider;
    }

    private static TextInput buildTextInput(
            Map<String, String> props,
            Screen screen,
            StateStore state,
            Consumer<String> actionDispatcher
    ) {
        String varName = null;
        String initial = props.getOrDefault("default", "");
        String valExpr = props.get("value");
        if (valExpr != null) {
            Matcher m = VARIABLE_INPUT_PATTERN.matcher(valExpr.trim());
            if (m.matches()) {
                varName = m.group(1);
                if (state != null && state.has(varName)) {
                    initial = state.getString(varName, initial);
                }
            }
        }
        final String targetVar = varName;
        String actionExpr = props.get("action");
        boolean validated = isValidated(props);
        TextInput input = new TextInput(initial, submitted -> {
            if (state != null && targetVar != null) {
                state.set(targetVar, submitted);
            }
            if (validated && !screen.trySubmit()) {
                return;
            }
            if (actionDispatcher != null && actionExpr != null && !actionExpr.isBlank()) {
                actionDispatcher.accept(actionExpr);
            }
        });
        if (state != null && targetVar != null) {
            // Ein inzwischen vom State überschriebener Text wird nicht nachträglich zurückgeschrieben.
            BindingRateLimiter<String> limiter = rateLimiter(props, screen, text -> {
                if (text.equals(input.getText())) {
                    state.set(targetVar, text);
                }
            });
            input.setOnChanged(limiter != null ? limiter::push : text -> state.set(targetVar, text));
        }
        if (props.containsKey("length")) {
            input.setMaxLength(parseInt(props.get("length"), 0));
        }
        if (props.containsKey("allow")) {
            input.setAllowChars(props.get("allow"));
        }
        if (props.containsKey("placeholder")) {
            input.setPlaceholder(props.get("placeholder"));
        }
        return input;
    }

    /** Baut den Operator aus {@code debounce 250ms} bzw. {@code throttle 16ms} ({@code #1859}), sonst {@code null}. */
    private static <T> BindingRateLimiter<T> rateLimiter(Map<String, String> props, Screen screen, Consumer<T> sink) {
        String debounce = props.get("debounce");
        String millis = debounce != null ? debounce : props.get("throttle");
        if (millis == null) {
            return null;
        }
        long value = Long.parseLong(millis.trim().replaceFirst("ms$", ""));
        BindingRateLimiter<T> limiter = debounce != null
                ? BindingRateLimiter.debounce(value, sink)
                : BindingRateLimiter.throttle(value, sink);
        screen.addAnimator(limiter::update);
        screen.addFlush(limiter::flush);
        return limiter;
    }

    private static boolean isValidated(Map<String, String> props) {
        return parseBoolean(props.get("validate"), false) || parseBoolean(props.get("required"), false)
                || props.containsKey("pattern") || props.containsKey("min") || props.containsKey("max");
    }

    /** Verbindet ein Eingabefeld mit seiner Regelkette, {@code :invalid} und dem Meldungs-Slot ({@code #1858}). */
    private static void attachValidation(TextInput input, Map<String, String> props, Screen screen, StateStore state) {
        if (!isValidated(props)) {
            return;
        }
        FieldValidatorChain chain = new FieldValidatorChain();
        if (parseBoolean(props.get("required"), false)) {
            chain.required(props.getOrDefault("required_message", "Pflichtfeld"));
        }
        if (props.containsKey("pattern")) {
            chain.matches(props.get("pattern"), props.getOrDefault("pattern_message", "Ungültiges Format"));
        }
        if (props.containsKey("min") || props.containsKey("max")) {
            chain.range(parseDouble(props.get("min"), -Double.MAX_VALUE),
                    parseDouble(props.get("max"), Double.MAX_VALUE),
                    props.getOrDefault("range_message", "Außerhalb des Bereichs"));
        }
        String slot = props.get("error");
        Runnable sync = () -> {
            if (!input.getText().equals(chain.value())) {
                chain.validate(input.getText());
            }
            String message = chain.errorMessage();
            input.setInvalid(message != null);
            if (state != null && slot != null) {
                String shown = message != null ? message : "";
                if (!shown.equals(state.getString(slot, null))) {
                    state.set(slot, shown);
                }
            }
        };
        sync.run();
        screen.addBinding(sync);
        screen.addFormField(input.getId(), chain, sync);
    }

    /** Ein Button mit {@code submit true} löst seine Aktion nur bei gültigem Formular aus. */
    private static Consumer<String> submitDispatcher(
            Map<String, String> props, Screen screen, Consumer<String> actionDispatcher) {
        if (actionDispatcher == null || !parseBoolean(props.get("submit"), false)) {
            return actionDispatcher;
        }
        return action -> {
            if (screen.trySubmit()) {
                actionDispatcher.accept(action);
            }
        };
    }

    private static Hotspot buildHotspot(
            String primaryArg, Map<String, String> props, Consumer<String> actionDispatcher) {
        Rect2f rect = parseRect(primaryArg);
        Hotspot hs = new Hotspot(rect, toActionRunnable(props.get("action"), actionDispatcher));
        if (props.containsKey("hovered_color")) {
            hs.setHoveredColorHex(props.get("hovered_color"));
        }
        return hs;
    }

    private static Hotbar buildHotbar(String primaryArg, Map<String, String> props, StateStore state) {
        Rect2f rect = parseRect(primaryArg);
        ValueBinding binding = parseValueBinding(props.get("value"), props.get("range"), state);
        Supplier<Float> supplier = (state != null && binding.varName() != null)
                ? () -> (float) state.getDouble(binding.varName(), 0.0)
                : binding::initialValue;
        return new Hotbar(rect, supplier, binding.max());
    }

    private static Imagemap buildImagemap(Map<String, String> props) {
        return new Imagemap(props.get("ground"), props.get("hover"));
    }

    private static DragItem buildDragItem(String primaryArg, Map<String, String> props) {
        String id = props.getOrDefault("drag_name", primaryArg != null ? primaryArg : "drag");
        DragItem item = new DragItem(id, props.get("payload"));
        if (props.containsKey("draggable")) {
            item.setDraggable(parseBoolean(props.get("draggable"), true));
        }
        if (props.containsKey("droppable")) {
            item.setDropTarget(parseBoolean(props.get("droppable"), false));
        }
        if (props.containsKey("drop_target")) {
            item.setDropTarget(parseBoolean(props.get("drop_target"), false));
        }
        if (props.containsKey("snappable")) {
            item.setSnappable(parseBoolean(props.get("snappable"), true));
        }
        return item;
    }

    private static CustomDisplayableWidget buildCustomWidget(String primaryArg, ScriptRuntime runtime) {
        CustomDisplayable instance = instantiateCustomDisplayable(primaryArg, runtime);
        return new CustomDisplayableWidget(instance);
    }

    private static CustomDisplayable instantiateCustomDisplayable(String className, ScriptRuntime runtime) {
        if (className != null && !className.isBlank()) {
            String trimmed = className.trim();
            if (runtime != null && runtime.getCompiledBlocks() != null) {
                JavaBlockCompiler.CompiledProjectBlocks compiled = runtime.getCompiledBlocks();
                Optional<Class<?>> userCls = compiled.findUserType(trimmed);
                if (userCls.isPresent() && CustomDisplayable.class.isAssignableFrom(userCls.get())) {
                    try {
                        return (CustomDisplayable) userCls.get().getDeclaredConstructor().newInstance();
                    } catch (ReflectiveOperationException ignored) {
                    }
                }
            }
            try {
                Class<?> cls = Class.forName(trimmed);
                if (CustomDisplayable.class.isAssignableFrom(cls)) {
                    return (CustomDisplayable) cls.getDeclaredConstructor().newInstance();
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return new CustomDisplayable() {
            @Override
            public void update(double dt) {
            }

            @Override
            public void render(
                    de.swfdtf.graphics.RenderPipeline2D pipeline,
                    Rect2f bounds,
                    float alpha,
                    ColorMatrix4f colorMatrix
            ) {
            }
        };
    }

    /** {@code z-index} ({@code #1852}), Maßausdrücke ({@code #1855}) und {@code aspect-ratio} ({@code #1856}). */
    private static void applyCssProperties(UiNode node, Map<String, String> props) {
        String z = props.getOrDefault("z-index", props.get("z_index"));
        if (z != null) {
            node.setZIndex((int) parseFloat(z, 0.0f));
        }
        String width = props.getOrDefault("xsize", props.get("width"));
        String height = props.getOrDefault("ysize", props.get("height"));
        CssExpression w = CssExpression.isDynamic(width) ? CssExpression.parse(width) : null;
        CssExpression h = CssExpression.isDynamic(height) ? CssExpression.parse(height) : null;
        if (w != null || h != null) {
            node.setSizeExpressions(w, h);
        }
        String ratio = props.getOrDefault("aspect-ratio", props.get("aspect_ratio"));
        if (ratio != null) {
            node.setAspectRatio(UiCssSizes.parseRatio(ratio));
        }
    }

    private static void applyCommonProperties(UiNode node, Map<String, String> props) {
        if (props.containsKey("id")) {
            node.setId(props.get("id"));
        }
        if (props.containsKey("xsize") || props.containsKey("width")) {
            node.setPreferredWidth(parseFloat(props.getOrDefault("xsize", props.get("width")), 0.0f));
        }
        if (props.containsKey("ysize") || props.containsKey("height")) {
            node.setPreferredHeight(parseFloat(props.getOrDefault("ysize", props.get("height")), 0.0f));
        }
        applyCssProperties(node, props);
        if (props.containsKey("padding")) {
            applyPaddingProp(node, props.get("padding"));
        }
        if (props.containsKey("xpadding") || props.containsKey("ypadding")) {
            float xp = parseFloat(props.get("xpadding"), node.getPaddingLeft());
            float yp = parseFloat(props.get("ypadding"), node.getPaddingTop());
            node.setPadding(xp, yp);
        }
        if (props.containsKey("background") && !(node instanceof Imagemap)) {
            String bg = props.get("background");
            if (bg.startsWith("#")) {
                node.setBackgroundColorHex(bg);
            }
        }
        if (props.containsKey("border_color")) {
            node.setBorderColorHex(props.get("border_color"));
        }
        if (props.containsKey("border_thickness")) {
            node.setBorderThickness(parseFloat(props.get("border_thickness"), node.getBorderThickness()));
        }
        if (props.containsKey("corner_radius")) {
            node.setCornerRadius(parseFloat(props.get("corner_radius"), node.getCornerRadius()));
        }
        if (props.containsKey("alpha")) {
            node.setAlpha(parseFloat(props.get("alpha"), 1.0f));
        }
        if (props.containsKey("sensitive")) {
            node.setEnabled(parseBoolean(props.get("sensitive"), true));
        } else if (props.containsKey("enabled")) {
            node.setEnabled(parseBoolean(props.get("enabled"), true));
        }
        if (props.containsKey("tooltip")) {
            node.setTooltipText(props.get("tooltip"));
        }
    }

    private static GridBox buildGridBox(Map<String, String> props) {
        int cols = Math.max(1, parseInt(props.get("cols"), 3));
        GridBox box = new GridBox(cols);
        if (props.containsKey("spacing")) {
            box.setSpacing(parseFloat(props.get("spacing"), 8.0f));
        }
        if (props.containsKey("xspacing") || props.containsKey("yspacing")) {
            box.setSpacing(
                    parseFloat(props.getOrDefault("xspacing", props.get("spacing")), 8.0f),
                    parseFloat(props.getOrDefault("yspacing", props.get("spacing")), 8.0f)
            );
        }
        return box;
    }

    private static SelectBox buildSelectBox(Map<String, String> props, StateStore state) {
        SelectBox box = new SelectBox();
        String rawOpts = props.getOrDefault("options", "");
        List<String> opts = new ArrayList<>();
        for (String part : rawOpts.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                opts.add(trimmed);
            }
        }
        box.setOptions(opts);
        String varName = extractVariableName(props.get("value"));
        String defaultVal = props.getOrDefault("default", opts.isEmpty() ? "" : opts.get(0));
        if (state != null && varName != null) {
            if (!state.has(varName) && !defaultVal.isEmpty()) {
                state.set(varName, defaultVal);
            }
            box.setSelectedOption(state.getString(varName, defaultVal));
            box.setOnChanged(val -> state.set(varName, val));
        } else if (!defaultVal.isEmpty()) {
            box.setSelectedOption(defaultVal);
        }
        return box;
    }

    private static Checkbox buildCheckbox(String primaryArg, Map<String, String> props, StateStore state) {
        String label = props.getOrDefault("text", primaryArg != null ? primaryArg : "");
        Checkbox cb = new Checkbox(label);
        String varName = extractVariableName(props.get("value"));
        if (state != null && varName != null) {
            cb.setChecked(state.getBoolean(varName, false));
            cb.setOnChanged(val -> state.set(varName, val));
        }
        return cb;
    }

    private static ToggleSwitch buildToggleSwitch(String primaryArg, Map<String, String> props, StateStore state) {
        String label = props.getOrDefault("text", primaryArg != null ? primaryArg : "");
        ToggleSwitch ts = new ToggleSwitch(label);
        String varName = extractVariableName(props.get("value"));
        if (state != null && varName != null) {
            ts.setToggled(state.getBoolean(varName, false));
            ts.setOnChanged(val -> state.set(varName, val));
        }
        return ts;
    }

    private static TabPanel buildTabPanel(
            VJavaAst.ScreenItem item,
            Screen screen,
            ScriptRuntime runtime,
            Consumer<String> actionDispatcher
    ) {
        TabPanel panel = new TabPanel();
        for (VJavaAst.ScreenItem child : item.children()) {
            if ("tab".equalsIgnoreCase(child.keyword())) {
                String title = child.primaryArg() != null && !child.primaryArg().isBlank()
                        ? child.primaryArg()
                        : child.properties().getOrDefault("title", "Tab");
                VBox body = new VBox();
                body.setPadding(10.0f);
                body.setSpacing(6.0f);
                buildChildrenInto(body, child.children(), screen, runtime, actionDispatcher);
                panel.addTab(title, body);
            }
        }
        return panel;
    }

    private static String extractVariableName(String expr) {
        if (expr == null) {
            return null;
        }
        Matcher vm = VARIABLE_VALUE_PATTERN.matcher(expr.trim());
        if (vm.matches()) {
            return vm.group(1);
        }
        Matcher vim = VARIABLE_INPUT_PATTERN.matcher(expr.trim());
        if (vim.matches()) {
            return vim.group(1);
        }
        return null;
    }

    private static void applyPaddingProp(UiNode node, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String cleaned = raw.trim().replace("(", "").replace(")", "");
        String[] parts = cleaned.split("[,\\s]+");
        if (parts.length == 1) {
            node.setPadding(parseFloat(parts[0], 0.0f));
        } else if (parts.length == 2) {
            node.setPadding(parseFloat(parts[0], 0.0f), parseFloat(parts[1], 0.0f));
        } else if (parts.length >= 4) {
            node.setPadding(
                    parseFloat(parts[0], 0.0f),
                    parseFloat(parts[1], 0.0f),
                    parseFloat(parts[2], 0.0f),
                    parseFloat(parts[3], 0.0f)
            );
        }
    }

    private record ValueBinding(String varName, float initialValue, float max) {
    }

    private static ValueBinding parseValueBinding(String rawValue, String rawRange, StateStore state) {
        float fallbackMax = parseFloat(rawRange, 1.0f);
        if (rawValue == null || rawValue.isBlank()) {
            return new ValueBinding(null, 0.0f, Math.max(0.0001f, fallbackMax));
        }
        String trimmed = rawValue.trim();
        Matcher m = VARIABLE_VALUE_PATTERN.matcher(trimmed);
        if (m.matches()) {
            String varName = m.group(1);
            float max = m.group(2) != null ? parseFloat(m.group(2), fallbackMax) : fallbackMax;
            float current = (state != null && state.has(varName))
                    ? (float) state.getDouble(varName, 0.0)
                    : 0.0f;
            return new ValueBinding(varName, current, Math.max(0.0001f, max));
        }
        float lit = parseFloat(trimmed, 0.0f);
        return new ValueBinding(null, lit, Math.max(0.0001f, fallbackMax));
    }

    private static Rect2f parseRect(String raw) {
        if (raw == null || raw.isBlank()) {
            return new Rect2f(0.0f, 0.0f, 0.0f, 0.0f);
        }
        String cleaned = raw.trim().replace("(", "").replace(")", "");
        String[] parts = cleaned.split("[,\\s]+");
        if (parts.length < 4) {
            return new Rect2f(0.0f, 0.0f, 0.0f, 0.0f);
        }
        return new Rect2f(
                parseFloat(parts[0], 0.0f),
                parseFloat(parts[1], 0.0f),
                parseFloat(parts[2], 0.0f),
                parseFloat(parts[3], 0.0f)
        );
    }

    private static String interpolateText(String raw, ScriptRuntime runtime) {
        if (raw == null) {
            return "";
        }
        if (runtime == null) {
            // Vorschauen ohne Laufzeit: nur die eingebauten Engine-Werte ersetzen.
            return raw.contains("[engine.")
                    ? TextTagParser.interpolateVariables(raw, EngineVersion::textVariable) : raw;
        }
        StateStore state = runtime.getStateStore();
        if (runtime.hasGameCode()) {
            return TextTagParser.interpolateVariables(raw, runtime::textValue);
        }
        return TextTagParser.interpolateVariables(raw,
                key -> state.has(key) ? state.get(key) : EngineVersion.textVariable(key));
    }

    private static Runnable toActionRunnable(String actionExpr, Consumer<String> actionDispatcher) {
        if (actionExpr == null || actionExpr.isBlank()) {
            return null;
        }
        String trimmed = actionExpr.trim();
        return () -> {
            if (actionDispatcher != null) {
                actionDispatcher.accept(trimmed);
            }
        };
    }

    private static boolean evaluateConditionSafe(String expr, StateStore state, PersistentAccess persistent) {
        if (expr == null || expr.isBlank()) {
            return false;
        }
        try {
            return ConditionEvaluator.evaluateBoolean(expr, state, persistent);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static int parseGlfwKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return 0;
        }
        String norm = rawKey.trim().toUpperCase(Locale.ROOT);
        if (norm.startsWith("K_")) {
            norm = norm.substring(2);
        }
        return switch (norm) {
            case "ESCAPE", "ESC" -> GLFW.GLFW_KEY_ESCAPE;
            case "RETURN", "ENTER" -> GLFW.GLFW_KEY_ENTER;
            case "SPACE" -> GLFW.GLFW_KEY_SPACE;
            case "TAB" -> GLFW.GLFW_KEY_TAB;
            case "BACKSPACE" -> GLFW.GLFW_KEY_BACKSPACE;
            case "LEFT" -> GLFW.GLFW_KEY_LEFT;
            case "RIGHT" -> GLFW.GLFW_KEY_RIGHT;
            case "UP" -> GLFW.GLFW_KEY_UP;
            case "DOWN" -> GLFW.GLFW_KEY_DOWN;
            default -> (norm.length() == 1 && norm.charAt(0) >= 'A' && norm.charAt(0) <= 'Z')
                    ? GLFW.GLFW_KEY_A + (norm.charAt(0) - 'A')
                    : 0;
        };
    }

    private static float parseFloat(String raw, float fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Float.parseFloat(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static double parseDouble(String raw, double fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static int parseInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String raw, boolean fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(lower)) {
            return true;
        }
        if ("false".equals(lower)) {
            return false;
        }
        return fallback;
    }
}
