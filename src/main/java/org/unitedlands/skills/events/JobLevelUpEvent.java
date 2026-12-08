package org.unitedlands.skills.events;


import com.gamingmesh.jobs.api.JobsLevelUpEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.skills.PermissionsManager;

@UnitedListener
public class JobLevelUpEvent implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJobsLevelUp(JobsLevelUpEvent event) {
        Player player = event.getPlayer().getPlayer().getPlayer();
        if (player == null) return; // Just in case player is offline for some reason.

        PermissionsManager.instance().applyOnLevelUp(player, event.getJob().getName(), event.getLevel());
    }
}