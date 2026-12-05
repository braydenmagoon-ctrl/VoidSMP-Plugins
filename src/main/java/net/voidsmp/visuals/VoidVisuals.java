package net.voidsmp.visuals;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public final class VoidVisuals extends JavaPlugin implements Listener {
    private boolean glowEnabled;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        glowEnabled = getConfig().getBoolean("glow-enabled", false);
        getServer().getPluginManager().registerEvents(this, this);
        if (glowEnabled) refreshAllGlow();
        getLogger().info("VoidVisuals enabled. Glow: " + (glowEnabled ? "ON" : "OFF"));
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isConfiguredTeamMember(player)) player.setGlowing(false);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        applyGlow(event.getPlayer());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("voidvisuals.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "VoidVisuals commands:");
            sender.sendMessage(ChatColor.GRAY + "/vv distance <2-32>");
            sender.sendMessage(ChatColor.GRAY + "/vv glow <on|off>");
            sender.sendMessage(ChatColor.GRAY + "/vv reload");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "distance" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Only a player can change their personal view distance.");
                    return true;
                }
                if (args.length != 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /vv distance <2-32>");
                    return true;
                }
                int distance;
                try { distance = Integer.parseInt(args[1]); }
                catch (NumberFormatException exception) {
                    sender.sendMessage(ChatColor.RED + "Enter a whole number.");
                    return true;
                }
                int min = getConfig().getInt("minimum-view-distance", 2);
                int max = getConfig().getInt("maximum-view-distance", 32);
                if (distance < min || distance > max) {
                    sender.sendMessage(ChatColor.RED + "View distance must be between " + min + " and " + max + ".");
                    return true;
                }
                player.setViewDistance(distance);
                sender.sendMessage(ChatColor.GREEN + "Your view distance is now " + distance + " chunks.");
            }
            case "glow" -> {
                if (args.length != 2 || !(args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("off"))) {
                    sender.sendMessage(ChatColor.RED + "Usage: /vv glow <on|off>");
                    return true;
                }
                glowEnabled = args[1].equalsIgnoreCase("on");
                getConfig().set("glow-enabled", glowEnabled);
                saveConfig();
                refreshAllGlow();
                sender.sendMessage(ChatColor.GREEN + "Team glow is now " + (glowEnabled ? "ON" : "OFF") + ".");
            }
            case "reload" -> {
                reloadConfig();
                glowEnabled = getConfig().getBoolean("glow-enabled", false);
                refreshAllGlow();
                sender.sendMessage(ChatColor.GREEN + "VoidVisuals config reloaded.");
            }
            default -> sender.sendMessage(ChatColor.RED + "Unknown subcommand. Use /vv for help.");
        }
        return true;
    }

    private void refreshAllGlow() {
        for (Player player : Bukkit.getOnlinePlayers()) applyGlow(player);
    }

    private void applyGlow(Player player) {
        player.setGlowing(glowEnabled && isConfiguredTeamMember(player));
    }

    private boolean isConfiguredTeamMember(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        Team red = board.getTeam(getConfig().getString("red-team", "red"));
        Team yellow = board.getTeam(getConfig().getString("yellow-team", "yellow"));
        String entry = player.getName();
        return (red != null && red.hasEntry(entry)) || (yellow != null && yellow.hasEntry(entry));
    }
}
