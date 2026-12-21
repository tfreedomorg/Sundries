package me.totalfreedom.sundries.cmd;

import java.util.*;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.totalfreedom.sundries.message.MessageService;

public abstract class MessageCommand extends SundriesCommand
{
    private static final UUID CONSOLE_UUID = new UUID(0L, 0L);

    /**
     * Returns the messaging identifier for a player or the console.
     *
     * @param sender The command sender.
     * @return The sender's messaging UUID.
     */
    private UUID messageId(CommandSender sender)
    {
        return sender instanceof Player player
                ? player.getUniqueId()
                : CONSOLE_UUID;
    }

    protected final MessageService messages()
    {
        return services().require(MessageService.class);
    }

    /**
     * Sends a private message and updates the message history for both participants.
     *
     * @param sender The sender sending the message.
     * @param target The recipient of the message.
     * @param message The message to send.
     */
    protected void sendPrivateMessage(CommandSender sender, CommandSender target, String message)
    {
        if (message.isBlank())
        {
            msg(sender, "<red>You cannot send an empty message.");
            return;
        }

        if (sender instanceof Player player && target instanceof Player recipient
                && !plugin().vanish().canSee(player, recipient))
        {
            msg(sender, PLAYER_NOT_FOUND);
            return;
        }

        if (target instanceof Player recipient && !messages().isMessagesEnabled(recipient.getUniqueId()))
        {
            msg(sender, "<red><target> has private messages disabled.",
                    playerName("target", recipient));
            return;
        }

        success(sender, "<success>[you -> <highlight><target></highlight>] <white><message>",
                senderName("target", target),
                Placeholder.unparsed("message", message));

        success(target, "<success>[<highlight><sender></highlight> -> you] <white><message>",
                senderName("sender", sender),
                Placeholder.unparsed("message", message));

        messages().recordMessage(messageId(sender), messageId(target));
    }

    /**
     * Sends a private message to the sender's last sender or recipient,
     * depending on their reply preference.
     *
     * @param sender The command sender replying.
     * @param message The message to send.
     */
    protected void replyToMessage(CommandSender sender, String message)
    {
        final UUID uuid = messageId(sender);
        final boolean lastRecipient = messages().isReplyToLastRecipient(uuid);
        final Optional<UUID> targetUuid = messages().getReplyTarget(uuid);

        if (targetUuid.isEmpty())
        {
            msg(sender, lastRecipient
                    ? "<red>You haven't sent a private message to anyone yet."
                    : "<red>Nobody has sent you a private message yet.");
            return;
        }

        final CommandSender target = targetUuid.get().equals(CONSOLE_UUID)
                ? server().getConsoleSender()
                : server().getPlayer(targetUuid.get());

        if (target == null)
        {
            msg(sender, "<red>The player you are trying to reply to is no longer online.");
            return;
        }

        sendPrivateMessage(sender, target, message);
    }

    /**
     * Returns a name resolver for a player or the console.
     *
     * @param key The MiniMessage placeholder key.
     * @param sender The command sender.
     * @return The sender's name as a TagResolver.
     */
    private TagResolver senderName(String key, CommandSender sender)
    {
        return sender instanceof Player player
                ? playerName(key, player)
                : Placeholder.unparsed(key, sender.getName());
    }
}
