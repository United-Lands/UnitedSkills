package org.unitedlands.skills.commands;

import java.util.UUID;

import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.skills.points.PointsManager;

@UnitedSubCommand(parent = CmdPoints.class, name = "remove", permission = "united.skills.admin")
public class CmdPointsRemove extends CmdPointsBase {

    @Override
    protected boolean apply(PointsManager pointsManager, UUID uuid, String jobName, int amount) {
        return pointsManager.removePoints(uuid, jobName, amount);
    }

    @Override
    protected String successMessageKey() {
        return "points.removed";
    }
}
