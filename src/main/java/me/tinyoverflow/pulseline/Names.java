package me.tinyoverflow.pulseline;

import net.minecraft.ChatFormatting;

/** Names of mobs as they fit on a bar. */
final class Names {
    private static final int LONGEST = 40;

    private Names() {}

    /** Can be empty. */
    static String clean(String name) {
        String plain = ChatFormatting.stripFormatting(name);
        var result = new StringBuilder();
        plain.codePoints().filter(it -> Character.getType(it) != Character.PRIVATE_USE && !Character.isISOControl(it)).forEach(result::appendCodePoint);
        String text = result.toString().strip();
        return text.codePointCount(0, text.length()) <= LONGEST ? text : text.substring(0, text.offsetByCodePoints(0, LONGEST - 1)).strip() + "…";
    }
}
