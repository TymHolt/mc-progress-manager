package com.tymholt.progressmanager.modules.dimensionlock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A collection of known dimensions and mod-specific settings for each.
 */
public enum Dimension {

    /** A wrapper for the overworld level. */
    OVERWORLD(Level.OVERWORLD, ChatFormatting.DARK_GREEN),

    /** A wrapper for the nether level. */
    NETHER(Level.NETHER, ChatFormatting.DARK_RED),

    /** A wrapper for the end level. */
    END(Level.END, ChatFormatting.DARK_PURPLE);

    private final ResourceKey<Level> level;
    private final ChatFormatting displayColor;

    Dimension(ResourceKey<Level> level, ChatFormatting displayColor) {
        this.level = level;
        this.displayColor = displayColor;
    }

    /**
     * @return The level this dimension instance is wrapping.
     */
    public ResourceKey<Level> getLevel() {
        return this.level;
    }

    /** @return The display name as a text component. */
    public Component getDisplayName() {
        return Component.literal(name()).withStyle(this.displayColor);
    }

    /**
     * @param level The level to search the wrapper for.
     * @return The dimension wrapper if one exists, {@code null} otherwise.
     */
    public static Dimension getDimensionForLevel(ResourceKey<Level> level) {
        for (Dimension dimension : Dimension.values())
            if (dimension.level.equals(level))
                return dimension;

        return null;
    }
}
