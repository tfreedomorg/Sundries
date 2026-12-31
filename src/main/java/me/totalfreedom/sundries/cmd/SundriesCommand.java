package me.totalfreedom.sundries.cmd;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Team;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import me.totalfreedom.api.cmd.FCommand;
import me.totalfreedom.api.framework.IServiceManager;
import me.totalfreedom.sundries.Sundries;
import me.totalfreedom.api.util.FuzzyMatch;

public abstract class SundriesCommand extends FCommand
{
    private static final int NAMES_PER_PAGE = 40;

    protected final IServiceManager services()
    {
        return sundries().services();
    }

    /**
     * Sends a message that can use the configured {@code <success>} and {@code <highlight>} colors.
     */
    protected void success(CommandSender sender, String message, TagResolver... refs)
    {
        msg(sender, message, sundries().config().getMessageColors(), TagResolver.resolver(refs));
    }

    /**
     * One {@code - Label: value} line of a list about a player.
     */
    protected void line(CommandSender sender, String label, String value)
    {
        success(sender, "<gray> - <label>: <highlight><value></highlight>",
                Placeholder.unparsed("label", label),
                Placeholder.unparsed("value", value));
    }

    protected List<String> visibleNames(CommandSender sender, String partial)
    {
        return FuzzyMatch.filter(
                plugin().vanish().visiblePlayersFor(sender)
                        .stream()
                        .map(Player::getName)
                        .sorted()
                        .toList(),
                partial);
    }

    /**
     * A tag for {@code player}'s name in their scoreboard team's color. Without one, the name
     * takes the color of the surrounding tag, such as {@code <highlight>}.
     */
    protected TagResolver playerName(String key, Player player)
    {
        return Placeholder.component(key, Component.text(player.getName()).color(teamColor(player).orElse(null)));
    }

    /**
     * A tag listing the names, to be wrapped in {@code <highlight>}. The commas take the surrounding
     * color because we are professionals here. Only pass names limited to letters,
     * numbers, _, and -, like homes and warps, because the list is parsed.
     */
    protected TagResolver nameList(String key, Collection<String> names)
    {
        return Placeholder.parsed(key, names.stream()
                                            .sorted(String.CASE_INSENSITIVE_ORDER)
                                            .collect(Collectors.joining("</highlight>, <highlight>")));
    }

    /**
     * Shows one page of {@code names} under {@code title}, with clickable arrows to the pages
     * either side. The arrows call {@code openPage}, so the page they open reflects any changes
     * made since. {@code names} must not be empty.
     */
    protected void showNamePage(Player sender, String title, List<String> names, int page, IntConsumer openPage)
    {
        final int pages = (names.size() + NAMES_PER_PAGE - 1) / NAMES_PER_PAGE;

        if (page < 1 || page > pages)
        {
            msg(sender, "<red>Pick a page from 1 to <pages>.",
                    Placeholder.unparsed("pages", String.valueOf(pages)));
            return;
        }

        final List<String> shown = names.stream()
                                        .skip((long) (page - 1) * NAMES_PER_PAGE)
                                        .limit(NAMES_PER_PAGE)
                                        .toList();

        success(sender, "<success><title> (page <page>/<pages>): <highlight><names></highlight>",
                Placeholder.unparsed("title", title),
                Placeholder.unparsed("page", String.valueOf(page)),
                Placeholder.unparsed("pages", String.valueOf(pages)),
                nameList("names", shown));

        if (pages > 1)
            success(sender, "<highlight><previous></highlight> <gray>|</gray> <highlight><next></highlight>",
                    Placeholder.component("previous", pageButton("[« Previous]", page - 1, page > 1, openPage)),
                    Placeholder.component("next", pageButton("[Next »]", page + 1, page < pages, openPage)));
    }

    protected final Sundries sundries()
    {
        return JavaPlugin.getPlugin(Sundries.class);
    }

    private Optional<TextColor> teamColor(Player player)
    {
        return Optional.ofNullable(server().getScoreboardManager().getMainScoreboard().getEntryTeam(player.getName()))
                       .filter(Team::hasColor)
                       .map(Team::color)
                       .filter(color -> !NamedTextColor.WHITE.equals(color));
    }

    /**
     * A callback rather than a command click, because 1.21.6+ clients ask for confirmation before
     * running a permission-gated plugin command from the chat. Grayed out at either end, so that
     * buttons stay in the same place on every page.
     */
    private static Component pageButton(String label, int page, boolean enabled, IntConsumer openPage)
    {
        final Component text = Component.text(label);

        if (!enabled)
            return text.color(NamedTextColor.GRAY);

        return text.clickEvent(ClickEvent.callback(audience -> openPage.accept(page),
                ClickCallback.Options.builder()
                                     .uses(ClickCallback.UNLIMITED_USES)
                                     .build()));
    }
}
