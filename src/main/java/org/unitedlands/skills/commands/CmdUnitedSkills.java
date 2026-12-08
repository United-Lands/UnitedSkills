package org.unitedlands.skills.commands;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;

@UnitedCommand(name = "unitedskills", description = "Main command for the plugin, currently only reloads the plugin", usage = "/unitedskills reload", permission = "united.skills.admin")
public class CmdUnitedSkills implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        sendUsage(sender);
    }
}
