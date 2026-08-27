package com.tonyk.forcefield.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks GitHub Releases for a newer published version of the plugin than
 * the one currently running, entirely read-only (never downloads or installs
 * anything - just tells you a new version exists and where to get it).
 * <p>
 * Compares against {@code plugin.getDescription().getVersion()} (the
 * {@code version:} field in plugin.yml), so that value needs to be bumped by
 * hand to match whatever tag gets published on GitHub each release - there's
 * no automatic link between the two. Tags may optionally have a leading
 * {@code v}/{@code V} (e.g. {@code V1.2.3}) and/or a trailing suffix (e.g.
 * {@code V1.1.5-Beta}); both are handled when comparing.
 */
public final class UpdateChecker {

    private static final String API_URL_TEMPLATE = "https://api.github.com/repos/%s/releases/latest";
    private static final Pattern TAG_PATTERN = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern HTML_URL_PATTERN = Pattern.compile("\"html_url\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LEADING_VERSION_PATTERN = Pattern.compile("^([0-9]+(?:\\.[0-9]+)*)");

    private final JavaPlugin plugin;

    public UpdateChecker(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("update-check-enabled", true);
    }

    private String repo() {
        return plugin.getConfig().getString("update-check-repo", "Kuwago87/Energy-Force-Field");
    }

    /**
     * Fired once from {@code onEnable()}. Silent (console-only) unless a
     * newer version is actually found or the check itself fails - never
     * bothers a player, since nobody's actually issued a command.
     */
    public void checkOnStartup() {
        if (!enabled()) {
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Result result = fetchLatest(repo());
            Bukkit.getScheduler().runTask(plugin, () -> reportToConsole(result));
        });
    }

    /**
     * Fired from {@code /forcefield checkupdate}. Always replies to the
     * sender (even if up to date), since they explicitly asked.
     */
    public void checkNow(CommandSender sender) {
        String repo = repo();
        sender.sendMessage(Component.text("Checking " + repo + " for updates...", NamedTextColor.GRAY));
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Result result = fetchLatest(repo);
            Bukkit.getScheduler().runTask(plugin, () -> reportToSender(sender, result));
        });
    }

    private void reportToConsole(Result result) {
        if (result.error != null) {
            plugin.getLogger().log(Level.WARNING, "Update check failed: " + result.error);
            return;
        }
        String current = plugin.getDescription().getVersion();
        int cmp = compareVersions(result.tag, current);
        if (cmp > 0) {
            plugin.getLogger().warning("A newer EFF version is available: " + result.tag
                    + " (this server is running " + current + "). Get it here: " + result.url);
        } else if (cmp == 0) {
            plugin.getLogger().info("EFF is up to date (running " + current + ").");
        } else {
            plugin.getLogger().info("EFF (running " + current + ") is ahead of the latest published release ("
                    + result.tag + ") - nothing to do.");
        }
    }

    private void reportToSender(CommandSender sender, Result result) {
        if (result.error != null) {
            sender.sendMessage(Component.text("Update check failed: " + result.error, NamedTextColor.RED));
            return;
        }
        String current = plugin.getDescription().getVersion();
        int cmp = compareVersions(result.tag, current);
        if (cmp > 0) {
            sender.sendMessage(Component.text("A newer EFF version is available: ", NamedTextColor.YELLOW)
                    .append(Component.text(result.tag, NamedTextColor.AQUA)));
            sender.sendMessage(Component.text("You're running " + current + ". Get it here: " + result.url, NamedTextColor.GRAY));
        } else if (cmp == 0) {
            sender.sendMessage(Component.text("EFF is up to date (running " + current + ").", NamedTextColor.GREEN));
        } else {
            sender.sendMessage(Component.text("EFF (running " + current + ") is ahead of the latest published "
                    + "release (" + result.tag + ") - nothing to do.", NamedTextColor.GREEN));
        }
    }

    /**
     * Hits the GitHub Releases API's {@code /releases/latest} endpoint, which
     * conveniently already excludes drafts and pre-releases (so a tag like
     * {@code V1.1.3-Beta} marked as a pre-release on GitHub is correctly
     * skipped in favor of the real latest release). Runs on the async
     * scheduler thread - must never touch Bukkit API objects directly.
     */
    private Result fetchLatest(String repo) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(String.format(API_URL_TEMPLATE, repo));
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            // GitHub's API rejects/empties requests with no User-Agent header.
            connection.setRequestProperty("User-Agent", "EnergyForceField-UpdateChecker");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            int status = connection.getResponseCode();
            if (status != 200) {
                return Result.error("GitHub returned HTTP " + status + " for " + repo
                        + " (check update-check-repo in config.yml)");
            }

            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            String json = body.toString();
            String tag = firstMatch(TAG_PATTERN, json);
            if (tag == null) {
                return Result.error("No published release found for " + repo);
            }
            String htmlUrl = firstMatch(HTML_URL_PATTERN, json);
            return Result.success(tag, htmlUrl != null ? htmlUrl : "https://github.com/" + repo + "/releases");
        } catch (Exception ex) {
            return Result.error(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    /**
     * Positive if {@code latestTag} is a higher version than
     * {@code currentVersion}, negative if it's lower (e.g. this build is
     * ahead of the last published release), 0 if they match - a leading
     * "v"/"V" and any trailing suffix (like "-Beta") are stripped before
     * comparing, and missing segments count as 0 (so "1.2" vs "1.2.0" comes
     * back equal). Kept as a 3-way result (rather than a plain "is newer"
     * boolean) so callers can tell "up to date" and "running ahead of the
     * latest release" apart instead of reporting both as the same thing.
     */
    static int compareVersions(String latestTag, String currentVersion) {
        int[] latest = parseVersion(latestTag);
        int[] current = parseVersion(currentVersion);
        for (int i = 0; i < latest.length; i++) {
            if (latest[i] != current[i]) {
                return Integer.compare(latest[i], current[i]);
            }
        }
        return 0;
    }

    private static int[] parseVersion(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        Matcher matcher = LEADING_VERSION_PATTERN.matcher(s);
        String numeric = matcher.find() ? matcher.group(1) : "0";
        String[] parts = numeric.split("\\.");
        int[] segments = new int[3];
        for (int i = 0; i < segments.length && i < parts.length; i++) {
            try {
                segments[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ex) {
                segments[i] = 0;
            }
        }
        return segments;
    }

    private static final class Result {
        final String tag;
        final String url;
        final String error;

        private Result(String tag, String url, String error) {
            this.tag = tag;
            this.url = url;
            this.error = error;
        }

        static Result success(String tag, String url) {
            return new Result(tag, url, null);
        }

        static Result error(String message) {
            return new Result(null, null, message);
        }
    }
}
