package org.unitedlands.skills.commands.handlers;

import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.points.PointsManager;

import java.util.UUID;

public class PointsAddHandler extends PointsHandler {

    public PointsAddHandler(UnitedSkills plugin, IMessageProvider messageProvider) {
        super(plugin, messageProvider);
    }

    @Override
    protected boolean apply(PointsManager pointsManager, UUID uuid, String jobName, int amount) {
        pointsManager.addPoints(uuid, jobName, amount);
        return true;
    }

    @Override
    protected String successMessageKey() {
        return "messages.points-added";
    }
}
