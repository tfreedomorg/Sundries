package me.totalfreedom.sundries.cmd;

import java.util.List;

import org.bukkit.entity.Player;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;

@Command(name = "invsee", description = "Opens a player's inventory.", usage = "/invsee <player>")
@Permission(permission = "tfm.admin.invsee", source = SourceType.ONLY_IN_GAME)
public class Command_invsee extends InventoryCommand
{
    @Completer(value = "", position = 0)
    public List<String> completePlayer(Player sender, String partial)
    {
        return visibleNames(sender, partial);
    }

    @Callback
    public void open(Player sender, @Resolve("PlayerName") String target)
    {
        runOpenInv(sender, "openinv", target);
    }
}
