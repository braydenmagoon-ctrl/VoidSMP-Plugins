package com.proxcord.free.discord;

import github.scarsz.discordsrv.DiscordSRV;
import github.scarsz.discordsrv.dependencies.jda.api.JDA;
import org.bukkit.entity.Player;

public final class DiscordBot {
    private static JDA jda;

    private DiscordBot() {}

    public static void initialize(JDA instance) {
        jda = instance;
    }

    public static JDA getJda() {
        return jda;
    }

    public static boolean isReady() {
        return jda != null;
    }

    public static String getLinkedDiscordId(Player player) {
        if (DiscordSRV.getPlugin() == null) return null;
        return DiscordSRV.getPlugin().getAccountLinkManager().getDiscordId(player.getUniqueId());
    }
}