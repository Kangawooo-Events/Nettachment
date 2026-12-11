package cd.arnett.nettachment.listener;

import arnett.customItemsAPI.ItemManager;
import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.items.interaction.AttachableInteractionPlacementModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.entity.Interaction;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.eclipse.sisu.Priority;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class SaveLoadManager implements Listener, ConfigurationSerializable {

    HashSet<UUID> entitiesMarkedRemoval = new HashSet<>();
    public HashSet<UUID> attachableNeedingNetworkUpdate = new HashSet<>();
    public HashSet<UUID> attachableUndergoneNetworkRemoval = new HashSet<>();
    public HashMap<UUID, UUID> markedPDCNodeConnectionRemoval = new HashMap<>();
    public HashMap<UUID, UUID> markedPDCNodeConnectionAttachment = new HashMap<>();

    public void ensureEntityDeletion(UUID id)
    {
        var entity = Bukkit.getEntity(id);
        if(entity != null)
        {
            entity.remove();
            return;
        }

        entitiesMarkedRemoval.add(id);
    }

    public void ensureNetworkUpdate(UUID id)
    {
        var entity = Bukkit.getEntity(id);
        if(entity != null)
        {
            if(entity instanceof Interaction interaction)
            {
                if(ItemManager.getLibrary(entity) instanceof AttachableInteractionPlacementModule attachment)
                {
                    attachment.onNetworkOscillates(interaction, attachment.getNode(interaction).getNetwork());
                }
            }
            return;
        }

        attachableNeedingNetworkUpdate.add(id);
    }

    public void ensureNetworkRemoval(UUID id)
    {
        var entity = Bukkit.getEntity(id);
        if(entity != null)
        {
            if(entity instanceof Interaction interaction)
            {
                if(ItemManager.getLibrary(entity) instanceof AttachableInteractionPlacementModule attachment)
                {
                    attachment.onNetworkRemoval(interaction, attachment.getNode(interaction).getNetwork());
                }
            }
            return;
        }

        attachableUndergoneNetworkRemoval.add(id);
    }

    public boolean isDeletionMarked(UUID id)
    {
        return entitiesMarkedRemoval.contains(id);
    }

    @EventHandler
    public void onWorldSave(WorldSaveEvent e) throws IOException {
        Nettachment.singleton.saveData(false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityLoad(EntitiesLoadEvent e)
    {
        e.getEntities().forEach(entity -> {
            UUID id = entity.getUniqueId();
            if(entitiesMarkedRemoval.contains(id))
            {
                entitiesMarkedRemoval.remove(id);
                entity.remove();
            }
        });
    }

    @Override
    public @NotNull Map<String, Object> serialize() {
        return Map.of(
                "deletion-marked", entitiesMarkedRemoval.stream().map(UUID::toString).toList(),
                "update-marked", attachableNeedingNetworkUpdate.stream().map(UUID::toString).toList(),
                "removal-marked", attachableUndergoneNetworkRemoval.stream().map(UUID::toString).toList(),
                "connection-removal-marked", markedPDCNodeConnectionRemoval.entrySet().stream().map(entry ->
                    Map.entry(entry.getKey().toString(), entry.getValue().toString())
                ).collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue
                )),
                "connection-attachment-marked", markedPDCNodeConnectionAttachment.entrySet().stream().map(entry ->
                    Map.entry(entry.getKey().toString(), entry.getValue().toString())
                ).collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue
                ))
        );
    }

    public static SaveLoadManager deserialize(Map<String, Object> map)
    {
        var manager = new SaveLoadManager();

        manager.entitiesMarkedRemoval = new HashSet<>(((List<String>)map.get("deletion-marked")).stream().map(UUID::fromString).toList());
        manager.attachableNeedingNetworkUpdate = new HashSet<>(((List<String>)map.get("update-marked")).stream().map(UUID::fromString).toList());
        manager.attachableUndergoneNetworkRemoval = new HashSet<>(((List<String>)map.get("removal-marked")).stream().map(UUID::fromString).toList());
        manager.markedPDCNodeConnectionRemoval = new HashMap<>(
                ((Map<String,String>)map.get("connection-removal-marked")).entrySet().stream().map(entry ->
                    Map.entry(
                            UUID.fromString(entry.getKey()),
                            UUID.fromString(entry.getValue())
                    )
                ).collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue
                ))
        );
        manager.markedPDCNodeConnectionAttachment = new HashMap<>(
                ((Map<String,String>)map.get("connection-attachment-marked")).entrySet().stream().map(entry ->
                    Map.entry(
                            UUID.fromString(entry.getKey()),
                            UUID.fromString(entry.getValue())
                    )
                ).collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue
                ))
        );

        return manager;
    }
}
