package cd.arnett.nettachment;

import arnett.customItemsAPI.ItemManager;
import cd.arnett.nettachment.config.NTConfig;
import cd.arnett.nettachment.items.cable.CableLibrary;
import cd.arnett.nettachment.items.cable.CablePartialAttachmentManager;
import cd.arnett.nettachment.items.debug.NetworkDebuggerLib;
import cd.arnett.nettachment.listener.SaveLoadManager;
import cd.arnett.nettachment.network.NetworkManager;
import cd.arnett.nettachment.network.node.placeable.interaction.InteractionPlaceableNode;
import cd.arnett.nettachment.network.value.NetworkValue;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Logger;

public final class Nettachment extends JavaPlugin {

    private static final org.slf4j.Logger log = LoggerFactory.getLogger(Nettachment.class);
    public static Logger logger;
    public static Nettachment singleton;
    public static NetworkManager networkManager;
    public static SaveLoadManager saveLoadManager;

    @Override
    public void onEnable() {
        // Plugin startup logic
        saveDefaultConfig();
        logger = getLogger();
        singleton = this;

        ItemManager.registerItem(this, new CableLibrary());
        ItemManager.registerItem(this, new NetworkDebuggerLib());

        //register serializes
        ConfigurationSerialization.registerClass(InteractionPlaceableNode.class);
        ConfigurationSerialization.registerClass(NetworkManager.class);
        ConfigurationSerialization.registerClass(NetworkValue.class);
        ConfigurationSerialization.registerClass(SaveLoadManager.class);

        //load in networks
        loadData();

        //set up config
        NTConfig.reload();

        //load listeners
        getServer().getPluginManager().registerEvents(new CablePartialAttachmentManager(), this);
        getServer().getPluginManager().registerEvents(saveLoadManager, this);

        CablePartialAttachmentManager.startRunnable();
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        try {
            saveData(true);
        } catch (IOException e) {
            logger.warning("UNABLE TO SAVE NETWORKS, saving to config as backup");
            var save = getConfig();
            save.set("networks", networkManager);
            throw new RuntimeException(e);
        }

        //clear up cable attachments
        Bukkit.getOnlinePlayers().forEach(player -> {
            CablePartialAttachmentManager.disconnectCables(player.getInventory().getContents());
        });
    }

    void loadData()
    {
        YamlConfiguration markedSave = YamlConfiguration.loadConfiguration(getSavePath("Marked").toFile());
        if(markedSave.getKeys(false).isEmpty())
        {
            logger.info("Unable to find Saved Marks");
            saveLoadManager = new SaveLoadManager();
        }
        else
        {
            logger.info("Loading in Saved Marks");
            saveLoadManager = (SaveLoadManager) markedSave.get("marked");
        }


        YamlConfiguration netSave = YamlConfiguration.loadConfiguration(getSavePath("Networks").toFile());
        if(netSave.getKeys(false).isEmpty())
        {
            logger.info("Unable to find Saved Networks");
            networkManager = new NetworkManager();
        }
        else
        {
            logger.info("Loading in Saved Networks");
            networkManager = (NetworkManager) netSave.get("networks");
            networkManager.printNodes();
        }
    }

    public void saveData(boolean saveBackup) throws IOException {

        File markedFile = createFile(getSavePath("Marked"), saveBackup);
        File networkFile = createFile(getSavePath("Networks"), saveBackup);

        YamlConfiguration markedSave = new YamlConfiguration();
        markedSave.set("marked", saveLoadManager);
        markedSave.save(markedFile);

        YamlConfiguration netSave = new YamlConfiguration();
        netSave.set("networks", networkManager);
        netSave.save(networkFile);

    }

    File createFile(Path filePath, boolean saveBackup) throws IOException {
        File file = filePath.toFile();

        if(!file.exists())
        {
            file.createNewFile();
        }
        else if(saveBackup)
        {
            var format = DateTimeFormatter.ofPattern("MM-dd-yyyy_HH-mm-ss");
            var backupPath = filePath.getParent().resolve("backups").resolve(LocalDateTime.now().format(format) + ".yaml");
            var backupFile = backupPath.toFile();
            if(!backupFile.exists())
            {
                Files.createDirectories(backupPath.getParent());
                Files.copy(file.toPath(), backupPath);
            }
        }

        return file;
    }

    Path getSavePath(String fileBaseName)
    {
        return getDataPath().resolve(fileBaseName + ".yaml");
    }
}
