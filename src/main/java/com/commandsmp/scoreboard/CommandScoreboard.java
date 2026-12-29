package com.commandsmp.scoreboard;

import net.milkbowl.vault.economy.Economy;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Statistic;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public final class CommandScoreboard extends JavaPlugin implements Listener {
    private Economy economy;
    private int keyallRemaining;
    private int ticker;

    @Override public void onEnable() {
        saveDefaultConfig();
        setupEconomy();
        keyallRemaining = Math.max(0, getConfig().getInt("keyall.interval-seconds", 86400));
        Bukkit.getPluginManager().registerEvents(this, this);
        int refresh = Math.max(1, getConfig().getInt("scoreboard.refresh-ticks", 20));
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
        getLogger().info("CommandScoreboard enabled. Vault economy " + (economy == null ? "not found" : "hooked") + ".");
    }

    private void setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> registration = getServer().getServicesManager().getRegistration(Economy.class);
        if (registration != null) economy = registration.getProvider();
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        if (getConfig().getBoolean("scoreboard.enabled", true)) update(event.getPlayer());
    }

    private void tick() {
        if (++ticker >= Math.max(1, getConfig().getInt("scoreboard.refresh-ticks", 20) / 20)) {
            ticker = 0;
            if (getConfig().getBoolean("scoreboard.enabled", true))
                for (Player player : Bukkit.getOnlinePlayers()) update(player);
        }
        if (keyallRemaining > 0 && getConfig().getInt("keyall.interval-seconds", 86400) > 0) {
            keyallRemaining--;
            if (keyallRemaining == 0) {
                String command = getConfig().getString("keyall.command", "").trim();
                if (!command.isEmpty()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                keyallRemaining = getConfig().getInt("keyall.interval-seconds", 86400);
            }
        }
    }

    private void update(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("cmdsmp", Criteria.DUMMY,
                LegacyComponentSerializer.legacyAmpersand().deserialize(getConfig().getString("scoreboard.title", "&6&lCOMMAND SMP")));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        List<String> lines = getConfig().getStringList("scoreboard.lines");
        int score = lines.size();
        int index = 0;
        for (String raw : lines) {
            String rendered = placeholders(raw, player);
            String entry = uniqueColor(index++);
            Team team = board.registerNewTeam("line" + index);
            team.addEntry(entry);
            team.prefix(LegacyComponentSerializer.legacyAmpersand().deserialize(rendered));
            objective.getScore(entry).setScore(score--);
        }
        player.setScoreboard(board);
    }

    private String placeholders(String text, Player player) {
        String money = "Vault unavailable";
        if (economy != null) {
            DecimalFormat format = new DecimalFormat("#,##0." + "0".repeat(Math.max(0, Math.min(4, getConfig().getInt("economy.decimals", 2)))));
            money = getConfig().getString("economy.currency-symbol", "$") + format.format(economy.getBalance(player));
        }
        String rendered = text.replace("%player%", player.getName())
                .replace("%money%", money)
                .replace("%kills%", String.valueOf(player.getStatistic(Statistic.PLAYER_KILLS)))
                .replace("%deaths%", String.valueOf(player.getStatistic(Statistic.DEATHS)))
                .replace("%playtime%", formatPlaytime(player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20))
                .replace("%keyall%", formatTime(keyallRemaining));
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            rendered = PlaceholderAPI.setPlaceholders(player, rendered);
        }
        return rendered;
    }

    private String formatPlaytime(long seconds) {
        long hours = seconds / 3600, minutes = (seconds % 3600) / 60;
        return hours + "h " + minutes + "m";
    }

    private String formatTime(int seconds) {
        if (seconds <= 0) return "Soon";
        int hours = seconds / 3600, minutes = (seconds % 3600) / 60, secs = seconds % 60;
        return hours > 0 ? String.format("%dh %02dm", hours, minutes) : String.format("%dm %02ds", minutes, secs);
    }

    private String uniqueColor(int index) {
        ChatColor[] colors = ChatColor.values();
        return colors[index % colors.length].toString() + ChatColor.RESET;
    }

    private String color(String value) {
        return ChatColor.translateAlternateColorCodes('&', value == null ? "" : value);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("commandscoreboard.admin")) {
            sender.sendMessage(color("&cYou do not have permission."));
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            keyallRemaining = Math.max(0, getConfig().getInt("keyall.interval-seconds", 86400));
            setupEconomy();
            sender.sendMessage(color("&6CommandScoreboard configuration reloaded."));
            for (Player player : Bukkit.getOnlinePlayers()) update(player);
            return true;
        }
        sender.sendMessage(color("&eUsage: /commandscoreboard reload"));
        return true;
    }
}
