package cd.arnett.nettachment.items;

import arnett.customItemsAPI.items.modules.ItemModule;
import arnett.customItemsAPI.items.modules.callbacks.annotations.ItemEvent;
import arnett.customItemsAPI.items.modules.placeable.BasePlaceableItemModule;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.event.player.PlayerInteractEvent;

public interface AttachablePlacementModule extends BasePlaceableItemModule {

    NamespacedKey attachmentIDKey = new NamespacedKey("nettachment", "attachment");


    /**
     * Creates the connection display between two locations
     */
    default void createConnectionDisplay(Location loc1, Location loc2)
    {

    }

}
