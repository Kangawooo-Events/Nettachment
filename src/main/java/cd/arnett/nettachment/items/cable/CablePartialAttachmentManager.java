package cd.arnett.nettachment.items.cable;

import arnett.customItemsAPI.ItemManager;
import cd.arnett.nettachment.Nettachment;
import org.apache.commons.lang3.tuple.MutablePair;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class CablePartialAttachmentManager implements Listener {

    public static final NamespacedKey partialAttachmentIDKey = new NamespacedKey("nettachment", "attachmentid");

    static BukkitTask loadTask;
    static HashMap<UUID, MutablePair<Integer, Integer>> forceLoadedEntityTimers = new HashMap<>();
    static HashMap<UUID, Location> forcedEntityLocation = new HashMap<>();
    static HashMap<UUID, ArrayList<UUID>> interactionPlayersMidAttachment = new HashMap<>();

    /**
     * Creates a partal attachment between a node and the player's cable item
     * Force loads the node entity for the set amount of time
     */
    public static void startPartialAttachment(Player attacher, ItemStack cable, Interaction node, Integer time)
    {
        if(node == null)
            return;

        cable.editMeta(meta -> {
            meta.setItemModel(CableLibrary.cableItemAttachedModelKey);
            meta.getPersistentDataContainer().set(
                        partialAttachmentIDKey,
                        PersistentDataType.STRING,
                        node.getUniqueId().toString()
                );
        });


        UUID entityID = node.getUniqueId();
        forceLoadedEntityTimers.put(entityID, MutablePair.of(time, time + Bukkit.getCurrentTick()));
        forcedEntityLocation.put(entityID, node.getLocation());
        interactionPlayersMidAttachment.computeIfAbsent(entityID, (k) -> new ArrayList<>()).add(attacher.getUniqueId());
    }


    /**
     * Clears the attachment loading and disconnects the cable if not disconnected already
     * @param entityID Attachable entity to spot attachment of
     */
    public static void stopPartialAttachment(UUID entityID)
    {
        if(entityID == null)
            return;

        forceLoadedEntityTimers.remove(entityID);

        //unload loaded chunk
        Location lastLocation = forcedEntityLocation.get(entityID);
        forcedEntityLocation.remove(entityID);
        if(lastLocation != null)
        {
            Chunk lastChunk = lastLocation.getChunk();
            lastLocation.getWorld().removePluginChunkTicket(lastChunk.getX(), lastChunk.getZ(), Nettachment.singleton);
        }

        List<UUID> attached = interactionPlayersMidAttachment.get(entityID);

        if(attached != null)
        {
            attached.forEach(id -> {

                Player player = Bukkit.getPlayer(id);

                if(player == null)
                    return;

                for (ItemStack cable : player.getInventory().getContents()) {

                    var lib = ItemManager.getLibrary(cable);

                    if(!(lib instanceof CableLibrary cableLib))
                        continue;

                    if(cableLib.isAttachedTo(cable, entityID))
                    {
                        cable.editMeta(meta -> {
                            meta.setItemModel(cableLib.itemModelKey());
                            meta.getPersistentDataContainer().remove(partialAttachmentIDKey);
                        });
                    }
                }
            });
        }

        interactionPlayersMidAttachment.remove(entityID);

    }

    /**
     * Clears the attachment loading and disconnects the cable if not disconnected already
     * @param cable Cable attached to a node
     */
    public static void stopPartialAttachment(ItemStack cable)
    {
        if(cable == null)
            return;

        var lib = ItemManager.getLibrary(cable);

        if(!(lib instanceof CableLibrary cableLib))
        {
            return;
        }

        String stringID = cable.getPersistentDataContainer().get(partialAttachmentIDKey, PersistentDataType.STRING);

        if (stringID == null)
            return;

        UUID entityID = UUID.fromString(stringID);

        forceLoadedEntityTimers.remove(entityID);

        //unload loaded chunk
        Location lastLocation = forcedEntityLocation.get(entityID);
        forcedEntityLocation.remove(entityID);
        if(lastLocation != null)
        {
            Chunk lastChunk = lastLocation.getChunk();
            lastLocation.getWorld().removePluginChunkTicket(lastChunk.getX(), lastChunk.getZ(), Nettachment.singleton);
        }


        //stop all attachments to this node
        if(cableLib.isAttachedTo(cable, entityID))
        {
            cable.editMeta(meta -> {
                meta.setItemModel(cableLib.itemModelKey());
                meta.getPersistentDataContainer().remove(partialAttachmentIDKey);
            });
        }
    }

    public static void startRunnable()
    {
        if(loadTask != null)
            loadTask.cancel();

        loadTask = Bukkit.getScheduler().runTaskTimer(Nettachment.singleton, () -> {

            int time = Bukkit.getCurrentTick();

            new HashMap<>(forceLoadedEntityTimers).entrySet().forEach((entry) -> {
                UUID id = entry.getKey();
                int expiration = entry.getValue().right;

                Entity entity = Bukkit.getEntity(id);
                Location lastLocation = forcedEntityLocation.get(id);

                if(time > expiration)
                {
                    //if entity has unloaded then stop otherwise restart
                    if(entity != null && !entity.getWorld().getNearbyPlayers(entity.getLocation(), 80).isEmpty())
                        entry.getValue().setRight(entry.getValue().left + Bukkit.getCurrentTick());
                    else
                        stopPartialAttachment(id);
                    return;
                }

                if(entity == null)
                {
                    //if we lost the entity just unload the last chunk it was in
                    if(lastLocation != null)
                    {
                        Chunk lastChunk = lastLocation.getChunk();
                        lastLocation.getWorld().removePluginChunkTicket(lastChunk.getX(), lastChunk.getZ(), Nettachment.singleton);
                        forcedEntityLocation.remove(id);
                    }

                    //otherwise entity may just be unloaded for a time so don't bother doing anything and just wait for time to expire
                }
                else
                {
                    if(lastLocation == null)
                    {
                        forcedEntityLocation.put(id, entity.getLocation());
                    }
                    else
                    {
                        //if chunks are separate unload the old, the new will be loaded by the unload event
                        Chunk lastChunk = lastLocation.getChunk();
                        if(lastChunk != entity.getLocation().getChunk())
                        {
                            lastLocation.getWorld().removePluginChunkTicket(lastChunk.getX(), lastChunk.getZ(), Nettachment.singleton);
                        }
                    }
                }
            });
        }, 1L, 1L);
    }


    @EventHandler
    public void onEntityUnload(EntitiesUnloadEvent e)
    {
        e.getEntities().forEach(entity -> {
            if(forceLoadedEntityTimers.containsKey(entity.getUniqueId()))
            {
                Chunk entityChunk = entity.getChunk();
                entity.getWorld().addPluginChunkTicket(entityChunk.getX(), entityChunk.getZ(), Nettachment.singleton);
            }
        });
    }

    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent e)
    {
        disconnectCables(e.getPlayer().getInventory().getContents());
    }


    public static void disconnectCables(ItemStack[] content)
    {
        for (ItemStack itemStack : content) {
            stopPartialAttachment(itemStack);
        }
    }
}
