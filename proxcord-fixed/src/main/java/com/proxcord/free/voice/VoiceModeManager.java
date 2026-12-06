package com.proxcord.free.voice;

import com.proxcord.free.ProxcordFreePlugin;

public final class VoiceModeManager {
    private static boolean global = false;

    private VoiceModeManager() {}

    public static void reloadConfig() {
        ProxcordFreePlugin plugin = ProxcordFreePlugin.get();
        global = plugin == null || "global".equalsIgnoreCase(
                plugin.getConfig().getString("voice-mode", "proximity"));
    }

    public static boolean isGlobal() {
        return global;
    }

    public static String getModeName() {
        return global ? "global" : "proximity";
    }
}