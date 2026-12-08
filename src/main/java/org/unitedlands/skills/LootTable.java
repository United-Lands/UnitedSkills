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
import org.unitedlands.utils.United;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class LootTable {

    private record Entry(LootItem item, List<Material> materials) {
    }

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final List<Entry> all;
    private final Map<Material, List<Entry>> byBlock;
    private final Map<String, List<Entry>> byBiome;

    private LootTable(List<Entry> all, Map<Material, List<Entry>> byBlock, Map<String, List<Entry>> byBiome) {
        this.all = all;
        this.byBlock = byBlock;
        this.byBiome = byBiome;
    }

    public static LootTable of(String name, UnitedDynamicSection<LootItem> section) {
        List<Entry> all = new ArrayList<>();
        Map<Material, List<Entry>> byBlock = new EnumMap<>(Material.class);
        Map<String, List<Entry>> byBiome = new HashMap<>();

        for (String id : section.keys()) {
            LootItem item = section.get(id);
            String path = name + "." + id;
            Entry entry = new Entry(item, resolveMaterials(path, item));
            all.add(entry);

            for (String blockName : item.blocks()) {
                Material block = Material.getMaterial(blockName);
                if (block == null) {
                    United.logger().warning("Unknown block '" + blockName + "' in " + path + ".blocks");
                    continue;
                }
                byBlock.computeIfAbsent(block, k -> new ArrayList<>()).add(entry);
            }
            for (String biome : item.biomes()) {
                byBiome.computeIfAbsent(biome, k -> new ArrayList<>()).add(entry);
            }
        }
        return new LootTable(List.copyOf(all), byBlock, byBiome);
    }

    private static List<Material> resolveMaterials(String path, LootItem item) {
        if (!item.ia().isEmpty()) {
            return List.of();
        }
        List<String> names = item.materials().isEmpty() ? List.of(item.material()) : item.materials();
        List<Material> materials = new ArrayList<>();
        for (String materialName : names) {
            Material material = Material.getMaterial(materialName);
            if (material == null) {
                United.logger().warning("Unknown material '" + materialName + "' in " + path);
                continue;
            }
            materials.add(material);
        }
        return List.copyOf(materials);
    }

    public ItemStack roll(Skill skill) {
        return roll(all, skill);
    }

    public ItemStack roll(Skill skill, Block block) {
        return roll(byBlock.getOrDefault(block.getType(), List.of()), skill);
    }

    public ItemStack roll(Skill skill, Biome biome) {
        String biomeName = biome.key().asMinimalString().toUpperCase(Locale.ROOT);
        return roll(byBiome.getOrDefault(biomeName, List.of()), skill);
    }

    private ItemStack roll(List<Entry> candidates, Skill skill) {
        if (candidates.isEmpty()) {
            return null;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int level = skill.getLevel();
        Entry picked = null;
        int successes = 0;
        for (Entry entry : candidates) {
            if (isSuccessful(entry.item(), level, random) && random.nextInt(++successes) == 0) {
                picked = entry;
            }
        }
        return picked == null ? null : generateItem(picked, random);
    }

    private boolean isSuccessful(LootItem item, int level, ThreadLocalRandom random) {
        if (item.requiredLevelOrZero() > level) {
            return false;
        }
        double chance = item.chanceOrZero() + item.levelModifierOrZero() * level;
        return random.nextDouble() < chance;
    }

    private ItemStack generateItem(Entry entry, ThreadLocalRandom random) {
        LootItem lootItem = entry.item();
        int amount = randomAmount(lootItem.minOrZero(), lootItem.maxOrZero(), random);

        ItemStack item;
        String ia = lootItem.ia();
        if (ia.isEmpty()) {
            List<Material> materials = entry.materials();
            if (materials.isEmpty()) {
                return null;
            }
            item = new ItemStack(materials.get(random.nextInt(materials.size())));
            addName(lootItem, item);
            addLore(lootItem, item);
            addDamage(lootItem, item, random);
        } else {
            item = UnitedLib.getInstance().getItemFactory().getItemStack(ia, amount);
            if (item == null) {
                return null;
            }
        }
        item.setAmount(amount);
        return item;
    }

    private void addDamage(LootItem lootItem, ItemStack item, ThreadLocalRandom random) {
        if (!lootItem.hasRandomDamage()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof Damageable damageable) {
            damageable.setDamage(randomAmount(50, item.getType().getMaxDurability() - 50, random));
            item.setItemMeta(damageable);
        }
    }

    private void addLore(LootItem lootItem, ItemStack item) {
        List<String> lore = lootItem.lore();
        if (lore.isEmpty()) {
            return;
        }
        List<Component> deserializedLore = new ArrayList<>(lore.size());
        for (String line : lore) {
            deserializedLore.add(MINI_MESSAGE.deserialize(line));
        }
        ItemMeta meta = item.getItemMeta();
        meta.lore(deserializedLore);
        item.setItemMeta(meta);
    }

    private void addName(LootItem lootItem, ItemStack item) {
        String configuredName = lootItem.name();
        if (configuredName.isEmpty()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        meta.displayName(MINI_MESSAGE.deserialize(configuredName));
        item.setItemMeta(meta);
    }

    private int randomAmount(int min, int max, ThreadLocalRandom random) {
        if (min >= max) {
            return min;
        }
        return min + random.nextInt(max - min + 1);
    }
}
