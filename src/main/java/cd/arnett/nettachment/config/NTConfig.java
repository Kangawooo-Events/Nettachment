package cd.arnett.nettachment.config;

import cd.arnett.caddamands.cattamands.interpretation.annotations.Catterpret;
import cd.arnett.nettachment.Nettachment;
import org.bukkit.configuration.file.FileConfiguration;

@Catterpret(value = "nettachmentconfig", aliases = {"ntconfig", "ntc"})
public class NTConfig {

    public static int cableLength;
    public static int cableForceLoadTime;

    @Catterpret("reload")
    public static void reload() {
        Nettachment.singleton.reloadConfig();
        FileConfiguration config = Nettachment.singleton.getConfig();

        //performance
        {
            cableLength = config.getInt("cable.length");
            cableForceLoadTime = config.getInt("cable.partial-attachment-force-load-ticks");
        }
    }

}
