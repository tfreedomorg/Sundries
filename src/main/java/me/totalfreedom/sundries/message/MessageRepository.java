package me.totalfreedom.sundries.message;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import me.totalfreedom.sundries.sql.SundriesDatabase;

public class MessageRepository
{
    private static final String MESSAGES_DISABLED = "messages_disabled";
    private static final String REPLY_TO_LAST_RECIPIENT = "reply_to_last_recipient";

    private final SundriesDatabase database;

    public MessageRepository(SundriesDatabase database)
    {
        this.database = database;
    }

    public void createTables() throws SQLException
    {
        try (Connection connection = database.borrowConnection();
             Statement statement = connection.createStatement())
        {
            statement.execute(String.format("CREATE TABLE IF NOT EXISTS %s (uuid TEXT PRIMARY KEY)", MESSAGES_DISABLED));
            statement.execute(String.format("CREATE TABLE IF NOT EXISTS %s (uuid TEXT PRIMARY KEY)", REPLY_TO_LAST_RECIPIENT));
        }
    }

    public Set<UUID> loadMessagesDisabled() throws SQLException
    {
        return loadFlags(MESSAGES_DISABLED);
    }

    public Mono<Void> setMessagesDisabled(UUID uuid, boolean disabled)
    {
        return setFlag(MESSAGES_DISABLED, uuid, disabled);
    }

    public Set<UUID> loadReplyToLastRecipient() throws SQLException
    {
        return loadFlags(REPLY_TO_LAST_RECIPIENT);
    }

    public Mono<Void> setReplyToLastRecipient(UUID uuid, boolean enabled)
    {
        return setFlag(REPLY_TO_LAST_RECIPIENT, uuid, enabled);
    }

    /**
     * Reads a one-column table where a player's row means the setting is on for them.
     */
    private Set<UUID> loadFlags(String table) throws SQLException
    {
        final Set<UUID> uuids = new HashSet<>();

        try (Connection connection = database.borrowConnection();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(String.format("SELECT uuid FROM %s", table)))
        {
            while (results.next())
                uuids.add(UUID.fromString(results.getString("uuid")));
        }

        return uuids;
    }

    /**
     * Adds the player's row to turn the setting on, or deletes it to turn it off.
     */
    private Mono<Void> setFlag(String table, UUID uuid, boolean on)
    {
        final String sql = on
                ? String.format("INSERT OR IGNORE INTO %s (uuid) VALUES (?)", table)
                : String.format("DELETE FROM %s WHERE uuid = ?", table);

        return Mono.<Void>fromCallable(() ->
        {
            try (Connection connection = database.borrowConnection();
                 PreparedStatement statement = connection.prepareStatement(sql))
            {
                statement.setString(1, uuid.toString());
                statement.executeUpdate();
            }
            return null;
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
