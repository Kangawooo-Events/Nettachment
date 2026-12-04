package cd.arnett.nettachment.network.value;

import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public abstract class NetworkValue<T> {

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

    /**
     * Totals multiple network value parts into a single one
     * @param parts Each part of the total (including this)
     * @return total
     */
    public abstract T total(ArrayList<NetworkValue<?>> parts);


    public T getValue() {
        return value;
    }

    public void setValue(T value) {
        this.value = value;
    }


    //endregion

}
