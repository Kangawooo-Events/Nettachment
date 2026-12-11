package cd.arnett.nettachment.network.node.placeable.interaction;

import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.network.Network;
import cd.arnett.nettachment.network.node.Node;
import cd.arnett.nettachment.network.value.NetworkValue;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class InteractionPlaceableNode extends Node {

    final UUID placeableID;

    public InteractionPlaceableNode(HashMap<NamespacedKey, NetworkValue<?>> networkValues, UUID placeableID) {
        super(networkValues);
        this.placeableID = placeableID;
    }

    @Override
    public UUID getID() {
        return placeableID;
    }

    @Override
    public void onNetworkOscillate(Network network) {
        Nettachment.saveLoadManager.ensureNetworkUpdate(placeableID);
    }

    @Override
    public void onNetworkRemoval(Network network) {
        Nettachment.saveLoadManager.ensureNetworkRemoval(placeableID);
    }

    public static InteractionPlaceableNode deserialize(Map<String, Object> serialized)
    {
        UUID id = UUID.fromString((String)serialized.get("ID"));
        return new InteractionPlaceableNode(deserializeNetworkValues(serialized), id);
    }

}
