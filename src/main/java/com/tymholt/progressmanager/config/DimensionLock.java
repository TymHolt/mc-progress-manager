package com.tymholt.progressmanager.config;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * A collection of lockable dimensions.
 */
public enum DimensionLock implements IConfigurable {

    /** Lock state for the nether dimension. */
    NETHER(Level.NETHER, ChatFormatting.DARK_RED),

    /** Lock state for the end dimension. */
    END(Level.END, ChatFormatting.DARK_PURPLE);

    private final ResourceKey<Level> level;
    private final ChatFormatting textColor;
    private boolean lockState = false;

    DimensionLock(ResourceKey<Level> level) {
        this(level, ChatFormatting.WHITE);
    }

    DimensionLock(ResourceKey<Level> level, ChatFormatting textColor) {
        this.level = level;
        this.textColor = textColor;
    }

    /** @return The display name as a text component. */
    public Component getDisplayName() {
        return Component.literal(name()).withStyle(this.textColor);
    }

    @Override
    public String getConfigKey() {
        return "dimensions." + name().toLowerCase() + ".locked";
    }

    @Override
    public String onWrite() {
        return Boolean.toString(isLocked());
    }

    @Override
    public void onLoad(String value) {
        setLocked(Boolean.parseBoolean(value));
    }

    /**
     * Set the lock of this dimension.
     *
     * @param lockState The new state. {@code True} if players should be prevented from entering.
     */
    public void setLocked(boolean lockState) {
        this.lockState = lockState;
    }

    /**
     * @return If this dimension is locked and prevents players from entering.
     */
    public boolean isLocked() {
        return this.lockState;
    }

    /**
     * Test if a given dimension, represented by the internal {@link Level}, is locked. If a {@link Level} is not
     * tracked in this enum, the default is not locked ({@code false}).
     *
     * @param  level The level to look for. Must not be {@code null}.
     * @return       {@code true} if the dimension is tracked and locked, {@code false} if not locked or tracked here.
     */
    public static boolean isDimensionLocked(ResourceKey<Level> level) {
        final DimensionLock dimension = findDimension(level);
        return dimension != null && dimension.isLocked();
    }

    /**
     * Get the dimension name of the given level. Either returns the enum identifier or the level identifier, depending
     * on if the dimension is known by this mod.
     *
     * @param  level The level to look for. Must not be {@code null}.
     * @return      The name of the given level, never {@code null}.
     */
    public static String getDimensionName(ResourceKey<Level> level) {
        final DimensionLock dimension = findDimension(level);
        return dimension != null ? dimension.name() : level.identifier().toString();
    }

    /** @return The text color to display this dimensions name with. */
    public static ChatFormatting getTextColor(ResourceKey<Level> level) {
        final DimensionLock dimension = findDimension(level);
        return dimension != null ? dimension.textColor : ChatFormatting.WHITE;
    }

    private static DimensionLock findDimension(ResourceKey<Level> level) {
        for (DimensionLock dimensionLock : DimensionLock.values())
            if (dimensionLock.level.equals(level))
                return dimensionLock;

        return null;
    }
}
