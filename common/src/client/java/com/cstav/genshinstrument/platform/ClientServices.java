package com.cstav.genshinstrument.platform;

import com.cstav.genshinstrument.platform.services.IClientHelper;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.function.Supplier;

/**
 * The client-only counterpart of {@link Services}.
 */
@Environment(EnvType.CLIENT)
public class ClientServices {

    private static final Supplier<IClientHelper> CLIENT = Services.lazy(IClientHelper.class);

    public static IClientHelper client() {
        return CLIENT.get();
    }

}
