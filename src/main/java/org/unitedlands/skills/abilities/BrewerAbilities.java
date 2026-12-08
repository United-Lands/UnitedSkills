package org.unitedlands.skills.abilities;

import com.gamingmesh.jobs.container.blockOwnerShip.BlockOwnerShip;
import com.gamingmesh.jobs.container.blockOwnerShip.BlockTypes;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BrewingStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillType;
import org.unitedlands.utils.United;

import java.util.List;
import java.util.UUID;

import static org.unitedlands.skills.Utils.*;

@UnitedListener
public class BrewerAbilities implements Listener {

    @EventHandler
    public void onPotionBrew(BrewEvent event) {
        var player = getBrewingStandOwner(event.getBlock());
        if (player == null || !isBrewer(player)) {
            return;
        }
        Skill qualityIngredients = new Skill(player, SkillType.QUALITY_INGREDIENTS);
        if (qualityIngredients.getLevel() == 0) {
            return;
        }
        List<ItemStack> results = event.getResults();
        for (int i = 0; i < results.size(); i++) {
            ItemStack item = results.get(i);
            if (item == null || !(item.getItemMeta() instanceof PotionMeta potionMeta)) {
                continue;
            }

            PotionType enhancedPotionType = getLongVariant(potionMeta.getBasePotionType());
            if (enhancedPotionType == null) {
                continue;
            }

            potionMeta.setBasePotionType(enhancedPotionType);
            item.setItemMeta(potionMeta);
            results.set(i, item);
        }
    }

