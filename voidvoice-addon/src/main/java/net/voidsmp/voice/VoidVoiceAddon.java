package net.voidsmp.voice;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Installs a Void SMP visual theme into SimpleVoice-Geyser's supported web
 * override directory. SimpleVoice-Geyser remains responsible for authentication,
 * WebSocket connections, microphones, speakers, groups and voice routing.
 */
public final class VoidVoiceAddon extends JavaPlugin implements CommandExecutor {

    private static final String SVG_PLUGIN_NAME = "SimpleVoice-Geyser";
    private static final String HTML_MARKER = "<!-- VOID SMP VOICE THEME -->";
    private static final String CSS_RESOURCE = "web/voidvoice.css";

    private File svgDirectory;
    private File webDirectory;
    private File indexFile;
    private File cssFile;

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

        getCommand("voidvoice").setExecutor(this);
        if (installTheme()) {
            getLogger().info("Void SMP voice theme installed. SimpleVoice-Geyser still handles all voice connections.");
        } else {
            getLogger().warning("Could not install the Void SMP theme. Run /voidvoice refresh after fixing the web folder.");
        }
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
                html = html.replace("css/voidvoice.css?v=1.0.0", "css/voidvoice.css?v=1.1.0");
                Files.writeString(indexFile.toPath(), html, StandardCharsets.UTF_8);
            }
            if (!html.contains(HTML_MARKER)) {
                File backup = new File(webDirectory, "index.html.voidvoice-backup");
                if (!backup.exists()) {
                    Files.copy(indexFile.toPath(), backup.toPath());
                }

                String title = "<title>Simple Voice Chat Web</title>";
                html = html.replace(title, "<title>VOID SMP | Void Voice</title>");

                String injection = HTML_MARKER
                        + System.lineSeparator()
                        + "    <link rel=\"stylesheet\" href=\"css/voidvoice.css?v=1.1.0\">"
                        + System.lineSeparator();

                int headEnd = html.toLowerCase().lastIndexOf("</head>");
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

    private int getSvgWebPort() {
        File configFile = new File(svgDirectory, "config.yml");
        if (!configFile.isFile()) {
            return 8080;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        return config.getInt("server.port", 8080);
    }

    private String getSvgContextPath() {
        File configFile = new File(svgDirectory, "config.yml");
        if (!configFile.isFile()) {
            return "/";
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        String path = config.getString("server.context-path", "/");
        if (path == null || path.isBlank()) {
            return "/";
        }
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return path;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String subcommand = args.length == 0 ? "status" : args[0].toLowerCase();

        if (subcommand.equals("status")) {
            boolean pageExists = indexFile != null && indexFile.isFile();
            boolean themeExists = cssFile != null && cssFile.isFile();
            boolean linked = false;
            if (pageExists) {
                try {
                    linked = Files.readString(indexFile.toPath(), StandardCharsets.UTF_8).contains(HTML_MARKER);
                } catch (IOException ignored) {
                    // The status command reports the page as not linked.
                }
            }

            sender.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "VOID VOICE");
            sender.sendMessage(ChatColor.GRAY + "SimpleVoice-Geyser: " + ChatColor.GREEN + "detected");
            sender.sendMessage(ChatColor.GRAY + "Web page: " + (pageExists ? ChatColor.GREEN + "found" : ChatColor.RED + "missing"));
            sender.sendMessage(ChatColor.GRAY + "Void theme CSS: " + (themeExists && linked ? ChatColor.GREEN + "installed" : ChatColor.RED + "not installed"));
            sender.sendMessage(ChatColor.GRAY + "Web port: " + ChatColor.WHITE + getSvgWebPort() + "/TCP");
            sender.sendMessage(ChatColor.GRAY + "Context path: " + ChatColor.WHITE + getSvgContextPath());
            sender.sendMessage(ChatColor.DARK_GRAY + "Voice audio still uses Simple Voice Chat's separate UDP port.");
            return true;
        }

        if (subcommand.equals("refresh")) {
            boolean success = installTheme();
            sender.sendMessage(success
                    ? ChatColor.GREEN + "Void SMP voice theme refreshed."
                    : ChatColor.RED + "Theme refresh failed. Check the server console.");
            return true;
        }

        sender.sendMessage(ChatColor.LIGHT_PURPLE + "Usage: /voidvoice <status|refresh>");
        return true;
    }
}
