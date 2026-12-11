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
        networkB.nodes.forEach(this::addNodeSilently);
        networkB.nodes.clear();
        notifyOscillation();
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
        Network net = addNodeSilently(node);
        notifyOscillation();
        return net;
    }

    /**
     * adds a node to this network without notifying of oscillation
     * @param node
     */
    public Network addNodeSilently(Node node)
    {
        nodes.add(node);
        node.setNetworkID(networkID);

        //add network values
        node.getNetworkValues().forEach((key, value) -> {
            networkValues.computeIfAbsent(key, (k) -> new ArrayList<>()).add(value);
        });

        return this;
    }

    /**
     * removes a node from this network
     * @param node
     */
    public Network removeNode(Node node)
    {
        Network net = removeNodeSilently(node);
        node.onNetworkRemoval(this);
        notifyOscillation();
        return net;
    }

    /**
     * removes a node from this network without triggering the oscillation
     * @param node
     */
    public Network removeNodeSilently(Node node)
    {
        nodes.remove(node);
        node.setNetworkID(null);

        //remove network values
        node.getNetworkValues().forEach((key, value)  -> {
            var values = networkValues.get(key);
            if (values != null) {
                values.remove(value);
            }
        });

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
    public List<NetworkValue<?>> getValues(NamespacedKey identifier)
    {
        return networkValues.get(identifier);
    }

    public HashMap<NamespacedKey, ArrayList<NetworkValue<?>>> getAllValues()
    {
        return new HashMap<>(networkValues);
    }

    void notifyOscillation()
    {
        nodes.forEach(node -> {
            node.onNetworkOscillate(this);
        });
    }

    public UUID getNetworkID() {
        return networkID;
    }
}
