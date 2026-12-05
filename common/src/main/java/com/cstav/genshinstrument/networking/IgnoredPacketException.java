package com.cstav.genshinstrument.networking;

public class IgnoredPacketException extends RuntimeException {
    public IgnoredPacketException(final String message) {
        super(message);
    }
}
