package me.totalfreedom.sundries.cmd;

import java.util.List;

import org.bukkit.command.CommandSender;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.api.util.FuzzyMatch;

@Command(name = "info", description = "Shows information about the server.", usage = "/info [page]")
@Permission(permission = "tfm.server.info", source = SourceType.BOTH)
public class Command_info extends InfoCommand
{
    @Completer(value = "", position = 0)
    public List<String> completePage(CommandSender sender, String partial)
    {
        return FuzzyMatch.filter(info().getPageNames(), partial);
    }

    @Callback
    public void listPages(CommandSender sender)
    {
        final List<String> names = info().getPageNames();

        if (names.isEmpty())
        {
            msg(sender, "<red>There are no info pages.");
            return;
        }

        success(sender, "<success>Read a page with /info <page>: <highlight><pages></highlight>",
                nameList("pages", names));
    }

    @Callback
    public void page(CommandSender sender, String page)
    {
        showPage(sender, page);
    }
}
