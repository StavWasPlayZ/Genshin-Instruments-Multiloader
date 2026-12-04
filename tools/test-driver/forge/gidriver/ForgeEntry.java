package gidriver;

import net.minecraftforge.fml.common.Mod;

@Mod("gidriver")
public class ForgeEntry {
    public ForgeEntry() {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            Driver.start();
        }
    }
}
