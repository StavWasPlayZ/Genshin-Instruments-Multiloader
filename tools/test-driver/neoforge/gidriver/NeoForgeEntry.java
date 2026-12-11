package gidriver;

import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod("gidriver")
public class NeoForgeEntry {
    public NeoForgeEntry() {
        if (FMLEnvironment.getDist().isClient()) {
            Driver.start();
        }
    }
}
