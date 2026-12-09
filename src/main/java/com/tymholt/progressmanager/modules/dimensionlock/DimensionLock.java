package com.tymholt.progressmanager.modules.dimensionlock;

import com.tymholt.progressmanager.McProgressManager;
import com.tymholt.progressmanager.config.IConfigCallback;

import java.util.HashMap;
import java.util.Set;

/**
 * A container for tracking (un)locked dimensions.
 */
public final class DimensionLock implements IConfigCallback {

    private static final HashMap<Dimension, DimensionLock> lockMapping = new HashMap<>();

    static {
        // Add all dimensions so they will be known and loaded by the config
        for (Dimension dimension : Dimension.values())
            DimensionLock.lockMapping.put(dimension, new DimensionLock(dimension, false));
    }

    /**
     * @param dimension The {@link Dimension} to set the lock state for.
     * @param locked If the given dimension should be locked or unlocked.
     */
    public static void setLocked(Dimension dimension, boolean locked) {
        final DimensionLock dimensionLock = DimensionLock.lockMapping.get(dimension);
        if (dimensionLock != null)
            dimensionLock.locked = locked;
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

    private final String configKey;
    private boolean locked;

    private DimensionLock(Dimension dimension, boolean locked) {
        this.locked = locked;
        this.configKey = "dimensions." + dimension.name() + ".locked";
        DimensionLock.lockMapping.put(dimension, this);
    }

    @Override
    public void onWrite() {
        McProgressManager.getConfig().setBoolean(this.configKey, this.locked);
    }

    @Override
    public void onLoad() {
        this.locked = McProgressManager.getConfig().getBoolean(this.configKey, this.locked);
    }
}
