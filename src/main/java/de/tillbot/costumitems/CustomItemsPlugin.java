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
    private final Map<UUID, Long> tormentCooldowns = new HashMap<>();
    private final Map<UUID, UUID> mindControllers = new HashMap<>();
    private final Map<UUID, UUID> mindControlled = new HashMap<>();
    private final Set<UUID> mindControlTeleports = new HashSet<>();
    private NamespacedKey tormentOwnerKey;

    @Override public void onEnable() {
        itemKey = new NamespacedKey(this, "custom_item");
        tormentOwnerKey = new NamespacedKey(this, "torment_owner");
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("customitems")).setExecutor(this);
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                ItemStack main = player.getInventory().getItemInMainHand();
                ItemStack off = player.getInventory().getItemInOffHand();
                if (isDivineShield(main) || isDivineShield(off))
                    player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 40, 0, true, false, true));
            }
        }, 1L, 20L);
        getLogger().info("CostumItems enabled!");
    }

    private ItemStack createItem(String id) {
        Material material; String name; List<String> lore;
        switch (id.toLowerCase(Locale.ROOT)) {
            case "blade" -> { material = Material.NETHERITE_SWORD; name = ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Rift Blade"; lore = List.of(ChatColor.GRAY+"A sword touched by the void.", ChatColor.DARK_PURPLE+"Right-click: Rift burst"); }
            case "wand" -> { material = Material.BLAZE_ROD; name = ChatColor.GOLD + "" + ChatColor.BOLD + "Ember Wand"; lore = List.of(ChatColor.GRAY+"A wand of blazing energy.", ChatColor.RED+"Right-click: Fire burst"); }
            case "axe" -> { material = Material.DIAMOND_AXE; name = ChatColor.AQUA + "" + ChatColor.BOLD + "Frost Axe"; lore = List.of(ChatColor.GRAY+"Cold as the frozen north.", ChatColor.BLUE+"Right-click: Frost nova"); }
            case "staff" -> { material = Material.BLAZE_ROD; name = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Der Stab des Peinigers"; lore = List.of(ChatColor.GRAY+"Beschwört ein riesiges mechanisches Ungeheuer.", ChatColor.RED+"Shift+Rechtsklick: Bannkreis & Beschwörung", ChatColor.DARK_RED+"Cooldown: 10 Minuten", ChatColor.GRAY+"Dauer: 20 Sekunden"); }
            case "hammer" -> { material = Material.MACE; name = ChatColor.YELLOW + "" + ChatColor.BOLD + "Storm Hammer"; lore = List.of(ChatColor.GRAY+"A hammer charged with thunder.", ChatColor.YELLOW+"Right-click a player: Götterzorn", ChatColor.AQUA+"Shift+Right-click: Skyfall", ChatColor.RED+"Cooldown: 5 minutes"); }
            case "soulaxe" -> { material = Material.DIAMOND_AXE; name = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Seelenaxt"; lore = List.of(ChatColor.GRAY+"A cursed axe that seals souls.", ChatColor.DARK_PURPLE+"Right-click a player: Seelenbann", ChatColor.RED+"Ban: 60 seconds | Cooldown: 10 minutes"); }
            case "tntpickaxe" -> { material = Material.DIAMOND_PICKAXE; name = ChatColor.RED + "" + ChatColor.BOLD + "TNT-Spitzhacke"; lore = List.of(ChatColor.GRAY+"Ein Abbau löst eine WorldEdit-Kugel aus.", ChatColor.RED+"Linksklick/Blockabbau: //sphere air 10", ChatColor.DARK_GRAY+"Rechtsklick: keine Fähigkeit"); }
            case "mindcontrol" -> { material = Material.END_ROD; name = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Gedankenkontrolle"; lore = List.of(ChatColor.GRAY+"Kontrolliert einen Spieler in 3 Blöcken Reichweite.", ChatColor.LIGHT_PURPLE+"Rechtsklick: Gedanken übernehmen", ChatColor.YELLOW+"Bewege dich, um das Ziel zu steuern.", ChatColor.AQUA+"Shift: Kontrolle beenden", ChatColor.RED+"Cooldown: 60 Sekunden"); }
            case "divineshield" -> { material = Material.SHIELD; name = ChatColor.GOLD + "" + ChatColor.BOLD + "Das Göttliche Schild"; lore = List.of(ChatColor.GRAY+"Ein Schild gesegnet von den Göttern.", ChatColor.AQUA+"In Haupt- oder Nebenhand: Regeneration I"); }
            default -> { return null; }
        }
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name); meta.setLore(lore); if (id.equalsIgnoreCase("hammer")) meta.setCustomModelData(1001); if (id.equalsIgnoreCase("soulaxe")) meta.setCustomModelData(1002); if (id.equalsIgnoreCase("staff")) meta.setCustomModelData(1003); if (id.equalsIgnoreCase("tntpickaxe")) meta.setCustomModelData(1004); if (id.equalsIgnoreCase("mindcontrol")) meta.setCustomModelData(1005); if (id.equalsIgnoreCase("divineshield")) meta.setCustomModelData(1006); meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3, true); meta.setUnbreakable(true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id.toLowerCase(Locale.ROOT));
        item.setItemMeta(meta); return item;
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayerExact(args[1]); ItemStack item = createItem(args[2]);
            if (target == null) { sender.sendMessage(ChatColor.RED+"Spieler nicht online."); return true; }
            if (item == null) { sender.sendMessage(ChatColor.RED+"Item: blade, wand, axe, hammer, soulaxe, staff, tntpickaxe, mindcontrol oder divineshield."); return true; }
            target.getInventory().addItem(item); sender.sendMessage(ChatColor.GREEN+"Custom Item gegeben!"); return true;
        }
        sender.sendMessage(ChatColor.LIGHT_PURPLE+"CostumItems "+ChatColor.GRAY+"| /customitems give <spieler> <blade|wand|axe|hammer|soulaxe|staff|tntpickaxe|mindcontrol|divineshield>");
        return true;
    }


    private boolean isDivineShield(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        String id = item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        return "divineshield".equals(id);
    }

    @EventHandler public void onMindControlUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        if (!"mindcontrol".equals(id) || !event.getAction().toString().contains("RIGHT_CLICK")) return;
        event.setCancelled(true);
        Player controller = event.getPlayer();
        if (mindControllers.containsKey(controller.getUniqueId())) {
            controller.sendMessage(ChatColor.YELLOW+"Du kontrollierst bereits jemanden. Drücke Shift zum Beenden.");
            return;
        }
        if (controller.hasCooldown(Material.END_ROD)) {
            controller.sendMessage(ChatColor.RED+"Gedankenkontrolle ist noch auf Cooldown!");
            return;
        }
        var ray = controller.getWorld().rayTraceEntities(controller.getEyeLocation(), controller.getEyeLocation().getDirection(), 3.0,
            entity -> entity instanceof Player && entity != controller);
        if (ray == null || !(ray.getHitEntity() instanceof Player target)) {
            controller.sendMessage(ChatColor.RED+"Ziele auf einen Spieler innerhalb von 3 Blöcken!");
            return;
        }
        if (mindControlled.containsKey(target.getUniqueId())) {
            controller.sendMessage(ChatColor.RED+"Dieser Spieler wird bereits kontrolliert.");
            return;
        }
        mindControllers.put(controller.getUniqueId(), target.getUniqueId());
        mindControlled.put(target.getUniqueId(), controller.getUniqueId());
        controller.setCooldown(Material.END_ROD, 1200);
        target.sendMessage(ChatColor.DARK_PURPLE+"Deine Bewegungen werden von "+controller.getName()+" kontrolliert!");
        controller.sendMessage(ChatColor.LIGHT_PURPLE+"Du kontrollierst jetzt "+target.getName()+". Bewege dich; Shift beendet die Kontrolle.");
        target.playSound(target.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 1, .7f);
    }

    @EventHandler public void onMindControllerMove(org.bukkit.event.player.PlayerMoveEvent event) {
        Player controller = event.getPlayer();
        UUID targetId = mindControllers.get(controller.getUniqueId());
        if (targetId == null || event.getTo() == null) return;
        if (event.getFrom().getX() == event.getTo().getX() && event.getFrom().getY() == event.getTo().getY()
            && event.getFrom().getZ() == event.getTo().getZ()) return;
        Player target = Bukkit.getPlayer(targetId);
        if (target == null || !target.isOnline()) { endMindControl(controller.getUniqueId()); return; }
        Location moved = target.getLocation().clone().add(
            event.getTo().getX()-event.getFrom().getX(),
            event.getTo().getY()-event.getFrom().getY(),
            event.getTo().getZ()-event.getFrom().getZ());
        mindControlTeleports.add(target.getUniqueId());
        target.teleport(moved);
    }

    @EventHandler public void onControlledPlayerMove(org.bukkit.event.player.PlayerMoveEvent event) {
        UUID targetId = event.getPlayer().getUniqueId();
        if (!mindControlled.containsKey(targetId)) return;
        if (mindControlTeleports.remove(targetId)) return;
        if (event.getTo() != null && (event.getFrom().getX()!=event.getTo().getX() || event.getFrom().getY()!=event.getTo().getY() || event.getFrom().getZ()!=event.getTo().getZ()))
            event.setTo(event.getFrom());
    }

    @EventHandler public void onMindControlSneak(org.bukkit.event.player.PlayerToggleSneakEvent event) {
        if (event.isSneaking() && mindControllers.containsKey(event.getPlayer().getUniqueId()))
            endMindControl(event.getPlayer().getUniqueId());
    }

    @EventHandler public void onMindControlQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        UUID controller = mindControlled.get(id);
        if (controller != null) endMindControl(controller);
        if (mindControllers.containsKey(id)) endMindControl(id);
    }

    private void endMindControl(UUID controllerId) {
        UUID targetId = mindControllers.remove(controllerId);
        if (targetId == null) return;
        mindControlled.remove(targetId);
        mindControlTeleports.remove(targetId);
        Player controller = Bukkit.getPlayer(controllerId);
        Player target = Bukkit.getPlayer(targetId);
        if (controller != null) controller.sendMessage(ChatColor.AQUA+"Gedankenkontrolle beendet.");
        if (target != null) target.sendMessage(ChatColor.AQUA+"Du bist wieder frei.");
    }

    @EventHandler public void onTntPickaxeMine(org.bukkit.event.block.BlockBreakEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!tool.hasItemMeta()) return;
        String id = tool.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        if (!"tntpickaxe".equals(id)) return;
        event.setCancelled(true);
        // Run WorldEdit's //sphere command as the player on the next tick.
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline()) player.chat("//sphere air 10");
        });
    }

    @EventHandler public void onUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem(); if (item == null || !item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        if (id == null || id.equals("tntpickaxe") || !event.getAction().toString().contains("RIGHT_CLICK")) return;
        Player player = event.getPlayer(); event.setCancelled(true);
        if (id.equals("staff")) {
            if (!player.isSneaking()) return;
            long now = System.currentTimeMillis();
            long readyAt = tormentCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now < readyAt) { player.sendMessage(ChatColor.RED+"Der Stab des Peinigers ist noch auf Cooldown! "+((readyAt-now+59999)/60000)+" Minute(n)."); return; }
            tormentCooldowns.put(player.getUniqueId(), now + 600_000L);
            Location center = player.getLocation();
            World world = center.getWorld();
            world.playSound(center, Sound.ENTITY_WITHER_SPAWN, 1.2f, .65f);
            world.spawnParticle(Particle.DUST, center.clone().add(0,.15,0), 240, 4,.1,4,.1, new Particle.DustOptions(Color.fromRGB(190,0,20), 2.2f));
            for (int ring=0; ring<3; ring++) {
                double radius = 2.0 + ring*1.25;
                for (int i=0; i<80; i++) { double angle = i*Math.PI*2/80; Location p=center.clone().add(Math.cos(angle)*radius,.2+ring*.12,Math.sin(angle)*radius); world.spawnParticle(Particle.DUST,p,1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(255,20+ring*30,20),1.8f)); }
            }
            Ravager beast = (Ravager) world.spawnEntity(center.clone().add(0,0,2), EntityType.RAVAGER);
            beast.setCustomName(ChatColor.DARK_RED+""+ChatColor.BOLD+"Peiniger-Ungeheuer"); beast.setCustomNameVisible(true); beast.setPersistent(false);
            beast.getPersistentDataContainer().set(tormentOwnerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            player.sendMessage(ChatColor.DARK_RED+"Der Bannkreis öffnet sich! Das Ungeheuer kämpft 20 Sekunden für dich.");
            Bukkit.getScheduler().runTaskTimer(this, task -> {
                if (!beast.isValid() || beast.isDead() || !player.isOnline()) { beast.remove(); task.cancel(); return; }
                LivingEntity target = null; double best = 16*16;
                for (Entity nearby : beast.getNearbyEntities(16,8,16)) if (nearby instanceof LivingEntity living && living != beast && living != player && !(living instanceof ArmorStand)) { double d=beast.getLocation().distanceSquared(living.getLocation()); if (d<best) { best=d; target=living; } }
                beast.setTarget(target);
            }, 1L, 10L);
            Bukkit.getScheduler().runTaskLater(this, () -> { if (beast.isValid()) beast.remove(); player.sendMessage(ChatColor.GRAY+"Die Beschwörung ist beendet."); }, 400L);
            return;
        }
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
