package me.totalfreedom.sundries.cmd;

import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.sundries.util.Repair;
import me.totalfreedom.api.util.FuzzyMatch;

@Command(name = "repair", description = "Repair the item you're holding, or everything you're carrying.", usage = "/repair [hand | all]", aliases = {"fix"})
@Permission(permission = "tfm.player.repair", source = SourceType.ONLY_IN_GAME)
public class Command_repair extends SundriesCommand
{
    private static final List<String> MODES = List.of("hand", "all");

    @Completer(value = "", position = 0)
    public List<String> completeMode(CommandSender sender, String partial)
    {
        return FuzzyMatch.filter(MODES, partial);
    }

    @Callback
    public void repairHeld(Player sender)
    {
        success(sender, Repair.repairHand(sender));
    }

    @Callback
    @Subcommand("hand")
    public void repairHand(Player sender)
    {
        success(sender, Repair.repairHand(sender));
    }

    @Callback
    @Subcommand("all")
    public void repairAll(Player sender)
    {
        success(sender, Repair.repairAll(sender));
    }
}
