package me.totalfreedom.sundries.cmd;

import java.util.List;
import java.util.OptionalLong;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.totalfreedommod.cmd.internal.FuzzyMatch;

@Command(name = "ptime", description = "Adjust player's client time.", usage = "/ptime <get | reset | time> [player]", aliases = {"playertime"})
@Permission(permission = "tfm.player.ptime", source = SourceType.ONLY_IN_GAME)
public class Command_ptime extends SundriesCommand
{
    private static final List<String> TIMES = List.of(
            "afternoon", "day", "get", "midnight", "morning", "night", "noon", "reset",
            "sunrise", "sunset");

    @Completer(value = "", position = 0)
    public List<String> completeFirst(CommandSender sender, String partial)
    {
        return FuzzyMatch.filter(TIMES, partial);
    }

    @Completer(value = "", position = 1)
    public List<String> completeSecond(CommandSender sender, String partial)
    {
        return visibleNames(sender, partial);
    }

    @Callback
    @Subcommand("get")
    public void getTimeSelf(Player sender)
    {
        getTime(sender, sender);
    }

    @Callback
    @Subcommand("get")
    @Permission(permission = "tfm.admin.ptime.others")
    public void getTimeOther(CommandSender sender, Player target)
    {
        getTime(sender, target);
    }

    @Callback
    @Subcommand("reset")
    public void resetTimeSelf(Player sender)
    {
        resetTime(sender, sender);
    }

    @Callback
    @Subcommand("reset")
    @Permission(permission = "tfm.admin.ptime.others")
    public void resetTimeOther(CommandSender sender, Player target)
    {
        resetTime(sender, target);
    }

    @Callback
    public void setTimeSelf(Player sender, String time)
    {
        setTime(sender, sender, time);
    }

    @Callback
    @Permission(permission = "tfm.admin.ptime.others")
    public void setTimeOther(CommandSender sender, String time, Player target)
    {
        setTime(sender, target, time);
    }

    private void setTime(CommandSender sender, Player target, String input)
    {
        final OptionalLong parsed = parseTime(input);
        if (parsed.isEmpty())
        {
            msg(sender, "<red>Invalid time. Use a time name, clock time, or ticks.");
            return;
        }

        final long ticks = parsed.getAsLong();

        target.setPlayerTime(ticks - target.getWorld().getTime(), true);

        final String time = formatTime(ticks);

        if (sender.equals(target))
            success(sender, "<success>Your client time has been set to <highlight><time></highlight>.",
                    Placeholder.unparsed("time", time));
        else
        {
            success(sender, "<success>Set <highlight><target></highlight>'s client time to <highlight><time></highlight>.",
                    playerName("target", target),
                    Placeholder.unparsed("time", time));
        }
    }

    private void getTime(CommandSender sender, Player target)
    {
        final String time = formatTime(target.getPlayerTime());

        success(sender,"<success><highlight><target></highlight>'s time is <highlight><time></highlight>.",
                playerName("target", target),
                Placeholder.unparsed("time", time));
    }

    private void resetTime(CommandSender sender, Player target)
    {
        target.resetPlayerTime();

        if (sender.equals(target))
            success(sender, "<success>Your client time has been reset to match the server.");
        else
        {
            success(sender, "<success>Reset <highlight><target></highlight>'s client time.",
                    playerName("target", target));
        }
    }

    private OptionalLong parseTime(String input)
    {
        return switch (input.toLowerCase())
        {
            case "sunrise" -> OptionalLong.of(23000);
            case "morning", "day" -> OptionalLong.of(1000);
            case "noon", "afternoon" -> OptionalLong.of(6000);
            case "sunset" -> OptionalLong.of(12000);
            case "night" -> OptionalLong.of(14000);
            case "midnight" -> OptionalLong.of(18000);
            default -> parseCustomTime(input.toLowerCase());
        };
    }

    private OptionalLong parseCustomTime(String input)
    {
        try
        {
            if (input.endsWith("am") || input.endsWith("pm"))
            {
                final boolean pm = input.endsWith("pm");
                final int hour = Integer.parseInt(input.substring(0, input.length() - 2));

                if (hour < 1 || hour > 12)
                    return OptionalLong.empty();

                final int hour24 = (hour % 12) + (pm ? 12 : 0);

                return OptionalLong.of(Math.floorMod((hour24 - 6) * 1000L, 24000L));
            }

            final String value = input.endsWith("ticks")
                    ? input.substring(0, input.length() - 5)
                    : input;

            final long ticks = Long.parseLong(value);

            return ticks >= 0 && ticks < 24000
                    ? OptionalLong.of(ticks)
                    : OptionalLong.empty();
        }
        catch (NumberFormatException ex)
        {
            return OptionalLong.empty();
        }
    }

    private String formatTime(long ticks)
    {
        final long time = Math.floorMod(ticks, 24000L);
        final int totalMinutes = (int) (((time + 6000L) % 24000L) * 60 / 1000);
        final int hour = totalMinutes / 60;
        final int minute = totalMinutes % 60;
        final int hour12 = hour % 12 == 0 ? 12 : hour % 12;

        return String.format("%02d:%02d or %d:%02d %s or %d ticks",
                hour, minute, hour12, minute, hour < 12 ? "AM" : "PM", time);
    }
}
