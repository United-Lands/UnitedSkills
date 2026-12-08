package org.unitedlands.skills;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.BrewingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BrewingMixRegistrar {

    private static final List<Material> BOTTLES = List.of(
            Material.POTION, Material.SPLASH_POTION, Material.LINGERING_POTION);

    private static BrewingMixRegistrar instance;

    private final List<NamespacedKey> registeredKeys = new ArrayList<>();

    public static BrewingMixRegistrar instance() {
        return instance;
    }

    public BrewingMixRegistrar() {
        instance = this;
        register();
    }

    private void register() {
        for (PotionType base : PotionType.values()) {
            PotionType longType = variant("LONG_", base);
            PotionType strongType = variant("STRONG_", base);
            if (longType == null || strongType == null) {
                continue;
            }
            for (Material bottle : BOTTLES) {
                NamespacedKey key = new NamespacedKey(UnitedSkills.instance(),
                        "strong_from_long_" + bottle.name().toLowerCase(Locale.ROOT) + "_"
                                + base.name().toLowerCase(Locale.ROOT));
                BrewingRecipe recipe = new BrewingRecipe(key, createPotion(bottle, strongType),
                        RecipeChoice.predicateChoice(item -> isPotion(item, bottle, longType),
                                createPotion(bottle, longType)),
                        RecipeChoice.itemType(ItemType.GLOWSTONE_DUST));
                if (Bukkit.addRecipe(recipe)) {
                    registeredKeys.add(key);
                }
            }
        }
    }

    public void unregister() {
        for (NamespacedKey key : registeredKeys) {
            Bukkit.removeRecipe(key);
        }
        registeredKeys.clear();
    }

    private static PotionType variant(String prefix, PotionType base) {
        String name = base.name();
        if (name.startsWith("LONG_") || name.startsWith("STRONG_")) {
            return null;
        }
        try {
            return PotionType.valueOf(prefix + name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isPotion(ItemStack item, Material bottle, PotionType type) {
        if (item == null || item.getType() != bottle) {
            return false;
        }
        return item.getItemMeta() instanceof PotionMeta meta && meta.getBasePotionType() == type;
    }

    private static ItemStack createPotion(Material bottle, PotionType type) {
        ItemStack potion = new ItemStack(bottle);
        potion.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(type));
        return potion;
    }
}
