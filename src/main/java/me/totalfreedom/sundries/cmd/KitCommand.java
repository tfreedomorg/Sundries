package me.totalfreedom.sundries.cmd;

import java.util.List;
import java.util.regex.Pattern;

import org.bukkit.entity.Player;

import me.totalfreedom.sundries.kit.Kit;
import me.totalfreedom.sundries.kit.KitService;
import me.totalfreedom.api.util.FuzzyMatch;

public abstract class KitCommand extends SundriesCommand
{
    protected static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    protected final KitService kits()
    {
        return services().require(KitService.class);
    }

    protected List<String> matchingKits(String partial)
    {
        return FuzzyMatch.filter(kits().getKitNames(), partial);
    }

    /**
     * Completes only the kits {@code sender} is allowed to replace or delete.
     */
    protected List<String> changeableKits(Player sender, String partial, String othersPermission)
    {
        return FuzzyMatch.filter(kits().getKits()
                                       .stream()
                                       .filter(kit -> canChange(sender, kit, othersPermission))
                                       .map(Kit::name)
                                       .sorted(String.CASE_INSENSITIVE_ORDER)
                                       .toList(),
                partial);
    }

    /**
     * @return Whether {@code sender} created {@code kit} or has {@code othersPermission}.
     */
    protected boolean canChange(Player sender, Kit kit, String othersPermission)
    {
        return kit.creator().equals(sender.getUniqueId()) || plugin().ranks().hasPermission(sender, othersPermission);
    }

    /**
     * Shows one page of kit names, with clickable arrows to the pages either side.
     */
    protected void listKits(Player sender, int page)
    {
        final List<String> names = kits().getKitNames();

        if (names.isEmpty())
        {
            msg(sender, "<red>There aren't any kits. Create one with /createkit.");
            return;
        }

        showNamePage(sender, "Kits", names, page, next -> listKits(sender, next));
    }
}
