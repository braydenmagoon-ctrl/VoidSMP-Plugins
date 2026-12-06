package com.proxcord.free.listeners;

import com.proxcord.free.ProxcordFreePlugin;
import com.proxcord.free.voice.VoiceChannelManager;
import github.scarsz.discordsrv.dependencies.jda.api.entities.VoiceChannel;
import github.scarsz.discordsrv.dependencies.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import github.scarsz.discordsrv.dependencies.jda.api.hooks.ListenerAdapter;
import org.bukkit.Bukkit;

public final class DiscordVoiceEventListener extends ListenerAdapter {
    @Override
    public void onGuildVoiceUpdate(GuildVoiceUpdateEvent event) {
        VoiceChannel joined = event.getChannelJoined();
        VoiceChannel left = event.getChannelLeft();
        String userId = event.getMember().getId();

        if (joined != null) {
            ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
            if (plugin != null) {
                plugin.getLogger().info("[Proxcord] Discord user " + userId
                        + " joined voice channel " + joined.getName() + ".");
            }

            long joinedId = joined.getIdLong();
            if (joinedId == VoiceChannelManager.getNearChannelId()
                    || joinedId == VoiceChannelManager.getGlobalChannelId()) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        VoiceChannelManager.syncDiscordMember(userId));
            }
        } else if (left != null) {
            ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
            if (plugin != null) {
                plugin.getLogger().info("[Proxcord] Discord user " + userId
                        + " left voice channel " + left.getName() + ".");
            }
        }
    }
}