package net.voidsmp.eventmanager;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public final class VoidEventManager extends JavaPlugin implements Listener {
    private final Set<UUID> frozen = new HashSet<>();
    private final Map<UUID, String> chatPrompts = new HashMap<>();
    private final Map<UUID, UUID> selectedPlayers = new HashMap<>();
    private static final String MAIN = "§8§lVOID §5Event Manager";
    private static final String PLAYERS = "§8§lVOID §5Player Control";
    private static final String CONFIRM = "§8§lVOID §5Confirm Action";

    @Override public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("VOID Event Manager enabled. Use /eventmanager in-game.");
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Run /eventmanager in-game to open the menu.");
            return true;
        }
        if (!player.hasPermission("voideventmanager.admin")) {
            player.sendMessage(Component.text("You do not have permission to use the VOID Event Manager.", NamedTextColor.RED));
            return true;
        }
        openMain(player);
        return true;
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.LIGHT_PURPLE));
        if (lore.length > 0) {
            List<Component> lines = new ArrayList<>();
            for (String line : lore) lines.add(Component.text(line, NamedTextColor.GRAY));
            meta.lore(lines);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private void openMain(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, MAIN);
        String event = getConfig().getString("event.name", "VOID Event");
        boolean active = getConfig().getBoolean("event.active", false);
        inv.setItem(10, item(Material.NETHER_STAR, "§dEvent Status", "§7Name: §f" + event, "§7Status: " + (active ? "§aACTIVE" : "§cINACTIVE")));
        inv.setItem(12, item(Material.LIME_CONCRETE, "§aStart Event", "§7Announce the event to everyone."));
        inv.setItem(14, item(Material.RED_CONCRETE, "§cEnd Event", "§7End the current event."));
        inv.setItem(16, item(Material.NAME_TAG, "§dRename Event", "§7Set the event title."));
        inv.setItem(21, item(Material.PLAYER_HEAD, "§dPlayer Manager", "§7View online players and manage them."));
        inv.setItem(23, item(Material.BELL, "§dBroadcast", "§7Send a server-wide event message."));
        p.openInventory(inv);
    }

    private void openPlayers(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, PLAYERS);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (slot >= 45) break;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            ItemMeta meta = head.getItemMeta();
            meta.displayName(Component.text(target.getName(), NamedTextColor.WHITE));
            meta.lore(List.of(Component.text("Click to manage this player", NamedTextColor.GRAY),
                    Component.text(frozen.contains(target.getUniqueId()) ? "Frozen" : "Not frozen", frozen.contains(target.getUniqueId()) ? NamedTextColor.RED : NamedTextColor.GREEN)));
            head.setItemMeta(meta);
            inv.setItem(slot++, head);
        }
        inv.setItem(49, item(Material.ARROW, "§7Back"));
        p.openInventory(inv);
    }

    private void openPlayerActions(Player p, Player target) {
        Inventory inv = Bukkit.createInventory(null, 27, CONFIRM);
        selectedPlayers.put(p.getUniqueId(), target.getUniqueId());
        inv.setItem(10, item(Material.ICE, frozen.contains(target.getUniqueId()) ? "§aUnfreeze Player" : "§cFreeze Player", "§7" + target.getName()));
        inv.setItem(12, item(Material.ENDER_PEARL, "§dTeleport To Player", "§7Teleport to " + target.getName()));
        inv.setItem(14, item(Material.GOLDEN_APPLE, "§aHeal Player", "§7Restore health and hunger."));
        inv.setItem(16, item(Material.ARROW, "§7Back to Players"));
        p.openInventory(inv);
    }

    private void prompt(Player p, String type) {
        chatPrompts.put(p.getUniqueId(), type);
        p.closeInventory();
        p.sendMessage(Component.text("Type the " + (type.equals("rename") ? "new event name" : "broadcast message") + " in chat. Type cancel to stop.", NamedTextColor.LIGHT_PURPLE));
    }

    private void startEvent(Player p) {
        getConfig().set("event.active", true);
        saveConfig();
        String name = getConfig().getString("event.name", "VOID Event");
        Bukkit.broadcast(Component.text("✦ VOID EVENT STARTED: " + name + " ✦", NamedTextColor.LIGHT_PURPLE));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        openMain(p);
    }

    private void endEvent(Player p) {
        getConfig().set("event.active", false);
        saveConfig();
        Bukkit.broadcast(Component.text("VOID EVENT ENDED: " + getConfig().getString("event.name", "VOID Event"), NamedTextColor.RED));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.8f);
        openMain(p);
    }

    @EventHandler public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = e.getView().getTitle();
        if (!title.equals(MAIN) && !title.equals(PLAYERS) && !title.equals(CONFIRM)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getSlot();
        if (title.equals(MAIN)) {
            switch (slot) {
                case 12 -> startEvent(p);
                case 14 -> endEvent(p);
                case 16 -> prompt(p, "rename");
                case 21 -> openPlayers(p);
                case 23 -> prompt(p, "broadcast");
                default -> { }
            }
        } else if (title.equals(PLAYERS)) {
            if (slot == 49) { openMain(p); return; }
            ItemStack clicked = e.getCurrentItem();
            if (clicked == null || clicked.getType() != Material.PLAYER_HEAD || !clicked.hasItemMeta()) return;
            String name = clicked.getItemMeta().getDisplayName().replace("§f", "");
            Player target = Bukkit.getPlayerExact(name);
            if (target != null) openPlayerActions(p, target);
        } else if (title.equals(CONFIRM)) {
            UUID id = selectedPlayers.get(p.getUniqueId());
            Player target = id == null ? null : Bukkit.getPlayer(id);
            if (slot == 16) { openPlayers(p); return; }
            if (target == null) { p.sendMessage(Component.text("That player is no longer online.", NamedTextColor.RED)); openPlayers(p); return; }
            if (slot == 10) {
                if (frozen.remove(id)) target.sendMessage(Component.text("You have been unfrozen.", NamedTextColor.GREEN));
                else { frozen.add(id); target.sendMessage(Component.text("You have been frozen by event staff.", NamedTextColor.RED)); }
                p.sendMessage(Component.text(target.getName() + (frozen.contains(id) ? " frozen." : " unfrozen."), NamedTextColor.GREEN));
                openPlayerActions(p, target);
            } else if (slot == 12) {
                p.teleport(target.getLocation());
                p.sendMessage(Component.text("Teleported to " + target.getName(), NamedTextColor.GREEN));
            } else if (slot == 14) {
                target.setHealth(target.getMaxHealth());
                target.setFoodLevel(20);
                target.setSaturation(20f);
                p.sendMessage(Component.text("Healed " + target.getName(), NamedTextColor.GREEN));
            }
        }
    }

    @EventHandler public void onMove(PlayerMoveEvent e) {
        if (!frozen.contains(e.getPlayer().getUniqueId()) || e.getTo() == null) return;
        if (e.getFrom().getX() != e.getTo().getX() || e.getFrom().getY() != e.getTo().getY() || e.getFrom().getZ() != e.getTo().getZ()) {
            Location from = e.getFrom();
            e.setTo(new Location(from.getWorld(), from.getX(), from.getY(), from.getZ(), e.getTo().getYaw(), e.getTo().getPitch()));
        }
    }

    @EventHandler public void onChat(AsyncPlayerChatEvent e) {
        String type = chatPrompts.remove(e.getPlayer().getUniqueId());
        if (type == null) return;
        e.setCancelled(true);
        String message = e.getMessage().trim();
        Bukkit.getScheduler().runTask(this, () -> {
            Player p = e.getPlayer();
            if (message.equalsIgnoreCase("cancel")) { p.sendMessage(Component.text("Cancelled.", NamedTextColor.GRAY)); return; }
            if (type.equals("rename")) {
                if (message.length() > 48) { p.sendMessage(Component.text("Event name must be 48 characters or fewer.", NamedTextColor.RED)); return; }
                getConfig().set("event.name", message);
                saveConfig();
                p.sendMessage(Component.text("Event renamed to: " + message, NamedTextColor.GREEN));
                openMain(p);
            } else {
                Bukkit.broadcast(Component.text("[VOID EVENT] " + message, NamedTextColor.LIGHT_PURPLE));
                p.sendMessage(Component.text("Broadcast sent.", NamedTextColor.GREEN));
                openMain(p);
            }
        });
    }

    @Override public void onDisable() {
        for (UUID id : frozen) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.sendMessage(Component.text("Event manager unloaded; movement restored.", NamedTextColor.YELLOW));
        }
        frozen.clear();
    }
}
// Build trigger: VOID Event Manager in-game menu.
