package org.unitedlands.skills.commands;

import java.util.UUID;

import org.unitedlands.annotations.UnitedSubCommand;
import org.unitedlands.skills.points.PointsManager;

@UnitedSubCommand(parent = CmdPoints.class, name = "add", permission = "united.skills.admin")
public class CmdPointsAdd extends CmdPointsBase {

    @Override
    protected boolean apply(PointsManager pointsManager, UUID uuid, String jobName, int amount) {
        pointsManager.addPoints(uuid, jobName, amount);
        return true;
    }

    @Override
    protected String successMessageKey() {
        return "points.added";
    }
}
