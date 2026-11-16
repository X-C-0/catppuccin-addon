package me.pindour.catppuccin.hud;

import me.pindour.catppuccin.hud.elements.CatppuccinActiveModules;
import me.pindour.catppuccin.hud.elements.CatppuccinTextHud;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudGroup;

public final class CatppuccinHudRegistry {
    public static final HudGroup GROUP = new HudGroup("Catppuccin");

    private CatppuccinHudRegistry() {}

    public static void init() {
        Hud.get().register(CatppuccinTextHud.INFO);
        Hud.get().register(CatppuccinActiveModules.INFO);
    }
}
