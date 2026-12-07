package net.voidsmp.voice;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Void SMP companion for SimpleVoice-Geyser.
 * Installs the Void website theme, applies the browser microphone-quality fix,
 * and registers current player nicknames as aliases for their existing UUID account.
 */
public final class VoidVoiceAddon extends JavaPlugin implements CommandExecutor, Listener {

    private static final String SVG_PLUGIN_NAME = "SimpleVoice-Geyser";
    private static final String HTML_MARKER = "<!-- VOID SMP VOICE THEME -->";
    private static final String CSS_RESOURCE = "web/voidvoice.css";
    private static final String SVG_CORE_CLASS =
            "io.github.theodoremeyer.simplevoicegeyser.core.SvgCore";

    private File svgDirectory;
    private File webDirectory;
    private File indexFile;
    private File cssFile;
    private boolean aliasWarningLogged;

    @Override
    public void onEnable() {
        Plugin svg = getServer().getPluginManager().getPlugin(SVG_PLUGIN_NAME);
        if (svg == null || !svg.isEnabled()) {
            getLogger().severe("SimpleVoice-Geyser was not found or is not enabled. Disabling VoidVoiceAddon.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        File pluginsDirectory = getDataFolder().getParentFile();
        if (pluginsDirectory == null) {
            getLogger().severe("Could not locate the plugins directory.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        svgDirectory = new File(pluginsDirectory, SVG_PLUGIN_NAME);
        webDirectory = new File(svgDirectory, "web");
        indexFile = new File(webDirectory, "index.html");
        cssFile = new File(new File(webDirectory, "css"), "voidvoice.css");

        if (getCommand("voidvoice") != null) {
            getCommand("voidvoice").setExecutor(this);
        }
        getServer().getPluginManager().registerEvents(this, this);

        if (installTheme()) {
            getLogger().info("Void SMP voice website theme installed.");
        } else {
            getLogger().warning("Could not install the Void SMP theme. Run /voidvoice refresh after fixing the web folder.");
        }

        applyMicrophoneFix();
        Bukkit.getScheduler().runTask(this, () -> Bukkit.getOnlinePlayers().forEach(this::registerNicknameAliases));
        getLogger().info("Nickname alias support enabled for current online players.");
    }

    private boolean installTheme() {
        if (!indexFile.isFile()) {
            getLogger().warning("SimpleVoice-Geyser web/index.html was not found at " + indexFile.getAbsolutePath());
            getLogger().warning("Check that SimpleVoice-Geyser has started once and extracted its web folder.");
            return false;
        }

        try {
            Files.createDirectories(cssFile.toPath().getParent());
            try (InputStream cssStream = getResource(CSS_RESOURCE)) {
                if (cssStream == null) {
                    getLogger().severe("Bundled resource " + CSS_RESOURCE + " is missing.");
                    return false;
                }
                Files.copy(cssStream, cssFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            String html = Files.readString(indexFile.toPath(), StandardCharsets.UTF_8);
            if (html.contains(HTML_MARKER)) {
                html = html.replace("css/voidvoice.css?v=1.1.0", "css/voidvoice.css?v=1.2.0");
                Files.writeString(indexFile.toPath(), html, StandardCharsets.UTF_8);
            } else {
                File backup = new File(webDirectory, "index.html.voidvoice-backup");
                if (!backup.exists()) {
                    Files.copy(indexFile.toPath(), backup.toPath());
                }

                html = html.replace("<title>Simple Voice Chat Web</title>",
                        "<title>VOID SMP | Void Voice</title>");

                String injection = HTML_MARKER + System.lineSeparator()
                        + "    <link rel=\"stylesheet\" href=\"css/voidvoice.css?v=1.2.0\">"
                        + System.lineSeparator();

                int headEnd = html.toLowerCase(Locale.ROOT).lastIndexOf("</head>");
                if (headEnd < 0) {
                    getLogger().severe("Could not find </head> in SimpleVoice-Geyser's index.html; theme was not linked.");
                    return false;
                }

                html = html.substring(0, headEnd) + injection + html.substring(headEnd);
                Files.writeString(indexFile.toPath(), html, StandardCharsets.UTF_8);
            }
            return true;
        } catch (IOException exception) {
            getLogger().severe("Failed to install the Void SMP voice theme: " + exception.getMessage());
            return false;
        }
    }

    /**
     * The upstream fix disables browser-side NS/AEC/AGC, which can make remote
     * microphone audio sound robotic. This safely updates only those constraints.
     */
    private void applyMicrophoneFix() {
        File audioJs = new File(webDirectory, "js/audio/audio.js");
        if (!audioJs.isFile()) {
            getLogger().warning("Could not find web/js/audio/audio.js; skipped microphone-quality patch.");
            return;
        }
        try {
            String source = Files.readString(audioJs.toPath(), StandardCharsets.UTF_8);
            String patched = source
                    .replaceAll("(?m)(noiseSuppression\\s*:\\s*)true", "$1false")
                    .replaceAll("(?m)(echoCancellation\\s*:\\s*)true", "$1false")
                    .replaceAll("(?m)(autoGainControl\\s*:\\s*)true", "$1false");
            if (!patched.equals(source)) {
                File backup = new File(audioJs.getParentFile(), "audio.js.voidvoice-backup");
                if (!backup.exists()) {
                    Files.copy(audioJs.toPath(), backup.toPath());
                }
                Files.writeString(audioJs.toPath(), patched, StandardCharsets.UTF_8);
                getLogger().info("Applied microphone-quality fix (browser NS/AEC/AGC disabled).");
            } else if (source.contains("noiseSuppression: false")
                    && source.contains("echoCancellation: false")
                    && source.contains("autoGainControl: false")) {
                getLogger().info("Microphone-quality fix is already present.");
            } else {
                getLogger().warning("Microphone settings did not match the expected upstream format; no audio.js changes were made.");
            }
        } catch (IOException exception) {
            getLogger().warning("Could not apply microphone-quality fix: " + exception.getMessage());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(this, () -> registerNicknameAliases(event.getPlayer()), 2L);
    }

    /**
     * Nick plugins commonly apply the new display/list name immediately after
     * the command handler runs. Register aliases a couple of ticks later.
     */
    @EventHandler
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String command = event.getMessage().toLowerCase(Locale.ROOT);
        if (command.startsWith("/nick ") || command.equals("/nick")
                || command.startsWith("/nickname ") || command.equals("/nickname")) {
            Player player = event.getPlayer();
            Bukkit.getScheduler().runTaskLater(this, () -> registerNicknameAliases(player), 2L);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void registerNicknameAliases(Player player) {
        try {
            Class<?> coreClass = Class.forName(SVG_CORE_CLASS);
            Object passwordManager = coreClass.getMethod("getPasswordManager").invoke(null);
            if (passwordManager == null) return;

            Field storeField = passwordManager.getClass().getDeclaredField("store");
            storeField.setAccessible(true);
            Object store = storeField.get(passwordManager);

            Field indexField = store.getClass().getDeclaredField("usernameIndex");
            indexField.setAccessible(true);
            Object indexObject = indexField.get(store);
            if (!(indexObject instanceof Map)) return;

            Map<String, UUID> usernameIndex = (Map<String, UUID>) indexObject;
            UUID uuid = player.getUniqueId();

            addAlias(usernameIndex, player.getName(), uuid);
            addAlias(usernameIndex, player.getDisplayName(), uuid);
            addAlias(usernameIndex, player.getPlayerListName(), uuid);
        } catch (ReflectiveOperationException | LinkageError exception) {
            if (!aliasWarningLogged) {
                aliasWarningLogged = true;
                getLogger().warning("Could not register nicknames with SimpleVoice-Geyser. Check that the installed SVG version matches this addon.");
                getLogger().fine("Nickname alias integration detail: " + exception.getMessage());
            }
        }
    }

    private void addAlias(Map<String, UUID> index, String rawName, UUID uuid) {
        if (rawName == null) return;
        String name = ChatColor.stripColor(rawName);
        if (name == null) return;
        name = name.trim();
        if (!name.matches("[A-Za-z0-9_]{1,16}")) return;

        String key = name.toLowerCase(Locale.ROOT);
        UUID existing = index.get(key);
        if (existing == null || existing.equals(uuid)) {
            index.put(key, uuid);
        }
    }

    private int getSvgWebPort() {
        File configFile = new File(svgDirectory, "config.yml");
        if (!configFile.isFile()) return 8080;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        return config.getInt("server.port", 8080);
    }

    private String getSvgContextPath() {
        File configFile = new File(svgDirectory, "config.yml");
        if (!configFile.isFile()) return "/";
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        String path = config.getString("server.context-path", "/");
        if (path == null || path.isBlank()) return "/";
        return path.startsWith("/") ? path : "/" + path;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String subcommand = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);

        if (subcommand.equals("status")) {
            boolean pageExists = indexFile != null && indexFile.isFile();
            boolean themeExists = cssFile != null && cssFile.isFile();
            boolean linked = false;
            if (pageExists) {
                try {
                    linked = Files.readString(indexFile.toPath(), StandardCharsets.UTF_8).contains(HTML_MARKER);
                } catch (IOException ignored) {
                    linked = false;
                }
            }
            sender.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "VOID VOICE");
            sender.sendMessage(ChatColor.GRAY + "SimpleVoice-Geyser: " + ChatColor.GREEN + "detected");
            sender.sendMessage(ChatColor.GRAY + "Web page: " + (pageExists ? ChatColor.GREEN + "found" : ChatColor.RED + "missing"));
            sender.sendMessage(ChatColor.GRAY + "Void theme CSS: " + (themeExists && linked ? ChatColor.GREEN + "installed" : ChatColor.RED + "not installed"));
            sender.sendMessage(ChatColor.GRAY + "Web port: " + ChatColor.WHITE + getSvgWebPort() + "/TCP");
            sender.sendMessage(ChatColor.GRAY + "Context path: " + ChatColor.WHITE + getSvgContextPath());
            sender.sendMessage(ChatColor.GRAY + "Mic patch: " + ChatColor.GREEN + "enabled where supported");
            sender.sendMessage(ChatColor.GRAY + "Nickname aliases: " + ChatColor.GREEN + "enabled");
            sender.sendMessage(ChatColor.DARK_GRAY + "Voice audio still uses Simple Voice Chat's separate UDP port.");
            return true;
        }

        if (subcommand.equals("refresh")) {
            boolean success = installTheme();
            applyMicrophoneFix();
            sender.sendMessage(success
                    ? ChatColor.GREEN + "Void SMP voice website refreshed."
                    : ChatColor.RED + "Theme refresh failed. Check the server console.");
            return true;
        }

        sender.sendMessage(ChatColor.LIGHT_PURPLE + "Usage: /voidvoice <status|refresh>");
        return true;
    }
}
