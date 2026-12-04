package cd.arnett.nettachment.network.node.placeable;

import cd.arnett.nettachment.network.node.Node;

public abstract class PlaceableNode<T> extends Node {

    final T placeable;

    public PlaceableNode(T placeable) {
        this.placeable = placeable;
    }

    public T getPlaceable() {
        return placeable;
    }

}
