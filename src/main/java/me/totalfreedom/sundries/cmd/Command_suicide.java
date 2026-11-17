package me.totalfreedom.sundries.cmd;

import org.bukkit.entity.Player;

import me.totalfreedom.api.cmd.annotation.Callback;
import me.totalfreedom.api.cmd.annotation.Command;
import me.totalfreedom.api.cmd.annotation.Permission;
import me.totalfreedom.api.cmd.SourceType;

@Command(name = "suicide", description = "Causes you to perish.", usage = "/suicide")
@Permission(permission = "tfm.player.suicide", source = SourceType.ONLY_IN_GAME)
public class Command_suicide extends SundriesCommand
{
    @Callback
    public void suicide(Player sender)
    {
        sender.kill();
    }
}