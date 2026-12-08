package org.unitedlands.skills.commands;

import org.bukkit.command.CommandSender;
import org.unitedlands.annotations.UnitedCommand;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.utils.United;

@UnitedCommand(name = "points", description = "Main command for managing points", usage = "/points <add | remove> <player> <job> <amount>", permission = "united.skills.admin")
public class CmdPoints implements UnitedCommandExecutor {

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        United.messenger().send(sender, "points.usage");
    }
}
