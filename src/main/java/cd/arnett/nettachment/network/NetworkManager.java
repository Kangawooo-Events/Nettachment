package cd.arnett.nettachment.network;

import cd.arnett.nettachment.network.node.Node;
import com.google.common.graph.GraphBuilder;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.Traverser;

import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;

public class NetworkManager {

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
                var newNetwork = new Network(UUID.randomUUID()).addNode(nodeA).addNode(nodeB);
                networks.put(newNetwork.networkID, newNetwork);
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
            var newNetwork = new Network(UUID.randomUUID());
            networks.put(newNetwork.networkID, newNetwork);

            if(finableFromA.size() > 1)
            {
                finableFromA.forEach(node ->
                {
                    oldNetwork.removeNode(node);
                    newNetwork.addNode(node);
                });
            }
            else
            {
                //if we are only the one element (which would be nodeA)
                //don't create a new network for it
                finableFromA.forEach(oldNetwork::removeNode);
            }
        }

    }

    /**
     * Remove completely, a node from the network
     */
    public void disconnect(Node node)
    {
        if(!connections.nodes().contains(node))
            return;

        var edges = connections.incidentEdges(node);

        //remove each edge from this node
        edges.forEach(pair -> {
            disconnect(pair.nodeU(), pair.nodeV());
        });

        connections.removeNode(node);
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


}
