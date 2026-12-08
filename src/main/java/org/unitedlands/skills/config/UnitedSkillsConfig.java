package org.unitedlands.skills.config;

import java.util.List;

import org.unitedlands.annotations.UnitedConfig;
import org.unitedlands.annotations.UnitedSection;
import org.unitedlands.annotations.UnitedSetting;
import org.unitedlands.registrars.config.UnitedConfigHandler;
import org.unitedlands.registrars.config.UnitedConfigs;
import org.unitedlands.registrars.config.UnitedDynamicSection;

@UnitedConfig(file = "config.yml")
public interface UnitedSkillsConfig extends UnitedConfigHandler {

    static UnitedSkillsConfig get() {
        return UnitedConfigs.get(UnitedSkillsConfig.class);
    }

    @UnitedSetting(key = "pyrotechnic-modifier.blast-strength", def = "0.2")
    double pyrotechnicBlastStrength();

    @UnitedSetting(key = "gui-level-colors.unlocked", def = "#1E8909", optional = true)
    String guiLevelColorUnlocked();

    @UnitedSetting(key = "gui-level-colors.locked", def = "#AD240C", optional = true)
    String guiLevelColorLocked();

    @UnitedSetting(key = "exposure-therapy")
    List<String> exposureTherapyPotions();

    @UnitedSetting(key = "assisted-healing")
    List<String> assistedHealingPotions();

    @UnitedSetting(key = "brewing-items")
    List<String> brewingItems();

    @UnitedSetting(key = "plant-foods")
    List<String> plantFoods();

    @UnitedSetting(key = "crop-names")
    List<String> cropNames();

    @UnitedSetting(key = "wrangler-mobs")
    List<String> wranglerMobs();

    @UnitedSetting(key = "trafficker-mobs")
    List<String> traffickerMobs();

    @UnitedSetting(key = "excavator-items")
    List<String> excavatorItems();

    @UnitedSetting(key = "frenzy-whitelist")
    List<String> frenzyWhitelist();

    @UnitedSection(key = "archaeologist-loot")
    UnitedDynamicSection<LootItem> archaeologistLoot();

    @UnitedSection(key = "mineral-finder-loot")
    UnitedDynamicSection<LootItem> mineralFinderLoot();

    @UnitedSection(key = "rare-catch-loot")
    UnitedDynamicSection<LootItem> rareCatchLoot();

    @UnitedSection(key = "treasure-hunter-loot")
    UnitedDynamicSection<LootItem> treasureHunterLoot();

    @UnitedSection(key = "permissions")
    UnitedDynamicSection<UnitedDynamicSection<List<String>>> permissions();
}
