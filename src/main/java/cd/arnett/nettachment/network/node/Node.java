package cd.arnett.nettachment.network.node;

import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.network.Network;
import cd.arnett.nettachment.network.value.NetworkValue;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public abstract class Node implements ConfigurationSerializable {

    protected HashMap<NamespacedKey, NetworkValue<?>> networkValues;
    protected UUID networkID;


    public Node(HashMap<NamespacedKey, NetworkValue<?>> networkValues)
    {
        this.networkValues = networkValues;
    }


    /**
     * @return the id attached to this node. Intended to be the UUID tagged to the placed object this is representing
     */
    public abstract UUID getID();

    /**
     * Called to notify this node that the network has updated
     */
    public abstract void onNetworkOscillate(Network network);

    /**
     * Called to notify this node has been removed from its network and not placed into a new one
     */
    public abstract void onNetworkRemoval(Network network);

    /**
     * @return The ID of the network this node belongs to
     */
    public UUID getNetworkID()
    {
        return networkID;
    }

    /**
     * Sets the newtwork id of this node
     * @param id ID of network to set to
     */
    public void setNetworkID(UUID id)
    {
        networkID = id;
    }


    //region NetworkValues

    /*=================================================================================================
                        -  NetworkValues  -
    =================================================================================================*/

    public HashMap<NamespacedKey, NetworkValue<?>> getNetworkValues() {
        return networkValues;
    }

    public NetworkValue<?> getNetworkValue(NamespacedKey key) {
        return networkValues.get(key);
    }

    //endregion



    //region Helper

    /*=================================================================================================
                        -  Helper  -
    =================================================================================================*/


    /**
     * @return The network this node belongs to
     */
    public Network getNetwork()
    {
        return Nettachment.networkManager.getNetwork(this);
    }


    //endregion


    //region Save / Load

    /*=================================================================================================
                        -  Save / Load  -
    =================================================================================================*/

    @Override
    public @NotNull Map<String, Object> serialize() {
        return Map.of(
                "ID", getID().toString(),
                "network-values", networkValues.entrySet().stream().collect(
                        Collectors.toMap(
                                entry -> entry.getKey().toString(),
                                Map.Entry::getValue
                        )
                )
        );
    }

    public static HashMap<NamespacedKey, NetworkValue<?>> deserializeNetworkValues(Map<String, Object> map)
    {
        var stringMap = (Map<String, NetworkValue<?>>)map.get("network-values");
        return new HashMap<>(stringMap.entrySet().stream().collect(Collectors.toMap(
                entry -> NamespacedKey.fromString(entry.getKey()),
                Map.Entry::getValue
        )));
    }

    //endregion

}
