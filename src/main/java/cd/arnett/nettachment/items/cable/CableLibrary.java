package cd.arnett.nettachment.items.cable;

import arnett.customItemsAPI.Helpers.DisplayHelper;
import arnett.customItemsAPI.ItemManager;
import arnett.customItemsAPI.items.ItemLibrary;
import arnett.customItemsAPI.items.modules.callbacks.annotations.ItemEvent;
import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.config.NTConfig;
import cd.arnett.nettachment.items.PDCListHelper;
import cd.arnett.nettachment.items.interaction.AttachableInteractionPlacementModule;
import cd.arnett.nettachment.network.node.Node;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.apache.commons.lang3.tuple.Pair;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class CableLibrary extends ItemLibrary {

    public static NamespacedKey cableDisplayModelKey = new NamespacedKey("nettachment", "display/attached_cable");
    public static NamespacedKey cableItemAttachedModelKey = new NamespacedKey("nettachment", "attached_cable");
    public static NamespacedKey attachedCableEntitiesKey = new NamespacedKey("nettachment", "attached_cable");
    public static NamespacedKey attachedInteractionEntitiesKey = new NamespacedKey("nettachment", "attached_interaction");

    @Override
    public String name() {
        return "cable";
    }

    @Override
    public String displayName() {
        return "Cable";
    }

    @Override
    public NamespacedKey identifier() {
        return new NamespacedKey("nettachment", "cable");
    }

    @Override
    public NamespacedKey itemModelKey() {
        return new NamespacedKey("nettachment", "cable");
    }

    @Override
    public Material baseMaterial() {
        return Material.COPPER_INGOT;
    }



    //region Cable Management

    /*=================================================================================================
                        -  Cable Management  -
    =================================================================================================*/

    public boolean attachmentDistanceCheck(Interaction from, Interaction to)
    {
        Location fromLoc = from.getLocation();
        Location toLoc = to.getLocation();

        if(fromLoc.getWorld() != toLoc.getWorld())
            return false;

        return fromLoc.distanceSquared(toLoc) <= Math.pow(NTConfig.cableLength, 2);
    }

    public String attachmentDistanceFailMessage()
    {
        return "<bold><color:#ff2142>This Cable Cannot Reach Past " + NTConfig.cableLength + " Blocks</color>";
    }

    /**
     * determines whether the cable is attached on one side to an interaction
     */
    public boolean isAttached(ItemStack cable)
    {
        return cable.getPersistentDataContainer().has(CablePartialAttachmentManager.partialAttachmentIDKey);
    }

    /**
     * determines whether the cable is attached on one side to an interaction
     */
    public boolean isAttachedTo(ItemStack cable, UUID target)
    {
        String stringID = cable.getPersistentDataContainer().get(CablePartialAttachmentManager.partialAttachmentIDKey, PersistentDataType.STRING);
        return Objects.equals(target.toString(), stringID);
    }


    /**
     * @return The attachment interaction entity saved to the cable
     */
    public Interaction getAttachedInteraction(ItemStack cable)
    {
        String id = cable.getPersistentDataContainer().get(CablePartialAttachmentManager.partialAttachmentIDKey, PersistentDataType.STRING);

        if(id != null && Bukkit.getEntity(UUID.fromString(id)) instanceof Interaction interaction)
            return interaction;

        return null;
    }

    /**
     * determines whether the cable is attached on one side to an interaction
     */
    public void completeAttachment(ItemStack cable, Player attacher, Interaction from, Interaction to)
    {
        if(from == null || to == null) {
                return;
        }

        if(!attachmentDistanceCheck(from, to))
        {
            attacher.sendActionBar(MiniMessage.miniMessage().deserialize(attachmentDistanceFailMessage()));
            return;
        }

        var libFrom = ItemManager.getLibrary(from);
        var libTo = ItemManager.getLibrary(to);

        if(libFrom instanceof AttachableInteractionPlacementModule attachable1 && libTo instanceof AttachableInteractionPlacementModule attachable2)
        {
            var node1 = attachable1.getNode(from);
            var node2 = attachable2.getNode(to);

            if(Nettachment.networkManager.areDirectlyConnected(node1, node2))
                return;

            //mark the cable as no longer being attached
            CablePartialAttachmentManager.stopPartialAttachment(cable);
            try {
                DisplayHelper.unsetGlowForPlayer(from, attacher);
            }
            catch (Exception e)
            {
                Nettachment.logger.warning("Unable to unset glow for node: ");
                e.printStackTrace();
            }

            //do the connection logic
            Nettachment.networkManager.connect(node1, node2);
            attachable1.onConnection(from, to);
            attachable2.onConnection(to, from);

            //save the interactions to each-other
            var fromPDC = from.getPersistentDataContainer();
            var toPDC = to.getPersistentDataContainer();

            PDCListHelper.addToPDCList(
                    fromPDC,
                    attachedInteractionEntitiesKey,
                    PersistentDataType.LIST.strings(),
                    to.getUniqueId().toString()
            );
            PDCListHelper.addToPDCList(
                    toPDC,
                    attachedInteractionEntitiesKey,
                    PersistentDataType.LIST.strings(),
                    from.getUniqueId().toString()
            );

            //create the display entity between them
            Pair<ItemDisplay, ItemDisplay> displays = createAttachmentDisplay(from, to);

            if(displays.getLeft() != null)
            {
                //save it to each interaction
                PDCListHelper.addToPDCList(fromPDC, attachedCableEntitiesKey, PersistentDataType.LIST.strings(), displays.getLeft().getUniqueId().toString());
            }
            if(displays.getRight() != null)
            {
                //save it to each interaction
                PDCListHelper.addToPDCList(toPDC, attachedCableEntitiesKey, PersistentDataType.LIST.strings(), displays.getRight().getUniqueId().toString());
            }
        }

    }

    /**
     * Creates display entities linking the from and to nodes, May me the same entity or separate
     * @return Pair of display entities,
     */
    public Pair<ItemDisplay, ItemDisplay> createAttachmentDisplay(Interaction from, Interaction to)
    {
        //get libraries
        var fromLib = ItemManager.getLibrary(from);
        var toLib = ItemManager.getLibrary(to);

        Vector fromPosition = from.getLocation().toVector();
        Vector toPosition = to.getLocation().toVector();

        if(fromLib instanceof AttachableInteractionPlacementModule fromAttachable && toLib instanceof AttachableInteractionPlacementModule toAttachable)
        {
            fromPosition.add(fromAttachable.cableHookOffset(from));
            toPosition.add(toAttachable.cableHookOffset(to));
        }


        //separate world (no implementation yet)
        if(from.getWorld() != to.getWorld())
        {
            Vector fromDirection = toPosition.clone().subtract(fromPosition).normalize();
            Vector toDirection = fromDirection.clone().multiply(-1);

            //get midpoint location
            Vector fromMidPoint = fromPosition.clone().midpoint(fromPosition.clone().add(fromDirection));
            Location fromMidLocation = new Location(
                    from.getWorld(),
                    fromMidPoint.getX(),
                    fromMidPoint.getY(),
                    fromMidPoint.getZ()
            );
            Vector toMidPoint = toPosition.clone().midpoint(toPosition.clone().add(toDirection));
            Location toMidLocation = new Location(
                    to.getWorld(),
                    toMidPoint.getX(),
                    toMidPoint.getY(),
                    toMidPoint.getZ()
            );

            //rotate to face target
            fromMidLocation.setDirection(fromDirection);
            toMidLocation.setDirection(toDirection);

            //spawn the cable entity
            ItemDisplay fromAttachment = createCableDisplayEntity(fromMidLocation);
            ItemDisplay toAttachment = createCableDisplayEntity(toMidLocation);

            //no need to scale they can't connect anyways

            //however we need to link the cable entities now
            var fromAttachPDC = fromAttachment.getPersistentDataContainer();
            var toAttachPDC = toAttachment.getPersistentDataContainer();

            fromAttachment.getPersistentDataContainer().set(attachedCableEntitiesKey, PersistentDataType.STRING, toAttachment.getUniqueId().toString());
            toAttachment.getPersistentDataContainer().set(attachedCableEntitiesKey, PersistentDataType.STRING, fromAttachment.getUniqueId().toString());

            //add the nodes to their cables
            PDCListHelper.addToPDCList(fromAttachPDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), from.getUniqueId().toString());
            PDCListHelper.addToPDCList(fromAttachPDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), to.getUniqueId().toString());
            PDCListHelper.addToPDCList(toAttachPDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), from.getUniqueId().toString());
            PDCListHelper.addToPDCList(toAttachPDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), to.getUniqueId().toString());

            return Pair.of(fromAttachment, toAttachment);
        }

        //same world
        else {
            System.out.println("CONNECTING SAME WORLD");

            //get midpoint location
            Vector midPoint = fromPosition.clone().midpoint(toPosition);
            Location midLocation = new Location(
                    from.getWorld(),
                    midPoint.getX(),
                    midPoint.getY(),
                    midPoint.getZ()
            );

            //rotate to face target
            midLocation.setDirection(toPosition.clone().subtract(fromPosition).normalize());

            //spawn the cable entity
            ItemDisplay attachment = createCableDisplayEntity(midLocation);

            //scale to distance
            double distance = fromPosition.clone().distance(toPosition);
            var transform = attachment.getTransformation();
            transform.getScale().set(1, 1, distance);
            attachment.setTransformation(transform);


            //link the cable entities
            var attachPDC = attachment.getPersistentDataContainer();

            //add the nodes to their cable
            PDCListHelper.addToPDCList(attachPDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), from.getUniqueId().toString());
            PDCListHelper.addToPDCList(attachPDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), to.getUniqueId().toString());

            return Pair.of(attachment, attachment);
        }
    }

    /**
     * Removes the attachment displays of a node
     * @param from attachable node
     */
    public void removeAttachmentDisplays(Interaction from)
    {
        String stringID = from.getUniqueId().toString();

        //clean up entity attachments
        var pdc = from.getPersistentDataContainer();
        List<String> cableAttachments = pdc.get(attachedCableEntitiesKey, PersistentDataType.LIST.strings());

        if(cableAttachments != null)
        {
            cableAttachments.forEach(stringKey -> {
                UUID key = UUID.fromString(stringKey);

                //delete from world & drop cable
                Entity cable = Bukkit.getEntity(key);

                if(cable == null)
                    return;

                //check for split cables
                String split = cable.getPersistentDataContainer().get(attachedCableEntitiesKey, PersistentDataType.STRING);

                if(split != null)
                {
                    //delete split
                    Nettachment.saveLoadManager.ensureEntityDeletion(UUID.fromString(split));
                }

                //break cable
                breakCable(cable);
            });
        }

        //check attached interactions for empty cables & remove this
        List<String> attachedNodes = pdc.get(attachedInteractionEntitiesKey, PersistentDataType.LIST.strings());

        if(attachedNodes != null) {
            attachedNodes.forEach(stringKey -> {
                UUID key = UUID.fromString(stringKey);

                //delete from world & drop cable
                Entity node = Bukkit.getEntity(key);

                if(node == null)
                {
                    Nettachment.saveLoadManager.markedPDCNodeConnectionRemoval.put(key, UUID.fromString(stringID));
                }
                else
                {
                    var nodePDC = node.getPersistentDataContainer();

                    //remove this node from the list
                    PDCListHelper.removeFromPDCList(nodePDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), stringID);

                    //remove null cables
                    PDCListHelper.editPDCList(nodePDC, attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), (list) -> {
                        list.removeIf(Objects::isNull);
                    });
                }
            });
        }

    }

    /**
     * Removes a single cable connection between two nodes
     */
    public void removeCableConnection(ItemDisplay cable)
    {
        //get nodes of attached interactions
        var nodeKeys = cable.getPersistentDataContainer().getOrDefault(CableLibrary.attachedInteractionEntitiesKey, PersistentDataType.LIST.strings(), List.of());

        List<Node> nodes =
                nodeKeys.stream()
                        .map(UUID::fromString)
                        .map(Bukkit::getEntity)
                        .map(entity -> entity instanceof Interaction ? (Interaction) entity : null)
                        .filter(Objects::nonNull)
                        .map(interaction -> Pair.of(ItemManager.getLibrary(interaction), interaction))
                        .map(
                                data -> data.getLeft() instanceof AttachableInteractionPlacementModule ?
                                        ((AttachableInteractionPlacementModule) data.getLeft()).getNode(data.getRight())
                                        : null
                        )
                        .filter(Objects::nonNull)
                        .toList();

        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                Nettachment.networkManager.disconnect(nodes.get(i), nodes.get(j));
            }
        }

        breakCable(cable);

    }

    //endregion



    //region Helpers

    /*=================================================================================================
                        -  Helpers  -
    =================================================================================================*/

    public void breakCable(Entity cable)
    {
        if(cable == null)
            return;

        cable.remove();
        cable.getWorld().dropItemNaturally(cable.getLocation(), getItem());
    }

    public ItemDisplay createCableDisplayEntity(Location location)
    {
        var displayStack = ItemStack.of(Material.STICK);
        displayStack.editMeta(meta -> meta.setItemModel(cableDisplayModelKey));

        return location.getWorld().spawn(
                location,
                ItemDisplay.class,
                (display) -> {
                    display.setItemStack(displayStack);
                }
        );
    }

    //endregion

    //region Events

    /*=================================================================================================
                        -  Events  -
    =================================================================================================*/

    @ItemEvent
    public void onCableConnectionDrop(PlayerDropItemEvent e)
    {
        System.out.println("Cable Drop");
        ItemStack itemStack = e.getItemDrop().getItemStack();
        if(isAttached(itemStack))
            CablePartialAttachmentManager.stopPartialAttachment(e.getItemDrop().getItemStack());
    }



    //endregion
}
