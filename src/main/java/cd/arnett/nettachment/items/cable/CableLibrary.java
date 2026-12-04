package cd.arnett.nettachment.items.cable;

import arnett.customItemsAPI.items.ItemLibrary;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

public class CableLibrary extends ItemLibrary {


    @Override
    public String name() {
        return "cable";
    }

    @Override
    public String displayName() {
        return "Cable";
    }

    @Override
    public NamespacedKey identifier() {
        return new NamespacedKey("nettachment", "cable");
    }

    @Override
    public NamespacedKey itemModelKey() {
        return new NamespacedKey("nettachment", "cable");
    }

    @Override
    public Material baseMaterial() {
        return Material.COPPER_INGOT;
    }

    /**
     * Changes the item to show that one side is attached
     */
    public void showAttachment(ItemStack item)
    {
        item.editMeta(meta -> {
            meta.setItemModel(new NamespacedKey("nettachment", "cable_attach"));
        });
    }

    /**
     * Changes the item to show that one side is not attached any longer
     */
    public void hideAttachment(ItemStack item)
    {
        item.editMeta(meta -> {
            meta.setItemModel(itemModelKey());
        });
    }
}
