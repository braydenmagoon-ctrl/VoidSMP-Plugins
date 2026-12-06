package com.proxcord.free.listeners;

import com.proxcord.free.ProxcordFreePlugin;
import com.proxcord.free.voice.VoiceChannelManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerJoinVoiceListener implements Listener {
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
        if (plugin == null) return;

        // Let DiscordSRV finish account-link/cache updates before attempting a voice move.
        plugin.getServer().getScheduler().runTaskLater(plugin,
                () -> VoiceChannelManager.syncPlayer(event.getPlayer()), 40L);
    }
}