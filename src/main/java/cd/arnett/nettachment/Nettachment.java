package cd.arnett.nettachment;

import arnett.customItemsAPI.ItemManager;
import cd.arnett.nettachment.config.NTConfig;
import cd.arnett.nettachment.items.cable.CableLibrary;
import cd.arnett.nettachment.network.NetworkManager;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

public final class Nettachment extends JavaPlugin {

    public static Logger logger;
    public static JavaPlugin singleton;
    public static NetworkManager networkManager;

    @Override
    public void onEnable() {
        // Plugin startup logic
        saveDefaultConfig();
        logger = getLogger();
        singleton = this;
        networkManager = new NetworkManager();

        ItemManager.registerItem(this, new CableLibrary());

        //set up config
        NTConfig.reload();
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
