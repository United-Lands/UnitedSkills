package org.unitedlands.skills.config;

import org.unitedlands.annotations.UnitedConfig;
import org.unitedlands.annotations.UnitedSection;
import org.unitedlands.registrars.config.UnitedConfigHandler;
import org.unitedlands.registrars.config.UnitedConfigs;
import org.unitedlands.registrars.config.UnitedDynamicSection;

@UnitedConfig(file = "skills.yml")
public interface SkillsConfig extends UnitedConfigHandler {

    static SkillsConfig get() {
        return UnitedConfigs.get(SkillsConfig.class);
    }

    @UnitedSection(key = "skills")
    UnitedDynamicSection<UnitedDynamicSection<SkillLevel>> skills();

    static SkillLevel level(String skill, int level) {
        return get().skills().get(skill).get(String.valueOf(level));
    }
}
