package cd.arnett.nettachment.items.debug;

import arnett.customItemsAPI.ItemManager;
import arnett.customItemsAPI.items.ItemLibrary;
import cd.arnett.nettachment.Nettachment;
import cd.arnett.nettachment.items.interaction.AttachableInteractionPlacementModule;
import cd.arnett.nettachment.network.Network;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.ItemStack;

public class NetworkDebuggerLib extends ItemLibrary {
    @Override
    public String name() {
        return "network_debugger";
    }

    @Override
    public String displayName() {
        return "Network Debugger";
    }

    @Override
    public NamespacedKey identifier() {
        return new NamespacedKey(Nettachment.singleton, "network_debugger");
    }

    @Override
    public NamespacedKey itemModelKey() {
        return new NamespacedKey("minecraft", "warped_fungus_on_a_stick");
    }

    @Override
    public Material baseMaterial() {
        return Material.WARPED_FUNGUS_ON_A_STICK;
    }

    @Override
    public void onPlayerInteractWithItemAtEntity(PlayerInteractAtEntityEvent e) {
        Entity entity = e.getRightClicked();
        Player player = e.getPlayer();

        if(entity instanceof Interaction interaction && ItemManager.getLibrary(entity) instanceof AttachableInteractionPlacementModule attachable)
        {
            player.sendMessage(MiniMessage.miniMessage().deserialize("<bold><color:#ff0a4b>Network Debug:"));
            Network network = attachable.getNetwork(interaction);

            if(network == null)
            {
                player.sendMessage(MiniMessage.miniMessage().deserialize("    <color:#ff0a4b>Not Part of a Network"));
                return;
            }

            player.sendMessage(MiniMessage.miniMessage().deserialize("  <color:#38ff7e>ID: " + network.getNetworkID()));
            player.sendMessage(MiniMessage.miniMessage().deserialize("  <color:#38ff7e>Nodes: " + network.getNetworkSize()));
            player.sendMessage(MiniMessage.miniMessage().deserialize("  <color:#38ff7e>Values: "));

            network.getAllValues().forEach((namespacedKey, networkValues) -> {
                player.sendMessage(MiniMessage.miniMessage().deserialize("    <color:#38ff7e>" + namespacedKey + " : "));
                networkValues.forEach(networkValue -> {
                    player.sendMessage(MiniMessage.miniMessage().deserialize("        <color:#ffe25e>" + networkValue.getValue()));
                });
            });
        }
    }
}
