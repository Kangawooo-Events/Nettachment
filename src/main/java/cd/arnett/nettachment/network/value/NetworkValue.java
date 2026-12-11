package cd.arnett.nettachment.network.value;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class NetworkValue<T> implements ConfigurationSerializable {

    //region Properties

    /*=================================================================================================
                        -  Properties  -
    =================================================================================================*/

    T value;
    final UUID placeableID;

    //endregion



    //region Constructor

    /*=================================================================================================
                        -  Constructor  -
    =================================================================================================*/

    public NetworkValue(T value, UUID placeableID)
    {
        this.value = value;
        this.placeableID = placeableID;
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
                "value", value,
                "id", placeableID
        );
    }


    public static <T> NetworkValue<T> deserialize(Map<String, Object> serialized)
    {
        return new NetworkValue<T>(
                (T)serialized.get("value"),
                UUID.fromString((String) serialized.get("id"))
        );
    }

    //endregion

}
