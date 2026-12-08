package de.tillbot.costumitems;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

public final class CustomItemsPlugin extends JavaPlugin implements Listener, CommandExecutor {
    private NamespacedKey itemKey;

    @Override public void onEnable() {
        itemKey = new NamespacedKey(this, "custom_item");
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("customitems")).setExecutor(this);
        getLogger().info("CostumItems enabled!");
    }

    private ItemStack createItem(String id) {
        Material material; String name; List<String> lore;
        switch (id.toLowerCase(Locale.ROOT)) {
            case "blade" -> { material = Material.NETHERITE_SWORD; name = ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Rift Blade"; lore = List.of(ChatColor.GRAY+"A sword touched by the void.", ChatColor.DARK_PURPLE+"Right-click: Rift burst"); }
            case "wand" -> { material = Material.BLAZE_ROD; name = ChatColor.GOLD + "" + ChatColor.BOLD + "Ember Wand"; lore = List.of(ChatColor.GRAY+"A wand of blazing energy.", ChatColor.RED+"Right-click: Fire burst"); }
            case "axe" -> { material = Material.DIAMOND_AXE; name = ChatColor.AQUA + "" + ChatColor.BOLD + "Frost Axe"; lore = List.of(ChatColor.GRAY+"Cold as the frozen north.", ChatColor.BLUE+"Right-click: Frost nova"); }
            case "hammer" -> { material = Material.MACE; name = ChatColor.YELLOW + "" + ChatColor.BOLD + "Storm Hammer"; lore = List.of(ChatColor.GRAY+"A hammer charged with thunder.", ChatColor.YELLOW+"Right-click: Lightning"); }
            case "soulaxe" -> { material = Material.DIAMOND_AXE; name = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Seelenaxt"; lore = List.of(ChatColor.GRAY+"A cursed axe that seals souls.", ChatColor.DARK_PURPLE+"Right-click a player: Seelenbann", ChatColor.RED+"Ban: 60 seconds | Cooldown: 10 minutes"); }
            default -> { return null; }
        }
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name); meta.setLore(lore); if (id.equalsIgnoreCase("hammer")) meta.setCustomModelData(1001); if (id.equalsIgnoreCase("soulaxe")) meta.setCustomModelData(1002); meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true); meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id.toLowerCase(Locale.ROOT));
        item.setItemMeta(meta); return item;
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayerExact(args[1]); ItemStack item = createItem(args[2]);
            if (target == null) { sender.sendMessage(ChatColor.RED+"Spieler nicht online."); return true; }
            if (item == null) { sender.sendMessage(ChatColor.RED+"Item: blade, wand, axe, hammer oder soulaxe."); return true; }
            target.getInventory().addItem(item); sender.sendMessage(ChatColor.GREEN+"Custom Item gegeben!"); return true;
        }
        sender.sendMessage(ChatColor.LIGHT_PURPLE+"CostumItems "+ChatColor.GRAY+"| /customitems give <spieler> <blade|wand|axe|hammer|soulaxe>");
        return true;
    }

    @EventHandler public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem(); if (item == null || !item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        if (id == null || !event.getAction().toString().contains("RIGHT_CLICK")) return;
        Player player = event.getPlayer(); event.setCancelled(true);
        switch (id) {
            case "blade" -> {
                player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation().add(0,1,0), 90, 1, 1, 1, .2);
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1, .7f);
                for (Entity e : player.getNearbyEntities(4,3,4)) if (e instanceof LivingEntity le && e != player) { le.damage(6, player); le.setVelocity(player.getLocation().getDirection().multiply(-.6).setY(.35)); }
                player.sendMessage(ChatColor.LIGHT_PURPLE+"Rift burst!");
            }
            case "wand" -> {
                player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0,1,0), 70, 1, .5, 1, .04);
                player.getWorld().playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1, 1);
                for (Entity e : player.getNearbyEntities(5,3,5)) if (e instanceof LivingEntity le && e != player) le.setFireTicks(60);
                player.sendMessage(ChatColor.GOLD+"Ember burst!");
            }
            case "axe" -> {
                player.getWorld().spawnParticle(Particle.SNOWFLAKE, player.getLocation().add(0,1,0), 100, 2, 1, 2, .05);
                player.getWorld().playSound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 1, .6f);
                for (Entity e : player.getNearbyEntities(4,3,4)) if (e instanceof LivingEntity le && e != player) { le.damage(3, player); le.setFreezeTicks(100); }
                player.sendMessage(ChatColor.AQUA+"Frost nova!");
            }
            case "soulaxe" -> {
                if (player.hasCooldown(Material.DIAMOND_AXE)) {
                    player.sendMessage(ChatColor.RED+"Seelenbann ist noch auf Cooldown!");
                    return;
                }
                var ray = player.getWorld().rayTraceEntities(player.getEyeLocation(), player.getEyeLocation().getDirection(), 6,
                    entity -> entity instanceof Player && entity != player);
                if (ray == null || !(ray.getHitEntity() instanceof Player targetPlayer)) {
                    player.sendMessage(ChatColor.RED+"Du musst einen Spieler anvisieren!");
                    return;
                }
                Date expiration = new Date(System.currentTimeMillis() + 60_000L);
                Bukkit.getBanList(BanList.Type.NAME).addBan(targetPlayer.getName(), "Seelenbann: 60 Sekunden", expiration, player.getName());
                Location banLocation = targetPlayer.getLocation();
                targetPlayer.kickPlayer(ChatColor.DARK_PURPLE+"Du wurdest von der Seelenaxt gebannt!\\n"+ChatColor.GRAY+"Der Bann endet in 60 Sekunden.");
                player.setCooldown(Material.DIAMOND_AXE, 12_000);
                player.getWorld().spawnParticle(Particle.SOUL, banLocation.add(0,1,0), 80, 1, 1, 1, .1);
                player.getWorld().playSound(banLocation, Sound.ENTITY_WITHER_SPAWN, .7f, 1.5f);
                player.sendMessage(ChatColor.DARK_PURPLE+"Seelenbann! "+ChatColor.WHITE+targetPlayer.getName()+" wurde 60 Sekunden gebannt.");
            }
            case "hammer" -> {
                Block targetBlock = player.getTargetBlockExact(25); Location target = targetBlock == null ? player.getLocation() : targetBlock.getLocation();
                target.getWorld().strikeLightningEffect(target);
                target.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, target, 60, 1, 1, 1, .1);
                player.getWorld().playSound(target, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .8f, 1.4f);
                player.sendMessage(ChatColor.YELLOW+"Storm strike!");
            }
        }
        if (!id.equals("soulaxe")) player.setCooldown(item.getType(), 60);
    }
}
