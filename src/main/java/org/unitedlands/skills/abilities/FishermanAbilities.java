package org.unitedlands.skills.abilities;

import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.actions.ItemActionInfo;
import com.gamingmesh.jobs.container.ActionType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.UnitedLib;
import org.unitedlands.skills.LootTable;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.skills.hooks.LandsHook;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.skill.ActiveSkill;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillTimers;
import org.unitedlands.skills.skill.SkillType;
import org.unitedlands.unitedlands.classes.PermissionType;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static org.unitedlands.skills.Utils.canActivate;

@UnitedListener
public class FishermanAbilities implements Listener {
    private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private final SkillTimers timers = new SkillTimers();
    private final NamespacedKey stuckHookKey = new NamespacedKey(UnitedSkills.instance(), "grapple-stuck-hook");

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRareCatchFish(PlayerFishEvent event) {
    
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        Skill rareCatch = new Skill(player, SkillType.RARE_CATCH);
        if (rareCatch.getLevel() == 0) {
            return;
        }
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) {
            return;
        }
        if (event.getCaught() != null) {
            LootTable rareCatchLoot = new LootTable(UnitedSkillsConfig.get().rareCatchLoot(), rareCatch);
            Biome biome = event.getHook().getLocation().getBlock().getBiome();
            replaceCaughtFish(event.getCaught(), rareCatchLoot.getRandomItem(biome));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTreasureHunterFish(PlayerFishEvent event) {
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        Skill treasureHunter = new Skill(player, SkillType.TREASURE_HUNTER);
        if (treasureHunter.getLevel() == 0) {
            return;
        }
        if (event.getCaught() != null) {
            LootTable treasureHunterTable = new LootTable(UnitedSkillsConfig.get().treasureHunterLoot(), treasureHunter);
            if (event.getState().equals(PlayerFishEvent.State.CAUGHT_FISH)) {
                replaceCaughtFish(event.getCaught(), treasureHunterTable.getRandomItem());
            }
        }
    }

    private void replaceCaughtFish(Entity caught, ItemStack item) {
        if (caught instanceof Item caughtFish) {
            if (item == null) {
                return;
            }

            Entity newItem = caughtFish.getWorld().dropItem(caughtFish.getLocation(), item);
            Bukkit.getScheduler().runTaskLater(UnitedSkills.instance(), () -> {
                newItem.setVelocity(caughtFish.getVelocity());
                caughtFish.remove();
            }, 2);
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        var player = event.getPlayer();
        if (!player.isSwimming()) {
            return;
        }
        if (!isFisherman(player)) {
            return;
        }
        Skill swiftSwimmer = new Skill(player, SkillType.SWIFT_SWIMMER);
        int level = swiftSwimmer.getLevel();
        if (level == 0) {
            return;
        }
        player.setVelocity(player.getLocation().getDirection().multiply(0.2 * level));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAnglerFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.FISHING) {
            return;
        }
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        Skill angler = new Skill(player, SkillType.ANGLER);
        int level = angler.getLevel();
        if (level == 0) {
            return;
        }
        double multiplier = level >= 3 ? 0.2 : 1 - (level * 0.3);
        FishHook hook = event.getHook();
        int minWaitTime = (int) Math.round(hook.getMinWaitTime() * multiplier);
        int maxWaitTime = Math.max(minWaitTime, (int) Math.round(hook.getMaxWaitTime() * multiplier));
        hook.setWaitTime(minWaitTime, maxWaitTime);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onGrappleActivate(PlayerInteractEvent event) {
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        ActiveSkill grapple = new ActiveSkill(player, SkillType.GRAPPLE, timers);
        if (canActivate(event, "FISHING_ROD", grapple)) {
            event.setCancelled(true);
            grapple.activate();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGrapple(PlayerFishEvent event) {
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        ActiveSkill grapple = new ActiveSkill(player, SkillType.GRAPPLE, timers);
        if (!grapple.isActive()) {
            return;
        }
        if (event.getCaught() != null) {
            if (event.getCaught() instanceof LivingEntity caught) {
                Location playerLoc = player.getLocation();
                Location caughtLoc = caught.getLocation();
                Vector direction = caughtLoc.toVector().subtract(playerLoc.toVector());
                player.setVelocity(direction.normalize().multiply(1.2));
            }
            return;
        }
        if (grapple.getLevel() == 1) {
            return;
        }
        FishHook hook = event.getHook();
        if (hook.getPersistentDataContainer().has(stuckHookKey, PersistentDataType.BOOLEAN)) {
            hook.getPersistentDataContainer().remove(stuckHookKey);
            Entity anchor = hook.getVehicle();
            if (anchor != null) {
                anchor.remove();
            }
            @NotNull
            Vector direction = hook.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
            player.setVelocity(direction.multiply(grapple.getLevel() * 0.8));
            return;
        }
        Location hookLocation = hook.getLocation();
        Block bottomBlock = hookLocation.getBlock().getRelative(0, -1, 0);
        if (!bottomBlock.getType().isSolid() || player.getLocation().getBlock().equals(bottomBlock)) {
            return;
        }

        @NotNull
        Vector direction = hookLocation.toVector().subtract(player.getLocation().toVector()).normalize();
        player.setVelocity(direction.multiply(grapple.getLevel() * 0.8));
    }

    @EventHandler
    public void onHookStick(ProjectileHitEvent event) {
        if ((event.getEntity() instanceof FishHook fishHook)
                && (event.getEntity().getShooter() instanceof Player player)) {

            ActiveSkill grapple = new ActiveSkill(player, SkillType.GRAPPLE, timers);
            if (!grapple.isActive()) {
                return;
            }
            if (event.getHitBlock() != null) {
                Location hitblock = event.getHitBlock().getLocation().add(0.5, 0, 0.5);
                ArmorStand armorStand = player.getWorld().spawn(hitblock, ArmorStand.class);
                armorStand.addPassenger(fishHook);
                armorStand.setGravity(false);
                armorStand.setVisible(false);
                armorStand.setSmall(true);
                armorStand.setArms(false);
                armorStand.setMarker(true);
                armorStand.setBasePlate(false);
                armorStand.setPersistent(false);
                fishHook.setGravity(false);
                fishHook.getPersistentDataContainer().set(stuckHookKey, PersistentDataType.BOOLEAN, true);
                Bukkit.getScheduler().runTaskTimer(UnitedSkills.instance(), task -> {
                    if (!fishHook.isValid() || !armorStand.isValid()) {
                        armorStand.remove();
                        task.cancel();
                    }
                }, 20L, 20L);
            }
        }

    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHookedUse(PlayerFishEvent event) {
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        Skill hooked = new Skill(player, SkillType.HOOKED);
        if (hooked.getLevel() == 0) {
            return;
        }
        Entity entity = event.getCaught();
        if (entity == null) {
            return;
        }
        if (entity instanceof Item || entity instanceof Player || entity instanceof ArmorStand) {
            return;
        }
        if (!(entity instanceof LivingEntity livingEntity)) {
            return;
        }
        if (!LandsHook.isAllowed(player, livingEntity.getLocation(), PermissionType.INTERACT,
                livingEntity.getType())) {
            return;
        }
        if (!hooked.isSuccessful()) {
            return;
        }
        EntityEquipment equipment = livingEntity.getEquipment();
        if (equipment == null) {
            return;
        }

        FishHook hook = event.getHook();
        ItemStack item = equipment.getItemInMainHand();
        if (UnitedLib.getInstance().getMobFactory().isCustomMob(livingEntity)) {
            return;
        }
        if (item.getType() != Material.AIR) {
            equipment.setItemInMainHand(new ItemStack(Material.AIR));
            livingEntity.getWorld().dropItem(hook.getLocation(), item);
            hooked.notifyActivation();
        } else if (removeRandomArmor(equipment, hook)) {
            hooked.notifyActivation();
        }
    }

    private boolean removeRandomArmor(EntityEquipment equipment, FishHook hook) {
        List<EquipmentSlot> wornSlots = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!equipment.getItem(slot).getType().isAir()) {
                wornSlots.add(slot);
            }
        }
        if (wornSlots.isEmpty()) {
            return false;
        }
        EquipmentSlot slot = wornSlots.get(ThreadLocalRandom.current().nextInt(wornSlots.size()));
        ItemStack armorPiece = equipment.getItem(slot);
        equipment.setItem(slot, null);
        hook.getWorld().dropItem(hook.getLocation(), armorPiece);
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onLuckyCatch(PlayerFishEvent event) {
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }

        Skill luckyCatch = new Skill(player, SkillType.LUCKY_CATCH);
        if (!luckyCatch.isSuccessful()) {
            return;
        }

        if (!(event.getCaught() instanceof Item item)) {
            return;
        }
        if (!event.getState().equals(PlayerFishEvent.State.CAUGHT_FISH)) {
            return;
        }

        ItemStack drop = item.getItemStack();
        Entity extraItem = event.getPlayer().getWorld().dropItem(item.getLocation(), drop);

        Bukkit.getScheduler().runTask(UnitedSkills.instance(), () -> extraItem.setVelocity(item.getVelocity()));

        Jobs.action(Jobs.getPlayerManager().getJobsPlayer(player), new ItemActionInfo(drop, ActionType.FISH));
        luckyCatch.notifyActivation();
    }

    @EventHandler(ignoreCancelled = true)
    public void onFishFoodEat(PlayerItemConsumeEvent event) {
        var player = event.getPlayer();
        if (!isFisherman(player)) {
            return;
        }
        Skill pescatarian = new Skill(player, SkillType.PESCATARIAN);
        if (pescatarian.isSuccessful()) {
            if (isFishFood(event.getItem())) {
                int level = pescatarian.getLevel();
                float saturation = player.getSaturation();
                int foodLevel = player.getFoodLevel();
                player.setSaturation(saturation + level);
                player.setFoodLevel(foodLevel + level);
            }
        }
    }

    private boolean isFishFood(ItemStack item) {
        Material type = item.getType();
        return type.equals(Material.COOKED_COD)
                || type.equals(Material.COOKED_SALMON)
                || type.equals(Material.SALMON)
                || type.equals(Material.COD)
                // Bread is the base item for the sushi custom item.
                || type.equals(Material.BREAD);
    }

    private boolean isFisherman(Player player) {
        return Utils.isInJob(player, "Fisherman");
    }
}
