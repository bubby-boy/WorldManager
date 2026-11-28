package com.roy.worldmanager;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public final class WorldManager extends JavaPlugin implements Listener {
    private final Map<UUID, Set<String>> ownedWorlds = new HashMap<>();
    private final Map<String, UUID> owners = new HashMap<>();
    private final Map<String, Set<UUID>> invitations = new HashMap<>();
    private final Set<String> inviteEverybody = new HashSet<>();
    private final Map<UUID, Integer> limits = new HashMap<>();
    private final Map<UUID, String> pendingInvites = new HashMap<>();
    private static final int DEFAULT_LIMIT = 5;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("WorldManager enabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("worldadmin")) {
            if (!sender.hasPermission("worldmanager.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission.");
                return true;
            }
            if (args.length == 3 && args[0].equalsIgnoreCase("setlimit")) {
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "That player must be online.");
                    return true;
                }
                try {
                    int amount = Integer.parseInt(args[2]);
                    if (amount < 0) throw new NumberFormatException();
                    limits.put(target.getUniqueId(), amount);
                    sender.sendMessage(ChatColor.GREEN + "World limit for " + target.getName() + " set to " + amount + ".");
                } catch (NumberFormatException ex) {
                    sender.sendMessage(ChatColor.RED + "Enter a whole number greater than or equal to 0.");
                }
                return true;
            }
            sender.sendMessage(ChatColor.YELLOW + "Usage: /worldadmin setlimit <player> <number>");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command is for players.");
            return true;
        }
        UUID id = player.getUniqueId();
        if (args.length == 0) {
            openMenu(player);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create" -> {
                if (args.length < 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /worlds create <name>");
                    return true;
                }
                String name = cleanName(args[1]);
                if (name == null) {
                    player.sendMessage(ChatColor.RED + "Use 3-16 letters, numbers, or underscores.");
                    return true;
                }
                Set<String> worlds = ownedWorlds.computeIfAbsent(id, k -> new HashSet<>());
                int limit = limits.getOrDefault(id, DEFAULT_LIMIT);
                if (worlds.size() >= limit) {
                    player.sendMessage(ChatColor.RED + "You have reached your world limit (" + limit + ").");
                    return true;
                }
                if (owners.containsKey(name.toLowerCase(Locale.ROOT)) || Bukkit.getWorld(name) != null) {
                    player.sendMessage(ChatColor.RED + "That world name is already taken.");
                    return true;
                }
                World world = new WorldCreator(name).createWorld();
                if (world == null) {
                    player.sendMessage(ChatColor.RED + "The world could not be created.");
                    return true;
                }
                worlds.add(name);
                owners.put(name.toLowerCase(Locale.ROOT), id);
                player.teleport(world.getSpawnLocation());
                player.sendMessage(ChatColor.GREEN + "Created your world: " + name);
            }
            case "invite" -> {
                if (args.length != 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /worlds invite <player>");
                    return true;
                }
                String world = ownedWorldAt(player);
                if (world == null) return true;
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage(ChatColor.RED + "That player must be online.");
                    return true;
                }
                invitations.computeIfAbsent(world.toLowerCase(Locale.ROOT), k -> new HashSet<>()).add(target.getUniqueId());
                player.sendMessage(ChatColor.GREEN + "Invited " + target.getName() + " to " + world + ".");
                target.sendMessage(ChatColor.GREEN + player.getName() + " invited you to visit " + world + ".");
            }
            case "inviteall" -> {
                String world = ownedWorldAt(player);
                if (world == null) return true;
                inviteEverybody.add(world.toLowerCase(Locale.ROOT));
                player.sendMessage(ChatColor.GREEN + "Everybody can now visit " + world + ".");
            }
            case "uninvite" -> {
                if (args.length != 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /worlds uninvite <player>");
                    return true;
                }
                String world = ownedWorldAt(player);
                if (world == null) return true;
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage(ChatColor.RED + "That player must be online.");
                    return true;
                }
                invitations.getOrDefault(world.toLowerCase(Locale.ROOT), Collections.emptySet()).remove(target.getUniqueId());
                player.sendMessage(ChatColor.GREEN + "Removed " + target.getName() + " from the invite list.");
            }
            case "visit" -> {
                if (args.length != 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /worlds visit <worldname>");
                    return true;
                }
                String name = args[1].toLowerCase(Locale.ROOT);
                UUID owner = owners.get(name);
                World world = Bukkit.getWorld(args[1]);
                if (owner == null || world == null) {
                    player.sendMessage(ChatColor.RED + "That player world was not found.");
                    return true;
                }
                if (!owner.equals(id) && !inviteEverybody.contains(name)
                        && !invitations.getOrDefault(name, Collections.emptySet()).contains(id)) {
                    player.sendMessage(ChatColor.RED + "You have not been invited to that world.");
                    return true;
                }
                player.teleport(world.getSpawnLocation());
            }
            case "list" -> {
                Set<String> worlds = ownedWorlds.getOrDefault(id, Collections.emptySet());
                player.sendMessage(ChatColor.GOLD + "Your worlds: " + (worlds.isEmpty() ? "none" : String.join(", ", worlds)));
            }
            default -> player.sendMessage(ChatColor.YELLOW + "Commands: /worlds, /worlds create <name>, /worlds invite <player>, /worlds inviteall, /worlds visit <worldname>, /worlds list");
        }
        return true;
    }

    private String ownedWorldAt(Player player) {
        World current = player.getWorld();
        UUID owner = owners.get(current.getName().toLowerCase(Locale.ROOT));
        if (owner == null || !owner.equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You must be standing in your own created world.");
            return null;
        }
        return current.getName();
    }

    private String cleanName(String raw) {
        if (!raw.matches("[A-Za-z0-9_]{3,16}")) return null;
        return raw;
    }

    private void openMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, ChatColor.DARK_AQUA + "World Manager");
        inv.setItem(11, item(Material.GRASS_BLOCK, ChatColor.GREEN + "Create a world",
                ChatColor.GRAY + "Use /worlds create <name>"));
        inv.setItem(13, item(Material.BOOK, ChatColor.YELLOW + "My worlds",
                ChatColor.GRAY + "Use /worlds list"));
        inv.setItem(15, item(Material.PLAYER_HEAD, ChatColor.AQUA + "Invitations",
                ChatColor.GRAY + "Use /worlds visit <worldname>"));
        player.openInventory(inv);
    }

    private ItemStack item(Material material, String name, String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (event.getView().getTitle().equals(ChatColor.DARK_AQUA + "World Manager")) {
            event.setCancelled(true);
        }
    }
}
