package org.unitedlands.skills.commands;

import org.bukkit.command.CommandSender;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.registrars.messages.UnitedMessagesRegistrar;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.utils.United;

@UnitedSubCommand(parent = CmdUnitedSkills.class, name = "reload", permission = "united.skills.admin")
public class CmdUnitedSkillsReload implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        UnitedSkills plugin = UnitedSkills.getInstance();

        plugin.reloadConfig();
        plugin.getPermissionsManager().reload(plugin.getConfig());
        plugin.getSkillFile().reloadConfig();
        UnitedMessagesRegistrar.reload(plugin);

        United.messenger().send(sender, "reload");
    }
}
