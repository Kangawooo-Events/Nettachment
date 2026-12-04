package cd.arnett.nettachment.network.node.placeable.interaction;

import cd.arnett.nettachment.network.node.placeable.PlaceableNode;
import org.bukkit.entity.Interaction;

import java.util.UUID;

public class InteractionPlaceableNode extends PlaceableNode<Interaction> {
    
    public InteractionPlaceableNode(Interaction placeable) {
        super(placeable);
    }

    @Override
    public UUID getID() {
        return getPlaceable().getUniqueId();
    }
}
