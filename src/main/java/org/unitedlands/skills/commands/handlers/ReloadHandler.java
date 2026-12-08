package org.unitedlands.skills.commands.handlers;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.classes.BaseCommandHandler;
import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.registrars.messages.UnitedMessagesRegistrar;
import org.unitedlands.utils.United;

public class ReloadHandler extends BaseCommandHandler<UnitedSkills> {

    public ReloadHandler(UnitedSkills plugin, IMessageProvider messageProvider) {
        super(plugin, messageProvider);
    }

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {

        plugin.reloadConfig();
        plugin.getMessageProvider().reload(plugin.getConfig());
        plugin.getPermissionsManager().reload(plugin.getConfig());
        plugin.getSkillFile().reloadConfig();

        UnitedMessagesRegistrar.reload(plugin);

        United.messenger().send(sender, "reload");
    }

}
