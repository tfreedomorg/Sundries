package me.totalfreedom.sundries.cmd;

import java.util.List;
import java.util.Optional;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.WeatherType;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.totalfreedommod.cmd.internal.FuzzyMatch;

@Command(name = "pweather", description = "Adjust a player's client weather.", usage = "/pweather <get | reset | weather> [player]", aliases = {"playerweather"})
@Permission(permission = "tfm.player.pweather", source = SourceType.ONLY_IN_GAME)
public class Command_pweather extends SundriesCommand
{
    private static final List<String> WEATHERS = List.of(
            "get", "reset", "storm", "sun");

    @Completer(value = "", position = 0)
    public List<String> completeFirst(CommandSender sender, String partial)
    {
        return FuzzyMatch.filter(WEATHERS, partial);
    }

    @Completer(value = "", position = 1)
    public List<String> completeSecond(CommandSender sender, String partial)
    {
        return visibleNames(sender, partial);
    }

    @Callback
    @Subcommand("get")
    public void getWeatherSelf(Player sender)
    {
        getWeather(sender, sender);
    }

    @Callback
    @Subcommand("get")
    @Permission(permission = "tfm.admin.pweather.others")
    public void getWeatherOther(CommandSender sender, Player target)
    {
        getWeather(sender, target);
    }

    @Callback
    @Subcommand("reset")
    public void resetWeatherSelf(Player sender)
    {
        resetWeather(sender, sender);
    }

    @Callback
    @Subcommand("reset")
    @Permission(permission = "tfm.admin.pweather.others")
    public void resetWeatherOther(CommandSender sender, Player target)
    {
        resetWeather(sender, target);
    }

    @Callback
    public void setWeatherSelf(Player sender, String weather)
    {
        setWeather(sender, sender, weather);
    }

    @Callback
    @Permission(permission = "tfm.admin.pweather.others")
    public void setWeatherOther(CommandSender sender, String weather, Player target)
    {
        setWeather(sender, target, weather);
    }

    private void setWeather(CommandSender sender, Player target, String input)
    {
        final Optional<WeatherType> parsed = parseWeather(input);
        if (parsed.isEmpty())
        {
            msg(sender, "<red>Invalid weather. Use sun or storm.");
            return;
        }

        final WeatherType weather = parsed.get();
        target.setPlayerWeather(weather);

        final String weatherName = formatWeather(weather);

        if (sender.equals(target))
            success(sender, "<success>Your client weather has been set to <highlight><weather></highlight>.",
                    Placeholder.unparsed("weather", weatherName));
        else
        {
            success(sender, "<success>Set <highlight><target></highlight>'s client weather to <highlight><weather></highlight>.",
                    playerName("target", target),
                    Placeholder.unparsed("weather", weatherName));
        }
    }

    private void getWeather(CommandSender sender, Player target)
    {
        final WeatherType weather = target.getPlayerWeather();

        if (weather == null)
        {
            final String current = target.getWorld().hasStorm() ? "storm" : "sun";

            success(sender, "<success><highlight><target></highlight>'s weather is normal and matches the server (<highlight><weather></highlight>).",
                    playerName("target", target),
                    Placeholder.unparsed("weather", current));
            return;
        }

        success(sender, "<success><highlight><target></highlight>'s client weather is set to <highlight><weather></highlight>.",
                playerName("target", target),
                Placeholder.unparsed("weather", formatWeather(weather)));
    }

    private void resetWeather(CommandSender sender, Player target)
    {
        target.resetPlayerWeather();

        if (sender.equals(target))
            success(sender, "<success>Your client weather has been reset to match the server.");
        else
        {
            success(sender, "<success>Reset <highlight><target></highlight>'s client weather.",
                    playerName("target", target));
        }
    }

    private Optional<WeatherType> parseWeather(String input)
    {
        return switch (input.toLowerCase())
        {
            case "sun" -> Optional.of(WeatherType.CLEAR);
            case "storm" -> Optional.of(WeatherType.DOWNFALL);
            default -> Optional.empty();
        };
    }

    private String formatWeather(WeatherType weather)
    {
        return weather == WeatherType.CLEAR ? "sun" : "storm";
    }
}