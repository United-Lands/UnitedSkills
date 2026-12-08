package org.unitedlands.skills.skill;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.utils.United;

import java.io.File;
import java.io.IOException;

public class SkillFile {
    private final UnitedSkills unitedSkills;
    private FileConfiguration skillsConfig = new YamlConfiguration();

    public SkillFile(UnitedSkills unitedSkills) {
        this.unitedSkills = unitedSkills;
    }

    public void createSkillsFile() {
        File skillsFile = getSkillsFile();
        if (!skillsFile.exists()) {
            skillsFile.getParentFile().mkdirs();
            unitedSkills.saveResource("skills.yml", false);
        }
        reloadConfig();
    }

    public FileConfiguration getSkillsConfig() {
        return skillsConfig;
    }

    public void reloadConfig() {
        FileConfiguration newConfig = new YamlConfiguration();
        try {
            newConfig.load(getSkillsFile());
        } catch (IOException | InvalidConfigurationException e) {
            United.logger().error("Could not load skills.yml, keeping the previous values: " + e.getMessage());
            return;
        }
        skillsConfig = newConfig;
    }

    @NotNull
    private File getSkillsFile() {
        return new File(unitedSkills.getDataFolder(), "skills.yml");
    }
}
