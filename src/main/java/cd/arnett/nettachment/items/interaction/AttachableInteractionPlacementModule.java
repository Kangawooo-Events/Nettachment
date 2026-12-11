package cd.arnett.nettachment.items.interaction;

import arnett.customItemsAPI.items.modules.callbacks.annotations.ItemEvent;
import arnett.customItemsAPI.items.modules.callbacks.annotations.OnInteractionBroken;
import arnett.customItemsAPI.items.modules.callbacks.annotations.OnInteractionPlaced;
import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.config.NTConfig;
import cd.arnett.nettachment.items.AttachablePlacementModule;
import cd.arnett.nettachment.items.PDCListHelper;
import cd.arnett.nettachment.items.cable.CableLibrary;
import cd.arnett.nettachment.items.cable.CablePartialAttachmentManager;
import cd.arnett.nettachment.network.Network;
import cd.arnett.nettachment.network.node.Node;
import cd.arnett.nettachment.network.node.placeable.interaction.InteractionPlaceableNode;
import cd.arnett.nettachment.network.value.NetworkValue;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public interface AttachableInteractionPlacementModule extends AttachablePlacementModule {

    static CableLibrary cableLib = new CableLibrary();

    //region Properties

    /*=================================================================================================
                        -  Properties  -
    =================================================================================================*/

    /**
     * @return Offset for where the cable attaches to
     */
    default Vector cableHookOffset(Interaction interaction)
    {
        return new Vector(0, .5, 0);
    }

    /**
     * @return Network values this node should provide to the network (does nothing if useNetwork is false)
     */
    HashMap<NamespacedKey, NetworkValue<?>> initNetworkValues(UUID interactionID);



    //endregion

    //region Methods

    /*=================================================================================================
                        -  Methods  -
    =================================================================================================*/

    /**
     * @return A node to represent this and to be stored in the NetworkManager
     */
    default Node generateNode(UUID interactionID)
    {
        return new InteractionPlaceableNode(initNetworkValues(interactionID), interactionID);
    }

    /**
     * @return The node belonging to this placement stored in the NetworkManager.
     * Create the node first if not present
     */
    default Node getNode(UUID interactionID)
    {
        var node = Nettachment.networkManager.getNode(interactionID);

        //create if not present
        if(node == null)
            node = generateNode(interactionID);

        return node;
    }

    /**
     * @return The network values belonging to this.
     * Create the node first if not present
     */
    default HashMap<NamespacedKey, NetworkValue<?>> getPlacementsNetworkValues(UUID interactionID)
    {
        var node = Nettachment.networkManager.getNode(interactionID);

        //create if not present
        if(node == null)
            node = generateNode(interactionID);

        return node.getNetworkValues();
    }

    /**
     * @return The network the node belonging to this placement belongs to.
     * Creates the node first if not present, NULL if not part of a network
     */
    default Network getNetwork(UUID interactionID)
    {
        return getNode(interactionID).getNetwork();
    }

    /**
     * @return The node belonging to this placement stored in the NetworkManager.
     * Create the node first if not present
     */
    default List<NetworkValue<?>> getNetworksNetworkValues(NamespacedKey key, UUID interactionID)
    {
        return getNetwork(interactionID).getValues(key);
    }


    //region Overloads

    /*=================================================================================================
                        -  Overloads  -
    =================================================================================================*/


    /**
     * @return The node belonging to this placement stored in the NetworkManager.
     * Create the node first if not present
     */
    default Node getNode(Entity entity)
    {
        if(!(entity instanceof Interaction interaction))
            return null;

        return getNode(interaction.getUniqueId());
    }

    /**
     * @return The network the node belonging to this placement belongs to.
     * Creates the node first if not present, NULL if not part of a network
     */
    default Network getNetwork(Entity entity)
    {
        if(!(entity instanceof Interaction interaction))
            return null;

        return getNode(interaction).getNetwork();
    }



    //endregion

    //endregion



    //region Events

    /*=================================================================================================
                        -  Events  -
    =================================================================================================*/


    /**
     * Called once a connection from one attachable is made to another, called for both attachable connected.
     * @param interaction the interaction which belongs to this library
     * @param otherInteraction other interaction attachable
     */
    default void onConnection(Interaction interaction, Interaction otherInteraction){}

    /**
     * Called once the network this attachment belongs to oscillates in size.
     * @param interaction the interaction which belongs to this library
     * @param network network this interaction belongs to
     */
    default void onNetworkOscillates(Interaction interaction, Network network){}

    /**
     * Called once the network this attachment belongs to removes this node.
     * @param interaction the interaction which belongs to this library
     * @param network network this interaction used to belong to
     */
    default void onNetworkRemoval(Interaction interaction, Network network){}


    @OnInteractionPlaced
    default void createNodeOnPlace(Interaction interaction, ItemStack stack, Player placer)
    {
        Nettachment.networkManager.saveNode(getNode(interaction));
    }

    @ItemEvent("interaction")
    default void checkConnectionInteraction(PlayerInteractAtEntityEvent e)
    {
        System.out.println("INTERACTING WITH THINGO");
        //if this was called then the interaction entity was interacted with
        Interaction interaction = (Interaction)e.getRightClicked();

        //check if holding item is cable
        ItemStack cableItem = e.getPlayer().getInventory().getItem(e.getHand());
        if(cableLib.isItem(cableItem))
        {
            if(cableLib.isAttached(cableItem))
            {
                var other = cableLib.getAttachedInteraction(cableItem);

                if(other == interaction)
                    return;

                //completing attachment
                cableLib.completeAttachment(cableItem, e.getPlayer(), interaction, other);
            }
            else {
                //creating new attachment
                CablePartialAttachmentManager.startPartialAttachment(
                        e.getPlayer(),
                        cableItem,
                        interaction,
                        NTConfig.cableForceLoadTime
                );
            }
        }
    }

    @OnInteractionBroken
    default void onNodeBroken(Interaction broken) {

        //disconnect the node
        Nettachment.networkManager.disconnect(getNode(broken));

        CablePartialAttachmentManager.stopPartialAttachment(broken.getUniqueId());

        //remove displays and update entities
        cableLib.removeAttachmentDisplays(broken);
    }


    /**
     * Called once an interaction placeable loads. Removed deletion marked attachment from pdc
     * @param e the Entities Load event
     * @param entity the Interaction entity
     */
    @ItemEvent("entity")
    default void onNodeLoad(EntitiesLoadEvent e, Entity entity) {
        UUID id = entity.getUniqueId();
        if(Nettachment.saveLoadManager.markedPDCNodeConnectionRemoval.containsKey(id))
        {
            UUID other = Nettachment.saveLoadManager.markedPDCNodeConnectionRemoval.get(id);
            var pdc = entity.getPersistentDataContainer();
            PDCListHelper.removeFromPDCList(
                    pdc,
                    CableLibrary.attachedInteractionEntitiesKey,
                    PersistentDataType.LIST.strings(),
                    other.toString()
            );

            //remove null cables
            PDCListHelper.editPDCList(
                    pdc,
                    CableLibrary.attachedInteractionEntitiesKey,
                    PersistentDataType.LIST.strings(),
                    (list) -> list.removeIf(Objects::isNull)
            );
            Nettachment.saveLoadManager.markedPDCNodeConnectionRemoval.remove(id);
        }
        if(Nettachment.saveLoadManager.attachableNeedingNetworkUpdate.contains(id))
        {
            onNetworkOscillates((Interaction) entity, getNetwork(entity));
            Nettachment.saveLoadManager.attachableNeedingNetworkUpdate.remove(id);
        }
        if(Nettachment.saveLoadManager.attachableUndergoneNetworkRemoval.contains(id))
        {
            onNetworkRemoval((Interaction) entity, getNetwork(entity));
            Nettachment.saveLoadManager.attachableUndergoneNetworkRemoval.remove(id);
        }
    }

    //endregion

}
