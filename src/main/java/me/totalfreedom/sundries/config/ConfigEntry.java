package me.totalfreedom.sundries.config;

public enum ConfigEntry
{
    MESSAGES_SUCCESS_COLOR("messages.success_color"),
    MESSAGES_HIGHLIGHT_COLOR("messages.highlight_color"),
    TELEPORT_INVULNERABILITY_SECONDS("teleport.invulnerability_seconds"),
    TELEPORT_BACK_ON_DEATH("teleport.back_on_death"),
    TELEPORT_REQUEST_TIMEOUT_SECONDS("teleport.request_timeout_seconds"),
    TELEPORT_MAX_PENDING_REQUESTS("teleport.max_pending_requests"),
    TELEPORT_RANDOM_MIN_RANGE("teleport.random_min_range"),
    TELEPORT_RANDOM_MAX_RANGE("teleport.random_max_range"),
    TELEPORT_RANDOM_MAX_ATTEMPTS("teleport.random_max_attempts"),
    TELEPORT_RANDOM_COOLDOWN_SECONDS("teleport.random_cooldown_seconds"),
    TELEPORT_RANDOM_EXCLUDED_BIOMES("teleport.random_excluded_biomes"),
    HOMES_MAX_PER_PLAYER("homes.max_per_player"),
    WARPS_MAX_PER_PLAYER("warps.max_per_player"),
    VANISH_TAB_TAG("vanish.tab_tag"),
    VANISH_SILENT_TAB_TAG("vanish.silent_tab_tag"),
    VANISH_ACTION_BAR("vanish.action_bar"),
    VANISH_SILENT_ACTION_BAR("vanish.silent_action_bar"),
    VANISH_ACTION_BAR_INTERVAL_TICKS("vanish.action_bar_interval_ticks"),
    VANISH_FAKE_TAG("vanish.fake_tag"),
    VANISH_VANISHED_TAG("vanish.vanished_tag");

    private final String path;

    ConfigEntry(String path)
    {
        this.path = path;
    }

    public String getPath()
    {
        return path;
    }
}
