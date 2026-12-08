package org.unitedlands.skills.points;

import com.gamingmesh.jobs.api.JobsLevelUpEvent;
import com.gamingmesh.jobs.api.JobsPrePaymentEvent;
import com.gamingmesh.jobs.container.JobProgression;
import com.gamingmesh.jobs.container.JobsPlayer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.unitedlands.skills.UnitedSkills;

public class JobsListener implements Listener {

    private final UnitedSkills unitedSkills;

    public JobsListener(UnitedSkills unitedSkills) {
        this.unitedSkills = unitedSkills;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerConfiguration playerConfiguration = new PlayerConfiguration(unitedSkills, player);

        if (!player.hasPlayedBefore()) {
            playerConfiguration.createFile();
        } else if (!playerConfiguration.getFile().exists()) {
            playerConfiguration.createFile();
        }
    }

    @EventHandler
    public void onJobLevelUp(JobsLevelUpEvent event) {
        JobsPlayer jobsPlayer = event.getPlayer();
        OfflinePlayer player = Bukkit.getOfflinePlayer(jobsPlayer.getUniqueId());
        PlayerConfiguration playerConfiguration = new PlayerConfiguration(unitedSkills, player);
        String name = event.getJob().getName();
        if (name.equals("Hunter") && getJobsLevel(jobsPlayer, name) % 5 == 0) {
            playerConfiguration.increaseJobPoints(name, 2);
            return;
        }
        playerConfiguration.increaseJobPoints(name, 1);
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
