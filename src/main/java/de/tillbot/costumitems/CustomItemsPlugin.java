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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

public final class CustomItemsPlugin extends JavaPlugin implements Listener, CommandExecutor {
    private NamespacedKey itemKey;
    private final Set<UUID> tormentCircleReady = new HashSet<>();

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
            case "staff" -> { material = Material.BLAZE_ROD; name = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Der Stab des Peinigers"; lore = List.of(ChatColor.GRAY+"Beschwört ein riesiges mechanisches Ungeheuer.", ChatColor.RED+"Shift+Rechtsklick: Bannkreis vorbereiten", ChatColor.DARK_RED+"Shift loslassen und erneut drücken: Beschwörung", ChatColor.GRAY+"Dauer: 20 Sekunden"); }
            case "hammer" -> { material = Material.MACE; name = ChatColor.YELLOW + "" + ChatColor.BOLD + "Storm Hammer"; lore = List.of(ChatColor.GRAY+"A hammer charged with thunder.", ChatColor.YELLOW+"Right-click a player: Götterzorn", ChatColor.AQUA+"Shift+Right-click: Skyfall", ChatColor.RED+"Cooldown: 5 minutes"); }
            case "staff" -> {
                UUID uuid = player.getUniqueId();
                if (!player.isSneaking()) {
                    player.sendMessage(ChatColor.RED+"Halte Shift gedrückt und klicke erneut, um den Bannkreis zu starten!");
                    return;
                }
                if (!tormentCircleReady.remove(uuid)) {
                    Location center = player.getLocation();
                    World world = center.getWorld();
                    world.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1, .5f);
                    for (int ring = 1; ring <= 3; ring++) {
                        double radius = ring * 1.5;
                        for (int i = 0; i < 100; i++) {
                            double angle = i * Math.PI * 2 / 100;
                            Location point = center.clone().add(Math.cos(angle)*radius, .12, Math.sin(angle)*radius);
                            world.spawnParticle(Particle.DUST, point, 1, 0, 0, 0, new Particle.DustOptions(Color.fromRGB(230, 0, 15), 2.5f));
                        }
                    }
                    world.spawnParticle(Particle.DUST, center.clone().add(0, .2, 0), 180, 2, .1, 2, new Particle.DustOptions(Color.fromRGB(150, 0, 0), 2));
                    tormentCircleReady.add(uuid);
                    player.sendMessage(ChatColor.DARK_RED+"Bannkreis! Shift loslassen und erneut Shift+Rechtsklick drücken, um das Monster zu beschwören.");
                    Bukkit.getScheduler().runTaskLater(this, () -> tormentCircleReady.remove(uuid), 100L);
                    return;
                }
                Location spawn = player.getLocation().add(player.getLocation().getDirection().multiply(2));
                World world = spawn.getWorld();
                world.spawnParticle(Particle.EXPLOSION, spawn, 10, 1, 1, 1, .1);
                world.playSound(spawn, Sound.ENTITY_RAVAGER_ROAR, 2, .5f);
                Ravager beast = (Ravager) world.spawnEntity(spawn, EntityType.RAVAGER);
                beast.setCustomName(ChatColor.DARK_RED+"Peiniger – Mechanischer Koloss");
                beast.setCustomNameVisible(true);
                beast.setGlowing(true);
                beast.setPersistent(false);
                beast.setRemoveWhenFarAway(false);
                beast.setMaxHealth(100);
                beast.setHealth(100);
                UUID ownerId = player.getUniqueId();
                Bukkit.getScheduler().runTaskTimer(this, task -> {
                    if (!beast.isValid() || beast.isDead() || !player.isOnline()) { beast.remove(); task.cancel(); return; }
                    LivingEntity target = null;
                    double nearest = Double.MAX_VALUE;
                    for (Entity entity : beast.getNearbyEntities(14, 8, 14)) {
                        if (entity instanceof LivingEntity living && entity != beast && !(entity instanceof ArmorStand)
                            && !(entity instanceof Player p && p.getUniqueId().equals(ownerId))) {
                            double distance = entity.getLocation().distanceSquared(beast.getLocation());
                            if (distance < nearest) { nearest = distance; target = living; }
                        }
                    }
                    beast.setTarget(target);
                }, 1L, 10L);
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (beast.isValid()) {
                        beast.getWorld().spawnParticle(Particle.SMOKE, beast.getLocation().add(0, 1, 0), 70, 2, 2, 2, .08);
                        beast.getWorld().playSound(beast.getLocation(), Sound.ENTITY_IRON_GOLEM_DEATH, 1, .6f);
                        beast.remove();
                    }
                }, 400L);
                player.sendMessage(ChatColor.DARK_RED+"Der Peiniger wurde für 20 Sekunden beschworen!");
            }
            case "soulaxe" -> { material = Material.DIAMOND_AXE; name = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Seelenaxt"; lore = List.of(ChatColor.GRAY+"A cursed axe that seals souls.", ChatColor.DARK_PURPLE+"Right-click a player: Seelenbann", ChatColor.RED+"Ban: 60 seconds | Cooldown: 10 minutes"); }
            case "staff" -> { material = Material.BLAZE_ROD; name = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Der Stab des Peinigers"; lore = List.of(ChatColor.GRAY+"Beschwört ein riesiges mechanisches Ungeheuer.", ChatColor.RED+"Shift+Rechtsklick: Bannkreis vorbereiten", ChatColor.DARK_RED+"Shift loslassen und erneut drücken: Beschwörung", ChatColor.GRAY+"Dauer: 20 Sekunden"); }
            default -> { return null; }
        }
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name); meta.setLore(lore); if (id.equalsIgnoreCase("hammer")) meta.setCustomModelData(1001); if (id.equalsIgnoreCase("soulaxe")) meta.setCustomModelData(1002); if (id.equalsIgnoreCase("staff")) meta.setCustomModelData(1003); meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true); meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id.toLowerCase(Locale.ROOT));
        item.setItemMeta(meta); return item;
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayerExact(args[1]); ItemStack item = createItem(args[2]);
            if (target == null) { sender.sendMessage(ChatColor.RED+"Spieler nicht online."); return true; }
            if (item == null) { sender.sendMessage(ChatColor.RED+"Item: blade, wand, axe, hammer, soulaxe oder staff."); return true; }
            target.getInventory().addItem(item); sender.sendMessage(ChatColor.GREEN+"Custom Item gegeben!"); return true;
        }
        sender.sendMessage(ChatColor.LIGHT_PURPLE+"CostumItems "+ChatColor.GRAY+"| /customitems give <spieler> <blade|wand|axe|hammer|soulaxe|staff>");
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
                if (player.hasCooldown(Material.MACE)) {
                    player.sendMessage(ChatColor.RED+"Storm Hammer ist noch auf Cooldown!");
                    return;
                }
                if (player.isSneaking()) {
                    player.setCooldown(Material.MACE, 6000);
                    player.sendMessage(ChatColor.AQUA+"Skyfall! Du wirst in die Luft geschleudert!");
                    player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1, 1.3f);
                    player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation(), 50, 1, .5, 1, .15);
                    player.setVelocity(player.getVelocity().setY(1.9));
                    final boolean[] airborne = {false};
                    Bukkit.getScheduler().runTaskTimer(this, task -> {
                        if (!player.isOnline() || player.isDead()) { task.cancel(); return; }
                        if (!player.isOnGround()) airborne[0] = true;
                        else if (airborne[0]) {
                            Location landing = player.getLocation();
                            landing.getWorld().playSound(landing, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1, .7f);
                            landing.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, landing, 180, 5, 1, 5, .25);
                            landing.getWorld().spawnParticle(Particle.CLOUD, landing, 70, 3, .3, 3, .1);
                            for (int i = 0; i < 8; i++) {
                                double angle = i * Math.PI / 4;
                                Location strike = landing.clone().add(Math.cos(angle) * 4, 0, Math.sin(angle) * 4);
                                strike.getWorld().strikeLightningEffect(strike);
                            }
                            for (Entity nearby : player.getNearbyEntities(5, 3, 5))
                                if (nearby instanceof LivingEntity living && nearby != player) {
                                    living.damage(8, player);
                                    living.setVelocity(living.getLocation().toVector().subtract(landing.toVector()).normalize().multiply(1.2).setY(.6));
                                }
                            player.sendMessage(ChatColor.YELLOW+"Skyfall! Blitze schlagen um dich herum ein!");
                            task.cancel();
                        }
                    }, 2L, 2L);
                    return;
                }
                var ray = player.getWorld().rayTraceEntities(player.getEyeLocation(), player.getEyeLocation().getDirection(), 20,
                    entity -> entity instanceof Player && entity != player);
                if (ray == null || !(ray.getHitEntity() instanceof Player targetPlayer)) {
                    player.sendMessage(ChatColor.RED+"Du musst einen Spieler anvisieren!");
                    return;
                }
                player.setCooldown(Material.MACE, 6000);
                Location hit = targetPlayer.getLocation();
                hit.getWorld().strikeLightningEffect(hit);
                targetPlayer.damage(12, player);
                targetPlayer.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 10, true, true));
                targetPlayer.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 200, 128, true, true));
                targetPlayer.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, hit.add(0, 1, 0), 120, 1, 1, 1, .2);
                targetPlayer.getWorld().playSound(hit, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1, .8f);
                for (Entity nearby : player.getNearbyEntities(5, 3, 5))
                    if (nearby instanceof LivingEntity living && nearby != player && nearby != targetPlayer) {
                        living.damage(5, player);
                        living.setVelocity(living.getLocation().toVector().subtract(player.getLocation().toVector()).normalize().multiply(1.1).setY(.5));
                    }
                player.sendMessage(ChatColor.YELLOW+"Götterzorn! "+targetPlayer.getName()+" wurde vom Blitz getroffen!");
            }
        }
        if (!id.equals("soulaxe")) player.setCooldown(item.getType(), 60);
    }
}
