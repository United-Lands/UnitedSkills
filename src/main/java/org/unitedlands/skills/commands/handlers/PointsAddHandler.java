package org.unitedlands.skills.commands.handlers;

import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.points.PlayerConfiguration;

public class PointsAddHandler extends PointsHandler {

    public PointsAddHandler(UnitedSkills plugin, IMessageProvider messageProvider) {
        super(plugin, messageProvider);
    }

    @Override
    protected boolean apply(PlayerConfiguration playerConfiguration, String jobName, int amount) {
        playerConfiguration.increaseJobPoints(jobName, amount);
        return true;
    }

    @Override
    protected String successMessageKey() {
        return "messages.points-added";
    }
}
