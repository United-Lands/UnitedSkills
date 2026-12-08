package org.unitedlands.skills;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.skills.hooks.UnitedSkillsPlaceholders;
import org.unitedlands.skills.points.PointsManager;

public final class UnitedSkills extends JavaPlugin {

    private static UnitedSkills instance;

    private UnitedSkillsPlaceholders placeholders;

    @Override
    public void onEnable() {

        instance = this;

        // Build services.
        new PermissionsManager();
        new BrewingMixRegistrar();

        PointsManager pointsManager = new PointsManager();
        for (var player : getServer().getOnlinePlayers()) {
            pointsManager.handleJoin(player);
        }

        registerPlaceholderExpansion();
    }

    @Override
    public void onDisable() {
        if (placeholders != null) {
            placeholders.unregister();
            placeholders = null;
        }
        if (PointsManager.instance() != null) {
            PointsManager.instance().shutdown();
        }
        if (BrewingMixRegistrar.instance() != null) {
            BrewingMixRegistrar.instance().unregister();
        }
    }

    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            placeholders = new UnitedSkillsPlaceholders();
            placeholders.register();
        }
    }

    public static UnitedSkills instance() {
        return instance;
    }
}
