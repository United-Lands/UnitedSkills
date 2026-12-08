package org.unitedlands.skills.config;

import java.util.List;

import org.unitedlands.annotations.UnitedSetting;

public record LootItem(
        @UnitedSetting(key = "material", optional = true) String material,
        @UnitedSetting(key = "materials", optional = true) List<String> materials,
        @UnitedSetting(key = "ia", optional = true) String ia,
        @UnitedSetting(key = "name", optional = true) String name,
        @UnitedSetting(key = "lore", optional = true) List<String> lore,
        @UnitedSetting(key = "chance") Double chance,
        @UnitedSetting(key = "level-modifier") Double levelModifier,
        @UnitedSetting(key = "min") Integer min,
        @UnitedSetting(key = "max") Integer max,
        @UnitedSetting(key = "required-level") Integer requiredLevel,
        @UnitedSetting(key = "random-damage") Boolean randomDamage,
        @UnitedSetting(key = "blocks", optional = true) List<String> blocks,
        @UnitedSetting(key = "biomes", optional = true) List<String> biomes) {

    public double chanceOrZero() {
        return chance == null ? 0 : chance;
    }

    public double levelModifierOrZero() {
        return levelModifier == null ? 0 : levelModifier;
    }

    public int minOrZero() {
        return min == null ? 0 : min;
    }

    public int maxOrZero() {
        return max == null ? 0 : max;
    }

    public int requiredLevelOrZero() {
        return requiredLevel == null ? 0 : requiredLevel;
    }

    public boolean hasRandomDamage() {
        return randomDamage != null && randomDamage;
    }
}
