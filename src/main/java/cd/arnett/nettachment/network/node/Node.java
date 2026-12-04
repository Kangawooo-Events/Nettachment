package cd.arnett.nettachment.network.node;

import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.network.Network;
import cd.arnett.nettachment.network.value.NetworkValue;

import java.util.List;
import java.util.UUID;

public abstract class Node {

    private List<NetworkValue<?>> providedValues;
    private UUID networkID;

    /**
     * @return the id attached to this node. Intended to be the UUID tagged to the placed object this is representing
     */
    public abstract UUID getID();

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

    //region Helper

    /*=================================================================================================
                        -    -
    =================================================================================================*/


    /**
     * @return The network this node belongs to
     */
    public Network getNetwork()
    {
        return Nettachment.networkManager.getNetwork(this);
    }


    //endregion

}
