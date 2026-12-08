package org.unitedlands.skills.commands.handlers;

import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.points.PointsManager;

import java.util.UUID;

public class PointsRemoveHandler extends PointsHandler {

    public PointsRemoveHandler(UnitedSkills plugin, IMessageProvider messageProvider) {
        super(plugin, messageProvider);
    }

    @Override
    protected boolean apply(PointsManager pointsManager, UUID uuid, String jobName, int amount) {
        return pointsManager.removePoints(uuid, jobName, amount);
    }

    @Override
    protected String successMessageKey() {
        return "messages.points-removed";
    }
}
