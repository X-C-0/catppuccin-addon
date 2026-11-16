package me.pindour.catppuccin.hud;

import me.pindour.catppuccin.api.render.shape.RoundedRect;
import me.pindour.catppuccin.api.render.style.Corners;
import me.pindour.catppuccin.api.text.RichText;
import me.pindour.catppuccin.gui.themes.catppuccin.CatppuccinGuiTheme;
import me.pindour.catppuccin.gui.themes.catppuccin.colors.CatppuccinColor;
import me.pindour.catppuccin.gui.themes.catppuccin.colors.ColorLinkRegistry;
import me.pindour.catppuccin.mixin.meteorclient.GuiRendererAccessor;
import me.pindour.catppuccin.renderer.text.CatppuccinTextRenderer;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.renderer.packer.TextureRegion;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

//? if >=1.21.10
import meteordevelopment.meteorclient.mixininterface.IGpuDevice;

import me.pindour.catppuccin.api.render.style.Shadow;

//? if >=1.21.10 {
import meteordevelopment.meteorclient.renderer.Texture;
//? } else {
/*import meteordevelopment.meteorclient.renderer.GL;
import meteordevelopment.meteorclient.utils.render.ByteTexture;
*///? }

public abstract class CatppuccinHudElement extends HudElement {
    private final CatppuccinTextRenderer textRenderer = new CatppuccinTextRenderer();

    protected Setting<Boolean> shadowEnabled;
    protected Setting<Integer> shadowBlur;
    protected Setting<Integer> shadowSpread;
    protected Setting<SettingColor> shadowColor;

    protected CatppuccinHudElement(HudElementInfo<?> info) {
        super(info);
    }

    @Override
    public void render(HudRenderer renderer) {
        if (GuiThemes.get() instanceof CatppuccinGuiTheme theme) {
            renderCatppuccin(renderer, theme);
            flushText(renderer, theme);
            onRenderEnd();
        }
    }

    /**
     * Called after the element and its text have been fully rendered.
     * Text is flushed here, so a clip pushed in {@link #renderCatppuccin}
     * must be popped in this hook for the text to be clipped as well.
     */
    protected void onRenderEnd() {}

    protected abstract void renderCatppuccin(HudRenderer renderer, CatppuccinGuiTheme theme);

    @Override
    public void remove() {
        for (SettingGroup group : settings) {
            for (Setting<?> setting : group) {
                if (setting instanceof ColorSetting colorSetting) {
                    ColorLinkRegistry.unlink(colorSetting);
                }
            }
        }

        super.remove();
    }

    // Rounded rendering

    protected void roundedBackground(double x, double y, double width, double height, Color fill, double radius) {
        roundedBackground(x, y, width, height, fill, radius, Shadow.none());
    }

    protected void roundedBackground(double x, double y, double width, double height, Color fill, double radius, Shadow shadow) {
        RoundedRect.get()
                .pos(x, y)
                .size(width, height)
                .radius(radius)
                .color(fill)
                .shadow(shadow)
                .render();
    }

    protected void roundedBackground(double x, double y, double width, double height, Color fill, double radius, Corners corners, Shadow shadow) {
        RoundedRect.get()
                .pos(x, y)
                .size(width, height)
                .radius((float) radius, corners)
                .color(fill)
                .shadow(shadow)
                .render();
    }

    // Background shadow

    protected void addBackgroundShadowSettings(SettingGroup group, Setting<Boolean> background) {
        shadowEnabled = group.add(new BoolSetting.Builder()
            .name("shadow")
            .description("Renders a shadow under the background.")
            .defaultValue(true)
            .visible(background::get)
            .build()
        );

        shadowBlur = group.add(new IntSetting.Builder()
            .name("shadow-blur")
            .description("Softness of the shadow edge.")
            .defaultValue(50)
            .sliderRange(0, 200)
            .visible(() -> background.get() && shadowEnabled.get())
            .build()
        );

        shadowSpread = group.add(new IntSetting.Builder()
            .name("shadow-spread")
            .description("Grows or shrinks the shadow size.")
            .defaultValue(-20)
            .sliderRange(-30, 30)
            .visible(() -> background.get() && shadowEnabled.get())
            .build()
        );

        shadowColor = group.add(new ColorSetting.Builder()
            .name("shadow-color")
            .description("Color of the shadow.")
            .defaultValue(Color.BLACK)
            .visible(() -> background.get() && shadowEnabled.get())
            .build()
        );
    }

