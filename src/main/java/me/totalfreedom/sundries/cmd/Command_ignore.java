package me.totalfreedom.sundries.cmd;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.api.player.IPlayerData;
import me.totalfreedom.sundries.ignore.IgnoreService;
import me.totalfreedom.sundries.teleport.TeleportRequestService;

@Command(name = "ignore", description = "Hide a player's chat, messages, mail, and teleport requests, or stop hiding them.", usage = "/ignore [player]")
@Permission(permission = "tfm.player.ignore", source = SourceType.ONLY_IN_GAME)
public class Command_ignore extends SundriesCommand
{
    @Completer(value = "", position = 0)
    public List<String> completePlayer(CommandSender sender, String partial)
    {
        return visibleNames(sender, partial);
    }

    @Callback
    public void listIgnored(Player sender)
    {
        final List<String> names = ignores().getIgnored(sender.getUniqueId())
                                            .stream()
                                            .map(server()::getOfflinePlayer)
                                            .map(OfflinePlayer::getName)
                                            .filter(Objects::nonNull)
                                            .toList();

        if (names.isEmpty())
        {
            success(sender, "<success>You aren't ignoring anyone.");
            return;
        }

        success(sender, "<success>You're ignoring: <highlight><names></highlight>", nameList("names", names));
    }

    @Callback
    public void toggle(Player sender, @Resolve("PlayerName") String name)
    {
        Optional.ofNullable(plugin().players().getData(name))
                .ifPresentOrElse(data -> toggle(sender, data),
                        () -> msg(sender, "<red>Nobody by that name has played here."));
    }

    /**
     * Replies the same way whether an admin is online, offline, or vanished, so this can't be used
     * to find out which.
     */
    private void toggle(Player sender, IPlayerData target)
    {
        final UUID uuid = sender.getUniqueId();
        final UUID targetUuid = target.getUuid();

        if (uuid.equals(targetUuid))
        {
            msg(sender, "<red>You can't ignore yourself.");
            return;
        }

        final boolean ignoring = !ignores().getIgnored(uuid).contains(targetUuid);

        if (ignoring && target.isActiveStaff())
        {
            msg(sender, "<red>You can't ignore an admin.");
            return;
        }

        ignores().setIgnored(uuid, targetUuid, ignoring);

        // Drops a request they sent before being ignored
        if (ignoring)
            services().require(TeleportRequestService.class).takeFrom(uuid, targetUuid);

        success(sender, ignoring
                        ? "<success>You're now ignoring <highlight><target></highlight>. Use /ignore <target> again to stop."
                        : "<success>You're no longer ignoring <highlight><target></highlight>.",
                Placeholder.unparsed("target", target.getUsername()));
    }

    private IgnoreService ignores()
    {
        return services().require(IgnoreService.class);
    }
}
