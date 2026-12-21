package me.totalfreedom.sundries.vanish;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import reactor.core.publisher.Mono;

import me.totalfreedom.api.vanish.IVanishService;
import me.totalfreedom.sundries.sql.SundriesDatabase;
import me.totalfreedom.sundries.util.FLog;
import me.totalfreedom.totalfreedommod.FreedomPlugin;
import me.totalfreedom.totalfreedommod.FreedomService;
import me.totalfreedom.totalfreedommod.sql.PersistenceQueue;

/**
 * Who is vanished, and what follows from it for everyone else's client.
 * <p>
 * Vanish is stored against the lowercased name rather than the UUID, because admins join with
 * either their premium or offline UUID. It only takes effect for a player TFM counts as
 * admin, so anyone else on that name, such as an impostor, is never hidden.
 */
public class VanishService extends FreedomService implements IVanishService
{
    private static final long SAVE_TIMEOUT_MILLIS = 5000L;
    private static final Component FAKE_TAG = Component.text("[fake] ", NamedTextColor.GRAY);
    private static final Component VANISHED_TAG = Component.text("[vanished] ", NamedTextColor.GRAY);

    private final VanishRepository repository;
    private final PersistenceQueue writes = new PersistenceQueue("vanish");
    // Everyone vanished, online or not, by lowercased name, to whether they vanished silently
    private final Map<String, Boolean> silentByName = new HashMap<>();
    // The online players vanish currently applies to
    private final Set<UUID> vanishedOnline = new HashSet<>();

    public VanishService(FreedomPlugin plugin, SundriesDatabase database)
    {
        super(plugin);
        this.repository = new VanishRepository(database);
    }

    @Override
    public void onStart()
    {
        try
        {
            repository.createTable();
            silentByName.putAll(repository.loadAll());
        }
        catch (SQLException ex)
        {
            FLog.error("Could not load vanished players, so nobody will stay vanished across a relog.");
            FLog.error(ex);
        }
        // Only matters on a reload, since stopping forgot who is vanished online
        server.getOnlinePlayers().forEach(this::restore);
    }

    /**
     * Leaves everyone hidden as they are, so a reload doesn't flash vanished players into view
     * before starting hides them again.
     */
    @Override
    public void onStop()
    {
        writes.await(SAVE_TIMEOUT_MILLIS);
        silentByName.clear();
        vanishedOnline.clear();
    }

    @Override
    public boolean isVanished(Player player)
    {
        return vanishedOnline.contains(player.getUniqueId());
    }

    public boolean isSilent(Player player)
    {
        return isVanished(player) && silentByName.getOrDefault(nameKey(player), false);
    }

    @Override
    public boolean canSee(CommandSender viewer, Player target)
    {
        return !isVanished(target)
                || !(viewer instanceof Player player)
                || player.getUniqueId().equals(target.getUniqueId())
                || plugin.ranks().isAdmin(viewer);
    }

    @Override
    public List<Player> visiblePlayersFor(CommandSender viewer)
    {
        return server.getOnlinePlayers()
                     .stream()
                     .filter(target -> canSee(viewer, target))
                     .map(Player.class::cast)
                     .toList();
    }

    /**
     * Vanishes {@code player} and remembers it across relogs. {@code silent} is only recorded;
     * announcing anything is up to the caller.
     */
    public void vanish(Player player, boolean silent)
    {
        silentByName.put(nameKey(player), silent);
        vanishedOnline.add(player.getUniqueId());
        applyVisibility(player);
        save(repository.save(nameKey(player), silent), player);
    }

    public void unvanish(Player player)
    {
        silentByName.remove(nameKey(player));
        vanishedOnline.remove(player.getUniqueId());
        applyVisibility(player);
        save(repository.delete(nameKey(player)), player);
    }

