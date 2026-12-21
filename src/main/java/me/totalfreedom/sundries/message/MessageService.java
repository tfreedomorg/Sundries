package me.totalfreedom.sundries.message;

import java.sql.SQLException;
import java.util.*;

import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerQuitEvent;

import reactor.core.publisher.Mono;

import me.totalfreedom.sundries.sql.SundriesDatabase;
import me.totalfreedom.sundries.util.FLog;
import me.totalfreedom.totalfreedommod.FreedomPlugin;
import me.totalfreedom.totalfreedommod.FreedomService;
import me.totalfreedom.totalfreedommod.sql.PersistenceQueue;

public class MessageService extends FreedomService
{
    private static final long SAVE_TIMEOUT_MILLIS = 5000L;

    private final MessageRepository repository;
    private final PersistenceQueue writes = new PersistenceQueue("messages");
    private final Set<UUID> messagesDisabled = new HashSet<>();
    private final Set<UUID> replyToLastRecipient = new HashSet<>();
    private final Map<UUID, UUID> lastSentTo = new HashMap<>();
    private final Map<UUID, UUID> lastReceivedFrom = new HashMap<>();

    public MessageService(FreedomPlugin plugin, SundriesDatabase database)
    {
        super(plugin);
        this.repository = new MessageRepository(database);
    }

    @Override
    public void onStart()
    {
        try
        {
            repository.createTables();
            messagesDisabled.addAll(repository.loadMessagesDisabled());
            replyToLastRecipient.addAll(repository.loadReplyToLastRecipient());
        }
        catch (SQLException ex)
        {
            FLog.error("Could not load message settings, so /msgtoggle and /rtoggle won't be remembered.");
            FLog.error(ex);
        }
    }

    @Override
    public void onStop()
    {
        writes.await(SAVE_TIMEOUT_MILLIS);
        messagesDisabled.clear();
        replyToLastRecipient.clear();
        lastSentTo.clear();
        lastReceivedFrom.clear();
    }

    public boolean isMessagesEnabled(UUID uuid)
    {
        return !messagesDisabled.contains(uuid);
    }

    public void setMessagesEnabled(UUID uuid, boolean enabled)
    {
        if (enabled)
            messagesDisabled.remove(uuid);
        else
            messagesDisabled.add(uuid);

        save(repository.setMessagesDisabled(uuid, !enabled), "message", uuid);
    }

    public boolean isReplyToLastRecipient(UUID uuid)
    {
        return replyToLastRecipient.contains(uuid);
    }

    public void setReplyToLastRecipient(UUID uuid, boolean enabled)
    {
        if (enabled)
            replyToLastRecipient.add(uuid);
        else
            replyToLastRecipient.remove(uuid);

        save(repository.setReplyToLastRecipient(uuid, enabled), "reply", uuid);
    }

    /**
     * Remembers a private message so both sides can {@code /r}.
     */
    public void recordMessage(UUID from, UUID to)
    {
        lastSentTo.put(from, to);
        lastReceivedFrom.put(to, from);
    }

    /**
     * @return Who {@code uuid}'s {@code /r} goes to: the last person they messaged if they chose
     * that with {@code /rtoggle}, otherwise the last person who messaged them.
     */
    public Optional<UUID> getReplyTarget(UUID uuid)
    {
        return Optional.ofNullable(isReplyToLastRecipient(uuid)
                ? lastSentTo.get(uuid)
                : lastReceivedFrom.get(uuid));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event)
    {
        final UUID uuid = event.getPlayer().getUniqueId();
        lastSentTo.remove(uuid);
        lastReceivedFrom.remove(uuid);
    }

    private void save(Mono<Void> write, String setting, UUID uuid)
    {
        writes.enqueue(write.onErrorResume(ex ->
        {
            FLog.error("Could not save the %s setting for %s: %s", setting, uuid, ex.getMessage());
            return Mono.empty();
        }));
    }
}
