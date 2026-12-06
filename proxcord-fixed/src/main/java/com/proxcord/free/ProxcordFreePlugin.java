package com.proxcord.free;

import com.proxcord.free.discord.DiscordBot;
import com.proxcord.free.listeners.DiscordVoiceEventListener;
import com.proxcord.free.listeners.PlayerJoinVoiceListener;
import com.proxcord.free.proximity.ProximityManager;
import com.proxcord.free.voice.VoiceChannelManager;
import com.proxcord.free.voice.VoiceModeManager;
import github.scarsz.discordsrv.DiscordSRV;
import github.scarsz.discordsrv.api.Subscribe;
import github.scarsz.discordsrv.api.events.DiscordReadyEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ProxcordFreePlugin extends JavaPlugin {
    private static ProxcordFreePlugin instance;
    private boolean started;

    public static ProxcordFreePlugin get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(new PlayerJoinVoiceListener(), this);

        if (!getServer().getPluginManager().isPluginEnabled("DiscordSRV")) {
            getLogger().severe("[Proxcord] DiscordSRV is required. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getLogger().info("[Proxcord] Loaded. Waiting for DiscordSRV...");
        DiscordSRV.api.subscribe(this);
    }

    @Override
    public void onDisable() {
        if (getServer().getPluginManager().isPluginEnabled("DiscordSRV")) {
            DiscordSRV.api.unsubscribe(this);
        }
        instance = null;
    }

    @Subscribe
    public void onDiscordReady(DiscordReadyEvent event) {
        if (started) return;
        try {
            DiscordSRV dsrv = DiscordSRV.getPlugin();
            if (dsrv == null || dsrv.getJda() == null) {
                getLogger().severe("[Proxcord] DiscordSRV fired ready but JDA was unavailable.");
                return;
            }

            VoiceChannelManager.reloadFromConfig();
            VoiceModeManager.reloadConfig();
            DiscordBot.initialize(dsrv.getJda());

            if (!VoiceChannelManager.validateDiscordSetup()) {
                getLogger().severe("[Proxcord] Check guild-id, near-channel-id, and global-channel-id in plugins/ProxcordFree/config.yml.");
                return;
            }

            dsrv.getJda().addEventListener(new DiscordVoiceEventListener());
            ProximityManager.start();
            started = true;

            getLogger().info("[Proxcord] Discord voice listener connected.");
            getLogger().info("[Proxcord] Mode=" + VoiceModeManager.getModeName()
                    + ", range=" + getConfig().getInt("proximity.range", 15) + " blocks.");
        } catch (Exception ex) {
            getLogger().severe("[Proxcord] Discord hook failed: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}