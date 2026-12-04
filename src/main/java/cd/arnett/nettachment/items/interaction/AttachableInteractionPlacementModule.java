package cd.arnett.nettachment.items.interaction;

import arnett.customItemsAPI.Helpers.DisplayHelper;
import arnett.customItemsAPI.items.modules.callbacks.annotations.ItemEvent;
import arnett.customItemsAPI.items.modules.callbacks.annotations.OnInteractionPlaced;
import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.items.AttachablePlacementModule;
import cd.arnett.nettachment.items.cable.CableLibrary;
import cd.arnett.nettachment.network.NetworkManager;
import cd.arnett.nettachment.network.node.Node;
import cd.arnett.nettachment.network.node.placeable.interaction.InteractionPlaceableNode;
import org.bukkit.Bukkit;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.UUID;

public interface AttachableInteractionPlacementModule extends AttachablePlacementModule {



    //region Properties

    /*=================================================================================================
                        -  Properties  -
    =================================================================================================*/

    /**
     * @return Offset for where the cable attaches to
     */
    default Vector cableHookOffset()
    {
        return new Vector(0, 0, 0);
    }


    //endregion

    //region Methods

    /*=================================================================================================
                        -  Methods  -
    =================================================================================================*/

    /**
     * @return A node to represent this and to be stored in the NetworkManager
     */
    default Node generateNode(Interaction interaction)
    {
        return new InteractionPlaceableNode(interaction);
    }

    /**
     * @return The node belonging to this placement stored in the NetworkManager.
     * Create the node first if not present
     */
    default Node getNode(Interaction interaction)
    {
        UUID id = interaction.getUniqueId();
        var node = Nettachment.networkManager.getNode(id);

        //create if not present
        if(node == null)
            node = generateNode(interaction);

        return node;
    }

    //endregion


    //region Cable Management

    /*=================================================================================================
                        -  Cable Management  -
    =================================================================================================*/


    /**
     * Attach one side of a cable item to an interaction
     */
    default void attach(ItemStack cable, Player attacher, Interaction interaction)
    {
        //update visuals
        new CableLibrary().showAttachment(cable);
        DisplayHelper.setGlowForPlayer(attacher, interaction, true, "RED");

        //todo create display

        //mark the cable as being attached
        new CableLibrary().showAttachment(cable);
        cable.editPersistentDataContainer(pdc -> {
            pdc.set(
                    AttachablePlacementModule.attachmentIDKey,
                    PersistentDataType.STRING,
                    interaction.getUniqueId().toString()
            );
        });
    }

    /**
     * determines whether the cable is attached on one side to an interaction
     */
    default boolean isAttached(ItemStack cable)
    {
        return cable.getPersistentDataContainer().has(AttachablePlacementModule.attachmentIDKey);
    }


    /**
     * determines whether the cable is attached on one side to an interaction
     */
    default void completeAttachment(ItemStack cable, Player attacher, Interaction interaction1, Interaction interaction2)
    {
        var node1 = getNode(interaction1);
        var node2 = getNode(interaction2);

        if(Nettachment.networkManager.areDirectlyConnected(node1, node2))
            return;

        //mark the cable as no longer being attached
        new CableLibrary().hideAttachment(cable);
        DisplayHelper.setGlowForPlayer(attacher, interaction1, true, "GREEN");
        DisplayHelper.setGlowForPlayer(attacher, interaction2, true, "GREEN");

        //do the connection logic
        Nettachment.networkManager.connect(node1, node2);
        cable.editPersistentDataContainer(pdc -> pdc.remove(AttachableInteractionPlacementModule.attachmentIDKey));
        onConnection(interaction1, interaction2);
    }

    /**
     * @return The attachment interaction entity saved to the cable
     */
    default Interaction getAttachedInteraction(ItemStack cable)
    {
        String id = cable.getPersistentDataContainer().get(AttachablePlacementModule.attachmentIDKey, PersistentDataType.STRING);

        if(id != null && Bukkit.getEntity(UUID.fromString(id)) instanceof Interaction interaction)
            return interaction;

        return null;
    }


    //endregion


    //region Events

    /*=================================================================================================
                        -  Events  -
    =================================================================================================*/


    /**
     * Called once a connection from one attachable is made to another
     */
    default void onConnection(Interaction interaction1, Interaction interaction2){}


    @OnInteractionPlaced
    default void createNodeOnPlace(Interaction interaction, ItemStack stack, Player placer)
    {
        Nettachment.networkManager.saveNode(getNode(interaction));
    }

    @ItemEvent("interaction")
    default void checkConnectionInteraction(PlayerInteractAtEntityEvent e)
    {
        //if this was called then the interaction entity was interacted with
        Interaction interaction = (Interaction)e.getRightClicked();

        //check if holding item is cable
        var cableLib = new CableLibrary();
        ItemStack cableItem = e.getPlayer().getInventory().getItem(e.getHand());
        if(cableLib.isItem(cableItem))
        {
            if(isAttached(cableItem))
            {
                var other = getAttachedInteraction(cableItem);

                if(other == interaction)
                    return;

                //completing attachment
                completeAttachment(cableItem, e.getPlayer(), interaction, other);
            }
            else {
                //creating new attachment
                attach(cableItem, e.getPlayer(), interaction);
            }
        }
    }

    @ItemEvent("breaking")
    default void onNodeBroken(EntityDamageByEntityEvent e) {
        Interaction broken = (Interaction) e.getEntity();

        //disconnect the node
        Nettachment.networkManager.disconnect(getNode(broken));

    }

    //endregion

}
