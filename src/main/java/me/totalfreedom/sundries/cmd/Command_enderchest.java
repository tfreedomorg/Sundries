package me.totalfreedom.sundries.cmd;

import java.util.List;

import org.bukkit.entity.Player;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;

@Command(name = "enderchest", description = "Opens your ender chest.", usage = "/enderchest [player]", aliases = {"ec", "echest", "endersee"})
@Permission(permission = "tfm.player.enderchest", source = SourceType.ONLY_IN_GAME)
public class Command_enderchest extends InventoryCommand
{
    @Completer(value = "", position = 0)
    public List<String> completePlayer(Player sender, String partial)
    {
        if (!isAdmin(sender))
            return List.of();

        return visibleNames(sender, partial);
    }

    @Callback
    public void openOwn(Player sender)
    {
        sender.openInventory(sender.getEnderChest());
    }

    @Callback
    @Permission(permission = "tfm.admin.enderchest.others", source = SourceType.ONLY_IN_GAME)
    public void openOther(Player sender, @Resolve("PlayerName") String target)
    {
        runOpenInv(sender, "openender", target);
    }
}
