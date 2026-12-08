package org.unitedlands.skills;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.skills.hooks.UnitedSkillsPlaceholders;
import org.unitedlands.skills.points.PointsManager;
import org.unitedlands.skills.skill.SkillFile;

public final class UnitedSkills extends JavaPlugin {

    private static UnitedSkills instance;

    private PermissionsManager permissions;
    private SkillFile skillFile;
    private PointsManager pointsManager;

    @Override
    public void onEnable() {

        instance = this;

        // Ensure config exists before building the managers that read it.
        saveDefaultConfig();

        // Build services.
        this.permissions = new PermissionsManager(getConfig());

        skillFile = new SkillFile(this);
        skillFile.createSkillsFile();

        pointsManager = new PointsManager(this);
        for (var player : getServer().getOnlinePlayers()) {
            pointsManager.handleJoin(player);
        }

        registerPlaceholderExpansion();
    }

    @Override
    public void onDisable() {
        if (pointsManager != null) {
            pointsManager.shutdown();
        }
    }

    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new UnitedSkillsPlaceholders(this).register();
        }
    }

    public static UnitedSkills getInstance() {
        return instance;
    }

    public PermissionsManager getPermissionsManager() {
        return permissions;
    }

    public SkillFile getSkillFile() {
        return skillFile;
    }

    public PointsManager getPointsManager() {
        return pointsManager;
    }
}
