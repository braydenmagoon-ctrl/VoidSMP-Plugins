package net.voidsmp.admin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Void SMP administration helpers.
 *
 * The creator-health command applies configured Strength and Resistance effects.
 * The freeze command locks inventory changes and item interactions. It does not
 * immobilize the player or prevent chat/movement.
 */
public final class VoidAdminTools extends JavaPlugin implements Listener {

    private final Set<UUID> lockedPlayers = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadLockedPlayers();
        getServer().getPluginManager().registerEvents(this, this);

        requireCommand("creatorhealth");
        requireCommand("freeze");
        requireCommand("unfreeze");

        getLogger().info("VoidAdminTools enabled. Persisted inventory locks: " + lockedPlayers.size());
    }

    @Override
    public void onDisable() {
        saveLockedPlayers();
    }

    private void requireCommand(String name) {
        if (getCommand(name) == null) {
            throw new IllegalStateException("Command '" + name + "' is missing from plugin.yml");
        }
        getCommand(name).setExecutor(this);
    }

    private void loadLockedPlayers() {
        lockedPlayers.clear();
        for (String raw : getConfig().getStringList("locked-players")) {
            try {
                lockedPlayers.add(UUID.fromString(raw));
            } catch (IllegalArgumentException exception) {
                getLogger().warning("Ignoring invalid UUID in locked-players: " + raw);
            }
        }
    }

    private void saveLockedPlayers() {
        List<String> values = new ArrayList<>();
        for (UUID uuid : lockedPlayers) {
            values.add(uuid.toString());
        }
        getConfig().set("locked-players", values);
        saveConfig();
    }

    private boolean isLocked(Player player) {
        return lockedPlayers.contains(player.getUniqueId());
    }

    private Player findOnlinePlayer(CommandSender sender, String name) {
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "That player must be online.");
        }
        return target;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (command.getName().toLowerCase()) {
            case "creatorhealth" -> handleCreatorHealth(sender, args);
            case "freeze" -> handleFreeze(sender, args);
            case "unfreeze" -> handleUnfreeze(sender, args);
            default -> sender.sendMessage(ChatColor.RED + "Unknown VoidAdminTools command.");
        }
        return true;
    }

    private void handleCreatorHealth(CommandSender sender, String[] args) {
        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Usage from console: /creatorhealth <player>");
                return;
            }
            target = player;
        } else if (args.length == 1) {
            target = findOnlinePlayer(sender, args[0]);
            if (target == null) return;
        } else {
            sender.sendMessage(ChatColor.RED + "Usage: /creatorhealth [player]");
            return;
        }

        int durationSeconds = Math.max(1, getConfig().getInt("creator-health.duration-seconds", 600));
        int strengthLevel = Math.max(1, getConfig().getInt("creator-health.strength-level", 3));
        int resistanceLevel = Math.max(1, getConfig().getInt("creator-health.resistance-level", 1));
        long durationTicksLong = (long) durationSeconds * 20L;
        int durationTicks = (int) Math.min(Integer.MAX_VALUE, durationTicksLong);
        boolean particles = getConfig().getBoolean("creator-health.show-particles", false);
        boolean icon = getConfig().getBoolean("creator-health.show-icon", true);

        target.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH, durationTicks, strengthLevel - 1, false, particles, icon), true);
        target.addPotionEffect(new PotionEffect(
                PotionEffectType.RESISTANCE, durationTicks, resistanceLevel - 1, false, particles, icon), true);

        String durationText = durationSeconds >= 60
                ? (durationSeconds / 60) + " minute(s)"
                : durationSeconds + " second(s)";
        sender.sendMessage(ChatColor.GREEN + "Applied Strength " + strengthLevel
                + " and Resistance " + resistanceLevel + " to " + target.getName()
                + " for " + durationText + ".");
        if (!sender.equals(target)) {
            target.sendMessage(ChatColor.LIGHT_PURPLE + "Your Void SMP creator combat effects were activated.");
        }
    }

    private void handleFreeze(CommandSender sender, String[] args) {
        if (args.length != 1) {
            sender.sendMessage(ChatColor.RED + "Usage: /freeze <player>");
            return;
        }

        Player target = findOnlinePlayer(sender, args[0]);
        if (target == null) return;

        if (!lockedPlayers.add(target.getUniqueId())) {
            sender.sendMessage(ChatColor.YELLOW + target.getName() + "'s inventory is already locked.");
            return;
        }

        saveLockedPlayers();
        target.closeInventory();
        target.sendMessage(ChatColor.RED + "Your inventory has been locked by staff.");
        sender.sendMessage(ChatColor.GREEN + "Locked " + target.getName() + "'s inventory.");
    }

    private void handleUnfreeze(CommandSender sender, String[] args) {
        if (args.length != 1) {
            sender.sendMessage(ChatColor.RED + "Usage: /unfreeze <player>");
            return;
        }

        Player target = findOnlinePlayer(sender, args[0]);
        if (target == null) return;

        if (!lockedPlayers.remove(target.getUniqueId())) {
            sender.sendMessage(ChatColor.YELLOW + target.getName() + "'s inventory is not locked.");
            return;
        }

        saveLockedPlayers();
        target.sendMessage(ChatColor.GREEN + "Your inventory has been unlocked by staff.");
        sender.sendMessage(ChatColor.GREEN + "Unlocked " + target.getName() + "'s inventory.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player && isLocked(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && isLocked(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player && isLocked(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isLocked(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (isLocked(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player player && isLocked(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (isLocked(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (isLocked(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (isLocked(player)) {
            player.closeInventory();
            player.sendMessage(ChatColor.RED + "Your inventory is still locked by staff.");
        }
    }
}
