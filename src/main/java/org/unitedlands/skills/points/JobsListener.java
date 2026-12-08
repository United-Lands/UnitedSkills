package org.unitedlands.skills.points;

import com.gamingmesh.jobs.api.JobsLevelUpEvent;
import com.gamingmesh.jobs.api.JobsPrePaymentEvent;
import com.gamingmesh.jobs.container.JobProgression;
import com.gamingmesh.jobs.container.JobsPlayer;
import org.bukkit.event.EventPriority;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.skills.UnitedSkills;

import java.util.UUID;

@UnitedListener
public class JobsListener implements Listener {

    private final UnitedSkills unitedSkills;

    public JobsListener() {
        this.unitedSkills = UnitedSkills.getInstance();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            unitedSkills.getPointsManager().preload(event.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        unitedSkills.getPointsManager().handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        unitedSkills.getPointsManager().handleQuit(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJobLevelUp(JobsLevelUpEvent event) {
        JobsPlayer jobsPlayer = event.getPlayer();
        UUID uuid = jobsPlayer.getUniqueId();
        PointsManager pointsManager = unitedSkills.getPointsManager();
        String name = event.getJob().getName();
        int points = name.equals("Hunter") && getJobsLevel(jobsPlayer, name) % 5 == 0 ? 2 : 1;
        pointsManager.addPoints(uuid, name, points);
        pointsManager.evictIfOffline(uuid);
    }

    @EventHandler
    public void onJobPayment(JobsPrePaymentEvent event) {
        String jobName = event.getJob().getName();
        if (!jobName.equals("Hunter")) {
            return;
        }
        if (event.getEntity() == null) {
            return;
        }
        if (event.getEntity().hasMetadata("spawner-mob")) {
            event.setAmount(event.getAmount() * 0.25);
        } else {
            event.setAmount(event.getAmount());
        }
    }

    private int getJobsLevel(JobsPlayer jobsPlayer, String jobName) {
        if (jobsPlayer == null) {
            return 0;
        }
        for (JobProgression job : jobsPlayer.getJobProgression()) {
            if (job.getJob().getName().equals(jobName)) {
                return job.getLevel();
            }
        }
        return 0;
    }
}
