package org.unitedlands.skills;

import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.registrars.messages.UnitedMessagesRegistrar;
import org.unitedlands.skills.abilities.*;
import org.unitedlands.skills.commands.PointsCommand;
import org.unitedlands.skills.commands.UnitedSkillsCommand;
import org.unitedlands.skills.events.JobLevelUpEvent;
import org.unitedlands.skills.events.PlayerJoinServerEvent;
import org.unitedlands.skills.hooks.UnitedSkillsPlaceholders;
import org.unitedlands.skills.listeners.UnitedLandsEventsListeners;
import org.unitedlands.skills.points.JobsListener;
import org.unitedlands.skills.points.PointsManager;
import org.unitedlands.skills.skill.SkillFile;

public final class UnitedSkills extends JavaPlugin {

    private static UnitedSkills instance;

    private MessageProvider messageProvider;
    private PermissionsManager permissions;
    private SkillFile skillFile;
    private PointsManager pointsManager;

    @Override
    public void onEnable() {

        instance = this;

        // Ensure config exists before building the managers that read it.
        saveDefaultConfig();
        UnitedMessagesRegistrar.registerAll(this);

        messageProvider = new MessageProvider(getConfig());

        // Build services.
        this.permissions = new PermissionsManager(getConfig());

        skillFile = new SkillFile(this);
        skillFile.createSkillsFile();

        pointsManager = new PointsManager(this);
        for (var player : getServer().getOnlinePlayers()) {
            pointsManager.handleJoin(player);
        }

        registerCommands();
        registerListeners();
        registerPlaceholderExpansion();
    }

    @Override
    public void onDisable() {
        if (pointsManager != null) {
            pointsManager.shutdown();
        }
        UnitedMessagesRegistrar.unregisterAll(this);
    }

    private void registerCommands() {

        var unitedSkillsCmd = new UnitedSkillsCommand(instance, messageProvider);
        getCommand("unitedskills").setTabCompleter(unitedSkillsCmd);
        getCommand("unitedskills").setExecutor(unitedSkillsCmd);

        var pointsCmd = new PointsCommand(instance, messageProvider);
        getCommand("points").setTabCompleter(pointsCmd);
        getCommand("points").setExecutor(pointsCmd);
    }

    private void registerListeners() {
        final HunterAbilities hunterAbilities = new HunterAbilities(this);
        final Listener[] listeners = {
                new JobsListener(this),
                new BrewerAbilities(this),
                new FarmerAbilities(this),
                hunterAbilities,
                new DiggerAbilities(this),
                new WoodcutterAbilities(this),
                new FishermanAbilities(this),
                new MinerAbilities(this),
                new MasterworkListener(this),
                new MobNetAbilities(this),
                new JobLevelUpEvent(this.permissions),
                new PlayerJoinServerEvent(this.permissions),
                new UnitedLandsEventsListeners()
        };

        registerEvents(listeners);

        hunterAbilities.damageBleedingEntities();
    }

    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new UnitedSkillsPlaceholders(this).register();
        }
    }

    private void registerEvents(Listener[] listeners) {
        final PluginManager pluginManager = getServer().getPluginManager();
        for (Listener listener : listeners) {
            pluginManager.registerEvents(listener, this);
        }
    }

    public static UnitedSkills getInstance() {
        return instance;
    }

    public IMessageProvider getMessageProvider() {
        return messageProvider;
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
