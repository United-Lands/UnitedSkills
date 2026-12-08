package org.unitedlands.skills;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.unitedlands.UnitedLib;
import org.unitedlands.registrars.config.UnitedDynamicSection;
import org.unitedlands.skills.config.LootItem;
import org.unitedlands.skills.skill.Skill;

import java.util.*;

public class LootTable {
    private final UnitedDynamicSection<LootItem> loot;
    private final Skill requiredSkill;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public LootTable(UnitedDynamicSection<LootItem> loot, Skill requiredSkill) {
        this.loot = loot;
        this.requiredSkill = requiredSkill;
    }

    /**
     * @return Returns a random item from the loot table if the chance is
     *         successful, null if otherwise
     */
    public ItemStack getRandomItem() {
        for (String itemID : loot.keys()) {
            LootItem lootItem = loot.get(itemID);
            if (isSuccessful(lootItem)) {
                return generateItem(lootItem);
            }
        }
        return null;
    }

    /**
     * @param biome The biome to check
     * @return a random item from a biome-based loot table.
     */
    public ItemStack getRandomItem(Biome biome) {
        var biomeName = biome.key().asMinimalString().toUpperCase();
        for (String itemID : loot.keys()) {
            LootItem lootItem = loot.get(itemID);
            if (!lootItem.biomes().contains(biomeName)) {
                continue;
            }
            if (isSuccessful(lootItem)) {
                return generateItem(lootItem);
            }
        }
        return null;
    }

    /**
     * @param block The block which the item should be checked against. This is used
     *              for any loot tables which drop items from blocks.
     * @return true if the item is dropped successfully
     */
    public ItemStack getRandomItem(Block block) {
        String blockName = block.getType().toString();
        for (String itemID : loot.keys()) {
            LootItem lootItem = loot.get(itemID);
            if (!lootItem.blocks().contains(blockName)) {
                continue;
            }
            if (isSuccessful(lootItem)) {
                return generateItem(lootItem);
            }
        }
        return null;
    }

    private boolean isSuccessful(LootItem lootItem) {
        if (lootItem.requiredLevelOrZero() <= requiredSkill.getLevel()) {
            double randomPercentage = Math.random() * 100;
            double finalDropChance = getFinalDropChance(requiredSkill, lootItem);
            return randomPercentage < finalDropChance;
        }
        return false;
    }

    private ItemStack generateItem(LootItem lootItem) {
        int amount = getAmount(lootItem);

        ItemStack item;

        // Is it a custom ItemsAdder item?
        var ia = lootItem.ia();

        if (ia.isEmpty()) {
            // Generate a default ItemStack

            Material itemMaterial;

            // If there is a list of random materials, pick one of them. If not, assert that
            // there is just one material present.
            if (!lootItem.materials().isEmpty()) {
                itemMaterial = getRandomMaterial(lootItem);
            } else {
                itemMaterial = Material.getMaterial(lootItem.material());
            }

            if (itemMaterial == null) {
                return null;
            }

            item = new ItemStack(itemMaterial);
            addName(lootItem, item);
            addLore(lootItem, item);
            addDamage(lootItem, item);
        } else {
            // Generate ItemStack from ItemsAdder CustomStack
            item = UnitedLib.getInstance().getItemFactory().getItemStack(ia, amount);
        }
        item.setAmount(amount);

        return item;
    }

    private Material getRandomMaterial(LootItem lootItem) {
        List<String> materialNames = lootItem.materials();
        Random rand = new Random();
        String randomMaterialName = materialNames.get(rand.nextInt(materialNames.size()));
        return Material.valueOf(randomMaterialName);
    }

    private void addDamage(LootItem lootItem, ItemStack item) {
        boolean canDamage = lootItem.hasRandomDamage();
        if (canDamage) {
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof Damageable damageableItemMeta) {
                int damageAmount = getRandomAmount(50, item.getType().getMaxDurability() - 50);
                damageableItemMeta.setDamage(damageAmount);
                item.setItemMeta(damageableItemMeta);
            }
        }
    }

    private void addLore(LootItem lootItem, ItemStack item) {
        List<String> lore = lootItem.lore();
        if (lore.isEmpty()) {
            return;
        }
        List<Component> deserializedLore = new ArrayList<>();
        for (String line : lore) {
            deserializedLore.add(miniMessage.deserialize(line));
        }
        ItemMeta meta = item.getItemMeta();
        meta.lore(deserializedLore);
        item.setItemMeta(meta);
    }

    private void addName(LootItem lootItem, ItemStack item) {
        String configuredName = lootItem.name();
        if (!configuredName.isEmpty()) {
            Component name = miniMessage.deserialize(configuredName);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(name);
            item.setItemMeta(meta);
        }
    }

    private int getAmount(LootItem lootItem) {
        int minAmount = lootItem.minOrZero();
        int maxAmount = lootItem.maxOrZero();
        if (minAmount == maxAmount) {
            return minAmount;
        }
        return getRandomAmount(minAmount, maxAmount);
    }

    private int getRandomAmount(int minAmount, int maxAmount) {
        return minAmount + (int) (Math.random() * ((maxAmount - minAmount) + 1));
    }

    private double getFinalDropChance(Skill requiredSkill, LootItem lootItem) {
        double baseChance = lootItem.chanceOrZero();
        double chanceModifier = lootItem.levelModifierOrZero() * requiredSkill.getLevel();
        return (baseChance + chanceModifier) * 100;
    }

}
