package me.pindour.catppuccin.api.icons;

import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.tabs.Tab;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CatppuccinIcons {
    private static final Map<String, GuiTexture> CATEGORY_ICONS = new HashMap<>();
    private static final Map<Class<? extends Tab>, GuiTexture> TAB_ICONS = new HashMap<>();
    private static final Map<String, GuiTexture> NAMED_ICONS = new HashMap<>();

    // Named icons

    /**
     * Register a named icon usable in Catppuccin HUD elements (e.g. the Text element via
     * the {@code :name:} syntax), including autocomplete in the text setting.
     *
     * <p>Names are case-insensitive (stored lowercase). Registering an already used name
     * overwrites the previous icon.
     *
     * <p>Example:
     * <pre>{@code
     * GuiTexture texture = GuiRenderer.addTexture(myIdentifier);
     * CatppuccinIcons.registerIcon("myicon", texture);
     * }</pre>
     *
     * @param name    Icon name without colons (e.g. {@code "myicon"} → {@code :myicon:})
     * @param texture GuiTexture for the icon (must be added to the GUI texture atlas via
     *                {@code GuiRenderer.addTexture}, same as category/tab icons)
     */
    public static void registerIcon(String name, GuiTexture texture) {
        if (name != null && texture != null) NAMED_ICONS.put(name.toLowerCase(Locale.ROOT), texture);
    }

    /**
     * Get a registered named icon.
     * Returns {@code null} if no icon is registered under that name.
     */
    public static GuiTexture getIcon(String name) {
        return name == null ? null : NAMED_ICONS.get(name.toLowerCase(Locale.ROOT));
    }

    /** All registered icon names (lowercase, unmodifiable) - used for autocomplete. */
    public static Set<String> iconNames() {
        return Collections.unmodifiableSet(NAMED_ICONS.keySet());
    }

    // Category icons

    /**
     * Register a custom icon for a category.
     *
     * <p>Example:
     * <pre>{@code
     * Category CATEGORY = new Category("MyAddon", Items.DIRT.getDefaultInstance());
     * GuiTexture texture = GuiRenderer.addTexture(...);
     *
     * CatppuccinIcons.registerCategoryIcon(CATEGORY.name, texture);
     * }</pre>
     *
     * @param categoryName The exact category name (case-sensitive)
     * @param texture GuiTexture for the category
     */
    public static void registerCategoryIcon(String categoryName, GuiTexture texture) {
        CATEGORY_ICONS.put(categoryName, texture);
    }

    /**
     * Get registered custom icon for a category.
     * Returns {@code null} if no custom icon is registered.
     */
    public static GuiTexture getCategoryIcon(String categoryName) {
        return CATEGORY_ICONS.get(categoryName);
    }

    // Tab icons

    /**
     * Register a custom icon for a tab.
     *
     * <p>Example:
     * <pre>{@code
     * GuiTexture texture = GuiRenderer.addTexture(...);
     *
     * CatppuccinIcons.registerTabIcon(YourAddonTab.class, texture);
     * }</pre>
     *
     * @param tabClass The tab class
     * @param texture GuiTexture for the tab
     */
    public static void registerTabIcon(Class<? extends Tab> tabClass, GuiTexture texture) {
        TAB_ICONS.put(tabClass, texture);
    }

    /**
     * Get registered custom icon for a tab.
     * Returns {@code null} if no custom icon is registered.
     */
    public static GuiTexture getTabIcon(Class<? extends Tab> tabClass) {
        return TAB_ICONS.get(tabClass);
    }
}
