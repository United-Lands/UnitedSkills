package org.unitedlands.skills.abilities;

import com.destroystokyo.paper.ParticleBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.hooks.LandsHook;
import org.unitedlands.skills.skill.ActiveSkill;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillTimers;
import org.unitedlands.skills.skill.SkillType;
import org.unitedlands.unitedlands.classes.PermissionType;


import static org.unitedlands.skills.Utils.canActivate;

@UnitedListener
public class FarmerAbilities implements Listener {

    private final SkillTimers timers = new SkillTimers();

    @EventHandler
    public void onGreenThumbActivate(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isFarmer(player)) {
            return;
        }
        ActiveSkill skill = new ActiveSkill(player, SkillType.GREEN_THUMB, timers);
        if (canActivate(event, "HOE", skill)) {
            skill.activate();
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropPlant(BlockPlaceEvent event) {

        Player player = event.getPlayer();
        if (!isFarmer(player)) {
            return;
        }

        Skill fertiliser = new Skill(player, SkillType.FERTILISER);
        if (fertiliser.getLevel() == 0) {
            return;
        }

        // Dealing with vanilla crops only here. Custom crops are handled via CustomCropListener
        Block block = event.getBlock();
        if (!isCrop(block.getType())) {
            return;
        }

        if (block.getBlockData() instanceof Ageable crop)
        {
            if (fertiliser.isSuccessful()) {
                int newAge = Math.min(fertiliser.getLevel() + 1, crop.getMaximumAge() - 1);
                crop.setAge(newAge);
                block.setBlockData(crop);

                new ParticleBuilder(Particle.HAPPY_VILLAGER)
                    .location(block.getLocation().toCenterLocation())
                    .offset(0.6, 0.6, 0.6)
                    .receivers(64)
                    .count(25)
                    .spawn();
            }
        }
        
    }

    @EventHandler
    public void onEntityInteract(PlayerInteractAtEntityEvent event) {
        Player player = event.getPlayer();
        if (!isFarmer(player)) {
            return;
        }
        Skill skill = new Skill(player, SkillType.FUNGAL);
        if (!skill.isMaxLevel()) {
            return;
        }
        if (!player.isSneaking()) {
            return;
        }
        Entity entity = event.getRightClicked();
        if (!(entity instanceof Cow cow)) {
            return;
        }
        ItemStack offhandItem = player.getInventory().getItemInOffHand();
        ItemStack handItem = player.getInventory().getItemInMainHand();

        if (isHoldingMushrooms(handItem, offhandItem)
                && isAllowedHere(player, LandsHook.isAllowed(player, entity.getLocation(), PermissionType.INTERACT,
                        entity.getType()))) {
            sendMushroomParticles(cow.getLocation());
            convertToMooshroom(cow);
            runFungalSkill(player, offhandItem, handItem);
        }
    }

    @SuppressWarnings("deprecation")
    private void convertToMooshroom(Cow cow) {
        Entity leashHolder = cow.isLeashed() ? cow.getLeashHolder() : null;
        if (leashHolder != null) {
            cow.setLeashHolder(null);
        }
        MushroomCow mooshroom = cow.getWorld().spawn(cow.getLocation(), MushroomCow.class, spawned -> {
            spawned.customName(cow.customName());
            spawned.setCustomNameVisible(cow.isCustomNameVisible());
            spawned.setAge(cow.getAge());
            spawned.setAgeLock(cow.getAgeLock());
            spawned.setPersistent(cow.isPersistent());
            spawned.setRemoveWhenFarAway(cow.getRemoveWhenFarAway());
            spawned.setInvulnerable(cow.isInvulnerable());
            spawned.setSilent(cow.isSilent());
            spawned.setGlowing(cow.isGlowing());
            spawned.setAI(cow.hasAI());
            AttributeInstance maxHealth = spawned.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth != null) {
                spawned.setHealth(Math.min(cow.getHealth(), maxHealth.getValue()));
            }
        });
        cow.remove();
        if (leashHolder != null && mooshroom.isValid()) {
            mooshroom.setLeashHolder(leashHolder);
        }
    }

