package gidriver;

import net.fabricmc.api.ClientModInitializer;

public class FabricEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Driver.start();
    }
}
