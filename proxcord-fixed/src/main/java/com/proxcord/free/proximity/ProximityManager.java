package com.proxcord.free.proximity;

import com.proxcord.free.ProxcordFreePlugin;
import com.proxcord.free.voice.VoiceChannelManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ProximityManager {
    private static final Map<UUID, Set<UUID>> nearby = new HashMap<>();
    private static BukkitTask task;

    private ProximityManager() {}

    public static void start() {
        ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
        if (plugin == null || task != null) return;

        int range = Math.max(1, plugin.getConfig().getInt("proximity.range", 15));
        int interval = Math.max(10, plugin.getConfig().getInt("proximity.scan-interval-ticks", 20));
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> scan(range), 20L, interval);
        plugin.getLogger().info("[Proxcord] Proximity scanner started (range " + range
                + " blocks; scan every " + interval + " ticks).");
    }

    public static void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        nearby.clear();
    }

    private static void scan(int range) {
        Collection<? extends Player> players = Bukkit.getOnlinePlayers();
        double rangeSquared = (double) range * range;
        Map<UUID, Set<UUID>> next = new HashMap<>();

        for (Player player : players) {
            Set<UUID> close = new HashSet<>();
            for (Player other : players) {
                if (player == other || !player.getWorld().equals(other.getWorld())) continue;
                if (player.getLocation().distanceSquared(other.getLocation()) <= rangeSquared) {
                    close.add(other.getUniqueId());
                }
            }
            next.put(player.getUniqueId(), close);
        }

        nearby.clear();
        nearby.putAll(next);

        for (Player player : players) {
            VoiceChannelManager.syncPlayer(player);
        }
    }

    public static Set<UUID> getNearby(Player player) {
        return nearby.getOrDefault(player.getUniqueId(), Collections.emptySet());
    }
}