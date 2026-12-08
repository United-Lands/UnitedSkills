package org.unitedlands.skills.commands.handlers;

import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.points.PlayerConfiguration;

public class PointsRemoveHandler extends PointsHandler {

    public PointsRemoveHandler(UnitedSkills plugin, IMessageProvider messageProvider) {
        super(plugin, messageProvider);
    }

    @Override
    protected boolean apply(PlayerConfiguration playerConfiguration, String jobName, int amount) {
        return playerConfiguration.decreaseJobPoints(jobName, amount);
    }

    @Override
    protected String successMessageKey() {
        return "messages.points-removed";
    }
}
