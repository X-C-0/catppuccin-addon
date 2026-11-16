package me.pindour.catppuccin.renderer.text;

import me.pindour.catppuccin.api.text.FontStyle;
import me.pindour.catppuccin.api.text.RichText;
import me.pindour.catppuccin.api.text.RichTextSegment;
import me.pindour.catppuccin.gui.themes.catppuccin.CatppuccinGuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderOperation;
import meteordevelopment.meteorclient.utils.misc.Pool;
import meteordevelopment.meteorclient.utils.render.color.Color;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//? if >=26.2
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class CatppuccinTextRenderer {
    private final Pool<RichTextOperation> textPool = new Pool<>(RichTextOperation::new);
    private final Map<StyleKey, List<RichTextOperation>> groupedOperations = new HashMap<>();

    public void text(RichText text, double x, double y, Color color, CatppuccinGuiTheme theme) {
        double segmentX = x;

        for (RichTextSegment segment : text.getSegments()) {
            if (segment.getText() == null || segment.getText().isEmpty()) continue;

            RichTextOperation operation = getOperation(textPool, segmentX, y, color)
                    .set(segment, theme.richTextRenderer());

            StyleKey key = new StyleKey(operation.getStyle(), operation.getScale());

            groupedOperations
                    .computeIfAbsent(key, k -> new ArrayList<>())
                    .add(operation);

            segmentX += theme.textWidth(segment);
        }
    }

    /**
     * HUD variant with an explicit scale. HUD elements use their own text scale
     * ({@code Hud#getTextScale()}) instead of the GUI scale baked into {@code theme#scale(...)}.
     * <p>
     * Width advances are measured with the rich text renderer directly (no GUI scale applied)
     * and the given scale is multiplied into both the style key and the advance.
     */
    public void text(RichText text, double x, double y, Color color, CatppuccinGuiTheme theme, double scale) {
        RichTextRenderer renderer = theme.richTextRenderer();
        if (renderer == null) return;

        double segmentX = x;

        for (RichTextSegment segment : text.getSegments()) {
            if (segment.getText() == null || segment.getText().isEmpty()) continue;

            RichTextOperation operation = getOperation(textPool, segmentX, y, color)
                    .set(segment, renderer);

            StyleKey key = new StyleKey(operation.getStyle(), operation.getScale() * scale);

            groupedOperations
                    .computeIfAbsent(key, k -> new ArrayList<>())
                    .add(operation);

            segmentX += renderer.getWidth(segment, segment.getText().length()) * scale;
        }
    }

    public void render(
            //? if >=26.2
            GuiGraphicsExtractor graphics,
            CatppuccinGuiTheme theme
    ) {
        render(
                //? if >=26.2
                graphics,
                theme,
                true
        );
    }

    public void render(
            //? if >=26.2
            GuiGraphicsExtractor graphics,
            CatppuccinGuiTheme theme,
            boolean applyThemeScale
    ) {
        for (Map.Entry<StyleKey, List<RichTextOperation>> entry : groupedOperations.entrySet()) {
            List<RichTextOperation> textOps = entry.getValue();

            if (textOps.isEmpty()) continue;

            StyleKey key = entry.getKey();

            theme.richTextRenderer().setFontStyle(key.style());
            theme.richTextRenderer().begin(
                    //? if >=26.2
                    graphics,
                    applyThemeScale ? theme.scale(key.scale()) : key.scale()
            );

            for (RichTextOperation text : textOps) {
                text.run(textPool);
            }

            theme.richTextRenderer().end();
            textOps.clear();
        }
    }

    private <T extends GuiRenderOperation<T>> T getOperation(Pool<T> pool, double x, double y, Color color) {
        T op = pool.get();
        op.set(x, y, color);
        return op;
    }

    public record StyleKey(FontStyle style, double scale) { }
}