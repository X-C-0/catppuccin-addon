package me.pindour.catppuccin.hud.elements;

import me.pindour.catppuccin.api.animation.Animation;
import me.pindour.catppuccin.api.animation.Direction;
import me.pindour.catppuccin.api.animation.Easing;
import me.pindour.catppuccin.api.icons.CatppuccinIcons;
import me.pindour.catppuccin.api.render.style.Corners;
import me.pindour.catppuccin.api.render.style.Shadow;
import me.pindour.catppuccin.api.text.RichText;
import me.pindour.catppuccin.hud.CatppuccinHudElement;
import me.pindour.catppuccin.hud.CatppuccinHudRegistry;
import me.pindour.catppuccin.gui.themes.catppuccin.CatppuccinGuiTheme;
import me.pindour.catppuccin.gui.themes.catppuccin.icons.CatppuccinBuiltinIcons;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import me.pindour.catppuccin.gui.themes.catppuccin.colors.CatppuccinColor;
import me.pindour.catppuccin.utils.ColorUtils;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.Alignment;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CatppuccinActiveModules extends CatppuccinHudElement {
    public static final HudElementInfo<CatppuccinActiveModules> INFO = new HudElementInfo<>(CatppuccinHudRegistry.GROUP, "catppuccin-active-modules", "Displays your active modules.", CatppuccinActiveModules::new);

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgLayout = settings.createGroup("Layout");
    private final SettingGroup sgAnimation = settings.createGroup("Animation");
    private final SettingGroup sgColor = settings.createGroup("Color");
    private final SettingGroup sgScale = settings.createGroup("Scale");
    private final SettingGroup sgBackground = settings.createGroup("Background");
    private final SettingGroup sgBgShadow = settings.createGroup("Background Shadow");

    // General

    private final Setting<Boolean> activeInfo = sgGeneral.add(new BoolSetting.Builder()
        .name("module-info")
        .description("Shows info from the module next to the name in the active modules list.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> categoryIcon = sgGeneral.add(new BoolSetting.Builder()
        .name("category-icon")
        .description("Shows the module's category icon after its name and info.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> accentStrip = sgGeneral.add(new BoolSetting.Builder()
        .name("accent-strip")
        .description("Shows an accent colored strip at the right edge of each line.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> showKeybind = sgGeneral.add(new BoolSetting.Builder()
        .name("show-keybind")
        .description("Shows the module's keybind next to its name.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> shadow = sgGeneral.add(new BoolSetting.Builder()
        .name("text-shadow")
        .description("Renders shadow behind text.")
        .defaultValue(false)
        .build()
    );

    private final Setting<List<Module>> hiddenModules = sgGeneral.add(new ModuleListSetting.Builder()
        .name("hidden-modules")
        .description("Which modules not to show in the list.")
        .build()
    );

    // Layout

    private final Setting<Sort> sort = sgLayout.add(new EnumSetting.Builder<Sort>()
        .name("sort")
        .description("How to sort active modules.")
        .defaultValue(Sort.Biggest)
        .build()
    );

    private final Setting<Alignment> alignment = sgLayout.add(new EnumSetting.Builder<Alignment>()
        .name("alignment")
        .description("Horizontal alignment.")
        .defaultValue(Alignment.Auto)
        .build()
    );

    private final Setting<Integer> horizontalPadding = sgLayout.add(new IntSetting.Builder()
        .name("horizontal-padding")
        .description("How much horizontal space to add around each module line.")
        .defaultValue(8)
        .min(0)
        .sliderMax(16)
        .build()
    );

    private final Setting<Integer> verticalPadding = sgLayout.add(new IntSetting.Builder()
        .name("vertical-padding")
        .description("How much vertical space to add around each module line.")
        .defaultValue(4)
        .min(0)
        .sliderMax(16)
        .build()
    );

    private final Setting<Integer> spacing = sgLayout.add(new IntSetting.Builder()
        .name("spacing")
        .description("Vertical space between module lines.")
        .defaultValue(2)
        .min(0)
        .sliderMax(12)
        .build()
    );

    // Animation

    private final Setting<Easing> easing = sgAnimation.add(new EnumSetting.Builder<Easing>()
        .name("animation-type")
        .description("Easing of the module show/hide and move animations.")
        .defaultValue(Easing.QUAD_OUT)
        .onChanged(value -> rebuildRowAnimations())
        .build()
    );

    private final Setting<Integer> animationDuration = sgAnimation.add(new IntSetting.Builder()
        .name("animation-duration")
        .description("Duration of the module animations in milliseconds.")
        .defaultValue(300)
        .min(50)
        .sliderRange(50, 1000)
        .onChanged(value -> rebuildRowAnimations())
        .build()
    );

    // Color

    private final Setting<Boolean> coloredModules = sgColor.add(new BoolSetting.Builder()
        .name("colored-modules")
        .description("Uses the module's own color instead of the text color.")
        .defaultValue(false)
        .build()
    );

    private final Setting<SettingColor> textColor = sgColor.add(new ColorSetting.Builder()
        .name("text-color")
        .description("Color of module names.")
        .visible(() -> !coloredModules.get())
        .defaultValue(new SettingColor())
        .build()
    );

    private final Setting<SettingColor> infoColor = sgColor.add(new ColorSetting.Builder()
        .name("info-color")
        .description("Color of module info text.")
        .defaultValue(new SettingColor())
        .build()
    );

    // Scale

    private final Setting<Boolean> customScale = sgScale.add(new BoolSetting.Builder()
        .name("custom-scale")
        .description("Applies a custom scale to this hud element.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Double> scale = sgScale.add(new DoubleSetting.Builder()
        .name("scale")
        .description("Custom scale.")
        .visible(customScale::get)
        .defaultValue(1)
        .min(0.5)
        .sliderRange(0.5, 3)
        .build()
    );

    // Background

    private final Setting<Boolean> background = sgBackground.add(new BoolSetting.Builder()
        .name("background")
        .description("Displays a rounded background behind each module line.")
        .defaultValue(true)
        .build()
    );

    private final Setting<SettingColor> backgroundColor = sgBackground.add(new ColorSetting.Builder()
        .name("background-color")
        .description("Color used for the background.")
        .visible(background::get)
        .defaultValue(new SettingColor())
        .build()
    );

    private final Setting<Double> backgroundOpacity = sgBackground.add(new DoubleSetting.Builder()
        .name("background-opacity")
        .description("Opacity multiplier of the background.")
        .visible(background::get)
        .defaultValue(0.75)
        .sliderRange(0, 1)
        .build()
    );

    private final Setting<Integer> radius = sgBackground.add(new IntSetting.Builder()
        .name("radius")
        .description("Corner radius of each line's background.")
        .visible(background::get)
        .defaultValue(6)
        .sliderRange(0, 25)
        .build()
    );

    /**
     * One rendered line. {@code presence} animates the slide out of/into the strip,
     * {@code move} animates gliding between row positions (in row units).
     */
    private static class Row {
        final Module module;
        Animation presence;
        Animation move;
        double yFrom, yTo;
        boolean leaving;

        Row(Module module, Easing easing, int duration, double yTo) {
            this.module = module;
            this.presence = new Animation(easing, duration);
            this.move = new Animation(easing, duration);
            this.presence.start();
            this.yFrom = this.yTo = yTo;
        }

        void rebuildAnimations(Easing easing, int duration) {
            boolean presenceRunning = presence.isRunning();
            double presenceProgress = presence.getProgress();

            presence = new Animation(easing, duration);
            if (presenceRunning) {
                presence.start(leaving ? Direction.BACKWARDS : Direction.FORWARDS);
            } else {
                presence.finishedAt(presenceProgress >= 1 ? Direction.FORWARDS : Direction.BACKWARDS);
            }

            boolean moveRunning = move.isRunning();
            move = new Animation(easing, duration);
            if (moveRunning) move.start();
        }

        double y() {
            return yFrom + (yTo - yFrom) * move.getProgress();
        }

        boolean animating() {
            return presence.isRunning() || move.isRunning();
        }
    }

    private final LinkedHashMap<Module, Row> rows = new LinkedHashMap<>();
    private boolean firstTick = true;
    private boolean clipPushed;

    public CatppuccinActiveModules() {
        super(INFO);

        linkColor(textColor, CatppuccinColor.Text);
        linkColor(infoColor, CatppuccinColor.Subtext0);
        linkColor(backgroundColor, CatppuccinColor.Mantle);

        addBackgroundShadowSettings(sgBgShadow, background);
    }

    private void rebuildRowAnimations() {
        for (Row row : rows.values()) {
            row.rebuildAnimations(easing.get(), animationDuration.get());
        }
    }

    @Override
    public void tick(HudRenderer renderer) {
        List<Module> active = new ArrayList<>();
        for (Module module : Modules.get().getActive()) {
            if (!hiddenModules.get().contains(module)) active.add(module);
        }

        CatppuccinGuiTheme theme = theme();

        active.sort((e1, e2) -> switch (sort.get()) {
            case Alphabetical -> e1.title.compareTo(e2.title);
            case Biggest -> Double.compare(moduleWidth(theme, renderer, e2), moduleWidth(theme, renderer, e1));
            case Smallest -> Double.compare(moduleWidth(theme, renderer, e1), moduleWidth(theme, renderer, e2));
        });

        // Leaving rows glide away in place, finished ones are dropped.
        rows.values().removeIf(row -> {
            boolean isActive = active.contains(row.module);

            if (isActive && row.leaving) {
                row.leaving = false;
                row.presence.reverse();

            } else if (!isActive && !row.leaving) {
                row.leaving = true;
                row.presence.reverse();
            }

            return !isActive && !row.presence.isRunning() && row.presence.getProgress() <= 0;
        });

        for (int i = 0; i < active.size(); i++) {
            Module module = active.get(i);
            Row row = rows.get(module);

            if (row == null) {
                row = new Row(module, easing.get(), animationDuration.get(), i);

                if (firstTick)
                    row.presence.finishedAt(Direction.FORWARDS);

                rows.put(module, row);

            } else {
                if (row.yTo != i) {
                    row.yFrom = row.y();
                    row.yTo = i;
                    row.move.start();

                } else if (!row.move.isRunning() && row.move.getProgress() >= 1) {
                    row.yFrom = row.yTo; // snap finished moves so the element doesn't keep a phantom row
                }
            }
        }

        firstTick = false;

        if (rows.isEmpty()) {
            if (isInEditor()) {
                setSize(
                    textWidth(theme, renderer, RichText.of("Active Modules"), shadow.get()),
                    textHeight(theme, renderer, shadow.get())
                );
            }
            return;
        }

        double padH = horizontalPadding.get() * 2;
        double padV = verticalPadding.get() * 2;
        double lineH = textHeight(theme, renderer, shadow.get()) + padV;
        double width = 0;
        double maxRow = 0;

        for (Row row : rows.values()) {
            width = Math.max(width, moduleWidth(theme, renderer, row.module));
            maxRow = Math.max(maxRow, Math.max(row.yFrom, row.yTo));
        }

        int occupied = (int) maxRow + 1;
        double height = occupied * lineH + spacing.get() * (occupied - 1);

        setSize(width + padH, height);
    }

    @Override
    protected void renderCatppuccin(HudRenderer renderer, CatppuccinGuiTheme theme) {
        if (rows.isEmpty()) {
            if (isInEditor()) {
                text(theme, renderer, RichText.of("Active Modules").shadowIf(shadow.get()), x, y, textColor.get(), shadow.get());
            }
            return;
        }

        double padH = horizontalPadding.get();
        double padV = verticalPadding.get();
        double lineH = textHeight(theme, renderer, shadow.get()) + padV * 2;
        double h = textHeight(theme, renderer, shadow.get());
        double step = lineH + spacing.get();

        boolean animating = false;
        for (Row row : rows.values()) {
            if (row.animating()) {
                animating = true;
                break;
            }
        }

        List<Row> renderList = new ArrayList<>(rows.values());
        renderList.sort(Comparator.comparingDouble(Row::y));

        if (animating) {
            double margin = background.get() && shadowEnabled.get()
                ? shadowBlur.get() + Math.abs(shadowSpread.get())
                : 0;

            // Shadow pass: wide clip (right margin too), so shadows aren't cut at the element edge.
            pushHudClip(x - margin, y - margin, getWidth() + margin * 2, getHeight() + margin * 2);
            Color shadowOnlyFill = ColorUtils.withAlpha(backgroundColor.get(), 0);
            for (Row row : renderList) {
                renderRowBackground(theme, renderer, row, padH, lineH, step, shadowOnlyFill, backgroundShadow());
            }
            popHudClip();

            // Fill pass: tight clip (right edge flush) hides the sliding content.
            pushHudClip(x - margin, y - margin, getWidth() + margin, getHeight() + margin * 2);
            clipPushed = true;

            Color fill = ColorUtils.withAlpha(backgroundColor.get(), backgroundOpacity.get());
            for (Row row : renderList) {
                renderRowBackground(theme, renderer, row, padH, lineH, step, fill, Shadow.none());
                renderRowContent(theme, renderer, row, padH, padV, lineH, h, step);
            }
        } else {
            Color fill = ColorUtils.withAlpha(backgroundColor.get(), backgroundOpacity.get());
            for (Row row : renderList) {
                renderRowBackground(theme, renderer, row, padH, lineH, step, fill, backgroundShadow());
                renderRowContent(theme, renderer, row, padH, padV, lineH, h, step);
            }
        }
    }

    private void renderRowBackground(CatppuccinGuiTheme theme, HudRenderer renderer, Row row,
                                     double padH, double lineH, double step, Color fill, Shadow bgShadow) {
        if (!background.get()) return;

        double slide = (1 - row.presence.getProgress()) * getWidth();
        double lineY = y + row.y() * step;
        double width = moduleWidth(theme, renderer, row.module);
        double lineX = x + alignX(width + padH * 2, alignment.get());
        double r = radius.get();

        if (accentStrip.get()) {
            roundedBackground(lineX + slide, lineY, width + padH * 2, lineH, fill, r, Corners.LEFT, bgShadow);
        } else {
            roundedBackground(lineX + slide, lineY, width + padH * 2, lineH, fill, r, bgShadow);
        }
    }

    private void renderRowContent(CatppuccinGuiTheme theme, HudRenderer renderer, Row row,
                                  double padH, double padV, double lineH, double h, double step) {
        double slide = (1 - row.presence.getProgress()) * getWidth();
        double lineY = y + row.y() * step;
        double width = moduleWidth(theme, renderer, row.module);
        double lineX = x + alignX(width + padH * 2, alignment.get());

        renderModule(theme, renderer, row.module, lineX + padH + slide, lineY + padV);

        if (accentStrip.get()) {
            double stripW = Math.max(2, h / 6);
            renderer.quad(lineX + width + padH * 2 - stripW, lineY, stripW, lineH, theme.accentColor());
        }
    }

    @Override
    protected void onRenderEnd() {
        if (clipPushed) {
            popHudClip();
            clipPushed = false;
        }
    }

    private void renderModule(CatppuccinGuiTheme theme, HudRenderer renderer, Module module, double x, double y) {
        Color color = coloredModules.get() ? module.color : textColor.get();

        RichText title = RichText.of(module.title).shadowIf(shadow.get());
        text(theme, renderer, title, x, y, color, shadow.get());

        double textLength = textWidth(theme, renderer, title, shadow.get());

        if (showKeybind.get() && module.keybind.isSet()) {
            RichText keybind = RichText.of(" [" + module.keybind + "]").shadowIf(shadow.get());
            text(theme, renderer, keybind, x + textLength, y, infoColor.get(), shadow.get());
            textLength += textWidth(theme, renderer, keybind, shadow.get());
        }

        if (activeInfo.get()) {
            String info = module.getInfoString();
            if (info != null) {
                RichText infoText = RichText.of(" " + info).shadowIf(shadow.get());
                text(theme, renderer, infoText, x + textLength, y, infoColor.get(), shadow.get());
                textLength += textWidth(theme, renderer, infoText, shadow.get());
            }
        }

        if (categoryIcon.get()) {
            double h = textHeight(theme, renderer, shadow.get());
            GuiTexture icon = CatppuccinIcons.getCategoryIcon(module.category.name);
            icon(icon != null ? icon : CatppuccinBuiltinIcons.QUESTION_MARK.texture(), x + textLength + h / 4, y, h, textColor.get());
        }
    }

    private double moduleWidth(CatppuccinGuiTheme theme, HudRenderer renderer, Module module) {
        double width = textWidth(theme, renderer, RichText.of(module.title).shadowIf(shadow.get()), shadow.get());

        if (showKeybind.get() && module.keybind.isSet()) {
            width += textWidth(theme, renderer, RichText.of(" [" + module.keybind + "]").shadowIf(shadow.get()), shadow.get());
        }

        if (activeInfo.get()) {
            String info = module.getInfoString();
            if (info != null) {
                width += textWidth(theme, renderer, RichText.of(" " + info).shadowIf(shadow.get()), shadow.get());
            }
        }

        double h = textHeight(theme, renderer, shadow.get());
        if (categoryIcon.get()) width += h / 4 + h;
        if (accentStrip.get()) width += Math.max(2, h / 6);

        return width;
    }

    @Override
    protected double getScale() {
        return customScale.get() ? scale.get() : Hud.get().getTextScale();
    }

    public enum Sort {
        Alphabetical,
        Biggest,
        Smallest
    }
}
