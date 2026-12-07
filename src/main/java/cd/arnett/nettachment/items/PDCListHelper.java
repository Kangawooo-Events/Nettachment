package cd.arnett.nettachment.items;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.ListPersistentDataType;
import org.bukkit.persistence.PersistentDataContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class PDCListHelper {

    public static <T> void addToPDCList(PersistentDataContainer pdc, NamespacedKey listKey, ListPersistentDataType<?, T> listType, T value)
    {
        var list = pdc.get(listKey, listType);

        //initialize if null, otherwise convert to addable list type
        if(list == null)
            list = new ArrayList<>();
        else
            list = new ArrayList<>(list);

        list.add(value);

        //reapply lists
        pdc.set(listKey, listType, list);
    }

    public static <T> void removeFromPDCList(PersistentDataContainer pdc, NamespacedKey listKey, ListPersistentDataType<?, T> listType, T value)
    {
        var list = pdc.get(listKey, listType);

        //initialize if null, otherwise convert to addable list type
        if(list == null)
            return;
        else
            list = new ArrayList<>(list);

        list.remove(value);

        //reapply lists
        pdc.set(listKey, listType, list);
    }


    public static <T> void editPDCList(PersistentDataContainer pdc, NamespacedKey listKey, ListPersistentDataType<?, T> listType, Consumer<List<T>> editAction)
    {
        var list = pdc.get(listKey, listType);

        //initialize if null, otherwise convert to addable list type
        if(list == null)
            list = new ArrayList<>();
        else
            list = new ArrayList<>(list);

        editAction.accept(list);

        //reapply lists
        pdc.set(listKey, listType, list);
    }


}