    /**
     * Shows non-admins {@code player}'s quit message as if they really left, admins the same
     * tagged as fake, and Discord the real-looking one.
     */
    public void announceFakeQuit(Player player)
    {
        final Map<Boolean, List<Player>> byAdmin = onlineByAdmin();
        plugin.joinLeaveMessages().announceQuit(player, byAdmin.get(false), Component.empty());
        plugin.joinLeaveMessages().announceQuit(player, byAdmin.get(true), FAKE_TAG);
        plugin.joinLeaveMessages().relayQuitToDiscord(player);
    }

    /**
     * The join counterpart of {@link #announceFakeQuit}, login message included.
     */
    public void announceFakeJoin(Player player)
    {
        final Map<Boolean, List<Player>> byAdmin = onlineByAdmin();
        plugin.joinLeaveMessages().announceJoin(player, byAdmin.get(false), Component.empty());
        plugin.joinLeaveMessages().announceJoin(player, byAdmin.get(true), FAKE_TAG);
        plugin.joinLeaveMessages().relayJoinToDiscord(player);
    }

    /**
     * Paper always fires the Paper subtype, which is the only one that can change the count.
     */
    @Override
    public void filterServerPing(ServerListPingEvent event)
    {
        if (vanishedOnline.isEmpty() || !(event instanceof PaperServerListPingEvent pingEvent))
            return;

        pingEvent.getListedPlayers().removeIf(listed -> vanishedOnline.contains(listed.id()));
        pingEvent.setNumPlayers(pingEvent.getNumPlayers() - vanishedOnline.size());
    }

    /**
     * LOWEST, so a relogging admin is hidden before TFM's MONITOR handlers decide whether to
     * announce them.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event)
    {
        final Player joined = event.getPlayer();
        restore(joined);

        vanishedOnline.stream()
                      .map(server::getPlayer)
                      .filter(Objects::nonNull)
                      .filter(vanished -> !canSee(joined, vanished))
                      .forEach(vanished -> joined.hidePlayer(plugin, vanished));
    }

    /**
     * MONITOR, so admins hear about a vanished relog after TFM's own join handlers have run.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoinAnnounce(PlayerJoinEvent event)
    {
        if (isVanished(event.getPlayer()))
            plugin.joinLeaveMessages().announceJoin(event.getPlayer(), onlineByAdmin().get(true), VANISHED_TAG);
    }

    /**
     * MONITOR, and registered after TFM's services, so TFM's quit handlers still see the player
     * as vanished. Their stored row stays, which is what carries vanish across a relog.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event)
    {
        final Player player = event.getPlayer();

        if (isVanished(player))
            plugin.joinLeaveMessages().announceQuit(player, onlineByAdmin().get(true), VANISHED_TAG);

        vanishedOnline.remove(player.getUniqueId());
    }

    private void restore(Player player)
    {
        if (!silentByName.containsKey(nameKey(player)) || !plugin.ranks().isAdmin(player))
            return;

        vanishedOnline.add(player.getUniqueId());
        applyVisibility(player);
    }

    /**
     * Shows or hides {@code subject} on every other online player's client.
     */
    private void applyVisibility(Player subject)
    {
        server.getOnlinePlayers()
              .stream()
              .filter(viewer -> !viewer.equals(subject))
              .forEach(viewer ->
              {
                  if (canSee(viewer, subject))
                      viewer.showPlayer(plugin, subject);
                  else
                      viewer.hidePlayer(plugin, subject);
              });
    }

    /**
     * Everyone online, split into admins ({@code true}) and everyone else ({@code false}).
     */
    private Map<Boolean, List<Player>> onlineByAdmin()
    {
        return server.getOnlinePlayers()
                     .stream()
                     .map(Player.class::cast)
                     .collect(Collectors.partitioningBy(plugin.ranks()::isAdmin));
    }

    private void save(Mono<Void> write, Player player)
    {
        writes.enqueue(write.onErrorResume(ex ->
        {
            FLog.error("Could not save the vanish state of %s: %s", player.getName(), ex.getMessage());
            return Mono.empty();
        }));
    }

    private static String nameKey(Player player)
    {
        return player.getName().toLowerCase(Locale.ROOT);
    }
}
