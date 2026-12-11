package cd.arnett.nettachment.network;

import cd.arnett.nettachment.network.node.Node;
import cd.arnett.nettachment.network.node.placeable.interaction.InteractionPlaceableNode;
import com.google.common.graph.GraphBuilder;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.Traverser;
import org.bukkit.Bukkit;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class NetworkManager implements ConfigurationSerializable {

    private final MutableGraph<Node> connections = GraphBuilder.undirected().build();
    private final HashMap<UUID, Network> networks = new HashMap<>();
    private final HashMap<UUID, Node> nodes = new HashMap<>();


    //region Managing Networks

    /*=================================================================================================
                        -  Managing Networks  -
    =================================================================================================*/

    /**
     * Connects two nodes, adds them if not present
     * @param nodeA
     * @param nodeB
     */
    public void connect(Node nodeA, Node nodeB)
    {
        //don't do anything if they are the same thing
        if (nodeA == nodeB)
            return;

        //add graph connection
        connections.putEdge(nodeA, nodeB);

        UUID networkAID = nodeA.getNetworkID();
        UUID networkBID = nodeB.getNetworkID();
        Network networkA = networks.get(networkAID);
        Network networkB = networks.get(networkBID);

        //process network if one doesn't have a network yet
        if(networkA == networkB)
        {
            //only do something here if they just both don't have a network yet
            if(networkA == null)
            {
                var newNetwork = new Network(UUID.randomUUID()).addNodeSilently(nodeA).addNodeSilently(nodeB);
                networks.put(newNetwork.networkID, newNetwork);
                newNetwork.notifyOscillation();
            }
        }
        else if(networkAID == null)
        {
            networkB.addNode(nodeA);
        }
        else if (networkBID == null)
        {
            networkA.addNode(nodeB);
        }
        else
        {
            //merge the smaller into bigger to save some processing time
            if(networkA.getNetworkSize() > networkB.getNetworkSize()){
                networkA.merge(networkB);
                networks.remove(networkBID);
            }
            else {
                networkB.merge(networkA);
                networks.remove(networkAID);
            }
        }
    }


    /**
     * Remove individual connection between two nodes
     * @param nodeA
     * @param nodeB
     */
    public void disconnect(Node nodeA, Node nodeB)
    {
        //if nodes aren't available to disconnect do nothing
        if(!connections.nodes().contains(nodeA) || !connections.nodes().contains(nodeB))
        {
            return;
        }

        connections.removeEdge(nodeA, nodeB);

        var oldNetwork = getNetwork(nodeB);
        if(oldNetwork == null)
        {
            throw new RuntimeException("Removal From a Network That Doesn't Exist");
        }

        var iterator = iterate(nodeA).iterator();
        boolean connected = false;
        HashSet<Node> finableFromA = new HashSet<>();

        while(!connected && iterator.hasNext())
        {
            var node = iterator.next();
            if(node == nodeB)
            {
                connected = true;
            }
            else {
                //track this as findable from A
                finableFromA.add(node);
            }
        }

        //if we are no longer connected then we need to split the network
        if(!connected)
        {
            //move all nodes finable from A to a new network

            if(finableFromA.size() > 1)
            {
                var newNetwork = new Network(UUID.randomUUID());
                finableFromA.forEach(node ->
                {
                    oldNetwork.removeNodeSilently(node);
                    newNetwork.addNodeSilently(node);
                });

                networks.put(newNetwork.networkID, newNetwork);
                newNetwork.notifyOscillation();
            }
            else
            {
                //if we are only the one element (which would be nodeA)
                //don't create a new network for it
                finableFromA.forEach(oldNetwork::removeNode);
            }

        }

        oldNetwork.notifyOscillation();
        if(oldNetwork.getNetworkSize() <= 0)
            networks.remove(oldNetwork.networkID);

    }

    /**
     * Remove completely, a node from the network
     */
    public void disconnect(Node node)
    {
        if(node == null)
            return;

        else if(!connections.nodes().contains(node))
        {
            nodes.remove(node.getID());
            return;
        }

        var edges = connections.incidentEdges(node);

        //remove each edge from this node
        new HashSet<>(edges).forEach(pair -> {
            disconnect(pair.nodeU(), pair.nodeV());
        });

        connections.removeNode(node);
        nodes.remove(node.getID());
    }

    /**
     * Saves a node (doesn't add to graph)
     */
    public void saveNode(Node node)
    {
        nodes.put(node.getID(), node);
        printNodes();
    }

    /**
     * Returns a node based on it's ID
     */
    public Node getNode(UUID id)
    {
        return nodes.get(id);
    }

    /**
     * @return Whether these two nodes already have a direct connection
     */
    public boolean areDirectlyConnected(Node node1, Node node2)
    {
        return connections.hasEdgeConnecting(node1, node2);
    }

    public void printNodes()
    {
        System.out.println("NODES");
        connections.nodes().forEach((node) -> {
            System.out.println(node.getID());
            connections.incidentEdges(node).forEach(edge -> {
                System.out.println("\t" + edge.nodeV() + " - " + edge.nodeU());
            });
        });
    }

    //endregion

    //region Helper

    /*=================================================================================================
                        -  Helper  -
    =================================================================================================*/

    /**
     * Gets the network of a given node MAY BE NULL if none is present
     * @param node
     */
    public Network getNetwork(Node node)
    {
        return networks.get(node.getNetworkID());
    }

    /**
     * Checks whether two nodes are connected based on the connections graph
     * @param nodeA
     */
    public Iterable<Node> iterate(Node nodeA)
    {
        return  Traverser.forGraph(connections).depthFirstPreOrder(nodeA);
    }


    //endregion

    //region Save/Load

    /*=================================================================================================
                        -  Save/Load  -
    =================================================================================================*/

    @Override
    public @NotNull Map<String, Object> serialize() {
        return Map.of(
                "nodes", nodes.values().stream().toList(),
                "edges", connections.edges().stream().map(edge -> List.of(edge.nodeU(), edge.nodeV())).toList()
        );
    }

    public static NetworkManager deserialize(Map<String, Object> serialized)
    {
        System.out.println("desearlizing nodes");

        List<Node> nodes = (List<Node>) serialized.get("nodes");
        List<List<Node>> edges = (List<List<Node>>) serialized.get("edges");
        var manager = new NetworkManager();

        System.out.println(nodes.size());
        //add nodes to graph
        nodes.stream().filter(Objects::nonNull).toList().forEach(node -> {
            manager.saveNode(node);
            System.out.println("addonmg mpde");
        });

        //add edges to graph
        edges.forEach(edge -> {
            Node n1 = edge.get(0);
            Node n2 = edge.get(1);

            if(n1 != null && n2 != null)
            {
                System.out.println("addonmg edge");
                manager.connect(n1, n2);
            }
        });

        return manager;
    }


    //endregion

}
