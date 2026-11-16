package me.pindour.catppuccin.hud.elements;

import me.pindour.catppuccin.api.icons.CatppuccinIcons;
import me.pindour.catppuccin.api.text.RichText;
import me.pindour.catppuccin.hud.CatppuccinHudElement;
import me.pindour.catppuccin.hud.CatppuccinHudRegistry;
import me.pindour.catppuccin.gui.themes.catppuccin.CatppuccinGuiTheme;
import me.pindour.catppuccin.gui.themes.catppuccin.colors.CatppuccinColor;
import me.pindour.catppuccin.gui.utils.CatppuccinStarscriptTextBoxRenderer;
import me.pindour.catppuccin.utils.ColorUtils;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
//? if >=1.21.10 {
import org.meteordev.starscript.Section;
import org.meteordev.starscript.Script;
import org.meteordev.starscript.compiler.Compiler;
import org.meteordev.starscript.compiler.Parser;
import org.meteordev.starscript.utils.StarscriptError;
//? } else {
/*import meteordevelopment.starscript.Section;
import meteordevelopment.starscript.Script;
import meteordevelopment.starscript.compiler.Compiler;
import meteordevelopment.starscript.compiler.Parser;
import meteordevelopment.starscript.utils.StarscriptError;
*///? }

import java.util.ArrayList;
import java.util.List;

public class CatppuccinTextHud extends CatppuccinHudElement {
    public static final HudElementInfo<CatppuccinTextHud> INFO = new HudElementInfo<>(CatppuccinHudRegistry.GROUP, "catppuccin-text", "Displays arbitrary text with Starscript.", CatppuccinTextHud::new);

    public static final HudElementInfo<CatppuccinTextHud>.Preset WATERMARK;
    public static final HudElementInfo<CatppuccinTextHud>.Preset FPS;
    public static final HudElementInfo<CatppuccinTextHud>.Preset TPS;
    public static final HudElementInfo<CatppuccinTextHud>.Preset PING;
    public static final HudElementInfo<CatppuccinTextHud>.Preset SPEED;
    public static final HudElementInfo<CatppuccinTextHud>.Preset POSITION;
    public static final HudElementInfo<CatppuccinTextHud>.Preset SERVER;
    public static final HudElementInfo<CatppuccinTextHud>.Preset REAL_TIME;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgBackground = settings.createGroup("Background");
    private final SettingGroup sgBgShadow = settings.createGroup("Background Shadow");
    private final SettingGroup sgScale = settings.createGroup("Scale");

    private double originalWidth, originalHeight;
    private boolean needsCompile, recalculateSize;

    private int timer;

    // General

    public final Setting<String> text = sgGeneral.add(new StringSetting.Builder()
        .name("text")
        .description("Text to display with Starscript.")
        .defaultValue(MeteorClient.NAME)
        .onChanged(ignored -> recompile())
        .wide()
        .renderer(CatppuccinStarscriptTextBoxRenderer.class)
        .build()
    );

    public final Setting<Integer> updateDelay = sgGeneral.add(new IntSetting.Builder()
        .name("update-delay")
        .description("Update delay in ticks.")
        .defaultValue(4)
        .onChanged(integer -> {
            if (timer > integer) timer = integer;
        })
        .min(0)
        .build()
    );

    public final Setting<Boolean> shadow = sgGeneral.add(new BoolSetting.Builder()
        .name("text-shadow")
        .description("Renders shadow behind text.")
        .defaultValue(false)
        .onChanged(ignored -> recalculateSize = true)
        .build()
    );

    public final Setting<Integer> padding = sgGeneral.add(new IntSetting.Builder()
        .name("padding")
        .description("How much space to add around the text.")
        .defaultValue(5)
        .onChanged(integer -> super.setSize(originalWidth + integer * 2, originalHeight + integer * 2))
        .min(0)
        .sliderMax(12)
        .build()
    );

    public final Setting<SettingColor> textColor = sgGeneral.add(new ColorSetting.Builder()
        .name("text-color")
        .description("Color of the text. Accent parts use the theme's accent color.")
        .defaultValue(new SettingColor())
        .build()
    );

    // Background

