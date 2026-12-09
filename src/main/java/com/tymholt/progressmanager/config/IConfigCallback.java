package com.tymholt.progressmanager.config;

/** A callback for loading/saving data in the mod config. */
public interface IConfigCallback {

    /**
     * Will be called before the mod config is written to the file system.
     */
    void onWrite();

    /**
     * Will be called after the config was loaded from the file system.
     */
    void onLoad();
}
