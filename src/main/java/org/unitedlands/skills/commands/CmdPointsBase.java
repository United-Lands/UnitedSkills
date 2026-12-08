package org.unitedlands.skills.commands;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.command.UnitedCommandExecutor;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.points.PointsManager;
import org.unitedlands.utils.United;

public abstract class CmdPointsBase implements UnitedCommandExecutor {

    private static final List<String> JOBS = List.of("farmer", "hunter", "woodcutter", "fisherman", "digger", "miner",
            "brewer");

    protected abstract boolean apply(PointsManager pointsManager, UUID uuid, String jobName, int amount);

    protected abstract String successMessageKey();

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        } else if (args.length == 2) {
            return JOBS;
        }
        return List.of();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        if (args.length != 3) {
            send(sender, "points.usage");
            return;
        }

        String jobName = args[1].toLowerCase(Locale.ROOT);
        if (!JOBS.contains(jobName)) {
            send(sender, "points.invalid-job", args[1]);
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            send(sender, "points.invalid-number");
            return;
        }
        if (amount <= 0) {
            send(sender, "points.invalid-number");
            return;
        }

        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(args[0]);
        if (cached != null) {
            modifyPoints(sender, cached, jobName, amount);
            return;
        }

        UnitedSkills plugin = UnitedSkills.instance();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            OfflinePlayer player = Bukkit.getOfflinePlayer(args[0]);
            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> modifyPoints(sender, player, jobName, amount));
            }
        });
    }

    private void modifyPoints(CommandSender sender, OfflinePlayer player, String jobName, int amount) {
        if (player.getName() == null || (!player.isOnline() && !player.hasPlayedBefore())) {
            send(sender, "points.player-not-found");
            return;
        }

        PointsManager pointsManager = PointsManager.instance();
        UUID uuid = player.getUniqueId();
        if (apply(pointsManager, uuid, jobName, amount)) {
            send(sender, successMessageKey(), amount, player.getName(), jobName);
        } else {
            send(sender, "points.not-enough", player.getName(), pointsManager.getPoints(uuid, jobName), jobName);
        }
        pointsManager.evictIfOffline(uuid);
    }

    private void send(CommandSender sender, String key, Object... values) {
        United.messenger().send(sender, key, values);
    }
}
