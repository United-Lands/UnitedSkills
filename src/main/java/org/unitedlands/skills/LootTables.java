package org.unitedlands.skills;

import org.unitedlands.skills.config.UnitedSkillsConfig;

public final class LootTables {

    private static LootTable archaeologist;
    private static LootTable mineralFinder;
    private static LootTable rareCatch;
    private static LootTable treasureHunter;

    private LootTables() {
    }

    public static void reload() {
        UnitedSkillsConfig config = UnitedSkillsConfig.get();
        archaeologist = LootTable.of("archaeologist-loot", config.archaeologistLoot());
        mineralFinder = LootTable.of("mineral-finder-loot", config.mineralFinderLoot());
        rareCatch = LootTable.of("rare-catch-loot", config.rareCatchLoot());
        treasureHunter = LootTable.of("treasure-hunter-loot", config.treasureHunterLoot());
    }

    private static void ensureLoaded() {
        if (archaeologist == null) {
            reload();
        }
    }

    public static LootTable archaeologist() {
        ensureLoaded();
        return archaeologist;
    }

    public static LootTable mineralFinder() {
        ensureLoaded();
        return mineralFinder;
    }

    public static LootTable rareCatch() {
        ensureLoaded();
        return rareCatch;
    }

    public static LootTable treasureHunter() {
        ensureLoaded();
        return treasureHunter;
    }
}