    public final Setting<Boolean> background = sgBackground.add(new BoolSetting.Builder()
        .name("background")
        .description("Displays a rounded background.")
        .defaultValue(true)
        .build()
    );

    public final Setting<SettingColor> backgroundColor = sgBackground.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Color used for the background.")
        .visible(background::get)
        .defaultValue(new SettingColor())
        .build()
    );

    public final Setting<Double> backgroundOpacity = sgBackground.add(new DoubleSetting.Builder()
        .name("background-opacity")
        .description("Opacity multiplier of the background.")
        .visible(background::get)
        .defaultValue(0.75)
        .sliderRange(0, 1)
        .build()
    );

    public final Setting<Integer> radius = sgBackground.add(new IntSetting.Builder()
        .name("radius")
        .description("Corner radius of the background.")
        .visible(background::get)
        .defaultValue(6)
        .sliderRange(0, 25)
        .build()
    );

    // Scale

    public final Setting<Boolean> customScale = sgScale.add(new BoolSetting.Builder()
        .name("custom-scale")
        .description("Applies a custom scale to this hud element.")
        .defaultValue(false)
        .onChanged(ignored -> recalculateSize = true)
        .build()
    );

    public final Setting<Double> scale = sgScale.add(new DoubleSetting.Builder()
        .name("scale")
        .description("Custom scale.")
        .visible(customScale::get)
        .defaultValue(1)
        .onChanged(ignored -> recalculateSize = true)
        .min(0.5)
        .sliderRange(0.5, 3)
        .build()
    );

    private Script script;
    private Section section;

    private boolean firstTick = true;
    private boolean empty = false;

    static {
        WATERMARK = addPreset("Watermark", ":catppuccin: {meteor.name} #1{meteor.version}");
        FPS = addPreset("FPS", ":gauge: #1{fps}", 0);
        TPS = addPreset("TPS", ":stopwatch: #1{round(server.tps, 1)}");
        PING = addPreset("Ping", ":signal: #1{ping}");
        SPEED = addPreset("Speed", ":movement: #1{round(player.speed, 1)}", 0);
        POSITION = addPreset("Position", ":map_point: #1{floor(camera.pos.x)}, {floor(camera.pos.y)}, {floor(camera.pos.z)}", 0);
        SERVER = addPreset("Server", ":server: #1{server}");
        REAL_TIME = addPreset("Real time", ":clock: #1{time}");
    }

    public CatppuccinTextHud() {
        super(INFO);

        linkColor(textColor, CatppuccinColor.Text);
        linkColor(backgroundColor, CatppuccinColor.Mantle);

        addBackgroundShadowSettings(sgBgShadow, background);

        needsCompile = true;
    }

    private void recompile() {
        firstTick = true;
        needsCompile = true;
    }

    @Override
    public void setSize(double width, double height) {
        this.originalWidth = width;
        this.originalHeight = height;
        super.setSize(width + padding.get() * 2, height + padding.get() * 2);
    }

    @Override
    public void tick(HudRenderer renderer) {
        if (recalculateSize) {
            calculateSize(renderer);
            recalculateSize = false;
        }

        if (timer <= 0) {
            runTick(renderer);
            timer = updateDelay.get();
        } else timer--;
    }

    private void runTick(HudRenderer renderer) {
        if (needsCompile) {
            Parser.Result result = Parser.parse(text.get());

            if (result.hasErrors()) {
                script = null;
                section = new Section(0, result.errors.getFirst().toString());
                calculateSize(renderer);
            } else script = Compiler.compile(result);

            needsCompile = false;
        }

        if (script != null) {
            try {
                section = MeteorStarscript.ss.run(script);
                calculateSize(renderer);
            } catch (StarscriptError error) {
                section = new Section(0, error.getMessage());
                calculateSize(renderer);
            }
        }

        firstTick = false;
    }

    private void calculateSize(HudRenderer renderer) {
        CatppuccinGuiTheme theme = theme();

        double width = 0;
        double height = 0;

        if (section != null && !section.toString().isBlank()) {
            for (Section s = section; s != null; s = s.next) {
                width += partsWidth(theme, renderer, parseParts(s.text));
            }

            height = textHeight(theme, renderer, shadow.get());
        }

        if (width != 0) {
            setSize(width, height);
            empty = false;
        } else {
            setSize(100, textHeight(theme, renderer, shadow.get()));
            empty = true;
        }
    }

    @Override
    protected void renderCatppuccin(HudRenderer renderer, CatppuccinGuiTheme theme) {
        if (firstTick) runTick(renderer);

        if (section == null) return;

        if (empty && isInEditor()) {
            renderer.line(x, y, x + getWidth(), y + getHeight(), Color.GRAY);
            renderer.line(x, y + getHeight(), x + getWidth(), y, Color.GRAY);
            return;
        }

        double pad = padding.get();

        if (background.get()) {
            roundedBackground(x, y, getWidth(), getHeight(), backgroundFill(), radius.get(), backgroundShadow());
        }

        double textX = x + pad;
        double textY = y + pad;

        for (Section s = section; s != null; s = s.next) {
            Color color = sectionColor(s.index);

            for (Object part : parseParts(s.text)) {
                if (part instanceof TextPart(String t)) {
                    RichText rich = RichText.of(t).shadowIf(shadow.get());
                    text(theme, renderer, rich, textX, textY, color, shadow.get());
                    textX += textWidth(theme, renderer, rich, shadow.get());
                } else if (part instanceof IconPart(GuiTexture texture)) {
                    double size = textHeight(theme, renderer, false);
                    double iconY = textY + (textHeight(theme, renderer, shadow.get()) - size) / 2;

                    icon(texture, textX, iconY, size, color);
                    textX += size;
                }
            }
        }
    }

    @Override
    public void onFontChanged() {
        recalculateSize = true;
    }

    @Override
    protected double getScale() {
        return customScale.get() ? scale.get() : Hud.get().getTextScale();
    }

    private Color backgroundFill() {
        Color color = backgroundColor.get();
        return ColorUtils.withAlpha(color, (int) (color.a * backgroundOpacity.get()));
    }

    // Icon parts

    private record TextPart(String text) {}
    private record IconPart(GuiTexture texture) {}

    /**
     * Splits a section into text and icon parts using the {@code :name:} syntax. Only names
     * registered in {@link CatppuccinIcons} become icons, anything else stays literal text.
     */
    private static List<Object> parseParts(String text) {
        List<Object> parts = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        int i = 0;

        while (i < text.length()) {
            if (text.charAt(i) == ':') {
                int end = text.indexOf(':', i + 1);

                if (end != -1) {
                    GuiTexture icon = CatppuccinIcons.getIcon(text.substring(i + 1, end));

                    if (icon != null) {
                        if (!sb.isEmpty()) {
                            parts.add(new TextPart(sb.toString()));
                            sb.setLength(0);
                        }

                        parts.add(new IconPart(icon));
                        i = end + 1;
                        continue;
                    }
                }
            }

            sb.append(text.charAt(i));
            i++;
        }

        if (!sb.isEmpty()) parts.add(new TextPart(sb.toString()));
        return parts;
    }

    private double partsWidth(CatppuccinGuiTheme theme, HudRenderer renderer, List<Object> parts) {
        double width = 0;

        for (Object part : parts) {
            if (part instanceof TextPart(String t)) {
                width += textWidth(theme, renderer, RichText.of(t).shadowIf(shadow.get()), shadow.get());
            } else if (part instanceof IconPart) {
                width += textHeight(theme, renderer, false);
            }
        }

        return width;
    }

    private Color sectionColor(int i) {
        List<SettingColor> colors = Hud.get().textColors.get();
        return (i >= 0 && i < colors.size()) ? colors.get(i) : textColor.get();
    }

    private static HudElementInfo<CatppuccinTextHud>.Preset addPreset(String title, String text, int updateDelay) {
        return INFO.addPreset(title, textHud -> {
            if (text != null) textHud.text.set(text);
            if (updateDelay != -1) textHud.updateDelay.set(updateDelay);
        });
    }

    private static HudElementInfo<CatppuccinTextHud>.Preset addPreset(String title, String text) {
        return addPreset(title, text, -1);
    }
}
