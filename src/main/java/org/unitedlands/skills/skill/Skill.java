package org.unitedlands.skills.skill;

import org.apache.commons.lang.WordUtils;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.Utils;

public class Skill {
    private final Player player;
    private final SkillType type;

    public Skill(Player player, SkillType type) {
        this.player = player;
        this.type = type;
    }

    static UnitedSkills getUnitedSkills() {
        return UnitedSkills.getInstance();
    }

    static FileConfiguration getConfig() {
        return getUnitedSkills().getSkillFile().getSkillsConfig();
    }

    public Player getPlayer() {
        return player;
    }

    public String getName() {
        return type.getName();
    }

    public String getFormattedName() {
        return WordUtils.capitalize(getName().replace("-", " "));
    }

    public boolean isMaxLevel() {
        return type.getMaxLevel() == getLevel();
    }

    public SkillType getType() {
        return type;
    }

    public boolean isSuccessful() {
        int level = getLevel();
        if (level == 0) {
            return false;
        }
        int baseChance = getConfig().getInt("skills." + getName() + "." + level + ".chance");
        double randomPercentage = Math.random() * 100;
        return randomPercentage < baseChance;
    }

    public void notifyActivation() {
        sendActivationSound();
        sendActivationActionBar();
    }

    public void sendActivationActionBar() {
        if (type.hasActivationMessage()) {
            Utils.sendActionBar(player, "skills.activation." + getName());
        } else {
            Utils.sendActionBar(player, "skills.activation.default", getFormattedName());
        }
    }

    public void sendActivationSound() {
        player.playSound(player, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
    }

    public int getLevel() {
        String name = getName();
        if (player.hasPermission("united.skills." + name + ".3") && type.getMaxLevel() == 3) {
            return 3;
        }
        if (player.hasPermission("united.skills." + name + ".2") && type.getMaxLevel() >= 2) {
            return 2;
        }
        if (player.hasPermission("united.skills." + name + ".1") && type.getMaxLevel() >= 1) {
            return 1;
        }
        return 0;
    }
}