    private PotionType getLongVariant(PotionType basePotionType) {
        if (basePotionType == null) {
            return null;
        }
        String name = basePotionType.name();
        if (name.startsWith("LONG_") || name.startsWith("STRONG_")) {
            return null;
        }
        try {
            return PotionType.valueOf("LONG_" + name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @EventHandler
    public void onBrewingStart(InventoryClickEvent event) {
        Inventory inventory = event.getInventory();
        if (!inventory.getType().equals(InventoryType.BREWING)) {
            return;
        }
        var player = (Player) event.getWhoClicked();
        if (!isBrewer(player)) {
            return;
        }
        Skill modifiedHardware = new Skill(player, SkillType.MODIFIED_HARDWARE);
        if (modifiedHardware.getLevel() == 0) {
            return;
        }
        if (inventory.getLocation() == null) {
            return;
        }
        Block brewingStandBlock = inventory.getLocation().getBlock();
        BrewingStand brewingStand = (BrewingStand) brewingStandBlock.getState(false);
        if (!ownsBrewingStand(player, brewingStandBlock)) {
            return;
        }
        if (canStartBrewing(brewingStand)) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(UnitedSkills.instance(), task -> {
            if (canStartBrewing(brewingStand)) {
                return;
            }
            if (brewingStand.getBrewingTime() == 0) {
                return;
            }
            int defaultTime = 20;
            int brewingTime = (int) (defaultTime * (1 - (modifiedHardware.getLevel() * 0.10)));
            brewingStand.setBrewingTime(brewingTime * 20);
            brewingStand.update();
        }, 2);
    }

    private boolean canStartBrewing(BrewingStand brewingStand) {
        if (hasBottleOrPotion(brewingStand.getInventory()))
            return false;
        if (hasBrewingItem(brewingStand.getInventory()))
            return false;
        return !hasBlazePowder(brewingStand);
    }

    private boolean hasBottleOrPotion(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) {
            if (item == null) {
                continue;
            }
            if (item.getType().equals(Material.POTION) || item.getType().equals(Material.SPLASH_POTION)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBrewingItem(@NotNull Inventory inventory) {
        List<String> brewingItems = UnitedSkillsConfig.get().brewingItems();
        ItemStack item = inventory.getItem(3);
        if (item == null) {
            return false;
        }
        return brewingItems.contains(item.getType().toString());
    }

    private boolean hasBlazePowder(BrewingStand brewingStand) {
        ItemStack blazePowderSlot = brewingStand.getInventory().getItem(3);
        if (brewingStand.getFuelLevel() > 0) {
            return true;
        }
        if (blazePowderSlot == null) {
            return false;
        }
        return blazePowderSlot.getType().equals(Material.BLAZE_POWDER);
    }

    private Player getBrewingStandOwner(Block block) {
        if (!block.hasMetadata("jobsBrewingOwner")) {
            return null;
        }
        BlockOwnerShip blockOwner = getJobs().getBlockOwnerShip(BlockTypes.BREWING_STAND).orElse(null);
        if (blockOwner == null) {
            return null;
        }
        List<MetadataValue> data = blockOwner.getBlockMetadatas(block);
        if (data.isEmpty()) {
            return null;
        }
        try {
            return Bukkit.getPlayer(UUID.fromString(data.getFirst().asString()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean ownsBrewingStand(Player player, Block block) {
        if (block.hasMetadata("jobsBrewingOwner")) {
            BlockOwnerShip blockOwner = getJobs().getBlockOwnerShip(BlockTypes.BREWING_STAND).orElse(null);
            if (blockOwner == null) {
                return false;
            }
            List<MetadataValue> data = blockOwner.getBlockMetadatas(block);
            if (data.isEmpty()) {
                return false;
            }
            MetadataValue value = data.getFirst();
            String uuid = value.asString();
            return uuid.equals(player.getUniqueId().toString());
        }
        return false;
    }

    @EventHandler
    public void onItemConsume(PlayerItemConsumeEvent event) {

        var player = event.getPlayer();
        if (!isBrewer(player)) {
            return;
        }

        ItemStack item = event.getItem();
        if (!item.getType().equals(Material.POTION)) {
            return;
        }

        PotionMeta potionMeta = (PotionMeta) item.getItemMeta();

        if (isExposureTherapyPotion(potionMeta)) {

            Skill exposureTherapy = new Skill(player, SkillType.EXPOSURE_THERAPY);
            if (exposureTherapy.isSuccessful()) {
                United.messenger().send(player, "brewer.exposure-therapy-success");
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 2f, 1f);
                replacePotionWithBottle(player, event.getHand(), item);
                event.setCancelled(true);
            }
            return;
        }

        if (isAssistedHealingPotion(potionMeta)) {

            Skill assistedHealing = new Skill(player, SkillType.ASSISTED_HEALING);
            var assistedHealingLevel = assistedHealing.getLevel();
            if (assistedHealingLevel == 0)
                return;

            event.setCancelled(true);
            increaseHealingEffect(player, assistedHealingLevel, potionMeta);
            replacePotionWithBottle(player, event.getHand(), item);
            return;
        }

    }

    private void replacePotionWithBottle(Player player, EquipmentSlot hand, ItemStack consumed) {
        if (player.getGameMode().equals(GameMode.CREATIVE)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItem(hand);
        if (!held.isSimilar(consumed)) {
            return;
        }
        if (held.getAmount() > 1) {
            held.setAmount(held.getAmount() - 1);
            inventory.setItem(hand, held);
            for (ItemStack leftover : inventory.addItem(new ItemStack(Material.GLASS_BOTTLE)).values()) {
                player.getWorld().dropItem(player.getLocation(), leftover);
            }
        } else {
            inventory.setItem(hand, new ItemStack(Material.GLASS_BOTTLE));
        }
    }

    @EventHandler
    public void onPotionSplash(PotionSplashEvent event) {
        PotionMeta potionMeta = event.getPotion().getPotionMeta();
        if (isExposureTherapyPotion(potionMeta)) {
            for (Entity entity : event.getAffectedEntities()) {
                if (!(entity instanceof Player))
                    continue;

                var target = (Player) entity;
                if (!isBrewer(target))
                    continue;

                Skill exposureTherapy = new Skill(target, SkillType.EXPOSURE_THERAPY);
                if (exposureTherapy.isSuccessful()) {
                    United.messenger().send(target, "brewer.exposure-therapy-success");
                    target.playSound(target.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 2f, 1f);
                    event.setIntensity(target, 0);
                }
            }
            return;
        }

        if (isAssistedHealingPotion(potionMeta)) {
            for (Entity entity : event.getAffectedEntities()) {
                if (!(entity instanceof Player))
                    continue;

                var target = (Player) entity;
                if (!isBrewer(target))
                    continue;

                Skill assistedHealing = new Skill(target, SkillType.ASSISTED_HEALING);
                var assistedHealingLevel = assistedHealing.getLevel();
                if (assistedHealingLevel == 0)
                    continue;

                event.setIntensity(target, 0);
                increaseHealingEffect(target, assistedHealingLevel, potionMeta);
                return;
            }
        }
    }

    private void increaseHealingEffect(Player target, int skillLevel, PotionMeta potionMeta) {
        double health = target.getHealth();
        int healthModifier = skillLevel + 1;
        var basePotionType = potionMeta.getBasePotionType().toString();
        if (basePotionType.startsWith("LONG_") || basePotionType.startsWith("STRONG_")) {
            target.setHealth(Math.min(20, health + ((healthModifier + 2) * skillLevel * 2)));
        } else {
            target.setHealth(Math.min(20, health + healthModifier * skillLevel * 2));
        }
        United.messenger().send(target, "brewer.assisted-healing-success");
    }

    private boolean isExposureTherapyPotion(PotionMeta potionMeta) {
        List<String> exposureTherapyPotions = UnitedSkillsConfig.get().exposureTherapyPotions();
        if (potionMeta == null || potionMeta.getBasePotionType() == null) {
            return false;
        }
        String potionBaseType = potionMeta.getBasePotionType().toString();
        for (String potion : exposureTherapyPotions) {
            if (potionBaseType.contains(potion))
                return true;
        }
        return false;
    }

    private boolean isAssistedHealingPotion(PotionMeta potionMeta) {
        List<String> assistedHealingPotions = UnitedSkillsConfig.get().assistedHealingPotions();
        if (potionMeta == null || potionMeta.getBasePotionType() == null) {
            return false;
        }
        String potionBaseType = potionMeta.getBasePotionType().toString();
        for (String potion : assistedHealingPotions) {
            if (potionBaseType.contains(potion))
                return true;
        }
        return false;
    }

    private boolean isBrewer(Player player) {
        var isBrewer = Utils.isInJob(player, "Brewer");
        return isBrewer;
    }

}
