package com.proxcord.free.voice;

import com.proxcord.free.ProxcordFreePlugin;
import com.proxcord.free.discord.DiscordBot;
import github.scarsz.discordsrv.dependencies.jda.api.JDA;
import github.scarsz.discordsrv.dependencies.jda.api.entities.Guild;
import github.scarsz.discordsrv.dependencies.jda.api.entities.Member;
import github.scarsz.discordsrv.dependencies.jda.api.entities.VoiceChannel;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VoiceChannelManager {
    private static long guildId;
    private static long nearChannelId;
    private static long globalChannelId;
    private static boolean configValid;
    private static final Map<UUID, Long> lastMove = new ConcurrentHashMap<>();
    private static final long COOLDOWN_MS = 2500L;

    private VoiceChannelManager() {}

    public static void reloadFromConfig() {
        ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
        if (plugin == null) return;

        try {
            guildId = Long.parseLong(plugin.getConfig().getString("discord.guild-id", "").trim());
            nearChannelId = Long.parseLong(plugin.getConfig().getString("discord.near-channel-id", "").trim());
            globalChannelId = Long.parseLong(plugin.getConfig().getString("discord.global-channel-id", "").trim());
            configValid = guildId > 0 && nearChannelId > 0 && globalChannelId > 0
                    && nearChannelId != globalChannelId;
        } catch (Exception ex) {
            configValid = false;
            plugin.getLogger().severe("[Proxcord] Discord IDs are missing or invalid in config.yml.");
        }
    }

    public static boolean validateDiscordSetup() {
        ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
        if (!configValid || !DiscordBot.isReady()) return false;
        Guild guild = DiscordBot.getJda().getGuildById(guildId);
        if (guild == null) {
            plugin.getLogger().severe("[Proxcord] The configured guild was not found by the DiscordSRV bot.");
            return false;
        }
        VoiceChannel near = guild.getVoiceChannelById(nearChannelId);
        VoiceChannel global = guild.getVoiceChannelById(globalChannelId);
        if (near == null || global == null) {
            plugin.getLogger().severe("[Proxcord] One or both configured voice channel IDs were not found.");
            return false;
        }
        return true;
    }

    public static long getGuildId() {
        return guildId;
    }

    public static long getNearChannelId() {
        return nearChannelId;
    }

    public static long getGlobalChannelId() {
        return globalChannelId;
    }

    public static void syncDiscordMember(String discordId) {
        if (discordId == null || !configValid || !DiscordBot.isReady()) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (discordId.equals(DiscordBot.getLinkedDiscordId(player))) {
                syncPlayer(player);
                return;
            }
        }
    }

    public static void syncPlayer(Player player) {
        if (player == null || !configValid || !DiscordBot.isReady()) return;

        String discordId = DiscordBot.getLinkedDiscordId(player);
        if (discordId == null) return;

        long now = System.currentTimeMillis();
        long last = lastMove.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < COOLDOWN_MS) return;

        JDA jda = DiscordBot.getJda();
        Guild guild = jda.getGuildById(guildId);
        if (guild == null) return;

        Member member = guild.getMemberById(discordId);
        if (member == null || member.getVoiceState() == null) return;

        VoiceChannel current = member.getVoiceState().getChannel();
        if (current == null) return;

        // Only manage members who are in one of the two channels configured for this system.
        long currentId = current.getIdLong();
        if (currentId != nearChannelId && currentId != globalChannelId) return;

        boolean hasNearby = !com.proxcord.free.proximity.ProximityManager.getNearby(player).isEmpty();
        long targetId = VoiceModeManager.isGlobal()
                ? globalChannelId
                : (hasNearby ? nearChannelId : globalChannelId);

        if (currentId == targetId) return;

        VoiceChannel target = guild.getVoiceChannelById(targetId);
        if (target == null) return;

        guild.moveVoiceMember(member, target).queue(
                ignored -> {
                    lastMove.put(player.getUniqueId(), System.currentTimeMillis());
                    ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
                    if (plugin != null) plugin.getLogger().info("[Proxcord] Routed " + player.getName()
                            + " to " + (targetId == nearChannelId ? "near" : "global") + " voice.");
                },
                error -> {
                    ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
                    if (plugin != null) plugin.getLogger().warning("[Proxcord] Could not move "
                            + player.getName() + ": " + error.getMessage()
                            + " (check View Channel, Connect, and Move Members permissions).");
                }
        );
    }
}