    @EventHandler
    public void onBlockInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isFarmer(player)) {
            return;
        }
        Skill fungal = new Skill(player, SkillType.FUNGAL);
        if (fungal.getLevel() == 0) {
            return;
        }
        if (!player.isSneaking()) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        ItemStack offhandItem = player.getInventory().getItemInOffHand();
        ItemStack handItem = player.getInventory().getItemInMainHand();
        if (block.getType().equals(Material.GRASS_BLOCK) || block.getType().equals(Material.DIRT)) {
            if (isHoldingMushrooms(handItem, offhandItem) && isAllowedHere(player,
                    LandsHook.isAllowed(player, block.getLocation(), PermissionType.PLACE, Material.MYCELIUM))) {
                event.setCancelled(true);
                sendMushroomParticles(block.getLocation());
                block.setType(Material.MYCELIUM);
                runFungalSkill(player, offhandItem, handItem);
            }
        }
    }

    private void runFungalSkill(Player player, ItemStack offhandItem, ItemStack handItem) {
        if (offhandItem.getAmount() > 1) {
            offhandItem.setAmount(offhandItem.getAmount() - 1);
            player.getInventory().setItemInOffHand(offhandItem);
        } else {
            player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
        }
        if (handItem.getAmount() > 1) {
            handItem.setAmount(handItem.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        }
    }

    private void sendMushroomParticles(Location location) {
        ParticleBuilder mushroomParticles = new ParticleBuilder(Particle.BLOCK_CRUMBLE);
        BlockData mushroomData = Material.RED_MUSHROOM.createBlockData();
        mushroomParticles
                .data(mushroomData)
                .count(100)
                .offset(0, 1, 0)
                .location(location)
                .spawn();
    }

    private boolean isHoldingMushrooms(ItemStack handItem, ItemStack offhandItem) {
        final Material offhandItemType = offhandItem.getType();
        final Material handItemType = handItem.getType();
        if (offhandItemType.equals(Material.RED_MUSHROOM) && handItemType.equals(Material.BROWN_MUSHROOM)) {
            return true;
        } else return offhandItemType.equals(Material.BROWN_MUSHROOM) && handItemType.equals(Material.RED_MUSHROOM);
    }

    private boolean isAllowedHere(Player player, boolean allowed) {
        if (!allowed) {
            Utils.notifyNotAllowedHere(player);
        }
        return allowed;
    }
    @EventHandler(ignoreCancelled = true)
    public void onItemConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        Player player = event.getPlayer();
        if (!isPlantFood(item.getType())) {
            return;
        }
        if (!isFarmer(player)) {
            return;
        }
        Skill vegetarian = new Skill(player, SkillType.VEGETARIAN);
        int level = vegetarian.getLevel();
        if (level == 0) {
            return;
        }
        float saturation = player.getSaturation();
        int foodLevel = player.getFoodLevel();
        player.setSaturation(saturation + level);
        player.setFoodLevel(foodLevel + level);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropBreak(BlockBreakEvent event) {
        Material material = event.getBlock().getType();
        Player player = event.getPlayer();
        if (!isCrop(material)) {
            return;
        }
        if (!isFarmer(player)) {
            return;
        }
        ActiveSkill greenThumb = new ActiveSkill(player, SkillType.GREEN_THUMB, timers);
        int level = greenThumb.getLevel();
        if (level == 0) {
            return;
        }
        Block block = event.getBlock();
        BlockData dataPlant = block.getBlockData();
        if (!(dataPlant instanceof Ageable plant)) {
            return;
        }
        if (!greenThumb.isActive()) {
            return;
        }
        Material seeds = getCropSeeds(material);
        if (!seeds.isItem()) {
            return;
        }
        Bukkit.getScheduler().runTask(UnitedSkills.instance(), () -> {
            if (!player.isOnline() || !block.getType().isAir()) {
                return;
            }
            plant.setAge(0);
            if (!plant.isSupported(block)) {
                return;
            }
            if (!Utils.takeItem(player, new ItemStack(seeds))) {
                return;
            }
            block.setBlockData(plant);
        });
    }

    private Material getCropSeeds(@NotNull Material material) {
        if (material == Material.COCOA) return Material.COCOA_BEANS;
        if (material == Material.POTATOES) return Material.POTATO;
        if (material == Material.CARROTS) return Material.CARROT;
        if (material == Material.BEETROOTS) return Material.BEETROOT_SEEDS;
        if (material == Material.WHEAT) return Material.WHEAT_SEEDS;
        if (material == Material.MELON_STEM) return Material.MELON_SEEDS;
        if (material == Material.PUMPKIN_STEM) return Material.PUMPKIN_SEEDS;
        return material;
    }

    @EventHandler(ignoreCancelled = true)
    public void onCropDrop(BlockDropItemEvent event) {
        @NotNull Material material = event.getBlockState().getType();
        Player player = event.getPlayer();
        if (!isCrop(material)) {
            return;
        }
        if (!isFarmer(player)) {
            return;
        }
        if (!isMaxAge(event.getBlockState().getBlockData())) {
            return;
        }

        ActiveSkill greenThumb = new ActiveSkill(player, SkillType.GREEN_THUMB, timers);
        if (greenThumb.isSuccessful() && greenThumb.isActive()) {
            for (Item item : event.getItems()) {
                Utils.multiplyItem(player, item.getItemStack(), 2);
            }
        }

        Skill expertHarvester = new Skill(player, SkillType.EXPERT_HARVESTER);
        if (expertHarvester.isSuccessful()) {
            for (Item item : event.getItems()) {
                ItemStack drop = item.getItemStack();
                if (drop.getType().name().endsWith("_SEEDS")) {
                    continue;
                }
                Utils.multiplyItem(player, drop, 1);
            }
        }
    }

    private boolean isMaxAge(@NotNull BlockData blockData) {
        if (!(blockData instanceof Ageable plant)) {
            return false;
        }
        return plant.getAge() == plant.getMaximumAge();
    }

    private boolean isCrop(@NotNull Material material) {
        return UnitedSkillsConfig.get().cropNames().contains(material.toString());
    }

    private boolean isPlantFood(Material material) {
        return UnitedSkillsConfig.get().plantFoods().contains(material.toString());
    }

    private boolean isFarmer(Player player) {
        return Utils.isInJob(player, "Farmer");
    }

}
