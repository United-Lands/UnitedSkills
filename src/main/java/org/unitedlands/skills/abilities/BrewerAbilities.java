package org.unitedlands.skills.abilities;

import com.gamingmesh.jobs.container.blockOwnerShip.BlockOwnerShip;
import com.gamingmesh.jobs.container.blockOwnerShip.BlockTypes;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BrewingStartEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.potion.PotionType;
import org.unitedlands.annotations.UnitedListener;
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
    public void onBrewingStart(BrewingStartEvent event) {
        var player = getBrewingStandOwner(event.getBlock());
        if (player == null || !isBrewer(player)) {
            return;
        }
        Skill modifiedHardware = new Skill(player, SkillType.MODIFIED_HARDWARE);
        int level = modifiedHardware.getLevel();
        if (level == 0) {
            return;
        }
        int brewTime = (int) Math.round(event.getRecipeBrewTime() * (1 - (level * 0.10)));
        event.setRecipeBrewTime(brewTime);
        event.setBrewingTime(brewTime);
    }

    @SuppressWarnings("deprecation")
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

    @EventHandler(ignoreCancelled = true)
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

    @EventHandler(ignoreCancelled = true)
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
            }
        }
    }

    private void increaseHealingEffect(Player target, int skillLevel, PotionMeta potionMeta) {
        boolean strong = potionMeta.getBasePotionType().name().startsWith("STRONG_");
        double healAmount = getAssistedHealAmount(skillLevel, strong);
        AttributeInstance maxHealthAttribute = target.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = maxHealthAttribute != null ? maxHealthAttribute.getValue() : 20;
        target.setHealth(Math.min(maxHealth, target.getHealth() + healAmount));
        United.messenger().send(target, "brewer.assisted-healing-success");
    }

    private double getAssistedHealAmount(int skillLevel, boolean strong) {
        if (skillLevel >= 2) {
            return strong ? 20 : 12;
        }
        return strong ? 12 : 6;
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
