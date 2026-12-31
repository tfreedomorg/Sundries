package me.totalfreedom.sundries.cmd;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import me.totalfreedom.api.cmd.SourceType;
import me.totalfreedom.api.cmd.annotation.*;
import me.totalfreedom.api.util.FuzzyMatch;

@Command(name = "item", description = "Gives you an item.", usage = "/item <item> [amount]", aliases = {"i"})
@Permission(permission = "tfm.player.item", source = SourceType.ONLY_IN_GAME)
public class Command_item extends SundriesCommand
{
    // Also the default, for every item, the same as Essentials
    private static final int MAX_AMOUNT = 64;

    private static final List<String> ITEM_NAMES = Arrays.stream(Material.values())
                                                         .filter(Command_item::isGiveable)
                                                         .map(material -> material.getKey().getKey())
                                                         .sorted()
                                                         .toList();

    @Completer(value = "", position = 0)
    public List<String> completeItem(Player sender, String partial)
    {
        return FuzzyMatch.filter(ITEM_NAMES, partial);
    }

    @Callback
    public void giveStack(Player sender, String item)
    {
        give(sender, item, MAX_AMOUNT);
    }

    @Callback
    public void give(Player sender, String item, int amount)
    {
        final Optional<Material> material = Optional.ofNullable(Material.matchMaterial(item))
                                                    .filter(Command_item::isGiveable);

        if (material.isEmpty())
        {
            msg(sender, "<red>There's no item called <item>.",
                    Placeholder.unparsed("item", item));
            return;
        }

        if (amount < 1 || amount > MAX_AMOUNT)
        {
            msg(sender, "<red>Pick an amount between 1 and <max>.",
                    Placeholder.unparsed("max", String.valueOf(MAX_AMOUNT)));
            return;
        }

        if (!addItem(sender.getInventory(), new ItemStack(material.get(), amount)))
        {
            msg(sender, "<red>Your inventory is full.");
            return;
        }

        success(sender, "<success>You have been given <highlight><amount> <item></highlight>.",
                Placeholder.unparsed("amount", String.valueOf(amount)),
                Placeholder.component("item", Component.translatable(material.get())));
    }

    /**
     * An amount over the item's normal stack size, such as 64 swords, goes into one empty slot,
     * because Bukkit's addItem would spread it over the whole inventory.
     *
     * @return Whether any of it fit.
     */
    private static boolean addItem(PlayerInventory inventory, ItemStack item)
    {
        if (item.getAmount() <= item.getMaxStackSize())
        {
            final int amount = item.getAmount();

            return inventory.addItem(item)
                            .values()
                            .stream()
                            .noneMatch(leftover -> leftover.getAmount() == amount);
        }

        final int slot = inventory.firstEmpty();

        if (slot == -1)
            return false;

        inventory.setItem(slot, item);
        return true;
    }

    private static boolean isGiveable(Material material)
    {
        return !material.isLegacy() && material.isItem() && !material.isAir();
    }
}
