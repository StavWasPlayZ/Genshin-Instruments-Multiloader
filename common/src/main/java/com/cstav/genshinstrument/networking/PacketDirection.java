package com.cstav.genshinstrument.networking;

/**
 * Which way a packet travels. Determines where its handler runs.
 *
 * @author StavWasPlayZ
 */
public enum PacketDirection {
    /** Server to client. */
    S2C,
    /** Client to server. */
    C2S
}
