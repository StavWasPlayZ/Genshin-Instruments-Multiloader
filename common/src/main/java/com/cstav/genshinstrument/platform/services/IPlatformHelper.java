package com.cstav.genshinstrument.platform.services;

import java.nio.file.Path;

/**
 * Basic questions about the loader and environment we are running under.
 *
 * @author StavWasPlayZ
 */
public interface IPlatformHelper {

    /**
     * Whether the given mod is present. Used for optional interop -
     * notably {@code evenmoreinstruments}.
     */
    boolean isModLoaded(String modId);

    /**
     * Whether we are in a development environment, as opposed to a shipped jar.
     */
    boolean isDevelopmentEnvironment();

    /**
     * Whether this is a physical client. Note that this describes the running
     * <i>distribution</i>, not the current thread's logical side.
     */
    boolean isClient();

    /**
     * The directory this loader hands mods for their config files.
     */
    Path getConfigDir();

}
