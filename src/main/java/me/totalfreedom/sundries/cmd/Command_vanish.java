package me.totalfreedom.sundries.cmd;

import org.bukkit.entity.Player;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.sundries.vanish.VanishService;

@Command(name = "vanish", description = "Hide from everyone but admins.", usage = "/vanish [-s]", aliases = {"v"})
@Permission(permission = "tfm.admin.vanish", source = SourceType.ONLY_IN_GAME)
public class Command_vanish extends SundriesCommand
{
    @Callback
    public void toggle(Player sender)
    {
        toggleVanish(sender, false);
    }

    @Callback
    @Subcommand("-s")
    public void toggleSilently(Player sender)
    {
        toggleVanish(sender, true);
    }

    /**
     * {@code silent} skips the fake quit or join. Coming back is also silent when the vanish was,
     * since nobody without admin saw them leave.
     */
    private void toggleVanish(Player sender, boolean silent)
    {
        final VanishService vanish = services().require(VanishService.class);

        if (vanish.isVanished(sender))
        {
            final boolean quietly = silent || vanish.isSilent(sender);
            vanish.unvanish(sender);

            if (!quietly)
                vanish.announceFakeJoin(sender);

            success(sender, "<success>You are no longer vanished.");
        }
        else
        {
            vanish.vanish(sender, silent);

            if (!silent)
                vanish.announceFakeQuit(sender);

            success(sender, silent
                    ? "<success>You are now <highlight>silently</highlight> vanished."
                    : "<success>You are now vanished.");
        }
    }
}
