package cd.arnett.nettachment.network.value;

import cd.arnett.nettachment.network.node.Node;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class NetworkValue<T> implements ConfigurationSerializable {

    //region Properties

    /*=================================================================================================
                        -  Properties  -
    =================================================================================================*/

    T value;

    final NamespacedKey valueIdentifier;

    //endregion



    //region Constructor

    /*=================================================================================================
                        -  Constructor  -
    =================================================================================================*/

    public NetworkValue(T value, NamespacedKey valueIdentifier)
    {
        this.value = value;
        this.valueIdentifier = valueIdentifier;
    }


    //endregion



    //region Methods

    /*=================================================================================================
                        -  Methods  -
    =================================================================================================*/

    public T getValue() {
        return value;
    }

    public void setValue(T value) {
        this.value = value;
    }

    //endregion


    //region Save/Load

    /*=================================================================================================
                        -  Save/Load  -
    =================================================================================================*/

    @Override
    public @NotNull Map<String, Object> serialize() {
        return Map.of(
                "type", valueIdentifier.toString(),
                "value", value
        );
    }


    public static <T> NetworkValue<T> deserialize(Map<String, Object> serialized)
    {
        return new NetworkValue<T>(
                (T)serialized.get("value"),
                NamespacedKey.fromString((String)serialized.get("type"))
        );
    }

    //endregion

}