    protected Shadow backgroundShadow() {
        return shadowEnabled.get()
                ? Shadow.of(0, 0, shadowBlur.get(), shadowSpread.get(), shadowColor.get())
                : Shadow.none();
    }

    // Text

    protected void text(CatppuccinGuiTheme theme, HudRenderer renderer, RichText text, double x, double y, Color color, boolean shadow) {
        if (isStyled(theme)) {
            textRenderer.text(text, x, y, color, theme, getScale());
        } else {
            renderer.text(text.getPlainText(), x, y, color, shadow, getScale());
        }
    }

    protected void flushText(HudRenderer renderer, CatppuccinGuiTheme theme) {
        //? if >=26.2 {
        if (renderer.graphics == null) return;
        textRenderer.render(renderer.graphics, theme, false);
        //? } else {
        /*textRenderer.render(theme, false);
        *///? }
    }

    protected double textWidth(CatppuccinGuiTheme theme, HudRenderer renderer, RichText text, boolean shadow) {
        if (isStyled(theme)) {
            return theme.richTextRenderer().getWidth(text) * getScale();
        }

        return renderer.textWidth(text.getPlainText(), shadow, getScale());
    }

    protected double textHeight(CatppuccinGuiTheme theme, HudRenderer renderer, boolean shadow) {
        if (isStyled(theme)) {
            return theme.richTextRenderer().getHeight(shadow) * getScale();
        }

        return renderer.textHeight(shadow, getScale());
    }

    // Other

    protected void icon(GuiTexture texture, double x, double y, double size, Color color) {
        TextureRegion region = texture.get(size, size);
        if (region == null) return;

        Renderer2D.TEXTURE.begin();
        Renderer2D.TEXTURE.texQuad(x, y, size, size, region, color);

        //? if >=1.21.11 {
        Texture atlas = GuiRendererAccessor.catppuccin$getGuiTexture();
        Renderer2D.TEXTURE.render("u_Texture", atlas.getTextureView(), atlas.getSampler());

        //? } elif >=1.21.10 {
        /*Texture atlas = GuiRendererAccessor.catppuccin$getGuiTexture();
        Renderer2D.TEXTURE.render("u_Texture", atlas.getTextureView());

        *///? } else {
        /*ByteTexture atlas = GuiRendererAccessor.catppuccin$getGuiTexture();
        GL.bindTexture(atlas.getId());
        Renderer2D.TEXTURE.render(null);
        *///? }
    }

    // HUD clip

    protected void pushHudClip(double x, double y, double width, double height) {
        int sx = (int) Math.floor(x);
        int sy = (int) Math.floor(Minecraft.getInstance().getWindow().getHeight() - y - height);
        int sw = (int) Math.ceil(width);
        int sh = (int) Math.ceil(height);

        //? if <=1.21.4
        //RenderSystem.enableScissor(sx, sy, sw, sh);
        //? if >=1.21.10
        ((IGpuDevice) RenderSystem.getDevice()).meteor$pushScissor(sx, sy, sw, sh);
    }

    protected void popHudClip() {
        //? if <=1.21.4
        //RenderSystem.disableScissor();
        //? if >=1.21.10
        ((IGpuDevice) RenderSystem.getDevice()).meteor$popScissor();
    }

    protected boolean isStyled(CatppuccinGuiTheme theme) {
        return theme != null && Hud.get().hasCustomFont() && theme.richTextRenderer() != null;
    }

    protected void linkColor(Setting<SettingColor> setting, CatppuccinColor color) {
        if (setting instanceof ColorSetting colorSetting) {
            ColorLinkRegistry.link(colorSetting, color);
        }
    }

    protected double getScale() {
        return Hud.get().getTextScale();
    }

    protected CatppuccinGuiTheme theme() {
        return GuiThemes.get() instanceof CatppuccinGuiTheme theme ? theme : null;
    }
}
