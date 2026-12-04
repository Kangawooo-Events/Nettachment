package cd.arnett.nettachment.network;

import cd.arnett.nettachment.network.node.Node;
import cd.arnett.nettachment.network.value.NetworkValue;
import org.bukkit.NamespacedKey;

import java.util.*;

public class Network {

    HashSet<Node> nodes = new HashSet<>();
    HashMap<NamespacedKey, ArrayList<NetworkValue<?>>> networkValues = new HashMap<>();
    UUID networkID;

    /**
     * @param uuid ID of network
     */
    public Network(UUID uuid) {
        networkID = uuid;
    }

    /**
     * Merges this network with another. DOES NOT REMOVE FROM NETWORK MANAGER
     * @param networkB other network
     */
    public void merge(Network networkB) {
        networkB.nodes.forEach(this::addNode);
        networkB.nodes.clear();
    }

    /**
     * @return Number of nodes in this network
     */
    public int getNetworkSize()
    {
        return nodes.size();
    }

    /**
     * adds a node to this network
     * @param node
     */
    public Network addNode(Node node)
    {
        nodes.add(node);
        node.setNetworkID(networkID);

        return this;
    }

    /**
     * removes a node from this network
     * @param node
     */
    public Network removeNode(Node node)
    {
        nodes.remove(node);
        node.setNetworkID(null);

        return this;
    }

    /**
     * clears all node data from this network
     */
    public void clear()
    {
        nodes.forEach(this::removeNode);
    }


    /**
     * Totals multiple network value parts into a single one.
     * If T is not the correct type, this will likely throw a casting error
     * @param identifier key to network value type to total
     * @return total
     */
    public <T> T total(NamespacedKey identifier)
    {
        var collection = networkValues.get(identifier);

        //does not contain value
        if(collection == null)
            return null;

        return (T) collection.getFirst().total(collection);
    }

}
