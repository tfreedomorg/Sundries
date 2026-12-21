package me.totalfreedom.sundries.vanish;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import me.totalfreedom.sundries.sql.SundriesDatabase;

public class VanishRepository
{
    private final SundriesDatabase database;

    public VanishRepository(SundriesDatabase database)
    {
        this.database = database;
    }

    public void createTable() throws SQLException
    {
        try (Connection connection = database.borrowConnection();
             Statement statement = connection.createStatement())
        {
            statement.execute("CREATE TABLE IF NOT EXISTS vanished (name TEXT PRIMARY KEY, silent INTEGER NOT NULL)");
        }
    }

    /**
     * @return The lowercased name of every vanished player, to whether they vanished silently.
     */
    public Map<String, Boolean> loadAll() throws SQLException
    {
        final Map<String, Boolean> vanished = new HashMap<>();

        try (Connection connection = database.borrowConnection();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery("SELECT name, silent FROM vanished"))
        {
            while (results.next())
                vanished.put(results.getString("name"), results.getBoolean("silent"));
        }

        return vanished;
    }

    public Mono<Void> save(String name, boolean silent)
    {
        return Mono.<Void>fromCallable(() ->
        {
            try (Connection connection = database.borrowConnection();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO vanished (name, silent) VALUES (?, ?)"))
            {
                statement.setString(1, name);
                statement.setBoolean(2, silent);
                statement.executeUpdate();
            }
            return null;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Void> delete(String name)
    {
        return Mono.<Void>fromCallable(() ->
        {
            try (Connection connection = database.borrowConnection();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM vanished WHERE name = ?"))
            {
                statement.setString(1, name);
                statement.executeUpdate();
            }
            return null;
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
