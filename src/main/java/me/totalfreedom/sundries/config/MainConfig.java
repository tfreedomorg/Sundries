package me.totalfreedom.sundries.config;

import java.util.List;
import java.util.Optional;

import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import me.totalfreedom.sundries.util.FLog;

public class MainConfig
{
    private final JavaPlugin plugin;

    private TagResolver messageColors;

    public MainConfig(JavaPlugin plugin)
    {
        this.plugin = plugin;
    }

    public void load()
    {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        messageColors = TagResolver.resolver(
                        Placeholder.styling("success", getColor(ConfigEntry.MESSAGES_SUCCESS_COLOR)),
                        Placeholder.styling("highlight", getColor(ConfigEntry.MESSAGES_HIGHLIGHT_COLOR)));
    }

    /**
     * @return The {@code <success>} and {@code <highlight>} tags, with the colors from the config.
     */
    public TagResolver getMessageColors()
    {
        return messageColors;
    }

    public int getInteger(ConfigEntry entry)
    {
        return plugin.getConfig().getInt(entry.getPath());
    }

    public boolean getBoolean(ConfigEntry entry)
    {
        return plugin.getConfig().getBoolean(entry.getPath());
    }

    public List<String> getStringList(ConfigEntry entry)
    {
        return plugin.getConfig().getStringList(entry.getPath());
    }

    /**
     * @return The text at {@code entry}, falling back to the default in the jar, or empty if neither has it.
     */
    public String getString(ConfigEntry entry)
    {
        return Optional.ofNullable(plugin.getConfig().getString(entry.getPath())).orElse("");
    }

    /**
     * Parses the MiniMessage at {@code entry}, with the {@code <success>} and {@code <highlight>}
     * tags visible. Only for text from the server's own config, never player input.
     */
    public Component getComponent(ConfigEntry entry)
    {
        return MiniMessage.miniMessage().deserialize(getString(entry), messageColors);
    }

    private TextColor getColor(ConfigEntry entry)
    {
        final TextColor color = TextColor.fromHexString(plugin.getConfig().getString(entry.getPath()));

        if (color != null)
            return color;

        FLog.warn("Invalid color at %s in the Sundries config; using the default.", entry.getPath());
        return TextColor.fromHexString(plugin.getConfig().getDefaults().getString(entry.getPath()));
    }
}
