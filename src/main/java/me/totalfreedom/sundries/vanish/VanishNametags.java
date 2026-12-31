package me.totalfreedom.sundries.vanish;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.CollisionRule;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.NameTagVisibility;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.OptionData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.ScoreBoardTeamInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.TeamMode;

import net.kyori.adventure.text.Component;

import me.totalfreedom.api.rank.TeamStyle;
import me.totalfreedom.totalfreedommod.FreedomPlugin;
import me.totalfreedom.totalfreedommod.FreedomService;

/**
 * Draws vanished admins' nametags, with the vanish tag in front, for the admins who can see them.
 * <p>
 * TFM keeps vanished players out of every main-scoreboard team, since those reach every client.
 * Instead each admin viewer is sent a team of their own per vanished player, which no one else's
 * client hears about. They are reconciled every second, so vanishing, unvanishing, joins, quits,
 * and rank changes all settle within that.
 */
public class VanishNametags extends FreedomService
{
    private static final long SYNC_INTERVAL_TICKS = 20L;

    private final VanishService vanish;
    // For each viewer, the vanished players they were sent a team for, and the style it was sent with
    private final Map<UUID, Map<UUID, TeamStyle>> sentByViewer = new HashMap<>();

    private BukkitTask syncTask;

    public VanishNametags(FreedomPlugin plugin, VanishService vanish)
    {
        super(plugin);
        this.vanish = vanish;
    }

    @Override
    public void onStart()
    {
        syncTask = server.getScheduler().runTaskTimer(plugin, this::sync, SYNC_INTERVAL_TICKS, SYNC_INTERVAL_TICKS);
    }

    /**
     * Takes every team back off the clients it was sent to, since a restart forgets which they were.
     */
    @Override
    public void onStop()
    {
        if (syncTask != null)
            syncTask.cancel();

        sentByViewer.forEach((viewerId, sent) -> Optional.ofNullable(server.getPlayer(viewerId))
                                                         .ifPresent(viewer -> sent.keySet()
                                                                                  .forEach(subjectId -> removeTeam(viewer, subjectId))));
        sentByViewer.clear();
    }

    /**
     * A client that leaves forgets its teams, so a returning viewer is sent them afresh.
     */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event)
    {
        sentByViewer.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Sends each viewer a team for every vanished player they can see, updates any whose style
     * changed, and takes back the rest.
     */
    private void sync()
    {
        final List<Player> vanished = server.getOnlinePlayers()
                                            .stream()
                                            .filter(vanish::isVanished)
                                            .map(Player.class::cast)
                                            .toList();

        server.getOnlinePlayers().forEach(viewer ->
        {
            final Map<UUID, TeamStyle> sent = sentByViewer.computeIfAbsent(viewer.getUniqueId(), ignored -> new HashMap<>());
            final Map<UUID, Player> wanted = vanished.stream()
                                                     .filter(subject -> !subject.equals(viewer))
                                                     .filter(subject -> vanish.canSee(viewer, subject))
                                                     .collect(Collectors.toMap(Player::getUniqueId, Function.identity()));

            // Collected first, so the map isn't changed while it's read
            sent.keySet()
                .stream()
                .filter(subjectId -> !wanted.containsKey(subjectId))
                .toList()
                .forEach(subjectId ->
                {
                    removeTeam(viewer, subjectId);
                    sent.remove(subjectId);
                });

            wanted.values().forEach(subject ->
            {
                final TeamStyle style = displayedStyle(subject);
                final TeamStyle previous = sent.put(subject.getUniqueId(), style);

                if (previous == null)
                    sendTeam(viewer, subject.getUniqueId(), TeamMode.CREATE, Optional.of(style), List.of(subject.getName()));
                else if (!previous.equals(style))
                    sendTeam(viewer, subject.getUniqueId(), TeamMode.UPDATE, Optional.of(style), List.of());
            });
        });
    }

    /**
     * TFM's color and title prefix for {@code subject}, with the vanish tag in front.
     */
    private TeamStyle displayedStyle(Player subject)
    {
        final TeamStyle style = plugin.ranks().getTeamStyle(subject);
        return new TeamStyle(style.color(), vanish.tabListTag(subject).append(style.prefix()));
    }

    private void removeTeam(Player viewer, UUID subjectId)
    {
        sendTeam(viewer, subjectId, TeamMode.REMOVE, Optional.empty(), List.of());
    }

    private void sendTeam(Player viewer, UUID subjectId, TeamMode mode, Optional<TeamStyle> style, List<String> entries)
    {
        final Optional<ScoreBoardTeamInfo> info = style.map(shown -> new ScoreBoardTeamInfo(Component.empty(),
                shown.prefix(),
                Component.empty(),
                NameTagVisibility.ALWAYS,
                CollisionRule.ALWAYS,
                shown.color(),
                OptionData.NONE));

        PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, new WrapperPlayServerTeams(teamName(subjectId), mode, info.orElse(null), entries));
    }

    /**
     * Starts with {@code ~} so admins' tab lists sort vanished players after every TFM team, and
     * stays within the 16 characters older clients allow.
     */
    private static String teamName(UUID subjectId)
    {
        return String.format("~v%08x", subjectId.hashCode());
    }
}
