package me.pindour.catppuccin.gui.utils;

import me.pindour.catppuccin.api.icons.CatppuccinIcons;
import meteordevelopment.meteorclient.gui.utils.StarscriptTextBoxRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Starscript text box renderer with autocomplete for named icons ({@code :name:} syntax).
 * Outside of icon contexts it behaves exactly like {@link StarscriptTextBoxRenderer}.
 */
public class CatppuccinStarscriptTextBoxRenderer extends StarscriptTextBoxRenderer {
    @Override
    public List<String> getCompletions(String text, int position) {
        String before = text.substring(0, Math.min(position, text.length()));
        int colon = before.lastIndexOf(':');

        if (colon != -1) {
            String prefix = before.substring(colon + 1);

            if (prefix.matches("[a-zA-Z0-9_]*") && isOpeningColon(before, colon)) {
                List<String> completions = new ArrayList<>();

                for (String name : CatppuccinIcons.iconNames()) {
                    if (name.startsWith(prefix.toLowerCase(Locale.ROOT))) completions.add(name + ":");
                }

                if (!completions.isEmpty()) {
                    completions.sort(String::compareToIgnoreCase);
                    return completions;
                }
            }
        }

        return super.getCompletions(text, position);
    }

    private static boolean isOpeningColon(String before, int colon) {
        if (colon == 0) return true;

        char prev = before.charAt(colon - 1);
        return prev == ':' || !(Character.isLetterOrDigit(prev) || prev == '_');
    }
}
