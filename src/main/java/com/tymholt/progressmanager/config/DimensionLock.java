package com.tymholt.progressmanager.config;

import com.tymholt.progressmanager.McProgressManager;

import java.util.HashMap;
import java.util.Objects;
import java.util.Set;

/**
 * A container for tracking (un)locked dimensions.
 */
public final class DimensionLock implements IConfigurable {

    private static final HashMap<Dimension, DimensionLock> lockMapping = new HashMap<>();

    static {
        // Register all dimensions so they will be known and loaded by the config
        for (Dimension dimension : Dimension.values())
            setLocked(dimension, false);
    }

    /**
     * @param dimension The {@link Dimension} to set the lock state for. Must not be {@code null}.
     * @param locked If the given dimension should be locked or unlocked.
     */
    public static void setLocked(Dimension dimension, boolean locked) {
        Objects.requireNonNull(dimension);

        if (DimensionLock.lockMapping.containsKey(dimension)) {
            final DimensionLock dimensionLock = DimensionLock.lockMapping.get(dimension);
            dimensionLock.locked = locked;
        } else {
            final DimensionLock dimensionLock = new DimensionLock(dimension, locked);
            DimensionLock.lockMapping.put(dimension, dimensionLock);
            McProgressManager.getConfig().registerConfigurable(dimensionLock);
        }
    }

    /**
     * @param dimension The {@link Dimension} to look for. Must not be {@code null}.
     * @return {@code true} if the given dimension is locked.
     */
    public static boolean isLocked(Dimension dimension) {
        final DimensionLock dimensionLock = DimensionLock.lockMapping.get(dimension);
        if (dimensionLock != null)
            return dimensionLock.locked;

        return false;
    }

    /**
     * @return All tracked locks (either locked OR unlocked) as a new array.
     */
    public static DimensionLock[] getAll() {
        final Set<Dimension> keys = DimensionLock.lockMapping.keySet();
        final DimensionLock[] all = new DimensionLock[keys.size()];

        int index = 0;
        for (Dimension key : keys)
            all[index++] = DimensionLock.lockMapping.get(key);

        return all;
    }

    private final Dimension dimension;
    private boolean locked;

    private DimensionLock(Dimension dimension, boolean locked) {
        this.dimension = dimension;
        this.locked = locked;
        DimensionLock.lockMapping.put(dimension, this);
    }

    @Override
    public String getConfigKey() {
        return "dimensions." + this.dimension.name() + ".locked";
    }

    @Override
    public String onWrite() {
        return Boolean.toString(this.locked);
    }

    @Override
    public void onLoad(String value) {
        this.locked = Boolean.parseBoolean(value);
    }
}
