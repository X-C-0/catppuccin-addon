package me.pindour.catppuccin.mixin.meteorclient;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.renderer.Scissor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if <=1.21.4 {
/*import meteordevelopment.meteorclient.utils.render.ByteTexture;
*///? } else {
import meteordevelopment.meteorclient.renderer.Texture;
//? }

//? if <=1.21.9 {
/*import java.util.Stack;
*///?} else {
import it.unimi.dsi.fastutil.Stack;
//?}

@Mixin(value = GuiRenderer.class, remap = false)
public interface GuiRendererAccessor {
    @Accessor("scissorStack")
    Stack<Scissor> catppuccin$getScissorStack();

    //~ if <=1.21.4 'Texture catppuccin$getGuiTexture' -> 'ByteTexture catppuccin$getGuiTexture' {
    @Accessor(value = "TEXTURE", remap = false)
    static Texture catppuccin$getGuiTexture() {
        throw new UnsupportedOperationException();
    }
    //~}
}
