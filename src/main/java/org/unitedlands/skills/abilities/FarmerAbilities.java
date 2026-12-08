package org.unitedlands.skills.abilities;

import com.destroystokyo.paper.ParticleBuilder;
import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.skill.ActiveSkill;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillType;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import static org.unitedlands.skills.Utils.canActivate;

public class FarmerAbilities implements Listener {

    private final UnitedSkills unitedSkills;
    private final HashMap<UUID, Long> cooldowns = new HashMap<>();
    private final HashMap<UUID, Long> durations = new HashMap<>();
    TownyAPI towny = TownyAPI.getInstance();

    public FarmerAbilities(UnitedSkills unitedSkills) {
        this.unitedSkills = unitedSkills;
    }

    @EventHandler
    public void onGreenThumbActivate(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isFarmer(player)) {
            return;
        }
        ActiveSkill skill = new ActiveSkill(player, SkillType.GREEN_THUMB, cooldowns, durations);
        if (canActivate(event, "HOE", skill)) {
            skill.activate();
        }
    }

    @EventHandler
    public void onCropPlant(BlockPlaceEvent event) {

        Player player = event.getPlayer();
        if (!isFarmer(player)) {
            return;
        }

        Skill fertiliser = new Skill(player, SkillType.FERTILISER);
        if (fertiliser.getLevel() == 0) {
            return;
        }

        // Dealing with vanilla crops only here. Custom crops are handled via UnitedLandsEventsListeners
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
        if (!(entity instanceof Cow)) {
            return;
        }
        ItemStack offhandItem = player.getInventory().getItemInOffHand();
        ItemStack handItem = player.getInventory().getItemInMainHand();

        if (isHoldingMushrooms(handItem, offhandItem) && isInOwnTownOrWilderness(player)) {
            Location location = entity.getLocation();
            sendMushroomParticles(entity.getLocation());
            entity.remove();
            entity.getWorld().spawnEntity(location, EntityType.MOOSHROOM);
            runFungalSkill(player, offhandItem, handItem);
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
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        ItemStack offhandItem = player.getInventory().getItemInOffHand();
        ItemStack handItem = player.getInventory().getItemInMainHand();
        if (block.getType().equals(Material.GRASS_BLOCK) || block.getType().equals(Material.DIRT)) {
            if (isHoldingMushrooms(handItem, offhandItem) && isInOwnTownOrWilderness(player)) {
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
            player.getInventory().remove(handItem);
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

    private boolean isInOwnTownOrWilderness(Player player) {
        Resident resident = towny.getResident(player);
        Location location = player.getLocation();
        if (towny.isWilderness(location)) {
            return true;
        }
        Town town = towny.getTown(location);
        TextComponent canOnlyUseInTown = Component.text("You can only use this skill in your town!", NamedTextColor.RED);

        if (resident == null || town == null || resident.getTownOrNull() == null) {
            player.sendActionBar(canOnlyUseInTown);
            return false;
        }
        boolean isInTown = resident.getTownOrNull().equals(town);
        if (!isInTown) {
            player.sendActionBar(canOnlyUseInTown);
        }
        return isInTown;
    }
    @EventHandler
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

    @EventHandler
    public void onCropBreak(BlockBreakEvent event) {
        Material material = event.getBlock().getType();
        Player player = event.getPlayer();
        if (!isCrop(material)) {
            return;
        }
        if (!isFarmer(player)) {
            return;
        }
        ActiveSkill greenThumb = new ActiveSkill(player, SkillType.GREEN_THUMB, cooldowns, durations);
        int level = greenThumb.getLevel();
        if (level == 0) {
            return;
        }
        Block block = event.getBlock();
        BlockData dataPlant = block.getBlockData();
        if (!(dataPlant instanceof Ageable plant)) {
            return;
        }
        if (greenThumb.isActive()) {
            ItemStack item = new ItemStack(getCropSeeds(material));
            if (Utils.takeItem(player, item)) {
                unitedSkills.getServer().getScheduler().runTask(unitedSkills, () -> {
                    block.setType(plant.getMaterial());
                    plant.setAge(0);
                    block.setBlockData(plant);
                });
            }
        }
    }

    private Material getCropSeeds(@NotNull Material material) {
        if (material == Material.POTATOES) return Material.POTATO;
        if (material == Material.CARROTS) return Material.CARROT;
        if (material == Material.BEETROOTS) return Material.BEETROOT_SEEDS;
        if (material == Material.WHEAT) return Material.WHEAT_SEEDS;
        if (material == Material.MELON_STEM) return Material.MELON_SEEDS;
        if (material == Material.PUMPKIN_STEM) return Material.PUMPKIN_SEEDS;
        return material;
    }

    @EventHandler
    public void onCropDrop(BlockDropItemEvent event) {
        @NotNull Material material = event.getBlockState().getType();
        Player player = event.getPlayer();
        if (!isCrop(material)) {
            return;
        }
        if (!isFarmer(player)) {
            return;
        }

        ActiveSkill greenThumb = new ActiveSkill(player, SkillType.GREEN_THUMB, cooldowns, durations);

        if (greenThumb.isSuccessful() && greenThumb.isActive()) {
            if (!isMaxAge(event.getBlock())) {
                return;
            }
            for (Item item : event.getItems()) {
                Utils.multiplyItem(player, item.getItemStack(), 2);
            }
        }

        Skill expertHarvester = new Skill(player, SkillType.EXPERT_HARVESTER);
        if (expertHarvester.isSuccessful()) {
            for (Item item : event.getItems()) {
                if (item.getName().contains("Seeds")) {
                    return;
                }
                if (!isMaxAge(event.getBlock())) {
                    return;
                }
                Utils.multiplyItem(player, item.getItemStack(), 1);
            }
        }
    }

    private boolean isMaxAge(@NotNull Block block) {
        BlockData dataPlant = block.getBlockData();
        if (!(dataPlant instanceof Ageable plant)) {
            return false;
        }
        if (!isCrop(block.getType())) {
            return false;
        }
        return plant.getAge() == plant.getMaximumAge();
    }

    private boolean isCrop(@NotNull Material material) {
        FileConfiguration configuration = getConfig();
        List<String> cropNames = configuration.getStringList("crop-names");
        return cropNames.contains(material.toString());
    }

    private boolean isPlantFood(Material material) {
        FileConfiguration configuration = getConfig();
        return configuration.getStringList("plant-foods").contains(material.toString());
    }

    private boolean isFarmer(Player player) {
        return Utils.isInJob(player, "Farmer");
    }

    @NotNull
    private FileConfiguration getConfig() {
        return unitedSkills.getConfig();
    }

}
